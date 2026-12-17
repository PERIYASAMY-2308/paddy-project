package com.paddy.repo;

import com.paddy.model.Farmer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface FarmerRepo extends JpaRepository<Farmer, Long> {
    Optional<Farmer> findByMobile(String mobile);
}
