#!/bin/bash
# Collects the pictures the tour took on the phone.
#
# This is a file rather than lines inside the workflow because the emulator action runs each line of
# its script as a separate `sh -c`: a variable set on one line is gone on the next, and a `for ... do`
# spread over several lines is cut in half ("Syntax error: end of file unexpected"). Both happened:
# the pull ran as `adb pull "/."` and collected nothing.
#
# The app writes its captures to its own external files folder. `adb pull` reads it where the platform
# allows it; where it does not, run-as reads the same absolute path as the app's own uid, which always
# can. The old step read "files/evidence", the app's *internal* folder, where nothing is ever written,
# so every run kept ten 46-byte stubs.
set -u
EVIDENCE=/sdcard/Android/data/com.shoughi.calendar/files/evidence
OUT=app/build/gate1/evidence
NAMES="01-event-editor 02-month 03-week 04-day 05-year 06-agenda 07-settings 08-google-sync 09-widget-style 10-about"

mkdir -p "$OUT"
echo "the phone's evidence folder:"
adb shell ls -la "$EVIDENCE" || true
adb pull "$EVIDENCE/." "$OUT/" || true
for name in $NAMES; do
  kept="$OUT/$name.png"
  size=$(stat -c%s "$kept" 2>/dev/null || echo 0)
  if [ "$size" -lt 1000 ]; then
    # The tour keeps a second copy in the app's internal files folder, which run-as reads as the
    # app's own uid. It only exists while the app is installed, which is why the gradle task above
    # is told to leave the APKs in place.
    adb exec-out run-as com.shoughi.calendar cat "files/evidence/$name.png" > "$kept" 2>/dev/null || true
  fi
  size=$(stat -c%s "$kept" 2>/dev/null || echo 0)
  if [ "$size" -lt 1000 ]; then
    adb exec-out run-as com.shoughi.calendar cat "$EVIDENCE/$name.png" > "$kept" 2>/dev/null || true
  fi
done
echo "what came home:"
ls -la "$OUT" || true
exit 0
