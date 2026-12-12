# Kuki-Labu Reference-Research Implementation Roadmap

> **Note (2026-12-12):** the PWA was discontinued (docs/DECISIONS.md, D-37). PWA recommendations below are kept as research history only.

**Date:** 2026-12-05  
**Scope:** Offline-first Kotlin Compose Android app and vanilla PWA  
**Evidence boundary:** This brief synthesizes only the eight supplied research results and their cited sources. Product observations are treated as patterns to consider; recommendations are implementation guidance for Kuki-Labu, not claims that the cited products require them.

## Executive summary

The research strongly validates Kuki-Labu's existing core direction: number-first discovery, local content, a calm and adjustable reader, entry-keyed user data, rights-aware publishing, and an explicit offline experience. The repository already has important foundations that should not be replaced: a single-module layered Android architecture, pure-Kotlin domain logic, Room plus FTS5, separate content and user databases, stable `(bookId, number)` identity, release exclusion of unsettled books, no network in v1.0, and a vanilla PWA over the same pack format.

The highest-value near-term work is therefore completion and hardening rather than broad platform expansion:

1. Finish current MVP gaps and arm existing performance/accessibility gates.
2. Make the reader, number jump, search, and setlist/run flows exceptional for low-vision, older, and congregational use.
3. Make rights/provenance inspectable per asset and preserve the existing release exclusion rule.
4. Keep Android v1.0 fully offline; defer sync, downloadable packs, and update checks to separately reviewed features.
5. Upgrade the PWA's durable user state and service-worker update behavior before treating it as a dependable offline product.
6. Deliver each change as a small feature branch/PR with tests and the relevant `PLAN.md` checkbox updated in the same commit.

---

## 1. Patterns worth adopting

### 1.1 Number-first, multi-index discovery

The songbook research shows that complete numerical indexes, immediate number keypad entry, title/first-line/lyric search, topical and Scripture indexes, and author/composer metadata are complementary—not competing—entry points. Search research adds a global search field, lyric-fragment matching, relevant-first ranking, conservative typo tolerance, highlighted match context, and differentiated empty/offline/error states.

**Kuki-Labu adoption:**

- Keep number jump as the primary offline action. Support the existing bare-number and book-code-plus-number path, with a keypad that is usable one-handed and with large text.
- Keep title, first line, lyric line, writer, and metadata searchable through one clearly scoped search entry point.
- Rank exact number first, then title/first line, then lyric and metadata matches. Do not apply fuzzy matching to short numbers or ambiguous short terms.
- Preserve the existing normalization map as data, not invented code rules; add a golden-search case with every normalization change.
- Add topical/Scripture/author/tune browsing only when the corpus has reliable metadata. Do not invent missing metadata to make an index look complete.
- Show the reason for a result match and keep snippets rights-safe. If a lyric snippet cannot be displayed under the asset's rights, show metadata and a match label instead.

This aligns with the current `NumberJump`, FTS5 trigram index, pure-Kotlin ranking, golden-search harness, and stable entry identity.

### 1.2 Local-first content and explicit prepared offline state

The references consistently favor downloadable/local libraries, local indexes, cached recent content, and offline reading. The worship-planning evidence is especially useful: offline is a prepared-cache state with visible last-sync/completeness information, not a silent promise that every online action works.

**Kuki-Labu adoption:**

- Treat Room/local pack data as the source for every user-visible v1.0 reading/search operation.
- Keep content replacement transactional and separate from favourites, history, and setlists.
- Surface data version, import status, and failure recovery in About/settings.
- In future data-pack work, show pack size, version, checksum/integrity status, import progress, pause/resume/delete, and the last known good pack.
- In setlists/presentation work, distinguish “prepared and complete offline” from “partially cached” and label unavailable online-only actions.

Do not add network code to v1.0. The research supports future signed packs and sync, but the repository rule explicitly reserves those for separately reviewed features.

### 1.3 Canonical content separated from use-context data

The songbook, Bible-reading, and worship-setlist references all separate source content from user choices: works/texts/tunes versus edition/instance, notes/highlights versus the underlying text, and canonical songs versus a service's key/order/transition/local note.

