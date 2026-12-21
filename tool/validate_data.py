#!/usr/bin/env python3
"""Validate the hymn corpus (see docs/ARCHITECTURE.md §8).

The corpus is the data root's data/ (tool/data_root.py: --data-root,
KUKI_DATA_ROOT, private-data/, else the public fixtures/).

Checks: manifest shape, per-book entry integrity (unique numbers, every
entry resolves to a song file, no orphan songs, no duplicate song IDs),
song schema (required fields, non-empty verses, optional worship metadata;
schema 2 (D-198): no language field, song IDs "<book>-<number>", repeat
marks written one way, tool/repeat_rule.py),
the characters the bundled fonts draw (every letter must be in the fonts'
kept ranges or FONT_EXTRA, so hymns sent as a data update never need a
font the installed app lacks), and — with --release — the release scope:
unsettled books are excluded (not errors), and every song in a settled
book must be at least at proofread RELEASE_PROOFREAD (tool/release_rule.py).

Exit code 0 = clean, 1 = errors. Warnings do not fail the build.
"""
import json
import re
import sys
import unicodedata
from pathlib import Path

from data_root import data_root
from release_rule import RELEASE_PROOFREAD, SETTLED
import repeat_rule

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "data"  # replaced in main() by the resolved data root
REQUIRED_SONG_FIELDS = ["id", "work", "title", "firstLine", "verses", "source", "proofread"]
# The data's schemaVersion (data/manifest.json; none means 1). Schema 2
# (D-198) drops the language field, names each song "<book>-<number>"
# and writes repeat marks one way (tool/repeat_rule.py, D-199).
SCHEMAS = (1, 2)


def song_id_for(book_id: str, number: int) -> str:
    """The schema-2 song ID of a book's hymn: "houbungla-001"."""
    return f"{book_id}-{number:03d}"


def repeat_problems(song: dict) -> tuple[list[str], list[str]]:
    """(errors, warnings) for a schema-2 song's repeat marks and first line."""
    errors, warnings = [], []
    stanzas = [(f"verse {i + 1}", st) for i, st in enumerate(song.get("verses") or []) if isinstance(st, list)]
    if isinstance(song.get("chorus"), list):
        stanzas.append(("chorus", song["chorus"]))
    for where, lines in stanzas:
        lines = [ln for ln in lines if isinstance(ln, str)]
        for j, line in enumerate(lines):
            errors += [f"{where} line {j + 1}: {p}" for p in repeat_rule.line_problems(line)]
        group_errors, group_warnings = repeat_rule.stanza_problems(lines)
        errors += [f"{where}: {p}" for p in group_errors]
        warnings += [f"{where}: {p}" for p in group_warnings]
    first = song.get("firstLine")
    if isinstance(first, str) and (repeat_rule.strip(first) != first.strip() or repeat_rule.line_problems(first)):
        errors.append("firstLine must not carry repeat marks (lists show the words only)")
    return errors, warnings

# Guitar chords, the ChordPro way: "[G]Tonsot a [C]Pathen" (see
# domain/ChordPro.kt — the same chord and key shapes).
CHORD = re.compile(r"^[A-G][#b]?(?:m|maj|min|dim|aug|sus|add)?\d*(?:(?:sus|add|maj)\d+)*(?:/[A-G][#b]?)?$")
CHORD_KEY = re.compile(r"^[A-G][#b]?m?$")

# What the bundled fonts keep (tool/subset_fonts.py imports these): Basic
# Latin, Latin-1, Latin Extended-A, the spacing accents and General
# Punctuation, plus a few symbols. Hymn text outside them must be listed
# in FONT_EXTRA - adding one means running subset_fonts.py with the
# character present and shipping an app update before the data uses it.
FONT_RANGES = [(0x0020, 0x007E), (0x00A0, 0x017F), (0x02C6, 0x02DD), (0x2000, 0x206F)]
FONT_SYMBOLS = {0x20AC, 0x2122, 0x2212}  # euro, trade mark, minus
FONT_EXTRA = {0x2097, 0x266D}  # subscript l and flat, for sol-fa


def font_draws(cp: int) -> bool:
    return cp in FONT_SYMBOLS or cp in FONT_EXTRA or any(lo <= cp <= hi for lo, hi in FONT_RANGES)


def strings_in(value):
    if isinstance(value, str):
        yield value
    elif isinstance(value, list):
        for item in value:
            yield from strings_in(item)
    elif isinstance(value, dict):
        for item in value.values():
            yield from strings_in(item)


def undrawn(doc) -> list[int]:
    """Characters in any string of doc that the bundled fonts do not keep."""
    found = {ord(ch) for text in strings_in(doc) for ch in text}
    return sorted(cp for cp in found
                  if not font_draws(cp) and unicodedata.category(chr(cp)) not in ("Cc", "Cs"))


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
        errors.append(f"{path.relative_to(DATA.parent)}: invalid JSON: {e}")
        return None


def main() -> int:
    global DATA
    release = "--release" in sys.argv
    root = data_root()
    DATA = root / "data"
    manifest = load_json(DATA / "manifest.json")
    if manifest is None:
        print("\n".join(errors))
        return 1
    if not isinstance(manifest.get("dataVersion"), int):
        errors.append("manifest.json: dataVersion must be an integer")
    schema = manifest.get("schemaVersion", 1)
    if schema not in SCHEMAS:
        errors.append(f"manifest.json: schemaVersion must be one of {SCHEMAS}, not {schema!r}")
        schema = SCHEMAS[-1]

    seen_ids: dict[str, str] = {}
    total_songs = 0
    total_entries = 0
    for book_meta in manifest.get("books", []):
        book_id = book_meta.get("id", "?")
        book_dir = DATA / "books" / book_id
        book = load_json(book_dir / "book.json")
        if book is None:
            continue
        bad = undrawn({k: v for k, v in book.items() if k != "entries"})
        if bad:
            errors.append(f"book {book_id}: characters the bundled fonts lack: "
                          + " ".join(f"U+{cp:04X}" for cp in bad))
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
            n = entry.get("number")
            if schema >= 2 and isinstance(n, int) and sid != song_id_for(book_id, n):
                errors.append(f"book {book_id}: entry {n} names song {sid!r}; schema 2 names it "
                              f"{song_id_for(book_id, n)!r}")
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
            rel = f.relative_to(root)
            for field in REQUIRED_SONG_FIELDS + (["language"] if schema == 1 else []):
                if field not in song:
                    errors.append(f"{rel}: missing field {field}")
            if schema >= 2:
                if "language" in song:
                    errors.append(f"{rel}: schema 2 has no language field (D-198)")
                repeat_errors, repeat_warnings = repeat_problems(song)
                errors.extend(f"{rel}: {p}" for p in repeat_errors)
                warnings.extend(f"{rel}: {p}" for p in repeat_warnings)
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
            if release and isinstance(song.get("proofread"), int) and song["proofread"] < RELEASE_PROOFREAD:
                errors.append(f"{rel}: proofread={song.get('proofread')} but releases require "
                              f"{RELEASE_PROOFREAD} or more")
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
            bad = undrawn(song)
            if bad:
                errors.append(f"{rel}: characters the bundled fonts lack: "
                              + " ".join(f"U+{cp:04X}" for cp in bad)
                              + " (add to FONT_EXTRA in tool/validate_data.py and re-run tool/subset_fonts.py)")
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
    print(f"validate_data: {DATA} (schema {schema}) - {total_songs} songs, {total_entries} entries, "
          f"{len(errors)} errors, {len(warnings)} warnings" + (" [release mode]" if release else ""))
    return 1 if errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
