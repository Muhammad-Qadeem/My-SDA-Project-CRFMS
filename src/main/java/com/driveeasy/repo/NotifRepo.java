package com.driveeasy.repo;
import com.driveeasy.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
public interface NotifRepo extends JpaRepository<Notification,Long> {
List<Notification> findByUserEmailOrderByIdDesc(String email);
long countByUserEmailAndSeenFalse(String email);
}
