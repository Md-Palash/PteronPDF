# Privacy

**PteronPDF collects no data.** Nothing is sent anywhere: the app has no `INTERNET` permission, no analytics,
no crash reporting, no ads and no accounts.

What stays on your phone:
- The PDFs you open and the marks you make. Marks are written only into the file you choose to save.
- A short list of recently opened files (name, location, last page) and your settings (theme, font, reading
  options), kept in the app's private storage. Uninstalling the app removes them.

Permissions:
- None are needed to open PDFs: files are chosen with the system file picker.
- Optional: access to files on the phone (`READ_EXTERNAL_STORAGE` up to Android 12, "all files access" on Android 11+),
  only so the home screen can list the PDFs on your phone. You can decline; everything else works.

This was checked in the source code (no network code, one manifest with only the permissions above).
Questions: palashonwork@gmail.com
