// File: InputHandler.kt
// Purpose: Centralized action router with integrated fate events (patched)
package com.xianxia.rpg

import kotlin.random.Random

object InputHandler {

    fun handle(action: String): String {
        val trimmed = action.trim().lowercase()
        val base = SceneManager.handleAction(trimmed)
        val scene = SceneManager.currentScene
        var msg = base

        when (scene) {
            SceneManager.Scene.MEDITATION -> {
                if (trimmed == "meditate") {
                    val event = EventData.tryMeditationEvent()
                    if (event != null) msg = append(msg, event)
                } else if (rollIdle()) {
                    val event = EventData.tryIdleEvent()
                    if (event != null) msg = append(msg, event)
                }
            }
            SceneManager.Scene.ARENA -> {
                if (trimmed == "fight") {
                    if (base.contains("Victory!", true) ||
                        base.contains("stand victorious", true)
                    ) {
                        val event = EventData.tryArenaWinEvent()
                        if (event != null) msg = append(msg, event)
                    }
                } else if (rollIdle()) {
                    val event = EventData.tryIdleEvent()
                    if (event != null) msg = append(msg, event)
                }
            }
            SceneManager.Scene.MARKET,
            SceneManager.Scene.TAVERN,
            SceneManager.Scene.SECT_HALL -> {
                if (rollIdle()) {
                    val event = EventData.tryIdleEvent()
                    if (event != null) msg = append(msg, event)
                }
            }
        }

        return msg
    }

    private fun rollIdle(): Boolean {
        return Random.nextInt(100) < 10
    }

    private fun append(base: String, extra: String): String {
        return if (base.isBlank()) extra.trim()
        else base.trimEnd() + "\n\n" + extra.trim()
    }
}
