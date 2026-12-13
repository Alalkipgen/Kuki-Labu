# Sample Hymns (test APKs only)

Twelve **made-up** texts — not real hymns — that the Test APK workflow
packs so a phone test build has something to show (docs/DECISIONS.md
D-50). They were written for this project and are dedicated to the
public domain, so they pass the release rule; the real books stay out
of public test builds while their rights are unsettled (D-27).

Same layout as `data/` (see docs/DATA.md). The set covers verses only,
a chorus after each verse, a chorus once at the end, sol-fa lines, a
hymn without sol-fa, a two-line title and lines long enough to wrap.

- Check: `python3 tool/validate_data.py --release --data sample-data`
- Pack (what a test APK carries): `python3 tool/pack_data.py --release --sample sample-data`
- `tool/check_release_pack.py` refuses a pack with this book (id
  `ui-sample`) unless `--allow-sample`, so a production release can
  never ship it.
