package com.taskmate.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("TASK_TITLE") ?: "Pengingat Tugas"
        val desc = intent.getStringExtra("TASK_DESC") ?: "Waktunya mengerjakan tugas Anda!"
        
        val notificationHelper = NotificationHelper(context)
        notificationHelper.showTaskNotification(title, desc)
    }
}