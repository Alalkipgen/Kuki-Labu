# Shared test vectors

These synthetic cases let the separate iPhone web app check Android domain behaviour (D-208).
No hymn text, title, real corpus data, pack key or secret belongs here. Cases are inputs in
`SharedVectorsTest`; expected outputs are computed by the actual Kotlin implementation.

| File | Android source | Web twin |
|---|---|---|
| `card-layout.json` | `ui/share/LyricCardLayout.kt`, `LyricCardRenderer.kt` | iOS share-card layout |
| `theme-tokens.json` | `ui/theme/Theme.kt`, `UiStyleSpec.kt`, `DecorColors.kt`, `StyleShapes.kt` | iOS theme tokens |
| `daily-hymn.json` | `domain/DailyHymn.kt` | `src/domain/dailyHymn.ts` |
| `backup.json` | `domain/Backup.kt` | `src/domain/backup.ts` |
| `snippet.json` | `domain/Snippet.kt` | `src/domain/snippet.ts` |
| `bar-labels.json` | `domain/BarLabels.kt` | `src/domain/barLabels.ts` |
| `chordpro.json` | `domain/ChordPro.kt` | `src/domain/chordPro.ts` |
| `book-short-name.json` | `domain/BookShortName.kt` | `src/domain/bookShortName.ts` |
| `auto-scroll-math.json` | `domain/AutoScrollMath.kt` | `src/domain/autoScrollMath.ts` |
| `number-jump.json` | `domain/NumberJump.kt` | `src/domain/numberJump.ts` |
| `setlist-order.json` | `domain/SetlistOrder.kt` | `src/domain/setlistOrder.ts` |
| `setlist-run.json` | `domain/SetlistRun.kt` | `src/domain/setlistRun.ts` |
| `share-text.json` | `domain/ShareText.kt` | `src/domain/shareText.ts` |
| `solfa-line.json` | `domain/SolfaLine.kt` | `src/domain/solfaLine.ts` |
| `entry-rows.json` | `domain/EntryRows.kt` | `src/domain/entryRows.ts` |
| `search-groups.json` | `domain/SearchGroups.kt` | `src/domain/searchGroups.ts` |
| `ui-variants.json` | `domain/UiVariantModels.kt` | `src/domain/uiVariants.ts` |
| `manifest-policy.json` | `domain/HymnDataManifest.kt` | `src/domain/manifestPolicy.ts` |
| `chord-sheet.json` | `domain/ChordSheet.kt` | `src/domain/chordSheet.ts` |
| `chord-palette.json` | `domain/ChordPalette.kt` | `src/domain/chordPalette.ts` |
| `setlist-share.json` | `domain/SetlistShare.kt` | `src/domain/setlistShare.ts` |
| `history-days.json` | `domain/HistoryDays.kt` | `src/domain/historyDays.ts` |
| `no-space-search.json` | `domain/NoSpaceSearch.kt` | `src/domain/noSpaceSearch.ts` |
| `page-swipe.json` | `domain/PageSwipe.kt` | `src/domain/pageSwipe.ts` |
| `normalize.json` | `domain/Normalize.kt` | `src/domain/normalize.ts` |
| `title-case.json` | `domain/TitleCase.kt` | `src/domain/titleCase.ts` |
| `search-rank.json` | `domain/SearchRank.kt` | `src/domain/searchRank.ts` |
| `recent-searches.json` | `domain/RecentSearches.kt` | `src/domain/recentSearches.ts` |
| `book-order.json` | `domain/BookOrder.kt` | `src/domain/bookOrder.ts` |
| `did-you-mean.json` | `domain/DidYouMean.kt` | `src/domain/didYouMean.ts` |
| `reading-format.json` | `domain/ReadingFormat.kt` | `src/domain/readingFormat.ts` |
| `repeat-marks.json` | `domain/RepeatMarks.kt` | `src/domain/repeatMarks.ts` |

CI checks the committed bytes by default. After changing a covered behaviour, regenerate:

```sh
./gradlew :app:testDebugUnitTest -PupdateVectors=true --tests '*SharedVectorsTest*'
```

Review the diff, run the tests in normal check mode, and name the affected files in the PR as
`iOS follow-up: <vector files>`. Update these vectors in the same PR as the domain change.

## Theme tokens

`theme-tokens.json` contains complete `AppStyleSpec`, Material `ColorScheme`, and
`DecorColors` values and fixed `StyleShapes` for each of the 20 base styles. Colors use `#AARRGGBB`;
`Dp` dimensions (including radii and border width) are in dp. Nullable tokens
remain null. Each of the 20 × 8 non-dynamic choices is represented for both
system modes (320 cases); `tokensRef` points to the matching entry in `styles`.
Android's current `baseStyleFor` ignores the non-dynamic choice and system mode
and returns that style's base spec. The test guards this resolver and checks
every exported field against the Kotlin implementation. It exports base tokens,
not user variant overrides. Parameterized key, circle and panel shapes have
sample inputs, rather than a claim to list every possible input.

`DYNAMIC` has no fixed palette: Android 12+ derives it from device wallpaper
and light/dark mode; older Android versions use the selected base style. On iOS,
DYNAMIC is unavailable and is drawn as SYSTEM.

## Share-card layout

`card-layout.json` exports pure-Kotlin layout constants, aspect sizes and metrics,
card-style colors, repeat-mark processing, badge sizing, subtitle and stored-choice
behavior, and lyric-size fitting with explicitly supplied synthetic predicates. Badge
indices are UTF-16 offsets with exclusive ends. All fixture text is synthetic.

Android `StaticLayout`/`TextPaint` line breaks and font metrics are platform-measured
and intentionally excluded. The fit cases test the selection algorithm under supplied
predicates; they do not predict actual rendered line breaks, block heights, or chosen
lyric sizes on a device.
