#!/usr/bin/env python3
"""Docs rule: the documents agree with the repository.

The repo keeps eight documents (README, AGENTS, CHANGELOG and docs/:
ARCHITECTURE, DESIGN, DATA, DECISIONS, RELEASE). This checks that:

- every relative Markdown link in a document points at a file that exists;
- every `docs/NAME.md` or root `NAME.md` named in code, tools, workflows
  or documents exists — the history logs (CHANGELOG, DECISIONS) may name
  documents that were merged or removed;
- every decision number (D-n) cited outside DECISIONS.md has its entry;
- the documents are in English: no Myanmar script.

Then it proves itself on fixtures that must fail. Standard library only;
exit 0 = pass.
"""
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
HISTORY = {"CHANGELOG.md", "docs/DECISIONS.md"}
# Named here but kept elsewhere: RIGHTS.md sits beside each public-domain
# text in the hymn data repository.
ELSEWHERE = {"RIGHTS.md"}
LINK = re.compile(r"\]\(([^)\s]+)\)")
DOC_NAME = re.compile(r"(?<![\w/.-])((?:docs/)?[A-Z][A-Z0-9-]*\.md)\b")
DECISION_CITED = re.compile(r"\bD-(\d+)\b")
DECISION_ENTRY = re.compile(r"^- \*\*D-(\d+)\b", re.M)
MYANMAR = re.compile(r"[\u1000-\u109f\uaa60-\uaa7f\ua9e0-\ua9ff]")
TEXT = (".md", ".kt", ".kts", ".py", ".java", ".sh", ".yml", ".yaml", ".xml", ".toml", ".tsv", ".html")


def tracked() -> list[str]:
    out = subprocess.run(["git", "ls-files"], cwd=ROOT, capture_output=True, text=True, check=True)
    return [f for f in out.stdout.splitlines() if f.endswith(TEXT)]


def link_problems(name: str, text: str, root: Path) -> list[str]:
    problems = []
    base = (root / name).parent
    for target in LINK.findall(text):
        if "://" in target or target.startswith(("#", "mailto:")):
            continue
        path = target.split("#")[0]
        if path and not (base / path).exists():
            problems.append(f"{name}: link {target!r} does not exist")
    return problems


def name_problems(name: str, text: str, root: Path) -> list[str]:
    if name in HISTORY:
        return []
    problems = []
    for doc in sorted(set(DOC_NAME.findall(text))):
        if doc not in ELSEWHERE and not (root / doc).is_file() and not (root / "docs" / doc).is_file():
            problems.append(f"{name}: names {doc}, which does not exist")
    return problems


def decision_problems(name: str, text: str, entries: set[str]) -> list[str]:
    if name == "docs/DECISIONS.md":
        return []
    missing = sorted({n for n in DECISION_CITED.findall(text) if n not in entries}, key=int)
    return [f"{name}: cites D-{n}, which has no entry in docs/DECISIONS.md" for n in missing]


def language_problems(name: str, text: str) -> list[str]:
    if name.endswith(".md") and MYANMAR.search(text):
        return [f"{name}: has Myanmar text; documents are in English"]
    return []


def main() -> int:
    entries = set(DECISION_ENTRY.findall((ROOT / "docs/DECISIONS.md").read_text(encoding="utf-8")))
    failures: list[str] = []
    for name in tracked():
        if name == "tool/test_docs.py":  # its fixtures name what must fail
            continue
        text = (ROOT / name).read_text(encoding="utf-8", errors="replace")
        if name.endswith(".md"):
            failures += link_problems(name, text, ROOT)
        failures += name_problems(name, text, ROOT)
        failures += decision_problems(name, text, entries)
        failures += language_problems(name, text)

    # The rule must catch what it is for.
    if not link_problems("README.md", "[x](docs/NOPE.md)", ROOT):
        failures.append("fixture: a broken link was not caught")
    if not name_problems("app/X.kt", "// see docs/PLAN.md", ROOT):
        failures.append("fixture: a removed document was not caught")
    if not decision_problems("app/X.kt", "// D-99999", entries):
        failures.append("fixture: a missing decision was not caught")
    if not language_problems("docs/X.md", "\u1000\u1031\u102c"):
        failures.append("fixture: Myanmar text in a document was not caught")

    for f in failures:
        print(f"FAIL {f}")
    if failures:
        return 1
    print(f"docs OK: links and document names resolve, {len(entries)} decisions cover every D-n cited, documents in English")
    return 0


if __name__ == "__main__":
    sys.exit(main())
