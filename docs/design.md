# Design of Quick Settings

This app's own design choices. They apply to this app only (see CLAUDE.md, "Decisions stay in this repository"). Everything not covered here follows Material 3 (the material-design-3-ui skill).

Quick Settings (formerly Screener) is Snoozer's sister app.

- Colours: Android's own Material 3 dynamic colours (from the wallpaper), like Quick Settings
  itself. The app has no fixed palette of its own (owner's choice, 2026-11-09).
- Icon: Android's Settings cogwheel (Material `settings`, without its centre hole) with a
  light blue → blue → violet gradient (`#4FC3F7` → `#3D7BFF` → `#5B4FD9`) and a white lightning
  bolt, on a plain white background. The shape is scaled 2.6× from 24dp and then 1.0331× about the
  centre, so its furthest point is 26.3 units from the middle of the 108 canvas, the same padding
  as the app's other icons. The themed layer cuts the bolt out. The four launcher shortcut icons sit on the
  same white background with the same padding. The app is never shown on a plate in itself.
- Tile and notification icons are Material 3 icons: `smartphone` (Screen tile), `dns` (Private
  DNS tile and notification), `brightness_medium` and `timer` (the display notifications).
- Signature element: the Screen popup, laid out like Android's Quick Settings Internet dialog: a
  centred title, one group of rows (24dp outer corners, 4dp where rows meet,
  2dp apart), manual brightness highlighted in `primaryContainer` like the connected network (the other
  rows are never highlighted: their control already shows the state). The screen timeout is a
  segmented button `1 min | 30 min` (neither selected for another value, shown as text),
  always-on display and tap to wake are switches,
  and Settings / Done at the bottom. It sits in the middle of the screen, like the native
  dialog, in a floating window that dims the app behind it. It appears without an opening
  animation: Android is still closing the shade at that moment, and both movements together
  looked like a flash.
- Main screen: a section per popup under a heading (Title Small in `primary`), its wide tile
  above its single tiles in two columns, all shaped like Quick Settings tiles (`AppShapes.Item`,
  lit in `primary`) and showing only their name; a wide tile also lists the settings its popup
  bundles (Body Small, at most two lines). Each tile has a tune button (opens a
  `ModalBottomSheet`: a popup's rows with checkboxes, or a setting's default as segmented
  buttons and its notification switch) and a plus (a check once added). Permissions (with the adb steps) and Instructions are pages behind the overflow menu.
  Steps are numbered in primary-coloured circles, like Snoozer's guides. No settings, so no Theme or Dynamic color choice: it follows the
  phone's light/dark setting and always uses dynamic colours.
- Setup needed (a permission missing) shows as a `tertiaryContainer` card above the popup's
  rows, and the rows it unlocks are disabled; the popup still works for the rest. The main
  screen shows the missing permission with an Allow button or the adb steps.
- Design kit: only `Shapes.kt`. No navigation, loading or empty screens, so the app has no other
  kit files.