**Kuki-Labu adoption:**

- Retain the current Work/Text/Entry model. `(bookId, number)` remains the navigation and user-data identity.
- Keep future arrangements, keys, capo, transitions, display choices, service notes, and setlist position in service-instance/user tables; never mutate canonical song JSON for a local service choice.
- Model future annotations separately from content, anchored to stable entry/text coordinates. Keep notes private by default.
- Preserve withdrawn IDs and show withdrawn entries as greyed/removable rather than silently deleting user references.

### 1.4 Calm, adjustable, semantic reading

The reading references recommend persistent font/spacing preferences, dark/high-contrast modes, reflow, screen-reader semantics, adjustable margins and alignment, verse highlighting, TTS/read-aloud paths, and clear offline voice behavior. WCAG 2.2 and Android guidance add 200% text resizing, non-color status communication, programmatic name/role/state/value, and practical 48dp targets.

**Kuki-Labu adoption:**

- Preserve the existing reader scale, line-spacing, light/dark/sepia themes, keep-screen-on option, and bundled Noto Sans direction.
- Ensure the largest reader step plus system 200% scaling has no clipping, overlap, or loss of controls.
- Give verses, choruses, headings, and navigation controls semantic labels and predictable focus order.
- Provide tappable/keyboard/screen-reader alternatives for swipe, drag, long-press, and any future presentation gesture.
- Use non-color cues for favourites, sync/import status, withdrawn content, and rights status.
- Treat TTS as a later, rights- and platform-reviewed feature; separate text extraction, playback, position, and offline fallback rather than coupling them to the reader.

### 1.5 Service planning with distinct edit and run modes

Planning Center, WorshipTools, and ProPresenter evidence supports typed ordered items, drag/reorder, templates or duplication, arrangements, source attribution, permission scopes, audit/recovery, and a low-distraction run mode with current/next items.

**Kuki-Labu adoption:**

- Keep the existing setlist core and entry-keyed ordering.
- Complete per-item notes, then add a distinct rehearsal/edit mode and low-distraction run mode with current/next and explicit advance controls.
- Add duplicate-whole-plan and selected-item insertion only after preview, duplicate detection, source attribution, and conflict choices are defined.
- Prefer keyboard/up-down move controls alongside drag; do not make drag the only reorder mechanism.
- Keep plans private by default. Any public sharing must be explicit, revocable, rights-aware, and minimal in personal data.
- If collaboration is added, begin with narrow capabilities rather than an undifferentiated editor role; audit create/edit/delete and provide bounded restore.

### 1.6 Rights and provenance as product data

The rights research is a central implementation requirement, not merely documentation. Religious content is not automatically free to reproduce. Creative Commons recommends Title, Author, Source, License, and modification disclosure; Wikimedia requires verifiable source/creator/license information; Europeana distinguishes metadata rights from object rights; W3C PROV provides a model for entities, activities, agents, derivations, generation, attribution, invalidation, and time.

**Kuki-Labu adoption:**

- Keep per-book and per-text rights status and the release rule that only `permission` and `public-domain` content ships.
- Expand the internal rights record over time to include canonical license URI, creator/rights holder, primary source, attribution text, modification/derivation note, evidence reference, review state, reviewer/time, territory/term where applicable, takedown contact/status, and immutable content/version hash.
- Show an inspectable About/rights panel for each released book and, where needed, each asset.
- Treat third-party or uncertain content as held for human review, not automatically publishable.
- Add stable-ID takedown, temporary limitation, correction/withdrawal, appeal, cache invalidation, neutral tombstone, and audit-history procedures before public data-pack distribution.
- Never copy or extract protected text from another app. This repository's existing acquisition rules remain authoritative.

### 1.7 Conservative, privacy-respecting personalization

The reading and search references support local recent history, bookmarks, highlights, notes, and resume position, but also emphasize privacy, clear retention controls, private-by-default notes, and no profiling from accessibility searches.

**Kuki-Labu adoption:**

- Keep recent search history local, deletable item-by-item, and clearable as a whole.
- Keep history/favourites/setlists local and resilient to content-pack replacement.
- Add notes/highlights only as explicit user actions with clear delete/export/restore behavior.
- Do not add accounts, ads, analytics, raw-query syncing, or accessibility-needs profiling; these remain consistent with the project non-goals.

