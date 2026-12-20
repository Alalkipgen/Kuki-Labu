# Kuki-Labu Final Architecture, Design & Implementation Plan

## Executive Summary

**Core Decision:** လက်ရှိ `Alalkipgen/Kuki-Labu` repository ကို **မဖျက်ဘဲ ဆက်လက် Modify / Evolve လုပ်မည်**။

လက်ရှိ codebase သည် single-module layered architecture (`ui / domain / data / di`), offline-first Room + FTS5 trigram search, `hymns.db` နှင့် `user.db` ခွဲထားမှု၊ သီချင်း **၇၅၅ ပုဒ်** (`Houbungla` 517, `Ladeilhen` 219, `Lachom` 19)၊ golden search tests နှင့် CI/CD pipeline တို့ ခိုင်မာစွာ တည်ဆောက်ပြီးသား ဖြစ်သည်။

ဤ Final Plan သည် လက်ရှိ repo ၏ အမှန်တကယ် အခြေအနေ (`main` 130 commits + unmerged `work/production-hardening` 142 commits) ပေါ်တွင် အခြေခံပြီး အောက်ပါ **Dual-Audience Product Vision** ကို အကောင်အထည်ဖော်ရန် ရေးဆွဲထားသည်—

1. **Default Simple (Elder & Congregation Ready):** App စဖွင့်ချင်းတွင် ရိုးရှင်းတည်ငြိမ်ပြီး စာလုံးကြီးကြီး ရှင်းရှင်းလင်းလင်း (WCAG AAA ≥ 7:1 contrast) ဖြင့် ၅ စက္ကန့်အတွင်း သီချင်းနံပါတ် ရှာဖွင့်နိုင်ရမည်။

2. **Opt-in Expressive (Youth Ready):** လူငယ်များနှင့် Worship Team များအတွက် Theme Studio (curated color themes + Material You + Font Picker), Custom-Time Auto-Scroll, Double-tap Focus Mode, Lyric Image Card Share (9:16 Story / 1:1 Post), Custom Collections/Tags နှင့် optional Guitar Chords support တို့ကို စနစ်တကျ ထည့်သွင်းမည်။

3. **Offline-First Forever:** Church service အတွင်း အင်တာနက်မလိုဘဲ 100% အလုပ်လုပ်ရမည်။ Backend အကြီးကြီး မဆောက်ဘဲ Phase 1 တွင် zero-cost static OTA pack updates (GitHub Releases / manifest) ကိုသာ သုံးမည်။

## 1. Verified Repo Baseline (Current Reality Check)

လက်ရှိ `https://github.com/Alalkipgen/Kuki-Labu` ကို တိုက်ရိုက်စစ်ဆေးပြီး ရရှိသော အမှန်တကယ် အခြေအနေ (Baseline) မှာ အောက်ပါအတိုင်း ဖြစ်သည်။

### 1.1 Branch & CI Status (Total 22 Branches)

| Branch | Status | Action Required | 
| ----- | ----- | ----- | 
| `main` (130 commits) | Active production base (755 hymns, Android + `web-pwa/`) | Keep as default branch; update outdated `README.md` | 
| `work/production-hardening` (142 commits) | **12 commits ahead of `main`**, unmerged; latest commit `c829c41` (`phase7(release): enforce public pack rights policy`) CI fail ဖြစ်နေ | **Priority 0:** Fix `c829c41` CI failure, verify tests, merge into `main` | 
| 20 merged branches (`prep-data`, `improve-1`, `work/release-guard` .. `work/verse-share`) | PR #1 – #20 အဖြစ် `main` ထဲ merge ပြီးသား | Delete all 20 stale branches to keep repo clean | 

### 1.2 Verified Tech Stack

| Area | Verified Version / Choice | Notes | 
| ----- | ----- | ----- | 
| Language & Build | Kotlin `2.4.21`, AGP `9.5.3`, KSP `2.3.14`, JDK `17` | Version catalog (`gradle/libs.versions.toml`) | 
| Android SDK | `compileSdk = 37`, `minSdk = 24`, `targetSdk = 36` | Supports Android 7.0+ old phones | 
| UI | Jetpack Compose (`compose-bom 2026.11.01`), Material 3, Navigation Compose `2.10.2` | Single Activity, 4 bottom tabs | 
| Storage & Search | Room `2.8.5`, `sqlite-bundled-android 2.7.1` (FTS5 trigram), DataStore `1.3.0` | `hymns.db` (v1) + `user.db` (v3) | 
| Serialization & Tools | `kotlinx-serialization-json 1.13.0`, Python 3 (`tool/`) | `packData` Gradle task runs `pack_data.py` | 
| Drive sync sign-in | `play-services-auth 22.0.0` (`AuthorizationClient`, `drive.appdata` scope) | Opt-in; Drive itself over REST (D-144, D-145) | 
| Drive sync runs | WorkManager `work-runtime 2.12.0` | Only while signed in to Drive sync (D-147) | 
| Release Minification | `isMinifyEnabled = false` (`app/build.gradle.kts`) | **Action:** Enable R8 + ProGuard rules before v1.0 | 
| Companion Web | ~~`web-pwa/`~~ — discontinued and removed 2026-12-12 (D-37) | Android is the only front end | 

### 1.3 Features Already Built (Do Not Rebuild)

အောက်ပါ feature များသည် `main` သို့မဟုတ် `work/production-hardening` တွင် **တည်ဆောက်ပြီးသား** ဖြစ်သည်—

