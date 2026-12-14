# Data guide — hymn JSON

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
See docs/PLAN.md §4.3 for the full model. Required: id (stable, never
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
   book.json entries.
3. Run `python3 tool/validate_data.py` — it must pass.
4. The PR states which printed edition and pages you checked against,
   and includes this line: **"I have the right to contribute these
   texts and I grant Kuki-Labu free distribution of them."** A PR
   without the grant line is not merged.

## Proofreading
Pass 1: entry (typing or OCR draft corrected against the page).
Pass 2: a separate check against the printed book, ideally a second
person; set "proofread": 2. Release builds need every song of every
settled book at pass 2: `tool/validate_data.py --release` fails the
build otherwise (a settled book is never silently dropped; unsettled
books are left out of releases by the rights rule below). Expect OCR to help, not to finish the job: apostrophes
are load-bearing in Thadou and are the most common OCR error, and
solfa lines do not OCR reliably — type them or leave solfa out.

## Rights
Only add a book you have the right to share. Set its `rightsStatus`
in **book.json** honestly:
- `permission` — a written grant exists (recorded in docs/DECISIONS.md).
- `public-domain` — the book's RIGHTS.md shows, per text, the author/
  translator, death-date evidence, and why the printed edition adds
  no new rights. One unverifiable text keeps the whole claim honest:
  mark that text, not the book.
- `unsettled` — everything else. Unsettled books are welcome as work
  in progress and are excluded from releases automatically.

Texts copied or extracted from another app are never accepted, in any
form, under any filename (AGENTS.md data rule 1).
