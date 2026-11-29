#!/usr/bin/env python3
"""Generate user-facing release notes from commits after the latest stable tag."""

import argparse
import pathlib
import re
import subprocess
import sys


def git(*args: str) -> str:
    return subprocess.check_output(["git", *args], text=True)


def latest_stable_tag(target_version: str | None = None) -> str:
    tags = git("tag", "--list", "--sort=-version:refname").splitlines()
    stable_tags: list[tuple[tuple[int, int, int], str]] = []
    for item in tags:
        match = re.fullmatch(r"v?(\d+)\.(\d+)\.(\d+)", item)
        if match:
            stable_tags.append(((int(match.group(1)), int(match.group(2)), int(match.group(3))), item))

    if target_version:
        target_match = re.match(r"v?(\d+)\.(\d+)\.(\d+)", target_version)
        if not target_match:
            raise SystemExit(f"Cannot determine the stable baseline for version: {target_version}")
        target = tuple(int(part) for part in target_match.groups())
        stable_tags = [(number, name) for number, name in stable_tags if number < target]

    if not stable_tags:
        raise SystemExit(
            "No previous stable semantic-version tag found; refusing to generate an unbounded changelog."
        )
    return max(stable_tags, key=lambda item: item[0])[1]


def collect_commits(base_tag: str) -> list[dict[str, object]]:
    raw = git(
        "log", "--no-merges", "--reverse", "--format=%H%x09%s",
        "--name-only", f"{base_tag}..HEAD",
    )
    commits: list[dict[str, object]] = []
    current: dict[str, object] | None = None

    for line in raw.splitlines():
        if not line.strip():
            continue
        if "\t" in line:
            if current:
                commits.append(current)
            sha, subject = line.split("\t", 1)
            current = {"sha": sha, "subject": subject.strip(), "files": []}
        elif current:
            current["files"].append(line.strip())

    if current:
        commits.append(current)
    return commits


IGNORED_PATH = re.compile(
    r"(^|/)(readme(?:\.[^/]*)?|\.gitignore|\.gitattributes|"
    r"license(?:\.[^/]*)?|notice(?:\.[^/]*)?|code_of_conduct(?:\.[^/]*)?|"
    r"contributing(?:\.[^/]*)?|security(?:\.[^/]*)?|"
    r"changelog(?:\.[^/]*)?|authors(?:\.[^/]*)?|"
    r"\.editorconfig|\.markdownlint(?:\.[^/]*)?|"
    r"gradlew(?:\.bat)?|gradle-wrapper\.properties|"
    r"build\.gradle(?:\.kts)?|settings\.gradle(?:\.kts)?|"
    r"gradle\.properties)$",
    re.IGNORECASE,
)
IGNORED_DIRECTORY = re.compile(
    r"^(docs?|documentation|\.github|\.idea|\.vscode|fastlane)/",
    re.IGNORECASE,
)
IGNORED_SUBJECT = re.compile(
    r"^(?:docs?(?:\([^)]*\))?:|documentation\b|readme\b|"
    r"chore(?:\([^)]*\))?:|ci(?:\([^)]*\))?:|"
    r"build(?:\([^)]*\))?:|gradle\b|lint\b|"
    r"format(?:ting)?\b|whitespace\b|typo\b|"
    r"syntax\b|compil(?:e|ation)\b|"
    r"merge\b|revert\b|"
    r"(?:update|edit|fix)\s+(?:the\s+)?(?:readme|gitignore|gitattributes)\b|"
    r"(?:fix|resolve)\s+(?:the\s+)?(?:build|compilation|lint)\b)",
    re.IGNORECASE,
)


def generate(version: str | None = None) -> str:
    base_tag = latest_stable_tag(version)
    groups: dict[str, list[str]] = {
        "Features Added": [],
        "Features Improved": [],
        "Bugs Fixed": [],
    }
    seen: set[str] = set()

    for commit in collect_commits(base_tag):
        subject = re.sub(r"\s+", " ", str(commit["subject"])).strip()
        normalized = subject.casefold()
        files = commit["files"]

        if not subject or not files or normalized in seen:
            continue
        # Exclude a commit only when all its changed files are non-functional.
        if all(IGNORED_PATH.search(path) or IGNORED_DIRECTORY.search(path) for path in files):
            continue
        if IGNORED_SUBJECT.search(subject):
            continue
        if re.match(
            r"^(wire|refactor build|update build|configure ci|"
            r"add missing import|update comments?|rename variable)\b",
            subject,
            re.IGNORECASE,
        ):
            continue

        lower = subject.lower()
        if re.match(
            r"^(?:feat(?:ure)?(?:\([^)]*\))?!?:\s*|add\b|introduce\b|"
            r"implement\b|support\b|enable\b|create\b|restore\b)",
            lower,
        ):
            category = "Features Added"
        elif re.match(
            r"^(?:fix(?:\([^)]*\))?!?:\s*|fix\b|prevent\b|resolve\b|"
            r"repair\b|correct\b)",
            lower,
        ):
            category = "Bugs Fixed"
        else:
            category = "Features Improved"

        seen.add(normalized)
        display = re.sub(
            r"^(?:feat(?:ure)?|fix|improve|refactor)(?:\([^)]*\))?!?:\s*",
            "", subject, flags=re.IGNORECASE,
        )
        display = display[:1].upper() + display[1:] if display else subject
        groups[category].append(display)

    lines: list[str] = []
    if version:
        lines.extend([f"## Expressive Island {version}", ""])
    lines.extend([f"### Changes since {base_tag}", ""])

    has_entries = False
    for heading, items in groups.items():
        if not items:
            continue
        has_entries = True
        lines.extend([f"#### {heading}", ""])
        lines.extend(f"- {item}" for item in items)
        lines.append("")

    if not has_entries:
        lines.extend(["No user-facing code or app-behaviour changes were detected since the latest stable release.", ""])

    return "\n".join(lines).rstrip() + "\n"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--version", help="Release version to show in the heading")
    parser.add_argument("--output", help="Write notes to this file instead of stdout")
    args = parser.parse_args()
    notes = generate(args.version)

    if args.output:
        pathlib.Path(args.output).write_text(notes, encoding="utf-8")
    else:
        sys.stdout.write(notes)


if __name__ == "__main__":
    main()
