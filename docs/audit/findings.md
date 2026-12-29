# Findings: Quick Settings, 2026-12-29 (eighth full audit)

Three other fresh reviewers (logic, screens in six languages, security and CI). Nothing Critical or
High, for the second round in a row.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| Q-75 | bug | A swiped-away notification came back once Android had stopped the app (the fix of Q-68 fell short) | Medium | CONFIRMED, code path, test | FIXED | `Dismissals`, `Notifications` |
| Q-76 | a11y | Changed rows in a popup were marked by color only (1.0:1 in light) and not for screen readers | Medium | CONFIRMED, measured | FIXED | `PanelScreen` |
| Q-77 | visual | "Notification while changed" stood on while Android blocks the app's notifications, without a word | Medium | CONFIRMED, screenshot | FIXED | `MainScreen` |
| Q-78 | text | The adb steps left out unzipping the download and opening the window in that folder | Medium | CONFIRMED | FIXED, six languages | strings |
| Q-79 | text | "Use current" didn't say that it replaces the popup's defaults | Medium | CONFIRMED | FIXED: clearer name; no undo | strings |
| Q-80 | visual | The Network popup never named Private DNS | Medium | CONFIRMED, screenshot | FIXED | `PanelScreen` |
| Q-81 | bug | A page change during a back gesture could leave the wrong page; a double tap on plus or Allow counted as Android's own no; a tune sheet reopened from Recents; "NaN" as animation scale crashed | Low | CONFIRMED, tests and code paths; Recents SUSPECTED | FIXED | `Motion`, `MainActivity`, `Device` |
| Q-82 | visual | Settings of a wide tile cut off; screen reader names for popups and steps; wrong genders and unclear words in four languages | Low | CONFIRMED | FIXED | several |
| Q-83 | data | Grayscale can bring back a color correction that was switched off in Android afterwards | Low | CONFIRMED, test | OPEN | `Catalog.Grayscale` |
| Q-84 | bug | A phone that stores "never" as screen timeout would show 2147483 seconds | Low | SUSPECTED | OPEN | `Duration` |
| Q-85 | visual | German popup buttons take two lines on a narrow phone; long names with a hyphen break oddly at large text; page titles on tablets don't line up; the X on Brightness means Auto; the check on an added tile gives no answer | Low | CONFIRMED | OPEN | several |
| Q-86 | CI | Secret scanning and Dependabot's security updates are switched off on GitHub | Low | CONFIRMED | OPEN, a setting for the owner | GitHub settings |

Still open and unchanged: Q-13, Q-37, Q-39, Q-52, Q-53, Q-55, Q-57, Q-58, Q-73 and Q-74.

# Findings: Quick Settings, 2026-12-29 (seventh full audit)

