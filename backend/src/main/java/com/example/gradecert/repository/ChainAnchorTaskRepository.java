package com.example.gradecert.repository;

import com.example.gradecert.domain.ChainAnchorTask;
import com.example.gradecert.domain.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChainAnchorTaskRepository extends JpaRepository<ChainAnchorTask, Long> {
    long countByStatus(TaskStatus status);
}
