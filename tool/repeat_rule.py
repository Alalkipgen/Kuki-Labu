#!/usr/bin/env python3
"""Repeat marks in hymn data schema 2 (D-199, docs/DATA.md "Repeat marks").

A lyric line keeps the printed books' repeat marks in its text, written
one way only:
- "(n)", n from 2 to 9, after the words sung n times, one space before
  it and a space, punctuation or the line end after it:
  "Hossana (3) Chungnung pen'a (2)", "Pathen Amen (2).";
- a group of lines sung n times: its first line starts with "{" and its
  last line ends with "} (n)", both braces against the words:
  "{Hiche Pathen nipha hi," … "Van tonsot ol kihetna.} (2)".
  A group's end without its start (a start the printed page has but the
  text does not yet) is a warning, not an error.
The app reads the same grammar (domain/RepeatMarks.kt) and shows the
marks as ×n badges; search and the first line in lists leave them out.
"""
import re

MARK = re.compile(r" \(([2-9])\)(?=[ .,;:!?]|$)")
GROUP_START = re.compile(r"^\{(?=\S)")
GROUP_END = re.compile(r"(?<=\S)\} \(([2-9])\)$")
# What a repeat looks like when it is not written the schema-2 way.
LOOSE = [
    (re.compile(r"\(\s*\d+\s*(?:vei|times?)\s*\)", re.IGNORECASE), "write '(2 vei)' or '(2 times)' as '(2)'"),
    (re.compile(r"\(\s*x\s*\d+\s*\)|\b\d+\s*x\b|\bx\s*\d+\b", re.IGNORECASE), "write 'x2' or '2x' as '(2)'"),
    (re.compile(r"\(\s*\d+\s*\)"), "a repeat mark is ' (n)', n from 2 to 9: one space before, none inside"),
]


def strip(line: str) -> str:
    """The words of a line without its repeat marks (what search and lists show)."""
    text = GROUP_END.sub("", line)
    text = GROUP_START.sub("", text)
    text = MARK.sub("", text)
    return re.sub(r" {2,}", " ", text).strip()


def line_problems(line: str) -> list[str]:
    rest = MARK.sub("", GROUP_START.sub("", GROUP_END.sub("", line)))
    problems = [message for pattern, message in LOOSE if pattern.search(rest)]
    if "{" in rest or "}" in rest:
        problems.append("a brace is only a group mark: '{' starts a line, '} (n)' ends one")
    return problems


def stanza_problems(lines: list[str]) -> tuple[list[str], list[str]]:
    """(errors, warnings) for a stanza's groups: '{' must end in a later '} (n)'."""
    errors, warnings, open_at = [], [], None
    for i, line in enumerate(lines):
        starts, ends = bool(GROUP_START.search(line)), bool(GROUP_END.search(line))
        if starts and open_at is not None:
            errors.append(f"line {i + 1} starts a group inside the group of line {open_at + 1}")
        if starts:
            open_at = i
        if ends:
            if open_at is None:
                warnings.append(f"line {i + 1} ends a group with no '{{' start yet (check the printed page)")
            open_at = None
    if open_at is not None:
        errors.append(f"the group of line {open_at + 1} has no '}} (n)' end")
    return errors, warnings
