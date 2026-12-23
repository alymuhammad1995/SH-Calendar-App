#!/usr/bin/env bash
# The month display settings on a phone-sized screen, with the real tap the small profile cannot make.
# The 320dp profile forces a resize; this one keeps the device's own screen, which is close to his.
set -uo pipefail

if [ "${SCREEN_SIZE:-small}" = "phone" ]; then
  # The profile's own resolution and density: around 393 by 851dp, which is a normal phone.
  adb shell wm size reset || true
  adb shell wm density reset || true
fi
adb shell settings put system font_scale 1.0 || true

timeout 180 ./gradlew :app:installDebug

adb shell pm grant com.shoughi.calendar android.permission.POST_NOTIFICATIONS || true

echo "=== screen ==="
adb shell wm size
adb shell wm density

# A real tap on a settings row, at phone width and with the type at its normal size.
timeout 420 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true \
  -Pandroid.testInstrumentationRunnerArguments.class=com.shoughi.calendar.MonthDensityInstrumentedTest \
  -Pandroid.testInstrumentationRunnerArguments.realTap=true --stacktrace
normal=$?

# And again with the type at 1.5x, which is what a person who needs larger text sees: now the
# settings sheet has to scroll, and the row being tapped is one the sheet has scrolled to.
adb shell settings put system font_scale 1.5 || true
sleep 3
timeout 420 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true \
  -Pandroid.testInstrumentationRunnerArguments.class=com.shoughi.calendar.MonthDensityInstrumentedTest \
  -Pandroid.testInstrumentationRunnerArguments.realTap=true --stacktrace
large=$?
adb shell settings put system font_scale 1.0 || true

mkdir -p shard-screenshots
timeout 60 adb pull /sdcard/Android/data/com.shoughi.calendar/files/evidence shard-screenshots || true

if [ "$normal" -ne 0 ] || [ "$large" -ne 0 ]; then
  exit 1
fi
exit 0
