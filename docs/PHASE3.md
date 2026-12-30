# Phase 3 — M11–M16

| Milestone | Source implementation |
|---|---|
| M11 | Bounded session history of executed manual practice requests; exercise/status filter; positional text and normalized JSON comparison |
| M12 | Offline public X.509 PEM inspection; subject, issuer, serial, signature algorithm, date validity, SHA-256 fingerprint; no trust-chain verification or certificate installation |
| M13 | Offline URL and Base64 encode/decode; UTF-8 hex, binary/byte values, Unicode and HTML entities; JSON formatting; SHA-256/384/512 digest calculation and verification |
| M14 | JWT header/payload inspection; explicit HS256 or RS256 signature verification using supplied key; unsupported algorithms rejected; no claim validation, signing, guessing or key retention |
| M15 | Named in-session practice templates; cookie names and flag metadata with values redacted; existing notes editor; user-selected metadata report export |
| M16 | Defensive lessons on SQL/XPath injection, XSS, file access, command execution, access control, filtering, API security and data protection, with fixed local validation exercises |

## Verification

JVM test vectors validate known SHA-256 digest, comparison, redaction, history cap, generated synthetic signature fixtures, malformed JWT/certificate rejection and public certificate parsing. JavaScript tests cover the expanded transformations. Android CI runs these tests, compilation and lint. Physical device review is not yet performed.

## Manual review

Open each utility from the top-right tools menu. Check empty, normal, invalid and oversized inputs. Confirm JWT key is cleared after verification; certificate results explicitly distinguish date validity from trust. Submit a practice request and verify history, filter, report export and clear. Save a named template and open it in Repeater. Confirm cookie values are absent from results. No tool transmits the supplied data.
