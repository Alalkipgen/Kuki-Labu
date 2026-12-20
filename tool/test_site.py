#!/usr/bin/env python3
"""Website rule: site/ is the public home page and privacy policy.

Google's sign-in consent screen links to site/index.html (home page)
and site/privacy.html (privacy policy), published by pages.yml. This
checks that:

- every page is self-contained: nothing is loaded from another site
  (no remote scripts, styles, fonts, images or frames — a privacy page
  that tracks its readers would contradict itself), and every local
  link, image and stylesheet exists in site/;
- every page has a language, a title and a phone viewport;
- the pages call the app Kuki Labu, its name on the phone (app_name);
  "Kuki-Labu" is only the repository, so it may appear in addresses;
- the home page links to the privacy policy;
- the privacy policy still says what Drive sync uses and keeps: the
  drive.appdata scope, the sync file, history and settings never
  synced, how to stop, and the Limited Use statement with its link.

Then it proves itself on two small fixtures (a page with a remote
script, a policy without the Limited Use statement) that must fail.

Runs offline with the standard library only; exit 0 = pass.
"""
import re
import sys
from html.parser import HTMLParser
from pathlib import Path

SITE = Path(__file__).resolve().parent.parent / "site"

# The repository's name used as the app's name: not inside an address.
REPO_AS_NAME = re.compile(r"(?<![/\w.-])Kuki-Labu(?![\w/-])")

# Attributes that make the browser load something by itself.
LOADING = {("script", "src"), ("link", "href"), ("img", "src"), ("img", "srcset"),
           ("iframe", "src"), ("source", "src"), ("source", "srcset"), ("video", "src"),
           ("audio", "src"), ("embed", "src"), ("object", "data")}

POLICY_MUST_SAY = [
    "drive.appdata",
    "kuki-labu-sync.json",
    "favourites and their collections",
    "Never your history or your settings",
    "Sign out",
    "Delete cloud backup",
    "Limited Use",
    "https://developers.google.com/terms/api-services-user-data-policy",
    "no advertising and no analytics",
    "Hymn updates",
]


class Page(HTMLParser):
    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.lang = None
        self.title = ""
        self.in_title = False
        self.viewport = False
        self.loads: list[str] = []
        self.links: list[str] = []
        self.text: list[str] = []

    def handle_starttag(self, tag, attrs):
        a = dict(attrs)
        if tag == "html":
            self.lang = a.get("lang")
        elif tag == "title":
            self.in_title = True
        elif tag == "meta" and a.get("name") == "viewport":
            self.viewport = "width=device-width" in (a.get("content") or "")
        for name, value in attrs:
            if value is None:
                continue
            if (tag, name) in LOADING:
                self.loads.append(value)
            elif tag == "a" and name == "href":
                self.links.append(value)
            if name == "style" and "url(" in value:
                self.loads.append(value)

    def handle_endtag(self, tag):
        if tag == "title":
            self.in_title = False

    def handle_data(self, data):
        if self.in_title:
            self.title += data
        self.text.append(data)


def is_remote(url: str) -> bool:
    return "://" in url or url.startswith("//") or url.startswith("data:")


def page_problems(name: str, html: str, site: Path) -> list[str]:
    page = Page()
    page.feed(html)
    problems = []
    if not page.lang:
        problems.append(f"{name}: <html> has no lang")
    if not page.title.strip():
        problems.append(f"{name}: no <title>")
    if not page.viewport:
        problems.append(f"{name}: no phone viewport meta")
    if REPO_AS_NAME.search(" ".join(page.text)):
        problems.append(f"{name}: calls the app Kuki-Labu; its name is Kuki Labu")
    for url in page.loads:
        if is_remote(url) or "url(" in url:
            problems.append(f"{name}: loads {url!r} from elsewhere")
        elif not (site / url.split("#")[0].split("?")[0]).is_file():
            problems.append(f"{name}: {url!r} is not in site/")
    for url in page.links:
        if is_remote(url) or url.startswith(("mailto:", "#")):
            continue
        target = url.split("#")[0].split("?")[0]
        if target in ("", "./"):
            target = "index.html"
        if not (site / target).is_file():
            problems.append(f"{name}: link {url!r} is not in site/")
    return problems


def css_problems(name: str, css: str) -> list[str]:
    lowered = css.lower()
    if "@import" in lowered or "url(" in lowered:
        return [f"{name}: loads something (@import or url())"]
    return []


def policy_problems(html: str) -> list[str]:
    page = Page()
    page.feed(html)
    text = " ".join(" ".join(page.text).split())
    raw = html
    return [f"privacy.html: does not say {s!r}" for s in POLICY_MUST_SAY if s not in text and s not in raw]


def site_problems(site: Path) -> list[str]:
    problems = []
    for name in ("index.html", "privacy.html"):
        if not (site / name).is_file():
            problems.append(f"site/{name} is missing")
    if problems:
        return problems
    for path in sorted(site.glob("*.html")):
        problems += page_problems(path.name, path.read_text(encoding="utf-8"), site)
    for path in sorted(site.glob("*.css")):
        problems += css_problems(path.name, path.read_text(encoding="utf-8"))
    home = Page()
    home.feed((site / "index.html").read_text(encoding="utf-8"))
    if "privacy.html" not in home.links:
        problems.append("index.html: no link to privacy.html")
    problems += policy_problems((site / "privacy.html").read_text(encoding="utf-8"))
    return problems


def main() -> int:
    failures = site_problems(SITE)

    # The rule must catch what it is for.
    good = (SITE / "privacy.html").read_text(encoding="utf-8") if (SITE / "privacy.html").is_file() else ""
    tracked = good.replace("</head>", '<script src="https://example.com/t.js"></script></head>')
    if not any("from elsewhere" in p for p in page_problems("fixture", tracked, SITE)):
        failures.append("fixture: a remote script was not caught")
    if not policy_problems(good.replace("Limited Use", "limited")):
        failures.append("fixture: a policy without Limited Use was not caught")
    if not any("Kuki-Labu" in p for p in page_problems("fixture", good.replace("<h1>", "<h1>Kuki-Labu "), SITE)):
        failures.append("fixture: the app called Kuki-Labu was not caught")
    if not css_problems("fixture.css", "body { background: url(https://example.com/x.png) }"):
        failures.append("fixture: a remote CSS image was not caught")

    for f in failures:
        print(f"FAIL {f}")
    if failures:
        return 1
    print("site OK: self-contained pages, the app named Kuki Labu, home links the policy, policy says what Drive sync keeps")
    return 0


if __name__ == "__main__":
    sys.exit(main())
