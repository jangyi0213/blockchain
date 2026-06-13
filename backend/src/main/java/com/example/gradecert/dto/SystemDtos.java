package com.example.gradecert.dto;

import java.time.Instant;

public final class SystemDtos {
    private SystemDtos() {
    }

    public record SystemOverview(
            Instant generatedAt,
            String readiness,
            String readinessMessage,
            String chainMode,
            String rpcUrl,
            String chainId,
            String contractAddress,
            boolean contractConfigured,
            long totalCourses,
            long totalSubmissions,
            long submittedSubmissions,
            long approvedSubmissions,
            long totalCredentials,
            long activeCredentials,
            long revokedCredentials,
            long supersededCredentials,
            long totalChainTasks,
            long failedChainTasks,
            long totalAuditLogs,
            long totalVerificationLogs
    ) {
    }
}
