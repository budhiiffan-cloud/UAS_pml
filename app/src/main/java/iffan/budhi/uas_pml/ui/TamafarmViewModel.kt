package iffan.budhi.uas_pml.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import iffan.budhi.uas_pml.TamafarmApp
import iffan.budhi.uas_pml.data.local.db.EncryptedMasterRecord
import iffan.budhi.uas_pml.data.local.db.LocalCartItem
import iffan.budhi.uas_pml.data.local.db.LocalThreadTransaction
import iffan.budhi.uas_pml.data.remote.ai.LobsterClassificationResult
import iffan.budhi.uas_pml.data.remote.dto.*
import iffan.budhi.uas_pml.data.remote.firebase.FirestoreOrderSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

data class AiChatBubble(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val scanBadge: String? = null,
    val sourceLabel: String? = null
)

data class OsmRouteState(
    val origin: GeoPoint = GeoPoint(-7.8166, 112.0114), // Kediri / Jawa Timur
    val destination: GeoPoint = GeoPoint(-7.8240, 112.0320),
    val routePoints: List<GeoPoint> = emptyList(),
    val distanceKm: Double = 0.0,
    val durationMinutes: Int = 0,
    val isLoading: Boolean = false
)

data class MainUiState(
    val isLoggedIn: Boolean = false,
    val userName: String = "",
    val username: String = "",
    val firebaseUid: String = "",
    val baseUrl: String = "",
    val isLoading: Boolean = false,
    val isRefreshingCatalog: Boolean = false,
    val isRefreshingOrders: Boolean = false,
    val message: String? = null,
    val error: String? = null,

    val categories: List<KategoriDto> = emptyList(),
    val products: List<ProdukDto> = emptyList(),
    val selectedCategoryId: Int? = null,
    val searchQuery: String = "",

    val cartItems: List<LocalCartItem> = emptyList(),
    val unselectedCartIds: Set<Int> = emptySet(),
    val orders: List<OrderSummaryDto> = emptyList(),
    val selectedOrderFilter: String? = null,
    val firestoreSnapshots: Map<String, FirestoreOrderSnapshot> = emptyMap(),
    val selectedOrderDetail: OrderDetailDto? = null,
    val activeProofUrl: String? = null,

    val osmRoute: OsmRouteState = OsmRouteState(),
    val shippingDestinations: List<ShippingDestinationDto> = emptyList(),
    val shippingQuotes: List<ShippingQuoteDto> = emptyList(),
    val selectedQuote: ShippingQuoteDto? = null,
    val selectedDestinationLabel: String = "",

    val buyerProfile: BuyerProfileDto? = null,
    val encryptedMaster: EncryptedMasterRecord? = null,
    val localTransactions: List<LocalThreadTransaction> = emptyList(),
    val lastBenchmarkSummary: String? = null,

    val consultCustomerId: Int? = null,
    val consultChatToken: String? = null,
    val consultMode: String = "ai", // "ai" | "admin"
    val isAiTyping: Boolean = false,
    val consultProduct: ProdukDto? = null,
    val consultMessages: List<ConsultMessageDto> = emptyList(),
    val lastScanResult: LobsterClassificationResult? = null,
    val lastScanBitmap: Bitmap? = null,

    val webViewUrl: String? = null,
    val webViewTitle: String = "Tamafarm Web",
    val pendingQrOrderCode: String? = null
)

class TamafarmViewModel(application: Application) : AndroidViewModel(application) {

    private val c = (application as TamafarmApp).container
    private val _ui = MutableStateFlow(
        MainUiState(
            isLoggedIn = c.session.isLoggedIn(),
            userName = c.session.userName,
            username = c.session.username,
            firebaseUid = c.session.firebaseUid,
            baseUrl = c.session.baseUrl
        )
    )
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    private var ordersListener: ListenerRegistration? = null
    private var orderDetailListener: ListenerRegistration? = null

    init {
        viewModelScope.launch {
            refreshLocalCart()
            refreshLocalTransactions()
            loadCatalog()
            if (c.session.isLoggedIn()) {
                syncFirebaseAndFcm()
                loadOrders()
                loadProfile()
            }
            c.firebase.triggerInAppEvent("tamafarm_home_open")
        }
    }

    fun clearBanner() {
        _ui.update { it.copy(message = null, error = null) }
    }

    fun updateServerUrl(url: String) {
        c.session.baseUrl = url
        _ui.update { it.copy(baseUrl = c.session.baseUrl, message = "Server URL disimpan: ${c.session.baseUrl}") }
        viewModelScope.launch { loadCatalog() }
    }

