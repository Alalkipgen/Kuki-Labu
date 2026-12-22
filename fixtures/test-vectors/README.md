# Shared test vectors

These synthetic cases let the separate iPhone web app check Android domain behaviour (D-208).
No hymn text, title, real corpus data, pack key or secret belongs here. Cases are inputs in
`SharedVectorsTest`; expected outputs are computed by the actual Kotlin implementation.

| File | Android source | Web twin |
|---|---|---|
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
