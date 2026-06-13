package com.example.gradecert.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "grade_submission")
public class GradeSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    public CourseOffering courseOffering;

    @Column(nullable = false, length = 64)
    public String studentNo;

    @Column(nullable = false, length = 64)
    public String studentName;

    @Column(nullable = false, precision = 5, scale = 2)
    public BigDecimal rawScore;

    @Column(nullable = false, length = 8)
    public String finalGrade;

    @Column(nullable = false, precision = 3, scale = 1)
    public BigDecimal gradePoint;

    @Column(length = 255)
    public String remark;

    @Column(nullable = false, length = 64)
    public String submittedBy;

    @Column(length = 64)
    public String approvedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    public ApprovalStatus approvalStatus = ApprovalStatus.SUBMITTED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    public ChainStatus chainStatus = ChainStatus.NONE;

    @Column(length = 66)
    public String txHash;

    public Long blockNo;

    @Column(length = 66)
    public String digestHex;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();

    public Instant approvedAt;
}
