#!/usr/bin/env python3
"""Checks where a release APK keeps its pack key (docs/DATA.md, D-196).

The masked key must sit only in the native library: every
lib/<abi>/libkukipackkey.so carries this build's 32 masked bytes (from the
generated kuki_masked.h), and no classes*.dex carries them or the Kotlin
derivation's info string — the Kotlin fallback is for debug builds only.

Usage: check_key_placement.py APP.apk KUKI_MASKED_H   (exit 0 = pass)
"""
import re
import sys
import zipfile
from pathlib import Path

INFO = b"kuki-labu-pack-key/v2"
LIB = "libkukipackkey.so"


def masked_bytes(header: Path) -> bytes:
    found = re.search(r"KUKI_MASKED\[32\]\s*=\s*\{([^}]*)\}", header.read_text(encoding="utf-8"))
    values = [int(v) for v in found.group(1).split(",")] if found else []
    if len(values) != 32:
        raise SystemExit(f"check_key_placement: no 32-byte KUKI_MASKED in {header}")
    return bytes(values)


def problems(apk: Path, masked: bytes) -> list[str]:
    bad = []
    with zipfile.ZipFile(apk) as z:
        names = z.namelist()
        dexes = [n for n in names if re.fullmatch(r"classes\d*\.dex", n)]
        if not dexes:
            bad.append("no classes.dex")
        for name in dexes:
            data = z.read(name)
            if masked in data:
                bad.append(f"{name} carries the masked pack key")
            if INFO in data:
                bad.append(f"{name} carries the Kotlin key derivation")
        abis = sorted({n.split("/")[1] for n in names if n.startswith("lib/") and n.count("/") == 2})
        if not abis:
            bad.append("no native libraries")
        for abi in abis:
            lib = f"lib/{abi}/{LIB}"
            if lib not in names:
                bad.append(f"{lib} is missing: that ABI could not open the hymns")
            elif masked not in z.read(lib):
                bad.append(f"{lib} does not carry this build's masked key")
    return bad


def main() -> int:
    if len(sys.argv) != 3:
        print(__doc__.strip().splitlines()[-1], file=sys.stderr)
        return 2
    apk, header = Path(sys.argv[1]), Path(sys.argv[2])
    bad = problems(apk, masked_bytes(header))
    for problem in bad:
        print(f"::error::{apk.name}: {problem}")
    if not bad:
        print(f"check_key_placement: {apk.name} keeps its pack key only in {LIB}")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