* **Corpus:** သီချင်း ၇၅၅ ပုဒ် (`Houbungla` 517, `Ladeilhen` 219, `Lachom` 19)

* **Library:** Book chips, Number / A–Z sort, Number-jump dialog, Hymn of the Day, Recently Viewed, Setlists (reorder + JSON share/import)

* **Setlist Run Mode (`work/production-hardening`):** Reader တွင် Setlist အစဉ်လိုက် current/next advance လုပ်နိုင်ခြင်း

* **Search:** Number-jump (tier 0) + FTS5 trigram offline search (120 ms debounce), Kuki/Thadou normalization (`Aw`/`O`, apostrophe-proof), Did-you-mean, Recent searches, Phrase loosening, Golden search tests

* **Reader:** Swipe / tap-edge paging, Prev/Next buttons, Text size 6 steps (16–34 sp), Line spacing 3 steps (1.3 / 1.5 / 1.8), Chorus label, Sol-fa line, Long-press plain-text verse share, Keep-screen-on

* **Favourites & History:** Favourites (withdrawn hymns greyed-out + remove action), History (max 100, clearable)

* **Settings & Reliability:** Light/Dark/Sepia themes, cold-start import off main thread, Android backup rules (`user.db` only), lifecycle-aware flow collection (`work/production-hardening`)

## 2. Product Personas & Dual-Audience Principles

### 2.1 Target Personas

| Persona | Core Need | Success Metric | 
| ----- | ----- | ----- | 
| Elder / Congregation Member | ဘုရားကျောင်းတွင် နံပါတ်ကြားသည်နှင့် ချက်ချင်းဖွင့်ဖတ်နိုင်ရန် | Open hymn by number in < 5 seconds; zero visual clutter | 
| Youth Member | ခေတ်မီလှပသော Theme များ၊ စာသားပုံလှလှ (Lyric Card) share ခြင်း၊ စာသားတစ်ကြောင်းဖြင့် ရှာခြင်း | Custom theme & Story share in < 3 taps | 
| Worship Leader / Musician | Setlist ကြိုစီခြင်း၊ လက်မအားချိန် Auto-Scroll ဖွင့်ထားခြင်း၊ Key/Chords ကြည့်ခြင်း | Hands-free smooth scrolling with per-song custom duration | 
| Contributor / Editor | စာလုံးပေါင်းအမှား ပြင်ခြင်း၊ သီချင်းအသစ်ထည့်ခြင်း | Small JSON PR validated by `validate_data.py` | 

### 2.2 Non-Negotiable Design Principles

1. **Default Calm, Opt-in Expressive:** Default experience သည် ရိုးရှင်းတည်ငြိမ်ပြီး WCAG AAA (≥ 7:1 contrast) ဖြစ်ရမည်။ Youth themes, animations, overlays များသည် Settings မှ စိတ်ကြိုက်ရွေးဖွင့်နိုင်သော opt-in ဖြစ်ရမည်။

2. **Number-First & Offline-First:** Network မရှိဘဲ 100% အလုပ်လုပ်ရမည်။ No ads, no mandatory accounts, no tracking.

3. **One Hand, Big Targets:** Primary interactive controls အားလုံး minimum touch target `≥ 48 dp` ရှိရမည်။ Gesture တိုင်းတွင် visible button alternative ပါရမည်။

4. **Old-Phone Friendly:** 1–3 GB RAM, Android 7–10 devices များတွင်ပါ lag မရှိဘဲ smoothly run နိုင်ရမည်။

## 3. Architecture & Module Strategy

### 3.1 Keep Single-Module Layered Architecture

လက်ရှိ `app/` single Gradle module ကို ဆက်ထိန်းထားမည်။ Solo/small team အတွက် multi-module ခွဲခြင်းသည် build configuration ရှုပ်ထွေးစေရုံသာ ဖြစ်သည်။ (အနာဂတ်တွင် Native iOS အတွက် Kotlin Multiplatform ပြောင်းမှသာ `domain/` ကို `:shared` module ခွဲထုတ်မည်။)

**Strict Layer Flow:** `UI (Compose + ViewModels)` → `Domain (Pure Kotlin)` → `Data (HymnRepository)` → `Room DBs / DataStore / Assets`

### 3.2 Mandatory Architecture Guardrails (Enforced in CI)

AI Agents နှင့် contributors များ architectural boundaries မချိုးဖောက်စေရန် CI workflow (`.github/workflows/`) တွင် အောက်ပါ checks ၂ ခုကို မဖြစ်မနေ ထည့်သွင်းမည်—

```
- name: Architecture check - domain has no Android imports
  run: |
    ! grep -R "import android\." app/src/main/java/com/kukilabu/domain

- name: Architecture check - UI has no Room/DAO imports
  run: |
    ! grep -R "androidx\.room\|HymnDb\|UserDb\|Dao" app/src/main/java/com/kukilabu/ui

```

### 3.3 Target Package Layout (`app/src/main/java/com/kukilabu/`)

