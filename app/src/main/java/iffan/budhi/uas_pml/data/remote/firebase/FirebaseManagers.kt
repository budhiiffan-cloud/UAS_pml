package iffan.budhi.uas_pml.data.remote.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.inappmessaging.FirebaseInAppMessaging
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

data class FirestoreOrderSnapshot(
    val kodePesanan: String = "",
    val statusPesanan: String = "",
    val statusPenawaran: String = "",
    val updatedAt: String = ""
)

class FirebaseManagers {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val messaging: FirebaseMessaging by lazy { FirebaseMessaging.getInstance() }

    suspend fun signInWithCustomToken(customToken: String): Result<String> = runCatching {
        val result = auth.signInWithCustomToken(customToken).await()
        result.user?.uid ?: ""
    }

    fun currentFirebaseUid(): String? = auth.currentUser?.uid

    fun signOut() {
        runCatching { auth.signOut() }
    }

    suspend fun getFcmToken(): String? = runCatching {
        messaging.token.await()
    }.getOrNull()

    fun triggerInAppEvent(eventName: String) {
        runCatching {
            val fiam = FirebaseInAppMessaging.getInstance()
            fiam.isAutomaticDataCollectionEnabled = true
            fiam.triggerEvent(eventName)
        }.onFailure {
            Log.w("TamafarmFIAM", "FIAM trigger skipped: ${it.message}")
        }
    }

    fun listenOrderStatus(
        kodePesanan: String,
        onUpdate: (FirestoreOrderSnapshot) -> Unit
    ): ListenerRegistration {
        return firestore.collection("buyer_orders")
            .document(kodePesanan)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                onUpdate(
                    FirestoreOrderSnapshot(
                        kodePesanan = snapshot.getString("kode_pesanan") ?: kodePesanan,
                        statusPesanan = snapshot.getString("status_pesanan") ?: "",
                        statusPenawaran = snapshot.getString("status_penawaran") ?: "",
                        updatedAt = snapshot.getString("updated_at") ?: ""
                    )
                )
            }
    }

    fun listenBuyerOrders(
        uid: String,
        onUpdate: (Map<String, FirestoreOrderSnapshot>) -> Unit
    ): ListenerRegistration {
        return firestore.collection("buyer_orders")
            .whereEqualTo("uid", uid)
            .addSnapshotListener { querySnapshot, error ->
                if (error != null || querySnapshot == null) return@addSnapshotListener
                val mapped = mutableMapOf<String, FirestoreOrderSnapshot>()
                for (doc in querySnapshot.documents) {
                    val code = doc.getString("kode_pesanan") ?: doc.id
                    mapped[code] = FirestoreOrderSnapshot(
                        kodePesanan = code,
                        statusPesanan = doc.getString("status_pesanan") ?: "",
                        statusPenawaran = doc.getString("status_penawaran") ?: "",
                        updatedAt = doc.getString("updated_at") ?: ""
                    )
                }
                onUpdate(mapped)
            }
    }
}
