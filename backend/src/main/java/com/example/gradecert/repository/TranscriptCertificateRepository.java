package com.example.gradecert.repository;

import com.example.gradecert.domain.RecordStatus;
import com.example.gradecert.domain.TranscriptCertificate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TranscriptCertificateRepository extends JpaRepository<TranscriptCertificate, Long> {
    Optional<TranscriptCertificate> findByRecordId(String recordId);
    List<TranscriptCertificate> findAllByOrderByIssuedAtDesc();
    List<TranscriptCertificate> findByGradeSubmissionStudentNoOrderByIssuedAtDesc(String studentNo);
    Optional<TranscriptCertificate> findFirstByGradeSubmissionIdAndRecordStatusOrderByIssuedAtDesc(Long submissionId, RecordStatus status);
    long countByRecordStatus(RecordStatus recordStatus);
}
