#!/usr/bin/env python3
"""Chord rule fixture test (D-64, see docs/DECISIONS.md).

validate_data.py accepts optional ChordPro chords beside the lyrics only
when every chord line, with its [chords] removed, is exactly its lyric
line. This checks the rule on small hand-made songs: good chords pass;
a wrong word, a missing line, a broken bracket, a non-chord, a stray
chorusChords and a bad key each fail.

Runs offline with the standard library only; exit 0 = pass.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from validate_data import CHORD_KEY, chord_problems, strip_chords  # noqa: E402

SONG = {
    "verses": [["Tonsot a Pathen", "Ka phat jing e"]],
    "chorus": ["Halleluiah"],
    "chords": [["[G]Tonsot a [C]Pathen", "Ka [D/F#]phat jing [G]e"]],
    "chorusChords": ["[Em]Hallelu[Bbmaj7]iah"],
}


def with_(**changes) -> dict:
    return {**SONG, **changes}


def main() -> int:
    failures = []

    def expect(name: str, ok: bool) -> None:
        if not ok:
            failures.append(name)

    expect("good chords pass", chord_problems(SONG) == [])
    expect("no chords pass", chord_problems({"verses": SONG["verses"]}) == [])
    expect("strip keeps lyric", strip_chords("[G]Tonsot a [C]Pathen") == "Tonsot a Pathen")
    expect("chord inside a word", strip_chords("Hallelu[Am]iah") == "Halleluiah")
    expect("wrong word fails", chord_problems(with_(chords=[["[G]Tonsot a [C]Pasian", "Ka phat jing e"]])) != [])
    expect("missing line fails", chord_problems(with_(chords=[["[G]Tonsot a [C]Pathen"]])) != [])
    expect("missing stanza fails", chord_problems(with_(chords=[])) != [])
    expect("broken bracket fails", chord_problems(with_(chords=[["[G Tonsot a Pathen", "Ka phat jing e"]])) != [])
    expect("stray bracket fails", chord_problems(with_(chords=[["G] Tonsot a Pathen", "Ka phat jing e"]])) != [])
    expect("non-chord fails", chord_problems(with_(chords=[["[Verse]Tonsot a Pathen", "Ka phat jing e"]])) != [])
    expect("chorusChords need a chorus", chord_problems({"verses": [["A"]], "chorusChords": ["[G]A"]}) != [])
    expect("keys accepted", all(CHORD_KEY.match(k) for k in ("G", "Bb", "F#m", "Em")))
    expect("bad keys rejected", not any(CHORD_KEY.match(k) for k in ("H", "g", "G major", "")))

    for name in failures:
        print(f"FAIL: {name}")
    print("chord rule: ok" if not failures else f"chord rule: {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
