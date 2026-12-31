# SK File Manager

A native Android file manager built with Kotlin and Jetpack Compose.

## Features

- Internal shared-storage browsing
- Image, video, audio, PDF, Downloads and large-file categories
- Search within the current folder or category
- Create folders, rename, copy, move and delete files/folders
- File details, image thumbnails, open and share actions
- Dark navy and mint interface

## Requirements

- Android Studio with JDK 17 support
- Android SDK Platform 35 and Build Tools 35.0.0
- Gradle 8.9
- Android 11 (API 30) or newer

## Build in Android Studio

1. Open the project root (the folder containing `settings.gradle.kts`).
2. Allow Android Studio to sync the Gradle project and install missing SDK components.
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Build with GitHub Actions

Push the project to GitHub and open **Actions > Build SK File Manager APK > Run workflow**. The workflow also runs on pushes and pull requests to `main` or `master`. Download the `SK-File-Manager-debug-apk` artifact after a successful run.

## Storage access

The app uses Android's **All files access** special permission to browse and manage shared internal storage. On first launch, tap **Grant access** and enable the permission for SK File Manager in Android Settings. Android restricts this permission and Google Play distribution may require a policy declaration and approval. The app does not access another app's private internal data.

## Notes

- This repository builds a debug APK; it is not a signed release package.
- Opening a file requires a compatible app on the device.
- File operations are performed on shared storage and should be used carefully; deletion is permanent.
