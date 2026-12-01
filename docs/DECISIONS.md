# Decisions

Numbered, dated, append-only. A decision is superseded by a newer entry
that names it — never edited away. Mirrors the decision table in
docs/PLAN.md §2.

- **D-1 (2026-12-01)** Framework: Kotlin + Jetpack Compose, native Android.
  Flutter was considered and dropped once iOS became browser-only: its
  cross-platform advantage no longer applies, and native gives the
  smallest APK and best performance on the target devices.
- **D-2 (2026-12-01)** Platforms: Android app now; a plain-web PWA later
  sharing the same hymn data. No App Store (publishing unavailable to the
  owner); no Flutter Web.
- **D-3 (2026-12-01)** Distribution is GitHub-first: signed APK on GitHub
  Releases, PWA on GitHub Pages. Play Store is optional and undecided.
- **D-4 (2026-12-01)** minSdk 24 (reach old phones), targetSdk 36,
  compileSdk 37.1 (keeps a future Play submission possible).
- **D-5 (2026-12-01, amended same day)** Versions pinned in
  gradle/libs.versions.toml: Compose BOM 2026.11.01, AGP 9.5.3,
  Room 2.8.5, sqlite-bundled 2.7.1 (last stable), DataStore 1.3.0,
  Navigation Compose 2.10.2, kotlinx-serialization 1.10.0.
  Kotlin is **2.3.21 with KSP 2.3.14**, not 2.4.21: KSP's current release
  line is 2.3.x, and Kotlin/KSP must move together. Revisit when a KSP
  release pairs with Kotlin 2.4.
- **D-6 (2026-12-01)** Storage: Room + FTS5 with BundledSQLiteDriver
  (guarantees FTS5 on old devices) and the trigram tokenizer (true
  substring search over lyric lines).
- **D-7 (2026-12-01)** Fonts: one bundled open-license Latin font.
  Thadou-Kuki orthography is basic Latin only (doubled vowels, digraphs),
  so no Latin Extended and no runtime font download.
- **D-8 (2026-12-01)** Architecture: single Gradle module, layered
  packages (ui / domain / data), MVVM + StateFlow, manual DI. Multi-module
  would be over-engineering at this size; layer purity rules still apply.
- **D-9 (2026-12-01)** Data layout: one JSON file per hymn text +
  manifest.json + per-book book.json; simplified Work/Text/Entry model
  (after Zaideih). A Gradle task packs data/ into one asset at build time.
- **D-10 (2026-12-01)** Licenses: code Apache-2.0 (LICENSE at repo root).
  Lyrics are NOT covered by the code license; every book carries a
  rightsStatus and only settled books (permission / public-domain) are
  bundled in release builds.
- **D-11 (2026-12-01)** Signing: one release keystore, kept offline with
  two backups. GitHub distribution has no Play App Signing safety net —
  losing the key means installed users can never update.
- **D-12 (2026-12-01)** Hymn content and user data live in two separate
  Room databases (hymns.db replaced transactionally on data updates;
  user.db never touched by content updates). A staging-file swap remains
  a Phase 0 spike hardening task (import-spike).
- **D-13 (2026-12-01)** UI language: English UI, Thadou content; all UI
  strings in resources so a Thadou UI can be added without code changes.
- **D-14 (2026-12-01)** Package name: com.kukilabu.app (owner can rename
  before the first release; after v1.0 it is permanent).
- **D-15 (2026-12-01)** Release builds ship with R8 minification disabled
  until the Phase 2 reader passes the manual device pass; enabling R8 is
  a named pre-v1.0 task, not a default. (Keeps the first CI green while
  the app is a skeleton; recorded here so it is not forgotten.)
- **D-16 (2026-12-01)** The FTS5 table is created by raw DDL
  (HymnFtsSchema callback + triggers, DAO access via @RawQuery), not by
  a Room entity. Room 2.x has no @Fts5 annotation — FTS5 support via
  @Fts5 only arrives in Room 3.0 (verified against the Room 2.8.5
  artifact and the Room 3.0 release notes after CI runs #2 and #3 failed
  at kspDebugKotlin with a MissingType on the FTS entity). D-6's intent
  is unchanged: FTS5, trigram tokenizer, BundledSQLiteDriver. Migrating
  to Room 3.0 for the annotation is a separate, later decision.
