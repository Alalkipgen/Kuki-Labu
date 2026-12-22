# AGENTS.md — hard rules for work in this repo

Read docs/ARCHITECTURE.md for how the app fits together and how it
is tested, docs/DESIGN.md for the design system and feature names,
docs/DATA.md for the hymn data, docs/DECISIONS.md for why.

## Data rules (never break)
1. Lyrics enter the repo only from: (a) the owner's own transcription
   from printed books he owns, (b) contributions submitted for this
   project, (c) public-domain sources. Never extracted or copied from
   another app, in any form, under any filename.
2. A book whose rightsStatus is not "permission", "public-domain" or
   "owner-decision" (tool/release_rule.py) is never bundled in a
   release build. The release rule is exclusion:
   unsettled books may live in the repo; every release variant packs
   with `--release` automatically and leaves them out (see docs/DECISIONS.md).
   Do not bypass it, and do not make unsettled books a
   build error either. The pack is generated per variant under
   `app/build/`; never commit a pack that contains unsettled books, and
   never upload an APK built from one to this repository's CI artifacts
   or releases (test APKs go to the private Kuki-Labu-Test-Builds
   repository).
3. Hymn IDs are stable forever: never reused, never renumbered. Since
   data schema 2 (D-198, the one rename) a song's ID is
   `<book>-<number>` ("houbungla-001"), which OCR drafts carry from
   the start. A withdrawn hymn keeps its ID with "status": "withdrawn".
4. The hymn texts are private: they live as plain JSON (no binary
   blobs) in the private Kuki-Labu-Data repository, never in this
   public one. Tools and Gradle read the data root of
   `tool/data_root.py` — `KUKI_DATA_ROOT`, else `private-data/` (a
   gitignored clone), else `fixtures/`, the synthetic public corpus
   written by `tool/make_fixture.py`. Pull requests and CI run on the
   fixture; never copy real hymn texts into this repository, its
   tests, logs or artifacts (short titles the device tests already
   name are the exception). See docs/DATA.md.
5. Apps carry the pack sealed (`hymns-pack.klp`, tool/PackSeal.java);
   never put a plain hymns-pack.json into an APK or a data update. The
   only pack key in this repository is the public dev key in
   `tool/keys/`; the test and production pack keys and the signing
   private keys live only in GitHub secrets — never in code, logs,
   artifacts or chat (docs/DATA.md, "Sealed packs").

## Workflow
- Feature work: one task = one branch (work/<feature-name>) = one PR,
  ~400 changed lines max. Restate the task and the files before
  coding.
- Exception (docs/DECISIONS.md): build fixes that unblock a red CI may
  land directly on main — a red main blocks everything. Check CI after
  every push; red is blocking, not background noise.
- Ambiguities go to the owner (open questions are GitHub issues).
  Never guess silently.
- Commit format: `<area>: <summary> (D-n)`.
- Definition of done: code and tests in the same change; CI green
  (`./gradlew lint test assembleDebug` locally when Gradle is
  available — otherwise CI is the check, and the commit message says
  so); the docs that describe the changed behaviour updated in the same
  change; a DECISIONS entry for a decision; a CHANGELOG line under
  `## [Unreleased]` for anything a reader notices; no TODO without an
  issue; data changes carry the validator output in the PR.

## Code rules
- domain/ is pure Kotlin: no Android imports, no I/O. All business
  rules (normalization, ranking, list logic) live there and are
  unit-tested.
- UI never touches Room directly; HymnRepository is the only door.
- Navigation and user data key on the entry (bookId + number), never
  the bare text ID — the same text can appear in several books.
- Collect StateFlows in composition with lifecycle awareness
  (collectAsStateWithLifecycle); never read
  `.value` during composition, and side effects belong in
  LaunchedEffect (CI run #8's lint error).
- All UI strings live in res/values/strings.xml — no hardcoded UI
  text in composables.
- No new third-party dependency without a DECISIONS.md entry.
- Network code lives only in the user-started GitHub Releases checks —
  the app update (`data/update/AppUpdater`) and hymn updates
  (`data/update/HymnDataUpdater`, signed manifest and sealed pack from
  Kuki-Labu-hymns; docs/DATA.md, "Hymn updates") — both through
  `data/update/GitHubHttps` (HTTPS to GitHub hosts only), and the
  opt-in Drive sync's app-folder client (`data/sync/DriveAppFolder`),
  which syncs in the background only for a reader who signed in. No
  other network code, nothing else in the background (hymn updates
  never check or download on their own), and no other content download
  without a DECISIONS.md entry.
- Shared test vectors: change a covered domain file and its vector in the same PR;
  the PR text says `iOS follow-up: <vector files>`.
- Feature names in code, comments and docs — no work-label IDs
  (docs/DESIGN.md §7). Cite a decision by its number (D-n), which
  never changes.

## CI lessons (each one cost a red run)
- AGP 9 has built-in Kotlin: never apply the
  `org.jetbrains.kotlin.android` plugin.
- Room 2.x has no `@Fts5` — the FTS5 table is raw DDL + triggers
  (docs/DECISIONS.md). Room 3.0 is a planned migration, not a bump.
- kotlinx-serialization's property is `ignoreUnknownKeys`.
- Compose text sizes use the `.sp` extension property, not a
  function call.
- Unit tests use JUnit 4 imports. The kotlin-test dependency is
  removed on purpose — do not re-add it.
- Emulator CI uses target `google_apis` + arch `x86_64` (there is no
  `default;x86_64` image for API 36).
- The ui-tests job runs `tool/connected_tests.sh`, not Gradle directly:
  it repeats the run once only when the emulator itself crashed or
  dropped off adb ("System has crashed", "adb: device offline"),
  booting the emulator again when it does not return within a minute.
  Each API level has its own renderer (`matrix.gpu` in ci.yml): API 36
  draws with `lavapipe` (on SwiftShader it kept segfaulting on blurred
  glass), API 24 with `swiftshader_indirect` (on lavapipe it hung until
  the job timed out). The repeat starts from a fresh install.
  Keep it that narrow — a failing test must stay red.
- Manifest class names are fully qualified because the namespace
  (com.kukilabu.app) differs from the source root (com.kukilabu).
  Same split, second consequence: the generated R class lives in the
  namespace package — import `com.kukilabu.app.R`, never
  `com.kukilabu.R`.
- Material 3's Typography has no defaultFontFamily parameter: build
  the app typography by copying the font family onto every style of
  the default Typography instance.
- Gradle Exec tasks use rootProject-absolute paths.
- `androidx.room.withTransaction` is the legacy Support path: it
  calls `beginTransaction()`, which throws when the database was
  built with a SQLiteDriver (BundledSQLiteDriver). Driver-era
  transactions are `db.useWriterConnection { it.immediateTransaction
  { … } }` — caught by the on-device FTS test before any device pass.
- Room 2.8.5 does not invoke the Support `RoomDatabase.Callback` on
  a driver-built database — the FTS schema it was supposed to create
  never existed (`no such table: hymns_fts`). Create driver-era
  schema with `useWriterConnection` + the `execSQL` extension on the
  `Transactor` (`HymnFtsSchema.ensure`), before the first write and
  before the first query that needs it. A `Transactor` is a
  `PooledConnection`: it has no `prepare` method.
