#!/usr/bin/env python3
"""publish_pack.py test (see docs/DATA.md, "Hymn updates").

On a copy of the fixture marked as real data, with throwaway keys, checks
that publish_pack.py:

1. writes exactly manifest.json, its signature and the sealed pack — no
   plain pack — and the manifest describes the pack (books, counts, size,
   SHA-256, tag, file name), the signature verifies, the pack opens;
2. refuses the synthetic fixture, an unchanged dataVersion, a hymn
   number that is gone, a production update with no settled book, and a
   signing key that is not the one apps trust (leaving nothing behind);
3. accepts the next dataVersion against the previous update, and with
   --allow-book-removal a book that is gone entirely;
4. verify_published.py --compare-bundled (the app release guard) refuses
   a bundled pack older than the published update, or the same
   dataVersion with other content, and passes an equal or newer one;
5. the web channel (D-210) seals settled books only with key id web-1,
   tags data-v<N>, keeps the asked minAppVersionCode (no D-198 floor),
   checks the signature against tool/keys/web-signing.pub, and refuses a
   pack with nothing settled.

Runs offline with the standard library and a JDK; exit 0 = pass.
"""
import base64
import hashlib
import json
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FIXTURE = ROOT / "fixtures"
sys.path.insert(0, str(ROOT / "tool"))
from publish_pack import NO_LANGUAGE_MIN_APP, min_app_version_code  # noqa: E402
from release_rule import RELEASE_PROOFREAD  # noqa: E402

# The X.509 SubjectPublicKeyInfo header of an uncompressed P-256 public key.
P256_SPKI = bytes.fromhex("3059301306072a8648ce3d020106082a8648ce3d030107034200")


def java() -> str:
    home = os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin" / "java") if home else "java"


