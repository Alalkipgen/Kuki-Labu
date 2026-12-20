# Architecture

How Kuki Labu is built, and how it is tested (§8). Why each choice
was made: docs/DECISIONS.md.

## 1. Shape

One Gradle module (`app`), one activity, layered packages. The app is
small; Auto-Flow's multi-module split would be over-engineering
(D-8). Layering is enforced by convention plus two mechanical checks:
`domain/` contains no `import android.*` (grep-verifiable), and no
file under `ui/` references a Room database or DAO (grep-verifiable)
— `HymnRepository` is the only door to storage. CI runs both checks
(`ci.yml`, step "Layer rules").

```
app/src/main/java/com/kukilabu/     source root (applicationId:
  MainActivity.kt                    com.kukilabu.app — D-17)
  KukiLabuApp.kt                     Application; owns the AppContainer
  ui/                                Compose screens + ViewModels
    theme/        library/  reader/  search/  favourites/  settings/
  domain/                            PURE Kotlin — no Android, no I/O
    model/        Normalize.kt  SearchRank.kt  NumberJump.kt
  data/
    HymnRepository.kt                the only door (see §3)
    db/           HymnDb, UserDb, HymnFtsSchema
    pack/         HymnPack models, PackImporter
    prefs/        SettingsStore (DataStore)
  di/AppContainer.kt                 manual DI, constructor injection
```

`AppContainer` constructs the databases, the importer and the
repository. The databases are exposed for construction only; screens
receive the container but call the repository and the settings store —
the rule is one import away from being broken, so it is stated here
and in AGENTS.md, and CI's "Layer rules" step fails a PR that breaks it.

## 2. Data model: Work / Text / Entry

- A **Work** is the hymn as a composition (canonical title, tune,
  meter, scripture, topics, writer/composer as `{name, alsoKnownAs}`
  person objects — D-20).
- A **Text** is one singable version of a work in one language: the
  lyrics as printed, with a stable, never-reused ID. One JSON file per
  text in `data/books/<book>/songs/`.
- An **Entry** places a text in a book at a printed number
  (`book.json` entries). One text can have entries in several books.
- An **EntryKey** — (bookId, number) — is the identity used by
  navigation, favourites, history and (from v1.1) setlists (D-19).
  The bare text ID names the words, not the place a user opened;
  keying user data on it opened the wrong book when a text appeared
  twice.

Source of truth: the per-song JSON files. `tool/pack_data.py` merges
them into one `hymns-pack.json` (books + entries + deduplicated
texts + the normalization map) — a build artifact, generated per
variant by the Gradle `pack<Variant>Hymns` tasks into
`app/build/generated/hymnpack-plain/<variant>/` and never committed (D-27).
`tool/PackSeal.java` then seals it into `hymns-pack.klp` in
`app/build/generated/hymnpack/<variant>/`, the asset the APK carries
(docs/DATA.md, "Sealed packs").
Release variants always pack settled books only; debug (`.dev`) packs
everything. The Android app is the only front end: the companion PWA
was discontinued (D-37).

## 3. Runtime data flow

```
assets/hymns-pack.klp
  → MainActivity: loadBundledPack() (BundledPack → PackCipher: decrypt,
    check the header, parse; failure → container.importError,
    app opens on existing data, About screen shows the failure)
  → AppContainer.importBundledPackIfChanged()
  → HymnRepository.importIfChanged(pack, storedImportKey)
    (key = contentHash + INDEX_FORMAT, D-28; skipped when unchanged)
  → PackImporter.import(): one Room transaction —
      clear hymns+books, insert books, insert hymns
      (normalizedBody computed here: title + first line + all lines +
       writer/composer names and aliases, normalized)
  → hymns.db (content)          user.db (favourites + collections, history, setlists, own chords)
  → HymnRepository flows/queries → ViewModels (StateFlow) → screens
    (collected with lifecycle-aware Compose adapters)
```

Settings (theme, text step, keep-screen-on, imported data version)
live in DataStore via `SettingsStore`, not in either database.

The content database is a **cache of the pack**: it can be dropped
and rebuilt at any time without losing anything the user made. The
user database is the opposite: content updates never touch it (D-12).

## 4. Databases

**hymns.db** (Room, version 1, BundledSQLiteDriver):
- `books(id PK, title, edition, rightsStatus, hymnCount)`
- `hymns(rowid PK autoincrement, id, bookId, number, title, firstLine,
  writer, normalizedBody, bodyJson)` — one row **per entry**; the text
  `id` is intentionally non-unique (§2). `bodyJson` is the full pack
  song, decoded by the repository when an entry is opened.
