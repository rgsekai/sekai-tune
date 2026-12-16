#!/usr/bin/env python3
"""Sync extractor dependencies & YouTubeClient versions from upstream repos and watch playback commits."""

from __future__ import annotations

import base64
import datetime as dt
import json
import os
import re
import sys
import urllib.request

TOML_PATH = "gradle/libs.versions.toml"
YT_CLIENT_PATH = "core/src/main/kotlin/moe/rgsekai/sekaitune/innertube/models/YouTubeClient.kt"

WATCHED_REPOS = [
    ("rukamori/ArchiveTune", ["YTPlayerUtils.kt", "ResolveAudioStreamUseCase.kt", "StreamClientUtils.kt"]),
    ("EchoMusicApp/Echo-Music", ["YTPlayerUtils.kt", "InnerTubeXResolver.kt", "YouTubeClient.kt", "InnerTube.kt"]),
    ("kushagrasinghx/BitChord", ["AndroidStreamHooks.kt", "PoTokenWebView.kt"]),
]


def gh_json(path: str) -> dict | list:
    url = f"https://api.github.com/{path.lstrip('/')}"
    headers = {
        "User-Agent": "sekai-tune-upstream-sync",
        "Accept": "application/vnd.github+json",
    }
    token = os.environ.get("GITHUB_TOKEN", "").strip()
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=20) as resp:
        return json.loads(resp.read().decode("utf-8"))


def parse_version_tuple(v: str) -> tuple[int, ...]:
    nums = [int(x) for x in re.findall(r"\d+", v)]
    return tuple(nums)


def sync_extractors(changes: list[str]) -> None:
    with open(TOML_PATH, "r", encoding="utf-8", newline="") as f:
        toml = f.read()

    orig_toml = toml

    # 1. NewPipeExtractor latest release tag
    try:
        rel = gh_json("repos/TeamNewPipe/NewPipeExtractor/releases/latest")
        tag = str(rel.get("tag_name", "")).lstrip("v")
        m = re.search(r'^extractor\s*=\s*"([^"]+)"', toml, re.M)
        if tag and m and parse_version_tuple(tag) > parse_version_tuple(m.group(1)):
            toml = re.sub(
                r'^(extractor\s*=\s*)"[^"]+"',
                rf'\1"{tag}"',
                toml,
                count=1,
                flags=re.M,
            )
            changes.append(f"- `extractor` (NewPipeExtractor): `{m.group(1)}` → `{tag}`")
    except Exception as e:
        print(f"Warning: NewPipeExtractor check failed: {e}", file=sys.stderr)

    # 2. PipePipeExtractor & BravePipeExtractor latest commit (10-char SHA)
    for key, repo in [
        ("pipepipe", "maxrave-dev/PipePipeExtractor"),
        ("brave-newpipe", "maxrave-dev/BravePipeExtractor"),
    ]:
        try:
            commit = gh_json(f"repos/{repo}/commits/HEAD")
            sha10 = str(commit.get("sha", ""))[:10]
            m = re.search(rf'^{re.escape(key)}\s*=\s*"([^"]+)"', toml, re.M)
            if sha10 and m and m.group(1) != sha10:
                msg = str(commit.get("commit", {}).get("message", "")).splitlines()[0][:80]
                toml = re.sub(
                    rf'^({re.escape(key)}\s*=\s*)"[^"]+"',
                    rf'\1"{sha10}"',
                    toml,
                    count=1,
                    flags=re.M,
                )
                changes.append(f"- `{key}` ({repo}): `{m.group(1)}` → `{sha10}` ({msg})")
        except Exception as e:
            print(f"Warning: {repo} check failed: {e}", file=sys.stderr)

    if toml != orig_toml:
        with open(TOML_PATH, "w", encoding="utf-8", newline="") as f:
            f.write(toml)