def main() -> int:
    failures = []
    with tempfile.TemporaryDirectory() as tmp:
        t = Path(tmp)
        env = {k: v for k, v in os.environ.items() if k != "KUKI_DATA_ROOT"}
        env["T_PACK"] = base64.b64encode(os.urandom(32)).decode()
        subprocess.run([java(), str(ROOT / "tool" / "PackSeal.java"), "keygen-signing", str(t / "s.pk8"), str(t / "s.pub")], check=True)
        subprocess.run([java(), str(ROOT / "tool" / "PackSeal.java"), "keygen-signing", str(t / "o.pk8"), str(t / "o.pub")], check=True)
        env["T_SIGN"] = (t / "s.pk8").read_text().strip()
        env["T_OTHER_SIGN"] = (t / "o.pk8").read_text().strip()

        real = t / "real"
        shutil.copytree(FIXTURE / "data", real / "data")
        shutil.copytree(FIXTURE / "test-data", real / "test-data")
        manifest_path = real / "data" / "manifest.json"

        def set_version(n: int) -> None:
            m = json.loads(manifest_path.read_text(encoding="utf-8"))
            m.pop("fixture", None)
            m["dataVersion"] = n
            manifest_path.write_text(json.dumps(m, indent=2), encoding="utf-8")

        def publish(out: Path, *extra: str, root: Path = real, channel: str = "staging", sign: str = "T_SIGN",
                    apps_key: bool = False):
            public = [] if apps_key else ["--public-key", str(t / "s.pub")]
            return subprocess.run([sys.executable, str(ROOT / "tool" / "publish_pack.py"), "--channel", channel,
                                   "--out", str(out), "--pack-key-env", "T_PACK", "--signing-key-env", sign,
                                   *public, "--data-root", str(root), *extra],
                                  capture_output=True, text=True, env=env)

        set_version(1)
        out1 = t / "out1"
        r = publish(out1)
        if r.returncode != 0:
            print(f"FAIL: first staging publish: {r.stdout}{r.stderr}", file=sys.stderr)
            return 1
        names = sorted(p.name for p in out1.iterdir())
        m = json.loads((out1 / "manifest.json").read_text(encoding="utf-8"))
        klp = out1 / m["file"]
        if names != sorted(["manifest.json", "manifest.json.sig", m["file"]]):
            failures.append(f"published files {names}")
        if not m["file"].startswith(f"hymns-v1-{m['contentHash'][:8]}") or m["tag"] != "staging" or m["keyId"] != "test-1":
            failures.append(f"manifest names {m['file']} / {m['tag']} / {m['keyId']}")
        data = klp.read_bytes()
        if m["size"] != len(data) or m["sha256"] != hashlib.sha256(data).hexdigest():
            failures.append("manifest size/sha256 do not describe the pack")
        r = subprocess.run([java(), str(ROOT / "tool" / "PackSeal.java"), "verify", "--public", str(t / "s.pub"),
                            str(out1 / "manifest.json"), str(out1 / "manifest.json.sig")], capture_output=True, text=True)
        if r.returncode != 0:
            failures.append("the manifest signature does not verify")
        prev_pack = t / "prev.json"
        r = subprocess.run([java(), str(ROOT / "tool" / "PackSeal.java"), "open", "--key-env", "T_PACK", str(klp), str(prev_pack)],
                           capture_output=True, text=True, env=env)
        if r.returncode != 0:
            failures.append("the sealed pack does not open")
        else:
            pack = json.loads(prev_pack.read_text(encoding="utf-8"))
            books = [{"id": b["id"], "title": b["title"], "hymns": len(b["entries"])} for b in pack["books"]]
            if books != m["books"] or len(pack["songs"]) != m["songCount"] or m["songCount"] != 755:
                failures.append("manifest books/songCount do not describe the pack")
            # Hymns without a language field need app 1.0.3 (D-198).
            old_apps_read_it = all("language" in song for song in pack["songs"])
            if m["minAppVersionCode"] != (0 if old_apps_read_it else NO_LANGUAGE_MIN_APP):
                failures.append(f"minAppVersionCode {m['minAppVersionCode']} for this pack")
        prev = ("--previous-manifest", str(out1 / "manifest.json"), "--previous-pack", str(prev_pack))

        def refused(name: str, out: Path, r: subprocess.CompletedProcess, needle: str) -> None:
            if r.returncode != 1 or needle not in r.stderr:
                failures.append(f"{name}: exit {r.returncode}, {r.stderr.strip()[-200:]}")
            if out.exists() and any(out.iterdir()) and name != "non-empty out":
                failures.append(f"{name}: left files behind in {out.name}")

        refused("fixture", t / "o-fixture", publish(t / "o-fixture", root=FIXTURE), "pack_data failed")
        refused("same version", t / "o-same", publish(t / "o-same", *prev), "nothing new")
        refused("prod with nothing settled", t / "o-prod", publish(t / "o-prod", channel="prod"), "no hymns")
        refused("untrusted signing key", t / "o-key", publish(t / "o-key", sign="T_OTHER_SIGN"), "not the one apps trust")

        set_version(2)
        r = publish(t / "out2", *prev)
        if r.returncode != 0:
            failures.append(f"next dataVersion refused: {r.stderr.strip()}")
        elif json.loads((t / "out2" / "manifest.json").read_text())["dataVersion"] != 2:
            failures.append("second update is not data v2")

        # A hymn number gone: its entry and song leave one book. (Schema 2
        # ties every ID to its number, so a swap no longer validates, D-198.)
        book_file = real / "data" / "books" / "lachom" / "book.json"
        book = json.loads(book_file.read_text(encoding="utf-8"))
        saved = book_file.read_text(encoding="utf-8")
        gone = book["entries"].pop()
        song_file = next((book_file.parent / "songs").glob(f"{gone['number']:03d}-*.json"))
        saved_song = song_file.read_text(encoding="utf-8")
        song_file.unlink()
        book_file.write_text(json.dumps(book, indent=1), encoding="utf-8")
        set_version(3)
        refused("hymn number gone", t / "o-renumber", publish(t / "o-renumber", *prev), "hymn numbers changed")
        book_file.write_text(saved, encoding="utf-8")
        song_file.write_text(saved_song, encoding="utf-8")

        # A whole book withdrawn: refused, unless --allow-book-removal.
        dm = json.loads(manifest_path.read_text(encoding="utf-8"))
        dm["books"] = [b for b in dm["books"] if b["id"] != "lachom"]
        manifest_path.write_text(json.dumps(dm, indent=2), encoding="utf-8")
        shutil.rmtree(real / "data" / "books" / "lachom")
        refused("removed book", t / "o-removed", publish(t / "o-removed", *prev), "hymn numbers changed")
        r = publish(t / "out4", *prev, "--allow-book-removal")
        if r.returncode != 0:
            failures.append(f"--allow-book-removal refused a withdrawn book: {r.stderr.strip()[-300:]}")

        # The web channel (D-210), on a copy with one settled, proofread book.
        refused("web with nothing settled", t / "o-web-none", publish(t / "o-web-none", channel="web"), "no hymns")
        web = t / "web"
        shutil.copytree(FIXTURE / "data", web / "data")
        shutil.copytree(FIXTURE / "test-data", web / "test-data")
        wm = json.loads((web / "data" / "manifest.json").read_text(encoding="utf-8"))
        wm.pop("fixture", None)
        wm["dataVersion"] = 1
        for b in wm["books"]:
            if b["id"] == "ladeilhen" and "rightsStatus" in b:
                b["rightsStatus"] = "owner-decision"
        (web / "data" / "manifest.json").write_text(json.dumps(wm, indent=2), encoding="utf-8")
        settled = web / "data" / "books" / "ladeilhen"
        book = json.loads((settled / "book.json").read_text(encoding="utf-8"))
        book["rightsStatus"] = "owner-decision"
        (settled / "book.json").write_text(json.dumps(book, ensure_ascii=False, indent=1), encoding="utf-8")
        for song_file in (settled / "songs").glob("*.json"):
            song = json.loads(song_file.read_text(encoding="utf-8"))
            song["proofread"] = RELEASE_PROOFREAD
            song_file.write_text(json.dumps(song, ensure_ascii=False, indent=1), encoding="utf-8")
        r = publish(t / "web1", root=web, channel="web")
        if r.returncode != 0:
            failures.append(f"web publish refused: {r.stderr.strip()[-300:]}")
        else:
            wm = json.loads((t / "web1" / "manifest.json").read_text(encoding="utf-8"))
            got = (wm["channel"], wm["keyId"], wm["tag"], wm["packMode"], [b["id"] for b in wm["books"]])
            if got != ("web", "web-1", "data-v1", "release", ["ladeilhen"]):
                failures.append(f"web manifest says {got}")
            web_pack = t / "web1.json"
            r = subprocess.run([java(), str(ROOT / "tool" / "PackSeal.java"), "open", "--key-env", "T_PACK",
                                str(t / "web1" / wm["file"]), str(web_pack)], capture_output=True, text=True, env=env)
            if r.returncode != 0 or '"web-1"' not in r.stdout:
                failures.append(f"the web pack does not open as key id web-1: {r.stdout}{r.stderr}")
            else:
                android_floor = min_app_version_code(json.loads(web_pack.read_text(encoding="utf-8")), 0)
                if android_floor != NO_LANGUAGE_MIN_APP or wm["minAppVersionCode"] != 0:
                    failures.append(f"web minAppVersionCode {wm['minAppVersionCode']} (Android floor {android_floor})")
        r = publish(t / "web2", "--min-app-version-code", "100", root=web, channel="web")
        if r.returncode != 0 or json.loads((t / "web2" / "manifest.json").read_text())["minAppVersionCode"] != 100:
            failures.append(f"web: the asked minAppVersionCode is not kept: {r.stderr.strip()[-300:]}")
        refused("web: a key apps do not trust", t / "o-web-key",
                publish(t / "o-web-key", root=web, channel="web", apps_key=True), "tool/keys/web-signing.pub")
        keys = sorted((ROOT / "tool" / "keys").glob("*-signing.pub"))
        if "web-signing.pub" not in [k.name for k in keys]:
            failures.append("tool/keys/web-signing.pub is missing")
        for key in keys:
            spki = base64.b64decode(key.read_text(encoding="ascii").strip(), validate=True)
            if len(spki) != 91 or not spki.startswith(P256_SPKI):
                failures.append(f"tool/keys/{key.name} is not a P-256 public key")
    failures += compare_bundled_cases()
    failures += min_app_cases()
    for f in failures:
        print(f"FAIL: {f}", file=sys.stderr)
    print(f"test_publish_pack: {'PASS' if not failures else f'{len(failures)} failure(s)'}")
    return 1 if failures else 0


