package com.example.gradecert.service.chain;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.web3j.crypto.Hash;

@Service
@ConditionalOnProperty(name = "chain.mode", havingValue = "mock", matchIfMissing = true)
public class MockChainGateway implements ChainGateway {
    private final Map<String, MockRecord> records = new ConcurrentHashMap<>();
    private final AtomicLong block = new AtomicLong(1);

    @Override
    public ChainReceipt issue(ChainIssueCommand command) {
        if (records.containsKey(command.recordId())) {
            throw new IllegalStateException("CredentialExists");
        }
        records.put(command.recordId(), new MockRecord(command.gradeDigest(), "ACTIVE", command.metadataUri(), command.supersedes()));
        return receipt("issue:" + command.recordId());
    }

    @Override
    public ChainReceipt revoke(String recordId, int revokeCode) {
        MockRecord record = records.get(recordId);
        if (record == null) {
            throw new IllegalStateException("CredentialNotFound");
        }
        record.status = "REVOKED";
        return receipt("revoke:" + recordId + ":" + revokeCode);
    }

    @Override
    public ChainReceipt correct(ChainCorrectCommand command) {
        revoke(command.oldRecordId(), 2);
        issue(new ChainIssueCommand(
                command.newRecordId(),
                command.studentIdHash(),
                command.courseKey(),
                command.gradeDigest(),
                command.metadataUri(),
                command.oldRecordId()
        ));
        return receipt("correct:" + command.oldRecordId() + ":" + command.newRecordId());
    }

    @Override
    public ChainVerifyResult verify(String recordId, String expectedDigest) {
        MockRecord record = records.get(recordId);
        if (record == null) {
            return new ChainVerifyResult(false, "NONE", "", "", "");
        }
        boolean valid = "ACTIVE".equals(record.status) && record.digest.equalsIgnoreCase(expectedDigest);
        return new ChainVerifyResult(valid, record.status, "mock-issuer", record.metadataUri, record.supersedes);
    }

    private ChainReceipt receipt(String seed) {
        long blockNo = block.getAndIncrement();
        return new ChainReceipt(Hash.sha3String(seed + ":" + blockNo), blockNo);
    }

    private static class MockRecord {
        String digest;
        String status;
        String metadataUri;
        String supersedes;

        MockRecord(String digest, String status, String metadataUri, String supersedes) {
            this.digest = digest;
            this.status = status;
            this.metadataUri = metadataUri;
            this.supersedes = supersedes;
        }
    }
}

