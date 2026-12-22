#!/usr/bin/env python3
"""Write the synthetic public hymn corpus under fixtures/ (see docs/DATA.md).

The real hymn texts are private (the Kuki-Labu-Data repository). Pull
requests, forks and anyone without the data key build and test against
this fixture instead: the same three books with the same ids, titles,
hymn counts and song ids as the real corpus (data schema 2, D-198:
"houbungla-001", no language field), but made-up verses - random
lines from a small word list, with a fixed seed so every run writes the
same files. It is not, and must never become, a copy of the hymns.

A handful of entries are pinned because device tests name them: their
titles and opening lines are short phrases the tests already quote
(Houbungla 1, 2, 93 and 517). Every hymn has a made-up name word in its
title and first line and another in a later line, so the golden-search
set below can expect exactly one hit per query.

Writes fixtures/data/ (manifest.json with "fixture": true,
normalization.json, books/) and fixtures/test-data/golden-search.tsv.
Run it again only when the generator changes; CI checks the committed
files still match (python3 tool/make_fixture.py --check).
"""
import json
import random
import re
import shutil
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "fixtures"
SEED = 20261219

BOOKS = [  # id, title, hymn count
    ("houbungla", "Houbungla", 517),
    ("ladeilhen", "Ladeilhen", 219),
    ("lachom", "Lachom", 19),
]
SCHEMA = 2
NORMALIZATION = {"awgin": "ogin", "awnem": "onem"}

WORDS = (
    "pathen pakai lungset hinna itna thangvah lhagao chungnung nasa ahi tai ka na a in le hi "
    "jong khat nikho khovel vah thu mi lam ngai hoi lhung hung kipa pa chate gam mun deng vang "
    "jing ding nung sem kom dam hat lou kei nang eiho amin pan sung lhah vai chang thei pen"
).split()
SYLLABLES = ("thang lun mang vel hoi kim nei sat lal ngul min tong hen jam dou zin gou phal "
             "chin lhou pao kai nem lien mol dim sem bung zam").split()
# Coined words must not contain anything a test searches for.
RESERVED = ("jesu", "pakai", "pathen", "seinan", "lenna", "kalen", "hallelujah", "halelujah",
            "lungset", "leiset", "eisem", "lapi", "aw", "amen")
SOLFA = ["Doh is G.d", "Doh is A", "Doh is B♭, sₗ", "Doh is E♭. m", "Doh is C m", "Doh is F. s.",
         "Doh is D.d", "Doh is A♭ d", "Doh is G.sₗ"]
CHORDS = ["G", "C", "D", "Em", "Am", "F", "Bb", "D7"]

# One stanza with the punctuation and capitals the real corpus uses, so
# the font coverage check (tool/subset_fonts.py --check) sees them here too.
SAMPLER = ("lachom", 19, [
    "Ram, Wan, Yah: \u201cPathen\u201d \u2018hoi\u2019 ahi; amen\u2026",
    "Ka lam 50% & $1 * 2 - 3? hoi! a\\b ^ ding e",
])

# (book, number): title, first line, extra fixed line or None, sol-fa or None
PINNED = {
    ("houbungla", 1): ("LEISET CHUNGA CHENG MIJOUSEN", "Leiset chunga cheng mijousen", None, "Doh is G.d"),
    ("houbungla", 2): ("EISEM'A EIHUHHING PAU CHU VAHCHOIJUN", "Eisem'a eihuhhing pau chu vahchoijun", None, None),
    ("houbungla", 93): ("JESU SEINAN KA JAI", "Jesu seinan ka jai e", None, None),
    ("houbungla", 517): ("LAPI", "Lapi ka sa ding e", None, None),
}
# Stanza counts device tests scroll through (the reader keeps its place
# across a focus-mode change in Houbungla 3, five verses in the real book).
# The extra stanzas come from their own random stream, so the rest of the
# fixture does not shift.
LONG = {("houbungla", 3): 5}
# "kalenna" in three spellings across three books (search ignoring spaces).
KALENNA = {
    ("houbungla", 40): "Kalenna gamthip ka ngai e",
    ("ladeilhen", 12): "Ka lenna gam lam ka jot e",
    ("lachom", 5): "Kalen na mun a hoi e",
}
# Repeat marks (D-199) on one hymn, written over its random text so the
# rest of the fixture does not shift: words sung again mid-line and at the
# end, a mark before punctuation, a group of lines, a mark in the chorus.
REPEATS = ("houbungla", 4)


