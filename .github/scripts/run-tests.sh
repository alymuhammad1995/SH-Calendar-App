#!/usr/bin/env bash
# Runs on the emulator once it has booted: install the app, grant what the tests need, run the
# instrumented suite, and pull the captures back. The notification grant has to happen after the
# install on API 33+, or the reminder tests fail with "the reminder notification was not posted".
set -uo pipefail

# 320dp wide at 2x density: the layout the phone gets, with crisp enough pixels to judge the type.
# API 24's emulator cannot hand back a screenshot once the display has been resized, so there it
# keeps its native framebuffer.
if [ "${API_LEVEL:-0}" -ge 26 ]; then
  adb shell wm size 640x1280 || true
  adb shell wm density 320 || true
  adb shell settings put system font_scale 1.0 || true
  sleep 2
fi

timeout 180 ./gradlew :app:installDebug

adb shell pm grant com.shoughi.calendar android.permission.POST_NOTIFICATIONS || true
adb shell pm grant com.shoughi.calendar android.permission.WRITE_EXTERNAL_STORAGE || true
adb shell pm grant com.shoughi.calendar android.permission.SCHEDULE_EXACT_ALARM || true

timeout 900 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true --stacktrace
rc=$?

mkdir -p shard-screenshots
# The channel's own importance, straight from the device, and a capture of the system settings page.
adb shell dumpsys notification --noredact | grep -A4 "event_reminders" | head -40 || true
if [ "${API_LEVEL:-0}" -ge 26 ]; then
  adb shell am start -a android.settings.CHANNEL_NOTIFICATION_SETTINGS \
    -e android.provider.extra.APP_PACKAGE com.shoughi.calendar \
    -e android.provider.extra.CHANNEL_ID event_reminders || true
  sleep 4
  adb exec-out screencap -p > shard-screenshots/channel-settings.png || true
fi

timeout 60 adb pull /sdcard/Android/data/com.shoughi.calendar/files/evidence shard-screenshots || true

# The same theme test again with the emulator in night mode. The app follows the system theme, so a
# fresh process started in night mode is what a phone in dark mode actually gets; forcing the mode
# inside a running test caught the blank activity that replaces the app while it is recreated.
adb shell cmd uimode night yes || true
sleep 3
timeout 240 adb shell am instrument -w \
  -e nightTheme true \
  -e class com.shoughi.calendar.YearAndAgendaInstrumentedTest#everyScreenFollowsTheSystemTheme \
  com.shoughi.calendar.test/androidx.test.runner.AndroidJUnitRunner || true
mkdir -p shard-screenshots-night
timeout 60 adb pull /sdcard/Android/data/com.shoughi.calendar/files/evidence shard-screenshots-night || true
adb shell cmd uimode night no || true

ls -l shard-screenshots shard-screenshots-night || true
exit $rc
