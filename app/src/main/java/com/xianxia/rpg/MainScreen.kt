// File: MainScreen.kt
// Purpose: Core UI with dark Xianxia aesthetic, navigation, actions,
//          typewriter log, clickable JOIN sect links, clickable SHOP buys,
//          and distinct flash effects for top/bottom buttons.

package com.xianxia.rpg

import android.graphics.Color
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AlphaAnimation
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainScreen(
    private val activity: AppCompatActivity,
    private val onChannelQi: () -> Unit,
    private val onBreakthrough: () -> Unit
) {

    val rootView: LinearLayout

    private val qiText: TextView
    private val realmText: TextView
    private val passiveText: TextView
    private val hpText: TextView
    private val statText: TextView
    private val wealthText: TextView
    private val sceneText: TextView
    private val logText: TextView
    private val actionRow: LinearLayout

    private val uiHandler = Handler(Looper.getMainLooper())
    private var typewriterRunnable: Runnable? = null
    private var inventoryScreen: InventoryScreen? = null

    init {
        rootView = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(32, 32, 32, 24)
        }

        val titleText = TextView(activity).apply {
            text = "Silent Dantian"
            setTextColor(Color.parseColor("#FFD700"))
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setShadowLayer(4f, 0f, 0f, Color.BLACK)
        }

        val underline = View(activity).apply {
            setBackgroundColor(Color.parseColor("#FFD700"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                2
            ).apply { setMargins(32, 4, 32, 12) }
        }

        sceneText = TextView(activity).apply {
            text = SceneManager.getSceneLabel()
            setTextColor(Color.parseColor("#C0A060"))
            textSize = 14f
            gravity = Gravity.CENTER
            setShadowLayer(3f, 0f, 0f, Color.BLACK)
        }

        qiText = makeText(20f, "#FFD700", bold = true)
        realmText = makeText(15f, "#FFC857")
        passiveText = makeText(13f, "#8F8F8F")
        hpText = makeText(13f, "#FF6B6B")
        statText = makeText(12f, "#9AD4FF")
        wealthText = makeText(12f, "#C0FFA8")

        val statsColumn = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(qiText)
            addView(realmText)
            addView(passiveText)
            addView(hpText)
            addView(statText)
            addView(wealthText)
        }

        // -------- Top navigation row (black & gold) --------
        val navRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 10, 0, 10) }
        }

        val navParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        ).apply { setMargins(4, 0, 4, 0) }

        fun navButton(label: String, scene: SceneManager.Scene): Button {
            return Button(activity).apply {
                text = label.uppercase()
                textSize = 12f
                // classic black & gold
                setTextColor(Color.parseColor("#FFD700"))
                setBackgroundColor(Color.parseColor("#101010"))
                setShadowLayer(3f, 0f, 0f, Color.BLACK)
                stateListAnimator = null
                setPadding(0, 8, 0, 8)
                tag = "nav"
                setOnClickListener {
                    pulse(this) // green flash
                    val msg = SceneManager.setScene(scene)
                    refreshHeader()
                    refreshActions()
                    showMessage(msg, false)
                }
            }
        }

        navRow.addView(navButton("Cultivate", SceneManager.Scene.MEDITATION), navParams)
        navRow.addView(navButton("Arena", SceneManager.Scene.ARENA), navParams)
        navRow.addView(navButton("Market", SceneManager.Scene.MARKET), navParams)
        navRow.addView(navButton("Tavern", SceneManager.Scene.TAVERN), navParams)
        navRow.addView(navButton("Sect", SceneManager.Scene.SECT_HALL), navParams)

        // -------- Bottom/action row (purple bar) --------
        actionRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 6, 0, 6) }
        }

        // -------- Scrollable log --------
        val scrollView = ScrollView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(6, 10, 6, 10) }
        }

        logText = TextView(activity).apply {
            setTextColor(Color.parseColor("#C0FFA8"))
            textSize = 15f
            setLineSpacing(4f, 1.1f)
            setShadowLayer(3f, 0f, 0f, Color.BLACK)
            movementMethod = LinkMovementMethod.getInstance()
        }
        scrollView.addView(logText)

        rootView.addView(titleText)
        rootView.addView(underline)
        rootView.addView(sceneText)
        rootView.addView(statsColumn)
        rootView.addView(navRow)
        rootView.addView(actionRow)
        rootView.addView(scrollView)

        refreshHeader()
        refreshActions()
    }

    // ---------- Text helper ----------

    private fun makeText(size: Float, colorHex: String, bold: Boolean = false): TextView {
        return TextView(activity).apply {
            textSize = size
            setTextColor(Color.parseColor(colorHex))
            gravity = Gravity.CENTER_HORIZONTAL
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            setShadowLayer(3f, 0f, 0f, Color.BLACK)
        }
    }

    // ---------- Header / Stats ----------

    fun updateStats(
        qi: Long,
        realmLabel: String,
        nextLabel: String,
        passive: Int
    ) {
        activity.runOnUiThread {
            val stats = StatSystem.getStats()
            val maxHp = stats.maxHp.coerceAtLeast(1)

            val savedHp = CombatSystem.playerCurrentHp
            val currentHp = if (savedHp > 0) {
                savedHp.coerceIn(0, maxHp)
            } else {
                maxHp
            }

            if (CombatSystem.playerCurrentHp <= 0) {
                CombatSystem.playerCurrentHp = currentHp
            }

            val regen = GameEngine.getHpRegenPerSecond(maxHp)

            qiText.text = "Qi: $qi"
            realmText.text = "Realm: $realmLabel  |  Next: $nextLabel"
            passiveText.text = "Qi Flow: +$passive Qi / sec"
            hpText.text = "HP: $currentHp / $maxHp  |  Regen: +$regen HP / sec"
            statText.text = StatSystem.getStatsString()
            wealthText.text = EconomySystem.getWealthString()
            sceneText.text = SceneManager.getSceneLabel()
        }
    }

    private fun refreshHeader() {
        val realm = GameEngine.getCurrentRealmName()
        val next = GameEngine.getNextRequirementLabel()
        val passive = GameEngine.getPassiveRate()
        updateStats(
            qi = PlayerData.qi,
            realmLabel = realm,
            nextLabel = next,
            passive = passive
        )
    }

    // ---------- Log / Message Handling ----------

    fun showMessage(message: String, useTypewriter: Boolean = true) {
        activity.runOnUiThread {
            val text = message.trim()
            if (text.isEmpty()) return@runOnUiThread

            typewriterRunnable?.let { uiHandler.removeCallbacks(it) }

            if (containsJoinPrompt(text)) {
                logText.text = buildJoinClickableText(text)
                logText.movementMethod = LinkMovementMethod.getInstance()
                return@runOnUiThread
            }

            if (containsShopStock(text)) {
                logText.text = buildShopClickableText(text)
                logText.movementMethod = LinkMovementMethod.getInstance()
                return@runOnUiThread
            }

            if (!useTypewriter) {
                logText.text = text
                return@runOnUiThread
            }

            logText.text = ""
            val chars = text.toCharArray()
            var index = 0

            val runnable = object : Runnable {
                override fun run() {
                    if (index < chars.size) {
                        logText.append(chars[index].toString())
                        index++
                        uiHandler.postDelayed(this, 12L)
                    }
                }
            }

            typewriterRunnable = runnable
            uiHandler.post(runnable)
        }
    }

    // ---------- Detection Helpers ----------

    private fun containsJoinPrompt(text: String): Boolean {
        return text.contains("JOIN AZURE") ||
            text.contains("JOIN VERDANT") ||
            text.contains("JOIN TWILIGHT") ||
            text.contains("JOIN IRON")
    }

    private fun containsShopStock(text: String): Boolean {
        return text.contains("The shopkeeper unveils neatly folded robes and helms:")
    }

    // ---------- Clickable Spans: Sect JOIN ----------

    private fun buildJoinClickableText(fullText: String): SpannableString {
        val spannable = SpannableString(fullText)

        fun applyJoinSpan(label: String, action: String) {
            val start = fullText.indexOf(label)
            if (start == -1) return
            val end = start + label.length

            val clickable = object : ClickableSpan() {
                override fun onClick(widget: View) {
                    // text: subtle alpha only
                    pulse(widget)
                    val result = SceneManager.handleAction(action)
                    refreshHeader()
                    refreshActions()
                    showMessage(result, false)
                }
            }

            spannable.setSpan(
                clickable,
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            spannable.setSpan(
                ForegroundColorSpan(Color.parseColor("#FF4444")),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        applyJoinSpan("JOIN AZURE", "join azure")
        applyJoinSpan("JOIN VERDANT", "join verdant")
        applyJoinSpan("JOIN TWILIGHT", "join twilight")
        applyJoinSpan("JOIN IRON", "join iron")

        return spannable
    }

    // ---------- Clickable Spans: Market SHOP BUY ----------

    private fun buildShopClickableText(fullText: String): SpannableString {
        val spannable = SpannableString(fullText)

        var idx = 0
        var searchFrom = 0

        while (true) {
            val pos = fullText.indexOf("BUY", searchFrom)
            if (pos == -1) break

            val start = pos
            val end = pos + 3
            val itemIndex = idx

            val clickable = object : ClickableSpan() {
                override fun onClick(widget: View) {
                    // text: subtle alpha only
                    pulse(widget)
                    val result = EconomySystem.buyShopItemByIndex(itemIndex)
                    val stock = EconomySystem.getShopStockString()
                    showMessage("$result\n\n$stock", false)
                    refreshHeader()
                }
            }

            spannable.setSpan(
                clickable,
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            spannable.setSpan(
                ForegroundColorSpan(Color.parseColor("#FFBB44")),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            idx++
            searchFrom = end
        }

        return spannable
    }

    // ---------- Actions Bar ----------

    fun refreshActions() {
        activity.runOnUiThread {
            actionRow.removeAllViews()
            val scene = SceneManager.currentScene

            fun add(label: String, action: String) {
                val btn = Button(activity).apply {
                    text = label.uppercase()
                    textSize = 12f
                    // bottom/action bar: purple base
                    setTextColor(Color.parseColor("#FFE6FF"))
                    setBackgroundColor(Color.parseColor("#3B1D5A"))
                    setShadowLayer(3f, 0f, 0f, Color.BLACK)
                    stateListAnimator = null
                    setPadding(0, 8, 0, 8)
                    tag = "action"
                    setOnClickListener {
                        pulse(this) // red flash
                        val result = SceneManager.handleAction(action)

                        if (action == "meditate") onChannelQi()
                        if (action == "breakthrough") onBreakthrough()

                        refreshHeader()
                        refreshActions()
                        showMessage(result, false)
                    }
                }
                val lp = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { setMargins(4, 2, 4, 2) }
                actionRow.addView(btn, lp)
            }

            when (scene) {
                SceneManager.Scene.MEDITATION -> {
                    add("Meditate", "meditate")
                    add("Breakthrough", "breakthrough")

                    val invBtn = Button(activity).apply {
                        text = "INVENTORY"
                        textSize = 12f
                        setTextColor(Color.parseColor("#FFE6FF"))
                        setBackgroundColor(Color.parseColor("#3B1D5A"))
                        setShadowLayer(3f, 0f, 0f, Color.BLACK)
                        stateListAnimator = null
                        setPadding(0, 8, 0, 8)
                        tag = "action"
                        setOnClickListener {
                            pulse(this)
                            if (inventoryScreen == null) {
                                inventoryScreen = InventoryScreen(activity)
                            }
                            inventoryScreen?.show()
                        }
                    }
                    val lp = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply { setMargins(4, 2, 4, 2) }
                    actionRow.addView(invBtn, lp)
                }

                SceneManager.Scene.ARENA -> {
                    if (AiSystem.isBattleActive()) {
                        add("Attack", "attack")
                        add("Defend", "defend")
                        add("Skill", "skill")
                        add("Flee", "flee")
                    } else {
                        add("Fight", "fight")
                        add("Return", "meditate")
                    }
                }

                SceneManager.Scene.MARKET -> {
                    add("Buy Herb", "buy herb")
                    add("Buy Wine", "buy wine")
                    add("Sell Core", "sell core")
                    add("Shop", "shop")
                }

                SceneManager.Scene.TAVERN -> {
                    add("Talk Gambler", "talk gambler")
                    add("Gamble Small", "gamble small")
                    add("Gamble Big", "gamble big")
                    add("Wealth", "wealth")
                }

                SceneManager.Scene.SECT_HALL -> {
                    add("Talk Elder", "talk elder")
                    add("Mission", "mission")
                    add("Status", "mission status")
                    add("Complete", "mission complete")
                }
            }
        }
    }

    // ---------- Visual Pulse ----------
    // Top nav buttons: green flash 0.1s.
    // Bottom/action buttons: red flash 0.1s.
    // Text / spans: subtle alpha flicker only.

    private fun pulse(view: View) {
        if (view is Button) {
            val tag = view.tag as? String

            val (baseBg, baseText) = when (tag) {
                "nav" -> Color.parseColor("#101010") to Color.parseColor("#FFD700")
                "action" -> Color.parseColor("#3B1D5A") to Color.parseColor("#FFE6FF")
                else -> view.solidColor to view.currentTextColor
            }

            val flashBg = when (tag) {
                "nav" -> Color.parseColor("#2E7D32") // green
                "action" -> Color.parseColor("#B71C1C") // red
                else -> Color.parseColor("#555555")
            }

            view.setBackgroundColor(flashBg)
            view.setTextColor(Color.WHITE)

            uiHandler.postDelayed({
                view.setBackgroundColor(baseBg)
                view.setTextColor(baseText)
            }, 100L)
        } else {
            val anim = AlphaAnimation(0.7f, 1f).apply {
                duration = 80L
                fillAfter = false
            }
            view.startAnimation(anim)
        }
    }

    fun detach() {
        typewriterRunnable?.let { uiHandler.removeCallbacks(it) }
        typewriterRunnable = null
    }
}
