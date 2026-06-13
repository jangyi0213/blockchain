package com.example.gradecert.service;

import com.example.gradecert.domain.ApprovalStatus;
import com.example.gradecert.domain.RecordStatus;
import com.example.gradecert.domain.TaskStatus;
import com.example.gradecert.dto.SystemDtos.SystemOverview;
import com.example.gradecert.repository.AuditLogRepository;
import com.example.gradecert.repository.ChainAnchorTaskRepository;
import com.example.gradecert.repository.CourseOfferingRepository;
import com.example.gradecert.repository.GradeSubmissionRepository;
import com.example.gradecert.repository.TranscriptCertificateRepository;
import com.example.gradecert.repository.VerificationLogRepository;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemOverviewService {
    private final CourseOfferingRepository courseRepository;
    private final GradeSubmissionRepository gradeRepository;
    private final TranscriptCertificateRepository certificateRepository;
    private final ChainAnchorTaskRepository chainTaskRepository;
    private final AuditLogRepository auditLogRepository;
    private final VerificationLogRepository verificationLogRepository;

    @Value("${chain.mode:mock}")
    private String chainMode;

    @Value("${chain.rpc-url:http://127.0.0.1:8545}")
    private String rpcUrl;

    @Value("${chain.chain-id:31337}")
    private String chainId;

    @Value("${chain.contract-address:}")
    private String contractAddress;

    public SystemOverviewService(
            CourseOfferingRepository courseRepository,
            GradeSubmissionRepository gradeRepository,
            TranscriptCertificateRepository certificateRepository,
            ChainAnchorTaskRepository chainTaskRepository,
            AuditLogRepository auditLogRepository,
            VerificationLogRepository verificationLogRepository
    ) {
        this.courseRepository = courseRepository;
        this.gradeRepository = gradeRepository;
        this.certificateRepository = certificateRepository;
        this.chainTaskRepository = chainTaskRepository;
        this.auditLogRepository = auditLogRepository;
        this.verificationLogRepository = verificationLogRepository;
    }

    @Transactional(readOnly = true)
    public SystemOverview overview() {
        boolean contractConfigured = contractAddress != null && !contractAddress.isBlank();
        boolean needsContract = "web3j".equalsIgnoreCase(chainMode);
        String readiness = needsContract && !contractConfigured ? "CHECK_CHAIN_CONFIG" : "READY";
        String readinessMessage = needsContract && !contractConfigured
                ? "Web3j 模式需要配置 CHAIN_CONTRACT_ADDRESS"
                : "演示环境已具备基础运行条件";

        return new SystemOverview(
                Instant.now(),
                readiness,
                readinessMessage,
                chainMode,
                rpcUrl,
                chainId,
                contractAddress == null ? "" : contractAddress,
                contractConfigured,
                courseRepository.count(),
                gradeRepository.count(),
                gradeRepository.countByApprovalStatus(ApprovalStatus.SUBMITTED),
                gradeRepository.countByApprovalStatus(ApprovalStatus.APPROVED),
                certificateRepository.count(),
                certificateRepository.countByRecordStatus(RecordStatus.ACTIVE),
                certificateRepository.countByRecordStatus(RecordStatus.REVOKED),
                certificateRepository.countByRecordStatus(RecordStatus.SUPERSEDED),
                chainTaskRepository.count(),
                chainTaskRepository.countByStatus(TaskStatus.FAILED),
                auditLogRepository.count(),
                verificationLogRepository.count()
        );
    }
}
