package com.example.gradecert.service.chain;

public interface ChainGateway {
    ChainReceipt issue(ChainIssueCommand command);
    ChainReceipt revoke(String recordId, int revokeCode);
    ChainReceipt correct(ChainCorrectCommand command);
    ChainVerifyResult verify(String recordId, String expectedDigest);
}

