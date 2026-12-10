package com.driveeasy.service;
import com.driveeasy.model.*;
import com.driveeasy.repo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import static com.driveeasy.model.E.*;

@Service @Transactional
public class RentalService {
  @Autowired UserRepo users; @Autowired BookingRepo bookings; @Autowired VehicleRepo vehicles;
  @Autowired BranchRepo branches; @Autowired NotifRepo notifs; @Autowired MaintRepo maint;
  public static final List<BStatus> ACTIVE = List.of(BStatus.CONFIRMED, BStatus.PICKED_UP);
  public static final double FUEL_RATE_PER_PERCENT = 10, DIFF_BRANCH_FEE = 1500;

  public void notify(AppUser u, String msg){ if(u==null) return; Notification n=new Notification(); n.user=u; n.message=msg; notifs.save(n); }
  public void notifyRole(Role r, String msg){ users.findByRole(r).forEach(u->notify(u,msg)); }
  static double r2(double d){ return Math.round(d*100.0)/100.0; }

  public String eligibility(AppUser c, boolean withDriver, LocalDateTime s, LocalDateTime e){
    if(c.blacklisted) return "Your account is blacklisted. Contact a branch.";
    if(c.verification!=Verification.APPROVED) return "Your CNIC and license must be approved by branch staff before booking.";
    if(!withDriver){
      if(c.age()<21) return "Customers under 21 cannot rent self-drive. Choose a car with a driver.";
      if(c.licenseExpiry==null || c.licenseExpiry.isBefore(e.toLocalDate())) return "Your driving license is expired or expires before the return date. Self-drive is not allowed.";
    }
    return null;
  }

  public List<Vehicle> search(String city, Long branchId, LocalDateTime s, LocalDateTime e, Long catId, Double maxPrice, Trans t){
    return vehicles.findByRemovedFalse().stream()
      .filter(v->v.status!=VStatus.UNDER_MAINTENANCE)
      .filter(v->city==null||city.isBlank()||v.branch.city.equalsIgnoreCase(city))
      .filter(v->branchId==null||v.branch.id.equals(branchId))
      .filter(v->catId==null||v.category.id.equals(catId))
      .filter(v->maxPrice==null||v.dailyRate<=maxPrice)
      .filter(v->t==null||v.transmission==t)
      .filter(v->s==null||e==null||bookings.overlaps(v.id,s,e,ACTIVE)==0)
      .toList();
  }

  public int daysFor(LocalDateTime s, LocalDateTime e){ return Math.max(1,(int)Math.ceil(Duration.between(s,e).toMinutes()/1440.0)); }

  public Map<String,Object> quote(Long vid, LocalDateTime s, LocalDateTime e, boolean withDriver, Long returnBranchId){
    Vehicle v=vehicles.findById(vid).orElseThrow();
    Map<String,Object> m=new LinkedHashMap<>();
    if(s==null||e==null||!e.isAfter(s)){ m.put("available",false); m.put("message","Choose valid dates"); return m; }
    boolean free=v.status!=VStatus.UNDER_MAINTENANCE && !v.removed && bookings.overlaps(vid,s,e,ACTIVE)==0;
    int d=daysFor(s,e);
    double fee=(returnBranchId!=null && !returnBranchId.equals(v.branch.id))?DIFF_BRANCH_FEE:0;
    m.put("available",free); m.put("message",free?"Available for your dates":"Not available for these dates");
    m.put("days",d); m.put("rent",d*v.dailyRate); m.put("driver",withDriver?d*v.category.driverDailyRate:0);
    m.put("branchFee",fee); m.put("deposit",v.category.depositAmount);
    return m;
  }

