"""Export only current, uniquely identified Login instrumentation evidence."""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.kolondam.odooca.field."
REQUIRED = (
    (PACKAGE + "InitialFlowTest", "loginValidationResumeNavigationAndLocationDenial"),
    (PACKAGE + "LoginVisualTest", "layoutAndErrorAcrossWidthsAndScales"),
    (PACKAGE + "LoginVisualTest", "editableMaskedFocusAndSubmitGates"),
)


def main(results: Path, report: Path, started_ns: int, api: str, sha: str, gradle_exit: int) -> int:
    if api not in {"24", "35"} or not re.fullmatch("[0-9a-f]{40}", sha) or started_ns <= 0:
        raise ValueError("Invalid run metadata")
    outcomes = {}
    for xml in sorted(results.rglob("TEST-*.xml")):
        if xml.is_symlink() or xml.stat().st_mtime_ns < started_ns:
            raise ValueError("Stale or linked result")
        for case in ET.parse(xml).iter("testcase"):
            key = (case.get("classname"), case.get("name"))
            if key not in REQUIRED:
                continue
            outcome = "PASS"
            if case.find("skipped") is not None:
                outcome = "SKIPPED"
            if case.find("failure") is not None or case.find("error") is not None:
                outcome = "FAIL"
            if case.get("status", "run") not in {"run", "passed"} or case.get("disabled", "false") != "false":
                outcome = "FAIL"
            duration = case.get("time", "")
            if not re.fullmatch(r"[0-9]+(\.[0-9]+)?", duration):
                duration = ""
            outcomes[key] = ("DUPLICATE" if key in outcomes else outcome, duration)

    suite = ET.Element("testsuite", name="Login", api=api, checkout_sha=sha, tests=str(len(REQUIRED)),
                       failures="0", errors="0", skipped="0")
    with report.open("x", encoding="utf-8") as dest:
        dest.write("test\tresult\tseconds\n")
        for cls, method in REQUIRED:
            outcome, duration = outcomes.get((cls, method), ("NOT_RUN", ""))
            dest.write(f"{cls}.{method}\t{outcome}\t{duration}\n")
            if outcome == "PASS":
                case = ET.SubElement(suite, "testcase", classname=cls, name=method)
                if duration:
                    case.set("time", duration)
    if gradle_exit or len(suite) != len(REQUIRED):
        return 1
    with report.with_name(f"instrumentation-api{api}.xml").open("xb") as dest:
        ET.ElementTree(suite).write(dest, encoding="utf-8", xml_declaration=True)
    return 0


if __name__ == "__main__":
    sys.exit(main(Path(sys.argv[1]), Path(sys.argv[2]), int(sys.argv[3]), sys.argv[4], sys.argv[5], int(sys.argv[6])))
