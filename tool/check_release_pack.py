#!/usr/bin/env python3
"""Check a release hymn pack, or the pack inside a built APK/AAB.

Release variants pack with --release, which excludes books whose rights are
not settled (the release rule, docs/DECISIONS.md). This guard is
defence in depth on what actually ships:

- every book in the pack must be settled ("permission" or "public-domain");
- the pack must contain at least one song, unless --allow-empty is given
  (CI uses that to check the release variant before any book is settled);
- no book may be the made-up sample book of test APKs (id "ui-sample",
  D-50), unless --allow-sample is given (only the Test APK workflow);
- when the sidecar hymns-pack.meta.json is present, it must describe
  exactly this pack (contentHash, dataVersion, packMode, normalization,
  songCount): the app trusts it to skip re-parsing the pack at launch.

The input may be a pack JSON file, or an .apk/.aab: the pack is then read
from assets/hymns-pack.json (APK) or base/assets/hymns-pack.json (AAB).

Usage: python3 tool/check_release_pack.py [PACK.json|APP.apk|APP.aab] [--allow-empty] [--allow-sample]
Default path: app/build/generated/hymnpack/release/hymns-pack.json
Exit 0 = pass; exit 1 = fail or unreadable; exit 2 = usage error.
"""
import json
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT = ROOT / "app" / "build" / "generated" / "hymnpack" / "release" / "hymns-pack.json"
SETTLED = {"permission", "public-domain"}
ARCHIVE_ENTRIES = ("assets/hymns-pack.json", "base/assets/hymns-pack.json")
META_NAME = "hymns-pack.meta.json"
META_KEYS = ("dataVersion", "packMode", "contentHash", "normalization")
SAMPLE_BOOK_ID = "ui-sample"


def read_pack(path: Path) -> tuple[dict, dict | None]:
    """Returns (pack, meta); meta is None when no sidecar sits next to the pack."""
    if path.suffix.lower() in (".apk", ".aab"):
        with zipfile.ZipFile(path) as archive:
            names = set(archive.namelist())
            for entry in ARCHIVE_ENTRIES:
                if entry in names:
                    pack = json.loads(archive.read(entry).decode("utf-8"))
                    meta_entry = entry.rsplit("/", 1)[0] + "/" + META_NAME
                    meta = (json.loads(archive.read(meta_entry).decode("utf-8"))
                            if meta_entry in names else None)
                    return pack, meta
        raise ValueError(f"no hymns-pack.json inside {path.name}")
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
    flags = {"--allow-empty", "--allow-sample"}
    args = [a for a in argv if a not in flags]
    allow_empty = "--allow-empty" in argv
    allow_sample = "--allow-sample" in argv
    if len(args) > 1 or any(a.startswith("--") for a in args):
        print(__doc__.strip().splitlines()[-4], file=sys.stderr)
        return 2
    path = Path(args[0]) if args else DEFAULT
    try:
        pack, meta = read_pack(path)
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
    sample = [b.get("id") for b in books if b.get("id") == SAMPLE_BOOK_ID]
    if sample and not allow_sample:
        print("check_release_pack: FAIL — the pack carries the made-up sample book "
              f"{SAMPLE_BOOK_ID!r} of test APKs; a production release must not "
              "(see docs/DECISIONS.md D-50).", file=sys.stderr)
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
