"""Run the offline Pegas page fixtures with a disposable browser profile."""
import html
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile


def find_browser():
    for name in ("google-chrome", "chromium", "chromium-browser", "chrome"):
        program = shutil.which(name)
        if program:
            return program
    for root in ("ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA"):
        if root in os.environ:
            program = Path(os.environ[root]) / "Google/Chrome/Application/chrome.exe"
            if program.is_file():
                return str(program)
    raise SystemExit("Install Chrome or Chromium to run the Pegas tests.")


def main():
    page = Path(__file__).resolve().with_name("pegas_layout_test.html")
    with tempfile.TemporaryDirectory(prefix="belgu-pegas-") as profile:
        command = [find_browser(), "--headless", "--no-first-run", "--disable-sync",
                   "--disable-background-networking", "--disable-extensions",
                   "--user-data-dir=" + profile, "--virtual-time-budget=3000",
                   "--dump-dom", page.as_uri()]
        result = subprocess.run(command, capture_output=True, timeout=40)
        if result.returncode:
            raise SystemExit(result.stderr.decode("utf-8", "replace")[-1500:])
    match = re.search(r'data-pegas-checks="([^"]+)"', result.stdout.decode("utf-8"))
    if not match:
        raise SystemExit("Pegas fixtures did not finish.")
    checks = json.loads(html.unescape(match[1]))
    failed = [label for passed, label in checks if passed is not True]
    if failed or not checks:
        raise SystemExit("Failed Pegas checks: " + ", ".join(failed or ["empty suite"]))
    print(f"Passed {len(checks)} Pegas checks.")


if __name__ == "__main__":
    main()
