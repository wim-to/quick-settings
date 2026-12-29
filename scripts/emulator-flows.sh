#!/bin/bash
# The emulator tests (docs/testing.md, "Emulator tests"): installs the debug APK on a running
# emulator and walks through the app the way a person does, keeping a screenshot of every step and
# a video. Run from the repository root with one emulator attached:
#
#   bash scripts/emulator-flows.sh [path/to/app-debug.apk] [out-dir]
#
# Results land in out-dir (default emulator-out): results.tsv, README.md, shots/*.png and *.xml
# (the screen as uiautomator sees it), video/*.mp4 and logcat.txt. Exits 1 when a check failed or
# the app crashed.
#
# The helpers at the top work for every app. The part under "App flows" is this app's own: add a
# flow for every fix a person can see.

set -u
APK=${1:-$(ls app/build/outputs/apk/debug/*.apk | head -1)}
OUT=${2:-emulator-out}
# The debug build's package: appId in app/build.gradle.kts plus ".debug".
PKG="$(sed -n 's/^val appId = "\(.*\)"$/\1/p' app/build.gradle.kts).debug"
UI="python3 scripts/emulator_ui.py"

mkdir -p "$OUT/shots" "$OUT/video"
: > "$OUT/results.tsv"
FLOW=start

log() { echo "[$(date +%H:%M:%S)] $*"; }

# result STATUS STEP DETAIL [SCREENSHOT]
result() {
  printf '%s\t%s\t%s\t%s\t%s\n' "$1" "$FLOW" "$2" "$3" "${4:-}" >> "$OUT/results.tsv"
  log "$1 [$FLOW] $2: $3"
}

dump() {
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui.xml" > /dev/null 2>&1
}

# shot NAME: the screen and what uiautomator sees, as shots/NAME.png and shots/NAME.xml.
shot() {
  adb exec-out screencap -p > "$OUT/shots/$1.png"
  dump
  cp "$OUT/ui.xml" "$OUT/shots/$1.xml"
}

# tap LABEL [--contains]: taps the item with this text or description; false when it isn't there.
tap() {
  dump
  local at
  at=$($UI find "$OUT/ui.xml" "$@") || return 1
  adb shell input tap $at
  sleep 1.5
}

# check_tap STEP LABEL [--contains]
check_tap() {
  local step=$1; shift
  if tap "$@"; then
    shot "$FLOW-$step"
    result OK "$step" "tapped $1" "$FLOW-$step.png"
  else
    shot "$FLOW-$step-missing"
    result FAIL "$step" "not on screen: $1" "$FLOW-$step-missing.png"
  fi
}

# check_text STEP TEXT [SECONDS]: the text is on screen, within SECONDS (default 5); says how long it took.
check_text() {
  local start=$SECONDS limit=${3:-5}
  while :; do
    dump
    if $UI find "$OUT/ui.xml" "$2" --contains > /dev/null; then
      shot "$FLOW-$1"
      result OK "$1" "shows $2 after $((SECONDS - start)) s" "$FLOW-$1.png"
      return
    fi
    [ $((SECONDS - start)) -ge "$limit" ] && break
    sleep 0.5
  done
  shot "$FLOW-$1"
  result FAIL "$1" "doesn't show $2 within $limit s" "$FLOW-$1.png"
}

# pref FILE KEY: a string the app keeps in files/datastore/FILE (a Preferences DataStore).
pref() {
  adb exec-out run-as "$PKG" cat "files/datastore/$1" > "$OUT/prefs.pb" 2> /dev/null
  $UI pref "$OUT/prefs.pb" "$2"
}

back() { adb shell input keyevent KEYCODE_BACK; sleep 1.2; }

# start_app: (re)starts the app from scratch, as tapping its icon after it was closed.
start_app() {
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$ACT" > /dev/null
  sleep 3
}

# rotate 0|1: portrait (0) or landscape (1).
rotate() {
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation "$1"
  sleep 3
}

rec_start() {
  adb shell screenrecord --bit-rate 6000000 --time-limit 170 "/sdcard/$1.mp4" &
  REC_PID=$!
  sleep 1
}

rec_stop() {
  adb shell pkill -INT screenrecord
  wait "$REC_PID" 2> /dev/null
  sleep 2
  adb pull "/sdcard/$1.mp4" "$OUT/video/" > /dev/null 2>&1
}

log "Installing $APK ($PKG)"
adb shell settings put global hide_error_dialogs 1
adb shell settings put global anr_show_background 0
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
# A fixed clock in the status bar, so screenshots only differ where the app does.
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter > /dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930 > /dev/null
adb install -r -g "$APK" || { result FAIL install "adb install failed"; exit 1; }
ACT=$(adb shell cmd package resolve-activity --brief "$PKG" | tail -1 | tr -d '\r')
adb logcat -c

# ================================================================== App flows
# Quick Settings' own checks. Everything here works without any permission granted, except the
# "granted" flow, which grants them the way the app's own instructions describe (adb) and then
# changes a real setting. The tiles in Quick Settings and the popups opened from them need
# Android's own panel, which the script can't drive: see docs/testing.md.

# check_no_text STEP TEXT [SECONDS]: the text is gone from the screen (within SECONDS, default 5).
check_no_text() {
  local start=$SECONDS limit=${3:-5}
  while :; do
    dump
    if ! $UI find "$OUT/ui.xml" "$2" --contains > /dev/null; then
      shot "$FLOW-$1"
      result OK "$1" "no longer shows $2" "$FLOW-$1.png"
      return
    fi
    [ $((SECONDS - start)) -ge "$limit" ] && break
    sleep 0.5
  done
  shot "$FLOW-$1"
  result FAIL "$1" "still shows $2 after $limit s" "$FLOW-$1.png"
}

# check_setting STEP TABLE KEY REGEX: Android's own value of a setting (adb shell settings get
# TABLE KEY, "null" when unset) matches REGEX.
check_setting() {
  local got
  got=$(adb shell settings get "$2" "$3" | tr -d '\r')
  if echo "$got" | grep -Eq "^($4)$"; then
    result OK "$1" "$2 $3 is $got"
  else
    result FAIL "$1" "$2 $3 is $got, expected $4"
  fi
}

# ------------------------------------------------------------------ start
# Nothing is allowed yet, so the banner about permissions shows. The Display section comes first.
FLOW=start
start_app
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS > /dev/null
check_text opens "Quick Settings" 30
check_text banner "Some tiles need a permission before they work." 10
check_text first-section "Display"
check_text popup-tile "Brightness, Screen timeout"

# ------------------------------------------------------------------ permissions and instructions
FLOW=pages
rec_start pages
check_tap banner-open "Open"
check_text permissions-title "Write secure settings"
check_text system-permission "Modify system settings"
check_text adb-guide "Grant it with adb"
# Turning the phone keeps the page (docs/testing.md, "Rotation").
rotate 1
check_text landscape-keeps-page "Write secure settings"
rotate 0
check_text portrait-keeps-page "Write secure settings"
check_tap back-button "Back"
check_text home-again "Display"
check_tap more "More options"
check_tap instructions "Instructions"
check_text adding-tiles "Adding tiles"
check_text defaults "Defaults"
back
check_text back-gesture-home "Display"
rec_stop pages

# ------------------------------------------------------------------ a popup and its set-up sheet
# The Screen tile opens its popup; the popup's tune button opens the sheet where the rows of the
# popup are chosen, and switching one off shows on the wide tile.
FLOW=popup
rec_start popup
check_tap open-popup "Screen" --contains
check_text popup-buttons "Reset" 10
check_text needs-system-permission "Allow changing system settings"
check_tap tune "Set up Screen"
check_text sheet "In the popup" 10
rotate 1
check_text landscape-keeps-sheet "In the popup"
# The screen is too short for the whole sheet in landscape: scrolling it brings Done into view.
adb shell input swipe 1200 800 1200 250 300; sleep 1
check_text landscape-done "Done"
rotate 0
check_text portrait-keeps-sheet "In the popup"
# A setting's sheet opened from here returns to this one, not to the main screen.
check_tap setting-sheet "Set up Rotation"
check_text setting-opens "Notification while changed"
back
check_text back-to-popup-sheet "In the popup"
check_tap row-off "Tap to wake" --contains
check_tap sheet-done "Done"
check_text row-gone-from-tile "Always-on display, Rotation"
check_no_text tile-lost-tap-to-wake "Tap to wake, Rotation"
# Put it back, so the other flows start from the defaults.
check_tap tune-again "Set up Screen"
check_tap row-on "Tap to wake" --contains
check_tap sheet-done-again "Done"
check_text row-back-on-tile "Tap to wake, Rotation"
rec_stop popup

# ------------------------------------------------------------------ granting the permissions
# What the instructions page tells a person to do: the adb command for secure settings, and
# "Modify system settings" (done here with appops instead of Android's settings page).
FLOW=granted
adb shell pm grant "$PKG" android.permission.WRITE_SECURE_SETTINGS
adb shell appops set "$PKG" WRITE_SETTINGS allow
start_app
check_text opens "Quick Settings" 20
check_no_text banner-gone "Some tiles need a permission before they work."
check_tap more "More options"
check_tap permissions "Permissions"
check_text all-allowed "Allowed"
back

# ------------------------------------------------------------------ changing a real setting
# With the permission granted, a switch in the popup changes Android's own setting, and Reset in
# the popup puts it back.
FLOW=setting
adb shell settings put secure doze_always_on 0
start_app
check_text opens "Quick Settings" 20
check_tap open-popup "Screen" --contains
check_text popup "Reset" 10
check_tap always-on "Always-on display" --contains
check_setting turned-on secure doze_always_on 1
check_tap reset "Reset"
check_setting reset-to-default secure doze_always_on "0|null"
check_tap done "Done"
check_text back-on-main "Display" 10

# ------------------------------------------------------------------ dark theme
FLOW=dark
adb shell cmd uimode night yes
sleep 3
check_text opens "Display" 10
check_tap open-popup "Screen" --contains
check_text popup "Reset" 10
check_tap done "Done"
adb shell cmd uimode night no
sleep 2

# ------------------------------------------------------------------ largest text
# Nothing may fall off the screen with the biggest font size: the menu and the tune button
# stay reachable.
FLOW=large-text
adb shell settings put system font_scale 2.0
start_app
check_text opens "Quick Settings" 20
check_tap more "More options"
check_tap permissions "Permissions"
check_text permissions-page "Modify system settings"
back
check_tap tune "Set up Screen"
check_text sheet "In the popup" 10
back
adb shell settings put system font_scale 1.0

# ------------------------------------------------------------------ Dutch
# The app's own language setting (Settings > System > Languages > App languages).
FLOW=dutch
adb shell cmd locale set-app-locales "$PKG" --locales nl-NL
start_app
check_text opens "Snelle instellingen" 20
check_text section "Scherm"
check_tap more "Meer opties"
check_tap permissions "Rechten"
check_text permissions-page "Beveiligde instellingen schrijven"
back
check_tap tune "Scherm instellen"
check_text sheet "In de pop-up" 10
check_tap sheet-done "Klaar"
adb shell cmd locale set-app-locales "$PKG" --locales ""

# ================================================================== End of the app flows

# ------------------------------------------------------------------ crashes
FLOW=health
adb logcat -d > "$OUT/logcat.txt"
if grep -E "FATAL EXCEPTION|ANR in $PKG" "$OUT/logcat.txt" > "$OUT/crashes.txt"; then
  result FAIL crashes "the app crashed or froze: see crashes.txt"
else
  result OK crashes "no crash or freeze in logcat"
fi
if adb shell pidof "$PKG" > /dev/null; then
  result OK running "the app still runs"
else
  result FAIL running "the app is gone"
fi

$UI report "$OUT/results.tsv" > "$OUT/README.md"
rm -f "$OUT/ui.xml" "$OUT/prefs.pb"
if grep -q "^FAIL" "$OUT/results.tsv"; then
  log "Some checks failed"
  exit 1
fi
log "All checks passed"
