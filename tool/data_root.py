"""Where the hymn corpus lives (see docs/DATA.md).

The real hymn texts are private: they live in the Kuki-Labu-Data
repository, not here. Every tool and the Gradle build look for a data
root - a directory holding data/ (manifest.json, normalization.json,
books/) and test-data/golden-search.tsv - in this order:

1. --data-root PATH on the command line, or KUKI_DATA_ROOT;
2. private-data/ in this repository: a clone of Kuki-Labu-Data
   (gitignored; the owner's checkout, and where CI jobs that hold the
   data key check it out);
3. fixtures/: the synthetic public corpus made by tool/make_fixture.py,
   with the same books and numbers as the real one. Pull requests and
   anyone without the data build and test against it.

app/build.gradle.kts resolves the same order; keep the two in step.
"""
import json
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PRIVATE = ROOT / "private-data"
FIXTURE = ROOT / "fixtures"


def _has_data(root: Path) -> bool:
    return (root / "data" / "manifest.json").is_file()


def data_root(argv: list[str] | None = None) -> Path:
    """The data root for this run; exits with a message when an explicit one is wrong."""
    argv = sys.argv if argv is None else argv
    explicit = None
    if "--data-root" in argv:
        try:
            explicit = argv[argv.index("--data-root") + 1]
        except IndexError:
            sys.exit("--data-root requires a path")
    explicit = explicit or os.environ.get("KUKI_DATA_ROOT") or None
    if explicit:
        root = Path(explicit).resolve()
        if not _has_data(root):
            sys.exit(f"data root {root} has no data/manifest.json")
        return root
    if _has_data(PRIVATE):
        return PRIVATE
    if not _has_data(FIXTURE):
        sys.exit(f"no hymn data: neither {PRIVATE} nor {FIXTURE} has data/manifest.json")
    return FIXTURE


def is_fixture(root: Path) -> bool:
    """True for the synthetic corpus: its manifest says "fixture": true."""
    manifest = json.loads((root / "data" / "manifest.json").read_text(encoding="utf-8"))
    return manifest.get("fixture") is True


def without_data_root(argv: list[str]) -> list[str]:
    """argv with any --data-root PATH pair removed (for tools that parse positionals)."""
    out, skip = [], False
    for a in argv:
        if skip:
            skip = False
        elif a == "--data-root":
            skip = True
        else:
            out.append(a)
    return out
