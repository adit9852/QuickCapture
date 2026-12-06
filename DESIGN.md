# QuickCapture — Design Spec

This file is the source of truth for design tokens and screen layouts. The app follows it.
Screenshots of the result are in `docs/screenshots/`.

## 1. Look

Cute, soft, Pixel-like. Lavender ground, one pastel per item type, big round corners,
a rounded variable font, thin round-capped line icons. The pen dialog is always pure black.

## 2. Color tokens

Dynamic color (Material You) is used on Android 12+ when the setting is on (default).
Otherwise the fallback palette below is used. Type pastels are the same in both cases.

| Role                 | Light     | Dark      |
|----------------------|-----------|-----------|
| background           | `#FBF8FF` | `#14121A` |
| surface              | `#FFFFFF` | `#1D1A24` |
| surfaceContainer     | `#F2ECFA` | `#26222F` |
| surfaceContainerHigh | `#E9E1F5` | `#312C3B` |
| onSurface            | `#1D1A24` | `#E9E3F2` |
| onSurfaceVariant     | `#4A4458` | `#CAC3D6` |
| outline              | `#7A7289` | `#948DA3` |
| outlineVariant       | `#CFC6DC` | `#494456` |
| primary              | `#6750C4` | `#CDBEFF` |
| onPrimary            | `#FFFFFF` | `#32207A` |
| primaryContainer     | `#E7DFFF` | `#4A3A9B` |
| onPrimaryContainer   | `#22105C` | `#E7DFFF` |
| error                | `#B3261E` | `#F2B8B5` |

Item-type pastels (container / content):

| Type     | Light container | Light content | Dark container | Dark content |
|----------|-----------------|---------------|----------------|--------------|
| Idea     | `#FFE9A8`       | `#5C4300`     | `#4D3F0F`      | `#FFE9A8`    |
| Task     | `#C4F0D4`       | `#0B4F2C`     | `#14472C`      | `#C4F0D4`    |
| Shopping | `#FFD6C2`       | `#6B2A0E`     | `#5A2A14`      | `#FFD6C2`    |
| Reminder | `#CBE4FF`       | `#0B3D6B`     | `#123F66`      | `#CBE4FF`    |
| Voice    | `#FFD3E4`       | `#6B1238`     | `#5C1B38`      | `#FFD3E4`    |

Pen dialog / voice recorder (always, both modes): card `#000000`, text `#FFFFFF`,
hint `#A6A0B3`, hairline `#2A2733`, scrim `#000000` at 55%. Selected chips use the
light pastel container with its content color; unselected chips are `#1D1A24` with `#E9E3F2` text.
Save button: `#CDBEFF` with `#22105C` text.

All text/background pairs above are ≥ 4.5:1.

## 3. Type

Font: **Google Sans Flex** (OFL, bundled, variable; roundness axis `ROND` = 100).
Widget text uses the system font because home-screen widgets cannot load app fonts.

| Style        | Size/Line | Weight |
|--------------|-----------|--------|
| Display      | 32/40     | 600    |
| Title large  | 22/28     | 600    |
| Title medium | 18/24     | 600    |
| Body large   | 16/24     | 400    |
| Body medium  | 14/20     | 400    |
| Label large  | 14/20     | 600    |
| Label small  | 12/16     | 500    |
| Quick-write field | 22/30 | 500   |

All sizes are `sp` and scale with the system font size.

## 4. Shape, spacing, size

- Radius: 12 (small), 16 (chips in widget rows), 20 (list cards), 28 (dialogs, widget), 32 (sheets), full (chips, buttons, search).
- Spacing scale: 4, 8, 12, 16, 24, 32.
- Touch targets: 48dp minimum in the app. Widget action buttons are 48dp tall and share the width equally.
- Icons: 24dp, 2dp stroke, round caps and joins, no fill (play/pause/stop are filled).

## 5. Icons (24×24 viewBox, stroke 2, round)

