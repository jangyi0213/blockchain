package com.example.gradecert.repository;

import com.example.gradecert.domain.VerificationLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationLogRepository extends JpaRepository<VerificationLog, Long> {
    List<VerificationLog> findTop100ByOrderByCreatedAtDesc();
}

