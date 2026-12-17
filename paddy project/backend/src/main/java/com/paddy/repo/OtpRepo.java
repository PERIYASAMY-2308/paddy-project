package com.paddy.repo;

import com.paddy.model.OtpRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Optional;

public interface OtpRepo extends JpaRepository<OtpRequest, Long> {
    Optional<OtpRequest> findFirstByMobileAndUsedFalseOrderByCreatedAtDesc(String mobile);
    long countByMobileAndCreatedAtAfter(String mobile, LocalDateTime after);
}
