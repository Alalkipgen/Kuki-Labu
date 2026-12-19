#!/usr/bin/env python3
"""Check a release hymn pack, or the pack inside a built APK/AAB.

Release variants pack with --release, which excludes books whose rights are
not settled (the release rule, docs/DECISIONS.md). This guard is
defence in depth on what actually ships:

- every book in the pack must be settled ("permission" or "public-domain");
- the pack must contain at least one song, unless --allow-empty is given
  (CI uses that to check the release variant before any book is settled);
- when the sidecar hymns-pack.meta.json is present, it must describe
  exactly this pack (contentHash, dataVersion, packMode, normalization,
  songCount): the app trusts it to skip re-parsing the pack at launch.

The input may be a plain pack JSON file, or an .apk/.aab. An app carries
the pack sealed (docs/DATA.md): assets/hymns-pack.klp (APK) or
base/assets/hymns-pack.klp (AAB), opened with tool/PackSeal.java and the
pack key from the environment variable named by --key-env. The archive
must not carry a plain hymns-pack.json, and the sealed header must match
the pack inside (and --key-id, when given).

Usage: python3 tool/check_release_pack.py [PACK.json|APP.apk|APP.aab] [--allow-empty] [--key-env VAR] [--key-id ID]
Default path: app/build/generated/hymnpack-plain/release/hymns-pack.json
Exit 0 = pass; exit 1 = fail or unreadable; exit 2 = usage error.
"""
import json
import os
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT = ROOT / "app" / "build" / "generated" / "hymnpack-plain" / "release" / "hymns-pack.json"
SETTLED = {"permission", "public-domain"}
ARCHIVE_ENTRIES = ("assets/hymns-pack.klp", "base/assets/hymns-pack.klp")
PLAIN_NAME = "hymns-pack.json"
META_NAME = "hymns-pack.meta.json"
META_KEYS = ("dataVersion", "packMode", "contentHash", "normalization")


def java() -> str:
    home = os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin" / "java") if home else "java"


def open_sealed(sealed: bytes, key_env: str, key_id: str | None) -> dict:
    """Decrypts a sealed pack with tool/PackSeal.java; checks its header against the pack."""
    with tempfile.TemporaryDirectory() as tmp:
        klp, out = Path(tmp) / "pack.klp", Path(tmp) / "pack.json"
        klp.write_bytes(sealed)
        r = subprocess.run([java(), str(ROOT / "tool" / "PackSeal.java"), "open", "--key-env", key_env,
                            str(klp), str(out)], capture_output=True, text=True)
        if r.returncode != 0:
            raise ValueError(f"cannot open the sealed pack: {r.stderr.strip()}")
        header = json.loads(r.stdout.strip().splitlines()[-1])
        pack = json.loads(out.read_text(encoding="utf-8"))
    for k in ("dataVersion", "contentHash", "packMode"):
        if header.get(k) != pack.get(k):
            raise ValueError(f"the sealed header's {k} does not match the pack inside")
    if key_id is not None and header.get("keyId") != key_id:
        raise ValueError(f"the pack is sealed for key {header.get('keyId')!r}, expected {key_id!r}")
    return pack


def read_pack(path: Path, key_env: str | None = None, key_id: str | None = None) -> tuple[dict, dict | None]:
    """Returns (pack, meta); meta is None when no sidecar sits next to the pack."""
    if path.suffix.lower() in (".apk", ".aab"):
        with zipfile.ZipFile(path) as archive:
            names = set(archive.namelist())
            plain = sorted(n for n in names if n.rsplit("/", 1)[-1] == PLAIN_NAME)
            if plain:
                raise ValueError(f"{path.name} carries a plain pack ({', '.join(plain)}); apps ship it sealed")
            for entry in ARCHIVE_ENTRIES:
                if entry in names:
                    if not key_env:
                        raise ValueError("the pack inside an app is sealed; pass --key-env VAR")
                    pack = open_sealed(archive.read(entry), key_env, key_id)
                    meta_entry = entry.rsplit("/", 1)[0] + "/" + META_NAME
                    meta = (json.loads(archive.read(meta_entry).decode("utf-8"))
                            if meta_entry in names else None)
                    return pack, meta
        raise ValueError(f"no hymns-pack.klp inside {path.name}")
    pack = json.loads(path.read_text(encoding="utf-8"))
    meta_path = path.with_name(META_NAME)
    meta = json.loads(meta_path.read_text(encoding="utf-8")) if meta_path.is_file() else None
    return pack, meta


def meta_mismatches(pack: dict, meta: dict) -> list[str]:
    bad = [k for k in META_KEYS if meta.get(k) != pack.get(k)]
    if meta.get("songCount") != len(pack.get("songs") or []):
        bad.append("songCount")
    return bad


def main(argv: list[str]) -> int:
    args, options = [], {}
    allow_empty = False
    i = 0
    while i < len(argv):
        a = argv[i]
        if a == "--allow-empty":
            allow_empty = True
        elif a in ("--key-env", "--key-id") and i + 1 < len(argv):
            options[a] = argv[i + 1]
            i += 1
        else:
            args.append(a)
        i += 1
    if len(args) > 1 or any(a.startswith("--") for a in args):
        print(__doc__.strip().splitlines()[-4], file=sys.stderr)
        return 2
    path = Path(args[0]) if args else DEFAULT
    try:
        pack, meta = read_pack(path, options.get("--key-env"), options.get("--key-id"))
    except (OSError, ValueError, zipfile.BadZipFile) as e:
        print(f"check_release_pack: cannot read pack {path}: {e}", file=sys.stderr)
        return 1
    books = pack.get("books") or []
    songs = pack.get("songs") or []
    print(f"check_release_pack: {path} has {len(books)} books, {len(songs)} songs")
    failed = False
    unsettled = [f"{b.get('id', '?')} ({b.get('rightsStatus')!r})"
                 for b in books if b.get("rightsStatus") not in SETTLED]
    if unsettled:
        print("check_release_pack: FAIL — books whose rights are not settled are in "
              f"the pack: {', '.join(unsettled)}", file=sys.stderr)
        failed = True
    if not songs and not allow_empty:
        print("check_release_pack: FAIL — the pack contains zero songs; "
              "a release built from it would be an empty hymn book. "
              "Settle at least one book's rights before tagging a release "
              "(see docs/DECISIONS.md).", file=sys.stderr)
        failed = True
    if meta is not None:
        stale = meta_mismatches(pack, meta)
        if stale:
            print(f"check_release_pack: FAIL — {META_NAME} does not describe this pack "
                  f"(differs in: {', '.join(stale)}); the app would skip a needed "
                  "re-import or re-import at every launch.", file=sys.stderr)
            failed = True
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
