#!/bin/bash
# Temporary: installs the new versions over the old ones, and looks at the icons, the start and the save.
set -x
exec > >(tee -a out/log.txt) 2>&1
shot() { adb exec-out screencap -p > out/$1.png; }
saved() { adb shell "run-as $1 sh -c 'cat app_webview/Default/Local*/leveldb/*'" | strings | grep -aoE '"(n|most|far|nights|gary0)":[0-9.]+' | sort | uniq -c; }
adb root; sleep 5; adb wait-for-device
adb shell wm size 904x2316; adb shell wm density 420
for g in odd-cup odd-drive; do
  id=com.${g/-/}.app
  adb install -r /tmp/old/$g/app/build/outputs/apk/debug/app-debug.apk
  adb shell am start -W -n $id/.MainActivity; sleep 12; shot $g-0-old
  if [ $g = odd-drive ]; then adb shell input swipe 450 1700 450 700 120; sleep 5; else adb shell input tap 450 1750; sleep 3; fi; shot $g-1-old-played
  adb shell input keyevent 3; sleep 4; echo "SAVE BEFORE $g"; saved $id
  adb install -r out/$g.apk
  adb shell dumpsys package $id | grep -E "versionCode|versionName|firstInstallTime|lastUpdateTime"
  adb logcat -c; adb shell am start -W -n $id/.MainActivity; sleep 1; shot $g-2-splash; sleep 12; shot $g-3-new; echo "SAVE AFTER $g"; saved $id
  adb logcat -d | grep -E "AndroidRuntime|FATAL|chromium.*(Error|error)" | tail -20
  adb shell input keyevent 3; sleep 3
done
adb shell input swipe 450 1900 450 500 300; sleep 5; shot apps-1; adb shell input swipe 450 1700 450 600 300; sleep 3; shot apps-2
adb shell uiautomator dump /sdcard/a.xml; adb shell cat /sdcard/a.xml | tr '>' '\n' | grep -E 'text="Odd' | tee out/odd.txt
i=0; while read -r l; do b=($(echo "$l" | sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/')); x=$(((b[0]+b[2])/2)); y=$(((b[1]+b[3])/2)); [ $i = 0 ] && P="$x $y" || Q="$x $y"; i=$((i+1)); done < out/odd.txt
drag() { adb shell input draganddrop $1 $2 $3 $4 2500; sleep 3; adb shell input keyevent 3; sleep 3; }
drag $P 200 900; adb shell input swipe 450 1900 450 500 300; sleep 4; adb shell input swipe 450 1700 450 600 300; sleep 3; drag $Q 600 900; shot home
for a in com.google.android.apps.nexuslauncher com.android.launcher3; do adb shell content update --uri content://$a.grid_control/icon_themed --bind boolean_value:b:true; done; sleep 6; shot home-themed
true
