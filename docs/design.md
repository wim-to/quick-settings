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
  centred bold title, one group of rows shaped like the app's tiles (20dp outer corners, 4dp
  where rows meet, 2dp apart), every row that differs from its default highlighted in `primaryContainer`, like the connected
  network. The screen timeout is
  connected toggle buttons `1 min | 5 min | 30 min` (neither selected for another value, shown as text),
  always-on display and tap to wake are switches,
  and Settings / Reset / Done at the bottom. The title and these buttons stay in view while the rows scroll. It sits in the middle of the screen, like the native
  dialog, in a floating window that dims the app behind it. It appears without an opening
  animation: Android is still closing the shade at that moment, and both movements together
  looked like a flash.
- Main screen: a section per popup under a heading (Label Large in `primary`, lined up with the
  icons in the tiles), its wide tile
  above its single tiles in two columns, all shaped like Quick Settings tiles (`AppShapes.Item`,
  `surfaceContainer`, lit in `primary`) and showing only their name; a wide tile also lists the settings its popup
  bundles (Body Small, at most two lines). Each tile has a tune button (opens a
  `ModalBottomSheet`: a popup's rows with checkboxes, or a setting's default as connected
  buttons and its notification switch; see "Grouped look") and a plus (a check once added). Permissions (with the adb steps) and Instructions are pages behind the overflow menu.
  Steps are numbered in primary-coloured circles, like Snoozer's guides. No settings, so no Theme or Dynamic color choice: it follows the
  phone's light/dark setting and always uses dynamic colours.
- Setup needed (a permission missing) shows as a `secondaryContainer` card above the popup's
  rows (the same tone as the main screen's permission banner; it was `tertiaryContainer` until
  2026-12-05, a second colour for the same notice), and the rows it unlocks are disabled; the popup still works for the rest. The main
  screen shows the missing permission with an Allow button or the adb steps.
- Design kit (`ui/theme/`): `Shapes.kt`, `Tiles.kt` and `TilePosition.kt` (tiles and groups),
  `TopBars.kt` (large bold title, Back button) and `SettingsKit.kt` (pages, sections, switch,
  choice rows). No loading or empty screens, so the app has no kit files for those.

## Grouped look

The owner liked the look of another app of theirs (rows on rounded tiles, bold titles) and asked
for it here, with this app's own colours and icon (2026-12-04).

- Tiles: rows and blocks of content sit on tiles in `surfaceContainer` on the lighter page
  (`surface`). Tiles that belong together form a group: 20dp corners on the outside, 4dp between
  two tiles, 2dp apart, 16dp from the edge of the screen. No divider lines.
- Text: row titles are Title Medium. A section label is Label Large in `primary` and starts
  where the text inside the tiles starts. Screen titles are bold (Title Large SemiBold in the
  theme): the home bar, the sheets and the popups.
- Permissions and Instructions are pages with a large bold title that shrinks into the bar on
  scroll, and a Back arrow in a round container. The three dots on the home page stay a plain
  icon button.
  - Permissions: one group with the three permissions (each with an icon, what it is for, and a
    check once allowed or the Allow button), then "Grant it with adb" as a section with the
    guide on one tile.
  - Instructions: each guide is a section, its numbered steps on one tile. The page opens with a
    drawing of Android's Quick Settings (`ui/theme/QuickSettingsIllustration.kt`): the top of a
    phone with four tiles, three of them this app's in the primary colour. It is the one
    illustration in the app, because adding tiles happens outside it; it is drawn with the
    theme's colour roles and hidden from screen readers.
- Tune sheets take the page colour (`surface`), so their tiles look the same as on a page. A
  popup's sheet lists its rows as one group under "In the popup". A setting's sheet is one
  group: the default, then "Notification while changed" as a switch row.
- A default with two to four options is a row of connected buttons. The Private DNS default can
  have more (every saved hostname), so it is a row that shows the value and opens a list to
  pick from. No dropdown text fields.
- Where connected buttons get less than 120dp each (scaled with the text size; a three-way choice in a tile popup), they
  use 8dp side padding and the chosen one shows only its fill, without the check, so a word
  never breaks in the middle ("Port-rait" before 2026-12-05). A single word that still doesn't fit
  shrinks ("Landscape", since 2026-12-22).
- In a popup the unchosen buttons and the rest of a slider's track are always in `surface`: their usual
  `secondaryContainer` is nearly the color of the row, highlighted or not.
- Names of tiles and rows hyphenate, so a long word breaks in the right place.
- From 130% text a popup's connected buttons take the full width of the row, and a short value ("30 min") stays on one line.
- Where a popup has more rows than fit, the edge of the list is straight with a thin `outlineVariant`
  line; a rounded edge means the list ends there.
- A row that differs from its default has a dot on its icon besides its color.
- A row whose permission is missing is drawn at Material's 38% as a whole.
- With large text the buttons under a popup or sheet wrap, so Done stays in reach, and a button beside
  a text (the permission banner and rows) goes below it.
- Switches show a check in the thumb while on.
- The popups keep their own two tones: the window in `surfaceContainer` and its rows in
  `surfaceContainerHighest`. A popup floats over another app, dimmed behind it, and in the dark
  theme a window in the page colour would hardly stand apart. Its rows use the tile shape.
- The app has no settings screen, so there is no settings list to split into pages.
- Material 3 Expressive components, experimental ones included (decisions.md, 2026-12-05).

## Motion and depth

`ui/theme/Motion.kt` holds how things change; colors use the theme's motion scheme.

- Pages: shared axis X (300 ms). The back gesture shrinks the page and shows the main page behind it
  under a light scrim.
- Sheets: a popup's sheet and a setting's sheet change inside the same sheet, with the same shared axis.
- A tile or row that changes state fades to its new color. Icon buttons change shape while pressed
  and show their name on a long press.
- Popups open without an animation and don't animate their height (their window would resize each frame).
- Depth comes from tones, not shadows. Only the overflow menu, which floats over tiles, has Material's shadow.
- The main page's bar takes `surfaceContainerLow` once tiles scroll under it, like the other pages.
