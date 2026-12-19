#!/usr/bin/env python3
"""Playback Canary: tests Sekai Tune's InnerTube clients against YouTube player endpoint."""

from __future__ import annotations

import json
import os
import re
import sys
import urllib.error
import urllib.request
from dataclasses import dataclass

YOUTUBE_CLIENT_KT = "core/src/main/kotlin/moe/rgsekai/sekaitune/innertube/models/YouTubeClient.kt"

DEFAULT_VIDEO_IDS = [
    "2lAe1cqCOXo",
    "dQw4w9WgXcQ",
]

TARGET_CLIENT_NAMES = [
    "ANDROID_VR_1_43_32",
    "ANDROID_VR_1_61_48",
    "ANDROID_VR_NO_AUTH",
    "IOS",
    "IOS_MUSIC",
    "ANDROID_MUSIC",
    "VISIONOS",
    "TVHTML5",
    "WEB_REMIX",
]


@dataclass
class ClientConfig:
    const_name: str
    client_name: str
    client_version: str
    client_id: str
    user_agent: str
    os_name: str | None = None
    os_version: str | None = None
    device_make: str | None = None
    device_model: str | None = None
    android_sdk_version: str | None = None

    def origin(self) -> str:
        if self.client_name.upper() in {"TVHTML5", "TVHTML5_SIMPLY_EMBEDDED_PLAYER", "TVHTML5_SIMPLY"}:
            return "https://www.youtube.com"
        return "https://music.youtube.com"

    def referer(self) -> str:
        if self.client_name.upper() in {"TVHTML5", "TVHTML5_SIMPLY_EMBEDDED_PLAYER", "TVHTML5_SIMPLY"}:
            return "https://www.youtube.com/tv"
        return "https://music.youtube.com/"


def parse_youtube_clients(kt_path: str) -> dict[str, ClientConfig]:
    with open(kt_path, "r", encoding="utf-8") as f:
        src = f.read()

    consts = dict(re.findall(r'const val (\w+)\s*=\s*"([^"]+)"', src))
    # Resolve simple constant aliases like USER_AGENT_WEB_REMIX = USER_AGENT_WEB
    for k, v in re.findall(r'const val (\w+)\s*=\s*([A-Z0-9_]+)\b', src):
        if v in consts:
            consts[k] = consts[v]

    def resolve_val(raw: str) -> str | None:
        raw = raw.strip()
        if raw.startswith('"') and raw.endswith('"'):
            val = raw[1:-1]
            # Handle simple "$ORIGIN_..." interpolation if any
            for ck, cv in consts.items():
                val = val.replace(f"${ck}", cv)
            return val
        return consts.get(raw)

    clients: dict[str, ClientConfig] = {}
    pattern = re.compile(r'val\s+([A-Z0-9_]+)\s*=\s*YouTubeClient\((.*?)\n\s*\)', re.S)
    for const_name, body in pattern.findall(src):
        fields: dict[str, str | None] = {}
        for fk, fv in re.findall(r'(\w+)\s*=\s*([^,\n]+)', body):
            fields[fk] = resolve_val(fv)
        if not fields.get("clientName") or not fields.get("clientVersion"):
            continue
        clients[const_name] = ClientConfig(
            const_name=const_name,
            client_name=fields["clientName"] or const_name,
            client_version=fields["clientVersion"] or "",
            client_id=fields.get("clientId") or "1",
            user_agent=fields.get("userAgent") or consts.get("USER_AGENT_WEB", "Mozilla/5.0"),
            os_name=fields.get("osName"),
            os_version=fields.get("osVersion"),
            device_make=fields.get("deviceMake"),
            device_model=fields.get("deviceModel"),
            android_sdk_version=fields.get("androidSdkVersion"),
        )
    return clients


def check_stream_url(url: str, user_agent: str) -> tuple[bool, str]:
    req = urllib.request.Request(
        url,
        headers={"User-Agent": user_agent, "Range": "bytes=0-1"},
        method="GET",
    )
    try:
        with urllib.request.urlopen(req, timeout=12) as resp:
            return resp.status in (200, 206), f"HTTP {resp.status}"
    except urllib.error.HTTPError as e:
        return False, f"HTTP {e.code}"
    except Exception as e:
        return False, str(e)


