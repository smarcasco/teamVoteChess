package org.sergiomc.chess.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
// ...existing code...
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

        // Build a back stack so the user can press back to return to MainActivity
        val chessIntent = Intent(this, org.sergiomc.chess.ChessActivity::class.java).apply {
            putExtra(org.sergiomc.chess.ChessActivity.EXTRA_GAME_ID, gameId)
        }

        val pendingIntent = TaskStackBuilder.create(this).run {
            // Add the activity with its parent stack (falls back to adding MainActivity)
            addNextIntentWithParentStack(chessIntent)
            getPendingIntent((gameId ?: "").hashCode(), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        val channelId = "game_moves"
        createNotificationChannel(channelId)

        // Use app launcher icon as small icon (ensure you have a proper white silhouette icon for notifications)
        val largeIcon = BitmapFactory.decodeResource(resources, org.sergiomc.chess.R.mipmap.ic_launcher)
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(org.sergiomc.chess.R.mipmap.ic_launcher)
            .setLargeIcon(largeIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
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

