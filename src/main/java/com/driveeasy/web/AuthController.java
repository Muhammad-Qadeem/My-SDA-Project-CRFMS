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

@Controller
public class AuthController extends BaseController {
  @GetMapping("/login") String login(){ return "login"; }
  @GetMapping("/signup") String signup(){ return "signup"; }
  @PostMapping("/signup")
  String doSignup(@RequestParam String name,@RequestParam String email,@RequestParam String password,@RequestParam String phone,
      @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate dob,RedirectAttributes ra){
    email=email.toLowerCase().trim();
    if(users.findByEmail(email).isPresent()){ ra.addFlashAttribute("err","Email already registered."); return "redirect:/signup"; }
    if(password.length()<6){ ra.addFlashAttribute("err","Password must be at least 6 characters."); return "redirect:/signup"; }
    AppUser u=new AppUser(); u.name=name; u.email=email; u.password=encoder.encode(password); u.phone=phone; u.dob=dob; u.role=Role.CUSTOMER; users.save(u);
    ra.addFlashAttribute("msg","Account created. Please log in, then upload your CNIC and license."); return "redirect:/login";
  }
  @GetMapping("/") String home(Authentication a){
    String r=a.getAuthorities().iterator().next().getAuthority();
    return switch(r){ case "ROLE_CUSTOMER"->"redirect:/customer/dashboard"; case "ROLE_STAFF"->"redirect:/staff/dashboard";
      case "ROLE_DRIVER"->"redirect:/driver/dashboard"; default->"redirect:/manage/dashboard"; };
  }
  @GetMapping("/notifications") String notifications(Principal p,Model m){
    var l=notifs.findByUserEmailOrderByIdDesc(p.getName()); m.addAttribute("items",new ArrayList<>(l));
    l.forEach(n->n.seen=true); notifs.saveAll(l); return "notifications";
  }
  @GetMapping("/invoice/{id}") String invoice(@PathVariable Long id,Principal p,Authentication a,Model m){
    Booking b=bookings.findById(id).orElseThrow();
    boolean owner=b.customer.email.equals(p.getName()), staff=!a.getAuthorities().iterator().next().getAuthority().equals("ROLE_CUSTOMER");
    if(!(owner||staff)||b.status!=BStatus.COMPLETED) return "redirect:/";
    m.addAttribute("b",b); return "invoice";
  }
}