def test_client(client: ClientConfig, video_id: str) -> tuple[bool, str]:
    client_ctx: dict[str, str] = {
        "clientName": client.client_name,
        "clientVersion": client.client_version,
        "gl": "US",
        "hl": "en",
    }
    if client.os_name:
        client_ctx["osName"] = client.os_name
    if client.os_version:
        client_ctx["osVersion"] = client.os_version
    if client.device_make:
        client_ctx["deviceMake"] = client.device_make
    if client.device_model:
        client_ctx["deviceModel"] = client.device_model
    if client.android_sdk_version:
        client_ctx["androidSdkVersion"] = client.android_sdk_version

    payload = json.dumps({
        "context": {"client": client_ctx},
        "videoId": video_id,
        "contentCheckOk": True,
        "racyCheckOk": True,
    }).encode("utf-8")

    headers = {
        "Content-Type": "application/json",
        "User-Agent": client.user_agent,
        "X-YouTube-Client-Name": client.client_id,
        "X-YouTube-Client-Version": client.client_version,
        "Origin": client.origin(),
        "Referer": client.referer(),
    }
    url = f"{client.origin()}/youtubei/v1/player?prettyPrint=false"
    req = urllib.request.Request(url, data=payload, headers=headers, method="POST")

    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            data = json.loads(resp.read().decode("utf-8", errors="replace"))
    except urllib.error.HTTPError as e:
        return False, f"player HTTP {e.code}"
    except Exception as e:
        return False, f"player error: {e}"

    playability = data.get("playabilityStatus", {})
    status = playability.get("status", "UNKNOWN")
    reason = playability.get("reason", "")
    if status != "OK":
        return False, f"{status}: {reason}".strip(": ")

    streaming = data.get("streamingData", {})
    formats = streaming.get("adaptiveFormats", []) + streaming.get("formats", [])
    audio_formats = [f for f in formats if str(f.get("mimeType", "")).startswith("audio/")]
    if not audio_formats:
        return False, "OK but 0 audio formats"

    direct_urls = [f.get("url") for f in audio_formats if f.get("url")]
    if direct_urls:
        ok, stream_status = check_stream_url(direct_urls[0], client.user_agent)
        if ok:
            return True, f"OK ({len(audio_formats)} audio formats, {stream_status})"
        return False, f"Stream check failed ({stream_status})"

    cipher_count = sum(1 for f in audio_formats if f.get("signatureCipher") or f.get("cipher"))
    if cipher_count > 0:
        return True, f"OK ({cipher_count} ciphered audio formats)"
    return False, "Audio formats present but no url/cipher"


