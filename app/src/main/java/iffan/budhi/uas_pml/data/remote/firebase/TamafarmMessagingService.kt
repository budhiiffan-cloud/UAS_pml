package iffan.budhi.uas_pml.data.remote.firebase

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import iffan.budhi.uas_pml.MainActivity
import iffan.budhi.uas_pml.R
import iffan.budhi.uas_pml.TamafarmApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TamafarmMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = applicationContext as? TamafarmApp ?: return
        app.container.session.fcmToken = token
        if (app.container.session.isLoggedIn()) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    app.container.api.tamafarm().registerFcmDevice(
                        mapOf(
                            "token" to token,
                            "server" to app.container.session.baseUrl.trimEnd('/')
                        )
                    )
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Pembaruan Pesanan Tamafarm"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Status pesanan Anda telah diperbarui."
        val orderCode = message.data["code"]

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!orderCode.isNullOrBlank()) {
                putExtra("order_code", orderCode)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            (orderCode?.hashCode() ?: 100),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, TamafarmApp.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
