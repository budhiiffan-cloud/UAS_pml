package iffan.budhi.uas_pml.utils

import android.content.Context
import iffan.budhi.uas_pml.BuildConfig

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("tamafarm_session", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString("sanctum_token", null)
        set(value) = prefs.edit().putString("sanctum_token", value).apply()

    var userId: Int
        get() = prefs.getInt("user_id", 0)
        set(value) = prefs.edit().putInt("user_id", value).apply()

    var userName: String
        get() = prefs.getString("user_name", "") ?: ""
        set(value) = prefs.edit().putString("user_name", value).apply()

    var username: String
        get() = prefs.getString("username", "") ?: ""
        set(value) = prefs.edit().putString("username", value).apply()

    var userRole: String
        get() = prefs.getString("user_role", "pelanggan") ?: "pelanggan"
        set(value) = prefs.edit().putString("user_role", value).apply()

    var firebaseUid: String
        get() = prefs.getString("firebase_uid", "") ?: ""
        set(value) = prefs.edit().putString("firebase_uid", value).apply()

    var fcmToken: String?
        get() = prefs.getString("fcm_token", null)
        set(value) = prefs.edit().putString("fcm_token", value).apply()

    var baseUrl: String
        get() {
            val saved = prefs.getString("base_url", null)?.trim().orEmpty()
            val raw = saved.ifEmpty { BuildConfig.DEFAULT_BASE_URL }
            return if (raw.endsWith("/")) raw else "$raw/"
        }
        set(value) {
            val clean = value.trim().let { if (it.endsWith("/")) it else "$it/" }
            prefs.edit().putString("base_url", clean).apply()
        }

    fun isLoggedIn(): Boolean = !token.isNullOrBlank()

    fun saveLogin(token: String, id: Int, name: String, username: String, role: String) {
        prefs.edit()
            .putString("sanctum_token", token)
            .putInt("user_id", id)
            .putString("user_name", name)
            .putString("username", username)
            .putString("user_role", role)
            .apply()
    }

    fun clearAuth() {
        prefs.edit()
            .remove("sanctum_token")
            .remove("user_id")
            .remove("user_name")
            .remove("username")
            .remove("user_role")
            .remove("firebase_uid")
            .apply()
    }
}
