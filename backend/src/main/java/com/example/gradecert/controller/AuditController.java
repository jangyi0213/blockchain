package com.example.gradecert.controller;

import com.example.gradecert.common.ApiResponse;
import com.example.gradecert.domain.Role;
import com.example.gradecert.dto.AuditDtos.AuditLogView;
import com.example.gradecert.dto.AuditDtos.VerificationLogView;
import com.example.gradecert.service.AuditService;
import com.example.gradecert.service.AuthService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuditController {
    private final AuditService auditService;
    private final AuthService authService;

    public AuditController(AuditService auditService, AuthService authService) {
        this.auditService = auditService;
        this.authService = authService;
    }

    @GetMapping("/audit-logs")
    public ApiResponse<List<AuditLogView>> auditLogs() {
        authService.requireAny(Role.AUDITOR, Role.REGISTRAR, Role.SYS_ADMIN);
        return ApiResponse.ok(auditService.latestAuditLogs());
    }

    @GetMapping("/verification-logs")
    public ApiResponse<List<VerificationLogView>> verificationLogs() {
        authService.requireAny(Role.AUDITOR, Role.REGISTRAR, Role.SYS_ADMIN);
        return ApiResponse.ok(auditService.latestVerificationLogs());
    }
}

