package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity public class Complaint { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

 @ManyToOne public AppUser customer; @ManyToOne public Booking booking; @Column(length=2000) public String body;
 public String status="OPEN"; @Column(length=2000) public String resolution; public String resolvedBy; public LocalDateTime createdAt=LocalDateTime.now(); }
