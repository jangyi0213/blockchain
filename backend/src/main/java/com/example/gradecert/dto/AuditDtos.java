package com.example.gradecert.dto;

import java.time.Instant;

public final class AuditDtos {
    private AuditDtos() {
    }

    public record AuditLogView(
            Long id,
            String actor,
            String action,
            String targetType,
            String targetId,
            String resultCode,
            String detail,
            Instant createdAt
    ) {
    }

    public record VerificationLogView(
            Long id,
            String recordId,
            String requestType,
            String resultCode,
            String ipAddr,
            Instant createdAt
    ) {
    }
}

