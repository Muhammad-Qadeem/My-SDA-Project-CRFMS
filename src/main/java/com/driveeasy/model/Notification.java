package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity public class Notification { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

 @ManyToOne public AppUser user; public String message; public LocalDateTime createdAt=LocalDateTime.now(); public boolean seen; }
