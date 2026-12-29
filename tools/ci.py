"""Canonical local/server CI plan. No silent skipping of mandatory checks."""
import argparse
import os
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
PYTHON = sys.executable
FAST = (
    (PYTHON, "tools/docs.py", "check"),
    (PYTHON, "tools/tasks.py", "check"),
    (PYTHON, "tools/reviews.py", "check"),
    (PYTHON, "-m", "unittest", "discover", "-s", "tools/tests"),
    (PYTHON, "tools/check_toolchain.py"),
    ("./gradlew", "--no-daemon", ":navigation-core:test", ":host-tools:test", ":app:testDebugUnitTest"),
)
FULL = FAST + (
    ("./gradlew", "--no-daemon", ":navigation-core:ktlintCheck", ":host-tools:ktlintCheck", ":app:ktlintCheck",
     "detektSources", "sourceMetrics", "moduleGraph", "qualityFixtures", ":navigation-core:koverXmlReport"),
    (PYTHON, "tools/quality.py"),
    ("./gradlew", "--no-daemon", ":navigation-core:build", ":host-tools:build",
     ":app:lintDebug", ":app:assembleDebug", ":app:assembleRelease",
     ":navigation-core:koverXmlReport", ":host-tools:koverXmlReport"),
)


def plan(profile):
    return FAST if profile == "fast" else FULL


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("profile", choices=("fast", "full"))
    parser.add_argument("--plan", action="store_true", help="print exact argv without running checks")
    args = parser.parse_args()
    for argv in plan(args.profile):
        print("+", *argv, flush=True)
        if args.plan:
            continue
        try:
            completed = subprocess.run(argv, cwd=ROOT, env=os.environ.copy(), check=False)
        except OSError as error:
            print(f"BLOCKED: {error}", file=sys.stderr)
            return 2
        if completed.returncode:
            return completed.returncode
    if not args.plan:
        print(f"{args.profile}: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
