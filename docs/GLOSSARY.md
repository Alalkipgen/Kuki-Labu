# Glossary — feature names

Use these names in code, comments, commit messages and docs. Do not invent
work-label IDs (no "P1-3", no "TASK-7"). Decision numbers (D-n) live only
in docs/DECISIONS.md and the PLAN.md decision table.

| Feature name | What it is |
|--------------|------------|
| library | Book picker + hymn list (number / A–Z) |
| number-jump | Type a number (or "HB 145" in search) → hymn opens directly |
| reader | Hymn page: verses, chorus, text size, themes, keep-awake |
| search | One box over number/title/first line/lyric line/writer, ranked |
| favourites | Starred hymns |
| history | Last 100 viewed hymns |
| settings | Theme, text size, keep-awake, About (versions, rights) |
| auto-scroll | Reader auto-scroll with speed control (v1.1) |
| setlists | Named worship lists, reorder, share/import JSON (v1.1) |
| share-card | Hymn rendered as a shareable image (v1.1) |
| occasions | Browse by topic tags (v1.1) |
| update-check | Optional GitHub version check (v1.1) |
| drive-sync | Opt-in Sign in with Google: favourites, setlists, own chords and per-hymn auto-scroll times shared through the reader's Google Drive app folder; no server |
| presentation-mode | Fullscreen projection view (v1.2) |
| data-packs | Hymn updates: Settings › Hymn updates downloads a newer sealed pack from the public Kuki-Labu-hymns releases, checked against a signed manifest (`data/update/HymnDataUpdater`, docs/DATA.md) |
| tunes | Solfa display + contributed tune audio (v1.2) |
| web-pwa | Former static web version sharing the same data (Phase 7); discontinued and removed (D-37) |
| pack-data | Build step packing the data root's data/ into hymns-pack.json |
| sealed-pack | The pack as an app carries it: hymns-pack.klp, AES-GCM sealed with the variant's pack key (tool/PackSeal.java, docs/DATA.md) |
| publish-pack | Builds one hymn update's release assets — manifest.json, its signature, the sealed pack (tool/publish_pack.py, run by Kuki-Labu-hymns' publish workflow) |
| ocr-import | OCR text → draft song files tool (dry-run by default) |
| validate-data | Corpus validation gate (CI) |
| golden-search | Fixed query→expected-results test set for search |
| heritage-corpus | Public-domain Pathen La texts with per-text RIGHTS.md evidence (Phase 1B) |
| room3-migration | The gated Room 3.0 upgrade (Phase 8) |
| entry | One hymn text placed in one book at one number; (bookId, number) is its key |
