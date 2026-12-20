# Changelog

All notable changes to Kuki-Labu. Format follows Keep a Changelog;
versions are the app's (semver). Data changes are noted per release —
the hymn corpus has its own `dataVersion` in `data/manifest.json`.
The release workflow takes its notes from the top section of this
file, so keep the newest release first.

## [Unreleased]

### Changed
- The app is called Kuki Labu everywhere: on the website, in backup messages and in the backup file name.

## [1.0.1] - 2026-12-20

### Fixed
- Sign in with Google: when Google refuses the sign-in, the app now says why (with Google's error code) instead of closing without a word.
- App updates: the button says Download, so it fits with a large phone font.
- App updates: What's new shows whole sentences instead of lines cut mid-sentence.

### Changed
- The website is now a download page with screenshots: https://alalkipgen.github.io/Kuki-Labu/

## [1.0.0] - 2026-12-20

The first public release. 0.0.1 was a draft build of the same
changes, for checking on phones, and was never published.

### Added
- **Collections in Favourites:** group your favourite hymns, such as
  Christmas or Youth night. A hymn's ⋮ › Add to collection ticks the
  collections it is in or makes a new one; a hymn in a collection is a
  favourite too. Saved › Favourites shows a chip for each collection
  (long-press to rename or delete, with Undo), and a collection's rows
  can be taken out of it while staying favourites. Un-favouriting a hymn
  takes it out of its collections, and Undo puts it back in them.
  Collections are in backups and sync with Google Drive.
- **Hymn updates:** Settings › App › Hymn updates checks for new and
  corrected hymns and, if you choose, downloads them — no app update
  needed. Each update is signed and checked before it is added;
  favourites, history and setlists stay as they are. It never checks or
  downloads by itself.
- **Sync with Google Drive (optional):** Settings › Sync › Sign in with
  Google keeps your favourites, setlists, your own chords and per-hymn
  auto-scroll times the same on all your phones, in a hidden app folder
  of your own Google Drive (the app sees nothing else there). It syncs
  by itself when you leave or open the app, daily, or with Sync now;
  ⋮ › Sign out stops it, and Delete cloud backup removes the copy from
  Drive and stops your other phones. Needs Google Play services; the
  app works fully without it. About › Privacy policy says exactly what
  it uses and keeps (alalkipgen.github.io/Kuki-Labu/privacy.html).
- **Backup:** Settings › Backup › Save a backup puts your favourites,
  history, setlists, your own chords and your settings in one file,
  wherever you choose (phone, Drive, a USB stick). Restore a backup on
  any phone adds what it lacks and removes nothing; no account or
  internet needed.
- **Your own chords:** Aa › Add chords opens a chord editor — tap a
  word and pick a chord from the hymn's key (it starts from the sol-fa
  "Doh is …"), add 7, sus4 or a bass note. Chords stay on your phone,
  show above the lyrics with Show chords, and never change the book.
  Settings › Reading has the Show chords switch too, under Show sol-fa.
- **Share and import chords:** ⋮ › Share chords (.cho) sends a hymn's
  chords as a ChordPro file; Import chords (.cho) brings a friend's
  file in, with Undo.
- **Hymn list layout:** Customizer › Sliders › Hymn list shows every
  hymn list as one panel (as before) or each hymn on a card of its own.
  The choice stays when you switch theme presets.
- **Book bar design and height:** Customizer › Sliders shows the book
  bar (Library, Go to hymn number, Search, Saved) as one bar or a pill
  per book, with segments 48 dp (as before) or a compact 40 dp. Both
  stay when you switch theme presets.
- **App text size:** Settings › Reading › App text size makes menus,
  lists, buttons and titles 80 %, 90 %, 100 % (as before), 115 % or
  130 % of your phone's font size, up to twice the standard size in all
  (a phone already at 200 % keeps its own size). The lyrics keep their
  Text & spacing size.

### Fixed
- **Cancel a download:** one tap on Cancel now stops a hymn update or
  app update download. A download that was slow to answer could show
  its progress again after Cancel, as if it were still running.