---

## 2. Patterns to avoid

1. **Treating religious or printed content as automatically free.** The supplied rights research explicitly rejects this. A source being online, old, or religious is not sufficient evidence for reproduction rights.
2. **Copying content from another app.** This directly violates the repository's data rule and the project acquisition policy.
3. **Mutating canonical song data for a service instance.** Keys, order, capo, transitions, notes, and display choices belong to a setlist/service record, not the source hymn.
4. **Using a bare text ID for navigation or user data.** The same text may occur in multiple books; use `(bookId, number)`.
5. **Making fuzzy search the default for short numbers.** It can produce surprising or dangerous hymn-number matches. Exact number lookup must win.
6. **Showing normalized or unlicensed lyric text as a search snippet.** Match context must be rights-safe and should not leak protected text.
7. **Treating a cache as a durable mutation store.** MDN/web.dev distinguish cache resources from durable records and outbox operations. Future PWA mutations need IndexedDB or an equivalently reviewed durable store.
8. **Forcing service-worker takeover with `skipWaiting()` by default.** It can interrupt active forms or queued operations. Stage updates and ask for consent when safe.
9. **Assuming offline means every feature works.** Imports, streaming, sync, and other online-only operations need visible states and recovery actions.
10. **Making gestures the only control.** Swipe, drag, long-press, and custom gestures require visible/tappable, keyboard, and accessibility-action alternatives.
11. **Relying on color alone.** Rights, sync, errors, selection, and withdrawn states need text/icon/semantic cues as well.
12. **Adding sync or accounts before local correctness.** The research recommends conflict-safe queues and preservation of edits; these are not a shortcut around a sound local model.
13. **Adding a large dependency or multi-module split without a decision.** The current architecture is intentionally a small single module; new dependencies require a `DECISIONS.md` entry.
14. **Shipping a feature without its gate and plan update.** A green compile is insufficient. Tests, performance/accessibility checks, data validation, rights checks, and the corresponding `PLAN.md` checkbox must land together.

---

## 3. Prioritized Android architecture changes

Priority labels: **P0** = before v1.0; **P1** = next feature wave; **P2** = only when demand and rights justify it.

### P0-A — Complete and formalize the current layered boundary

Keep one module and the existing package shape. Enforce the following mechanically where practical:

- `domain/` remains pure Kotlin with normalization, number parsing, ranking, setlist ordering, and share-text rules unit-tested on the JVM.
- UI talks only to `HymnRepository`/settings abstractions, never Room or DAOs.
- ViewModels expose immutable typed `StateFlow<ScreenUiState>` with private mutable backing state.
- Compose collects state lifecycle-safely; do not read `.value` in composition.
- Entry-keyed navigation and user records remain `(bookId, number)`.

**Tests/gate:** architecture grep/checks, domain unit tests, Compose smoke tests, and current CI command `./gradlew lint test assembleDebug`.

### P0-B — Make the local source of truth and failure contract explicit

Document and test the existing split: bundled pack → transactional importer → `hymns.db`; user data in separate `user.db`; settings in DataStore. The importer must leave the last good content intact on malformed/truncated input, and a failed import must be visible without bricking startup.

Add or finish:

- import corruption tests;
- process recreation tests for settings and user data;
- Room schema/migration artifact checks;
- explicit last-known-good/data-version state;
- no silent deletion of user records when content changes.

Do not replace the current model with a network-first repository.

### P0-C — Finish search as a pure, rights-aware pipeline

Retain exact number jump, normalization, FTS5 candidates, pure-Kotlin ranking, golden top-3 gate, and the existing web parity harness. Resolve the remaining BM25/tiebreak question using golden-set evidence rather than preference. Ensure snippets use the real lyric line with highlighting only where the rights policy permits; otherwise return metadata-only match context.

**Tests/gate:** golden-search ≥90% top-3 on Android and web; short-number non-fuzzy cases; empty/no-result/offline/service-error state coverage; rights-safe snippet tests.

