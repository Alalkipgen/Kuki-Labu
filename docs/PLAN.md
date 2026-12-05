# Kuki-Labu — Project Plan

**Version 3 — 2026-12-02.** What changed vs v2: every promise in v2 was
audited against the code (the audit found CI never green, the golden-search
gate not executable, the release rights gate wired backwards, and the
Work/Text/Entry model's core case — one text in two books — unrepresentable
in navigation and user data). v3 corrects the record: decisions D-17…D-24,
an honest checkbox state, a data-acquisition strategy with named routes
and measured throughput (Phase 1B), the Room 3.0 migration as its own
gated phase (Phase 8), and the Design/Harness sections split into their
own documents (docs/DESIGN.md, docs/HARNESS.md). Sections that were right
in v2 are carried over unchanged where noted.

A free, offline-first Kuki (Thadou) hymn book app. Working style follows
the owner's other projects (Auto-Flow, YFT): phased plan, feature names
instead of work-label IDs in docs and comments, a `docs/GLOSSARY.md` and
`docs/DECISIONS.md` from day one, honest gates — a feature whose gate
fails stays off, and the failure is written down.

## 1. Vision and users

- Every Kuki hymn in your pocket, fully offline, on the cheap and old
  Android phones people in the congregation actually own.
- Reading experience first: big text, instant search, zero friction in
  church (dim light, one hand, gloves-age hands, no network).
- Free forever, no ads, no account, no tracking.

**Personas (design against these, in this order):**
1. *Elder singer* — low vision, big text, finds hymns by number called
   out by the leader; success = hymn open in under 5 seconds.
2. *Worship leader* — prepares setlists, jumps between hymns, projects
   lyrics; success = a whole service list ready before church.
3. *Young member* — searches by a remembered lyric line; shares hymns.

**Device profile:** Android 7–10 era phones, 1–3 GB RAM, small storage,
intermittent network. Everything in this plan is budgeted against that.

## 2. Decisions (locked unless a DECISIONS entry supersedes)

The full record is docs/DECISIONS.md (D-1…D-25). The load-bearing ones:

| # | Decision | Choice |
|---|----------|--------|
| D-1 | Framework | **Kotlin + Jetpack Compose, native Android** |
| D-2 | Platforms | **Android app now; PWA later** (same data) |
| D-3 | Distribution | **GitHub-first**: Releases (signed APK) + Pages (PWA); Play optional |
| D-4 | SDK levels | **minSdk 24, targetSdk 36, compileSdk 37.1** |
| D-5/D-18 | Versions | **Kotlin 2.4.21 · KSP 2.3.14 · Compose BOM 2026.11.01 · AGP 9.5.3 · Gradle 9.9.3 · kotlinx-serialization 1.13.0 · Room 2.8.5** (pairings per D-18) |
| D-6/D-16 | Storage | **Room + FTS5 trigram, BundledSQLiteDriver**; the FTS table is raw DDL + triggers (Room 2.x has no `@Fts5`) |
| D-7/D-23 | Font | **Bundled Noto Sans** (Regular + Bold, OFL 1.1) |
| D-8 | Architecture | **Single module, layered packages**, MVVM + StateFlow, manual DI |
| D-9 | Data layout | **One JSON file per hymn** + manifest + per-book book.json; Work/Text/Entry model |
| D-10/D-21 | Licenses & release rule | **Code Apache-2.0; lyrics per book**; a release **excludes** unsettled books (never fails on them, never bundles them) |
| D-11 | Signing | **One release keystore, offline, two backups** |
| D-12 | Databases | **Two Room databases**: hymns.db (content, replaced transactionally) and user.db (never touched by content updates) |
| D-13 | UI language | **English UI, Thadou content; all UI strings in resources** (implemented 2026-12-02) |
| D-14/D-17 | Identity | **applicationId `com.kukilabu.app`** (permanent); source package root `com.kukilabu`; manifest names fully qualified |
| D-15 | R8 | **Off until the pre-v1.0 hardening task** |
| D-19 | Entry identity | **Navigation, favourites and history key on (bookId, number)** — never the bare text ID |
| D-20 | People | **Writer/composer are `{name, alsoKnownAs}` objects** end to end |
| D-22 | Room 3.0 | **Its own gated phase (Phase 8)**, not a drive-by upgrade |
| D-24 | Workflow | Feature work on branches + PRs; **CI-unblocking build fixes may land on main directly**; checkboxes updated in the same commit as the work |

## 3. References studied

Carried from v2 (Zaideih, Rongmei Hymnal, OpenSongApp,
android-songbook, ChordBook/ChordPro, SDA Kinyarwanda, Amharic Widase) —
what we take and avoid from each is unchanged; see git history for the
v2 table. Two reference facts were re-verified for v3 and corrected:

- **Zaideih's corpus is a years-long process**, not a launch asset: it
  has run since ~2006/07 with listener-corrected lyrics and a public
  rights-holder takedown route. Its lesson for Phase 1B is sequencing,
  not envy.
