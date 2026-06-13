package com.example.gradecert.dto;

import com.example.gradecert.domain.ChainStatus;
import com.example.gradecert.domain.RecordStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public final class CredentialDtos {
    private CredentialDtos() {
    }

    public record IssueCredentialRequest(
            @NotNull Long submissionId,
            String credentialType,
            String templateCode,
            String shareMode
    ) {
    }

    public record RevokeCredentialRequest(@NotNull Integer revokeCode, @NotBlank String reason) {
    }

    public record CorrectCredentialRequest(
            @NotNull BigDecimal rawScore,
            @NotBlank String finalGrade,
            @NotNull BigDecimal gradePoint,
            @NotBlank String reason
    ) {
    }

    public record CredentialView(
            Long id,
            String recordId,
            Long submissionId,
            String credentialType,
            String studentMasked,
            String studentName,
            String courseName,
            String termCode,
            String credentialJson,
            String digestHex,
            String studentIdHash,
            String courseKey,
            String supersedesRecordId,
            String supersededByRecordId,
            RecordStatus recordStatus,
            ChainStatus chainStatus,
            String txHash,
            Long blockNo,
            Instant issuedAt,
            Instant revokedAt
    ) {
    }
}

