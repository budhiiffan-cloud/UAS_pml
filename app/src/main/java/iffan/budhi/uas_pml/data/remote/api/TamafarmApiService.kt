package iffan.budhi.uas_pml.data.remote.api

import iffan.budhi.uas_pml.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

interface TamafarmApiService {

    @POST("api/login")
    suspend fun login(@Body body: Map<String, String>): Response<AuthResponse>

    @POST("api/register")
    suspend fun register(@Body body: Map<String, String>): Response<AuthResponse>

    @POST("api/logout")
    suspend fun logout(): Response<SimpleMessageResponse>

    @GET("api/kategori")
    suspend fun getCategories(): Response<KategoriListResponse>

    @GET("api/produk")
    suspend fun getProducts(): Response<ProdukListResponse>

    @GET("api/produk-terlaris")
    suspend fun getPopularProducts(): Response<ProdukListResponse>

    @GET("api/produk/{id}")
    suspend fun getProductDetail(@Path("id") id: Int): Response<ProdukDetailResponse>

    @GET("api/pembeli/profil")
    suspend fun getProfile(): Response<BuyerProfileResponse>

    @PUT("api/pembeli/profil")
    suspend fun updateProfile(@Body body: Map<String, String>): Response<BuyerProfileResponse>

    @GET("api/pengiriman/tujuan")
    suspend fun searchShippingDestination(@Query("search") query: String): Response<ShippingDestinationResponse>

    @POST("api/pengiriman/ongkir")
    suspend fun calculateShipping(@Body body: Map<String, Any>): Response<ShippingCostResponse>

    @GET("api/pembeli/pesanan")
    suspend fun getOrders(@Query("kategori") kategori: String? = null): Response<OrderListResponse>

    @POST("api/pembeli/pesanan")
    suspend fun createOrder(@Body body: Map<String, @JvmSuppressWildcards Any>): Response<CreateOrderResponse>

    @GET("api/pembeli/pesanan/{code}")
    suspend fun getOrderDetail(@Path("code") code: String): Response<OrderDetailResponse>

    @POST("api/pembeli/pesanan/{code}/penawaran")
    suspend fun decideOffer(
        @Path("code") code: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<OrderDetailResponse>

    @POST("api/pembeli/pesanan/{code}/diterima")
    suspend fun confirmReceived(@Path("code") code: String): Response<OrderDetailResponse>

    @POST("api/pembeli/pesanan/{code}/pembayaran")
    suspend fun createMidtransPayment(
        @Path("code") code: String,
        @Body body: Map<String, String>
    ): Response<MidtransPaymentResponse>

    @POST("api/pembeli/pesanan/{code}/status-pembayaran")
    suspend fun refreshPaymentStatus(@Path("code") code: String): Response<OrderDetailResponse>

    @POST("api/pembeli/pesanan/{code}/bukti")
    suspend fun submitManualPaymentPath(
        @Path("code") code: String,
        @Body body: Map<String, String>
    ): Response<ManualPaymentResponse>

    @GET("api/pembeli/pesanan/{code}/bukti/{payment}")
    suspend fun getProofUrl(
        @Path("code") code: String,
        @Path("payment") paymentId: Int
    ): Response<ProofUrlResponse>

    @POST("api/konsultasi/mulai")
    suspend fun startConsultation(): Response<ConsultStartResponse>

    @GET("api/konsultasi/{id}")
    suspend fun getConsultationMessages(
        @Path("id") idPelanggan: Int,
        @Header("X-Chat-Token") chatToken: String? = null
    ): Response<ConsultMessagesResponse>

    @POST("api/konsultasi/{id}")
    suspend fun sendConsultationMessage(
        @Path("id") idPelanggan: Int,
        @Body body: Map<String, @JvmSuppressWildcards Any>,
        @Header("X-Chat-Token") chatToken: String? = null
    ): Response<SimpleMessageResponse>

    @POST("api/konsultasi/ai")
    suspend fun askGeminiAi(
        @Body body: Map<String, @JvmSuppressWildcards Any>,
        @Header("X-Chat-Token") chatToken: String? = null
    ): Response<AiConsultResponse>

    @POST("api/pembeli/firebase/session")
    suspend fun getFirebaseSession(): Response<FirebaseSessionResponse>

    @POST("api/pembeli/firebase/perangkat")
    suspend fun registerFcmDevice(@Body body: Map<String, String>): Response<SimpleMessageResponse>

    @HTTP(method = "DELETE", path = "api/pembeli/firebase/perangkat", hasBody = true)
    suspend fun unregisterFcmDevice(@Body body: Map<String, String>): Response<SimpleMessageResponse>

    @POST("api/pembeli/thread-transactions")
    suspend fun saveThreadTransaction(@Body body: Map<String, @JvmSuppressWildcards Any>): Response<ThreadTransactionResponse>
}

interface OsrmApiService {
    @GET("route/v1/driving/{coordinates}")
    suspend fun route(
        @Path("coordinates") coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson"
    ): Response<OsrmRouteResponse>
}

interface NominatimApiService {
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 5
    ): Response<List<NominatimPlaceDto>>
}
