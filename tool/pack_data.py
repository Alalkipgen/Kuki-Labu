#!/usr/bin/env python3
"""Pack data/ into a hymns-pack.json (docs/PLAN.md §4.2).

The app build calls this per variant (Gradle tasks pack<Variant>Hymns write
under app/build/generated/hymnpack/); run by hand it writes build/hymns-pack.json
unless --output is given. Nothing is written into src/ (see docs/DECISIONS.md).

Runs validate_data.py first and refuses to pack a broken corpus.
With --release, books whose rights are not settled are excluded
(see docs/DECISIONS.md), together with songs only they reference.
With --sample DIR, the books of another corpus with the same layout are
added after data/'s — only test APKs do this, with the made-up hymns in
sample-data/ (D-50); tool/check_release_pack.py refuses such a pack
unless --allow-sample is given.
"""
import hashlib
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "data"
DEFAULT_OUT = ROOT / "build" / "hymns-pack.json"
SETTLED = {"permission", "public-domain"}


def main() -> int:
    release = "--release" in sys.argv
    output = DEFAULT_OUT
    if "--output" in sys.argv:
        try:
            output = Path(sys.argv[sys.argv.index("--output") + 1])
        except (IndexError, ValueError):
            print("pack_data: --output requires a path", file=sys.stderr)
            return 2
        if not output.is_absolute():
            output = ROOT / output
    meta_out = None
    if "--meta" in sys.argv:
        try:
            meta_out = Path(sys.argv[sys.argv.index("--meta") + 1])
        except (IndexError, ValueError):
            print("pack_data: --meta requires a path", file=sys.stderr)
            return 2
        if not meta_out.is_absolute():
            meta_out = ROOT / meta_out
    roots = [DATA]
    if "--sample" in sys.argv:
        try:
            sample = Path(sys.argv[sys.argv.index("--sample") + 1])
        except (IndexError, ValueError):
            print("pack_data: --sample requires a directory", file=sys.stderr)
            return 2
        roots.append(sample if sample.is_absolute() else ROOT / sample)
    for data_root in roots:
        check = subprocess.run([sys.executable, str(ROOT / "tool" / "validate_data.py"), "--data", str(data_root)] +
                               (["--release"] if release else []), capture_output=True, text=True)
        print(check.stdout, end="")
        if check.returncode != 0:
            print(f"pack_data: validation of {data_root} failed; not packing")
            return 1

    manifest = json.loads((DATA / "manifest.json").read_text(encoding="utf-8"))
    normalization = json.loads((DATA / "normalization.json").read_text(encoding="utf-8"))
    book_dirs = []
    for data_root in roots:
        root_manifest = json.loads((data_root / "manifest.json").read_text(encoding="utf-8"))
        book_dirs += [data_root / "books" / meta["id"] for meta in root_manifest["books"]]
    books, songs, seen = [], [], set()
    for book_dir in book_dirs:
        book = json.loads((book_dir / "book.json").read_text(encoding="utf-8"))
        if release and book.get("rightsStatus") not in SETTLED:
            print(f"pack_data: excluding unsettled book {book['book']} (release mode)")
            continue
        books.append({
            "id": book["book"], "title": book["title"], "edition": book.get("edition"),
            "rightsStatus": book.get("rightsStatus", "unsettled"),
            "entries": book["entries"],
        })
        # Index this book's song files once, by id: the previous
        # per-entry glob+parse scan was O(entries x files) JSON parses
        # and grew quadratically with the corpus.
        songs_by_id = {}
        for f in (book_dir / "songs").glob("*.json"):
            song_doc = json.loads(f.read_text(encoding="utf-8"))
            songs_by_id.setdefault(song_doc["id"], song_doc)
        for entry in book["entries"]:
            sid = entry["songId"]
            if sid in seen:
                continue
            seen.add(sid)
            song = songs_by_id.get(sid)
            if song is not None:
                # writer/composer stay whole objects ({name, alsoKnownAs});
                # the app reads the name for display and folds the
                # also-known-as variants into the search index.
                work = dict(song["work"])
                songs.append({
                    "id": song["id"], "work": work, "language": song["language"],
                    "title": song["title"], "firstLine": song["firstLine"],
                    "verses": song["verses"], "chorus": song.get("chorus"),
                    "chorusAfterEachVerse": song.get("chorusAfterEachVerse", False),
                    "solfa": song.get("solfa"), "source": song["source"],
                    "proofread": song.get("proofread", 0),
                    "rights": song.get("rights"), "status": song.get("status", "active"),
                })
    # contentHash fingerprints exactly what the app imports, so an install
    # re-imports whenever the content changes, even if dataVersion does not
    # (see docs/DECISIONS.md). packMode records which rule built the pack.
    content = {"normalization": normalization, "books": books, "songs": songs}
    canonical = json.dumps(content, ensure_ascii=False, sort_keys=True, separators=(",", ":"))
    pack = {"dataVersion": manifest["dataVersion"],
            "packMode": "release" if release else "dev",
            "contentHash": hashlib.sha256(canonical.encode("utf-8")).hexdigest(),
            **content}
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(pack, ensure_ascii=False, indent=1), encoding="utf-8")
    if meta_out is not None:
        # The sidecar (see docs/DECISIONS.md): everything the app needs to decide "already
        # imported" without parsing the full pack at every launch. It is
        # written from the same values as the pack, in the same run.
        meta = {key: pack[key] for key in ("dataVersion", "packMode", "contentHash", "normalization")}
        meta["songCount"] = len(songs)
        meta_out.parent.mkdir(parents=True, exist_ok=True)
        meta_out.write_text(json.dumps(meta, ensure_ascii=False, indent=1), encoding="utf-8")
    try:
        display = output.relative_to(ROOT)
    except ValueError:
        display = output
    print(f"pack_data: wrote {display} with {len(books)} books, {len(songs)} songs")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
