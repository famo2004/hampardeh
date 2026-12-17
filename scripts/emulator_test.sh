#!/usr/bin/env bash
# Runs the Compose UI test on the booted emulator, collects screenshots and logs.
set +e
mkdir -p shots
adb logcat -c
gradle :app:connectedDebugAndroidTest --stacktrace > shots/test_output.txt 2>&1
TEST_EXIT=$?
tail -80 shots/test_output.txt
adb logcat -d -t 2500 > shots/logcat.txt
adb shell ls /sdcard/Android/data/com.famo2004.hampardeh/files/ > shots/files.txt 2>&1
for f in $(adb shell ls /sdcard/Android/data/com.famo2004.hampardeh/files/ 2>/dev/null | tr -d '\r'); do
  adb pull "/sdcard/Android/data/com.famo2004.hampardeh/files/$f" "shots/$f"
done
if [ "$TEST_EXIT" != "0" ]; then
  adb exec-out screencap -p > shots/99_failure_screen.png
fi
exit $TEST_EXIT
