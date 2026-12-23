# Inventory: Quick Settings, 2026-12-23

- Screens: main screen (tiles, defaults, permissions, notifications, hostnames), five popups (Screen, Color, Sound, Network, Developer), the keyboard picker and unlock helper activities.
- Exported: MainActivity; TilePreferencesActivity (QS_TILE_PREFERENCES); 20 tile services behind BIND_QUICK_SETTINGS_TILE.
- Not exported: ShortcutActivity, PanelActivity, ActionActivity, ResetReceiver. All PendingIntents immutable.
- Android settings read and written: 26 keys in System, Secure and Global (table in `docs/architecture.md`), plus the audio service.
- Storage: DataStore `backed_up_settings` (defaults, notification and popup choices, hostnames; backed up) and `device_state` (added tiles, remembered values; not backed up).
- Permissions: WRITE_SETTINGS, WRITE_SECURE_SETTINGS (adb), POST_NOTIFICATIONS. No network.
- Untrusted input: values other apps or the user put in Android's settings, a restored backup, intents to the two exported activities.
- CI: `ci.yml`, `emulator.yml`, `release.yml`, Dependabot.
