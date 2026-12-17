package com.paddy.repo;

import com.paddy.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;

public interface BookingRepo extends JpaRepository<Booking, Long> {
    boolean existsByTokenId(String tokenId);
    boolean existsByFarmerIdAndSlotSlotDateGreaterThanEqualAndStatus(Long farmerId, LocalDate from, String status);
}
