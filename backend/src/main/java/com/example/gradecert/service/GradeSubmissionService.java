package com.example.gradecert.service;

import com.example.gradecert.auth.UserSession;
import com.example.gradecert.common.BusinessException;
import com.example.gradecert.domain.*;
import com.example.gradecert.dto.GradeDtos.GradeSubmissionRequest;
import com.example.gradecert.dto.GradeDtos.GradeSubmissionView;
import com.example.gradecert.repository.CourseOfferingRepository;
import com.example.gradecert.repository.GradeSubmissionRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GradeSubmissionService {
    private final GradeSubmissionRepository gradeRepository;
    private final CourseOfferingRepository courseRepository;
    private final AuthService authService;
    private final HashService hashService;
    private final AuditService auditService;

    public GradeSubmissionService(
            GradeSubmissionRepository gradeRepository,
            CourseOfferingRepository courseRepository,
            AuthService authService,
            HashService hashService,
            AuditService auditService
    ) {
        this.gradeRepository = gradeRepository;
        this.courseRepository = courseRepository;
        this.authService = authService;
        this.hashService = hashService;
        this.auditService = auditService;
    }

    @Transactional
    public GradeSubmissionView create(GradeSubmissionRequest request) {
        UserSession user = authService.requireAny(Role.TEACHER, Role.REGISTRAR);
        CourseOffering course = courseRepository.findById(request.courseOfferingId())
                .orElseThrow(() -> new BusinessException("课程不存在"));
        if (user.role() == Role.TEACHER && !course.teacherUsername.equals(user.username())) {
            throw new SecurityException("教师只能录入自己课程的成绩");
        }

        GradeSubmission submission = new GradeSubmission();
        submission.courseOffering = course;
        submission.studentNo = request.studentNo();
        submission.studentName = request.studentName();
        submission.rawScore = request.rawScore();
        submission.finalGrade = request.finalGrade();
        submission.gradePoint = request.gradePoint();
        submission.remark = request.remark();
        submission.submittedBy = user.username();
        submission.digestHex = hashService.digestObject(submissionDigestPayload(submission));
        gradeRepository.save(submission);
        auditService.log("GRADE_SUBMIT", "GRADE", String.valueOf(submission.id), "OK", "提交课程成绩");
        return toView(submission);
    }

    @Transactional
    public GradeSubmissionView approve(Long id) {
        UserSession user = authService.requireAny(Role.REGISTRAR);
        GradeSubmission submission = gradeRepository.findById(id)
                .orElseThrow(() -> new BusinessException("成绩记录不存在"));
        if (submission.approvalStatus != ApprovalStatus.SUBMITTED) {
            throw new BusinessException("只有待审核成绩可以审批");
        }
        submission.approvalStatus = ApprovalStatus.APPROVED;
        submission.approvedBy = user.username();
        submission.approvedAt = Instant.now();
        auditService.log("GRADE_APPROVE", "GRADE", String.valueOf(submission.id), "OK", "教务审核通过");
        return toView(submission);
    }

    @Transactional(readOnly = true)
    public List<GradeSubmissionView> list() {
        UserSession user = authService.currentUser();
        List<GradeSubmission> submissions;
        if (user.role() == Role.TEACHER) {
            submissions = gradeRepository.findBySubmittedByOrderByCreatedAtDesc(user.username());
        } else if (user.role() == Role.STUDENT) {
            submissions = gradeRepository.findByStudentNoOrderByCreatedAtDesc(user.userNo());
        } else {
            submissions = gradeRepository.findAllByOrderByCreatedAtDesc();
        }
        return submissions.stream().map(this::toView).toList();
    }

    public Map<String, Object> submissionDigestPayload(GradeSubmission submission) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("courseCode", submission.courseOffering.courseCode);
        payload.put("termCode", submission.courseOffering.termCode);
        payload.put("studentNo", submission.studentNo);
        payload.put("rawScore", submission.rawScore);
        payload.put("finalGrade", submission.finalGrade);
        payload.put("gradePoint", submission.gradePoint);
        return payload;
    }

    public GradeSubmissionView toView(GradeSubmission submission) {
        CourseOffering course = submission.courseOffering;
        return new GradeSubmissionView(
                submission.id,
                course.id,
                course.courseCode,
                course.courseName,
                course.termCode,
                submission.studentNo,
                submission.studentName,
                submission.rawScore,
                submission.finalGrade,
                submission.gradePoint,
                submission.remark,
                submission.submittedBy,
                submission.approvedBy,
                submission.approvalStatus,
                submission.chainStatus,
                submission.txHash,
                submission.blockNo,
                submission.digestHex,
                submission.createdAt,
                submission.approvedAt
        );
    }
}

