# Design — the Kuki Labu design system

The design constraints and tokens. A new look lands as token values in
`ui/theme/` (code: `ui/theme/Theme.kt`), the contrast table re-run,
screenshots in the PR, and this document updated in the same change.

## 1. Principles

1. **Readability beats beauty.** The app is read aloud, at arm's
   length, in dim or glaring light, by tired eyes — elders first.
2. **Number-first.** In church, hymns are found by number; that path
   is always the shortest.
3. **One hand, big targets.** Primary actions ≥ 48 dp, in the lower
   two-thirds of the screen.
4. **Calm surface.** No cards in cards, no motion that does not help
   someone follow the words.
5. **Offline and old phones.** Everything but updates and sync works
   with no connection, smoothly on Android 7 phones with little memory.

## 2. Navigation

Bottom bar, 4 tabs: **Library · Search · Saved · Settings** (D-13).
Saved has three segments: Favourites, Setlists, History (D-40, D-43).
The reader is a screen pushed over any tab, addressed by entry key
(D-19); its previous/next follow the book, or the setlist it was
opened from.

**Motion (D-87).** Opening the lyrics page, Theme or Customize slides
the new screen in from the right, side by side with the old one; Back
(key, ← or gesture, which drags the slide with the finger) reverses
it — 300 ms. A tab tap cross-fades in 150 ms; hymn to hymn fades in
200 ms. Remove animations: nothing moves. Right-to-left: slides mirror.

## 3. Screens

- **Sheets** (D-75, D-76): one header — the title at the start (22 sp
  SemiBold, the title role, wrapping, never cut), a × at the end (a
  40 dp shape, text colour at 10 %, 24 dp icon, 48 dp target; its shape
  follows the style), and a ← before the title when the sheet leads
  back to another. No icons in titles; 28 dp top corners. Close is the
  ×, a swipe down, a tap outside or Back — no Done, Close or Cancel at
  the bottom. Action buttons (Open, Try again, Download) stay, full
  width when alone.
- **Dialogs** (D-77, D-181): one style — opaque card (a glass style's
  frosted look over the dim page, e.g. Liquid Glass #EBEFF6; others
  their raised container colour), title at the start (title role),
  body and full-width fields, then 46 dp pill buttons: Cancel and the
  action in equal halves, the action in the accent (red for Delete and
  Reset). When large text would cut a label they stack, action on top;
  one button is full width. Empty fields and off switches use the
  control outline (Liquid Glass slate #64748B, else the palette outline
  at ≥ 3:1, else the secondary text colour). A disabled filled button
  is text colour at 12 %, label at 38 %.
- **Library**: the **book bar** on top — one bar everywhere a book is
  chosen or filtered (D-72, D-73): 48 dp segments in a 52 dp track,
  14 sp Medium growing with the font size, ≥ 6 dp around each label.
  When full names do not fit, the selected book keeps its name and the
  others go short (HBL, LDL, LCM), then all go short, then the track
  scrolls (D-54, D-74); TalkBack always reads the full name. Customizer
  options: pills 8 dp apart, or compact 40 dp segments — an owner's
  choice below principle 3; 48 dp is the default (D-113). Each book is
  a page: a sideways swipe turns the book and the bar follows while
  the finger is down (D-85); a tab tap slides there (D-69). Then a
  **Continue** card for the last hymn read ("Continue · #93"; from
  another book "Continue · Houbungla #93" or "· HBL #93", D-79);
  **"All hymns 517"** (section role, count muted) with a 38 dp
  1–9 | A–Z toggle (D-54); the hymns in one panel — number in the accent
  in a fixed column, title in Title Case (two lines at most), rows
  ≥ 52 dp, inset dividers, no chevron (D-39). Customizer › Hymn list ›
  Separate cards puts each hymn on its own card, 8 dp apart (editorial
  themes stay flat, D-112). Each book × order keeps its scroll
  position (D-41). Numbering gaps stay gaps — never renumbered. Hymn of
  the Day is off by default (Settings › Show & hide, D-167).
