#!/bin/bash
# Temporary: plays the app on an emulator, without the camera, and takes pictures.
set -x
mkdir -p out
shot() { adb exec-out screencap -p > out/$1.png; }
APK=games/dream-rv/app/build/outputs/apk/debug/app-debug.apk
adb install -r $APK
adb shell wm size 904x2316; adb shell wm density 420
adb logcat -c
adb shell am start -W -n com.digitalcookie.dreamrv/.MainActivity --ez no_camera true | tee out/start.txt
sleep 12; shot 1-narrow-start
adb shell input tap 450 1010; sleep 2; shot 2-tap
adb shell input swipe 140 2110 450 1100 900; sleep 2; shot 3-dragged
adb shell input tap 390 2110; sleep 2; shot 4-card-tapped
adb shell input swipe 200 600 420 600 400; sleep 2; shot 5-spun
adb shell wm size 1812x2176; sleep 4; shot 6-wide
adb shell uiautomator dump /sdcard/ui.xml && adb pull /sdcard/ui.xml out/ui.xml
adb shell am force-stop com.digitalcookie.dreamrv
adb shell am start -W -n com.digitalcookie.dreamrv/.MainActivity --ez no_camera true
sleep 10; shot 7-reopened
adb shell dumpsys gfxinfo com.digitalcookie.dreamrv | head -40 > out/gfx.txt
adb logcat -d | grep -E "AndroidRuntime|DreamRV|dreamrv|GLSurface|System.err" | tail -150 > out/log.txt
true
