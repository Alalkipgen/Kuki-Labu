# Data guide — hymn JSON

## Where the data lives
The hymn texts are private (docs/DECISIONS.md): their rights are not
settled, so they are not published in the public app repository.

| Repository | Visibility | Holds |
|---|---|---|
| `Alalkipgen/Kuki-Labu` | public | the app, the tools, `fixtures/` (synthetic corpus) |
| `Alalkipgen/Kuki-Labu-Data` | private | `data/` (this guide's layout) and `test-data/golden-search.tsv` |
| `Alalkipgen/Kuki-Labu-Test-Builds` | private | the newest test APK (branch `latest`) |
| `Alalkipgen/Kuki-Labu-hymns` | public | hymn updates: signed manifests and sealed packs as release assets (see "Hymn updates") |

Every tool and the Gradle build read a **data root** — a directory with
`data/` and `test-data/golden-search.tsv` — found by
`tool/data_root.py` (Gradle mirrors it):

1. `--data-root PATH` or the `KUKI_DATA_ROOT` environment variable;
2. `private-data/` in the app repository: a clone of Kuki-Labu-Data
   (gitignored — `git clone https://github.com/Alalkipgen/Kuki-Labu-Data.git private-data`);
3. `fixtures/`: the synthetic corpus written by `tool/make_fixture.py` —
   the real books' ids, titles, hymn counts and song ids with made-up
   verses, and a golden-search set that matches it. Its manifest says
   `"fixture": true`.

Pull requests, forks and `ci.yml` build and test on the fixture, so no
secret is needed and no hymn text reaches a public log or artifact.
The workflows that need the real hymns check out Kuki-Labu-Data with
a read-only deploy key (secret `DATA_DEPLOY_KEY`): `test-apk.yml` and
`release.yml`. Gradle refuses the fixture for a test APK or a
versioned release, and `tool/pack_data.py --require-real` does the
same for packs that leave CI. Kuki-Labu-Data's own workflow validates
the real corpus on every push.

## Sealed packs
An app never carries the pack as plain JSON. The Gradle
`pack<Variant>Hymns` task runs `tool/pack_data.py`, then
`tool/PackSeal.java` seals the result into `hymns-pack.klp` (format 2),
next to the plain sidecar `hymns-pack.meta.json`. The plain pack stays in
`app/build/generated/hymnpack-plain/<variant>/` for the JVM tests and the
CI checks; it never enters an APK.

A sealed pack is the magic `KLP2`, a big-endian uint16 header length,
the header (`{"format":2,"keyId":…,"dataVersion":…,"contentHash":…,"packMode":…}`),
a 12-byte nonce, then AES-256-GCM of the gzipped pack JSON with
everything before the nonce as additional data: neither the header nor
the content can change without the key. The app reads it in
`data/pack/PackCipher.kt` and refuses a pack sealed for another key id.

| Key id | Built into | Pack key | Data-update channel |
|---|---|---|---|
| `dev-1` | debug builds, local release builds | `tool/keys/dev-pack.key` (public) | none |
| `test-1` | test APKs (`test-apk.yml`) | secret `TEST_PACK_KEY_B64` | staging |
| `prod-1` | releases (`release.yml`) | secret `PROD_PACK_KEY_B64` (release environment) | production |

A versioned release (`-PappVersionName`) refuses to build without the
production key, and a test APK without the test key.

Be honest about what this protects: the pack key ships inside the app
(split and masked in the generated `PackKeys` class), so sealing keeps
the hymn texts out of plain sight in the APK and in downloaded data
updates — unzipping the APK no longer shows them — but it is not a
secret against someone who takes the app apart. Whether a downloaded
update is genuine is decided by its signed manifest (ECDSA P-256), whose
private signing keys live only in GitHub secrets; the public halves are
`tool/keys/staging-signing.pub` and `tool/keys/prod-signing.pub`.

To look inside a pack built locally:
`KEY="$(cat tool/keys/dev-pack.key)" java tool/PackSeal.java open --key-env KEY app/build/generated/hymnpack/debug/hymns-pack.klp /tmp/pack.json`.
`tool/test_pack_seal.py` (CI) checks the format, tampering and
signatures; `tool/check_release_pack.py --key-env VAR` opens the pack
inside a built APK.

## Hymn updates
New and corrected hymns reach phones without a new app. Settings ›
Hymn updates — only when the reader taps it, never on its own — fetches
a signed manifest from the public `Alalkipgen/Kuki-Labu-hymns`
releases and, if the reader chooses, downloads the sealed pack it
names (`data/update/HymnDataUpdater`, rules in `domain/HymnDataManifest.kt`).

| Channel | Apps | Release in Kuki-Labu-hymns | Keys (environment) |
|---|---|---|---|
| prod | releases (`prod-1`) | `data-v<N>`, the latest release | production pack and signing keys (`release`, owner approves each run) |
| staging | test APKs (`test-1`) | the prerelease `staging`, replaced by each publish | test pack key, staging signing key (`staging`) |
| — | debug and local builds (`dev-1`) | none: the sheet says this build gets no updates | — |

Each release carries three files, written by `tool/publish_pack.py`:
`manifest.json` (schema, channel, packFormat, keyId, dataVersion,
contentHash, packMode, songCount, books with hymn counts, tag, file,
size, sha256, minAppVersionCode, publishedAt), `manifest.json.sig`
(ECDSA P-256 over the manifest's exact bytes, base64) and
`hymns-v<N>-<hash8>.klp` (the sealed pack). There is never a plain pack.

The app accepts an update only when:
1. the manifest (≤ 64 KB) and signature (≤ 1 KB) come over HTTPS from
   GitHub hosts and the signature verifies against the channel's public
   key built into the app (`tool/keys/<channel>-signing.pub`);
2. the manifest is for this channel and key id, its tag, file name and
   size (≤ 8 MB) are well formed, its dataVersion is greater than the
   imported data's, and its `minAppVersionCode` is not above this app's
   (else the sheet asks for an app update first);
3. the download has the manifest's size and SHA-256, opens with the
   app's pack key, its header (key id, dataVersion, contentHash,
   packMode), books, hymn counts and song count equal the manifest's,
   and a production update holds settled books only.

No manifest on the channel means no update yet (up to date); a
manifest without its `manifest.json.sig` is refused as not signed, the
same as a signature that does not verify.

Only then is it imported, in one transaction, and kept in the app's
no-backup files (`hymn-data/`). On each start the app uses the kept
update while its dataVersion is greater than the bundled pack's; an app
update bundling the same or newer data replaces it, and a kept update
that no longer opens is deleted and the bundled pack used instead.
There is no downgrade: to undo an update, publish the earlier content
with a higher dataVersion.

Hymn numbers never change: favourites, history and setlists key on
(book, number). `publish_pack.py` refuses an update in which a
(book, number) of the previous update is gone or names another song,
unless a whole book is withdrawn (its rights) and the run says
`allow_book_removal`.

### Publishing an update
1. Change the data in Kuki-Labu-Data and bump `dataVersion` in its
   `data/manifest.json`; its CI validates the corpus.
2. Kuki-Labu-hymns › Actions › **Publish hymn update** › Run workflow
   with channel `staging`. Check it on a test APK (Settings › Hymn
   updates).
3. Run it again with channel `prod`. The `release` environment waits
   for the owner's approval; then the workflow publishes `data-v<N>` as
   the latest release. Inputs: `min_app_version_code` when the data
   needs a newer app, `allow_book_removal` when a book is withdrawn.
4. Both runs finish with `tool/verify_published.py`, which downloads the
   release the way the app does and checks it again.
5. The next app release bundles the same data: `release.yml` refuses to
   bundle data older than the published update, or the same
   dataVersion with other hymns (`verify_published.py --compare-bundled`).

The publish workflow refuses the fixture, an empty or (prod) unsettled
pack, a dataVersion that is not greater than the previous update's,
changed hymn numbers, and a signing key apps do not trust.
Kuki-Labu-hymns holds secrets per environment — `PACK_KEY_B64` and
`SIGNING_KEY` (base64 PKCS#8) in `staging` and in `release` — and
`DATA_DEPLOY_KEY`, a read-only deploy key of Kuki-Labu-Data.
`tool/test_publish_pack.py` (CI) checks the refusals and the release
guard with throwaway keys.

## Layout
```
data/
  manifest.json          dataVersion + book list
  normalization.json     search spelling-variant map
  books/<book>/
    book.json            book meta + rightsStatus + entries (number → songId)
    RIGHTS.md            rights evidence (required for public-domain claims)
    songs/<number>-<slug>.json   one file per hymn text
```

## Song file fields
See docs/ARCHITECTURE.md §2 for the full model. Required: id (stable, never
reused), work.title, language, title, firstLine, verses (array of
stanzas, each an array of lines), source, proofread (0, 1 or 2).
Optional: chorus (array of lines), chorusAfterEachVerse, solfa,
work.tune, work.meter, work.scripture, work.topics, work.writer,
work.composer, rights, status, and for musicians (D-64) key ("G",
"Bb", "F#m"), chords and chorusChords:

```jsonc
"verses": [["Tonsot a Pathen", "Ka phat jing e"]],
"chords": [["[G]Tonsot a [C]Pathen", "Ka [D/F#]phat jing [G]e"]],
"chorus": ["Halleluiah"],
"chorusChords": ["[Em]Hallelu[C]iah"]
```

`chords` has one list per stanza and one ChordPro line per lyric line;
each line with its [chords] removed must be exactly its lyric line
(`validate_data.py` fails it otherwise, and the app shows plain lyrics).

`work.writer` and `work.composer` are **person objects**, never bare
strings (docs/DECISIONS.md):

```jsonc
"writer": { "name": "Ngulhao Thomsong", "alsoKnownAs": [] }
```

`alsoKnownAs` lists other name forms the same person appears under;
search finds the writer by any of them.

## IDs
A text ID is permanent once merged: never reused, never renumbered.
OCR drafts are written with placeholder IDs (`draft-<book>-<number>`)
by `tool/ocr_import.py`; the editor assigns the permanent ID when
adding the entry to `book.json`, before the PR is merged. A withdrawn
hymn keeps its ID with `"status": "withdrawn"`.

## Contributing a hymn or a correction
1. Work is claimed by page range in the data tracking issues; a PR
   carries 8–10 hymns and includes a photo of the printed page(s) as
   evidence.
2. Edit/add the song files (one hymn = one small diff) and the
   book.json entries, in a pull request to Kuki-Labu-Data (private:
   the owner adds contributors as collaborators).
3. Run `python3 tool/validate_data.py` (from the app repository, with
   the data in `private-data/` or `KUKI_DATA_ROOT` set) — it must pass.
   It also refuses characters the bundled fonts do not keep (Latin,
   common punctuation, and `FONT_EXTRA`: ♭ ₗ for sol-fa).
4. The PR states which printed edition and pages you checked against,
   and includes this line: **"I have the right to contribute these
   texts and I grant Kuki-Labu free distribution of them."** A PR
   without the grant line is not merged.

## Proofreading
Pass 1: entry (typing or OCR draft corrected against the page).
Pass 2: a separate check against the printed book, ideally a second
person; set "proofread": 2. Pass 2 is the goal for every song. Release
builds need every song of every settled book at pass 1 or higher
(`RELEASE_PROOFREAD` in tool/release_rule.py): `tool/validate_data.py
--release` fails the build otherwise (a settled book is never silently
dropped; unsettled books are left out of releases by the rights rule
below). Corrections found later reach phones as hymn updates. Expect OCR to help, not to finish the job: apostrophes
are load-bearing in Thadou and are the most common OCR error, and
solfa lines do not OCR reliably — type them or leave solfa out.

## Rights
Only add a book you have the right to share. Set its `rightsStatus`
in **book.json** honestly:
- `permission` — a written grant exists (recorded in docs/DECISIONS.md).
- `owner-decision` — the owner digitised the book himself from printed
  copies, publishes it with credit to its publisher, and has decided no
  separate permission is needed (recorded in docs/DECISIONS.md). This is
  the owner's decision, not a written grant, so the app never says
  "Used with permission" for it.
- `public-domain` — the book's RIGHTS.md shows, per text, the author/
  translator, death-date evidence, and why the printed edition adds
  no new rights. One unverifiable text keeps the whole claim honest:
  mark that text, not the book.
- `unsettled` — everything else. Unsettled books are welcome as work
  in progress and are excluded from releases automatically.

Texts copied or extracted from another app are never accepted, in any
form, under any filename (AGENTS.md data rule 1).