- **Hymn updates:** an update whose signature is missing is now refused
  ("Couldn't verify this update") instead of being shown as up to date.
- **Share chords:** when the chord file can't be saved (a full disk),
  the lyrics page now says so instead of the app closing.
- **Restore a backup:** a backup holding no setting this version knows
  (from a newer app, or edited by hand) now leaves your settings as
  they are; it used to put looks and reading back to their defaults.
- **Full phone:** when a hymn update or app update can't be saved
  because the phone is out of space, the sheet now says so; it used to
  say the connection dropped.
- **Sync with Google:** the Merge or Replace question and the Delete
  cloud backup question stay open when the phone is turned, and Delete
  cloud backup finishes even if you leave Settings straight away.
- **Lyrics page dock:** ⏭ has its soft circle again, like ⏮; it went
  missing once the next hymn was found a moment after the page opened.
- **Themes in the lyrics page's Aa sheet:** Light, Dark, Sepia and Aura
  now change only the theme and keep your customizations (card style,
  accent, corners and the rest); they used to reset them, with a short
  Undo. With the old Dynamic colour on, a tile now changes the page too.
- **App text size:** choosing a size no longer makes the whole screen
  flash. The sheet stays open, and the new size fades in over a moment
  (the sheet's height glides to fit) instead of every label on screen
  jumping at once. With Remove animations on it changes at once.
- **Chord editor:** its labels and buttons now follow Settings › App
  text size like the rest of the app.
- **About › Hymn books:** a public-domain book now shows its rights
  label instead of none, and a book the owner publishes with credit to
  its publisher says so.
- **Chords over the lyrics:** each chord now sits right over its word,
  with the space after the line instead of between a chord and its
  words, wrapped lines get the same gap, and the verse number stays
  beside the words rather than the chords.
- **Launch screen in dark mode:** on a phone in dark mode the app now
  opens on a dark night-blue screen, the logo on a round disc, instead
  of flashing the light sky. From Android 13 the
  launch screen follows your chosen style instead: dark for a dark
  style, light for a light one, whatever the phone's mode (from the
  second start after a change).
- **Dynamic colour in dark mode:** settings kept from the old Dynamic
  theme no longer put light text on Liquid Glass's light background
  when the phone is dark; the background and glass take the
  wallpaper's dark colours (and a dark style's background the light
  ones in light mode).
- **Customizer with large text:** at a large phone font size each card's
  title no longer shrinks to one letter a line; the preset note moves
  under the title instead.
- **Custom text size:** the size in the box is now selected when it
  opens, so typing a new size replaces it. Before, the first digit was
  silently ignored because the cursor sat in front of the old size.
- **Lyric card:** the section chips (Verse 1, Chorus …) are full 48 dp
  touch targets.
- **App updates:** the "View release on GitHub" links are full 48 dp
  touch targets.
- **Settings file damaged:** if the settings file cannot be read (for
  example after a bad restore), the app now starts with the default
  settings instead of closing at every launch.
- **Saving a change:** a setting, favourite, History or setlist change
  is no longer lost when you leave the screen right after the tap, and
  a full phone storage no longer closes the app.
- **Focus mode in a setlist:** turning focus mode on no longer jumps
  the lyrics one verse ahead; the verse you are reading stays put.
- **Quick double taps:** tapping ← twice no longer leaves a blank
  screen, and tapping a hymn twice opens it once (one ← brings you
  back).
- **Lyric card:** if the image cannot be made (phone storage full or
  low memory) the app now says so instead of closing. Share and Copy in
  the verse sheet run once even when tapped twice.
- **Opening a hymn:** "Loading…" no longer flashes for a moment as the
  page slides in.
- **Setlists:** removing a hymn from a setlist now offers Undo, which
  puts it back in its place. A setlist's name or pasted text being
  typed is kept when the phone turns, and the import message says
  "1 hymn added" instead of "1 hymns added".
