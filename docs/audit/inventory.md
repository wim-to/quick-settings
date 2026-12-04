# Inventory: quick-settings
- Exported: MainActivity; TilePreferencesActivity (QS_TILE_PREFERENCES, opens settings or internal PanelActivity); 20 tile services guarded by BIND_QUICK_SETTINGS_TILE.
- Not exported: ShortcutActivity, PanelActivity, ActionActivity, ResetReceiver.
- PendingIntents: all immutable.
- Storage: DataStore backed_up_settings (backed up); device_state (added tiles) not backed up.
- Permissions: write-settings style permissions; every write checks permission first (AndroidRawSettings.put).
- minSdk 31, minify on, no network.
