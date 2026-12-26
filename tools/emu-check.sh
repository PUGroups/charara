# Trial branch only: installs the release APK on an emulator and drives it.
set -x
echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm.rules
sudo udevadm control --reload-rules; sudo udevadm trigger --name-match=kvm; sleep 2; ls -l /dev/kvm
SM=$ANDROID_HOME/cmdline-tools/latest/bin
$SM/sdkmanager --list 2>/dev/null | grep "android-36;.*x86_64" | head
IMG="system-images;android-36;google_apis_ps16k;x86_64"
yes | $SM/sdkmanager emulator platform-tools "$IMG" > /tmp/sdk.txt 2>&1 || { tail -5 /tmp/sdk.txt; IMG="system-images;android-36;google_apis;x86_64"; yes | $SM/sdkmanager "$IMG" > /tmp/sdk.txt 2>&1; }
tail -2 /tmp/sdk.txt; echo "image $IMG"
echo no | $SM/avdmanager create avd -n t -k "$IMG" -d pixel_6 --force
export PATH=$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH
emulator -avd t -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 4096 > /tmp/emu-out.txt 2>&1 &
timeout 400 adb wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 3; done'
sleep 15
P=com.pugroups.charara
adb shell getprop ro.build.version.sdk; adb shell getconf PAGE_SIZE
adb shell cmd overlay enable com.android.internal.display.cutout.emulation.hole
adb install -r android/build/outputs/apk/release/*.apk
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb logcat -c
shot(){ adb exec-out screencap -p > /tmp/shots/emu_$1.png; echo "RESULT $1 pid=$(adb shell pidof $P) front=$(adb shell dumpsys activity activities | grep -m1 -i ResumedActivity)"; }
adb shell am start -W -n $P/$P.android.AndroidLauncher; sleep 35; shot 1_open
adb shell wm size; W=1080; H=2400
adb shell input tap 540 1900; sleep 8; shot 2_tap
adb shell input tap 540 1300; sleep 6; shot 3_tap
adb shell input keyevent KEYCODE_BACK; sleep 5; shot 4_backkey
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural; sleep 5
adb shell input tap 540 1900; sleep 6; shot 5_tap
adb shell input swipe 1 1200 600 1200 150; sleep 5; shot 6_backswipe
adb shell input keyevent KEYCODE_HOME; sleep 5
adb shell am start -W -n $P/$P.android.AndroidLauncher; sleep 10; shot 7_return
adb shell am force-stop $P; sleep 2
adb shell am start -W -n $P/$P.android.AndroidLauncher; sleep 25; shot 8_restart
adb logcat -d > /tmp/lc.txt; grep -iE "FATAL|AndroidRuntime|libgdx|charara|16 ?kb|page size|dlopen" /tmp/lc.txt | tail -200 > /tmp/logcat.txt
echo "RESULT crashes=$(grep -c 'FATAL EXCEPTION\|Fatal signal' /tmp/lc.txt)"
adb emu kill
