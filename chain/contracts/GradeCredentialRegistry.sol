// SPDX-License-Identifier: MIT
pragma solidity ^0.8.28;

contract GradeCredentialRegistry {
    enum Status {
        None,
        Active,
        Revoked
    }

    struct Credential {
        bytes32 recordId;
        bytes32 studentIdHash;
        bytes32 courseKey;
        bytes32 gradeDigest;
        string metadataURI;
        address issuer;
        uint64 issuedAt;
        uint64 updatedAt;
        Status status;
        bytes32 supersedes;
        uint8 revokeCode;
    }

    address public owner;
    mapping(address => bool) public issuers;
    mapping(bytes32 => Credential) private credentials;

    event OwnerTransferred(address indexed oldOwner, address indexed newOwner);
    event IssuerGranted(address indexed issuer);
    event IssuerRevoked(address indexed issuer);

    event CredentialIssued(
        bytes32 indexed recordId,
        bytes32 indexed studentIdHash,
        bytes32 indexed courseKey,
        bytes32 gradeDigest,
        address issuer,
        string metadataURI,
        bytes32 supersedes
    );

    event CredentialRevoked(
        bytes32 indexed recordId,
        uint8 revokeCode,
        address indexed operator
    );

    event CredentialCorrected(
        bytes32 indexed oldRecordId,
        bytes32 indexed newRecordId,
        address indexed operator
    );

    error NotOwner();
    error NotIssuer();
    error InvalidAddress();
    error CredentialExists();
    error CredentialNotFound();
    error CredentialNotActive();

    modifier onlyOwner() {
        if (msg.sender != owner) revert NotOwner();
        _;
    }

    modifier onlyIssuer() {
        if (!issuers[msg.sender]) revert NotIssuer();
        _;
    }

    constructor(address initialIssuer) {
        if (initialIssuer == address(0)) revert InvalidAddress();
        owner = msg.sender;
        issuers[initialIssuer] = true;
        emit IssuerGranted(initialIssuer);
    }

    function transferOwnership(address newOwner) external onlyOwner {
        if (newOwner == address(0)) revert InvalidAddress();
        address oldOwner = owner;
        owner = newOwner;
        emit OwnerTransferred(oldOwner, newOwner);
    }

    function grantIssuer(address issuer) external onlyOwner {
        if (issuer == address(0)) revert InvalidAddress();
        issuers[issuer] = true;
        emit IssuerGranted(issuer);
    }

    function revokeIssuer(address issuer) external onlyOwner {
        if (issuer == address(0)) revert InvalidAddress();
        issuers[issuer] = false;
        emit IssuerRevoked(issuer);
    }

    function issueCredential(
        bytes32 recordId,
        bytes32 studentIdHash,
        bytes32 courseKey,
        bytes32 gradeDigest,
        string calldata metadataURI,
        bytes32 supersedes
    ) external onlyIssuer {
        _issue(recordId, studentIdHash, courseKey, gradeDigest, metadataURI, supersedes);
    }

    function correctCredential(
        bytes32 oldRecordId,
        bytes32 newRecordId,
        bytes32 studentIdHash,
        bytes32 courseKey,
        bytes32 gradeDigest,
        string calldata metadataURI
    ) external onlyIssuer {
        Credential storage oldCred = credentials[oldRecordId];
        if (oldCred.status == Status.None) revert CredentialNotFound();
        if (oldCred.status != Status.Active) revert CredentialNotActive();

        oldCred.status = Status.Revoked;
        oldCred.updatedAt = uint64(block.timestamp);
        oldCred.revokeCode = 2;

        _issue(newRecordId, studentIdHash, courseKey, gradeDigest, metadataURI, oldRecordId);
        emit CredentialCorrected(oldRecordId, newRecordId, msg.sender);
    }

    function revokeCredential(bytes32 recordId, uint8 revokeCode) external onlyIssuer {
        Credential storage cred = credentials[recordId];
        if (cred.status == Status.None) revert CredentialNotFound();
        if (cred.status != Status.Active) revert CredentialNotActive();

        cred.status = Status.Revoked;
        cred.updatedAt = uint64(block.timestamp);
        cred.revokeCode = revokeCode;

        emit CredentialRevoked(recordId, revokeCode, msg.sender);
    }

    function getCredential(bytes32 recordId) external view returns (Credential memory) {
        Credential memory cred = credentials[recordId];
        if (cred.status == Status.None) revert CredentialNotFound();
        return cred;
    }

    function verifyCredential(bytes32 recordId, bytes32 expectedDigest)
        external
        view
        returns (
            bool valid,
            Status status,
            address issuer,
            string memory metadataURI,
            bytes32 supersedes
        )
    {
        Credential memory cred = credentials[recordId];
        if (cred.status == Status.None) {
            return (false, Status.None, address(0), "", bytes32(0));
        }

        bool digestMatch = cred.gradeDigest == expectedDigest;
        bool active = cred.status == Status.Active;
        return (digestMatch && active, cred.status, cred.issuer, cred.metadataURI, cred.supersedes);
    }

    function _issue(
        bytes32 recordId,
        bytes32 studentIdHash,
        bytes32 courseKey,
        bytes32 gradeDigest,
        string calldata metadataURI,
        bytes32 supersedes
    ) internal {
        if (credentials[recordId].status != Status.None) revert CredentialExists();

        credentials[recordId] = Credential({
            recordId: recordId,
            studentIdHash: studentIdHash,
            courseKey: courseKey,
            gradeDigest: gradeDigest,
            metadataURI: metadataURI,
            issuer: msg.sender,
            issuedAt: uint64(block.timestamp),
            updatedAt: uint64(block.timestamp),
            status: Status.Active,
            supersedes: supersedes,
            revokeCode: 0
        });

        emit CredentialIssued(
            recordId,
            studentIdHash,
            courseKey,
            gradeDigest,
            msg.sender,
            metadataURI,
            supersedes
        );
    }
}

