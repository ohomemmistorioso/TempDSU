# TempDSU

**Temporary Dynamic System Manager** — an Android application for inspecting and organizing GSI images.

> **Current status: prototype (0.2-dev).** This project currently imports and inspects image files only. It does not install, mount, boot, or switch Android operating systems.

## Goals

- Import a GSI image through Android's Storage Access Framework.
- Display selected GSI file name, size, detected container/image signature, and SHA-256 digest.
- Show basic device diagnostics: manufacturer/model, Android version, SDK level, supported ABIs, kernel release, and advertised DSU feature.
- Perform basic, non-destructive metadata checks.
- Provide device diagnostics to help users research compatibility.
- Use documented Android DSU APIs where the device and OS expose supported functionality.

## Safety and scope

TempDSU will not bypass Android Verified Boot, unlock or modify a bootloaders, forge boot state, or write to boot/system/vendor partitions. Temporary root does not by itself grant control over the pre-boot chain of trust. Any future DSU integration must use documented, supported platform interfaces and clearly report device limitations.

Do not use experimental system images on a primary device without a complete backup. A file passing basic inspection does **not** mean it is compatible or bootable.

## Build

Open this directory in Android Studio with Android SDK Platform 35 installed. Allow Gradle to sync, then run the `app` configuration on an Android device or emulator.

## Project structure

- `app/` — Android application.
- `app/src/main/java/dev/tempdsu/app/MainActivity.kt` — Compose UI and read-only image inspection.
- `docs/` — design notes and compatibility research.

## License

Apache-2.0.

## Build

The debug APK is built automatically by GitHub Actions after pushes to `main`.
Open the repository's **Actions** tab and download the `TempDSU-0.2-debug` artifact from a successful run.
