#!/bin/bash
# Temporary: checks the menu on an emulator.
set -x
mkdir -p out
shot() { adb exec-out screencap -p > out/$1.png; }
music() { adb shell dumpsys audio | grep -E "piid:.*MediaPlayer.*state:" | tail -3 >> out/music.txt; echo "-- $1" >> out/music.txt; }
adb install -r games/dream-rv/app/build/outputs/apk/debug/app-debug.apk
adb shell wm size 904x2316; adb shell wm density 420
adb logcat -c
adb shell am start -W -n com.digitalcookie.dreamrv/.MainActivity --ez no_camera true
sleep 12; music start
adb shell input tap 780 146; sleep 1; shot 1-menu; sleep 4; shot 2-menu-later
adb shell uiautomator dump /sdcard/ui.xml; adb pull /sdcard/ui.xml out/ui.xml
B=$(grep -o 'text="Turn music off"[^>]*bounds="[^"]*"' out/ui.xml | grep -o '\[[0-9]*,[0-9]*\]' | head -1 | tr -d '[]' | tr ',' ' ')
set -- $B; adb shell input tap $(($1 + 60)) $(($2 + 40)); sleep 3; music "after the menu"
shot 3-after
adb shell input keyevent 3; sleep 2; music home
adb logcat -d | grep -E "AndroidRuntime|DreamRV|FATAL|BadToken|dreamrv" | tail -80 > out/log.txt
true
