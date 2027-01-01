api=$1; apk=$2; mkdir -p out; exec > out/log.txt 2>&1; set -x
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH
export ANDROID_AVD_HOME=$PWD/avd; mkdir -p avd
img="system-images;android-$api;google_apis;x86_64"
yes | sdkmanager --install emulator platform-tools "$img" > /dev/null
avdmanager list device -c | grep -i fold
echo no | avdmanager create avd -n fold -k "$img" -d pixel_fold
emulator -avd fold -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 4096 > out/emulator.txt 2>&1 &
sleep 3; pgrep -f "avd fold" || exit 1
timeout 300 adb wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done' || exit 1
sleep 25
adb shell cmd device_state print-states; adb shell cmd device_state state
adb shell pm list features | grep -i -E 'fold|hinge|concurrent'
adb shell dumpsys SurfaceFlinger --display-id
adb shell dumpsys display | grep -E 'mDisplayId|DisplayDeviceInfo\{' | cut -c1-260
adb install "$apk"
adb shell settings put global overlay_display_devices 1080x2316/420; sleep 3
adb shell settings put system screen_off_timeout 1800000
shots() { for d in $(adb shell dumpsys SurfaceFlinger --display-id | grep -oE '^Display [0-9]+' | cut -d' ' -f2); do adb exec-out screencap -p -d $d > out/$1-$d.png; done; }
adb shell am start -W -n com.digitalcookie.twoscreens/.MainActivity
sleep 12; adb shell cmd device_state state
shots 1-start
adb shell cmd display get-displays
size() { adb shell wm size -d $1 | tail -1 | grep -oE '[0-9]+x[0-9]+'; }
tap() { s=$(size $1); adb shell input -d $1 tap $((${s%x*}/2)) $((${s#*x}*$2/100)); sleep 1; }
others=$(adb shell cmd display get-displays | grep -oE 'Display id [0-9]+' | grep -oE '[0-9]+$' | grep -v '^0$')
tap 0 88; shots 2-inside-tapped
for d in $others; do tap $d 86; done; shots 3-outside-tapped
for d in $others; do tap $d 86; done; tap 0 88; shots 4-second-round
adb shell settings put global overlay_display_devices none; sleep 3; shots 5-after-back
adb shell am start -W -n com.digitalcookie.twoscreens/.MainActivity; sleep 8; shots 6-again
adb shell dumpsys window displays | grep -E 'Display: mDisplayId|init=|twoscreens' | head -40
adb shell dumpsys display | grep -iE 'mDisplayId=|state ON|state OFF' | cut -c1-200 | head -20
adb logcat -d | grep -E 'TwoScreens|twoscreens|DeviceState|WindowArea|RearDisplay|AndroidRuntime' | tail -120
