package com.example.gradecert.repository;

import com.example.gradecert.domain.GradeSubmission;
import com.example.gradecert.domain.ApprovalStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GradeSubmissionRepository extends JpaRepository<GradeSubmission, Long> {
    List<GradeSubmission> findAllByOrderByCreatedAtDesc();
    List<GradeSubmission> findBySubmittedByOrderByCreatedAtDesc(String submittedBy);
    List<GradeSubmission> findByStudentNoOrderByCreatedAtDesc(String studentNo);
    long countByApprovalStatus(ApprovalStatus approvalStatus);
}
