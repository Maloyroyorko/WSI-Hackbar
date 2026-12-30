# Phase 4 — Plugin ecosystem (M17–M19)

| Milestone | Implementation |
|---|---|
| M17 | Versioned .wsi-plugin format, strict bounded JSON parser, exact ZIP entry contract, SHA-256 integrity verification, RSA signature verification and signer fingerprint |
| M18 | Plugin Manager import/review, explicit approval, enable/disable/run, same-signer higher-version updates, uninstallation, persisted state and offline operation broker |
| M19 | Developer SDK manual, signing/packaging CLI, example source and signed bundled JSON formatter |

Plugins are data-only. No arbitrary scripting, code loading, network capability, file access or access to session history, credentials or keys. Automatic downgrades are rejected. Signer trust is user approval of a fingerprint; identity is not independently certified.

Verification: Java fixture tests exercise valid package, offline formatting, disabled state, upgrade, downgrade rejection, different-signer rejection, tampering, malicious archive paths, unknown operations, capability violation and size limits. Device UI and persistence smoke tests remain scheduled for Phase 5.
