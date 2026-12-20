# Design — the Kuki-Labu design system

This document owns the design constraints and the token system. The
visual identity itself (the look, the icon artwork, any re-skin) is
the design owner's work; when a design arrives, its tokens are wired
into `ui/theme/` against this document, and this document is updated
in the same change. Code reference: `app/src/main/java/com/kukilabu/
ui/theme/Theme.kt`.

## 1. Principles

1. **Readability beats beauty.** This app is read aloud, at arm's
   length, in dim or glaring light, by tired eyes. Every choice is
   tested against the Elder persona first (plan §1).
2. **Number-first navigation.** In church, hymns are found by number.
   The number path is always the shortest path.
3. **One hand, big targets.** All primary actions ≥ 48 dp, reachable
   in the lower two-thirds of the screen.
4. **Calm surface.** No cards-within-cards, no gradients, no motion
   that isn't helping someone follow the words.

## 2. Navigation model

Bottom navigation, 4 tabs: **Library · Search · Saved ·
Settings** (labels from string resources — D-13). Saved holds three
segments: Favourites, Setlists and History (D-40, D-43).
The reader is a pushed screen over any tab, addressed by entry key
(bookId + number — D-19), with prev/next hymn controls; opened from
a setlist, prev/next follow the setlist's play order instead.

**Moving between screens (D-87).** Opening the lyrics page, Theme or
Customize slides the new screen in from the right while the one
before slides out to the left, side by side, so two screens never show
on top of each other; Back — the key, the ← or the Back gesture, which
drags the same slide with the finger — slides it out to the right and
the one before back in, from any screen, a tab to the Library too.
Both take 300 ms. A tap on a bottom bar tab cross-fades in 150 ms; one
hymn's page to another's fades in 200 ms, a swipe having slid it into
place already. With Remove animations on nothing moves; in a
right-to-left language the slides mirror.

## 3. Screen specs (essentials)

- **Sheets:** every bottom sheet — Go to hymn number, the lyrics
  page's sheets and Settings' — has the same header (D-75): the title
  at the start, 22 sp SemiBold (the title role, D-78), a heading that
  wraps onto more lines rather than being cut; a × at the end, a 40 dp
  shape filled with the text colour at 10 % around a 24 dp icon in a
  48 dp touch target (round; square in Swiss, softly squared in
  Brutal, cut in Cyber); a ← before the title when the sheet goes back
  to another (Licences → About). No title has an icon. Every sheet has
  28 dp top corners. The × is the only way to close a sheet besides
  a swipe down, a tap outside or Back: no Done, Close or Cancel button
  at the bottom (D-76). Buttons that do something — Open, Check
  again, Try again, Download — stay, full width when alone.
