package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class LocalNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_MESSAGES = "drive_local_messages"
        const val CHANNEL_SAVED_SEARCHES = "drive_local_saved_searches"
        const val CHANNEL_TITLE_CLOSING = "drive_local_title_closing"
        const val CHANNEL_GIG_LEASE = "drive_local_gig_lease"

        fun buildCoSignerSignedContent(
            signerName: String,
            roleLabel: String,
            vehicleTitle: String,
            approvalCode: String,
            stateCode: String
        ): Pair<String, String> {
            val safeName = signerName.trim().ifBlank { roleLabel }
            val safeVehicle = vehicleTitle.trim().ifBlank { "Private-Party Vehicle" }
            val title = "$roleLabel E-Signed · $safeName"
            val body = "$safeName electronically approved $safeVehicle ($stateCode). Ref: $approvalCode. Ready for the Closing Binder."
            return title to body
        }
    }

    init {
        ensureChannels()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val messagesChannel = NotificationChannel(
                CHANNEL_MESSAGES,
                "Direct Seller Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a seller or buyer sends you a direct message"
            }

            val searchChannel = NotificationChannel(
                CHANNEL_SAVED_SEARCHES,
                "Saved Search Car Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts when newly listed local cars match your saved search criteria"
            }

            val closingChannel = NotificationChannel(
                CHANNEL_TITLE_CLOSING,
                "Title Closing & E-Sign Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts immediately when a co-signer or guarantor completes electronic approval"
            }

            val gigLeaseChannel = NotificationChannel(
                CHANNEL_GIG_LEASE,
                "Rent-to-Own Application Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a gig-lease application moves to Approved or Action Needed"
            }

            manager.createNotificationChannel(messagesChannel)
            manager.createNotificationChannel(searchChannel)
            manager.createNotificationChannel(closingChannel)
            manager.createNotificationChannel(gigLeaseChannel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyNewMessage(
        conversationId: String,
        senderName: String,
        listingTitle: String,
        messagePreview: String
    ) {
        if (!hasNotificationPermission()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$senderName · $listingTitle")
            .setContentText(messagePreview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(messagePreview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(conversationId.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun notifyMatchingListing(
        listingId: String,
        searchLabel: String,
        listingTitle: String,
        formattedPrice: String,
        city: String
    ) {
        if (!hasNotificationPermission()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            listingId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = "$listingTitle ($formattedPrice) listed in $city"
        val notification = NotificationCompat.Builder(context, CHANNEL_SAVED_SEARCHES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("New match: $searchLabel")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(listingId.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun notifyCoSignerSigned(
        signerName: String,
        roleLabel: String,
        vehicleTitle: String,
        approvalCode: String,
        stateCode: String
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notificationId = "cosigner_$approvalCode".hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val (title, body) = buildCoSignerSignedContent(
            signerName = signerName,
            roleLabel = roleLabel,
            vehicleTitle = vehicleTitle,
            approvalCode = approvalCode,
            stateCode = stateCode
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_TITLE_CLOSING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun notifyGigLeaseStatusChange(
        applicationId: String,
        title: String,
        body: String
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notificationId = "gig_lease_$applicationId".hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_GIG_LEASE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
