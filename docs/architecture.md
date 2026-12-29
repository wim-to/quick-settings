# Architecture

## This app
Quick Settings adds five popup tiles and fifteen single tiles, and a main screen that shows them
all the way Quick Settings draws them: a section per popup, its wide tile with the single tiles
below, each with a tune button (set it up) and a plus (add it).

**The catalogue** (`settings/Catalog.kt`, plain Kotlin, tested): every setting the app can
change, where Android keeps it and what it needs.

| Popup | Setting | Where Android keeps it | Permission | Default |
| --- | --- | --- | --- | --- |
| Screen | Brightness (auto / manual + slider) | `System` `screen_brightness_mode`, `screen_brightness` | Modify system settings | phone's* |
| Screen | Screen timeout (1, 5, 30 min) | `System` `screen_off_timeout` | Modify system settings | phone's* |
| Screen | Always-on display | `Secure` `doze_always_on` (missing until someone touched it: then the phone maker's choice, `Device.alwaysOnByDefault`) | adb | phone's* |
| Screen | Tap to wake | `Secure` `doze_tap_gesture` (Pixel) + `double_tap_to_wake` (AOSP) | adb | phone's* |
| Screen | Rotation (auto / portrait / landscape) | `System` `accelerometer_rotation`, `user_rotation` (counted from the screen's natural direction, which is landscape on many tablets: `Device.landscapeByNature`) | Modify system settings | phone's* |
| Color | Night Light + warmth | `Secure` `night_display_activated`, `night_display_color_temperature` (2596–4082 K) | adb | Off |
| Color | Extra dim + intensity | `Secure` `reduce_bright_colors_activated`, `reduce_bright_colors_level` (write only: Android refuses the read, so the app shows what it wrote last, and off after a restart; strength 25–90 before Android 16, a percentage from 16 on) | adb | phone's* |
| Color | Grayscale | `Secure` `accessibility_display_daltonizer_enabled` + `accessibility_display_daltonizer` = 0 | adb | phone's* |
| Color | Color inversion | `Secure` `accessibility_display_inversion_enabled` | adb | phone's* |
| Sound | Ringer (sound / vibrate; vibrate only with a vibration motor) | `AudioManager.ringerMode` (mirrored in `Global` `mode_ringer`) | none | phone's* |
| Sound | Media, ring, notification, alarm volume (sliders) | `AudioManager` stream volumes | none | (none) |
| Sound | Touch vibration | `System` `haptic_feedback_enabled` (off too while `haptic_feedback_intensity` is 0, which only Android's Settings can change) | Modify system settings | phone's* |
| Sound | Pop-up notifications | `Global` `heads_up_notifications_enabled` | adb | phone's* |
| Developer | USB debugging | `Global` `adb_enabled` | adb | Off |
| Developer | Wireless debugging | `Global` `adb_wifi_enabled` | adb | Off |
| Developer | Animations (off / 0.5× / 1×) | `Global` `window_animation_scale`, `transition_animation_scale`, `animator_duration_scale` | adb | phone's* |
| Developer | Stay awake while charging | `Global` `stay_on_while_plugged_in` (every charger: 7, or 15 with docks from Android 13 on) | adb | phone's* |
| Network | Private DNS (off / automatic / a hostname, not an IP address) | `Global` `private_dns_mode`, `private_dns_specifier` | adb | phone's* |

\* The first start takes the phone's value as the default (`Catalog.seeded`,
`SettingsController.seedDefaults`), so what the owner always has doesn't light up after installing.
Not for USB debugging, wireless debugging and Night Light: they may be on only at that moment, and
"on" as a default would make Reset switch them on. A value in the column is the app's fallback, used
when the phone has a value the app doesn't offer (3× animations). A timeout can always be the
default, also one without a button (2 minutes). "adb" is `WRITE_SECURE_SETTINGS`, granted once with adb.

- **Settings model** (`settings/`): `Setting` is a `Toggle`, a `Choice` (options as text) or a
  `Level` (slider 0..1); toggles and choices are `Tracked` (they have a default). They read and
  write through `Device`: `RawSettings` (Android's tables as text) and `Audio`, both faked in
  the tests. `PrivateDnsSetting` is a tracked setting of its own ("off", "opportunistic",
  "hostname:<name>"; the default "hostname" means any). `Group` lists each popup's rows;
  `TileId` every tile and what a tap does (`TileKind`). `SettingsController` holds the rules:
  what differs from its default, reset, toggle, cycle, timeout default ↔ long, Private DNS
  hostname ↔ Automatic.
- **Defaults** (`settings/Defaults.kt`, `data/SettingsRepository.kt`): the user's defaults (only
  those that differ from the app's), whether each setting notifies (falling back to the per-popup
  choice of earlier versions), the rows each popup leaves out, the
  saved hostnames and the seeded flag, in the backed-up DataStore `backed_up_settings`. Which tiles are added lives in
  `device_state` (not backed up). Both are `StateFlow`s, read once at start. A damaged file starts
  empty instead of crashing the app; the phone's values then become the defaults again.
- **What was there before** (`Memory` in `settings/Device.kt`): the color correction mode that was on
  before grayscale, the chargers Stay awake was on for, how tap to wake was, whether Quick Settings
  switched extra dim on, and a hostname just removed, so switching back doesn't lose them. Kept in
  `device_state`.
- **Tiles** (`tile/TileServices.kt`): one `AppTileService` subclass per tile; the class names are
  how Android remembers a tile (`ScreenTileService` and `DnsTileService` are the old names). A
  popup tile is lit while something in it differs from its default and names it; a switch tile
  while on; a cycle tile (rotation, ringer, animations) and the timeout tile while not at their
  default. A tile without the permission it needs opens the main screen. A popup tile only counts the
  rows its popup shows. Long-press
  (`TilePreferencesActivity`): a popup tile opens Android's settings page, a single tile its popup.
  Keyboard and Volume go through the invisible `action/ActionActivity`, and from Android 17 on the
  ringer tile too (`TileId.needsWindow`): Android ignores ringer changes from an app without a window. When Android
  refuses a change (the ringer on Silent, touch vibration), the app shows where it can be changed:
  the volume panel or the sound settings. On the lock screen the USB
  debugging, wireless debugging and Private DNS tiles (`Catalog.guarded`) ask to unlock first.
- **Popups** (`ui/panel/`): one floating activity for every `Group`, styled like Android's Internet
  dialog, with the rows the user chose. Rows that differ from their default are highlighted. The
  tune button opens the popup's tune sheet on the main screen; Reset puts back every setting the popup shows. Network has radio rows for Off, Automatic and each hostname, with add and
  remove.
- **Shortcuts** (`settings/Shortcuts.kt`, `shortcut/ShortcutActivity.kt`, `res/xml/shortcuts.xml`
  plus a debug copy): four static launcher shortcuts, one per popup but Developer: Screen, Color,
  Sound and Network, each with its popup's name and icon (#24). Each opens its popup. Quick Tap can
  start them too. Their ids and actions keep the names from when each had a fixed setting, so
  shortcuts on a home screen or set as Quick Tap keep working; the shortcut choices stored by
  earlier versions (`shortcut.<slot>`) are removed on the next write.
- **Main screen** (`ui/main/`): a section per `Category` (`TileId.sections`): the popup's wide
  tile (its name, with the settings its popup shows under it, so it reads as a group, #25), then its single tiles, each drawn like a Quick Settings
  tile with its live state. A tap opens the popup; + adds the tile (Android 13+, a check once
  added); the tune button opens a bottom sheet (`SetUp`). A popup's sheet chooses its rows, each
  with its own tune button; a setting's sheet sets its default and its notification. Tiles show
  only their name and light up like in Quick Settings; a heading names each section. No hint text
  above the tiles (#25): the Instructions page explains adding them. A banner shows while a permission is missing. The overflow
  menu opens Permissions (with the adb guide, from Snoozer) and Instructions.
- **Notifications** (`notify/Notifications.kt`): one per popup while a setting in it that notifies
  differs, listing those settings, with a Reset button for them, in a channel per popup (`display` and `private_dns`
  keep their old ids). For Network and Developer (`Catalog.guarded`) the lock screen shows only that
  something changed when Android hides sensitive content, and Reset asks to unlock first.
- **Keeping in step**: `QuickSettingsApp` watches every catalogue key with a `ContentObserver`
  while the process runs, and the tiles, popups and main screen re-read them whenever they are
  shown, so changes made in Android's Settings show up too. Volumes aren't in those tables: an open popup
  listens for Android's volume broadcast.

## Structure
```
app/src/main/kotlin/<package>/
  QuickSettingsApp.kt      Application: repository, controller, settings observer, sync().
  settings/                The model (plain Kotlin, tested): Catalog, Setting, Group, Tiles,
                           Defaults, PrivateDns, SettingsController, BrightnessCurve.
  system/                  AndroidRawSettings and AndroidAudio: the Android side of the model.
  data/                    SettingsRepository: DataStore for defaults and added tiles.
  notify/                  One notification per popup, and its Reset button.
  shortcut/                The invisible target of the launcher shortcuts.
  action/                  The invisible activity for the Keyboard and Volume tiles.
  tile/                    The tiles, and the long-press trampoline.
  ui/Labels.kt             Names, icons and value texts of settings, popups and tiles.
  ui/main/                 The main screen: MainActivity (state, permissions) and MainScreen (Compose).
  ui/panel/                The popups: PanelActivity (state) and PanelScreen (Compose).
  ui/theme/                Theme.kt (Android's dynamic colours, bold titles) and the design kit:
                           Shapes, Tiles, TilePosition (tested), TopBars, SettingsKit.
app/src/main/res/
  values/strings.xml       All user-visible text (English, the default).
  values-xx/strings.xml    Dutch, French, German, Spanish and Italian. Every string must exist in every language.
app/src/test/kotlin/       JVM unit tests (mirrors the main package structure).
scripts/                   Release helpers (Python/Java) and the emulator tests
                           (emulator-flows.sh, emulator_ui.py), with their own tests.
.github/workflows/         ci.yml (every PR), emulator.yml (started by hand),
                           release.yml (signed releases).
```

## Conventions
- **Single `app` module.** Split into modules only if the app grows large; record it in `decisions.md`.
- **Logic in plain Kotlin classes** with no `Context`, `View` or Compose types, so it can be
  tested on the JVM. Example: `settings/SettingsController.kt`, tested with a fake `RawSettings`.
- **UI state**: small screens use `rememberSaveable`. When a screen gets real logic or data,
  add a `ViewModel` (`androidx.lifecycle:lifecycle-viewmodel-compose`) that exposes a
  `StateFlow<UiState>` and calls into the plain-Kotlin logic. Record it in `decisions.md`.
- **Navigation**: the main screen's two extra pages (Permissions, Instructions) are a saved
  page state with a back handler, not Navigation Compose (see `decisions.md`). With more
  screens, use Navigation Compose.
- **Persistence**: Jetpack DataStore (version already in the catalog). Wrap it behind a small
  repository interface so logic tests can use a fake. Decide per value whether it is backed up
  (see "Backup" below).
- **No network, analytics, crash reporting or ads** unless the owner agreed (see `CLAUDE.md`),
  in which case update `PRIVACY.md`.
- **Strings** in resources only; plurals via `<plurals>`.
- **Versions** of libraries only in `gradle/libs.versions.toml`.
- **App identity** (`applicationId`/`namespace`) only in `app/build.gradle.kts` (`appId`).

## Backup
Android backs up app data to the user's Google account (if they turned backup on) and copies it
to a new phone during set-up. The app decides which files take part, in
`app/src/main/res/xml/data_extraction_rules.xml` (`cloud-backup` = Google account,
`device-transfer` = new phone). The rule is an **allow list**: only listed files are copied, so a
new file is never backed up by accident.

- **Backed up:** settings the user chose and would want back after a reset or on a new phone
  (theme, layout, toggles, names). Keep them in one DataStore named `backed_up_settings`
  (`preferencesDataStore(name = "backed_up_settings")`), which the rules already list.
- **Not backed up:** sign-in tokens, passwords and API keys (security, and keys encrypted with the
  Android Keystore can't be read on another phone anyway); state that only means something on this
  phone (a running job, notification IDs, "switched on right now"); settings that only work after
  a permission or set-up on this phone; copies of data an online service can download again; caches
  (Android never backs up `cacheDir` and `noBackupFilesDir`). Keep these in another DataStore file.
- Android rules work per **file**, not per key. Moving a value from one file to another in an app
  that is already released needs a `DataMigration` (see Snoozer's `MoveKeysMigration`).
- `BackupRulesTest` checks both sections list exactly the settings file. Change the test together
  with the rules, and update `PRIVACY.md` when what is backed up changes.
- **minSdk below 31:** Android 8-11 ignore `data_extraction_rules.xml` and read
  `android:fullBackupContent` instead. Add `res/xml/backup_rules.xml` with the same `include` lines,
  point `fullBackupContent` at it in the manifest, and let `BackupRulesTest` check it too.
- To test on a phone: change a setting, then open Settings, search for "Backup" and tap **Back up now**. Uninstall the app and install the same APK again: the
  setting comes back. Restore only works for an APK signed with the same key.
