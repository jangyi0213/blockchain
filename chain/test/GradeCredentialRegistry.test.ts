import { expect } from "chai";
import { network } from "hardhat";

const { ethers } = await network.create();

const ZERO_BYTES32 = "0x0000000000000000000000000000000000000000000000000000000000000000";

function id(label: string) {
  return ethers.keccak256(ethers.toUtf8Bytes(label));
}

describe("GradeCredentialRegistry", function () {
  async function deployRegistry() {
    const [owner, issuer, stranger] = await ethers.getSigners();
    const Registry = await ethers.getContractFactory("GradeCredentialRegistry");
    const registry = await Registry.deploy(await issuer.getAddress());
    await registry.waitForDeployment();
    return { registry, owner, issuer, stranger };
  }

  it("issues and verifies an active credential", async function () {
    const { registry, issuer } = await deployRegistry();
    const recordId = id("record-1");
    const digest = id("digest-1");

    await expect(
      registry.connect(issuer).issueCredential(
        recordId,
        id("student-1"),
        id("course-1"),
        digest,
        "db://credential/1",
        ZERO_BYTES32
      )
    ).to.emit(registry, "CredentialIssued");

    const result = await registry.verifyCredential(recordId, digest);
    expect(result.valid).to.equal(true);
    expect(result.status).to.equal(1n);
  });

  it("rejects duplicate record IDs", async function () {
    const { registry, issuer } = await deployRegistry();
    const recordId = id("record-duplicate");

    await registry.connect(issuer).issueCredential(
      recordId,
      id("student"),
      id("course"),
      id("digest"),
      "db://credential/dup",
      ZERO_BYTES32
    );

    await expect(
      registry.connect(issuer).issueCredential(
        recordId,
        id("student"),
        id("course"),
        id("digest-2"),
        "db://credential/dup2",
        ZERO_BYTES32
      )
    ).to.be.revertedWithCustomError(registry, "CredentialExists");
  });

  it("rejects unauthorized issuers", async function () {
    const { registry, stranger } = await deployRegistry();

    await expect(
      registry.connect(stranger).issueCredential(
        id("record-2"),
        id("student-2"),
        id("course-2"),
        id("digest-2"),
        "db://credential/2",
        ZERO_BYTES32
      )
    ).to.be.revertedWithCustomError(registry, "NotIssuer");
  });

  it("revokes credentials and fails verification", async function () {
    const { registry, issuer } = await deployRegistry();
    const recordId = id("record-revoke");
    const digest = id("digest-revoke");

    await registry.connect(issuer).issueCredential(
      recordId,
      id("student-revoke"),
      id("course-revoke"),
      digest,
      "db://credential/revoke",
      ZERO_BYTES32
    );
    await expect(registry.connect(issuer).revokeCredential(recordId, 1)).to.emit(
      registry,
      "CredentialRevoked"
    );

    const result = await registry.verifyCredential(recordId, digest);
    expect(result.valid).to.equal(false);
    expect(result.status).to.equal(2n);
  });

  it("corrects by revoking old record and issuing a new version", async function () {
    const { registry, issuer } = await deployRegistry();
    const oldRecordId = id("record-old");
    const newRecordId = id("record-new");
    const oldDigest = id("digest-old");
    const newDigest = id("digest-new");

    await registry.connect(issuer).issueCredential(
      oldRecordId,
      id("student-correct"),
      id("course-correct"),
      oldDigest,
      "db://credential/old",
      ZERO_BYTES32
    );

    await expect(
      registry.connect(issuer).correctCredential(
        oldRecordId,
        newRecordId,
        id("student-correct"),
        id("course-correct"),
        newDigest,
        "db://credential/new"
      )
    ).to.emit(registry, "CredentialCorrected");

    const oldResult = await registry.verifyCredential(oldRecordId, oldDigest);
    const newResult = await registry.verifyCredential(newRecordId, newDigest);
    expect(oldResult.valid).to.equal(false);
    expect(oldResult.status).to.equal(2n);
    expect(newResult.valid).to.equal(true);
    expect(newResult.supersedes).to.equal(oldRecordId);
  });
});
