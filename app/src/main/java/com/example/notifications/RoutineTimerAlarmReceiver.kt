package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class RoutineTimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        RoutineTimerManager.getInstance(context).onTimerCompleted("alarm")
    }
}