def min_app_cases() -> list[str]:
    """An update whose hymns lack the language field asks older apps to update (D-198)."""
    with_language = {"songs": [{"id": "a", "language": "x"}]}
    without = {"songs": [{"id": "a", "language": "x"}, {"id": "b"}]}
    cases = [
        ("all hymns have language", min_app_version_code(with_language, 0), 0),
        ("asked code kept", min_app_version_code(with_language, 10002), 10002),
        ("a hymn without language", min_app_version_code(without, 0), NO_LANGUAGE_MIN_APP),
        ("a higher asked code wins", min_app_version_code(without, 10100), 10100),
    ]
    return [f"min app: {name}: {got} != {want}" for name, got, want in cases if got != want]


def compare_bundled_cases() -> list[str]:
    sys.path.insert(0, str(ROOT / "tool"))
    import contextlib
    import io
    import verify_published
    failures = []
    published = {"dataVersion": 5, "contentHash": "ab" * 32}
    cases = [
        ("an older bundled pack", {"dataVersion": 4, "contentHash": "cd" * 32}, 1),
        ("the same version with other hymns", {"dataVersion": 5, "contentHash": "cd" * 32}, 1),
        ("the same data", {"dataVersion": 5, "contentHash": "ab" * 32}, 0),
        ("a newer bundled pack", {"dataVersion": 6, "contentHash": "cd" * 32}, 0),
    ]
    with tempfile.TemporaryDirectory() as tmp:
        pack = Path(tmp) / "pack.json"
        for what, bundled, want in cases:
            pack.write_text(json.dumps(bundled), encoding="utf-8")
            with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
                got = verify_published.compare_bundled(published, pack)
            if got != want:
                failures.append(f"release guard: {what} gave exit {got}, expected {want}")
    return failures


if __name__ == "__main__":
    raise SystemExit(main())