```
com/kukilabu/
  MainActivity.kt
  KukiLabuApp.kt
  di/
    AppContainer.kt              # Manual DI (no Hilt/Dagger overhead)
  core/
    error/                       # AppError, ImportError (infra only)
    result/                      # AppResult
    time/                        # Clock
  domain/                        # Pure Kotlin — ZERO android.* imports
    model/                       # BookInfo, EntryKey, HymnEntry, SongPrefs, Collection, etc.
    Normalize.kt
    NumberJump.kt
    SearchRank.kt
    Snippet.kt
    DidYouMean.kt
    SetlistOrder.kt
    AutoScrollMath.kt            # Pure calculation: duration/lines -> px per second
    ShareText.kt
  data/
    HymnRepository.kt            # Single door to all storage
    db/
      HymnDb.kt                  # Room v1 (replaceable content cache + FTS5)
      UserDb.kt                  # Room v3 -> v4 (persistent user data)
      HymnFtsSchema.kt
    pack/
      HymnPack.kt
      PackImporter.kt
      OtaPackChecker.kt          # Phase 5: lightweight static manifest check
    prefs/
      SettingsStore.kt           # ThemePreset, FontPreset, DynamicColor, Reader defaults
  ui/
    AppNav.kt
    components/                  # Extracted reusable UI pieces
      HymnListRow.kt
      NumberJumpDialog.kt
      ReaderBottomBar.kt
      AppEmptyState.kt
      SectionHeader.kt
    theme/
      Theme.kt
      ThemePresets.kt            # Default (Light/Dark/Sepia) + Youth Theme Packs
      FontPresets.kt             # Noto Sans / Rounded / Serif
      Spacing.kt
    library/
    reader/
      ReaderRoute.kt
      ReaderScreen.kt
      ReaderViewModel.kt
      ReaderUiState.kt
      AutoScrollController.kt    # Frame-synced Compose auto-scroll + touch override
      AutoScrollControlBar.kt    # Floating pill: Play/Pause, Duration, Delay
    share/
      ShareVerseSheet.kt         # Plain text + Lyric Image Card creator
      LyricCardRenderer.kt       # Compose-to-Bitmap (9:16 Story & 1:1 Post)
    search/
    favourites/                  # Favourites + History + Custom Collections/Tags
    setlists/
    settings/                    # Theme Studio preview, Reader defaults, About

```

### 3.4 UI State & Lifecycle Rules

* Composable များတွင် `collectAsStateWithLifecycle()` ကိုသာ သုံးရမည် (direct `.value` read မလုပ်ရ)။

* Screen composable များသည် pure UI ဖြစ်ပြီး `UiState` + event callback များကိုသာ လက်ခံမည်။ Repository / DB / DataStore ကို Route သို့မဟုတ် ViewModel ကသာ ကိုင်တွယ်မည်။

## 4. Database & Data Model Upgrades

### 4.1 Database Split (Preserve Existing Architecture)

| Database | Version | Purpose | Replaceable on Pack Update? | 
| ----- | ----- | ----- | ----- | 
| `hymns.db` | Room v1 | `books`, `hymns`, `hymns_fts` (FTS5 trigram) | Yes (transactional rebuild) | 
| `user.db` | Room v3 → **v4** | `favourites`, `history`, `setlists`, `setlist_entries` + **new tables below** | **Never** (preserved + backed up) | 

### 4.2 `user.db` Room v3 → v4 Migration Spec

Auto-Scroll per-song memory, Collections/Tags နှင့် personal notes များအတွက် `user.db` ကို v4 သို့ migrate လုပ်မည် (Room migration test မဖြစ်မနေ ရေးရမည်)—

```
-- Per-song reading & worship preferences
CREATE TABLE IF NOT EXISTS song_preferences (
    bookId TEXT NOT NULL,
    number INTEGER NOT NULL,
    autoScrollDurationSec INTEGER,      -- e.g., 150 sec (2:30); NULL = use global default
    startupDelaySec INTEGER,            -- e.g., 5 sec intro countdown; NULL = use global default
    preferredKey TEXT,                  -- optional future chord/key preference
    personalNote TEXT,                  -- optional short worship/leader note
    updatedAt INTEGER NOT NULL,
    PRIMARY KEY (bookId, number)
);

-- Custom collections / mood tags (e.g., "Youth Night", "Acoustic", "Fast Praise")
CREATE TABLE IF NOT EXISTS collections (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    name TEXT NOT NULL,
    colorToken TEXT,
    createdAt INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS collection_entries (
    collectionId INTEGER NOT NULL,
    bookId TEXT NOT NULL,
    number INTEGER NOT NULL,
    addedAt INTEGER NOT NULL,
    PRIMARY KEY (collectionId, bookId, number),
    FOREIGN KEY (collectionId) REFERENCES collections(id) ON DELETE CASCADE
);

```

### 4.3 Future-Proof Hymn JSON Schema (`data/books/<book>/songs/*.json`)

လက်ရှိ 755 hymns JSON schema ကို မပျက်စေဘဲ optional fields များအဖြစ် အောက်ပါတို့ကို schema validator (`tool/validate_data.py`) တွင် ခွင့်ပြုထားမည်—

* `defaultTempoBpm` (optional int) — Auto-scroll default duration တွက်ရာတွင် အထောက်အကူပြုရန်

* `key` (optional string, e.g. `"G"`, `"C"`) — Worship team အတွက်

* `chords` (optional array / ChordPro-style inline markup) — Reader တွင် toggle ဖွင့်/ပိတ် လုပ်နိုင်ရန်

* `audioUrl` / `youtubeUrl` (optional string) — အင်တာနက်ရှိချိန် melody နားထောင်လိုသူများအတွက် external link ဖွင့်ရန် (app ကိုယ်တိုင် offline-only permission policy မထိခိုက်စေဘဲ intent ဖြင့် ဖွင့်နိုင်သည်)

## 5. Detailed Feature Specifications (Youth + Worship Upgrades)

