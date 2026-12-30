#!/usr/bin/env bash
set -euo pipefail
umask 077
version=1.0.0
mode="${1:-candidate}"
test "$mode" = candidate || test "$mode" = stable
sdk="${ANDROID_HOME:?Android SDK required}/build-tools/35.0.0"
test -x "$sdk/apksigner"
test -x "$sdk/zipalign"
test -f app/build/outputs/apk/release/app-release-unsigned.apk
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p dist
if [ "$mode" = stable ]; then
  : "${ANDROID_RELEASE_KEYSTORE_B64:?Configure owner release keystore}"
  : "${ANDROID_RELEASE_STORE_PASSWORD:?Configure owner store password}"
  : "${ANDROID_RELEASE_KEY_ALIAS:?Configure owner key alias}"
  : "${ANDROID_RELEASE_KEY_PASSWORD:?Configure owner key password}"
  : "${ANDROID_RELEASE_CERT_SHA256:?Configure expected signing certificate fingerprint}"
  printf '%s' "$ANDROID_RELEASE_KEYSTORE_B64" | base64 --decode > "$work/release.keystore"
  export WSI_STORE_PASS="$ANDROID_RELEASE_STORE_PASSWORD" WSI_KEY_PASS="$ANDROID_RELEASE_KEY_PASSWORD"
  alias="$ANDROID_RELEASE_KEY_ALIAS"
  filename="WSI-HackBar-v$version.apk"
else
  export WSI_STORE_PASS="$(openssl rand -hex 24)"
  export WSI_KEY_PASS="$WSI_STORE_PASS"
  alias=candidate
  keytool -genkeypair -noprompt -storetype PKCS12 -keystore "$work/release.keystore" -alias "$alias" -keyalg RSA -keysize 2048 -validity 365 -dname "CN=WSI HackBar Ephemeral Test Candidate" -storepass:env WSI_STORE_PASS -keypass:env WSI_KEY_PASS >/dev/null 2>&1
  filename="WSI-HackBar-v$version-test-signed.apk"
fi
"$sdk/zipalign" -P 16 -f 4 app/build/outputs/apk/release/app-release-unsigned.apk "$work/aligned.apk"
"$sdk/apksigner" sign --ks "$work/release.keystore" --ks-key-alias "$alias" --ks-pass env:WSI_STORE_PASS --key-pass env:WSI_KEY_PASS --out "$work/signed.apk" "$work/aligned.apk"
"$sdk/apksigner" verify --verbose --print-certs "$work/signed.apk" > "$work/signing-info.txt"
"$sdk/zipalign" -c -P 16 4 "$work/signed.apk"
"$sdk/aapt" dump badging "$work/signed.apk" > "$work/apk-metadata.txt"
grep -F "package: name='id.my.websecurityinsights.hackbar' versionCode='6' versionName='1.0.0'" "$work/apk-metadata.txt"
if grep -q '^application-debuggable' "$work/apk-metadata.txt"; then echo "Debuggable release rejected"; exit 1; fi
if [ "$mode" = stable ]; then
  actual="$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$work/signing-info.txt" | tr '[:upper:]' '[:lower:]')"
  expected="$(printf '%s' "$ANDROID_RELEASE_CERT_SHA256" | tr -d ':[:space:]' | tr '[:upper:]' '[:lower:]')"
  test -n "$actual" && test "$actual" = "$expected"
fi
cp "$work/signed.apk" "dist/$filename"
cp "$work/signing-info.txt" "$work/apk-metadata.txt" dist/
printf 'Signing mode: %s\nSource commit: %s\n' "$mode" "$(git rev-parse HEAD)" > dist/build-info.txt
if [ "$mode" = candidate ]; then
  printf 'TEST SIGNING KEY: disposable, not retained. Not suitable for upgrades or stable distribution.\n' >> dist/build-info.txt
fi
(cd dist && sha256sum "$filename" signing-info.txt apk-metadata.txt build-info.txt > SHA256SUMS && sha256sum -c SHA256SUMS)
