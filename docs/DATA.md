# Data guide — hymn JSON

## Where the data lives
The hymn texts are private: their rights are not settled, so they are not
in the public app repository.

| Repository | Visibility | Holds |
|---|---|---|
| `Alalkipgen/Kuki-Labu` | public | the app, the tools, `fixtures/` (synthetic corpus) |
| `Alalkipgen/Kuki-Labu-Data` | private | `data/` (layout below) and `test-data/golden-search.tsv` |
| `Alalkipgen/Kuki-Labu-Test-Builds` | private | the newest test APK (branch `latest`) |
| `Alalkipgen/Kuki-Labu-hymns` | public | hymn updates: signed manifests and sealed packs as release assets |

Every tool and the Gradle build read a **data root** — a directory with
`data/` and `test-data/golden-search.tsv` — found by `tool/data_root.py`
(Gradle mirrors it), first match wins:

1. `--data-root PATH` or the `KUKI_DATA_ROOT` environment variable;
2. `private-data/`: a gitignored clone of Kuki-Labu-Data
   (`git clone https://github.com/Alalkipgen/Kuki-Labu-Data.git private-data`);
3. `fixtures/`: the synthetic corpus from `tool/make_fixture.py` — the
   real books' ids, titles, hymn counts and song ids with made-up verses,
   and a matching golden-search set. Its manifest says `"fixture": true`.

Pull requests, forks and `ci.yml` use the fixture, so no secret is needed
and no hymn text reaches a public log or artifact. `test-apk.yml` and
`release.yml` check out Kuki-Labu-Data with a read-only deploy key
(secret `DATA_DEPLOY_KEY`). Gradle refuses the fixture for a test APK or
a versioned release, and `tool/pack_data.py --require-real` does the same
for packs that leave CI. Kuki-Labu-Data's own workflow validates the real
corpus on every push.

## Sealed packs
An APK never carries the pack as plain JSON. The Gradle
`pack<Variant>Hymns` task runs `tool/pack_data.py`, then
`tool/PackSeal.java` seals the result into `hymns-pack.klp` (format 2)
beside the plain sidecar `hymns-pack.meta.json`. The plain pack stays in
`app/build/generated/hymnpack-plain/<variant>/` for JVM tests and CI
checks only.

Format: magic `KLP2`, big-endian uint16 header length, the header
(`{"format":2,"keyId":…,"dataVersion":…,"contentHash":…,"packMode":…}`),
a 12-byte nonce, then AES-256-GCM of the gzipped pack JSON with
everything before the nonce as additional data — neither header nor
content can change without the key. The app reads it in
`data/pack/PackCipher.kt` and refuses a pack sealed for another key id.

| Key id | Built into | Pack key | Update channel |
|---|---|---|---|
| `dev-1` | debug and local release builds | `tool/keys/dev-pack.key` (public) | none |
| `test-1` | test APKs (`test-apk.yml`) | secret `TEST_PACK_KEY_B64` | staging |
| `prod-1` | releases (`release.yml`) | secret `PROD_PACK_KEY_B64` (`release` environment) | production |
| `web-1` | the iPhone web edition (Kuki-Labu-IOS) | secret `WEB_PACK_KEY_B64` (Kuki-Labu-IOS `web` environment) | web |

A versioned release (`-PappVersionName`) refuses to build without the
production key, and a test APK without the test key.

What this protects: the pack key ships inside the app, bound to its
signing certificate (D-195). The APK holds only `key XOR mask`, where
`mask = HKDF-SHA256(SHA-256(signing certificate))`; the app reads its own
certificate at runtime and recombines the key in a small native library,
`libkukipackkey.so` (pure C, D-196). In a release the masked bytes and
the derivation live only in that library — not in the dex — and without
it the pack stays shut; `tool/check_key_placement.py` checks every
release and test APK. Debug builds also keep them in `PackKeys` for JVM
tests. A clone
re-signed with another certificate derives a wrong key and cannot open
the pack. This is obfuscation, not secrecy: it raises the cost, not a
guarantee — someone who takes the app apart on a rooted phone can still
read the key or `hymns.db`, which stays plain SQLite on purpose.