### 5.1 Custom-Time Auto-Scroll Engine (Inspired by SongbookPro & OnSong)

Church singing နှင့် worship team များအတွက် လက်တွေ့အသုံးအဝင်ဆုံး feature ဖြစ်သည်။

* **Dual Control Modes:**

  1. **Custom Total Duration (Primary):** User က သီချင်းအစမှ အဆုံးထိ ကြာချိန်ကို တိုက်ရိုက်သတ်မှတ်နိုင်မည် (ဥပမာ `1:00` မှ `6:00` အထိ 5-second steps ဖြင့် ချိန်နိုင်ခြင်း၊ default `2:30`)။ `AutoScrollMath` က total scrollable pixels ÷ remaining duration ဖြင့် ညီညီညာညာ scroll speed တွက်ပေးမည်။

  2. **Quick Speed Multiplier / Slider:** Live သီဆိုနေစဉ် `0.5x` မှ `2.5x` (သို့မဟုတ် `-` / `+` buttons) ဖြင့် ချက်ချင်း အမြန်အနှေး ညှိနိုင်မည်။

* **Startup Delay (Intro Countdown):** Auto-scroll စနှိပ်လိုက်ချိန်တွင် intro တီးလုံးအတွက် `0s / 5s / 10s / 15s` countdown စောင့်ပြီးမှ စဆင်းနိုင်မည်။ Double-tap လုပ်ပါက countdown ကျော်ပြီး ချက်ချင်းစဆင်းမည်။

* **Smart Touch Override & Tap-to-Pause:**

  * Frame-synced smooth scroll (`withFrameNanos` + Compose `ScrollState.scrollBy`) ကို သုံးမည်။

  * User က screen ကို လက်ဖြင့် ဖိထား/ဆွဲရွှေ့ပါက auto-scroll ချက်ချင်း pause ဖြစ်ပြီး manual scroll ကို မတိုက်ခိုက်စေရ။

  * Screen ကို single tap (သို့မဟုတ် floating pill button) ဖြင့် Pause / Resume လုပ်နိုင်မည်။

* **Per-Song Memory:** သီချင်းတစ်ပုဒ်တွင် ချိန်လိုက်သော duration ကို `song_preferences` table တွင် အလိုအလျောက် သိမ်းပေးမည် (သီချင်းအနှေး/အမြန် တစ်ခါချိန်ထားရုံဖြင့် နောက်တစ်ခါဖွင့်တိုင်း မှတ်မိနေမည်)။

* **Setlist Auto-Advance Integration:** `work/production-hardening` မှ Setlist Run Mode နှင့် ချိတ်ဆက်ကာ သီချင်းအောက်ဆုံးရောက်ပြီး optional delay ပြည့်ပါက Setlist ထဲမှ နောက်တစ်ပုဒ်သို့ auto-advance လုပ်နိုင်မည် (opt-in toggle)။

* **Floating Minimal Pill UI:** Auto-scroll control ကို Reader အောက်ခြေနားတွင် compact floating pill အဖြစ် ပြသပြီး မသုံးချိန်တွင် collapse ထားနိုင်မည်။

### 5.2 Theme Studio & Typography Engine (Default Simple + Youth Themes)

Settings တွင် Live Preview ပါဝင်သော **Theme Studio** ထည့်သွင်းမည်။

| Tier | Theme Name | Palette Direction | Contrast Target | 
| ----- | ----- | ----- | ----- | 
| **Default (Elder-Ready)** | Classic Paper (Light) | `#FCFCF7` Paper / `#1A1A1A` Ink / `#315C2B` Primary | WCAG AAA (≥ 7:1) | 
| **Default (Elder-Ready)** | Pure AMOLED (Dark) | `#000000` Paper / `#F2F2EC` Ink / `#9CC184` Primary | WCAG AAA (≥ 7:1) | 
| **Default (Elder-Ready)** | Warm Sepia | `#F4ECD8` Paper / `#3B2F2F` Ink / `#7A4A21` Primary | WCAG AAA (≥ 7:1) | 
| **Youth Pack** | Midnight Indigo | Deep navy `#0F172A` + soft periwinkle accent `#818CF8` | WCAG AA+ (≥ 7:1 body) | 
| **Youth Pack** | Forest Sage | Calm dark moss `#111C18` + warm mint `#6EE7B7` | WCAG AA+ (≥ 7:1 body) | 
| **Youth Pack** | Warm Sunset | Soft cream `#FFF7ED` + terracotta/amber `#C2410C` | WCAG AA+ (≥ 7:1 body) | 
| **Youth Pack** | Lo-fi Lavender | Soft slate `#181622` + muted lilac `#C4B5FD` | WCAG AA+ (≥ 7:1 body) | 
| **System Opt-in** | Material You (Android 12+) | Dynamic wallpaper color scheme (`dynamicLightColorScheme` / `dynamicDarkColorScheme`) | System standard | 

* **Font Picker (`FontPresets.kt`):**

  * **Noto Sans** (Default — bundled, consistent across old phones)

  * **Classic Serif** (Hymnal book feel — bundled lightweight serif font)

  * **Modern Rounded** (Clean youth aesthetic)

* **Double-Tap Focus Mode (Distraction-Free Reader):** Reader စာသားပေါ် double-tap လုပ်လျှင် Top bar နှင့် Bottom bar များ ညင်သာစွာ ပျောက်သွားပြီး စာသားသီးသန့် ဖတ်နိုင်မည် (single tap သို့မဟုတ် double-tap ဖြင့် ပြန်ဖော်နိုင်မည်)။

