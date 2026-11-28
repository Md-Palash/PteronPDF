# Releasing PteronPDF

## 1. One-time setup

### Create the signing key (keep it forever)
```
keytool -genkeypair -v -keystore pteronpdf-release.jks -alias pteronpdf -keyalg RSA -keysize 4096 -validity 10000
```
You will be asked for a keystore password, key password and your details. **Back up `pteronpdf-release.jks` and both
passwords in at least two safe places (not in the repo). If you lose them you can never update the app for existing users.**

### Turn it into base64 for GitHub
- Linux: `base64 -w0 pteronpdf-release.jks > keystore.b64`
- macOS: `base64 -i pteronpdf-release.jks -o keystore.b64`
- Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("pteronpdf-release.jks")) | Set-Content -NoNewline keystore.b64`

### Add the four secrets
GitHub repo → Settings → Secrets and variables → Actions → New repository secret:
`KEYSTORE_BASE64` (contents of keystore.b64), `KEYSTORE_PASSWORD`, `KEY_ALIAS` (`pteronpdf`), `KEY_PASSWORD`.
Then delete `keystore.b64`.

### GitHub Pages
Settings → Pages → Source: "Deploy from a branch", branch `main`, folder `/docs`. The site is then at
https://md-palash.github.io/PteronPDF/

## 2. Publish a version
1. Bump `versionCode` (integer, +1) and `versionName` in `app/build.gradle.kts`; add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`
   and a section in `CHANGELOG.md`.
2. Commit, then: `git tag v1.0.0 && git push origin main v1.0.0`
3. The "Release" workflow builds the signed APK and creates the GitHub Release with `PteronPDF-v1.0.0.apk` and `PteronPDF-v1.0.0.apk.sha256`.
   The tag must equal `versionName` (the workflow checks).

## 3. F-Droid
1. Make sure the repo contains: the Gradle wrapper (`gradlew`, `gradle/wrapper/*`), the fonts you want in `app/src/main/res/font`
   (run `tools/fetch_fonts.py` once and commit the result: F-Droid builds offline), `fastlane/`, `LICENSE`, and the tag `v1.0.0`.
2. Fork https://gitlab.com/fdroid/fdroiddata on GitLab and clone your fork.
3. Copy `_for_fdroiddata/metadata/com.md_palash.pdfreader.yml` into the fork's `metadata/` folder.
4. Test (needs `fdroidserver`; or use the Docker image `registry.gitlab.com/fdroid/fdroidserver:buildserver`):
   ```
   fdroid lint com.md_palash.pdfreader
   fdroid rewritemeta com.md_palash.pdfreader
   fdroid checkupdates --allow-dirty com.md_palash.pdfreader
   fdroid build -v -l com.md_palash.pdfreader
   ```
5. `git checkout -b com.md_palash.pdfreader && git add metadata/com.md_palash.pdfreader.yml && git commit -m "New app: PteronPDF" && git push origin HEAD`
6. Open a merge request to fdroid/fdroiddata (use its template and tick the checklist). Reviewers may ask for changes, mainly about
   the MuPDF Maven repository (`maven.ghostscript.com`), the `MANAGE_EXTERNAL_STORAGE` permission and the application ID.

## Final checklist
Done in this package: LICENSE (GPL-3.0), NOTICE, pinned dependencies, signing from environment, universal-APK switch, release workflow,
fastlane metadata (placeholder icon), README/PRIVACY/CHANGELOG/CONTRIBUTING, Pages site, F-Droid recipe.

You must do:
- [ ] Add the files to the repo and run `./gradlew :app:assembleRelease -PuniversalApk=true`; fix anything the compiler reports
- [ ] Confirm `com.artifex.mupdf:fitz:1.24.10` exists at https://maven.ghostscript.com/com/artifex/mupdf/fitz/maven-metadata.xml (else pick a listed 1.24.x or newer)
- [ ] Install the **release** APK and test opening, markup, save, book mode (R8 can break things the debug build does not)
- [ ] Replace the placeholder `icon.png` with your real icon (512×512) and add 2–8 phone screenshots
- [ ] Run `tools/fetch_fonts.py` and commit the fonts (so F-Droid includes them)
- [ ] Create the keystore and the 4 secrets; enable Pages
- [ ] Decide the open questions (application ID, storage permission, license wording: see the audit)
- [ ] Push tag `v1.0.0`; submit the F-Droid merge request
