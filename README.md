# Cursorchik

Cursorchik adds a cursor to Android for one-handed use. Swipe inward from an
edge trigger to move the cursor, then release to tap. It also supports long
presses, drag and drop, multi-tap sessions, and customizable quick actions.

[Download the signed APK](https://github.com/nihelametra/Cursorchik-app/releases)

<img src="production/en/hero_1_grain_icons.png" alt="A thumb stretching to reach an icon" width="280">
<img src="production/en/hero_2_grain_clean.png" alt="Cursorchik reaching the icon with a cursor" width="280">

## Build and install

Cursorchik runs on Android 11 (API 30) and later. It is built with Kotlin and
Jetpack Compose. Install Android SDK Platform 37 in Android Studio and point
`local.properties` to your SDK. The Gradle daemon uses JetBrains Java 21 through
the checked-in toolchain configuration.

```sh
./gradlew :app:assembleDebug --console=plain
./gradlew :app:testDebugUnitTest :app:lintDebug --console=plain
```

Run the debug build from Android Studio on your device. In Android Settings,
open **Accessibility** and enable **Cursorchik Debug**. Open Cursorchik to
enable and configure the edge triggers.

## Accessibility and privacy

Android Accessibility lets Cursorchik draw a cursor and perform the gestures
you trigger. The service checks the active app's package name and whether a
keyboard is visible so it can apply app exclusions and keyboard preferences.
Cursorchik can adjust screen brightness if you grant **Modify system settings**.

The app works offline and stores your preferences on your device. If you choose
to share feedback or translation suggestions, Cursorchik opens a draft in your
email app. You can optionally include your device model and version details
when reporting an issue.

## Contributing

See [Architecture](docs/architecture.md) for the code layout and
[Testing](TESTING.md) for the checks to run. Use GitHub Issues for bug reports
and suggestions. Report security issues privately as described in
[Security](SECURITY.md).

## License

Cursorchik is available under the [Apache License 2.0](LICENSE). See
[Third-Party Notices](THIRD_PARTY_NOTICES.md) for included tools and assets.
