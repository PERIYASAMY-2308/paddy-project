package com.paddy.service;

import com.paddy.model.*;
import com.paddy.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BookingService {
    private static final String ALPHA = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RNG = new SecureRandom();
    private final CenterRepo centers; private final SlotRepo slots; private final BookingRepo bookings; private final SmsService sms;

    public BookingService(CenterRepo c, SlotRepo s, BookingRepo b, SmsService sms) {
        centers = c; slots = s; bookings = b; this.sms = sms;
    }

    public List<Map<String, Object>> activeCenters() {
        return centers.findByActiveTrueOrderByName().stream().map(c -> Map.<String, Object>of(
            "id", c.id, "name", c.name, "location", c.location,
            "startDate", c.startDate.toString(), "endDate", c.endDate.toString())).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> slotsFor(Long centerId) {
        Center c = centers.findById(centerId).filter(x -> x.active)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Center not found"));
        LocalDate from = LocalDate.now().isAfter(c.startDate) ? LocalDate.now() : c.startDate;
        return slots.findUpcoming(centerId, from).stream()
            .filter(s -> !s.slotDate.isAfter(c.endDate)).map(BookingService::slotView).toList();
    }

    static Map<String, Object> slotView(TimeSlot s) {
        return Map.of("id", s.id, "date", s.slotDate.toString(), "start", s.startTime.toString(),
            "end", s.endTime.toString(), "capacity", s.capacity, "remaining", s.remaining());
    }

    /** Capacity check + booking in one transaction with a row lock, so two farmers can't take the last place. */
    @Transactional
    public Map<String, Object> book(Farmer farmer, Long slotId) {
        if (!farmer.isComplete()) throw new ApiException(HttpStatus.BAD_REQUEST, "Complete your registration first");
        TimeSlot s = slots.lockById(slotId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Slot not found"));
        if (s.slotDate.isBefore(LocalDate.now())) throw new ApiException(HttpStatus.BAD_REQUEST, "This slot is in the past");
        if (bookings.existsByFarmerIdAndSlotSlotDateGreaterThanEqualAndStatus(farmer.id, LocalDate.now(), "CONFIRMED"))
            throw new ApiException(HttpStatus.CONFLICT, "You already have an upcoming booking");
        if (s.remaining() <= 0) {
            List<Map<String, Object>> alts = slots.findUpcoming(s.center.id, LocalDate.now()).stream()
                .filter(x -> x.remaining() > 0).limit(6).map(BookingService::slotView).toList();
            throw new SlotFullException(alts);
        }
        s.booked++;
        Booking b = new Booking();
        b.farmer = farmer; b.slot = s; b.status = "CONFIRMED"; b.createdAt = LocalDateTime.now();
        do { b.tokenId = newToken(); } while (bookings.existsByTokenId(b.tokenId));
        bookings.save(b);
        sms.send(farmer.mobile, "Paddy booking confirmed. Token " + b.tokenId + " at " + s.center.name
            + " on " + s.slotDate + " " + s.startTime + "-" + s.endTime);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tokenId", b.tokenId); m.put("status", b.status); m.put("farmerName", farmer.fullName);
        m.put("mobile", farmer.mobile); m.put("center", s.center.name); m.put("location", s.center.location);
        m.put("date", s.slotDate.toString()); m.put("start", s.startTime.toString()); m.put("end", s.endTime.toString());
        m.put("qrPayload", "PADDY|" + b.tokenId + "|" + s.center.id + "|" + s.slotDate + "|" + s.startTime);
        return m;
    }

    private static String newToken() {
        StringBuilder sb = new StringBuilder("PDY-");
        for (int i = 0; i < 8; i++) sb.append(ALPHA.charAt(RNG.nextInt(ALPHA.length())));
        return sb.toString();
    }

    public static class SlotFullException extends RuntimeException {
        public final List<Map<String, Object>> alternatives;
        public SlotFullException(List<Map<String, Object>> a) { super("Slot full"); alternatives = a; }
    }
}