### 5.3 Youth Viral & Engagement Features

1. **Lyric Image Card Generator (`ui/share/LyricCardRenderer.kt`):**

   * လက်ရှိ long-press `ShareVerseSheet` တွင် **"Share as Text"** ဘေး၌ **"Share as Image Card"** tab ထပ်ထည့်မည်။

   * User က verse/chorus လိုင်းများ ရွေးပြီး aesthetic gradient / minimal paper / dark glow background preset များ၊ aspect ratio (`9:16` Instagram/TikTok/WhatsApp Story နှင့် `1:1` Square Post) ရွေးကာ Compose-to-Bitmap ဖြင့် local image ထုတ်ပြီး Android Share Sheet မှ တိုက်ရိုက် share နိုင်မည် (100% offline, network မလို)။

2. **Custom Collections & Mood Tags:**

   * Favourites tab အတွင်း `Favourites | Collections | History` segments ထားပြီး ကိုယ်ပိုင် folder/tag များ (*Youth Night*, *Acoustic*, *Slow Worship*, *Christmas*) ဖန်တီးသိမ်းဆည်းနိုင်မည်။

3. **Optional Guitar Chords / Key Toggle (Future Data Ready):**

   * သီချင်း JSON တွင် `chords` ပါလာပါက Reader top bar တွင် `Chords` toggle chip ပြသပြီး ဖွင့်/ပိတ် လုပ်နိုင်မည် (default: Off so elders are unaffected)။

## 6. Backend, OTA Updates & Web PWA Strategy

### 6.1 Backend Strategy (Do Not Over-Engineer)

| Phase | Approach | Cost & Complexity | Why | 
| ----- | ----- | ----- | ----- | 
| **v1.0 (Now)** | **100% Offline, Zero Backend** | \$0 / Zero maintenance | No `INTERNET` permission; maximum trust, speed, and privacy | 
| **v1.1 (OTA Content)** | **Static JSON Hosting (GitHub Releases / GitHub Pages)** | \$0 / Very low | Opt-in "Check for New Hymns" button downloads updated `hymns-pack.json` + SHA-256 verification without waiting for APK reinstall | 
| **v2.0 (Optional Sync)** | **The reader's own Google Drive app folder (opt-in Sign in with Google; D-141)** | \$0 / Medium | Favourites, setlists, own chords and per-hymn auto-scroll times across phones, with no server of ours to secure | 

### 6.2 Web PWA (`web-pwa/`) Strategy

> **Discontinued 2026-12-12 (owner decision, D-37).** `web-pwa/`, the Pages workflow and the web checks were removed; GitHub Pages is unpublished. The notes below are kept as history only.

* Android app တွင် Youth Themes, Auto-Scroll, Lyric Card များ ထည့်နေစဉ် Vanilla JS PWA ကို 1-to-1 feature parity လိုက်ထိန်းရန် **မလိုအပ်ပါ**။

* `web-pwa/` ကို iPhone နှင့် Desktop အသုံးပြုသူများအတွက် **fast, offline-capable hymn lookup & reader** အဖြစ် ဆက်ထိန်းထားပြီး shared `hymns-pack.json` နှင့် golden search CI ကိုသာ အမြဲ green ဖြစ်အောင် ထားမည်။

## 7. Data Rights, Release Hardening & Performance Gates

### 7.1 Rights & Release Policy

* `AGENTS.md` နှင့် `DECISIONS.md` စည်းကမ်းအတိုင်း တခြား app များမှ copy-paste လုပ်ထားသော စာသားများကို လုံးဝလက်မခံရ။

* Release APK build (`assembleRelease -PreleasePack`) သည် `rightsStatus` ရှင်းလင်းပြီးသော (`permission` / `public-domain`) စာအုပ်များကိုသာ ထည့်သွင်းမည်။

* Release signing keystore ကို offline တွင် သိမ်းဆည်းပြီး backup အနည်းဆုံး ၂ နေရာ ထားမည်။

### 7.2 Performance & Release Checklist

* **Enable R8 (`isMinifyEnabled = true`, `isShrinkResources = true`):** Release APK size သေးစေရန်နှင့် startup performance မြန်စေရန် `proguard-rules.pro` (Kotlinx Serialization + Room keep rules) နှင့်အတူ ဖွင့်မည်။

* **Old-Phone Targets (Android 7–10, 1–3 GB RAM):**

  * Cold start (no import): `< 1.5 s`

  * Number jump: `< 500 ms`

  * Search first result after 120 ms debounce: `< 300 ms`

  * Auto-scroll frame pacing: smooth 60 fps without jank on `LazyColumn` / `verticalScroll`

## 8. Phased Implementation Roadmap (From Real Current State)

### Phase 0 — Repo Cleanup & Stabilization (Immediate)

