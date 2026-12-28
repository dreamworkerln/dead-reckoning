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
