# Trace

**Trace** is a minimal, first-party Pixel-style Android app for tracing gallery images onto paper over a live camera feed. Built with Kotlin, Jetpack Compose, Material 3 (Material You dynamic colour on Android 12+ and a fixed Google palette on Android 10–11), CameraX, Room, DataStore, MediaCodec/MediaMuxer, and optional ARCore surface pinning.

## Features

- **Live Camera Overlay**: Pick any image from the zero-permission Android Photo Picker and view it semi-transparently over the live camera feed (`10%`–`100%` opacity).
- **Smooth Multi-Touch & Lock Mode**: 1-finger pan, 2-finger pinch zoom (`0.15x`–`8x`), 2-finger twist rotation, horizontal/vertical flip, quick 2-finger tap (or top-right chevron) to hide toolbars, and a **Lock** mode that freezes touch gestures while drawing.
- **Line-Art Outline & Alignment Grid**: On-device Sobel edge detection converts photos into high-contrast line art on a transparent background with adjustable edge strength (`5%`–`95%`), plus an optional reference grid (`24`–`120 dp`).
- **Saved Projects & Auto-Save**: Save projects locally in Room with a dedicated copy of the source image so every transform, opacity, flip, outline, and grid setting is restored and auto-saved.
- **Low-RAM Time-Lapse Recorder**: Captures one frame every `1 s`, `2 s`, `5 s`, or `10 s` and streams directly into a hardware H.264 MP4 (`MediaCodec` + `MediaMuxer`) at `30 fps` (`720p` or `1080p`), saving to `Movies/Trace` via `MediaStore` and continuing in a camera foreground service if the screen locks.
- **Pinned Mode (ARCore, Optional)**: On ARCore-supported devices, **Pin to surface** detects horizontal paper surfaces and anchors the image as a 3D textured quad on your paper with configurable physical **Paper width** (`10`–`50 cm`, default `21 cm` for A4).

## Known Limits of Pinned Mode

- **Device Support**: Pinned mode requires an ARCore-certified device with Google Play Services for AR installed. On unsupported devices, the **Pin to surface** option is hidden and the app uses standard CameraX mode.
- **Lighting & Surface Texture**: ARCore relies on visual feature points to track horizontal surfaces. Purely blank white paper on an unpatterned desk or dim lighting can reduce tracking stability; keeping a textured desk edge, ruler, or pencil case in view improves plane detection and anchor stability.
- **Single Active Camera Pipeline**: Pinned mode owns the camera exclusively through its ARCore `Session` and `GLSurfaceView`. Time-lapse recording is disabled while pinned (`Not available in pinned mode`).
- **Hand Occlusion**: The anchored image is rendered as a semi-transparent overlay plane on the detected paper surface and does not perform depth occlusion over your hand or pencil.

## Building

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew :app:testDebugUnitTest
```

Local builds default to version `0.1.0` (`versionCode` `1`) and fall back to debug signing when release signing properties are not provided.

## Automatic Releases

Every push to `main` (except documentation-only `**.md` changes) automatically builds a signed release APK and publishes it as the latest GitHub Release with generated release notes. The version number bumps automatically from the latest release tag (`patch` by default, or choose `patch`, `minor`, or `major` when running the workflow manually). Include `[skip ci]` in a commit message to skip publishing a release for that push.
