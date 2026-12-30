package com.digitalcookie.dreamrv

import android.content.Context

/** Keeps the RV on the phone, so it is as you left it the next time you open the app. */
class Store(context: Context) {
    private val kept = context.getSharedPreferences("rv", Context.MODE_PRIVATE)
    private var savedRv: Rv? = null
    private var savedScale = 0f

    fun loadRv() = Rv.load(kept.getString("rv", "")!!).also { savedRv = it }
    fun loadScale() = kept.getFloat("scale", Stand.TABLE).coerceIn(Stand.SMALLEST, 1f).also { savedScale = it }

    fun loadSwitch(name: String) = kept.getBoolean(name, true)
    fun saveSwitch(name: String, on: Boolean) = kept.edit().putBoolean(name, on).apply()

    /** Cheap to call every frame: it only writes when something changed. */
    fun save(rv: Rv, scale: Float) {
        if (rv === savedRv && scale == savedScale) return
        kept.edit().putString("rv", rv.save()).putFloat("scale", scale).apply()
        savedRv = rv
        savedScale = scale
    }
}
