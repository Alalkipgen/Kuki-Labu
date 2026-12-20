#!/usr/bin/env python3
"""Subset the bundled fonts to the Latin the app draws (see docs/ARCHITECTURE.md §8).

The app renders only Latin: Thadou hymn text and English UI text. The
published font files also carry Greek, Cyrillic, Vietnamese and large
symbol sets that never show and only make the APK bigger. This tool
keeps, in every font under app/src/main/res/font/:

  * Basic Latin, Latin-1 Supplement, Latin Extended-A and the spacing
    accents (U+02C6-U+02DD);
  * General Punctuation (quotes, dashes, ellipsis, bullets, ‹ ›), € ™ −;
  * FONT_EXTRA from tool/validate_data.py (♭ and ₗ for sol-fa): the
    letters outside those ranges that hymn data may use. The validator
    refuses any other, so a data update never needs a glyph the fonts
    lack;
  * every other character used in the hymn data (all books; the data
    root of tool/data_root.py), the UI strings, the Kotlin sources and
    the in-app texts in res/raw, if the font has it.

Every OpenType layout feature stays (the app uses `tnum` for hymn
numbers), and so do legacy kerning, hinting, the .notdef outline and
every name record: family names, copyright and licence fields. Glyph
names (the `post` table) are dropped; Android never reads them. File
names and the font XML references do not change.

A family with a Reserved Font Name is left as published: OFL condition 3
says a modified copy may not use the reserved name, and the app keeps
the family names. Reserved names are read from the notices in
res/raw/ofl_1_1.txt (the list the app shows) and from each font's own
copyright record. Every font file needs a notice there.

Usage (needs fontTools; CI pins the version in .github/workflows/ci.yml):
  python3 tool/subset_fonts.py          subset new or replaced fonts in place
                                        (--force: every font, again)
  python3 tool/subset_fonts.py --check  change nothing; fail if a font is
                                        not subset, has no licence notice,
                                        or lacks a letter the text uses

Exit code 0 = clean, 1 = errors.
"""
import argparse
import io
import re
import sys
import unicodedata
from pathlib import Path

from fontTools import subset
from fontTools.ttLib import TTFont

from data_root import data_root
from validate_data import FONT_EXTRA

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
FONT_DIR = RES / "font"
NOTICES = RES / "raw" / "ofl_1_1.txt"

# Kept in every font. Text sources add to this (see keep_set).
BASE_RANGES = [(0x0020, 0x007E), (0x00A0, 0x017F), (0x02C6, 0x02DD), (0x2000, 0x206F)]
BASE_EXTRA = {0x20AC, 0x2122, 0x2212}  # € ™ −
# Letters of other scripts and extended Latin. A subset font has none of
# these unless the text uses them; finding one means the font was added
# or replaced without running this tool.
FOREIGN_LETTERS = (0x0180, 0x1FFF)
# Features that must survive a subset when the font had them.
KEY_FEATURES = {"tnum", "kern", "liga"}

errors: list[str] = []


def in_base(cp: int) -> bool:
    return cp in BASE_EXTRA or any(lo <= cp <= hi for lo, hi in BASE_RANGES)


def codepoints(paths) -> set[int]:
    found: set[int] = set()
    for path in paths:
        found |= {ord(ch) for ch in path.read_text(encoding="utf-8")}
    return {cp for cp in found if unicodedata.category(chr(cp)) not in ("Cc", "Cs")}


def text_codepoints() -> set[int]:
    """Characters in the hymn data and the UI strings: every font must draw them."""
    paths = sorted((data_root() / "data").rglob("*.json")) + sorted(RES.glob("values*/strings.xml"))
    return codepoints(paths)


def keep_set(text: set[int]) -> set[int]:
    other = sorted((ROOT / "app" / "src" / "main" / "java").rglob("*.kt")) + sorted((RES / "raw").glob("*.txt"))
    keep = set(BASE_EXTRA) | set(FONT_EXTRA) | text | codepoints(other)
    for lo, hi in BASE_RANGES:
        keep |= set(range(lo, hi + 1))
    return keep


def read_notices() -> dict[str, str]:
    """Family name → its copyright notice, from the list above the licence text."""
    notices: dict[str, list[str]] = {}
    current = None
    for line in NOTICES.read_text(encoding="utf-8").splitlines():
        if line.startswith("-----"):
            break
        if line and not line[0].isspace():
            current = line.strip()
        elif line.strip() and current:
            notices.setdefault(current, []).append(line.strip())
    return {family: " ".join(lines) for family, lines in notices.items()}


def slug(family: str) -> str:
    return re.sub(r"[^a-z0-9]+", "_", family.lower()).strip("_")


def family_of(path: Path, notices: dict[str, str]):
    matches = [f for f in notices if path.stem == slug(f) or path.stem.startswith(slug(f) + "_")]
    return max(matches, key=len) if matches else None


def copyright_of(font: TTFont) -> str:
    return font["name"].getDebugName(0) or ""


