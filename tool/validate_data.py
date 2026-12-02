#!/usr/bin/env python3
"""Validate the hymn corpus under data/ (see docs/HARNESS.md).

Checks: manifest shape, per-book entry integrity (unique numbers, every
entry resolves to a song file, no orphan songs, no duplicate song IDs),
song schema (required fields, non-empty verses), and — with --release —
the release scope: unsettled books are excluded (not errors), and every
song in a settled book must be at proofread 2.

Exit code 0 = clean, 1 = errors. Warnings do not fail the build.
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "data"
SETTLED = {"permission", "public-domain"}
REQUIRED_SONG_FIELDS = ["id", "work", "language", "title", "firstLine", "verses", "source", "proofread"]

errors: list[str] = []
warnings: list[str] = []


def load_json(path: Path):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception as e:  # noqa: BLE001 - report and continue
        errors.append(f"{path.relative_to(ROOT)}: invalid JSON: {e}")
        return None


def main() -> int:
    release = "--release" in sys.argv
    manifest = load_json(DATA / "manifest.json")
    if manifest is None:
        print("\n".join(errors))
        return 1
    if not isinstance(manifest.get("dataVersion"), int):
        errors.append("manifest.json: dataVersion must be an integer")

    seen_ids: dict[str, str] = {}
    total_songs = 0
    total_entries = 0
    for book_meta in manifest.get("books", []):
        book_id = book_meta.get("id", "?")
        book_dir = DATA / "books" / book_id
        book = load_json(book_dir / "book.json")
        if book is None:
            continue
        # The manifest and book.json must agree about the book's
        # identity and rights; a silent disagreement would pack one
        # book while reporting another.
        if book.get("book") != book_id:
            errors.append(f"book {book_id}: book.json 'book' is {book.get('book')!r}, manifest says {book_id!r}")
        if book_meta.get("rightsStatus") is not None and book_meta.get("rightsStatus") != book.get("rightsStatus"):
            errors.append(
                f"book {book_id}: rightsStatus mismatch - manifest {book_meta.get('rightsStatus')!r} "
                f"vs book.json {book.get('rightsStatus')!r}")
        rights = book.get("rightsStatus", "unsettled")
        if release and rights not in SETTLED:
            # The release rule is exclusion, not failure: an unsettled book
            # may live in the repo; it is left out of release packs, and its
            # songs are not release-checked.
            print(f"validate_data: release mode - excluding unsettled book {book_id} (rightsStatus={rights})")
            continue
        entries = book.get("entries", [])
        # Guard the entry shape before the gap math: a missing or
        # non-integer number used to crash max() with a TypeError
        # instead of reporting a data error.
        numbers = []
        for e in entries:
            n = e.get("number")
            if not isinstance(n, int) or isinstance(n, bool):
                errors.append(f"book {book_id}: entry {e.get('songId')!r} has a missing or non-integer number {n!r}")
            else:
                numbers.append(n)
        if len(numbers) != len(set(numbers)):
            errors.append(f"book {book_id}: duplicate hymn numbers")
        gaps = sorted(set(range(1, max(numbers) + 1)) - set(numbers)) if numbers else []
        if gaps:
            warnings.append(f"book {book_id}: numbering gaps at {gaps[:10]}{'...' if len(gaps) > 10 else ''}")
        referenced: set[str] = set()
        for entry in entries:
            total_entries += 1
            sid = entry.get("songId")
            referenced.add(sid)
            if sid in seen_ids:
                pass  # same text in several books is allowed (Work/Text/Entry)
            seen_ids.setdefault(sid, book_id)
        # song files
        files = sorted((book_dir / "songs").glob("*.json"))
        file_ids = set()
        file_id_first_seen: dict[str, str] = {}
        for f in files:
            song = load_json(f)
            if song is None:
                continue
            total_songs += 1
            rel = f.relative_to(ROOT)
            for field in REQUIRED_SONG_FIELDS:
                if field not in song:
                    errors.append(f"{rel}: missing field {field}")
            sid = song.get("id")
            # Two files in one book carrying the same id used to
            # collapse silently in the file_ids set; ids are stable
            # forever, so a duplicate inside a book is a data error.
            if sid in file_id_first_seen:
                errors.append(f"{rel}: duplicate song id {sid} (first seen in {file_id_first_seen[sid]})")
            else:
                file_id_first_seen[sid] = str(rel)
            file_ids.add(sid)
            if sid not in referenced:
                errors.append(f"{rel}: song {sid} is not referenced by book.json entries")
            verses = song.get("verses")
            if not isinstance(verses, list) or not verses or any(
                not isinstance(st, list) or not st or any(not isinstance(ln, str) or not ln.strip() for ln in st)
                for st in (verses or [])
            ):
                errors.append(f"{rel}: verses must be a non-empty list of stanzas of non-empty lines")
            if song.get("proofread") not in (0, 1, 2):
                errors.append(f"{rel}: proofread must be 0, 1 or 2")
            if release and song.get("proofread") != 2:
                errors.append(f"{rel}: proofread={song.get('proofread')} but releases require 2")
            if not str(song.get("firstLine", "")).strip():
                errors.append(f"{rel}: firstLine is empty")
            work = song.get("work") or {}
            for role in ("writer", "composer"):
                person = work.get(role)
                if person is None:
                    continue
                if not isinstance(person, dict) or not str(person.get("name", "")).strip():
                    errors.append(f"{rel}: work.{role} must be an object with a non-empty name")
                elif "alsoKnownAs" in person and not (
                    isinstance(person["alsoKnownAs"], list)
                    and all(isinstance(x, str) for x in person["alsoKnownAs"])
                ):
                    errors.append(f"{rel}: work.{role}.alsoKnownAs must be a list of strings")
        missing = referenced - file_ids
        for sid in sorted(missing):
            errors.append(f"book {book_id}: entry references missing song file for {sid}")

    for msg in warnings:
        print(f"WARNING: {msg}")
    for msg in errors:
        print(f"ERROR: {msg}")
    print(f"validate_data: {total_songs} songs, {total_entries} entries, "
          f"{len(errors)} errors, {len(warnings)} warnings" + (" [release mode]" if release else ""))
    return 1 if errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
