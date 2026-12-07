package com.adobe.poc.pushdemo

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.status)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        bind(R.id.btn_timer, "Posted 30 s timer notification") { startTimer(30) }
        bind(R.id.btn_timer_short, "Posted 10 s timer notification") { startTimer(10) }
        bind(R.id.btn_image_a, "Posted image-only (BigPictureStyle)") { PocNotifications.showImageOnlyBigPicture(this) }
        bind(R.id.btn_image_b, "Posted image-only (custom XML)") { PocNotifications.showImageOnlyCustomXml(this) }
    }

    private fun startTimer(seconds: Int) {
        if (!PocNotifications.canScheduleExact(this)) {
            // without exact alarms the expiry swap can land late and the count-down shows a negative value
            startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))
            )
        }
        PocNotifications.showTimer(this, seconds)
    }

    private fun bind(id: Int, message: String, action: () -> Unit) {
        findViewById<android.view.View>(id).setOnClickListener {
            action()
            status.text = "$message. Pull down the shade and expand it."
        }
    }
}
