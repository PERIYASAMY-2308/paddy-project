package com.paddy.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity @Table(name = "time_slots")
public class TimeSlot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "center_id") public Center center;
    @Column(name = "slot_date") public LocalDate slotDate;
    @Column(name = "start_time") public LocalTime startTime;
    @Column(name = "end_time") public LocalTime endTime;
    public int capacity;
    public int booked;
    @Version public int version;

    public int remaining() { return Math.max(0, capacity - booked); }
}
