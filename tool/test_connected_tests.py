#!/usr/bin/env python3
"""Rules of tool/connected_tests.sh, the CI ui-tests runner.

Runs the script in a scratch directory with a fake ./gradlew and fake
adb / sudo / pkill on PATH, so no emulator is needed:

- a passing run passes once;
- a failing test is never repeated;
- a run lost to an emulator crash is repeated once;
- a run that goes silent past the time limit is stopped, the test it
  was on is named (or that none had started), and the run is repeated
  once on a freshly booted emulator (green if the repeat passes, red
  and named again if it hangs again).

Exit 0 when every rule holds.
"""
import os
import pathlib
import stat
import subprocess
import sys
import tempfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
SCRIPT = ROOT / "tool" / "connected_tests.sh"

FAKE_GRADLEW = """#!/usr/bin/env bash
# Counts test runs; FAKE_MODE says what each run does.
[ "${1:-}" = "--stop" ] && exit 0
n=$(( $(cat runs 2>/dev/null || echo 0) + 1 ))
echo "$n" > runs
case "$FAKE_MODE" in
  pass) echo "BUILD SUCCESSFUL"; exit 0 ;;
  fail) echo "There were failing tests"; exit 1 ;;
  crash-once) [ "$n" -eq 1 ] && { echo "System has crashed"; exit 1; }; echo "BUILD SUCCESSFUL"; exit 0 ;;
  hang-once) [ "$n" -eq 1 ] && exec sleep 30; echo "BUILD SUCCESSFUL"; exit 0 ;;
  hang-always) exec sleep 30 ;;
esac
"""

FAKE_ADB = """#!/usr/bin/env bash
# Counts emulator restarts in the file "reboots" next to ./gradlew.
case "$*" in
  get-state) echo device ;;
  "shell getprop sys.boot_completed") echo 1 ;;
  "emu kill") echo x >> reboots ;;
  "logcat -d -s TestRunner:I")
    [ -z "${FAKE_NO_START:-}" ] && echo "12-17 10:00:00.000  1  1 I TestRunner: started: keypadOpens(com.kukilabu.ui.KeypadTest)" ;;
  logcat*) echo "12-17 10:00:00.000  1  1 I ActivityManager: fake log line" ;;
esac
exit 0
"""

PASS_THROUGH = "#!/usr/bin/env bash\nexit 0\n"


def write_exec(path: pathlib.Path, text: str) -> None:
    path.write_text(text)
    path.chmod(path.stat().st_mode | stat.S_IXUSR | stat.S_IXGRP | stat.S_IXOTH)


def run(mode: str, no_start: bool = False) -> tuple[int, int, int, str]:
    with tempfile.TemporaryDirectory() as tmp:
        work = pathlib.Path(tmp)
        bin_dir = work / "bin"
        bin_dir.mkdir()
        write_exec(work / "gradlew", FAKE_GRADLEW)
        write_exec(bin_dir / "adb", FAKE_ADB)
        for name in ("sudo", "pkill"):
            write_exec(bin_dir / name, PASS_THROUGH)
        env = dict(os.environ)
        env.update(
            PATH=f"{bin_dir}{os.pathsep}{env.get('PATH', '')}",
            FAKE_MODE=mode,
            RUNNER_TEMP=str(work),
            CONNECTED_TESTS_LIMIT="2s",
            ANDROID_HOME=str(work),
        )
        if no_start:
            env["FAKE_NO_START"] = "1"
        done = subprocess.run(
            ["bash", str(SCRIPT)], cwd=work, env=env,
            capture_output=True, text=True, timeout=120,
        )
        runs = int((work / "runs").read_text()) if (work / "runs").exists() else 0
        reboots = len((work / "reboots").read_text().split()) if (work / "reboots").exists() else 0
        return done.returncode, runs, reboots, done.stdout + done.stderr


def main() -> int:
    failures = []

    def check(name: str, ok: bool, output: str) -> None:
        print(("ok   " if ok else "FAIL ") + name)
        if not ok:
            failures.append(name)
            print(output)

    test = "keypadOpens(com.kukilabu.ui.KeypadTest)"

    code, runs, reboots, out = run("pass")
    check("a passing run passes once", code == 0 and runs == 1, out)

    code, runs, reboots, out = run("fail")
    check("a failing test is not repeated", code != 0 and runs == 1, out)

    code, runs, reboots, out = run("crash-once")
    check(
        "a run lost to an emulator crash is repeated once, on the same emulator when it answers",
        code == 0 and runs == 2 and reboots == 0,
        out,
    )

    code, runs, reboots, out = run("hang-once")
    check(
        "a hung run is stopped, named and repeated once on a fresh boot",
        code == 0 and runs == 2 and reboots == 1 and f"while running {test}" in out
        and "Emulator state when the run hung" in out,
        out,
    )

    code, runs, reboots, out = run("hang-always")
    check(
        "a run that hangs twice is red and names the test",
        code != 0 and runs == 2 and f"while running {test}" in out and "::error" in out,
        out,
    )

    code, runs, reboots, out = run("hang-always", no_start=True)
    check(
        "a run that hangs before any test says so",
        code != 0 and runs == 2 and "before the first test started" in out,
        out,
    )

    if failures:
        print(f"{len(failures)} rule(s) broken")
        return 1
    print("connected_tests.sh rules hold")
    return 0


if __name__ == "__main__":
    sys.exit(main())
