# Kuki-Labu

A free, offline-first Kuki (Thadou) hymn book for Android.

- Browse by book and number, jump straight to a hymn by its number,
  search any lyric line — all fully offline, made for old phones.
- Big, readable text; Light, Dark and Sepia themes; favourites and
  history. No ads, no accounts, no tracking.

**Status:** in development (Phase 0–2). See [docs/PLAN.md](docs/PLAN.md).

## Download
Releases will be published on this repo's
[Releases](https://github.com/Alalkipgen/Kuki-Labu/releases) page as a
signed APK. Install: download the APK, allow installs for your browser
or files app when Android asks, then open the file.

## Hymn data
Hymn texts live in [`data/`](data/) as one JSON file per hymn, so anyone
can fix a typo with a pull request — see
[docs/DATA.md](docs/DATA.md). Data enters only from the owner's own
transcription, project contributions, or public-domain sources.

## License
The **code** is Apache-2.0 (see [LICENSE](LICENSE)). The **hymn texts**
are not covered by the code license: each book in `data/manifest.json`
carries its own rights status, and books are bundled in releases only
when their rights are settled.