def features(font: TTFont) -> set[str]:
    tags: set[str] = set()
    for table in ("GSUB", "GPOS"):
        if table in font and font[table].table.FeatureList:
            tags |= {r.FeatureTag for r in font[table].table.FeatureList.FeatureRecord}
    if "kern" in font:
        tags.add("kern")
    return tags


def names(font: TTFont) -> set[tuple]:
    return {(n.nameID, n.platformID, n.platEncID, n.langID, n.toUnicode()) for n in font["name"].names}


def make_subset(data: bytes, keep: set[int]) -> bytes:
    options = subset.Options()
    options.layout_features = ["*"]
    options.name_IDs = ["*"]
    options.name_languages = ["*"]
    options.name_legacy = True
    options.legacy_kern = True
    options.notdef_outline = True
    options.passthrough_tables = True
    font = TTFont(io.BytesIO(data))
    subsetter = subset.Subsetter(options)
    subsetter.populate(unicodes=keep)
    subsetter.subset(font)
    out = io.BytesIO()
    font.save(out)
    return out.getvalue()


def verify_subset(name: str, before: TTFont, after: TTFont, keep: set[int]) -> None:
    """The subset keeps exactly the wanted characters and loses nothing else that matters."""
    had, has = set(before.getBestCmap()), set(after.getBestCmap())
    lost = sorted((had & keep) - has)
    if lost:
        errors.append(f"{name}: subset lost {fmt(lost)}")
    foreign = foreign_letters(has, keep)
    if foreign:
        errors.append(f"{name}: subset kept {fmt(foreign)}")
    if names(before) != names(after):
        errors.append(f"{name}: subset changed the name table")
    missing = (features(before) & KEY_FEATURES) - features(after)
    if missing:
        errors.append(f"{name}: subset dropped layout features {sorted(missing)}")


def foreign_letters(cmap: set[int], keep: set[int]) -> list[int]:
    # A symbol outside the keep set may stay when a kept glyph needs it
    # (fontTools keeps what a ligature like "<=" produces); letters may not.
    return sorted(cp for cp in cmap - keep if FOREIGN_LETTERS[0] <= cp <= FOREIGN_LETTERS[1])


def fmt(cps) -> str:
    cps = list(cps)
    shown = " ".join(f"U+{cp:04X} {chr(cp)}" for cp in cps[:12])
    return shown + (f" (+{len(cps) - 12} more)" if len(cps) > 12 else "") if cps else "nothing"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--check", action="store_true", help="change nothing; report problems")
    parser.add_argument("--force", action="store_true", help="subset every font, even ones that look done")
    args = parser.parse_args()

    text = text_codepoints()
    keep = keep_set(text)
    required = {cp for cp in text if in_base(cp)}
    notices = read_notices()
    fonts = sorted(FONT_DIR.glob("*.ttf")) + sorted(FONT_DIR.glob("*.otf"))
    if not fonts:
        errors.append(f"no fonts in {FONT_DIR.relative_to(ROOT)}")
    covered: dict[int, int] = {}
    after_total = 0

    for path in fonts:
        data = path.read_bytes()
        font = TTFont(io.BytesIO(data))
        family = family_of(path, notices)
        if family is None:
            errors.append(f"{path.name}: no licence notice for its family in {NOTICES.relative_to(ROOT)}")
            continue
        reserved = "Reserved Font Name" in notices[family] or "Reserved Font Name" in copyright_of(font)
        cmap = set(font.getBestCmap())
        status = "kept as published (Reserved Font Name)" if reserved else "subset"

        foreign = foreign_letters(cmap, keep)
        if not reserved and not args.check and (foreign or (args.force and not cmap <= keep)):
            new = make_subset(data, keep)
            subset_font = TTFont(io.BytesIO(new))
            verify_subset(path.name, font, subset_font, keep)
            path.write_bytes(new)
            font, cmap = subset_font, set(subset_font.getBestCmap())
            status = f"subset now ({len(data) / 1000:.0f} kB before)"
            data = new
        elif not reserved:
            if foreign:
                errors.append(f"{path.name}: not subset ({fmt(foreign)}); run python3 tool/subset_fonts.py")
                status = "NOT subset"

        missing = sorted(required - cmap)
        if missing:
            errors.append(f"{path.name}: lacks {fmt(missing)}, used by the hymns or UI strings")
        for cp in text - required:
            covered[cp] = covered.get(cp, 0) + (cp in cmap)
        after_total += len(data)
        print(f"  {path.name:34s} {len(data) / 1000:6.0f} kB  {status}")

    print(f"{len(fonts)} fonts, {after_total / 1e6:.2f} MB")
    print(f"{len(required)} characters from the hymns and UI strings checked in every font")
    for cp in sorted(covered):
        print(f"  also used: U+{cp:04X} {chr(cp)} {unicodedata.name(chr(cp), '?').lower()} — "
              f"in {covered[cp]} of {len(fonts)} fonts, the system font draws it elsewhere")
    for message in errors:
        print(f"ERROR {message}", file=sys.stderr)
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
