#!/usr/bin/env bash
# Runs the instrumented tests for the CI ui-tests job.
#
# The CI emulator sometimes loses its system server or drops off adb in
# the middle of a run ("System has crashed", "Can't find service:
# package", "adb: device offline", "device 'emulator-5554' not found"): every test after that point is lost
# and the job goes red with no test at fault. Only then is the run
# repeated, once, after the emulator is back (booted again if it does
# not return by itself). A test that fails on its own is never retried.
set -uo pipefail

log="${RUNNER_TEMP:-/tmp}/connected-tests.log"
system_crash='System has crashed|Can'"'"'t find service: package|adb: device offline|adb: device '"'"'emulator-[0-9]+'"'"' not found'

run_tests() {
  ./gradlew connectedDebugAndroidTest 2>&1 | tee "$log"
  return "${PIPESTATUS[0]}"
}

# True once the emulator answers adb with a fully booted system.
emulator_ready() {
  [ "$(adb get-state 2>/dev/null)" = "device" ] || return 1
  booted="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
  [ "$booted" = "1" ] && adb shell pm path android >/dev/null 2>&1
}

wait_until_ready() {
  local deadline=$((SECONDS + $1))
  while [ "$SECONDS" -lt "$deadline" ]; do
    emulator_ready && return 0
    sleep 5
  done
  return 1
}

# An emulator that dropped off adb rarely comes back on its own (CI run
# for bc946ce waited 5 minutes for nothing), so after a minute it is
# stopped and booted again from the same AVD the runner created.
restart_emulator() {
  echo "The emulator did not come back; booting it again."
  sudo -n dmesg 2>/dev/null | grep -iE "out of memory|killed process" | tail -3 || true
  adb emu kill >/dev/null 2>&1 || true
  sleep 5
  pkill -9 -f qemu-system >/dev/null 2>&1 || true
  adb kill-server >/dev/null 2>&1 || true
  adb start-server >/dev/null 2>&1 || true
  # The options the runner started it with (EMULATOR_OPTIONS in ci.yml).
  # shellcheck disable=SC2086
  nohup "$ANDROID_HOME/emulator/emulator" -avd "${AVD_NAME:-test}" \
    ${EMULATOR_OPTIONS:--no-window -gpu swiftshader_indirect -no-snapshot -noaudio -no-boot-anim} \
    >"${RUNNER_TEMP:-/tmp}/emulator-restart.log" 2>&1 &
}

bring_emulator_back() {
  adb reconnect offline >/dev/null 2>&1 || true
  if ! wait_until_ready 60; then
    restart_emulator
    if ! wait_until_ready 300; then
      echo "The emulator did not come back within 6 minutes." >&2
      tail -20 "${RUNNER_TEMP:-/tmp}/emulator-restart.log" >&2 || true
      return 1
    fi
  fi
  adb shell input keyevent 82 >/dev/null 2>&1 || true
  for scale in window_animation_scale transition_animation_scale animator_duration_scale; do
    adb shell settings put global "$scale" 0.0 >/dev/null 2>&1 || true
  done
  # Gradle could not uninstall the app from an offline emulator, and a
  # reinstall keeps its data: the repeat must start from a fresh install
  # like the first run (CI run for b3f6564 failed on favourites left over).
  for package in $(adb shell pm list packages com.kukilabu 2>/dev/null | tr -d '\r' | sed 's/^package://'); do
    adb uninstall "$package" >/dev/null 2>&1 || true
  done
}

run_tests
status=$?
if [ "$status" -eq 0 ]; then
  exit 0
fi

if ! grep -Eq "$system_crash" "$log"; then
  exit "$status"
fi

host_cpu="$(grep -m1 'model name' /proc/cpuinfo 2>/dev/null | cut -d: -f2 | sed 's/^ *//')"
echo "::warning title=Emulator system crash::The emulator crashed or went offline mid-run (host CPU: ${host_cpu:-unknown}); running the instrumented tests once more."
bring_emulator_back || exit "$status"
run_tests
