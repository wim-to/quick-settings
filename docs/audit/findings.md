# Findings: quick-settings
No Critical, High or Medium findings.

| id | area | title | severity | status | file:line |
| --- | --- | --- | --- | --- | --- |
| Q-1 | tiles | Debugging/Private DNS toggles have no lock-screen guard | Low | SUSPECTED | tile/TileServices.kt (AppTileService.onClick, ~50-75) |
| Q-2 | panel | Volume sliders not refreshed by hardware keys (keys = emptyList()) | Low | CONFIRMED | settings/Catalog.kt (volume Levels); PanelActivity observers |
| Q-3 | tiles | Tap-to-wake reads only doze_tap_gesture; may show ON on non-Pixel | Low | SUSPECTED | settings/Catalog.kt (TapToWake, ~75-90) |
| Q-4 | a11y | Compose Sliders have no accessible name | Low | CONFIRMED | PanelScreen.kt (~350, 380, 486) |
| Q-5 | startup | runBlocking on main thread up to 1000 ms | Low | CONFIRMED | data/SettingsRepository.kt:118-121 |
| Q-6 | tiles | Grayscale off resets daltonizer to 12, not the earlier mode (documented) | Low | CONFIRMED | settings/Catalog.kt |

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
