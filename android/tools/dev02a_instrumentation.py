"""Accept exactly one fresh, successful B09 instrumentation test."""
import argparse
import json
from pathlib import Path
import re
from xml.etree import ElementTree as ET

TEST = "com.kolondam.odooca.field.DisposableOdooReceiptTest"


RECOVERY_TEST = "com.kolondam.odooca.field.OutboxRecoveryFixtureTest"


def extract_status(raw, test, method, marker):
    bundle = {}
    tests = []
    evidence = []
    results = []
    for line in raw.splitlines():
        if line.startswith("INSTRUMENTATION_STATUS: "):
            key, _, value = line.removeprefix("INSTRUMENTATION_STATUS: ").partition("=")
            if key in bundle:
                raise ValueError("duplicate status field")
            bundle[key] = value
        elif line.startswith("INSTRUMENTATION_STATUS_CODE: "):
            code = line.split()[-1]
            if marker in bundle and code == "0" and len(bundle) == 1 and tests == ["1"]:
                evidence.append(json.loads(bundle[marker]))
            elif bundle.get("class") == test and bundle.get("test") == method:
                tests.append(code)
            else:
                raise ValueError("unexpected instrumentation status")
            bundle.clear()
        elif line.startswith(("INSTRUMENTATION_FAILED:", "INSTRUMENTATION_ABORTED:",
                              "INSTRUMENTATION_RESULT: shortMsg=")):
            raise ValueError("instrumentation process failed")
        elif line.startswith("INSTRUMENTATION_CODE: "):
            results.append(line.split()[-1])
    if bundle or tests != ["1", "0"] or results != ["-1"] or len(evidence) != 1:
        raise ValueError("test missing, skipped, failed or duplicated")
    return evidence[0]


def clean_report(report, uuid, phase, receipt_required=True):
    command, receipt = report["request"], report.get("receipt")
    payload = command["payload"]
    line, = payload["lines"]
    if report["phase"] != phase or command["client_uuid"] != uuid or command["type"] != "sales.order.submit":
        raise ValueError("evidence does not match the current invocation")
    for value, pattern in (
        (payload["snapshot_version"], r"odoo-read-v1:[a-f0-9]{64}"),
        (report["user_id"], r"[1-9][0-9]*"), (report["company_id"], r"[1-9][0-9]*"),
        (report["business_date"], r"[0-9]{4}-[0-9]{2}-[0-9]{2}"),
        (payload["outlet_id"], r"[1-9][0-9]*"), (line["product_id"], r"[1-9][0-9]*"),
    ):
        if not re.fullmatch(pattern, value):
            raise ValueError("unexpected evidence value")
    if line["qty"] != "1" or line["uom"] != "carton":
        raise ValueError("unexpected fixture quantity")
    clean_command = {
        "client_uuid": uuid, "type": "sales.order.submit",
        "payload": {"outlet_id": payload["outlet_id"], "snapshot_version": payload["snapshot_version"],
                    "lines": [{"product_id": line["product_id"], "qty": "1", "uom": "carton"}]},
    }
    if command != clean_command:
        raise ValueError("unexpected command fields")
    if receipt_required:
        if (set(receipt) != {"client_uuid", "status", "reference"} or receipt["client_uuid"] != uuid
                or receipt["status"] not in {"accepted", "needs_approval"}
                or not re.fullmatch(r"S[0-9]{1,16}", receipt["reference"])):
            raise ValueError("unexpected receipt")
    elif "receipt" in report:
        raise ValueError("first attempt unexpectedly has a receipt")
    return {
        "phase": phase, "request": clean_command, "receipt": receipt,
        **{key: report[key] for key in ("user_id", "company_id", "business_date")},
    }


def extract(raw, uuid, phase):
    return clean_report(extract_status(raw, TEST, "submitOrReplay", "dev02a_evidence"), uuid, phase)


def extract_recovery(raw, uuid, phase):
    if phase not in {"first", "recover"}:
        raise ValueError("unexpected recovery phase")
    report = extract_status(raw, RECOVERY_TEST, "recoverReceipt", "dev03a_evidence")
    first = phase == "first"
    clean = clean_report(report, uuid, phase, receipt_required=not first)
    expected_state = "QUEUED" if first else clean["receipt"]["status"].upper()
    if (report["client_uuid"] != uuid or report["state"] != expected_state
            or report["attempts"] != (1 if first else 2)
            or not re.fullmatch(r"[0-9a-f]{64}", report["wire_sha256"])):
        raise ValueError("unexpected recovery state")
    return {**clean, **{key: report[key] for key in ("state", "attempts", "wire_sha256")}}


def verify_junit(path, uuid, phase, test=TEST, method="submitOrReplay"):
    suite = ET.parse(path).getroot()
    expected = {"uuid": uuid, "phase": phase, "tests": "1", "failures": "0", "skipped": "0"}
    if suite.tag != "testsuite" or suite.attrib != expected or len(suite) != 1:
        raise ValueError("JUnit report missing, stale or unsuccessful")
    case = suite[0]
    if (case.tag != "testcase" or case.attrib != {"classname": test, "name": method}
            or len(case) or (suite.text or "").strip() or (case.text or "").strip() or (case.tail or "").strip()):
        raise ValueError("JUnit report contains an unexpected test or outcome")
    # Serialize only the validated result, never arbitrary XML comments or processing instructions.
    return ET.tostring(suite, encoding="unicode")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("raw", type=Path)
    parser.add_argument("junit", type=Path)
    parser.add_argument("validated_xml", type=Path)
    parser.add_argument("uuid")
    parser.add_argument("phase", choices=("first", "replay", "recover"))
    parser.add_argument("--recovery", action="store_true")
    args = parser.parse_args()
    try:
        if args.recovery:
            report = extract_recovery(args.raw.read_text(), args.uuid, args.phase)
            xml = verify_junit(args.junit, args.uuid, args.phase, RECOVERY_TEST, "recoverReceipt")
        else:
            if args.phase == "recover":
                raise ValueError("recovery flag is required")
            report = extract(args.raw.read_text(), args.uuid, args.phase)
            xml = verify_junit(args.junit, args.uuid, args.phase)
        args.validated_xml.write_text(xml + "\n")
    except (OSError, KeyError, TypeError, ValueError, ET.ParseError):
        parser.exit(1, "B09 instrumentation missing, invalid or stale\n")
    print(json.dumps(report, sort_keys=True))


if __name__ == "__main__":
    main()