    // --- AUTH ---

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, error = null, message = null) }
            try {
                val res = c.api.tamafarm().login(mapOf("username" to username.trim(), "password" to password))
                val body = res.body()
                if (res.isSuccessful && body?.success == true && body.data != null) {
                    val u = body.data.user
                    c.session.saveLogin(body.data.token, u.idUser, u.nama, u.username, u.role)
                    _ui.update {
                        it.copy(
                            isLoggedIn = true,
                            userName = u.nama,
                            username = u.username,
                            isLoading = false,
                            message = "Selamat datang, ${u.nama}!"
                        )
                    }
                    syncFirebaseAndFcm()
                    loadOrders()
                    loadProfile()
                } else {
                    _ui.update { it.copy(isLoading = false, error = parseError(res.errorBody()?.string(), body?.message ?: "Login gagal")) }
                }
            } catch (e: Exception) {
                _ui.update { it.copy(isLoading = false, error = "Gagal terhubung ke server: ${e.localizedMessage}") }
            }
        }
    }

    fun register(nama: String, username: String, password: String, noHp: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, error = null, message = null) }
            try {
                val res = c.api.tamafarm().register(
                    mapOf(
                        "nama" to nama.trim(),
                        "username" to username.trim(),
                        "password" to password,
                        "no_hp" to noHp.trim()
                    )
                )
                val body = res.body()
                if (res.isSuccessful && body?.success == true && body.data != null) {
                    val u = body.data.user
                    c.session.saveLogin(body.data.token, u.idUser, u.nama, u.username, u.role)
                    _ui.update {
                        it.copy(
                            isLoggedIn = true,
                            userName = u.nama,
                            username = u.username,
                            isLoading = false,
                            message = "Akun berhasil dibuat!"
                        )
                    }
                    syncFirebaseAndFcm()
                    loadProfile()
                } else {
                    _ui.update { it.copy(isLoading = false, error = parseError(res.errorBody()?.string(), body?.message ?: "Registrasi gagal")) }
                }
            } catch (e: Exception) {
                _ui.update { it.copy(isLoading = false, error = "Gagal terhubung ke server: ${e.localizedMessage}") }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            runCatching {
                c.session.fcmToken?.let { token ->
                    c.api.tamafarm().unregisterFcmDevice(mapOf("token" to token))
                }
                c.api.tamafarm().logout()
            }
            ordersListener?.remove()
            orderDetailListener?.remove()
            c.firebase.signOut()
            c.session.clearAuth()
            _ui.update {
                it.copy(
                    isLoggedIn = false,
                    userName = "",
                    username = "",
                    firebaseUid = "",
                    orders = emptyList(),
                    buyerProfile = null,
                    encryptedMaster = null,
                    message = "Anda telah keluar."
                )
            }
        }
    }

    private fun syncFirebaseAndFcm() {
        viewModelScope.launch {
            runCatching {
                val sessRes = c.api.tamafarm().getFirebaseSession()
                val sess = sessRes.body()?.data
                if (sess != null && sess.token.isNotBlank()) {
                    val authRes = c.firebase.signInWithCustomToken(sess.token)
                    val uid = authRes.getOrNull() ?: sess.uid
                    c.session.firebaseUid = uid
                    _ui.update { it.copy(firebaseUid = uid) }
                    attachOrdersFirestoreListener(uid)
                }
                val fcmToken = c.firebase.getFcmToken()
                if (!fcmToken.isNullOrBlank()) {
                    c.session.fcmToken = fcmToken
                    c.api.tamafarm().registerFcmDevice(
                        mapOf(
                            "token" to fcmToken,
                            "server" to c.session.baseUrl.trimEnd('/')
                        )
                    )
                }
            }
        }
    }

    private fun attachOrdersFirestoreListener(uid: String) {
        ordersListener?.remove()
        if (uid.isBlank()) return
        ordersListener = c.firebase.listenBuyerOrders(uid) { map ->
            _ui.update { it.copy(firestoreSnapshots = map) }
        }
    }

    // --- CATALOG & CART ---

    fun loadCatalog(showRefreshing: Boolean = false) {
        viewModelScope.launch {
            if (showRefreshing) _ui.update { it.copy(isRefreshingCatalog = true) }
            runCatching {
                coroutineScope {
                    val catDeferred = async { c.api.tamafarm().getCategories() }
                    val prodDeferred = async { c.api.tamafarm().getProducts() }
                    val prods = prodDeferred.await().body()?.data ?: emptyList()
                    val cats = (catDeferred.await().body()?.data ?: emptyList())
                        .ifEmpty { prods.mapNotNull { it.kategori }.distinctBy { it.idKategori } }
                    _ui.update { it.copy(categories = cats, products = prods, isRefreshingCatalog = false) }
                }
            }.onFailure { err ->
                _ui.update {
                    it.copy(
                        isRefreshingCatalog = false,
                        error = "Gagal memuat katalog (${c.session.baseUrl}): ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    fun selectCategory(id: Int?) {
        _ui.update { it.copy(selectedCategoryId = id) }
    }

    fun setSearchQuery(q: String) {
        _ui.update { it.copy(searchQuery = q) }
    }

    private suspend fun refreshLocalCart() {
        val items = c.db.getCartItems()
        _ui.update { it.copy(cartItems = items) }
    }

    fun addToCart(
        product: ProdukDto,
        qty: Double = 1.0,
        silent: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val existing = _ui.value.cartItems.find { it.idProduk == product.idProduk }
            val nextQty = (existing?.jumlah ?: 0.0) + qty
            c.db.upsertCartItem(
                LocalCartItem(
                    idProduk = product.idProduk,
                    namaProduk = product.namaProduk,
                    satuan = product.satuan,
                    harga = product.harga,
                    jumlah = nextQty,
                    gambarUrl = product.gambarUrl,
                    moqRestoran = product.moqRestoran,
                    moqLuarNegeri = product.moqLuarNegeri
                )
            )
            refreshLocalCart()
            _ui.update {
                it.copy(
                    unselectedCartIds = it.unselectedCartIds - product.idProduk,
                    message = if (silent) null else "${product.namaProduk} ditambahkan ke keranjang"
                )
            }
            onDone()
        }
    }

    fun toggleCartSelection(idProduk: Int) {
        _ui.update { state ->
            val next = state.unselectedCartIds.toMutableSet()
            if (idProduk in next) next.remove(idProduk) else next.add(idProduk)
            state.copy(unselectedCartIds = next)
        }
    }

    fun selectAllCart(selectAll: Boolean) {
        _ui.update { state ->
            state.copy(
                unselectedCartIds = if (selectAll) emptySet() else state.cartItems.map { it.idProduk }.toSet()
            )
        }
    }

    fun updateCartQty(idProduk: Int, qty: Double) {
        viewModelScope.launch {
            c.db.updateCartQty(idProduk, qty)
            refreshLocalCart()
        }
    }

    fun removeFromCart(idProduk: Int) {
        viewModelScope.launch {
            c.db.deleteCartItem(idProduk)
            refreshLocalCart()
        }
    }

    // --- OSM & CHECKOUT ---

    fun setDestinationPoint(point: GeoPoint) {
        _ui.update { it.copy(osmRoute = it.osmRoute.copy(destination = point)) }
        fetchOsrmRoute(_ui.value.osmRoute.origin, point)
    }

    fun fetchOsrmRoute(origin: GeoPoint, dest: GeoPoint) {
        viewModelScope.launch {
            _ui.update { it.copy(osmRoute = it.osmRoute.copy(isLoading = true)) }
            runCatching {
                val coords = "${origin.longitude},${origin.latitude};${dest.longitude},${dest.latitude}"
                val res = c.api.osrm.route(coords)
                val route = res.body()?.routes?.firstOrNull()
                val points = route?.geometry?.coordinates?.mapNotNull { pair ->
                    if (pair.size >= 2) GeoPoint(pair[1], pair[0]) else null
                } ?: listOf(origin, dest)
                val km = (route?.distance ?: 0.0) / 1000.0
                val mins = ((route?.duration ?: 0.0) / 60.0).toInt().coerceAtLeast(1)
                _ui.update {
                    it.copy(
                        osmRoute = it.osmRoute.copy(
                            origin = origin,
                            destination = dest,
                            routePoints = points,
                            distanceKm = km,
                            durationMinutes = mins,
                            isLoading = false
                        )
                    )
                }
            }.onFailure {
                _ui.update {
                    it.copy(
                        osmRoute = it.osmRoute.copy(
                            routePoints = listOf(origin, dest),
                            isLoading = false
                        )
                    )
                }
            }
        }
    }

    fun searchOsmPlace(query: String, onFound: (String) -> Unit) {
        if (query.trim().length < 3) return
        viewModelScope.launch {
            runCatching {
                val res = c.api.nominatim.search(query.trim())
                val first = res.body()?.firstOrNull()
                if (first != null) {
                    val lat = first.lat.toDoubleOrNull()
                    val lon = first.lon.toDoubleOrNull()
                    if (lat != null && lon != null) {
                        setDestinationPoint(GeoPoint(lat, lon))
                        onFound(first.displayName)
                    }
                } else {
                    _ui.update { it.copy(error = "Lokasi tidak ditemukan di OpenStreetMaps.") }
                }
            }
        }
    }

    fun searchShippingDestination(query: String) {
        if (query.trim().length < 3) return
        viewModelScope.launch {
            runCatching {
                val res = c.api.tamafarm().searchShippingDestination(query.trim())
                _ui.update { it.copy(shippingDestinations = res.body()?.data ?: emptyList()) }
            }
        }
    }

    fun calculateShipping(dest: ShippingDestinationDto, courier: String) {
        viewModelScope.launch {
            val weightGrams = _ui.value.cartItems.sumOf {
                if (it.satuan == "kg") (it.jumlah * 1000).toInt() else (it.jumlah * 2000).toInt()
            }.coerceAtLeast(1000)
            runCatching {
                val res = c.api.tamafarm().calculateShipping(
                    mapOf("destination" to dest.id, "weight" to weightGrams, "courier" to courier)
                )
                val quotes = res.body()?.data ?: emptyList()
                _ui.update {
                    it.copy(
                        shippingQuotes = quotes,
                        selectedQuote = quotes.firstOrNull(),
                        selectedDestinationLabel = dest.label
                    )
                }
            }.onFailure { err ->
                _ui.update { it.copy(error = "Cek ongkir RajaOngkir gagal: ${err.localizedMessage}") }
            }
        }
    }

    fun selectShippingQuote(quote: ShippingQuoteDto) {
        _ui.update { it.copy(selectedQuote = quote) }
    }

    fun submitOrder(
        nama: String,
        noHp: String,
        alamat: String,
        tipePembeli: String,
        catatan: String,
        onCreated: (String) -> Unit
    ) {
        val items = _ui.value.cartItems.filter { it.idProduk !in _ui.value.unselectedCartIds }
        if (items.isEmpty()) {
            _ui.update { it.copy(error = "Pilih minimal satu produk di keranjang.") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, error = null) }
            try {
                val dest = _ui.value.osmRoute.destination
                val payload = mutableMapOf<String, Any>(
                    "nama" to nama.trim(),
                    "no_hp" to noHp.trim(),
                    "alamat" to alamat.trim(),
                    "negara" to "Indonesia",
                    "tipe_pembeli" to tipePembeli,
                    "latitude" to dest.latitude,
                    "longitude" to dest.longitude,
                    "items" to items.map { mapOf("id_produk" to it.idProduk, "jumlah" to it.jumlah) }
                )
                if (catatan.isNotBlank()) payload["catatan"] = catatan.trim()
                _ui.value.selectedQuote?.let { q ->
                    payload["shipping_quote_id"] = q.id
                    payload["shipping_destination_label"] = _ui.value.selectedDestinationLabel
                }

                val res = c.api.tamafarm().createOrder(payload)
                val code = res.body()?.data?.kodePesanan
                if (res.isSuccessful && !code.isNullOrBlank()) {
                    // Simpan juga arsip transaksi terenkripsi AES di SQLite lokal
                    val batchId = UUID.randomUUID().toString()
                    items.forEach { item ->
                        c.db.insertTransaction(
                            idTran = "$code-${item.idProduk}",
                            batchId = batchId,
                            idProduk = item.idProduk,
                            namaProduk = item.namaProduk,
                            jumlah = item.jumlah.toInt().coerceAtLeast(1),
                            harga = item.harga,
                            mode = "coroutine",
                            catatan = catatan.ifBlank { "Checkout pesanan $code" },
                            synced = true,
                            durationMs = 0L
                        )
                    }
                    items.forEach { item ->
                        c.db.deleteCartItem(item.idProduk)
                    }
                    refreshLocalCart()
                    refreshLocalTransactions()
                    loadOrders(_ui.value.selectedOrderFilter)
                    _ui.update { it.copy(isLoading = false, message = "Pesanan $code berhasil diajukan!") }
                    onCreated(code)
                } else {
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            error = parseError(res.errorBody()?.string(), "Gagal membuat pesanan")
                        )
                    }
                }
            } catch (e: Exception) {
                _ui.update { it.copy(isLoading = false, error = "Error checkout: ${e.localizedMessage}") }
            }
        }
    }

    // --- ORDERS, FIRESTORE REAL-TIME & PAYMENTS ---

    fun selectOrderFilter(kategori: String?) {
        _ui.update { it.copy(selectedOrderFilter = kategori) }
        loadOrders(kategori)
    }

    fun loadOrders(kategori: String? = _ui.value.selectedOrderFilter, showRefreshing: Boolean = false) {
        if (!c.session.isLoggedIn()) return
        viewModelScope.launch {
            if (showRefreshing) _ui.update { it.copy(isRefreshingOrders = true) }
            runCatching {
                val res = c.api.tamafarm().getOrders(kategori)
                val list = res.body()?.data?.data ?: emptyList()
                _ui.update { it.copy(orders = list, isRefreshingOrders = false) }
            }.onFailure {
                _ui.update { it.copy(isRefreshingOrders = false) }
            }
        }
    }

    fun loadOrderDetail(code: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val res = c.api.tamafarm().getOrderDetail(code)
                val detail = res.body()?.data
                if (res.isSuccessful && detail != null) {
                    _ui.update { it.copy(selectedOrderDetail = detail, isLoading = false) }
                    val lat = detail.dataPengiriman?.latitude
                    val lon = detail.dataPengiriman?.longitude
                    if (lat != null && lon != null) {
                        fetchOsrmRoute(_ui.value.osmRoute.origin, GeoPoint(lat, lon))
                    }
                    attachOrderDetailFirestore(code)
                } else {
                    _ui.update { it.copy(isLoading = false, error = parseError(res.errorBody()?.string(), "Pesanan tidak ditemukan")) }
                }
            }.onFailure { err ->
                _ui.update { it.copy(isLoading = false, error = "Gagal memuat pesanan: ${err.localizedMessage}") }
            }
        }
    }

    private fun attachOrderDetailFirestore(code: String) {
        orderDetailListener?.remove()
        orderDetailListener = c.firebase.listenOrderStatus(code) { snap ->
            val current = _ui.value.selectedOrderDetail
            val statusChanged = current?.kodePesanan == code &&
                ((snap.statusPesanan.isNotBlank() && snap.statusPesanan != current.statusPesanan) ||
                    (snap.statusPenawaran.isNotBlank() && snap.statusPenawaran != (current.statusPenawaran ?: "")))

            _ui.update { state ->
                val updatedMap = state.firestoreSnapshots.toMutableMap().apply { put(code, snap) }
                val latest = state.selectedOrderDetail
                val patchedDetail = if (latest?.kodePesanan == code && snap.statusPesanan.isNotBlank()) {
                    latest.copy(
                        statusPesanan = snap.statusPesanan,
                        statusPenawaran = snap.statusPenawaran.ifBlank { latest.statusPenawaran }
                    )
                } else latest
                state.copy(firestoreSnapshots = updatedMap, selectedOrderDetail = patchedDetail)
            }

            if (statusChanged) {
                refreshOrderDetailQuiet(code)
            }
        }
    }

    private fun refreshOrderDetailQuiet(code: String) {
        viewModelScope.launch {
            runCatching {
                val res = c.api.tamafarm().getOrderDetail(code)
                res.body()?.data?.let { detail ->
                    _ui.update { it.copy(selectedOrderDetail = detail) }
                }
                loadOrders(_ui.value.selectedOrderFilter)
            }
        }
    }

    fun decideOffer(code: String, decision: String, version: Int) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            runCatching {
                val res = c.api.tamafarm().decideOffer(code, mapOf("keputusan" to decision, "versi_penawaran" to version))
                if (res.isSuccessful && res.body()?.data != null) {
                    _ui.update { it.copy(selectedOrderDetail = res.body()?.data, isLoading = false, message = "Keputusan penawaran disimpan.") }
                    loadOrders()
                } else {
                    _ui.update { it.copy(isLoading = false, error = parseError(res.errorBody()?.string(), "Gagal memproses penawaran")) }
                }
            }.onFailure { err ->
                _ui.update { it.copy(isLoading = false, error = err.localizedMessage) }
            }
        }
    }

    fun startMidtransPayment(code: String, jenis: String, onRedirect: (String) -> Unit) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            runCatching {
                val res = c.api.tamafarm().createMidtransPayment(code, mapOf("jenis" to jenis))
                val url = res.body()?.data?.redirectUrl
                if (res.isSuccessful && !url.isNullOrBlank()) {
                    _ui.update { it.copy(isLoading = false, webViewUrl = url, webViewTitle = "Pembayaran Midtrans $code") }
                    onRedirect(url)
                } else {
                    _ui.update { it.copy(isLoading = false, error = parseError(res.errorBody()?.string(), "Pembayaran Midtrans tidak tersedia")) }
                }
            }.onFailure { err ->
                _ui.update { it.copy(isLoading = false, error = err.localizedMessage) }
            }
        }
    }

    fun refreshMidtransStatus(code: String) {
        viewModelScope.launch {
            runCatching {
                val res = c.api.tamafarm().refreshPaymentStatus(code)
                res.body()?.data?.let { detail ->
                    _ui.update { it.copy(selectedOrderDetail = detail, message = "Status pembayaran diperbarui.") }
                }
                loadOrders()
            }
        }
    }

    fun fetchProofUrl(code: String, paymentId: Int, onLoaded: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val res = c.api.tamafarm().getProofUrl(code, paymentId)
                val url = res.body()?.data?.url
                if (res.isSuccessful && !url.isNullOrBlank()) {
                    _ui.update { it.copy(activeProofUrl = url) }
                    onLoaded(url)
                } else {
                    _ui.update { it.copy(error = "Bukti pembayaran belum dapat dibuka.") }
                }
            }.onFailure { err ->
                _ui.update { it.copy(error = "Gagal membuka bukti: ${err.localizedMessage}") }
            }
        }
    }

    fun uploadProofViaSupabase(code: String, orderId: Int, jenis: String, jpegBytes: ByteArray) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, error = null) }
            val uploadKey = UUID.randomUUID().toString()
            val supaRes = c.supabase.uploadPaymentProof(orderId, uploadKey, jpegBytes)
            if (supaRes.isFailure) {
                _ui.update { it.copy(isLoading = false, error = supaRes.exceptionOrNull()?.message ?: "Upload Supabase gagal") }
                return@launch
            }
            val objectPath = supaRes.getOrThrow()
            runCatching {
                val res = c.api.tamafarm().submitManualPaymentPath(
                    code,
                    mapOf("jenis" to jenis, "upload_key" to uploadKey, "bukti_path" to objectPath)
                )
                if (res.isSuccessful) {
                    _ui.update { it.copy(isLoading = false, message = "Bukti terunggah ke Supabase Storage & dikirim ke Admin!") }
                    loadOrderDetail(code)
                    loadOrders()
                } else {
                    _ui.update { it.copy(isLoading = false, error = parseError(res.errorBody()?.string(), "Gagal menyimpan bukti pembayaran")) }
                }
            }.onFailure { err ->
                _ui.update { it.copy(isLoading = false, error = err.localizedMessage) }
            }
        }
    }

    fun confirmOrderReceived(code: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            runCatching {
                val res = c.api.tamafarm().confirmReceived(code)
                if (res.isSuccessful && res.body()?.data != null) {
                    _ui.update { it.copy(selectedOrderDetail = res.body()?.data, isLoading = false, message = "Pesanan dikonfirmasi diterima!") }
                    loadOrders()
                } else {
                    _ui.update { it.copy(isLoading = false, error = parseError(res.errorBody()?.string(), "Gagal konfirmasi penerimaan")) }
                }
            }.onFailure { err ->
                _ui.update { it.copy(isLoading = false, error = err.localizedMessage) }
            }
        }
    }

    // --- CONSULTATION (1 RUANG CHAT: GEMINI AI + ADMIN) ---

    fun ensureConsultSession() {
        viewModelScope.launch {
            runCatching {
                var cid = _ui.value.consultCustomerId
                var token = _ui.value.consultChatToken
                if (cid == null) {
                    val startRes = c.api.tamafarm().startConsultation()
                    val data = startRes.body()?.data
                    cid = data?.idPelanggan
                    token = data?.tokenKonsultasi
                }
                if (cid != null) {
                    val msgRes = c.api.tamafarm().getConsultationMessages(cid, token)
                    _ui.update {
                        it.copy(
                            consultCustomerId = cid,
                            consultChatToken = token,
                            consultMessages = msgRes.body()?.data ?: it.consultMessages
                        )
                    }
                }
            }
        }
    }

    fun refreshConsultMessages() {
        val cid = _ui.value.consultCustomerId ?: return
        val token = _ui.value.consultChatToken
        viewModelScope.launch {
            runCatching {
                val msgRes = c.api.tamafarm().getConsultationMessages(cid, token)
                val list = msgRes.body()?.data ?: return@runCatching
                _ui.update { it.copy(consultMessages = list) }
            }
        }
    }

    fun setConsultProduct(product: ProdukDto?) {
        _ui.update { it.copy(consultProduct = product) }
    }

    fun sendConsultMessage(prompt: String, productId: Int? = null) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val activeProductId = productId ?: _ui.value.consultProduct?.idProduk

        val lower = clean.lowercase()
        val wantsAdmin = lower.contains("chat admin") || lower.contains("hubungi admin")
        val wantsAi = lower == "chat ai" || lower.contains("kembali ke ai")
        val currentMode = _ui.value.consultMode
        val useAiEndpoint = wantsAdmin || wantsAi || currentMode == "ai"

        val tempUserMsg = ConsultMessageDto(
            idKonsultasi = -(System.currentTimeMillis().toInt()),
            pengirim = "pelanggan",
            isiPesan = clean
        )
        _ui.update {
            it.copy(
                consultMessages = it.consultMessages + tempUserMsg,
                isAiTyping = useAiEndpoint
            )
        }

        viewModelScope.launch {
            runCatching {
                var cid = _ui.value.consultCustomerId
                var token = _ui.value.consultChatToken
                if (cid == null) {
                    val startRes = c.api.tamafarm().startConsultation()
                    cid = startRes.body()?.data?.idPelanggan
                    token = startRes.body()?.data?.tokenKonsultasi
                    _ui.update { it.copy(consultCustomerId = cid, consultChatToken = token) }
                }

                if (useAiEndpoint) {
                    val scanBadge = _ui.value.lastScanResult?.let { "${it.label} (${(it.confidence * 100).toInt()}%)" }
                    if (scanBadge != null) {
                        _ui.update { it.copy(lastScanResult = null, lastScanBitmap = null) }
                    }
                    val body = mutableMapOf<String, Any>("prompt" to clean)
                    if (cid != null) body["id_pelanggan"] = cid
                    if (scanBadge != null) body["scan_result"] = scanBadge
                    if (activeProductId != null) body["id_produk"] = activeProductId

                    val res = c.api.tamafarm().askGeminiAi(body, token)
                    val data = res.body()?.data
                    val nextMode = data?.mode?.takeIf { it == "admin" || it == "ai" } ?: currentMode
                    _ui.update { it.copy(consultMode = nextMode, isAiTyping = false) }

                    if (cid != null) {
                        val msgRes = c.api.tamafarm().getConsultationMessages(cid, token)
                        msgRes.body()?.data?.let { list ->
                            _ui.update { it.copy(consultMessages = list) }
                        }
                    } else if (data != null) {
                        val aiBubble = ConsultMessageDto(
                            idKonsultasi = -(System.currentTimeMillis().toInt() + 1),
                            pengirim = "admin",
                            isiPesan = "[Asisten AI] ${data.reply}",
                            isAi = true
                        )
                        _ui.update { it.copy(consultMessages = it.consultMessages + aiBubble) }
                    }
                } else if (cid != null) {
                    val adminPayload = mutableMapOf<String, Any>("isi_pesan" to clean, "pengirim" to "pelanggan")
                    if (activeProductId != null) adminPayload["id_produk"] = activeProductId
                    c.api.tamafarm().sendConsultationMessage(
                        cid,
                        adminPayload,
                        token
                    )
                    val msgRes = c.api.tamafarm().getConsultationMessages(cid, token)
                    msgRes.body()?.data?.let { list ->
                        _ui.update { it.copy(consultMessages = list) }
                    }
                }
            }.onFailure { err ->
                _ui.update {
                    it.copy(
                        isAiTyping = false,
                        error = "Gagal mengirim pesan: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    // --- TFLITE ---

    fun clearScanResult() {
        _ui.update { it.copy(lastScanResult = null, lastScanBitmap = null) }
    }

    fun askAiAboutLastScan() {
        val scan = _ui.value.lastScanResult ?: return
        val pct = (scan.confidence * 100).toInt()
        sendConsultMessage("Hasil scan TFLite lobster saya menunjukkan ${scan.label} ($pct%). Tolong jelaskan kondisi dan cara penanganannya.")
    }

    fun classifyLobsterBitmap(bitmap: Bitmap, onDone: (LobsterClassificationResult) -> Unit = {}) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            val res = c.tflite.classify(bitmap)
            res.onSuccess { result ->
                _ui.update {
                    it.copy(
                        isLoading = false,
                        lastScanResult = result,
                        lastScanBitmap = bitmap,
                        message = "Hasil TFLite: ${result.label} (${(result.confidence * 100).toInt()}%)"
                    )
                }
                onDone(result)
            }.onFailure { err ->
                _ui.update { it.copy(isLoading = false, error = "Gagal analisis TFLite: ${err.localizedMessage}") }
            }
        }
    }

    // --- PROFILE (AES MASTER) & COROUTINE CRUD ---

    fun loadProfile() {
        if (!c.session.isLoggedIn()) return
        viewModelScope.launch {
            runCatching {
                val res = c.api.tamafarm().getProfile()
                val p = res.body()?.data
                if (p != null) {
                    c.db.saveEncryptedMasterProfile(c.session.userId, p.nama, p.noHp, p.alamat)
                    val enc = c.db.getEncryptedMasterProfile(c.session.userId)
                    _ui.update { it.copy(buyerProfile = p, encryptedMaster = enc) }
                } else {
                    val enc = c.db.getEncryptedMasterProfile(c.session.userId)
                    _ui.update { it.copy(encryptedMaster = enc) }
                }
            }
        }
    }

    fun updateProfile(nama: String, noHp: String, alamat: String, tipePembeli: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            runCatching {
                val res = c.api.tamafarm().updateProfile(
                    mapOf(
                        "nama" to nama.trim(),
                        "no_hp" to noHp.trim(),
                        "alamat" to alamat.trim(),
                        "negara" to "Indonesia",
                        "tipe_pembeli" to tipePembeli
                    )
                )
                if (res.isSuccessful && res.body()?.data != null) {
                    val p = res.body()!!.data!!
                    c.db.saveEncryptedMasterProfile(c.session.userId, p.nama, p.noHp, p.alamat)
                    val enc = c.db.getEncryptedMasterProfile(c.session.userId)
                    c.session.userName = p.nama
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            userName = p.nama,
                            buyerProfile = p,
                            encryptedMaster = enc,
                            message = "Profil disimpan & dienkripsi AES di SQLite lokal."
                        )
                    }
                } else {
                    _ui.update { it.copy(isLoading = false, error = parseError(res.errorBody()?.string(), "Gagal update profil")) }
                }
            }.onFailure { err ->
                _ui.update { it.copy(isLoading = false, error = err.localizedMessage) }
            }
        }
    }

    private suspend fun refreshLocalTransactions() {
        val list = c.db.selectTransactions()
        _ui.update { it.copy(localTransactions = list) }
    }

    fun runCoroutineCrudBenchmark(product: ProdukDto?, qty: Int, note: String) {
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            val prodId = product?.idProduk ?: 1
            val prodName = product?.namaProduk ?: "Lobster Air Tawar"
            val prodPrice = product?.harga ?: 150000L
            val batchId = UUID.randomUUID().toString()
            val tranId = "TX-${System.currentTimeMillis()}"

            // 1. INSERT (Coroutine Dispatchers.IO + Enkripsi AES)
            c.db.insertTransaction(
                idTran = tranId,
                batchId = batchId,
                idProduk = prodId,
                namaProduk = prodName,
                jumlah = qty,
                harga = prodPrice,
                mode = "coroutine",
                catatan = note.ifBlank { "Transaksi Coroutine + AES" },
                synced = false,
                durationMs = 0L
            )
            // 2. UPDATE (Coroutine Dispatchers.IO + Enkripsi AES)
            c.db.updateTransactionNote(tranId, "${note.ifBlank { "Transaksi Coroutine" }} [Terverifikasi]")

            var syncedToServer = false
            if (c.session.isLoggedIn()) {
                val nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                runCatching {
                    val res = c.api.tamafarm().saveThreadTransaction(
                        mapOf(
                            "batch_id" to batchId,
                            "id_tran" to tranId,
                            "id_brg" to prodId,
                            "jml_brg" to qty,
                            "tgl_tran" to nowStr,
                            "hrg_brg" to prodPrice,
                            "total_hrg" to (qty * prodPrice),
                            "mode" to "coroutine",
                            "source_app" to "tamafarm_android_uas"
                        )
                    )
                    if (res.isSuccessful) {
                        c.db.markTransactionSynced(tranId)
                        syncedToServer = true
                    }
                }
            }
            // 3. SELECT (Coroutine Dispatchers.IO + Dekripsi AES)
            refreshLocalTransactions()
            val elapsed = System.currentTimeMillis() - startMs
            _ui.update {
                it.copy(
                    lastBenchmarkSummary = "Coroutine CRUD (Insert -> Update -> Select + AES) selesai dalam ${elapsed} ms" +
                        if (syncedToServer) " & tersinkron ke Laravel DB." else " (lokal SQLite).",
                    message = "Transaksi Coroutine + AES berhasil disimpan!"
                )
            }
        }
    }

    fun deleteLocalTransaction(idTran: String) {
        viewModelScope.launch {
            c.db.deleteTransaction(idTran)
            refreshLocalTransactions()
        }
    }

    fun openWebView(url: String, title: String) {
        _ui.update { it.copy(webViewUrl = url, webViewTitle = title) }
    }

    fun setScannedQrOrder(code: String) {
        _ui.update { it.copy(pendingQrOrderCode = code) }
    }

    fun consumeScannedQrOrder() {
        _ui.update { it.copy(pendingQrOrderCode = null) }
    }

    private fun parseError(rawJson: String?, fallback: String): String {
        if (rawJson.isNullOrBlank()) return fallback
        return runCatching {
            val obj = JSONObject(rawJson)
            obj.optString("message").takeIf { it.isNotBlank() } ?: fallback
        }.getOrDefault(fallback)
    }

    override fun onCleared() {
        super.onCleared()
        ordersListener?.remove()
        orderDetailListener?.remove()
        c.tflite.close()
    }
}
