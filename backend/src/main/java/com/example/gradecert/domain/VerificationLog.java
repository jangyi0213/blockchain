package com.example.gradecert.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "verification_log")
public class VerificationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 66)
    public String recordId;

    @Column(nullable = false, length = 16)
    public String requestType;

    @Column(nullable = false, length = 24)
    public String resultCode;

    @Column(length = 64)
    public String ipAddr;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();
}

