package com.paddy.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity @Table(name = "procurement_centers")
public class Center {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String name;
    public String location;
    @Column(name = "start_date") public LocalDate startDate;
    @Column(name = "end_date") public LocalDate endDate;
    public boolean active;
}
