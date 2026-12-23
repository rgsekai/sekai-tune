#!/usr/bin/env python3
"""Send email and Slack notifications for Sekai Tune CI, Canary, Watch, and Release results."""

from __future__ import annotations

import json
import os
import smtplib
import sys
import urllib.request
from email.message import EmailMessage


def send_slack(webhook_url: str, subject: str, status: str, run_url: str, report: str) -> None:
    if not webhook_url:
        return
    trimmed = report.strip()
    if len(trimmed) > 3400:
        trimmed = trimmed[:3400] + "\n... (truncated)"
    text = f"*{subject}*\nStatus: `{status}`\nRun: {run_url}"
    if trimmed:
        text += f"\n```\n{trimmed}\n```"
    payload = json.dumps({"text": text}).encode("utf-8")
    req = urllib.request.Request(
        webhook_url,
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            print(f"Sent Slack notification ({resp.status}).")
    except Exception as e:
        print(f"Warning: Slack notification failed: {e}", file=sys.stderr)


def send_discord(
    webhook_url: str,
    subject: str,
    status: str,
    run_url: str,
    report: str,
    repo: str = "rgsekai/sekai-tune",
) -> None:
    ci_notify_key = os.environ.get("CI_NOTIFY_KEY", "").strip()
    ci_notify_url = os.environ.get("CI_NOTIFY_URL", "").strip() or "https://sekainest.sekainest.workers.dev/api/ci-notify"
    if not ci_notify_key and not webhook_url:
        return
    upper = status.upper()
    subj_lower = subject.lower()
    is_fail = any(k in upper for k in ("FAIL", "ERROR", "BROKEN", "UNHEALTHY"))
    is_pass = any(k in upper for k in ("PASS", "HEALTHY", "SUCCESS", "OK"))

    if is_fail:
        color = 0xDA3633  # Red
        icon = "❌"
    elif "release" in subj_lower or "virustotal" in subj_lower or "bump" in subj_lower:
        color = 0x8957E5  # Purple
        icon = "🚀" if not is_pass else "✅"
    elif is_pass:
        color = 0x238636  # Green
        icon = "✅"
    else:
        color = 0x5865F2  # Blurple
        icon = "📡"

    trimmed = report.strip()
    if len(trimmed) > 3600:
        trimmed = trimmed[:3600] + "\n... (truncated)"

    embed = {
        "title": f"{icon} {subject}",
        "url": run_url,
        "color": color,
        "description": f"```\n{trimmed}\n```" if trimmed else f"Status: `{status}`",
        "footer": {"text": f"Status: {status}"},
    }
    run_id = os.environ.get("GITHUB_RUN_ID", "").strip()
    if not run_id and "/actions/runs/" in run_url:
        run_id = run_url.rstrip("/").split("/")[-1]

    buttons = []
    notion_url = os.environ.get("NOTION_PAGE_URL", "").strip()
    is_release_msg = "release" in subj_lower or "bump" in subj_lower or bool(notion_url)
    if is_release_msg:
        if run_id.isdigit() and len(f"gh:run:rerun:{repo}:{run_id}") <= 100:
            buttons.append({"type": 2, "style": 2, "label": "Re-run", "emoji": {"name": "🔄"}, "custom_id": f"gh:run:rerun:{repo}:{run_id}"})
        if run_url:
            buttons.append({"type": 2, "style": 5, "label": "View Run", "url": run_url})
        if notion_url:
            buttons.append({"type": 2, "style": 5, "label": "View in Notion", "url": notion_url})
        buttons.append({
            "type": 2,
            "style": 5,
            "label": "Play Protect Appeal",
            "url": "https://support.google.com/googleplay/android-developer/contact/protectappeals?hl=en",
        })

    if ci_notify_key:
        target_url = ci_notify_url
        body_obj = {
            "repo": repo,
            "status": "fail" if is_fail else "pass",
            "url": run_url,
            "embeds": [embed],
        }
        if run_id.isdigit():
            body_obj["run_id"] = run_id
        if buttons:
            body_obj["components"] = [{"type": 1, "components": buttons[:5]}]
        payload = json.dumps(body_obj).encode("utf-8")
        headers = {
            "Content-Type": "application/json",
            "User-Agent": "SekaiTune-CI/1.0",
            "X-Notify-Key": ci_notify_key,
        }
    else:
        target_url = webhook_url
        body_obj = {"embeds": [embed]}
        if buttons:
            body_obj["components"] = [{"type": 1, "components": buttons[:5]}]
        payload = json.dumps(body_obj).encode("utf-8")
        headers = {
            "Content-Type": "application/json",
            "User-Agent": "SekaiTune-CI/1.0",
        }
    req = urllib.request.Request(
        target_url,
        data=payload,
        headers=headers,
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            print(f"Sent Discord notification ({resp.status}).")
    except Exception as e:
        print(f"Warning: Discord notification failed: {e}", file=sys.stderr)


def send_email(subject: str, status: str, run_url: str, report: str) -> None:
    smtp_user = os.environ.get("SMTP_USERNAME", "").strip()
    smtp_pass = os.environ.get("SMTP_PASSWORD", "").strip()
    smtp_host = os.environ.get("SMTP_SERVER", "smtp.gmail.com").strip() or "smtp.gmail.com"
    smtp_port = int(os.environ.get("SMTP_PORT", "465").strip() or "465")
    email_to = os.environ.get("ALERT_EMAIL_TO", "").strip() or smtp_user

    if not smtp_user or not smtp_pass or not email_to:
        print(
            "Skipping email notification: set SMTP_USERNAME, SMTP_PASSWORD, and ALERT_EMAIL_TO secrets.",
            file=sys.stderr,
        )
        return

    msg = EmailMessage()
    msg["Subject"] = subject
    msg["From"] = smtp_user
    msg["To"] = email_to
    msg.set_content(
        f"Status: {status}\n"
        f"Workflow run: {run_url}\n\n"
        f"{report}\n"
    )

    if smtp_port == 465:
        with smtplib.SMTP_SSL(smtp_host, smtp_port, timeout=20) as server:
            server.login(smtp_user, smtp_pass)
            server.send_message(msg)
    else:
        with smtplib.SMTP(smtp_host, smtp_port, timeout=20) as server:
            server.starttls()
            server.login(smtp_user, smtp_pass)
            server.send_message(msg)

    print(f"Sent alert email ({status}) to {email_to}.")


def main() -> int:
    status = os.environ.get("CANARY_STATUS", "FAILED")
    repo = os.environ.get("GITHUB_REPOSITORY", "rgsekai/sekai-tune")
    run_id = os.environ.get("GITHUB_RUN_ID", "")
    run_url = f"https://github.com/{repo}/actions/runs/{run_id}" if run_id else f"https://github.com/{repo}/actions"
    report_path = os.environ.get("CANARY_REPORT_PATH", "")

    report = ""
    if report_path and os.path.exists(report_path):
        with open(report_path, "r", encoding="utf-8") as f:
            report = f.read()

    subject = os.environ.get("EMAIL_SUBJECT", "").strip() or f"[Sekai Tune] Playback Canary {status}"
    slack_webhook = os.environ.get("SLACK_WEBHOOK_URL", "").strip()
    discord_webhook = os.environ.get("DISCORD_WEBHOOK_URL", "").strip()

    send_slack(slack_webhook, subject, status, run_url, report)
    send_discord(discord_webhook, subject, status, run_url, report, repo=repo)

    upper = status.upper()
    subj_lower = subject.lower()
    is_fail = any(k in upper for k in ("FAIL", "ERROR", "BROKEN", "UNHEALTHY"))
    is_release = "release" in subj_lower or "bump" in subj_lower or os.environ.get("EMAIL_ALWAYS", "").strip().lower() == "true"
    if is_fail or is_release:
        send_email(subject, status, run_url, report)
    else:
        print(f"Skipping email notification: status is {status} (email sent only on failures or releases).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
