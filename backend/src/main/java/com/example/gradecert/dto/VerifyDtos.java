package com.example.gradecert.dto;

public final class VerifyDtos {
    private VerifyDtos() {
    }

    public record VerifyRequest(String recordId, String credentialJson, String digestHex) {
    }

    public record VerifyResponse(
            boolean valid,
            String resultCode,
            String recordStatus,
            String chainStatus,
            String digestHex,
            boolean digestMatched,
            boolean chainAccepted,
            String txHash,
            Long blockNo,
            String supersedesRecordId,
            String chainSupersedesRecordId,
            String chainIssuer,
            String metadataUri,
            String chainMode,
            String chainId,
            String rpcUrl,
            String contractAddress,
            String message
    ) {
    }
}
