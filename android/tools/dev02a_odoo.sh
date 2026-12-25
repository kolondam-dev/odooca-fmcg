#!/usr/bin/env bash
set -euo pipefail
paths=$(/opt/deploy/addons_path.sh)
db=${FMCG_STAGING_DATABASE:?}
[[ "$db" =~ ^fmcg_staging_[a-f0-9]+$ && "$FMCG_STAGING_DISPOSABLE" == YES ]]
opts=(-d "$db" --db_host fixture-pg -r odoo -w "$DEV02A_DB_PASSWORD" \
    --addons-path "/tmp/addons${paths#/opt/id-addons}" --data-dir /tmp/b09-filestore)
if [[ ${1:-} == audit ]]; then
    exec odoo shell "${opts[@]}" --no-http < /tmp/scripts/ops/verify_mobile_dev02a_receipt.py
fi
# Only the archived addon copy in the disposable container gets a fixture business clock.
if [[ -n ${DEV03A_FIXTURE_DATE:-} ]]; then
    python3 - "$DEV03A_FIXTURE_DATE" <<'PYDATE'
from datetime import date
from pathlib import Path
import sys

value = sys.argv[1]
day = date.fromisoformat(value)
if day.isoformat() != value:
    sys.exit("expected ISO fixture business date")
path = Path("/tmp/addons/id_base/models/business_day.py")
with path.open("a") as copy:
    copy.write(f"\n\n# DEV-03A disposable fixture clock\ndef business_date():\n"
               f"    return datetime.fromisoformat({value!r}).date()\n")
print(f"B09_BUSINESS_DATE={value}")
PYDATE
fi
odoo "${opts[@]}" --no-http --without-demo=true -i id_mobile_api,id_approval --stop-after-init
odoo shell "${opts[@]}" --no-http <<'PY'
import os
from pathlib import Path

ttl = os.environ.get("DEV02B_IDLE_SECONDS")
if ttl is not None:
    if not ttl.isascii() or not ttl.isdigit() or not 15 <= int(ttl) <= 600:
        raise ValueError("invalid disposable session TTL")
    env["ir.config_parameter"].sudo().set_param("sessions.max_inactivity_seconds", ttl)
    print(f"B09_SESSION_IDLE_SECONDS={ttl}")
env.ref("base.IDR").active = True
path = Path("/tmp/scripts/ops/provision_mobile_staging.py")
exec(compile(path.read_text(), str(path), "exec"))
for name in ("id_base", "id_mobile_api", "id_approval"):
    module = env["ir.module.module"].search([("name", "=", name), ("state", "=", "installed")])
    print(f"B09_ADDON {name}={module.latest_version}")
PY
exec odoo "${opts[@]}" --proxy-mode --db-filter "^$db$" --no-database-list --http-port 8069
