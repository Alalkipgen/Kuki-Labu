#!/usr/bin/env python3
"""PackSeal test: sealed hymn packs and signed manifests (see docs/DATA.md).

Compiles tool/PackSeal.java once, then checks with throwaway keys that:

1. seal → open returns the exact pack bytes, and the header names the
   key id, dataVersion, contentHash and packMode given to seal;
2. open fails with the wrong key, and when any part of the sealed file is
   changed (magic, header, nonce, ciphertext, tag) or cut short;
3. seal refuses a bad key id, contentHash, packMode, dataVersion or key;
4. sign → verify passes, and verify fails for a changed file, another
   public key, or a garbage signature;
5. the committed JVM test vectors still work: pack-vector.klp opens with
   its published test key to pack-vector.json, and manifest-vector.json
   verifies against manifest-vector.pub, so the app's reader and verifier
   agree with this tool.

Runs offline with the standard library and a JDK; exit 0 = pass.
"""
import base64
import json
import os
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VECTOR = ROOT / "app" / "src" / "test" / "resources"
# The key of the committed test vector; published on purpose (tests only).
VECTOR_KEY = base64.b64encode(bytes(range(32))).decode()
HASH = "ab" * 32


def jdk(tool: str) -> str:
    home = os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin" / tool) if home else tool


def main() -> int:
    failures = []
    env = dict(os.environ, T_KEY=base64.b64encode(os.urandom(32)).decode(),
               T_OTHER=base64.b64encode(os.urandom(32)).decode(),
               T_SHORT=base64.b64encode(os.urandom(16)).decode(), T_VECTOR=VECTOR_KEY)
    with tempfile.TemporaryDirectory() as tmp:
        t = Path(tmp)
        r = subprocess.run([jdk("javac"), "-d", str(t / "classes"), str(ROOT / "tool" / "PackSeal.java")],
                           capture_output=True, text=True)
        if r.returncode != 0:
            print(f"test_pack_seal: javac failed: {r.stderr}", file=sys.stderr)
            return 1

        def ps(*args: str) -> subprocess.CompletedProcess:
            return subprocess.run([jdk("java"), "-cp", str(t / "classes"), "PackSeal", *args],
                                  capture_output=True, text=True, env=env)

        def expect(ok: bool, what: str, r: subprocess.CompletedProcess) -> None:
            if (r.returncode == 0) != ok:
                failures.append(f"{what}: exit {r.returncode} {r.stderr.strip()}")

        pack = t / "pack.json"
        pack.write_text(json.dumps({"dataVersion": 7, "contentHash": HASH, "packMode": "release",
                                    "books": [], "songs": [], "note": "Kuki ṭhu ₗ ♭ ā"},
                                   ensure_ascii=False), encoding="utf-8")
        seal_args = ["--key-id", "test-1", "--data-version", "7", "--content-hash", HASH, "--pack-mode", "release"]
        klp = t / "pack.klp"
        expect(True, "seal", ps("seal", "--key-env", "T_KEY", *seal_args, str(pack), str(klp)))
        out = t / "out.json"
        r = ps("open", "--key-env", "T_KEY", str(klp), str(out))
        expect(True, "open", r)
        if r.returncode == 0:
            if out.read_bytes() != pack.read_bytes():
                failures.append("open did not return the sealed bytes")
            header = json.loads(r.stdout.strip().splitlines()[-1])
            want = {"format": 2, "keyId": "test-1", "dataVersion": 7, "contentHash": HASH, "packMode": "release"}
            if header != want:
                failures.append(f"header = {header}, want {want}")
        r = ps("header", str(klp))
        expect(True, "header without a key", r)
        if b"Kuki" in klp.read_bytes() or "ṭhu".encode() in klp.read_bytes():
            failures.append("the sealed file shows pack text in plain sight")
        expect(False, "open with the wrong key", ps("open", "--key-env", "T_OTHER", str(klp), str(out)))
        expect(False, "open without a key", ps("open", "--key-env", "T_UNSET_VAR", str(klp), str(out)))

        data = klp.read_bytes()
        header_len = (data[4] << 8) | data[5]
        nonce_at = 6 + header_len
        spots = {"magic": 0, "header length": 5, "header": 6 + header_len // 2, "nonce": nonce_at + 3,
                 "ciphertext": nonce_at + 12 + 2, "tag": len(data) - 1}
        for name, at in spots.items():
            bad = bytearray(data)
            bad[at] ^= 0x01
            (t / "bad.klp").write_bytes(bytes(bad))
            expect(False, f"open with a changed {name} byte", ps("open", "--key-env", "T_KEY", str(t / "bad.klp"), str(out)))
        for cut in (3, nonce_at, len(data) - 1):
            (t / "cut.klp").write_bytes(data[:cut])
            expect(False, f"open of a pack cut to {cut} bytes", ps("open", "--key-env", "T_KEY", str(t / "cut.klp"), str(out)))

        bad_seals = {
            "a bad key id": ["--key-id", "Prod 1"],
            "a short contentHash": ["--content-hash", "ab" * 31],
            "an upper-case contentHash": ["--content-hash", "AB" * 32],
            "an unknown packMode": ["--pack-mode", "beta"],
            "dataVersion 0": ["--data-version", "0"],
        }
        for what, change in bad_seals.items():
            args = list(seal_args)
            args[args.index(change[0]) + 1] = change[1]
            expect(False, f"seal with {what}", ps("seal", "--key-env", "T_KEY", *args, str(pack), str(t / "x.klp")))
        expect(False, "seal with a 16-byte key", ps("seal", "--key-env", "T_SHORT", *seal_args, str(pack), str(t / "x.klp")))

        priv, pub = t / "signing.pk8", t / "signing.pub"
        expect(True, "keygen-signing", ps("keygen-signing", str(priv), str(pub)))
        ps("keygen-signing", str(t / "other.pk8"), str(t / "other.pub"))
        env["T_SIGN"] = priv.read_text().strip()
        manifest, sig = t / "manifest.json", t / "manifest.json.sig"
        manifest.write_text('{"schema":1,"dataVersion":7}\n', encoding="utf-8")
        expect(True, "sign", ps("sign", "--key-env", "T_SIGN", str(manifest), str(sig)))
        expect(True, "verify", ps("verify", "--public", str(pub), str(manifest), str(sig)))
        expect(False, "verify with another public key", ps("verify", "--public", str(t / "other.pub"), str(manifest), str(sig)))
        manifest.write_text('{"schema":1,"dataVersion":8}\n', encoding="utf-8")
        expect(False, "verify of a changed file", ps("verify", "--public", str(pub), str(manifest), str(sig)))
        sig.write_text(base64.b64encode(os.urandom(70)).decode() + "\n")
        expect(False, "verify of a garbage signature", ps("verify", "--public", str(pub), str(manifest), str(sig)))

        vector_klp, vector_json = VECTOR / "pack-vector.klp", VECTOR / "pack-vector.json"
        r = ps("open", "--key-env", "T_VECTOR", str(vector_klp), str(out))
        expect(True, "open of the committed test vector", r)
        if r.returncode == 0 and out.read_bytes() != vector_json.read_bytes():
            failures.append("the committed test vector does not open to pack-vector.json")
        expect(True, "verify of the committed manifest vector",
               ps("verify", "--public", str(VECTOR / "manifest-vector.pub"),
                  str(VECTOR / "manifest-vector.json"), str(VECTOR / "manifest-vector.json.sig")))
    for f in failures:
        print(f"FAIL: {f}", file=sys.stderr)
    print(f"test_pack_seal: {'PASS' if not failures else f'{len(failures)} failure(s)'}")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
