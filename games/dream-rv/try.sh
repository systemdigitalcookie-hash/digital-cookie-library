#!/bin/bash
# Temporary: plays the app on an emulator, without the camera, and takes pictures.
set -x
mkdir -p out
shot() { adb exec-out screencap -p > out/$1.png; }
tap() { adb shell input tap $1 $2; sleep ${3:-1.5}; }
adb shell wm size 904x2316; adb shell wm density 420
# Build something in the first version, then install the new one over it.
git fetch -q --depth 1 origin claude/dream-rv-out && git show FETCH_HEAD:app-debug.apk > /tmp/old.apk
adb install -r /tmp/old.apk
adb shell am start -W -n com.digitalcookie.dreamrv/.MainActivity --ez no_camera true; sleep 12
tap 374 2100; shot 0-old-version
adb install -r games/dream-rv/app/build/outputs/apk/debug/app-debug.apk | tee out/install.txt
adb logcat -c
adb shell am start -W -n com.digitalcookie.dreamrv/.MainActivity --ez no_camera true
sleep 12; shot 0-upgraded
adb shell dumpsys audio | grep -iE 'dreamrv|state:started' | head -20 > out/audio.txt
adb shell dumpsys media.player | grep -iE 'client|ogg|state' | head >> out/audio.txt
tap 283 1897; tap 132 2100; shot 1-sink-added
tap 374 2100; tap 617 2100; shot 2-kitchen
tap 651 1897; adb shell input swipe 132 2100 300 1480 900; sleep 1; shot 3-chair-outside
tap 839 1897; shot 4-paint
tap 600 2130; shot 5-painted
tap 839 1897; shot 6-tray-folded
adb shell input tap 450 700; sleep 1; shot 7-tap-sky
tap 830 170; shot 7b-menu; adb shell input keyevent 4; sleep 1
adb shell wm size 1812x2176; sleep 4; shot 8-wide
adb shell wm size 2176x1812; sleep 4; shot 9-landscape
adb logcat -d | grep -E "AndroidRuntime|DreamRV|FATAL|GLSurface|System.err" | tail -80 > out/log.txt
true
