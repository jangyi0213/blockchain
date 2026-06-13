package com.example.gradecert.repository;

import com.example.gradecert.domain.UserAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByUserNo(String userNo);

    List<UserAccount> findAllByOrderByCreatedAtDesc();
}
