package com.example.gradecert.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audit_log")
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 64)
    public String actor;

    @Column(nullable = false, length = 32)
    public String action;

    @Column(nullable = false, length = 32)
    public String targetType;

    @Column(length = 80)
    public String targetId;

    @Column(nullable = false, length = 24)
    public String resultCode;

    @Column(length = 512)
    public String detail;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();
}

