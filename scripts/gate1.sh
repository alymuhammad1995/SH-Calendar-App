#!/usr/bin/env bash
# Gate 1: prove this build installs beside the legacy app on a phone that already has it, and that
# the legacy app is untouched afterwards. Run it with one device attached.
#
#   scripts/gate1.sh            # uses the connected device
#   scripts/gate1.sh <serial>   # uses one device when several are attached
#
# It builds nothing that is published: the APKs it makes are a debug install and the test APK.
set -euo pipefail

LEGACY=com.aly.hijricalendar
NEW=com.shoughi.calendar
SERIAL="${1:-}"
ADB=(adb)
if [ -n "$SERIAL" ]; then ADB=(adb -s "$SERIAL"); fi

say() { printf '%s\n' "$*"; }
fail() { printf 'GATE 1 FAILED: %s\n' "$*" >&2; exit 1; }

command -v adb >/dev/null || fail "adb is not on PATH"
"${ADB[@]}" get-state >/dev/null 2>&1 || fail "no device is attached"
say "device: $("${ADB[@]}" shell getprop ro.product.model | tr -d '\r') (Android $("${ADB[@]}" shell getprop ro.build.version.release | tr -d '\r'))"

say "building the install and the test APKs"
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest >/dev/null

say "1. the legacy app has to be on the phone before this gate means anything"
"${ADB[@]}" shell pm list packages | tr -d '\r' | grep -qx "package:$LEGACY" \
  || fail "$LEGACY is not installed: install the legacy app first, then run this again"

say "2. the new app installs beside it"
"${ADB[@]}" install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null
"${ADB[@]}" shell pm list packages | tr -d '\r' | grep -qx "package:$NEW" || fail "$NEW did not install"

say "3. both are there at once"
"${ADB[@]}" shell pm list packages | tr -d '\r' | grep -qx "package:$LEGACY" \
  || fail "installing the new app removed the legacy app"

say "4. the legacy app still launches"
"${ADB[@]}" shell monkey -p "$LEGACY" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 \
  || fail "the legacy app no longer launches"

say "5. the new app launches"
"${ADB[@]}" shell monkey -p "$NEW" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 \
  || fail "the new app does not launch"

say "6. the instrumented suite, on the phone"
./gradlew :app:connectedDebugAndroidTest

say "GATE 1 PASSED: both apps installed side by side, both launched, the suite ran on the phone."
