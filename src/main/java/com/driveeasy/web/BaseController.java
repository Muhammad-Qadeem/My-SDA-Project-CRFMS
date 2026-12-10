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

public abstract class BaseController {
  public static final String DT="yyyy-MM-dd'T'HH:mm";
  @Autowired protected UserRepo users; @Autowired protected BranchRepo branches; @Autowired protected CategoryRepo cats;
  @Autowired protected VehicleRepo vehicles; @Autowired protected BookingRepo bookings; @Autowired protected MaintRepo maint;
  @Autowired protected NotifRepo notifs; @Autowired protected FeedbackRepo feedbacks; @Autowired protected ComplaintRepo complaints;
  @Autowired protected RentalService svc; @Autowired protected FileStore files; @Autowired protected PasswordEncoder encoder;
  protected AppUser me(Principal p){ return users.findByEmail(p.getName()).orElseThrow(); }
  protected String act(RedirectAttributes ra,String to,Runnable r,String ok){
    try{ r.run(); ra.addFlashAttribute("msg",ok); }catch(RuntimeException e){ ra.addFlashAttribute("err",e.getMessage()==null?e.toString():e.getMessage()); }
    return "redirect:"+to;
  }
}
