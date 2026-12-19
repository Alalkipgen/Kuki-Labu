#!/usr/bin/env python3
"""Check a published hymn data update the way the app does (see docs/DATA.md, "Hymn updates").

Downloads the channel's manifest.json, manifest.json.sig and sealed pack
from the public Kuki-Labu-hymns releases over HTTPS (the same URLs the app
uses), then checks: the signature against tool/keys/<channel>-signing.pub;
the manifest fields (schema, channel, key id, tag, file name, size); the
pack's size and SHA-256; that it opens with the channel's pack key
(--key-env) and its header and books match the manifest; and, for prod,
that every book is settled.

With --compare-bundled PACK (the release workflow, before an app release)
it only fetches and verifies the signed manifest, then refuses a bundled
pack that is older than the published update, or the same dataVersion
with other content. Nothing published yet (HTTP 404) passes.

Usage: python3 tool/verify_published.py --channel staging|prod --key-env VAR [--expect-version N]
       python3 tool/verify_published.py --channel prod --compare-bundled PACK.json
Exit 0 = the update is what an app would accept (or the bundled pack is
not behind it); 1 = it is not.
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REPO = "Alalkipgen/Kuki-Labu-hymns"
BASE = {"prod": f"https://github.com/{REPO}/releases/latest/download",
        "staging": f"https://github.com/{REPO}/releases/download/staging"}
KEY_ID = {"prod": "prod-1", "staging": "test-1"}
SETTLED = {"permission", "public-domain"}


def fetch(url: str, limit: int) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": "Kuki-Labu-verify"})
    with urllib.request.urlopen(req, timeout=60) as r:
        if not r.geturl().startswith("https://"):
            raise ValueError(f"redirected off HTTPS: {r.geturl()}")
        data = r.read(limit + 1)
    if len(data) > limit:
        raise ValueError(f"{url} is larger than {limit} bytes")
    return data


def java() -> str:
    home = os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin" / "java") if home else "java"


def main(argv: list[str]) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--channel", required=True, choices=sorted(BASE))
    ap.add_argument("--key-env")
    ap.add_argument("--expect-version", type=int)
    ap.add_argument("--compare-bundled", type=Path, metavar="PACK")
    args = ap.parse_args(argv)
    if not args.key_env and not args.compare_bundled:
        ap.error("--key-env is required (or --compare-bundled)")
    ch, problems = args.channel, []
    with tempfile.TemporaryDirectory() as tmp:
        t = Path(tmp)
        try:
            manifest_bytes = fetch(f"{BASE[ch]}/manifest.json", 64 * 1024)
            sig = fetch(f"{BASE[ch]}/manifest.json.sig", 1024)
        except urllib.error.HTTPError as e:
            if e.code == 404 and args.compare_bundled:
                print(f"verify_published: no {ch} hymn update is published yet; nothing to compare")
                return 0
            print(f"verify_published: cannot fetch the {ch} manifest: {e}", file=sys.stderr)
            return 1
        except Exception as e:  # noqa: BLE001 - report any fetch failure
            print(f"verify_published: cannot fetch the {ch} manifest: {e}", file=sys.stderr)
            return 1
        (t / "manifest.json").write_bytes(manifest_bytes)
        (t / "manifest.json.sig").write_bytes(sig)
        r = subprocess.run([java(), str(ROOT / "tool" / "PackSeal.java"), "verify", "--public",
                            str(ROOT / "tool" / "keys" / f"{ch}-signing.pub"),
                            str(t / "manifest.json"), str(t / "manifest.json.sig")], capture_output=True, text=True)
        if r.returncode != 0:
            print(f"verify_published: FAIL — the manifest signature does not verify: {r.stderr.strip()}", file=sys.stderr)
            return 1
        m = json.loads(manifest_bytes)
        if args.compare_bundled:
            return compare_bundled(m, args.compare_bundled)
        want_tag = "staging" if ch == "staging" else f"data-v{m.get('dataVersion')}"
        checks = {
            "schema": m.get("schema") == 1,
            "channel": m.get("channel") == ch,
            "packFormat": m.get("packFormat") == 2,
            "keyId": m.get("keyId") == KEY_ID[ch],
            "tag": m.get("tag") == want_tag,
            "file": bool(re.fullmatch(rf"hymns-v{m.get('dataVersion')}-{str(m.get('contentHash', ''))[:8]}\.klp", str(m.get("file")))),
            "size": isinstance(m.get("size"), int) and 0 < m["size"] <= 8 * 1024 * 1024,
            "packMode": m.get("packMode") == "release" if ch == "prod" else m.get("packMode") in ("release", "dev"),
        }
        problems += [f"manifest {k} is wrong ({m.get(k)!r})" for k, ok in checks.items() if not ok]
        if args.expect_version is not None and m.get("dataVersion") != args.expect_version:
            problems.append(f"dataVersion {m.get('dataVersion')}, expected {args.expect_version}")
        if not problems:
            url = f"https://github.com/{REPO}/releases/download/{m['tag']}/{m['file']}"
            data = fetch(url, m["size"])
            if len(data) != m["size"]:
                problems.append(f"pack is {len(data)} bytes, manifest says {m['size']}")
            if hashlib.sha256(data).hexdigest() != m.get("sha256"):
                problems.append("pack SHA-256 differs from the manifest")
            (t / "pack.klp").write_bytes(data)
            r = subprocess.run([java(), str(ROOT / "tool" / "PackSeal.java"), "open", "--key-env", args.key_env,
                                str(t / "pack.klp"), str(t / "pack.json")], capture_output=True, text=True)
            if r.returncode != 0:
                problems.append(f"pack does not open with {args.key_env}: {r.stderr.strip()}")
            else:
                header = json.loads(r.stdout.strip().splitlines()[-1])
                pack = json.loads((t / "pack.json").read_text(encoding="utf-8"))
                for k in ("keyId", "dataVersion", "contentHash", "packMode"):
                    if header.get(k) != m.get(k):
                        problems.append(f"pack header {k} differs from the manifest")
                for k in ("dataVersion", "contentHash", "packMode"):
                    if pack.get(k) != m.get(k):
                        problems.append(f"pack {k} differs from the manifest")
                books = [{"id": b["id"], "title": b["title"], "hymns": len(b.get("entries") or [])} for b in pack["books"]]
                if books != m.get("books"):
                    problems.append("pack books differ from the manifest")
                if len(pack.get("songs") or []) != m.get("songCount"):
                    problems.append("pack song count differs from the manifest")
                if ch == "prod" and any(b.get("rightsStatus") not in SETTLED for b in pack["books"]):
                    problems.append("a production pack holds an unsettled book")
    for p in problems:
        print(f"verify_published: FAIL — {p}", file=sys.stderr)
    if problems:
        return 1
    print(f"verify_published: {ch} data v{m['dataVersion']} OK — {len(m['books'])} books, "
          f"{m['songCount']} songs, {m['size']} bytes, signed, sealed for {m['keyId']}")
    return 0


def compare_bundled(m: dict, pack_path: Path) -> int:
    """Refuse an app release whose pack is behind the published update."""
    pack = json.loads(pack_path.read_text(encoding="utf-8"))
    bundled, published = pack.get("dataVersion"), m.get("dataVersion")
    if not isinstance(bundled, int) or not isinstance(published, int):
        print("verify_published: FAIL — dataVersion missing from the bundled pack or the manifest", file=sys.stderr)
        return 1
    if bundled < published:
        print(f"verify_published: FAIL — this release would bundle hymn data v{bundled}, older than the "
              f"published update v{published}. Release from the newest Kuki-Labu-Data commit.", file=sys.stderr)
        return 1
    if bundled == published and pack.get("contentHash") != m.get("contentHash"):
        print(f"verify_published: FAIL — the bundled pack and the published update are both v{bundled} but "
              "hold different hymns. Bump dataVersion in Kuki-Labu-Data's data/manifest.json "
              "(and publish it as an update too).", file=sys.stderr)
        return 1
    note = "the same data" if bundled == published else f"newer than the published v{published}; publish it as an update too"
    print(f"verify_published: bundled hymn data v{bundled} is {note}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
