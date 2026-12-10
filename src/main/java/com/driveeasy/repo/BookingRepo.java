package com.driveeasy.repo;
import com.driveeasy.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
public interface BookingRepo extends JpaRepository<Booking,Long> {
List<Booking> findByCustomerIdOrderByIdDesc(Long id);
List<Booking> findAllByOrderByIdDesc();
List<Booking> findByStatus(E.BStatus s);
List<Booking> findByDriverIdOrderByStartAtDesc(Long id);
boolean existsByVehicleIdAndStatus(Long vid,E.BStatus s);
@Query("select count(b) from Booking b where b.vehicle.id=:vid and b.status in :st and b.startAt < :e and b.endAt > :s")
long overlaps(@Param("vid") Long vid,@Param("s") LocalDateTime s,@Param("e") LocalDateTime e,@Param("st") Collection<E.BStatus> st);
@Query("select count(b) from Booking b where b.driver.id=:did and b.status in :st and b.startAt < :e and b.endAt > :s")
long driverOverlaps(@Param("did") Long did,@Param("s") LocalDateTime s,@Param("e") LocalDateTime e,@Param("st") Collection<E.BStatus> st);
}
