# SH-Calendar-Next

A new Hijri and Gregorian calendar app. Separate from the SH-Calendar app in
`alymuhammad1995/SH-Calendar`, with its own design and architecture.

- Package: `com.shoughi.calendar`
- minSdk 24, compileSdk and targetSdk 36
- Kotlin, Jetpack Compose with Material 3, Room for the owned event store

## Layers

- `domain/` pure Kotlin: Umm al-Qura Hijri conversion, month grid maths, Arabic quick-add parser. Unit tested on the JVM.
- `data/` Room entities, DAO and repository for events.
- `ui/` Compose screens and view models.
- `alarm/` exact reminders, reboot recovery.

## Build

```
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

CI runs the build, the JVM tests, the screenshot tests and instrumented tests on
API 26 and API 34 emulators.
