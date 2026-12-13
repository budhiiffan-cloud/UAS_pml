package iffan.budhi.uas_pml.data.remote.dto

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import iffan.budhi.uas_pml.data.local.security.AesCryptoHelper
import java.lang.reflect.Type

/**
 * Menangani field Double? dari API yang mungkin berupa angka, string angka,
 * atau string terenkripsi AES agar tidak menyebabkan NumberFormatException saat parsing.
 */
class SafeNullableDoubleAdapter : JsonDeserializer<Double?> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): Double? {
        if (json == null || json.isJsonNull) return null
        if (json.isJsonPrimitive) {
            val prim = json.asJsonPrimitive
            if (prim.isNumber) return prim.asDouble
            if (prim.isString) {
                val raw = prim.asString.trim()
                if (raw.isEmpty()) return null
                raw.toDoubleOrNull()?.let { return it }
                if (raw.startsWith("AES:")) {
                    return AesCryptoHelper.decrypt(raw).toDoubleOrNull()
                }
            }
        }
        return null
    }
}

data class UserDto(
    @SerializedName("id_user") val idUser: Int = 0,
    val nama: String = "",
    val username: String = "",
    val role: String = "pelanggan"
)

data class AuthDataDto(
    val token: String = "",
    val user: UserDto = UserDto()
)

data class AuthResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: AuthDataDto? = null
)

data class SimpleMessageResponse(
    val success: Boolean = true,
    val message: String? = null
)

data class KategoriDto(
    @SerializedName("id_kategori") val idKategori: Int = 0,
    @SerializedName("nama_kategori") val namaKategori: String = "",
    val deskripsi: String? = null
)

data class KategoriListResponse(
    val success: Boolean = true,
    val data: List<KategoriDto> = emptyList()
)

data class ProdukDto(
    @SerializedName("id_produk") val idProduk: Int = 0,
    @SerializedName("id_kategori") val idKategori: Int = 0,
    @SerializedName("nama_produk") val namaProduk: String = "",
    val satuan: String = "kg",
    val deskripsi: String? = null,
    val ukuran: String? = null,
    val harga: Long = 0,
    @SerializedName("harga_usd") val hargaUsd: Double? = null,
    val stok: Double = 0.0,
    @SerializedName("moq_restoran")
    @JsonAdapter(SafeNullableDoubleAdapter::class)
    val moqRestoran: Double? = null,
    @SerializedName("moq_luar_negeri")
    @JsonAdapter(SafeNullableDoubleAdapter::class)
    val moqLuarNegeri: Double? = null,
    @SerializedName("gambar_url") val gambarUrl: String? = null,
    @SerializedName("is_best_seller") val isBestSeller: Boolean = false,
    val kategori: KategoriDto? = null
)

data class ProdukListResponse(
    val success: Boolean = true,
    val data: List<ProdukDto> = emptyList()
)

data class ProdukDetailResponse(
    val success: Boolean = true,
    val data: ProdukDto? = null
)

data class BuyerProfileDto(
    @SerializedName("id_pelanggan") val idPelanggan: Int = 0,
    @SerializedName("id_user") val idUser: Int? = null,
    val nama: String = "",
    @SerializedName("no_hp") val noHp: String = "",
    val alamat: String = "",
    val negara: String = "Indonesia",
    @SerializedName("tipe_pembeli") val tipePembeli: String = "perorangan"
)

data class BuyerProfileResponse(
    val data: BuyerProfileDto? = null
)

data class ShippingDestinationDto(
    val id: Int = 0,
    val label: String = "",
    @SerializedName("subdistrict_name") val subdistrictName: String? = null,
    @SerializedName("district_name") val districtName: String? = null,
    @SerializedName("city_name") val cityName: String? = null,
    @SerializedName("province_name") val provinceName: String? = null
)

data class ShippingDestinationResponse(
    val data: List<ShippingDestinationDto> = emptyList()
)

data class ShippingQuoteDto(
    val id: String = "",
    val origin: String = "",
    val destination: Int = 0,
    val weight: Int = 0,
    val courier: String = "",
    val service: String = "",
    val cost: Long = 0,
    val etd: String = ""
)

data class ShippingCostResponse(
    val data: List<ShippingQuoteDto> = emptyList()
)

data class OrderSummaryDto(
    @SerializedName("kode_pesanan") val kodePesanan: String = "",
    val tanggal: String = "",
    @SerializedName("status_pesanan") val statusPesanan: String = "",
    @SerializedName("status_penawaran") val statusPenawaran: String? = null,
    val total: Double = 0.0,
    @SerializedName("mata_uang") val mataUang: String = "IDR"
)

data class OrderPaginationDto(
    val data: List<OrderSummaryDto> = emptyList()
)

data class OrderListResponse(
    val data: OrderPaginationDto = OrderPaginationDto()
)

data class OrderItemDto(
    @SerializedName("id_detail") val idDetail: Int = 0,
    @SerializedName("id_produk") val idProduk: Int? = null,
    @SerializedName("nama_produk") val namaProduk: String = "",
    val satuan: String = "kg",
    val jumlah: Double = 0.0,
    @SerializedName("harga_satuan") val hargaSatuan: Long = 0,
    val subtotal: Long = 0
)

data class PaymentItemDto(
    @SerializedName("id_pembayaran") val idPembayaran: Int = 0,
    val jenis: String = "",
    val metode: String = "",
    val jumlah: Long = 0,
    @SerializedName("mata_uang") val mataUang: String = "IDR",
    @SerializedName("status_bayar") val statusBayar: String = "",
    @SerializedName("waktu_bayar") val waktuBayar: String? = null,
    @SerializedName("catatan_verifikasi") val catatanVerifikasi: String? = null,
    @SerializedName("ada_bukti") val adaBukti: Boolean = false
)

