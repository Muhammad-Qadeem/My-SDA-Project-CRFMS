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

@Controller @RequestMapping("/customer")
public class CustomerController extends BaseController {
  @GetMapping("/dashboard") String dash(Principal p,Model m){
    AppUser u=me(p); var mine=bookings.findByCustomerIdOrderByIdDesc(u.id);
    m.addAttribute("u",u); m.addAttribute("bookings",mine);
    m.addAttribute("active",mine.stream().filter(b->b.status==BStatus.CONFIRMED||b.status==BStatus.PICKED_UP).toList());
    return "customer/dashboard";
  }
  @GetMapping("/search") String search(@RequestParam(required=false) String city,@RequestParam(required=false) Long branchId,
      @RequestParam(required=false) @DateTimeFormat(pattern=DT) LocalDateTime startAt,@RequestParam(required=false) @DateTimeFormat(pattern=DT) LocalDateTime endAt,
      @RequestParam(required=false) Long categoryId,@RequestParam(required=false) Double maxPrice,@RequestParam(required=false) Trans transmission,Model m){
    m.addAttribute("results",svc.search(city,branchId,startAt,endAt,categoryId,maxPrice,transmission));
    m.addAttribute("branches",branches.findAll()); m.addAttribute("cats",cats.findAll());
    m.addAttribute("cities",branches.findAll().stream().map(b->b.city).distinct().toList());
    m.addAttribute("startAt",startAt==null?"":startAt.toString().substring(0,16)); m.addAttribute("endAt",endAt==null?"":endAt.toString().substring(0,16));
    m.addAttribute("q",Map.of("city",city==null?"":city,"branchId",branchId==null?0L:branchId,"categoryId",categoryId==null?0L:categoryId,"maxPrice",maxPrice==null?"":maxPrice,"transmission",transmission==null?"":transmission.name()));
    m.addAttribute("hasDates",startAt!=null&&endAt!=null);
    return "customer/search";
  }
  @GetMapping("/book") String bookForm(@RequestParam Long vehicleId,@RequestParam(required=false) String startAt,@RequestParam(required=false) String endAt,Model m){
    m.addAttribute("v",vehicles.findById(vehicleId).orElseThrow()); m.addAttribute("branches",branches.findAll());
    m.addAttribute("startAt",startAt==null?"":startAt); m.addAttribute("endAt",endAt==null?"":endAt); return "customer/book";
  }
  @GetMapping("/api/availability") @ResponseBody Map<String,Object> avail(@RequestParam Long vehicleId,@RequestParam(required=false) @DateTimeFormat(pattern=DT) LocalDateTime startAt,
      @RequestParam(required=false) @DateTimeFormat(pattern=DT) LocalDateTime endAt,@RequestParam(defaultValue="false") boolean withDriver,@RequestParam(required=false) Long returnBranchId){
    return svc.quote(vehicleId,startAt,endAt,withDriver,returnBranchId);
  }
  @PostMapping("/book") String book(@RequestParam Long vehicleId,@RequestParam @DateTimeFormat(pattern=DT) LocalDateTime startAt,@RequestParam @DateTimeFormat(pattern=DT) LocalDateTime endAt,
      @RequestParam(defaultValue="false") boolean withDriver,@RequestParam(required=false) Long returnBranchId,@RequestParam String card,Principal p,RedirectAttributes ra){
    AppUser u=me(p);
    try{ Booking b=svc.book(u,vehicleId,startAt,endAt,withDriver,returnBranchId,card); ra.addFlashAttribute("msg","Booking #"+b.id+" confirmed. Deposit paid (simulated)."); return "redirect:/customer/bookings"; }
    catch(RuntimeException e){ ra.addFlashAttribute("err",e.getMessage()); return "redirect:/customer/search"; }
  }
  @GetMapping("/bookings") String list(Principal p,Model m){
    m.addAttribute("bookings",bookings.findByCustomerIdOrderByIdDesc(me(p).id)); m.addAttribute("complaints",complaints.findByCustomerEmailOrderByIdDesc(p.getName())); return "customer/bookings";
  }
  Booking own(Long id,Principal p){ Booking b=bookings.findById(id).orElseThrow(); if(!b.customer.email.equals(p.getName())) throw new IllegalStateException("Not your booking"); return b; }
  @PostMapping("/bookings/{id}/cancel") String cancel(@PathVariable Long id,Principal p,RedirectAttributes ra){ return act(ra,"/customer/bookings",()->svc.cancel(own(id,p)),"Booking cancelled."); }
  @PostMapping("/bookings/{id}/agree") String agree(@PathVariable Long id,@RequestParam(defaultValue="false") boolean accept,Principal p,RedirectAttributes ra){
    return act(ra,"/customer/bookings",()->{ Booking b=own(id,p); if(!accept) throw new IllegalArgumentException("Tick the box to accept the agreement.");
      b.agreementAccepted=true; b.agreementAt=LocalDateTime.now(); bookings.save(b); },"Agreement accepted. Show up at the branch for pickup.");
  }
  @PostMapping("/bookings/{id}/feedback") String feedback(@PathVariable Long id,@RequestParam int rating,@RequestParam(required=false) String remarks,Principal p,RedirectAttributes ra){
    return act(ra,"/customer/bookings",()->{ Booking b=own(id,p); if(b.status!=BStatus.COMPLETED||b.rated) throw new IllegalStateException("Cannot rate this booking.");
      if(rating<1||rating>5) throw new IllegalArgumentException("Rating 1-5"); Feedback f=new Feedback(); f.booking=b; f.customer=b.customer; f.rating=rating; f.remarks=remarks; feedbacks.save(f); b.rated=true; bookings.save(b); },"Thanks for your feedback!");
  }
  @PostMapping("/complaints") String complain(@RequestParam(required=false) Long bookingId,@RequestParam String body,Principal p,RedirectAttributes ra){
    return act(ra,"/customer/bookings",()->{ Complaint c=new Complaint(); c.customer=me(p); c.body=body; if(bookingId!=null) c.booking=own(bookingId,p); complaints.save(c);
      svc.notifyRole(Role.STAFF,"New complaint from "+c.customer.name); },"Complaint filed. Staff will respond.");
  }
  @GetMapping("/profile") String profile(Principal p,Model m){ m.addAttribute("u",me(p)); return "customer/profile"; }
  @PostMapping("/profile") String saveProfile(@RequestParam String cnic,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate dob,
      @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate licenseExpiry,@RequestParam(required=false) MultipartFile cnicFile,
      @RequestParam(required=false) MultipartFile licenseFile,Principal p,RedirectAttributes ra){
    return act(ra,"/customer/profile",()->{ AppUser u=me(p);
      String c=files.save(cnicFile), l=files.save(licenseFile);
      if(c!=null) u.cnicPath=c; if(l!=null) u.licensePath=l;
      if(u.cnicPath==null||u.licensePath==null) throw new IllegalArgumentException("Upload both CNIC and driving license images.");
      u.cnic=cnic; u.dob=dob; u.licenseExpiry=licenseExpiry; u.verification=Verification.PENDING; u.verificationNote=null; users.save(u);
      svc.notifyRole(Role.STAFF,"Verification pending: "+u.name); },"Documents submitted for staff review.");
  }
}