- `hymns_fts` — FTS5 **external-content** virtual table over
  `normalizedBody`, `tokenize='trigram'`, created by raw DDL from a
  Room callback (`HymnFtsSchema`, idempotent on every open) with
  insert/update/delete triggers keeping it in sync. Raw DDL because
  Room 2.x has no `@Fts5` (D-16); a Room 3.0 migration
  would revisit this (D-22). Search queries it via `@RawQuery` — Room
  cannot validate a query against a table outside its schema.

**user.db** (Room, version 6, BundledSQLiteDriver):
- `favourites(bookId, number, addedAt)` PK (bookId, number) —
  read in book + number order (the acceptance rule, D-19)
- `history(bookId, number, viewedAt)` PK (bookId, number) —
  read most-recent-first, pruned to 100
- `setlists(id, name, createdAt)` + `setlist_entries(setlistId,
  bookId, number, position)` PK (setlistId, bookId, number) — play
  order is position order; ordering rules live in
  `domain/SetlistOrder`
- `collections(id, name, createdAt, syncId)` + `collection_entries(
  collectionId, bookId, number)` PK (collectionId, bookId, number) —
  groups inside Favourites, without an order of their own. Every hymn
  in a collection is a favourite: `HymnRepository` favourites a hymn
  added to one, un-favouriting takes it out of all of them, and a sync
  or restore favourites any it left without
- `user_chords(bookId, number, chordPro, updatedAt)` PK (bookId,
  number) — the reader's own chords for an entry as one ChordPro
  document (`domain/ChordSheet`: key, then each verse and the chorus
  between start/end markers). Read back only when every line strips
  to the hymn's words, so chords never sit over the wrong syllables
- Migration 1→2 drops and recreates both tables: v1 keyed rows by
  text ID, and the app had never been released, so no user data
  existed to preserve. That excuse expires at v1.0 — from then on,
  migrations preserve data and are tested (§8).
  Migration 2→3 only adds the setlist tables, 3→4 only
  `user_chords`, 4→5 only `setlists.syncId`, the ID a setlist
  shares across the reader's phones (Drive sync), and 5→6 only the
  collection tables.

Both databases set `exportSchema = true`; CI uploads the generated
schemas as an artifact (committing them is a standing task).

**Backup file** (`domain/Backup`, `data/UserBackup`): everything the
reader made, as one versioned JSON text (`app: "kuki-labu"`,
`format: 1`, or 2 when it holds collections) — favourites, their
collections, history, setlists with their entries,
`user_chords` and the backed-up settings (`SettingsStore.Keys.backedUp`;
never import state). `HymnRepository.backupRows` / `restoreRows` read
and add the rows in one user-db transaction; `SettingsStore`
`backupValues` / `restoreBackupValues` do the settings. Parsing is
pure and bounded (8 M characters, 20 000 rows, 64 KB per chord sheet)
and drops unusable rows; a file from a newer format is refused, not
half-read. A restore only adds: favourites and history the phone
lacks, setlists it does not already have (same name and hymns), chord
sheets newer than the phone's, and per-hymn auto-scroll times, saved
themes and recent searches the phone has none of. Only the looks and
reading settings, one value each, follow the backup — and only when it
holds settings at all. No account and no network; where the file goes
is the reader's choice.
Settings › Backup (`ui/settings/BackupFiles`) writes and reads the
file through the system's document picker (`CreateDocument` /
`OpenDocument`), so the app needs no storage permission; reading stops
past `Backup`'s size limit before parsing.

