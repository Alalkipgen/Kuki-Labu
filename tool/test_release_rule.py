#!/usr/bin/env python3
"""Release-rule fixture test (see docs/DECISIONS.md).

Builds a throwaway repo layout with two books from the data root (the
private data when present, else the public fixture; tool/data_root.py): the
smallest one is marked settled (owner-decision, every song at the release
proofread floor, tool/release_rule.py)
and another stays unsettled. Then checks that:

1. pack_data.py --release keeps only the settled book and its songs;
2. pack_data.py (dev mode) keeps both books;
3. check_release_pack.py passes the release pack and fails the dev pack;
4. check_release_pack.py opens the sealed pack inside an APK-shaped zip
   (tool/PackSeal.java, a throwaway key) and fails a doctored APK that
   carries an unsettled book, a plain pack, the wrong key or key id;
5. each pack records packMode and a deterministic contentHash that
   differs between the release and dev packs (the re-import key);
6. the meta sidecar mirrors its pack and carries the owner's notice (D-197).

Runs offline with the standard library and a JDK (for PackSeal); exit 0 = pass.
"""
import base64
import json
import os
import shutil
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tool"))
from data_root import data_root  # noqa: E402
from pack_data import NOTICE  # noqa: E402
from release_rule import RELEASE_PROOFREAD, SETTLED  # noqa: E402

# The copied tools must read the throwaway layout, never the caller's data root.
CLEAN_ENV = {k: v for k, v in os.environ.items() if k != "KUKI_DATA_ROOT"}


KEY_ENV, OTHER_KEY_ENV = "KUKI_TEST_PACK_KEY", "KUKI_TEST_OTHER_KEY"
CLEAN_ENV[KEY_ENV] = base64.b64encode(os.urandom(32)).decode()
CLEAN_ENV[OTHER_KEY_ENV] = base64.b64encode(os.urandom(32)).decode()


def run(*cmd: str) -> subprocess.CompletedProcess:
    return subprocess.run([sys.executable, *cmd], capture_output=True, text=True, env=CLEAN_ENV)


def java() -> str:
    home = os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin" / "java") if home else "java"


def seal(tool_dir: Path, pack_json: Path, out: Path, key_id: str = "test-1") -> None:
    pack = json.loads(pack_json.read_text(encoding="utf-8"))
    r = subprocess.run([java(), str(tool_dir / "PackSeal.java"), "seal", "--key-env", KEY_ENV,
                        "--key-id", key_id, "--data-version", str(pack["dataVersion"]),
                        "--content-hash", pack["contentHash"], "--pack-mode", pack["packMode"],
                        str(pack_json), str(out)], capture_output=True, text=True, env=CLEAN_ENV)
    if r.returncode != 0:
        raise RuntimeError(f"PackSeal seal failed: {r.stderr}")


