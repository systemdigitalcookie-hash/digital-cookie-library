#!/bin/bash
# Temporary: plays the app with ARCore in the emulator's make-believe room.
set -x
mkdir -p out
shot() { adb exec-out screencap -p > out/$1.png; }
adb install -r /tmp/arcore/*.apk
adb install -r -g games/dream-rv/app/build/outputs/apk/debug/app-debug.apk
adb shell wm size 904x2316; adb shell wm density 420
adb logcat -c
adb shell am start -W -n com.digitalcookie.dreamrv/.MainActivity
sleep 12
M=$ANDROID_HOME/emulator/resources/macros
for i in 1 2 3 4 5 6 7 8 9 10; do
  adb emu automation play $M/Track_horizontal_plane; sleep 14
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb pull /sdcard/ui.xml out/ui-$i.xml >/dev/null
  grep -q "Park it here" out/ui-$i.xml && break
  grep -o 'text="[^"]*"' out/ui-$i.xml | tr '\n' ' '
done
shot ar-1-found
adb shell input tap 452 1100; sleep 3; shot ar-2-parked
adb shell input tap 452 1100; sleep 3; shot ar-3-tapped
adb shell input tap 132 2100; sleep 2; shot ar-4-added
adb shell input swipe 200 600 420 600 400; sleep 2; shot ar-5-spun
adb emu automation play $M/Walk_to_image_room; sleep 6; shot ar-6-walked
sleep 5; shot ar-7-walked
adb logcat -d | grep -E "AndroidRuntime|DreamRV|arcore|native  " | tail -500 > out/log.txt
true
