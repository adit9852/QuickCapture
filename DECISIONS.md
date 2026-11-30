# Decisions

Non-obvious choices made while building QuickCapture, with the reason for each.

## Process

1. **Token spec first.** `DESIGN.md` fixes colours, type, shapes, icons and screen layouts
   before any code, so the app, the widget and the icon set all follow the same rules.

## Project setup

4. **Kept the package `com.example.quickcapture`.** It is the Android Studio template's id.
   Change `applicationId` before publishing.
5. **minSdk 26** (template had 24), compileSdk/targetSdk 37 as the brief asks.
5a. **Compose BOM 2026.09.00, not the newest (2026.11.01).** The newest needs compileSdk 37.1,
    which was not installed on the build machine. Install platform 37.1, set `compileSdk` to it and bump
    `composeBom` in `gradle/libs.versions.toml` to move up. All other libraries are the latest stable.
6. **Manual dependency injection** (`AppContainer` on the `Application`). The app has one
   database, one settings store and a few helpers; Hilt would add build time and no clarity.
7. **No navigation library.** Three screens (home, detail, settings) are switched with a saved
   state value and `BackHandler`.
8. **Own icon set as vector drawables** instead of `material-icons-extended`. That library is
   deprecated and large, the widget and notifications need XML drawables anyway, and the
   same paths are used in the design canvas, so design and app match exactly.
9. **Google Sans Flex bundled** (OFL licence in `licenses/`). Downloadable fonts would need
   Play services and a network; bundling keeps the app fully offline. Costs about 3.9 MB.
10. **`MediaRecorder` / `MediaPlayer`** from the platform for voice notes. No media library needed.

10a. **Public app ID is `io.github.adit9852.quickcapture`.** Set before the first public release,
    because changing it later would make the app a different app for everyone who installed it.
    The code keeps its original package name.
10b. **Release builds use standard whole-app shrinking.** The project template's package-scoped
    optimisation built an APK that crashed on launch. Keep rules were added for the classes
    WorkManager and Glance create by name; without them the release widget never left its
    loading spinner. Both problems only show in a release build, so test that build, not debug.
10c. **Releases are signed with a key kept outside the repository** and published as GitHub
    Releases with a fixed file name, so the README's download link always points at the latest.

## Data

11. **One `items` table** for all five types, with nullable `reminderAt`, `audioPath`,
    `audioDurationMs`. One list, one query, simple sorting.
12. **Sort is `pinned DESC, createdAt DESC`**, done in SQL. Done items stay in place
    (struck through) so the list does not jump when you tick something.
13. **Delete with Undo** removes the row at once and re-inserts it (same id) on Undo. The audio
    file is removed only after the snackbar goes away. Orphaned audio files are swept on app start,
    which covers process death during the Undo window.
14. **Repository is the only writer.** Every write calls one `onChanged` hook that refreshes the
    widget, so the widget cannot miss a change.
15. **Backups disabled** (`allowBackup=false`). "All data stays on the device" rules out cloud backup.

## Widget

16. **Glance with `SizeMode.Responsive`** and 16 fixed sizes (the platform limit). Heights are
    exactly "action row + N item rows" for N = 0..6, so the widget always shows as many 44dp rows as
    fit and never clips. On a Pixel 10a a 4x2 widget shows 3 items. The brief's "3x2 = 2 items,
    4x2 = 3 items" assumes different heights for the same row count; here the count follows the
    real height, so a 3x2 on the same phone also shows 3.
17. **Narrow widgets show fewer actions.** Five 48dp buttons do not fit in a 2-cell width.
    Below 180dp the row shows pen, mic and task; from 180dp all five; from 260dp also the logo.
    A 2×1 widget on a Pixel is about 180dp wide, so it normally shows all five.
18. **Widget action buttons share width equally** and are 48dp tall. On the smallest sizes a
    button can be narrower than 48dp; the alternative was clipping.
19. **Widget uses the system font.** Glance cannot load bundled fonts.
20. **Widget reads Room directly** through a Flow inside `provideGlance`, and the repository also
    calls `updateAll` after each write. Updates land well under a second.
21. **Check-off from the widget** uses a Glance `ActionCallback` (no activity launch).
22. **Checkbox / cart / bell on the widget** open the same quick-write dialog with that type
    preselected. Widgets cannot host text input.

22a. **See-through widget background, on by default** (Settings > Look). The background keeps the
    theme colour at 80% (light) or 72% (dark) opacity: a misty, frosted look where the wallpaper is a soft hint behind the widget. (60% / 50% was tried first and felt too transparent.) Fully
    transparent was rejected: item text would sit straight on the wallpaper and become unreadable
    on busy pictures. The time stamps switch to the stronger text colour in this mode.

