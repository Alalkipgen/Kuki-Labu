#!/usr/bin/env python3
"""One-off: move the hymn data from schema 1 to schema 2 (D-198, D-199).

Run once on Kuki-Labu-Data (tool/data_root.py: --data-root,
KUKI_DATA_ROOT, private-data/); a second run changes nothing. It
- drops every song's language field;
- names every song "<book>-<number>" ("houbungla-001"), in its file and
  in its book.json entry;
- writes repeat marks the schema-2 way (tool/repeat_rule.py): "(2 vei)",
  "(2 times)", "(x2)", "x2", "2x" and "( 2 )" become "(2)", one space before a
  mark, "}2" and "} 2" become "} (2)" against the words, "{ " becomes "{";
- takes the repeat marks out of each firstLine;
- sets schemaVersion 2 and raises dataVersion by one.
It then prints what a person still has to check against the printed
page. --dry-run reports without writing. The cleanup after the data
moved removes this tool (D-198).
"""
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import repeat_rule  # noqa: E402
from data_root import data_root, is_fixture  # noqa: E402

LONG_STANZA = 16
CUES = re.compile(r"\bD\.\s?C\.|\bD\.\s?S\.|\(Fine\)|\(:S:\)")


def normalize_line(line: str) -> str:
    t = re.sub(r"^\{Refrain\}-?\s*", "(Refrain) ", line)
    t = re.sub(r"\(\s*(\d+)\s*(?:vei|times?)\s*\)", r"(\1)", t, flags=re.IGNORECASE)
    t = re.sub(r"\(\s*x\s*(\d+)\s*\)", r"(\1)", t, flags=re.IGNORECASE)
    t = re.sub(r"\bx\s*(\d+)\b", r"(\1)", t, flags=re.IGNORECASE)
    t = re.sub(r"\b(\d+)\s*x\b", r"(\1)", t, flags=re.IGNORECASE)
    t = re.sub(r"\(\s*(\d+)\s*\)", r"(\1)", t)
    t = re.sub(r"\s*\}\s*\(?(\d+)\)?\s*$", r"} (\1)", t)
    t = re.sub(r"^\{\s+", "{", t)
    t = re.sub(r"(?<=[^\s}])\((\d+)\)", r" (\1)", t)
    t = re.sub(r"\((\d+)\)(?=[^\s.,;:!?])", r"(\1) ", t)
    return re.sub(r" {2,}", " ", t).strip()


def write_json(path: Path, doc) -> None:
    path.write_text(json.dumps(doc, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def migrate(root: Path, write: bool) -> tuple[dict, list[str]]:
    data = root / "data"
    manifest = json.loads((data / "manifest.json").read_text(encoding="utf-8"))
    counts = {"renamed": 0, "language": 0, "lines": 0, "firstLine": 0}
    review: list[str] = []
    for book_meta in manifest["books"]:
        book_id = book_meta["id"]
        book_dir = data / "books" / book_id
        book = json.loads((book_dir / "book.json").read_text(encoding="utf-8"))
        new_ids, numbers = {}, {}
        for entry in book["entries"]:
            old, number = entry["songId"], entry["number"]
            if old in new_ids:
                raise SystemExit(f"migrate_data: {book_id} names song {old} twice; give each entry its own file first")
            new_ids[old] = f"{book_id}-{number:03d}"
            numbers[new_ids[old]] = number
            if old != new_ids[old]:
                entry["songId"] = new_ids[old]
                counts["renamed"] += 1
        for path in sorted((book_dir / "songs").glob("*.json")):
            song = json.loads(path.read_text(encoding="utf-8"))
            before = json.dumps(song, ensure_ascii=False)
            if song["id"] not in new_ids and song["id"] not in numbers:
                raise SystemExit(f"migrate_data: {path.name} ({song['id']}) is in no {book_id} entry")
            song["id"] = new_ids.get(song["id"], song["id"])
            if song.pop("language", None) is not None:
                counts["language"] += 1
            for field in ("verses", "chords"):
                if isinstance(song.get(field), list):
                    for stanza in song[field]:
                        for i, line in enumerate(stanza):
                            stanza[i] = normalize_line(line)
                            counts["lines"] += stanza[i] != line
            for field in ("chorus", "chorusChords"):
                if isinstance(song.get(field), list):
                    lines = song[field]
                    for i, line in enumerate(lines):
                        lines[i] = normalize_line(line)
                        counts["lines"] += lines[i] != line
            first = repeat_rule.strip(normalize_line(song["firstLine"]))
            if first != song["firstLine"]:
                song["firstLine"] = first
                counts["firstLine"] += 1
            where = f"{book_id} {numbers[song['id']]}"
            stanzas = [(f"verse {i + 1}", st) for i, st in enumerate(song["verses"])]
            stanzas += [("chorus", song["chorus"])] if song.get("chorus") else []
            for name, lines in stanzas:
                review += [f"{where}, {name}: {w}" for w in repeat_rule.stanza_problems(lines)[1]]
                if len(lines) > LONG_STANZA:
                    review.append(f"{where}, {name}: {len(lines)} lines in one stanza (several stanzas run together?)")
                for line in lines:
                    if line.startswith("(Refrain) "):
                        review.append(f"{where}, {name}: '{{Refrain}}-' is now '(Refrain)' — a label, not a group")
                    if re.search(r"\) \(\d\)", line):
                        review.append(f"{where}, {name}: a phrase in brackets then a repeat mark — which words repeat?")
                    if CUES.search(line):
                        review.append(f"{where}, {name}: a D.C. / D.S. / Fine cue stays in the text")
            if write and json.dumps(song, ensure_ascii=False) != before:
                write_json(path, song)
        if write:
            write_json(book_dir / "book.json", book)
    if manifest.get("schemaVersion", 1) < 2:
        manifest = {"schemaVersion": 2, **{k: v for k, v in manifest.items() if k != "schemaVersion"}}
        manifest["dataVersion"] += 1
        counts["dataVersion"] = manifest["dataVersion"]
        if write:
            write_json(data / "manifest.json", manifest)
    return counts, review


def main() -> int:
    root = data_root()
    if is_fixture(root):
        print("migrate_data: this is the synthetic fixture; tool/make_fixture.py writes it", file=sys.stderr)
        return 1
    counts, review = migrate(root, write="--dry-run" not in sys.argv)
    print("migrate_data: " + ", ".join(f"{k} {v}" for k, v in counts.items()))
    if review:
        print(f"migrate_data: {len(review)} to check against the printed page:")
        print("\n".join(f"  - {r}" for r in review))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
