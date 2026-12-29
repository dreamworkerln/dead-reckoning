from pathlib import Path
import sys
import unittest
import xml.etree.ElementTree as ET

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from quality import boundaries, coverage


class QualityTests(unittest.TestCase):
    def test_graph(self):
        rows = Path("tools/tests/graph.tsv").read_text().splitlines()
        boundaries(rows)
        for dep in ("artifact:aar:renamed.bin", "artifact:custom:example.AAR",
                    "com.google.android:android:4.1.1.4", "androidx.core:core:1.0", "org.robolectric:android-all:1"):
            with self.assertRaisesRegex(ValueError, " -> "):
                boundaries(rows + ["navigation-core\truntimeClasspath\t" + dep])
        with self.assertRaisesRegex(ValueError, "Missing edge"):
            boundaries([row.replace("host-tools\tcompileClasspath\tproject :navigation-core",
                                    "host-tools\tcompileClasspath\tproject :host-tools") for row in rows])
        for source, target in (("navigation-core", "app"), ("host-tools", "app"),
                               ("app", "host-tools"), ("navigation-core", "host-tools")):
            with self.assertRaisesRegex(ValueError, " -> "):
                boundaries(rows + [f"{source}\truntimeClasspath\tproject :{target}"])
        with self.assertRaises(ValueError):
            boundaries([])

    def test_coverage(self):
        for line, branch in ((80, 70), (81, 71), (79, 70), (80, 69)):
            report = ET.Element("report")
            for name, value in (("LINE", line), ("BRANCH", branch)):
                ET.SubElement(report, "counter", type=name, covered=str(value), missed=str(100-value))
            if line < 80 or branch < 70:
                with self.assertRaises(ValueError):
                    coverage(report)
            else:
                coverage(report)
        with self.assertRaises(ValueError):
            coverage(ET.Element("report"))
