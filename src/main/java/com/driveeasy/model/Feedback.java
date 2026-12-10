package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity public class Feedback { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

 @ManyToOne public Booking booking; @ManyToOne public AppUser customer; public int rating; public String remarks; public LocalDateTime createdAt=LocalDateTime.now(); }
