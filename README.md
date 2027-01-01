# OBSIDIAN GALLERY 2.0

A premium, native Android photo gallery and creative studio.

## Product principles
- Human-crafted premium interface with deliberate typography, restrained surfaces and natural motion.
- Native Android implementation using Kotlin and Jetpack Compose.
- Local-first media access. No photo is uploaded without explicit user consent.
- Dark Obsidian visual system and a high-contrast light palette.
- Performance-first architecture: efficient media queries, adaptive grids and thumbnail loading.

## Stack
Kotlin, Jetpack Compose, Material 3, MediaStore, Coil and AndroidX Media3.

## Build
Requires JDK 17, Android SDK 35 and Gradle 8.9.

```bash
gradle :app:assembleDebug
```

GitHub Actions builds a debug APK on pushes and pull requests to `main`, and uploads it as a workflow artifact.

## Implemented foundation
- Android app module and dark/light system-aware theme
- Android 13–15 media permission handling
- Local MediaStore indexing for images and videos
- Adaptive gallery grid with thumbnail loading
- Full-screen image viewer with pinch zoom and pan
- Native video playback controls using AndroidX Media3
- CI workflow for debug APK

## Roadmap
1. Efficient paged media repository and thumbnail cache
2. Album management, favorites and search
3. Non-destructive photo editor with undo/redo and export
4. Video editing workspace
5. Optional consent-based online AI editing
6. Encrypted private vault and trash
7. Complete settings, accessibility and performance validation

## Application ID
`com.obsidian.gallery`
