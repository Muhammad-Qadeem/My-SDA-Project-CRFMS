package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity @Table(name="users") public class AppUser { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

 public String name; @Column(unique=true) public String email; public String password; public String phone;
 @Enumerated(EnumType.STRING) public E.Role role; public boolean active=true;
 public LocalDate dob; public String cnic; public String cnicPath; public String licensePath; public LocalDate licenseExpiry;
 @Enumerated(EnumType.STRING) public E.Verification verification=E.Verification.NONE; public String verificationNote;
 public boolean blacklisted; public String blacklistReason; public boolean driverAvailable=true;
 @ManyToOne public Branch branch;
 public int age(){ return dob==null?0:Period.between(dob,LocalDate.now()).getYears(); }
}
