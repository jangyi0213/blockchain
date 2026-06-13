package com.example.gradecert.service.chain;

public record ChainCorrectCommand(
        String oldRecordId,
        String newRecordId,
        String studentIdHash,
        String courseKey,
        String gradeDigest,
        String metadataUri
) {
}

