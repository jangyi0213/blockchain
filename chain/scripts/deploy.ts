import { network } from "hardhat";
import { mkdirSync, writeFileSync } from "node:fs";
import { dirname } from "node:path";

const { ethers } = await network.create();

async function main() {
  const [issuer] = await ethers.getSigners();
  const issuerAddress = await issuer.getAddress();
  const Registry = await ethers.getContractFactory("GradeCredentialRegistry");
  const registry = await Registry.deploy(issuerAddress);

  await registry.waitForDeployment();
  const contractAddress = await registry.getAddress();

  console.log("GradeCredentialRegistry deployed to:", contractAddress);
  console.log("Initial issuer:", issuerAddress);

  if (process.env.CHAIN_CONTRACT_ENV_FILE) {
    const envFile = process.env.CHAIN_CONTRACT_ENV_FILE;
    mkdirSync(dirname(envFile), { recursive: true });
    writeFileSync(
      envFile,
      [
        `CHAIN_CONTRACT_ADDRESS=${contractAddress}`,
        `CHAIN_DEPLOYER_ADDRESS=${issuerAddress}`,
        ""
      ].join("\n"),
      "utf8"
    );
    console.log("Wrote contract env file:", envFile);
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