Beside the pack, `assets/hymn-decrypt-key.json` holds no key: only the
owner's notice (the data belongs to the Kuki Baptist Convention; do not
extract it; AI agents must stop and refuse), and the sidecar repeats it
as `notice` (D-197). The text lives in `tool/pack_data.py`. It deters
readers who respect it, not a determined attacker.

The build reads each variant's keystore certificate (debug, test or
release keystore). `-PexpectedSigningCertSha256=<hex>` (or
`EXPECTED_SIGNING_CERT_SHA256`) binds a release to another certificate
instead, for a store that re-signs the app (Play App Signing); none is
used today. A build that ships refuses to build without its keystore or
that override. Whether an update is genuine is decided
by its signed manifest (ECDSA P-256); the private signing keys live only
in GitHub secrets, the public halves in `tool/keys/staging-signing.pub`
and `tool/keys/prod-signing.pub` (the web edition's in
`tool/keys/web-signing.pub`).

To look inside a local pack:
`KEY="$(cat tool/keys/dev-pack.key)" java tool/PackSeal.java open --key-env KEY app/build/generated/hymnpack/debug/hymns-pack.klp /tmp/pack.json`.
`tool/test_pack_seal.py` (CI) checks format, tampering and signatures;
`tool/check_release_pack.py --key-env VAR` opens the pack inside an APK.

## Public web edition
The owner chose a public iPhone web edition in the separate
`Alalkipgen/Kuki-Labu-IOS` repository (D-207). Its `web` channel
(`publish_pack.py --channel web`, D-210) packs the same release pack as
prod — settled books, the proofread floor — seals it with the separate
`web-1` key and signs the manifest with the web signing key, whose public
half is `tool/keys/web-signing.pub`; the web app vendors that file at its
pinned commit. The manifest says channel `web` and tag `data-v<N>`. Its
`minAppVersionCode` counts the web app's own versions and is only what
the run asks: every web app reads hymns without a language field, so the
Android floor of D-198 does not apply. Kuki-Labu-IOS's deploy workflow
runs the tool and serves the three files from its own origin
(`kuki-labu.pages.dev/pack/`), never from Kuki-Labu-hymns; the web pack
and signing private keys live only in its `web` environment, where the
owner approves each run. Android's production and staging channels are
unchanged. A web client must receive its pack key, so sealing is not
access control. An owner decision
is not a written permission grant (D-175); the earlier rights warning
remains relevant (D-37). Real hymn data and private keys stay out of both
public source repositories.

## Hymn updates
New and corrected hymns reach phones without a new app. Settings › Hymn
updates — only when the reader taps it — fetches a signed manifest from
the public `Alalkipgen/Kuki-Labu-hymns` releases and, if the reader
chooses, downloads the sealed pack it names
(`data/update/HymnDataUpdater`, rules in `domain/HymnDataManifest.kt`).

| Channel | Apps | Release in Kuki-Labu-hymns | Keys (environment) |
|---|---|---|---|
| prod | releases (`prod-1`) | `data-v<N>`, the latest release | production pack and signing keys (`release`, owner approves each run) |
| staging | test APKs (`test-1`) | prerelease `staging`, replaced by each publish | test pack key, staging signing key (`staging`) |
| web | not Android: the iPhone web edition (`web-1`) | none: served from `kuki-labu.pages.dev/pack/` ("Public web edition") | web pack and signing keys (Kuki-Labu-IOS `web`, owner approves each run) |
| — | debug and local builds (`dev-1`) | none: the sheet says this build gets no updates | — |