| Name     | Path data |
|----------|-----------|
| pen      | `M4 20l1-4L16.5 4.5a2.12 2.12 0 0 1 3 3L8 19l-4 1z` `M14.5 6.5l3 3` |
| mic      | `M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3z` `M5.5 11a6.5 6.5 0 0 0 13 0` `M12 17.5V21` |
| box      | `M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z` |
| task     | box + `M8.5 12.5l2.5 2.5 4.5-5.5` |
| cart     | `M3 4h2.2l2.3 10.5h9.6L19.5 7H6.3` `M8 19a1 1 0 1 0 2 0a1 1 0 1 0-2 0` `M15 19a1 1 0 1 0 2 0a1 1 0 1 0-2 0` |
| bell     | `M6 16v-5a6 6 0 0 1 12 0v5l1.5 2h-15L6 16z` `M10 20.5a2 2 0 0 0 4 0` |
| bulb     | `M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.2 1 2.1h5c0-.9.4-1.6 1-2.1A6 6 0 0 0 12 3z` `M10 19.5h4` |
| pin      | `M9 4h6l-1 6 3 3v1H7v-1l3-3-1-6z` `M12 14v6` |
| search   | `M5 11a6 6 0 1 0 12 0a6 6 0 1 0-12 0` `M15.5 15.5L20 20` |
| settings | `M4 7h9` `M17 7h3` `M13 7a2 2 0 1 0 4 0a2 2 0 1 0-4 0` `M4 17h3` `M11 17h9` `M7 17a2 2 0 1 0 4 0a2 2 0 1 0-4 0` |
| trash    | `M5 7h14` `M10 4h4` `M7 7l1 12a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1l1-12` |
| close    | `M6 6l12 12` `M18 6L6 18` |
| back     | `M19 12H5` `M11 6l-6 6 6 6` |
| share    | `M12 15V4` `M8 8l4-4 4 4` `M5 14v4a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-4` |
| clock    | `M4 12a8 8 0 1 0 16 0a8 8 0 1 0-16 0` `M12 8v4l3 2` |
| calendar | `M5 6h14a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1z` `M4 10h16` `M8 4v4` `M16 4v4` |
| camera   | `M5 8h2.5l1.5-2h6l1.5 2H19a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1z` `M9 13.5a3 3 0 1 0 6 0a3 3 0 1 0-6 0` |
| image    | `M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z` `M4.5 16.5l4-4 3.5 3.5 2.5-2.5 5 5` `M14.5 9a1 1 0 1 0 2 0a1 1 0 1 0-2 0` |
| sparkle  | `M10.5 4l1.7 4.8L17 10.5l-4.8 1.7L10.5 17l-1.7-4.8L4 10.5l4.8-1.7L10.5 4z` `M18.5 15v4` `M16.5 17h4` |
| check    | `M5.5 12.5l4.5 4.5 8.5-10` |
| play (filled)  | `M8 5.5v13a1 1 0 0 0 1.5.86l10.5-6.5a1 1 0 0 0 0-1.72L9.5 4.64A1 1 0 0 0 8 5.5z` |
| pause (filled) | `M7 5h3v14H7z` `M14 5h3v14h-3z` |
| stop (filled)  | `M7 7h10v10H7z` |

Logo ("Dot"): a 48×48 squircle in `primary` with two round eyes, a small smile and a
sparkle at the top right, all in `onPrimary`.
Squircle `M24 4c12 0 20 4 20 20s-8 20-20 20S4 40 4 24 12 4 24 4z`, eyes r=2.6 at (18,22) and (30,22),
smile `M19 29c2.5 3 7.5 3 10 0` (stroke 2.6), sparkle `M36 8v6` `M33 11h6` (stroke 2.2).

## 6. Widget

One container, radius 28, `surface` background, 8dp padding.

- **Action row** (48dp tall): `[logo] pen mic task cart bell`. Each action is a pill
  filled with its type pastel (pen = primaryContainer). Buttons share width equally.
  - width < 180dp: pen, mic, task only (keeps each target ≥ 36dp wide)
  - width 180–259dp: all five actions, no logo
  - width ≥ 260dp: logo + all five actions
- **Item rows** (44dp tall each, beneath the action row): type icon in a 28dp pastel circle
  (tasks and shopping show a tappable checkbox instead), one line of text (ellipsis),
  time on the right (label small, onSurfaceVariant). Done items are struck through at 60% opacity.
- Number of rows = how many fit the height, up to 6. Never clipped.
  Heights: 40dp → actions only, then 112 / 156 / 200 / 244 / 288 / 332dp → 1 to 6 rows.
  On a Pixel 10a: 2×1 → actions only; 4×2 → 3 rows; 4×3 → 5–6 rows.
- Empty: "Nothing yet. Tap the pen to capture a thought."
- **Background** (Settings > Widget): Plain, six colour washes, or the user's photo.
  A picture is drawn in three layers: picture, veil in the `surface` colour, content.

  | Picture      | Veil, light | Veil, dark |
  |--------------|-------------|------------|
  | Colour wash  | 22%         | 62%        |
  | User's photo | 50%         | 56%        |

  With "See-through widget" on, the picture itself is drawn at 86%. The photo is blurred unless
  "Soften the photo" is off. Over a picture, time stamps use `onSurface`.

  Colour washes (diagonal gradient, then three glows):

  | Name    | Gradient              | Glows                           |
  |---------|-----------------------|---------------------------------|
  | Dawn    | `#FFD9C7` → `#F3C7EA` | `#FFE9A8` `#FFB3C7` `#D9C8FF`   |
  | Lagoon  | `#BDEBFF` → `#C9D6FF` | `#A5F0DD` `#9CC9FF` `#E2D5FF`   |
  | Blossom | `#FFD3E4` → `#FFE6D6` | `#FFB5CF` `#FFF0C2` `#E5C6FF`   |
  | Meadow  | `#CFF5D8` → `#E9F7C0` | `#A6EAC4` `#FFF3B0` `#BDE8F5`   |
  | Dusk    | `#D9CCFF` → `#F3C6F0` | `#B6B1FF` `#FFC2DC` `#C2E0FF`   |
  | Sunset  | `#FFCBA8` → `#FFB3BF` | `#FFE19A` `#FF9F9F` `#E8B9FF`   |