def check_player_js_cipher() -> tuple[bool, str]:
    """Verify MoriCipherRuntime / JavaScriptPlanCompiler regexes against YouTube's live player_ias base.js."""
    try:
        req = urllib.request.Request(
            "https://www.youtube.com/iframe_api",
            headers={"User-Agent": "Mozilla/5.0"},
        )
        with urllib.request.urlopen(req, timeout=12) as resp:
            iframe_body = resp.read().decode("utf-8", "ignore")
        m = re.search(r"player\\/([a-zA-Z0-9_-]+)\\/", iframe_body) or re.search(
            r"/s/player/([a-zA-Z0-9_-]+)/", iframe_body
        )
        if not m:
            return False, "Could not locate playerId in iframe_api"
        player_path = f"/s/player/{m.group(1)}/player_ias.vflset/en_US/base.js"
        js_req = urllib.request.Request(
            "https://www.youtube.com" + player_path,
            headers={"User-Agent": "Mozilla/5.0"},
        )
        with urllib.request.urlopen(js_req, timeout=15) as resp:
            js = resp.read().decode("utf-8", "ignore")
    except Exception as e:
        return False, f"Failed to fetch base.js ({e})"

    sig_patterns = [
        r"\.set\(\s*[\"']alr[\"'][^;]*;\s*c\s*&&\s*\(\s*c\s*=\s*([A-Za-z_$][\w$]*)\(\s*-?\d+\s*,\s*-?\d+\s*,",
        r"(?:signature|sig)\s*[,=:]\s*([A-Za-z_$][\w$]*)\(",
        r"\.set\(\s*[\"'](?:signature|sig)[\"']\s*,\s*([A-Za-z_$][\w$]*)\(",
        r"[\"']signature[\"']\s*,\s*([A-Za-z_$][\w$]*)\(",
        r"\bc\s*&&\s*\(\s*c\s*=\s*([A-Za-z_$][\w$]*)\(decodeURIComponent",
        r"c\s*&&\s*\(\s*c\s*=\s*decodeURIComponent\s*\([^)]*\)\s*,\s*c\s*=\s*([A-Za-z_$][\w$]*)\s*\(",
        r"\.set\(\s*[\"']alr[\"'][^;]*;\s*c\s*&&\s*\(\s*c\s*=\s*([A-Za-z_$][\w$]*)\(",
        r"(?:\b(?:a|b|c|sig|signature)\s*=\s*|decodeURIComponent\([^)]*\)\s*=\s*)([A-Za-z_$][\w$]*)\(decodeURIComponent\(",
    ]
    n_patterns = [
        r"\.get\(\s*[\"']n[\"']\s*\)\s*\)\s*&&\s*\(\s*[A-Za-z_$][\w$]*\s*=\s*([A-Za-z_$][\w$]*)\s*\(\s*[A-Za-z_$][\w$]*\s*\)",
        r"\[\s*[\"']n[\"']\s*]\s*\)\s*&&\s*\(\s*[A-Za-z_$][\w$]*\s*=\s*([A-Za-z_$][\w$]*)\s*\(\s*[A-Za-z_$][\w$]*\s*\)",
        r"String\.fromCharCode\(\s*110\s*\)[\s\S]{0,256}?&&\s*\(\s*[A-Za-z_$][\w$]*\s*=\s*([A-Za-z_$][\w$]*)\s*\(\s*[A-Za-z_$][\w$]*\s*\)",
        r"[\"']nn[\"']\s*\[\s*\+[A-Za-z_$][\w$]*\.[A-Za-z_$][\w$]*\s*\][\s\S]{0,512}?&&\s*\(\s*[A-Za-z_$][\w$]*\s*=\s*([A-Za-z_$][\w$]*)\s*\(\s*[A-Za-z_$][\w$]*\s*\)",
        r"\.set\(\s*[\"']n[\"']\s*,\s*([A-Za-z_$][\w$]*)\s*\(",
    ]
    sts_patterns = [
        r"signatureTimestamp[\"']?\s*[:=]\s*(\d{4,8})",
        r"[\"']STS[\"']\s*:\s*(\d{4,8})",
        r"\bsts\s*[:=]\s*(\d{4,8})",
    ]

    sig_fn = next((mm.group(1) for p in sig_patterns if (mm := re.search(p, js))), None)
    n_fn = next((mm.group(1) for p in n_patterns if (mm := re.search(p, js))), None)
    sts = next((mm.group(1) for p in sts_patterns if (mm := re.search(p, js))), None)

    summary = f"player={player_path}, sig={sig_fn}, n={n_fn}, sts={sts}"
    if sig_fn and sts:
        return True, summary
    return False, f"Cipher parse broken ({summary})"


def main() -> int:
    clients = parse_youtube_clients(YOUTUBE_CLIENT_KT)
    video_ids = [
        v.strip()
        for v in os.environ.get("CANARY_VIDEO_IDS", ",".join(DEFAULT_VIDEO_IDS)).split(",")
        if v.strip()
    ]
    report_path = os.environ.get("CANARY_REPORT_PATH", "")

    lines = [
        "Sekai Tune Playback Canary Report",
        "=" * 40,
        f"Test video IDs: {', '.join(video_ids)}",
        "",
    ]

    any_passed = False
    for cname in TARGET_CLIENT_NAMES:
        client = clients.get(cname)
        if not client:
            lines.append(f"[SKIP] {cname}: not found in YouTubeClient.kt")
            continue
        passed_for_client = False
        details = []
        for vid in video_ids:
            ok, msg = test_client(client, vid)
            details.append(f"{vid}={msg}")
            if ok:
                passed_for_client = True
                any_passed = True
                break
        tag = "PASS" if passed_for_client else "FAIL"
        lines.append(f"[{tag}] {cname} ({client.client_name} v{client.client_version}): {'; '.join(details)}")

    cipher_ok, cipher_msg = check_player_js_cipher()
    lines.append(f"[{'PASS' if cipher_ok else 'FAIL'}] PLAYER_JS_CIPHER: {cipher_msg}")

    overall_ok = any_passed and cipher_ok
    lines.append("")
    lines.append(f"Overall status: {'HEALTHY' if overall_ok else 'BROKEN'}")
    report = "\n".join(lines)
    print(report)

    if report_path:
        with open(report_path, "w", encoding="utf-8") as f:
            f.write(report + "\n")

    summary_file = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_file:
        with open(summary_file, "a", encoding="utf-8") as f:
            f.write("### Playback Canary Report\n\n```text\n" + report + "\n```\n")

    return 0 if overall_ok else 1


if __name__ == "__main__":
    sys.exit(main())
