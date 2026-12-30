# WSI HackBar — User Manual

**Maloy Roy Orko | [Web Security Insights](https://www.websecurityinsights.my.id/)**

## Installation

1. Download an APK from the project's signed release or a clearly labelled test artifact in GitHub Actions.
2. Unzip the artifact if needed. Review the SHA-256 checksum against SHA256SUMS and signing certificate against the trusted release fingerprint. An artifact downloaded from Actions may require GitHub sign-in.
3. On your Android device (Android 8.0 or later), open the APK and follow the operating system's application installation prompts. Use only trusted project artifacts; do not disable general device security protections.
4. Launch WSI HackBar. The local practice document opens by default.

Debug and test-signed builds have different signing identities. Android may reject an update signed with a different key. A test-signed candidate is not suitable for an upgrade path; removing it can delete app data. Prefer the owner's durable stable signing identity for future upgrades.

## Navigation

The integrated browser is the home screen. Tap the upper-right hamburger menu for dedicated tools. Tap Open HackBar workspace to select request, headers, body, cookies, notes and encoders. Swipe across the category title or use Previous/Next; horizontal chips provide a direct alternative. Use Theme in the menu for light/dark mode.

## Browser and offline document tools

Type an HTTPS address and tap Go. Back, Forward and Reload navigate; Find searches visible text. Bookmarks are saved locally without query strings or fragments. External pages run with JavaScript disabled. Source and Links are intentionally available only on bundled local practice pages or imported documents, not live websites. Use Import HTML for inspection to open a user-selected document; its contents are displayed as text, never executed.

## Practice API workflow

1. Open Practice API Client. Pick a REST, SOAP-style or GraphQL-style exercise.
2. Enter a synthetic display name and tap Inspect request to see the educational request representation.
3. Tap Submit to practice service. The local service returns a synthetic response; status, content type and body are shown.
4. For manual interception, open Interceptor and enable Hold requests from Practice API Client. Submit a fixture again, then inspect it in the held queue.
5. Change the synthetic display name if desired, save the edit, and choose Forward, Drop or Copy saved request to Repeater.
6. In Repeater choose a fixture and synthetic name, then Send once. View the rendered response to see a network-disabled snapshot in the browser view.

All of these operations run in-process. They do not issue protocol requests to arbitrary servers or capture another app's traffic. The preview is not a public URL.

## Intruder (lab)

Open Intruder (lab), select an exercise and Run practice cases. The six built-in, benign input-validation examples report status, byte size and local processing time. Stop cancels remaining cases. This is not a network load tester or a custom payload runner.

## Analysis and reporting

- **HTTP History:** search/filter the latest 100 executed practice records. Export metadata through the system document picker, then select the destination.
- **Comparer:** paste two bounded text or JSON documents, choose Text or JSON, and Compare.
- **Certificate Manager:** paste a public X.509 PEM certificate. Review subject, issuer, serial, dates, fingerprint, and date status. Chain trust is not established and no CA is installed.
- **JWT Analyzer:** paste a signed JWT; Inspect displays unverified header/payload. For signature verification choose HS256 with a known secret of at least 32 UTF-8 bytes, or RS256 with a supported RSA public key PEM, and Verify signature. Use synthetic test tokens, not production credentials. The key field is cleared after verification. Valid signature does not validate issuer, audience, expiry or authorization.
- **Encoder:** use the HackBar Encoder category to transform text locally. Hash tools compare SHA digests against expected values.
- **Query manager:** save named fixture templates and open in Repeater; templates are session-only.
- **Cookie inspector:** paste synthetic cookie metadata; values are omitted from output.
- **Security lessons:** review defensive principles and run the isolated validation exercises.

## Plugins

Open Plugin Manager → Review bundled JSON Pretty Printer (or Import .wsi-plugin). Review operation, permissions and signer fingerprint. Confirm the fingerprint with the developer, approve, enable the plugin and open its screen. Paste JSON and run locally. Disable or uninstall as needed. A valid signature proves integrity and control of a key, not independent author identity. Only predefined offline transformations are supported. See the [developer SDK manual](../plugin-sdk/README.md).

## Privacy and recovery

Open Privacy controls to clear drafts and practice history, bookmarks/cookies/cache, or plugin packages and approvals. Bookmark/plugin records are encrypted with Android Keystore-backed AES-GCM. Browser data is maintained by WebView. Drafts and live addresses are deliberately not restored after rotation or process death. Report exports are controlled by the selected destination, not the application's vault.

## Troubleshooting

| Issue | Resolution |
|---|---|
| App not installed / incompatible signature | Check Android version and trusted signer. Test-signed APKs cannot safely replace owner-signed APKs. |
| Website appears incomplete | Remote JavaScript is disabled; use ordinary browsing elsewhere when needed. |
| Interceptor shows no request | Enable the hold switch and submit a built-in practice fixture. External traffic is unsupported. |
| Certificate shows date-valid but no trust result | The tool inspects metadata only; it does not validate a chain. |
| JWT rejected | Use a well-formed signed token, explicitly matching supported algorithm and correct key. |
| Plugin rejected | Confirm exact API v1 schema, signature, fingerprint, version and supported capabilities. |
| Protected storage error | App refuses affected records rather than using plaintext. Privacy controls can remove unusable records. |
| Draft disappeared after rotation | Intentional privacy boundary; re-enter synthetic test data. |

Report problems through the GitHub repository with Android version, app version and reproducible non-sensitive steps. Do not attach credentials, personal tokens, private keys or unredacted traffic.
