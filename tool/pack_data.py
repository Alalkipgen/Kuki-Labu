#!/usr/bin/env python3
"""Pack data/ into app/src/main/assets/hymns-pack.json (docs/PLAN.md §4.2).

Runs validate_data.py first and refuses to pack a broken corpus.
With --release, books whose rights are not settled are excluded
(docs/DECISIONS.md D-10), together with songs only they reference.
"""
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "data"
OUT = ROOT / "app" / "src" / "main" / "assets" / "hymns-pack.json"
SETTLED = {"permission", "public-domain"}


def main() -> int:
    release = "--release" in sys.argv
    check = subprocess.run([sys.executable, str(ROOT / "tool" / "validate_data.py")] +
                           (["--release"] if release else []), capture_output=True, text=True)
    print(check.stdout, end="")
    if check.returncode != 0:
        print("pack_data: validation failed; not packing")
        return 1

    manifest = json.loads((DATA / "manifest.json").read_text(encoding="utf-8"))
    normalization = json.loads((DATA / "normalization.json").read_text(encoding="utf-8"))
    books, songs, seen = [], [], set()
    for book_meta in manifest["books"]:
        book_dir = DATA / "books" / book_meta["id"]
        book = json.loads((book_dir / "book.json").read_text(encoding="utf-8"))
        if release and book.get("rightsStatus") not in SETTLED:
            print(f"pack_data: excluding unsettled book {book['book']} (release mode)")
            continue
        books.append({
            "id": book["book"], "title": book["title"], "edition": book.get("edition"),
            "rightsStatus": book.get("rightsStatus", "unsettled"),
            "entries": book["entries"],
        })
        for entry in book["entries"]:
            sid = entry["songId"]
            if sid in seen:
                continue
            seen.add(sid)
            for f in (book_dir / "songs").glob("*.json"):
                song = json.loads(f.read_text(encoding="utf-8"))
                if song["id"] == sid:
                    work = dict(song["work"])
                    work["writer"] = (song["work"].get("writer") or {}).get("name") if isinstance(song["work"].get("writer"), dict) else song["work"].get("writer")
                    work["composer"] = (song["work"].get("composer") or {}).get("name") if isinstance(song["work"].get("composer"), dict) else song["work"].get("composer")
                    songs.append({
                        "id": song["id"], "work": work, "language": song["language"],
                        "title": song["title"], "firstLine": song["firstLine"],
                        "verses": song["verses"], "chorus": song.get("chorus"),
                        "chorusAfterEachVerse": song.get("chorusAfterEachVerse", False),
                        "solfa": song.get("solfa"), "source": song["source"],
                        "proofread": song.get("proofread", 0),
                        "rights": song.get("rights"), "status": song.get("status", "active"),
                    })
                    break
    pack = {"dataVersion": manifest["dataVersion"], "normalization": normalization,
            "books": books, "songs": songs}
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(pack, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"pack_data: wrote {OUT.relative_to(ROOT)} with {len(books)} books, {len(songs)} songs")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
