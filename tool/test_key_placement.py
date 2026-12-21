#!/usr/bin/env python3
"""check_key_placement test (D-196), on APK-shaped zips: passes when the
masked key is only in every ABI's libkukipackkey.so, and fails when a dex
carries the masked bytes or the Kotlin derivation, an ABI lacks the
library, or the library holds another build's bytes. Exit 0 = pass."""
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MASKED = bytes(range(100, 132))


def apk(path: Path, dex: bytes, libs: dict[str, bytes]) -> Path:
    with zipfile.ZipFile(path, "w") as z:
        z.writestr("classes.dex", dex)
        for abi, data in libs.items():
            z.writestr(f"lib/{abi}/libkukipackkey.so" if data else f"lib/{abi}/libother.so", data or b"x")
    return path


def main() -> int:
    failures = []
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        header = root / "kuki_masked.h"
        header.write_text("static const unsigned char KUKI_MASKED[32] = { "
                          + ", ".join(str(b) for b in MASKED) + " };\n", encoding="utf-8")
        lib = b"ELF..." + MASKED + b"..."
        both = {"arm64-v8a": lib, "armeabi-v7a": lib}
        cases = {
            "good": (apk(root / "good.apk", b"dex", both), 0),
            "masked in dex": (apk(root / "a.apk", b"dex" + MASKED, both), 1),
            "derivation in dex": (apk(root / "b.apk", b"dex kuki-labu-pack-key/v2", both), 1),
            "ABI without the library": (apk(root / "c.apk", b"dex", {"arm64-v8a": lib, "x86_64": b""}), 1),
            "another build's library": (apk(root / "d.apk", b"dex", {"arm64-v8a": b"ELF" + bytes(32)}), 1),
        }
        for name, (path, want) in cases.items():
            r = subprocess.run([sys.executable, str(ROOT / "tool" / "check_key_placement.py"), str(path), str(header)],
                               capture_output=True, text=True)
            if r.returncode != want:
                failures.append(f"{name}: exit {r.returncode}, expected {want}: {r.stdout}{r.stderr}")
    for f in failures:
        print(f"FAIL {f}")
    print("test_key_placement: " + ("FAIL" if failures else "PASS"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
