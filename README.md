# Talking Sheru Bhai

A Talking Tom-style app with an original lion character, Sheru Bhai. He
repeats what you say in a funny squeaky voice, reads out anything you type,
and reacts when you poke his head, belly, paw or tail.

## Features

- **Full-screen mansion:** Sheru Bhai stands big in a bright luxury
  mansion (grand staircase, marble columns, chandelier) that fills the
  whole screen — every button floats on top of him, Talking Tom style.
- **The real Sheru Bhai look:** standing white lion in a cream/white
  suit with a gold chain, gold tie and black sunglasses.
- **Spin him around:** drag left or right on the screen to see Sheru
  Bhai from every side — a full 360° turn.
- **Talk-back:** tap the microphone, say something, tap again — Sheru
  Bhai repeats it back at a high pitch while his mouth moves.
- **Read my text:** type anything and Sheru Bhai reads it out loud in a
  funny voice.
- **Touchable Sheru Bhai:** tap his head (giggle), belly (laugh), paw
  (high five), tail (swish) or anywhere else (happy bounce).
- **Money rain:** his signature move — he throws his arms up and cash
  rains down while he shouts "Billion trillion dollars!" (+50 coins).
- **Food, Roar, Dance, Joke, Sleep:** feed him a burger, hear a real
  roar, watch him spin a full 360° dance, hear one of his jokes, or put
  him to sleep (tap him to wake him).
- **Daily reward:** claim +100 coins once a day from the gift button.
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
- The mansion background is a real image (`app/src/main/res/drawable/mansion_bg.webp`);
  the 2D fallback lion is drawn with Canvas.
- The 3D lion is rendered with Google Filament through a manual setup
  (Engine/Renderer/Scene/View/Camera + gltfio AssetLoader) — a
  transparent swapchain, so the mansion stays visible behind him, and
  an orbit camera, so dragging spins him around.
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

The sheru.glb in the zip is the Sketchfab model "Sheru Bhai – 3D
Character Model" by Ali Haider Kzm
(https://sketchfab.com/3d-models/sheru-bhai-3d-character-model-211bd82efed54db8b598dd1f9274e81a),
used under its CC Attribution 4.0 licence — the app shows a credit line
for the author at the bottom of the screen, and that credit must stay
there (or in the store listing) wherever the app is published. The
model was slimmed from 1,401,228 triangles to 107,004 so it runs
smoothly on a phone, and rotated so the lion faces the camera. It has
a real 2K texture, so it looks sharp. It has no animations and no
skeleton yet — to make him dance, rig it first (Mixamo or Mesh2Motion),
then the Dance button plays the real dance.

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

## v3.0 redesign (2026-12-02)

The first 3D version had three problems, all fixed here:

- **Black background:** ModelViewer creates its swapchain with the
  default (opaque) flags, so the surface came out solid black and hid
  the mansion. The 3D view is now a manual Filament setup with
  `CONFIG_TRANSPARENT` on the swapchain and a translucent view, so the
  mansion image shows through around the lion.
- **Small and dark lion:** the camera now sits closer (about 80% of the
  screen height), the exposure is two stops brighter, and there are
  three strong lights (warm key, cool fill, rim). His suit is also
  recoloured cream/white in the .glb.
- **Basic layout:** the scene is now full screen with the controls
  floating on top, the action bar is a dark glass bar with six actions
  (Food, Money, Roar, Dance, Joke, Sleep), and the Shop is gone — its
  items could never show on the 3D model. Dance spins him 360°, Joke
  makes him tell a Hinglish joke, and the gift button is a daily reward.

## v3.1 cleanup (2026-12-02)

- **Black back fixed:** the lion's back and the top of his mane rendered
  black. The texture and the normals were checked and are fine — the
  cause was the lighting: only the weak rim light reached his back.
  The 3D view now has six directional lights (key, fill, two strong
  back lights, a top light for the mane crown, a low front fill), so
  he is lit from every side. His front is brighter and more even too.
- **Cleaner screen:** the level badge, the "Talking Sheru Bhai" title,
  the XP bar, the gold 3D badge and the rename pencil are gone. The top
  bar now shows only the coins pill, on the right.
- **Daily reward, type-to-say and phrase chips hidden for now:** the
  daily-reward button, the text field with its send button, and the
  one-tap phrase chips are removed from the screen. Their code is still
  in TalkingScreen.kt (claimDaily, sayTypedText, typedText) so they can
  come back — the daily reward as a pop-up and type-to-say as a button.
- **Bottom navigation:** a white floating nav bar at the bottom with
  Home, Calendar, Book and Chat, like the reference. Home is this
  screen; the other three tabs say "coming soon" for now.
- **Action bar removed for now:** the Food / Money / Roar / Dance /
  Joke / Sleep bar is gone from the screen. Its code (feed, moneyRain,
  roar, dance, tellJoke, toggleSleep) is still in TalkingScreen.kt so
  it can come back later. The bottom now shows just the mic button and
  the navigation bar, and the bottom scrim is slimmer to match.

## v3.2 Cars and Houses (2026-12-02)

- **Bottom navigation is now Home, Cars, Houses, Chat** (Calendar and
  Book are gone). Tapping a tab switches the screen; the selected tab
  is gold.
- **Cars tab — Sheru's Garage:** a scrollable gallery of luxury cars
  (a garage full of supercars, and a white-and-gold supercar).
- **Houses tab — Sheru's Mansions:** a scrollable gallery of luxury
  houses (a grand mansion with a double staircase, and a modern pool
  villa at sunset). The four photos are generated images in
  `app/src/main/res/drawable/` (sheru_garage, car_gold, house_mansion,
  house_pool).
- **Display only for now:** the galleries just show the photos with a
  name and a Sheru line each. Tapping a card does nothing yet — making
  them interactive (open a car, walk into a house) is a later step.
  Taps and swipes on these screens are swallowed so they never trigger
  the lion's tap/spin gestures underneath.
- **Chat tab** shows "Chat coming soon!" for now.
- **Credit:** the on-screen "3D model: Ali Haider Kzm · CC-BY" line is
  removed. The credit stays here in the README — the model's CC-BY
  licence still needs the author credited wherever the app is
  published (for example in the store listing).