- **Dialogs:** one style everywhere (D-77) — New setlist, Import,
  the import result, Rename, Delete setlist, Reset to default and
  Custom size: the frosted card, the title at the start, 22 sp
  SemiBold (the title role, D-78), a heading, then the body and any text field (full width, corners
  following the style), then 46 dp pill buttons: Cancel and the action
  in two equal halves, the action filled in the accent, or red for
  Delete and Reset; when large text would cut either label they stack
  full width, the action on top. A dialog with one button (the import
  result's OK) has it full width. The card is opaque: a glass style's
  frosted sheet as it looks over the dimmed page (Liquid Glass
  #EBEFF6), any other its raised container colour (D-181). An empty
  field's edge and an off switch's thumb and rim take the control
  outline — Liquid Glass slate #64748B, else the palette outline where
  it reads at 3:1, else the secondary text colour (AMOLED Mint sage
  #7AA393); Liquid Glass's off track is white at 70 %. A filled button
  that cannot be pressed yet is grey (text colour at 12 %, label at
  38 %); on dark styles Delete's label is the palette's on-error tone.

- **Library (Home):** book tabs on top, names only — the **book bar**,
  one size everywhere a book is chosen or filtered (D-72): 48 dp
  segments, the recommended touch size, in a 52 dp track (D-73),
  14 sp Medium growing with the font size, the segments growing
  taller with it; at least 6 dp each side of a label. When the full
  names do not fit, the selected book keeps its full name and the
  others go short (HBL, LDL, LCM), else all go short, and only then
  does the track scroll sideways (D-54, D-74); a screen reader always
  hears the full name — and pinned. Customizer › Book bar design
  can show each book as a pill of its own, 8 dp apart — and so
  Customize's tabs (D-155) and the sheets' choices, 40 dp pills 6 dp
  apart (D-162) — and Book bar
  height can make the segments a compact 40 dp — below the 48 dp
  touch size of principle 3, an owner's choice; 48 dp stays the
  default (D-113). Each book is a page: a sideways swipe on the
  list turns to the next or previous book and the tab follows at
  once, while the finger is still down, not after the page comes to
  rest (D-85); a tap
  on a tab slides there (jumps, with Remove animations on), so the
  tab and the page always agree; up and down stays the list's own
  scroll (D-69). Then a Continue card ("Continue · #93"
  + title; from another book "Continue · Houbungla #93", and when
  that does not fit the book's short name, "Continue · HBL #93", D-79)
  for the last hymn read; **"All hymns 517"** (18 sp
  SemiBold, the section role, D-78; the count 16 sp muted) with a compact 38 dp 1–9 | A–Z toggle
  (label capped at 1.15×, D-54); the hymns
  in one grouped panel: each row is the number (accent colour, one
  fixed-width column) and the title in Title Case (up to two lines),
  at least 52 dp tall, inset dividers, no chevron (D-39); Customizer ›
  Hymn list › Separate cards puts each hymn on a card of its own, 8 dp
  apart, on every hymn list (editorial themes stay flat, D-112). A round
  56 dp **#** button (bottom right, 16 dp above the dock; "#" in
  either order; the glyph sized in dp so it never outgrows the
  circle; a long press shows "Go to hymn number") opens the **Go to
  hymn number** sheet, titled "Hymn number": the book bar, the typed
  number (display, 45 sp), the
  title it will open with "Houbungla · Hymn 93" (or "No hymn 600" in
  red), a 3 × 4 keypad (blank · 0 · ⌫; long-press ⌫ clears) and a
  full-width Open (the 54 dp sheet button, D-76), grey until the
  number is a hymn (D-40). A swipe
  left or right across the sheet steps to the next or previous book
  (the number and title lean with the finger) and the typed number
  stays (D-67). The A Letter tab and its A–Z grid are gone (D-67,
  replacing D-52's); there is no fast-scroll rail either: it covered
  the titles and the sort
  toggle (D-52, replacing D-41's rail). Each book × order keeps its
  own scroll position (D-41). Hymn of the day is off
  by default (Settings › Show & hide › Home, D-167). Numbering gaps are
  shown honestly (missing numbers are simply absent — never
  renumbered).
- **Reader:** a floating top bar ← · number ▾ · Aa · ⋮ over the
  lyrics, which run edge to edge — under the status bar and under the
  floating dock, fading out beneath both (D-53). The **lyrics
  header** has three styles (Customize › Lyrics, or Aa; D-164), picked
  from three sketch cards (no "Default" pill; the chosen card's outline
  is the mark, D-166):
  **Compact** ("Number chip", default) — the number and ▾ in a 44 dp
  chip (the accent's tint; Neo-Brutal: its yellow with an ink border)
  with "Houbungla · ♪ Doh is C · m" beside it (13.5 sp, capped at
  1.15×), then the title across the full width and the
  tune/meter/scripture line; **Card** ("Title in a card"; stored as
  Comfortable, "Roomy" before D-164) — the book in spaced capitals, the
  title, the meta line and a "♪ Doh is C · m" tag in a card in the
  theme's card look (on Night, the tints, Manuscript and the dark
  layouts the setlist card's colours); **Classic** ("Big number") —
  centred: a big accent number ▾ between two hairlines, BOOK · ♪ key,
  the title and a small ◆ ornament. The title is always larger than the
  lyrics (Compact 1.15×, Card 1.26×, Classic 1.2×, at most 42 sp).
  Only Card keeps the number in the top bar, so the top-bar number's
  four styles (Customize › Lyrics) show for Card only; in Compact and
  Classic the bar's middle stays empty. Once the title scrolls under
  the bar it becomes a glass pill: one row with a 16 sp number and the
  title (every style), and a reading-progress line that shows only
  while auto-scroll is not active. The number
  (Compact: the chip; Classic: the big number; and the pill) opens the go-to-number
  same keypad sheet, on this book with every book a tab or a swipe
  away, in the Library's order (D-67, D-84; "No hymn 600" when missing; TalkBack
  "Hymn 2, go to number"); the picked hymn opens in place of this
  one. **Aa** opens the Reading sheet at half height (drag up for
  all of it; every sheet is the style's own page — its canvas and
  backdrop — so nothing shows through, D-156) as four sections with a
  hairline between them and no cards (D-184): each starts with a 20 dp accent icon and a 16 sp SemiBold heading, Text and
  Auto-scroll with their value at the end in a 26 dp badge with
  even-width digits (D-154, D-162), and a small muted caption (14 sp,
  a heading for TalkBack) names each control under it.
  One set of parts in the whole sheet (D-162): every control 40 dp
  tall in the theme's own shape, its label 14.5 sp Medium (SemiBold
  when chosen); only the chosen option and a Show chip that is on wear
  the solid accent (Neo-Brutal: its yellow with the hard shadow), the
  others the text colour at 6–9 %, never a hard-coded white. **Text**
  ("16 sp", like Auto-scroll's 2:30, D-163: Settings › Text size's
  round − / + buttons around a small accent A / slider / a big accent
  A — TalkBack says Smaller / Larger text —, then Line spacing Tight ·
  Normal · Relaxed = 1.3× · 1.5× · 1.8×), **Show** (on/off chips
  Sol-fa · Chords · G — only on a hymn with chords, D-64 — · Full
  chorus, label only: solid accent when on like Start delay's chosen
  Off, the quiet fill when off, no ✓ and no icon, D-163; then an Add /
  Edit chords row: plain piano icon · label · ›), **Auto-scroll**
  ("This hymn only" under the heading; this hymn's m:ss, −10s / +10s
  pills as tall as the round buttons and a 0:30–10:00 slider in 10 s
  steps, saved when released; then Start delay Off · 5s · 10s · 15s as
  a segmented track and "Reset to m:ss" as a quiet text button in line
  with the controls) and **Look** (Lyrics header — and, in the default
  layout, Verse and Chorus, D-165 —, Theme as tiles like the other
  choices — the accent tint and rim on the chosen one, D-162 —, Light ·
  Dark · Sepia · Aura, app-wide; a tile changes the theme only and
  keeps every customization, with no Undo to offer, D-177 — and
  Background as round swatches with their names under them, the chosen
  one ringed and its name in the accent: Auto · Sky ·
  Lavender · Cream · Mint · Night, kept when the theme changes). **⋮** opens the More
  options sheet: the hymn's number and title (up to two lines), then list rows
  Add to setlist · Add to collection · Lyric card · Share text · Copy
  (40 dp icon tile, label, ›; hairlines from the label start), Share
  chords and Import chords (one-line labels like the rest; TalkBack
  keeps "(.cho)") (D-182), and a tip about long-pressing a verse. Add to setlist marks
  a setlist the hymn is already in with ✓ Added in the accent instead
  of ⊕, and that row does nothing on a tap. Body at the user's text
  size; a line that wraps hangs 0.6 em in. Stanzas are 1.15 × the
  text size apart. In the default layout the verse and the chorus
  each have three styles (Aa › Look and Customize › Lyrics, sketch
  cards like the header's; D-165, D-166). Verse:
  **Inline** ("Number in line", default) — the bold accent number
  starts the first line at the lyric size, on its baseline, an en
  space before the words; **Drop** ("Big numeral") — a Playfair
  Display accent numeral from the first line's cap top to the second
  line's baseline (at most 64 sp; 0.78× in a hymn of ten verses or
  more) in its own column, the verses after it; **Label** ("Verse
  heading") — "Verse 2" in italic SemiBold accent at 0.84× the text
  size over the lines (no rule). TalkBack reads "Verse 2" in each.
  Chorus: **Band** ("Tinted band", default) — the accent's light tint
  (6 %, 8 % on a dark page) in the theme's 20 dp card shape, 6 dp
  wider than the lyrics each side, a 4 dp accent bar down its start
  edge, 🔁 (Repeat) before "CHORUS" and the lines 42 dp in (in line
  with the verse text past Drop numerals); **Bracket** ("Side
  bracket") — a thin accent [ beside plain lines under "CHORUS";
  **Card** ("In a card") — the theme's card (glass, clay,
  Neo-Brutal's border and hard shadow; on Night and the tints the
  setlist card's colours) a little wider than the lyrics, under
  "♫ CHORUS" (Fluent UI's Music Note 2, MIT). CHORUS is 13.5 sp
  spaced capitals (capped) and its icons, 🔁 and ♫, are 18 dp. The
  verse number and CHORUS take the accent while it reads 4.5:1 on
  the page, band or card, else the lyric colour. The other layouts keep a verse badge and a
  tinted chorus band with 🔁 (Repeat) in the number column. CHORUS is
  a word as well as colour (D-54). When the text repeats it after
  each verse, Full chorus (Aa › Show, or Settings › Show & hide; on
  by default, D-167) shows every repeat in full; off, only the first
  is in full and the repeats fold to a 48 dp row "CHORUS first line…
  ⌄" in the chorus's style (TalkBack "Chorus (folded)") that opens in
  place and folds back with ⌃. The lyrics end with the last
  verse: no source line (D-56; it was "Source: Houbungla, hymn 2",
  D-46); the book and number are in the top bar and each book's
  source is in Settings › About. With Show chords on (on by
  default, D-167; Aa › Show or Settings › Show & hide), a hymn whose data
  carries ChordPro chords shows each chord in bold accent at 0.72 ×
  the text size over the syllable it falls on; whole words wrap
  together, and TalkBack reads the lyric line, never the chord names
  (D-64). Only a line with chords gets the chord row; the others keep
  their plain spacing. The chord hugs its syllable (its row reaches
  0.12 em into the lyric's top leading, and the lyric's own box is
  1.25 em) and the space opens after the words instead: the line
  height's leading beyond 1.25 em, plus 0.3 em before the next line's
  chords (0.55 em at the default 1.5), and 0.35 em between the rows of
  a line that wraps, so each chord + lyric pair reads as one unit. In
  the default layout the verse number stays on the first line's
  words, under its chord row (Inline on the lyric row, Drop's numeral
  from that line's cap top; D-151, D-165); the chorus's label (with 🔁
  in the other layouts) sits above its lines, so it does not move. The reader's own chords (kept on the phone)
  take the place of the book's, and Show chords names their key
  (D-136). Aa offers Add chords (Edit chords once there are some),
  which opens the chord editor full screen: a bar with Delete (a soft
  red pill with the bin; grey while the hymn has none of the reader's
  own chords) and Done (D-159); stanzas
  labelled VERSE 1 / CHORUS only; every word a 48 dp button with its
  chord above it, or a faint "+" over a dotted underline where none is
  yet, and the word being edited a solid accent pill. A tap opens the
  chord sheet for that word — "Chord for “word”", a card with the word
  and the chord picked so far over it; Major / Minor (the big segmented
  track, Bar or Pills as Customize sets it); "Key": the twelve keys of
  that kind in a 2 × 6 grid (C D♭ D E♭ E F F♯ G A♭ A B♭ B; Am B♭m Bm Cm
  C♯m Dm E♭m Em Fm F♯m Gm G♯m); "In this key": the key's chords with
  their Roman numerals (I ii iii IV V vi vii°; i ii° III iv v V VI VII
  in a minor key, its major V added — B in E minor) in a 4-column grid
  ending in None; once a chord is picked, "Add to D": endings (7, m7,
  maj7, sus4, add9) and / bass with its bass notes; the last four
  used; then Remove (when the word has a chord) and OK at the end, no
  ✓. Nothing is saved until OK; a key alone means its I chord; OK is
  grey only while no key is picked. The ×, a swipe down or Back cancel.
  The key comes first from the reader's sheet, else the book's, else the
  sol-fa's ("Doh is B♭"), and is kept for the hymn once OK saves it, so
  the next word opens at "In this key"; with none known the sheet starts
  at Major / Minor ("Pick Major or Minor"). Delete asks "Delete all
  chords in this hymn?" (the app's dialog; "Every chord you added to
  this hymn is removed. This can't be undone.", or "… The book's own
  chords show again." when the book has some) · Cancel / Delete in red,
  then closes the editor with "Chords deleted"; sync carries the
  removal. Every OK is saved at once, so Done and Back only close, and
  closing turns Show chords on (D-137). ⋮ › Share chords (.cho) sends
  the chords on show as a ChordPro file named "2 Title.cho"; Import
  chords (.cho) reads one back (64 KB at most) when its lines fit the
  hymn's words, replaces the reader's own chords and offers Undo
  (D-138). Bottom dock (72 dp,
  in the Player Dock Style, D-47): ♥ · ⏮ · ▶ · ⏭ · ⛶, icons only
  (D-127): ⏮ / ⏭ open the adjacent **existing** hymn (the setlist's
  neighbours during a run) and TalkBack names its number, "Next hymn,
  3"; ▶ is a 56 dp circle (a squircle in Squircle Studio) and the side
  buttons 48 dp. Customize › Lyrics picks the side buttons' look apart
  from the dock (Next / Previous, D-153: Soft Disc, the default, the
  white disc; Glyph, bare rounded double triangles ◀◀ ▶▶ at 34 dp in
  the text colour, no bar or box; Squircle, a solid deep-navy squircle
  of the accent, 16 dp corners, the icon white; Connected, ⏮ ▶ ⏭ as one
  group 4 dp apart, the side segments in the accent's tint with round
  outer and 8 dp inner corners, a pressed side widening outward by
  8 dp; the Customizer's tiles show ⏮ · ▶ · ⏭ in each) —
  it holds for − and + during a run too, and a side button with
  nothing that way dims to 40 % — and ▶ / ❚❚ and ■ share one look
  (Play / Pause / Stop), ■ at 48 dp (D-133). The four dock styles
  (D-134): Floating Glass, a 36 dp-corner bar with a soft shadow just
  outside it and a 1 dp light along its top, the progress line inside
  its top edge and the buttons 3 dp lower; Split 3-Pod, three 64 dp-tall pods (♥ and ⛶ / ■ in
  circles, the player in a pill with the progress line along its
  top), all three shrinking together to as little as 52 dp on a
  320 dp screen so the buttons keep their size; Neo-Brutal, a 2 dp ink frame on a solid card with a 4 dp hard
  shadow, the progress a 5 dp bar along its top and the buttons 3 dp
  lower; Frameless, no box and
  no rule, the lyrics fading out under the buttons and a thin progress
  line above them. Swipe and edge taps page too. A sideways
  drag moves the page with the finger and the neighbouring hymn
  (header and first verses) comes in beside it, 16 dp apart; past
  35 % of the width or on a fling the page slides on and that hymn
  opens, otherwise it springs back; at the first or last hymn the
  page stretches at most 12 % and springs back. With Remove
  animations on, the page holds still and a 96 dp drag turns it on
  release (D-68). ♥ answers
  with a snackbar "Added to favourites · Undo". While auto-scroll
  runs the top bar steps aside and the dock becomes − · ⏮ · ❚❚ · ⏭ · +
  (− shorter, so faster; + slower; 10 s a step, kept per hymn), with
  its progress line the only one on screen and no caption: the start
  countdown (3 · 2 · 1) and, for 1.5 s after − or +, the new total
  ("⏱ 2:20") show in a chip just above the dock, and ❚❚ speaks the
  time left. ⏮ / ⏭ during a run open that hymn and its run starts
  after the countdown. Customize › Lyrics › Auto-scroll buttons keeps
  − / + (the default) or picks Skip icons: ⏮ · replay 10 · ❚❚ ·
  forward 10 · ⏭, music player order, replay 10 doing −'s job and
  forward 10 +'s, with the same names for TalkBack and the same total
  chip; its two tiles show a running dock in miniature, the progress
  line on top (D-160). A touch or a drag pauses it and the dock reads
  ♥ · ⏮ · ▶ · ⏭ · ■ in both — ■ stops the run (D-53, D-127).
  Focus mode leaves only a 44 dp ⤡ at bottom right (16 dp in, above
  the navigation bar), which fades to 40 % after 3 s and comes back
  on any tap; the lyrics keep 80 dp clear under their last line, and
  with the top bar gone the book label leads with the number,
  "2 · HOUBUNGLA" (Card; Compact's chip and Classic already show it;
  D-54, D-164). A setlist run shows
  "2 of 5 · Sunday Service · Exit" above the header (the place first,
  so a long name never hides it, D-79) and, after the lyrics, "Next
  in setlist · 7 Title · 3 of 5 · Houbungla · Next ›" (on the last
  hymn "Setlist finished · Done"; from 150 % font size Next › sits
  under the title, which may take two lines). With
  Settings › Auto-scroll › Next hymn automatically on (off by
  default, D-62), a run that reaches the end counts down on that card
  — "Next in 30 s", as long as one more screen takes at the run's
  pace, 5 s to 2 min — then opens the next hymn, which starts
  auto-scrolling by itself after the usual start delay; a tap on the
  card goes at once, a finger on the page stays. Long-press a
  verse or the chorus for a sheet with its lines and Lyric card ·
  Share text · Copy as More options' rows (D-182). The lyric card sheet's preview is the image
  that will be shared (same renderer, at most 298 dp tall with 40 dp
  beside it). The eight colours are cards side by side, the neighbours
  peeking in smaller and faded; the card a swipe settles on is the
  colour (D-128). Under them a dot per colour in its own gradient (the
  chosen one a wider pill with a 2 dp accent ring; 48 dp tall targets,
  radio buttons named by colour for TalkBack) jumps on a tap, and the
  colour's name sits below. Then a chip per section: the chosen one
  "Verse 2", the others only their number, the chorus always "Chorus",
  so 1 · Chorus · Verse 2 · 3 · 4 fits across; TalkBack reads each
  whole label, and a row that still overflows keeps the chosen chip in
  view and fades the edge it scrolls on (D-130). Then the sizes 4:5 Post · 9:16
  Story · 1:1 Square (with large text the name, then the outline,
  steps aside; the chosen size's name is beside "Size"), then Share
  image. It
  opens with the colour and size of the last shared card (default
  Ocean · 4:5). The card (1080 px wide): number badge 132 px, title
  54 px bold on up to two lines, "BOOK · SECTION" 30 px in the
  accent, lyrics auto-fitted (4:5 from 66 px, 9:16 from 76, 1:1
  from 58, never below 34) beside a 9 px accent bar, then a divider,
  the sol-fa pill and a small "Kuki Labu" wordmark (D-47, D-48).
- **Search:** big "Search" title; one 56 dp field ("Number, title
  or lyrics", 16 sp, whole at 200 %, D-79) with a round clear button; the book bar All ·
  Houbungla · Ladeilhen · Lachom (the Library's, solid accent on the
  selected filter) exactly as wide as the field and the cards, on the
  same 14 dp lines (D-72). Each filter is a page: a sideways swipe
  below the bar moves to the next or previous filter and the bar
  follows at once (D-85); a tap on a filter slides there, so the bar and the page
  always agree (D-70).
  Before typing: **Recent** query chips (✕ each; Clear → Undo) and
  **Recently opened** (the last four hymns from History; the book
  under each title, 14 sp muted). Results as
  you type (debounced 120 ms), grouped under a header in spaced
  capitals with a count (D-79) —
  **Hymn number** (a bare number lists that number in every book),
  **In titles**, **In lyrics**, **Writer or composer** and
  **Ignoring spaces** — 25 rows per group, then "Show all N". Title
  matches are accent bold; lyric rows show `Book · "line"` with the
  matched words on a soft yellow marker. A zero-result search shows
  the empty-state card (a search-off icon, “No matches for “…””, the
  spelling hint) with a did-you-mean suggestion as its one filled
  button when a close vocabulary word exists (D-42, D-180); a number
  with no hymn ("No hymn 93.") gets the same card.
- **Saved:** big "Saved" title; underline tabs Favourites |
  Setlists | History (50 dp tabs, labels 16 sp Medium whether chosen
  or not, the chosen one in the accent over a 3 dp bar under its
  label, on a faint divider — D-52; collections were folded into
  setlists). The tabs share the width equally when the labels fit;
  at large font sizes each takes its label's width, and when even
  that is too wide the row scrolls sideways, Material's scrollable
  tabs, the chosen tab brought into view — never "Favouri…" (D-79). Each tab is a page:
  a sideways swipe below the tabs moves to the next or previous tab
  and the bar follows at once (D-85); a tap still slides there (D-70). Favourites and
  History share the Search panel rows and the same book bar (All ·
  Houbungla · Ladeilhen · Lachom, D-72); favourites in book + number
  order, the heart removes with Undo, and a tip card ("♡ Tip: tap
  the heart on any hymn to save it here." with ×) sits below the
  list until closed once; it stays closed, even after Reset (D-52).
  History is grouped **Today · Yesterday · Earlier**; each row has
  "Houbungla · 10:31 PM" (or the date) under its title, so the title
  keeps the row's width; Clear history → Undo. Setlists: New setlist and Import,
  then cards (count, first two hymns, round Play); a setlist opens
  in place with "← All setlists", Play, numbered hymns (the play-order
  badge, the title and "No. 93 · Houbungla" under it, D-180; drag the
  handle to reorder: the row lifts with an accent outline, follows the
  finger, neighbours slide past it, the list scrolls at its edges, and
  the new order is saved once when let go, D-61; a tap on the handle
  still opens Move up / Move down / Remove for TalkBack and Switch
  Access) and Share · Rename · Delete. Pop-up menus (that one, and a
  collection chip's long-press Rename · Delete collection) are opaque
  cards in the style's corners with a soft shadow; the destructive
  last row sits under a hairline, Delete collection in red (D-180). Empty
  states are an icon card with a title and one line on what to do
  (Favourites: Browse Library). Segment tracks never cut a label:
  equal widths when they fit, natural widths when not, and they
  scroll sideways as a last resort (D-40, D-43).
- **Settings:** big "Settings" title (a small title bar fades in on
  scroll), then the groups straight away — no Preview card; the Text &
  spacing sheet has its own (D-86). Groups: Sync (one row: Google's
  colour G on a white tile and "Sync with Google", a small badge on the
  G once signed in — green ✓ synced, accent sync symbol syncing, red !
  needs attention — → the Sync with Google sheet: signed out, a pitch
  card and Google's white "Sign in with Google" button; signed in, the
  account card, a status card with "Favourites · Setlists · Chords",
  Sync now / Reconnect beside Sign out, red Delete cloud backup under
  them; D-157), Appearance (Theme
  → the style grid alone (D-65) · Customize theme → the Style
  Customizer — its only entry — with a "Custom" pill once something
  is changed (D-54, D-65); no separate preview — its tabs and every
  tile are drawn in the draft theme (D-161) — and its tabs Surface ·
  Sliders · Icons · Lyrics are pages a sideways swipe turns, the
  selected fill sliding with the finger, each tab keeping its scroll,
  the track drawn in the draft theme (D-155); Reset · Apply at the
  foot: Apply is quiet (Reset's look, does nothing) until something
  changes, then filled; a tap saves for the whole app and stays on
  the page, Apply going quiet again; Back with unapplied picks asks
  "Discard theme changes?" (D-161); a chosen Lyrics or Slider bar style tile shows by its
  accent outline, fill and label alone, no ✓ (D-158); no card has a
  caption under its title or a "Preset default · …" note: a card on
  its preset shows the preset's own option chosen (none when the
  preset's value is not a tile), and "Use preset default" shows by
  the title once the card is changed; the Home sections are in
  Settings › Show & hide (D-167) ·
  Font → font sheet · Haptic feedback switch, on by default, D-56),
  Reading
  (Text & spacing → sheet: its own preview, text-size slider 10–40 sp
  between −/A and A/+, value pill → type a size, line spacing 1.3× ·
  1.5× · 1.8×, no caption; App text size → sheet: five tiles side by
  side, 80 % · 90 % · 100 % · 115 % · 130 %, each an "Aa" drawn at a
  fixed 15–29 dp over its number, the chosen one with the accent rim
  and tint of the sheets' picture tiles (Neo-Brutal: its yellow), no
  caption; the numbers drop their % sign only when they do not fit,
  and shrink only on a phone too narrow even for that (D-167) — of the
  phone's font size for menus, lists, buttons and titles, the
  lyrics keeping their own size, D-114; Auto-scroll → sheet: default duration −/m:ss/+ over a
  0:30–10:00 slider, Start delay Off · 5s · 10s · 15s, Next setlist
  hymn automatically switch with a caption, D-62; Show & hide (an
  eye icon) → sheet of switches in two captioned cards: LYRICS PAGE —
  Keep screen on, Show sol-fa, Show chords, Full chorus (the last
  three the same settings as the lyrics page's Aa › Show chips) —
  and HOME — Show Hymn of the Day, Show Continue card; all on by
  default but Show Hymn of the Day, D-167), Backup (filled download / upload icons, D-157; Save a backup → the phone's Save dialog with a
  dated name, "Kuki-Labu backup YYYY-MM-DD.json"; Restore a backup →
  pick a file → a dialog that says what the file holds ("It holds 12
  favourites, 2 setlists and your settings. Anything this phone
  doesn't have is added; nothing is removed." — plus that the looks
  and reading settings become the backup's when it holds them) ·
  Cancel / Restore, then a snackbar with what was added, or that the
  phone already had it all; a file that is not a backup, from a newer
  app, too large or unreadable says so in the snackbar and changes
  nothing; D-140), App (App icon → a sheet of two picture tiles,
  Lyre (default) and Book & Music, the chosen one in the accent; the
  row's tile is the chosen icon; D-168 · Check for updates → App
  updates sheet · Hymn updates (an open book with a round download
  badge, apart from Check for updates' phone, D-178) → Hymn updates
  sheet ·
  About → About sheet: app version, data version, Free · Offline,
  a note on where the hymn texts come from (KBC's printed church
  hymnbooks, scanned, read by OCR and checked by hand; D-131), then
  per-book credits with See book, Source code on GitHub,
  Open-source licences → the Licences sheet and offline licence
  texts, titled SIL OFL 1.1, Apache 2.0 and MIT (the Fluent chorus
  icon); import-failure
  message when present). Settings sheets share one style: 28 dp top
  corners, the shared sheet header, 54 dp buttons (two side by side
  at 1 : 1.45) (D-49). Rows measure instead of squeezing: when "title + 12 dp +
  value" fits, the value sits at the end of the row; when not, it
  moves under the title (14 sp) and the title wraps at word breaks —
  never "Auto-sc | roll" at a large font size. The small title bar
  gets a 1 px hairline and a soft shadow once it shows (D-52).
  **Reset to default** is a card row at the very bottom: a 40 dp red
  icon tile and the red title only, at the other rows' 62 dp and title
  size (D-129); it
  confirms in a dialog that says what goes back ("Theme, font,
  haptic feedback, reading and auto-scroll settings go back to
  default. Your favourites, setlists and history stay." · Cancel /
  Reset) and then offers **Undo** in a snackbar (D-44, D-52).
- **Haptic feedback (D-56):** Settings › Appearance › Haptic
  feedback, on by default; off, the app never vibrates. When on, the
  phone's own Touch feedback setting still applies. Keypad digits,
  letters and ⌫ give a light key tick and Open a firm tap; ♥ (lyrics
  page, and removing a favourite in Saved), the auto-scroll ▶ / ❚❚ /
  ■ / − / + and ⏮ ⏭ to the previous or next hymn give a tap;
  a long press on a verse or chorus (share) and on ⌫ (clear) gives a
  long-press buzz; switches give on / off feedback; another tab,
  filter chip or lyrics header picked gives a segment tick; a slider
  ticks at each step it passes (1 sp, 10 s, 2 dp). *The lyric-error link is a Phase 4 completion task.*
- **Sliders (D-59):** every slider (text size, auto-scroll duration,
  the Style Customizer's glass blur) shows its value in a pill-shaped
  bubble over the thumb while it is dragged — "22 sp", "4:30",
  "16dp" — in the theme's primary with onPrimary text, kept inside the
  track's width and gone when the finger lifts; TalkBack reads the
  value from the slider, not the bubble. Taps and drags map through
  the same 12 dp inset the track is drawn with, so the drawn ends are
  the range's ends on every screen density.
- **Under the dock (all four tabs):** the tab screens run under the
  floating dock. Each list ends with the dock's height + 26 dp of
  room (the Library + 84 dp, for the # button), so its last row
  scrolls fully clear of the dock, and the content fades out from
  46 dp above the dock to nothing at the bottom edge. Undo snackbars
  sit just above the dock (D-52).

## 4. Tokens

**Type.** Inter by default; Settings → Font offers 20 bundled
families, and the one picked draws the whole UI, titles included.
Every family bundles Regular, Medium, SemiBold and Bold (D-78), so
each weight draws as written — before, SemiBold drew Bold and Medium
drew Regular. New weights come from the same Google Fonts files as
the rest. Every bundled font is subset to Latin by
`tool/subset_fonts.py` (D-55), except the families with a Reserved
Font Name, which stay as published: run it on a new or replaced font
before committing, and add the family's copyright line to
`res/raw/ofl_1_1.txt`. CI fails a font that skipped either step.

**Text roles** (`AppType`, D-78, D-81: the Material 3 type scale's
sizes and line heights): display 45/52 sp SemiBold (the big
numbers: the Auto-scroll time with even-width digits, the keypad's
typed number, a new version) (D-83) · screen title
28/36 sp SemiBold (Search, Saved, Settings; Bold in Brutal) ·
headline 24/32 sp SemiBold (the keypad's keys; the number in More
options' tile, held at 24 dp, 22 dp from three digits, whatever the
font size) (D-83) · title
22/28 sp SemiBold (every sheet and dialog, Theme, Customize, an open
setlist's name, the small title bar shown on scroll) · section 16/24
sp SemiBold (section headers, a label over a control) · spaced
capitals 12/16 sp SemiBold, 1 sp apart · button 14/20 sp Medium
(buttons and Saved's tabs) · a row's main line 16/24 sp Regular,
Medium when it names something you open (a setlist, a link) · body 16/24 sp Regular (messages, empty
states) · supporting 14/20 sp Regular (a row's second line, notes,
tips, captions under a control) · label 14/20 sp Medium (chips, small
buttons, value bubbles, counts) · small label 12/16 sp Medium (the
bottom bar's tabs, growing with the font size only to 20 dp; a pill's
word; a theme card's name; a count in a badge) (D-82) · caption 12/16
sp Regular (footnotes, slider ends) (D-79) · Hymn of the Day label
11 sp SemiBold, 0.9 sp apart, and title 14.5 sp SemiBold, and a book
tag 11 sp Medium, over the body line height (the sizes they were drawn
at by hand, now roles). Outside the reader, sizes are not set by hand
any more (D-82, D-83); the Font row's "Aa" is fixed like an icon. The hymn number in the lyrics page's top bar is 28 sp,
16 sp in the pill (D-83). Titles sit at the start, never centred.
Weights follow Material 3: titles SemiBold; buttons, tabs, chips and
row names Medium; body Regular. No role adds letter spacing except
the spaced capitals (D-81). Bold and heavier stay for the hymn
text on the lyrics page, the hymn number in its top bar, the Brutal
style and the Style Customizer's own previews. A title is worded to
fit one line at 200 % font size (Licences, Import setlist, Reset
settings?, Custom size, Customize). At 200 % no label on a control
is cut with … (D-79): a label is worded short ("Auto-scroll",
"Repeat chorus", "Remove", "Next hymn automatically"), a long name
gives way to its short form (HBL), a tile's label takes two lines,
an icon's label steps aside (`FitRow`), or a row of tabs scrolls.
Long content — a hymn title, a setlist's name — may still end in …
where its row has a fixed height.

**Reader scale.** 16 / 19 / 22 / 26 / 30 / 34 sp (six steps,
user-selectable, live preview in Settings → Text & spacing; 16 sp
until one is chosen, D-187), line height selectable
in three steps (1.3 / 1.5 / 1.8, default 1.5, beside the size
control in Settings → Text & spacing), stanzas 1.15 em apart (D-46; the gap follows the system font size with the text, D-94). UI text follows the Material 3 type scale, times Settings → App text size (default 100 %; with the phone's font size it stops at twice the standard size, D-120), which the lyrics, their header title and the Text & spacing preview ignore (D-114); an open sheet or dialog keeps its window as it changes (D-179), and a new size fades in over 220 ms over a picture of the old one while a sheet's height glides to fit, at once with Remove animations on (D-185). The app
respects system font scale up to 200% without clipping — verified by
`ReaderFontScaleTest` (docs/ARCHITECTURE.md §8): at the 40 sp maximum with
the font scale at 200%, every lyric line wraps inside the screen at
the top and the end of a hymn, and the top bar's number and the dock
stay on screen (D-63).

**Colour.** Three token sets in `Theme.kt`:
- Light — paper `#FCFCF7`, surface `#F3F2EA`, ink `#1A1A1A`,
  primary `#315C2B`
- Dark — true black `#000000` (AMOLED), surface `#121212`, ink
  `#F2F2EC`, primary `#9CC184`
- Sepia — paper `#F4ECD8`, surface `#EBDFC6`, ink `#3B2F2F`,
  primary `#7A4A21`

**Contrast rules:** reader body ≥ 7:1 (stricter than WCAG AA —
elders); other text and accents ≥ 4.5:1. `ContrastTest` (JVM, runs in
CI with `./gradlew test`) measures every theme preset with the WCAG
relative-luminance formula, translucent tokens composited over what
they sit on (D-57); glass is measured as painted, the frosted tint
and each sheen stop over the canvas, because the blur ignores a
surface's fill (D-95); where the blur is off (Android 7–11) glass
paints that frosted colour as a solid scrim, so the same ratios hold.
Lowest ratio of each pair across all 20 presets
and the five lyrics-page backgrounds; the rows from "Chosen card
border" down are the Customizer's choices, measured on every preset,
accent, card style and badge style by `CustomThemeRegressionTest` and
`ReaderLayoutColorsTest` (re-run 2026-12-16):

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

A token change that misses a floor fails the build — there is no
excuse for asserting contrast without measuring it, as a code comment
once did.

**Icons.** The default pack (Music Studio) draws Material Symbols
Rounded at weight 400 and optical size 24, kept as vectors in
`Symbols.kt` (written by `tool/material_symbols.py`; no icon font, no
network). Icons are outlined; the filled twin marks a state that is
on: the selected bottom tab, a saved heart and the play controls. The
Library tab is an open book (`menu_book`). Arrows, back, Backspace,
the queue and Open in new mirror in right-to-left layouts. All six
packs draw the same Symbols style; a pack chooses only its five tab
icons and its favourite mark (D-132), so switching packs never mixes
families. The app's own controls (close, play, sheets, Settings rows)
are the same in every pack. The Material Icons library is no longer a
dependency.

**Icon and splash.** The app icon is the Lyre (D-168): a neon lyre
over an open book, magenta to cyan, on midnight navy `#02031A` with a
violet glow. Its source is `docs/brand/kuki-labu-lyre.svg` (1024 ×
1024, the lyre optically centred), with a 512 px PNG for store
listings. The launcher icon is generated from that SVG: an adaptive
icon whose foreground is the whole logo in the middle two thirds (a
PNG per density — its glow cannot be a vector drawable), whose
background is the navy and its glows (a vector drawable), a flat
monochrome silhouette for Android 13 themed icons, and square and
round PNG fallbacks for Android 7.x.
The second icon, picked in Settings › App icon, is Book & Music: the
owner-supplied open book with a music note, colourful pages and a
white note on deep indigo (`#2B3A9E` → `#2A1F7A` → `#3B1660`, chosen
by the owner from five mockups, D-124; before it a light sky
`#E4F0FF` → `#F4EEFF` → `#FFF4F8` that blended into light wallpapers,
and first a glowing art on navy `#00031F`). Its source is
`docs/brand/kuki-labu-logo.svg`, generated the same way with the
indigo gradient as its background. Each icon is a launcher entry of
its own (an activity-alias of MainActivity) and exactly one is on; the
launcher switches when the reader leaves the app. Regenerate every
size from the SVG when a logo changes — never hand-edit the PNGs.
Splash = icon on the theme background, no text. All artwork original
or public-domain — no stock hymn art. *Status: icon done (D-38, light
sky D-66, deep indigo D-124, Lyre D-168); splash done (D-58).*
The launch theme (`Theme.KukiLabu.Starting`) shows the Lyre centred
on its disc (`launch_icon_disc_lyre`, `#0B052E`) on a pale sky
(`#F2F0FF`) with dark bar icons —
Android 12+ draws it as the system splash, older phones as the window
background. From Android 13, with Book & Music picked, the launch
screen shows its logo on its indigo disc (`launch_icon_disc`,
`#2A2A8A`); before that Android draws the launch screen before the
app runs, so it shows the Lyre whatever the pick. Nothing is composed until the saved settings are read (at
most 1 s, then the defaults), so the splash shows through until the
first screen draws in the chosen theme instead
of flashing the default one; then the window takes the style's canvas.
On a phone in dark mode the launch screen is night blue (`#14172A`,
from the book logo's navy) with light bar icons and the logo on the
same disc (D-121, D-124). Up to
Android 12L it follows the phone's dark mode, which Android reads
before the app starts; the app's own light or dark comes from the
chosen style. From Android 13 the app asks Android for the style's
light or dark launch screen for next time, and the window behind it
takes the same colour; Legacy Dynamic colour keeps the phone's
(D-123).

**Standard layer and signature.** A theme is a palette plus a
signature. The standard layer is shared by all 20 presets and equals
Liquid Glass: the sizes, positions, insets, spacing and touch targets
in `StyleMetrics` (screen title, list rows, dock, Hymn of the Day and
Continue cards) and the text roles in `AppType`. The
signature is each theme's own: control shapes and radii (one table,
`StyleShapes`), borders, the surface material (glass, clay, brutal,
sheen, flat), shadows, decorations and their fixed colours
(`DecorColors`: glass sheet, dialog and rim, Linear sheen and aura,
collapsed title bar, Liquid mesh; Liquid Glass, Spatial Glass and
Linear Dark keep the standard set; iOS Aura, Sakura, the Liquid Glass
card style and the Glass Pill dock take theirs from the theme's own
palette, with mesh glows and dock sheen faded only as far as text
needs, and Royal Gold and Sunset take their sheen and aura from it),
accent behaviour, and its typography character in `StyleType`: the
number font and heavier weights on display titles only (screen, Hymn
of the Day and Continue titles; a heavier title that would be cut short
drops to its role's weight). A signature may change how a box is
painted, never the box: decorations are drawn behind or over it, or in
its existing padding, and never take layout space. So the editorial
look keeps its flat rows and full-width dock bar, but the rows' text
and the dock's tabs sit where the panel rows and the floating dock put
them; the Linear indicator, the Cyber underline, the accent dots and
the editorial hero bar are drawn, not laid out. Dock material follows
the card surface (signature); only the dock's sizes are shared.
`StyleMetricsBaselineTest` holds the shared values at Liquid Glass's,
`StyleTypeTest` each theme's typography character and
`StyleTypeRulesTest` its limits, `PresetMetricsParityTest` (device)
every theme's positions against Liquid Glass's,
`StyleShapesCharacterizationTest` its shapes, and `DecorColorsTest`,
`PaletteDecorTest`, `PaletteGlassTest` and `LinearSheenTest` its
decoration colours.

## 5. Accessibility

TalkBack semantics on every control (content descriptions in English;
hymn content read as text); focus order follows reading order; no
information by colour alone (the chorus is labelled, not just
styled); every gesture has a button alternative (tap-edge paging ↔
visible prev/next buttons); reduced motion respected by auto-scroll:
with Android's Remove animations on, the lyrics move about three lines
at a time instead of gliding, and still reach the end on time (D-60).

## 6. What this document is not

It is not a mockup and not a re-skin. When the design owner delivers
a visual direction, it lands as: new token values in `Theme.kt`, the
measured contrast table re-run, screenshots in the PR, and this
document updated — the constraints above (contrast floors, reader
scale, target sizes, number-first navigation) are the contract the
design works within.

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
