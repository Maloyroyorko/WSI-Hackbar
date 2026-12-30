# Android release guide

## Build and packaging

The v1.0.0 source is versionCode 6, versionName 1.0.0, application ID `id.my.websecurityinsights.hackbar`. The release workflow builds a non-debuggable release APK, aligns it, signs it, verifies certificate/signature/alignment, checks package metadata and produces SHA-256 checksums. The resolved release runtime classpath must have no third-party dependencies; the generated inventory lists build/test inputs and is not a complete transitive SBOM or vulnerability audit.

On ordinary pushes, the workflow uses a disposable test signing key and uploads `WSI-HackBar-v1.0.0-test-signed.apk` plus checksum and metadata. The test key is discarded and the APK is not an owner-signed stable release or upgrade path.

## Permanent owner signing

A stable APK must use a durable owner-controlled signing key. Keep the key and passwords in a secure owner-controlled backup outside the repository; never place them in source, issues, public artifacts or chat. If you have an existing permanent signing key, reuse it. Otherwise create one privately using Android Studio's Generate Signed Bundle/APK wizard or your organization's signing process. Retain both key and passwords; Android upgrades require a compatible signing identity.

Configure these repository Actions secrets in GitHub Settings → Secrets and variables → Actions:

| Secret | Value |
|---|---|
| ANDROID_RELEASE_KEYSTORE_B64 | Base64 of the owner-controlled keystore |
| ANDROID_RELEASE_STORE_PASSWORD | Keystore password |
| ANDROID_RELEASE_KEY_ALIAS | Signing key alias |
| ANDROID_RELEASE_KEY_PASSWORD | Key password |
| ANDROID_RELEASE_CERT_SHA256 | Trusted signing certificate SHA-256 fingerprint |

Use a protected GitHub environment or equivalent organization controls if available. The workflow consumes secrets only during the explicit stable signing job, uses a temporary file, never uploads it, and checks the resulting signer fingerprint. The owner must control access to repository Actions and protect the release-signing identity. Do not use a debug key for stable releases.

## Stable release gate

1. Verify the exact main commit's Android CI and API 26/API 35 compatibility workflows passed.
2. Complete the physical-device checklist in [Phase 5](PHASE5.md) and retain the evidence.
3. Configure the owner signing secrets above.
4. Open Actions → Android Release Packaging → Run workflow on main. Select publish_stable and confirm physical_device_verified only if testing was actually performed.
5. The workflow must sign with the owner key, verify the expected fingerprint and checksums, verify CI and compatibility for the exact SHA, and create GitHub Release v1.0.0 with APK, checksum, signing information, metadata and dependency inventory.
6. Verify the stable release page and download/install on a representative device. Future versions must retain the permanent signing identity.

If a signing secret or device confirmation is missing, the stable job fails closed. Do not treat a test candidate as a stable release. The workflow does not overwrite an existing v1.0.0 release.

## Verify a downloaded artifact

From the extracted artifact directory, verify `sha256sum -c SHA256SUMS` on Linux or equivalent SHA-256 tools on Windows. Use Android SDK Build Tools' `apksigner verify --verbose --print-certs <apk>` and compare the signer fingerprint with the trusted project release fingerprint. Compare application ID and version with apk-metadata.txt. Checksums verify bytes, not publisher identity by themselves.
