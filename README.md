# Talking Sheru Bhai

A Talking Tom-style app with an original lion character, Sheru Bhai. He
repeats what you say in a funny squeaky voice, reads out anything you type,
and reacts when you poke his head, belly, paw or tail.

## Features

- **Talking Tom-style design:** Sheru Bhai stands in his gold mansion
  (chandelier, red carpet, cash table, supercar in the window), with a
  level badge, XP bar and coins counter on top and a round action bar
  below — just like Talking Tom.
- **The real Sheru Bhai look:** standing white lion in a white suit with
  a gold chain, gold tie and black sunglasses.
- **Talk-back:** tap the microphone, say something, tap again — Sheru
  Bhai repeats it back at a high pitch while his mouth moves.
- **Read my text:** type anything and Sheru Bhai reads it out loud in a
  funny voice.
- **Touchable Sheru Bhai:** tap his head (giggle), belly (laugh), paw
  (high five), tail (swish) or anywhere else (happy bounce).
- **Money rain:** his signature move — he throws his arms up and cash
  rains down while he shouts "Billion trillion dollars!" (+50 coins).
- **Food, Roar, Sleep, Shop:** feed him a burger, hear a real roar, put
  him to sleep (tap him to wake him), and spend coins in the Sheru Bhai
  Store (Gold Chain, Diamond Shades, Red Supercar).
- **Real sound effects:** cha-ching coins, cash rustle, a deep roar,
  giggles, munching, snores and level-up fanfares — all synthesized in
  the app, no audio files needed.
- **Levels and coins:** every interaction earns XP; coins and XP are
  saved on the phone.
- **Rename him:** tap the pencil next to his name. The name is saved on
  the phone.

## Tech

- Kotlin + Jetpack Compose, single screen, portrait only.
- Android TextToSpeech for Leo's voice (works offline with the system voice).
- MediaRecorder + MediaPlayer with a raised playback pitch for talk-back.
- The lion and the background scene are drawn with Canvas — no image assets.
- No ads, no accounts, no network. Only permission: microphone
  (RECORD_AUDIO), needed so Leo can repeat you.

## 3D character (optional)

The app can show a real 3D Sheru Bhai instead of the drawing, using
Google Filament. Put your model file at
`app/src/main/assets/sheru.glb` (see the README.txt in that folder).
If the file is there, the 3D lion appears with a little gold "3D" badge
next to the coins; if not, the 2D lion is shown and everything still
works. The app plays the model's animations by name when they exist:
Idle, Talk, Roar, Wave, Dance. The .glb is a binary file, so it is not
in the GitHub repo — add it to your cloned project yourself, or get it
in the zip.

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
