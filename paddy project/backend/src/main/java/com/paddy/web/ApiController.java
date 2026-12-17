package com.paddy.web;

import com.paddy.model.Farmer;
import com.paddy.service.*;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final AuthService auth; private final FarmerService farmers; private final BookingService booking;

    public ApiController(AuthService a, FarmerService f, BookingService b) { auth = a; farmers = f; booking = b; }

    @PostMapping("/auth/request-otp")
    public Map<String, Object> requestOtp(@RequestBody Map<String, String> body) {
        String devOtp = auth.requestOtp(body.get("mobile"));
        Map<String, Object> m = new HashMap<>();
        m.put("message", "OTP sent");
        if (devOtp != null) m.put("devOtp", devOtp); // DEV ONLY (app.mock-otp=true)
        return m;
    }

    @PostMapping("/auth/verify-otp")
    public Map<String, Object> verify(@RequestBody Map<String, String> body) {
        String token = auth.verifyOtp(body.get("mobile"), body.get("otp"));
        Farmer f = farmers.getOrCreate(body.get("mobile"));
        return Map.of("token", token, "farmer", FarmerService.view(f));
    }

    @GetMapping("/farmer/me")
    public Map<String, Object> me(@RequestHeader(value = "Authorization", required = false) String h) {
        return FarmerService.view(farmers.getOrCreate(auth.mobileFor(h)));
    }

    @PostMapping(value = "/farmer/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> save(@RequestHeader(value = "Authorization", required = false) String h,
                                    @RequestParam Map<String, String> fields,
                                    @RequestParam(value = "document", required = false) MultipartFile doc) {
        return FarmerService.view(farmers.save(auth.mobileFor(h), fields, doc));
    }

    @GetMapping("/centers")
    public List<Map<String, Object>> centers() { return booking.activeCenters(); }

    @GetMapping("/centers/{id}/slots")
    public List<Map<String, Object>> slots(@PathVariable Long id) { return booking.slotsFor(id); }

    @PostMapping("/bookings")
    public Map<String, Object> book(@RequestHeader(value = "Authorization", required = false) String h,
                                    @RequestBody Map<String, Long> body) {
        Farmer f = farmers.getOrCreate(auth.mobileFor(h));
        return booking.book(f, body.get("slotId"));
    }
}
