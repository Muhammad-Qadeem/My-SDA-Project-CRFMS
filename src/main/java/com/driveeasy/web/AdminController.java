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

@Controller @RequestMapping("/admin")
public class AdminController extends BaseController {
  @GetMapping("/branches") String br(Model m){ m.addAttribute("items",branches.findAll()); return "admin/branches"; }
  @PostMapping("/branches/save") String saveBr(@RequestParam(required=false) Long id,@RequestParam String name,@RequestParam String city,@RequestParam String address,RedirectAttributes ra){
    return act(ra,"/admin/branches",()->{ Branch b=id==null?new Branch():branches.findById(id).orElseThrow(); b.name=name; b.city=city; b.address=address; branches.save(b); },"Branch saved."); }
  @PostMapping("/branches/{id}/delete") String delBr(@PathVariable Long id,RedirectAttributes ra){
    return act(ra,"/admin/branches",()->{ try{ branches.deleteById(id); branches.flush(); }catch(Exception e){ throw new IllegalStateException("Branch is in use by vehicles, users or bookings and cannot be deleted."); } },"Branch deleted."); }
  @GetMapping("/categories") String ct(Model m){ m.addAttribute("items",cats.findAll()); return "admin/categories"; }
  @PostMapping("/categories/save") String saveCt(@RequestParam(required=false) Long id,@RequestParam String name,@RequestParam double baseDailyRate,@RequestParam double driverDailyRate,@RequestParam double lateFinePerHour,
      @RequestParam double extraKmRate,@RequestParam int includedKmPerDay,@RequestParam double depositAmount,RedirectAttributes ra){
    return act(ra,"/admin/categories",()->{ Category c=id==null?new Category():cats.findById(id).orElseThrow(); c.name=name; c.baseDailyRate=baseDailyRate; c.driverDailyRate=driverDailyRate; c.lateFinePerHour=lateFinePerHour;
      c.extraKmRate=extraKmRate; c.includedKmPerDay=includedKmPerDay; c.depositAmount=depositAmount; cats.save(c); },"Category and rates saved."); }
  @PostMapping("/categories/{id}/delete") String delCt(@PathVariable Long id,RedirectAttributes ra){
    return act(ra,"/admin/categories",()->{ try{ cats.deleteById(id); cats.flush(); }catch(Exception e){ throw new IllegalStateException("Category is in use by vehicles."); } },"Category deleted."); }
  @GetMapping("/users") String us(Model m){ m.addAttribute("items",users.findAll()); m.addAttribute("branches",branches.findAll()); m.addAttribute("roles",Role.values()); return "admin/users"; }
  @PostMapping("/users/save") String saveUs(@RequestParam(required=false) Long id,@RequestParam String name,@RequestParam String email,@RequestParam(required=false) String password,
      @RequestParam Role role,@RequestParam(required=false) Long branchId,RedirectAttributes ra){
    return act(ra,"/admin/users",()->{ AppUser u;
      if(id==null){ if(users.findByEmail(email.toLowerCase().trim()).isPresent()) throw new IllegalArgumentException("Email exists."); if(password==null||password.length()<6) throw new IllegalArgumentException("Password min 6 chars."); u=new AppUser(); }
      else u=users.findById(id).orElseThrow();
      u.name=name; u.email=email.toLowerCase().trim(); u.role=role; u.branch=branchId==null?null:branches.findById(branchId).orElse(null);
      if(password!=null&&!password.isBlank()) u.password=encoder.encode(password); users.save(u); },"User saved."); }
  @PostMapping("/users/{id}/toggle") String tog(@PathVariable Long id,Principal p,RedirectAttributes ra){
    return act(ra,"/admin/users",()->{ AppUser u=users.findById(id).orElseThrow(); if(u.email.equals(p.getName())) throw new IllegalStateException("You cannot deactivate yourself."); u.active=!u.active; users.save(u); },"Account status changed."); }
}
