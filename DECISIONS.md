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

22b. **Widget pictures are a small bitmap plus a veil.** The background can be the plain theme
    colour, one of six soft colour washes, or the user's own photo. Glance has no image
    transparency or blur, so both are baked into the bitmap: the photo is blurred by hand (three
    box blurs) and, when the widget is see-through, drawn at 86% so the wallpaper still hints
    through. A veil in the theme colour sits between picture and content. That veil, not the
    picture, is what keeps the notes readable: 50% (light) / 56% (dark) over a photo, which can
    be any colour, and 22% / 62% over the built-in washes, which are all light on purpose.
22c. **The built-in pictures are drawn in code**, not shipped as image files: a diagonal gradient
    with three glows. No licence questions, no APK weight, and they fit the pastel look.
22d. **The picture sent to the launcher is small** (180 px blurred, 720 px sharp, 240 px for a
    wash). It crosses to another process on every widget update, and the launcher limits how
    much bitmap memory a widget may use. The same bitmap object is reused for all 16 layouts.
22e. **The photo is copied into the app** (scaled to 1080 px) when it is picked, through the
    system photo picker. No storage permission, and the widget keeps working if the original
    is deleted. It is centre-cropped; there is no crop screen.
22f. **Android 8 to 11 get corners cut into the picture itself**, at the widget's real size,
    because those versions cannot clip a widget. Not tried on a device that old.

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

## Photos on notes

26g. **Photos are a list on the item, not a new item type.** Any note, task, reminder or voice
    note can carry photos. Database version 3 adds one text column (one path per line) with a
    migration; existing notes are untouched.
26h. **No camera and no storage permission.** The camera button hands the system camera app a
    file to write into (through a `FileProvider` that exposes one cache folder); the gallery
    button opens the system photo picker, which only shares what the user taps.
26i. **Photos are copied in and scaled to 2048 px** (JPEG, turned upright from EXIF). A note
    keeps its pictures when the gallery is cleaned up, and a 12 MP shot takes about a tenth of
    the space. 2048 px keeps a photographed page readable when zoomed.
26j. **A photo's file is deleted when it leaves its note**: on save after removing it, when a
    deleted note's Undo runs out, and when the pen dialog is closed without saving. The
    start-up sweep for orphaned files covers the rest (for example a crash in between).
26k. **No image library.** A 40-line loader (sampled decode, memory cache) is enough for
    thumbnails and a zoomable viewer.
26l. **Photos in the pen dialog are not part of the draft.** Like a drawing, they are dropped
    when the dialog is closed without saving. Going to the camera or the gallery does not count
    as closing.
26u. **Save waits for photos that are still being copied in.** Copying up to ten pictures takes
    a moment; a spinner tile shows it and Save stays off until it is done, so a quick tap cannot
    save the note without them. Copies that arrive after the dialog was closed or saved are
    deleted, and a copy run that is cut short removes what it had made.
26v. **Attached photos survive the app being closed behind the camera.** Camera apps are heavy,
    so the system may end QuickCapture while one is open. The pen dialog keeps its photo list
    in the saved instance state, the editor in saved Compose state. A photo whose file is gone
    by then (the start-up sweep removes unowned files older than ten minutes) is dropped
    instead of being saved as an empty frame.
26y. **A note forgets photos whose files are gone.** If the phone loses power seconds after a
    save, the database can fall back to the state before it while the photos that save removed
    are already deleted; the note then lists pictures that no longer exist and shows blank
    tiles. The start-up tidy-up takes such photos off the note (and removes a note that had
    nothing else). Found by switching the emulator off straight after a save. Syncing the
    database to disk on every save would also close the gap but makes every save slower.

## Writing help (on-device AI)

26m. **"Fix mistakes" and "Summarise" run on the phone's own model** (Gemini Nano, through ML
    Kit's GenAI proofreading and summarisation APIs). A cloud model would have been easier to
    make work everywhere, but it needs the internet permission and sends notes to a server,
    which is exactly what this app promises not to do.
26n. **The app still has no internet permission.** ML Kit brings a usage-statistics uploader;
    the manifest removes its `INTERNET` permission and its three components, so there is
    nothing left that could send anything. If the phone has to fetch the model, the system
    service (AICore) does that, not the app.
26o. **Only some phones have the model** (recent Pixel and Galaxy flagships, and a few others).
    Everywhere else the buttons do not appear, and Settings says why. No fallback: a worse
    feature that breaks the promise is not a fallback.
26p. **The proofreader takes about 256 tokens**, so a long note is cut into pieces of up to 600
    characters at line breaks and sentence ends, corrected piece by piece, and put back together
    with its spacing untouched. A "correction" that is much shorter or longer than its piece is
    thrown away, because then the model did something other than proofread.
26q. **Nothing changes without a tap.** The result opens in a sheet first; applying it shows an
    Undo, because the editor saves on back and the old text would otherwise be gone.
26r. **Languages:** proofreading in English, Japanese, German, French, Italian, Spanish and
    Korean; summaries in English, Japanese and Korean. The phone's language picks one, English
    otherwise.
26s. **Release keep rule for ML Kit.** Its parts are created by name with a no-argument
    constructor that the shrinker removed. Again only visible in a release build.
26t. **Not tried with a real model.** The emulator has no Gemini Nano, so what was tested is:
    the text cutting and tidying (unit tests), the "not available" path on the emulator, and
    that the release build starts ML Kit without errors. The model's answers themselves were
    not seen. Try it on a supported phone before a release.
26w. **A busy model is asked again**, up to three times with growing pauses, because a note of
    many lines is many requests in a row. Japanese and Korean are cut into 200-character
    pieces, since there a character is roughly a token. If the model ends without an answer
    the sheet says it did not work rather than spinning.
26x. **Writing help does not survive rotation.** A running request is dropped and its sheet
    closes; tap the button again. The Undo after applying a suggestion is lost the same way.
    Left as it is: the request takes a second or two.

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

## Look of the main app

35a. **Soft glows instead of flat ground.** Home and the note screen draw three radial
    gradients at the top (theme and type pastels), the same idea as the widget's colour
    washes. Drawn in code, no image, and sized from the width up to a phone's so a tablet is
    not flooded with colour. The note screen's glow takes the colour of the note's type.
    Settings has the same glows but fainter, since it is a screen for reading.
35b. **Screens fade into each other, and Home remembers where it was.** Still three screens
    and saved state, no navigation library; `AnimatedContent` does the fade and a saveable
    state holder keeps Home's scroll position and search while a note is open. Only Home is
    kept: an editor that came back with old text would save it over newer changes.
35c. **Pinned notes get their own label** ("Pinned", then "Others") only when both groups are
    on screen, so a short or filtered list is not broken up for nothing.
35d. **Card photos are sized by how many there are** (one wide, two side by side, three squares)
    rather than fixed small squares, so a photo note looks like one in the list.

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
39. **A second reader for the new features.** The widget pictures, photos and writing help were
    read through once more by an independent reviewer before release. It found, among smaller
    things, that a thumbnail kept showing the old picture after a photo was removed from the
    row (so the wrong one could be removed next); fixed, with the fixes listed under 26u-26w.
40. **Second manual pass after the new look (5 Dec 2026).** Pixel 10a emulator, release build,
    light and dark: photos from the gallery in the pen dialog and in the editor, removing
    photos, the photo viewer, pinning, widget photo from Settings, all three screens. The three
    on-device tests were run on the Pixel Tablet emulator (Android 17), where the home screen
    was also checked on the wide display. Not checked in this pass: writing help with a real
    model (no Gemini Nano on the emulator), taking a photo with the camera, Android 8-11.
