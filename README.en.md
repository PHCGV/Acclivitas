# Acclivitas

[Português (Brasil)](README.md)

Acclivitas is an Android app that turns breaks from social apps into language practice. Courses, reviews, and imported Anki decks work offline. The app runs on Android 10 or later.

## Choose your language

On the first screen or under **Profile → Preferences → Main language**, select **Follow system language**, **Português (Brasil)**, or **English**. Acclivitas follows your Android language until you choose an override. It uses Brazilian Portuguese for other system languages.

| Main language | Available courses |
| --- | --- |
| Brazilian Portuguese | English and Spanish |
| English | Brazilian Portuguese and Spanish |

Each course has its own level and progress. Spanish stays selected when you switch the main language, and its instructions change with the app. Existing answers and attempts retain the exercise text used when they were saved.

## Study

Open **Languages**, choose a course and level, and start a lesson. The current courses cover A1 through B2. Complete a lesson with at least four correct answers out of five to unlock the next stage. You can revisit completed lessons or use **Review** for scheduled practice. After a unit checkpoint, an optional application activity lets you write or speak and assess your response against a rubric.

Listening uses a local voice when available. Speaking uses on-device recognition when supported and permission is granted. You can switch to written activities whenever you cannot use audio.

## Set up optional app limits

You can study without monitoring. To set limits, open the guided setup, select the apps that share your time balance, and enable Acclivitas accessibility access in Android settings. Return to the app and select **Start limits**. Use **Focus hours** to restrict selected apps during a daily window while preserving the time balance. An eligible study session can earn time, up to the shared daily bonus limit. Resume monitoring after restarting the device or app.

The service detects app switches. It does not request window contents or read messages or passwords. You can revoke access in Android settings.

## Import Anki decks

Open **Decks → Import Anki file (.apkg)** and choose a file. You can also browse public decks on AnkiWeb. Review the import preview and choose verified answers or self-assessment before saving. Decks and study data stay on the device.

## Build and test

Open `android/` in Android Studio, or run the following from the repository root with the Android SDK and JDK 17 available.

```sh
./android/gradlew -p android :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleDebug
```

The on-device test suite should use a dedicated test device because its existing test flow clears local Acclivitas data.

## Local tools

- [Evaluation workbench](bench/README.en.md)
- [Interactive design prototype](design/acclivitas/README.en.md)
- [Release notes and technical documentation in Portuguese](README.md)
