# Trial branch only: installs the release APK on an emulator and drives it.
set -x
echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm.rules
sudo udevadm control --reload-rules; sudo udevadm trigger --name-match=kvm; sleep 2; ls -l /dev/kvm
SM=$ANDROID_HOME/cmdline-tools/latest/bin
$SM/sdkmanager --list 2>/dev/null | grep "android-36;.*x86_64" | head
IMG="system-images;android-36;google_apis_ps16k;x86_64"
yes | $SM/sdkmanager emulator platform-tools "$IMG" > /tmp/sdk.txt 2>&1 || { tail -5 /tmp/sdk.txt; IMG="system-images;android-36;google_apis;x86_64"; yes | $SM/sdkmanager "$IMG" > /tmp/sdk.txt 2>&1; }
echo "image $IMG"
export PATH=$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH
export ANDROID_AVD_HOME=/tmp/avd; mkdir -p $ANDROID_AVD_HOME; df -h / /tmp | tail -2; free -g | head -2
adb start-server
up=0
boot(){
  echo no | $SM/avdmanager create avd -n $1 -k "$2" -d pixel_6 --force | tail -1
  emulator -avd $1 -no-window -no-audio -no-boot-anim -no-snapshot -no-metrics -gpu swiftshader_indirect -memory 3072 -partition-size 4096 > /tmp/emu-$1.txt 2>&1 &
  E=$!
  for i in $(seq 1 100); do
    kill -0 $E 2>/dev/null || { echo "emulator $1 stopped"; break; }
    [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && { up=1; break; }
    sleep 3
  done
  echo "booted=$up after $i"; tail -25 /tmp/emu-$1.txt
  [ $up = 1 ] || kill -9 $E 2>/dev/null
}
boot t16 "$IMG"
if [ $up = 0 ]; then IMG="system-images;android-36;google_apis;x86_64"; yes | $SM/sdkmanager "$IMG" > /tmp/sdk.txt 2>&1; boot t4 "$IMG"; fi
echo "RESULT booted=$up image=$IMG"; [ $up = 1 ] || exit 1
sleep 15
P=com.pugroups.charara
echo "RESULT sdk=$(adb shell getprop ro.build.version.sdk) page=$(adb shell getconf PAGE_SIZE)"
adb shell cmd overlay enable com.android.internal.display.cutout.emulation.hole
echo "RESULT install $(adb install -r android/build/outputs/apk/release/*.apk 2>&1 | tail -1)"
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb logcat -c
shot(){ adb exec-out screencap -p > /tmp/shots/emu_$1.png; echo "RESULT $1 pid=$(adb shell pidof $P) front=$(adb shell dumpsys activity activities | grep -m1 -i ResumedActivity)"; }
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell am start -W -n $P/$P.android.AndroidLauncher; sleep 35; shot 1_open
adb shell input tap 540 1530; sleep 8; shot 2_start
adb shell input tap 540 1573; sleep 5; shot 3_level
adb shell input keyevent KEYCODE_BACK; sleep 4; shot 4_backkey
adb shell input keyevent KEYCODE_BACK; sleep 4; shot 5_backkey_again
adb shell input keyevent KEYCODE_HOME; sleep 5
adb shell am start -W -n $P/$P.android.AndroidLauncher; sleep 8; shot 6_return
adb shell am force-stop $P
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural; sleep 8
adb shell am start -W -n $P/$P.android.AndroidLauncher; sleep 25
adb shell input tap 540 1530; sleep 8; adb shell input tap 540 1573; sleep 5; shot 7_level2
adb shell input swipe 1 1200 600 1200 150; sleep 4; shot 8_backswipe
adb logcat -d > /tmp/lc.txt; grep -iE "FATAL|AndroidRuntime|libgdx|charara|16 ?kb|page size|dlopen" /tmp/lc.txt | tail -200 > /tmp/logcat.txt
echo "RESULT crashes=$(grep -c 'FATAL EXCEPTION\|Fatal signal' /tmp/lc.txt)"
adb emu kill
