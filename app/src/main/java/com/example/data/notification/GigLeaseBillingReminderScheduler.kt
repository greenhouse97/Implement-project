package com.example.data.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.BillingReminderConfig
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseBillingEngine

object GigLeaseBillingReminderScheduler {
    const val CHANNEL_ID = "gig_lease_billing_reminders"
    const val CHANNEL_NAME = "ACH Cutoff & Payment Due Reminders"
    const val PREFS_NAME = "gig_lease_billing_reminder_prefs"
    const val KEY_ACH_CUTOFF_ENABLED = "ach_cutoff_enabled"
    const val KEY_DUE_DATE_ENABLED = "due_date_enabled"
    const val KEY_CUTOFF_HOUR = "cutoff_hour"
    const val KEY_CUTOFF_MINUTE = "cutoff_minute"

    const val EXTRA_TITLE = "extra_gig_reminder_title"
    const val EXTRA_BODY = "extra_gig_reminder_body"
    const val EXTRA_NOTIFICATION_ID = "extra_gig_notification_id"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily ACH return cutoff alerts and upcoming payment due-date reminders."
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun loadConfig(context: Context, applicationId: String): BillingReminderConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val suffix = applicationId.ifBlank { "default" }
        return BillingReminderConfig(
            dailyAchCutoffEnabled = prefs.getBoolean("${KEY_ACH_CUTOFF_ENABLED}_$suffix", true),
            dueDateReminderEnabled = prefs.getBoolean("${KEY_DUE_DATE_ENABLED}_$suffix", true),
            cutoffReminderHour = prefs.getInt("${KEY_CUTOFF_HOUR}_$suffix", 12),
            cutoffReminderMinute = prefs.getInt("${KEY_CUTOFF_MINUTE}_$suffix", 0)
        )
    }

    fun saveConfig(
        context: Context,
        application: GigLeaseApplication,
        config: BillingReminderConfig
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val suffix = application.effectiveId().ifBlank { "default" }
        prefs.edit()
            .putBoolean("${KEY_ACH_CUTOFF_ENABLED}_$suffix", config.dailyAchCutoffEnabled)
            .putBoolean("${KEY_DUE_DATE_ENABLED}_$suffix", config.dueDateReminderEnabled)
            .putInt("${KEY_CUTOFF_HOUR}_$suffix", config.cutoffReminderHour)
            .putInt("${KEY_CUTOFF_MINUTE}_$suffix", config.cutoffReminderMinute)
            .apply()
        syncAlarmsForApplication(context, application, config)
    }

    fun syncAlarmsForApplication(
        context: Context,
        application: GigLeaseApplication,
        config: BillingReminderConfig = loadConfig(context, application.effectiveId())
    ) {
        createNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val appKey = application.effectiveId().ifBlank { "default" }
        val achRequestCode = ("ach_$appKey".hashCode() and 0x7FFFFFFF).coerceAtLeast(2000)
        val dueRequestCode = ("due_$appKey".hashCode() and 0x7FFFFFFF).coerceAtLeast(2001)

        if (config.dailyAchCutoffEnabled) {
            val (title, body) = GigLeaseBillingEngine.buildAchCutoffReminderPayload(application)
            val triggerAt = GigLeaseBillingEngine.nextAchCutoffReminderMillis(
                hourOfDay = config.cutoffReminderHour,
                minute = config.cutoffReminderMinute
            )
            scheduleRepeatingOrWindowAlarm(
                context = context,
                alarmManager = alarmManager,
                requestCode = achRequestCode,
                triggerAtMillis = triggerAt,
                title = title,
                body = body,
                repeatDaily = true
            )
        } else {
            cancelAlarm(context, alarmManager, achRequestCode)
        }

        if (config.dueDateReminderEnabled) {
            val (title, body) = GigLeaseBillingEngine.buildDueDateReminderPayload(application)
            val triggerAt = GigLeaseBillingEngine.nextDueDateReminderMillis(application)
            scheduleRepeatingOrWindowAlarm(
                context = context,
                alarmManager = alarmManager,
                requestCode = dueRequestCode,
                triggerAtMillis = triggerAt,
                title = title,
                body = body,
                repeatDaily = false
            )
        } else {
            cancelAlarm(context, alarmManager, dueRequestCode)
        }
    }

    fun sendImmediatePreviewNotification(
        context: Context,
        application: GigLeaseApplication
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createNotificationChannel(context)
        val hasFlaggedAch = application.achExceptionItems.any {
            it.status == com.example.data.model.AchExceptionStatus.FLAGGED.key
        }
        val (title, body) = if (hasFlaggedAch) {
            GigLeaseBillingEngine.buildAchCutoffReminderPayload(application)
        } else {
            GigLeaseBillingEngine.buildDueDateReminderPayload(application)
        }
        val notificationId = ("preview_${application.effectiveId()}".hashCode() and 0x7FFFFFFF).coerceAtLeast(3000)
        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun scheduleRepeatingOrWindowAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        repeatDaily: Boolean
    ) {
        val intent = Intent(context, GigLeaseReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (repeatDaily) {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, GigLeaseReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}

class GigLeaseReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(GigLeaseBillingReminderScheduler.EXTRA_TITLE)
            ?: "ACH Cutoff & Payment Reminder"
        val body = intent.getStringExtra(GigLeaseBillingReminderScheduler.EXTRA_BODY)
            ?: "Check your Rent-to-Own bill balance and flagged ACH items before daily cutoff."
        val notificationId = intent.getIntExtra(GigLeaseBillingReminderScheduler.EXTRA_NOTIFICATION_ID, 2001)

        GigLeaseBillingReminderScheduler.createNotificationChannel(context)
        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, GigLeaseBillingReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = NotificationManagerCompat.from(context)
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        ) {
            manager.notify(notificationId, notification)
        }
    }
}