### P1-A — Add a future annotation model without coupling it to content

When notes/highlights/bookmarks are requested, add separate user records anchored to stable work/edition/book/chapter/verse or hymn-entry coordinates as applicable. Keep private-by-default storage, deletion, export/restore, and migration rules explicit. Do not introduce sync at the same time as the first local annotation feature.

### P1-B — Strengthen setlist/service architecture

Complete per-item notes and define a typed service-item model with deterministic position, optional arrangement/key/capo/transition, notes, attachments metadata, and duration. Keep edit/rehearsal and run modes separate at the ViewModel/UI-state level. Add duplication and selected-item insertion only after import preview, duplicate detection, and conflict choices are specified.

### P1-C — Prepare, but do not activate, sync boundaries

If sync becomes a justified feature, define an idempotent outbox, retry/backoff metadata, conflict rules per entity, visible status, and preservation of both edits on conflict. Use stable IDs and content hashes. Treat cloud sync as a separate branch and decision; it must not weaken the current offline-only v1.0 contract.

### P2-A — Signed downloadable packs and rights ledger

For post-v1.0 data packs, add a signed manifest containing data version, pack version, checksums, attribution/license/provenance summary, rights refresh/takedown metadata, and supported app/schema versions. Verify before import; retain the prior good pack; make rollback explicit. This is the point to add richer per-asset rights records and takedown/cache invalidation.

### P2-B — Performance and memory instrumentation

Create release-like Macrobenchmark scenarios using the real device profile: cold start, 600+ item library scroll, number jump, search, reader at maximum scale, setlist navigation, and import. Track the existing budgets for startup, search, import, APK size, and 60fps reading. Inspect memory under navigation and low-RAM pressure; avoid retained contexts, unbounded lists, oversized bitmaps, and long-lived collectors.

Room 3.0 remains its own gated migration phase. Do not combine it with unrelated model or UX work.

---

## 4. Prioritized UI/UX changes

### P0 — Make the existing MVP excellent for congregational use

1. **Number keypad and jump:** place number lookup prominently; keep it reachable within one hand, accept book-code-plus-number, show clear invalid/gap states, and open a hymn within the existing ≤3-tap/typed-number goal.
2. **Reader legibility:** retain 16–34sp steps, line-height controls, themes, and keep-screen-on. Verify 200% system scaling, long Thadou lines, apostrophes, chorus repetition, and small screens.
3. **Reader semantics:** expose stanza/chorus structure, merged hymn-row semantics, meaningful labels, focus order, current/next controls, and TalkBack actions for section sharing.
4. **Search states:** distinguish empty query, recent searches, no results, offline/local-only results, and failure. Preserve focus and announce result changes. Keep recent searches locally deletable.
5. **Status without color:** use text and icons for favourites, active/withdrawn content, import freshness, errors, and rights states.
6. **External controls:** ensure swipe/tap-edge paging has buttons and accessibility actions; do not require a gesture to move between hymns.

### P1 — Worship and study workflows

- Add a low-distraction setlist run mode with current and next hymn, explicit advance/previous, and an obvious exit.
- Add keyboard/up-down reorder controls in addition to drag.
- Add per-item notes with private-by-default copy and clear deletion.
- Add optional topic/Scripture/author/tune browse surfaces only as metadata quality permits.
- Add a presentation mode only after the reader semantics and second-screen/offline behavior are specified.

### P2 — Optional reading enhancements

- TTS/read-aloud with a clearly documented offline path and fallback voice behavior.
- Verse/section highlighting with stable anchors and rights-aware sharing.
- Comparison/study panels only if they do not disturb the calm reader; keep them optional rather than the default reading surface.

### Accessibility release bar

Use WCAG/Android evidence as a practical floor: normal-text contrast 4.5:1, large-text contrast 3:1, 200% resizing without loss of content/functionality, non-color communication, programmatic name/role/state/value, and practical 48dp touch/focus targets. Test TalkBack and Switch Access manually on release candidates, plus automated Compose semantic/accessibility checks. Include Burmese/Thadou text lengths and mixed-script search in test data. Do not collect or infer accessibility needs from search behavior.

---