After the motion and Material 3 pass, three fresh reviewers (logic, screens, security and CI) read the
code without the earlier list. Nothing Critical or High.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| Q-59 | visual | Letting the back gesture go early showed both pages over each other; after a completed one the shade behind the page vanished in one frame | Medium | CONFIRMED, frames | FIXED | `Motion` |
| Q-60 | visual | Done closed a sheet without its slide | Medium | CONFIRMED, frames | FIXED | `MainScreen` |
| Q-61 | visual | In landscape a popup looked complete while rows were hidden | Medium | CONFIRMED, screenshot | FIXED | `PanelScreen` |
| Q-62 | visual | Rows without their permission looked usable | Medium | CONFIRMED, screenshot | FIXED | `PanelScreen` |
| Q-63 | bug | The app didn't notice the one-time command while it was open | Medium | CONFIRMED, code path | FIXED, to be tried on a phone | `AdbCommand` |
| Q-64 | visual | Tile names were cut off with large text | Medium | CONFIRMED, screenshot | FIXED | `MainScreen` |
| Q-65 | bug | Plus did nothing once Android stopped asking | Medium | SUSPECTED on a phone | FIXED, tested rule | `Asking`, `MainActivity` |
| Q-66 | data | Always-on display was read as off on phones where the maker has it on | Medium | CONFIRMED in Android's source, test | FIXED, to be tried on a phone | `Catalog.AlwaysOn` |
| Q-67 | CI | Actions pinned by tag, in the job that signs too (part of Q-14) | Medium | CONFIRMED (zizmor) | FIXED | workflows |
| Q-68 | bug | Swiped-away notifications came back (part of Q-19); closing the notification question opened Settings; the keyboard picker could open twice (Q-56); one failed read stopped the app following its settings (Q-54) | Low | CONFIRMED, code paths | FIXED | several |
| Q-69 | bug | Grayscale forgot the correction mode when correction was off meanwhile; Stay awake left out docks; a timeout of 90 seconds showed as 1 minute; the command missed the user number in a second profile | Low | CONFIRMED, tests | FIXED | `Catalog`, `Duration`, `Asking` |
| Q-70 | visual | No "Copied" before Android 13; a wrong button name and menu icon; content under a cutout or side navigation bar; wrapped buttons touching; a decimal point in languages with a comma; wording slips in German, French and Italian | Low | CONFIRMED | FIXED | several |
| Q-71 | CI | The release didn't check its certificate and used a shared cache; Dependabot had no waiting period | Low | CONFIRMED | FIXED | `release.yml`, `dependabot.yml` |
| Q-72 | security | The activity behind a tile's long press can be opened by any app; it only opens a settings page | Low | CONFIRMED | WON'T FIX, see decisions.md | manifest |
| Q-73 | CI | No required check on `main`; the emulator job may write to the repository; no checksums for libraries | Low | CONFIRMED | OPEN | GitHub settings, `emulator.yml` |
| Q-74 | visual | The bin removes a hostname without undo; "Use current" gives little feedback; settings a device lacks are still offered | Low | CONFIRMED | OPEN | several |

Still open and unchanged: Q-13, Q-37, Q-39, Q-52, Q-53, Q-55, Q-57 and Q-58.

# Findings: Quick Settings, 2026-12-23 (sixth full audit)

Three fresh reviewers for this app and two shared with Snoozer (security, screens) read the code
without the earlier list. Nothing Critical or High, for the second round in a row.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| Q-36 | data | "On" at the first start became normal for USB and wireless debugging, so Reset could switch them on (raised from Low) | Medium | CONFIRMED, test | FIXED for new installs; a default already stored stays | `Catalog.seeded` |
| Q-49 | data | The same for Night Light: first opened in the evening, Reset switched it on at noon | Medium | CONFIRMED, test | FIXED, as Q-36 | `Catalog.seeded` |
| Q-16 | data | A timeout without a button (30 s, 2 min) counted as changed from the start, could not be made normal, and was replaced by 1 minute (raised from Low) | Medium | CONFIRMED, test | FIXED | `Catalog.Timeout` |
| Q-38 | bug | Portrait and Landscape swapped on tablets that are landscape by nature (raised from Low) | Medium | CONFIRMED in Android's source (`DisplayRotation`), test | FIXED, to be tried on a tablet | `Catalog.Rotation` |
| Q-50 | bug | The wireless debugging tile stayed lit when Android switched it off at once (was part of Q-38) | Low | CONFIRMED in Android's source | FIXED, to be tried on a phone | `TileServices` |
| Q-51 | visual | A long hostname touched the edges of its row | Low | CONFIRMED, screenshot | FIXED | `PanelScreen` |
| Q-52 | data | A hostname that is only the default disappears when another default is chosen; the bin on a hostname that is in use or the default leaves the row standing | Low | CONFIRMED, test | OPEN | `PanelActivity` |
| Q-53 | bug | Three different animation scales become one after Reset | Low | CONFIRMED, test | OPEN | `Catalog.Animations` |
| Q-54 | bug | After a failed read of its settings file the app follows it again only after a restart | Low | SUSPECTED on a phone | OPEN | `SettingsRepository` |
| Q-55 | bug | In Vibrate the notification volume slider jumps back, though Android keeps the new volume | Low | CONFIRMED in Android's source | OPEN | `PanelScreen` |
| Q-56 | bug | The keyboard picker can open twice when the phone is turned meanwhile; quick taps can leave a notification with old text | Low | SUSPECTED | OPEN | `ActionActivity`, `Notifications` |
| Q-57 | security | An app that may draw over others can surround the debugging switch and lure a tap; a new computer still has to be allowed | Low | Path CONFIRMED, trick SUSPECTED | OPEN | `PanelActivity` |
| Q-58 | visual | At 200% text the timeout buttons differ in height and "Hochformat" is tiny; some icon buttons lack a long-press name | Low | CONFIRMED, screenshots | OPEN | `ConnectedChoice`, `MainScreen` |

