#!/bin/bash
# Temporary: does the save survive the update? A mark goes into each game's own storage before it.
exec > >(tee -a out/log.txt) 2>&1
adb root; sleep 5; adb wait-for-device; adb shell wm size 904x2316; adb shell wm density 420; adb shell settings put secure immersive_mode_confirmations confirmed
for g in odd-cup odd-drive; do
  id=com.${g/-/}.app; adb install -r /tmp/old/$g/app/build/outputs/apk/debug/app-debug.apk; adb shell am start -W -n $id/.MainActivity; sleep 10; adb shell input keyevent 3; sleep 3
  adb shell "run-as $id sh -c 'echo kept > app_webview/Default/mark; ls -la app_webview/Default/Local*/leveldb'"
  adb install -r out/$g.apk; echo "AFTER $g: $(adb shell run-as $id cat app_webview/Default/mark)"; adb shell "run-as $id sh -c 'ls -la app_webview/Default/Local*/leveldb'"
  adb shell am start -W -n $id/.MainActivity; sleep 10; adb exec-out screencap -p > out/$g-new.png; [ $g = odd-cup ] && { adb shell input tap 160 1900; sleep 8; adb exec-out screencap -p > out/$g-play.png; }; adb shell input keyevent 3; sleep 2
done
true
