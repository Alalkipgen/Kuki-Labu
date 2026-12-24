#!/usr/bin/env python3
"""Build the release assets of one hymn data update (see docs/DATA.md, "Hymn updates").

Run by the publish workflow of the public Kuki-Labu-hymns repository
(staging, prod) or the deploy workflow of Kuki-Labu-IOS (web), with this
repository checked out and the real data root (Kuki-Labu-Data) in
private-data/ or KUKI_DATA_ROOT. Writes exactly three files into --out:

  manifest.json          what the update holds, where to fetch it (compact JSON)
  manifest.json.sig      its ECDSA P-256 signature (tool/PackSeal.java sign)
  hymns-v<N>-<hash>.klp  the sealed pack (tool/PackSeal.java seal)

Refuses to publish when:
- the data root is the synthetic fixture (pack_data.py --require-real);
- the pack is empty, or (prod, web) holds a book whose rights are not settled;
- dataVersion is not greater than the previous update's (phones take only
  a higher dataVersion: bump it in Kuki-Labu-Data's data/manifest.json);
- a (book, number) of the previous update is gone or now names another
  song (hymn numbers are stable forever), unless --allow-book-removal and
  the whole book is gone (its rights were withdrawn);
- the signing key does not match the public key apps carry
  (tool/keys/<channel>-signing.pub), or the sealed pack does not open back
  to the exact pack.

Android apps before 1.0.3 cannot read a hymn without its language field
(data schema 2, D-198): an Android update with such hymns asks them to
update the app first (minAppVersionCode at least NO_LANGUAGE_MIN_APP),
whatever --min-app-version-code says.

Channels: staging seals every book with the test key (key id test-1) for
test APKs; prod seals settled books only with the production key (prod-1);
web seals settled books only with the web key (web-1) for the iPhone web
edition (D-207, D-210). A web manifest's minAppVersionCode is on the web
app's own version scale and is only what the run asks: every web app reads
hymns without a language field, so the D-198 floor does not apply.
Keys come from environment variables, never arguments:
--pack-key-env (base64 AES-256 key) and --signing-key-env (base64 PKCS#8).

Usage: python3 tool/publish_pack.py --channel staging|prod|web --out DIR
         --pack-key-env VAR --signing-key-env VAR
         [--previous-manifest FILE --previous-pack FILE] [--min-app-version-code N]
         [--allow-book-removal] [--data-root PATH]
Exit 0 = assets written; 1 = refused; 2 = usage error.
"""
import argparse
import datetime
import hashlib
import json
import os
import subprocess
import sys
import tempfile
from pathlib import Path

from release_rule import SETTLED

ROOT = Path(__file__).resolve().parent.parent
TOOL = ROOT / "tool"
CHANNELS = {
    "staging": {"key_id": "test-1", "public": "staging-signing.pub", "release": False, "android": True},
    "prod": {"key_id": "prod-1", "public": "prod-signing.pub", "release": True, "android": True},
    # The iPhone web edition (D-207, D-210): served from the web app's own origin, not Kuki-Labu-hymns.
    "web": {"key_id": "web-1", "public": "web-signing.pub", "release": True, "android": False},
}
MAX_PACK_BYTES = 8 * 1024 * 1024
# The first app that reads hymns without a language field: 1.0.3 (D-198).
NO_LANGUAGE_MIN_APP = 10003


def min_app_version_code(pack: dict, asked: int) -> int:
    """The update's minAppVersionCode: what the run asks, raised for hymns old apps cannot read."""
    needed = NO_LANGUAGE_MIN_APP if any("language" not in song for song in pack.get("songs") or []) else 0
    return max(asked, needed)


def java() -> str:
    home = os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin" / "java") if home else "java"


