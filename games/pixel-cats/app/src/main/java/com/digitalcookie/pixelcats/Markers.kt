package com.digitalcookie.pixelcats

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.ar.core.AugmentedImageDatabase
import com.google.ar.core.Session
import java.io.File

// Outer width of the real wreath in metres. An estimate: measure it and change this.
private const val WREATH_WIDTH = 0.30f

/** Which pictures the app looks for: the player's own photo, or else the built-in ones. */
class Markers(private val context: Context) {
    private val prefs = context.getSharedPreferences("marker", Context.MODE_PRIVATE)
    private val photo = File(context.filesDir, "marker.png")

    val isCustom get() = photo.exists() && prefs.contains("width")

    /** Throws ImageInsufficientQualityException if [picture] is too plain to recognise. */
    fun saveCustom(session: Session, picture: Bitmap, width: Float) {
        AugmentedImageDatabase(session).addImage("custom", picture, width) // check before keeping it
        photo.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        prefs.edit().putFloat("width", width).apply()
    }

    fun reset() {
        photo.delete()
        prefs.edit().clear().apply()
    }

    fun database(session: Session): AugmentedImageDatabase {
        val database = AugmentedImageDatabase(session)
        if (isCustom) {
            database.addImage("custom", BitmapFactory.decodeFile(photo.path), prefs.getFloat("width", 0f))
        } else {
            fun asset(name: String) = context.assets.open(name).use { BitmapFactory.decodeStream(it) }
            // Each wreath picture is wider or narrower than the wreath by the margin of its crop.
            database.addImage("wreath", asset("wreath.jpg"), WREATH_WIDTH * 1.08f)
            database.addImage("wreath_dim", asset("wreath_dim.jpg"), WREATH_WIDTH * 0.87f)
            database.addImage("printed", asset("marker.png"), 0.15f) // print it 15 cm wide
        }
        return database
    }
}