- **Rongmei ships books incrementally at any size** (1,565 songs across
  4 collections, the smallest 36) with whole-corpus CI validation and an
  explicit "repo presence ≠ permission" policy. We mirror both.

Platform facts verified from official sources (2026-12-01/02):
- **Room 3.0 is stable** (3.0.0 on 2026-07-01; 3.0.3 current). `@Fts5`
  and `TOKENIZER_TRIGRAM` exist only there — the v2 plan's claim that
  Room 2.x offered them was wrong and cost two red CI runs (D-16).
- **KSP is decoupled from Kotlin versions since KSP 2.3.0**; KSP 2.3.14
  supports KGP 2.3.20–2.4.x (D-18).
- **AGP 9.5 has built-in Kotlin**; applying the Kotlin Android plugin is
  a hard error (CI run #1). AGP 9.6 will require Gradle ≥ 9.8.2.
- **iOS PWA storage**: quotas are a share of disk (≈60% per origin on
  iOS 17+), not the old 50 MB cap; installed home-screen apps are exempt
  from Safari's 7-day eviction; there is no install prompt, so the PWA
  must teach Share → Add to Home Screen (§10).
- **Emulator images**: API 36 offers `google_apis` x86_64 (no
  `default;x86_64`); API 37 images exist only as `google_apis_ps16k` —
  the CI matrix changes if targetSdk moves to 37.
- Play facts (only if Play is ever used, §10): target API 36+ required
  since 2026-08-31; closed test for new personal accounts = 12 testers
  × 14 days; $25 one-time fee.

## 4. Data design

### 4.1 Hard rules (AGENTS.md material — never break)

1. Lyrics enter the repo only from: (a) the owner's own transcription
   from printed books he owns, (b) contributions submitted for this
   project, (c) public-domain sources. **Never extracted or copied from
   another app, in any form, under any filename.**
2. A book is bundled in a release only when its `rightsStatus` is
   `permission` or `public-domain`. `unsettled` books may live in the
   repo as data-in-progress; the release build excludes them
   automatically (D-21).
3. Hymn IDs are **stable forever**: never reused, never renumbered. A
   withdrawn hymn keeps its ID and is marked `"status": "withdrawn"`.
4. Data is plain JSON in the repo — no binary blobs, no encryption — so
   any contributor can fix a typo with a PR.

### 4.2 Layout

```
data/
  manifest.json            all books, dataVersion, rightsStatus per book
  normalization.json       spelling-variant map for search (§4.5)
  books/
    houbungla/
      book.json            book meta + entry index (number → songId)
      RIGHTS.md            per-book rights evidence (§4.4, for PD claims)
      songs/
        001-pakahi.json    one file per hymn text
        002-….json
    ladeilhen/
      …
```

A Gradle task (`packData`) validates and packs `data/` into a single
`hymns-pack.json` asset at build time — the repo keeps reviewable
per-song files, the APK ships one fast-loading file. The committed pack
is a build artifact that CI keeps fresh (a CI step regenerates it and
fails on drift).

### 4.3 Model (simplified Work/Text/Entry)

One song file = one **Text** (a singable version in one language) of one
**Work** (the hymn). A **Book** entry maps a printed number to a text.
The same text in two books = one file, two entries. An **entry** —
(bookId, number) — is the identity the app navigates and stores user
data against (D-19).

```jsonc
// songs/001-pakahi.json
{
  "id": "hb-t001",                    // stable text ID, never reused
  "work": {
    "title": "…",                     // original/canonical title
    "tune": "…", "meter": "8.7.8.7",
    "scripture": "Psalm 100",
    "topics": ["praise", "opening"],
    "writer": { "name": "…", "alsoKnownAs": [] },   // D-20 person object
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

### 4.4 Where the hymns come from (acquisition — the real project)

The corpus is the project; the app is the easy half. Three legitimate
routes, pursued in parallel so no single inbox can stall the corpus:

**Route 1 — permission.** The printed books (Houbungla, Ladeilhen,
La Chom) trace to more than one church body, so the ask goes to three
doors in the same week: the **KBC (India) Literature and Publication
Board** (kbcliterature@gmail.com — the address KBC itself publishes),
the **KCC Labu Committee**, and the **Thadou Baptist Association**.
The ask is narrow and written: non-exclusive, free distribution,
unmodified texts, attribution, takedown on request, corrections shared
back. A grant is recorded in DECISIONS.md and the book's `rightsStatus`
becomes `permission`. Silence is not a blocker — it just means the
other routes carry v1.0.

**Route 2 — public domain.** The first Thadou hymnal, *Pathen La*
(compiled by Ngulhao Thomsong, d. 1945, with five collaborators), is
the heritage seed: under the Indian Copyright Act (life + 60),
Thomsong's own works and translations are public domain since 2006.
PD status is earned **per text**, never per book: a `RIGHTS.md` in the
book's folder records, for each text, the author/translator, death
date evidence, and why the printed edition adds no new rights. Texts
whose translator or collaborator dates cannot be verified stay
`unsettled`. (Verified negative, 2026-12-01: no Thadou hymnal exists on
archive.org; DLI holdings are a 1927 primer and school textbooks with
visibly corrupt OCR — neither is a shortcut.)

**Route 3 — contributions and new compositions.** Community-submitted
hymns with an explicit rights-grant line in the PR template ("I have
the right to contribute this text and grant Kuki-Labu free
distribution"). New compositions by living writers enter as
`permission` with the grant on file.

**What v1.0 ships:** *book 1 = whichever settled book is largest at
gate time* — target 150–300 hymns at 100% pass-2 — never a named book
waiting on an inbox. Books keep growing after v1.0 as data releases.

### 4.5 Entry workflow and throughput

1. **OCR-assisted import** (Zaideih pattern): photograph/scan a printed
   page → phone OCR (Google Lens / Live Text) → paste into
   `tool/ocr_import.py` → it splits at hymn numbers, emits draft song
   files with placeholder `draft-…` IDs, and reports gaps. Dry-run by
   default. The editor assigns the permanent ID when adding the entry
   to book.json — before merge, never after.
2. **Pass 1 — entry:** OCR draft corrected against the printed page.
   Expect OCR to roughly halve labour vs typing, not eliminate it:
   Thadou has no dictionary rescue, **apostrophes are load-bearing and
   are the #1 correction class**, and solfa lines OCR into letter
   salad (enter solfa by hand or skip it). Budget ≈8–15 min/page for
   modern reprints, 15–25 for older print; 1920s material may be
   faster typed than corrected.
3. **Pass 2 — proofread:** a different sitting (or second person)
   verifies against the printed book; `proofread` goes 0 → 1 → 2.
   Release gate: bundled books are 100% pass-2. Pass 2 is the long
   pole — a maintainer can review ≈100 hymns/week sustained.
4. **Pipeline mechanics:** work is claimed in tracking issues by page
   range; PRs carry 8–10 hymns each with a page photo as evidence;
   contributors follow docs/DATA.md.

Measured-shape estimates (assumptions stated, not promises): with OCR
assistance, entry + pass-2 ≈ **15 person-days per 300 hymns, 28 per
600, 47 per 1,000** (typing instead: ≈31/61/101). A solo owner at
2 person-days/week lands 300 hymns in ≈8 weeks; a 5-person team at
5 person-days/week in ≈3 weeks.

### 4.6 Search normalization

Thadou spelling varies by dialect and era (e.g. Aw/O variants). Rules:
- Index both the printed text and a normalized form (lowercase,
  punctuation stripped, variant map from `data/normalization.json`
  applied). Writer `alsoKnownAs` variants fold into the index (D-20).
- The FTS5 **trigram** index runs over the normalized full text, so
  substring and partial-word matches work; ranking (§6.4) restores
  order. Trigram needs ≥ 3 normalized characters — shorter queries
  return nothing, by design, and number-jump covers the short-query
  case (a bare number is a jump, not a search).
- `normalization.json` is data, not code: dialect fixes ship as data
  PRs, each with golden-search cases added in the same PR (§8.3 of
  docs/HARNESS.md). It ships empty until real dialect data arrives —
  inventing variants without a corpus would be guessing.

## 5. Features

Each feature lists its acceptance criteria (AC). "Gate" = the check
that must pass before the feature ships; a failed gate is recorded in
DECISIONS.md and the feature stays off — the owner's house rule.
Status notes are as of Plan v3 (2026-12-02).

### 5.1 MVP (v1.0)

**`library`** — Book picker + hymn list (by number / A–Z toggle).
AC: 600-hymn list scrolls at 60 fps on a 2 GB RAM device; book switch
< 300 ms; numbering gaps shown honestly (no fake renumbering).
*Status: built; the two performance budgets are unmeasured until the
search-spike corpus exists (Phase 0).*

**`number-jump`** — A number pad / typed number opens the hymn
directly; in search, `HB 145` or a bare number also jumps.
AC: from cold start, hymn open in ≤ 3 taps or one typed number + Enter.
*Status: built (library dialog + search parsing).*

**`reader`** — Verses and chorus (chorus repeated visually after each
verse when `chorusAfterEachVerse`), text size 16–34 sp in 6 steps,
line height 1.5, Light / Dark (AMOLED black) / Sepia themes,
keep-screen-on toggle, prev/next to the **adjacent existing** hymn
(stepping over numbering gaps, D-19).
AC: max text size + system font scale 200% → no clipped or overlapping
text (Compose UI test); reader works fully in airplane mode.
*Status: built except long-press verse share — a Phase 2 completion
task, not a v1.0 blocker; the clipping UI test is a Phase 2 task in
docs/HARNESS.md.*

**`search`** — One box over number, title, first line, any lyric line,
writer. Ranked: exact number > title > first line > lyric line.
AC: golden set (docs/HARNESS.md) top-3 accuracy ≥ 90%; query latency
< 50 ms on the device profile.
*Status: ranking tiers built. Three AC gaps are Phase 3 completion
tasks: the snippet must show the **real lyric line** (today it shows
normalized text) with the match **highlighted**, and an empty result
should offer spelling-variant suggestions ("did you mean").*

**`favourites`** — Star/unstar anywhere; favourites screen sorted by
book + number. **`history`** — last 100 viewed, clearable.
AC: both survive app restart and data-pack updates (keyed by entry,
D-19); a favourite whose hymn is withdrawn is shown greyed and
removable, not silently dropped.
*Status: built, including book + number order; the withdrawn-hymn
display is a Phase 4 completion task.*

**`settings`** — Theme, default text size, keep-screen-on default,
About screen (app version from the build — never a hardcoded string —
data version, rights/credits per book, "report a lyric error" link,
and any data-import failure, shown instead of crashing).
*Status: built except per-book rights/credits and the lyric-error
link — Phase 4 completion tasks.*

**MVP gate:** Phases 0–4 complete (including the completion tasks
above); book 1 (§4.4) at 100% pass-2; golden search ≥ 90%; manual
device pass (docs/HARNESS.md) clean → tag v1.0.0.

### 5.2 v1.1

- **`auto-scroll`** — smooth scroll, speed slider, pause on touch,
  resume after 3 s idle. Gate: no jank on device profile at max text.
- **`setlists`** — named lists, reorder, per-item notes, share/import
  as JSON. List items key on entries (D-19), like favourites.
- **`share-card`** — hymn → image card, project name only, no ads/links.
  (A plain-text share + copy landed early in the reader, 2026-12-02;
  the image form is still the v1.1 item.)
- **`occasions`** — browse by topic tags (Christmas, Easter, funeral…).
- **`update-check`** — optional, off by default: compares a
  `version.json` on GitHub Pages and tells the user a newer APK exists
  (GitHub has no auto-update; this is the honest substitute). This is
  the first network code in the app and lands as its own reviewed task.

### 5.3 v1.2+ (only on demand)

- **`presentation-mode`** — fullscreen huge text, verse-by-verse
  advance, second screen via Android Presentation API / Chromecast
  if feasible.
- **`data-packs`** — downloadable data updates between app releases
  (same pack format, signature-checked).
- **`tunes`** — solfa display toggle; tune audio where recordings are
  contributed with rights settled.
- **`web-pwa`** — §10.

### 5.4 Non-goals

No screenshot/share blocking (sharing hymns is the point) · no
accounts · no ads · no analytics/crash SDKs · no social feed, chat, or
notifications · no chord/transpose tooling in v1.x (if ever: ChordPro).

## 6. Architecture

Detail lives in docs/ARCHITECTURE.md; this section is the summary.

### 6.1 Layers and packages (single module `app`)

```
app/src/main/java/com/kukilabu/        (source root; applicationId is
  MainActivity.kt                       com.kukilabu.app — D-17)
  ui/
    theme/      tokens as code (docs/DESIGN.md)
    library/    reader/    search/     favourites/
    settings/   (lists/ joins with setlists in v1.1)
  domain/       PURE Kotlin, no Android imports:
    model/      Work/Text/Entry models, EntryKey, SearchHit
    Normalize.kt  SearchRank.kt  NumberJump.kt
  data/
    HymnRepository.kt                  only door to storage
    db/         Room: HymnDb (+ FTS5 raw DDL, D-16), UserDb
    pack/       pack parser + transactional importer (§6.3)
    prefs/      DataStore for settings
  di/AppContainer.kt                   manual DI, constructor injection
app/src/test/        unit tests (domain + data logic, JVM)
app/src/androidTest/ Compose UI tests (docs/HARNESS.md)
```

Rules: UI never touches Room directly (repository only — and the
container keeps the databases private to the data layer); `domain`
never imports Android; ViewModels expose StateFlows the UI collects
(never `.value` reads inside composition — CI run #8's lint lesson);
navigation arguments carry **entry keys (bookId + number)**, never row
positions or bare text IDs (D-19).

### 6.2 Database schema

- `hymns(rowid PK, id, bookId, number, title, firstLine, writer,
  normalizedBody, bodyJson)` — content table, replaced wholesale on
  data updates. The text `id` is deliberately **not** unique: one text
  legitimately has one row per book entry.
- `hymns_fts` — FTS5 virtual table (external content, trigram) over
  `normalizedBody`, created by raw DDL with sync triggers (D-16).
- `favourites(bookId, number, addedAt)`, `history(bookId, number,
  viewedAt)` — **user tables in their own database file**, entry-keyed
  (D-19), history pruned to 100. Setlist tables landed early
  (user.db v3, 2026-12-02).
- Room schema is exported (`exportSchema = true`); CI uploads the
  generated schemas as an artifact, and committing them under
  `app/schemas/` is a standing task in docs/HARNESS.md — migration
  tests read them once they exist.

### 6.3 Import and updates

First launch (and any launch where bundled `dataVersion` > stored):
parse pack → import into hymns.db in **one transaction** (a failed
import leaves the previous data untouched) → mark version. A pack that
fails to parse is caught at startup: the app opens on whatever data it
already has and the failure is shown on the About screen — never a
crash. User tables live in a **separate database file** so content
replacement can never endanger them (D-12). The staging-file swap from
v2 is retired: the transactional importer is the shipped design, and
the import-spike (Phase 0) either proves a case for the swap or closes
the question with a DECISIONS entry.

### 6.4 Search design

1. If the query parses as `[book-code] number` or a bare number → the
   jump candidate ranks first (tier 0).
2. Normalize the query (§4.6); queries under 3 normalized characters
   return nothing (trigram floor).
3. FTS5 trigram `MATCH` (the query as a quoted phrase — word-order
   variants of a multi-word query therefore match less well; loosening
   this is a Phase 3 task judged by the golden set, not by taste).
4. Rank in `domain/SearchRank.kt`: tier (number/title/first-line/line/
   writer) → within-tier order. The v2 spec's BM25 hand-off and
   line-start-distance tiebreak are **not** implemented — the FTS
   candidate carries no score today; implementing or formally dropping
   them is a Phase 3 decision taken with golden-set evidence.
5. Snippet = the matched line (see the Phase 3 completion task in
   §5.1: real line + highlighting).

### 6.5 Performance budgets (gates, measured on the device profile)

| Metric | Budget |
|--------|--------|
| Cold start to interactive list | < 1.5 s |
| Search latency (600 hymns) | < 50 ms |
| First-launch import | < 3 s |
| APK size | < 15 MB (text app; the bundled font is the big item) |
| Reader scroll / auto-scroll | 60 fps at max text size |

None of these has been measured yet — there is no 600-hymn corpus and
no device pass on record. They stay in the plan as gates, and
docs/HARNESS.md tracks which are armed.

### 6.6 Dependencies (pinned in `gradle/libs.versions.toml`)

Compose BOM 2026.11.01 · Room (runtime, ktx, compiler via KSP) +
`androidx.sqlite-bundled` · DataStore · Navigation Compose ·
kotlinx-serialization 1.13.0 (pack parsing) · JUnit + Compose UI test
(tests only). **No new dependency without a DECISIONS.md line.**
`kotlin-test` and `room-testing` were removed as unused (2026-12-02);
`room-testing` returned the same day for the UserDb migration test
(D-25) and stays for the Phase 8 migration tests. No DI
framework, no image loader, no network stack in v1.0 — the app has no
network permission at all until `update-check`/`data-packs`, which is
itself a reviewable security fact.

## 7. Design

Design lives in docs/DESIGN.md: principles (readability beats beauty;
number-first navigation; one hand, big targets; calm surface), the
navigation model (4 tabs — Library · Search · Favourites · Settings —
reader pushed over any tab), per-screen specs, the token sets (Light /
Dark true-black / Sepia; reader contrast ≥ 7:1; type scale 16–34 sp),
and accessibility rules. Visual design is the design owner's lane;
this plan and DESIGN.md record the constraints and the token wiring,
and code changes to `ui/theme/` follow DESIGN.md.

## 8. Harness

How AI-written code stays trustworthy lives in docs/HARNESS.md: the
test layers and which gates are armed, the golden-search harness, the
CI pipeline as it actually runs, the eight CI lessons from runs #1–#8
(also in AGENTS.md), the manual device pass, and the definition of
done. Two facts belong here because they shape everything else:
**CI was red for its first eight runs and every lesson is now written
down**, and **the ui-tests CI job ran an empty instrumented suite
until 2026-12-02** — its green proved the emulator boots, nothing
more. The first real instrumented tests (UserDb migration, on-device
FTS golden queries, Library→Reader→Favourites smoke) have since
landed; docs/HARNESS.md §1 states what they cover and what they
still don't.

## 9. Distribution — GitHub-first

- **Versioning:** semver for the app (`v1.0.0`), independent
  `dataVersion` (integer) for the hymn pack; both shown on About.
- **Signing:** keystore generated once, stored offline (owner's
  machine + one encrypted backup + one off-site); CI signing via
  repository secrets with the keystore base64-encoded — the plain
  keystore never enters the repo or CI logs (D-11). Backup existence
  and a test restore are owner checkboxes in Phase 0, with dates.
- **Release flow:** releases are cut **by the release workflow only**
  (D-21): tag `v*` → validate → unit tests → signed
  `assembleRelease -PreleasePack` (settled books only) → SHA-256 →
  draft GitHub Release with notes taken from CHANGELOG.md → owner
  publishes after the device pass (docs/HARNESS.md).
- **User install guide** (README + a one-page site on Pages): download
  APK → allow installs for the browser/files app → install. English +
  Thadou, with screenshots; assumes first-time sideloaders. A release
  task, scheduled with v1.0.
- **Updates:** no auto-update on GitHub — the optional `update-check`
  (§5.2) plus a "Latest release" link in About are the honest
  mechanism. Old versions still open fine (data format is
  forward-tolerant: unknown JSON fields are ignored).

## 10. Web version (PWA) and the optional Play path

**PWA (Phase 7):** static site in `web-pwa/`, zero-build vanilla JS
(Rongmei pattern): `manifest.json` + service worker caches the app
shell **and** the packed hymn JSON (a few MB — iOS quotas are a share
of disk, §3). `navigator.storage.persist()` requested on first run.
iOS has no install prompt, so the site teaches Share → Add to Home
Screen in one illustrated step; home-screen apps are exempt from
Safari's 7-day storage eviction. Search reuses the same normalization
data and must pass the same golden-search TSV (client-side substring
index is fine at this corpus size). Hosted on GitHub Pages.

**Play Store (optional, only if the owner ever wants it):**
requirements verified 2026-12-01: target API 36+ (satisfied, D-4), AAB
+ Play App Signing, $25 one-time fee, closed test 12 testers × 14
days for new personal accounts. Nothing in v1.x depends on it.

## 11. Phases

Checkbox state is honest as of 2026-12-02 (D-24: checkboxes move in
the same commit as the work).

### Phase 0 — Setup, harness, spikes
- [x] Repo scaffolding: Gradle project (versions per D-5/D-18), single
      module, CI pipeline, `.github` templates, LICENSE (Apache-2.0)
- [x] Docs set: PLAN, DECISIONS (D-1…D-24), GLOSSARY, DATA.md, AGENTS.md
- [x] Decide: package identity (D-17), code license (Apache-2.0),
      UI language (English UI, strings externalized — D-13)
- [ ] Spike `search-spike`: FTS5 trigram over 600 dummy hymns —
      gate: < 50 ms queries on the device profile. (The production
      search path was built directly; this spike now exists to arm
      the §6.5 budgets. Run it, or retire the budgets with a
      DECISIONS entry.)
- [x] Spike `import-spike`: malformed/truncated pack input leaves old
      data working — covered by the on-device `PackImportSafetyTest`
      against the real Room + BundledSQLiteDriver path. The transactional
      importer remains the chosen design; a staging swap is not needed
      unless a future measured corpus proves otherwise. LANDED 2026-12-06
- [ ] Design tokens v1 + icon (done in code) — splash screen remains
- [ ] Owner: keystore backups exist in two places + test restore,
      recorded here with a date when done

### Phase 1A — Data pipeline (tooling)
- [x] `data-schema`: `validate_data.py` (schema + corpus checks) in CI
      on every run; hand-rolled checks, no separate JSON-schema files
- [x] `ocr-import`: `tool/ocr_import.py` (dry-run default, gap report,
      draft IDs per §4.5)
- [x] `pack-data`: pack builder + Gradle `packData`; release exclusion
      wired end to end (D-21); CI pack-freshness check

### Phase 1B — Data acquisition (the long pole; §4.4–4.5)
- [ ] Permission letters sent to all three bodies (week 1); replies
      recorded in DECISIONS.md
- [ ] `heritage-corpus`: Pathen La texts with per-text RIGHTS.md
      evidence, entered + pass-2
- [ ] `data-entry-1` / `proofread-1`: book 1 (§4.4's rule) entered and
      at 100% pass-2 — tracked per book in the data issues, counts
      reported in CHANGELOG.md data notes

### Phase 2 — Core reading (MVP shell)
- [x] `library-ui` · `number-jump` · `reader-ui` (core ACs)
- [x] `reader` line-spacing steps (1.3 / 1.5 / 1.8, default 1.5)
      beside the text-size control in Settings, applied live in
      the reader; web mirrors it. LANDED 2026-12-03
- [x] `library` home surfacing: a hymn of the day (deterministic
      date-seeded pick over the active entries, same for every user
      that day; rules in `domain/DailyHymn`, web computes the
      identical pick) and a recently-viewed row from history at the
      top of the Library. LANDED 2026-12-03
- [x] `db-import`: transactional importer + About data version +
      import-failure surfacing
- [x] `cold-start`: the settings read, pack parse and import run off
      the main thread behind a loading state (they were nested
      runBlocking calls in onCreate — a §6.5 cold-start / ANR risk
      once the corpus reached 755 hymns); the hymn UI still appears
      only after the import, and a failed pack still lands on the
      About screen instead of crashing
- [x] `lifecycle-ui`: every Android Compose StateFlow collection uses
      `collectAsStateWithLifecycle`, so inactive screens stop collecting
      while preserving the existing ViewModel state. LANDED 2026-12-05
- [ ] Completion: reader swipe / tap-edge paging — LANDED
      2026-12-02; long-press verse share — LANDED 2026-12-03
      (long-press a verse or chorus, or its TalkBack custom action,
      to share/copy just that section; text form in
      `domain/ShareText.section`). Remaining: reader clipping
      UI test (max text + 200% font scale); 600-item scroll test once
      the spike corpus exists

### Phase 3 — Search
- [x] `search-ui` · `search-rank` (tiers in `domain/`)
- [ ] Completion: real-line snippets with highlighting — LANDED
      2026-12-02; did-you-mean suggestions — LANDED 2026-12-02;
      phrase-match loosening — LANDED 2026-12-03 (when the exact
      phrase occurs nowhere, hymns containing every query word
      match instead — the web search's behaviour; it runs only on
      an empty phrase result, so the golden set's exact-top-3 rows
      are untouched, and a loosening-only row now guards it).
      Remaining: BM25/tiebreak decision (§6.4)
- [ ] `golden-search`: executable harness — LANDED 2026-12-02 (JVM
      test loads `test-data/golden-search.tsv`, query → expected
      top-3 entry keys, runs the real ranking path against a fixture
      corpus built from the committed pack, wired into CI; release
      gate ≥ 90% top-3 asserted). TSV growth to ≥ 40 queries —
      LANDED 2026-12-02 (42 rows, incl. six Aw/O variant rows backed
      by the first `normalization.json` entries, both spellings
      attested in the corpus itself: `awgin`/`ogin`, `awnem`/`onem`).
      Remaining: the set keeps growing with the corpus and
      `normalization.json`
- [x] `golden-search` on the web too: CI runs the PWA's own search
      code against the same 43 rows with the same ≥ 90% bar
      (`tool/web_search_test.mjs`, web-search job) — 43/43 against a
      generated development pack, after the gate exposed and fixed a
      tie-break drift (web now breaks tier ties by the pack's book
      order, like the app). LANDED 2026-12-03
- [x] `recent-searches`: before typing, the search screen lists the
      last 10 successful queries (a query is recorded when a result
      is opened for it, never for half-typed prefixes) — tap to
      re-run, per-item remove, clear all; stored in the settings
      DataStore, rules in `domain/RecentSearches`. LANDED 2026-12-03

### Phase 4 — Personal
- [x] `favourites` (book + number order) · `history` · `settings`
- [x] `favourites` launcher shortcuts: Search and Favourites app
      shortcuts (long-press the launcher icon) deep-link into the
      app (`kukilabu://search`, `kukilabu://favourites`, routed by
      the nav graph). LANDED 2026-12-03
