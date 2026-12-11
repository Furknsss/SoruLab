#!/usr/bin/env bash
set -euo pipefail
mkdir -p qa-output
pkg=com.aistudio.sorulab.ykslab
trap 'adb logcat -d > qa-output/logcat.txt || true; adb exec-out screencap -p > qa-output/final.png || true' EXIT
adb shell svc wifi disable
adb shell svc data disable
adb shell settings put global airplane_mode_on 1
adb shell am broadcast -a android.intent.action.AIRPLANE_MODE --ez state true
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1
sleep 15
adb shell pidof "$pkg"
adb exec-out screencap -p > qa-output/launch.png
adb shell dumpsys activity activities > qa-output/activities.txt
grep -E "(mResumedActivity|topResumedActivity).*com.aistudio.sorulab.ykslab" qa-output/activities.txt
adb shell uiautomator dump /sdcard/qa-window.xml
adb pull /sdcard/qa-window.xml qa-output/window.xml
