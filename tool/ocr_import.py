#!/usr/bin/env python3
"""OCR-assisted hymn import (docs/PLAN.md §4.5, after the Zaideih pattern).

Reads pasted OCR text (from a phone scan of a printed page), splits it at
hymn-number lines, and reports what it found. DRY-RUN by default: nothing
is written unless --apply is passed. Drafts are marked proofread=0 and
need at least proofread pass 1 before any release (pass 2 is the goal). Drafts go
into the private data (the data root of tool/data_root.py); writing
into the synthetic fixtures/ is refused.

Usage:
  python3 tool/ocr_import.py --book houbungla < page.txt          # dry run
  python3 tool/ocr_import.py --book houbungla --apply < page.txt  # write drafts
"""
import argparse
import json
import re
import sys
from pathlib import Path

from data_root import data_root, is_fixture

START = re.compile(r"^\s*(\d{1,4})[.)]?\s+(\S.*)$")


def split_hymns(text: str):
    hymns, current = [], None
    for line in text.splitlines():
        m = START.match(line)
        if m and (current is None or int(m.group(1)) != current["number"]):
            if current:
                hymns.append(current)
            current = {"number": int(m.group(1)), "title": m.group(2).strip(), "lines": []}
        elif current is not None:
            current["lines"].append(line.rstrip())
    if current:
        hymns.append(current)
    for h in hymns:
        stanzas, cur = [], []
        for ln in h["lines"]:
            if ln.strip():
                cur.append(ln.strip())
            elif cur:
                stanzas.append(cur); cur = []
        if cur:
            stanzas.append(cur)
        h["verses"] = stanzas
        h["firstLine"] = stanzas[0][0] if stanzas else ""
    return hymns


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--book", required=True)
    ap.add_argument("--apply", action="store_true")
    ap.add_argument("--force", action="store_true",
                    help="with --apply, overwrite draft files that already exist")
    args = ap.parse_args()

    hymns = split_hymns(sys.stdin.read())
    if not hymns:
        print("ocr_import: found 0 hymns - empty input, or no hymn-number lines matched")
        return 1
    numbers = [h["number"] for h in hymns]
    gaps = sorted(set(range(min(numbers), max(numbers) + 1)) - set(numbers)) if numbers else []
    print(f"ocr_import: found {len(hymns)} hymns, numbers {min(numbers)}..{max(numbers)}")
    if gaps:
        print(f"ocr_import: MISSING numbers (check the scan): {gaps}")
    for h in hymns:
        if not h["verses"]:
            print(f"ocr_import: hymn {h['number']} has no verses (empty?)")
    if not args.apply:
        print("ocr_import: dry run — pass --apply to write draft song files")
        return 0
    root = data_root([])
    if is_fixture(root):
        print("ocr_import: no private data found (clone Kuki-Labu-Data into private-data/ "
              "or set KUKI_DATA_ROOT); drafts never go into the synthetic fixtures/")
        return 1
    out_dir = root / "data" / "books" / args.book / "songs"
    targets = {}
    for h in hymns:
        slug = re.sub(r"[^a-z0-9]+", "-", h["title"].lower()).strip("-")[:40] or "hymn"
        targets[h["number"]] = out_dir / f"{h['number']:03d}-{slug}.json"
    existing = [p for p in targets.values() if p.exists()]
    if existing and not args.force:
        print("ocr_import: refusing to overwrite existing draft files "
              "(pass --force to replace them):")
        for p in existing:
            print(f"ocr_import:   {p.relative_to(root)}")
        return 1
    out_dir.mkdir(parents=True, exist_ok=True)
    for h in hymns:
        slug = re.sub(r"[^a-z0-9]+", "-", h["title"].lower()).strip("-")[:40] or "hymn"
        song = {
            "id": f"draft-{args.book}-{h['number']:03d}",
            "work": {"title": h["title"]},
            "language": "thadou",
            "title": h["title"],
            "firstLine": h["firstLine"],
            "verses": h["verses"],
            "chorus": None,
            "chorusAfterEachVerse": False,
            "source": "OCR draft — unverified, proofread pass 1 required",
            "proofread": 0,
            "status": "active",
        }
        path = targets[h["number"]]
        path.write_text(json.dumps(song, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(f"ocr_import: wrote {path.relative_to(root)}")
    print("ocr_import: draft IDs (draft-...) are placeholders - the editor assigns the")
    print("ocr_import: permanent ID when adding the entry to book.json, before any merge.")
    print("ocr_import: remember to add entries to book.json and run validate_data.py")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
