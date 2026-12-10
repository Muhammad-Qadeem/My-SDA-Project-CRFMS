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

@Controller @RequestMapping("/staff")
public class StaffController extends BaseController {
  @GetMapping("/dashboard") String dash(Model m){
    var all=bookings.findAllByOrderByIdDesc();
    m.addAttribute("pending",users.findByVerification(Verification.PENDING).size());
    m.addAttribute("toPickup",all.stream().filter(b->b.status==BStatus.CONFIRMED).count());
    m.addAttribute("active",all.stream().filter(b->b.status==BStatus.PICKED_UP).count());
    m.addAttribute("late",all.stream().filter(Booking::late).count());
    m.addAttribute("openComplaints",complaints.findAll().stream().filter(c->c.status.equals("OPEN")).count());
    m.addAttribute("needDriver",all.stream().filter(b->b.status==BStatus.CONFIRMED&&b.withDriver&&b.driver==null).count());
    return "staff/dashboard";
  }
  @GetMapping("/verifications") String ver(Model m){ m.addAttribute("items",users.findByVerification(Verification.PENDING)); return "staff/verifications"; }
  @PostMapping("/verify/{id}") String verify(@PathVariable Long id,@RequestParam String decision,@RequestParam(required=false) String note,RedirectAttributes ra){
    return act(ra,"/staff/verifications",()->{ AppUser u=users.findById(id).orElseThrow();
      boolean ok=decision.equals("approve");
      if(ok && (u.licenseExpiry==null||u.licenseExpiry.isBefore(LocalDate.now())))
        throw new IllegalStateException("License is already expired. Reject the documents with a note.");
      u.verification=ok?Verification.APPROVED:Verification.REJECTED; u.verificationNote=note; users.save(u);
      svc.notify(u,ok?"Your documents were approved. You can now book.":"Your documents were rejected: "+(note==null?"":note)); },"Decision saved.");
  }
  @GetMapping("/customers") String customers(Model m){ m.addAttribute("items",users.findByRole(Role.CUSTOMER)); return "staff/customers"; }
  @PostMapping("/customers/{id}/blacklist") String blacklist(@PathVariable Long id,@RequestParam(required=false) String reason,RedirectAttributes ra){
    return act(ra,"/staff/customers",()->{ AppUser u=users.findById(id).orElseThrow(); u.blacklisted=!u.blacklisted; u.blacklistReason=u.blacklisted?reason:null; users.save(u);
      svc.notify(u,u.blacklisted?"Your account has been blacklisted.":"Your blacklist has been lifted."); },"Updated.");
  }
  @GetMapping("/bookings") String bookingsPage(Model m){ m.addAttribute("items",bookings.findAllByOrderByIdDesc()); m.addAttribute("branches",branches.findAll()); return "staff/bookings"; }
  @PostMapping("/bookings/{id}/assign") String assign(@PathVariable Long id,@RequestParam Long driverId,RedirectAttributes ra){
    return act(ra,"/staff/bookings",()->svc.assignDriver(bookings.findById(id).orElseThrow(),driverId),"Driver assigned.");
  }
  @PostMapping("/bookings/{id}/pickup") String pickup(@PathVariable Long id,@RequestParam double odometer,@RequestParam double fuel,@RequestParam(required=false) String notes,
      @RequestParam(required=false) MultipartFile[] photos,RedirectAttributes ra){
    return act(ra,"/staff/bookings",()->svc.pickup(bookings.findById(id).orElseThrow(),odometer,fuel,files.saveAll(photos),notes),"Pickup recorded. Vehicle is now RENTED.");
  }
  @PostMapping("/bookings/{id}/return") String ret(@PathVariable Long id,@RequestParam double odometer,@RequestParam double fuel,@RequestParam(defaultValue="0") double damage,
      @RequestParam(required=false) String notes,@RequestParam(required=false) Long returnBranchId,RedirectAttributes ra){
    return act(ra,"/staff/bookings",()->svc.returnVehicle(bookings.findById(id).orElseThrow(),odometer,fuel,damage,notes,returnBranchId),"Return processed. Invoice generated.");
  }
  @GetMapping("/complaints") String comp(Model m){ m.addAttribute("items",complaints.findAllByOrderByIdDesc()); m.addAttribute("feedback",feedbacks.findAllByOrderByIdDesc()); return "staff/complaints"; }
  @PostMapping("/complaints/{id}/resolve") String resolve(@PathVariable Long id,@RequestParam String resolution,Principal p,RedirectAttributes ra){
    return act(ra,"/staff/complaints",()->{ Complaint c=complaints.findById(id).orElseThrow(); c.status="RESOLVED"; c.resolution=resolution; c.resolvedBy=me(p).name; complaints.save(c);
      svc.notify(c.customer,"Your complaint was resolved: "+resolution); },"Complaint resolved.");
  }
}
