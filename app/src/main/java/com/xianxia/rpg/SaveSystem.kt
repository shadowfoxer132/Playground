// File: SaveSystem.kt
// Purpose: Bridge for save/load/reset using existing GameState (fixes all missing refs)
package com.xianxia.rpg

import android.content.Context

object SaveSystem {

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun loadAll() {
        val ctx = appContext ?: return
        GameState.load(ctx)
    }

    fun saveAll() {
        val ctx = appContext ?: return
        GameState.save(ctx)
    }

    fun resetAll() {
        val ctx = appContext ?: return
        GameState.hardReset(ctx)
    }
}
