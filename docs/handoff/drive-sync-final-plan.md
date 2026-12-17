# Drive sync — final plan (handoff)

The plan the owner approved on 2026-12-17 ("Options 1–4 with the ⭐
recommendations"), what changed while it was built, and where each
step stands. The decisions themselves are D-141 – D-149 in
docs/DECISIONS.md; the owner's Google Cloud checklist is
docs/DRIVE-SYNC-SETUP.md; the task list is docs/PLAN.md, Phase 5.

## Goal

A reader's favourites, setlists, own chords and per-hymn auto-scroll
times follow them to another phone through **their own Google Drive** —
no server of ours, no Firebase, nothing for us to secure or pay for.
Opt-in: without signing in the app works exactly as before, and the
backup file stays for phones without Google Play services.

## Approved options (⭐)

| # | Question | Decision |
|---|---|---|
| 1 | How to sign in | ⭐ **B — `AuthorizationClient` only** (Play services), `Prompt.SELECT_ACCOUNT`, scope `drive.appdata`; name, email and account ID from Drive's `about.get`. One picker, no Credential Manager, no ID token, no Web client, no client secret. (A — Credential Manager + AuthorizationClient — was the fallback if B's account picker proved poor on a phone.) |
| 2 | Delete cloud backup | ⭐ **B — overwrite the file with a `wipedAt` marker, sign out, revoke access.** Another phone that finds the marker stops, signs out and says the backup was deleted on another phone; it never uploads its data back. |
| 3 | What syncs | ⭐ Favourites, setlists, own chords, per-hymn auto-scroll times. **Not** history (privacy; a write per hymn opened) and **not** settings (a phone and a tablet want different looks). |
| 4 | UI | ⭐ **Settings › Account card only** (top of Settings, "Sync" group), no avatar chip elsewhere. Statuses: Synced · Syncing · Waiting for internet · Couldn't sync · Reconnect Google (plus Drive full, Update app, Deleted on another phone). Sync now; ⋮ → Sign out, Delete cloud backup, each confirmed. Signing in to another account than the last asks **Merge** or **Replace**. |

## Design as built

- **Storage.** One file, `kuki-labu-sync.json`, in the Drive app folder
  (`appDataFolder`): hidden from the reader's Drive, readable by this
  app only. The file says `app: "kuki-labu-sync"`, `format: 1`; a newer
  format is neither read nor overwritten ("Update the app to sync").
- **Merge — changed from the plan.** The plan kept `updatedAt` and
  tombstones on every row, a 180-day tombstone rule, a per-row "synced"
  flag and restore stamping. As built, each sync is a **three-way merge**
  of the phone, the Drive file and the **base** — the copy this phone
  and Drive last agreed on, saved per account in `files/sync/`. A
  removal on one phone is a removal on all; a phone away for any length
  of time cannot bring removed rows back; there are no tombstones to
  expire, no schema change for them, and a restored backup is simply
  the phone's new rows. A change only one side made wins; an edit
  outlives a removal; when both changed the same thing the later change
  wins (a setlist's name and hymns separately; hymns added on either
  side kept). A first sync (no base) removes nothing — both sides add up.
- **Clock.** The merge's "now" is Drive's own clock (the listing's
  `Date` header), and the phone's changes are stamped
  `max(now, latest stamp in the base + 1)`, so a phone with a wrong
  clock neither outvotes later changes nor loses to what it had seen.
- **Races.** Drive has no conditional write. Before uploading, the sync
  lists again and starts over if anything moved (three rounds at most).
  Two files made by two phones at once are merged into the oldest and
  the others deleted. The phone is written before the upload, so a
  failed upload loses nothing.
- **Network.** Drive REST through `HttpURLConnection` (no Drive
  library), five calls plus `about.get`; the token is asked for each
  call and never stored. Errors become statuses: 401 → refresh once,
  then Reconnect; storage full → Drive full; offline, 429, 5xx → retry
  later; newer format → Update app.
- **When it runs.** WorkManager: at sign-in and Sync now; when the
  reader leaves the app with something to send; when the app opens and
  the last sync is 15 minutes old; about once a day. Needs a
  connection; back-off from 30 s, 8 tries. Never a popup in the
  background — a token that needs the reader means Reconnect.
