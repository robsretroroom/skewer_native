#!/usr/bin/env bash
# Starts Skewer on the emulator that runs, takes pictures into the log (SHOT lines, a JPEG in base64) and fails when it crashed. Usage: start.sh <apk>
set -u
adb="$ANDROID_HOME/platform-tools/adb"; p=app.hearth.skewer
out() { base64 -w0 "$2" | fold -w 3000 | awk -v n="$1" '{print "SHOT " n " " NR-1 " " $0}'; }
shot() { "$adb" exec-out screencap -p > s.png && ffmpeg -v error -y -i s.png -vf scale=900:-1 -q:v 5 s.jpg && out "$1" s.jpg; }
film() {   # film <name> <pictures a second> <seconds>: records while the app opens from its icon
  "$adb" shell screenrecord --time-limit "$3" /sdcard/v.mp4 & local r=$!
  sleep 2
  "$adb" shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$p/dev.nxnative.android.MainActivity"
  wait $r
  "$adb" pull /sdcard/v.mp4 v.mp4 > /dev/null
  ffmpeg -v error -y -i v.mp4 -vf "fps=$2,scale=360:-1,tile=6x9" -frames:v 1 -q:v 5 v.jpg && out "$1" v.jpg
}
"$adb" shell settings put system accelerometer_rotation 0; "$adb" shell cmd window user-rotation lock 1
"$adb" install -r "$1" || exit 1
"$adb" logcat -c
film emu-first 3 14        # a new install: the short splash over the setup
shot emu-setup
"$adb" shell am force-stop $p
# an app that was set up before it had this splash: the full one, once
printf '<?xml version="1.0" encoding="utf-8"?>\n<map><boolean name="setup_done" value="true" /></map>\n' > peanuts.xml
"$adb" push peanuts.xml /data/local/tmp/peanuts.xml > /dev/null
"$adb" shell "run-as $p mkdir -p shared_prefs; cat /data/local/tmp/peanuts.xml | run-as $p sh -c 'cat > shared_prefs/peanuts.xml'"
film emu-full 2 26
shot emu-home
"$adb" shell pidof $p || { echo "::error::Skewer is not running any more"; "$adb" logcat -d | grep -E "AndroidRuntime|DEBUG|$p" | tail -60; exit 1; }
"$adb" logcat -d -b crash | tail -60
if "$adb" logcat -d -b crash | grep -q "$p"; then echo "::error::Skewer crashed on the emulator"; exit 1; fi
echo "Skewer started without a crash"
