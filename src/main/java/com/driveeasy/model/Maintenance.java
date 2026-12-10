package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity public class Maintenance { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

 @ManyToOne public Vehicle vehicle; public String description; public LocalDate scheduledDate; public String status="SCHEDULED";
 public double odometerAtService; public double cost; public LocalDate completedDate; public String notes; }
