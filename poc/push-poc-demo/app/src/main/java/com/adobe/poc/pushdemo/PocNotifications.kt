package com.adobe.poc.pushdemo

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat

object PocNotifications {

    private const val CHANNEL_ID = "poc_demo"
    const val EXTRA_ID = "id"
    const val EXTRA_TITLE = "title"
    const val ACTION_TIMER_EXPIRED = "com.adobe.poc.pushdemo.TIMER_EXPIRED"

    // fire just before zero so the count-down never renders negative while the view is swapped
    private const val EXPIRY_LEAD_MS = 500L

    private const val ID_TIMER = 1001
    private const val ID_IMAGE_A = 1002
    private const val ID_IMAGE_B = 1003

    fun showTimer(context: Context, durationSeconds: Int) {
        val title = "Flash sale"
        val body = "Offer ends soon, tap to view"
        val endElapsed = SystemClock.elapsedRealtime() + durationSeconds * 1000L

        val collapsed = RemoteViews(context.packageName, R.layout.timer_collapsed)
        val expanded = RemoteViews(context.packageName, R.layout.timer_expanded)
        for (views in listOf(collapsed, expanded)) {
            views.setTextViewText(R.id.title, title)
            views.setTextViewText(R.id.body, body)
            // count-down chronometer container, the core of the timer template
            views.setChronometerCountDown(R.id.timer, true)
            views.setChronometer(R.id.timer, endElapsed, null, true)
        }
        expanded.setImageViewBitmap(R.id.image, sampleImage("Flash sale", 0xFFE53935.toInt(), 0xFFFF8A65.toInt()))

        notify(context, ID_TIMER, baseBuilder(context)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setOnlyAlertOnce(true))

        scheduleExpiry(context, durationSeconds, title)
    }

    fun showExpiredTimer(context: Context, title: String) {
        val collapsed = RemoteViews(context.packageName, R.layout.timer_collapsed)
        val expanded = RemoteViews(context.packageName, R.layout.timer_expanded)
        for (views in listOf(collapsed, expanded)) {
            views.setTextViewText(R.id.title, title)
            views.setTextViewText(R.id.body, "This offer has expired")
            views.setViewVisibility(R.id.timer, View.GONE)
        }
        expanded.setImageViewBitmap(R.id.image, sampleImage("Expired", 0xFF616161.toInt(), 0xFFBDBDBD.toInt()))

        notify(context, ID_TIMER, baseBuilder(context)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setOnlyAlertOnce(true))
    }

    // Option A: native BigPictureStyle with no title and no body
    fun showImageOnlyBigPicture(context: Context) {
        val image = sampleImage("Option A", 0xFF1E88E5.toInt(), 0xFF80DEEA.toInt())
        notify(context, ID_IMAGE_A, baseBuilder(context)
            .setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(image)
                    .setBigContentTitle(null)
                    .setSummaryText(null)
            ))
    }

    // Option B: custom RemoteViews that contain only an ImageView, no system decoration
    fun showImageOnlyCustomXml(context: Context) {
        val image = sampleImage("Option B", 0xFF43A047.toInt(), 0xFFC5E1A5.toInt())
        val collapsed = RemoteViews(context.packageName, R.layout.image_only_collapsed)
        val expanded = RemoteViews(context.packageName, R.layout.image_only_expanded)
        collapsed.setImageViewBitmap(R.id.image, image)
        expanded.setImageViewBitmap(R.id.image, image)

        notify(context, ID_IMAGE_B, baseBuilder(context)
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded))
    }

    fun canScheduleExact(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }

    private fun scheduleExpiry(context: Context, durationSeconds: Int, title: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TimerExpiryReceiver::class.java)
            .setAction(ACTION_TIMER_EXPIRED)
            .putExtra(EXTRA_ID, ID_TIMER)
            .putExtra(EXTRA_TITLE, title)
        val pending = PendingIntent.getBroadcast(
            context, ID_TIMER, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + durationSeconds * 1000L - EXPIRY_LEAD_MS
        if (canScheduleExact(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            // POC fallback, expiry may be late when exact alarms are not granted
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    private fun baseBuilder(context: Context): NotificationCompat.Builder {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
    }

    private fun notify(context: Context, id: Int, builder: NotificationCompat.Builder) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, builder.build())
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "POC demo", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    // Generated locally so the demo needs no network or bundled assets
    private fun sampleImage(label: String, from: Int, to: Int): Bitmap {
        val w = 720
        val h = 360
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), from, to, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.color = 0xFFFFFFFF.toInt()
        paint.textSize = 72f
        paint.textAlign = Paint.Align.CENTER
        paint.isFakeBoldText = true
        canvas.drawText(label, w / 2f, h / 2f + 24f, paint)
        return bitmap
    }
}
