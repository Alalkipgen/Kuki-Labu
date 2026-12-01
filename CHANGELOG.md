# Changelog

All notable changes to Kuki-Labu. Format follows Keep a Changelog;
versions are the app's (semver). Data changes are noted per release —
the hymn corpus has its own `dataVersion` in `data/manifest.json`.
The release workflow takes its notes from the top section of this
file, so keep the newest release first.

## [0.1.0] - 2026-12-02

Development skeleton — not a public release. No hymn corpus yet:
the app ships with 3 original demo hymns so the whole pipeline
(data → pack → import → search → reader) is exercisable end to end.

### Added
- App skeleton: library, number-jump, reader (Light/Dark/Sepia,
  6 text sizes, keep-screen-on), search (FTS5 trigram, tiered
  ranking), favourites, history, settings with About.
- Data pipeline: one JSON per hymn, `validate_data.py`,
  `pack_data.py` (release mode excludes unsettled books),
  `ocr_import.py` (dry-run by default).
- CI: data validation, pack freshness, lint, unit tests,
  debug build, emulator jobs on API 24 + 36. Release workflow
  (signed APK draft + checksums + notes from this file).
- Docs: PLAN v3, ARCHITECTURE, DESIGN (with measured contrast
  table), HARNESS, DECISIONS D-1…D-24, DATA, GLOSSARY, AGENTS.

### Changed
- Navigation, favourites and history key on the entry
  (book + number) instead of the bare text ID (user.db v2).
- Writer/composer are `{name, alsoKnownAs}` objects end to end.
- All UI strings live in string resources; bundled Noto Sans
  (OFL 1.1) replaces the system font.
- Versions: Kotlin 2.4.21, KSP 2.3.14, kotlinx-serialization
  1.13.0, Gradle 9.9.3 (AGP 9.5.3, Compose BOM 2026.11.01).

### Data
- Sample book only: 3 original demo hymns, public-domain,
  proofread 2. Real corpus work is Phase 1B in docs/PLAN.md.