- **Go to hymn number** (D-40, D-67): a round 56 dp **#** button
  (bottom right, 16 dp above the dock; long press: "Go to hymn number")
  opens the "Hymn number" sheet: the book bar, the typed number
  (display, 45 sp), what it will open ("Houbungla · Hymn 93", or "No
  hymn 600" in red), a 3 × 4 keypad (blank · 0 · ⌫; long-press ⌫
  clears) and a full-width Open (54 dp), grey until the number exists.
  A sideways swipe changes book and keeps the number.
- **Reader — layout**: a floating top bar ← · number ▾ · Aa · ⋮; the
  lyrics run edge to edge under the status bar and the dock, fading
  beneath both (D-53). Three **lyrics headers** (Customize › Lyrics or
  Aa, picked from sketch cards; D-164, D-166): **Compact** (default) —
  the number ▾ in a 44 dp accent-tint chip, "Houbungla · ♪ Doh is C · m"
  beside it, then the title and the tune/meter line; **Card** — book in
  spaced capitals, title, meta and key tag in a card; **Classic** — a
  big centred accent number between hairlines, then the title and a ◆.
  The title is always larger than the lyrics (1.15× / 1.26× / 1.2×,
  ≤ 42 sp). Only Card keeps the number in the top bar. Scrolled under
  the bar, the title becomes a glass pill (16 sp number + title) with
  a reading-progress line (hidden during auto-scroll). The number opens
  the Go to hymn number sheet on this book (D-67, D-84; TalkBack
  "Hymn 2, go to number").
- **Reader — Aa (Reading sheet)** (D-154, D-156, D-162 – D-165, D-184):
  half height, drag for all; the style's own page behind it. Four
  sections split by hairlines, no cards; each has a 20 dp accent icon,
  a 16 sp SemiBold heading, and (Text, Auto-scroll) its value in a
  26 dp badge with even-width digits; 14 sp muted captions name the
  controls. Every control is 40 dp in the theme's shape, labels
  14.5 sp Medium; only chosen options and Show chips that are on wear
  the solid accent, the rest the text colour at 6–9 %.
  **Text**: "16 sp", − / slider / + (TalkBack Smaller / Larger text),
  Line spacing Tight · Normal · Relaxed = 1.3× · 1.5× · 1.8×.
  **Show**: chips Sol-fa · Chords · Full chorus (Chords only on a hymn
  with chords), then Add / Edit chords ›.
  **Auto-scroll** ("This hymn only"): m:ss, −10s / +10s and a
  0:30–10:00 slider in 10 s steps; Start delay Off · 5s · 10s · 15s;
  "Reset to m:ss".
  **Look**: lyrics header, verse and chorus styles (default layout),
  Theme tiles Light · Dark · Sepia · Aura (app-wide; changes only the
  theme, keeps customizations, D-177), Background swatches Auto · Sky ·
  Lavender · Cream · Mint · Night.
- **Reader — ⋮ (More options)** (D-182): number and title, then rows
  Add to setlist · Add to collection · Lyric card · Share text · Copy ·
  Share chords · Import chords (40 dp icon tile, label, ›), and a tip
  about long-pressing a verse. A setlist that already has the hymn
  shows ✓ Added and does nothing on tap.
