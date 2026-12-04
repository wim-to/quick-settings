Full audit of Quick Settings, 2026-12-04. Areas: functional bugs, visual bugs, architecture, account and data security.

# Counts

| Severity | Found | Fixed | Open or proposal |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 0 | 0 | 0 |
| Medium | 0 | 0 | 0 |
| Low | 6 | 0 | 6 |

# Findings

Details of each finding (what happens, how it is reached, evidence) are in `docs/audit/findings.md`.

| Id | Title | Severity | Evidence | Status | Note |
| --- | --- | --- | --- | --- | --- |
| Q-1 | Debugging/Private DNS toggles have no lock-screen guard | Low | SUSPECTED | **OPEN** | Low: not fixed in this audit |
| Q-2 | Volume sliders not refreshed by hardware keys (keys = emptyList()) | Low | CONFIRMED | **OPEN** | Low: not fixed in this audit |
| Q-3 | Tap-to-wake reads only doze_tap_gesture; may show ON on non-Pixel | Low | SUSPECTED | **OPEN** | Low: not fixed in this audit |
| Q-4 | Compose Sliders have no accessible name | Low | CONFIRMED | **OPEN** | Low: not fixed in this audit |
| Q-5 | runBlocking on main thread up to 1000 ms | Low | CONFIRMED | **OPEN** | Low: not fixed in this audit |
| Q-6 | Grayscale off resets daltonizer to 12, not the earlier mode (documented) | Low | CONFIRMED | **OPEN** | Low: not fixed in this audit |

# Proposals

None.

# Visual pass

62 emulator screenshots on `main`: light, dark, landscape, largest text, Dutch.

| id | what | severity | status |
| --- | --- | --- | --- |
| QS-1 | The set-up sheet opened half: Done and "Use current" sat under the edge of the screen, and in landscape Done was out of sight. The sheet now opens in full, which puts both buttons on the screen in portrait. In landscape the screen is too short for the whole sheet: it scrolls to Done, and the emulator flow checks that. | Medium | FIXED |

Not judged: the single-setting sheets, the Private DNS list, the popup over another app.

# Verified sound

- ShortcutActivity indexOf(-1) path returns null safely.
- Hostname validation for Private DNS.
- Defaults validated via isValid.
- Permission checked before every write.
- All PendingIntents immutable; exported surface limited to tiles and two activities with no risky input.
- Backup contains only backed_up_settings.
- String parity complete.
- No secrets in history; release workflow uses secrets only in the release job.

# Residual risks

Nothing was run on a device. Whether the debugging and Private DNS tiles can be toggled from the lock screen (Q-1) was not checked.

# Gates, baseline and final

| Gate | Baseline | Final |
| --- | --- | --- |
| Script tests | 36 pass | 36 pass (untouched) |
| Android tests and lint | green on main (CI) | CI on this pull request |