| Task | Acceptance Gate | 
| ----- | ----- | 
| Fix failing CI commit `c829c41` on `work/production-hardening` | All GitHub Actions checks green | 
| Merge `work/production-hardening` into `main` | Setlist Run Mode & lifecycle flows on `main` | 
| Delete 20 stale merged branches (PR #1 – #20) | Only `main` (and active work branches) remain | 
| Update `README.md` (remove outdated "3 demo hymns only" note) | Accurately reflects 755 hymns + current features | 
| Add CI architecture grep checks (`domain/` & `ui/`) | CI fails if boundaries are violated | 
| Enable R8 (`isMinifyEnabled = true`) for release build + verify APK | Release APK builds & runs without serialization/Room crashes | 

### Phase 1 — UI Component Extraction & Database v4 Prep

| Task | Acceptance Gate | 
| ----- | ----- | 
| Extract shared components to `ui/components/` (`HymnListRow`, `NumberJumpDialog`, `ReaderBottomBar`, `AppEmptyState`, `SectionHeader`) | Zero UI regressions; instrumented tests pass | 
| Migrate `user.db` from Room v3 → v4 (`song_preferences`, `collections`, `collection_entries`) | Exported Room schema `4.json` + automated migration test green | 
| Extend `HymnRepository` API for `songPreferences` and `collections` | Unit & DB tests green | 

### Phase 2 — Custom-Time Auto-Scroll & Focus Mode

| Task | Acceptance Gate | 
| ----- | ----- | 
| Implement `domain/AutoScrollMath.kt` (duration ↔ speed calculation) | JVM unit tests covering short/long songs & edge cases | 
| Implement `AutoScrollController.kt` & `AutoScrollControlBar.kt` (Total Duration picker, Speed slider, Startup Delay countdown, Tap-to-Pause, touch override) | Smooth scrolling on emulator & physical phone; manual scroll never fights auto-scroll | 
| Save/load per-song duration & delay in `user.db` (`song_preferences`) | Persists across app kill/relaunch | 
| Connect optional Setlist auto-advance with Setlist Run Mode | Advances smoothly to next hymn in setlist when enabled | 
| Add Double-tap Distraction-Free Focus Mode in Reader | Smooth toggle; accessible button fallback available | 

### Phase 3 — Theme Studio & Typography Engine

| Task | Acceptance Gate | 
| ----- | ----- | 
| Refactor `ui/theme/` into `ThemePresets.kt` (3 Default AAA themes + 4 Youth themes + Material You Dynamic Color) | All themes pass contrast check (`≥ 7:1` body text for defaults, `≥ 4.5:1` accents) | 
| Add `FontPresets.kt` (Noto Sans, Classic Serif, Modern Rounded) | Renders cleanly up to 34 sp + 200% system font scale without clipping | 
| Persist theme & font choices in `SettingsStore` + Live Preview card in Settings | Instant switch with zero flicker | 

### Phase 3 — Theme standard layer (shared sizes, each theme keeps its look)

Every theme keeps its own shapes, borders, surfaces and decorations.
Sizes, positions, insets, spacing, touch targets and text roles are
shared and equal Liquid Glass: a theme's look may change how a box is
painted, never the box. One branch per step, in this order.

- [x] Hymn of the Day text reads on glass; contrast tests measure glass as painted
- [x] Verse badge, Swiss mono number and glass orb play button: an accent on its own tint falls back to a readable ink
- [x] Neo-Brutal player dock is opaque; neighbour buttons get a visible edge on light docks
- [x] Glass shows a scrim where the blur is off (Android 7–11)
- [x] Re-tapping the selected preset and the lyrics page's theme shortcut keep customizations
- [x] Saved customizations survive one unknown option value
- [x] One source for shared sizes, text roles for hand-set sizes, one shape table per theme, glass colour tokens (no visual change)
  - [x] Shared sizes in one place and text roles for the hand-set Hymn of the Day, book tag and verse disc sizes
  - [x] Typography character per theme (display weights, number font) in one place
  - [x] One shape table per theme
  - [x] Glass colour tokens
- [x] Glass colours follow each theme's palette (sheets, dialogs, rim, Liquid Glass card style, Glass Pill dock, Linear aura and sheen)
  - [x] Sheets, dialogs and rims on iOS Aura Pastel, Sakura Blush and the Liquid Glass card style
  - [x] Liquid Glass card style tint and backdrop; Glass Pill dock tint and sheen
  - [x] Linear aura and sheen on Royal Gold and Sunset
- [x] Shared sizes on every theme: editorial rows and dock, Linear and Cyber tab marks, accent dots, editorial hero bar, Neo-Brutal row weight, Hymn of the Day label
- [x] Previews and the Customizer match the app; switching preset keeps list density and offers Undo
  - [x] Switching preset keeps list density and offers Undo
  - [x] The Customizer's preview, labels and options match the app
  - [x] Theme thumbnails and Customizer tiles drawn from each theme's own colours and shapes
- [x] Remove the shape tables the shared shape table replaced

### Phase 3 — Owner layout options

Layout and size choices the owner picks once; they stay when the
theme preset changes, and Reset clears them. One branch per option.

- [x] Hymn lists as one panel or separate cards (Customizer › Sliders)
- [x] Book bar as one bar or pills, 48 dp or a compact 40 dp (Customizer › Sliders)
- [x] App text size 80–130 % in Settings › Reading, the lyrics keeping their own size

### Phase 3 — Owner requests: sheets, sync, Customize, chords, dock

From the owner's approved samples (2026-12-18). One branch per item,
stacked in this order.

- [x] Every sheet on the style's own page; Aa sheet: no size chips, Start delay inside Auto-scroll
- [x] Sync with Google as one Settings row and a sheet; backup icons Save ↓ / Restore ↑
- [x] Customize: no mini book bar in the preview, no ✓ on the Lyrics and Slider tiles
- [x] Chord editor: Delete in place of the Edit pill; chord sheet Major / Minor → Key → In this key → Add, saved with OK
- [x] Auto-scroll dock: progress line on top; − / + or skip icons (Customize › Lyrics)

### Phase 3 — Owner requests: Customize Apply, Aa sheet, sheet choices

From the owner's approved samples (2026-12-18). One branch per item,
stacked in this order.

- [x] Customize: no Preview / example hymn; Apply quiet until a change, saves and stays
- [x] Aa sheet: one set of controls in the theme's shapes (40 dp, tints, quiet Reset); every sheet's choices (App text size, Line spacing, Start delay, Major / Minor) follow
- [x] Show chips solid when on (no ✓); Text badge "19 sp" only; App text size 80 %; Customize picks work after Apply (D-163)
- [x] Lyrics header: Compact = number chip (default), Card, Classic; new sketch picker with a Default badge; no Customize description (D-164)
- [x] Default layout verse (Inline default, Drop, Label) and chorus (Indent default, Bracket, Card) styles; pickers in Aa › Look and Customize › Lyrics (D-165)
- [x] Label verse = italic "Verse 1"; Band chorus (the old tinted band with 🔁) replaces Indent as the default; CHORUS 13.5 sp, icons 18 dp; no Default pill in either picker (D-166)
- [x] Settings › Show & hide sheet (Lyrics page · Home switches, Full chorus added; all on by default but Hymn of the Day); App text size as five "Aa" tiles; Customize cards without captions or preset notes, the preset's own option shown chosen (D-167)

### Phase 3 — Owner request: app icon

From the owner's approved sample (2026-12-19). One branch per item,
stacked in this order.

- [x] Lyre as the app icon, Book & Music as a second launcher entry; the launch screen follows the pick from Android 13 (D-168)
- [x] Settings › App › App icon row and sheet: Lyre (default) or Book & Music (D-168)

### Phase 3 — Owner request: UI/UX audit Round 2

From the owner's approved Round 2 samples (2026-12-19, Liquid Glass and
AMOLED Cyber-Mint). One branch per item, stacked in this order.

