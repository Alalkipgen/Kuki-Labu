# Kuki-Labu — Project Plan

**Version 2 — 2026-12-01.** v2 changes vs v1: framework settled (Kotlin
native), distribution settled (GitHub-first, Play optional), Design and
Harness sections added, data layout changed to one file per hymn with a
Work/Text/Entry model (from the Zaideih reference), OCR-assisted data entry
added, versions and platform facts verified by web research (sources in
§3 and §12).

A free, offline-first Kuki (Thadou) hymn book app. Working style follows the
owner's other projects (Auto-Flow, YFT): phased plan, one task = one PR,
feature names instead of work-label IDs in docs and comments, a
`docs/GLOSSARY.md` and `docs/DECISIONS.md` from day one, honest gates —
a feature whose gate fails stays off, and the failure is written down.

## 1. Vision and users

- Every Kuki hymn in your pocket, fully offline, on the cheap and old
  Android phones people in the congregation actually own.
- Reading experience first: big text, instant search, zero friction in
  church (dim light, one hand, gloves-age hands, no network).
- Free forever, no ads, no account, no tracking.

**Personas (design against these, in this order):**
1. *Elder singer* — low vision, big text, finds hymns by number called out
   by the leader; success = hymn open in under 5 seconds.
2. *Worship leader* — prepares setlists, jumps between hymns, projects
   lyrics; success = a whole service list ready before church.
3. *Young member* — searches by a remembered lyric line; shares hymns.

**Device profile:** Android 7–10 era phones, 1–3 GB RAM, small storage,
intermittent network. Everything in this plan is budgeted against that.

## 2. Decisions (locked unless a DECISIONS entry supersedes)

