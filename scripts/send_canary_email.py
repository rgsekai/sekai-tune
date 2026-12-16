#!/usr/bin/env python3
"""Send email alert for Sekai Tune Playback Canary results via SMTP."""

from __future__ import annotations

import os
import smtplib
import sys
from email.message import EmailMessage


def main() -> int:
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
        return 0

    status = os.environ.get("CANARY_STATUS", "FAILED")
    repo = os.environ.get("GITHUB_REPOSITORY", "rgsekai/sekai-tune")
    run_id = os.environ.get("GITHUB_RUN_ID", "")
    run_url = f"https://github.com/{repo}/actions/runs/{run_id}" if run_id else f"https://github.com/{repo}/actions"
    report_path = os.environ.get("CANARY_REPORT_PATH", "")

    report = ""
    if report_path and os.path.exists(report_path):
        with open(report_path, "r", encoding="utf-8") as f:
            report = f.read()

    msg = EmailMessage()
    msg["Subject"] = os.environ.get("EMAIL_SUBJECT", "").strip() or f"[Sekai Tune] Playback Canary {status}"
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

    print(f"Sent canary alert email ({status}) to {email_to}.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
