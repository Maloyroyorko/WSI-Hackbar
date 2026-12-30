# WSI HackBar v1.0.0

Original Android web and API security learning workbench by Maloy Roy Orko | Web Security Insights.

## Included
- Monochrome native Android interface with hybrid offline editors and a browser-first workspace.
- Isolated practice API client, manual request inspection and replay, fixed input-validation cases, and rendered snapshots.
- Offline history/comparison, public certificate and JWT inspection, encoding, hashing, templates, redacted cookie metadata, lessons and metadata reports.
- Signed declarative plugin SDK and manager.
- Android Keystore-backed private records, privacy controls and bounded file processing.
- Automated JVM/JavaScript regression checks, Android compile/lint and API 26/35 emulator tests.

## Scope and compatibility
The request testing modules are local educational fixtures, not an external interception proxy. No certificate installation, third-party interception, custom payload automation or arbitrary plugin code execution is included. JWT verification is signature-only (HS256/RS256); certificate date validity is not chain trust. Physical devices and owner signing must satisfy the stable-release gate.
