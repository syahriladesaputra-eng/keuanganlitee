package com.example.keuanganlite

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationUtils.createChannels(context)
        NotificationUtils.showDailyReminder(
            context,
            "Jangan lupa catat pemasukan/pengeluaran hari ini 😉"
        )
    }
}