- **History:** rows opened yesterday no longer stay under "Today" when
  the app was left open past midnight.
- **Favourites tip:** its close button is a full 48 dp touch target.
- **Search field:** with TalkBack, the empty field is read with its
  hint ("Number, title or lyrics") as its label. The field also takes
  each keystroke straight away, as Android's guidance for text fields
  asks, instead of a frame later.
- **Hymn number keypad with large text:** at the largest font sizes the
  digits were cut off at the bottom of their keys; they now stay whole.
  With TalkBack, holding ⌫ is announced as "Clear number".
- **Navigation buttons on Android 7:** with a light style the back,
  home and recent buttons were white on a light page and hard to see;
  the bar now keeps a dark shade behind them, on the splash too.
- **Predictive back on Android 13–15:** the Back gesture now shows where
  it goes — the screen before slides back with your finger, as on
  Android 16.
- **Sliders with TalkBack:** the text size, auto-scroll time and blur
  sliders are read out with their value as shown ("22 sp", "4:30")
  instead of a percentage, and the lyrics page's text size slider now
  says what it changes.
- **Saved book bar:** choosing a book, or going back to All, in Saved ›
  Favourites or History shows the list from its first row. It used to
  stay on the row that was first in view, hiding the rows above it.
- **Lyrics page sheets with large text:** the verse, Add to setlist and
  More sheets scroll when large text makes them taller than the screen,
  so every action stays reachable.
- **Glass sheets and dialogs:** iOS Aura Pastel and Sakura Blush sheets
  and dialogs take their own lilac and pink tint instead of Liquid
  Glass's blue-white, and the Liquid Glass card style takes the colours
  of the theme it is used on (dark themes no longer get navy sheets and
  sky-blue rims).
- **Liquid Glass card style and Glass Pill dock:** glass is tinted with
  the theme's own card or dock colour instead of Liquid Glass's white or
  navy, plain backdrops become a soft mesh in the theme's colours, and
  the dock's tabs read at 4.5:1 or better on every theme (some were
  2.90–3.85:1).
- **Royal Gold and Sunset Ember:** Royal Gold's backdrop glows gold on
  its own plum instead of Linear Dark's indigo, and both themes' card
  edges shine in their own accent instead of indigo.
- **Hymn of the Day on glass:** the card's text keeps a colour that
  reads on the frosted glass (Sakura Blush and the Liquid Glass card
  style on light themes showed white text at 1.00–1.05:1). Sakura
  Blush's selected tab is a shade darker so it reads on its glass dock.
- **Glass themes:** a chosen card border, the Customizer's Reset
  outline and accent ring, and the collapsed lyrics bar on a page tint
  now read at 3:1 or better (some were 1.03–1.06:1).
- **Customizer:** option tiles only select; "Use preset default"
  clears a choice; Back asks before discarding unapplied changes;
  Apply saves once; unselected tiles keep a visible outline; the blur
  slider shows only for glass themes.
- **Accent colour:** a chosen accent also tints the chorus band, the
  slider's second colour and accent-coloured icons; slider dots turn
  black where white would not show.
- **Every hymn list** (Search, Saved, History, setlists) follows the
  chosen number badge and list density, not only the Library.
- **Lyrics layouts:** verse badges and split cards follow the page
  tint they sit on.
- **Accent on its own tint:** the default layout's verse numbers, the
  Swiss Mono top-bar number and the Glass Orb play button switch to
  the text colour where the accent would not read on its own wash.
- **Lyrics dock:** the Neo-Brutal dock is solid (its shadow showed
  through on glass themes), and the ‹ n / n › and −10s / +10s buttons
  have a visible edge on light docks.
- **Glass on Android 7–11:** glass cards, docks and pills show a solid
  frosted colour where the phone does not blur, instead of being
  partly see-through.
- **Themes:** tapping the theme already in use again (in Settings or
  from the lyrics page) no longer clears its customizations.
- **Saved customizations:** one option value from a newer version no
  longer resets all customizations and saved themes; only that option
  falls back to its default.

