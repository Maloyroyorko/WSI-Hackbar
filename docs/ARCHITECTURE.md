# Phase 1 architecture

```text
Native Activity / original monochrome UI
  ├─ HTTPS browsing WebView (JavaScript OFF, no bridge)
  ├─ Native local document inspection (plain text)
  ├─ Draft workspace (memory; no HTTP engine)
  └─ Separate offline editor WebView (JS ON, network OFF, no bridge)
       └─ Bundled transformation functions
SharedPreferences: theme and bounded bookmark list
```

Android platform views are used instead of Compose to minimize Phase 1 dependencies. Java interoperates with Kotlin; later modules can migrate to Kotlin without replacing the editor or browser surface.

External browser traffic uses normal Android TLS validation. Import uses the operating system document picker, with a 512 KiB read limit. Imported content is never executed. Clipboard and file exports, request engine, capture history, interception, lab input testing and plugin execution are future milestones. No third-party APK/source code is embedded.

The Phase 1 draft UI is a local editor. It cannot submit its edited requests. Remote source inspection and link enumeration are intentionally not implemented; local document labels are extracted offline.

## Phase 2 practice boundary

The practice service accepts only strongly typed, built-in exercise identifiers and a printable synthetic display name. It contains no networking, arbitrary URL field, external protocol transport or executable input. REST/SOAP/GraphQL are educational request/response representations. The in-memory session can hold one request, edit its display name, forward/drop it, or manually repeat a fixture. The renderer escapes response text and disables scripts and network access. The Intruder lab runs six immutable benign validation cases; no imported payloads or external destination.

## Phase 3 offline utilities

Analysis runs locally. History includes exercise, timestamp, status and response byte count only (100 entries max). Templates are session-only, with at most 20 entries. Hashes, JWTs and certificate metadata are computed without transport. The JWT verifier requires explicit algorithm selection and supports HS256 and RS256; claims are not validated. Public certificate inspection does not establish a trust chain. The user chooses a destination for metadata-only reports through the platform document picker. No cookie values, JWTs, private keys or request bodies are included in reports.

## Phase 4 declarative plugins

Signed ZIP data packages are verified in memory without extraction. Manifest and definition have an exact schema, version and capability requirements. Integrity metadata is signed with the developer RSA key and checked against all package content; the user compares the key fingerprint before approval. The app persists verified bytes and enabled state in private preferences and revalidates them on launch. Execution is a fixed host switch over five offline operations, taking only explicit pasted text. Updates require the same signer and higher version; they disable execution pending re-enable.

## Phase 5 protection and lifecycle

Android Keystore-backed AES-GCM records protect bookmarks and signed plugin packages/approvals using per-record associated data. Plain legacy records are migrated only after validation and successful storage; no plaintext fallback. Browser cookies/cache are managed by WebView with explicit clearing controls. Application data backups and cleartext network traffic remain disabled. Live URL and editor drafts are not written to Android saved-state bundles. A bounded document worker handles file picker I/O; the native shell restores the workspace category, not sensitive content. WebViews restrict file/content access and handle renderer failure. Physical-device validation is tracked separately from CI.
