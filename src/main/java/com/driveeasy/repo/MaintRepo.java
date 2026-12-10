package com.driveeasy.repo;
import com.driveeasy.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
public interface MaintRepo extends JpaRepository<Maintenance,Long> {
List<Maintenance> findAllByOrderByIdDesc();
List<Maintenance> findByVehicleIdOrderByIdDesc(Long id);
}
