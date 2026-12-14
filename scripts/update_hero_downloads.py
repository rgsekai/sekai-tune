#!/usr/bin/env python3
"""Fetch total GitHub release downloads and update the odometer in docs/assets/hero-banner.svg."""

import base64
import html
import json
import os
import re
import sys
import urllib.request
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent
SVG_PATH = ROOT_DIR / "docs" / "assets" / "hero-banner.svg"
PROFILE_SVG_PATH = ROOT_DIR / "docs" / "assets" / "profile-card.svg"


def fetch_total_downloads(repo: str, token: str | None) -> int:
    total = 0
    page = 1
    while True:
        url = f"https://api.github.com/repos/{repo}/releases?per_page=100&page={page}"
        req = urllib.request.Request(url)
        req.add_header("Accept", "application/vnd.github+json")
        req.add_header("User-Agent", "sekai-tune-download-sync")
        if token:
            req.add_header("Authorization", f"Bearer {token}")
        with urllib.request.urlopen(req, timeout=20) as resp:
            releases = json.loads(resp.read().decode("utf-8"))
        if not releases:
            break
        for rel in releases:
            for asset in rel.get("assets", []):
                total += int(asset.get("download_count", 0))
        if len(releases) < 100:
            break
        page += 1
    return total


def build_odometer(total: int) -> tuple[str, str]:
    formatted = f"{total:,}"
    digit_count = sum(1 for ch in formatted if ch.isdigit())
    font_size = 56 if digit_count <= 4 else (48 if digit_count == 5 else 42)
    char_w = 35.0 if digit_count <= 4 else (30.0 if digit_count == 5 else 26.0)
    comma_w = 18.0 if digit_count <= 4 else 15.0
    row_h = 64

    css_lines: list[str] = []
    svg_lines: list[str] = [
        f'        <g transform="translate(620, 48)" clip-path="url(#digitClip)" class="font-main" font-size="{font_size}" font-weight="800" fill="#111827">'
    ]

    x = 0.0
    digit_idx = 0
    for ch in formatted:
        if ch == ",":
            svg_lines.append(f'        <text x="{x:.1f}" y="52" fill="#0284C7">,</text>')
            x += comma_w
        else:
            target = int(ch)
            cls = f"d-pos-{digit_idx}"
            offset = -target * row_h
            dur = 1.4 + digit_idx * 0.2
            delay = digit_idx * 0.1
            css_lines.append(f"      @keyframes rollPos{digit_idx} {{ 0% {{ transform: translateY(0px); }} 100% {{ transform: translateY({offset}px); }} }}")
            css_lines.append(f"      .{cls} {{ animation: rollPos{digit_idx} {dur:.1f}s cubic-bezier(0.22, 1, 0.36, 1) {delay:.1f}s forwards; }}")

            digits_svg = "".join(f'<text x="{x:.1f}" y="{52 + d * row_h}">{d}</text>' for d in range(target + 1))
            svg_lines.append(f'        <g class="{cls}">{digits_svg}</g>')
            x += char_w
            digit_idx += 1

    plus_size = 34 if digit_count <= 4 else 28
    svg_lines.append(f'        <text x="{x + 5:.1f}" y="48" font-size="{plus_size}" font-weight="700" fill="#16A34A">+</text>')
    svg_lines.append("      </g>")

    return "\n".join(css_lines), "\n".join(svg_lines)


def main() -> int:
    repo = os.environ.get("GITHUB_REPOSITORY", "rgsekai/sekai-tune")
    token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")

    total = fetch_total_downloads(repo, token)
    svg_text = SVG_PATH.read_text(encoding="utf-8")

    css_block, digits_block = build_odometer(total)

    new_svg, n1 = re.subn(
        r"/\* ODOMETER_CSS_START \*/.*?/\* ODOMETER_CSS_END \*/",
        f"/* ODOMETER_CSS_START */\n{css_block}\n      /* ODOMETER_CSS_END */",
        svg_text,
        flags=re.DOTALL,
    )
    new_svg, n2 = re.subn(
        r"<!-- ODOMETER_DIGITS_START -->.*?<!-- ODOMETER_DIGITS_END -->",
        f"<!-- ODOMETER_DIGITS_START -->\n{digits_block}\n      <!-- ODOMETER_DIGITS_END -->",
        new_svg,
        flags=re.DOTALL,
    )

    if n1 != 1 or n2 != 1:
        print("Error: odometer markers not found in hero-banner.svg", file=sys.stderr)
        return 1

    if new_svg != svg_text:
        SVG_PATH.write_text(new_svg, encoding="utf-8")
        print(f"Updated hero-banner.svg with total downloads: {total:,}")
    else:
        print(f"No change needed (total downloads: {total:,})")

    update_profile_card(repo, token)
    return 0


def update_profile_card(repo: str, token: str | None) -> None:
    if not PROFILE_SVG_PATH.exists():
        return
    owner = repo.split("/", 1)[0]
    req = urllib.request.Request(f"https://api.github.com/users/{owner}")
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("User-Agent", "sekai-tune-download-sync")
    if token:
        req.add_header("Authorization", f"Bearer {token}")
    with urllib.request.urlopen(req, timeout=20) as resp:
        user = json.loads(resp.read().decode("utf-8"))

    login = user.get("login") or owner
    name = user.get("name") or login
    bio = user.get("bio") or ""
    avatar_url = user.get("avatar_url") or f"https://github.com/{login}.png?size=200"
    sep = "&" if "?" in avatar_url else "?"
    avatar_req = urllib.request.Request(f"{avatar_url}{sep}s=200")
    avatar_req.add_header("User-Agent", "sekai-tune-download-sync")
    with urllib.request.urlopen(avatar_req, timeout=20) as resp:
        ctype = resp.headers.get_content_type() or "image/png"
        b64 = base64.b64encode(resp.read()).decode("ascii")

    avatar_tag = f'<image x="49" y="49" width="112" height="112" preserveAspectRatio="xMidYMid slice" href="data:{ctype};base64,{b64}" />'
    name_x_handle = 196 + max(len(name) * 23, 80) + 12
    text_block = (
        f'<text x="196" y="92" class="t" font-size="38" font-weight="800" fill="#111827">{html.escape(name)}</text>\n'
        f'    <text x="{name_x_handle}" y="92" class="t" font-size="22" font-weight="600" fill="#0284C7">@{html.escape(login)}</text>\n'
        f'    <text x="196" y="130" class="t" font-size="19" fill="#475569">{html.escape(bio)}</text>'
    )

    profile_text = PROFILE_SVG_PATH.read_text(encoding="utf-8")
    new_profile, m1 = re.subn(
        r"<!-- PROFILE_AVATAR_START -->.*?<!-- PROFILE_AVATAR_END -->",
        f"<!-- PROFILE_AVATAR_START -->\n      {avatar_tag}\n      <!-- PROFILE_AVATAR_END -->",
        profile_text,
        flags=re.DOTALL,
    )
    new_profile, m2 = re.subn(
        r"<!-- PROFILE_TEXT_START -->.*?<!-- PROFILE_TEXT_END -->",
        f"<!-- PROFILE_TEXT_START -->\n    {text_block}\n    <!-- PROFILE_TEXT_END -->",
        new_profile,
        flags=re.DOTALL,
    )
    if m1 == 1 and m2 == 1 and new_profile != profile_text:
        PROFILE_SVG_PATH.write_text(new_profile, encoding="utf-8")
        print(f"Updated profile-card.svg for @{login}")


if __name__ == "__main__":
    raise SystemExit(main())
