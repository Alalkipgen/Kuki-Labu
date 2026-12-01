# Data guide — hymn JSON

## Layout
```
data/
  manifest.json          dataVersion + book list with rightsStatus
  normalization.json     search spelling-variant map
  books/<book>/
    book.json            book meta + entries (number → songId)
    songs/<number>-<slug>.json   one file per hymn text
```

## Song file fields
See docs/PLAN.md §4.3 for the full model. Required: id (stable, never
reused), work.title, language, title, firstLine, verses (array of
stanzas, each an array of lines), source, proofread (0, 1 or 2).
Optional: chorus (array of lines), chorusAfterEachVerse, solfa,
work.tune, work.meter, work.scripture, work.topics, work.writer,
work.composer, rights, status.

## Contributing a correction
1. Edit the one song file (one hymn = one small diff).
2. Run `python3 tool/validate_data.py` — it must pass.
3. Open a PR saying which printed edition and page you checked against.

## Proofreading
Pass 1: entry (typing or OCR draft corrected against the page).
Pass 2: a separate check against the printed book; set "proofread": 2.
Release builds require every bundled hymn at pass 2.

## Rights
Only add a book you have the right to share. Set its rightsStatus in
manifest.json honestly: "unsettled" books are welcome as work in
progress but are excluded from releases automatically.
