package com.example.keuanganlite

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlin.random.Random

object NotificationUtils {

    private const val CHANNEL_TX_ID = "tx_channel"
    private const val CHANNEL_TX_NAME = "Transaksi"

    private const val CHANNEL_REMINDER_ID = "reminder_channel"
    private const val CHANNEL_REMINDER_NAME = "Pengingat"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val txChannel = NotificationChannel(
            CHANNEL_TX_ID,
            CHANNEL_TX_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi tambah, update, hapus transaksi"
            enableVibration(true)
        }
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER_ID,
            CHANNEL_REMINDER_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi pengingat saat membuka aplikasi"
            enableVibration(true)
        }

        nm.createNotificationChannel(txChannel)
        nm.createNotificationChannel(reminderChannel)
    }

    private fun smallIcon(context: Context): Int {
        val id = context.resources.getIdentifier("ic_stat_money", "drawable", context.packageName)
        return if (id != 0) id else R.drawable.ic_launcher_foreground
    }

    fun showTransactionNotification(context: Context, title: String, message: String) {
        createChannels(context)

        val notif = NotificationCompat.Builder(context, CHANNEL_TX_ID)
            .setSmallIcon(smallIcon(context))
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH) // pop-up kalau channel HIGH
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify(Random.nextInt(100000, 999999), notif)
    }

    fun showDailyReminder(context: Context, message: String) {
        createChannels(context)

        val notif = NotificationCompat.Builder(context, CHANNEL_REMINDER_ID)
            .setSmallIcon(smallIcon(context))
            .setContentTitle("Pengingat Keuangan")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH) // pop-up kalau channel HIGH
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(200001, notif)
    }
}
