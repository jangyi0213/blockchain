package com.example.gradecert.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "transcript_certificate")
public class TranscriptCertificate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true, length = 66)
    public String recordId;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    public GradeSubmission gradeSubmission;

    @Column(nullable = false, length = 32)
    public String credentialType;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    public String credentialJson;

    @Column(nullable = false, length = 66)
    public String digestHex;

    @Column(nullable = false, length = 66)
    public String studentIdHash;

    @Column(nullable = false, length = 66)
    public String courseKey;

    @Column(length = 66)
    public String supersedesRecordId;

    @Column(length = 66)
    public String supersededByRecordId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    public RecordStatus recordStatus = RecordStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    public ChainStatus chainStatus = ChainStatus.PENDING_CHAIN;

    @Column(length = 66)
    public String txHash;

    public Long blockNo;

    @Column(nullable = false)
    public Instant issuedAt;

    public Instant revokedAt;
}
