# AppShare

A small Android app for sending the apps installed on your phone to another phone over WhatsApp or Bluetooth.

## What it does

- Lists your installed apps (with a switch for system apps), with search.
- Tap apps to select them, then send them with **WhatsApp**, **Bluetooth**, or any other app from the share sheet.
- Normal apps are sent as `Name_version.apk`.
- Apps installed from an App Bundle (split APKs) are sent as `Name_version.apks`, a zip of the base APK and all its splits, because they can't run from the base APK alone.
- **Receiving:** on the other phone, open AppShare and tap the install icon (top right) to pick the received file, or share/open the file with AppShare from WhatsApp or Files. AppShare installs both `.apk` and `.apks` files, using Android's own install confirmation.

## Install

Download `AppShare.apk` from the latest pre-release on this repo's Releases page and open it on your phone. You'll need to allow installing apps from your browser or file manager the first time.

## Notes

- Android 8.0 (API 26) or newer.
- Uses `QUERY_ALL_PACKAGES` so it can see all installed apps on Android 11+. That's fine for sideloading; Google Play only allows that permission for certain kinds of apps.
- Some phones' Bluetooth refuses to receive `.apk` files. If that happens, use WhatsApp or another app from the "More" share button.
- Paid apps or apps with licence checks may not work when copied to another phone.

## Build

Open the project in Android Studio, or run `./gradlew assembleDebug`. Every push is also built by GitHub Actions (`.github/workflows/build.yml`), which publishes the APKs to a pre-release named after the branch.
