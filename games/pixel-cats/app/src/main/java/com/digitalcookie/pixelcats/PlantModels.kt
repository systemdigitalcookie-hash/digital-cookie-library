package com.digitalcookie.pixelcats

import android.content.Context
import org.json.JSONObject

/** A coloured box in cat pixels: from a corner, with a size. */
class Block(val x: Float, val y: Float, val z: Float, val w: Float, val h: Float, val d: Float, val colour: String)

/** The plant pictures from plants.json: four growth stages per crop. */
class PlantModels(context: Context) {
    private val stages: Map<Crop, List<List<Block>>>

    init {
        val json = JSONObject(context.assets.open("plants.json").bufferedReader().use { it.readText() })
        stages = Crop.values().associateWith { crop ->
            val list = json.getJSONArray(crop.name)
            List(list.length()) { s ->
                val boxes = list.getJSONArray(s)
                List(boxes.length()) {
                    val b = boxes.getJSONArray(it)
                    val v = FloatArray(6) { i -> b.getDouble(i).toFloat() }
                    Block(v[0], v[1], v[2], v[3] - v[0], v[4] - v[1], v[5] - v[2], b.getString(6))
                }
            }
        }
    }

    fun boxes(crop: Crop, stage: Int) = stages.getValue(crop)[stage]
}