- **Privacy.** Only `drive.appdata` (non-sensitive: no Google
  verification). The account's name, email and ID, the last sync time
  and the base stay on the phone, out of Android backup. Policy:
  `site/privacy.html` → <https://alalkipgen.github.io/Kuki-Labu/privacy.html>,
  linked from About › Privacy policy.
- **New dependencies.** `play-services-auth` 22.0.0 (D-145),
  `work-runtime` 2.12.0 (D-147).

## Steps

The plan's S1–S6 became smaller pull requests, each stacked on the one
before (CI-checked one by one):

| Plan step | Pull request | Branch | What | State |
|---|---|---|---|---|
| S1 data | #176 | `work/sync-merge` | Sync file + three-way merge (domain, pure Kotlin) | merged |
| S1 data | #177 | `work/sync-local` | user.db v5 `setlists.syncId`; the phone's rows read/written for a sync | merged |
| S2 Drive | #178 | `work/sync-drive` | Drive app-folder REST client, typed errors | merged |
| S3 auth | #179 | `work/sync-signin` | AuthorizationClient sign-in, account store, Merge/Replace start | merged |
| S4 engine | #180 | `work/sync-engine` | One sync end to end: base, races, wiped marker, errors | merged |
| S4 engine | #181 | `work/sync-schedule` | WorkManager triggers, retries | merged |
| S5 UI | #182 | `work/sync-account-card` | Settings › Account card, dialogs | merged (Settings tests now compare rows by unclipped bounds) |
| S5 site | #183 | `work/privacy-site` (from main) | Home page + privacy policy on GitHub Pages | merged — live at <https://alalkipgen.github.io/Kuki-Labu/> |
| S5 docs | #184 | `work/sync-privacy` | About › Privacy policy, licences, setup guide, this plan | merged |
| S6 | — | — | Two-phone test on real devices, then release | **to do** |

Merged on 2026-12-17: #183 first (it only adds `site/` and its
workflow), then #176 → #184 in order, each with its checks green, as
merge commits so every pull request's tested commit landed unchanged.

### S6 — two-phone test (Test APK, both phones signed in to one test account)

1. First sign-in on phone A with favourites/setlists → Synced; phone B
   signs in → both have the union.
2. Both offline: A adds a favourite, B removes a different one and
   renames a setlist; both online → both phones end the same.
3. Remove a hymn from a setlist on A → gone on B after B opens the app.
4. Phone B's clock set a day ahead: its edits do not outvote A's later
   ones.
5. Delete cloud backup on A → B shows "deleted on another phone",
   signs out, keeps its data.
6. Sign in with a second account on A → Merge / Replace dialog; both
   choices.
7. Revoke the app in the Google account → Reconnect on the card.
8. A phone without Play services (or an emulator without them): the
   card says sync needs them; everything else works.

## Owner tasks

| Task | State |
|---|---|
| Cloud project, Drive API | ✅ done |
| Scope `drive.appdata` only | ✅ done |
| Android clients: Release + Test APK, package `com.kukilabu.app` | ✅ done |
| No Web client, no logo | ✅ |
| Settings → Pages → Source: GitHub Actions; merge #183 | ✅ done — both pages live |
| Branding: home page `https://alalkipgen.github.io/Kuki-Labu/`, privacy policy `https://alalkipgen.github.io/Kuki-Labu/privacy.html`, authorized domain `alalkipgen.github.io`; then Verify branding (Search Console, docs/DRIVE-SYNC-SETUP.md) | ⏳ owner |
| Audience: Publish app → In production | ⏳ after Branding (until then add test users) |
| Keystore: two backups of the release key and passwords | owner |
| Two-phone test (S6) | ⏳ |

## Open question

**Reset to default and per-hymn auto-scroll times** (docs/PLAN.md §10):
Reset to default clears this phone's per-hymn auto-scroll times; once
signed in, sync carries that removal to the other phones like any
removal. Keep that, or leave per-hymn times out of Reset to default?
