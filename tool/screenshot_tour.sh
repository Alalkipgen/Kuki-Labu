#!/usr/bin/env bash
# The screenshot tour (docs/ARCHITECTURE.md §8): runs ScreenshotTour on the
# connected emulator once per system font scale and pulls the PNGs to
# app/build/screenshot-tour/fs<scale>/. Run by
# .github/workflows/screenshot-tour.yml inside the emulator runner; it
# also works against any one connected emulator or phone with adb.
#
#   FONT_SCALES  space-separated system font scales (default "1.0 1.3 2.0")
#   TOUR_STYLE   a UiStyle name, e.g. NEO_BRUTAL (default: the app's default style)
#   TOUR_OPTIONS space-separated layout choices (default none): cards, pills,
#                compact, text90, text115, text130 (ScreenshotTour.TOUR_OPTIONS)
#
# Each Gradle run installs the app fresh and uninstalls it afterwards,
# so every font scale starts from the same first launch. One failing
# step fails the script but never stops the other scales' pictures.
set -u

FONT_SCALES="${FONT_SCALES:-1.0 1.3 2.0}"
TOUR_STYLE="${TOUR_STYLE:-}"
TOUR_OPTIONS="${TOUR_OPTIONS:-}"
OUT="app/build/screenshot-tour"
DEVICE_DIR="/data/local/tmp/kuki-tour"
RUNNER="-Pandroid.testInstrumentationRunnerArguments"

if [[ -n "$TOUR_STYLE" && ! "$TOUR_STYLE" =~ ^[A-Z0-9_]+$ ]]; then
  echo "TOUR_STYLE must be a UiStyle name like NEO_BRUTAL, got: $TOUR_STYLE" >&2
  exit 2
fi
for scale in $FONT_SCALES; do
  if [[ ! "$scale" =~ ^[0-9](\.[0-9]{1,2})?$ ]]; then
    echo "Font scales must look like 1.0 or 1.3, got: $scale" >&2
    exit 2
  fi
done
options=""
for option in $TOUR_OPTIONS; do
  if [[ ! "$option" =~ ^(cards|pills|compact|text90|text115|text130)$ ]]; then
    echo "TOUR_OPTIONS are cards, pills, compact, text90, text115 or text130, got: $option" >&2
    exit 2
  fi
  options="${options:+$options,}$option"
done

demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null 2>&1 || true; }

mkdir -p "$OUT"
adb shell rm -rf "$DEVICE_DIR"

# A calm status bar in every picture: fixed clock, full battery, no
# notification icons (best effort; the tour does not depend on it).
adb shell settings put global sysui_demo_allowed 1 >/dev/null 2>&1 || true
demo enter
demo clock -e hhmm 0900
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4 -e mobile hide
demo notifications -e visible false

status=0
for scale in $FONT_SCALES; do
  label="fs$scale"
  echo "::group::Screenshot tour at font scale $scale"
  adb shell settings put system font_scale "$scale"
  args=("$RUNNER.class=com.kukilabu.ui.ScreenshotTour" "$RUNNER.tour=true" "$RUNNER.tourLabel=$label")
  if [[ -n "$TOUR_STYLE" ]]; then args+=("$RUNNER.tourStyle=$TOUR_STYLE"); fi
  if [[ -n "$options" ]]; then args+=("$RUNNER.tourOptions=$options"); fi
  ./gradlew connectedDebugAndroidTest "${args[@]}" || status=1
  # The next run replaces the test results, so keep each scale's.
  mkdir -p "$OUT/results-$label"
  cp -r app/build/outputs/androidTest-results/. "$OUT/results-$label/" 2>/dev/null || true
  adb pull "$DEVICE_DIR/$label" "$OUT/" || status=1
  echo "::endgroup::"
done

adb shell settings put system font_scale 1.0
demo exit
echo "Pictures: $(find "$OUT" -name '*.png' | wc -l) in $OUT"
exit $status