- [x] `favourites` state lives in a ViewModel like the other
      screens, and list summaries load in one batched query; the
      web status filter matches Android (only `active` entries are
      listed); the OCR import tool fails loudly on an empty read
      and refuses to overwrite drafts without `--force`.
      LANDED 2026-12-03
- [ ] Completion: About per-book rights/credits — LANDED
      2026-12-02; first real instrumented tests — LANDED 2026-12-02
      (UserDb migration 2→3, on-device FTS golden queries, and a
      Library→Reader→Favourites smoke test covering favourite
      persistence; docs/HARNESS.md §1); withdrawn-hymn
      display in favourites/history — LANDED 2026-12-03 (a favourite
      or history entry whose hymn left the book data shows greyed
      with its book and number and a remove action, instead of
      vanishing; resolution rules in `domain/EntryRows`).
      Remaining: "report a lyric error" link

**MVP gate (§5.1) → v1.0.0 GitHub Release.**

### Phase 5 — Worship features (v1.1)
- [ ] `auto-scroll` · `occasions` · `update-check`
- [ ] `share-card` — plain-text share (number, title, first verse)
      plus copy-to-clipboard LANDED early, 2026-12-02; the §5.2
      image-card form remains a later decision
- [ ] `setlists` — core LANDED early, 2026-12-02 (create / rename /
      delete, add / remove entries, play-through in the reader via
      setlist prev/next; user.db v3 with Migration 2→3). Reorder
      (up/down in the detail screen) and share/import as JSON —
      LANDED 2026-12-03 (export via the share sheet, import by
      pasting; entries validated against the corpus and unknown
      ones reported, text form in `domain/SetlistShare`).
      The reader now shows the current `Setlist item N of M` position
      whenever it is opened from a setlist, so run mode has explicit
      progress context (LANDED 2026-12-06). Remaining from §5.2:
      per-item notes remain. A dedicated Android current/next advance
      surface is LANDED (2026-12-06): the pure `SetlistRun` state model
      resolves previous/current/next without falling back to book order;
      the reader shows the next hymn preview, an explicit Advance action,
      and a terminal Complete state.

