# Changelog

What changed in each version of Kuki Labu (Keep a Changelog; semver).
The release workflow takes its notes from the top section, so keep the
newest first and each item on one line (docs/RELEASE.md).

## [Unreleased]

### Changed
- Test APK: documentation-only and shared-vector-only changes no longer trigger a real-data test build automatically; manual builds remain available.

## [1.0.3] - 2026-12-22

### Changed
- Search finds a hymn line by its words alone, without its repeat marks such as "(2)".
- Chords you added yourself stay in place when a hymn's repeat marks are written the new way.
- When a hymn update changes words your own chords were on, the app keeps those chords and asks before new ones replace them; you can share the old ones first.
- Repeat marks such as "(2)" show as small ×2 badges in the lyrics, the chords, the verse sheet, the chord editor and lyric cards; a repeated group of lines has a bar beside it, and TalkBack says "repeat 2 times".

## [1.0.2] - 2026-12-21

### Changed
- Security: the hymn pack key is bound to the app's signing certificate and rebuilt in native code, so a re-signed copy of the app cannot open the hymns.
- The hymn data inside the app carries its owner's notice (Kuki Baptist Convention): do not extract or copy it.
- About shows the app icon you chose (Lyre or Book & Music) instead of a music symbol.
- The app is called Kuki Labu everywhere: on the website, in backup messages and in the backup file name.
- The Book & Music icon: a larger note, lifted clear of the book, with both centred.

## [1.0.1] - 2026-12-20

### Fixed
- Sign in with Google: when Google refuses the sign-in, the app now says why (with Google's error code) instead of closing without a word.
- App updates: the button says Download, so it fits with a large phone font.
- App updates: What's new shows whole sentences instead of lines cut mid-sentence.

### Changed
- The website is now a download page with screenshots: https://alalkipgen.github.io/Kuki-Labu/

## [1.0.0] - 2026-12-20

The first public release. 0.0.1 was an unpublished draft of the same build.

### Added
- Collections in Favourites: group favourite hymns (Christmas, Youth night…); collections are in backups and sync.
- Hymn updates: Settings › Hymn updates downloads new and corrected hymns, signed and checked, with no app update needed; it never checks by itself.
- Sync with Google Drive (optional): favourites, setlists, your chords and auto-scroll times on all your phones, in a hidden app folder of your own Drive.
- Backup: save favourites, history, setlists, chords and settings in one file; restoring adds what is missing and removes nothing.
- Your own chords: a chord editor that starts from the hymn's key; share and import chords as ChordPro (.cho) files.
- App text size: menus, lists and titles at 80–130 % of the phone's font size; the lyrics keep their own size.
- Layout choices: hymn lists as one panel or cards; the book bar as one bar or pills, 48 or 40 dp.

### Changed
- The lyrics open at 16 sp instead of 22 sp; the dock is icons only (♥ ⏮ ▶ ⏭ ⛶), with new dock and button styles.
- Sheets, dialogs, Search and Saved redesigned from the owner's samples; the Aa sheet has four sections.
- Every theme shares Liquid Glass's sizes and positions; the Customizer swipes between its tabs and keeps your choices when you change theme.
- Icons: Material Symbols in one rounded style across all six packs; the app icon sits on deep indigo.
- The app carries its hymns sealed; a book the owner digitised and publishes with credit can ship, and release builds need each hymn proofread once.
- About › Credits says where the hymn texts come from; each book shows its rights label.

### Fixed
- Downloads: one tap on Cancel stops them; a full phone says so; a hymn update without a signature is refused.
- Settings and saving: a damaged settings file no longer stops the app starting; a change is kept even when you leave at once; a backup from a newer app keeps your settings.
- Themes: the Aa sheet's theme tiles keep your customizations; glass, accent and contrast fixes across presets and on Android 7–11; a dark launch screen in dark mode.
- Large text and TalkBack: the keypad, sheets, Customizer and sliders fit and read at the largest font sizes; touch targets are 48 dp.
- Lyrics page: chords sit over their words; focus mode in a setlist, quick double taps and "Loading…" flashes fixed.
- Saved: Undo when removing a hymn from a setlist; History's "Today" rolls over at midnight; Saved's book bar shows a list from its first row.
- Sync with Google: its questions survive turning the phone; Delete cloud backup finishes after you leave Settings.
- Navigation: predictive Back on Android 13–15; visible navigation buttons with light styles on Android 7.

## [0.2.0] - 2026-12-12

### Added
- Auto-scroll with a total time per hymn, an intro countdown and speed presets; it pauses when you drag.
- Focus mode: double-tap the lyrics to hide everything else.
- Themes and fonts beyond the default Light, AMOLED Dark and Sepia.
- Lyric cards: share a verse as a 9:16 or 1:1 picture, made offline.
- Collections in the Saved tab, and setlist run mode in the reader.

### Changed
- Release builds are shrunk with R8.

### Data
- 755 hymns in three books: Houbungla 517, Ladeilhen 219, Lachom 19.

## [0.1.0] - 2026-12-02

A development build, not a public release, with three demo hymns.

### Added
- Library, number-jump, reader (Light, Dark, Sepia; six text sizes; keep-awake), search (FTS5 trigram, ranked), favourites, history, settings.
- Data tools: one JSON file per hymn, `validate_data.py`, `pack_data.py`, `ocr_import.py`.
- CI with emulator tests on API 24 and 36, and a release workflow that drafts a signed APK.
