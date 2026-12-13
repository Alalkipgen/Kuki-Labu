#!/usr/bin/env python3
"""Release-rule fixture test (see docs/DECISIONS.md).

Builds a throwaway repo layout with two real books from data/: the
smallest one is marked settled (public-domain, every song proofread=2)
and another stays unsettled. Then checks that:

1. pack_data.py --release keeps only the settled book and its songs;
2. pack_data.py (dev mode) keeps both books;
3. check_release_pack.py passes the release pack and fails the dev pack;
4. check_release_pack.py reads the pack inside an APK-shaped zip, and
   fails a doctored APK that carries an unsettled book;
5. each pack records packMode and a deterministic contentHash that
   differs between the release and dev packs (the re-import key);
6. pack_data.py --release --sample sample-data adds the made-up sample
   book of test APKs after the settled book, and check_release_pack.py
   refuses that pack unless --allow-sample is given (D-50).

Runs offline with the standard library only; exit 0 = pass.
"""
import json
import shutil
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def run(*cmd: str) -> subprocess.CompletedProcess:
    return subprocess.run([sys.executable, *cmd], capture_output=True, text=True)


def main() -> int:
    manifest = json.loads((ROOT / "data" / "manifest.json").read_text(encoding="utf-8"))
    sizes = []
    for meta in manifest["books"]:
        book = json.loads((ROOT / "data" / "books" / meta["id"] / "book.json").read_text(encoding="utf-8"))
        sizes.append((len(book["entries"]), meta["id"]))
    sizes.sort()
    if len(sizes) < 2:
        print("test_release_rule: need at least two books in data/", file=sys.stderr)
        return 1
    settled_id, unsettled_id = sizes[0][1], sizes[1][1]
    failures = []
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        (root / "tool").mkdir()
        for name in ("pack_data.py", "validate_data.py", "check_release_pack.py"):
            shutil.copy(ROOT / "tool" / name, root / "tool" / name)
        data = root / "data"
        data.mkdir()
        for f in (ROOT / "data").iterdir():
            if f.is_file():
                shutil.copy(f, data / f.name)
        (data / "books").mkdir()
        for book_id in (settled_id, unsettled_id):
            shutil.copytree(ROOT / "data" / "books" / book_id, data / "books" / book_id)
        m = json.loads((data / "manifest.json").read_text(encoding="utf-8"))
        m["books"] = [b for b in m["books"] if b["id"] in (settled_id, unsettled_id)]
        for b in m["books"]:
            if "rightsStatus" in b:
                b["rightsStatus"] = "public-domain" if b["id"] == settled_id else "unsettled"
        (data / "manifest.json").write_text(json.dumps(m, ensure_ascii=False, indent=1), encoding="utf-8")
        settled_dir = data / "books" / settled_id
        book = json.loads((settled_dir / "book.json").read_text(encoding="utf-8"))
        book["rightsStatus"] = "public-domain"
        (settled_dir / "book.json").write_text(json.dumps(book, ensure_ascii=False, indent=1), encoding="utf-8")
        for song_file in (settled_dir / "songs").glob("*.json"):
            song = json.loads(song_file.read_text(encoding="utf-8"))
            song["proofread"] = 2
            song_file.write_text(json.dumps(song, ensure_ascii=False, indent=1), encoding="utf-8")
        unsettled_book = json.loads((data / "books" / unsettled_id / "book.json").read_text(encoding="utf-8"))
        if unsettled_book.get("rightsStatus") in ("permission", "public-domain"):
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
            good_apk, bad_apk = root / "good.apk", root / "bad.apk"
            for apk, src in ((good_apk, rel), (bad_apk, dev)):
                with zipfile.ZipFile(apk, "w") as z:
                    z.writestr("AndroidManifest.xml", b"")
                    z.write(src, "assets/hymns-pack.json")
            if run(check, str(good_apk)).returncode != 0:
                failures.append("check_release_pack rejected a compliant APK")
            if run(check, str(bad_apk)).returncode == 0:
                failures.append("check_release_pack accepted a doctored APK with an unsettled book")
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
                if mt != want:
                    failures.append(f"meta sidecar {sorted(mt)} does not mirror its pack")
                if run(check, str(mpack)).returncode != 0:
                    failures.append("check_release_pack rejected a pack with a matching meta sidecar")
                meta_apk = root / "meta.apk"
                with zipfile.ZipFile(meta_apk, "w") as z:
                    z.write(mpack, "assets/hymns-pack.json")
                    z.write(mmeta, "assets/hymns-pack.meta.json")
                if run(check, str(meta_apk)).returncode != 0:
                    failures.append("check_release_pack rejected an APK with a matching meta sidecar")
                mt["contentHash"] = "0" * 64
                mmeta.write_text(json.dumps(mt), encoding="utf-8")
                if run(check, str(mpack)).returncode == 0:
                    failures.append("check_release_pack accepted a stale meta sidecar")
            again = root / "release-again.json"
            r = run(str(root / "tool" / "pack_data.py"), "--release", "--output", str(again))
            if r.returncode != 0 or json.loads(again.read_text(encoding="utf-8")).get("contentHash") != rp.get("contentHash"):
                failures.append("contentHash is not deterministic across two release packs")
            # Test APKs: the sample book rides along, and a release check refuses it.
            shutil.copytree(ROOT / "sample-data", root / "sample-data")
            with_sample = root / "with-sample.json"
            r = run(str(root / "tool" / "pack_data.py"), "--release", "--sample", str(root / "sample-data"),
                    "--output", str(with_sample))
            if r.returncode != 0:
                failures.append(f"pack_data --sample failed: {r.stdout}{r.stderr}")
            else:
                sp = json.loads(with_sample.read_text(encoding="utf-8"))
                if [b["id"] for b in sp["books"]] != [settled_id, "ui-sample"]:
                    failures.append(f"sample pack books = {[b['id'] for b in sp['books']]}, want [{settled_id}, ui-sample]")
                if run(check, str(with_sample)).returncode == 0:
                    failures.append("check_release_pack accepted a pack with the sample book")
                if run(check, str(with_sample), "--allow-sample").returncode != 0:
                    failures.append("check_release_pack --allow-sample rejected the test APK pack")
    for f in failures:
        print(f"FAIL: {f}", file=sys.stderr)
    print(f"test_release_rule: settled={settled_id} unsettled={unsettled_id} "
          f"{'PASS' if not failures else f'{len(failures)} failure(s)'}")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
