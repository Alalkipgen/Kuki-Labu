<p align="center"><img src="docs/brand/kuki-labu-lyre-512.png" alt="Kuki-Labu logo: a lyre over an open book" width="160"></p>

# Kuki-Labu

A free, offline-first Kuki hymn book for Android.

- Browse by book and number, jump straight to a hymn by its number,
  search any lyric line — all fully offline, made for old phones.
- Big, readable text; Default elder-friendly themes (Light, AMOLED Dark, Sepia)
  with planned opt-in Youth Theme Studio and Custom-Time Auto-Scroll;
  favourites, history, and setlists with run mode. No ads, no accounts,
  no tracking. The only network use is the optional **Check for updates**
  in Settings (GitHub Releases, started by you); hymns, search and
  setlists never need a connection.

**Status:** active development. The Android app (library, reader, search,
favourites, history, setlists + run mode, settings) is built and
CI-verified. The companion web version (PWA) was discontinued on
2026-12-12 (docs/DECISIONS.md, D-37). The repository currently includes **755 hymns**
across three books (`Houbungla` 517, `Ladeilhen` 219, `Lachom` 19) while
rights clearance and Dual-Audience Youth/Worship upgrades progress — see
[docs/PLAN.md](docs/PLAN.md).

## Download
Releases are published on this repo's
[Releases](https://github.com/Alalkipgen/Kuki-Labu/releases) page as
a signed APK. Install: download the APK, allow installs for your
browser or files app when Android asks, then open the file.

Download page and [privacy policy](https://alalkipgen.github.io/Kuki-Labu/privacy.html):
<https://alalkipgen.github.io/Kuki-Labu/> — its button always gives the
newest release (from `site/`, published by the *Website* workflow).

**Test APKs** (for checking changes on a phone): each push to `main`
builds one (Actions → *Test APK* → *Run workflow* builds any branch) and
pushes it to the private
[Kuki-Labu-Test-Builds](https://github.com/Alalkipgen/Kuki-Labu-Test-Builds)
repository, branch `latest`. They are signed with a separate test key
and carry every book of the real hymn data, drafts included (for
checking only, not for sharing). A test install and a release install
cannot update each other — uninstall first when switching (see
[docs/DECISIONS.md](docs/DECISIONS.md) D-50, D-51).

## Build
JDK 17 and the Android SDK; the Gradle wrapper does the rest.

```
./gradlew lint test assembleDebug
```

Without the private hymn data, everything builds and tests against
`fixtures/` — a synthetic corpus with the real books' shape. With access
to the data, clone it once into `private-data/` (gitignored):

```
git clone https://github.com/Alalkipgen/Kuki-Labu-Data.git private-data
```

Data tools are Python 3 with no dependencies:

```
python3 tool/validate_data.py           # corpus checks (CI gate)
python3 tool/pack_data.py               # corpus → build/hymns-pack.json (dev pack)
python3 tool/test_release_rule.py       # release rule on a mixed fixture
python3 tool/test_pack_seal.py          # sealed pack format + signatures (needs a JDK)
python3 tool/make_fixture.py            # rewrite the synthetic fixtures/
python3 tool/ocr_import.py --book <id>  # OCR text → draft songs
```

## Hymn data
Hymn texts live in the private Kuki-Labu-Data repository as one JSON
file per hymn — see [docs/DATA.md](docs/DATA.md) for the format, where
the data lives and the contribution rules. Data enters only from the owner's own transcription, project
contributions with a rights grant, or verified public-domain
sources — never extracted from another app.

## Docs
- [docs/PLAN.md](docs/PLAN.md) — final dual-audience architecture, design & phased roadmap
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — how the app fits together
- [docs/DESIGN.md](docs/DESIGN.md) — design system, tokens, measured contrast
- [docs/HARNESS.md](docs/HARNESS.md) — tests, CI, gates and their status
- [docs/DECISIONS.md](docs/DECISIONS.md) — every decision, numbered and dated
- [docs/DATA.md](docs/DATA.md) — hymn data format and contributing
- [docs/GLOSSARY.md](docs/GLOSSARY.md) — feature names used in code and docs
- [docs/REPO-QUALITY-REPORT.md](docs/REPO-QUALITY-REPORT.md) — v1.0 audit: quality grades, findings and the plan
- [CHANGELOG.md](CHANGELOG.md) — release notes

## License
The **code** is Apache-2.0 (see [LICENSE](LICENSE)). The 20 bundled
font families are SIL OFL 1.1; their copyright lines and the licence
text are in
[app/src/main/res/raw/ofl_1_1.txt](app/src/main/res/raw/ofl_1_1.txt),
also shown in the app under Settings › About › Licences. The **hymn texts** are not
covered by the code license: each book carries its own rights
status in its `book.json`, and books are bundled in releases only
when their rights are settled.
