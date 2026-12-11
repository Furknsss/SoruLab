#!/usr/bin/env bash
set -euo pipefail
mkdir -p qa-output
pkg=com.aistudio.sorulab.ykslab
trap 'adb logcat -d > qa-output/logcat.txt || true; adb exec-out screencap -p > qa-output/final.png || true' EXIT
adb shell svc wifi disable
adb shell svc data disable
adb install old.apk
adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1
sleep 12
adb exec-out screencap -p > qa-output/before.png
adb shell am force-stop "$pkg"
adb install -r out/SoruLab-v1.5.6.apk
adb logcat -c
adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1
sleep 15
adb shell pidof "$pkg"
adb shell dumpsys package "$pkg" > qa-output/package.txt
grep 'versionName=1.5.6' qa-output/package.txt
adb shell dumpsys activity activities > qa-output/activities.txt
grep -E "(mResumedActivity|topResumedActivity).*com.aistudio.sorulab.ykslab" qa-output/activities.txt
adb exec-out screencap -p > qa-output/after.png