- [x] Search & Saved: no-match card with Did you mean as its button; setlist rows "No. 93 · Houbungla"; opaque menus, Delete collection in red (D-180)
- [x] Dialogs, fields, switches and buttons: opaque dialogs; field and off-switch outline tokens; quiet disabled buttons; readable Delete on dark themes (D-181)
- [x] Action sheets: Share text, Import chords with ".cho file (ChordPro)"; verse sheet rows; ✓ Added in Add to setlist (D-182)
- [x] Reader dock: the idle ⏭ gets the soft disc ⏮ has (D-183)
- [x] Large-text QA (screenshot tour at 200 %): Did you mean wraps instead of cutting the word; Add to setlist names take two lines beside ✓ Added; tour step 19 reaches the Custom size dialog again; Import / Share chords drop the ".cho file (ChordPro)" line (owner: one-line rows stay centred)

### Phase 3 — Owner request: Aa sheet sections

From the owner's sketch (2026-12-20). One branch per item, stacked in
this order. The Lyrics header styles stay as they are.

- [x] Aa sheet: four sections with hairlines instead of cards; − / + like Settings › Text size; captions over Line spacing, Start delay and every Look row; "This hymn only"; background names (D-184)

### Phase 3 — Owner report: App text size flash

From the owner's report (2026-12-20): changing App text size still
looked like a flash after D-179.

- [x] App text size: a new size fades in over a picture of the old one, the sheet's height gliding; the chord editor follows App text size (D-185)

### Phase 3 — Production audit

