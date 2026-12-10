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

@Controller @RequestMapping("/manage")
public class ManageController extends BaseController {
  @GetMapping("/dashboard") String dash(Model m){
    var all=bookings.findAll(); var vs=vehicles.findByRemovedFalse();
    Map<String,Double> rev=new LinkedHashMap<>(); branches.findAll().forEach(b->rev.put(b.name,0.0));
    all.stream().filter(b->b.status==BStatus.COMPLETED).forEach(b->rev.merge(b.pickupBranch.name,b.total,Double::sum));
    Map<String,Long> cnt=all.stream().filter(b->b.status!=BStatus.CANCELLED).collect(Collectors.groupingBy(b->b.vehicle.label(),Collectors.counting()));
    var top=cnt.entrySet().stream().sorted(Map.Entry.<String,Long>comparingByValue().reversed()).limit(5).toList();
    Map<String,Long> usage=new LinkedHashMap<>(); for(VStatus s:VStatus.values()) usage.put(s.name(),vs.stream().filter(v->v.status==s).count());
    m.addAttribute("revenue",rev); m.addAttribute("maxRev",Math.max(1,rev.values().stream().mapToDouble(d->d).max().orElse(1)));
    m.addAttribute("totalRev",rev.values().stream().mapToDouble(d->d).sum());
    m.addAttribute("active",all.stream().filter(b->b.status==BStatus.PICKED_UP).count());
    m.addAttribute("late",all.stream().filter(Booking::late).toList());
    m.addAttribute("top",top); m.addAttribute("maxTop",top.isEmpty()?1:top.get(0).getValue());
    m.addAttribute("usage",usage); m.addAttribute("fleetSize",vs.size());
    m.addAttribute("utilization",vs.isEmpty()?0:(usage.get("RENTED")+usage.get("BOOKED"))*100/vs.size());
    m.addAttribute("due",vs.stream().filter(Vehicle::serviceSoon).toList());
    m.addAttribute("openMaint",maint.findAllByOrderByIdDesc().stream().filter(x->!x.status.equals("DONE")).toList());
    return "manage/dashboard";
  }
  @GetMapping("/vehicles") String vehiclesPage(@RequestParam(required=false) Long editId,Model m){ m.addAttribute("edit",editId==null?null:vehicles.findById(editId).orElse(null)); m.addAttribute("items",vehicles.findByRemovedFalse()); m.addAttribute("cats",cats.findAll()); m.addAttribute("branches",branches.findAll()); return "manage/vehicles"; }
  @PostMapping("/vehicles/save") String save(@RequestParam(required=false) Long id,@RequestParam String plate,@RequestParam String make,@RequestParam String model,@RequestParam int modelYear,
      @RequestParam Long categoryId,@RequestParam Long branchId,@RequestParam Trans transmission,@RequestParam double dailyRate,@RequestParam double odometer,@RequestParam double fuelLevel,
      @RequestParam(defaultValue="5000") int serviceIntervalKm,@RequestParam(defaultValue="180") int serviceIntervalDays,@RequestParam(required=false) MultipartFile photo,RedirectAttributes ra){
    return act(ra,"/manage/vehicles",()->{ Vehicle v=id==null?new Vehicle():vehicles.findById(id).orElseThrow();
      v.plate=plate.trim().toUpperCase(); v.make=make; v.model=model; v.modelYear=modelYear; v.category=cats.findById(categoryId).orElseThrow(); v.branch=branches.findById(branchId).orElseThrow();
      v.transmission=transmission; v.dailyRate=dailyRate; v.fuelLevel=fuelLevel; v.serviceIntervalKm=serviceIntervalKm; v.serviceIntervalDays=serviceIntervalDays;
      if(id==null){ v.odometer=odometer; v.lastServiceKm=odometer; v.lastServiceDate=LocalDate.now(); } else v.odometer=odometer;
      String ph=files.save(photo); if(ph!=null) v.photo=ph; vehicles.save(v); },"Vehicle saved.");
  }
  @PostMapping("/vehicles/{id}/delete") String del(@PathVariable Long id,RedirectAttributes ra){
    return act(ra,"/manage/vehicles",()->{ Vehicle v=vehicles.findById(id).orElseThrow();
      if(bookings.existsByVehicleIdAndStatus(id,BStatus.CONFIRMED)||bookings.existsByVehicleIdAndStatus(id,BStatus.PICKED_UP)) throw new IllegalStateException("Vehicle has active bookings.");
      v.removed=true; vehicles.save(v); },"Vehicle removed from fleet.");
  }
  @GetMapping("/maintenance") String maintPage(Model m){ m.addAttribute("history",maint.findAllByOrderByIdDesc()); m.addAttribute("vehicles",vehicles.findByRemovedFalse());
    m.addAttribute("due",vehicles.findByRemovedFalse().stream().filter(Vehicle::serviceSoon).toList()); return "manage/maintenance"; }
  @PostMapping("/maintenance/schedule") String sched(@RequestParam Long vehicleId,@RequestParam String description,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,RedirectAttributes ra){
    return act(ra,"/manage/maintenance",()->svc.scheduleService(vehicleId,description,date),"Service scheduled."); }
  @PostMapping("/maintenance/{id}/start") String start(@PathVariable Long id,RedirectAttributes ra){ return act(ra,"/manage/maintenance",()->svc.startService(id),"Service started. Vehicle is UNDER_MAINTENANCE and unbookable."); }
  @PostMapping("/maintenance/{id}/complete") String done(@PathVariable Long id,@RequestParam double cost,@RequestParam(required=false) String notes,RedirectAttributes ra){
    return act(ra,"/manage/maintenance",()->svc.completeService(id,cost,notes),"Service completed. Vehicle is back in the pool."); }

