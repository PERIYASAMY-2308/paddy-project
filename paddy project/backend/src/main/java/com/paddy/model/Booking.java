package com.paddy.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name = "bookings")
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(name = "token_id") public String tokenId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "farmer_id") public Farmer farmer;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "slot_id") public TimeSlot slot;
    public String status;
    @Column(name = "created_at") public LocalDateTime createdAt;
}
