# Progress

## 2026-06-10

- Read the existing research report with explicit UTF-8 after detecting PowerShell encoding issues.
- Confirmed the workspace is not a Git repository.
- Confirmed required local development tools are installed.
- Started implementation from the approved MVP plan.
- First backend compile found Web3j 4.14.0 is Java 21 bytecode while local Java is 17; backend dependency adjusted to Web3j 4.12.0 for Java 17 compatibility.
- Implemented the development document, Hardhat contract module, Spring Boot backend, Vue3 frontend, Docker Compose MySQL, and automated tests.
- Verified so far:
  - `chain`: `npm test` passed.
  - `backend`: `mvn test` passed.
  - `frontend`: `npm run build` passed.
- Started Hardhat node, deployed `GradeCredentialRegistry` at `0x5FbDB2315678afecb367f032d93F642f64180aa3`, started backend in `local + web3j` mode, and started frontend at `http://127.0.0.1:5173/`.
- HTTP workflow passed against the running backend and Hardhat chain: create grade -> approve -> issue -> verify returned `VALID` with chain status `ANCHORED`.
- Playwright desktop and mobile checks passed with no current console errors.

## 2026-06-10 continuation

- Goal resumed: upgrade the existing MVP into a course-deliverable demonstration system.
- Planning catchup ran; no native Codex session catchup was available.
- Confirmed the directory is still not a Git repository.
- Read existing plan/findings/progress and began Phase 7 course-deliverable audit.
- Started a read-only explorer subagent to independently identify high-impact course delivery gaps.
- Read the development document and current Vue API/workbench implementation.
- Identified the next upgrade candidate: guided classroom demo flow plus visible system readiness/overview.
- Read frontend styling and backend auth/config files.
- Decided that a system overview endpoint should be read-only and must not expose the chain private key.
- Completed Phase 7 audit and moved to Phase 8 implementation.
- Added backend `/api/system/overview`, repository count methods, auth whitelist, and MockMvc coverage.
- Added frontend system overview type/API, demo cockpit tab, one-click golden path, and responsive cockpit styles.
- Added `README.md` course runbook and updated `deep-research-report.md` with the new demo cockpit and system overview endpoint.
- Verification passed:
  - `chain`: `npm test`
  - `backend`: `mvn test`
  - `frontend`: `npm run build`
  - HTTP: `GET /api/system/overview` returned `OK`
  - Browser: Playwright loaded `http://127.0.0.1:5173/`, ran the golden path with all API calls returning 200, and found no console errors.
- Saved screenshots:
  - `desktop-demo-cockpit.png`
  - `desktop-demo-cockpit-final.png`
  - `desktop-demo-cockpit-final-aligned.png`
- Started Phase 10 verification proof upgrade after reading `ChainGateway`, `ChainVerifyResult`, `MockChainGateway`, `Web3jChainGateway`, `VerifyDtos`, and the Solidity contract.
- Completed Phase 10 verification proof upgrade:
  - Extended `VerifyResponse` with chain status, digest match, chain acceptance, chain supersedes, issuer, metadata URI, chain mode, chain ID, RPC URL, and contract address.
  - Updated `VerificationService` to pass through existing `ChainVerifyResult` proof data without exposing secrets.
  - Updated backend workflow tests to assert proof fields.
  - Updated the frontend public verification result panel to display chain proof fields.
  - Updated `README.md` and `deep-research-report.md`.
- Verification passed after Phase 10:
  - `backend`: `mvn test`
  - `frontend`: `npm run build`
  - `chain`: `npm test`
  - Browser: reran the golden path, opened public verification, saw proof fields, all API calls returned 200, and console errors remained 0.
- Saved screenshot:
  - `desktop-verification-proof.png`
- Added backend negative assertions for duplicate credential issue and tampered credential JSON mismatch; reran `backend`: `mvn test` successfully.
