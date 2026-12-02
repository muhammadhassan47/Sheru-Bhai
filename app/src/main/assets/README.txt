3D CHARACTER — HOW TO ADD SHERU BHAI
====================================

Put your 3D character file in THIS folder, named exactly:

    sheru.glb

The app looks for that one file when it starts:
- If sheru.glb is here, the real 3D lion appears in the gold mansion.
- If it is missing, the app shows the 2D drawn lion instead.
  Nothing breaks — the mic, talk-back, money rain, shop and sounds
  all work the same either way.

WHAT FILE TO USE
--------------
Send a .glb file (GLB = one file with the model, textures and
animations together). That is the format the app reads.

If your character is a different format:
- .fbx / .obj / .blend -> open it in Blender (free), then
  File -> Export -> glTF 2.0 (.glb), and save it as sheru.glb.
- A plain .obj has no animations, so the lion will stand still
  (he still talks with his voice and reacts to taps).

ANIMATIONS THE APP LOOKS FOR (by name, if your model has them)
---------------------------------------------------------------
- Idle   : loops when he is doing nothing.
- Talk   : plays while he is speaking.
- Roar   : plays once when you tap Roar.
- Wave   : plays once when you tap his paw (or tap him anywhere).
- Dance  : plays once during the money rain.

Animation names are matched ignoring case, and a "Armature|"
prefix from Blender is ignored. If an animation is missing,
the app just keeps the idle one — no error.

KEEPING THE FILE SIZE SANE
-------------------------
A character of a few MB is fine. Very large files (50 MB+)
make the app slow to install, so keep textures 1024px or less
if you can.

NOTE: this .glb is a binary file. It cannot be pushed to GitHub
with the code — put it in this folder in your cloned project
yourself, or send it to the assistant to include in the zip.
