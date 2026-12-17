package com.paddy.service;

import com.paddy.model.OtpRequest;
import com.paddy.repo.OtpRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OTP + session handling. OTPs are stored only as SHA-256 hashes and never logged.
 * Sessions are opaque random tokens kept in memory (8 h). Replace with JWT/Redis for multi-instance deploys.
 */
@Service
public class AuthService {
    private static final SecureRandom RNG = new SecureRandom();
    private final OtpRepo otpRepo;
    private final SmsService sms;
    private final boolean mockOtp;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    record Session(String mobile, LocalDateTime expires) {}

    public AuthService(OtpRepo otpRepo, SmsService sms, @Value("${app.mock-otp}") boolean mockOtp) {
        this.otpRepo = otpRepo; this.sms = sms; this.mockOtp = mockOtp;
    }

    public static void validateMobile(String m) {
        if (m == null || !m.matches("[6-9]\\d{9}"))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid 10-digit Indian mobile number");
    }

    /** @return the plain OTP only when mock mode is on, otherwise null. */
    @Transactional
    public String requestOtp(String mobile) {
        validateMobile(mobile);
        if (otpRepo.countByMobileAndCreatedAtAfter(mobile, LocalDateTime.now().minusMinutes(10)) >= 5)
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many OTP requests. Try again later.");
        String otp = String.format("%06d", RNG.nextInt(1_000_000));
        OtpRequest r = new OtpRequest();
        r.mobile = mobile; r.otpHash = hash(mobile + ":" + otp);
        r.createdAt = LocalDateTime.now(); r.expiresAt = r.createdAt.plusMinutes(5);
        otpRepo.save(r);
        if (mockOtp) return otp;
        sms.send(mobile, "Your Paddy Procurement OTP is " + otp + ". Valid for 5 minutes.");
        return null;
    }

    @Transactional(noRollbackFor = ApiException.class) // keep attempt counter on wrong OTP
    public String verifyOtp(String mobile, String otp) {
        validateMobile(mobile);
        OtpRequest r = otpRepo.findFirstByMobileAndUsedFalseOrderByCreatedAtDesc(mobile)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Request a new OTP"));
        if (r.expiresAt.isBefore(LocalDateTime.now()) || r.attempts >= 5) {
            r.used = true;
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP expired. Request a new one.");
        }
        r.attempts++;
        if (otp == null || !MessageDigest.isEqual(hash(mobile + ":" + otp).getBytes(), r.otpHash.getBytes()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Incorrect OTP");
        r.used = true;
        byte[] b = new byte[32]; RNG.nextBytes(b);
        String token = HexFormat.of().formatHex(b);
        sessions.put(token, new Session(mobile, LocalDateTime.now().plusHours(8)));
        return token;
    }

    public String mobileFor(String authHeader) {
        String token = authHeader != null && authHeader.startsWith("Bearer ") ? authHeader.substring(7) : null;
        Session s = token == null ? null : sessions.get(token);
        if (s == null || s.expires().isBefore(LocalDateTime.now()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expired. Please verify your mobile again.");
        return s.mobile();
    }

    private static String hash(String v) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(v.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
}