def sync_youtube_clients(changes: list[str]) -> None:
    try:
        file_obj = gh_json("repos/EchoMusicApp/Echo-Music/contents/innertube/src/main/kotlin/com/music/innertube/models/YouTubeClient.kt")
        upstream_src = base64.b64decode(file_obj["content"]).decode("utf-8")
    except Exception as e:
        print(f"Warning: Echo-Music YouTubeClient.kt fetch failed: {e}", file=sys.stderr)
        return

    with open(YT_CLIENT_PATH, "r", encoding="utf-8") as f:
        local_src = f.read()

    # Extract clientVersion per val NAME = YouTubeClient(...)
    block_re = re.compile(r'(val\s+([A-Z0-9_]+)\s*=\s*YouTubeClient\((.*?)\n\s*\))', re.S)
    upstream_versions: dict[str, str] = {}
    for _, name, body in block_re.findall(upstream_src):
        vm = re.search(r'clientVersion\s*=\s*"([^"]+)"', body)
        if vm:
            upstream_versions[name] = vm.group(1)

    new_local = local_src
    for full_block, name, body in block_re.findall(local_src):
        if name not in upstream_versions:
            continue
        vm = re.search(r'clientVersion\s*=\s*"([^"]+)"', body)
        if not vm:
            continue
        cur_v = vm.group(1)
        up_v = upstream_versions[name]
        if parse_version_tuple(up_v) > parse_version_tuple(cur_v):
            updated_block = full_block.replace(
                f'clientVersion = "{cur_v}"',
                f'clientVersion = "{up_v}"',
                1,
            )
            new_local = new_local.replace(full_block, updated_block, 1)
            changes.append(f"- `YouTubeClient.{name}.clientVersion`: `{cur_v}` → `{up_v}` (from `Echo-Music`)")

    if new_local != local_src:
        with open(YT_CLIENT_PATH, "w", encoding="utf-8", newline="\n") as f:
            f.write(new_local)


def check_upstream_commits(alerts: list[str]) -> None:
    since = (dt.datetime.now(dt.timezone.utc) - dt.timedelta(hours=24)).strftime("%Y-%m-%dT%H:%M:%SZ")
    for repo, watched_files in WATCHED_REPOS:
        try:
            commits = gh_json(f"repos/{repo}/commits?since={since}&per_page=15")
            for c in commits:
                sha = c["sha"][:7]
                msg = c["commit"]["message"].splitlines()[0]
                if any(kw in msg.lower() for kw in ("yt", "youtube", "innertube", "stream", "player", "playback", "potoken", "cipher", "client")):
                    alerts.append(f"- **{repo}** [`{sha}`]({c['html_url']}): {msg}")
        except Exception as e:
            print(f"Warning: commit watch failed for {repo}: {e}", file=sys.stderr)


def set_output(name: str, val: str) -> None:
    out = os.environ.get("GITHUB_OUTPUT")
    if out:
        with open(out, "a", encoding="utf-8") as f:
            f.write(f"{name}={val}\n")


def main() -> int:
    import argparse

    parser = argparse.ArgumentParser()
    parser.add_argument("--sync-extractors", action="store_true")
    parser.add_argument("--sync-clients", action="store_true")
    parser.add_argument("--watch-clients", action="store_true")
    args = parser.parse_args()

    # Default if no flags: native extractors only
    if not (args.sync_extractors or args.sync_clients or args.watch_clients):
        args.sync_extractors = True

    changes: list[str] = []
    alerts: list[str] = []

    if args.sync_extractors:
        sync_extractors(changes)
    if args.sync_clients:
        sync_youtube_clients(changes)
    if args.watch_clients:
        check_upstream_commits(alerts)

    lines = ["## Playback Sync Report", ""]
    if changes:
        lines.append("### Updates")
        lines.extend(changes)
        lines.append("")
    if alerts:
        lines.append("### Recent Reference Client Commits (Last 24h)")
        lines.extend(alerts)
        lines.append("")
    if not changes and not alerts:
        lines.append("No new updates or reference client playback commits found.")

    report = "\n".join(lines)
    print(report)

    report_path = os.environ.get("SYNC_REPORT_PATH", "")
    if report_path:
        with open(report_path, "w", encoding="utf-8") as f:
            f.write(report + "\n")

    set_output("has_changes", "true" if changes else "false")
    set_output("has_alerts", "true" if alerts else "false")
    return 0


if __name__ == "__main__":
    sys.exit(main())
