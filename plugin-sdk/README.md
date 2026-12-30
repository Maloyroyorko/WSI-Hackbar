# WSI HackBar Plugin SDK — API v1

**Maloy Roy Orko | [Web Security Insights](https://www.websecurityinsights.my.id/)**

A plugin is a signed declarative data package, not executable JavaScript, APK, DEX or native code. The host supports only the operations below; no network, filesystem or captured-traffic access is exposed.

## Package
A `.wsi-plugin` is a ZIP with exactly six root entries:

| Entry | Purpose |
|---|---|
| manifest.json | Plugin identity, version, author, API and permissions |
| definition.json | Registered offline operation, typed input/output and options |
| README.md | Plain-text documentation |
| integrity.json | SHA-256 hex digest for manifest, definition and README |
| signature.sig | Binary RSA PKCS#1 v1.5 SHA-256 signature over exact integrity.json bytes |
| public-key.pem | Signer RSA public key, X.509 SubjectPublicKeyInfo PEM |

The host accepts RSA 2048–4096 bit keys. The package and total uncompressed contents must be at most 128 KiB; each entry is at most 64 KiB. Entries are read in memory, never extracted. Extra/missing entries, malformed UTF-8/JSON, duplicate fields, unsupported permissions and invalid signatures are rejected.

## Supported operations

| Operation | Options | Semantics |
|---|---|---|
| json.format | {"indent":2} | strict JSON, two-space indentation |
| text.upper | {} | uppercase, locale independent |
| text.lower | {} | lowercase, locale independent |
| text.urlencode | {} | UTF-8 form URL encoding (space becomes +) |
| hash.sha256 | {} | SHA-256 hex |

Only text input/output and permissions `["text.read","text.write"]` are accepted. Input is limited to 32,768 characters; output to 131,072. No network or credential access, arbitrary scripting, dynamic loading, or external callbacks.

## Author a plugin
Copy `example/` and edit its manifest and definition. Follow the exact field names and types. Use a reverse-domain ID (2–5 lower-case segments), three numeric SemVer components, and plain display names/author fields of 1–80 characters. Schema and API versions are both 1. The entrypoint must be definition.json. Unknown fields are errors. Input/output types must be text and have labels.

The bundled example is a JSON formatter. It is signed with an example-only key whose private half is not distributed. Its public key fingerprint is:

`35970d434f7f0195b6eb0c512e60709c23753dea904d093946f1bf162d94bc75`

## Build/sign your package
Requirements: Python 3 and OpenSSL. Use a developer-owned RSA private key; never publish that key. To create a key for your own plugin:

```sh
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out developer-key.pem
python3 plugin-sdk/pack.py plugin-sdk/example developer-key.pem my-plugin.wsi-plugin
```

The packer writes only the public key, signature and signed content; it prints the signer fingerprint. Keep the private key outside the project or version control. Publish the fingerprint via a trusted developer channel so users can compare it during import. The host validates the archive independently; a successful packaging command is not proof of acceptance.

## Install and manage
1. Open WSI HackBar → top-right menu → Plugin Manager.
2. Import the package or review the bundled sample.
3. Compare the displayed SHA-256 signer fingerprint with the developer's trusted source. A valid signature proves integrity and control of the key, not the author's identity.
4. Approve installation; the plugin is disabled by default.
5. Enable it, open its screen, paste input, then run.
6. Disable to revoke execution. Uninstall removes package and local approval.

Updates must use the same ID and signing key with a strictly higher version, and are disabled until re-enabled. Automatic rollback/downgrade and signer replacement are rejected. The sample key was discarded; a developer who wants to maintain their own package should create a different ID and retain their own private key securely. Eight installed plugins maximum. Packages are revalidated when the app starts; the pinned fingerprint and enabled state are stored in app-private preferences.

## Testing
Run `java tests/RunPolicyTests.java` from the repository root. The suite verifies signed sample execution, version and signer enforcement, malformed package rejection, integrity and signature tampering, capability denial and bounds. For UI testing, install the debug APK, import the bundled sample, enable it, format JSON, disable it, restart and check state, then remove it. Physical device testing is a separate phase.
