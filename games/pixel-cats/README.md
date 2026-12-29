# Pixel Cats

An Android AR prototype: place anime pixel cats around a printed marker. They are still there when you reopen the app.

## Play

1. Install the APK on an ARCore-supported Android phone (Android 8 or newer).
2. The marker is the Christmas wreath in `app/src/main/assets/wreath.jpg`. Leave it where it is.
3. Open the app, point the camera at the wreath and move a little side to side until it is recognised.
4. Pick a cat, then tap the floor or a table. **Undo** removes the last cat, **Clear** removes all.

Cat positions are saved on the phone, measured from the marker. Moving the printout moves the cats with it.

## Build

Needs JDK 17 or newer, Gradle 8.14 and the Android SDK (platform 35).

```bash
gradle assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
python3 art/make_art.py  # redraw the cats and marker (needs Pillow)
```

## Limits of this version

- One marker. The wreath scores 55 of 100 in `arcoreimg` (75 is recommended), so detection may be unreliable. `marker.png` scores 100: to go back, load it in `MainActivity.kt` and print it 15 cm wide.
- Cats sit still (blink and tail only).
- Cats are drawn on top of furniture that should hide them (no depth occlusion).
- Accuracy drifts a little far from the marker. Looking at it again corrects it.
