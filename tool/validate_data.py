#!/usr/bin/env python3
"""Validate the hymn corpus under data/ (see docs/HARNESS.md).

Checks: manifest shape, per-book entry integrity (unique numbers, every
entry resolves to a song file, no orphan songs, no duplicate song IDs),
song schema (required fields, non-empty verses, optional worship metadata),
and — with --release — the release scope: unsettled books are excluded
(not errors), and every song in a settled book must be at proofread 2.

Exit code 0 = clean, 1 = errors. Warnings do not fail the build.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "data"
SETTLED = {"permission", "public-domain"}
REQUIRED_SONG_FIELDS = ["id", "work", "language", "title", "firstLine", "verses", "source", "proofread"]

# Guitar chords, the ChordPro way: "[G]Tonsot a [C]Pathen" (see
# domain/ChordPro.kt — the same chord and key shapes).
CHORD = re.compile(r"^[A-G][#b]?(?:m|maj|min|dim|aug|sus|add)?\d*(?:(?:sus|add|maj)\d+)*(?:/[A-G][#b]?)?$")
CHORD_KEY = re.compile(r"^[A-G][#b]?m?$")


def strip_chords(line: str):
    """The lyric text of a ChordPro line, or None if a bracket is broken or holds a non-chord."""
    out, i = [], 0
    while i < len(line):
        c = line[i]
        if c == "[":
            close = line.find("]", i + 1)
            if close < 0 or not CHORD.match(line[i + 1:close]):
                return None
            i = close + 1
        elif c == "]":
            return None
        else:
            out.append(c)
            i += 1
    return "".join(out)


def chord_problems(song: dict) -> list[str]:
    """Optional 'chords' (parallel to verses) and 'chorusChords' (to chorus)
    must strip to exactly their lyric lines — same stanzas, same lines,
    same words — or the reader would put chords over the wrong words."""
    problems = []
    pairs = []
    chords, chorus_chords = song.get("chords"), song.get("chorusChords")
    if chords is not None:
        verses = song.get("verses") or []
        if not isinstance(chords, list) or len(chords) != len(verses):
            return ["optional 'chords' must have one list of lines per stanza"]
        pairs += [(f"chords[{i}]", st, ch) for i, (st, ch) in enumerate(zip(verses, chords))]
    if chorus_chords is not None:
        if song.get("chorus") is None:
            return ["optional 'chorusChords' needs a chorus"]
        pairs.append(("chorusChords", song["chorus"], chorus_chords))
    for where, lyrics, chord_lines in pairs:
        if not isinstance(chord_lines, list) or len(chord_lines) != len(lyrics):
            problems.append(f"{where} must have one line per lyric line")
            continue
        for j, (lyric, chord_line) in enumerate(zip(lyrics, chord_lines)):
            text = strip_chords(chord_line) if isinstance(chord_line, str) else None
            if text is None:
                problems.append(f"{where}[{j}] is not a ChordPro line ([G], [Em], [D/F#] … only)")
            elif text != lyric:
                problems.append(f"{where}[{j}] without its chords must equal the lyric line exactly")
    return problems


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
        if book.get("book") != book_id:
            errors.append(f"book {book_id}: book.json 'book' is {book.get('book')!r}, manifest says {book_id!r}")
        if book_meta.get("rightsStatus") is not None and book_meta.get("rightsStatus") != book.get("rightsStatus"):
            errors.append(
                f"book {book_id}: rightsStatus mismatch - manifest {book_meta.get('rightsStatus')!r} "
                f"vs book.json {book.get('rightsStatus')!r}")
        rights = book.get("rightsStatus", "unsettled")
        if release and rights not in SETTLED:
            print(f"validate_data: release mode - excluding unsettled book {book_id} (rightsStatus={rights})")
            continue
        entries = book.get("entries", [])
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
            seen_ids.setdefault(sid, book_id)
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
            # Optional worship metadata fields (Phase 4 future-proof schema)
            if "key" in song and song["key"] is not None:
                if not isinstance(song["key"], str) or not CHORD_KEY.match(song["key"]):
                    errors.append(f"{rel}: optional 'key' must be a key like G, Bb or F#m")
            if "defaultTempoBpm" in song and song["defaultTempoBpm"] is not None:
                bpm = song["defaultTempoBpm"]
                if not isinstance(bpm, int) or isinstance(bpm, bool) or not (30 <= bpm <= 240):
                    errors.append(f"{rel}: optional 'defaultTempoBpm' must be an integer between 30 and 240")
            errors.extend(f"{rel}: {problem}" for problem in chord_problems(song))
            for url_field in ("audioUrl", "youtubeUrl"):
                if url_field in song and song[url_field] is not None:
                    val = song[url_field]
                    if not isinstance(val, str) or not val.startswith("https://"):
                        errors.append(f"{rel}: optional '{url_field}' must be an https:// URL")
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
