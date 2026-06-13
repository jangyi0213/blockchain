package com.example.gradecert.service;

import com.example.gradecert.auth.UserSession;
import com.example.gradecert.common.BusinessException;
import com.example.gradecert.domain.*;
import com.example.gradecert.dto.CredentialDtos.CorrectCredentialRequest;
import com.example.gradecert.dto.CredentialDtos.CredentialView;
import com.example.gradecert.dto.CredentialDtos.IssueCredentialRequest;
import com.example.gradecert.dto.CredentialDtos.RevokeCredentialRequest;
import com.example.gradecert.repository.ChainAnchorTaskRepository;
import com.example.gradecert.repository.GradeSubmissionRepository;
import com.example.gradecert.repository.TranscriptCertificateRepository;
import com.example.gradecert.service.chain.ChainCorrectCommand;
import com.example.gradecert.service.chain.ChainGateway;
import com.example.gradecert.service.chain.ChainIssueCommand;
import com.example.gradecert.service.chain.ChainReceipt;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CredentialService {
    private static final String ZERO_BYTES32 = "0x0000000000000000000000000000000000000000000000000000000000000000";

    private final TranscriptCertificateRepository certificateRepository;
    private final GradeSubmissionRepository gradeRepository;
    private final ChainAnchorTaskRepository taskRepository;
    private final ChainGateway chainGateway;
    private final AuthService authService;
    private final HashService hashService;
    private final AuditService auditService;

    public CredentialService(
            TranscriptCertificateRepository certificateRepository,
            GradeSubmissionRepository gradeRepository,
            ChainAnchorTaskRepository taskRepository,
            ChainGateway chainGateway,
            AuthService authService,
            HashService hashService,
            AuditService auditService
    ) {
        this.certificateRepository = certificateRepository;
        this.gradeRepository = gradeRepository;
        this.taskRepository = taskRepository;
        this.chainGateway = chainGateway;
        this.authService = authService;
        this.hashService = hashService;
        this.auditService = auditService;
    }

    @Transactional
    public CredentialView issue(IssueCredentialRequest request) {
        UserSession user = authService.requireAny(Role.REGISTRAR);
        GradeSubmission submission = gradeRepository.findById(request.submissionId())
                .orElseThrow(() -> new BusinessException("成绩记录不存在"));
        if (submission.approvalStatus != ApprovalStatus.APPROVED) {
            throw new BusinessException("成绩未审核，不能签发凭证");
        }
        try {
            certificateRepository.findFirstByGradeSubmissionIdAndRecordStatusOrderByIssuedAtDesc(submission.id, RecordStatus.ACTIVE)
                .ifPresent(existing -> {
                    auditService.log("CREDENTIAL_ISSUE_IDEMPOTENT", "CREDENTIAL", existing.recordId, existing.chainStatus.name(), "返回已有成绩凭证");
                    throw new ExistingCredentialException(existing);
                });
        } catch (ExistingCredentialException ex) {
            return toView(ex.credential);
        }

        TranscriptCertificate credential = buildCredential(submission, null, request.credentialType(), user.username());
        ChainAnchorTask task = newTask("ISSUE", credential.recordId, credential.credentialJson);
        task.status = TaskStatus.RUNNING;
        taskRepository.save(task);
        credential.chainStatus = ChainStatus.PENDING_CHAIN;
        certificateRepository.save(credential);

        try {
            ChainReceipt receipt = chainGateway.issue(new ChainIssueCommand(
                    credential.recordId,
                    credential.studentIdHash,
                    credential.courseKey,
                    credential.digestHex,
                    "db://credential/" + credential.recordId,
                    ZERO_BYTES32
            ));
            markAnchored(submission, credential, task, receipt);
        } catch (Exception ex) {
            markFailed(credential, task, ex);
        }

        auditService.log("CREDENTIAL_ISSUE", "CREDENTIAL", credential.recordId, credential.chainStatus.name(), "签发成绩凭证");
        return toView(credential);
    }

    private static class ExistingCredentialException extends RuntimeException {
        private final TranscriptCertificate credential;

        ExistingCredentialException(TranscriptCertificate credential) {
            this.credential = credential;
        }
    }

    @Transactional
    public CredentialView revoke(String recordId, RevokeCredentialRequest request) {
        authService.requireAny(Role.REGISTRAR);
        TranscriptCertificate credential = certificateRepository.findByRecordId(recordId)
                .orElseThrow(() -> new BusinessException("凭证不存在"));
        if (credential.recordStatus != RecordStatus.ACTIVE) {
            throw new BusinessException("只有有效凭证可以吊销");
        }

        ChainAnchorTask task = newTask("REVOKE", recordId, request.reason());
        task.status = TaskStatus.RUNNING;
        taskRepository.save(task);

        try {
            ChainReceipt receipt = chainGateway.revoke(recordId, request.revokeCode());
            credential.recordStatus = RecordStatus.REVOKED;
            credential.chainStatus = ChainStatus.REVOKED;
            credential.revokedAt = Instant.now();
            credential.txHash = receipt.txHash();
            credential.blockNo = receipt.blockNo();
            credential.gradeSubmission.chainStatus = ChainStatus.REVOKED;
            credential.gradeSubmission.txHash = receipt.txHash();
            credential.gradeSubmission.blockNo = receipt.blockNo();
            task.status = TaskStatus.SUCCESS;
            task.txHash = receipt.txHash();
            task.blockNo = receipt.blockNo();
        } catch (Exception ex) {
            markFailed(credential, task, ex);
        }
        auditService.log("CREDENTIAL_REVOKE", "CREDENTIAL", recordId, credential.chainStatus.name(), request.reason());
        return toView(credential);
    }

    @Transactional
    public CredentialView correct(String oldRecordId, CorrectCredentialRequest request) {
        UserSession user = authService.requireAny(Role.REGISTRAR);
        TranscriptCertificate oldCredential = certificateRepository.findByRecordId(oldRecordId)
                .orElseThrow(() -> new BusinessException("旧凭证不存在"));
        if (oldCredential.recordStatus != RecordStatus.ACTIVE) {
            throw new BusinessException("只有有效凭证可以更正");
        }

        GradeSubmission oldSubmission = oldCredential.gradeSubmission;
        GradeSubmission newSubmission = new GradeSubmission();
        newSubmission.courseOffering = oldSubmission.courseOffering;
        newSubmission.studentNo = oldSubmission.studentNo;
        newSubmission.studentName = oldSubmission.studentName;
        newSubmission.rawScore = request.rawScore();
        newSubmission.finalGrade = request.finalGrade();
        newSubmission.gradePoint = request.gradePoint();
        newSubmission.remark = request.reason();
        newSubmission.submittedBy = oldSubmission.submittedBy;
        newSubmission.approvalStatus = ApprovalStatus.APPROVED;
        newSubmission.approvedBy = user.username();
        newSubmission.approvedAt = Instant.now();
        newSubmission.digestHex = hashService.digestObject(new GradeSubmissionServicePayload(newSubmission).payload());
        gradeRepository.save(newSubmission);

        TranscriptCertificate newCredential = buildCredential(newSubmission, oldRecordId, oldCredential.credentialType, user.username());
        ChainAnchorTask task = newTask("CORRECT", newCredential.recordId, newCredential.credentialJson);
        task.status = TaskStatus.RUNNING;
        taskRepository.save(task);
        certificateRepository.save(newCredential);

        try {
            ChainReceipt receipt = chainGateway.correct(new ChainCorrectCommand(
                    oldRecordId,
                    newCredential.recordId,
                    newCredential.studentIdHash,
                    newCredential.courseKey,
                    newCredential.digestHex,
                    "db://credential/" + newCredential.recordId
            ));
            oldCredential.recordStatus = RecordStatus.SUPERSEDED;
            oldCredential.chainStatus = ChainStatus.REVOKED;
            oldCredential.supersededByRecordId = newCredential.recordId;
            oldCredential.revokedAt = Instant.now();
            newCredential.chainStatus = ChainStatus.ANCHORED;
            newCredential.txHash = receipt.txHash();
            newCredential.blockNo = receipt.blockNo();
            newSubmission.chainStatus = ChainStatus.ANCHORED;
            newSubmission.txHash = receipt.txHash();
            newSubmission.blockNo = receipt.blockNo();
            task.status = TaskStatus.SUCCESS;
            task.txHash = receipt.txHash();
            task.blockNo = receipt.blockNo();
        } catch (Exception ex) {
            markFailed(newCredential, task, ex);
        }

        auditService.log("CREDENTIAL_CORRECT", "CREDENTIAL", oldRecordId, newCredential.chainStatus.name(), request.reason());
        return toView(newCredential);
    }

    @Transactional(readOnly = true)
    public CredentialView detail(String recordId) {
        authService.currentUser();
        return certificateRepository.findByRecordId(recordId)
                .map(this::toView)
                .orElseThrow(() -> new BusinessException("凭证不存在"));
    }

    @Transactional(readOnly = true)
    public List<CredentialView> list() {
        UserSession user = authService.currentUser();
        List<TranscriptCertificate> credentials = user.role() == Role.STUDENT
                ? certificateRepository.findByGradeSubmissionStudentNoOrderByIssuedAtDesc(user.userNo())
                : certificateRepository.findAllByOrderByIssuedAtDesc();
        return credentials.stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public CredentialView publicDetail(String recordId) {
        return certificateRepository.findByRecordId(recordId).map(this::toView).orElse(null);
    }

    private TranscriptCertificate buildCredential(GradeSubmission submission, String supersedesRecordId, String credentialType, String issuer) {
        Instant issuedAt = Instant.now();
        String issuedAtText = issuedAt.toString();
        String recordId = hashService.recordId(submission.id, issuedAtText);
        String studentIdHash = hashService.studentIdHash(submission.studentNo);
        String courseKey = hashService.courseKey(submission.courseOffering.courseCode, submission.courseOffering.termCode);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("credentialType", credentialType == null || credentialType.isBlank() ? "COURSE_GRADE" : credentialType);
        payload.put("recordId", recordId);
        payload.put("schoolName", "区块链课程设计演示大学");
        payload.put("studentNoMasked", hashService.maskStudentNo(submission.studentNo));
        payload.put("studentName", submission.studentName);
        payload.put("courseCode", submission.courseOffering.courseCode);
        payload.put("courseName", submission.courseOffering.courseName);
        payload.put("termCode", submission.courseOffering.termCode);
        payload.put("rawScore", submission.rawScore);
        payload.put("finalGrade", submission.finalGrade);
        payload.put("gradePoint", submission.gradePoint);
        payload.put("issuer", issuer);
        payload.put("issuedAt", issuedAtText);
        payload.put("supersedesRecordId", supersedesRecordId);

        String credentialJson = hashService.canonical(payload);
        TranscriptCertificate credential = new TranscriptCertificate();
        credential.recordId = recordId;
        credential.gradeSubmission = submission;
        credential.credentialType = String.valueOf(payload.get("credentialType"));
        credential.credentialJson = credentialJson;
        credential.digestHex = hashService.digestCredentialJson(credentialJson);
        credential.studentIdHash = studentIdHash;
        credential.courseKey = courseKey;
        credential.supersedesRecordId = supersedesRecordId;
        credential.recordStatus = RecordStatus.ACTIVE;
        credential.chainStatus = ChainStatus.PENDING_CHAIN;
        credential.issuedAt = issuedAt;
        return credential;
    }

    private ChainAnchorTask newTask(String type, String recordId, String payload) {
        ChainAnchorTask task = new ChainAnchorTask();
        task.bizType = type;
        task.recordId = recordId;
        task.idempotencyKey = type + ":" + recordId;
        task.payloadJson = payload;
        return task;
    }

    private void markAnchored(GradeSubmission submission, TranscriptCertificate credential, ChainAnchorTask task, ChainReceipt receipt) {
        credential.chainStatus = ChainStatus.ANCHORED;
        credential.txHash = receipt.txHash();
        credential.blockNo = receipt.blockNo();
        submission.chainStatus = ChainStatus.ANCHORED;
        submission.txHash = receipt.txHash();
        submission.blockNo = receipt.blockNo();
        task.status = TaskStatus.SUCCESS;
        task.txHash = receipt.txHash();
        task.blockNo = receipt.blockNo();
    }

    private void markFailed(TranscriptCertificate credential, ChainAnchorTask task, Exception ex) {
        credential.chainStatus = ChainStatus.FAILED;
        credential.gradeSubmission.chainStatus = ChainStatus.FAILED;
        task.status = TaskStatus.FAILED;
        task.errorCode = ex.getClass().getSimpleName();
        task.errorMessage = ex.getMessage();
    }

    public CredentialView toView(TranscriptCertificate credential) {
        GradeSubmission submission = credential.gradeSubmission;
        CourseOffering course = submission.courseOffering;
        return new CredentialView(
                credential.id,
                credential.recordId,
                submission.id,
                credential.credentialType,
                hashService.maskStudentNo(submission.studentNo),
                submission.studentName,
                course.courseName,
                course.termCode,
                credential.credentialJson,
                credential.digestHex,
                credential.studentIdHash,
                credential.courseKey,
                credential.supersedesRecordId,
                credential.supersededByRecordId,
                credential.recordStatus,
                credential.chainStatus,
                credential.txHash,
                credential.blockNo,
                credential.issuedAt,
                credential.revokedAt
        );
    }

    private record GradeSubmissionServicePayload(GradeSubmission submission) {
        Map<String, Object> payload() {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("courseCode", submission.courseOffering.courseCode);
            payload.put("termCode", submission.courseOffering.termCode);
            payload.put("studentNo", submission.studentNo);
            payload.put("rawScore", submission.rawScore);
            payload.put("finalGrade", submission.finalGrade);
            payload.put("gradePoint", submission.gradePoint);
            return payload;
        }
    }
}
