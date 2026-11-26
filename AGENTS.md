# Cursorchik development

- This is a native Android app written in Kotlin with Jetpack Compose.
- Preserve existing uncommitted changes. Do not reset or overwrite unrelated work.
- Use the project Gradle wrapper (`./gradlew`). Respect `gradle/gradle-daemon-jvm.properties`, which selects JetBrains Java 21 for the Gradle daemon.
- Use the Android SDK configured for Android Studio. Use its `platform-tools/adb` and `emulator/emulator`.
- Build the debug app with `./gradlew :app:assembleDebug --console=plain`.
- Run existing checks with `./gradlew :app:testDebugUnitTest :app:lintDebug --console=plain`.
- List devices before deployment and pass an explicit serial to adb.
- The debug application ID is `com.nihelametra.cursorchik.debug`; the launch component is `com.nihelametra.cursorchik.debug/com.nihelametra.cursorchik.MainActivity`.
- Use debug builds for development. Leave release signing and release artifacts alone unless requested.
- Follow `TESTING.md`: local tests and an emulator launch do not establish that accessibility gestures work. Report untested device checks explicitly, and use physical devices for final gesture validation.
- Keep answers short and simple. Report what changed, what was checked, and any remaining blocker.
