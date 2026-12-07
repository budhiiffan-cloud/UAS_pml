package iffan.budhi.uas_pml

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import iffan.budhi.uas_pml.data.local.db.TamafarmSqliteDb
import iffan.budhi.uas_pml.data.remote.ai.LobsterTfliteClassifier
import iffan.budhi.uas_pml.data.remote.api.ApiClient
import iffan.budhi.uas_pml.data.remote.firebase.FirebaseManagers
import iffan.budhi.uas_pml.data.remote.supabase.SupabaseStorageClient
import iffan.budhi.uas_pml.utils.SessionManager
import org.osmdroid.config.Configuration

class AppContainer(app: Application) {
    val session = SessionManager(app)
    val db = TamafarmSqliteDb(app)
    val api = ApiClient(session)
    val supabase = SupabaseStorageClient()
    val firebase = FirebaseManagers()
    val tflite = LobsterTfliteClassifier(app)
}

class TamafarmApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().userAgentValue = packageName
        createNotificationChannel()
        container = AppContainer(this)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Notifikasi Pesanan Tamafarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi status penawaran, pembayaran, dan pengiriman lobster Tamafarm"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "tamafarm_orders"
    }
}
