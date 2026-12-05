package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_ID = "techsoporte_messages"
    const val EXTRA_NAV_ORDER_CODE = "extra_nav_order_code"
    const val EXTRA_NAV_IS_TECH = "extra_nav_is_tech"

    private const val TAG = "NotificationHelper"
    private val VIBRATION_PATTERN = longArrayOf(0L, 250L, 120L, 250L)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null && existing.importance == NotificationManager.IMPORTANCE_HIGH) {
            return
        }

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Mensajes y actualizaciones TechSoporte",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas en tiempo real de mensajes del técnico, clientes y estado de reparación."
            enableLights(true)
            lightColor = Color.parseColor("#00E676")
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            setSound(soundUri, audioAttrs)
        }
        manager.createNotificationChannel(channel)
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

    fun showClientMessageNotification(
        context: Context,
        orderCode: String,
        senderName: String,
        messagePreview: String
    ) {
        val cleanPreview = messagePreview.trim().ifBlank { "Tienes un nuevo mensaje del taller." }
        showSystemNotification(
            context = context,
            notificationId = ("client_msg_$orderCode").hashCode(),
            title = "$senderName ($orderCode)",
            body = cleanPreview,
            orderCode = orderCode,
            isTechSession = false,
            accentHex = "#00B0FF"
        )
    }

    fun showClientStatusNotification(
        context: Context,
        orderCode: String,
        statusLabel: String,
        deviceModel: String
    ) {
        val title = "Estado actualizado · $orderCode"
        val body = if (deviceModel.isNotBlank()) {
            "$deviceModel: $statusLabel"
        } else {
            "Nuevo estado de tu equipo: $statusLabel"
        }
        showSystemNotification(
            context = context,
            notificationId = ("client_status_$orderCode").hashCode(),
            title = title,
            body = body,
            orderCode = orderCode,
            isTechSession = false,
            accentHex = "#00E676"
        )
    }

    fun showTechnicianMessageNotification(
        context: Context,
        orderCode: String,
        clientName: String,
        messagePreview: String
    ) {
        val cleanClient = clientName.trim().ifBlank { "Cliente" }
        val cleanPreview = messagePreview.trim().ifBlank { "Nuevo mensaje recibido" }
        showSystemNotification(
            context = context,
            notificationId = ("tech_msg_$orderCode").hashCode(),
            title = "$cleanClient · $orderCode",
            body = cleanPreview,
            orderCode = orderCode,
            isTechSession = true,
            accentHex = "#00E676"
        )
    }

    private fun showSystemNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        orderCode: String,
        isTechSession: Boolean,
        accentHex: String
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        if (!hasNotificationPermission(appContext)) {
            Log.d(TAG, "POST_NOTIFICATIONS not granted; skipping system notification")
            return
        }

        val tapIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_ORDER_CODE, orderCode)
            putExtra(EXTRA_NAV_IS_TECH, isTechSession)
        }

        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_techsoporte)
            .setColor(Color.parseColor(accentHex))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing notification permission when posting", sec)
        }
    }
}
