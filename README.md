# Kuki-Labu

A free, offline-first Kuki (Thadou) hymn book for Android.

- Browse by book and number, jump straight to a hymn by its number,
  search any lyric line — all fully offline, made for old phones.
- Big, readable text; Light, Dark and Sepia themes; favourites and
  history. No ads, no accounts, no tracking, no network permission.

**Status:** in development. The app skeleton (library, reader,
search, favourites, settings) is built and CI-verified; the hymn
corpus is the long pole — see Phase 1B in
[docs/PLAN.md](docs/PLAN.md). The app currently ships with 3 demo
hymns only.

## Download
Releases are published on this repo's
[Releases](https://github.com/Alalkipgen/Kuki-Labu/releases) page as
a signed APK. Install: download the APK, allow installs for your
browser or files app when Android asks, then open the file.

## Build
JDK 17 and the Android SDK; the Gradle wrapper does the rest.

```
./gradlew lint test assembleDebug
```

Data tools are Python 3 with no dependencies:

```
python3 tool/validate_data.py           # corpus checks (CI gate)
python3 tool/pack_data.py               # data/ → hymns-pack.json
python3 tool/ocr_import.py --book <id>  # OCR text → draft songs
```

## Hymn data
Hymn texts live in [`data/`](data/) as one JSON file per hymn, so
anyone can fix a typo with a pull request — see
[docs/DATA.md](docs/DATA.md) for the format and the contribution
rules. Data enters only from the owner's own transcription, project
contributions with a rights grant, or verified public-domain
sources — never extracted from another app.

## Docs
- [docs/PLAN.md](docs/PLAN.md) — the plan (v3), phases, gates
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — how the app fits together
- [docs/DESIGN.md](docs/DESIGN.md) — design system, tokens, measured contrast
- [docs/HARNESS.md](docs/HARNESS.md) — tests, CI, gates and their status
- [docs/DECISIONS.md](docs/DECISIONS.md) — every decision, numbered and dated
- [docs/DATA.md](docs/DATA.md) — hymn data format and contributing
- [docs/GLOSSARY.md](docs/GLOSSARY.md) — feature names used in code and docs
- [CHANGELOG.md](CHANGELOG.md) — release notes

## License
The **code** is Apache-2.0 (see [LICENSE](LICENSE)). The bundled
font (Noto Sans) is SIL OFL 1.1 (see
[docs/licenses/](docs/licenses/)). The **hymn texts** are not
covered by the code license: each book carries its own rights
status in its `book.json`, and books are bundled in releases only
when their rights are settled.
