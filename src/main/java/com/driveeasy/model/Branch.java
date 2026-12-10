package com.driveeasy.model;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity public class Branch { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String name; public String city; public String address; }
