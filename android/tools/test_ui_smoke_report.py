"""Exercise the Login report CLI with independent instrumentation fixtures."""

import os
import subprocess
import sys
import time
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from tempfile import TemporaryDirectory

REPORTER = Path(__file__).with_name("ui_smoke_report.py")
SHA = "ab" * 20
CASES = (
    ("com.kolondam.odooca.field.InitialFlowTest", "loginValidationResumeNavigationAndLocationDenial"),
    ("com.kolondam.odooca.field.LoginVisualTest", "layoutAndErrorAcrossWidthsAndScales"),
    ("com.kolondam.odooca.field.LoginVisualTest", "editableMaskedFocusAndSubmitGates"),
)


class LoginReportTest(unittest.TestCase):
    def run_case(self, change="", index=0, api="35", sha=SHA, gradle=0):
        with TemporaryDirectory() as tmp:
            root = Path(tmp)
            started = time.time_ns() - 1_000_000_000
            for i, (cls, name) in enumerate(CASES):
                suite = ET.Element("testsuite")
                case = ET.SubElement(suite, "testcase", classname=cls, name=name, time="0.23")
                ET.SubElement(case, "system-out").text = "private-output"
                ET.SubElement(suite, "properties").text = "private-property"
                xml = root / f"TEST-{i}.xml"
                if i == index:
                    if change == "missing":
                        continue
                    if change in {"skipped", "failure", "error"}:
                        ET.SubElement(case, change).text = "private-trace"
                    if change == "wrong":
                        case.set("classname", "other." + cls)
                    if change == "duplicate":
                        ET.ElementTree(suite).write(root / "TEST-extra.xml")
                    if change == "status":
                        case.set("status", "notrun")
                ET.ElementTree(suite).write(xml)
                if i == index and change == "stale":
                    os.utime(xml, ns=(started - 1, started - 1))
            report = root / "instrumentation.tsv"
            result = subprocess.run([sys.executable, str(REPORTER), tmp, str(report), str(started),
                                     api, sha, str(gradle)], capture_output=True, text=True)
            if change or gradle or api == "23" or sha != SHA:
                self.assertNotEqual(result.returncode, 0)
                self.assertFalse(list(root.glob("instrumentation*.xml")))
                if change == "stale":
                    self.assertIn("Stale", result.stderr)
                elif change or gradle:
                    self.assertEqual(result.returncode, 1)
                    self.assertNotIn("private-", report.read_text())
                return
            self.assertEqual(result.returncode, 0, result.stderr)
            data = (root / f"instrumentation-api{api}.xml").read_text()
            self.assertNotIn("private-", data + report.read_text())
            suite = ET.fromstring(data)
            self.assertEqual((suite.get("api"), suite.get("checkout_sha")), (api, sha))
            self.assertEqual([(c.get("classname"), c.get("name")) for c in suite], list(CASES))
            self.assertEqual(report.read_text().count("\tPASS\t"), 3)

    def test_complete_per_api(self):
        for api in ("24", "35"):
            self.run_case(api=api)

    def test_reject_each_required_case(self):
        for i in range(len(CASES)):
            for change in ("missing", "skipped", "failure", "error", "wrong", "duplicate", "stale", "status"):
                with self.subTest(index=i, change=change):
                    self.run_case(change, i)

    def test_reject_invalid_run(self):
        self.run_case(sha=SHA[:-1])
        self.run_case(api="23")
        self.run_case(gradle=124)


if __name__ == "__main__":
    unittest.main()
