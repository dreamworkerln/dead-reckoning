import importlib.util
from pathlib import Path
import unittest
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location("ci_plan", ROOT / "tools/ci.py")
CI = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CI)


# Reviewed snapshots: changes to setup shell, profiles or skip policy require review.
WORKFLOW = """name: CI
on:
  push:
  pull_request:
  workflow_dispatch:
permissions:
  contents: read
jobs:
  checks:
    runs-on: ubuntu-22.04
    steps:
      - uses: actions/checkout@v4
      - name: Prepare JDK and SDK
        shell: bash
        run: |
          sudo apt-get update
          sudo apt-get install -y openjdk-17-jdk
          echo "JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64" >> "$GITHUB_ENV"
          "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-36" "build-tools;35.0.0" "platform-tools"
      - name: Canonical checks
        shell: bash
        run: ./tools/ci.sh ${{ github.event_name == 'push' && !contains(github.event.head_commit.message, '[full ci]') && 'fast' || 'full' }}
      - name: Reports
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: ci-reports
          path: |
            **/build/reports/**
            **/build/test-results/**
          if-no-files-found: warn
"""
ENTRY = """#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
exec python3 tools/ci.py "$@"
"""
FAST_LINES = ['+ $PYTHON tools/docs.py check', '+ $PYTHON tools/tasks.py check', '+ $PYTHON tools/reviews.py check', '+ $PYTHON -m unittest discover -s tools/tests', '+ $PYTHON tools/check_toolchain.py', '+ ./gradlew --no-daemon :navigation-core:test :host-tools:test :navigation-core:ktlintCheck :host-tools:ktlintCheck :app:ktlintCheck detektSources sourceMetrics moduleGraph qualityFixtures :navigation-core:koverXmlReport', '+ $PYTHON tools/quality.py']
FULL_EXTRA = ['+ ./gradlew --no-daemon :navigation-core:build :host-tools:build :app:lintDebug :app:assembleDebug :app:assembleRelease :navigation-core:koverXmlReport :host-tools:koverXmlReport']


def expected_plan(profile):
    lines = FAST_LINES + (FULL_EXTRA if profile == "full" else [])
    return [line.replace("$PYTHON", sys.executable) for line in lines]


def validate_parity(workflow, entry, profile, actual):
    if workflow != WORKFLOW or entry != ENTRY or actual != expected_plan(profile):
        raise AssertionError("CI differs from reviewed plan")


class CiPlanTests(unittest.TestCase):
    def test_full_contains_fast_without_differences(self):
        self.assertEqual(CI.plan("full")[: len(CI.plan("fast"))], CI.plan("fast"))

    def test_server_uses_canonical_entrypoint(self):
        workflow = (ROOT / ".github/workflows/ci.yml").read_text()
        entry = (ROOT / "tools/ci.sh").read_text()
        self.assertEqual(workflow, WORKFLOW)
        self.assertEqual(entry, ENTRY)
        for profile in ("fast", "full"):
            actual = subprocess.check_output(["./tools/ci.sh", profile, "--plan"], cwd=ROOT, text=True)
            validate_parity(workflow, entry, profile, actual.splitlines())

    def test_reject_plan_drift(self):
        for before, after in (
            ("sudo apt-get update", "./tools/ci.sh fast\n          sudo apt-get update"),
            ("./tools/ci.sh", "./tools/ci.sh --plan"),
            ("shell: bash", "if: false\n        shell: bash"),
            ("./tools/ci.sh", "true || ./tools/ci.sh"),
        ):
            with self.assertRaises(AssertionError):
                validate_parity(WORKFLOW.replace(before, after), ENTRY, "full", expected_plan("full"))
        with self.assertRaises(AssertionError):
            validate_parity(WORKFLOW, ENTRY.replace("exec python3", "./gradlew extraCheck\nexec python3"),
                            "fast", expected_plan("fast"))
        for mutation in (["extra"] + expected_plan("full"), expected_plan("full")[1:],
                         [line.replace("--no-daemon", "--offline") for line in expected_plan("full")]):
            with self.assertRaises(AssertionError):
                validate_parity(WORKFLOW, ENTRY, "full", mutation)

    def test_full_has_android_build_and_reports(self):
        argv = CI.plan("full")[-1]
        for task in (":app:assembleDebug", ":app:assembleRelease", ":app:lintDebug",
                     ":navigation-core:koverXmlReport", ":host-tools:koverXmlReport"):
            self.assertIn(task, argv)

    def test_quality_gate_required_in_both_profiles(self):
        self.assertIn((CI.PYTHON, "tools/quality.py"), CI.plan("fast"))
        self.assertIn((CI.PYTHON, "tools/quality.py"), CI.plan("full"))


if __name__ == "__main__":
    unittest.main()
