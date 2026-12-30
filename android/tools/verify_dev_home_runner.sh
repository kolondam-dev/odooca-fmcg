#!/usr/bin/env bash
set -euo pipefail
umask 077
runner_parent=29b426608bff2ffc9cde865fc03c27f0ff15224c
base=d7c2415c090287e27af98ff24805fb8ff0ede8cd
runner=android/tools/verify_dev_home_runner.sh
inherited=(.github/workflows/android.yml android/tools/dev_home_tls.py
    android/app/src/androidTest/kotlin/com/kolondam/odooca/field/HomeFlowTest.kt)
edited=(tests/test_android_ci.py docs/HANDOFF.md agent-log/codex.log)
files=("${inherited[@]}" "$runner" "${edited[@]}")
# Bind the four reviewed edits, normalizing only the digest field itself.
reviewed=a9b4e5b62bdec9b6d0c794d00f6199caec4747601678ec90fc8dbf8b9841d669

attest() (
    cd "$(git rev-parse --show-toplevel)"
    local sha paths status file mode blob digest tree
    sha=$(git rev-parse HEAD)
    [[ "${HOME_EXPECTED_SHA:?}" =~ ^[a-f0-9]{40}$ ]]
    [[ "$HOME_EXPECTED_SHA" == "$sha" && "${WORKFLOW_SHA:?}" == "$sha" && "${GITHUB_SHA:?}" == "$sha" ]]
    [[ "$(git show -s --format=%P HEAD)" == "$runner_parent $base" ]]
    status=$(git status --porcelain --untracked-files=all)
    [[ -z "$status" ]]
    paths=$(git diff --name-only --no-renames "$base" HEAD)
    [[ "$paths" == "$(printf '%s\n' "${files[@]}" | LC_ALL=C sort)" ]]
    git diff --quiet "$runner_parent" HEAD -- "${inherited[@]}"
    for file in "${files[@]}"; do
        [[ -f "$file" && ! -L "$file" && "$(realpath "$file")" == "$PWD/$file" ]]
        mode=100644
        if [[ "$file" == "$runner" ]]; then
            mode=100755
            [[ -x "$file" ]]
        else
            [[ ! -x "$file" ]]
        fi
        [[ "$(git ls-tree HEAD -- "$file")" == "$mode blob "* ]]
        blob=$(git hash-object --no-filters "$file")
        [[ "$blob" == "$(git rev-parse "HEAD:$file")" ]]
    done
    digest=$({
        sed -E 's/^reviewed=[a-f0-9]{64}$/reviewed=/' "$runner" | sha256sum
        sha256sum "${edited[@]}"
    } | sha256sum)
    [[ "$digest" == "$reviewed  -" ]]
    tree=$(git rev-parse HEAD^{tree})
    printf 'sha=%s parent1=%s parent2=%s tree=%s\n' "$sha" "$runner_parent" "$base" "$tree"
)

