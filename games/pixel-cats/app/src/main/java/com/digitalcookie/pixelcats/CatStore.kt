package com.digitalcookie.pixelcats

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A cat's kind and its position in metres, measured from the centre of the named [marker]. */
data class Cat(
    val marker: String,
    val kind: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float, // how far it may wander from there
)

class CatStore(context: Context) {
    private val prefs = context.getSharedPreferences("cats", Context.MODE_PRIVATE)

    fun load(): MutableList<Cat> {
        val array = JSONArray(prefs.getString("cats", "[]"))
        return MutableList(array.length()) {
            val o = array.getJSONObject(it)
            Cat(
                o.optString("marker", "wreath"),
                o.getString("kind"),
                o.getDouble("x").toFloat(),
                o.getDouble("y").toFloat(),
                o.getDouble("z").toFloat(),
                o.optDouble("radius", 0.15).toFloat(),
            )
        }
    }

    fun save(cats: List<Cat>) {
        val array = JSONArray()
        for (c in cats) {
            array.put(
                JSONObject().put("marker", c.marker).put("kind", c.kind)
                    .put("x", c.x.toDouble()).put("y", c.y.toDouble()).put("z", c.z.toDouble())
                    .put("radius", c.radius.toDouble()),
            )
        }
        prefs.edit().putString("cats", array.toString()).apply()
    }
}
