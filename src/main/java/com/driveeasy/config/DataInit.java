package com.driveeasy.config;
import com.driveeasy.model.*;
import com.driveeasy.repo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.time.*;

@Component
public class DataInit implements CommandLineRunner {
  @Autowired UserRepo users; @Autowired BranchRepo branches; @Autowired CategoryRepo cats; @Autowired VehicleRepo vehicles;
  @Autowired BookingRepo bookings; @Autowired MaintRepo maint; @Autowired PasswordEncoder pe;

  Branch br(String n,String c,String a){ Branch b=new Branch(); b.name=n; b.city=c; b.address=a; return branches.save(b); }
  Category cat(String n,double r,double d,double lf,double ek,int km,double dep){ Category c=new Category(); c.name=n; c.baseDailyRate=r; c.driverDailyRate=d; c.lateFinePerHour=lf; c.extraKmRate=ek; c.includedKmPerDay=km; c.depositAmount=dep; return cats.save(c); }
  AppUser user(String n,String e,E.Role r,Branch b){ AppUser u=new AppUser(); u.name=n; u.email=e; u.password=pe.encode("password123"); u.role=r; u.branch=b; u.phone="0300-0000000"; return users.save(u); }
  Vehicle car(String plate,String mk,String md,int y,Category c,Branch b,E.Trans t,double rate,double odo){ Vehicle v=new Vehicle(); v.plate=plate; v.make=mk; v.model=md; v.modelYear=y; v.category=c; v.branch=b; v.transmission=t; v.dailyRate=rate; v.odometer=odo; v.lastServiceKm=odo-2000; return vehicles.save(v); }

  @Override public void run(String... args){
    if(users.count()>0) return;
    Branch pw=br("Peshawar Saddar","Peshawar","Saddar Road"), isb=br("Islamabad Blue Area","Islamabad","Blue Area"), lhr=br("Lahore Gulberg","Lahore","Gulberg III");
    Category eco=cat("Economy",6000,3000,500,25,200,20000), sed=cat("Sedan",9000,3500,800,35,250,30000), suv=cat("SUV",15000,4000,1200,50,250,50000), lux=cat("Luxury",30000,5000,2500,90,200,100000);
    user("Admin","admin@driveeasy.pk",E.Role.ADMIN,pw);
    user("Sana Staff","staff@driveeasy.pk",E.Role.STAFF,pw);
    user("Farooq Fleet","fleet@driveeasy.pk",E.Role.FLEET,pw);
    user("Driver Gul","driver1@driveeasy.pk",E.Role.DRIVER,pw);
    user("Driver Hamid","driver2@driveeasy.pk",E.Role.DRIVER,isb);
    AppUser cu=user("Ali Customer","customer@driveeasy.pk",E.Role.CUSTOMER,null);
    cu.dob=LocalDate.of(1995,5,10); cu.cnic="17301-1234567-1"; cu.licenseExpiry=LocalDate.now().plusYears(3); cu.verification=E.Verification.APPROVED; users.save(cu);
    AppUser yg=user("Young Customer (under 21)","young@driveeasy.pk",E.Role.CUSTOMER,null);
    yg.dob=LocalDate.now().minusYears(19); yg.cnic="17301-7654321-9"; yg.licenseExpiry=LocalDate.now().plusYears(2); yg.verification=E.Verification.APPROVED; users.save(yg);
    AppUser nw=user("New Customer (unverified)","new@driveeasy.pk",E.Role.CUSTOMER,null);
    nw.dob=LocalDate.of(1998,1,1); users.save(nw);
    Vehicle a=car("PSH-101","Suzuki","Alto",2023,eco,pw,E.Trans.MANUAL,5500,21000);
    car("PSH-102","Suzuki","Cultus",2022,eco,pw,E.Trans.MANUAL,6000,33000);
    Vehicle c=car("PSH-201","Toyota","Corolla",2023,sed,pw,E.Trans.AUTOMATIC,9500,15000);
    car("ISB-301","Honda","Civic",2023,sed,isb,E.Trans.AUTOMATIC,10500,12000);
    car("ISB-401","Toyota","Fortuner",2022,suv,isb,E.Trans.AUTOMATIC,16000,40000);
    car("LHR-402","Kia","Sportage",2023,suv,lhr,E.Trans.AUTOMATIC,15000,18000);
    car("LHR-501","Mercedes","E-Class",2022,lux,lhr,E.Trans.AUTOMATIC,32000,26000);
    Vehicle due=car("LHR-103","Toyota","Yaris",2021,eco,lhr,E.Trans.MANUAL,6500,62000); due.lastServiceKm=55000; vehicles.save(due);
    Vehicle mt=car("PSH-202","Toyota","Prado",2021,suv,pw,E.Trans.AUTOMATIC,17000,71000); mt.status=E.VStatus.UNDER_MAINTENANCE; vehicles.save(mt);
    Maintenance m=new Maintenance(); m.vehicle=mt; m.description="Engine service and brake pads"; m.scheduledDate=LocalDate.now(); m.status="IN_PROGRESS"; maint.save(m);
    Maintenance h=new Maintenance(); h.vehicle=a; h.description="Oil change"; h.scheduledDate=LocalDate.now().minusDays(90); h.completedDate=h.scheduledDate; h.status="DONE"; h.cost=6500; h.odometerAtService=19000; maint.save(h);
    for(int i=0;i<4;i++){ Vehicle v=i%2==0?c:a; Booking b=new Booking(); b.customer=cu; b.vehicle=v; b.pickupBranch=v.branch; b.returnBranch=v.branch;
      b.startAt=LocalDateTime.now().minusDays(20-i*4); b.endAt=b.startAt.plusDays(3); b.status=E.BStatus.COMPLETED; b.days=3; b.rent=3*v.dailyRate; b.total=b.rent; b.deposit=v.category.depositAmount; b.refund=b.deposit-b.total>0?b.deposit-b.total:0; b.amountDue=Math.max(0,b.total-b.deposit); b.agreementAccepted=true; b.rated=false; b.paymentRef="SIM-SEED"+i; bookings.save(b); }
  }
}
