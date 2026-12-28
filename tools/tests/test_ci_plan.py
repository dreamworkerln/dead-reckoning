import importlib.util
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location("ci_plan", ROOT / "tools/ci.py")
CI = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CI)


class CiPlanTests(unittest.TestCase):
    def test_full_contains_fast_without_differences(self):
        self.assertEqual(CI.plan("full")[: len(CI.plan("fast"))], CI.plan("fast"))

    def test_server_uses_canonical_entrypoint(self):
        text = (ROOT / ".github/workflows/ci.yml").read_text()
        expected = "run: ./tools/ci.sh ${{ github.event_name == 'push' && !contains(github.event.head_commit.message, '[full ci]') && 'fast' || 'full' }}"
        self.assertEqual([line.strip() for line in text.splitlines()
                          if line.strip().startswith("run:")], ["run: |", expected])
        self.assertEqual(text.count("if:"), 1)
        self.assertIn("if: always()", text)
        self.assertNotIn("|| true", text)
        self.assertNotIn("./gradlew", text)
        self.assertNotIn("tools/ci.py", text)
        self.assertNotIn("continue-on-error", text)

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
