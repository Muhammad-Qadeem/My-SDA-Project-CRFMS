package com.driveeasy.config;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.nio.file.*;
import java.util.*;

@Component
public class FileStore {
  public String save(MultipartFile f){
    if(f==null||f.isEmpty()) return null;
    try{ Path dir=Paths.get("uploads"); Files.createDirectories(dir);
      String n=UUID.randomUUID().toString().substring(0,8)+"_"+String.valueOf(f.getOriginalFilename()).replaceAll("[^A-Za-z0-9._-]","_");
      Files.copy(f.getInputStream(),dir.resolve(n)); return "/uploads/"+n;
    }catch(IOException e){ throw new UncheckedIOException(e); }
  }
  public String saveAll(MultipartFile[] fs){
    if(fs==null) return null; List<String> l=new ArrayList<>();
    for(MultipartFile f:fs){ String p=save(f); if(p!=null) l.add(p); }
    return l.isEmpty()?null:String.join(",",l);
  }
}
