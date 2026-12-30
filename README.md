<p align="center">
  <img src="app/src/main/res/drawable-nodpi/wsi_logo.webp" width="120" alt="Web Security Insights logo">
</p>

<h1 align="center">WSI HackBar</h1>
<p align="center">Android Web &amp; API Security Learning Workbench</p>
<p align="center"><b>Maloy Roy Orko | <a href="https://www.websecurityinsights.my.id/">Web Security Insights</a></b></p>

## 📥 Download APK — v1.0.0

**[⬇ Download WSI HackBar v1.0.0 APK package](https://github.com/Maloyroyorko/WSI-Hackbar/actions/runs/52740884355/artifacts/18236244403)**

Updated test-signed release candidate with the revised Repeater interface and offline JWT inspector. Build, signature and checksum verification passed. Extract `WSI-HackBar-v1.0.0-test-signed.apk` from the ZIP and install on Android 8.0 or later. GitHub sign-in may be required. If this artifact expires, use the latest successful release-packaging workflow below.

- [GitHub Releases](https://github.com/Maloyroyorko/WSI-Hackbar/releases): owner-signed stable releases, when available.
- [Android Release Packaging](https://github.com/Maloyroyorko/WSI-Hackbar/actions/workflows/release.yml): verified release candidates and checksums.
- [Android CI](https://github.com/Maloyroyorko/WSI-Hackbar/actions/workflows/android.yml): development debug APKs.

The v1.0.0 source version uses Android API 26–35 as the tested compatibility baseline (minSdk 26, target/compileSdk 35). Test-signed candidates and debug APKs are for evaluation only; they do not share a permanent signing identity with an owner-signed release. See the [installation and usage manual](docs/USER_GUIDE.md) and [release guide](docs/RELEASE_GUIDE.md).

[![Android CI](https://github.com/Maloyroyorko/WSI-Hackbar/actions/workflows/android.yml/badge.svg)](https://github.com/Maloyroyorko/WSI-Hackbar/actions/workflows/android.yml)
[![Compatibility](https://github.com/Maloyroyorko/WSI-Hackbar/actions/workflows/compatibility.yml/badge.svg)](https://github.com/Maloyroyorko/WSI-Hackbar/actions/workflows/compatibility.yml)
[![Release packaging](https://github.com/Maloyroyorko/WSI-Hackbar/actions/workflows/release.yml/badge.svg)](https://github.com/Maloyroyorko/WSI-Hackbar/actions/workflows/release.yml)

An independent, native Android workspace with hybrid offline editors, a monochrome interface, an isolated practice service, and signed declarative plugins. No mandatory account, backend or subscription.

## Tools

| Workspace | Functionality |
|---|---|
| Browser | Explicit HTTPS browsing, navigation, find and bookmarks; JavaScript disabled for remote pages |
| HackBar | Swipeable request, header, body, cookie, notes and encoding drafts |
| Local document inspection | Imported HTML source and link labels as text; bundled practice page |
| Practice API Client | In-process REST, SOAP-style and GraphQL-style request/response exercises |
| Interceptor | Manually hold, inspect, edit, forward or drop one cooperating local practice request |
| Repeater | Vertical request/response panes, live fixture preview and manual local send |
| HTTP / JWT Inspector | Offline pasted-message preview, green clickable token highlighting and editable decoded JSON drafts; no token generation or transmission |
| Response renderer | Network-disabled response snapshot |
| Intruder (lab) | Six fixed validation examples with status, size, local timing and cancellation |
| HTTP History | Bounded practice-session metadata, filtering and export |
| Comparer | Text and normalized JSON comparison |
| Certificate Manager | Inspect supplied public X.509 PEM, dates, issuer, subject and fingerprint |
| Encoders / decoders | URL, Base64, UTF-8 hex, binary, byte values, Unicode, HTML entities and JSON formatting |
| Hash tools | SHA-256, SHA-384 and SHA-512 calculation and expected-digest comparison |
| JWT Analyzer | Offline signed token inspection and HS256/RS256 signature verification |
| Query manager | Named session-only practice templates |
| Cookie inspector | Redacted cookie names and flag metadata |
| Security lessons | Defensive web/API guidance and isolated validation exercises |
| Plugin Manager | Signed data-only package import, approval, enable, disable, update, execute and remove |
| Privacy controls | Protected bookmarks/plugin approvals; clear sessions, browsing data and plugin state |

This is a learning workbench, not a general-purpose traffic interception proxy. The request modules do not transmit external HTTP traffic or accept arbitrary destinations; REST/SOAP/GraphQL are educational representations. Intruder runs only fixed local cases. Certificate inspection does not install a CA or establish trust-chain validity. JWT verification is signature-only, not claims validation.

## Architecture

```text
Android native Java UI
  ├── HTTPS browser (no bridge or remote JS)
  ├── Local draft workspace / isolated offline HTML editor
  ├── In-process request and practice service
  ├── Offline security analysis and response preview
  ├── Signed declarative plugin registry
  └── Android Keystore authenticated private storage
```

[Architecture and security boundaries](docs/ARCHITECTURE.md) · [Privacy](PRIVACY.md) · [Security reporting](SECURITY.md)

## Build from source

Requirements: Android Studio or command-line tools, Android SDK and Build Tools 35.0.0, JDK 17, Gradle 8.9.

```sh
gradle :app:assembleDebug :app:lintDebug
gradle :app:assembleRelease :app:lintRelease
```

Outputs: `app/build/outputs/apk/debug/app-debug.apk` and unsigned release APK in `app/build/outputs/apk/release/`. For permanent signing, follow the [release guide](docs/RELEASE_GUIDE.md).

## Verify and test

```sh
python3 tests/verify.py
node --test tests/editor.test.cjs
java tests/SyntaxCheck.java app/src/main/java/id/my/websecurityinsights/hackbar/*.java
java tests/RunPolicyTests.java
gradle :app:connectedDebugAndroidTest
```

Android CI builds and lints. Compatibility CI uses Android 8.0 / API 26 and Android 15 / API 35 emulators. Physical-device verification remains a separate stable-release requirement.

## Developer documentation

- [User manual](docs/USER_GUIDE.md)
- [Plugin SDK manual](plugin-sdk/README.md)
- [Plugin example](plugin-sdk/example/)
- [Signing and release guide](docs/RELEASE_GUIDE.md)
- [Release notes](docs/RELEASE_NOTES.md)
- [Architecture](docs/ARCHITECTURE.md)

## Development milestones

[Phase 1](docs/PHASE1.md) · [Phase 2](docs/PHASE2.md) · [Phase 3](docs/PHASE3.md) · [Phase 4](docs/PHASE4.md) · [Phase 5](docs/PHASE5.md) · [Phase 6](docs/PHASE6.md)

## License and credits

Original source code is released under the repository's [CC0 1.0 Universal](LICENSE) terms. Web Security Insights branding remains a project brand asset. Inspired by the concepts of DH-HackBar and Burp Suite, without redistributing their source, APK, UI assets or payload collection.
