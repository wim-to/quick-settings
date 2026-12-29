# Testing

## Automatic (CI, on every pull request and push to `main`)

**Pull requests from a Claude session** (branch `claude/…` in this repository; a pull request from a fork always runs them) skip the tests and lint and only
build, because the session ran them before opening the pull request (`CLAUDE.md`). They run on
every push to `main`, on Dependabot's and on other pull requests. The release workflow doesn't run
them again: it checks that CI passed on the commit it releases.

| Check | Command | Catches |
|---|---|---|
| Script tests | `python3 -m unittest discover -s scripts/tests` | Version maths, keystore-secret decoding, the emulator tests' screen reader |
| Unit tests | `./gradlew testDebugUnitTest` | Logic bugs in plain-Kotlin classes (`app/src/test/`) |
| Lint | `./gradlew lintDebug` | Android API misuse, missing translations, accessibility, hard-coded text, … (errors fail the build) |
| Debug build | `./gradlew assembleDebug` | Compile errors; produces the APK to test on the phone |
| Release build | `./gradlew assembleRelease` | Problems caused by R8 minification / resource shrinking |
| Emulator tests (by hand only) | `scripts/emulator-flows.sh` (own workflow, see below) | The real app on an Android emulator: it opens, pages and popup work, rotation, dark mode, largest text, Dutch, one real setting changes, no crash |

Reports (test results, lint HTML) are attached to every CI run as the `reports` artifact, also
when the run fails.

Run all of it locally before pushing:
```sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
python3 -m unittest discover -s scripts/tests
```

### Writing unit tests
- Every logic change gets a test. Put logic in plain Kotlin classes (no Android types) and test
  them with JUnit in `app/src/test/kotlin/`, mirroring the package. See `SettingsControllerTest`.
- Test names describe behaviour in words: `` fun `tap stops at the maximum`() ``.
- No instrumented/UI tests (AndroidX Test, Compose UI tests). What needs a device goes in the
  emulator tests below.

## Emulator tests

Unit tests run on the JVM; some bugs only show on a real phone (a gesture on a slow frame, a
screen that loses its state when the phone turns). For those, `.github/workflows/emulator.yml`
("Emulator tests") starts an Android 14 emulator (Pixel 6). It runs **only when started**:
Actions → Emulator tests → Run workflow on a branch, or a Claude Code session starts it when a
change needs a device (see `CLAUDE.md`). A run takes 10 to 15 minutes. It installs the debug APK
and runs `scripts/emulator-flows.sh`, which taps through the app with `adb` and checks what is on
screen with `uiautomator` (`scripts/emulator_ui.py`, tested in `scripts/tests/`). It checks:

- **start**: the app opens, the banner about missing permissions and the Display section show;
- **pages**: the banner's Open button leads to Permissions, which keeps its page when the phone
  turns to landscape and back; ⋮ opens Instructions; Back and the back gesture return home;
- **popup**: the Screen tile opens its popup (with the cards asking for the permissions), its tune
  button opens the set-up sheet (which survives rotation), a setting's sheet opened from there
  returns to it with Back, and switching a row off there removes
  it from the wide tile; it is switched back on afterwards;
- **granted**: the permissions are granted the way the app's instructions say (adb; the system
  one with `appops`), the banner goes away and Permissions shows "Allowed";
- **setting**: a switch in the popup (Always-on display) changes Android's own setting, and Reset
  puts it back;
- dark mode, the largest font size, and Dutch as the app's language;
- no crash or freeze in the log, and the app still runs at the end.

Every step keeps a screenshot (and what uiautomator saw), and the pages and popup flows a video.
Results: the job summary, the `emulator-results` artifact, and the branch
`emulator-results/<branch>` (README.md with every check, `shots/`, `video/`, `logcat.txt`), which
can be read on GitHub without downloading anything. These branches are overwritten on every run;
delete old ones whenever you like.

**Not covered:** the tiles in Android's Quick Settings shade (adding one, tapping or long-pressing
it), Android's own settings pages that the app opens, the launcher shortcuts, and the
notifications with their Reset button. They belong to the system UI, which the script can't drive
reliably; check them by hand (list below). A possible later step is to start the popup and
settings activities directly with `adb shell am start` where the manifest allows it.

Add a flow under "App flows" in `scripts/emulator-flows.sh` for every fix a person can see. The
helpers above it (`check_tap`, `check_text`, `check_no_text`, `check_setting`, `pref` for a
DataStore value, `rotate`, `rec_start`/`rec_stop`) work for every app.

