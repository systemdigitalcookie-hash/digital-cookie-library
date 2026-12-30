package com.digitalcookie.pixelcats

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class GardenStore(context: Context) {
    private val prefs = context.getSharedPreferences("garden", Context.MODE_PRIVATE)

    fun load(): Garden {
        val array = JSONArray(prefs.getString("plants", "[]"))
        val plants = MutableList(array.length()) {
            val o = array.getJSONObject(it)
            Plant(
                o.getString("marker"),
                Crop.valueOf(o.getString("crop")),
                o.getDouble("x").toFloat(),
                o.getDouble("y").toFloat(),
                o.getDouble("z").toFloat(),
                o.getInt("grown"),
                o.getLong("wateredDay"),
            )
        }
        return Garden(prefs.getInt("coins", 10), prefs.getInt("skippedDays", 0), plants)
    }

    fun save(garden: Garden) {
        val array = JSONArray()
        for (p in garden.plants) {
            array.put(
                JSONObject().put("marker", p.marker).put("crop", p.crop.name)
                    .put("x", p.x.toDouble()).put("y", p.y.toDouble()).put("z", p.z.toDouble())
                    .put("grown", p.grown).put("wateredDay", p.wateredDay),
            )
        }
        prefs.edit().putString("plants", array.toString())
            .putInt("coins", garden.coins).putInt("skippedDays", garden.skippedDays).apply()
    }
}