def add_repeats(song: dict) -> str:
    """Marks the REPEATS hymn; returns the marked line without its marks (a golden query)."""
    v = song["verses"]
    words = v[0][1].split(" ")
    v[0][1] = " ".join(words[:2]) + " (3) " + " ".join(words[2:]) + " (2)"
    v[0][3] += " (2)."
    v[1][1] = "{" + v[1][1]
    v[1][3] += "} (2)"
    song["chorus"][-1] += " (2)"
    return " ".join(words)


def coined(rng: random.Random, used: set[str]) -> str:
    while True:
        word = "".join(rng.choice(SYLLABLES) for _ in range(rng.choice((2, 3))))
        if word in used or any(r in word for r in RESERVED):
            continue
        if any(word in u or u in word for u in used):
            continue
        used.add(word)
        return word


def line(rng: random.Random, words: int | None = None) -> str:
    n = words or rng.randint(4, 7)
    picked = [rng.choice(WORDS) for _ in range(n)]
    roll = rng.random()
    if roll < 0.22:
        picked.insert(rng.randrange(len(picked)), "Jesu")
    elif roll < 0.30:
        picked.insert(rng.randrange(len(picked)), "hallelujah")
    text = " ".join(picked)
    return text[0].upper() + text[1:]


def chord_line(rng: random.Random, text: str) -> str:
    words = text.split(" ")
    for i in sorted({0, rng.randrange(len(words))}):
        words[i] = f"[{rng.choice(CHORDS)}]{words[i]}"
    return " ".join(words)


