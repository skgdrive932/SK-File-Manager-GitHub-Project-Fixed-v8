# SK File Manager architecture

The Android source is organized by responsibility:

- `MainActivity.kt`: Android Activity entry point and platform file intents.
- `ui/FileManagerApp.kt`: Compose application state and screen composition.
- `ui/components/FileComponents.kt`: reusable Compose components and thumbnails.
- `ui/theme/AppTheme.kt`: app color scheme.
- `domain/model/FileModels.kt`: file categories, clipboard and UI models.
- `core/util/FileUtils.kt`: file scanning and size formatting helpers.

Future storage providers (SAF/USB/SD card), repositories and ViewModels should be added as separate layers rather than returning file-management logic to the Activity.
