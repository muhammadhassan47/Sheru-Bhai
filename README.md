# Talking Sheru Bhai

A Talking Tom-style app with an original lion character, Sheru Bhai. He
repeats what you say in a funny squeaky voice, reads out anything you type,
and reacts when you poke his head, belly, paw or tail.

## Features

- **Talk-back:** tap the microphone, say something, tap again — Leo repeats
  it back at a high pitch while his mouth moves.
- **Read my text:** type anything and Leo reads it out loud in a funny voice.
- **Touchable Leo:** tap his head (giggle), belly (laugh), paw (high five),
  tail (swish) or anywhere else (happy bounce). He blinks, breathes and
  wags his tail on his own too.
- **Roar button** and one-tap phrase chips ("Hello!", "Roar!", "I love you!"…).
- **Rename him:** tap the pencil next to his name. The name is saved on
  the phone.

## Tech

- Kotlin + Jetpack Compose, single screen, portrait only.
- Android TextToSpeech for Leo's voice (works offline with the system voice).
- MediaRecorder + MediaPlayer with a raised playback pitch for talk-back.
- The lion and the background scene are drawn with Canvas — no image assets.
- No ads, no accounts, no network. Only permission: microphone
  (RECORD_AUDIO), needed so Leo can repeat you.

## Run it

1. Open the **TalkingLeo** folder in Android Studio (the inner folder that
   contains `settings.gradle.kts`).
2. Let Gradle sync, then Run on a phone or emulator.
3. The first time you tap the microphone, allow the microphone permission.
   If the lion has no voice, install a voice in the phone's
   Settings → Text-to-speech output.

## Details

- Package: `com.talkingleo.app`
- Min SDK 26, target SDK 35, version 1.0.0.
- Static check only on the machine that built this — it has no Android SDK,
  so the first Gradle sync in Android Studio is the real compile check.
