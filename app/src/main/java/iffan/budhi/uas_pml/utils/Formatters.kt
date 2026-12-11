package iffan.budhi.uas_pml.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.NumberFormat
import java.util.Locale

fun formatRupiah(amount: Number): String {
    val fmt = NumberFormat.getNumberInstance(Locale("in", "ID"))
    fmt.maximumFractionDigits = 0
    return "Rp ${fmt.format(amount.toLong())}"
}

fun resolveImageUrl(rawUrl: String?, baseUrl: String): String? {
    val raw = rawUrl?.trim().orEmpty()
    if (raw.isEmpty()) return null
    val resolved = when {
        raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> raw
        else -> "${baseUrl.trimEnd('/')}/${raw.trimStart('/')}"
    }
    return resolved.replace(" ", "%20")
}

fun formatOrderStatus(status: String): String = when (status) {
    "menunggu_persetujuan" -> "Menunggu Persetujuan"
    "disetujui" -> "Penawaran Dikirim"
    "menunggu_dp" -> "Menunggu Pembayaran"
    "dp_dibayar" -> "DP Dibayar"
    "diproses" -> "Sedang Diproses"
    "dikirim" -> "Dalam Pengiriman"
    "diterima" -> "Diterima"
    "menunggu_pelunasan" -> "Menunggu Pelunasan"
    "lunas" -> "Selesai / Lunas"
    "ditolak" -> "Ditolak"
    "dibatalkan" -> "Dibatalkan"
    else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

fun generateQrBitmap(content: String, sizePx: Int = 420): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
        }
    }
    bmp
}.getOrNull()

fun extractOrderCodeFromQr(raw: String): String {
    val trimmed = raw.trim()
    val regex = Regex("TF-[A-Z0-9]{6,20}", RegexOption.IGNORE_CASE)
    return regex.find(trimmed)?.value?.uppercase() ?: trimmed
}