def main() -> int:
    source = data_root() / "data"
    manifest = json.loads((source / "manifest.json").read_text(encoding="utf-8"))
    sizes = []
    for meta in manifest["books"]:
        book = json.loads((source / "books" / meta["id"] / "book.json").read_text(encoding="utf-8"))
        sizes.append((len(book["entries"]), meta["id"]))
    sizes.sort()
    if len(sizes) < 2:
        print(f"test_release_rule: need at least two books in {source}", file=sys.stderr)
        return 1
    settled_id, unsettled_id = sizes[0][1], sizes[1][1]
    failures = []
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        (root / "tool").mkdir()
        for name in ("pack_data.py", "validate_data.py", "check_release_pack.py", "data_root.py", "release_rule.py",
                     "repeat_rule.py", "PackSeal.java"):
            shutil.copy(ROOT / "tool" / name, root / "tool" / name)
        # The copied layout is its own data root: private-data/ in the throwaway repo.
        data = root / "private-data" / "data"
        data.mkdir(parents=True)
        for f in source.iterdir():
            if f.is_file():
                shutil.copy(f, data / f.name)
        (data / "books").mkdir()
        for book_id in (settled_id, unsettled_id):
            shutil.copytree(source / "books" / book_id, data / "books" / book_id)
        m = json.loads((data / "manifest.json").read_text(encoding="utf-8"))
        m["books"] = [b for b in m["books"] if b["id"] in (settled_id, unsettled_id)]
        for b in m["books"]:
            if "rightsStatus" in b:
                b["rightsStatus"] = "owner-decision" if b["id"] == settled_id else "unsettled"
        (data / "manifest.json").write_text(json.dumps(m, ensure_ascii=False, indent=1), encoding="utf-8")
        settled_dir = data / "books" / settled_id
        book = json.loads((settled_dir / "book.json").read_text(encoding="utf-8"))
        book["rightsStatus"] = "owner-decision"
        (settled_dir / "book.json").write_text(json.dumps(book, ensure_ascii=False, indent=1), encoding="utf-8")
        for song_file in (settled_dir / "songs").glob("*.json"):
            song = json.loads(song_file.read_text(encoding="utf-8"))
            song["proofread"] = RELEASE_PROOFREAD
            song_file.write_text(json.dumps(song, ensure_ascii=False, indent=1), encoding="utf-8")
        unsettled_book = json.loads((data / "books" / unsettled_id / "book.json").read_text(encoding="utf-8"))
        if unsettled_book.get("rightsStatus") in SETTLED:
            unsettled_book["rightsStatus"] = "unsettled"
            (data / "books" / unsettled_id / "book.json").write_text(
                json.dumps(unsettled_book, ensure_ascii=False, indent=1), encoding="utf-8")

        rel, dev = root / "release.json", root / "dev.json"
        for mode, out in (("--release", rel), (None, dev)):
            r = run(str(root / "tool" / "pack_data.py"), *([mode] if mode else []), "--output", str(out))
            if r.returncode != 0:
                failures.append(f"pack_data {mode or 'dev'} failed: {r.stdout}{r.stderr}")
        if not failures:
            rp = json.loads(rel.read_text(encoding="utf-8"))
            dp = json.loads(dev.read_text(encoding="utf-8"))
            if [b["id"] for b in rp["books"]] != [settled_id]:
                failures.append(f"release pack books = {[b['id'] for b in rp['books']]}, want [{settled_id}]")
            settled_songs = {e["songId"] for e in book["entries"]}
            if not rp["songs"] or any(s["id"] not in settled_songs for s in rp["songs"]):
                failures.append("release pack carries songs outside the settled book")
            if sorted(b["id"] for b in dp["books"]) != sorted([settled_id, unsettled_id]):
                failures.append("dev pack should keep both books")
            check = str(root / "tool" / "check_release_pack.py")
            if run(check, str(rel)).returncode != 0:
                failures.append("check_release_pack rejected the settled-only release pack")
            if run(check, str(dev)).returncode == 0:
                failures.append("check_release_pack accepted a pack with an unsettled book")
            tool = root / "tool"
            sealed_rel, sealed_dev = root / "release.klp", root / "dev.klp"
            seal(tool, rel, sealed_rel)
            seal(tool, dev, sealed_dev)
            apks = {}
            for name, entries in (("good", {"assets/hymns-pack.klp": sealed_rel}),
                                  ("bad", {"assets/hymns-pack.klp": sealed_dev}),
                                  ("plain", {"assets/hymns-pack.klp": sealed_rel,
                                             "assets/hymns-pack.json": rel}),
                                  ("aab", {"base/assets/hymns-pack.klp": sealed_rel})):
                apk = root / (f"{name}.aab" if name == "aab" else f"{name}.apk")
                with zipfile.ZipFile(apk, "w") as z:
                    z.writestr("AndroidManifest.xml", b"")
                    for entry, src in entries.items():
                        z.write(src, entry)
                apks[name] = str(apk)
            key = ("--key-env", KEY_ENV)
            if run(check, apks["good"], *key).returncode != 0:
                failures.append("check_release_pack rejected a compliant sealed APK")
            if run(check, apks["good"], *key, "--key-id", "test-1").returncode != 0:
                failures.append("check_release_pack rejected a sealed APK with the expected key id")
            if run(check, apks["aab"], *key).returncode != 0:
                failures.append("check_release_pack rejected a compliant sealed AAB")
            if run(check, apks["bad"], *key).returncode == 0:
                failures.append("check_release_pack accepted a doctored APK with an unsettled book")
            if run(check, apks["plain"], *key).returncode == 0:
                failures.append("check_release_pack accepted an APK that also carries a plain pack")
            if run(check, apks["good"]).returncode == 0:
                failures.append("check_release_pack accepted a sealed APK without a key")
            if run(check, apks["good"], "--key-env", OTHER_KEY_ENV).returncode == 0:
                failures.append("check_release_pack opened a sealed APK with the wrong key")
            if run(check, apks["good"], *key, "--key-id", "prod-1").returncode == 0:
                failures.append("check_release_pack accepted a pack sealed for another key id")
            # The re-import key.
            if rp.get("packMode") != "release" or dp.get("packMode") != "dev":
                failures.append(f"packMode = {rp.get('packMode')}/{dp.get('packMode')}, want release/dev")
            for name, p in (("release", rp), ("dev", dp)):
                h = p.get("contentHash", "")
                if len(h) != 64 or any(c not in "0123456789abcdef" for c in h):
                    failures.append(f"{name} pack contentHash is not a sha256 hex digest: {h!r}")
            if rp.get("contentHash") == dp.get("contentHash"):
                failures.append("release and dev packs share a contentHash")
            # The meta sidecar matches its pack, and a stale one is caught.
            meta_dir = root / "with-meta"
            meta_dir.mkdir()
            mpack, mmeta = meta_dir / "hymns-pack.json", meta_dir / "hymns-pack.meta.json"
            r = run(str(root / "tool" / "pack_data.py"), "--release", "--output", str(mpack), "--meta", str(mmeta))
            if r.returncode != 0 or not mmeta.is_file():
                failures.append(f"pack_data --meta wrote no sidecar: {r.stdout}{r.stderr}")
            else:
                pk = json.loads(mpack.read_text(encoding="utf-8"))
                mt = json.loads(mmeta.read_text(encoding="utf-8"))
                want = {k: pk[k] for k in ("dataVersion", "packMode", "contentHash", "normalization")}
                want["songCount"] = len(pk["songs"])
                want["notice"] = NOTICE
                if mt != want:
                    failures.append(f"meta sidecar {sorted(mt)} does not mirror its pack")
                if run(check, str(mpack)).returncode != 0:
                    failures.append("check_release_pack rejected a pack with a matching meta sidecar")
                meta_apk, mklp = root / "meta.apk", meta_dir / "hymns-pack.klp"
                seal(tool, mpack, mklp)
                with zipfile.ZipFile(meta_apk, "w") as z:
                    z.write(mklp, "assets/hymns-pack.klp")
                    z.write(mmeta, "assets/hymns-pack.meta.json")
                if run(check, str(meta_apk), *key).returncode != 0:
                    failures.append("check_release_pack rejected an APK with a matching meta sidecar")
                mt["contentHash"] = "0" * 64
                mmeta.write_text(json.dumps(mt), encoding="utf-8")
                if run(check, str(mpack)).returncode == 0:
                    failures.append("check_release_pack accepted a stale meta sidecar")
            again = root / "release-again.json"
            r = run(str(root / "tool" / "pack_data.py"), "--release", "--output", str(again))
            if r.returncode != 0 or json.loads(again.read_text(encoding="utf-8")).get("contentHash") != rp.get("contentHash"):
                failures.append("contentHash is not deterministic across two release packs")
    for f in failures:
        print(f"FAIL: {f}", file=sys.stderr)
    print(f"test_release_rule: settled={settled_id} unsettled={unsettled_id} "
          f"{'PASS' if not failures else f'{len(failures)} failure(s)'}")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
