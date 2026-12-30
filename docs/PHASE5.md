# Phase 5 — Security hardening and quality assurance (M20–M24)

| Milestone | Implementation and evidence |
|---|---|
| M20 | Android Keystore AES-256-GCM authenticated private storage for bookmarks and plugin approvals/packages; record-specific associated data, random IVs, no plaintext fallback; old storage migrates after validation, migrated plugins are disabled pending re-enable; bookmark query/fragment removal; privacy controls; raw drafts and URLs excluded from saved instance state |
| M21 | Regression tests for storage tampering, wrong key and record, malformed envelope, URL length and privacy, bounded fixtures, plugin package permissions/signatures and output redaction; WebView file/content access restrictions and Safe Browsing; screen capture protection |
| M22 | Native accessible menu description, title heading where supported, 48dp minimum touch controls, scalable text, alternative category buttons, scrollable tools, monochrome dark dialogs and native layout adjustments |
| M23 | Background document import/export with bounded worker queue and input sizes, cancellation on destruction, stop lab run when backgrounded, WebView renderer failure handling; no full URLs or drafts after process/rotation recreation |
| M24 | Instrumented Android smoke tests for native navigation, rotation privacy and real Android Keystore; emulator CI matrix API 26 and 35. Physical-device validation requires actual devices. |

## Privacy and recovery

Bookmarks and plugin records are encrypted at rest using an app-scoped key in Android Keystore. A device may or may not provide hardware-backed key storage. This implementation does not claim protection against a compromised device or privileged process. The visible plugin ID remains in the private preference key name. Theme preference is non-sensitive and unencrypted. Old unencrypted records are removed only following successful migration; previously approved plugins are disabled after migration. If protection fails, records are not used or written in plaintext. Use Privacy controls to remove unreadable records; this deletes local app copies, not previously exported reports. Browser-managed cookies and cache use WebView's platform storage, not the application vault.

Sensitive drafts and live URLs are deliberately not restored after rotation or process death. The current category is restored; the local practice page is the recovery destination. The screenshot/recents protection is intentional. Do not paste production credentials or private keys into the learning workspace.

## Device verification

The Android Compatibility workflow uses API 26/35 emulators with two instrumented tests. The normal Android CI workflow runs JVM tests, JS tests, static checks, APK compile and lint. A physical phone smoke test is still needed before a stable release; running on a JVM or compiling an APK does not establish physical-device compatibility.

### Physical-device checklist

Install the debug build on representative Android 8 and current Android devices. Test portrait/landscape and large font; menu, local browser and category navigation; offline practice and preview; plugin import/approval/relaunch; vault migration, data deletion and report document picker. Verify no unexpected crash, external data transmission by offline tools, or sensitive state restoration. Record exact OS/device, build SHA and test result. Do not mark physical-device tests passed without evidence.
