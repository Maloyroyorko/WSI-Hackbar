# Phase 6 — Release preparation (M25–M27)

| Milestone | Implementation |
|---|---|
| M25 | Release build, alignment, signing verification, package metadata, SHA-256 checksum and runtime dependency inventory workflow. Separate disposable candidate and owner-signing paths. |
| M26 | Repository README, user manual, plugin SDK manual, architecture, security policy, privacy policy, release guide and release notes. |
| M27 | v1.0.0 source version, regression/build and emulator workflows, verified release packaging, explicit gated owner-signed release publisher. |

The owner must provide a persistent release-signing identity through repository secrets and complete physical-device verification before a stable release is published. A successful test-signed build verifies packaging and signing mechanics, not long-term update compatibility. Check the actual workflow result and GitHub Releases page rather than assume publication.
