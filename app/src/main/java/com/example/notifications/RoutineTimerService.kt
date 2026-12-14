package com.example.notifications

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class RoutineTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = RoutineTimerManager.getInstance(applicationContext)

        when (intent?.action) {
            ACTION_PAUSE -> {
                manager.pauseTimer()
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                manager.resumeTimer()
                return START_STICKY
            }
            ACTION_STOP -> {
                manager.stopTimer()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val state = manager.timerState.value
        if (state == null || state.isCompleted) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = manager.buildOngoingNotification(state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                RoutineTimerManager.ONGOING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(
                RoutineTimerManager.ONGOING_NOTIFICATION_ID,
                notification
            )
        }

        if (state.isRunning) {
            if (state.isExpiredNow()) {
                manager.onTimerCompleted("service_immediate")
                stopSelf()
                return START_NOT_STICKY
            }
            startCompletionMonitor(manager)
            return START_STICKY
        } else {
            monitorJob?.cancel()
            return START_NOT_STICKY
        }
    }

    private fun startCompletionMonitor(manager: RoutineTimerManager) {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                val current = manager.timerState.value
                if (current == null || !current.isRunning || current.isCompleted) {
                    break
                }
                val remainingMs = current.endEpochMillis - System.currentTimeMillis()
                if (remainingMs <= 0L) {
                    manager.onTimerCompleted("service_monitor")
                    stopSelf()
                    break
                }
                delay(remainingMs.coerceAtMost(1_000L))
            }
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_OR_SYNC = "com.example.notifications.action.TIMER_START_OR_SYNC"
        const val ACTION_PAUSE = "com.example.notifications.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.example.notifications.action.TIMER_RESUME"
        const val ACTION_STOP = "com.example.notifications.action.TIMER_STOP"
    }
}
