api=$1; apk=$2; mkdir -p out; exec > out/log.txt 2>&1; set -x
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH
img="system-images;android-$api;google_apis;x86_64"
yes | sdkmanager --install emulator platform-tools "$img" > /dev/null
avdmanager list device -c | grep -i fold
echo no | avdmanager create avd -n fold -k "$img" -d pixel_fold
emulator -avd fold -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 4096 > out/emulator.txt 2>&1 &
timeout 420 adb wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done' || exit 1
sleep 25
adb shell cmd device_state print-states; adb shell cmd device_state state
adb shell pm list features | grep -i -E 'fold|hinge|concurrent'
adb shell dumpsys SurfaceFlinger --display-id
adb shell dumpsys display | grep -E 'mDisplayId|DisplayDeviceInfo\{' | cut -c1-260
adb install "$apk"
adb shell settings put system screen_off_timeout 1800000
shots() { for d in $(adb shell dumpsys SurfaceFlinger --display-id | grep -oE '^Display [0-9]+' | cut -d' ' -f2); do adb exec-out screencap -p -d $d > out/$1-$d.png; done; }
adb shell am start -W -n com.digitalcookie.twoscreens/.MainActivity
sleep 12; adb shell cmd device_state state
shots 1-start
adb shell input keyevent KEYCODE_BACK; sleep 1; shots 2-after-back
adb shell am start -W -n com.digitalcookie.twoscreens/.MainActivity; sleep 8; shots 3-again
adb shell dumpsys window displays | grep -E 'Display: mDisplayId|init=|twoscreens' | head -40
adb shell dumpsys display | grep -iE 'mDisplayId=|state ON|state OFF' | cut -c1-200 | head -20
adb logcat -d | grep -E 'TwoScreens|twoscreens|DeviceState|WindowArea|RearDisplay|AndroidRuntime' | tail -120
