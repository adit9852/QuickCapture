<div align="center">

<img src="docs/logo.svg" width="96" alt="QuickCapture logo" />

# QuickCapture

**Save a thought from your home screen in one tap.**

Ideas, tasks, shopping items, reminders, photos and voice notes, captured from a home-screen widget.
Free, fully offline, no account, no ads. The app does not even request the internet permission.

![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Widget](https://img.shields.io/badge/Widget-Jetpack%20Glance-6750C4)
![Tests](https://img.shields.io/badge/tests-88%20passing-2EA043)
![Offline](https://img.shields.io/badge/internet%20permission-none-informational)

<br />

### [⬇ Download the APK](https://github.com/adit9852/QuickCapture/releases/latest/download/QuickCapture.apk)

<sub>Android 8.0 or newer · about 5 MB · <a href="https://github.com/adit9852/QuickCapture/releases">all releases</a></sub>

<br />

<img src="docs/demo.gif" width="300" alt="Demo: add a shopping item from the widget, tick it off, record a voice note, search and undo a delete" />

<sub>Add from the widget → tick it off → record a voice note → search → swipe to delete and undo.
<a href="docs/demo.mp4">Full-quality video</a> · recorded on version 1.1, before the new look</sub>

</div>

---

## Install

1. On your Android phone, open the [download link](https://github.com/adit9852/QuickCapture/releases/latest/download/QuickCapture.apk).
2. Open the downloaded file. If Android asks, allow your browser or file manager to install apps.
3. Tap **Install**, then add the widget (see [Add the widget](#add-the-widget)).

To update later, download and install the newer APK over the old one. Your notes are kept.

## Highlights

| | |
|---|---|
| **One-tap capture** | Pen, mic, checkbox, cart and bell buttons sit on the home screen. The pen opens a small black floating dialog with the keyboard already up. |
| **A widget that does things** | Shows your latest items, lets you tick off tasks and shopping items in place, and refreshes in under a second. |
| **Blends into your wallpaper** | The widget background is see-through by default, so it sits in the home screen instead of on top of it. One switch in Settings makes it solid. |
| **Your own widget background** | Pick one of six soft colour washes or a photo from your gallery. The picture sits under a frosted veil, so your notes stay readable on top of it. |
| **Photos on any note** | Add pictures from the camera or the gallery, in the pen dialog or later. Tap one to see it full screen and zoom in. |
| **Writing help that stays on the phone** | Fix spelling and grammar or sum up a long note with the phone's own Gemini Nano model. Nothing is uploaded. On phones without the model the buttons simply are not there. |
| **Resizes properly** | From a one-row strip of buttons to a tall list of six items. Content is never clipped at any size. |
| **Voice notes that name themselves** | Timer and live waveform while recording, playback in the app, and the note is titled from what you said, using on-device speech recognition only. |
| **S Pen ready** | Bring a stylus near the pen dialog and it turns into a handwriting pad. Write or sketch with pressure-sensitive ink and save it as a note. Works with a finger too. |
| **Reminders that survive** | Exact alarms when allowed, a graceful fallback when not, and rescheduling after reboot. |
| **Never lose a thought** | Dismiss the dialog by accident and your text comes back as a draft next time. |
| **Private by design** | Room database and audio files on the device only. No internet permission, no backup to the cloud. |
| **Feels like a Pixel app** | Material You dynamic colour, a hand-picked pastel fallback palette, light and dark themes, Google Sans Flex. |

## Screenshots

### App

| Home | Dark | Search | Empty state |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/02_home.png" width="200" alt="Home list with a pinned note, a note with two photos, tasks, a reminder and a voice note" /> | <img src="docs/screenshots/10_home_dark.png" width="200" alt="Home list in dark mode" /> | <img src="docs/screenshots/07_search.png" width="200" alt="Search results" /> | <img src="docs/screenshots/01_empty.png" width="200" alt="Empty state" /> |

### Widget

| Light | Dark | Widget picker |
|:---:|:---:|:---:|
| <img src="docs/screenshots/12_widget_light.png" width="240" alt="Widget on the home screen, light" /> | <img src="docs/screenshots/13_widget_dark.png" width="240" alt="Widget on the home screen, dark" /> | <img src="docs/screenshots/11_widget_picker.png" width="240" alt="QuickCapture in the widget picker" /> |

### Widget backgrounds

| Colour wash | Your own photo | Chosen in Settings |
|:---:|:---:|:---:|
| <img src="docs/screenshots/18_widget_dawn.png" width="240" alt="Widget with the Dawn colour wash behind it" /> | <img src="docs/screenshots/19_widget_photo.png" width="240" alt="Widget with a softly blurred gallery photo behind it" /> | <img src="docs/screenshots/09_settings.png" width="240" alt="Settings with the widget background choices" /> |

### Capture

| Pen dialog | Reminder | Voice: permission | Voice: recording |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/03_pen_dialog.png" width="200" alt="Pen quick-write dialog" /> | <img src="docs/screenshots/04_reminder.png" width="200" alt="Reminder with date and time pills" /> | <img src="docs/screenshots/05_voice_permission.png" width="200" alt="Friendly microphone explanation" /> | <img src="docs/screenshots/06_voice_recording.png" width="200" alt="Voice recording with timer and waveform" /> |

### Photos

| Added in the pen dialog | On the note | Full screen |
|:---:|:---:|:---:|
| <img src="docs/screenshots/16_photo_dialog.png" width="240" alt="Pen dialog with two photos attached" /> | <img src="docs/screenshots/08_detail.png" width="240" alt="Note screen with two photos and the Camera and Gallery buttons" /> | <img src="docs/screenshots/17_photo_viewer.png" width="240" alt="Photo shown full screen on black" /> |

### Handwriting (S Pen)

| Handwriting pad | Saved note |
|:---:|:---:|
| <img src="docs/screenshots/14_handwriting.png" width="240" alt="Handwriting pad in the pen dialog" /> | <img src="docs/screenshots/15_handwritten_note.png" width="240" alt="Handwritten note in the list" /> |

## Features

- **Five item types:** idea, task, shopping item, reminder (date, time, notification), voice note.
- **Widget quick actions:** pen, mic, checkbox, cart, bell. Each opens the right capture flow with the type preselected.
- **Recent items in the widget:** icon by type, one line of text, time. Tick tasks and shopping items in place; tap a row to open it.
- **Full list in the app:** search, filter chips by type, pin, edit, mark done, swipe to delete with Undo. Sorted pinned first, then newest.
- **Handwritten notes:** the pen dialog has a handwriting pad. A stylus such as the Galaxy S Pen opens it automatically when it hovers over or touches the dialog; anyone else can tap the squiggle button. Ink follows pen pressure, with undo and clear. The drawing is saved as a picture on the note, and any text typed first becomes its caption.
- **Widget backgrounds:** Settings > Widget offers Plain, six built-in colour washes (Dawn, Lagoon, Blossom, Meadow, Dusk, Sunset) and a photo of your own from the system photo picker. The photo can be softly blurred (on by default). With **See-through widget** on, the picture also lets a little of your wallpaper through.
- **Photos on notes:** a note can carry any number of photos, taken with the camera app or picked from the gallery. They are copied into the app (scaled to 2048 px), shown as thumbnails in the list and the editor, and open in a full-screen viewer with pinch and double-tap zoom. No camera or storage permission is needed.
- **Writing help:** in a note, **Fix mistakes** corrects spelling and grammar and **Summarise** turns a long note into one to three points. You see the result first and choose whether to use it; Undo brings the old text back. It runs on the phone's own language model (Gemini Nano through ML Kit), so the note is not sent anywhere. It needs a phone that has that model (recent Pixel and Galaxy flagships, among others); Settings > Writing help tells you whether yours does. Proofreading works in English, Japanese, German, French, Italian, Spanish and Korean; summaries in English, Japanese and Korean.
- **Automatic voice note names:** after you stop recording, the phone's on-device speech recogniser turns the first words into a title ("Remember to buy oat milk…"). Audio never leaves the device. Needs Android 13+ and the speech model for your language; otherwise the note is simply called "Voice note".
- **Reminders:** `AlarmManager` with exact alarms when permitted, inexact fallback otherwise, a **Done** button on the notification, rescheduled after reboot and app update.
- **Settings:** theme (system, light, dark), wallpaper colours, live status of notification and alarm permissions with one-tap fixes.
- **Extras:** export everything as plain text, and a **Quick add** quick-settings tile.
- **Accessibility:** content descriptions on every control, 48dp touch targets in the app, text contrast of at least 4.5:1, scales with the system font size.

## Add the widget

1. Long-press an empty spot on the home screen and choose **Widgets**.
2. Search for **QuickCapture**, tap it, then tap **Add**.
3. Long-press the widget and drag the handles to resize it.

| Size | What you get |
|---|---|
| One row tall | Capture buttons only |
| Taller | Capture buttons plus as many recent items as fit (up to 6) |
| Two cells wide | Pen, mic and task buttons |
| Four cells wide | Logo plus all five buttons |

## Architecture

MVVM with a single repository. `ItemRepository` is the only writer: after every change it
syncs the reminder alarm and refreshes the widget, so the app list, the widget and the alarms
cannot drift apart.

```mermaid
flowchart LR
    W[Glance widget] -->|tap| QW[Pen dialog]
    W -->|tap| VR[Voice recorder]
    W -->|tick| R
    QW --> VM1[QuickWriteViewModel]
    VR --> VM2[VoiceRecordViewModel]
    APP[Home / Detail / Settings] --> VM3[MainViewModel]
    VM1 --> R[ItemRepository]
    VM2 --> R
    VM3 --> R
    R --> DB[(Room)]
    R --> AL[AlarmManager]
    R -->|refresh| W
    VM1 --> DS[(DataStore: draft + settings)]
    APP -->|fix, summarise| AI[On-device model]
```

| Layer | Tech |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3 |
| Widget | Jetpack Glance, `SizeMode.Responsive` |
| Storage | Room (items), DataStore (settings, draft), app-private files (audio, sketches, photos) |
| Writing help | ML Kit GenAI proofreading and summarisation (Gemini Nano, on-device) |
| Reminders | `AlarmManager`, notifications, boot receiver |
| Audio | `MediaRecorder` / `MediaPlayer`, on-device `SpeechRecognizer` for titles |
| DI | Manual (`AppContainer`) |
| Build | AGP 9.5, Gradle 9.6, KSP, compileSdk/targetSdk 37, minSdk 26 |

```
app/src/main/java/com/example/quickcapture/
  QuickCaptureApp.kt     Application + AppContainer (manual dependency injection)
  data/                  Item, Room DAO/database, ItemRepository, SettingsStore
  reminders/             Alarm scheduling, notification, boot receiver
  audio/                 VoiceRecorder, VoicePlayer
  ai/                    On-device writing help (fix mistakes, summarise)
  widget/                Glance widget, sizing rules, widget colours, background pictures
  tile/                  Quick-settings tile
  ui/quickwrite/         Floating pen dialog
  ui/voice/              Floating voice recorder
  ui/main/               Home list, item card, detail/edit, settings
  ui/components/         Chips, icons, logo, reminder pills, ink pad, photo strip and viewer
  ui/theme/              Colours, type, shapes
```

## Build and run

Requirements: Android Studio with its bundled JDK, Android SDK platform 37, and a phone or
emulator on Android 8.0 (API 26) or newer.

```bash
git clone https://github.com/adit9852/QuickCapture.git
cd QuickCapture
./gradlew :app:installDebug
```

A signed release build needs your own `keystore.properties` in the project root
(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); without it `assembleRelease`
produces an unsigned APK.

Or open the folder in Android Studio and press **Run**.

## Testing

```bash
./gradlew :app:testDebugUnitTest            # 85 unit tests, no device needed
./gradlew :app:connectedDebugAndroidTest    # 3 on-device tests, needs a device
./gradlew :app:lintDebug                    # 0 errors
```

| Suite | Tests | Covers |
|---|---:|---|
| `ItemRepositoryTest` | 22 | add, sort order, done, pin, reminders, delete and restore, file cleanup, handwritten notes, photos, photos lost to a power cut, export |
| `QuickWriteViewModelTest` | 21 | save, blank text, draft save and restore, preselected type, reminder time, stylus switch, handwritten notes, photos, photos that arrive late |
| `TextShapingTest` | 14 | cutting a long note into pieces for the proofreader and putting it back unchanged, rejecting bad corrections, tidying summaries |
| `PhotoStorageTest` | 2 | photo list in the database column, picture down-sampling |
| `MainViewModelTest` | 10 | search, filters, total count, greeting, pin, done, delete with undo, edit |
| `VoiceRecordViewModelTest` | 7 | timer and levels, save, discard, too-short recordings, busy microphone, automatic naming |
| `TitleMakerTest` | 4 | turning a transcript into a short title |
| `WidgetLayoutTest` | 5 | row count per height, no clipping at any declared size |
| `QuickWriteFlowTest` (UI) | 2 | type, pick a type, save in one tap; restored draft |
| `VoiceTitlerDeviceTest` (device) | 1 | real on-device speech recognition on a spoken sample |

Also run end to end on a Pixel 10a emulator (Android 17): adding the widget, capturing from
it, ticking items, voice recording and playback, reminder notification with **Done**,
swipe to delete with Undo, and dark mode. The screenshots above were taken on that emulator with
version 1.2; the demo video is from version 1.1.

## Permissions

| Permission | Why | When it is asked |
|---|---|---|
| Microphone | Record voice notes and name them on-device | First tap on the mic, after a short explanation |
| Notifications (Android 13+) | Show reminders | First time you pick Reminder |
| Alarms & reminders (Android 12+) | Fire reminders at the exact minute | In Settings. Without it reminders still arrive, possibly a few minutes late |
| Run at startup | Put reminders back after a reboot | Never asked |

Photos need no permission: the camera app takes the picture and the system photo picker
shares only what you tap. The writing help talks to the phone's own model through a system
service; the app has no internet permission.

## More

- [DESIGN.md](DESIGN.md): colour, type, shape and icon tokens, plus screen specs.
- [DECISIONS.md](DECISIONS.md): the non-obvious choices and why they were made.
- Font: Google Sans Flex, SIL Open Font License (see [`licenses/`](licenses)).

## Author

Designed, built and tested by **Aditya Kumar** ([@adit9852](https://github.com/adit9852)).
