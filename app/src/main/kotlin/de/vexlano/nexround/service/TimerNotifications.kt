package de.vexlano.nexround.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import de.vexlano.nexround.MainActivity
import de.vexlano.nexround.R
import de.vexlano.nexround.domain.TimeFormat
import de.vexlano.nexround.domain.TimerState

/**
 * The ongoing timer notification and its channel. Texts are read in the app language chosen
 * in the settings, which a service context does not carry below API 33; the notification is
 * only posted again when its text changes.
 */
class TimerNotifications(private val context: Context) {

    private var localizedContext: Context = ContextCompat.getContextForLanguage(context)
    private var lastShownText: String? = null
    private val openAppIntent: PendingIntent by lazy {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    /** Rebuilds the context the texts are read from, so a changed app language takes effect. */
    fun refreshLocale() {
        localizedContext = ContextCompat.getContextForLanguage(context)
    }

    /** Creates the notification channel, or renames it in the current app language. */
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            localizedString(R.string.timer_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        notificationManager().createNotificationChannel(channel)
    }

    /** Posts the notification for an active [state] when its text differs from the one shown. */
    fun update(state: TimerState) {
        if (!state.isActive) return
        val text = notificationText(state)
        if (text == lastShownText) return
        lastShownText = text
        notificationManager().notify(NOTIFICATION_ID, build(state))
    }

    /** Applies a configuration change: new language for channel and texts, notification posted again. */
    fun onConfigurationChanged(state: TimerState) {
        refreshLocale()
        createChannel()
        lastShownText = null
        update(state)
    }

    /** Builds the notification for [state], e.g. to promote the service to the foreground. */
    fun build(state: TimerState): Notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setContentTitle(context.getString(R.string.app_name))
        .setContentText(notificationText(state))
        .setSmallIcon(R.drawable.ic_launcher)
        .setOngoing(state.isCounting)
        .setOnlyAlertOnce(true)
        .setContentIntent(openAppIntent)
        .build()

    /** Removes the notification. */
    fun cancel() {
        notificationManager().cancel(NOTIFICATION_ID)
    }

    private fun notificationText(state: TimerState): String = when (state) {
        is TimerState.Countdown -> localizedString(R.string.timer_countdown, state.remainingSeconds)
        is TimerState.Running -> listOfNotNull(state.currentPhase.label, TimeFormat.clock(state.remainingMs)).joinToString(" · ")
        is TimerState.Paused -> localizedString(R.string.timer_paused)
        TimerState.Idle -> localizedString(R.string.timer_preparing)
    }

    private fun localizedString(id: Int, vararg args: Any): String = localizedContext.getString(id, *args)

    private fun notificationManager(): NotificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        /** Id of the timer notification, also used when the service enters the foreground. */
        const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "timer"
    }
}