## 7. Pen quick-write dialog

Transparent activity over the home screen, 55% black scrim. Card docked above the keyboard:
pure black, radius 28, 20dp padding, 12dp side margin.

1. Text field: 22sp, white, hint "What's on your mind?", auto-focused, grows to 6 lines then scrolls.
2. Reminder row (only when Reminder is selected): date pill + time pill (sky pastel).
3. Photo row (only when photos are attached): 64dp thumbnails, radius 12, each with a remove dot.
4. Chip row: Idea · Task · Shopping · Reminder (wraps onto a second line if needed).
5. Bottom row: handwriting, camera and gallery icon buttons, "Draft restored" hint when a draft
   came back, **Save** pill on the right (disabled until there is text or a photo).

Tapping outside or pressing back closes it and keeps the text as a draft.

## 8. Voice recorder

Same black card. States: permission explanation → recording (timer 40sp, live bar waveform in
voice pink, Stop & save pill, Discard text button) → closes on save.

## 9. Main app

- **Glows**: Home, Detail and Settings have soft radial glows at the top that fade into the
  background (left, right, lower middle; each fades to nothing at its edge). Home uses
  `primaryContainer`, voice pink and idea yellow at 70%; Detail uses the pastel of the note's
  type at 60%; Settings uses `primaryContainer` and voice pink at 45%. Decorative only.
- **Home**: large title with logo, a greeting line under it ("Good evening · 12 notes",
  body medium, onSurfaceVariant), settings icon, pill search field, filter chips
  (All, Ideas, Tasks, Shopping, Reminders, Voice) that scroll out to the screen edges,
  list of cards (radius 20, surface), pen FAB (primaryContainer, radius 20).
  When there are both pinned and other notes, each group gets a label ("Pinned", "Others":
  label large, primary). Once the list is scrolled it fades out under the status bar.
- **Item card**: 40dp pastel circle with type icon (checkbox for task/shopping), text up to 3 lines,
  meta line (time · reminder time · voice length · photo count), pin button, hairline outline
  (`outlineVariant` at 40%). Voice notes get a play/pause button. Beside a drawing or photos the
  badge and pin sit level with the first line. Photos (radius 14, up to 360dp wide in all):
  one is shown 16:9, two side by side at 4:3, three as squares; the third shows "+N" when
  there are more. Swipe either way to delete; snackbar with Undo.
- **Empty state**: big Dot logo on a pastel blob, "Nothing here yet", one line of help, "Write something" button.
- **Detail/edit**: glow in the type's pastel (changes with the type chips, 350ms);
  back, pin, delete in the top bar; type chips; big text field; writing-help
  pills (Fix mistakes, Summarise: sparkle icon, primaryContainer, only on phones with an
  on-device model); photo row (96dp thumbnails with remove dots) and Camera / Gallery pills;
  reminder pills; voice player; Done toggle; Save.
- **Photo viewer**: full screen, black right up to the screen edges. Swipe between photos, pinch or double-tap to zoom,
  close button and "2 / 5" at the top.
- **Writing-help sheet**: bottom sheet with a sparkle title. Progress line while working; then
  the suggestion in a `surfaceContainerHigh` box (radius 20) with its buttons (Fix: Cancel /
  Use this; Summary: Replace note / Add to top). Last line: "Runs on this phone. Your note is
  not sent anywhere."
- **Settings**: Theme (System / Light / Dark), Dynamic color, Widget background (72dp tiles,
  radius 18, selected tile has a 3dp primary ring and a check), photo picker row, Soften the
  photo, See-through widget, Writing help status, Exact alarms status + fix button,
  Notifications status + fix button, Export all as text, About (offline, no accounts).
  The list scrolls on behind the gesture bar and ends above it.

## 10. Motion

- Dialog card slides up 24dp and fades in (200ms).
- Screens in the main app (Home, Detail, Settings) swap with a fade: the old one fades out in
  120ms, the new one fades in over 220ms while growing from 97%. Home keeps its scroll position.
- List items animate placement; checkbox ticks with a spring scale.
- Waveform bars follow microphone amplitude at 20 fps.
