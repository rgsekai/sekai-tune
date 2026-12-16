#!/usr/bin/env python3
"""Fetch Weblate language stats for sekai-tune and render docs/assets/translation-status.svg."""

from __future__ import annotations

import html
import json
import os
import urllib.request
import xml.etree.ElementTree as ET

WEBLATE_API_URL = os.environ.get(
    "WEBLATE_API_URL",
    "https://hosted.weblate.org/api/projects/sekai-tune/languages/",
)
OUTPUT_PATH = os.environ.get("OUTPUT_PATH", "docs/assets/translation-status.svg")


def fetch_languages() -> list[dict]:
    req = urllib.request.Request(
        WEBLATE_API_URL,
        headers={"User-Agent": "sekai-tune-translation-status"},
    )
    with urllib.request.urlopen(req, timeout=20) as resp:
        data = json.loads(resp.read().decode("utf-8"))
    if isinstance(data, dict) and "results" in data:
        data = data["results"]
    return sorted(data, key=lambda item: item.get("name", "").casefold())


def bar_color(percent: float) -> str:
    if percent >= 99.9:
        return "#10B981"
    if percent >= 50.0:
        return "#3B82F6"
    return "#E05D44"


def render_svg(languages: list[dict]) -> str:
    width = 640
    row_height = 24
    top_pad = 12
    bottom_pad = 12
    label_x = 245
    bar_x = 258
    bar_max_w = 300
    bar_h = 8
    pct_x = 572

    height = top_pad + bottom_pad + len(languages) * row_height

    lines: list[str] = [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" '
        f'viewBox="0 0 {width} {height}" role="img" aria-label="Translation status">',
        "  <style>",
        "    text {",
        '      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Helvetica, Arial, sans-serif;',
        "      font-size: 12px;",
        "      fill: #8B949E;",
        "    }",
        "  </style>",
    ]

    for idx, lang in enumerate(languages):
        name = html.escape(str(lang.get("name", lang.get("code", "Unknown"))))
        pct = float(lang.get("translated_percent", 0.0) or 0.0)
        pct_clamped = max(0.0, min(100.0, pct))
        target_w = max(4.0 if pct_clamped > 0 else 0.0, (pct_clamped / 100.0) * bar_max_w)
        color = bar_color(pct_clamped)
        pct_label = f"{round(pct_clamped)}%"

        cy = top_pad + idx * row_height + row_height / 2
        text_y = cy + 4
        bar_y = cy - bar_h / 2
        delay = idx * 0.02

        lines.append(f'  <text x="{label_x}" y="{text_y:.1f}" text-anchor="end">{name}</text>')
        lines.append(
            f'  <rect x="{bar_x}" y="{bar_y:.1f}" width="{bar_max_w}" height="{bar_h}" '
            f'rx="4" fill="#6E7681" fill-opacity="0.22"/>'
        )
        if target_w > 0:
            lines.append(
                f'  <rect x="{bar_x}" y="{bar_y:.1f}" width="0" height="{bar_h}" rx="4" fill="{color}">'
            )
            lines.append(
                f'    <animate attributeName="width" from="0" to="{target_w:.1f}" '
                f'dur="0.85s" begin="{delay:.2f}s" fill="freeze" '
                f'calcMode="spline" keySplines="0.22 1 0.36 1"/>'
            )
            lines.append("  </rect>")
        lines.append(f'  <text x="{pct_x}" y="{text_y:.1f}" text-anchor="start">{pct_label}</text>')

    lines.append("</svg>")
    return "\n".join(lines) + "\n"


def main() -> None:
    languages = fetch_languages()
    svg = render_svg(languages)
    ET.fromstring(svg)  # Validate well-formedness before writing
    os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)
    with open(OUTPUT_PATH, "w", encoding="utf-8", newline="\n") as f:
        f.write(svg)
    print(f"Wrote {OUTPUT_PATH} with {len(languages)} languages.")


if __name__ == "__main__":
    main()
