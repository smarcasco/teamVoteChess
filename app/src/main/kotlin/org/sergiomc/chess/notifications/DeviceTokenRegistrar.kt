package org.sergiomc.chess.notifications

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

object DeviceTokenRegistrar {
    fun register(context: Context) {
        val auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid ?: return

        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) return@addOnCompleteListener
            val token = task.result ?: return@addOnCompleteListener
            Log.d("DeviceTokenRegistrar", "Obtained FCM token=$token for uid=$uid")
            val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            Log.d("DeviceTokenRegistrar", "Registering deviceId=$deviceId for uid=$uid")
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
                .addOnSuccessListener {
                    Log.d("DeviceTokenRegistrar", "Device token saved to Firestore for uid=$uid deviceId=$deviceId")
                }
                .addOnFailureListener { e ->
                    Log.e("DeviceTokenRegistrar", "Failed to save device token for uid=$uid deviceId=$deviceId", e)
                }
        }
    }
}