## 5. PWA/offline and release/data-policy changes

### 5.1 PWA architecture priorities

**P0 — Preserve parity and make current offline behavior honest.**

- Continue using the same packed hymn data and normalization contract as Android.
- Keep a versioned app-shell cache separate from content and user records.
- Add a custom offline route/page, non-blocking offline indicator, last-sync/data-version display, and accessible update/error announcements.
- Test cold offline start, direct navigation to an uncached route, reload during degraded connectivity, and stale/failed pack behavior.

**P1 — Move durable mutable state out of `localStorage`.**

The supplied PWA research distinguishes Cache Storage from durable records and recommends IndexedDB or a reviewed local-first database for drafts, outbox entries, sync metadata, and user state. Migrate favourites, history, setlists, recent searches, and future notes to a versioned IndexedDB schema with transactional migrations, export/reset recovery, and quota-failure handling. Keep the zero-build vanilla approach unless a dependency decision says otherwise.

**P1 — Safe service-worker updates.**

Use immutable build-named caches, allow-listed cleanup during `activate`, atomic shell installation, and a user-visible “new version ready” notice. Avoid forced `skipWaiting()` while unsaved forms or queued operations may exist; reload only with user consent and no unsaved work.

**P2 — Offline mutations and sync, if ever approved.**

Use a durable outbox with idempotency keys, retry/backoff, conflict rules, visible status, and manual retry. Do not treat a cached POST or failed fetch as a durable write. Any server replication must be a separate feature with privacy, retention, and rights decisions.

### 5.2 Release and content policy

- Keep the GitHub-first release flow: signed APK, settled books only, SHA-256, pack validation, and owner device pass.
- Maintain independent app semver and hymn `dataVersion` and show both in About.
- Preserve exclusion of `unsettled` books; never turn uncertain rights into a release blocker for all other settled books, and never silently include them.
- Make rights/credits inspectable in Android and PWA About surfaces. Include attribution, source/evidence reference, license or rights status, modification/derivation note, and takedown contact/status where relevant.
- Add a release preflight that checks rights basis, attribution, provenance/hash, proofread state, supported export/share mode, and stale/takedown status.
- For future public sharing, default plans and personal data to private, make links opt-in/revocable, minimize exported personal data, and preserve required attribution.
- Keep no ads, no account requirement, no tracking, and no unrelated profiling. Any future telemetry must be minimal, documented, and privacy-reviewed.
- Keep APK backup behavior: user.db and settings are user data; hymns.db can be rebuilt from the pack. Provide export/restore for future annotations and setlists.

---

## 6. Test and quality gates

A feature is not complete when it compiles. Each branch must add or update the smallest relevant gate and update `PLAN.md` in the same commit.

### 6.1 Data and rights gates

- `python3 tool/validate_data.py` passes.
- Pack is regenerated and fresh; release pack contains only permitted settled content and is not empty.
- Every included text has stable ID, valid entry identity, required source/proofread fields, and honest status.
- Public-domain/permission evidence is reviewable; attribution and modification information are present where applicable.
- Withdrawn content preserves identity and user-reference behavior.
- Rights-safe snippet/share/export tests prevent unauthorized text paths.

### 6.2 Domain/search gates

- JVM tests cover number parsing, normalization, ranking tiers, conservative short-query behavior, setlist ordering, recent-search rules, and share-text sections.
- Android and PWA use the same golden-search TSV and meet the existing ≥90% top-3 bar.
- Search tests cover title, first line, lyric fragment, writer/metadata, variant spellings, duplicates across books, empty results, and metadata-only rights states.

### 6.3 Android storage and lifecycle gates

- Room schema artifacts and migrations are tested, including process recreation and the 2→3 user migration.
- Corrupt/truncated pack import leaves the previous good content available.
- User database survives content replacement and data-version changes.
- UI never reaches Room directly; domain remains Android-free; StateFlows are collected lifecycle-safely.
- Compose tests assert semantics, labels, roles, traversal, state announcements, and target sizes where supported.

### 6.4 Accessibility and device gates