### Phase 6 — Presentation and packs (v1.2)
- [ ] `presentation-mode` · `data-packs` · `tunes` (as demand and
      rights allow). The sol-fa *display* half of `tunes` LANDED
      early, 2026-12-03: the reader shows the hymn's sol-fa line
      under the title (exactly as stored; 711 of 755 hymns carry
      one), sized with the reader text scale, behind a settings
      toggle that defaults to on — Android and web alike. Tune
      audio stays v1.2

### Phase 7 — Web
- [ ] `web-pwa` (§10) — LANDED 2026-12-02 in `web-pwa/`: zero-build
      vanilla JS (library, search, reader, favourites + history,
      setlists, settings/About), service worker + manifest, the pack
      copied in by `web-pwa/sync-data.sh`, deployed by the Pages
      workflow. The web search passes all 43 golden-search TSV rows
      in a local Node run of the shipped code against a generated
      development pack. The committed `web-pwa/hymns-pack.json` is a
      separate rights-safe release artifact and may remain empty until
      a book is settled. The service worker now stages updates and shows
      an accessible consented reload notice instead of taking over the
      active page unconditionally; its static contract runs in CI via
      `tool/pwa_update_test.mjs`. Setlists landed on web
      2026-12-02 (create / rename / delete, add from the reader,
      up/down reorder, ordered play-through; localStorage,
      entry-keyed like the app). Remaining: durable IndexedDB user-state
      migration and the owner sets
      repo Settings → Pages → Source = "GitHub Actions" once, or the
      deploy has nowhere to publish — self-enabling was tried
      (configure-pages `enablement: true`, 2fc3afb) and GitHub
      rejected it ("Resource not accessible by integration": the
      workflow token cannot create a Pages site), so this step is
      owner-only

