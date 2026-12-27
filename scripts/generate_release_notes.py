#!/usr/bin/env python3
"""Generate clean, user-facing GitHub Release notes without raw commit dumps."""

from __future__ import annotations

import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request

GITHUB_MODELS_URL = "https://models.github.ai/inference/chat/completions"
DEFAULT_MODEL = "openai/gpt-4o-mini"

BOT_AUTHORS = ("github-actions[bot]", "dependabot[bot]", "renovate[bot]")
SKIP_PREFIXES = ("chore: bump version", "chore(announcement):", "chore(docs):")
CONVENTIONAL_RE = re.compile(
    r"^(?P<type>build|chore|ci|docs|feat|fix|perf|refactor|revert|style|test)"
    r"(?:\((?P<scope>[^)]+)\))?!?:\s*(?P<subject>.+)$",
    re.IGNORECASE,
)


def run_git(*args: str) -> str:
    res = subprocess.run(["git", *args], capture_output=True, text=True, check=False)
    return res.stdout.strip()


def collect_changes(from_ref: str, to_ref: str) -> list[tuple[str, str, str]]:
    """Return list of (commit_type, scope, clean_subject) excluding bots and [skip ci]."""
    rev_range = f"{from_ref}..{to_ref}" if from_ref else to_ref
    raw = run_git("log", "--no-merges", "--format=%an%x09%s", rev_range)
    changes: list[tuple[str, str, str]] = []
    for line in raw.splitlines():
        if "\t" not in line:
            continue
        author, subject = line.split("\t", 1)
        subject = subject.strip()
        if not subject:
            continue
        if "[skip ci]" in subject.lower():
            continue
        if any(bot in author.lower() for bot in BOT_AUTHORS):
            continue
        if any(subject.lower().startswith(p) for p in SKIP_PREFIXES):
            continue

        match = CONVENTIONAL_RE.match(subject)
        if match:
            ctype = match.group("type").lower()
            scope = (match.group("scope") or "").strip()
            clean = match.group("subject").strip()
        else:
            ctype = "other"
            scope = ""
            clean = subject
        clean = clean[:1].upper() + clean[1:] if clean else clean
        changes.append((ctype, scope, clean))
    return changes


def generate_with_ai(
    version: str,
    from_ref: str,
    changes: list[tuple[str, str, str]],
    diff_stat: str,
    token: str,
) -> str | None:
    if not token or not changes:
        return None

    change_lines = "\n".join(
        f"- [{ctype}{f'/{scope}' if scope else ''}] {clean}"
        for ctype, scope, clean in changes[:60]
    )
    compare_line = (
        f"**Full Changelog**: https://github.com/rgsekai/sekai-tune/compare/{from_ref}...v{version}"
        if from_ref
        else ""
    )

    prompt = (
        f"Write clean, user-friendly GitHub Release notes for Sekai Tune v{version} (an Android music player app).\n"
        "Rules:\n"
        "- Do NOT copy raw commit messages, commit hashes, PR numbers, or '@author' handles.\n"
        "- Rewrite every change into clear, human-readable explanations of what changed for the user.\n"
        "- Group changes into concise sections only when non-empty:\n"
        "  - `### ✨ What's New` (new features and user-visible improvements; use nested sub-bullets when a feature has multiple modes/options)\n"
        "  - `### 🐛 Fixes & Improvements` (bug fixes, playback/UI polish, performance, reliability)\n"
        "  - `### 🔧 Build & Packaging` (CI, APK naming, build updates — keep brief)\n"
        "- Use bold feature/fix titles (e.g. `- **Navbar Style Customization**: Added...`).\n"
        f"- Start with `## Sekai Tune v{version}`.\n"
        + (f"- End with `{compare_line}`.\n" if compare_line else "")
        + "\nChanges since last release:\n"
        f"{change_lines}\n\nDiff summary:\n{diff_stat[:2500]}"
    )

    payload = json.dumps(
        {
            "model": DEFAULT_MODEL,
            "messages": [
                {"role": "system", "content": "You write crisp, user-friendly mobile app release notes."},
                {"role": "user", "content": prompt},
            ],
            "temperature": 0.3,
            "max_tokens": 900,
        }
    ).encode("utf-8")

    req = urllib.request.Request(
        GITHUB_MODELS_URL,
        data=payload,
        headers={
            "Accept": "application/vnd.github+json",
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json",
            "X-GitHub-Api-Version": "2022-11-28",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=25) as resp:
            data = json.loads(resp.read().decode("utf-8"))
        content = data["choices"][0]["message"]["content"].strip()
        return content if content else None
    except (urllib.error.URLError, urllib.error.HTTPError, KeyError, IndexError, TimeoutError) as exc:
        print(f"GitHub Models fallback ({exc})", file=sys.stderr)
        return None


def build_clean_fallback(version: str, from_ref: str, changes: list[tuple[str, str, str]]) -> str:
    features, fixes, build_ci = [], [], []
    for ctype, scope, clean in changes:
        prefix = f"**{scope.upper()}**: " if scope in {"ui", "eq", "ci"} else ""
        bullet = f"- {prefix}{clean}"
        if ctype in {"feat", "feature"}:
            features.append(bullet)
        elif ctype in {"fix", "bug", "perf", "refactor"}:
            fixes.append(bullet)
        else:
            build_ci.append(bullet)

    parts = [f"## Sekai Tune v{version}", ""]
    if features:
        parts += ["### ✨ What's New", *features, ""]
    if fixes:
        parts += ["### 🐛 Fixes & Improvements", *fixes, ""]
    if build_ci:
        parts += ["### 🔧 Build & Packaging", *build_ci, ""]
    if not (features or fixes or build_ci):
        parts += ["Maintenance and stability improvements.", ""]
    if from_ref:
        parts.append(f"**Full Changelog**: https://github.com/rgsekai/sekai-tune/compare/{from_ref}...v{version}")
    return "\n".join(parts).strip() + "\n"


def main() -> int:
    version = os.environ.get("RELEASE_VERSION", "").strip()
    from_ref = os.environ.get("FROM_REF", "").strip()
    to_ref = os.environ.get("TO_REF", "HEAD").strip() or "HEAD"
    output_path = os.environ.get("RELEASE_NOTES_FILE", "release_notes.md")
    token = os.environ.get("GITHUB_TOKEN", "").strip()

    if os.path.exists("RELEASE_NOTES.md") and os.path.getsize("RELEASE_NOTES.md") > 0:
        notes = open("RELEASE_NOTES.md", encoding="utf-8").read().strip() + "\n"
    else:
        commit_body = run_git("log", "-1", "--format=%b", to_ref)
        if commit_body:
            notes = f"## Sekai Tune v{version}\n\n{commit_body}\n"
        else:
            changes = collect_changes(from_ref, to_ref)
            diff_stat = run_git("diff", "--stat", f"{from_ref}..{to_ref}") if from_ref else ""
            notes = generate_with_ai(version, from_ref, changes, diff_stat, token) or build_clean_fallback(
                version, from_ref, changes
            )
            if not notes.endswith("\n"):
                notes += "\n"

    with open(output_path, "w", encoding="utf-8") as f:
        f.write(notes)
    print(notes)
    return 0


if __name__ == "__main__":
    sys.exit(main())