- Manual TalkBack and Switch Access pass on a release candidate.
- Reader at max text plus 200% scale has no clipping/overlap and retains functionality.
- Contrast meets the documented thresholds; status is not color-only; keyboard/focus order is predictable.
- Test at least the planned Android 7–10/1–3GB-RAM profile or representative lower-end devices, in airplane mode, bright/dim rooms, one-handed use, and with long Thadou/mixed-script strings.
- PWA tests semantic controls, live announcements, focus after route/view changes, install guidance (including iOS Share → Add to Home Screen), and offline fallback.

### 6.5 Performance and reliability gates

- Arm and record cold start <1.5s, search <50ms on the planned 600-hymn profile, first import <3s, APK <15MB, and 60fps reader/auto-scroll where that feature exists.
- Run release-like Macrobenchmarks with minification/R8 when the hardening branch enables it.
- Exercise low-memory navigation, repeated reader open/close, large library scroll, import, and service-worker cache churn.
- Test quota failures, failed downloads, stale cache, reload during writes, multi-tab edits, update prompts, and expired sessions for the PWA.
- Verify no silent overwrite in any future sync path; conflicts remain visible and recoverable.

### 6.6 Release gate

The release workflow must validate, unit test, assemble the signed release with `-PreleasePack`, verify hashes, and produce release notes. The owner device pass must include cold start, number jump, search, reader, favourites/history, setlist if shipped, rights/About, airplane mode, TalkBack, maximum text, and an upgrade/import failure scenario. A failed gate keeps the feature off and records the failure rather than being waved through.

---

## 7. Phased plan respecting small branches and tests

The repository rule is one task = one `work/<feature-name>` branch = one PR, approximately 400 changed lines maximum. Every task lands with tests, the corresponding `PLAN.md` checkbox/status update, and `./gradlew lint test assembleDebug` (or an explicit CI-only note when local Gradle is unavailable). Do not combine Room migration, new sync, and UI redesign in one branch.

### Phase A — Close the current MVP and arm existing gates (P0)

**Branches, in order:**

1. `work/import-corruption-gate` — malformed/truncated pack tests; verify last-good data and surfaced failure. Update Phase 0/2 status and harness.
2. `work/search-rights-safe-snippets` — real-line highlighting, metadata-only fallback, and remaining ranking decision backed by golden cases. Update Phase 3.
3. `work/reader-accessibility-gate` — max text + 200% scale, semantic assertions, TalkBack/Switch Access checklist, and any missing controls/strings. Update hardening/Phase 2.
4. `work/performance-spike-gates` — 600-item scroll/search/import/startup measurements on representative devices; record budgets honestly. Update Phase 0/harness.
5. `work/about-rights-error-link` — finish rights/credits and report-error path without adding network to v1.0. Update Phase 4.
6. `work/release-hardening` — R8, signed release verification, keystore restore checklist, release-pack and device-pass evidence. Update pre-v1.0 checklist.

**Exit:** current MVP gate passes, settled book is 100% pass-2, Android/PWA golden search remains green, and the release candidate survives offline/accessibility/device checks.

### Phase B — Harden the PWA without changing product scope (P1)

1. `work/pwa-offline-states` — offline route, status announcements, last-sync/data-version, and cold-offline tests.
2. `work/pwa-cache-update-safety` — immutable caches, allow-listed cleanup, staged update notice, consented reload, and worker lifecycle tests.
3. `work/pwa-indexeddb-user-state` — versioned IndexedDB migration for current favourites/history/setlists/recent searches, export/reset, quota failure tests. Keep the same user-visible behavior.
4. `work/pwa-parity-gates` — run the shared golden set and accessibility checks in CI; document iOS installation guidance.

**Exit:** PWA user state is durable and recoverable; shell/content caching is separate; updates do not discard active work.

### Phase C — Improve worship workflows (P1)

1. `work/setlist-item-notes` — local notes, migrations, private-by-default UI, and tests.
2. `work/setlist-run-mode` — current/next, explicit advance, focus/semantics, and offline prepared-cache messaging.
3. `work/setlist-keyboard-reorder` — non-drag reorder controls and domain tests.
4. `work/setlist-duplicate-preview` — whole-plan duplication/selected insertion with duplicate detection and preview; no sync.

