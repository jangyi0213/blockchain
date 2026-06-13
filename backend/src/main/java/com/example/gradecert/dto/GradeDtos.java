package com.example.gradecert.dto;

import com.example.gradecert.domain.ApprovalStatus;
import com.example.gradecert.domain.ChainStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class GradeDtos {
    private GradeDtos() {
    }

    public record GradeSubmissionRequest(
            @NotNull Long courseOfferingId,
            @NotBlank String studentNo,
            @NotBlank String studentName,
            @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal rawScore,
            @NotBlank String finalGrade,
            @NotNull @DecimalMin("0.0") @DecimalMax("5.0") BigDecimal gradePoint,
            String remark
    ) {
    }

    public record GradeSubmissionView(
            Long id,
            Long courseOfferingId,
            String courseCode,
            String courseName,
            String termCode,
            String studentNo,
            String studentName,
            BigDecimal rawScore,
            String finalGrade,
            BigDecimal gradePoint,
            String remark,
            String submittedBy,
            String approvedBy,
            ApprovalStatus approvalStatus,
            ChainStatus chainStatus,
            String txHash,
            Long blockNo,
            String digestHex,
            Instant createdAt,
            Instant approvedAt
    ) {
    }
}

