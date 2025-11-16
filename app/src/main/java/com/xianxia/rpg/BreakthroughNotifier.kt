// File: BreakthroughNotifier.kt
// Purpose:
//   Handles cultivation progress notifications for both minor and major realms.
//   - Detects automatic minor realm breakthroughs and notifies immediately.
//   - Detects when a major breakthrough is available and sends "ready" notice.
//   - Used by MainActivity (onPause) and by BreakthroughAlarmReceiver for offline updates.

package com.xianxia.rpg

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object BreakthroughNotifier {

    private const val CHANNEL_ID = "breakthrough_channel"
    private const val CHANNEL_NAME = "Cultivation Alerts"
    private const val CHANNEL_DESC = "Notifies when you advance realms or reach a breakthrough."
    private const val NOTIFICATION_ID_MAJOR = 1001
    private const val NOTIFICATION_ID_MINOR = 1002

    internal const val ACTION_BREAKTHROUGH_ALARM = "com.xianxia.rpg.ACTION_BREAKTHROUGH_ALARM"

    // Track last notified state to avoid spamming
    private var lastMajorIndex = -1
    private var lastMinorStep = -1

    // ------------------------------------------------------------
    // Init / Reset
    // ------------------------------------------------------------

    fun init(context: Context) {
        createChannel(context)
        lastMajorIndex = GameEngine.currentRealmIndex
    }

    fun reset(context: Context? = null) {
        context ?: return
        NotificationManagerCompat.from(context).cancelAll()
        lastMajorIndex = -1
        lastMinorStep = -1
    }

    // ------------------------------------------------------------
    // Scheduling (called from MainActivity.onPause)
    // ------------------------------------------------------------

    fun scheduleBreakthroughAlarmIfNeeded(context: Context) {
        cancelScheduledAlarm(context)

        // Always reinitialize realm indices for notification tracking
        lastMajorIndex = GameEngine.currentRealmIndex
        lastMinorStep = getCurrentMinorStepSafe()

        // If major realm ready now → schedule alarm shortly after exit
        if (GameEngine.isBreakthroughReady()) {
            scheduleAlarm(context, 5_000L)
            return
        }

        // Predict when next major threshold will be hit
        val rate = GameEngine.getPassiveRate().coerceAtLeast(0)
        if (rate <= 0) return

        val nextIndex = GameEngine.currentRealmIndex + 1
        if (nextIndex > CultivationRanks.getMaxIndex()) return

        val requiredQi = CultivationRanks.getQiRequired(nextIndex)
        if (requiredQi <= 0L || requiredQi == Long.MAX_VALUE) return

        val currentQi = PlayerData.qi.coerceAtLeast(0L)
        if (currentQi >= requiredQi) {
            scheduleAlarm(context, 5_000L)
            return
        }

        val remaining = requiredQi - currentQi
        val rateLong = rate.toLong()
        val seconds = (remaining + rateLong - 1L) / rateLong
        val millis = (seconds * 1000L).coerceAtMost(7L * 24L * 60L * 60L * 1000L)
        scheduleAlarm(context, millis)
    }

    private fun scheduleAlarm(context: Context, delayMillis: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, BreakthroughAlarmReceiver::class.java).apply {
            action = ACTION_BREAKTHROUGH_ALARM
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_UPDATE_CURRENT

        val pi = PendingIntent.getBroadcast(context, 0, intent, flags)

        val triggerAt = System.currentTimeMillis() + delayMillis.coerceAtLeast(3_000L)
        am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    private fun cancelScheduledAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, BreakthroughAlarmReceiver::class.java).apply {
            action = ACTION_BREAKTHROUGH_ALARM
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_NO_CREATE

        val pi = PendingIntent.getBroadcast(context, 0, intent, flags) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    // ------------------------------------------------------------
    // Notifications
    // ------------------------------------------------------------

    /**
     * Called when app is reopened or via BreakthroughAlarmReceiver.
     * - Posts major realm "ready" notifications.
     * - Posts minor realm progress if you advanced since last check.
     */
    fun notifyIfEligible(context: Context) {
        createChannel(context)

        val major = GameEngine.currentRealmIndex
        val minor = getCurrentMinorStepSafe()

        // Minor realm progress notification
        if (major == lastMajorIndex && minor > lastMinorStep && minor < 10) {
            val realmName = CultivationRanks.getName(major)
            val message = "You broke through to Minor Realm $minor of $realmName."
            showNotification(context, message, false)
            lastMinorStep = minor
            return
        }

        // Major realm breakthrough notification
        if (GameEngine.isBreakthroughReady()) {
            val nextIndex = major + 1
            val realmName = if (nextIndex <= CultivationRanks.getMaxIndex())
                CultivationRanks.getName(nextIndex)
            else
                "your next realm"

            val message = "You are ready for a Major Realm breakthrough into $realmName!"
            showNotification(context, message, true)
        }

        lastMajorIndex = major
        lastMinorStep = minor
    }

    private fun showNotification(context: Context, message: String, major: Boolean) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_UPDATE_CURRENT

        val pendingIntent = PendingIntent.getActivity(context, 0, intent, flags)

        val builder = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        ).apply {
            setSmallIcon(android.R.drawable.star_on)
            setContentTitle(
                if (major) "Major Breakthrough Awaits!" else "Minor Breakthrough Achieved!"
            )
            setContentText(message)
            setPriority(NotificationCompat.PRIORITY_HIGH)
            setAutoCancel(true)
            setContentIntent(pendingIntent)
        }

        val id = if (major) NOTIFICATION_ID_MAJOR else NOTIFICATION_ID_MINOR
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }

    // ------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------

    private fun getCurrentMinorStepSafe(): Int {
        return try {
            val stepField = GameEngine::class.java.getDeclaredField("currentMinorStep")
            stepField.isAccessible = true
            (stepField.get(GameEngine) as? Int) ?: 1
        } catch (_: Throwable) {
            1
        }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESC
        }

        manager.createNotificationChannel(channel)
    }
}