  public Booking book(AppUser c, Long vid, LocalDateTime s, LocalDateTime e, boolean withDriver, Long returnBranchId, String card){
    if(s==null||e==null||!e.isAfter(s)) throw new IllegalArgumentException("Return time must be after pickup time.");
    if(s.isBefore(LocalDateTime.now().minusMinutes(10))) throw new IllegalArgumentException("Pickup time is in the past.");
    if(card==null||!card.replaceAll("\\s","").matches("\\d{16}")) throw new IllegalArgumentException("Enter a 16-digit card number (simulated payment).");
    Vehicle v=vehicles.lock(vid).orElseThrow(()->new IllegalArgumentException("Vehicle not found"));
    if(v.removed) throw new IllegalArgumentException("Vehicle no longer in fleet.");
    if(v.status==VStatus.UNDER_MAINTENANCE) throw new IllegalArgumentException("Vehicle is under maintenance and cannot be booked.");
    String err=eligibility(c,withDriver,s,e); if(err!=null) throw new IllegalArgumentException(err);
    if(bookings.overlaps(vid,s,e,ACTIVE)>0) throw new IllegalArgumentException("This vehicle was just booked for overlapping dates. Pick other dates or a different car.");
    Booking b=new Booking(); b.customer=c; b.vehicle=v; b.startAt=s; b.endAt=e; b.withDriver=withDriver;
    b.pickupBranch=v.branch; b.returnBranch=returnBranchId==null?v.branch:branches.findById(returnBranchId).orElse(v.branch);
    b.branchFee=b.returnBranch.id.equals(v.branch.id)?0:DIFF_BRANCH_FEE;
    b.deposit=v.category.depositAmount; b.paymentRef="SIM-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();
    b.days=daysFor(s,e); b.status=BStatus.CONFIRMED;
    bookings.saveAndFlush(b); refreshStatus(v);
    notify(c,"Booking #"+b.id+" confirmed: "+v.label()+". Deposit Rs "+(long)b.deposit+" paid (ref "+b.paymentRef+").");
    notifyRole(Role.STAFF,"New booking #"+b.id+" at "+b.pickupBranch.name+(withDriver?" (needs driver)":""));
    return b;
  }

  public void cancel(Booking b){
    if(b.status!=BStatus.CONFIRMED) throw new IllegalStateException("Only confirmed bookings can be cancelled.");
    boolean late=Duration.between(LocalDateTime.now(),b.startAt).toHours()<24;
    b.cancelFee=late?r2(b.deposit*0.2):0; b.refund=b.deposit-b.cancelFee; b.status=BStatus.CANCELLED;
    bookings.saveAndFlush(b); refreshStatus(b.vehicle);
    notify(b.customer,"Booking #"+b.id+" cancelled. Deposit refund Rs "+(long)b.refund+(late?" (20% fee: cancelled within 24h).":"."));
    if(b.driver!=null) notify(b.driver,"Trip for booking #"+b.id+" was cancelled.");
  }

  public void refreshStatus(Vehicle v){
    if(v.status==VStatus.UNDER_MAINTENANCE) return;
    boolean rented=bookings.existsByVehicleIdAndStatus(v.id,BStatus.PICKED_UP);
    boolean booked=bookings.existsByVehicleIdAndStatus(v.id,BStatus.CONFIRMED);
    v.status=rented?VStatus.RENTED:booked?VStatus.BOOKED:VStatus.AVAILABLE; vehicles.save(v);
  }

  public List<AppUser> availableDrivers(Booking b){
    return users.findByRole(Role.DRIVER).stream().filter(d->d.active&&d.driverAvailable)
      .filter(d->bookings.driverOverlaps(d.id,b.startAt,b.endAt,ACTIVE)==0).toList();
  }

  public void assignDriver(Booking b, Long driverId){
    if(!b.withDriver) throw new IllegalStateException("This is a self-drive booking.");
    if(b.status!=BStatus.CONFIRMED) throw new IllegalStateException("Booking is not awaiting pickup.");
    AppUser d=users.findById(driverId).orElseThrow();
    if(!availableDrivers(b).contains(d)) throw new IllegalStateException("Driver is not available for these dates.");
    b.driver=d; b.tripStatus="ASSIGNED"; bookings.save(b);
    notify(d,"New trip: booking #"+b.id+" "+b.vehicle.label()+" from "+b.startAt.toLocalDate()+" at "+b.pickupBranch.name);
    notify(b.customer,"Driver "+d.name+" assigned to booking #"+b.id+".");
  }

  public void pickup(Booking b, double odo, double fuel, String photos, String notes){
    if(b.status!=BStatus.CONFIRMED) throw new IllegalStateException("Booking is not ready for pickup.");
    if(!b.agreementAccepted) throw new IllegalStateException("Customer must accept the digital agreement first.");
    if(b.withDriver && b.driver==null) throw new IllegalStateException("Assign a driver before pickup.");
    if(b.customer.blacklisted) throw new IllegalStateException("Customer is blacklisted.");
    if(b.vehicle.status==VStatus.UNDER_MAINTENANCE) throw new IllegalStateException("Vehicle is under maintenance.");
    if(fuel<0||fuel>100) throw new IllegalArgumentException("Fuel level must be 0-100%.");
    b.pickupOdo=odo; b.pickupFuel=fuel; b.pickupPhotos=photos; b.pickupNotes=notes; b.pickupAt=LocalDateTime.now(); b.status=BStatus.PICKED_UP;
    Vehicle v=b.vehicle; v.odometer=odo; v.fuelLevel=fuel; bookings.saveAndFlush(b); refreshStatus(v);
    notify(b.customer,"Vehicle handed over for booking #"+b.id+". Return by "+b.endAt.toLocalDate()+" "+b.endAt.toLocalTime()+".");
  }