- **Reader — lyrics**: body at the reader's text size; wrapped lines
  hang 0.6 em; stanzas 1.15× the text size apart. Verse styles (D-165):
  **Inline** (default; bold accent number on the first line), **Drop**
  (a Playfair Display numeral two lines tall, ≤ 64 sp, in its own
  column), **Label** ("Verse 2" in italic accent above). Chorus styles:
  **Band** (default; accent tint 6 % / 8 % dark, 20 dp corners, a 4 dp
  accent bar, 🔁 "CHORUS"), **Bracket** (a thin accent [), **Card**
  (the theme's card, "♫ CHORUS"). CHORUS is 13.5 sp spaced capitals —
  a word, not only a colour (D-54). Verse numbers and CHORUS take the
  accent while it reads 4.5:1, else the lyric colour. **Full chorus**
  (on by default, D-167) shows every repeat; off, repeats fold to a
  48 dp "CHORUS first line… ⌄" row (TalkBack "Chorus (folded)"), its
  words without repeat marks. Repeat marks (D-199, D-202): "(n)" is a
  ×n pill where it stands (bold accent text at 0.75× on a 14 % accent
  fill, 1.45 × 1.0 em, kept on its words' line; D-205), and a repeated group has a
  3 dp accent bar in the gutter from its first line to its last, the
  pill after the last; TalkBack says "repeat 3 times", "repeat starts",
  "repeat ends, 2 times". The lyrics end with the last verse — no
  source line (D-56); sources are in About.
- **Chords** (D-64, D-136, D-151): with Show chords on (default), a
  hymn's ChordPro chords show in bold accent at 0.72× the text size
  over their syllables; words wrap whole; TalkBack reads only the
  lyrics. Only lines with chords get a chord row, and each chord +
  lyric pair reads as one unit (extra space goes between pairs, not
  inside). The reader's own chords replace the book's. A repeat mark
  is a ×n pill on the lyric row (a chord may sit over it); a group's
  braces are not drawn.
- **Chord editor** (D-137, D-138, D-159): full screen, a bar with
  Delete (soft red pill; grey with no own chords) and Done; stanzas
  labelled VERSE 1 / CHORUS; every word a 48 dp button with its chord
  above (a faint "+" where none); a word's repeat mark is a ×n pill
  after it and a group has the reader's bar (D-202). A tap opens "Chord for “word”":
  Major / Minor, the twelve keys (2 × 6), "In this key" chords with
  Roman numerals ending in None, then "Add to D" endings (7, m7, maj7,
  sus4, add9, / bass), the last four used, Remove and OK. Nothing is
  saved until OK; the key comes from the reader's chords, the book, or
  the sol-fa line, and is kept per hymn. Delete asks first (red
  Delete), then "Chords deleted"; sync carries it. Closing turns Show
  chords on. ⋮ › Share chords sends "2 Title.cho"; Import chords reads
  one back (≤ 64 KB) if its lines fit the words, with Undo. Own chords
  a hymn update left unfitting stay hidden but kept: Add / Edit chords
  first asks "Your chords no longer fit" (Share old chords (.cho) ·
  Cancel · red Replace), and only Replace opens the editor (D-201).
- **Reader — dock** (D-47, D-127, D-133, D-134, D-153): 72 dp,
  ♥ · ⏮ · ▶ · ⏭ · ⛶, icons only; ⏮ / ⏭ open the neighbouring
  **existing** hymn (the setlist's during a run; TalkBack "Next hymn,
  3"); ▶ 56 dp, side buttons 48 dp, a side with nothing that way at
  40 %. Side-button looks (Customize › Lyrics): Soft Disc (default),
  Glyph, Squircle, Connected. Dock styles: Floating Glass (default),
  Split 3-Pod (shrinks to 52 dp on a 320 dp screen), Neo-Brutal,
  Frameless. ♥ answers "Added to favourites · Undo".
- **Reader — paging** (D-68): a sideways drag moves the page and the
  next hymn comes in 16 dp beside it; past 35 % or a fling it opens,
  else springs back; the first and last hymn stretch ≤ 12 %. Remove
  animations: a 96 dp drag turns the page on release. Edge taps page
  too.
- **Reader — auto-scroll** (D-53, D-60, D-127, D-160): the top bar
  steps aside and the dock becomes − · ⏮ · ❚❚ · ⏭ · + (10 s a step,
  kept per hymn), or with Skip icons ⏮ · replay 10 · ❚❚ · forward 10 ·
  ⏭. The countdown (3 · 2 · 1) and the new total ("⏱ 2:20", 1.5 s)
  show in a chip above the dock. A touch pauses: ♥ · ⏮ · ▶ · ⏭ · ■,
  and ■ stops.
- **Reader — focus mode** (D-54, D-164): only a 44 dp ⤡ at the bottom
  right, fading to 40 % after 3 s; 80 dp clear under the last line.
- **Reader — setlist run** (D-62, D-79): "2 of 5 · Sunday Service ·
  Exit" above the header; after the lyrics "Next in setlist · 7 Title ·
  Next ›" ("Setlist finished · Done" at the end). With Next hymn
  automatically on (off by default) the card counts down ("Next in
  30 s", 5 s – 2 min at the run's pace), then the next hymn opens and
  auto-scrolls after its start delay; a tap goes at once.
- **Verse sheet and lyric card** (D-47, D-48, D-128, D-130, D-182):
  long-press a verse or the chorus → its lines (×n pills and group
  bar as in the reader) with Lyric card · Share text · Copy, whose text
  keeps "(n)" as written. The card sheet previews the exact image (≤ 298 dp tall):
  eight colours as swipeable cards with a dot row (48 dp targets,
  named for TalkBack), section chips ("Verse 2" when chosen, else its
  number; the chorus always "Chorus"), sizes 4:5 Post · 9:16 Story ·
  1:1 Square, then Share image; it reopens with the last colour and
  size (default Ocean · 4:5). The image is 1080 px wide: number badge
  132 px, title 54 px bold, "BOOK · SECTION" 30 px, lyrics fitted
  (34 px at least) beside a 9 px accent bar, sol-fa pill and a "Kuki
  Labu" wordmark. Repeat marks on the card are ×n accent pills (1.45 ×
  1.0 em, label 0.75 em, as in the reader) and a repeated group has a 6 px accent bar in the indent
  (D-203).
- **Search** (D-42, D-70, D-72, D-79, D-85, D-180): big title; a 56 dp
  field "Number, title or lyrics" (16 sp, whole at 200 %) with a round
  clear button; the book bar All · Houbungla · Ladeilhen · Lachom, as
  wide as the field; each filter a swipeable page. Before typing:
  **Recent** chips (✕ each; Clear → Undo) and **Recently opened** (four
  hymns). Results as you type (120 ms), grouped with counts: **Hymn
  number** (a bare number in every book), **In titles**, **In
  lyrics**, **Writer or composer**, **Ignoring spaces** — 25 rows,
  then "Show all N". Title matches in accent bold; lyric rows
  `Book · "line"` with the words on a soft yellow marker. No results:
  an empty-state card with the spelling hint and a did-you-mean button
  when a close word exists; a missing number gets the same card.
- **Saved** (D-40, D-43, D-52, D-61, D-70, D-79, D-85, D-180): big
  title; underline tabs Favourites | Setlists | History (50 dp, 16 sp
  Medium, the chosen one in the accent over a 3 dp bar); equal widths
  when labels fit, else their own widths, else they scroll — never
  "Favouri…". Tabs are swipeable pages. Favourites and History use
  Search's rows and the book bar. **Favourites**: book + number order,
  collection chips (long-press: Rename · Delete collection), the heart
  removes with Undo; a tip card until closed once. **History**: Today ·
  Yesterday · Earlier, "Houbungla · 10:31 PM" under each title; Clear →
  Undo. **Setlists**: New setlist, Import, then cards (count, first two
  hymns, round Play); a setlist opens in place with "← All setlists",
  Play, numbered rows ("No. 93 · Houbungla"); drag the handle to
  reorder (saved on release; a tap on the handle offers Move up / Move
  down / Remove for TalkBack), and Share · Rename · Delete. Pop-up
  menus are opaque cards; a destructive last row sits under a hairline,
  in red. Empty states: an icon card, a title and what to do. Segment
  tracks never cut a label: equal widths, natural widths, then scroll.
- **Settings** (D-49, D-52, D-86, D-129): big title (a small bar with
  a hairline fades in on scroll), then the groups — no preview card.
  Rows measure instead of squeezing: a value that does not fit moves
  under the title (14 sp), and titles wrap at word breaks. Sheets:
  28 dp corners, the shared header, 54 dp buttons (two at 1 : 1.45).
  - **Sync** (D-157): one row — Google's G on a white tile, "Sync with
    Google", a badge once signed in (green ✓ synced, accent syncing,
    red ! needs attention). Its sheet: signed out, a pitch card and
    Google's "Sign in with Google" button; signed in, the account, a
    status card "Favourites · Setlists · Chords", Sync now / Reconnect,
    Sign out, red Delete cloud backup.
  - **Appearance**: Theme → the style grid (D-65); Customize theme →
    the Style Customizer ("Custom" pill once changed; D-54, D-155,
    D-158, D-161): tabs Surface · Sliders · Icons · Lyrics as swipeable
    pages, every tile drawn in the draft theme, Reset · Apply at the
    foot (Apply quiet until something changes; saves app-wide; Back
    with unapplied picks asks "Discard theme changes?"); a card on its
    preset shows the preset's own option chosen. Font → font sheet.
    Haptic feedback, on by default.
  - **Reading**: Text & spacing (its own preview, 10–40 sp slider, type
    a size, line spacing 1.3× · 1.5× · 1.8×); App text size (D-114,
    D-167: five tiles 80 · 90 · 100 · 115 · 130 % of the phone's font
    size for menus, lists and titles — the lyrics keep their own);
    Auto-scroll (default time 0:30–10:00, start delay, Next setlist
    hymn automatically, D-62); Show & hide (D-167): LYRICS PAGE — Keep
    screen on, Show sol-fa, Show chords, Full chorus; HOME — Hymn of
    the Day (off), Continue card.
  - **Backup** (D-140): Save a backup → the system Save dialog with
    "Kuki Labu backup YYYY-MM-DD.json"; Restore a backup → a dialog
    saying what the file holds ("Anything this phone doesn't have is
    added; nothing is removed.") · Cancel / Restore, then a snackbar
    with what was added. A wrong, newer, too large or unreadable file
    says so and changes nothing.
  - **App**: App icon (Lyre, default, or Book & Music; D-168); Check
    for updates → App updates sheet; Hymn updates (D-178) → its sheet;
    About → the chosen app icon, app and data version, where the hymn
    texts come from (D-131), credits per book, source code, licences
    (SIL OFL 1.1, Apache 2.0, MIT), and an import failure when there is
    one.
  - **Reset to default** (D-44, D-129): a red row at the very bottom;
    a dialog says what goes back and what stays, then Undo.
- **Haptics** (D-56): Settings › Appearance › Haptic feedback, on by
  default; the phone's own setting still applies. Keypad keys tick,
  Open taps firmly; ♥, auto-scroll controls and ⏮ ⏭ tap; long presses
  buzz; switches give on/off feedback; segments tick; sliders tick per
  step.
- **Sliders** (D-59): a value bubble over the thumb while dragging
  ("22 sp", "4:30"), inside the track, gone on release; TalkBack reads
  the slider. Touch maps through the same 12 dp inset the track is
  drawn with.
- **Under the dock**: tab screens run under the floating dock; each
  list ends with the dock's height + 26 dp (Library + 84 dp, for #),
  content fades out from 46 dp above the dock; snackbars sit just
  above it (D-52).

## 4. Tokens

**Type** (D-55, D-78). Inter by default; Settings › Font offers 20
bundled families, which draw the whole UI. Each bundles Regular, Medium,
SemiBold and Bold. Fonts are subset to Latin by `tool/subset_fonts.py`
(families with a Reserved Font Name stay as published) and need their
copyright line in `res/raw/ofl_1_1.txt`; CI fails a font that skipped
either step.

**Text roles** (`AppType`; Material 3 sizes and line heights; D-78,
D-81 – D-83):

| Role | Size | Use |
|---|---|---|
| display | 45/52 sp SemiBold | big numbers: auto-scroll time, keypad number |
| screen title | 28/36 sp SemiBold | Search, Saved, Settings |
| headline | 24/32 sp SemiBold | keypad keys |
| title | 22/28 sp SemiBold | sheets, dialogs, Theme, Customize, an open setlist |
| section | 16/24 sp SemiBold | section headers, a label over a control |
| spaced capitals | 12/16 sp SemiBold, 1 sp apart | group headers |
| button | 14/20 sp Medium | buttons, Saved's tabs |
| row / body | 16/24 sp Regular (row names Medium) | list rows, messages, empty states |
| supporting | 14/20 sp Regular | second lines, notes, captions |
| label | 14/20 sp Medium | chips, small buttons, counts |
| small label | 12/16 sp Medium | bottom bar (grows only to 20 dp), pills, badges |
| caption | 12/16 sp Regular | footnotes, slider ends |

Outside the reader, sizes come only from roles. Titles sit at the start,
never centred. Only spaced capitals add letter spacing. Bold and heavier
are for the hymn text, the top-bar number (28 sp; 16 sp in the pill),
the Brutal style and the Customizer's previews. At 200 % font size no
control label is cut with … (D-79): labels are worded short, long names
go short (HBL), tile labels take two lines, or tabs scroll. Long content
(a hymn title) may end in … in a fixed-height row.

**Reader scale** (D-46, D-63, D-94, D-114, D-120, D-179, D-185, D-187).
16 / 19 / 22 / 26 / 30 / 34 sp (16 sp until one is chosen), line height
1.3 / 1.5 / 1.8 (default 1.5), stanzas 1.15 em apart. UI text is the
type scale × App text size (with the phone's size, at most twice the
standard size); the lyrics ignore App text size. A new size fades in
over 220 ms. `ReaderFontScaleTest` proves the 40 sp maximum at 200 %
font scale wraps every line on screen and keeps the top-bar number and
the dock visible.

**Colour and contrast** (D-57, D-95). 20 theme presets
(`ui/theme/UiStyleSpec.kt`). Reader body ≥ 7:1 (stricter than WCAG AA,
for elders); other text and accents ≥ 4.5:1; borders and rings ≥ 3:1.
`ContrastTest` (JVM, CI) measures every preset with the WCAG formula,
translucent tokens composited over what they sit on, glass as painted
(and as a solid scrim on Android 7–11, where blur is off);
`CustomThemeRegressionTest` and `ReaderLayoutColorsTest` measure the
Customizer's choices. A token that misses a floor fails the build.
Lowest ratio of each pair across all presets and page backgrounds:

| Pair | Lowest | Rule | Pass |
|------|--------|------|------|
| Lyrics on the page / on a card | 12.51 / 12.95:1 | ≥ 7:1 | ✓ |
| Lyrics on a chosen page background | 15.04:1 | ≥ 7:1 | ✓ |
| Secondary text on the page / on a card | 4.83 / 4.83:1 | ≥ 4.5:1 | ✓ |
| Primary on the page / on a card | 4.67 / 4.68:1 | ≥ 4.5:1 | ✓ |
| Label on primary (`onPrimary`) | 5.05:1 | ≥ 4.5:1 | ✓ |
| Active / inactive pill label | 4.70 / 6.49:1 | ≥ 4.5:1 | ✓ |
| Active / inactive tab label | 4.55 / 4.55:1 | ≥ 4.5:1 | ✓ |
| Badge label | 4.68:1 | ≥ 4.5:1 | ✓ |
| Accent / meta on a chosen page background | 5.57 / 4.70:1 | ≥ 4.5:1 | ✓ |
| Collapsed lyrics-bar title on its pill, every page | 9.64:1 | ≥ 4.5:1 | ✓ |
| Chosen card border, Reset outline, colour dot ring | 3.00:1 | ≥ 3:1 | ✓ |
| Unselected Customizer tile outline | 3.00:1 | ≥ 3:1 | ✓ |
| Primary with a chosen accent or card style, page / card | 5.04 / 5.48:1 | ≥ 4.5:1 | ✓ |
| Lyrics / primary on a chosen accent's chorus band | 7.01 / 4.50:1 | ≥ 7 / 4.5:1 | ✓ |
| Hymn number badge, every badge style and accent | 4.50:1 | ≥ 4.5:1 | ✓ |
| Verse badge number, every other lyrics layout and page | 4.50:1 | ≥ 4.5:1 | ✓ |
| Default layout verse number, CHORUS on page or card, Card chorus lines, every theme and page | 4.67:1 | ≥ 4.5:1 | ✓ |
| Default layout Drop numeral (large text), every theme and page | 4.67:1 | ≥ 3:1 | ✓ |
| Band chorus lyrics and CHORUS on its tint, every theme and page | 4.65:1 | ≥ 4.5:1 | ✓ |
| Swiss Mono top-bar number, open and collapsed, every layout and page | 4.50:1 | ≥ 4.5:1 | ✓ |
| Glass Orb play icon, every dock style | 4.50:1 | ≥ 4.5:1 | ✓ |
| Dock side-button edge on light docks, every dock style | 3.00:1 | ≥ 3:1 | ✓ |
| Slider thumb dot on its track | 3.01:1 | ≥ 3:1 | ✓ |
| Hymn of the Day title / subtitle / arrow on glass, every preset, accent and card style | 10.16 / 4.51 / 5.50:1 | ≥ 4.5:1 | ✓ |

**Icons** (D-132). The default pack (Music Studio) draws Material
Symbols Rounded (weight 400, optical size 24) as vectors in
`Symbols.kt` (from `tool/material_symbols.py`; no icon font). Outlined;
the filled twin marks a state that is on (selected tab, saved heart,
play). Arrows and back mirror in right-to-left layouts. All six packs
share the style; a pack picks only its five tab icons and its
favourite mark.

**Icon and splash** (D-58, D-121, D-123, D-124, D-168, D-194). The app
icon is the **Lyre**: a neon lyre over an open book, magenta to cyan, on
midnight navy `#02031A` (`docs/brand/kuki-labu-lyre.svg`). The second
icon, **Book & Music**, is a book and a large note, centred together, on
deep indigo (`#2B3A9E` → `#3B1660`, `docs/brand/kuki-labu-logo.svg`).
Both keep their art inside the 66 dp safe zone. Each is an activity-alias;
the launcher switches when the reader leaves the app. Launcher sizes
are generated from the SVGs — never hand-edit the PNGs. The launch
screen shows the Lyre on its disc on pale sky (night blue `#14172A` in
dark mode); from Android 13 it follows the chosen style and icon. Nothing
draws until the settings are read (≤ 1 s), so the first screen never
flashes the default theme.

**Standard layer and signature.** All 20 presets share Liquid Glass's
sizes, positions, spacing and touch targets (`StyleMetrics`) and text
roles (`AppType`). Each theme's signature is its own: shapes
(`StyleShapes`), borders, material (glass, clay, brutal, sheen, flat),
shadows, decorations and their colours (`DecorColors`), and type
character (`StyleType`). A signature may change how a box is painted,
never the box: decorations never take layout space. Guarded by
`StyleMetricsBaselineTest`, `PresetMetricsParityTest` (device),
`StyleTypeTest`, `StyleTypeRulesTest`, `StyleShapesCharacterizationTest`
and the decoration colour tests.

## 5. Accessibility

TalkBack semantics on every control (descriptions in English, hymn
content read as text); focus follows reading order; nothing by colour
alone (the chorus is labelled); every gesture has a button
(paging ↔ ⏮ ⏭). With Remove animations on, auto-scroll moves about
three lines at a time and still ends on time (D-60).

## 6. Writing in the app

Plain English, sentence case, short labels that fit at 200 % font size.
Every UI string lives in `res/values/strings.xml`. The app is called
Kuki Labu (D-191).

## 7. Feature names

Use these names in code, comments, commit messages, issues and docs —
no work-label IDs ("P1-3", "TASK-7"). Decisions are cited as D-n
(docs/DECISIONS.md).

| Name | What it is |
|---|---|
| library | Book bar + hymn list (number / A–Z), Hymn of the Day |
| number-jump | Type a number (or "HB 145" in Search) → that hymn opens |
| reader | The lyrics page: verses, chorus, chords, text size, focus mode, keep-awake |
| search | One box over number, title, first line, lyric lines and writer, ranked |
| favourites | Starred hymns, in collections; with history and setlists on the Saved tab |
| history | The last 100 hymns opened |
| setlists | Named, ordered lists for a service; run mode walks through them |
| auto-scroll | The reader scrolls itself, timed per hymn |
| share-card | Verses shared as an image (lyric card) or as text |
| tunes | Solfa notation shown with a hymn |
| settings | Styles and themes, fonts, text size, backup, sync, updates, About |
| app-update | Settings › App › Check for updates: a newer signed APK from GitHub Releases |
| hymn-updates | Settings › Hymn updates: a newer sealed pack from Kuki-Labu-hymns, checked against a signed manifest |
| drive-sync | Opt-in Sync with Google: favourites, setlists, own chords and auto-scroll times through the reader's Drive app folder |
| backup | Save and restore user data as a "Kuki Labu backup" JSON file |
| entry | One hymn text placed in one book at one number; (bookId, number) is its key |
| pack-data | Build step packing the corpus into hymns-pack.json (`tool/pack_data.py`) |
| sealed-pack | The pack as an app carries it: hymns-pack.klp, AES-GCM sealed (`tool/PackSeal.java`) |
| publish-pack | Builds one hymn update's release assets (`tool/publish_pack.py`) |
| validate-data | The corpus validation gate (`tool/validate_data.py`) |
| golden-search | The fixed query → expected results set for search |
| ocr-import | OCR text → draft song files (`tool/ocr_import.py`, dry run by default) |