Senior-engineer audit before v1.0; the plan, findings and progress live
in docs/AUDIT.md (each step's plan pushed before the step starts).

- [ ] Step 1: every UI file read, findings fixed and tested
- [ ] Step 2: core, data, security, build and CI read, findings fixed and tested
- [ ] Step 3: repo quality report and plan (docs/REPO-QUALITY-REPORT.md)
- [x] Step 4: delta audit of #157–#209 before hymn updates ship, findings fixed and tested (docs/AUDIT.md)
- [x] Step 5: review of the external audit before v1.0, findings fixed and tested (docs/AUDIT.md)

### Phase 4 — Youth Features (Lyric Cards & Collections)

| Task | Acceptance Gate | 
| ----- | ----- | 
| Upgrade `ShareVerseSheet` with `LyricCardRenderer.kt` (9:16 Story & 1:1 Post offline image export with curated backgrounds) | Generates crisp PNG & opens Android Share Sheet offline | 
| Add Collections/Tags management in Favourites tab (`Favourites / Collections / History`) | Create, rename, delete, assign hymns; survives app updates | 
| Add optional `chords` / `key` fields in `validate_data.py` & Reader toggle chip (when data exists) | Existing 755 hymns remain 100% valid | 

### Phase 5 — v1.0 Release & Post-v1.0 OTA Updates

| Task | Acceptance Gate | 
| ----- | ----- | 
| Full manual old-phone pass (Airplane mode, 200% font, Auto-Scroll, Lyric Card, Backup/Restore) | Zero blockers | 
| Signed GitHub Release draft (`-PreleasePack`, SHA-256, updated `CHANGELOG.md`) | Verified install & upgrade path | 
| **Post-v1.0 (v1.1):** Opt-in static OTA pack updater (`manifest.json` + `hymns-pack.json` via GitHub Releases) | Safe atomic import; rollback on failure preserves previous DB | 

### Phase 5 — Drive sync (D-141)

Opt-in Sign in with Google in Settings; favourites, setlists, own chords
and per-hymn auto-scroll times shared through the reader's Drive app
folder. One branch per step, in this order.

- [x] Sync file and three-way merge (domain, unit-tested)
- [x] Setlists carry a shared ID (user.db v5); the phone's rows read and written for a sync
- [x] Drive app-folder client (REST, no Google Drive library)
- [x] Sign in with Google for the Drive app folder (AuthorizationClient)
- [x] One sync: merge with the base, write the phone, upload, deleted cloud copy, newer-app file, starting over on a race
- [x] Sync runs by itself (sign-in, leaving the app, opening it, daily, Sync now), waits for the network, retries
- [x] Settings › Account card: sign in, status, Sync now, sign out, delete cloud backup, switching account
- [x] Privacy policy page (site/privacy.html on GitHub Pages, About › Privacy policy), owner setup guide (docs/DRIVE-SYNC-SETUP.md), final plan (docs/handoff/drive-sync-final-plan.md)
- [ ] Two-phone test on devices; release
- [ ] Owner: Google Cloud project, Drive API, scope, Android clients for the release and Test APK keys, Pages on (done); branding links and brand verification (Search Console for alalkipgen.github.io), consent screen in production (docs/DRIVE-SYNC-SETUP.md)

### Phase 5 — Hymn data: private texts, sealed packs, hymn updates

From the owner's v1 final plan (2026-12-19). One branch per step, in
this order.

- [x] Release workflow on pinned actions in a `release` environment (D-169)
- [x] Hymn texts in the private Kuki-Labu-Data; pull requests and CI on a synthetic fixture (D-170)
- [x] Apps carry the pack sealed, one pack key per channel (D-171)
- [x] Settings › Hymn updates: signed manifest and sealed pack from Kuki-Labu-hymns, publish and verify tools, release guard (D-172)
- [x] Owner: KEYSTORE_* secrets into the `release` environment; purge the hymn texts from the public repository's history (D-173); new keys with off-site backups (D-174)
- [x] Rights: `owner-decision` status for the KBC books; release floor proofread pass 1 (D-175)
- [ ] First production hymn update (needs a book with settled rights)

### Phase 6 — Collections inside Favourites

From the owner's v1 final plan (2026-12-19), options D1 = A and D2 as
recommended.

- [x] user.db 6 (`collections`, `collection_entries`), sync and backup files format 2 with collections, merge and the every-hymn-is-a-favourite rule (D-176)
- [x] ⋮ › Add to collection sheet; collection chips in Saved › Favourites with Rename · Delete and Undo; Remove from <collection> (D-176)
- [ ] Two-phone sync check of collections on devices

## 9. Engineering Workflow & PR Rules (For Human & AI Contributors)

* **Branching:** One task = one small branch (`work/<short-name>`) = one PR (`~400` changed lines max where practical).

* **Decision Log:** Any new dependency, Room schema migration, theme/design rule change, or rights policy update must append a `D-xx` entry in `docs/DECISIONS.md`.

* **Definition of Done:**

  * Plan phase & task referenced

  * Unit / instrumented / Room migration tests added & passing

  * `validate_data.py` clean (for data changes)

  * CI green (including architecture grep checks & web golden CI)

  * Screenshots attached for all UI/Theme/Reader changes

  * No lyric data copied from third-party apps

## 10. Open Questions

Raised by Drive sync (D-141 – D-143):

* **Reset to default and per-hymn auto-scroll times.** Reset to default
  clears this phone's per-hymn auto-scroll times; once the reader is
  signed in, Drive sync carries that removal to their other phones,
  like any removal. Keep that, or leave per-hymn times out of Reset to
  default?

Raised by the production audit (docs/AUDIT.md):

* ~~**App text size above Android's 200 %.**~~ Answered 2026-12-17:
  cap the product at 200 % (D-120) — #154.
* ~~**A hung instrumented run.**~~ Answered 2026-12-17: stop it after
  20 min, name the last test started and run once more; red with the
  name if it hangs again (D-119) — #153.

Owner decisions the custom-theme review (D-88 – D-94) could not make:

* **Third-party names in theme and option names.** "Nothing Swiss",
  "Spotify Pro Teal", "iOS Aura Pastel", "Kindle E-Ink Paper",
  "iOS pill-fill bar", "Spotify Full-Bleed", "Apple Music Glow",
  "Spotify Circle" and "Apple Glass Orb" name other companies'
  products. Keep them, or rename them to plain descriptions before a
  Play Store release? The option names and notes still live in Kotlin
  (`UiVariantModels.kt`, `SettingsStore.kt`); they move to
  `strings.xml` once this is settled, so they move once.
* **Hymn of the Day gradients of some presets.** With the preset's own
  accent, the hero gradient falls under 4.5:1 at one end: the title on
  Bento Vibrant (2.99:1 at the start), Soft Clay (3.68:1), Sakura Blush
  (3.53:1 at the end), Sunset Ember (3.56:1 at the start) and M3
  Expressive (3.74:1 at the end); the subtitle on Nordic Zen, Spotify
  Pro Teal, iOS Aura Pastel and Retro Y2K (4.14–4.49:1). The card is
  off by default. Retune those hero colours (each theme's hero changes
  slightly), or keep them? The custom accents already pass.
* ~~**Legacy Dynamic colour.**~~ Answered 2026-12-17: keep Dynamic; a
  wallpaper palette of the other mode than the style brings its own
  backdrop and glass, tested for every preset (D-122) — #156. The
  preset's own chorus band, badges and gradients still keep their
  colours (each pairs its own text, so it reads).
