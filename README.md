# WSI HackBar

Android web and API security learning workspace by **Maloy Roy Orko | [Web Security Insights](https://www.websecurityinsights.my.id/)**.

## Phase 5 — 0.5.0

Original Java Android shell, isolated HTML/JavaScript transformation editor, black-and-white theme, user-provided WSI logo, separate tool screens and an HTTPS browser. No account or remote backend.

| Screen | Available now |
|---|---|
| Browser | Explicit HTTPS navigation, back/forward/reload, local practice page, find and bookmarks |
| Local document inspection | Source and link labels for the built-in sample and user-imported text files (rendered as text only) |
| HackBar | Swipeable title and horizontal chips; editable in-memory request, headers, body, cookies and notes |
| Encoder | Offline URL transformations, JSON formatting and UTF-8 hex |
| Practice API Client | REST, SOAP-style and GraphQL-style educational fixtures |
| Interceptor | Holds and edits one in-process request before forwarding or dropping |
| Repeater | Manually repeats an editable fixture request |
| Response preview | Network-disabled render of the last local response |
| Intruder (lab) | Six fixed input-validation cases, results and stop |
| HTTP History | Bounded local practice metadata; filter and export |
| Comparer | Text / normalized JSON comparison |
| Certificate Manager | Public X.509 PEM inspection, dates and SHA-256 fingerprint |
| Hash tools | SHA-256 / SHA-384 / SHA-512 calculation and verification |
| JWT Analyzer | Offline inspection and HS256 / RS256 verification |
| Query manager | In-session named practice templates |
| Cookie inspector | Redacted cookie metadata |
| Security lessons | Defensive web/API lessons and local validation cases |
| Plugin Manager | Signed declarative packages, import/approval, enable/disable/update/uninstall, offline utilities |
| Tools menu | Dedicated native screens |
| Settings | Persisted dark/light selection; privacy controls and protected local records |

Phase 2 adds an in-process practice API client, request hold/edit/forward/drop, manual fixture repetition, escaped response preview and fixed input-validation cases. There is no external HTTP request engine, device-wide interception, certificate installation, arbitrary-target automation or arbitrary plugin code execution. Phase 3 adds offline analysis tools. JWT verification does not validate claims or authorization. Certificate date status does not establish chain trust. History and templates remain session-only; export contains metadata only. The external browser does not inject scripts, retrieve remote page source or enumerate links; JavaScript is disabled for external browsing. Local practice content is bundled and independent of external sites.

## Build

Install Android Studio or Android command-line tools, Android SDK 35, Build Tools 35.0.0, JDK 17 and Gradle 8.9. Open the repository in Android Studio, allow dependency sync and select Run. From the root, with Gradle on PATH:

```sh
gradle :app:assembleDebug :app:lintDebug
```

Expected APK: `app/build/outputs/apk/debug/app-debug.apk`. No Gradle wrapper or prebuilt APK is included. The GitHub Actions workflow installs the required tooling and uploads the debug APK after successful compilation and lint.

## Local checks

```sh
python3 tests/verify.py
node --test tests/editor.test.cjs
java tests/SyntaxCheck.java app/src/main/java/id/my/websecurityinsights/hackbar/*.java
java tests/RunPolicyTests.java
```

See [Phase 1](docs/PHASE1.md), [Phase 2](docs/PHASE2.md), [Phase 3](docs/PHASE3.md), [Phase 4](docs/PHASE4.md), [Phase 5](docs/PHASE5.md), [plugin SDK](plugin-sdk/README.md) and [architecture](docs/ARCHITECTURE.md).

## Security and device testing

App-private bookmark and plugin records use Android Keystore-backed AES-GCM authenticated encryption. Drafts and live URLs are not persisted in saved state. Privacy controls clear local session data, browsing data and stored plugin approvals. The Android Compatibility workflow exercises native navigation, rotation and Keystore storage on API 26 and 35 emulators. Real-device checks remain required.

## Attribution

Inspired by the concepts of DH-HackBar and Burp Suite. Neither product's application source, APK, interface assets nor payload collection is distributed. The supplied WSI logo is a project brand asset, not third-party application artwork. The repository retains its existing CC0 1.0 license for original code; logo rights remain with Web Security Insights.
