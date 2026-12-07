package iffan.budhi.uas_pml.data.remote.supabase

import iffan.budhi.uas_pml.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Mengunggah bukti pembayaran langsung dari aplikasi Android ke bucket Supabase Storage
 * menggunakan Publishable Key (Opsi B).
 */
class SupabaseStorageClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun isConfigured(): Boolean =
        BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    suspend fun uploadPaymentProof(
        orderId: Int,
        uploadKey: String,
        jpegBytes: ByteArray
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Konfigurasi Supabase belum diisi."))
        }
        val objectPath = "$orderId/$uploadKey.jpg"
        val bucket = BuildConfig.SUPABASE_PROOF_BUCKET.ifBlank { "bukti-pembayaran" }
        val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/$bucket/$objectPath"

        val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("apikey", key)
            .addHeader("x-upsert", "true")
            .post(jpegBytes.toRequestBody("image/jpeg".toMediaType()))

        if (key.startsWith("eyJ")) {
            reqBuilder.addHeader("Authorization", "Bearer $key")
        }

        try {
            http.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success(objectPath)
                } else {
                    val body = resp.body?.string().orEmpty()
                    Result.failure(IllegalStateException("Upload Supabase gagal (${resp.code}): $body"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