  @GetMapping("/reports/{type}.csv") ResponseEntity<String> csv(@PathVariable String type){
    StringBuilder sb=new StringBuilder();
    switch(type){
      case "revenue" -> { sb.append("Branch,Completed rentals,Revenue\n");
        for(Branch b:branches.findAll()){ var l=bookings.findByStatus(BStatus.COMPLETED).stream().filter(x->x.pickupBranch.id.equals(b.id)).toList();
          sb.append(q(b.name)).append(',').append(l.size()).append(',').append(l.stream().mapToDouble(x->x.total).sum()).append('\n'); } }
      case "bookings" -> { sb.append("ID,Customer,Vehicle,Start,End,Status,Rent,Driver,Late fine,Fuel,Mileage,Damage,Branch fee,Total,Refund,Due\n");
        for(Booking b:bookings.findAllByOrderByIdDesc()) sb.append(b.id).append(',').append(q(b.customer.name)).append(',').append(q(b.vehicle.label())).append(',').append(b.startAt).append(',').append(b.endAt).append(',').append(b.status)
          .append(',').append(b.rent).append(',').append(b.driverCharge).append(',').append(b.lateFine).append(',').append(b.fuelCharge).append(',').append(b.mileageCharge).append(',').append(b.damageCharge).append(',').append(b.branchFee).append(',').append(b.total).append(',').append(b.refund).append(',').append(b.amountDue).append('\n'); }
      case "fleet" -> { sb.append("Plate,Vehicle,Category,Branch,Transmission,Status,Rate,Odometer,Km to service,Service due\n");
        for(Vehicle v:vehicles.findByRemovedFalse()) sb.append(v.plate).append(',').append(q(v.make+" "+v.model)).append(',').append(v.category.name).append(',').append(q(v.branch.name)).append(',').append(v.transmission).append(',').append(v.status).append(',').append(v.dailyRate).append(',').append(v.odometer).append(',').append(v.kmToService()).append(',').append(v.serviceDue()).append('\n'); }
      case "maintenance" -> { sb.append("ID,Vehicle,Description,Scheduled,Status,Cost,Completed\n");
        for(Maintenance x:maint.findAllByOrderByIdDesc()) sb.append(x.id).append(',').append(q(x.vehicle.label())).append(',').append(q(x.description)).append(',').append(x.scheduledDate).append(',').append(x.status).append(',').append(x.cost).append(',').append(x.completedDate).append('\n'); }
      default -> { return ResponseEntity.notFound().build(); }
    }
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename="+type+"-report.csv").contentType(MediaType.parseMediaType("text/csv")).body(sb.toString());
  }
  static String q(String s){ return "\""+String.valueOf(s).replace("\"","\"\"")+"\""; }
}
