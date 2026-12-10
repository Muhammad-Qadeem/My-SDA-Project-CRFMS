package com.driveeasy.service;
import com.driveeasy.model.*;
import com.driveeasy.repo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Component
public class Reminders {
  @Autowired BookingRepo bookings; @Autowired VehicleRepo vehicles; @Autowired RentalService s;
  @Scheduled(fixedRate=60000) @Transactional
  public void run(){
    LocalDateTime now=LocalDateTime.now();
    for(Booking b: bookings.findByStatus(E.BStatus.CONFIRMED))
      if(!b.pickupReminded && b.startAt.isBefore(now.plusHours(24))){ b.pickupReminded=true; bookings.save(b);
        s.notify(b.customer,"Pickup reminder: booking #"+b.id+" starts "+b.startAt.toLocalDate()+" "+b.startAt.toLocalTime()+" at "+b.pickupBranch.name+"."); }
    for(Booking b: bookings.findByStatus(E.BStatus.PICKED_UP)){
      if(!b.returnReminded && b.endAt.isAfter(now) && b.endAt.isBefore(now.plusHours(3))){ b.returnReminded=true; bookings.save(b);
        s.notify(b.customer,"Return reminder: booking #"+b.id+" is due at "+b.endAt.toLocalTime()+". Late fine applies per hour."); }
      if(!b.lateNotified && b.endAt.isBefore(now)){ b.lateNotified=true; bookings.save(b);
        s.notify(b.customer,"Booking #"+b.id+" is LATE. Late fines are accruing hourly.");
        s.notifyRole(E.Role.STAFF,"Late return: booking #"+b.id+" ("+b.vehicle.label()+", "+b.customer.name+")");
        s.notifyRole(E.Role.FLEET,"Late return: booking #"+b.id+" ("+b.vehicle.label()+")"); }
    }
    vehicles.findByRemovedFalse().forEach(s::checkDue);
  }
}