  public void returnVehicle(Booking b, double odo, double fuel, double damage, String notes, Long returnBranchId){
    if(b.status!=BStatus.PICKED_UP) throw new IllegalStateException("Vehicle is not currently rented.");
    if(odo<b.pickupOdo) throw new IllegalArgumentException("Return odometer cannot be lower than pickup odometer.");
    if(fuel<0||fuel>100||damage<0) throw new IllegalArgumentException("Invalid fuel or damage value.");
    Vehicle v=b.vehicle; Category c=v.category; LocalDateTime now=LocalDateTime.now();
    b.returnedAt=now; b.returnOdo=odo; b.returnFuel=fuel; b.returnNotes=notes;
    if(returnBranchId!=null) b.returnBranch=branches.findById(returnBranchId).orElse(b.returnBranch);
    b.branchFee=b.returnBranch.id.equals(b.pickupBranch.id)?0:DIFF_BRANCH_FEE;
    b.days=daysFor(b.startAt,b.endAt);
    b.rent=r2(b.days*v.dailyRate);
    b.driverCharge=b.withDriver?r2(b.days*c.driverDailyRate):0;
    long lateMin=Duration.between(b.endAt,now).toMinutes();
    b.lateHours=lateMin>0?(int)Math.ceil(lateMin/60.0):0; b.lateFine=r2(b.lateHours*c.lateFinePerHour);
    b.fuelCharge=r2(Math.max(0,b.pickupFuel-fuel)*FUEL_RATE_PER_PERCENT);
    b.kmDriven=odo-b.pickupOdo; b.extraKm=Math.max(0,b.kmDriven-c.includedKmPerDay*(double)b.days); b.mileageCharge=r2(b.extraKm*c.extraKmRate);
    b.damageCharge=r2(damage);
    b.total=r2(b.rent+b.driverCharge+b.lateFine+b.fuelCharge+b.mileageCharge+b.damageCharge+b.branchFee);
    b.refund=r2(Math.max(0,b.deposit-b.total)); b.amountDue=r2(Math.max(0,b.total-b.deposit));
    b.status=BStatus.COMPLETED; if(b.driver!=null) b.tripStatus="TRIP_COMPLETED";
    v.odometer=odo; v.fuelLevel=fuel; v.branch=b.returnBranch;
    bookings.saveAndFlush(b); refreshStatus(v); checkDue(v);
    notify(b.customer,"Booking #"+b.id+" returned. Total Rs "+(long)b.total+"; deposit refund Rs "+(long)b.refund+(b.amountDue>0?"; balance due Rs "+(long)b.amountDue:"")+". Invoice is ready.");
  }

  public void checkDue(Vehicle v){
    if(v.serviceDue() && !v.dueNotified){ v.dueNotified=true; vehicles.save(v);
      String m="Service due: "+v.label()+" ("+(long)v.kmToService()+" km left / date "+v.lastServiceDate.plusDays(v.serviceIntervalDays)+")";
      notifyRole(Role.FLEET,m); notifyRole(Role.ADMIN,m); }
  }

  public Maintenance scheduleService(Long vid, String desc, LocalDate date){
    Maintenance m=new Maintenance(); m.vehicle=vehicles.findById(vid).orElseThrow(); m.description=desc; m.scheduledDate=date; return maint.save(m);
  }
  public void startService(Long id){
    Maintenance m=maint.findById(id).orElseThrow(); Vehicle v=m.vehicle;
    if(v.status==VStatus.RENTED) throw new IllegalStateException("Vehicle is currently rented.");
    if(bookings.existsByVehicleIdAndStatus(v.id,BStatus.CONFIRMED)) throw new IllegalStateException("Vehicle has upcoming confirmed bookings; cancel or reassign them first.");
    m.status="IN_PROGRESS"; v.status=VStatus.UNDER_MAINTENANCE; vehicles.save(v); maint.save(m);
  }
  public void completeService(Long id, double cost, String notes){
    Maintenance m=maint.findById(id).orElseThrow(); Vehicle v=m.vehicle;
    if(!"IN_PROGRESS".equals(m.status)) throw new IllegalStateException("Start the service first.");
    m.status="DONE"; m.cost=cost; m.notes=notes; m.completedDate=LocalDate.now(); m.odometerAtService=v.odometer;
    v.lastServiceKm=v.odometer; v.lastServiceDate=LocalDate.now(); v.dueNotified=false; v.status=VStatus.AVAILABLE;
    maint.save(m); vehicles.save(v); refreshStatus(v);
  }
}
