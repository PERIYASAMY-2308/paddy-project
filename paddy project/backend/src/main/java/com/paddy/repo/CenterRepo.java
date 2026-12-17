package com.paddy.repo;

import com.paddy.model.Center;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CenterRepo extends JpaRepository<Center, Long> {
    List<Center> findByActiveTrueOrderByName();
}