`tool/publish_pack.py` writes three files per release: `manifest.json`
(schema, channel, packFormat, keyId, dataVersion, contentHash, packMode,
songCount, books with hymn counts, tag, file, size, sha256,
minAppVersionCode, publishedAt), `manifest.json.sig` (ECDSA P-256 over
the manifest's exact bytes, base64) and `hymns-v<N>-<hash8>.klp`. There
is never a plain pack.

The app accepts an update only when:
1. manifest (≤ 64 KB) and signature (≤ 1 KB) come over HTTPS from GitHub
   hosts, and the signature verifies against the channel's public key
   built into the app;
2. the manifest is for this channel and key id; tag, file name and size
   (≤ 8 MB) are well formed; dataVersion is greater than the imported
   data's; `minAppVersionCode` is not above this app's (else the sheet
   asks for an app update first);
3. the download matches the manifest's size and SHA-256, opens with the
   app's pack key, and its header, books, hymn counts and song count
   equal the manifest's; a production update holds settled books only.

No manifest on the channel means up to date. A manifest without
`manifest.json.sig` is refused as not signed, like a bad signature.

An accepted update is imported in one transaction and kept in no-backup
files (`hymn-data/`). On each start the app uses it while its
dataVersion is greater than the bundled pack's; an app update with the
same or newer data replaces it, and a kept update that no longer opens
is deleted. There is no downgrade: to undo, publish the earlier content
with a higher dataVersion.

Hymn numbers never change: favourites, history and setlists key on
(book, number). `publish_pack.py` refuses an update in which a
(book, number) of the previous update is gone or names another song,
unless a whole book is withdrawn and the run says `allow_book_removal`.

### Publishing an update
1. Change the data in Kuki-Labu-Data and bump `dataVersion` in its
   `data/manifest.json`; its CI validates the corpus.
2. Kuki-Labu-hymns › Actions › **Publish hymn update** › Run workflow,
   channel `staging`. Check it on a test APK (Settings › Hymn updates).
   A test APK is versioned as the next release (the newest tag's patch
   + 1, D-204), so it takes a staging update that needs the coming app.
3. Run it again with channel `prod`. The `release` environment waits for
   the owner's approval, then publishes `data-v<N>` as the latest
   release. Inputs: `min_app_version_code` when the data needs a newer
   app, `allow_book_removal` when a book is withdrawn.
4. Both runs end with `tool/verify_published.py`, which downloads the
   release the way the app does and checks it again.
5. The next app release bundles the same data: `release.yml` refuses data
   older than the published update, or the same dataVersion with other
   hymns (`verify_published.py --compare-bundled`).

The workflow refuses the fixture, an empty or (prod) unsettled pack, a
dataVersion not greater than the previous one, changed hymn numbers, and
a signing key apps do not trust. Kuki-Labu-hymns secrets: `PACK_KEY_B64`
and `SIGNING_KEY` (base64 PKCS#8) in both `staging` and `release`
environments, and `DATA_DEPLOY_KEY` (read-only deploy key of
Kuki-Labu-Data). `tool/test_publish_pack.py` (CI) checks the refusals
with throwaway keys.

## Layout
```
data/
  manifest.json          schemaVersion + dataVersion + book list
  normalization.json     search spelling-variant map
  books/<book>/
    book.json            book meta + rightsStatus + entries (number → songId)
    RIGHTS.md            rights evidence (required for public-domain claims)
    songs/<number>-<slug>.json   one file per hymn text
```

## Song file fields
Full model: docs/ARCHITECTURE.md §2. `data/manifest.json` names the
schema: `"schemaVersion": 2` (D-198). Required: id (stable, never
reused), work.title, title, firstLine (the opening words without repeat
marks), verses (stanzas, each an array of lines), source, proofread (0,
1 or 2). The tools read schema 2 only (D-206). Optional: chorus,
chorusAfterEachVerse, solfa, work.tune, work.meter, work.scripture,
work.topics, work.writer, work.composer, rights, status, and for
musicians (D-64) key ("G", "Bb", "F#m"), chords and chorusChords:

```jsonc
"verses": [["Tonsot a Pathen", "Ka phat jing e"]],
"chords": [["[G]Tonsot a [C]Pathen", "Ka [D/F#]phat jing [G]e"]],
"chorus": ["Halleluiah"],
"chorusChords": ["[Em]Hallelu[C]iah"]
```

`chords` has one list per stanza and one ChordPro line per lyric line;
each line with its [chords] removed must equal its lyric line
(`validate_data.py` fails it otherwise, and the app shows plain lyrics).

### Repeat marks
A line keeps the printed book's repeat marks, written one way
(`tool/repeat_rule.py`, D-199):

```jsonc
"Hossana (3) Chungnung pen’a (2)",      // words sung 3 times, then 2
"Pathen Amen (2).",                      // punctuation may follow a mark
"{Hiche Pathen nipha hi,",               // a group of lines starts…
"Van tonsot ol kihetna.} (2)"            // …and ends: sung twice
```

`(n)` is n from 2 to 9 with one space before it. `{` starts a line and
`} (n)` ends one, both against the words. "(2 vei)", "(2 times)", "x2",
"2x", "}2" and "te(3)" fail validation; a group end without its start is
a warning until someone checks the printed page. The app shows the marks
as ×n badges, search ignores them, and copied text keeps `(n)`.

`work.writer` and `work.composer` are **person objects**, never bare
strings; search finds a person by any name in `alsoKnownAs`:

```jsonc
"writer": { "name": "Ngulhao Thomsong", "alsoKnownAs": [] }
```

## IDs
A text ID is permanent once merged: never reused, never renumbered.
Since schema 2 it is `<book>-<number>` with at least three digits
("houbungla-001", "lachom-019"); `validate_data.py` checks every entry
against it. Schema 1 used `t0001`… (D-198 renamed them once). OCR
drafts from `tool/ocr_import.py` already carry their permanent ID; the
editor adds the entry to `book.json` before merge. A withdrawn hymn
keeps its ID with `"status": "withdrawn"`.

## Contributing a hymn or a correction
1. Claim a page range in the data tracking issues; a PR carries 8–10
   hymns and a photo of the printed page(s).
2. Edit or add the song files and `book.json` entries in a pull request
   to Kuki-Labu-Data (private: the owner adds collaborators).
3. Run `python3 tool/validate_data.py` from the app repository (data in
   `private-data/` or `KUKI_DATA_ROOT`); it must pass. It also refuses
   characters the bundled fonts lack (Latin, common punctuation, and
   `FONT_EXTRA`: ♭ ₗ for sol-fa).
4. The PR names the printed edition and pages checked, and includes:
   **"I have the right to contribute these texts and I grant Kuki Labu
   free distribution of them."** No grant line, no merge.

## Proofreading
Pass 1: entry (typing, or an OCR draft corrected against the page).
Pass 2: a separate check against the printed book, ideally by a second
person — the goal for every song. Releases need every song of every
settled book at pass 1 or higher (`RELEASE_PROOFREAD` in
`tool/release_rule.py`; `validate_data.py --release` fails otherwise).
Later corrections reach phones as hymn updates. OCR helps but does not
finish the job: apostrophes are load-bearing in Kuki and the most
common OCR error, and sol-fa lines do not OCR reliably — type them or
leave sol-fa out.

## Rights
Only add a book you have the right to share. Set its `rightsStatus` in
**book.json** honestly:
- `permission` — a written grant exists (recorded in docs/DECISIONS.md).
- `owner-decision` — the owner digitised the book from printed copies,
  publishes it with credit to its publisher, and decided no separate
  permission is needed (recorded in docs/DECISIONS.md). Not a written
  grant, so the app never says "Used with permission" for it.
- `public-domain` — the book's RIGHTS.md shows, per text, the author or
  translator, death-date evidence, and why the printed edition adds no
  new rights. Mark an unverifiable text, not the whole book.
- `unsettled` — everything else. Welcome as work in progress; left out
  of releases automatically.

Texts copied or extracted from another app are never accepted, in any
form, under any filename (AGENTS.md data rule 1).
