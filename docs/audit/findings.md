# Findings: quick-settings
Q-1 to Q-6: audit of 2026-12-04. The rest: second audit, 2026-12-22.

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
