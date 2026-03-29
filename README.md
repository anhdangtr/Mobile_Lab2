# Speech Translator Android App

A simple Android Studio project that:
- converts speech to text with `SpeechRecognizer`
- translates the recognized text with ML Kit Translation
- lets the user choose source and target languages

## Requirements
- Android Studio Hedgehog or newer
- JDK 17
- Android device or emulator with microphone support
- Internet on first translation model download

## Open and run
1. Open Android Studio.
2. Choose **Open**.
3. Select the `speech_translator_app` folder.
4. Wait for Gradle Sync.
5. If Android Studio asks to update Gradle/plugin versions, accept the automatic compatible upgrade.
6. Connect a phone or start an emulator.
7. Press **Run**.
8. Grant microphone permission.
9. Tap the microphone button and speak.
10. The original text and translated text will appear on screen.

## Main files
- `app/src/main/java/com/example/speechtranslator/MainActivity.kt`
- `app/src/main/java/com/example/speechtranslator/SpeechTranslatorViewModel.kt`
- `app/src/main/java/com/example/speechtranslator/ui/SpeechTranslatorScreen.kt`
- `app/src/main/AndroidManifest.xml`
- `app/build.gradle.kts`

## Notes
- ML Kit translation model is downloaded on demand.
- The app currently prefers Wi-Fi for model download.
- If source and target languages are the same, translation is not meaningful.
