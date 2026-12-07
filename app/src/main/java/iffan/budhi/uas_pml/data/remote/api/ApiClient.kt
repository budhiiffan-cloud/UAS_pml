package iffan.budhi.uas_pml.data.remote.api

import iffan.budhi.uas_pml.utils.SessionManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ApiClient(private val session: SessionManager) {

    private var cachedBaseUrl: String = ""
    private var cachedApi: TamafarmApiService? = null

    private val okHttp: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val reqBuilder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                session.token?.takeIf { it.isNotBlank() }?.let { token ->
                    reqBuilder.header("Authorization", "Bearer $token")
                }
                chain.proceed(reqBuilder.build())
            }
            .addInterceptor(logging)
            .build()
    }

    fun tamafarm(): TamafarmApiService {
        val target = session.baseUrl
        if (cachedApi == null || cachedBaseUrl != target) {
            cachedBaseUrl = target
            cachedApi = Retrofit.Builder()
                .baseUrl(target)
                .client(okHttp)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TamafarmApiService::class.java)
        }
        return cachedApi!!
    }

    val osrm: OsrmApiService by lazy {
        val osmHttp = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://router.project-osrm.org/")
            .client(osmHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OsrmApiService::class.java)
    }

    val nominatim: NominatimApiService by lazy {
        val osmHttp = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "TamafarmAndroid/1.0 (iffan.budhi.uas_pml)")
                    .build()
                chain.proceed(req)
            }
            .build()
        Retrofit.Builder()
            .baseUrl("https://nominatim.openstreetmap.org/")
            .client(osmHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NominatimApiService::class.java)
    }
}
