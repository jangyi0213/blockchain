package com.example.gradecert.service;

import com.example.gradecert.domain.CourseOffering;
import com.example.gradecert.domain.Role;
import com.example.gradecert.domain.UserAccount;
import com.example.gradecert.repository.CourseOfferingRepository;
import com.example.gradecert.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SeedDataRunner implements CommandLineRunner {
    private final UserAccountRepository userRepository;
    private final CourseOfferingRepository courseRepository;

    public SeedDataRunner(UserAccountRepository userRepository, CourseOfferingRepository courseRepository) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUser("admin", "666666", "系统管理员", "ADMIN001", Role.SYS_ADMIN);
        seedUser("teacher", "teacher123", "林老师", "T2026001", Role.TEACHER);
        seedUser("registrar", "registrar123", "教务管理员", "R2026001", Role.REGISTRAR);
        seedUser("student", "student123", "陈一", "2023123456", Role.STUDENT);
        seedUser("auditor", "auditor123", "审计员", "A2026001", Role.AUDITOR);

        if (courseRepository.count() == 0) {
            CourseOffering blockchain = new CourseOffering();
            blockchain.courseCode = "BC101";
            blockchain.courseName = "区块链原理与应用";
            blockchain.termCode = "2026-SPRING";
            blockchain.teacherUsername = "teacher";
            blockchain.credits = 3.0;
            courseRepository.save(blockchain);

            CourseOffering security = new CourseOffering();
            security.courseCode = "CS402";
            security.courseName = "信息安全课程设计";
            security.termCode = "2026-SPRING";
            security.teacherUsername = "teacher";
            security.credits = 2.0;
            courseRepository.save(security);
        }
    }

    private void seedUser(String username, String password, String displayName, String userNo, Role role) {
        if (userRepository.findByUsername(username).isPresent()) {
            return;
        }
        UserAccount user = new UserAccount();
        user.username = username;
        user.password = password;
        user.displayName = displayName;
        user.userNo = userNo;
        user.role = role;
        userRepository.save(user);
    }
}
