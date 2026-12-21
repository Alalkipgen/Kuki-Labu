<p align="center">
  <img src="docs/brand/kuki-labu-lyre.svg" width="112" height="112" alt="Kuki Labu logo: a lyre over an open book">
</p>

<h1 align="center">Kuki Labu</h1>

<p align="center">
  A free Kuki hymn book for Android — every hymn by number or by a line you remember, offline.
</p>

<p align="center">
  <a href="https://github.com/Alalkipgen/Kuki-Labu/releases/latest"><img src="https://img.shields.io/github/v/release/Alalkipgen/Kuki-Labu?label=release" alt="Latest release"></a>
  <a href="https://github.com/Alalkipgen/Kuki-Labu/releases"><img src="https://img.shields.io/github/release-date/Alalkipgen/Kuki-Labu?label=released" alt="Release date"></a>
  <img src="https://img.shields.io/badge/Android-7.0%2B-3ddc84" alt="Android 7.0 or newer">
  <a href="https://github.com/Alalkipgen/Kuki-Labu/actions/workflows/ci.yml"><img src="https://github.com/Alalkipgen/Kuki-Labu/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/code-Apache--2.0-blue" alt="Code licence: Apache-2.0"></a>
</p>

<p align="center">
  <a href="https://alalkipgen.github.io/Kuki-Labu/"><img src="https://img.shields.io/badge/Download-Kuki_Labu-7c3aed?style=for-the-badge" alt="Download Kuki Labu"></a><br>
  <sub>Signed APK · Android 7.0 or newer · no ads, no account, no tracking</sub>
</p>

<p align="center">
  <img src="docs/readme/hero.webp" width="900" alt="Three phones: the Library with the hymn list of Houbungla, a hymn's lyrics with its chorus, and Search results for “pathen”">
</p>

## What it does

| | |
|---|---|
| **Library** | Three books (Houbungla, Ladeilhen, Lachom), 755 hymns. Tap a number on the keypad and the hymn opens; Continue picks up where you left off. |
| **Lyrics** | Large, clear text with the chorus marked. Swipe to the next hymn, focus mode, keep-awake, auto-scroll timed per hymn. |
| **Search** | Any title, first line, lyric line or writer, ranked — spelling variants included. |
| **Saved** | Favourites in your own collections, the last 100 hymns, and setlists. |
| **Setlists** | Plan a service, then run it: the next hymn is one tap (or a countdown) away. |
| **Make it yours** | 20 styles with light, dark and AMOLED themes, 20 fonts, text size and spacing, sol-fa, your own chords. |
| **Share** | Verses as a picture card or as text. |
| **Sync and backup** | Optional Sync with Google keeps favourites and setlists on your phones; or save a backup file. |
| **Updates** | New app versions and new hymn texts from Settings, checked and signed. |

<p align="center">
  <img src="docs/readme/features.webp" width="900" alt="Four phones: a setlist run, Saved favourites in collections, a hymn in AMOLED dark, and the Reading sheet with text size, sol-fa and chords">
</p>

## Install

Get the APK from the **[download page](https://alalkipgen.github.io/Kuki-Labu/)** — its button always
gives the newest release — or from [GitHub Releases](https://github.com/Alalkipgen/Kuki-Labu/releases/latest).

1. Download `app-release.apk`.
2. Open it. If Android asks, allow installs from your browser or files app.
3. Later versions: **Settings › App › Check for updates**. An update installs over the old version and
   keeps your favourites, setlists and settings.

Each release has a `SHA256SUMS.txt`. The release signing certificate's SHA-256 is
`1944285717cbcc51e382bc0e626dfec1a010fd252cda6d24260346b32e2a1cd2`. What changed: [CHANGELOG.md](CHANGELOG.md).

## Privacy

Hymns, search and setlists never need the internet. There is no Kuki Labu account, server, advertising
or analytics. The app goes online only when you ask it to:

- **Check for updates** — a newer signed APK from this repository's releases;
- **Hymn updates** — a newer hymn pack from [Kuki-Labu-hymns](https://github.com/Alalkipgen/Kuki-Labu-hymns),
  checked against a signed manifest;
- **Sync with Google** (off until you sign in) — favourites, collections, setlists, your chords and
  auto-scroll times, in a hidden folder of your own Google Drive that only Kuki Labu can see.

Full policy: [alalkipgen.github.io/Kuki-Labu/privacy.html](https://alalkipgen.github.io/Kuki-Labu/privacy.html).

## Hymn texts

The texts live in the private Kuki-Labu-Data repository, one JSON file per hymn
([docs/DATA.md](docs/DATA.md)). They come only from the owner's own transcription of books he owns,
contributions with a rights grant, or public-domain sources — never from another app. A book ships in a
release only when its rights are settled. Found a mistake? [Open an issue](https://github.com/Alalkipgen/Kuki-Labu/issues).

## Build from source

JDK 17 and the Android SDK with NDK 28.2 and CMake 3.22.1 (the pack key's native library, D-196); the
Gradle wrapper does the rest.

```sh
./gradlew lint test assembleDebug        # what CI runs first
python3 tool/validate_data.py            # hymn data checks
```

Without the private data, everything builds and tests against `fixtures/` — a synthetic corpus with the
real books' shape. With access, clone it once into `private-data/` (gitignored):
`git clone https://github.com/Alalkipgen/Kuki-Labu-Data.git private-data`.

Test APKs (every real book, drafts included, separate test key) are built on each push to `main` into
the private Kuki-Labu-Test-Builds repository. A test install and a release install cannot update each
other — uninstall first when switching.

## Documents

| Read | For |
|---|---|
| [AGENTS.md](AGENTS.md) | rules for anyone (or any agent) changing the code |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | how the app fits together; tests and CI |
| [docs/DESIGN.md](docs/DESIGN.md) | design system, tokens, contrast, feature names |
| [docs/DATA.md](docs/DATA.md) | hymn data format, hymn updates, contributing |
| [docs/DECISIONS.md](docs/DECISIONS.md) | every decision, numbered and dated |
| [docs/RELEASE.md](docs/RELEASE.md) | shipping a version, the signing key, Google setup |
| [CHANGELOG.md](CHANGELOG.md) | what changed in each version |

## Licence

The **code** is Apache-2.0 ([LICENSE](LICENSE)). The 20 bundled font families are SIL OFL 1.1; their
copyright lines and the licence text are in
[app/src/main/res/raw/ofl_1_1.txt](app/src/main/res/raw/ofl_1_1.txt), also shown in the app under
Settings › About › Licences. The **hymn texts** are not covered by the code licence: each book carries its
own rights status, and books are bundled in releases only when their rights are settled.
