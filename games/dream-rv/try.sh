#!/bin/bash
# Temporary: installs the new version over 0.2 and looks at the icon on an emulator.
set -x
mkdir -p out
shot() { adb exec-out screencap -p > out/$1.png; }
play() { adb shell am start -W -n com.digitalcookie.dreamrv/.MainActivity --ez no_camera true; sleep 12; }
git fetch -q --depth 1 origin claude/dream-rv-try && git show FETCH_HEAD:app-debug.apk > /tmp/old.apk
adb install -r /tmp/old.apk
adb shell wm size 904x2316; adb shell wm density 420
play; adb shell input tap 374 2100; sleep 2; shot 0-old
adb install -r games/dream-rv/app/build/outputs/apk/debug/app-debug.apk | tee out/install.txt
adb logcat -c
play; shot 1-upgraded
adb shell input keyevent 3; sleep 3; shot 2-home
adb shell input swipe 450 1900 450 500 300; sleep 4; shot 3-apps
adb logcat -d | grep -E "AndroidRuntime|DreamRV|FATAL" | tail -40 > out/log.txt
true
