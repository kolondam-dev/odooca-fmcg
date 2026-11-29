"""Join APK recovery evidence with the HTTPS fault and disposable Odoo audits."""
import argparse
import json
from pathlib import Path
import re

from verify_dev02a_apk import require, verify


def checkpoint(first, before, after):
    require(first["receipt"] is None and first["attempts"] == 1 and first["state"] == "QUEUED",
            "first attempt did not lose its receipt")
    ledger, = after["ledger"]
    receipt = {key: ledger[key] for key in ("client_uuid", "status", "reference")}
    # Use Odoo's receipt for the pre-retry audit. The actual APK receipt is checked only after recovery.
    committed = {**first, "receipt": receipt}
    verify(committed, {**committed, "phase": "replay"}, before, after, after)
    return committed


def verify_wire(gateway_log, wire_sha, attempts):
    events = [line for line in gateway_log.splitlines()
              if line.startswith(("command_http=", "command_receipt_truncated="))]
    require(re.fullmatch(r"[a-f0-9]{64}", wire_sha), "invalid APK wire hash")
    event = f"command_http=200 wire_sha256={wire_sha}"
    expected = [event, "command_receipt_truncated=1"] + [event] * (attempts - 1)
    require(events == expected, "HTTPS command count, fault sequence or wire bytes did not match")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("scratch", type=Path)
    parser.add_argument("mode", choices=("force-stop", "reboot"))
    parser.add_argument("stage", choices=("before-retry", "final"))
    args = parser.parse_args()

    def load(name):
        return json.loads((args.scratch / f"{name}.json").read_text())

    try:
        first, before, after = map(load, ("first", "before", "after"))
        committed = checkpoint(first, before, after)
        gateway = (args.scratch / "tls.log").read_text()
        if args.stage == "before-retry":
            verify_wire(gateway, first["wire_sha256"], 1)
            report = {"result": "passed", "client_uuid": first["request"]["client_uuid"],
                      "ledger_count": 1, "sale_order_count": 1, "gateway_posts": 1}
        else:
            recover = load("recover")
            require(recover["phase"] == "recover" and recover["attempts"] == 2
                    and recover["wire_sha256"] == first["wire_sha256"], "APK recovery changed the saved attempt")
            verify_wire(gateway, first["wire_sha256"], 2)
            report = verify(committed, {**recover, "phase": "replay"}, before, after, load("after_replay"))
            report["gateway_posts"] = 2
        print(json.dumps({**report, "mode": args.mode, "stage": args.stage}, sort_keys=True))
    except (OSError, KeyError, TypeError, ValueError, IndexError):
        parser.exit(1, f"DEV-03A evidence failed at {args.stage}\n")


if __name__ == "__main__":
    main()