| # | Decision | Choice | Why |
|---|----------|--------|-----|
| D-1 | Framework | **Kotlin + Jetpack Compose, native Android** | iOS is browser-only, so Flutter's cross-platform case collapsed; native = smallest APK, best old-phone performance, owner's deepest review skill (AI writes the code, the owner reviews it) |
| D-2 | Platforms | **Android app now; PWA later** (same data) | App Store publishing is not available to the owner; iPhone users get a web version — no store needed |
| D-3 | Distribution | **GitHub-first**: Releases (signed APK) + Pages (PWA). Play Store optional, later, only if wanted | Owner's call 2026-12-01; no Play policy/tester hurdles; repo is the storefront |
| D-4 | minSdk / targetSdk | **minSdk 24, targetSdk 36, compileSdk 37.1** | minSdk 24 reaches old phones (the reference app's 29 does not); targetSdk 36 keeps a future Play submission possible (Play requires API 36+ for new apps since 2026-08-31) |
| D-5 | Versions | **Kotlin 2.4.21 · Compose BOM 2026.11.01 (Compose 1.13) · AGP 9.5.3 · Gradle 9.6+ · JDK 17** | Latest stable, verified 2026-12-01; pin in the version catalog, bump only via a DECISIONS entry |
| D-6 | Storage | **Room + FTS5, `BundledSQLiteDriver`, trigram tokenizer** | Bundled driver guarantees FTS5 on every device (system SQLite on old SDKs may lack it); trigram gives true substring search over lyric lines; index size is negligible at ~600 hymns |
| D-7 | Fonts | **Bundled open-license Latin font** (e.g. Noto Sans / Source Sans) | Thadou-Kuki orthography is basic Latin only — vowel length by doubling (`aa`, `ii`), digraphs (`ph th kh ng lh ch`), no accented letters — so no Latin Extended needed and no runtime font download (offline promise) |
| D-8 | Architecture | **Single module, layered packages** (`ui / domain / data`), MVVM + StateFlow, manual DI | App is small; Auto-Flow's multi-module split would be over-engineering. Layers and purity rules still apply: `domain` is pure Kotlin, unit-tested without Android |
| D-9 | Data layout | **One JSON file per hymn** + `manifest.json` + per-book `book.json` (Rongmei pattern), Work/Text/Entry model (Zaideih pattern, simplified) | One hymn = one small PR diff → community proofreading scales; the same hymn text reprinted in two books under different numbers is stored once |
| D-10 | Licenses | **Code: Apache-2.0 (or MIT). Lyrics: NOT covered by the code license** — every book carries a `rightsStatus`; only settled books are bundled | Copied from Rongmei/Zaideih practice; prevents the classic open-hymnal legal mess |
| D-11 | Signing | **One release keystore, kept offline, backed up in two places** | With GitHub distribution there is no Play App Signing safety net: lose the key and no update can ever install over the old app |

## 3. References studied (2026-12-01)

| Repo | What we take | What we avoid |
|------|--------------|---------------|
| [Zaideih](https://github.com/khensolomon/zaideih) (Zomi — closest relative: Zo peoples' music library, PWA) | Person/Work/Text/Book-Entry data model; rights status per book; number-jump search ("TL 145"); OCR import workflow; docs culture; dry-run data tools | Its scope (streaming, accounts, uploads) — we stay a hymnal |
| [Rongmei Hymnal](https://github.com/Guang84/RongmeiHymnal) (Naga language, PWA, zero deps) | One-JSON-per-song + manifest/book index layout; `validate:data` CI gate over the whole corpus; explicit "code license ≠ lyrics rights" README policy | App/data split across two repos (we keep one repo) |
| [OpenSongApp](https://github.com/thebigg73/OpenSongTablet) (Android, 100k+ installs) | The worship feature ladder: setlists with variations, autoscroll, presentation/second-screen, pedal support; indexed search incl. hymn number | GPL-3.0 code (we borrow ideas, not code); a decade of feature weight; frozen-master branch confusion |
| [android-songbook](https://github.com/igrek51/android-songbook) (Kotlin, solo dev, 10 years) | Project hygiene model: GitHub Actions CI, docs site, semver releases, `scripts/` + Makefile discipline | Guitarist feature set (chord diagrams, notations) — not congregational needs |
| [ChordBook](https://github.com/chordbook/chordbook) / [ChordPro](https://github.com/ChordPro/chordpro) | If chords are ever wanted: ChordPro as canonical text format, never an invented one | Its hosted/server architecture — we are offline-first |
| [SDA Kinyarwanda Hymnal](https://github.com/blaiseAI/sda-kinyarwanda-hymnal) | Minimal denominational feature set (browse/search/favourites/recent/share/dark mode) ≈ our MVP | Claiming MIT in README with no LICENSE file; working notes dumped at repo root |
| [Amharic Hymnal (Widase)](https://github.com/Nawey99/amharic_hymnal_app) (Flutter) | Docs discipline in a young project (`docs/` decisions + architecture + handoff) | No license → reading only, no reuse |

Platform facts verified from official sources (2026-12-01): Play target API
36 requirement and AAB rule (Play Console Help); closed test for new
personal accounts = **12 testers × 14 days**, $25 one-time fee (only
relevant if Play is ever used — §10); Room `@Fts5` + `TOKENIZER_TRIGRAM`
and the bundled-driver FTS guarantee (developer.android.com); iOS
home-screen web apps are exempt from Safari's 7-day storage wipe and can
use `navigator.storage.persist()` (WebKit policy); Thadou orthography is
basic Latin (Thadou-Kuki Literature Society uniform spelling guide).

## 4. Data design

### 4.1 Hard rules (AGENTS.md material)

1. Lyrics enter the repo only from: (a) the owner's own transcription from
   printed books he owns, (b) contributions submitted for this project,
   (c) public-domain sources. Never extracted or copied from another app.
2. A book is bundled in a release only when its `rightsStatus` is
   `permission` or `public-domain`. `unsettled` books may live in the repo
   as data-in-progress but the release build excludes them (CI checks).
3. Hymn IDs are **stable forever**: never reused, never renumbered. A
   withdrawn hymn keeps its ID and is marked `"status": "withdrawn"`.
4. Data is plain JSON in the repo — no binary blobs, no encryption — so any
   contributor can fix a typo with a PR.

### 4.2 Layout

```
data/
  manifest.json            all books, dataVersion, rightsStatus per book
  normalization.json       spelling-variant map for search (§4.5)
  books/
    houbungla/
      book.json            book meta + entry index (number → songId)
      songs/
        001-pakahi.json    one file per hymn text
        002-….json
    ladeilhen/
      …
```

A Gradle task (`packData`) validates and packs `data/` into a single
`hymns-pack.json` asset at build time — the repo keeps reviewable
per-song files, the APK ships one fast-loading file.

### 4.3 Model (simplified Work/Text/Entry)

One song file = one **Text** (a singable version in one language) of one
**Work** (the hymn). A **Book** entry maps a printed number to a text.
The same text in two books = one file, two entries.

```jsonc
// songs/001-pakahi.json
{
  "id": "hb-t001",                    // stable text ID, never reused
  "work": {
    "title": "…",                     // original/canonical title
    "tune": "…", "meter": "8.7.8.7",
    "scripture": "Psalm 100",
    "topics": ["praise", "opening"],
    "writer": { "name": "…", "alsoKnownAs": [] },
    "composer": { "name": "…" }
  },
  "language": "thadou",
  "title": "…",                       // title as printed in this text
  "firstLine": "…",
  "verses": [["line", "line"], ["…"]],
  "chorus": ["line", "line"],         // null if none
  "chorusAfterEachVerse": true,
  "solfa": "d r m …",                 // optional
  "source": "Houbungla printed ed., p.1",
  "rights": "public-domain",          // per-text override if needed
  "status": "active"
}
```

```jsonc
// book.json
{
  "book": "houbungla", "title": "Houbungla",
  "edition": "…", "rightsStatus": "unsettled",
  "entries": [ { "number": 1, "songId": "hb-t001" }, … ]
}
```

### 4.4 Data entry workflow (the real project — plan for it)

1. **OCR-assisted import** (Zaideih pattern): photograph/scan a printed
   page → phone OCR (Google Lens / Live Text) → paste into
   `tool/ocr_import.py` → it splits at hymn numbers, emits draft song
   files, and reports gaps (missing numbers, empty hymns). The tool is
   **dry-run by default**; `--apply` writes files.
2. **Pass 1 — entry:** OCR draft corrected against the printed page.
3. **Pass 2 — proofread:** a different sitting (or second person) verifies
   against the printed book; the song file's `proofread` field goes
   `0 → 1 → 2`. Release gate: bundled books must be 100% pass-2.
4. Contributors follow `docs/DATA.md` (format, naming, PR checklist).

### 4.5 Search normalization

Thadou spelling varies by dialect and era (e.g. Aw/O variants). Rules:
- Index both the printed text and a normalized form (lowercase, punctuation
  stripped, variant map from `data/normalization.json` applied).
- The FTS5 **trigram** index runs over the normalized full text, so
  substring and partial-word matches work; ranking (§6.4) restores order.
- `normalization.json` is data, not code: dialect fixes ship as data PRs,
  each with a golden-search test added in the same PR (§8.3).

## 5. Features

Each feature lists its acceptance criteria (AC). "Gate" = the check that
must pass before the feature ships; a failed gate is recorded in
DECISIONS.md and the feature stays off — the owner's house rule.

### 5.1 MVP (v1.0)

**`library`** — Book picker + hymn list (by number / A–Z toggle).
AC: 600-hymn list scrolls at 60 fps on a 2 GB RAM device; book switch
< 300 ms; numbering gaps shown honestly (no fake renumbering).

**`number-jump`** — A number pad / typed number opens the hymn directly;
in search, `HB 145` or `Houbungla 145` also jumps (Zaideih pattern).
AC: from cold start, hymn open in ≤ 3 taps or one typed number + Enter.

**`reader`** — Verses and chorus (chorus repeated visually after each
verse when `chorusAfterEachVerse`), text size 16–34 sp in 6 steps,
line height 1.5, Light / Dark (AMOLED black) / Sepia themes,
keep-screen-on toggle, swipe or tap-edge for prev/next hymn.
AC: max text size + system font scale 200% → no clipped or overlapping
text (Compose UI test); reader works fully in airplane mode.

**`search`** — One box over number, title, first line, any lyric line,
writer. Ranked: exact number > title > first line > lyric line; matched
line shown as snippet with the match highlighted.
AC: golden set (§8.3) top-3 accuracy ≥ 90%; query latency < 50 ms on the
device profile; empty state suggests spelling variants ("did you mean").

**`favourites`** — Star/unstar anywhere; favourites screen sorted by book
+ number. **`history`** — last 100 viewed, clearable.
AC: both survive app restart and data-pack updates (keyed by stable IDs).

**`settings`** — Theme, default text size, keep-screen-on default,
about screen (app version, data version, rights/credits per book).

**MVP gate:** Phases 0–4 complete; book 1 data 100% pass-2 proofread;
golden search ≥ 90%; manual device pass (§8.4) clean → tag v1.0.0.

### 5.2 v1.1

- **`auto-scroll`** — smooth scroll, speed slider, pause on touch, resume
  after 3 s idle. Gate: no jank on device profile at max text size.
- **`setlists`** — named lists, reorder, per-item notes, share/import as
  JSON (OpenSongApp's variations idea, simplified).
- **`share-card`** — hymn → image card, project name only, no ads/links.
- **`occasions`** — browse by topic tags (Christmas, Easter, funeral…).
- **`update-check`** — optional, off by default: compares a `version.json`
  on GitHub Pages and tells the user a newer APK exists (GitHub has no
  auto-update; this is the honest substitute).

### 5.3 v1.2+ (only on demand)

- **`presentation-mode`** — fullscreen huge text, verse-by-verse advance,
  second screen via Android Presentation API / Chromecast if feasible.
- **`data-packs`** — downloadable data updates between app releases
  (same pack format as the bundled asset, signature-checked).
- **`tunes`** — solfa display toggle; tune audio where recordings are
  contributed with rights settled.
- **`web-pwa`** — §10.

### 5.4 Non-goals

No screenshot/share blocking (sharing hymns is the point) · no accounts ·
no ads · no analytics/crash SDKs · no social feed, chat, or notifications ·
no chord/transpose tooling in v1.x (if ever: ChordPro, per §3).

## 6. Architecture

### 6.1 Layers and packages (single module `app`)

```
app/src/main/java/com/kukilabu/        (package name: Phase 0 decision)
  MainActivity.kt                      single activity, Compose NavHost
  ui/
    theme/      tokens as code (§7.4): colors, type scale, spacing
    library/    reader/    search/     favourites/
    lists/      settings/  components/ (shared composables)
  domain/       PURE Kotlin, no Android imports:
    model/      Hymn, Book, Entry, SearchHit
    Normalize.kt  SearchRank.kt  SetlistLogic.kt
  data/
    HymnRepository.kt                  only door to storage
    db/         Room: HymnDb, DAOs, FtsEntity (@Fts5, trigram)
    pack/       pack parser + atomic importer (§6.3)
    prefs/      DataStore for settings + user state meta
  di/AppContainer.kt                   manual DI, constructor injection
app/src/test/        unit tests (domain + data logic, JVM)
app/src/androidTest/ Compose UI tests + import instrumentation test
```

Rules: UI never touches Room directly (repository only); `domain` never
imports Android; ViewModels expose one immutable `StateFlow<UiState>` per
screen; navigation arguments carry stable hymn IDs, never row positions.

### 6.2 Database schema (sketch)

- `hymns(id TEXT PK, bookId, number, title, firstLine, bodyJson, …)` —
  content table, replaced wholesale on data updates.
- `hymns_fts` — `@Fts5(tokenizer = TOKENIZER_TRIGRAM)` virtual table over
  normalized `title + firstLine + allLines + writer`, `contentEntity`
  linked to `hymns`.
- `favourites(hymnId TEXT PK, addedAt)`, `history(hymnId PK, viewedAt)`
  (pruned to 100), `lists(id, name, createdAt)`,
  `list_items(listId, hymnId, position, note)` — **user tables, never
  touched by content updates**; they reference stable IDs, and the UI
  tolerates a withdrawn hymn (shown greyed, removable).
- Room `BundledSQLiteDriver` (D-6); Room schema exported to
  `app/schemas/` and committed (migration tests read them).

### 6.3 Import and updates (atomic, Auto-Flow-style)

First launch (and any launch where bundled `dataVersion` > stored):
parse pack → validate (schema + counts) → write into a **staging**
database file → swap files → rebuild FTS → mark version. Any failure
leaves the previous database untouched and the app usable on old data;
the failure is logged and shown on the About screen. User tables live in
a **separate database file** so content swaps can never endanger them.

### 6.4 Search design

1. If the query parses as `[book-code] number` or a bare number → direct
   jump candidate ranked first.
2. Normalize the query (§4.5); FTS5 trigram `MATCH` over `hymns_fts`.
3. Rank in `domain/SearchRank.kt`: tier (number/title/first-line/line) →
   BM25 within tier → shorter distance from line start wins ties.
4. Snippet = the matched line, highlighted; for title matches, first line.
All ranking logic is pure Kotlin with golden tests (§8.3).

### 6.5 Performance budgets (gates, measured on the device profile)

| Metric | Budget |
|--------|--------|
| Cold start to interactive list | < 1.5 s |
| Search latency (600 hymns) | < 50 ms |
| First-launch import | < 3 s, with progress UI |
| APK size | < 15 MB (text app; fonts are the big item) |
| Reader scroll / auto-scroll | 60 fps at max text size |

### 6.6 Dependencies (pinned in `gradle/libs.versions.toml`)

Compose BOM 2026.11.01 · Room (runtime, ktx, compiler via KSP) +
`androidx.sqlite-bundled` · DataStore · Navigation Compose ·
kotlinx-serialization (pack parsing) · JUnit + kotlin-test + Compose
UI test + Room testing (tests only). **No new dependency without a
DECISIONS.md line** (owner's rule). No DI framework, no image loader,
no network stack in v1.0 — the app has no network code at all until
`update-check`/`data-packs`, which is itself a reviewable security fact.

## 7. Design

### 7.1 Principles

1. **Readability beats beauty.** This app is read aloud, at arm's length,
   in dim or glaring light, by tired eyes. Every design choice is tested
   against the Elder persona first.
2. **Number-first navigation.** In church, hymns are found by number.
   The number path is always the shortest path.
3. **One hand, big targets.** All primary actions ≥ 48 dp, reachable in
   the lower two-thirds of the screen.
4. **Calm surface.** No cards-within-cards, no gradients, no motion that
   isn't helping someone follow the words.

### 7.2 Navigation

Bottom navigation, 4 tabs: **Library · Search · Favourites · Settings**
(History lives inside Favourites as a segment; Setlists join the bottom
bar in v1.1 by replacing nothing — they live under Library's overflow
until usage justifies a tab; decision recorded when it happens).
Reader is a pushed screen over any tab, with prev/next hymn controls.

### 7.3 Screen specs (essentials)

- **Library:** book chips on top (Houbungla / Ladeilhen / …), segmented
  sort (Number | A–Z), list rows = big number, title, first line small;
  a persistent number-jump button opens a number pad sheet.
- **Reader:** hymn number + title header (small), body text at user size,
  chorus block visually distinct (left rule + "Chorus" label, repeated
  per §5.1), verse numbers in the margin; bottom bar: prev, text-size,
  favourite star, next; tap edges = page prev/next; long-press a verse
  to share it as text.
- **Search:** single field, keyboard opens immediately, results stream
  as you type (debounced 120 ms), each result shows its tier (number /
  title / line snippet highlighted); recent searches under the field.
- **Favourites:** two segments (Favourites | History); swipe to remove;
  empty states teach the star gesture in one line.
- **Settings:** theme (Light/Dark/Sepia/System for Light-Dark), text
  size slider with live preview line, keep-screen-on, About (versions,
  book credits and rights, data version, "report a lyric error" → opens
  the GitHub issue template URL).

### 7.4 Tokens and typography

- Type: bundled font (D-7); reader scale 16/19/22/26/30/34 sp, line
  height 1.5, paragraph (verse) spacing 0.75 em, chorus indent 1 em.
  UI text follows Material 3 type scale; the app respects system font
  scale up to 200% without clipping (tested, §8.3).
- Themes as token sets in `ui/theme/`: Light (paper white, ink #1A1A1A),
  Dark (true black #000 background for AMOLED, soft white text), Sepia
  (paper #F4ECD8, ink #3B2F2F). Accent per theme, contrast ≥ 4.5:1 for
  body text, ≥ 7:1 in the reader body (stricter than WCAG AA — elders).
- Icon: a simple open-book + music-note mark, drawn as vector; adaptive
  icon with safe-zone margins; splash = icon on theme background, no
  text. All artwork is original or public-domain — no stock hymn art.

### 7.5 Accessibility

TalkBack semantics on every control (content descriptions in English,
hymn content read as text); focus order follows reading order; no
information by color alone (chorus is labelled, not just tinted);
reduced-motion respect for auto-scroll start/stop; all gestures have a
button alternative (tap-edge paging ↔ visible prev/next buttons).

## 8. Harness (how AI-written code stays trustworthy)

The owner directs, AI writes, the harness verifies. This section is the
project's immune system — sized for a small app, held to Auto-Flow
standards.

### 8.1 Repo layout

```
Kuki-Labu/
  README.md            storefront: what, screenshots, install guide,
                       download link, code-vs-lyrics license note
  LICENSE              code license (D-10)
  AGENTS.md            hard rules (§8.2) — read by every AI session
  docs/
    PLAN.md  DECISIONS.md  GLOSSARY.md  DATA.md (contributor guide)
  data/                §4.2 layout + normalization.json
  tool/
    ocr_import.py      dry-run by default, --apply writes
    validate_data.py   schema + corpus checks (§8.3)
    pack_data.py       builds hymns-pack.json (also run by Gradle task)
  app/                 the Android app (§6.1)
  web/                 PWA (Phase 7, §10)
  .github/
    workflows/ci.yml        every PR
    workflows/release.yml   on version tag
    ISSUE_TEMPLATE/lyric-error.md, feature-request.md
    PULL_REQUEST_TEMPLATE.md  (task restated, tests, PLAN.md updated?)
```

### 8.2 AGENTS.md rules (adapted from Auto-Flow, scaled down)

- Data rules (§4.1) are hard rules; a book with unsettled rights never
  enters a release build.
- One task = one branch (`work/<slug>`) = one PR; ~400 changed lines max;
  restate task + files + plan section before coding; ambiguities go to
  PLAN.md Open Questions, never guessed.
- Feature names in code, comments, commits and docs — no work-label IDs
  (GLOSSARY.md is the map). Decision numbers (D-n) live only in
  DECISIONS.md and PLAN.md's decision table.
- `domain/` stays pure Kotlin; UI never bypasses the repository; no new
  dependency without a DECISIONS line; no network code in v1.0.
- Every task lands with tests; PLAN.md checkboxes updated in the same PR;
  `./gradlew lint test assembleDebug` green locally before pushing.
- Commits: `phase<n>(<area>): <summary>` (owner's format).

### 8.3 Test harness

| Layer | What | Where / gate |
|-------|------|--------------|
| Unit (JVM) | Normalize, SearchRank tiers, setlist logic, pack parser, ID/entry integrity | `app/src/test` — CI required |
| Golden search | `test-data/golden-search.tsv`: query → expected top-3 IDs; ≥ 40 queries incl. misspellings + Aw/O variants; grows with every normalization PR | CI required; release gate ≥ 90% top-3 (§5.1) |
| Data validation | `validate_data.py`: JSON schema, duplicate numbers per book, numbering-gap report, entries ↔ files bijection, orphan songs, `proofread` completeness, rights gate for release books | CI on every PR touching `data/`; release build fails if a bundled book is not 100% pass-2 |
| Room migration | schema JSONs committed; migration test from every shipped schema version | CI required once v1.0 ships |
| Compose UI | reader at max text + 200% font scale (no clipping), 600-item list scroll, number-jump flow, favourite persistence across restart | `androidTest` on emulator in CI (API 24 and API 36 images) |
| PWA (Phase 7) | offline load, storage persistence, search parity golden set (same TSV) | CI when `web/` exists |

### 8.4 Manual device pass (before every release tag)

Oldest available phone · airplane mode · bright sunlight + dim room ·
elder checklist: find hymn 1, hymn by called number, a lyric-line
search, star it, change text size to max, read a full hymn with
auto-scroll (v1.1+). Any failure blocks the tag and becomes a task.

### 8.5 CI pipeline

- **PR:** data validation (if `data/` touched) → `lint` → unit tests →
  `assembleDebug` → emulator UI tests (API 24 + 36). All green to merge.
- **Tag `v*`:** full PR pipeline → `assembleRelease` (signed, §9) →
  SHA-256 of the APK computed → draft GitHub Release with APK +
  checksums + generated release notes (features + data changes +
  proofread stats from the validator).

### 8.6 Definition of Done (per task)

Plan section referenced · code + tests in one PR · CI green · PLAN.md
and GLOSSARY.md updated · no TODO without an issue reference · data
changes carry validator output in the PR description.

## 9. Distribution — GitHub-first

- **Versioning:** semver for the app (`v1.0.0`), independent
  `dataVersion` (integer) for the hymn pack; both shown on About.
- **Signing:** keystore generated once, stored offline (owner's machine +
  one encrypted backup); CI signing via repository secrets is allowed
  only with the keystore encrypted — the plain keystore never enters
  the repo or CI logs (D-11).
- **Release flow:** merge → tag → release workflow (§8.5) → publish the
  draft after the §8.4 device pass → announce in README's Releases link.
- **User install guide** (README + a one-page site on Pages): download
  APK → allow installs for the browser/files app → install. Written in
  English + Thadou, with screenshots; assumes first-time sideloaders.
- **Updates:** no auto-update on GitHub — the app's optional
  `update-check` (§5.2) plus a "Latest release" link in About are the
  honest mechanism. Users on very old versions still open fine (data
  format is forward-tolerant: unknown JSON fields are ignored).

## 10. Web version (PWA) and the optional Play path

**PWA (Phase 7):** static site in `web/`, zero-build vanilla JS (Rongmei
pattern): `manifest.json` + service worker caches the app shell **and**
the packed hymn JSON (a few MB — iOS quotas are disk-share based, not
the mythical 50 MB); `navigator.storage.persist()` requested on first
run. iOS facts that shape the design: home-screen web apps keep their
own storage counter (exempt from Safari's 7-day wipe) as long as the app
is opened occasionally; there is no install prompt on iOS, so the site
must teach Share → Add to Home Screen in one illustrated step. Search
in the PWA reuses the same normalization data and must pass the same
golden-search TSV (client-side substring index is fine at this corpus
size). Hosted on GitHub Pages from this repo.

**Play Store (optional, only if the owner ever wants it):** verified
requirements (2026-12-01): target API 36+ (already satisfied, D-4), AAB
upload + Play App Signing, $25 one-time developer fee, and — for a new
personal account — a closed test with **12 testers opted in for 14
days** before production access. Kept here so the option stays cheap;
nothing in v1.x depends on it.

## 11. Phases

### Phase 0 — Setup, harness, spikes
- [ ] Repo scaffolding: Gradle project (versions per D-5), single module,
      CI (§8.5 PR pipeline), `.github` templates, LICENSE
- [ ] Docs set: PLAN (this file), DECISIONS (D-1…D-11 entered),
      GLOSSARY, DATA.md skeleton, AGENTS.md (§8.2)
- [ ] Decide: package name, code license (Apache-2.0 vs MIT), UI language
      (English UI + Thadou content recommended; UI strings externalized
      either way)
- [ ] Spike `search-spike`: Room + BundledSQLiteDriver + FTS5 trigram
      over 600 dummy hymns — gate: < 50 ms queries on the device profile
- [ ] Spike `import-spike`: pack → staging DB → swap (§6.3) with a
      corruption test (truncated pack leaves old DB working)
- [ ] Design tokens v1 (§7.4) + icon/splash originals

### Phase 1 — Data pipeline
- [ ] `data-schema`: JSON schemas + `validate_data.py` (§8.3) in CI
- [ ] `ocr-import`: `tool/ocr_import.py` (dry-run default) + gap report
- [ ] `data-entry-1`: book 1 entered (OCR + pass 1); `proofread-1`:
      pass 2 to 100% (release gate, §5.1)
- [ ] `pack-data`: pack builder + Gradle `packData` task; rights gate in
      the release variant (unsettled books excluded automatically)

### Phase 2 — Core reading (MVP shell)
- [ ] `library-ui` (§7.3) · `number-jump` · `reader-ui` (§5.1 ACs)
- [ ] `db-import`: §6.3 importer + About-screen data version display

### Phase 3 — Search
- [ ] `search-ui` (§7.3) · `search-rank`: §6.4 ranking in `domain/`
- [ ] `golden-search`: TSV harness (§8.3); gate ≥ 90% top-3

### Phase 4 — Personal
- [ ] `favourites` · `history` · `settings` (§5.1 ACs)

**MVP gate (§5.1) → v1.0.0 GitHub Release.**

### Phase 5 — Worship features (v1.1)
- [ ] `auto-scroll` · `setlists` · `share-card` · `occasions` ·
      `update-check`

### Phase 6 — Presentation and packs (v1.2)
- [ ] `presentation-mode` · `data-packs` · `tunes` (as demand and
      rights allow)

### Phase 7 — Web
- [ ] `web-pwa` (§10) on GitHub Pages; golden-search parity in CI

## 12. Risks and open questions

- **Data entry is the real project.** ~600+ hymns × two passes is weeks
  of evenings; the app code is the easy half. OCR import (§4.4) and
  early contributor recruitment (DATA.md) are the mitigations; the
  schedule risk lives here, not in engineering.
- **Rights.** Printed arrangements/translations can be owned even when
  hymns feel traditional. The `rightsStatus` gate (§4.1) keeps releases
  clean; a future KBC blessing/partnership would be recorded as a
  decision, never assumed.
- **Keystore loss = project death for installed users** (D-11). Two
  backups, one off-site, verified by a test restore before v1.0.
- **Scope creep.** Notifications, accounts and feedback chat made the
  reference app heavier without helping anyone sing. §5.4 stands.
- Open questions for the owner: (1) package name; (2) code license —
  Apache-2.0 or MIT; (3) UI language — English UI recommended, strings
  externalized for a future Thadou UI; (4) first book — Houbungla
  assumed; (5) one app with several books (recommended) vs per-book
  apps.