### Changed
- **Lyrics page sheets (owner's Round 2 samples):** More options says
  "Share text", as the verse sheet does, and "Import chords" / "Share
  chords" drop "(.cho)" from their labels, so every row is one line.
  A long-pressed verse's Lyric card · Share text · Copy are list rows like More
  options', so their labels never break at large text sizes. Add to
  setlist shows ✓ Added on a setlist the hymn is already in; a long
  setlist name takes two lines there rather than being cut short.
- **Dialogs and fields (owner's Round 2 samples):** dialogs are solid,
  so the page no longer shows through on glass themes. An empty text
  field's edge and a switch that is off are clearly drawn on every
  theme (Liquid Glass and AMOLED Mint had them nearly invisible). A
  button that cannot be pressed yet, such as Create before a name is
  typed, is a quiet grey instead of a faded blue, and Delete on dark
  themes has a darker, easier-to-read label.
- **Search and Saved (owner's Round 2 samples):** a search that finds
  nothing says so in a card — "No matches for “…”", the spelling hint,
  and "Did you mean …?" as its button when there is a suggestion (at
  large font sizes it wraps rather than cutting the word off). An
  open setlist shows each hymn's number with its book under the title
  ("No. 93 · Houbungla") instead of beside the play-order number. The
  setlist row and collection menus are solid with a soft shadow, so
  nothing behind shows through; Delete collection is red and set apart.
- **Settings › Hymn updates** has its own icon, an open book with a
  download badge, so it no longer looks like a music library or like
  Check for updates.
- **Hymn data:** the app carries the hymns sealed instead of as plain
  JSON inside the APK.
- **Hymn data rules:** a book the owner digitised and publishes with
  credit to its publisher can be released (`owner-decision`), and
  release builds need every hymn proofread once instead of twice.
- **Customize:** swipe sideways between Surface, Sliders, Icons and
  Lyrics; the tab highlight follows your finger and each tab remembers
  where you scrolled. The preview shows a book bar, and Book bar design
  › Pills now also turns Customize's tabs and the Aa sheet's choices
  into separate pills — you see it before you tap Apply.
- **Aa sheet:** reading settings are in four sections — Text, Show,
  Auto-scroll and Look — with a thin line between them instead of
  cards; Text and Auto-scroll show their current value. The text size
  has round − / + buttons like Settings › Text size, line spacing reads
  Tight · Normal · Relaxed, and Sol-fa, Chords and Full chorus are chips
  you tap on or off. Auto-scroll says its time is for this hymn only,
  and every row in Look is named (Lyrics header, Verse, Chorus, Theme,
  Background), with each background colour's name under it.
- **Chord editor:** the key is shown once, in the top bar, and opens a
  Key sheet (Major / Minor, twelve keys with their sharps or flats, and
  the key's chords) instead of a long list. Words without a chord show
  a faint + so you can see where to tap, and the palette shows the word
  with its chord, the key's chords with their numbers (I–vii°) and None.
- **Lyrics text size:** the lyrics now open at 16 sp instead of 22 sp,
  so a whole verse and its chorus fit on the screen. A size you already
  chose in Text & spacing is kept.
- **Lyrics dock styles:** Floating Glass floats on a soft shadow with a
  light top edge; Split 3-Pod's three pods are the same height (a
  little smaller on the narrowest phones, so the buttons keep their
  size);
  Neo-Brutal shows progress as a bold bar along its top; Frameless has
  no dividing line, so the words fade out under the buttons.
- **Lyrics dock buttons:** Customize › Lyrics has a new Next / Previous
  style for the dock's side buttons (Soft Disc; Glyph, bare ◀◀ ▶▶;
  Squircle, solid navy; or Connected, ⏮ ▶ ⏭ joined as one group; also
  used for − and + during auto-scroll), and the
  play button card is now Play / Pause / Stop: Stop takes the play
  button's look.
- **Icon packs:** all six packs now draw the same rounded icon style
  as the rest of the app; each pack keeps its own tab icons and
  favourite mark. The app is a little smaller without the old icon
  library.
- **About:** Credits begin with a note on where the hymn texts come
  from: KBC's printed church hymnbooks, scanned, read by OCR and
  checked by hand. Each book's note says it is from the KBC printed
  church hymnbook (data: the three books' `edition` field).
- **Lyric card sections:** the section chips show only the verse
  number (1 · Chorus · Verse 2 · 3 · 4), the chosen one in full, so
  every part fits across the sheet without dragging. A long hymn's row
  keeps the chosen chip in view.
- **Reset to default:** the row at the bottom of Settings is as tall
  as the rows above it, with the same size icon and title.
- **Lyric card colours:** the eight colours are now cards side by side
  in the preview: swipe to one and it is chosen, with a dot per colour
  below to see where you are or jump there. Section and size still
  apply to every card. The row of colour circles is gone.
- **Lyrics page dock:** the dock is icons only: ♥ · ⏮ · ▶ · ⏭ · ⛶, with
  a round play button in every Play Button style. While auto-scroll runs
  it shows − · ⏮ · ❚❚ · ⏭ · +, and ⏮ / ⏭ open the next hymn with its
  run starting after the countdown. Paused, it shows ♥ · ⏮ · ▶ · ⏭ · ■
  (Stop). The captions above the dock are gone: the countdown and, for
  a moment after − or +, the new total show in a small chip instead.
- **Material Symbols icons:** the default icon pack (Music Studio) now
  draws Google's Material Symbols Rounded: outlined icons, filled when
  something is on (the selected tab, a saved hymn's heart). Library is
  an open book. The app's own buttons follow the same family in every
  pack: play and pause are filled, Chords & key shows a piano, App text
  size and Text & spacing get icons of their own, and Check for updates
  shows a phone with a download arrow. The other five icon packs do not
  change. Material Symbols joins Settings › About › Licences
  (Apache 2.0).
- **App icon on deep indigo:** the open book and music note now sit on
  a deep indigo background with a white note, so the icon stands out
  on light and dark wallpapers alike (it was on a pale sky that blended
  into light ones). Both launch screens show the logo on an indigo
  disc.
- **Every theme shares Liquid Glass's sizes and positions** and keeps
  its own look: Nordic Zen's and Kindle's rows start their text where
  the other themes do and their bottom bar's tabs sit where the
  floating dock's do (the bar is 9 dp taller); a chosen tab's icon on
  Linear Dark, Royal Gold, AMOLED Mint and Cyberpunk is level with the
  others; the accent dots of Nothing Swiss and Retro Y2K no longer push
  labels aside; Neo-Brutal's hymn rows use the regular row weight; the
  Hymn of the Day label reads "HYMN OF THE DAY · 7" on every theme
  (it was "007 · DAILY HYMN" on the five monospace themes).
- **Picking another theme** keeps your list density as well as your
  reading choices, and says "Customizations reset" with **Undo**, which
  brings back the previous theme and its customizations.
- **Customizer:** "Preset default" says which choice the theme uses
  ("Preset default · Editorial Book", "· 22 dp", "· Plain number");
  the preview's number column matches the Library's; the blur slider
  also shows with the Glass Pill dock; "Shadow Float" is now "Classic
  Card", drawn without the shadow the app never showed.
- **Theme thumbnails and Customizer tiles** show each theme as the app
  draws it: its own backdrop, card surface, colours and shapes, and the
  dock each choice would really give.
- Customizer text uses the app's text roles and no longer cuts option
  names at large font sizes; bottom-bar tabs are at least 48 dp tall.
- Customizer wording is in sentence case; "Modified" is "Custom", as
  in Settings.

## [0.2.0] - 2026-12-12

Dual-Audience Youth & Worship upgrade + Production Hardening on top of
the 755-hymn offline-first Android app.

### Added
- **Custom-Time Auto-Scroll (`domain/AutoScrollMath` + Reader):**
  Set custom total song duration (`−10s / +10s`) with per-song memory,
  intro countdown delay (`0s / 5s / 10s / 15s`, tap to skip), speed
  multiplier presets (`0.75x–1.5x`), frame-synced smooth scrolling, and
  instant pause on manual drag.
- **Distraction-Free Focus Mode:** Double-tap lyrics or tap the top-bar
  fullscreen button to hide Reader chrome while singing.
- **Youth Theme Studio & Typography Engine:** Keeps default elder-ready
  WCAG AAA themes (`Light`, `AMOLED Dark`, `Sepia`) untouched while
  adding opt-in Youth palettes (`Midnight Indigo`, `Forest Sage`,
  `Warm Sunset`, `Lo-fi Lavender`, `Material You`) with preview swatches
  and a Font Picker (`Noto Sans`, `Classic Serif`, `System Clean`).
- **Offline Lyric Image Card Share (`ui/share/LyricCardRenderer`):**
  Long-press any verse or chorus to export a `9:16` Story or `1:1` Post
  PNG card in 4 curated styles via `FileProvider` (zero internet
  permission).
- **Custom Collections & Mood Tags (`domain/CollectionsCodec`):**
  3-segment `Favourites | Collections | History` tab plus quick
  collection tagging from the Reader.
- **Setlist Run Mode & Production Hardening:** Merged
  `work/production-hardening` (current/next setlist advance in Reader,
  lifecycle-aware flow collection, safe PWA service worker updates,
  Compose v2 test migration).
- **Reusable UI Components & Optional Worship Schema:** Extracted
  `ui/components/HymnComponents.kt` and added optional `key`,
  `defaultTempoBpm`, `chords`, `audioUrl`, and `youtubeUrl` validation
  in `tool/validate_data.py`.

### Changed
- Enabled R8 minification & resource shrinking (`isMinifyEnabled = true`,
  `isShrinkResources = true`) with explicit keep rules in
  `app/proguard-rules.pro` for release builds.
- Updated `docs/PLAN.md`, `README.md`, and `docs/DECISIONS.md` (`D-26`)
  to reflect the 755-hymn baseline and dual-audience roadmap.
- Cleaned up 21 merged legacy branches; `main` is now the single active
  branch.

### Data
- **755 hymns** across 3 books (`Houbungla` 517, `Ladeilhen` 219,
  `Lachom` 19), validated cleanly with 0 errors and 0 warnings.

## [0.1.0] - 2026-12-02

Development skeleton — not a public release. No hymn corpus yet:
the app ships with 3 original demo hymns so the whole pipeline
(data → pack → import → search → reader) is exercisable end to end.

### Added
- App skeleton: library, number-jump, reader (Light/Dark/Sepia,
  6 text sizes, keep-screen-on), search (FTS5 trigram, tiered
  ranking), favourites, history, settings with About.
- Data pipeline: one JSON per hymn, `validate_data.py`,
  `pack_data.py` (release mode excludes unsettled books),
  `ocr_import.py` (dry-run by default).
- CI: data validation, pack freshness, lint, unit tests,
  debug build, emulator jobs on API 24 + 36. Release workflow
  (signed APK draft + checksums + notes from this file).
- Docs: PLAN v3, ARCHITECTURE, DESIGN (with measured contrast
  table), HARNESS, DECISIONS D-1…D-24, DATA, GLOSSARY, AGENTS.

### Changed
- Navigation, favourites and history key on the entry
  (book + number) instead of the bare text ID (user.db v2).
- Writer/composer are `{name, alsoKnownAs}` objects end to end.
- All UI strings live in string resources; bundled Noto Sans
  (OFL 1.1) replaces the system font.
- Versions: Kotlin 2.4.21, KSP 2.3.14, kotlinx-serialization
  1.13.0, Gradle 9.9.3 (AGP 9.5.3, Compose BOM 2026.11.01).

### Data
- Sample book only: 3 original demo hymns, public-domain,
  proofread 2. Real corpus work is Phase 1B in docs/PLAN.md.