### Phase 8 — Room 3.0 migration (D-22, after v1.0)
- [ ] Migrate to Room 3.0.3: artifacts → androidx.room3, DAOs all
      suspend, callbacks/migrations → SQLiteConnection, `@Fts5`
      entity replaces the raw DDL (or a DECISIONS entry keeps the
      DDL), `@RawQuery` → RoomRawQuery
- [ ] Gates: golden-search harness green before and after; migration
      test from the committed v1/v2 schemas; full CI green

### Pre-v1.0 hardening (scheduled, not a phase)
- [x] Release guard: the release workflow packs in release mode and
      fails if the pack contains zero songs, so a tag cut before any
      book's rights are settled cannot ship an empty hymn book
      (tool/check_release_pack.py)
- [x] Backup rules: `dataExtractionRules` (plus legacy
      `fullBackupContent` for API < 31) include user.db and the
      settings DataStore and exclude hymns.db — favourites, history
      and setlists survive a phone change; the corpus re-imports from
      the bundled pack instead of riding along in a backup. LANDED
      2026-12-03
- [x] Arming tests: the reader rendered at the largest text step
      under a 200% font scale, and the Library scrolled through
      all 517 Houbungla entries — both instrumented, so the two
      known stress cases are covered before they are reported.
      LANDED 2026-12-03
