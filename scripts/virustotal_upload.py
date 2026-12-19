#!/usr/bin/env python3
"""Upload release APKs to VirusTotal v3 and emit SHA-256 + report links."""

from __future__ import annotations

import glob
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request
import uuid

VT_API_BASE = "https://www.virustotal.com/api/v3"
DIRECT_UPLOAD_LIMIT_BYTES = 32 * 1024 * 1024


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(1024 * 1024):
            h.update(chunk)
    return h.hexdigest()


def vt_request(url: str, api_key: str, method: str = "GET", data: bytes | None = None, headers: dict[str, str] | None = None) -> tuple[int, dict]:
    req_headers = {"x-apikey": api_key, "Accept": "application/json"}
    if headers:
        req_headers.update(headers)
    req = urllib.request.Request(url, data=data, headers=req_headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            raw = resp.read().decode("utf-8", "replace")
            return resp.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "replace")
        try:
            parsed = json.loads(raw) if raw else {}
        except Exception:
            parsed = {"raw": raw}
        return e.code, parsed


def upload_multipart(url: str, api_key: str, file_path: str) -> tuple[int, dict]:
    boundary = f"----SekaiTuneVT{uuid.uuid4().hex}"
    filename = os.path.basename(file_path)
    with open(file_path, "rb") as f:
        file_bytes = f.read()

    head = (
        f"--{boundary}\r\n"
        f'Content-Disposition: form-data; name="file"; filename="{filename}"\r\n'
        f"Content-Type: application/vnd.android.package-archive\r\n\r\n"
    ).encode("utf-8")
    tail = f"\r\n--{boundary}--\r\n".encode("utf-8")
    body = head + file_bytes + tail
    return vt_request(
        url,
        api_key=api_key,
        method="POST",
        data=body,
        headers={
            "Content-Type": f"multipart/form-data; boundary={boundary}",
            "Content-Length": str(len(body)),
        },
    )


def main() -> int:
    api_key = os.environ.get("VIRUSTOTAL_API_KEY", "").strip()
    artifacts_dir = os.environ.get("VT_ARTIFACTS_DIR", "downloaded_artifacts")
    report_path = os.environ.get("VT_REPORT_PATH", "")

    apks = sorted(glob.glob(os.path.join(artifacts_dir, "**", "*.apk"), recursive=True))
    lines = ["VirusTotal Scan Results", "-" * 40]

    if not apks:
        lines.append("No release APKs found to scan.")
    elif not api_key:
        for apk in apks:
            digest = sha256_file(apk)
            lines.append(f"- {os.path.basename(apk)}")
            lines.append(f"  SHA-256: {digest}")
            lines.append("  VirusTotal: skipped (VIRUSTOTAL_API_KEY secret not set)")
    else:
        for apk in apks:
            name = os.path.basename(apk)
            digest = sha256_file(apk)
            gui_url = f"https://www.virustotal.com/gui/file/{digest}"
            size = os.path.getsize(apk)

            status, _ = vt_request(f"{VT_API_BASE}/files/{digest}", api_key)
            if status == 200:
                note = "already indexed on VirusTotal"
            elif status == 404:
                upload_url = f"{VT_API_BASE}/files"
                if size > DIRECT_UPLOAD_LIMIT_BYTES:
                    u_status, u_data = vt_request(f"{VT_API_BASE}/files/upload_url", api_key)
                    if u_status == 200 and isinstance(u_data.get("data"), str):
                        upload_url = u_data["data"]
                up_status, up_data = upload_multipart(upload_url, api_key, apk)
                if 200 <= up_status < 300:
                    note = "uploaded (scan queued)"
                else:
                    err = up_data.get("error", {}).get("message") or f"HTTP {up_status}"
                    note = f"upload failed ({err})"
            else:
                note = f"lookup returned HTTP {status}"

            lines.append(f"- {name} [{note}]")
            lines.append(f"  SHA-256: {digest}")
            lines.append(f"  Report:  {gui_url}")

    version = os.environ.get("RELEASE_VERSION", "").strip()
    release_url = (
        f"https://github.com/rgsekai/sekai-tune/releases/tag/v{version}"
        if version
        else "https://github.com/rgsekai/sekai-tune/releases"
    )

    if apks:
        lines.append("")
        lines.append("Google Play Protect Appeal Form Helper")
        lines.append("-" * 40)
        lines.append("Form URL: https://support.google.com/googleplay/android-developer/contact/protectappeals?hl=en")
        lines.append("Developer name: Rinku (rgsekai)")
        lines.append("Application package name: moe.rgsekai.sekaitune")
        lines.append("")
        lines.append("Additional information to support your appeal (copy & paste):")
        lines.append(
            f"Sekai Tune (v{version or 'latest'}) is a 100% open-source (GPL-3.0) music player for Android. "
            f"This release APK was compiled reproducibly and signed cleanly by GitHub Actions directly from the public source repository "
            f"(https://github.com/rgsekai/sekai-tune). There is no malware, adware, or hidden behavior. "
            f"Release page: {release_url}"
        )
        if api_key:
            for apk in apks:
                name = os.path.basename(apk)
                digest = sha256_file(apk)
                lines.append(f"- {name}: https://www.virustotal.com/gui/file/{digest}")

    report = "\n".join(lines)
    print(report)
    if report_path:
        with open(report_path, "w", encoding="utf-8") as f:
            f.write(report + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
