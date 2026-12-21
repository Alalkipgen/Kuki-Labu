#!/usr/bin/env python3
"""Repeat-mark rule and the schema-2 checks (D-198, D-199, D-206).

tool/repeat_rule.py accepts repeat marks written one way only; this
checks good and loose marks, group starts and ends, and the words left
when the marks are stripped. tool/validate_data.py is then run on copies
of the fixture: it passes as schema 2 and refuses schema 1 (no
schemaVersion), a language field, an old "t0001" ID, a loose repeat
mark and a first line with a mark.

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

GOOD = ["Hossana (3) Chungnung pen’a (2)", "Pathen Amen (2).", "Bible thudih ahi, (2)", "{Hiche Pathen nipha hi,",
        "Van tonsot ol kihetna.} (2)", "Ka lam 50% & $1 * 2 - 3? hoi!"]
LOOSE = ["Kikhom’un kimvel’un.(2 vei)", "Pakai vahchoina la saovin (2 times)", "tai(x2)", "(seilep thei lou) 2x",
         "Na tonsot khang ( 2 )", "Chagate genthei te(3) Pakai", "Hosanna (10)", "(2) Pathen", "nao} 2",
         "{Refrain}- Aga kichom", "Pathen { hoi", "Pathen Amen x2", "Hallelujah X 3."]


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
    failures += validator_cases()
    for f in failures:
        print(f"FAIL: {f}", file=sys.stderr)
    print(f"test_repeat_rule: {'PASS' if not failures else f'{len(failures)} failure(s)'}")
    return 1 if failures else 0


def run(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run([sys.executable, *args], capture_output=True, text=True)


def validator_cases() -> list[str]:
    """validate_data.py on fixture copies, each with one schema-1 trace."""

    def no_schema(root: Path) -> None:
        path = root / "data" / "manifest.json"
        manifest = json.loads(path.read_text(encoding="utf-8"))
        manifest.pop("schemaVersion")
        path.write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    def edit_song(change):
        def edit(root: Path) -> None:
            path = sorted((root / "data" / "books" / "lachom" / "songs").glob("003-*.json"))[0]
            song = json.loads(path.read_text(encoding="utf-8"))
            change(song)
            path.write_text(json.dumps(song, indent=2), encoding="utf-8")
        return edit

    def old_id(root: Path) -> None:
        edit_song(lambda song: song.update(id="t0739"))(root)
        path = root / "data" / "books" / "lachom" / "book.json"
        book = json.loads(path.read_text(encoding="utf-8"))
        book["entries"][2]["songId"] = "t0739"
        path.write_text(json.dumps(book, indent=2), encoding="utf-8")

    cases = [
        ("schema 2 fixture", None, None),
        ("schema 1 manifest", no_schema, "schemaVersion must be 2"),
        ("language field", edit_song(lambda song: song.update(language="kuki")), "no language field"),
        ("old ID", old_id, "schema 2 names it 'lachom-003'"),
        ("loose mark", edit_song(lambda song: song["verses"][0].__setitem__(1, song["verses"][0][1] + " (2 vei)")),
         "verse 1 line 2"),
        ("first line mark", edit_song(lambda song: song.update(firstLine=song["firstLine"] + " (2)")),
         "firstLine must not carry repeat marks"),
    ]
    failures = []
    for name, change, error in cases:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp) / "data-repo"
            shutil.copytree(ROOT / "fixtures" / "data", root / "data")
            if change:
                change(root)
            r = run(str(ROOT / "tool" / "validate_data.py"), "--data-root", str(root))
            if error is None and (r.returncode != 0 or "(schema 2)" not in r.stdout):
                failures.append(f"{name}: does not validate: {r.stdout[-600:]}")
            if error is not None and (r.returncode == 0 or error not in r.stdout):
                failures.append(f"{name}: not refused with {error!r}: {r.stdout[-600:]}")
    return failures


if __name__ == "__main__":
    raise SystemExit(main())
