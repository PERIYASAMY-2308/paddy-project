package com.paddy.service;

import com.paddy.model.Farmer;
import com.paddy.repo.FarmerRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class FarmerService {
    private static final Set<String> ALLOWED = Set.of("application/pdf", "image/jpeg", "image/png");
    private final FarmerRepo repo;
    private final Path uploadDir;

    public FarmerService(FarmerRepo repo, @Value("${app.upload-dir}") String dir) {
        this.repo = repo; this.uploadDir = Paths.get(dir).toAbsolutePath();
    }

    public Farmer getOrCreate(String mobile) {
        return repo.findByMobile(mobile).orElseGet(() -> {
            Farmer f = new Farmer();
            f.mobile = mobile; f.createdAt = f.updatedAt = LocalDateTime.now();
            return repo.save(f);
        });
    }

    public Farmer save(String mobile, Map<String, String> in, MultipartFile doc) {
        Map<String, String> errors = new LinkedHashMap<>();
        String name = req(in, "fullName", "[\\p{L} .'-]{2,100}", "Enter a valid full name", errors);
        String state = req(in, "state", ".{2,60}", "Select a state", errors);
        String district = req(in, "district", ".{2,60}", "Enter district", errors);
        String village = req(in, "village", ".{2,80}", "Enter village", errors);
        String address = req(in, "address", "[\\s\\S]{5,255}", "Enter address (5-255 characters)", errors);
        String govId = req(in, "farmerGovId", "[A-Za-z0-9/-]{4,30}", "Enter a valid farmer ID", errors);
        String holder = req(in, "bankHolderName", "[\\p{L} .'-]{2,100}", "Enter account holder name", errors);
        String acc = req(in, "bankAccountNo", "\\d{9,18}", "Account number must be 9-18 digits", errors);
        String ifsc = req(in, "ifsc", "[A-Z]{4}0[A-Z0-9]{6}", "Enter a valid IFSC (e.g. SBIN0001234)", errors);
        if (doc != null && !doc.isEmpty()) {
            if (!ALLOWED.contains(doc.getContentType())) errors.put("document", "Only PDF, JPG or PNG allowed");
            else if (doc.getSize() > 5 * 1024 * 1024) errors.put("document", "File must be under 5 MB");
        }
        if (!errors.isEmpty()) throw new ValidationException(errors);

        Farmer f = getOrCreate(mobile);
        f.fullName = name; f.state = state; f.district = district; f.village = village; f.address = address;
        f.farmerGovId = govId.toUpperCase(); f.bankHolderName = holder; f.ifsc = ifsc;
        if (!acc.startsWith("XXXX")) f.bankAccountNo = acc;
        if (doc != null && !doc.isEmpty()) f.documentPath = store(doc);
        f.updatedAt = LocalDateTime.now();
        return repo.save(f);
    }

    private String req(Map<String, String> in, String key, String regex, String msg, Map<String, String> errors) {
        String v = Optional.ofNullable(in.get(key)).map(String::trim).orElse("");
        if (key.equals("ifsc")) v = v.toUpperCase();
        if (!v.matches(regex)) errors.put(key, msg);
        return v;
    }

    private String store(MultipartFile doc) {
        try {
            Files.createDirectories(uploadDir);
            String ext = switch (doc.getContentType()) { case "application/pdf" -> ".pdf"; case "image/png" -> ".png"; default -> ".jpg"; };
            Path target = uploadDir.resolve(UUID.randomUUID() + ext);
            doc.transferTo(target);
            return target.getFileName().toString();
        } catch (Exception e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save document");
        }
    }

    /** Safe view: bank account masked, document path hidden. */
    public static Map<String, Object> view(Farmer f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("mobile", f.mobile); m.put("fullName", f.fullName); m.put("state", f.state);
        m.put("district", f.district); m.put("village", f.village); m.put("address", f.address);
        m.put("farmerGovId", f.farmerGovId); m.put("bankHolderName", f.bankHolderName);
        m.put("bankAccountMasked", f.bankAccountNo == null ? null : "XXXX" + f.bankAccountNo.substring(f.bankAccountNo.length() - 4));
        m.put("ifsc", f.ifsc); m.put("hasDocument", f.documentPath != null); m.put("complete", f.isComplete());
        return m;
    }

    public static class ValidationException extends RuntimeException {
        public final Map<String, String> errors;
        public ValidationException(Map<String, String> e) { super("Validation failed"); errors = e; }
    }
}
