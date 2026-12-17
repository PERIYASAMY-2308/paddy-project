package com.paddy.repo;

import com.paddy.model.TimeSlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SlotRepo extends JpaRepository<TimeSlot, Long> {
    @Query("select s from TimeSlot s where s.center.id = :cid and s.slotDate >= :from order by s.slotDate, s.startTime")
    List<TimeSlot> findUpcoming(@Param("cid") Long centerId, @Param("from") LocalDate from);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TimeSlot s where s.id = :id")
    Optional<TimeSlot> lockById(@Param("id") Long id);
}
