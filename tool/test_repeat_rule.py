#!/usr/bin/env python3
"""Repeat-mark rule and the schema-2 migration (D-198, D-199).

tool/repeat_rule.py accepts repeat marks written one way only; this
checks good and loose marks, group starts and ends, and the words left
when the marks are stripped. tool/migrate_data.py is then run on a copy
of the fixture given some loose marks: the result validates as schema 2,
every song is named "<book>-<number>" with no language field, and a
second run changes nothing.

Runs offline with the standard library only; exit 0 = pass.
"""
import json
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tool"))
import repeat_rule  # noqa: E402
from migrate_data import normalize_line  # noqa: E402

GOOD = ["Hossana (3) Chungnung pen’a (2)", "Pathen Amen (2).", "Bible thudih ahi, (2)", "{Hiche Pathen nipha hi,",
        "Van tonsot ol kihetna.} (2)", "Ka lam 50% & $1 * 2 - 3? hoi!"]
LOOSE = ["Kikhom’un kimvel’un.(2 vei)", "Pakai vahchoina la saovin (2 times)", "tai(x2)", "(seilep thei lou) 2x",
         "Na tonsot khang ( 2 )", "Chagate genthei te(3) Pakai", "Hosanna (10)", "(2) Pathen", "nao} 2",
         "{Refrain}- Aga kichom", "Pathen { hoi", "Pathen Amen x2", "Hallelujah X 3."]
NORMALIZED = {
    "Kikhom’un kimvel’un.(2 vei)": "Kikhom’un kimvel’un. (2)",
    "Pakai vahchoina la saovin (2 times) D.C.": "Pakai vahchoina la saovin (2) D.C.",
    "Na tonsot khang ( 2 )": "Na tonsot khang (2)",
    "Chagate genthei te(3) Pakai": "Chagate genthei te (3) Pakai",
    "Jesun pe ding(2)Aman eichang": "Jesun pe ding (2) Aman eichang",
    "Kachon khelna ngaidam in. }2": "Kachon khelna ngaidam in.} (2)",
    "Kong a chun hungkal un u-le nao} 2": "Kong a chun hungkal un u-le nao} (2)",
    "lvon choi bou kahi jeng vangin.} (2 vei)": "lvon choi bou kahi jeng vangin.} (2)",
    "{Refrain}- Aga kichom khom tei ding (2)": "(Refrain) Aga kichom khom tei ding (2)",
    "Ka lung a cham na kanei tai(x2)": "Ka lung a cham na kanei tai (2)",
    "Pathen Amen x2": "Pathen Amen (2)",
    "Hallelujah X 3.": "Hallelujah (3).",
    "Hossana (3) Chungnung pen’a (2)": "Hossana (3) Chungnung pen’a (2)",
}


def main() -> int:
    failures = []

    def expect(name: str, ok: bool) -> None:
        if not ok:
            failures.append(name)

    for line in GOOD:
        expect(f"good: {line}", repeat_rule.line_problems(line) == [])
    for line in LOOSE:
        expect(f"loose: {line}", repeat_rule.line_problems(line) != [])
    expect("strip marks", repeat_rule.strip("Hossana (3) Chungnung pen’a (2)") == "Hossana Chungnung pen’a")
    expect("strip group", repeat_rule.strip("Van tonsot ol kihetna.} (2)") == "Van tonsot ol kihetna.")
    expect("strip start", repeat_rule.strip("{Hiche Pathen nipha hi,") == "Hiche Pathen nipha hi,")
    expect("strip keeps punctuation", repeat_rule.strip("Pathen Amen (2).") == "Pathen Amen.")
    expect("closed group", repeat_rule.stanza_problems(["a", "{b", "c} (2)"]) == ([], []))
    expect("open group is an error", repeat_rule.stanza_problems(["{a", "b"])[0] != [])
    expect("nested group is an error", repeat_rule.stanza_problems(["{a", "{b", "c} (2)"])[0] != [])
    expect("end without start warns", repeat_rule.stanza_problems(["a", "b} (2)"]) == ([], [
        "line 2 ends a group with no '{' start yet (check the printed page)"]))
    for before, after in NORMALIZED.items():
        got = normalize_line(before)
        expect(f"normalize {before!r} -> {got!r}", got == after)
        expect(f"normalized is clean: {got!r}", repeat_rule.line_problems(got) == [])
    failures += migration_round_trip()
    for f in failures:
        print(f"FAIL: {f}", file=sys.stderr)
    print(f"test_repeat_rule: {'PASS' if not failures else f'{len(failures)} failure(s)'}")
    return 1 if failures else 0


def run(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run([sys.executable, *args], capture_output=True, text=True)


def migration_round_trip() -> list[str]:
    failures = []
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp) / "data-repo"
        shutil.copytree(ROOT / "fixtures" / "data", root / "data")
        manifest_path = root / "data" / "manifest.json"
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        manifest.pop("fixture", None)
        manifest.pop("schemaVersion", None)
        manifest_path.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
        version = manifest["dataVersion"]
        song_path = sorted((root / "data" / "books" / "lachom" / "songs").glob("003-*.json"))[0]
        song = json.loads(song_path.read_text(encoding="utf-8"))
        song["language"] = "kuki"
        song["id"] = "t0739"
        song["firstLine"] += " (2 vei)"
        song["verses"][0][1] += "(3)"
        song["verses"][0][2] = "{" + song["verses"][0][2]
        song["verses"][0][3] += " }2"
        song_path.write_text(json.dumps(song, indent=2), encoding="utf-8")
        book_path = root / "data" / "books" / "lachom" / "book.json"
        book = json.loads(book_path.read_text(encoding="utf-8"))
        book["entries"][2]["songId"] = "t0739"
        book_path.write_text(json.dumps(book, indent=2), encoding="utf-8")

        r = run(str(ROOT / "tool" / "migrate_data.py"), "--data-root", str(root))
        if r.returncode != 0:
            return [f"migration failed: {r.stdout}{r.stderr}"]
        r = run(str(ROOT / "tool" / "validate_data.py"), "--data-root", str(root))
        if r.returncode != 0 or "(schema 2)" not in r.stdout:
            failures.append(f"migrated data does not validate as schema 2: {r.stdout[-600:]}")
        after = json.loads(manifest_path.read_text(encoding="utf-8"))
        if after.get("schemaVersion") != 2 or after["dataVersion"] != version + 1:
            failures.append(f"manifest after migration: {after}")
        song = json.loads(song_path.read_text(encoding="utf-8"))
        if song["id"] != "lachom-003" or "language" in song or "(" in song["firstLine"]:
            failures.append(f"migrated song: {song['id']} {song.get('language')} {song['firstLine']!r}")
        if not song["verses"][0][1].endswith(" (3)") or not song["verses"][0][3].endswith("} (2)"):
            failures.append(f"migrated marks: {song['verses'][0]}")
        before = {p: p.read_bytes() for p in sorted(root.rglob("*.json"))}
        r = run(str(ROOT / "tool" / "migrate_data.py"), "--data-root", str(root))
        if r.returncode != 0 or before != {p: p.read_bytes() for p in sorted(root.rglob("*.json"))}:
            failures.append("a second migration changed the data")
        r = run(str(ROOT / "tool" / "migrate_data.py"), "--data-root", str(ROOT / "fixtures"))
        if r.returncode == 0:
            failures.append("migrate_data.py ran on the synthetic fixture")
    return failures


if __name__ == "__main__":
    raise SystemExit(main())
