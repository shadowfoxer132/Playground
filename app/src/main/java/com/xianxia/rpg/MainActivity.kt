// File: MainActivity.kt
// Purpose: App entry point. Wires core systems, UI, notifications init,
// passive tick loop, debug reset, notification permission request,
// and schedules breakthrough alarms when leaving the app.

package com.xianxia.rpg

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var mainScreen: MainScreen
    private val passiveHandler = Handler(Looper.getMainLooper())
    private var passiveRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Notifications: create channel
        BreakthroughNotifier.init(applicationContext)

        // Ask for POST_NOTIFICATIONS once on Android 13+
        NotificationPermissionHelper.requestIfNeeded(this)

        // ----- Load persistent systems -----
        GameState.load(this)
        InventorySystem.load(this)
        EconomySystem.load(this)
        SectSystem.load(this)
        SectMissions.load(this)
        GlobalTracker.load(this)

        // ----- Build main UI -----
        mainScreen = MainScreen(
            activity = this,
            onChannelQi = {
                // Wire your cultivate button to GameEngine.gainClickQi() in MainScreen/UiBridge.
            },
            onBreakthrough = {
                // Wire your breakthrough button to GameEngine.attemptManualBreakthrough().
            }
        )

        UiBridge.bind(mainScreen)
        setContentView(mainScreen.rootView)

        addDebugResetButton()

        // Offline gains message
        GameState.applyOfflineGains(this)?.let { msg ->
            mainScreen.showMessage(msg, useTypewriter = false)
        }

        // Initial stats
        mainScreen.updateStats(
            qi = PlayerData.qi,
            realmLabel = GameEngine.getCurrentRealmName(),
            nextLabel = GameEngine.getNextRequirementLabel(),
            passive = GameEngine.getPassiveRate()
        )
        mainScreen.showMessage(SceneManager.getSceneDescription(), false)

        startPassiveTick()
    }

    // Handle notification permission result
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        NotificationPermissionHelper.handleRequestResult(this, requestCode, grantResults)
    }

    // =========================================================
    // Passive Qi / HP tick
    // =========================================================
    private fun startPassiveTick() {
        val runnable = object : Runnable {
            override fun run() {
                GameEngine.tickPassive()

                if (!AiSystem.isBattleActive()) {
                    GameEngine.tickHpRegen()
                }

                mainScreen.updateStats(
                    qi = PlayerData.qi,
                    realmLabel = GameEngine.getCurrentRealmName(),
                    nextLabel = GameEngine.getNextRequirementLabel(),
                    passive = GameEngine.getPassiveRate()
                )

                passiveHandler.postDelayed(this, 1000L)
            }
        }

        passiveRunnable = runnable
        passiveHandler.postDelayed(runnable, 1000L)
    }

    // =========================================================
    // Debug Reset Button
    // =========================================================
    private fun addDebugResetButton() {
        val btn = Button(this).apply {
            text = "DEBUG: RESET DATA"
            textSize = 10f
            alpha = 0.85f
            setBackgroundColor(0xFF330000.toInt())
            setTextColor(0xFFFFEEEE.toInt())
            setOnClickListener {
                StartResetPrompt.show(this@MainActivity) {

                    // Stop passive loop
                    passiveRunnable?.let { r -> passiveHandler.removeCallbacks(r) }
                    passiveRunnable = null

                    // Clear systems
                    GameState.resetAll()
                    InventorySystem.resetAll()
                    EconomySystem.resetAll()
                    SectSystem.resetAll()
                    SectMissions.resetAll()
                    GlobalTracker.resetAll()
                    GameEngine.resetAll()
                    BreakthroughNotifier.reset(applicationContext)

                    // Save cleared state
                    GameState.save(this@MainActivity)
                    InventorySystem.save(this@MainActivity)
                    EconomySystem.save(this@MainActivity)
                    SectSystem.save(this@MainActivity)
                    SectMissions.save(this@MainActivity)
                    GlobalTracker.save(this@MainActivity)

                    // Reload
                    GameState.load(this@MainActivity)
                    InventorySystem.load(this@MainActivity)
                    EconomySystem.load(this@MainActivity)
                    SectSystem.load(this@MainActivity)
                    SectMissions.load(this@MainActivity)
                    GlobalTracker.load(this@MainActivity)

                    // Update UI
                    mainScreen.updateStats(
                        qi = PlayerData.qi,
                        realmLabel = GameEngine.getCurrentRealmName(),
                        nextLabel = GameEngine.getNextRequirementLabel(),
                        passive = GameEngine.getPassiveRate()
                    )
                    mainScreen.showMessage("All data has been reset.", false)

                    // Resume loop
                    startPassiveTick()
                }
            }
        }

        mainScreen.rootView.addView(btn)
    }

    // =========================================================
    // Lifecycle persistence
    // =========================================================
    override fun onPause() {
        super.onPause()
        saveAll()

        // Schedule a breakthrough alarm based on current Qi/passive rate/state.
        BreakthroughNotifier.scheduleBreakthroughAlarmIfNeeded(applicationContext)
    }

    override fun onStop() {
        super.onStop()
        saveAll()
    }

    override fun onDestroy() {
        super.onDestroy()
        passiveRunnable?.let { passiveHandler.removeCallbacks(it) }
        passiveRunnable = null
        UiBridge.bind(null)
        saveAll()
    }

    private fun saveAll() {
        GameState.save(this)
        InventorySystem.save(this)
        EconomySystem.save(this)
        SectSystem.save(this)
        SectMissions.save(this)
        GlobalTracker.save(this)
    }
}
