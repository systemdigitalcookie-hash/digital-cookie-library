# Pixel Cats

An Android AR prototype: place 3D pixel cats that walk around, anchored to a marker. They are still there when you reopen the app.

## Play

1. Install the APK on an ARCore-supported Android phone (Android 9 or newer, 64-bit).
2. The marker is the Christmas wreath in `app/src/main/assets/wreath.jpg`. Leave it where it is.
3. Open the app, point the camera at the wreath and move a little side to side until it is recognised.
4. Pick a cat, then tap the floor or a table. **Undo** removes the last cat, **Clear** removes all.

Cat positions are saved on the phone, measured from the marker. Moving the printout moves the cats with it.

## Garden

Pick a seed and tap the floor to plant it. Tap a plant to water it (blue marker) or harvest it (yellow marker). A watered plant grows one step when the day changes; a dry one waits.

| Crop | Seed | Sells for | Watered days |
|---|---|---|---|
| Radish | free | 3 | 1 |
| Carrot | 5 | 12 | 2 |
| Sunflower | 10 | 28 | 3 |

You can also hold your index fingertip over a plant for about a second to water or harvest it. This compares positions on screen only, not how far away your hand is. Hand tracking uses MediaPipe and its `hand_landmarker.task` model, both from Google (Apache 2.0), and the app is built for 64-bit (arm64) phones only.

**Skip a day** is a testing button. Run the rule tests with `gradle testDebugUnitTest`.

## Your own marker

Tap **Marker**, then **Take a photo of a new marker**. Fill the frame with a flat, detailed object and press **Capture**. The app measures its size from the camera. Your photo stays on the phone and replaces the built-in markers until you switch back.

## Build

Needs JDK 17 or newer, Gradle 8.14 and the Android SDK (platform 35).

```bash
gradle assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
python3 art/make_art.py    # redraw the button icons and printed marker (needs Pillow)
python3 art/make_model.py  # rebuild the 3D cat
```

## Limits of this version

- `arcoreimg` scores the wreath photos 80 (`wreath.jpg`, bright) and 70 (`wreath_dim.jpg`); 75 is recommended. The app also accepts `marker.png` (scores 100) printed 15 cm wide. Each marker keeps its own cats.
- Cats wander in a small circle. They can walk through each other.
- Cats are drawn on top of furniture that should hide them (no depth occlusion).
- Accuracy drifts a little far from the marker. Looking at it again corrects it.
