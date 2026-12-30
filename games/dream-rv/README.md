# Dream RV

An Android AR toy: park a cel-shaded camper on your table or floor, open it up, paint it and fill it with furniture. Everything is done by touching the screen.

## The plan

**The idea.** Building your own RV is the fun, so the RV starts empty and every part of it does something.

| | This version | Could come next |
|---|---|---|
| **Place it** | Park it on any table or floor, no marker needed. Pinch from table size up to a real 5.4 m. | Remember the spot in the room |
| **Open it** | Roof, side wall (folds down into a deck), entry door, both cab doors, trunk, awning | Drawers, cupboards, lights that switch on |
| **Decorate it** | 39 things to drag in; small things stand on tables; five parts to paint | Choose the layout and the length of the RV; recolour furniture |
| **Hear it** | Everything you touch has its own sound; a cozy tune plays behind it | Pick a tune; campfire and rain sounds |
| **Look** | Two flat tones, hard shadows, ink lines | Night mode with glowing windows; hide the RV behind real furniture |
| **Goals** | None, it is a sandbox | Small wishes to fulfil ("sleep four"), a photo button, a road trip |

**Why its own renderer.** The look needs three simple things: a two-tone shader, a shadow map and a second, inside-out pass for the ink lines. That is one file (`Toon.kt`), it needs no engine, and every model goes to the graphics chip once instead of box by box each frame. A furnished RV is about 30 models and 60,000 triangles.

**Why no marker.** The RV is a toy you put down where you like, so it uses ARCore's own table and floor finding. Your RV is saved; the spot is not.

**Why it stands still.** The RV is pinned to the room, not to the table. ARCore redraws a surface all the time while the phone moves, and anything pinned to that surface shakes with it. `Steady.kt` also eases in the small corrections that are left. The camera view is never smoothed, because the RV would then lag behind the room.

## Play

1. Install the APK on an Android 11 or newer phone that supports ARCore.
2. Point at a table or the floor, move slowly, then tap **Park it here**.
3. Tap the roof, side wall, doors, trunk or awning to open them.
4. Drag things up from the tray. Tap a thing to turn or remove it.
5. Drag anywhere else to spin the RV. Two fingers pinch, twist and slide it.

**Menu** has switches for the music and the sounds, and **Play without the camera**, which shows the RV on a plain backdrop.

## Code

| File | What it holds |
|---|---|
| `Rv.kt` | What has been built, where things fit, saving |
| `Game.kt`, `Hands.kt` | The rules, and what fingers mean |
| `Steady.kt` | Keeps the parked RV still |
| `Sound.kt`, `ArAudio.kt` | Which sound belongs to what, and playing them |
| `RvModel.kt`, `Items.kt`, `Mesh.kt` | The models, drawn in code |
| `Toon.kt`, `Pictures.kt` | The cel-shaded look, and the tray's pictures |
| `ArScreen.kt`, `UiLayer.kt`, `MainActivity.kt` | The camera, the buttons and the app |

To add an item, add one entry to the list in `Items.kt`. Its tray picture is taken from the model.

## Build

Needs JDK 17, Gradle 8.14 and the Android SDK (platform 35). GitHub also builds it on every push; the APK is under the run's artifacts.

```bash
gradle testDebugUnitTest assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
```

`preview/` runs the same models, rules and renderer on a Linux computer with no Android SDK, and puts pictures in `preview/build/shots`:

```bash
cd preview && gradle test run
```

The app icon is the RV model itself: `cd preview && gradle run --args=icon` draws it again after a change to the model.

The sounds and the music are made by `python3 audio/make_audio.py` (needs numpy and soundfile). Nothing in them is sampled or copied.

`app/debug.keystore` is a shared test key, so a new build installs over the old one. Use a private key for a real release.
