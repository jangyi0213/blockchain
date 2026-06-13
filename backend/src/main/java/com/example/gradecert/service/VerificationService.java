package com.example.gradecert.service;

import com.example.gradecert.common.BusinessException;
import com.example.gradecert.domain.RecordStatus;
import com.example.gradecert.dto.CredentialDtos.CredentialView;
import com.example.gradecert.dto.VerifyDtos.VerifyRequest;
import com.example.gradecert.dto.VerifyDtos.VerifyResponse;
import com.example.gradecert.service.chain.ChainGateway;
import com.example.gradecert.service.chain.ChainVerifyResult;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class VerificationService {
    private static final String ZERO_BYTES32 = "0x0000000000000000000000000000000000000000000000000000000000000000";

    private final CredentialService credentialService;
    private final HashService hashService;
    private final ChainGateway chainGateway;
    private final AuditService auditService;

    @Value("${chain.mode:mock}")
    private String chainMode;

    @Value("${chain.chain-id:31337}")
    private String chainId;

    @Value("${chain.rpc-url:http://127.0.0.1:8545}")
    private String rpcUrl;

    @Value("${chain.contract-address:}")
    private String contractAddress;

    public VerificationService(
            CredentialService credentialService,
            HashService hashService,
            ChainGateway chainGateway,
            AuditService auditService
    ) {
        this.credentialService = credentialService;
        this.hashService = hashService;
        this.chainGateway = chainGateway;
        this.auditService = auditService;
    }

    public VerifyResponse verify(VerifyRequest request, HttpServletRequest servletRequest) {
        if (request.recordId() == null || request.recordId().isBlank()) {
            throw new BusinessException("recordId 不能为空");
        }
        String digest = resolveDigest(request);
        CredentialView credential = credentialService.publicDetail(request.recordId());
        String ip = servletRequest == null ? "" : servletRequest.getRemoteAddr();
        if (credential == null) {
            auditService.verification(request.recordId(), requestType(request), "NOT_FOUND", ip);
            return new VerifyResponse(
                    false,
                    "NOT_FOUND",
                    "NONE",
                    "NONE",
                    digest,
                    false,
                    false,
                    null,
                    null,
                    null,
                    null,
                    "",
                    "",
                    chainMode,
                    chainId,
                    rpcUrl,
                    configuredContractAddress(),
                    "链下凭证不存在"
            );
        }

        ChainVerifyResult chainResult = chainGateway.verify(request.recordId(), digest);
        String resultCode;
        boolean valid = false;
        boolean digestMatched = credential.digestHex().equalsIgnoreCase(digest);
        if (credential.recordStatus() == RecordStatus.REVOKED || credential.recordStatus() == RecordStatus.SUPERSEDED) {
            resultCode = credential.recordStatus().name();
        } else if (!digestMatched) {
            resultCode = "MISMATCH";
        } else if (!chainResult.valid()) {
            resultCode = "CHAIN_REJECTED";
        } else {
            resultCode = "VALID";
            valid = true;
        }

        auditService.verification(request.recordId(), requestType(request), resultCode, ip);
        auditService.log("VERIFY", "CREDENTIAL", request.recordId(), resultCode, "公开验真");
        return new VerifyResponse(
                valid,
                resultCode,
                credential.recordStatus().name(),
                chainResult.status(),
                digest,
                digestMatched,
                chainResult.valid(),
                credential.txHash(),
                credential.blockNo(),
                credential.supersedesRecordId(),
                normalizeBytes32(chainResult.supersedes()),
                chainResult.issuer(),
                chainResult.metadataUri(),
                chainMode,
                chainId,
                rpcUrl,
                configuredContractAddress(),
                valid ? "凭证有效，摘要与链上记录一致" : "凭证未通过验真"
        );
    }

    private String resolveDigest(VerifyRequest request) {
        if (request.credentialJson() != null && !request.credentialJson().isBlank()) {
            return hashService.digestCredentialJson(request.credentialJson());
        }
        if (request.digestHex() != null && !request.digestHex().isBlank()) {
            return request.digestHex();
        }
        throw new BusinessException("credentialJson 和 digestHex 至少提供一个");
    }

    private String requestType(VerifyRequest request) {
        return request.credentialJson() == null || request.credentialJson().isBlank() ? "DIGEST" : "JSON";
    }

    private String normalizeBytes32(String value) {
        if (value == null || value.isBlank() || ZERO_BYTES32.equalsIgnoreCase(value)) {
            return null;
        }
        return value;
    }

    private String configuredContractAddress() {
        return contractAddress == null ? "" : contractAddress;
    }
}
