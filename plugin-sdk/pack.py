#!/usr/bin/env python3
"""Create a WSI HackBar v1 signed data package using a developer-owned RSA key."""
import argparse
import hashlib
import json
import pathlib
import subprocess
import tempfile
import zipfile

def package(source: pathlib.Path, key: pathlib.Path, output: pathlib.Path):
    source, key, output = source.resolve(), key.resolve(), output.resolve()
    files = {name: (source / name).read_bytes() for name in ("manifest.json", "definition.json", "README.md")}
    if any(len(data) > 65536 for data in files.values()):
        raise ValueError("Entry size exceeds limit")
    for name in ("manifest.json", "definition.json"):
        json.loads(files[name].decode("utf-8"))
    files["integrity.json"] = (json.dumps({name: hashlib.sha256(data).hexdigest() for name, data in files.items()}, sort_keys=True, separators=(",", ":")) + "\n").encode()
    with tempfile.TemporaryDirectory() as temp:
        message = pathlib.Path(temp) / "integrity.json"
        message.write_bytes(files["integrity.json"])
        files["public-key.pem"] = subprocess.check_output(["openssl", "pkey", "-in", str(key), "-pubout"])
        files["signature.sig"] = subprocess.check_output(["openssl", "dgst", "-sha256", "-sign", str(key), str(message)])
    if sum(map(len, files.values())) > 131072:
        raise ValueError("Expanded package exceeds limit")
    output.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(output, "w", zipfile.ZIP_DEFLATED) as bundle:
        for name, data in files.items():
            bundle.writestr(name, data)
    if output.stat().st_size > 131072:
        output.unlink()
        raise ValueError("Package exceeds limit")
    public_der = subprocess.check_output(["openssl", "pkey", "-pubin", "-outform", "DER"], input=files["public-key.pem"])
    print("Signer SHA-256:", hashlib.sha256(public_der).hexdigest())
    print("Package:", output)

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("source", type=pathlib.Path)
    parser.add_argument("key", type=pathlib.Path)
    parser.add_argument("output", type=pathlib.Path)
    args = parser.parse_args()
    package(args.source, args.key, args.output)
