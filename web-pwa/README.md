# Kuki-Labu web version (PWA)

Phase 7 `web-pwa` (docs/PLAN.md §10): the plain-web version for iPhone
users and desktop, sharing the Android app's hymn data. Zero-build
vanilla HTML/CSS/JS — no bundler, no dependencies; GitHub Pages serves
this directory as-is.

## Files

- `index.html` / `styles.css` / `app.js` — the app. Library (books →
  hymns by number, A–Z toggle, number-jump dialog), full-text search
  (same normalization and ranking tiers as the Android domain layer,
  matched line highlighted), reader (verses + labelled chorus,
  prev/next stepping over numbering gaps, the six DESIGN.md text
  sizes), favourites + history (localStorage, entry-keyed by
  book + number), setlists (under Library, like the Android app:
  create / rename / delete, add the open hymn from the reader,
  reorder with up/down buttons, and Play steps the reader through
  the list in order — localStorage, same entry keys), settings
  (Light / Dark / Sepia tokens from docs/DESIGN.md) and an About
  section with the data version and per-book rights.
- `hymns-pack.json` — the public, release-scoped pack (settled and
  proofread books only; empty until a book is settled). Refresh it with
  `sh web-pwa/sync-data.sh`. Pages regenerates it on deploy.
- `sw.js` — service worker: app shell cache-first, hymn pack
  stale-while-revalidate, so the book opens fully offline.
- `manifest.webmanifest` + `icons/` — installable PWA metadata
  (name and theme from docs/DESIGN.md). iOS has no install prompt, so
  the library screen teaches Share → Add to Home Screen once;
  `navigator.storage.persist()` is requested on first run.

## Not in this version

- Golden-search parity in CI: the search mirrors the Android ranking
  and passes the golden-search TSV queries when run locally, but no CI
  job exercises the web search yet (docs/PLAN.md Phase 7 stays honest
  about this).

## Publishing

`.github/workflows/pages.yml` deploys this directory to GitHub Pages
on every push to main that touches it. One owner step is required
once: repo **Settings → Pages → Source = "GitHub Actions"**.
Self-enabling was tried (configure-pages `enablement: true`) and
GitHub rejected it — "Resource not accessible by integration", the
workflow token cannot create a Pages site — so this step is
owner-only. Once the owner flips it, the next push deploys.

## Deployment status

GitHub Pages was enabled by the owner on 2026-12-02 (Settings → Pages →
Source: GitHub Actions, build type: workflow). This note also serves as
the push that triggers the first real deploy of the site.
