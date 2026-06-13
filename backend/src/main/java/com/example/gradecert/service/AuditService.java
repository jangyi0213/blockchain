package com.example.gradecert.service;

import com.example.gradecert.auth.AuthContext;
import com.example.gradecert.auth.UserSession;
import com.example.gradecert.domain.AuditLog;
import com.example.gradecert.domain.VerificationLog;
import com.example.gradecert.dto.AuditDtos.AuditLogView;
import com.example.gradecert.dto.AuditDtos.VerificationLogView;
import com.example.gradecert.repository.AuditLogRepository;
import com.example.gradecert.repository.VerificationLogRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepository;
    private final VerificationLogRepository verificationLogRepository;

    public AuditService(AuditLogRepository auditLogRepository, VerificationLogRepository verificationLogRepository) {
        this.auditLogRepository = auditLogRepository;
        this.verificationLogRepository = verificationLogRepository;
    }

    public void log(String action, String targetType, String targetId, String resultCode, String detail) {
        UserSession session = AuthContext.get();
        AuditLog log = new AuditLog();
        log.actor = session == null ? "PUBLIC" : session.username();
        log.action = action;
        log.targetType = targetType;
        log.targetId = targetId;
        log.resultCode = resultCode;
        log.detail = detail;
        auditLogRepository.save(log);
    }

    public void verification(String recordId, String requestType, String resultCode, String ipAddr) {
        VerificationLog log = new VerificationLog();
        log.recordId = recordId;
        log.requestType = requestType;
        log.resultCode = resultCode;
        log.ipAddr = ipAddr;
        verificationLogRepository.save(log);
    }

    public List<AuditLogView> latestAuditLogs() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(log -> new AuditLogView(log.id, log.actor, log.action, log.targetType, log.targetId, log.resultCode, log.detail, log.createdAt))
                .toList();
    }

    public List<VerificationLogView> latestVerificationLogs() {
        return verificationLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(log -> new VerificationLogView(log.id, log.recordId, log.requestType, log.resultCode, log.ipAddr, log.createdAt))
                .toList();
    }
}

