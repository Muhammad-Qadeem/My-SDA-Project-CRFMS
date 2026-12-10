package com.driveeasy.web;
import com.driveeasy.model.*;
import com.driveeasy.model.E.*;
import com.driveeasy.repo.*;
import com.driveeasy.service.*;
import com.driveeasy.config.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import java.security.Principal;
import java.time.*;
import java.util.*;
import java.util.stream.*;

@Controller @RequestMapping("/driver")
public class DriverController extends BaseController {
  static final List<String> FLOW=List.of("ASSIGNED","EN_ROUTE","ARRIVED","TRIP_STARTED","TRIP_COMPLETED");
  @GetMapping("/dashboard") String dash(Principal p,Model m){ AppUser d=me(p); m.addAttribute("u",d); m.addAttribute("trips",bookings.findByDriverIdOrderByStartAtDesc(d.id)); return "driver/dashboard"; }
  @PostMapping("/availability") String avail(Principal p,RedirectAttributes ra){ return act(ra,"/driver/dashboard",()->{ AppUser d=me(p); d.driverAvailable=!d.driverAvailable; users.save(d); },"Availability updated."); }
  @PostMapping("/trips/{id}/status") String status(@PathVariable Long id,@RequestParam String status,Principal p,RedirectAttributes ra){
    return act(ra,"/driver/dashboard",()->{ Booking b=bookings.findById(id).orElseThrow();
      if(b.driver==null||!b.driver.email.equals(p.getName())) throw new IllegalStateException("Not your trip.");
      if(b.status==BStatus.CANCELLED) throw new IllegalStateException("Trip cancelled.");
      int cur=FLOW.indexOf(b.tripStatus), nx=FLOW.indexOf(status);
      if(nx!=cur+1) throw new IllegalStateException("Invalid status step.");
      if(status.equals("TRIP_STARTED")&&b.status!=BStatus.PICKED_UP) throw new IllegalStateException("Vehicle has not been picked up yet.");
      b.tripStatus=status; bookings.save(b); svc.notify(b.customer,"Driver update for booking #"+b.id+": "+status.replace('_',' ')); },"Status updated.");
  }
}