To run them yourself, start an emulator (Android Studio → Device Manager), then from the
repository root:

```sh
./gradlew assembleDebug
bash scripts/emulator-flows.sh
```

The emulator on GitHub's runners is slow and sometimes stalls. When a check fails, look at its
screenshot first: a screen that was still loading is a timing problem in the script (give
`check_text` more seconds), not a bug in the app.

## Manual (on the phone)

What automation can't check: how it looks and feels on a real device. For each pull request (before or after it is merged: merging only waits for green CI),
install the debug APK (see README, "Testing a pull request") and follow the steps in the pull request
description. In addition, check every now and then (always before a release). The emulator
tests' screenshots already show dark mode, rotation, Dutch and the largest text on an emulator;
these checks are about how it looks on your own phone:

- [ ] The app starts, and the changed screen looks right.
- [ ] **Dark mode**: switch the phone's dark theme on/off. Text stays readable.
- [ ] **Rotation** (if auto-rotate is on): the screen still works and keeps its state (the popup keeps working).
- [ ] **Language**: Settings → System → Languages → App languages → this app → Nederlands.
      All text is translated.
- [ ] **Large text**: Settings → Display → Font size at maximum. Nothing is cut off.
- [ ] **Back** gesture/button behaves as expected.
- [ ] After a release: install the release APK over the previous release. It updates without
      losing data.
- [ ] **Main screen**: no hint text on top; a section per popup: its wide tile, listing the
      settings in its popup under its name, then its tiles, all with their live state. A tap opens the popup; + offers to add the tile, a check shows once it is in Quick
      Settings. The banner shows while a permission is missing; ⋮ opens Permissions and
      Instructions.
- [ ] **Lock screen**: with the phone locked, tap the USB debugging or Private DNS tile: Android asks
      to unlock before anything changes. Another tile, such as Rotation, works at once.
- [ ] **Ringer**: tap the Ringer tile: sound and vibrate alternate (Android 17: the shade closes). With
      the phone on Silent, a tap opens the volume panel.
- [ ] **TalkBack or a keyboard**: a volume slider moves one step at a time; brightness leaves its
      lowest point.
- [ ] **Volume keys**: open the Sound popup and press them: the slider moves along.
- [ ] **Popup tiles**: with everything at its default the tile is off and says "Default";
      change one setting and it lights up and names it. Reset puts it back. Long-press opens
      Android's matching settings page.
- [ ] **Set up**: a tile's tune button sets its default (the tile lights up or goes off at once),
      and its notification. A wide tile's tune button chooses the popup's rows (the
      last one can't be switched off); "Use current values as defaults" takes every value as it is now. The tune
      button in a popup opens the same sheet in the app.
- [ ] **Back gesture**: on Permissions or Instructions, drag slowly from the edge: the page shrinks with
      the main screen behind it; let go early and it slides back without a jump. In a setting's sheet opened from a
      popup's sheet, Back returns to the popup's sheet.
- [ ] **Brightness**: drag the slider while auto brightness is on: auto switches off and the
      level follows the slider. The X brings auto back.
- [ ] **Single tiles**: each switches its setting; Rotation, Ringer and Animations step through
      their choices. Keyboard opens the keyboard picker, Volume the volume panel.
- [ ] **Private DNS**: the tile switches hostname ↔ Automatic. In the Network popup, add a
      hostname, pick it, and remove a hostname that isn't in use.
- [ ] **Notifications**: a popup shows one while a setting that notifies differs; its Reset
      button puts those back. Swipe it away: it stays away until something else changes.
- [ ] **One-time command**: keep Permissions or a popup open while you run it: the screen follows
      within a second.
- [ ] **Shortcuts**: touch and hold the app icon; Screen, Color, Sound and Network each open
      their popup (no Developer). A shortcut on the home screen or set as Quick Tap does the same.
- [ ] **Changes made elsewhere** (Android's Settings) show up in the tile, popup and notifications.

## Reading a crash from a release build
Release builds are minified, so stack traces show short names like `a.b.c`. Download
`<app>-<version>-mapping.txt` from the matching GitHub Release and decode the trace with R8's
`retrace` (Android SDK `cmdline-tools/latest/bin/retrace`):
```sh
retrace <app>-<version>-mapping.txt stacktrace.txt
```
Or ask Claude Code to do it: give it the stack trace and the version.
