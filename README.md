# Hoopsie for Android

Cross stitch, on your phone or tablet. Pick one of 100 patterns or start with a blank cloth, and stitch it one little x at a time.

![Home, journey, stitching and pattern board on a phone](docs/phone.jpg)
![Stitching and pattern board on a tablet](docs/tablet.jpg)
![A chart for real fabric: shopping list and grid](docs/chart.jpg)

## What it does

- **Stitching:** drag with one finger to stitch, move and zoom the cloth with two. Three needle sizes, undo, and a clear button that asks first.
- **Journey:** 100 levels in 13 chapters. The next two are always open, others can be opened with buttons earned in the game, and one switch opens everything.
- **Four ways to play:** classic, secret pattern, other half and oops hunt (find the wrongly coloured stitches).
- **Your own design:** blank cloth, mirror mode and unpicking.
- **Drafts and journal:** every stitch is saved, finished pieces go to a journal with notes.
- **Stitch it for real:** turns any pattern, and your own designs, into a two page PDF for real fabric: a grid with symbols, finished size, cloth to cut, and the matching DMC thread numbers. Save it or share it. The first PDF is free; the rest sit behind a one-time purchase that is prepared but not connected to a store yet. Debug builds unlock it without paying.
- **Today's pattern:** the same for everyone on the same day, without a server.
- English and Turkish, phone and tablet layouts. Works offline and collects no data.

## Built with

Kotlin, Jetpack Compose (Material 3), MVVM with `StateFlow`, Coroutines, Room, DataStore, Hilt, Navigation Compose (type-safe routes), kotlinx.serialization, Robolectric and Compose UI tests.

## How it is put together

```
ui/       Compose screens, one ViewModel each. State goes down, events go up.
domain/   Models, game rules and use cases. Plain Kotlin, no Android.
data/     Repositories: Room (projects), DataStore (progress), JSON asset (patterns).
di/       Hilt modules.
```

A few decisions worth a look:

- **`StitchBoard` is immutable.** Each stitch returns a new board, so undo is a list of earlier boards and the rules can be tested without a device.
- **Stitches are stamped, not drawn.** One cross is about ten lines and a pattern can have thousands, so `StitchPainter` renders each thread colour into a bitmap once. Only the visible part of the cloth is drawn.
- **Saving outlives the screen.** The last save runs in an application scope behind a mutex, so going back quickly never loses a stitch and saves never overtake each other.
- **One drawing for screen and paper.** `ChartSheets` draws the chart on any canvas, so the preview is exactly what the PDF shows. It is saved through Android's file picker and shared with a `FileProvider`, so the app asks for no storage permission.
- **Buying is an interface.** `ChartStore` says which charts may be saved. Today it is a local version that knows about the free chart, and Google Play Billing can replace it without touching a screen. A failed save never spends the free chart.
- **An untouched cloth is not a draft.** A project is written on its first stitch and removed again if everything is undone.

## Run it

Open the folder in Android Studio and press Run, or:

```
./gradlew :app:installDebug
./gradlew :app:testDebugUnitTest
```

The UI tests run the real app with its database, and leave screenshots in `app/build/screenshots`. Needs JDK 17 or newer, and an Android Studio that supports Android Gradle plugin 9.3.0. Minimum Android version is 8.0 (API 26).

## Rights

© 2026 Hoopsie. All rights reserved. The code and the patterns may be viewed here, but not copied or reused without permission. The fonts, Pinyon Script and DM Mono, are under the SIL Open Font License, see [licenses](licenses).

DMC is a trademark of its owner. Hoopsie is not affiliated with DMC.