## Quick-write dialog

23. **Translucent activity with its own task affinity** and `excludeFromRecents`, so it floats over
    the home screen and does not drag the main app into view.
24. **Draft is stored in DataStore** (text + type) whenever the dialog stops without saving, and
    cleared on save. It survives process death.
25. **Reminder default time is the next full hour.** One tap to save is still possible.
25a. **Type chips wrap onto a second line** when they do not fit (narrow phones, large fonts)
    instead of scrolling sideways, so every type stays visible.
26. **Voice is not a chip in the pen dialog.** The brief lists four chips; voice has its own mic button.

## Handwriting (S Pen)

26a. **S Pen support is a handwriting pad inside the pen dialog, not inside the widget.**
    Home-screen widgets cannot receive pen strokes, and apps may not open a window when the pen
    is pulled out. So the widget's buttons open the dialog as before, and the dialog reacts to
    the pen.
26b. **A stylus switches to the pad by itself.** The first hover or touch from a stylus tool
    shows the pad. If the user then taps the keyboard button, the pen stops switching back for
    that session, so the two never fight.
26c. **The pad works on every phone, with a finger too** (squiggle button). No Samsung SDK and
    no device check: the standard Android stylus events are enough, and nothing breaks elsewhere.
26d. **Ink is saved as a picture, not converted to text.** Handwriting recognition needs a
    downloaded model, which would break the offline, no-internet promise. Samsung's own
    "S Pen to text" still works in the normal text field for people who want text.
26e. **A handwritten note is a normal item with a picture.** It keeps its type (so it can be a
    task or a reminder), shows the drawing in the list and detail, and is named
    "Handwritten note" unless text was typed first. Database version 2 adds one column with a
    migration; existing notes are untouched.
26f. **An unfinished drawing is not kept as a draft.** Only typed text is.

## Voice notes

27. **Recording happens in a dialog activity, not a foreground service.** If you leave the dialog,
    the recording stops and is saved. Simple and predictable; no ongoing notification needed.
28. **AAC in `.m4a`, 44.1 kHz mono 96 kbps**, stored in `filesDir/voice/`.
29. **Permission flow:** friendly explanation first, then the system prompt. If permanently
    denied, the dialog offers a button to app settings.

29a. **Voice notes are named by on-device speech recognition only.**
    `SpeechRecognizer.createOnDeviceSpeechRecognizer` (Android 13+) is fed the finished recording
    through a pipe, so nothing is uploaded and the "no internet" promise holds. The note is saved
    first as "Voice note" and renamed a moment later; if the user renames it in between, their
    name wins. No setting: when recognition or the language model is missing it does nothing.
29b. **The title comes from the last partial result when the final result is empty.** The Pixel
    recogniser on Android 17 sends the words as partial results and then an empty final bundle.
29c. **Only the first 20 seconds are transcribed**, resampled to 16 kHz mono. A title needs no more.

## Reminders

30. **No `USE_EXACT_ALARM`.** Play policy limits it to alarm and calendar apps. The app declares
    `SCHEDULE_EXACT_ALARM`, checks `canScheduleExactAlarms()`, and otherwise falls back to
    `setAndAllowWhileIdle` (may be a few minutes late). Settings shows the status and a fix button.
31. **Alarms are rescheduled** on boot, app update, and when the exact-alarm permission changes.
    Clock or timezone changes need nothing: the alarms use wall-clock time and the system adjusts them.
    A reminder whose time passed while the phone was off fires as soon as it boots.
32. **Notification has a "Done" action** and opens the item when tapped.
33. **Notification permission (Android 13+)** is requested when the user first picks Reminder.
    If denied, the reminder is still saved and Settings shows how to enable notifications.

## Extras

34. **Export all as text** uses the system share sheet (plain text). No storage permission.
35. **Quick-settings tile "Quick add"** opens the pen dialog.

## Testing

36. **Repository tests use a fake DAO** on the plain JVM. Fast and independent of Robolectric's
    SDK support. ViewModel tests use a fake repository and `kotlinx-coroutines-test`.
37. **UI test targets the quick-write composable** with injected callbacks, so it does not depend
    on the keyboard or a database. It needs a device or emulator to run.
38. **Manual pass on the Pixel 10a emulator (Android 17, API 37).** Checked: add widget from the
    picker, pen dialog over the home screen, draft restore, tick-off from the widget, voice
    permission flow and recording, playback, swipe-delete with Undo, reminder notification with
    Done, settings status rows, dark mode. Not checked there: real microphone audio (the emulator
    ran without audio), reboot rescheduling, Android 8-11 widget corners, the quick-settings tile.
