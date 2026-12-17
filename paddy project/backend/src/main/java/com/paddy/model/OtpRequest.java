package com.paddy.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name = "otp_requests")
public class OtpRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String mobile;
    @Column(name = "otp_hash") public String otpHash;
    @Column(name = "expires_at") public LocalDateTime expiresAt;
    public int attempts;
    public boolean used;
    @Column(name = "created_at") public LocalDateTime createdAt;
}
