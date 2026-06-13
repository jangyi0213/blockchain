# Task Plan

Goal: Continue upgrading the blockchain course-grade credential system in `D:\desktop\区块链` into a course-deliverable demonstration system, not just a demo.

## Phases

| Phase | Status | Notes |
|---|---|---|
| 1. Grounding | complete | Workspace originally had only `deep-research-report.md`; not a Git repo. Java 17, Maven, Node 24, npm, Docker, Python are available. |
| 2. Development document | complete | Overwrote `deep-research-report.md` with an implementation-focused Chinese development document. |
| 3. Smart contract | complete | Added Hardhat local-chain project, contract, deploy script, and tests. |
| 4. Backend | complete | Added Spring Boot API, MySQL schema/seed data, Web3j-compatible chain adapter, and tests. |
| 5. Frontend | complete | Added Vue3/Vite operational dashboard and public verification flow. |
| 6. Verification | complete | Contract tests, backend tests, frontend build, HTTP workflow, and Playwright desktop/mobile checks passed. |
| 7. Course-deliverable audit | complete | Selected the highest-impact gap: repeatable classroom golden path plus visible system readiness. |
| 8. Demonstration workflow upgrade | complete | Added public system overview API, frontend demo cockpit, one-click golden path, and course runbook. |
| 9. Documentation and verification refresh | complete | Updated run/demo instructions and re-ran contract, backend, frontend, HTTP, and browser checks. |
| 10. Verification proof upgrade | complete | Surfaced chain proof fields in public verification: chain status, issuer, metadata URI, digest match, network, and contract evidence. |

## Decisions

- Keep the original report path and maintain it as the implementation document.
- Use Hardhat local chain for the course MVP instead of FISCO BCOS.
- Use local demo JWT-like tokens and role headers instead of CAS/OIDC.
- Keep MinIO/PDF/GraphQL/VC as extensions, not MVP dependencies.
- Treat the next iteration as a course delivery pass: prioritize repeatable demo flow, visible system status, seeded personas/data, and reviewer-friendly documentation before adding broad production integrations.

## Errors Encountered

| Error | Attempt | Resolution |
|---|---|---|
| `git status` failed | Checked repo status | Directory is not a Git repository; proceed without Git diff safety. |
| PowerShell default read garbled Chinese | First read used default encoding | Re-read with explicit UTF-8. |
| Web3j 4.14.0 would not compile on Java 17 | Maven compile | Switched backend implementation to Web3j 4.12.0 and documented the Java 17 compatibility choice. |
| Vite tried to parse `.vue` as plain JS | Frontend build | Fixed config from `plugins: [vue]` to `plugins: [vue()]`. |
| JPA lazy proxy public-field reads returned null course fields | Backend workflow test | Switched MVP associations to eager loading for `GradeSubmission.courseOffering` and `TranscriptCertificate.gradeSubmission`. |
| Docker Desktop pipe unavailable | `docker compose up` | Added `application-local.yml` H2 fallback so local browser verification can run without Docker. |
| Plan patch failed on garbled path text | Tried a targeted patch | Rewrote the planning files with clean UTF-8 content and kept prior conclusions. |
| `Start-Process` failed for npm through PowerShell shim | Tried to restart backend and frontend together | Backend started; frontend was restarted separately through `npm.cmd`. |
| Backend restart command returned non-zero despite successful start | Restarted backend after Phase 10 | Verified port 8080 and logs; new Spring Boot process was running with updated classes. |
