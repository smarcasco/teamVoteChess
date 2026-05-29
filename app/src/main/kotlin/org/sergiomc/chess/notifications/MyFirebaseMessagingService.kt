package org.sergiomc.chess.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Log

class MyFirebaseMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        Log.d("MyFMS", "onMessageReceived: messageId=${remoteMessage.messageId}, from=${remoteMessage.from}")
        val data = remoteMessage.data
        Log.d("MyFMS", "onMessageReceived: data=$data, notification=${remoteMessage.notification}")
        val title = remoteMessage.notification?.title ?: "Tu equipo tiene el turno"
        val body = remoteMessage.notification?.body ?: "El equipo contrario ha movido. Es tu turno."
        // Accept several possible keys that the server might send
        val gameId = data["gameId"] ?: data["game_id"] ?: data["game"] ?: data["id"]

        val intent = Intent(this, org.sergiomc.chess.MainActivity::class.java).apply {
            // Use NEW_TASK so the activity can be started from the service context.
            // Avoid clearing the whole task to let Android restore normal back stack when possible.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("gameId", gameId)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            (gameId ?: "").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = "game_moves"
        createNotificationChannel(channelId)

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(this).notify((gameId ?: "").hashCode(), notification)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("MyFMS", "onNewToken: token=$token")
        // If user is signed in, persist token immediately
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val deviceId = Settings.Secure.getString(applicationContext.contentResolver, Settings.Secure.ANDROID_ID)
        Log.d("MyFMS", "onNewToken: saving token for uid=$uid deviceId=$deviceId")
        val deviceDoc = mapOf(
            "token" to token,
            "platform" to "android",
            "deviceId" to deviceId,
            "enabled" to true,
            "lastSeen" to FieldValue.serverTimestamp()
        )
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .collection("devices")
            .document(deviceId)
            .set(deviceDoc)
    }

    private fun createNotificationChannel(channelId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Partidas"
            val descriptionText = "Notificaciones de turno en partidas"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(channelId, name, importance).apply { description = descriptionText }
            val notificationManager: NotificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}

