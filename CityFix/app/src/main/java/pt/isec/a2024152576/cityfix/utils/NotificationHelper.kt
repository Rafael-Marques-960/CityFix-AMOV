package pt.isec.a2024152576.cityfix.utils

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
import pt.isec.a2024152576.cityfix.MainActivity
import pt.isec.a2024152576.cityfix.R

object NotificationHelper {
    const val CHANNEL_CLOSURE = "incident_closure_channel"
    const val CLOSURE_ID_BASE = 500_000
    const val CHANNEL_IMPACT = "impact"
    const val CHANNEL_STATUS = "status"
    const val CHANNEL_MESSAGES = "messages"
    const val CHANNEL_PROXIMITY = "proximity"
    const val CHANNEL_SERVICE = "service"
    const val CHANNEL_UPLOADS = "uploads"

    const val STATUS_OFFSET = 100_000
    const val MESSAGE_OFFSET = 200_000
    const val PROXIMITY_OFFSET = 300_000
    const val UPLOAD_OFFSET = 400_000
    const val SERVICE_ID = 10
    const val REALTIME_SERVICE_ID = 11
    const val IMPACT_REQUEST_CODE = 9000
    const val SERVICE_REQUEST_CODE = 9001
    private const val INCIDENT_REQUEST_BASE = 1_000_000

    @Volatile
    internal var appContext: Context? = null

    fun createChannels(context: Context) {
        appContext = context.applicationContext
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)

        val closure = NotificationChannel(
            CHANNEL_CLOSURE,
            context.getString(R.string.notif_channel_closure_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_closure_desc)
            enableVibration(true)
        }
        manager.createNotificationChannel(closure)

        val impact = NotificationChannel(
            CHANNEL_IMPACT,
            context.getString(R.string.impact_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        )
        impact.description = context.getString(R.string.impact_channel_description)
        manager.createNotificationChannel(impact)

        val status = NotificationChannel(
            CHANNEL_STATUS,
            context.getString(R.string.notif_channel_status),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        status.description = context.getString(R.string.notif_channel_status_description)
        manager.createNotificationChannel(status)

        val messages = NotificationChannel(
            CHANNEL_MESSAGES,
            context.getString(R.string.notif_channel_messages),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        messages.description = context.getString(R.string.notif_channel_messages_description)
        manager.createNotificationChannel(messages)

        val proximity = NotificationChannel(
            CHANNEL_PROXIMITY,
            context.getString(R.string.notif_channel_proximity),
            NotificationManager.IMPORTANCE_HIGH
        )
        proximity.description = context.getString(R.string.notif_channel_proximity_description)
        manager.createNotificationChannel(proximity)

        val service = NotificationChannel(
            CHANNEL_SERVICE,
            context.getString(R.string.proximity_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        service.description = context.getString(R.string.proximity_channel_description)
        manager.createNotificationChannel(service)

        val uploads = NotificationChannel(
            CHANNEL_UPLOADS,
            context.getString(R.string.sync_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        uploads.description = context.getString(R.string.sync_channel_description)
        manager.createNotificationChannel(uploads)
    }

    fun showClosureReminder(context: Context, incidentId: Long, categoryName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val pendingIntent = incidentIntent(context, incidentId)
        val notification = NotificationCompat.Builder(context, CHANNEL_CLOSURE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_closure_reminder_title, incidentId))
            .setContentText(context.getString(R.string.notif_closure_reminder_text, categoryName))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.notif_closure_reminder_text, categoryName)))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(CLOSURE_ID_BASE + incidentId.toInt(), notification)
    }

    fun incidentIntent(context: Context, incidentId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("incidentId", incidentId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            INCIDENT_REQUEST_BASE + incidentId.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    fun serviceNotification(
        context: Context,
        titleRes: Int = R.string.proximity_service_title,
        textRes: Int = R.string.proximity_service_text
    ): android.app.Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            SERVICE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(context, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(titleRes))
            .setContentText(context.getString(textRes))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    fun notify(
        context: Context,
        channel: String,
        id: Int,
        title: String,
        text: String,
        intent: PendingIntent?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
