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


def send_discord(webhook_url: str, subject: str, status: str, run_url: str, report: str) -> None:
    if not webhook_url:
        return
    trimmed = report.strip()
    if len(trimmed) > 1500:
        trimmed = trimmed[:1500] + "\n... (truncated)"
    text = f"**{subject}**\nStatus: `{status}`\nRun: {run_url}"
    if trimmed:
        text += f"\n```\n{trimmed}\n```"
    if len(text) > 1990:
        text = text[:1980] + "\n```"
    payload = json.dumps({"content": text}).encode("utf-8")
    req = urllib.request.Request(
        webhook_url,
        data=payload,
        headers={
            "Content-Type": "application/json",
            "User-Agent": "SekaiTune-CI/1.0",
        },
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
    send_discord(discord_webhook, subject, status, run_url, report)
    send_email(subject, status, run_url, report)
    return 0


if __name__ == "__main__":
    sys.exit(main())
