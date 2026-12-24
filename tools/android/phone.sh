#!/usr/bin/env bash
# Runs on a booted emulator: the instrumented tests with the debug build, then the APK that
# people install, driven from outside. Results go to phone/.
set -u
pkg=com.themuhammad.dinlipi
mkdir -p phone
adb shell settings put secure show_ime_with_hard_keyboard 0
# A slow emulator reports its own launcher as not responding; that dialog would take the touches.
adb shell settings put global hide_error_dialogs 1
# The system Autofill service parcels the whole book-length editor text on each test InputConnection
# commit and throws TransactionTooLargeException (~246 KB). These tests verify the app itself, not
# the emulator's Autofill service, so disable that service for the instrumented run.
adb shell settings put secure autofill_service '' 2>/dev/null || true
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
sleep 15
adb logcat -c
adb install -r -g apks/debug.apk && adb install -r -g apks/androidTest.apk || exit 1
timeout 1500 adb shell am instrument -w -e class $pkg.PhoneTest $pkg.test/androidx.test.runner.AndroidJUnitRunner | tee phone/instrument.txt
adb pull /sdcard/Android/data/$pkg/files/shots phone/ >/dev/null 2>&1
adb logcat -d | grep -E "Pressed [0-9]+ buttons|unlock took|typing in a|FATAL EXCEPTION" -A 12 | cut -c1-600 | head -60
adb uninstall $pkg.test >/dev/null; adb uninstall $pkg >/dev/null
tests=0; grep -q "^OK (" phone/instrument.txt && tests=1
python3 tools/android/release_smoke.py "$(ls apks/dinlipi-*.apk | head -1)" phone; smoke=$?
[ "$tests" = 1 ] && [ "$smoke" = 0 ]