**Exit:** setlists are usable in rehearsal and service modes, with deterministic local behavior and accessible reorder/run controls.

### Phase D — Optional study features (P1/P2, demand-driven)

1. `work/local-annotations` — bookmarks/highlights/notes anchored to stable entries, export/restore, deletion and migration tests.
2. `work/reader-toc-and-topics` — only if metadata supports it; add browse/index tests and no invented metadata.
3. `work/tts-offline-path` — only after rights and platform behavior are specified; test online/offline voice states separately.

Do not add cloud sync in this phase unless a separate product decision explicitly authorizes it.

### Phase E — Networked packs/sync only after a new decision (P2)

1. `work/rights-ledger-v2` — richer rights/provenance records, reviewer workflow, takedown states, and release preflight.
2. `work/signed-data-packs` — manifest signatures/checksums, explicit download/delete/rollback, last-good-pack preservation, and security tests.
3. `work/offline-outbox` — only for an approved mutable server feature; idempotency, retries, conflicts, visible status, and preservation tests.
4. `work/update-check` — optional, off by default, separately reviewed network permission and privacy disclosure.

Each branch must update `DECISIONS.md` when it adds a dependency, network permission, schema contract, rights behavior, or release-security assumption.

### Phase F — Room 3.0 as an isolated migration

Keep the existing planned Room 3.0 phase separate. Establish before/after golden-search parity, migration tests from committed schemas, full CI, and device verification. No unrelated UI, pack, sync, or rights redesign belongs in this branch.

---

## Evidence map

This roadmap uses the supplied research results as follows:

- **01-songbooks:** number lookup, multi-index discovery, reader controls, offline packs, canonical content separation, provenance and rights.
- **02-bible-reading:** versioned local bundles, annotations, resume/history, typography, TTS/offline behavior, export/restore, rights-aware extraction.
- **03-worship-setlists:** typed ordered service items, edit/run modes, duplication/import, scoped permissions, audit/recovery, prepared offline cache.
- **04-accessibility:** WCAG thresholds, scaling, practical targets, semantics, gesture alternatives, TTS separation, accessibility metadata, privacy and release gates.
- **05-offline-pwa:** service-worker lifecycle, cache/data separation, safe updates, IndexedDB/outbox, resource-specific strategies, installability and failure testing.
- **06-search-ux:** global search, lyric fragments, ranking, conservative fuzziness, snippets, privacy, accessibility, provenance.
- **07-content-rights:** TASL attribution, license/source verification, metadata-versus-object rights, PROV-style provenance, takedown and release governance.
- **08-android-quality:** layered architecture, repository boundaries, lifecycle-safe StateFlow, Room local cache, Compose accessibility tests, Macrobenchmark, memory and release-build quality.

## Targeted evidence refresh — 2026-12-06

A follow-up check of official guidance reinforces the next implementation order. Android Compose recommends reserving at least 48dp for interactive controls and notes that Material components provide this behavior only when they are actually interactive; custom icon actions should therefore be tested for layout size and semantics rather than relying on visual appearance alone. See [Android Compose accessibility API defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults).

For the PWA, the update guidance says not to block initial rendering on update checks, to keep stale-while-revalidate for resources where immediate freshness is not essential, and to tell users when a new worker is waiting so reload can happen at a safe time. It also warns that unconditional `skipWaiting()` can make an old page mix with a new worker. See [web.dev PWA updates](https://web.dev/learn/pwa/update).

WCAG 2.2 AA defines a 24 by 24 CSS-pixel minimum target-size criterion with spacing and equivalent-control exceptions, while larger targets remain better for dexterity and mobile use. Kuki-Labu should keep Android's 48dp interactive target direction and audit PWA controls against at least the 24px minimum, with 44px as the stronger goal for important actions. See [W3C Target Size Minimum](https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html).

These findings prioritize three follow-up slices: explicit Compose target-size/semantics tests, a consented PWA staged-update notice instead of unconditional live takeover, and a setlist run mode with large current/next/advance controls that also works through keyboard and screen-reader actions.

The original evidence boundary remains unchanged for the prior sections; this addendum records only the three official sources above.
