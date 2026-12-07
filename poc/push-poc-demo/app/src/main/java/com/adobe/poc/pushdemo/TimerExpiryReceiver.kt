package com.adobe.poc.pushdemo

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TimerExpiryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PocNotifications.ACTION_TIMER_EXPIRED) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val id = intent.getIntExtra(PocNotifications.EXTRA_ID, -1)
        // if the user already dismissed the notification, don't resurrect it
        if (manager.activeNotifications.none { it.id == id }) return
        PocNotifications.showExpiredTimer(context, intent.getStringExtra(PocNotifications.EXTRA_TITLE) ?: "Offer")
    }
}
