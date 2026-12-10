package com.driveeasy.repo;
import com.driveeasy.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
public interface UserRepo extends JpaRepository<AppUser,Long> {
Optional<AppUser> findByEmail(String e);
List<AppUser> findByRole(E.Role r);
List<AppUser> findByVerification(E.Verification v);
}
