package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity public class Booking { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

 @ManyToOne public AppUser customer; @ManyToOne public Vehicle vehicle; @ManyToOne public AppUser driver;
 @ManyToOne public Branch pickupBranch; @ManyToOne public Branch returnBranch;
 public LocalDateTime startAt; public LocalDateTime endAt; public boolean withDriver;
 @Enumerated(EnumType.STRING) public E.BStatus status=E.BStatus.CONFIRMED;
 public String tripStatus; public double deposit; public String paymentRef; public double branchFee; public double cancelFee;
 public LocalDateTime createdAt=LocalDateTime.now();
 public boolean agreementAccepted; public LocalDateTime agreementAt;
 public LocalDateTime pickupAt; public double pickupOdo; public double pickupFuel; public String pickupPhotos; public String pickupNotes;
 public LocalDateTime returnedAt; public double returnOdo; public double returnFuel; public String returnNotes;
 public int days; public double kmDriven; public double extraKm; public int lateHours;
 public double rent; public double driverCharge; public double lateFine; public double fuelCharge; public double mileageCharge; public double damageCharge;
 public double total; public double refund; public double amountDue;
 public boolean pickupReminded; public boolean returnReminded; public boolean lateNotified; public boolean rated;
 public boolean late(){ return status==E.BStatus.PICKED_UP && endAt.isBefore(LocalDateTime.now()); }
}