data class ShipmentDto(
    @SerializedName("id_pengiriman") val idPengiriman: Int = 0,
    val kurir: String? = null,
    @SerializedName("no_resi") val noResi: String? = null,
    @SerializedName("status_pengiriman") val statusPengiriman: String? = null,
    @SerializedName("tanggal_kirim") val tanggalKirim: String? = null,
    @SerializedName("tanggal_terima") val tanggalTerima: String? = null
)

data class DataPengirimanDto(
    val nama: String? = null,
    @SerializedName("no_hp") val noHp: String? = null,
    val alamat: String? = null,
    val negara: String? = null,
    @SerializedName("tipe_pembeli") val tipePembeli: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("tujuan_ongkir") val tujuanOngkir: String? = null
)

data class TransferInfoDto(
    val bank: String? = null,
    val account: String? = null,
    val holder: String? = null
)

data class OrderDetailDto(
    @SerializedName("id_pesanan") val idPesanan: Int = 0,
    @SerializedName("kode_pesanan") val kodePesanan: String = "",
    val tanggal: String = "",
    @SerializedName("status_pesanan") val statusPesanan: String = "",
    @SerializedName("status_penawaran") val statusPenawaran: String? = null,
    @SerializedName("versi_penawaran") val versiPenawaran: Int = 0,
    val total: Double = 0.0,
    @SerializedName("mata_uang") val mataUang: String = "IDR",
    val catatan: String? = null,
    @SerializedName("catatan_penawaran") val catatanPenawaran: String? = null,
    @SerializedName("data_pengiriman") val dataPengiriman: DataPengirimanDto? = null,
    val items: List<OrderItemDto> = emptyList(),
    val pembayaran: List<PaymentItemDto> = emptyList(),
    val pengiriman: ShipmentDto? = null,
    @SerializedName("total_dibayar") val totalDibayar: Double = 0.0,
    @SerializedName("pembayaran_aktif") val pembayaranAktif: Boolean = false,
    @SerializedName("transfer_aktif") val transferAktif: Boolean = false,
    @SerializedName("boleh_dp") val bolehDp: Boolean = false,
    @SerializedName("nominal_dp") val nominalDp: Long = 0,
    val transfer: TransferInfoDto? = null
)

data class OrderDetailResponse(
    val data: OrderDetailDto? = null
)

data class CreateOrderDataDto(
    @SerializedName("kode_pesanan") val kodePesanan: String = "",
    @SerializedName("token_akses") val tokenAkses: String? = null
)

data class CreateOrderResponse(
    val data: CreateOrderDataDto? = null,
    val message: String? = null
)

data class MidtransPaymentDataDto(
    @SerializedName("redirect_url") val redirectUrl: String? = null,
    val jumlah: Long = 0,
    val jenis: String = ""
)

data class MidtransPaymentResponse(
    val data: MidtransPaymentDataDto? = null
)

data class ManualPaymentResultDto(
    @SerializedName("id_pembayaran") val idPembayaran: Int = 0,
    val jumlah: Long = 0,
    @SerializedName("status_bayar") val statusBayar: String = ""
)

data class ManualPaymentResponse(
    val message: String? = null,
    val data: ManualPaymentResultDto? = null
)

data class ProofUrlDataDto(val url: String = "")
data class ProofUrlResponse(val data: ProofUrlDataDto? = null)

data class FirebaseSessionDataDto(
    val token: String = "",
    val uid: String = "",
    @SerializedName("project_id") val projectId: String = ""
)

data class FirebaseSessionResponse(
    val data: FirebaseSessionDataDto? = null
)

data class ConsultStartDataDto(
    @SerializedName("id_pelanggan") val idPelanggan: Int = 0,
    @SerializedName("token_konsultasi") val tokenKonsultasi: String? = null
)

data class ConsultStartResponse(val data: ConsultStartDataDto? = null)

data class ConsultMessageDto(
    @SerializedName("id_konsultasi") val idKonsultasi: Int = 0,
    @SerializedName("id_pelanggan") val idPelanggan: Int = 0,
    val pengirim: String = "pelanggan",
    @SerializedName("isi_pesan") val isiPesan: String = "",
    @SerializedName("nama_produk") val namaProduk: String? = null,
    @SerializedName("waktu_kirim") val waktuKirim: String? = null,
    @SerializedName("is_ai") val isAi: Boolean = false
)

data class ConsultMessagesResponse(
    val data: List<ConsultMessageDto> = emptyList()
)

data class AiConsultDataDto(
    val reply: String = "",
    val source: String = "",
    val model: String = "",
    val mode: String = "ai",
    @SerializedName("id_pelanggan") val idPelanggan: Int? = null
)

data class AiConsultResponse(
    val success: Boolean = true,
    val data: AiConsultDataDto = AiConsultDataDto()
)

data class ThreadTransactionResponse(
    val data: Map<String, Any>? = null
)

// --- OSM (OSRM & Nominatim) DTOs ---

data class OsrmGeometryDto(
    val coordinates: List<List<Double>> = emptyList()
)

data class OsrmRouteDto(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val geometry: OsrmGeometryDto? = null
)

data class OsrmRouteResponse(
    val code: String = "",
    val routes: List<OsrmRouteDto> = emptyList()
)

data class NominatimPlaceDto(
    @SerializedName("display_name") val displayName: String = "",
    val lat: String = "",
    val lon: String = ""
)