- [ ] Enable R8 (D-15) + verify the release APK on the device pass
- [ ] Keystore test restore verified (Phase 0 owner item)
- [x] Accessibility pass (audit 2026-12-02): reader text-size
      buttons carry spoken labels; hymn rows on Library / Search /
      Favourites are one merged semantics node each; on the web the
      book chips are toggle buttons (no orphaned tablist role), the
      reader's favourite star has a state-dependent label, tabs carry
      `aria-current`, and view changes move focus to the new view.
      Instrumented Compose tests now use the non-deprecated v2 Android
      test rule (2026-12-06), and the reader smoke asserts spoken Back,
      Share, Add-to-setlist, and favourite actions.
      Remaining: the manual device pass with TalkBack before a
      release tag (HARNESS.md §1)

## 12. Risks and open questions

- **Data is the schedule.** §4.5's throughput math says the corpus is
  weeks of evenings even with OCR. The mitigations are structural:
  three permission doors in parallel (§4.4), a PD heritage seed that
  needs no inbox, and a v1.0 definition that follows the largest
  settled book instead of a name.
- **Rights.** Printed arrangements and translations can be owned even
  when hymns feel traditional. The `rightsStatus` gate (§4.1) keeps
  releases clean; a church body's blessing is recorded as a decision
  when it arrives, never assumed before.
- **Keystore loss = project death for installed users** (D-11). Two
  backups, one off-site, verified by a test restore before v1.0.
- **A red CI that nobody watches.** Runs #1–#8 failed in eight
  different ways while development continued; the lessons are in
  AGENTS.md and docs/HARNESS.md, and CI status is checked via the API
  after every push — a red main is treated as blocking (D-24).
- **Scope creep.** Notifications, accounts and feedback chat made the
  reference app heavier without helping anyone sing. §5.4 stands.
- Open questions: none blocking. Decided since v2: package identity
  (D-17), license (Apache-2.0), UI language (D-13), first book (the
  §4.4 rule, not a name), one app with several books (not per-book
  apps).
