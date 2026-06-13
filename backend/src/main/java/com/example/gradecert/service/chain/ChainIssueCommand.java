package com.example.gradecert.service.chain;

public record ChainIssueCommand(
        String recordId,
        String studentIdHash,
        String courseKey,
        String gradeDigest,
        String metadataUri,
        String supersedes
) {
}