**Drive sync** (`domain/SyncFile`, `domain/SyncMerge`; D-141, D-142):
the reader's phones share one file, `kuki-labu-sync.json`, in their
Google Drive app folder (`format` 1, or 2 when it holds collections) —
favourites, their collections and setlists (each with an ID every
phone shares), `user_chords` and per-hymn auto-scroll times; never
history or the looks and reading settings. A sync merges three copies:
the phone's rows, the Drive file and the base, the copy this phone and
Drive last agreed on. Whatever differs from the base is a change, so
removals travel without deleted-row markers; `SyncMerge` returns the
file to write and only the rows that change on the phone. The file is
bounded and cleaned like a backup file, and the phone's rows go
through the same cleaning, so a row the file cannot carry is never
removed from the phone.
`data/SyncRows` is the phone's side: it reads the rows
(`HymnRepository.syncRows`, `SettingsStore.syncAutoScroll`) and writes
a merge's changes back in one user-db transaction and one settings
edit, each refusing when the rows changed since the read, so a change
the reader makes mid-sync is never overwritten.
`data/sync/DriveAppFolder` is the Drive side (D-144): Drive's REST API
over plain `HttpURLConnection`, app folder only — list, read, create,
overwrite and delete the sync file, and the account's name, email and
`permissionId`. It asks for a fresh access token on every call, reads
at most a sync file's size, maps Drive's refusals to typed failures
(sign in again, storage full, slow down, gone) and passes on the
server's clock from the `Date` header.
Signing in (D-145): `data/sync/GoogleDriveAccess` wraps Play services'
`AuthorizationClient` behind `DriveAccess` — the reader picks an
account and allows the app folder in one step, and later tokens come
silently for that account (`DriveToken`, which also drops a token
Drive refused). `SyncSignIn` asks Drive whose account it is and
records it in `SyncAccountStore`, a DataStore of its own that Android
backup leaves out, with how the next sync starts: usual (with the
agreed copy), merge, or replace — the last two after a switch of
account, when the phone still holds the other account's rows and the
reader is asked.
`data/sync/DriveSync` runs one sync (D-146): list the sync files
(Drive's clock from the reply stamps the changes), download unless the
file is the version the base came from, merge with the base kept per
account by `SyncBaseStore` (`files/sync/`, outside Android backup),
write the phone's changes, list again and upload only if Drive did not
change meanwhile, then save the base. A race or a mid-sync edit starts
it over; two files made at once are merged into the oldest. A deleted
cloud copy (a marker file) signs the other phones out, unless the
reader just signed in again; a newer app's file stops it untouched.
Syncs run in WorkManager (D-147): `SyncTriggers` asks
`WorkSyncScheduler` for one at sign-in and Sync now, when the reader
leaves the app with changes (`DriveSync.phoneChanged`), when the app
opens and the last sync is over 15 minutes old, and daily;
`DriveSyncWorker` runs `DriveSync` once there is internet and retries
with back-off. The sync status's "Syncing" / "Waiting" comes from
the work's state (`WorkSyncScheduler.activity`).
The UI is Settings' Sync with Google row and its sheet
(`ui/settings/AccountCard`: `SyncRow`, D-148, D-157), at the top of
Settings: `AccountStatus.of` turns the account state and the work's
state into the row's badge and what the sheet shows; `SyncRow` runs
`SyncSignIn` (Google's screen through an activity-result launcher), the
Merge or Replace question, Sync now, Sign out and Delete cloud backup.

## 5. Search pipeline

1. **Number-jump first**: `domain/NumberJump` parses `[book-code]
   number` / bare numbers; a hit becomes tier 0.
2. **Normalize** (`domain/Normalize`): lowercase, punctuation
   stripped, variant map applied (data-driven, `data/normalization.json`).
3. **FTS candidates**: the normalized query as a quoted phrase against
   `hymns_fts` (trigram substring matching), `ORDER BY rank LIMIT 60`.
   Queries under 3 normalized characters return nothing (trigram
   floor) — number-jump covers that case.
4. **Rank** (`domain/SearchRank`, pure Kotlin): tiers — number,
   title, first line, lyric line, writer/composer metadata — stable within a tier.
   Known debt: no BM25 hand-off
   (`ftsScore` is a placeholder 0.0), no line-start-distance
   tiebreak, phrase matching is strict about word order.
5. **Snippet** (`domain/Snippet`): the first original line with the
   whole query (else with any query word of 3+ letters), and the
   ranges to highlight in it (D-42).

Everything except step 3's SQL is pure Kotlin and unit-tested on the
JVM; the golden-search gate (§8) holds the whole pipeline to ≥ 90% top-3.

## 6. Startup and failure behaviour

The startup import runs once per process in the application scope
(`AppContainer.startStartupImport`) while the activity shows a loading screen
(`StartupState.Importing`). It imports the hymn data when its content
key (contentHash + INDEX_FORMAT, D-28) differs from the stored one; when
the sidecar says nothing changed, the full pack is not even parsed. The
hymn data is the downloaded hymn update (Settings › Hymn updates,
docs/DATA.md) when its dataVersion is greater than the bundled pack's,
else the bundled pack. The import is one transaction; its budget
is < 3 s on an old phone. Failures never crash or brick the app:
a downloaded update that does not open or import is deleted and the
bundled pack imported instead, and a bundled-pack failure is surfaced
on the About screen.

## 7. What is deliberately not here

- No background network except the opt-in Drive sync
  (`data/sync/DriveAppFolder`; D-141, D-144 — the reader's Drive app
  folder on googleapis.com only, and only after the reader signs in).
  Apart from Drive sync, `INTERNET` serves two user-started GitHub
  Releases checks in Settings, both through one HTTPS host allowlist
  (`data/update/GitHubHttps`):
  - the app update (`data/update/AppUpdater`; D-29, D-34 — strict
    asset URLs, SHA-256 from `SHA256SUMS.txt`, package / versionCode /
    signer check, then the system installer; never a silent install),
    the only user of `REQUEST_INSTALL_PACKAGES`;
  - hymn updates (`data/update/HymnDataUpdater`; D-172 — a manifest
    signed with ECDSA P-256 from the public Kuki-Labu-hymns releases,
    and a sealed pack checked for size, SHA-256 and header before it
    is imported; never checked or downloaded on its own).
  A Google Play build would need a flavor without the app updater and
  without the install permission.
- No DI framework, no image loader, no analytics: the dependencies
  are in `gradle/libs.versions.toml`, and additions need a DECISIONS entry.
- No multi-module split. (The discontinued PWA was plain JS over the
  same pack JSON, so there was never a shared KMP module; D-37.)

## 8. Tests and CI

A gate is listed here only if tests back it; a green run never counts
for a layer with no tests in it.

| Gate | What it proves | Where |
|---|---|---|
| Unit (JVM) | Pure rules: normalization, number-jump, ranking, snippets, setlists, sync merge, update parsing, contrast of every theme, layout arithmetic | `app/src/test` |
| Instrumented | The real UI and on-device data on API 24 and 36: Library → Reader → Saved, keypad, swipes, sheets and dialogs in all 20 styles at 2× font size, pack import safety, setlist transactions under injected faults, Room migrations | `app/src/androidTest` (CI `ui-tests`) |
| Golden search | Fixed queries → expected top 3, ≥ 90 % to pass | `GoldenSearchTest` (JVM) + `FtsSearchInstrumentedTest` (device) |
| Data validation | Corpus schema and integrity | `tool/validate_data.py` |
| Release rule | Release packs keep settled books only; the pack in a built APK is checked | `tool/test_release_rule.py`, `tool/check_release_pack.py` |
| Pack sealing, hymn updates | Sealed packs refuse any changed byte or wrong key; a published update is only what an app accepts | `tool/test_pack_seal.py`, `tool/test_publish_pack.py`, `tool/verify_published.py`, `HymnDataUpdaterTest` |
| Chord rule | Chords strip back to the exact lyrics | `tool/test_chord_rule.py`, `ChordProTest`, `ReaderChordsTest` |
| Fonts | Every bundled font is subset to Latin and has every character the hymns and UI use | `tool/subset_fonts.py --check` |
| Website | `site/` loads nothing from elsewhere, names the app Kuki Labu, links and policy text intact | `tool/test_site.py` |
| Lint | Android lint errors fail the build | `./gradlew lint` |

**Golden search.** Each corpus has its own set: the real one beside the
private hymns (Kuki-Labu-Data), and `fixtures/test-data/golden-search.tsv`
from `tool/make_fixture.py` for pull requests. A row is a query and its
expected top-3 entry keys. The JVM test builds the corpus as
`PackImporter` does and runs the app's Normalize + SearchRank path;
SQLite's trigram MATCH is emulated as substring containment, so rows
rely on tier order only. The device test runs every query through the
real FTS5 index. Below 90 % the release does not ship: fix ranking or
normalization data, never the expected results.

**Data validation.** `validate_data.py` runs on every pull request
(on `fixtures/`, which must equal what `make_fixture.py` writes) and in
Kuki-Labu-Data's own workflow: manifest shape, duplicate numbers,
entries ↔ files, orphan songs, required fields, person objects,
`proofread`. With `--release`, unsettled books are left out, not
errors, and settled books need proofread ≥ 1. `pack_data.py` validates
before it packs.

**Workflows** (each file's comments hold the details):

| Workflow | When | What |
|---|---|---|
| `ci.yml` | pull requests, push to main | the tool rules above, fonts, `./gradlew lint test assembleDebug`, then `ui-tests` on API 24 and 36 via `tool/connected_tests.sh` (a hung run is named and retried once; a failing test never is) |
| `release.yml` | tag `vX.Y.Z`, owner approval | signed release APK, draft release (docs/RELEASE.md) |
| `test-apk.yml` | push to main, manual | test-signed APK with every real book, pushed to the private Kuki-Labu-Test-Builds repository |
| `screenshot-tour.yml` | manual | `ScreenshotTour` on one emulator at several font scales: every screen, sheet and dialog as PNGs (artifact kept one day — the pictures show hymn texts) |
| `pages.yml` | push to main touching `site/` | `test_site.py`, then GitHub Pages publishes the website |

Locally: `./gradlew lint test assembleDebug`; one emulator:
`./gradlew connectedDebugAndroidTest`, or
`FONT_SCALES="1.0 2.0" bash tool/screenshot_tour.sh`. Commit the Room
schemas under `app/schemas/` whenever a schema version changes.
