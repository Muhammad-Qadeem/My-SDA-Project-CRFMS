package com.driveeasy.repo;
import com.driveeasy.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
public interface ComplaintRepo extends JpaRepository<Complaint,Long> {
List<Complaint> findAllByOrderByIdDesc();
List<Complaint> findByCustomerEmailOrderByIdDesc(String e);
}
