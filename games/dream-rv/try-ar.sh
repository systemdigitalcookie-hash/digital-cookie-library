#!/bin/bash
# Temporary: plays the app with ARCore in the emulator's make-believe room.
set -x
mkdir -p out
shot() { adb exec-out screencap -p > out/$1.png; }
ls $ANDROID_HOME/emulator/resources/macros | tee out/macros.txt
adb install -r /tmp/arcore/*.apk
adb install -r -g games/dream-rv/app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -W -n com.digitalcookie.dreamrv/.MainActivity
sleep 15; shot ar-1-start
M=$ANDROID_HOME/emulator/resources/macros
adb emu automation play $M/Track_horizontal_plane; sleep 12; shot ar-2-moving
sleep 10; shot ar-3-found
adb shell input tap 540 1100; sleep 3; shot ar-4-parked
adb shell input tap 540 1050; sleep 2; shot ar-5-tapped
adb shell input swipe 200 2130 540 1150 900; sleep 2; shot ar-6-dragged
adb shell dumpsys media.camera | head -60 > out/camera.txt
adb logcat -d | grep -E "AndroidRuntime|DreamRV|ARCore|arcore|native  |Camera" | tail -400 > out/log.txt
true
