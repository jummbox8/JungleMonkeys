# Jungle Monkeys (Android)

Status: not yet compiled. This is a hand-tracking test base, not the game.

## Build
Android Studio: open this folder, set Gradle JDK to 17, use Gradle 8.9 (no wrapper is included), Build > Build APK.
GitHub: upload the folder contents (including the hidden .github folder) to a repository, open Actions,
run "Build debug APK", download the artifact.

## For the team
- ChatGPT: Kotlin/Java native, or Unity/Godot? Say before writing code. Package: com.junglemonkeys.game.
  Hand data: HandTracker callback (21 landmarks per hand, x/y normalized to the upright image).
- Gemini: permission and CameraX setup are in MainActivity.startCamera(); extend it, don't add a second camera.
- Grok: PNG with transparency, lowercase_names; say whether they are for 2D or 3D models.
