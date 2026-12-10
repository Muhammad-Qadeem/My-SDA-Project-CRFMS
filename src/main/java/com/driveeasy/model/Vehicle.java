package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity public class Vehicle { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

 @Column(unique=true) public String plate; public String make; public String model; public int modelYear;
 @ManyToOne public Category category; @ManyToOne public Branch branch;
 @Enumerated(EnumType.STRING) public E.Trans transmission; @Enumerated(EnumType.STRING) public E.VStatus status=E.VStatus.AVAILABLE;
 public double dailyRate; public double odometer; public double fuelLevel=100; public String photo;
 public int serviceIntervalKm=5000; public int serviceIntervalDays=180; public double lastServiceKm; public LocalDate lastServiceDate=LocalDate.now();
 public boolean removed; public boolean dueNotified;
 public String label(){ return make+" "+model+" ("+plate+")"; }
 public double kmToService(){ return serviceIntervalKm-(odometer-lastServiceKm); }
 public boolean serviceDue(){ return kmToService()<=0 || !lastServiceDate.plusDays(serviceIntervalDays).isAfter(LocalDate.now()); }
 public boolean serviceSoon(){ return kmToService()<=500 || !lastServiceDate.plusDays(serviceIntervalDays-14).isAfter(LocalDate.now()); }
}
