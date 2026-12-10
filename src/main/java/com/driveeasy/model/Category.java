package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity public class Category { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String name; public double baseDailyRate; public double driverDailyRate; public double lateFinePerHour; public double extraKmRate; public int includedKmPerDay; public double depositAmount; }