def slug(title: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", title.lower().replace("'", "")).strip("-")[:40].strip("-")


def song_for(rng, used, song_id, book_id, number, writers):
    pinned = PINNED.get((book_id, number))
    name, lyric_word = coined(rng, used), coined(rng, used)
    if pinned:
        title, first, _extra, solfa = pinned
    else:
        tail = [rng.choice(WORDS) for _ in range(rng.randint(1, 3))]
        title = " ".join([name] + tail).upper()
        first = " ".join([name] + tail + [rng.choice(WORDS)])
        first = first[0].upper() + first[1:]
        solfa = rng.choice(SOLFA) if rng.random() < 0.3 else None
    stanzas = 6 if (book_id, number) == ("houbungla", 1) else rng.randint(2, 4)
    verses = [[line(rng) for _ in range(4)] for _ in range(stanzas)]
    verses[0][0] = first
    if LONG.get((book_id, number), 0) > stanzas:
        side = random.Random(f"{SEED}/{book_id}/{number}")
        verses += [[line(side) for _ in range(4)] for _ in range(LONG[(book_id, number)] - stanzas)]
    marked = verses[1 % stanzas]
    marked[2] = f"{lyric_word.capitalize()} {line(rng, 3).lower()}"
    if (book_id, number) in KALENNA:
        verses[-1][1] = KALENNA[(book_id, number)]
    if (book_id, number) == SAMPLER[:2]:
        verses.append(list(SAMPLER[2]))
    song = {
        "id": song_id,
        "work": {"title": title},
        "title": title,
        "firstLine": first,
        "verses": verses,
        "source": f"Synthetic fixture (tool/make_fixture.py), {book_id} {number}",
        "proofread": 0,
        "status": "active",
    }
    if rng.random() < 0.4 or (book_id, number) == ("houbungla", 1):
        song["chorus"] = [line(rng) for _ in range(rng.randint(2, 4))]
        song["chorusAfterEachVerse"] = rng.random() < 0.5
    if solfa:
        song["solfa"] = solfa
    if rng.random() < 0.08:
        writer = rng.choice(writers)
        song["work"]["writer"] = {"name": writer, "alsoKnownAs": [writer.split()[0][0] + ". " + writer.split()[1]]}
    if rng.random() < 0.05 and not pinned:
        song["key"] = rng.choice(["G", "C", "D", "F", "Bb", "Am"])
        song["chords"] = [[chord_line(rng, ln) for ln in st] for st in verses]
        if "chorus" in song:
            song["chorusChords"] = [chord_line(rng, ln) for ln in song["chorus"]]
    return song, name, lyric_word


def build(out: Path) -> None:
    rng = random.Random(SEED)
    used: set[str] = set()
    writers = [f"{coined(rng, used).capitalize()} {coined(rng, used).capitalize()}" for _ in range(6)]
    data = out / "data"
    manifest = {"schemaVersion": SCHEMA, "dataVersion": 1, "fixture": True, "books": []}
    golden: list[tuple[str, str, str]] = []
    for book_id, title, count in BOOKS:
        manifest["books"].append({"id": book_id, "title": title, "rightsStatus": "unsettled"})
        entries = []
        songs_dir = data / "books" / book_id / "songs"
        songs_dir.mkdir(parents=True)
        for number in range(1, count + 1):
            song_id = f"{book_id}-{number:03d}"
            song, name, lyric_word = song_for(rng, used, song_id, book_id, number, writers)
            if (book_id, number) == REPEATS:
                golden.append((add_repeats(song), f"{book_id}/{number}", "lyric line across repeat marks"))
            entries.append({"number": number, "songId": song_id})
            path = songs_dir / f"{number:03d}-{slug(song['title'])}.json"
            path.write_text(json.dumps(song, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
            key = f"{book_id}/{number}"
            if (book_id, number) not in PINNED and number % 23 == 7:
                golden.append((" ".join(song["title"].split()[:2]), key, f"title ({title} {number})"))
                marked = next(ln for st in song["verses"] for ln in st if ln.lower().startswith(lyric_word))
                golden.append((marked, key, "lyric line"))
        book = {"book": book_id, "title": title, "edition": "Synthetic fixture for tests",
                "rightsStatus": "unsettled", "entries": entries}
        (data / "books" / book_id / "book.json").write_text(
            json.dumps(book, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    golden = [("LEISET CHUNGA CHENG MIJOUSEN", "houbungla/1", "title (Houbungla 1)"),
              ("Leiset chunga cheng mijousen", "houbungla/1", "first line phrase"),
              ("Jesu seinan", "houbungla/93", "title (Houbungla 93)")] + golden
    (data / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    (data / "normalization.json").write_text(json.dumps(NORMALIZATION, indent=2) + "\n", encoding="utf-8")
    tsv = out / "test-data" / "golden-search.tsv"
    tsv.parent.mkdir(parents=True)
    rows = ["query\texpected_top3\tnote"] + ["\t".join(r) for r in golden]
    tsv.write_text("\n".join(rows) + "\n", encoding="utf-8")


def tree(root: Path) -> dict[str, bytes]:
    # Shared test vectors have their own generator; compare only our outputs.
    return {
        str(p.relative_to(root)): p.read_bytes()
        for sub in ("data", "test-data")
        for p in sorted((root / sub).rglob("*")) if p.is_file()
    }


def main() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        fresh = Path(tmp) / "fixtures"
        build(fresh)
        if "--check" in sys.argv:
            if tree(fresh) != (tree(OUT) if OUT.is_dir() else {}):
                print("make_fixture: fixtures/ differs from what tool/make_fixture.py writes; "
                      "run python3 tool/make_fixture.py and commit", file=sys.stderr)
                return 1
            print("make_fixture: fixtures/ is up to date")
            return 0
        for sub in ("data", "test-data"):
            shutil.rmtree(OUT / sub, ignore_errors=True)
        OUT.mkdir(exist_ok=True)
        for sub in ("data", "test-data"):
            shutil.copytree(fresh / sub, OUT / sub)
    print(f"make_fixture: wrote {OUT.relative_to(ROOT)}/data and test-data/golden-search.tsv")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
