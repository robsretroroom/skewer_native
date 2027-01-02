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
"$adb" shell settings put system accelerometer_rotation 0; "$adb" shell cmd window user-rotation lock 0
"$adb" shell wm size 1920x1080; "$adb" shell wm density 370   # a handheld's screen, about 830 x 467 dp
"$adb" shell settings put secure immersive_mode_confirmations confirmed   # Android's own note over the first full-screen app
"$adb" install -r "$1" || exit 1
"$adb" shell settings put global hide_error_dialogs 1
"$adb" logcat -c
film emu-first 3 14        # a new install: the short splash over the setup
shot emu-setup
# the setup with a controller: after Next one press of the D-pad leaves the button
"$adb" shell appops set --uid $p MANAGE_EXTERNAL_STORAGE allow; "$adb" shell am force-stop $p; "$adb" shell am start -W -n "$p/dev.nxnative.android.MainActivity" > /dev/null; sleep 9
for k in DPAD_DOWN DPAD_DOWN DPAD_DOWN BUTTON_A DPAD_DOWN DPAD_DOWN DPAD_RIGHT; do "$adb" shell input gamepad keyevent "KEYCODE_$k"; sleep 1.2; done; shot emu-setup-2
"$adb" shell input gamepad keyevent KEYCODE_BUTTON_A; sleep 0.8; shot emu-setup-3; "$adb" shell input gamepad keyevent KEYCODE_DPAD_UP; sleep 0.8; shot emu-setup-3-up
"$adb" shell am force-stop $p
# an app that was set up before it had this splash: the full one, once
printf '<?xml version="1.0" encoding="utf-8"?>\n<map><boolean name="setup_done" value="true" /><string name="game_dir">/storage/emulated/0/Games</string></map>\n' > peanuts.xml
"$adb" push peanuts.xml /data/local/tmp/peanuts.xml > /dev/null
# the app is a normal one, which run-as does not reach: the emulator's root writes into its storage
"$adb" root > /dev/null; sleep 4; "$adb" wait-for-device
prefs() { "$adb" shell "d=/data/data/$p; o=\$(stat -c %u:%g \$d); mkdir -p \$d/shared_prefs; cp /data/local/tmp/$1.xml \$d/shared_prefs/$1.xml; chown \$o \$d/shared_prefs \$d/shared_prefs/$1.xml; chmod 771 \$d/shared_prefs; chmod 660 \$d/shared_prefs/$1.xml; restorecon -R \$d/shared_prefs"; }
prefs peanuts
printf '<?xml version="1.0" encoding="utf-8"?>\n<map><boolean name="tour_due" value="true" /></map>\n' > skewer.xml   # the tour of the library, as after the first setup
"$adb" push skewer.xml /data/local/tmp/skewer.xml > /dev/null
prefs skewer
"$adb" shell mkdir -p /sdcard/Games; "$adb" shell appops set --uid $p MANAGE_EXTERNAL_STORAGE allow
film emu-full 2 26
shot emu-home
# through the screens with a controller's buttons: the Start menu, Settings, each of its cards, the search, the builds
key() { for k in "$@"; do "$adb" shell input gamepad keyevent "KEYCODE_$k"; sleep 1.2; done; }
# Skewer has to be in front: a walk that left it would press its buttons in other apps and prove nothing
here() { "$adb" shell dumpsys activity activities | grep -m1 -oE "topResumedActivity=.*" | grep -q "$p/" || { echo "::error::Skewer is not in front any more ($1)"; exit 1; }; }
# Skewer started anew: only then its settings open on their first card, from which the ways below are counted
fresh() { "$adb" shell am force-stop $p; "$adb" shell am start -W -n "$p/dev.nxnative.android.MainActivity" > /dev/null; sleep 6; }
key BUTTON_A; shot emu-tour; key BUTTON_START; shot emu-tour-end
key DPAD_DOWN; shot emu-focus
key BUTTON_START; shot emu-start
key BUTTON_A; sleep 1; shot emu-settings
key BUTTON_A; sleep 1; shot emu-card-1
for i in 2 3 4 5 6 7 8 9 10; do key BUTTON_R1; sleep 1; [ $i = 9 ] && sleep 5; shot "emu-card-$i"; done
key DPAD_DOWN; shot emu-card-focus
key BUTTON_A; sleep 1; shot emu-row-opened; key BACK; sleep 1; shot emu-row-closed
key BUTTON_B; shot emu-back
key BUTTON_START BUTTON_A; sleep 1; key BUTTON_Y; sleep 1; for k in C H A R G; do "$adb" shell input keyevent "KEYCODE_$k"; done; shot emu-search
key BUTTON_R1 BUTTON_A; sleep 1; shot emu-after-search; key BUTTON_B
key BUTTON_B BUTTON_B; shot emu-home-again
key BUTTON_START DPAD_DOWN BUTTON_A; sleep 1; shot emu-view; key DPAD_DOWN DPAD_DOWN BUTTON_A; sleep 2; shot emu-view-showcase; key BUTTON_B DPAD_DOWN BUTTON_A; sleep 1; shot emu-builds   # Builds stands in the bar
key BUTTON_Y BUTTON_X; shot emu-builds-keys
key BUTTON_B; shot emu-end; sleep 2; here builds
# the touch buttons by the controller: Settings, Controls, Touch controls, its editor
fresh; key BUTTON_START BUTTON_A BUTTON_A BUTTON_L1 BUTTON_L1 DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN; shot emu-controls; key BUTTON_A; sleep 2; shot emu-touch-page
key DPAD_DOWN BUTTON_A; sleep 3; shot emu-touch-open
key DPAD_RIGHT DPAD_RIGHT BUTTON_R1 BUTTON_R2 BUTTON_R2 DPAD_UP; shot emu-touch
key BUTTON_Y DPAD_RIGHT DPAD_RIGHT; shot emu-touch-tools; key BUTTON_B BUTTON_START; sleep 1; shot emu-touch-done
key BUTTON_B; sleep 1; key BUTTON_B BUTTON_B BUTTON_B; shot emu-touch-back; here touch
# bringing saves over: nothing to find here, so its empty page
fresh; key BUTTON_START BUTTON_A BUTTON_A BUTTON_L1 BUTTON_L1 BUTTON_L1 BUTTON_L1 BUTTON_L1 DPAD_DOWN DPAD_DOWN DPAD_DOWN; shot emu-bring-row; key BUTTON_A; sleep 2; shot emu-bring; here bring; key BUTTON_B BUTTON_B BUTTON_B
# See-through menus: switched on, the Start menu over the library and a list over the settings, and switched off again
glass="BUTTON_START BUTTON_A BUTTON_A BUTTON_L1 BUTTON_L1 BUTTON_L1 DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN BUTTON_A"
fresh; key $glass; sleep 1; shot emu-glass-on; key BUTTON_B BUTTON_B; sleep 1; key BUTTON_START; sleep 1; shot emu-glass-start; key DPAD_DOWN BUTTON_A; sleep 1; shot emu-glass-view; here glass
fresh; key $glass; sleep 1; shot emu-glass-off
# a long page row by row: the row with the focus stays in sight, also back from a page of its own
fresh; key BUTTON_START BUTTON_A BUTTON_A BUTTON_L1 BUTTON_L1 BUTTON_L1; key DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_RIGHT DPAD_RIGHT; shot emu-accent; key BUTTON_A; sleep 3; shot emu-accent-blue; key DPAD_LEFT DPAD_LEFT DPAD_LEFT DPAD_LEFT DPAD_LEFT BUTTON_A; sleep 3; shot emu-accent-back; key DPAD_UP
for i in 1 2 3 4 5 6 7 8; do key DPAD_DOWN; [ $((i % 2)) = 0 ] && shot "emu-look-$i"; done; here look
# System down to its end: the group About, its window, the licences and back
key BUTTON_R1 BUTTON_R1; for i in $(seq 1 24); do key DPAD_DOWN; done; key DPAD_UP DPAD_UP; shot emu-system; key BUTTON_A; sleep 1; shot emu-about; key BUTTON_B; sleep 1; shot emu-system-back
key DPAD_DOWN DPAD_DOWN BUTTON_A; sleep 1; key DPAD_DOWN; shot emu-licences; key BUTTON_B; sleep 1; shot emu-licences-back
for i in $(seq 1 24); do key DPAD_UP; done; for i in 1 2 3 4 5 6; do key DPAD_DOWN; done; shot emu-system-rows; for i in 1 2 3 4 5 6; do key DPAD_DOWN; [ $((i % 2)) = 0 ] && shot "emu-system-rows-$i"; done; here system
key BUTTON_B BUTTON_B BUTTON_B
"$adb" shell cmd window user-rotation lock 1; sleep 4; shot emu-up-home   # held upright
key BUTTON_START BUTTON_A; sleep 1; shot emu-up-settings; key BUTTON_A; sleep 1; shot emu-up-card; here upright   # the card of the page open last, System
"$adb" shell cmd window user-rotation lock 0; sleep 2
key BUTTON_B BUTTON_B BUTTON_B
"$adb" emu multidisplay add 1 960 840 240 0; sleep 3   # a second screen: Settings gets the rows for it
"$adb" shell am force-stop $p; "$adb" shell am start -W -n "$p/dev.nxnative.android.MainActivity" > /dev/null; sleep 6
key BUTTON_START BUTTON_A BUTTON_A BUTTON_R1 BUTTON_R1 BUTTON_R1; shot emu-second-1; key DPAD_DOWN BUTTON_A; sleep 1; shot emu-second-choice; key BUTTON_B DPAD_UP; for i in 1 2 3 4 5 6 7 8; do key DPAD_DOWN; [ $((i % 4)) = 0 ] && shot "emu-second-$i"; done; here second
key BUTTON_B BUTTON_B; "$adb" emu multidisplay del 1; sleep 2
# Peanuts' deeper screens, which only the app itself opens: as root
"$adb" shell settings put global animator_duration_scale 0   # drawn by the processor here: a breathing picture would keep it busy
"$adb" root > /dev/null; sleep 4; "$adb" wait-for-device
page() { local n="$1" c="$2"; shift 2; "$adb" shell am start -W -n "$p/$c" "$@" > /dev/null 2>&1; sleep 4; shot "dev-$n"; }
# a start by Hearth that fails: the message can be read, and afterwards nothing see-through is left over the frontend
hands() { "$adb" shell am start -n "$p/$1" --es title "'Moonlit Harbor'" --es hearthMode dark --es hearthAccentBase "'#FFFFB454'" --es hearthVolume 60 "${@:3}" > /dev/null 2>&1; sleep 4; shot "emu-hand-$2"; }
left() { echo "STATE LEFT $1 $("$adb" shell dumpsys activity activities | grep -cE "Hist .*(FrontendLaunch|GameActivity)") screens, in front $("$adb" shell dumpsys activity activities | grep -m1 -oE "topResumedActivity=.*" | cut -c1-120)"; }
"$adb" shell input keyevent HOME; sleep 1
hands app.hearth.skewer.Launch missing --es game /sdcard/none.nsp; key BUTTON_A; sleep 2; shot emu-hand-missing-after; left missing
# the same for Roost: its card without a picture (this address cannot be read), then the usual message
hands app.hearth.skewer.Launch roost --es hearthStart roost --es hearthCover content://app.hearth.none/cover --es game /sdcard/none.nsp; key BUTTON_A; sleep 2; left roost
hands dev.peanuts.app.GameActivity game --es title_id 0100000000010000 --es name Lanternfall --es game /sdcard/none.nsp --es pack /sdcard/none --ez frontend true --el skewer_handover_at 1
g="$("$adb" shell pidof "$p:game" | tr -d '\r')"; n="$("$adb" shell dumpsys audio | grep -cE "SoundPool.*pid:[0-9]+/${g:-none}( |$)")"; echo "STATE SOUNDS in the game's process ${g:-gone}: $n"
[ -z "$g" ] || [ "$n" -gt 0 ] || { echo "::error::The game's process has loaded no sounds"; exit 1; }
key BUTTON_A; sleep 3; shot emu-hand-game-after; left game
hands dev.peanuts.app.GameActivity again --es title_id 0100000000010000 --es name Lanternfall --es game /sdcard/none.nsp --es pack /sdcard/none --ez frontend true --el skewer_handover_at 1; "$adb" shell input tap 1434 691; sleep 3; shot emu-hand-again-after; left again
page kits dev.peanuts.ui.KitsPage; key BUTTON_L1; sleep 6; shot dev-kits-all; key DPAD_DOWN DPAD_DOWN; shot dev-kits-row; key BUTTON_A; sleep 4; shot dev-kits-versions; key BUTTON_X; sleep 1; shot dev-kits-news; key BUTTON_B; shot dev-kits-versions-back; key BUTTON_B; key BUTTON_B
page companions dev.peanuts.ui.KitsPage --ez companions true; key BUTTON_L1; sleep 6; shot dev-companions-all; key BUTTON_B
page drivers dev.peanuts.ui.DriverActivity; key DPAD_DOWN BUTTON_A; sleep 1; shot dev-driver-get; key BUTTON_A; sleep 8; shot dev-driver-files; key BUTTON_B; shot dev-driver-back; key BUTTON_B BUTTON_B
page controllers dev.peanuts.controllers.ControllersActivity; key BUTTON_A; sleep 1; shot dev-mapping; sleep 3; key BUTTON_A; sleep 1; shot dev-mapping-waits; key BUTTON_X; shot dev-mapping-set; key BUTTON_B BUTTON_B
page touch dev.peanuts.app.TouchPage; key DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN; shot dev-touch-down; key BUTTON_B
page touch-colors dev.peanuts.app.TouchColors; key BUTTON_B
page touch-skins dev.peanuts.app.TouchSkins; key BUTTON_B
page check dev.peanuts.app.ReadinessActivity; sleep 6; shot dev-check-done; key DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN; shot dev-check-down; key BUTTON_B
page miis dev.peanuts.mii.MiiActivity; sleep 4; shot dev-miis; key BUTTON_A; sleep 4; shot dev-mii-edit
"$adb" shell settings put global animator_duration_scale 1; for i in 1 2 3 4 5 6 7 8 9 10 11 12; do key DPAD_DOWN; done; shot dev-mii-row; key BUTTON_A; sleep 1; shot dev-mii-open; key BUTTON_B; sleep 2; shot dev-mii-row-back; key DPAD_DOWN; sleep 1; shot dev-mii-row-next; key DPAD_DOWN; sleep 1; shot dev-mii-row-next2; key DPAD_UP DPAD_UP; "$adb" shell settings put global animator_duration_scale 0; sleep 1; key BUTTON_A; sleep 1; key BUTTON_B; sleep 2; shot dev-mii-still-back; key DPAD_DOWN; sleep 1; shot dev-mii-still-next; key DPAD_DOWN; sleep 1; shot dev-mii-still-next2
key BACK; key BUTTON_B
page picture dev.peanuts.users.PictureActivity; key BUTTON_B
page who dev.peanuts.users.WhoPlaysActivity; key BUTTON_B
page catalog dev.peanuts.ui.GameCatalogPage --es title_id 01003FC01670C000; key BUTTON_B
page clear dev.peanuts.ui.ClearDataPage; key BUTTON_B
"$adb" shell am start -W -n "$p/dev.nxnative.android.MainActivity" > /dev/null; sleep 3
"$adb" shell am start -W -n "$p/dev.peanuts.app.SelftestActivity" > /dev/null 2>&1; shot dev-selftest; sleep 1; shot dev-selftest-2; sleep 12; shot dev-selftest-done
# the setup from its start to the library, every step passed as it stands; on its first step it finds a backup and restores it, which starts Skewer anew
"$adb" shell mkdir -p /sdcard/Hearth/Backups; "$adb" shell "echo '{\"format\":1}' > /sdcard/Hearth/suite.json"
"$adb" shell "echo '{\"app\":\"skewer\",\"format\":1,\"settings\":{\"skewer\":{\"mode\":[\"s\",\"amoled\"],\"accent\":[\"s\",\"Blue\"]}}}' > /sdcard/Hearth/Backups/skewer-backup-20261226-180400.json"
"$adb" shell am force-stop $p; "$adb" shell "sed -i 's/name=\"setup_done\" value=\"true\"/name=\"setup_done\" value=\"false\"/' /data/data/$p/shared_prefs/peanuts.xml"
"$adb" shell am start -W -n "$p/dev.nxnative.android.MainActivity" > /dev/null; sleep 6; shot emu-setup-1
key DPAD_RIGHT; shot emu-backup-found; key BUTTON_A; sleep 1; shot emu-backup-question; key DPAD_RIGHT; was=$("$adb" shell pidof $p); key BUTTON_A; sleep 9; shot emu-backup-restored; echo "STATE RESTARTED from $was to $("$adb" shell pidof $p)"
for i in 2 3 4 5; do key DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN; [ $i -gt 2 ] && key DPAD_LEFT DPAD_LEFT DPAD_RIGHT; key BUTTON_A; sleep 1; shot "emu-setup-$i"; done
key DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_LEFT DPAD_LEFT DPAD_RIGHT BUTTON_A; sleep 2; shot emu-setup-done; sleep 6; shot emu-setup-library   # the splash plays after every setup
# B on the library: a message first, which goes by itself; twice closes Skewer
front() { echo "STATE FRONT $1 $("$adb" shell dumpsys activity activities | grep -m1 -oE "topResumedActivity=.*" | cut -c1-120)"; }
key BUTTON_START; sleep 1   # the tour of a first setup ends
"$adb" shell input gamepad keyevent KEYCODE_BUTTON_B; sleep 0.4; shot emu-close; sleep 4; shot emu-close-over; front asked
"$adb" shell "input gamepad keyevent KEYCODE_BUTTON_B; sleep 0.5; input gamepad keyevent KEYCODE_BUTTON_B"; sleep 2; shot emu-closed; front closed
"$adb" shell am start -W -n "$p/dev.nxnative.android.MainActivity" > /dev/null; sleep 4; shot emu-open-again
for f in $("$adb" shell ls /data/anr); do "$adb" shell "sed -n '/\"main\" prio/,/^$/p' /data/anr/$f" | grep -v native: | head -45 | sed "s/^/STATE ANR /"; done   # where the main thread stood when it did not answer
"$adb" shell dumpsys activity exit-info $p | grep -E "timestamp|reason|description" | head -40 | sed "s/^/STATE EXIT /"   # when and why it ended, also without a crash
for f in $("$adb" shell ls /data/anr); do "$adb" shell "grep -m1 Subject /data/anr/$f; sed -n '/\"RenderThread\"/,/^$/p' /data/anr/$f" | head -40 | sed "s/^/STATE DRAWS /"; done
"$adb" shell ls -l /sdcard/Hearth/Backups | sed "s/^/STATE BACKUPS /"
"$adb" shell pidof $p || { echo "::error::Skewer is not running any more"; "$adb" logcat -d | grep -E "AndroidRuntime|DEBUG|$p" | tail -60; exit 1; }
"$adb" logcat -d -b crash | tail -60
# the self-test draws with the real renderer, which the emulator ends (SIGILL in vk-enc, before and after Skewer got its page): only a device can run it
if "$adb" logcat -d -b crash | grep ">>> $p" | grep -qv ":selftest <<<"; then echo "::error::Skewer crashed on the emulator"; exit 1; fi
echo "Skewer started without a crash"
