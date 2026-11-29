#!/usr/bin/env python3
"""Generate user-facing release notes and structured in-app changelog entries."""

import argparse
import json
import pathlib
import re
import subprocess
import sys


def git(*args: str) -> str:
    return subprocess.check_output(["git", *args], text=True)


def parse_version(value: str) -> tuple[int, int, int]:
    match = re.fullmatch(r"v?(\d+)\.(\d+)\.(\d+)", value)
    if not match:
        raise SystemExit(f"Expected a stable semantic version (X.Y.Z), got: {value}")
    return tuple(int(part) for part in match.groups())


def latest_stable_tag(target_version: str | None = None, base_tag: str | None = None) -> str:
    tags = git("tag", "--list").splitlines()
    tagged_versions: dict[tuple[int, int, int], str] = {}
    for item in tags:
        match = re.fullmatch(r"v?(\d+)\.(\d+)\.(\d+)", item)
        if match:
            tagged_versions[tuple(int(part) for part in match.groups())] = item

    # Debug and publish workflows pass the latest *published GitHub Release* tag.
    # Never infer the baseline from the numerically highest Git tag: stray or
    # manually-created tags must not move the changelog baseline forward.
    if base_tag:
        if base_tag not in tags:
            raise SystemExit(f"Baseline release tag {base_tag} is not present in the checked-out repository.")
        base_match = re.fullmatch(r"v?(\d+)\.(\d+)\.(\d+)", base_tag)
        if not base_match:
            raise SystemExit(f"Baseline release tag is not a stable semantic version: {base_tag}")
        base_version = tuple(int(part) for part in base_match.groups())
        if target_version and base_version >= parse_version(target_version):
            raise SystemExit("The requested release version must be newer than the latest published release.")
        return base_tag

    if target_version:
        target = parse_version(target_version)
        candidates = [(number, name) for number, name in tagged_versions.items() if number < target]
        if not candidates:
            raise SystemExit("No previous stable semantic-version tag found; refusing to generate an unbounded changelog.")
        return max(candidates, key=lambda item: item[0])[1]

    # Fallback for local use: use the latest version recorded in the app changelog,
    # which is updated only by the publish workflow and rolled back on failure.
    changelog_path = pathlib.Path("app/src/main/assets/changelog.json")
    try:
        entries = json.loads(changelog_path.read_text(encoding="utf-8"))
        latest_version = parse_version(entries[0]["version"])
    except Exception as exc:
        raise SystemExit(f"Cannot determine the last released version from changelog.json: {exc}")
    if latest_version not in tagged_versions:
        raise SystemExit(
            f"Latest changelog version {'.'.join(map(str, latest_version))} has no matching stable Git tag."
        )
    return tagged_versions[latest_version]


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
    r"syntax\b|compil(?:e|ation)\b|merge\b|revert\b|"
    r"(?:update|edit|fix)\s+(?:the\s+)?(?:readme|gitignore|gitattributes)\b|"
    r"(?:fix|resolve)\s+(?:the\s+)?(?:build|compilation|lint)\b|"
    r"upload(?:ed|ing)?\b|add\s+files?\s+via\s+upload\b|"
    r"add\s+files?\s+via\s+upload\b)",
    re.IGNORECASE,
)


def collect_changelog(version: str | None = None, base_tag: str | None = None) -> tuple[str, dict[str, list[str]]]:
    base_tag = latest_stable_tag(version, base_tag)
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
        if all(IGNORED_PATH.search(path) or IGNORED_DIRECTORY.search(path) for path in files):
            continue
        if IGNORED_SUBJECT.search(subject):
            continue
        if re.match(
            r"^(wire|refactor build|update build|configure ci|"
            r"add missing import|update comments?|rename variable)\b",
            subject, re.IGNORECASE,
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

    return base_tag, groups


def render_markdown(version: str | None, base_tag: str, groups: dict[str, list[str]]) -> str:
    lines: list[str] = []
    if version:
        lines.extend([f"## Expressive Island {version}", ""])
    lines.extend([f"### Changes since {base_tag}", ""])
    headings = ["Features Added", "Features Improved", "Bugs Fixed"]
    has_entries = False
    for heading in headings:
        items = groups[heading]
        if items:
            has_entries = True
            lines.extend([f"#### {heading}", ""])
            lines.extend(f"- {item}" for item in items)
            lines.append("")
    if not has_entries:
        lines.extend(["No user-facing code or app-behaviour changes were detected since the latest stable release.", ""])
    return "\n".join(lines).rstrip() + "\n"


def build_entry(version: str, base_tag: str, groups: dict[str, list[str]]) -> dict[str, object]:
    return {
        "version": version.removeprefix("v"),
        "description": f"Expressive Island — new features, improvements, and fixes since {base_tag}",
        "features": groups["Features Added"],
        "bugfixes": groups["Bugs Fixed"],
        "improvements": groups["Features Improved"],
    }


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--version", help="Stable release version (X.Y.Z)")
    parser.add_argument("--base-tag", help="Exact tag of the latest successfully published stable GitHub Release")
    parser.add_argument("--output", help="Write Markdown notes to this file instead of stdout")
    parser.add_argument("--json-output", help="Write the structured in-app changelog entry to this file")
    args = parser.parse_args()

    if args.version:
        parse_version(args.version)
    base_tag, groups = collect_changelog(args.version, args.base_tag)
    notes = render_markdown(args.version, base_tag, groups)

    if args.output:
        pathlib.Path(args.output).write_text(notes, encoding="utf-8")
    elif not args.json_output:
        sys.stdout.write(notes)

    if args.json_output:
        if not args.version:
            raise SystemExit("--json-output requires --version")
        entry = build_entry(args.version, base_tag, groups)
        pathlib.Path(args.json_output).write_text(
            json.dumps(entry, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
        )


if __name__ == "__main__":
    main()
