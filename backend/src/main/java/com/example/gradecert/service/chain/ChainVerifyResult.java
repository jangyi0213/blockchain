package com.example.gradecert.service.chain;

public record ChainVerifyResult(
        boolean valid,
        String status,
        String issuer,
        String metadataUri,
        String supersedes
) {
}