Still open and unchanged: Q-13, Q-14 (one reviewer rates the unpinned actions Medium, because a
stolen signing key can't be replaced), Q-19, Q-20, Q-21, Q-37, Q-39 and the always-on part of Q-38.

# Findings: Quick Settings, 2026-12-23 (fifth full audit)

Three fresh reviewers for this app and two shared with Snoozer (security, screens) read the code
without the earlier list. Nothing Critical or High. The claims about Android were checked in
Android's source (releases 12, 14 and 16).

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| Q-40 | bug | On a device without a vibration motor the ringer offered Vibrate, which Android turns into Silent | Medium | CONFIRMED in Android's source (`AudioService`), test | FIXED | `Catalog`, `Setting` |
| Q-41 | a11y | With TalkBack or a keyboard the volume sliders did not move a full step and brightness could get stuck at its lowest | Medium | CONFIRMED, code path | FIXED, to be tried on a phone | `PanelScreen` |
| Q-42 | bug | An IP address was accepted as Private DNS hostname; Android needs a name, so there was no internet | Medium | CONFIRMED in Android's source, test | FIXED | `PrivateDns` |
| Q-43 | data | After the first start (or any change while the app was starting) the app could keep showing the old choices until the next change: a fault in DataStore 1.2.1 | Medium | CONFIRMED: 62 of 935 tries, a test, and DataStore's source | FIXED: DataStore 1.3.0, 0 of 37,000 tries | `libs.versions.toml`, `SettingsRepositoryTest` |
| Q-44 | bug | Touch vibration was shown as on when vibration is off as a whole; animations as normal when only one of the three was | Low | CONFIRMED, tests | FIXED | `Catalog` |
| Q-45 | bug | A removed hostname could be saved to the list again; a stored default the device can't do was still used | Low | CONFIRMED, tests | FIXED | `SettingsController` |
| Q-46 | visual | The unchosen buttons and slider tracks hardly stood out on the grey rows | Low | CONFIRMED, screenshot | FIXED, redrawn | `PanelScreen` |
| Q-47 | bug | The banner on the main screen also showed when only the notification permission was missing, which no tile needs; the popup's setup card gave a command without its instructions | Low | CONFIRMED, test | FIXED | `Tiles`, `PanelScreen` |
| Q-48 | visual | The layout for large text started just above 130%; the check button had no full name for screen readers; small wording slips in Dutch, German and French | Low | CONFIRMED | FIXED | `MainScreen`, strings |

Changed since the fourth audit: the "Night Light schedule" part of Q-38 is withdrawn, nothing in
Android's source supports it. The always-on part stays OPEN: the only effect is a wrong "off" until
the first tap. Q-13, Q-14, Q-16, Q-20, Q-21, Q-36, Q-37 and Q-39 are unchanged. Another app drawing
over the permission buttons is WON'T FIX: Android 12, the minimum, already blocks those taps.

# Findings: Quick Settings, 2026-12-23 (third and fourth full audit)

Four reviewers read the code without the earlier findings; claims about Android were checked in
Android's source (releases 12, 14, 16 and main).

| id | area | title | severity | evidence | status | where |
| --- | --- | --- | --- | --- | --- | --- |
| Q-11 | bug | Extra dim always read as off: it could not be switched off from the app and its intensity slider never showed | High | CONFIRMED in Android's source (`Settings.java`, `SettingsProvider.java`), test | FIXED (the app follows what it wrote last), to be tried on a phone | settings/Catalog.kt |
| Q-12 | CI | A pull request from a fork skipped tests and lint when its branch was named `claude/…` | Medium | CONFIRMED | FIXED | ci.yml |
| Q-15 | docs | The privacy policy listed shortcut choices that are no longer stored; the design notes named two timeout buttons instead of three | Low | CONFIRMED | FIXED | PRIVACY.md, docs/design.md |
| Q-13 | security | The Stay awake and Screen timeout tiles work on the lock screen | Low | CONFIRMED, code path | OPEN: proposal in report.md | settings/Tiles.kt |
| Q-14 | CI | Actions pinned by tag; the emulator workflow has write access to the repository next to a third-party action; signing secrets not in a GitHub Environment; no waiting period for Dependabot | Low | CONFIRMED (zizmor) | OPEN | workflows |
| Q-16 | data | A screen timeout the app does not offer (15 s, 2 min, 10 min) is replaced by 1 min at the first tap on the tile | Low | CONFIRMED, tested as intended | OPEN: for the owner | SettingsController.toggleTimeout |
| Q-17 | data | Grayscale off forgets a color correction mode that was chosen but switched off | Low | CONFIRMED | FIXED in the fourth audit | settings/Catalog.kt |
| Q-18 | bug | The ringer tile does nothing while Do Not Disturb holds the phone silent, without saying so | Medium | CONFIRMED in Android's source | FIXED in the fourth audit: opens the volume panel | settings/Catalog.kt, tile/TileServices.kt |
| Q-19 | performance | Notifications are posted again with the same content at every change; the first read of the settings file blocks the start for up to a second (Q-5) | Low | CONFIRMED, code path | OPEN | notify/Notifications.kt |
| Q-20 | visual | German at 200% text: long words break without a hyphen and tile labels end in an ellipsis | Low | CONFIRMED, screenshots | OPEN | several |
| Q-21 | bug | Tiles do not update while the shade stays open (live updates were removed at the owner's request on 2026-11-09) | Low | CONFIRMED | WON'T FIX: owner's choice | tile/TileServices.kt |

## Fourth full audit, the same day

Six new reviewers (bugs, Android behaviour, security, visual, CI, and the third audit's own fix) and
one more on the fixes. "Fixed" means tested on the JVM or read in Android's source, not tried on a phone.

| id | area | title | severity | evidence | status |
| --- | --- | --- | --- | --- | --- |
| Q-22 | bug | On Android 17 the ringer tile and the ringer's Reset in a notification are silently ignored | High | CONFIRMED in Android's documentation | FIXED: goes through a window |
| Q-23 | data | Choosing another Private DNS hostname lost the one typed in Android | Medium | CONFIRMED, test | FIXED |
| Q-24 | bug | Touch vibration can't be switched on after Android's Settings switched it off | Medium | CONFIRMED in Android's source, test | FIXED: shows off, opens Android's page |
| Q-25 | bug | Tap to wake stuck on an old value on phones that use the other key | Medium | CONFIRMED, test | FIXED |
| Q-26 | bug | Reset offered without the permission it needs | Medium | CONFIRMED | FIXED |
| Q-27 | bug | Extra dim shown as on after a restart | Medium | CONFIRMED in Android's source, test | FIXED |
| Q-28 | bug | Extra dim slider partly outside Android's range before Android 16 | Medium | CONFIRMED in Android's source, test | FIXED |
| Q-29 | a11y | Choices read as checkboxes instead of one of several | Medium | CONFIRMED | FIXED |
| Q-30 | visual | "Use current" gave no sign that it worked | Medium | CONFIRMED | FIXED: greyed out once stored |
| Q-31 | text | French used "Sonnerie" for two settings | Medium | CONFIRMED | FIXED |
| Q-32 | bug | Hostname in capitals selected no row; the add dialog stayed over another popup | Low | CONFIRMED | FIXED |
| Q-33 | security | Unreadable extras from another app crashed two screens | Low | CONFIRMED | FIXED |
| Q-34 | privacy | Hostname shown on the tile while locked | Low | CONFIRMED | FIXED |
| Q-35 | a11y | Sliders read as "0.4"; popup title not a heading | Low | CONFIRMED | FIXED |
| Q-36 | data | The first start stores USB debugging "on" as normal, so Reset can switch it on | Low | CONFIRMED | OPEN: proposal in report.md |
| Q-37 | security | Another app can open a popup through the long-press screen (it changes nothing by itself) | Low | CONFIRMED | OPEN |
| Q-38 | bug | Always-on default from the phone maker, Night Light schedule, tablets that are landscape by nature, stale wireless debugging tile | Low | CONFIRMED | OPEN |
| Q-39 | visual | Rows without permission look half enabled; French "Désactivé" cut on a small screen with large text; a failed "add tile" says nothing | Low | CONFIRMED | OPEN |

## Earlier audits (checked again, unchanged)

| id | area | title | severity | status | file:line |
| --- | --- | --- | --- | --- | --- |
| Q-1 | tiles | Debugging/Private DNS toggles have no lock-screen guard | Low | FIXED | tile/TileServices.kt (AppTileService.onClick, ~50-75) |
| Q-2 | panel | Volume sliders not refreshed by hardware keys (keys = emptyList()) | Low | FIXED | settings/Catalog.kt (volume Levels); PanelActivity observers |
| Q-3 | tiles | Tap-to-wake reads only doze_tap_gesture; may show ON on non-Pixel | Low | FIXED | settings/Catalog.kt (TapToWake, ~75-90) |
| Q-4 | a11y | Compose Sliders have no accessible name | Low | FIXED | PanelScreen.kt (~350, 380, 486) |
| Q-5 | startup | runBlocking on main thread up to 1000 ms | Low | WON'T FIX (by design, see decisions) | data/SettingsRepository.kt:118-121 |
| Q-6 | tiles | Grayscale off resets daltonizer to 12, not the earlier mode (documented) | Low | FIXED | settings/Catalog.kt |
| Q-7 | data | A damaged settings file crashes the app at every start | Medium | FIXED | data/SettingsRepository.kt |
| Q-8 | privacy | The Private DNS hostname shows on the lock screen, and Reset works there without unlocking | Medium | FIXED | notify/Notifications.kt |
| Q-9 | tiles | Stay awake replaces the chargers the user chose with every charger | Low | FIXED | settings/Catalog.kt |
| Q-10 | a11y | Switch and radio rows in the popups don't tell a screen reader whether they are on | Medium | FIXED | ui/panel/PanelScreen.kt |
| QS-2 | visual | Done disappears from the popups with large text (German, 200%) | High | FIXED | ui/panel/PanelScreen.kt |
| QS-3 | visual | "Landscape" breaks into "Landscap-e" at normal text size | Medium | FIXED | ui/theme/ConnectedChoice.kt |
| QS-4 | visual | On a highlighted row the unchosen buttons and the slider track are invisible (light theme) | Medium | FIXED | ui/panel/PanelScreen.kt |
| QS-5 | visual | Large text: permission rows and banner squeezed to a few letters per line, broken app title | Low | FIXED | ui/main/MainScreen.kt |

## Q-1
Toggling USB debugging, wireless debugging and Private DNS from a tile while locked. SystemUI normally gates this; not verified. Fix: `if (isLocked) unlockAndRun { ... }`.
## Q-2
Open popup does not follow hardware volume changes. Fix: list the volume Settings keys or register a volume receiver.
## Q-3
Missing key counts as true. Fix: also read `double_tap_to_wake`.
## Q-4
Add `semantics { contentDescription }` or `Modifier.semantics` tied to the label.
## Q-5
Blocks first frame on a slow disk (ANR risk small). Fix: load asynchronously with a default.
## Q-6
Store the previous mode before enabling.

## Verified sound
- ShortcutActivity indexOf(-1) path returns null safely.
- Hostname validation for Private DNS.
- Defaults validated via isValid.
- Permission checked before every write.
- All PendingIntents immutable; exported surface limited to tiles and two activities with no risky input.
- Backup contains only backed_up_settings.
- String parity complete.
- No secrets in history; release workflow uses secrets only in the release job.