attest
if [[ $# == 1 && $1 == --attest ]]; then exit 0; fi
[[ $# == 2 && "$1" == 35 ]]
api=$1
mkdir -p "$2"
evidence=$(realpath "$2")
[[ -z "$(ls -A "$evidence")" ]] || { echo "Home requires a fresh evidence directory" >&2; exit 2; }
cd "$(git rev-parse --show-toplevel)"
scratch=$(mktemp -d)
metadata=$evidence/run.tsv
phase=initialization
backend_started=false
backend_tls=
emulator_pid=
reverse=false
head=$(git rev-parse HEAD)
export DEV02A_UUID FMCG_STAGING_DATABASE FMCG_STAGING_DISPOSABLE=YES ANDROID_SERIAL=emulator-5556
DEV02A_UUID=$(python3 -c 'from uuid import uuid4; print(uuid4())')
run="odooca-home-$DEV02A_UUID"
label="org.odooca.home=$run"
FMCG_STAGING_DATABASE="fmcg_staging_${DEV02A_UUID//-/}"
sdk=${ANDROID_SDK_ROOT:-}
adb=$sdk/platform-tools/adb
emulator=$sdk/emulator/emulator

source android/tools/dev02a_cleanup.sh
# Reuse the disposable backend only with the Home gateway. No receipt endpoint.
helper=android/tools/dev02a_backend.sh

cleanup() {
    local result=$? failed=0 resource
    trap - EXIT
    trap '' INT TERM
    local report=$evidence/cleanup.tsv
    printf 'resource\tstatus\tdetail\n' > "$report" || failed=1
    cleanup_emulator >> "$report" || failed=1
    if [[ "$backend_started" == true ]]; then
        backend_cleanup >> "$report" || failed=1
    else
        for resource in gateway_process gateway_listener docker_containers docker_volumes docker_networks; do
            cleanup_record "$resource" not_started - >> "$report" || failed=1
        done
    fi
    if rm -rf -- "$scratch" && [[ ! -e "$scratch" && ! -L "$scratch" ]]; then
        cleanup_record temporary_directory removed - >> "$report" || failed=1
    else
        cleanup_record temporary_directory remaining - >> "$report" || true
        failed=1
    fi
    [[ -s "$report" && "$(wc -l < "$report")" == 10 ]] || failed=1
    if (( failed )); then
        printf 'cleanup=failed\nresult=failed phase=%s\n' "$phase" > "$evidence/result.txt"
        exit 1
    fi
    printf 'cleanup=passed\n' > "$evidence/result.txt"
    if (( result )); then
        printf 'result=failed phase=%s exit=%s\n' "$phase" "$result" >> "$evidence/result.txt"
        cat "$evidence/result.txt"
        exit "$result"
    fi
    printf 'result=passed\n' >> "$evidence/result.txt"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

printf 'sha=%s\ntarget_api=%s\ntarget_abi=x86_64\nfixture=home02\n' \
    "$head" "$api" > "$metadata"
phase=preflight
printf 'parent1=%s\nparent2=%s\ntree=%s\nworkflow_sha=%s\n' \
    "$runner_parent" "$base" "$(git rev-parse HEAD^{tree})" "$WORKFLOW_SHA" >> "$metadata"
sha256sum "${files[@]}" > "$evidence/source.sha256"
[[ $(grep -Fc 'python3 android/tools/dev02a_tls.py ' "$helper") == 1 ]]
sed 's|python3 android/tools/dev02a_tls.py |python3 android/tools/dev_home_tls.py |' "$helper" > "$scratch/backend.sh"
source "$scratch/backend.sh"
export PYTHONDONTWRITEBYTECODE=1
unset DEV02B_IDLE_SECONDS
phase=kvm
test "$(uname -m)" = x86_64
[[ -r /dev/kvm && -w /dev/kvm ]]
"$emulator" -accel-check > "$scratch/kvm.log" 2>&1
grep -qi 'KVM.*usable' "$scratch/kvm.log"

phase=prerequisites
[[ -n "$sdk" && -x "$adb" && -x "$sdk/cmdline-tools/19.0/bin/avdmanager" ]]
[[ $(docker context inspect --format '{{.Endpoints.docker.Host}}') == unix://* ]]
[[ -z ${DOCKER_HOST:-} || $DOCKER_HOST == unix://* ]]
docker info >/dev/null
day=$(TZ=Asia/Makassar date +%F)
phase=fixture_day
[[ "$(TZ=Asia/Makassar date +%u)" != 7 ]]
printf 'business_date_hint=%s\n' "$day" >> "$metadata"

phase=tls_certificate
res=$scratch/res
backend_certificate
b09_android_resources "$res" "$scratch/ca.pem"

sed -i 's/<domain>/<domain includeSubdomains="false">/' "$res/xml/network_security_config.xml"
grep -Fq '<domain includeSubdomains="false">127.0.0.1</domain>' "$res/xml/network_security_config.xml"
phase=build
(
    cd android
    timeout 15m ./gradlew --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest \
        -Podooca.baseUrl=https://127.0.0.1:18443 "-Podooca.database=$FMCG_STAGING_DATABASE" \
        "-Podooca.b09Resources=$res"
) > "$scratch/build.log" 2>&1
app=android/app/build/outputs/apk/debug/app-debug.apk
tests=android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
sha256sum "$app" "$tests" > "$evidence/apk.sha256"

phase=backend
backend_started=true
backend_start "$DEV02A_UUID" "$scratch/events" > "$scratch/backend.log" 2>&1

phase=emulator
export ANDROID_AVD_HOME="$scratch/avd"
mkdir -p "$ANDROID_AVD_HOME"
image="system-images;android-$api;google_apis;x86_64"
revision=$(awk -F= '/^Pkg.Revision[[:space:]]*=/ {gsub(/[[:space:]\r]/, "", $2); print $2; exit}' \
    "$sdk/system-images/android-$api/google_apis/x86_64/source.properties")
[[ "$api:$revision" == 35:9 ]]
printf 'image=%s\nimage_revision=%s\n' "$image" "$revision" >> "$metadata"
timeout 15 "$adb" start-server > "$scratch/adb.log" 2>&1
timeout 10 "$adb" devices > "$scratch/devices"
if grep -q "^$ANDROID_SERIAL[[:space:]]" "$scratch/devices"; then exit 1; fi
printf 'no\n' | "$sdk/cmdline-tools/19.0/bin/avdmanager" create avd --name odooca-home --package "$image" \
    --device pixel_2 > "$scratch/avd.log" 2>&1
"$emulator" -avd odooca-home -port 5556 -no-window -no-audio -no-boot-anim -no-snapshot -accel on \
    -gpu swiftshader_indirect > "$scratch/emulator.log" 2>&1 &
emulator_pid=$!
deadline=$((SECONDS + 300))
until [[ "$(timeout 5 "$adb" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; do
    kill -0 "$emulator_pid" && (( SECONDS < deadline )) || exit 1
    sleep 3
done
[[ "$(timeout 10 "$adb" shell getprop ro.build.version.sdk | tr -d '\r')" == "$api" ]]
[[ "$(timeout 10 "$adb" shell getprop ro.product.cpu.abi | tr -d '\r')" == x86_64 ]]
printf 'observed_api=35\nobserved_abi=x86_64\n' >> "$metadata"
timeout 15 "$adb" reverse --no-rebind tcp:18443 tcp:18443 > "$scratch/adb.log" 2>&1
reverse=true
for apk in "$app" "$tests"; do
    timeout 60 "$adb" install "$apk" > "$scratch/install.log" 2>&1
    grep -Fxq Success "$scratch/install.log"
done

# The isolated shell checks the exact fixture ownership before exposing numeric IDs.
audit() {
    [[ $(TZ=Asia/Makassar date +%F) == "$day" ]]
    timeout 90 docker exec -i "$backend_odoo" bash -ec '
        paths=$(/opt/deploy/addons_path.sh)
        exec odoo shell -d "$FMCG_STAGING_DATABASE" --db_host fixture-pg -r odoo -w "$DEV02A_DB_PASSWORD" \
            --addons-path "/tmp/addons${paths#/opt/id-addons}" --data-dir /tmp/b09-filestore --no-http
    ' > "$scratch/audit" 2>&1 <<'PY'
import os
from odoo.addons.id_mobile_api.models.mobile_workday import business_date

def inspect():
    if env.cr.dbname != os.environ["FMCG_STAGING_DATABASE"] or os.environ["FMCG_STAGING_DISPOSABLE"] != "YES":
        raise ValueError()
    day = business_date()
    ids = []
    for i in (1, 2):
        user = env.ref(f"id_mobile_api_staging.user_{i}")
        outlet = env.ref(f"id_mobile_api_staging.outlet_{i}")
        a = env["id.mobile.workday"].search([("business_date", "=", day), ("user_id", "=", user.id)])
        if (not user.active or user.login != f"staging.capture.{i}" or len(a) != 1 or not a.active
                or a.company_id != user.company_id or a.outlet_ids != outlet
                or a.product_ids != env.ref("id_mobile_api_staging.product") or not a.product_ids.active):
            raise ValueError()
        ids.extend((user.id, outlet.id))
    ledger = env["id.mobile.command"].with_context(active_test=False)
    counts = [env["sale.order"].with_context(active_test=False).search_count([]),
              ledger.search_count([("command_type", "=like", "sales.visit.%")]), ledger.search_count([])]
    if any(counts):
        raise ValueError()
    print("HOME", day.isoformat(), *ids, *counts)
inspect()
PY
    grep -E "^HOME $day( [1-9][0-9]*){4} 0 0 0$" "$scratch/audit" > "$scratch/$1"
    [[ $(wc -l < "$scratch/$1") == 1 ]]
    printf '%s day=%s orders=0 visits=0 commands=0\n' "$1" "$day" >> "$evidence/audit.txt"
}

pkg=com.kolondam.odooca.field
invoke() {
    local step=$1 slot=$2 actor=$3 owner=$4 outlet=$5 password=$6
    [[ $password =~ ^[a-f0-9]{48}$ || $password == unused ]]
    local junit="files/b09-$DEV02A_UUID-$slot.xml"
    timeout 10 "$adb" shell run-as "$pkg" rm -f "$junit"
    printf '%s\n' "am instrument -w -r -e class $pkg.HomeFlowTest -e listener $pkg.B09XmlListener \
        -e phase $slot -e uuid $DEV02A_UUID -e runner home02 -e devHome01 true -e coldOffline true \
        -e actor $actor -e owner $owner -e outletId $outlet -e businessDate $day -e db $FMCG_STAGING_DATABASE \
        -e fixturePassword $password $pkg.test/androidx.test.runner.AndroidJUnitRunner" \
        | timeout 150 "$adb" shell > "$scratch/raw" 2>&1
    timeout 10 "$adb" exec-out run-as "$pkg" cat "$junit" > "$scratch/junit.xml"
    python3 android/tools/dev_home_tls.py verify "$scratch" "$DEV02A_UUID" "$slot" "$step" \
        > "$evidence/$step.xml" 2>"$scratch/check"
}

phase=before
audit before
read -r _ _ owner_a outlet_a owner_b outlet_b _ < "$scratch/before"
[[ $owner_a != "$owner_b" && $outlet_a != "$outlet_b" ]]
phase=cold
invoke cold first 1 "$owner_a" "$outlet_a" "$FMCG_STAGING_PASSWORD_1"
phase=force_stop
timeout 10 "$adb" shell am force-stop "$pkg"
timeout 10 "$adb" shell "if pidof $pkg; then exit 1; fi"
timeout 10 "$adb" exec-out run-as "$pkg" cat files/home-fetch-ms | grep -Eq '^[0-9]{13}$'
echo 'force_stop=confirmed data_marker=retained' >> "$metadata"
phase=restored
invoke restored replay 1 "$owner_a" "$outlet_a" unused
phase=other_owner
invoke other first 2 "$owner_b" "$outlet_b" "$FMCG_STAGING_PASSWORD_2"
phase=after
audit after
cmp "$scratch/before" "$scratch/after"
cp "$scratch/events" "$evidence/events.txt"
phase=complete
