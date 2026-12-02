#!/usr/bin/env python3
"""Fail if a packed hymn pack contains zero songs.

Release builds pack with --release, which excludes books whose rights
are not settled (the release rule, see docs/DECISIONS.md). Unsettled
books living in the repo are fine and must never be an error by
themselves — but a release whose pack ends up empty would ship an
empty hymn book, and nothing else in the pipeline notices. The release
workflow runs this guard on the release pack before building, so a
tag cut before any book's rights are settled fails loudly instead.

Usage: python3 tool/check_release_pack.py [pack.json]
Default path: app/src/main/assets/hymns-pack.json
Exit 0 = pack has at least one song; exit 1 = empty or unreadable.
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT = ROOT / "app" / "src" / "main" / "assets" / "hymns-pack.json"


def main() -> int:
    path = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT
    try:
        pack = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as e:
        print(f"check_release_pack: cannot read pack {path}: {e}", file=sys.stderr)
        return 1
    books = pack.get("books") or []
    songs = pack.get("songs") or []
    print(f"check_release_pack: {path} has {len(books)} books, {len(songs)} songs")
    if not songs:
        print("check_release_pack: FAIL — the pack contains zero songs; "
              "a release built from it would be an empty hymn book. "
              "Settle at least one book's rights before tagging a release "
              "(see docs/DECISIONS.md).", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
