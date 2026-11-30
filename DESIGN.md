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

## 7. Pen quick-write dialog

Transparent activity over the home screen, 55% black scrim. Card docked above the keyboard:
pure black, radius 28, 20dp padding, 12dp side margin.

1. Text field: 22sp, white, hint "What's on your mind?", auto-focused, grows to 6 lines then scrolls.
2. Reminder row (only when Reminder is selected): date pill + time pill (sky pastel).
3. Chip row: Idea · Task · Shopping · Reminder (wraps onto a second line if needed).
4. Bottom row: "Draft saved" hint on the left when a draft was restored, **Save** pill on the right
   (disabled until there is text).

Tapping outside or pressing back closes it and keeps the text as a draft.

## 8. Voice recorder

Same black card. States: permission explanation → recording (timer 40sp, live bar waveform in
voice pink, Stop & save pill, Discard text button) → closes on save.

## 9. Main app

- **Home**: large title with logo, settings icon, pill search field, filter chips
  (All, Ideas, Tasks, Shopping, Reminders, Voice), list of cards (radius 20, surface),
  pen FAB (primaryContainer, radius 20).
- **Item card**: 40dp pastel circle with type icon (checkbox for task/shopping), text up to 3 lines,
  meta line (time · reminder time · voice length), pin button. Voice notes get a play/pause button.
  Swipe either way to delete; snackbar with Undo.
- **Empty state**: big Dot logo on a pastel blob, "Nothing here yet", one line of help, "Write something" button.
- **Detail/edit**: back, pin, delete in the top bar; type chips; big text field; reminder pills;
  voice player; Done toggle; Save.
- **Settings**: Theme (System / Light / Dark), Dynamic color, Exact alarms status + fix button,
  Notifications status + fix button, Export all as text, About (offline, no accounts).

## 10. Motion

- Dialog card slides up 24dp and fades in (200ms).
- List items animate placement; checkbox ticks with a spring scale.
- Waveform bars follow microphone amplitude at 20 fps.
