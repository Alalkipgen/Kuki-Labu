#!/usr/bin/env bash
# Runs the instrumented tests for the CI ui-tests job.
#
# The CI emulator sometimes loses its system server or drops off adb in
# the middle of a run ("System has crashed", "Can't find service:
# package", "adb: device offline"): every test after that point is lost
# and the job goes red with no test at fault. Only then is the run
# repeated, once, after the emulator is back. A test that fails on its
# own is never retried.
set -uo pipefail

log="${RUNNER_TEMP:-/tmp}/connected-tests.log"
system_crash='System has crashed|Can'"'"'t find service: package|adb: device offline'

run_tests() {
  ./gradlew connectedDebugAndroidTest 2>&1 | tee "$log"
  return "${PIPESTATUS[0]}"
}

wait_for_emulator() {
  timeout 300 adb wait-for-device || return 1
  for _ in $(seq 1 60); do
    booted="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
    if [ "$booted" = "1" ] && adb shell pm path android >/dev/null 2>&1; then
      adb shell input keyevent 82 >/dev/null 2>&1 || true
      return 0
    fi
    sleep 5
  done
  echo "The emulator did not come back within 5 minutes." >&2
  return 1
}

run_tests
status=$?
if [ "$status" -eq 0 ]; then
  exit 0
fi

if ! grep -Eq "$system_crash" "$log"; then
  exit "$status"
fi

echo "::warning title=Emulator system crash::The emulator crashed or went offline mid-run; running the instrumented tests once more."
wait_for_emulator || exit "$status"
run_tests
