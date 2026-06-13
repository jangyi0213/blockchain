package com.example.gradecert.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "chain_anchor_task")
public class ChainAnchorTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 32)
    public String bizType;

    @Column(nullable = false, length = 66)
    public String recordId;

    @Column(nullable = false, unique = true, length = 160)
    public String idempotencyKey;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    public String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    public TaskStatus status = TaskStatus.NEW;

    public int retryCount;

    @Column(length = 66)
    public String txHash;

    public Long blockNo;

    @Column(length = 64)
    public String errorCode;

    @Lob
    @Column(columnDefinition = "TEXT")
    public String errorMessage;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();
}