def packseal(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run([java(), str(TOOL / "PackSeal.java"), *args], capture_output=True, text=True)


def fail(message: str) -> int:
    print(f"publish_pack: REFUSED — {message}", file=sys.stderr)
    return 1


def entry_map(pack: dict) -> dict[tuple[str, int], str]:
    return {(b["id"], e["number"]): e["songId"] for b in pack.get("books", []) for e in b.get("entries", [])}


def stability_problems(previous: dict, pack: dict, allow_book_removal: bool) -> list[str]:
    """Hymn numbers are stable forever: every previous (book, number) keeps its song."""
    old, new = entry_map(previous), entry_map(pack)
    new_books = {b["id"] for b in pack.get("books", [])}
    problems = []
    for (book, number), song in sorted(old.items()):
        if book not in new_books and allow_book_removal:
            continue
        if (book, number) not in new:
            problems.append(f"{book} {number} ({song}) is gone")
        elif new[(book, number)] != song:
            problems.append(f"{book} {number} was {song}, now {new[(book, number)]}")
    return problems


def main(argv: list[str]) -> int:
    ap = argparse.ArgumentParser(add_help=True)
    ap.add_argument("--channel", required=True, choices=sorted(CHANNELS))
    ap.add_argument("--out", required=True, type=Path)
    ap.add_argument("--pack-key-env", required=True)
    ap.add_argument("--signing-key-env", required=True)
    ap.add_argument("--previous-manifest", type=Path)
    ap.add_argument("--previous-pack", type=Path)
    ap.add_argument("--min-app-version-code", type=int, default=0)
    ap.add_argument("--allow-book-removal", action="store_true")
    ap.add_argument("--data-root")
    # Tests only: check the signature against another public key than the one apps carry.
    ap.add_argument("--public-key", type=Path, help=argparse.SUPPRESS)
    try:
        args = ap.parse_args(argv)
    except SystemExit:
        return 2
    if bool(args.previous_manifest) != bool(args.previous_pack):
        print("publish_pack: give --previous-manifest and --previous-pack together", file=sys.stderr)
        return 2
    for var in (args.pack_key_env, args.signing_key_env):
        if not os.environ.get(var, "").strip():
            return fail(f"environment variable {var} is not set")
    channel = CHANNELS[args.channel]
    args.out.mkdir(parents=True, exist_ok=True)
    if any(args.out.iterdir()):
        return fail(f"{args.out} is not empty")

    with tempfile.TemporaryDirectory() as tmp:
        t = Path(tmp)
        plain = t / "hymns-pack.json"
        cmd = [sys.executable, str(TOOL / "pack_data.py"), "--require-real", "--output", str(plain)]
        if channel["release"]:
            cmd.append("--release")
        if args.data_root:
            cmd += ["--data-root", args.data_root]
        r = subprocess.run(cmd, capture_output=True, text=True)
        print(r.stdout.strip())
        if r.returncode != 0:
            return fail(f"pack_data failed: {r.stderr.strip()}")
        pack = json.loads(plain.read_text(encoding="utf-8"))
        songs, books = pack.get("songs") or [], pack.get("books") or []
        if not songs:
            return fail("the pack holds no hymns (prod: no book's rights are settled yet)")
        if channel["release"]:
            unsettled = [b["id"] for b in books if b.get("rightsStatus") not in SETTLED]
            if unsettled or pack.get("packMode") != "release":
                return fail(f"a production update holds unsettled books: {unsettled}")
        version, content_hash = pack["dataVersion"], pack["contentHash"]
        # The D-198 floor is about Android versions; a web manifest keeps the web code the run asks.
        min_app = args.min_app_version_code
        if channel["android"]:
            min_app = min_app_version_code(pack, min_app)
        if min_app != args.min_app_version_code:
            print(f"publish_pack: hymns without a language field need app versionCode {min_app} or newer (D-198)")

        if args.previous_manifest:
            prev_manifest = json.loads(args.previous_manifest.read_text(encoding="utf-8"))
            previous = json.loads(args.previous_pack.read_text(encoding="utf-8"))
            if previous.get("contentHash") != prev_manifest.get("contentHash"):
                return fail("the previous pack does not match the previous manifest")
            if version <= prev_manifest["dataVersion"]:
                if content_hash == prev_manifest.get("contentHash"):
                    return fail(f"nothing new: dataVersion {version} with the same content is already published")
                return fail(f"dataVersion {version} is not above the published {prev_manifest['dataVersion']}; "
                            "bump dataVersion in Kuki-Labu-Data data/manifest.json")
            problems = stability_problems(previous, pack, args.allow_book_removal)
            if problems:
                shown = "; ".join(problems[:20]) + (f"; … {len(problems) - 20} more" if len(problems) > 20 else "")
                return fail(f"hymn numbers changed since data v{prev_manifest['dataVersion']}: {shown}")

        name = f"hymns-v{version}-{content_hash[:8]}.klp"
        klp = args.out / name
        r = packseal("seal", "--key-env", args.pack_key_env, "--key-id", channel["key_id"],
                     "--data-version", str(version), "--content-hash", content_hash,
                     "--pack-mode", pack["packMode"], str(plain), str(klp))
        if r.returncode != 0:
            return fail(f"seal failed: {r.stderr.strip()}")
        back = t / "back.json"
        r = packseal("open", "--key-env", args.pack_key_env, str(klp), str(back))
        if r.returncode != 0 or back.read_bytes() != plain.read_bytes():
            return fail("the sealed pack does not open back to the exact pack")
        data = klp.read_bytes()
        if len(data) > MAX_PACK_BYTES:
            return fail(f"the sealed pack is {len(data)} bytes, over the apps' limit of {MAX_PACK_BYTES}")

        manifest = {
            "schema": 1,
            "channel": args.channel,
            "packFormat": 2,
            "keyId": channel["key_id"],
            "dataVersion": version,
            "contentHash": content_hash,
            "packMode": pack["packMode"],
            "songCount": len(songs),
            "books": [{"id": b["id"], "title": b["title"], "hymns": len(b.get("entries") or [])} for b in books],
            "tag": "staging" if args.channel == "staging" else f"data-v{version}",
            "file": name,
            "size": len(data),
            "sha256": hashlib.sha256(data).hexdigest(),
            "minAppVersionCode": min_app,
            "publishedAt": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        }
        mpath = args.out / "manifest.json"
        mpath.write_text(json.dumps(manifest, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")
        sig = args.out / "manifest.json.sig"
        r = packseal("sign", "--key-env", args.signing_key_env, str(mpath), str(sig))
        if r.returncode != 0:
            return fail(f"sign failed: {r.stderr.strip()}")
        public = args.public_key or TOOL / "keys" / channel["public"]
        r = packseal("verify", "--public", str(public), str(mpath), str(sig))
        if r.returncode != 0:
            for f in args.out.iterdir():
                f.unlink()
            return fail(f"the signing key is not the one apps trust (tool/keys/{channel['public']})")
    print(f"publish_pack: {args.channel} data v{version} — {len(books)} books, {len(songs)} songs, "
          f"{len(data)} bytes sealed → {', '.join(sorted(p.name for p in args.out.iterdir()))}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
