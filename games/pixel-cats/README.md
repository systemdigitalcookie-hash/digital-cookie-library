# Pixel Cats

An Android AR prototype: place anime pixel cats around a printed marker. They are still there when you reopen the app.

## Play

1. Install the APK on an ARCore-supported Android phone (Android 8 or newer).
2. Print `app/src/main/assets/marker.png` **15 cm wide** on matte paper and leave it flat where you want your cats.
3. Open the app and point the camera at the marker.
4. Pick a cat, then tap the floor or a table. **Undo** removes the last cat, **Clear** removes all.

Cat positions are saved on the phone, measured from the marker. Moving the printout moves the cats with it.

## Build

Needs JDK 17 or newer, Gradle 8.14 and the Android SDK (platform 35).

```bash
gradle assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
python3 art/make_art.py  # redraw the cats and marker (needs Pillow)
```

## Limits of this version

- One marker.
- Cats sit still (blink and tail only).
- Cats are drawn on top of furniture that should hide them (no depth occlusion).
- Accuracy drifts a little far from the marker. Looking at it again corrects it.
