#!/usr/bin/env python3
"""Validate the public PWA hymn pack.

The Android development pack may contain data-in-progress. The public PWA
must contain only settled books and proofread texts, and it must not silently
publish an empty library.
"""
import json
import sys
from pathlib import Path

SETTLED = {"permission", "public-domain"}


def main() -> int:
    if len(sys.argv) not in (2, 3) or (len(sys.argv) == 3 and sys.argv[2] != "--allow-empty"):
        print("usage: check_public_pack.py PACK.json [--allow-empty]", file=sys.stderr)
        return 2
    path = Path(sys.argv[1])
    allow_empty = len(sys.argv) == 3
    try:
        pack = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        print(f"check_public_pack: cannot read {path}: {exc}", file=sys.stderr)
        return 1

    books = pack.get("books") or []
    songs = pack.get("songs") or []
    errors = []
    for book in books:
        if book.get("rightsStatus") not in SETTLED:
            errors.append(
                f"book {book.get('id', '?')}: rightsStatus={book.get('rightsStatus')!r}"
            )
    for song in songs:
        if song.get("proofread") != 2:
            errors.append(
                f"song {song.get('id', '?')}: proofread={song.get('proofread')!r}"
            )

    print(f"check_public_pack: {path} has {len(books)} books, {len(songs)} songs")
    if not songs and not allow_empty:
        errors.append("pack contains zero songs; settle and proofread at least one book before publishing")
    for error in errors:
        print(f"ERROR: {error}", file=sys.stderr)
    return 1 if errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
