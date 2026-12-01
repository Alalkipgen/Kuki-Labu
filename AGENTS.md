# AGENTS.md — hard rules for work in this repo

Read docs/PLAN.md for the plan and docs/GLOSSARY.md for feature names.

## Data rules (never break)
1. Lyrics enter the repo only from: (a) the owner's own transcription
   from printed books he owns, (b) contributions submitted for this
   project, (c) public-domain sources. Never extracted or copied from
   another app, in any form, under any filename.
2. A book whose rightsStatus is not "permission" or "public-domain" is
   never bundled in a release build. The release variant enforces this
   via pack-data; do not bypass it.
3. Hymn IDs are stable forever: never reused, never renumbered. A
   withdrawn hymn keeps its ID with "status": "withdrawn".
4. Data is plain JSON in data/ — no binary blobs, no encryption.

## Workflow
- One task = one branch (work/<feature-name>) = one PR; ~400 changed
  lines max. Restate the task, files, and plan section before coding.
- Ambiguities go to PLAN.md Open Questions. Never guess silently.
- Commit format: phase<n>(<area>): <summary>.
- Every task lands with tests, updates PLAN.md checkboxes in the same
  PR, and passes ./gradlew lint test assembleDebug locally first.

## Code rules
- domain/ is pure Kotlin: no Android imports, no I/O. All business rules
  (normalization, ranking, list logic) live there and are unit-tested.
- UI never touches Room directly; HymnRepository is the only door.
- No new third-party dependency without a DECISIONS.md entry.
- No network code in v1.0 (update-check and data-packs are later,
  separately reviewed features).
- Feature names in code, comments and docs — no work-label IDs
  (docs/GLOSSARY.md). Decision numbers appear only in DECISIONS.md.
