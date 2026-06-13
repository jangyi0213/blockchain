package com.example.gradecert.service.chain;

import java.math.BigInteger;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.FunctionReturnDecoder;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Address;
import org.web3j.abi.datatypes.Bool;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Type;
import org.web3j.abi.datatypes.Utf8String;
import org.web3j.abi.datatypes.generated.Bytes32;
import org.web3j.abi.datatypes.generated.Uint8;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.request.Transaction;
import org.web3j.protocol.core.methods.response.EthCall;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.protocol.http.HttpService;
import org.web3j.tx.RawTransactionManager;
import org.web3j.tx.TransactionManager;
import org.web3j.tx.gas.DefaultGasProvider;
import org.web3j.tx.response.PollingTransactionReceiptProcessor;
import org.web3j.tx.response.TransactionReceiptProcessor;
import org.web3j.utils.Numeric;

@Service
@ConditionalOnProperty(name = "chain.mode", havingValue = "web3j")
public class Web3jChainGateway implements ChainGateway {
    private static final String ZERO_BYTES32 = "0x0000000000000000000000000000000000000000000000000000000000000000";

    private final Web3j web3j;
    private final TransactionManager txManager;
    private final TransactionReceiptProcessor receiptProcessor;
    private final DefaultGasProvider gasProvider = new DefaultGasProvider();
    private final String contractAddress;
    private final String fromAddress;

    public Web3jChainGateway(
            @Value("${chain.rpc-url}") String rpcUrl,
            @Value("${chain.contract-address}") String contractAddress,
            @Value("${chain.private-key}") String privateKey,
            @Value("${chain.chain-id}") long chainId
    ) {
        if (contractAddress == null || contractAddress.isBlank()) {
            throw new IllegalStateException("CHAIN_CONTRACT_ADDRESS 未配置");
        }
        if (privateKey == null || privateKey.isBlank()) {
            throw new IllegalStateException("CHAIN_PRIVATE_KEY 未配置");
        }
        this.web3j = Web3j.build(new HttpService(rpcUrl));
        Credentials credentials = Credentials.create(privateKey);
        this.fromAddress = credentials.getAddress();
        this.txManager = new RawTransactionManager(web3j, credentials, chainId);
        this.receiptProcessor = new PollingTransactionReceiptProcessor(web3j, 1000, 30);
        this.contractAddress = contractAddress;
    }

    @Override
    public ChainReceipt issue(ChainIssueCommand command) {
        Function function = new Function(
                "issueCredential",
                List.of(
                        bytes32(command.recordId()),
                        bytes32(command.studentIdHash()),
                        bytes32(command.courseKey()),
                        bytes32(command.gradeDigest()),
                        new Utf8String(command.metadataUri()),
                        bytes32(command.supersedes() == null || command.supersedes().isBlank() ? ZERO_BYTES32 : command.supersedes())
                ),
                List.of()
        );
        return send(function);
    }

    @Override
    public ChainReceipt revoke(String recordId, int revokeCode) {
        Function function = new Function(
                "revokeCredential",
                List.of(bytes32(recordId), new Uint8(BigInteger.valueOf(revokeCode))),
                List.of()
        );
        return send(function);
    }

    @Override
    public ChainReceipt correct(ChainCorrectCommand command) {
        Function function = new Function(
                "correctCredential",
                List.of(
                        bytes32(command.oldRecordId()),
                        bytes32(command.newRecordId()),
                        bytes32(command.studentIdHash()),
                        bytes32(command.courseKey()),
                        bytes32(command.gradeDigest()),
                        new Utf8String(command.metadataUri())
                ),
                List.of()
        );
        return send(function);
    }

    @Override
    public ChainVerifyResult verify(String recordId, String expectedDigest) {
        Function function = new Function(
                "verifyCredential",
                List.of(bytes32(recordId), bytes32(expectedDigest)),
                List.of(
                        new TypeReference<Bool>() {},
                        new TypeReference<Uint8>() {},
                        new TypeReference<Address>() {},
                        new TypeReference<Utf8String>() {},
                        new TypeReference<Bytes32>() {}
                )
        );
        try {
            String encoded = FunctionEncoder.encode(function);
            EthCall response = web3j.ethCall(
                    Transaction.createEthCallTransaction(fromAddress, contractAddress, encoded),
                    DefaultBlockParameterName.LATEST
            ).send();
            List<Type> values = FunctionReturnDecoder.decode(response.getValue(), function.getOutputParameters());
            boolean valid = ((Bool) values.get(0)).getValue();
            int statusCode = ((Uint8) values.get(1)).getValue().intValue();
            String issuer = ((Address) values.get(2)).getValue();
            String metadataUri = ((Utf8String) values.get(3)).getValue();
            String supersedes = Numeric.toHexString(((Bytes32) values.get(4)).getValue());
            return new ChainVerifyResult(valid, statusName(statusCode), issuer, metadataUri, supersedes);
        } catch (Exception ex) {
            throw new IllegalStateException("链上验真失败: " + ex.getMessage(), ex);
        }
    }

    private ChainReceipt send(Function function) {
        try {
            String encoded = FunctionEncoder.encode(function);
            EthSendTransaction sent = txManager.sendTransaction(
                    gasProvider.getGasPrice(),
                    gasProvider.getGasLimit(),
                    contractAddress,
                    encoded,
                    BigInteger.ZERO
            );
            if (sent.hasError()) {
                throw new IllegalStateException(sent.getError().getMessage());
            }
            TransactionReceipt receipt = receiptProcessor.waitForTransactionReceipt(sent.getTransactionHash());
            return new ChainReceipt(receipt.getTransactionHash(), receipt.getBlockNumber().longValue());
        } catch (Exception ex) {
            throw new IllegalStateException("链上交易失败: " + ex.getMessage(), ex);
        }
    }

    private Bytes32 bytes32(String hex) {
        byte[] bytes = Numeric.hexStringToByteArray(hex);
        if (bytes.length != 32) {
            throw new IllegalArgumentException("bytes32 参数长度错误: " + hex);
        }
        return new Bytes32(bytes);
    }

    private String statusName(int statusCode) {
        return switch (statusCode) {
            case 1 -> "ACTIVE";
            case 2 -> "REVOKED";
            default -> "NONE";
        };
    }
}
