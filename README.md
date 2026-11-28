# PteronPDF

A fast, lightweight, private PDF reader and markup tool for Android. No ads, no tracking, no internet permission.

[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80">](https://f-droid.org/packages/com.md_palash.pdfreader/)
&nbsp;[**Download the APK**](https://github.com/Md-Palash/PteronPDF/releases/latest)

> The F-Droid badge works once the app is accepted there. Until then use the APK from GitHub Releases.

## Features
- Smooth reading, pinch zoom in/out, search, jump to a page, page grid, remembers where you stopped
- Book mode with a page-turn effect
- Several PDFs open at once (tabs)
- Pen, highlighter, line, curve, arrow, square, circle and text comments; select, move, resize, erase, undo/redo.
  Marks are saved into the PDF itself
- Delete pages, images to PDF, save in place or as a copy
- Themes with a custom colour, fonts, eye protection

## Screenshots
Add yours to `fastlane/metadata/android/en-US/images/phoneScreenshots/` and `docs/screenshots/`, then link them here:

| | | |
|---|---|---|
| ![](fastlane/metadata/android/en-US/images/phoneScreenshots/1.png) | ![](fastlane/metadata/android/en-US/images/phoneScreenshots/2.png) | ![](fastlane/metadata/android/en-US/images/phoneScreenshots/3.png) |

## Install
- **GitHub Releases:** download `PteronPDF-vX.Y.Z.apk` and its `.sha256` file from the [latest release](https://github.com/Md-Palash/PteronPDF/releases/latest).
  Verify: `sha256sum -c PteronPDF-vX.Y.Z.apk.sha256` (Linux/macOS) or `certutil -hashfile PteronPDF-vX.Y.Z.apk SHA256` (Windows) and compare.
- **F-Droid:** once listed (see badge above). F-Droid and GitHub APKs are signed with different keys, so choose one source and stay with it.

## Build
JDK 17 and the Android SDK are needed.

```
./gradlew :app:assembleDebug                      # debug APK, one per CPU type
./gradlew :app:assembleRelease -PuniversalApk=true  # one APK for all CPUs (unsigned without a keystore)
```
Optional fonts (Playfair, Cinzel, Roboto, Playwrite): `pip install fonttools && python3 tools/fetch_fonts.py`
(commit the result so offline builds, such as F-Droid's, include them).

## Architecture
- `pdf/PdfEngine` – MuPDF. One worker thread owns the document; markup is written into the PDF only when you save.
- `pdf/Markup`, `pdf/Geom` – markup model and geometry (hit-testing, handles, move).
- `pdf/ReaderViewModel` – state, undo/redo, search, save; page-image cache capped at 1/8 of the heap.
- `ui/PageList`, `ui/BookView` – scrolling reader and book mode. `ui/MarkupOverlay` – draws and edits marks.
- `ui/ReaderScreen`, `ui/Tabs`, `ui/SettingsScreen`, `ui/Cards` – screens and components.
- `theme/Fonts` – fonts are looked up by name in `res/font`; only fonts that exist are offered.

## Privacy
No data is collected. See [PRIVACY.md](PRIVACY.md).

## License
GPL-3.0-only, see [LICENSE](LICENSE) and [NOTICE](NOTICE). PDF rendering uses MuPDF (AGPL-3.0), whose terms also apply to the combined app;
the full source is here. Copyright (C) 2026 Md Palash Mia.
