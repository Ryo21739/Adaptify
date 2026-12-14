package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RoutineTimerState(
    val timerKey: String,
    val activityId: Long,
    val routineId: Long,
    val routineName: String,
    val activityTitle: String,
    val totalSeconds: Int,
    val endEpochMillis: Long,
    val pausedRemainingSeconds: Int,
    val isRunning: Boolean,
    val isCompleted: Boolean,
    val completionNotifiedAtMs: Long
) {
    fun computeRemainingSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        if (isCompleted) return 0
        if (!isRunning) return pausedRemainingSeconds.coerceAtLeast(0)
        val remainingMs = endEpochMillis - nowMs
        if (remainingMs <= 0L) return 0
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    fun isExpiredNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        return isRunning && endEpochMillis > 0L && nowMs >= endEpochMillis
    }
}

class RoutineTimerManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val lock = Any()
    private val _timerState = MutableStateFlow(loadPersistedState())
    val timerState: StateFlow<RoutineTimerState?> = _timerState.asStateFlow()

    init {
        ensureChannels()
        reconcileOnInit()
    }

    private fun reconcileOnInit() {
        val current = _timerState.value ?: return
        if (current.isExpiredNow() && current.completionNotifiedAtMs == 0L) {
            onTimerCompleted("init")
        }
    }

    fun startRoutineTimer(
        activityId: Long,
        routineId: Long,
        routineName: String,
        activityTitle: String,
        durationMinutes: Int,
        forceRestart: Boolean = false
    ) {
        val key = buildKey(activityId, routineId, activityTitle)
        val safeTotalSeconds = (durationMinutes.coerceAtLeast(1)) * 60
        synchronized(lock) {
            val existing = _timerState.value
            if (!forceRestart && existing != null && existing.timerKey == key && !existing.isCompleted) {
                if (existing.isRunning) {
                    if (existing.isExpiredNow()) {
                        completeLocked("start_check")
                    } else {
                        scheduleCompletionAlarm(existing.endEpochMillis)
                        startOrUpdateForegroundService(existing)
                    }
                    return
                } else {
                    resumeLocked(existing)
                    return
                }
            }

            val now = System.currentTimeMillis()
            val endMs = now + safeTotalSeconds * 1000L
            val next = RoutineTimerState(
                timerKey = key,
                activityId = activityId,
                routineId = routineId,
                routineName = routineName.ifBlank { "Routine" },
                activityTitle = activityTitle.ifBlank { "Focus Block" },
                totalSeconds = safeTotalSeconds,
                endEpochMillis = endMs,
                pausedRemainingSeconds = safeTotalSeconds,
                isRunning = true,
                isCompleted = false,
                completionNotifiedAtMs = 0L
            )
            cancelCompletionAlarm()
            notificationManager.cancel(DONE_NOTIFICATION_ID)
            saveAndEmitLocked(next)
            scheduleCompletionAlarm(endMs)
            startOrUpdateForegroundService(next)
        }
    }

    fun pauseTimer() {
        synchronized(lock) {
            val current = _timerState.value ?: return
            if (!current.isRunning || current.isCompleted) return
            val remaining = current.computeRemainingSeconds()
            if (remaining <= 0) {
                completeLocked("pause_expired")
                return
            }
            val updated = current.copy(
                isRunning = false,
                endEpochMillis = 0L,
                pausedRemainingSeconds = remaining
            )
            cancelCompletionAlarm()
            saveAndEmitLocked(updated)
            startOrUpdateForegroundService(updated)
        }
    }

    fun resumeTimer() {
        synchronized(lock) {
            val current = _timerState.value ?: return
            if (current.isRunning || current.isCompleted) return
            resumeLocked(current)
        }
    }

    private fun resumeLocked(current: RoutineTimerState) {
        val remaining = current.pausedRemainingSeconds.coerceAtLeast(1)
        val endMs = System.currentTimeMillis() + remaining * 1000L
        val updated = current.copy(
            isRunning = true,
            endEpochMillis = endMs
        )
        notificationManager.cancel(DONE_NOTIFICATION_ID)
        saveAndEmitLocked(updated)
        scheduleCompletionAlarm(endMs)
        startOrUpdateForegroundService(updated)
    }

    fun togglePauseResume() {
        val current = _timerState.value ?: return
        if (current.isCompleted) return
        if (current.isRunning) pauseTimer() else resumeTimer()
    }

    fun stopTimer() {
        synchronized(lock) {
            cancelCompletionAlarm()
            notificationManager.cancel(ONGOING_NOTIFICATION_ID)
            notificationManager.cancel(DONE_NOTIFICATION_ID)
            saveAndEmitLocked(null)
            stopForegroundService()
        }
    }

    fun onTimerCompleted(source: String) {
        synchronized(lock) {
            completeLocked(source)
        }
    }

    fun checkExpiredNow(): Boolean {
        synchronized(lock) {
            val current = _timerState.value ?: return false
            if (current.isExpiredNow()) {
                completeLocked("ui_tick")
                return true
            }
            return false
        }
    }

    fun rescheduleOnBoot() {
        synchronized(lock) {
            val current = _timerState.value ?: return
            if (!current.isRunning || current.isCompleted) return
            val now = System.currentTimeMillis()
            if (current.endEpochMillis <= now) {
                completeLocked("boot_expired")
            } else {
                scheduleCompletionAlarm(current.endEpochMillis)
                startOrUpdateForegroundService(current)
            }
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun buildOngoingNotification(state: RoutineTimerState): Notification {
        ensureChannels()
        val ongoingChannelId = appContext.getString(R.string.timer_ongoing_channel_id)

        val openAppPending = buildOpenAppPendingIntent()
        val stopPending = buildServiceActionPendingIntent(
            action = RoutineTimerService.ACTION_STOP,
            requestCode = REQ_ACTION_STOP
        )

        val builder = NotificationCompat.Builder(appContext, ongoingChannelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${state.routineName} • In Progress")
            .setContentIntent(openAppPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (state.isRunning && state.endEpochMillis > 0L) {
            val togglePending = buildServiceActionPendingIntent(
                action = RoutineTimerService.ACTION_PAUSE,
                requestCode = REQ_ACTION_PAUSE
            )
            builder
                .setContentText("Now focusing: ${state.activityTitle}")
                .setWhen(state.endEpochMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .addAction(0, "Pause", togglePending)
        } else {
            val remainingText = formatTimer(state.computeRemainingSeconds())
            val resumePending = buildServiceActionPendingIntent(
                action = RoutineTimerService.ACTION_RESUME,
                requestCode = REQ_ACTION_RESUME
            )
            builder
                .setContentText("Timer paused • $remainingText remaining")
                .setUsesChronometer(false)
                .setShowWhen(false)
                .addAction(0, "Resume", resumePending)
        }

        builder.addAction(0, "Stop", stopPending)
        return builder.build()
    }

    private fun completeLocked(source: String) {
        val current = _timerState.value ?: return
        if (current.completionNotifiedAtMs > 0L) {
            cancelCompletionAlarm()
            notificationManager.cancel(ONGOING_NOTIFICATION_ID)
            stopForegroundService()
            return
        }

        val now = System.currentTimeMillis()
        val completedState = current.copy(
            isRunning = false,
            isCompleted = true,
            pausedRemainingSeconds = 0,
            completionNotifiedAtMs = now
        )
        cancelCompletionAlarm()
        saveAndEmitLocked(completedState)
        notificationManager.cancel(ONGOING_NOTIFICATION_ID)
        stopForegroundService()
        showCompletionNotification(completedState)
    }

    private fun showCompletionNotification(state: RoutineTimerState) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannels()
        val doneChannelId = appContext.getString(R.string.timer_done_channel_id)
        val openPending = buildOpenAppPendingIntent()
        val soundUri = resolveCompletionSoundUri()

        val title = "Time's up! ${state.activityTitle} finished"
        val body = "Your ${state.routineName} timer has ended. Tap to mark it complete or move to the next step."

        val notification = NotificationCompat.Builder(appContext, doneChannelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0L, 350L, 200L, 350L))
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        notificationManager.notify(DONE_NOTIFICATION_ID, notification)
    }

    private fun scheduleCompletionAlarm(endEpochMillis: Long) {
        val triggerAt = endEpochMillis.coerceAtLeast(System.currentTimeMillis() + 500L)
        val alarmPending = buildAlarmPendingIntent()

        runCatching {
            if (canScheduleExactAlarms()) {
                val showIntent = buildOpenAppPendingIntent()
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAt, showIntent),
                    alarmPending
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    alarmPending
                )
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    alarmPending
                )
            }
        }
    }

    private fun cancelCompletionAlarm() {
        runCatching {
            alarmManager.cancel(buildAlarmPendingIntent())
        }
    }

    private fun startOrUpdateForegroundService(state: RoutineTimerState) {
        val intent = Intent(appContext, RoutineTimerService::class.java).apply {
            action = RoutineTimerService.ACTION_START_OR_SYNC
        }
        runCatching {
            ContextCompat.startForegroundService(appContext, intent)
        }.onFailure {
            // If foreground service launch is restricted from background (e.g. boot),
            // post/update notification directly when permission is granted; AlarmManager still fires on time.
            val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            if (canPost) {
                notificationManager.notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification(state))
            }
        }
    }

    private fun stopForegroundService() {
        runCatching {
            appContext.stopService(Intent(appContext, RoutineTimerService::class.java))
        }
    }

    private fun ensureChannels() {
        val ongoingId = appContext.getString(R.string.timer_ongoing_channel_id)
        val ongoingName = appContext.getString(R.string.timer_ongoing_channel_name)
        val ongoingDesc = appContext.getString(R.string.timer_ongoing_channel_description)

        val ongoingChannel = NotificationChannel(
            ongoingId,
            ongoingName,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = ongoingDesc
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        notificationManager.createNotificationChannel(ongoingChannel)

        val doneId = appContext.getString(R.string.timer_done_channel_id)
        val doneName = appContext.getString(R.string.timer_done_channel_name)
        val doneDesc = appContext.getString(R.string.timer_done_channel_description)

        val soundUri = resolveCompletionSoundUri()
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val doneChannel = NotificationChannel(
            doneId,
            doneName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = doneDesc
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 350L, 200L, 350L)
            setSound(soundUri, audioAttrs)
        }
        notificationManager.createNotificationChannel(doneChannel)
    }

    private fun resolveCompletionSoundUri(): Uri {
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_NOTIFICATION_URI
    }

    private fun buildAlarmPendingIntent(): PendingIntent {
        val intent = Intent(appContext, RoutineTimerAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            appContext,
            REQ_TIMER_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildOpenAppPendingIntent(): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ACTIVE_TIMER, true)
        }
        return PendingIntent.getActivity(
            appContext,
            REQ_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildServiceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(appContext, RoutineTimerService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun saveAndEmitLocked(state: RoutineTimerState?) {
        if (state == null) {
            prefs.edit().clear().commit()
        } else {
            prefs.edit()
                .putString(KEY_TIMER_KEY, state.timerKey)
                .putLong(KEY_ACTIVITY_ID, state.activityId)
                .putLong(KEY_ROUTINE_ID, state.routineId)
                .putString(KEY_ROUTINE_NAME, state.routineName)
                .putString(KEY_ACTIVITY_TITLE, state.activityTitle)
                .putInt(KEY_TOTAL_SECONDS, state.totalSeconds)
                .putLong(KEY_END_EPOCH_MS, state.endEpochMillis)
                .putInt(KEY_PAUSED_REMAINING, state.pausedRemainingSeconds)
                .putBoolean(KEY_IS_RUNNING, state.isRunning)
                .putBoolean(KEY_IS_COMPLETED, state.isCompleted)
                .putLong(KEY_NOTIFIED_AT_MS, state.completionNotifiedAtMs)
                .commit()
        }
        _timerState.value = state
    }

    private fun loadPersistedState(): RoutineTimerState? {
        val timerKey = prefs.getString(KEY_TIMER_KEY, null) ?: return null
        return RoutineTimerState(
            timerKey = timerKey,
            activityId = prefs.getLong(KEY_ACTIVITY_ID, 0L),
            routineId = prefs.getLong(KEY_ROUTINE_ID, 0L),
            routineName = prefs.getString(KEY_ROUTINE_NAME, "Routine") ?: "Routine",
            activityTitle = prefs.getString(KEY_ACTIVITY_TITLE, "Focus Block") ?: "Focus Block",
            totalSeconds = prefs.getInt(KEY_TOTAL_SECONDS, 600),
            endEpochMillis = prefs.getLong(KEY_END_EPOCH_MS, 0L),
            pausedRemainingSeconds = prefs.getInt(KEY_PAUSED_REMAINING, 0),
            isRunning = prefs.getBoolean(KEY_IS_RUNNING, false),
            isCompleted = prefs.getBoolean(KEY_IS_COMPLETED, false),
            completionNotifiedAtMs = prefs.getLong(KEY_NOTIFIED_AT_MS, 0L)
        )
    }

    companion object {
        const val EXTRA_OPEN_ACTIVE_TIMER = "extra_open_active_timer"
        const val ONGOING_NOTIFICATION_ID = 4101
        const val DONE_NOTIFICATION_ID = 4102

        private const val PREFS_NAME = "adaptify_routine_timer_prefs"
        private const val KEY_TIMER_KEY = "timer_key"
        private const val KEY_ACTIVITY_ID = "activity_id"
        private const val KEY_ROUTINE_ID = "routine_id"
        private const val KEY_ROUTINE_NAME = "routine_name"
        private const val KEY_ACTIVITY_TITLE = "activity_title"
        private const val KEY_TOTAL_SECONDS = "total_seconds"
        private const val KEY_END_EPOCH_MS = "end_epoch_ms"
        private const val KEY_PAUSED_REMAINING = "paused_remaining_seconds"
        private const val KEY_IS_RUNNING = "is_running"
        private const val KEY_IS_COMPLETED = "is_completed"
        private const val KEY_NOTIFIED_AT_MS = "completion_notified_at_ms"

        private const val REQ_TIMER_ALARM = 4201
        private const val REQ_OPEN_APP = 4202
        private const val REQ_ACTION_PAUSE = 4203
        private const val REQ_ACTION_RESUME = 4204
        private const val REQ_ACTION_STOP = 4205

        @Volatile
        private var instance: RoutineTimerManager? = null

        fun getInstance(context: Context): RoutineTimerManager {
            return instance ?: synchronized(this) {
                instance ?: RoutineTimerManager(context).also { instance = it }
            }
        }

        fun buildKey(activityId: Long, routineId: Long, activityTitle: String): String {
            return if (activityId > 0L) {
                "activity_$activityId"
            } else {
                "adhoc_${routineId}_${activityTitle.trim().lowercase()}"
            }
        }

        fun formatTimer(totalSeconds: Int): String {
            val safe = totalSeconds.coerceAtLeast(0)
            val hours = safe / 3600
            val mins = (safe % 3600) / 60
            val secs = safe % 60
            return if (hours > 0) {
                "%d:%02d:%02d".format(hours, mins, secs)
            } else {
                "%02d:%02d".format(mins, secs)
            }
        }
    }
}
