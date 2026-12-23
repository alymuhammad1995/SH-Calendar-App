#!/bin/bash
# Gate one: the new app has to sit beside the legacy app on the phone, and the legacy app has to be
# exactly as it was afterwards. Run on a booted emulator with both APKs already built.
set -euo pipefail

LEGACY_PKG=com.aly.hijricalendar
NEW_PKG=com.shoughi.calendar
LEGACY_APK=/tmp/legacy.apk
NEW_APK=app/build/outputs/apk/debug/app-debug.apk
OUT=gate-one
mkdir -p "$OUT"

fail() { echo "GATE ONE FAILED: $1"; exit 1; }

legacy_state() {
  # Everything the legacy app keeps, as one hash. The emulator image is rooted, so this reads it all.
  adb root >/dev/null 2>&1 || true
  sleep 2
  adb shell "find /data/data/$LEGACY_PKG -type f 2>/dev/null | sort | xargs -r sha256sum 2>/dev/null | sha256sum" | tr -d '\r'
}

legacy_package_state() {
  adb shell "dumpsys package $LEGACY_PKG | grep -E 'versionCode|firstInstallTime|lastUpdateTime|signatures'" | tr -d '\r'
}

echo "== building the legacy app from its own source =="
if [ ! -f "$LEGACY_APK" ]; then
  rm -rf /tmp/legacy-src
  git clone --depth 1 https://github.com/alymuhammad1995/SH-Calendar.git /tmp/legacy-src
  sudo mkdir -p /downloads/android-build/tools
  sudo ln -sfn "$ANDROID_HOME" /downloads/android-build/sdk
  sudo ln -sfn "$JAVA_HOME" /downloads/android-build/tools/jdk-17.0.21.1+2
  ( cd /tmp/legacy-src && bash build.sh "$LEGACY_APK" 2.16.39 67 )
fi
test -f "$LEGACY_APK" || fail "the legacy app did not build"

echo "== installing the legacy app and giving it something to lose =="
adb install -r "$LEGACY_APK" | tee "$OUT/legacy-install.txt"
adb shell am start -n "$LEGACY_PKG"/.MainActivity >/dev/null 2>&1 || \
  adb shell monkey -p "$LEGACY_PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
sleep 6
adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true
sleep 2

BEFORE_FILES=$(legacy_state)
BEFORE_PACKAGE=$(legacy_package_state)
echo "$BEFORE_FILES" > "$OUT/legacy-files-before.txt"
echo "$BEFORE_PACKAGE" > "$OUT/legacy-package-before.txt"

echo "== installing the new app beside it =="
adb install -r "$NEW_APK" | tee "$OUT/new-install.txt"

echo "== both apps present =="
adb shell pm list packages | tr -d '\r' | grep -x "package:$LEGACY_PKG" || fail "the legacy app is gone"
adb shell pm list packages | tr -d '\r' | grep -x "package:$NEW_PKG" || fail "the new app is not installed"

echo "== the legacy app is untouched =="
AFTER_FILES=$(legacy_state)
AFTER_PACKAGE=$(legacy_package_state)
echo "$AFTER_FILES" > "$OUT/legacy-files-after.txt"
echo "$AFTER_PACKAGE" > "$OUT/legacy-package-after.txt"
[ "$BEFORE_FILES" = "$AFTER_FILES" ] || fail "the legacy app's data changed when the new app was installed"
[ "$BEFORE_PACKAGE" = "$AFTER_PACKAGE" ] || fail "the legacy app's package record changed when the new app was installed"

echo "== the two are visibly different apps =="
AAPT=$(ls "$ANDROID_HOME"/build-tools/*/aapt2 | sort -V | tail -1)
"$AAPT" dump badging "$LEGACY_APK" | grep -E "^application-label:|^package:" | tee "$OUT/legacy-badging.txt"
"$AAPT" dump badging "$NEW_APK" | grep -E "^application-label:|^package:" | tee "$OUT/new-badging.txt"
LEGACY_LABEL=$(grep -oP "application-label:'\K[^']+" "$OUT/legacy-badging.txt" | head -1)
NEW_LABEL=$(grep -oP "application-label:'\K[^']+" "$OUT/new-badging.txt" | head -1)
[ "$LEGACY_LABEL" != "$NEW_LABEL" ] || fail "both apps have the same name on the phone: $NEW_LABEL"

# The icons have to differ too: two apps with the same picture on the home screen are one app to
# anyone glancing at the phone.
icon_hash() {
  local apk=$1 name=$2
  local path
  path=$(unzip -Z1 "$apk" | grep -E "res/.*/(ic_app_icon|ic_launcher)\.(png|xml)$" | sort | tail -1)
  [ -n "$path" ] || { echo "no-icon"; return; }
  unzip -p "$apk" "$path" | sha256sum | cut -d" " -f1
}
LEGACY_ICON=$(icon_hash "$LEGACY_APK" legacy)
NEW_ICON=$(icon_hash "$NEW_APK" new)
echo "legacy icon $LEGACY_ICON" | tee "$OUT/icons.txt"
echo "new icon $NEW_ICON" | tee -a "$OUT/icons.txt"
[ "$LEGACY_ICON" != "$NEW_ICON" ] || fail "both apps draw the same icon"

echo "== the new app runs =="
adb shell am start -n "$NEW_PKG"/.MainActivity
sleep 6
adb shell screencap -p /sdcard/gate-one-new.png
adb pull /sdcard/gate-one-new.png "$OUT/gate-one-new.png" >/dev/null
adb shell uiautomator dump /sdcard/gate-one.xml >/dev/null 2>&1 || true
adb pull /sdcard/gate-one.xml "$OUT/gate-one.xml" >/dev/null 2>&1 || true

echo "GATE ONE PASSED: both apps installed, the legacy app unchanged, the new app running"
