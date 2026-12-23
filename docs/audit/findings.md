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
