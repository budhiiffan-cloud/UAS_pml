package iffan.budhi.uas_pml.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import iffan.budhi.uas_pml.ui.MainUiState
import iffan.budhi.uas_pml.ui.TamafarmViewModel
import iffan.budhi.uas_pml.ui.theme.*
import iffan.budhi.uas_pml.utils.extractOrderCodeFromQr
import iffan.budhi.uas_pml.utils.formatOrderStatus
import iffan.budhi.uas_pml.utils.formatRupiah
import iffan.budhi.uas_pml.utils.generateQrBitmap
import org.osmdroid.util.GeoPoint
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

enum class CameraMode {
    TFLITE_SCAN,
    QR_ORDER,
    PROOF_CAPTURE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onOpenDetail: (String) -> Unit,
    onOpenAuth: () -> Unit
) {
    LaunchedEffect(ui.isLoggedIn) {
        if (ui.isLoggedIn) vm.loadOrders(ui.selectedOrderFilter)
    }

    val orderTabs = listOf<Pair<String?, String>>(
        null to "Semua",
        "aktif" to "Aktif",
        "selesai" to "Selesai",
        "dibatalkan" to "Dibatalkan"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        Surface(color = PureWhite, shadowElevation = 1.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Pesanan Saya", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TankTeal)
                        Text(
                            text = if (ui.firestoreSnapshots.isNotEmpty()) "Status Real-time Aktif"
                            else "Pantau penawaran, bayar & lacak kiriman",
                            fontSize = 11.sp,
                            color = KelpGreen
                        )
                    }
                }

                // Tab Filter Status Marketplace
                if (ui.isLoggedIn) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(orderTabs) { (key, label) ->
                            FilterChip(
                                selected = ui.selectedOrderFilter == key,
                                onClick = { vm.selectOrderFilter(key) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TankTeal,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                }
            }
        }

        if (!ui.isLoggedIn) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Silakan masuk untuk melihat daftar pesanan.", color = SlateMuted)
                    Button(onClick = onOpenAuth, colors = ButtonDefaults.buttonColors(containerColor = ShellRed)) {
                        Text("Masuk Sekarang")
                    }
                }
            }
        } else if (ui.orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Receipt, contentDescription = null, tint = MistBorder, modifier = Modifier.size(56.dp))
                    Text("Belum ada pesanan pada kategori ini.", color = SlateMuted)
                    OutlinedButton(onClick = { vm.loadOrders(ui.selectedOrderFilter) }) { Text("Muat Ulang") }
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = ui.isRefreshingOrders,
                onRefresh = { vm.loadOrders(ui.selectedOrderFilter, showRefreshing = true) },
                modifier = Modifier.fillMaxSize()
            ) {
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(ui.orders, key = { it.kodePesanan }) { ord ->
                    val liveStatus = ui.firestoreSnapshots[ord.kodePesanan]?.statusPesanan
                        ?.takeIf { it.isNotBlank() } ?: ord.statusPesanan
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail(ord.kodePesanan) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ord.kodePesanan, fontWeight = FontWeight.ExtraBold, color = TankTeal)
                                Surface(color = MistBorder, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = formatOrderStatus(liveStatus),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TankTeal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = FoamBg)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Tanggal: ${ord.tanggal.take(10)}", fontSize = 12.sp, color = SlateMuted)
                                Text(formatRupiah(ord.total), fontWeight = FontWeight.ExtraBold, color = ShellRed)
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun OrderStatusStepper(status: String, shippingStatus: String? = null) {
    val isCancelled = status == "ditolak" || status == "dibatalkan"
    if (isCancelled) {
        Surface(color = ShellRed.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Cancel, contentDescription = null, tint = ShellRed)
                Spacer(Modifier.width(8.dp))
                Text("Pesanan ${formatOrderStatus(status)}", color = ShellRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        return
    }

    val currentStep = when {
        shippingStatus == "diterima" -> 4
        shippingStatus == "dikirim" || status == "dikirim" || status == "diterima" || status == "menunggu_pelunasan" -> 3
        status == "lunas" || status == "dp_dibayar" || status == "diproses" -> 2
        status == "disetujui" || status == "menunggu_dp" -> 1
        else -> 0
    }
    val labels = listOf("Diajukan", "Penawaran", "Bayar", "Dikirim", "Selesai")

    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("Progress Pesanan", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TankTeal)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                labels.forEachIndexed { index, label ->
                    val done = index <= currentStep
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (done) KelpGreen else MistBorder),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                            } else {
                                Text("${index + 1}", fontSize = 10.sp, color = SlateMuted, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                            color = if (done) TankTeal else SlateMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderDetailScreen(
    code: String,
    ui: MainUiState,
    vm: TamafarmViewModel,
    onBack: () -> Unit,
    onOpenWebView: (String, String) -> Unit,
    onCaptureProof: (String, Int, String) -> Unit,
    onOpenScanAi: () -> Unit
) {
    LaunchedEffect(code) {
        vm.loadOrderDetail(code)
    }

    val order = ui.selectedOrderDetail
    val context = LocalContext.current
    var previewProofUrl by remember { mutableStateOf<String?>(null) }
    val proofThumbUrls = remember { mutableStateMapOf<Int, String>() }
    var pendingProofBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingProofBytes by remember { mutableStateOf<ByteArray?>(null) }
    var readyToUploadProof by remember { mutableStateOf(false) }

    val galleryProofLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && order != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                pendingProofBytes = bytes
                pendingProofBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        Surface(color = PureWhite, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TankTeal)
                }
                Text("Detail Pesanan $code", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TankTeal)
            }
        }

        if (order == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TankTeal)
            }
            return
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Visual Stepper / Timeline Status
            OrderStatusStepper(order.statusPesanan, order.pengiriman?.statusPengiriman)

            // 2. Ringkasan Status
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(formatOrderStatus(order.statusPesanan), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = TankTeal)
                    Text("Penawaran: ${order.statusPenawaran ?: "menunggu"}", fontSize = 12.sp, color = KelpGreen)
                    Text("Total: ${formatRupiah(order.total)}", fontWeight = FontWeight.Bold, color = ShellRed)
                    Text("Terbayar: ${formatRupiah(order.totalDibayar)}", fontSize = 12.sp, color = SlateMuted)
                }
            }

            // 3. Penawaran Decision
            if (order.statusPenawaran == "menunggu" && order.statusPesanan == "disetujui") {
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SandTint)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Penawaran Harga dari Admin", fontWeight = FontWeight.Bold, color = TankTeal)
                        if (!order.catatanPenawaran.isNullOrBlank()) {
                            Text(order.catatanPenawaran, fontSize = 13.sp, color = TankTeal)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { vm.decideOffer(order.kodePesanan, "diterima", order.versiPenawaran) },
                                colors = ButtonDefaults.buttonColors(containerColor = KelpGreen),
                                modifier = Modifier.weight(1f)
                            ) { Text("Terima") }
                            OutlinedButton(
                                onClick = { vm.decideOffer(order.kodePesanan, "ditolak", order.versiPenawaran) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Tolak", color = ShellRed) }
                        }
                    }
                }
            }

            // 4. Pembayaran Transfer Manual (CameraX + Supabase Storage)
            val shippingStatus = order.pengiriman?.statusPengiriman
            val isShippedOrDone = shippingStatus == "dikirim" || shippingStatus == "diterima" ||
                order.statusPesanan in listOf("dikirim", "diterima", "lunas", "ditolak", "dibatalkan")
            val hasPendingPayment = order.pembayaran.any { it.statusBayar == "menunggu" }
            if (order.statusPenawaran == "diterima" && !isShippedOrDone && !hasPendingPayment) {
                val jenis = if (order.bolehDp && order.totalDibayar <= 0.0) "dp" else "pelunasan"
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pembayaran Transfer Manual (${jenis.uppercase()})", fontWeight = FontWeight.Bold, color = TankTeal)

                        Surface(color = FoamBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Instruksi Transfer", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TankTeal)
                                val tf = order.transfer
                                if (tf != null && !tf.bank.isNullOrBlank()) {
                                    Text(
                                        "Rekening: ${tf.bank} - ${tf.account} (${tf.holder})",
                                        fontSize = 12.sp,
                                        color = TankTeal
                                    )
                                } else {
                                    Text("Silakan transfer sesuai total tagihan ke rekening admin Tamafarm.", fontSize = 12.sp, color = SlateMuted)
                                }
                            }
                        }

                        if (!readyToUploadProof) {
                            Button(
                                onClick = { readyToUploadProof = true },
                                colors = ButtonDefaults.buttonColors(containerColor = TankTeal),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Saya Sudah Transfer • Upload Bukti")
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onCaptureProof(order.kodePesanan, order.idPesanan, jenis) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Foto Bukti", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { galleryProofLauncher.launch("image/*") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Dari Galeri", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Riwayat Pembayaran & Bukti Transfer (tepat di bawah kartu Transfer Manual)
            if (order.pembayaran.isNotEmpty()) {
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Riwayat Pembayaran", fontWeight = FontWeight.Bold, color = TankTeal)
                        order.pembayaran.forEach { pay ->
                            val statusColor = when (pay.statusBayar) {
                                "dibayar" -> KelpGreen
                                "ditolak" -> ShellRed
                                else -> TankTeal
                            }
                            Surface(color = FoamBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${pay.jenis.uppercase()} • ${pay.metode.replace('_', ' ')}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TankTeal
                                        )
                                        Surface(color = statusColor.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                pay.statusBayar.replaceFirstChar { it.uppercase() },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(formatRupiah(pay.jumlah), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = ShellRed)
                                        if (pay.adaBukti) {
                                            LaunchedEffect(pay.idPembayaran) {
                                                if (!proofThumbUrls.containsKey(pay.idPembayaran)) {
                                                    vm.fetchProofUrl(order.kodePesanan, pay.idPembayaran) { url ->
                                                        proofThumbUrls[pay.idPembayaran] = url
                                                    }
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    val cached = proofThumbUrls[pay.idPembayaran]
                                                    if (cached != null) previewProofUrl = cached
                                                    else vm.fetchProofUrl(order.kodePesanan, pay.idPembayaran) { url ->
                                                        proofThumbUrls[pay.idPembayaran] = url
                                                        previewProofUrl = url
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text("Perbesar Bukti", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    proofThumbUrls[pay.idPembayaran]?.let { thumbUrl ->
                                        AsyncImage(
                                            model = thumbUrl,
                                            contentDescription = "Thumbnail Bukti",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(PureWhite)
                                                .clickable { previewProofUrl = thumbUrl }
                                        )
                                    }
                                    if (!pay.catatanVerifikasi.isNullOrBlank()) {
                                        Text("Catatan Admin: ${pay.catatanVerifikasi}", fontSize = 11.sp, color = ShellRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. OpenStreetMaps Rute Pengiriman
            val destLat = order.dataPengiriman?.latitude
            val destLon = order.dataPengiriman?.longitude
            if (destLat != null && destLon != null) {
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Peta Rute Pengiriman", fontWeight = FontWeight.Bold, color = TankTeal)
                        Box(modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp))) {
                            OsmInteractiveMap(
                                origin = ui.osmRoute.origin,
                                destination = GeoPoint(destLat, destLon),
                                routePoints = ui.osmRoute.routePoints,
                                interactivePicker = false,
                                onPickDestination = {},
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Text(
                            text = String.format("Jarak rute: %.1f km • Estimasi %d mnt", ui.osmRoute.distanceKm, ui.osmRoute.durationMinutes),
                            fontSize = 12.sp,
                            color = KelpGreen
                        )
                    }
                }
            }

            // 6. Cek Kondisi Lobster AI (saat paket dikirim) & Konfirmasi Diterima
            if (order.pengiriman?.statusPengiriman == "dikirim") {
                OutlinedButton(
                    onClick = onOpenScanAi,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cek Kondisi Lobster (AI)", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { vm.confirmOrderReceived(order.kodePesanan) },
                    colors = ButtonDefaults.buttonColors(containerColor = KelpGreen),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Pesanan Sudah Diterima", fontWeight = FontWeight.Bold)
                }
            }

            // 8. Daftar Item Pesanan
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Produk Dipesan", fontWeight = FontWeight.Bold, color = TankTeal)
                    order.items.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.jumlah} ${item.satuan} ${item.namaProduk}", fontSize = 13.sp, color = TankTeal)
                            Text(formatRupiah(item.subtotal), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    previewProofUrl?.let { proofUrl ->
        AlertDialog(
            onDismissRequest = { previewProofUrl = null },
            containerColor = PureWhite,
            title = { Text("Bukti Pembayaran", fontWeight = FontWeight.Bold, color = TankTeal) },
            text = {
                AsyncImage(
                    model = proofUrl,
                    contentDescription = "Bukti Transfer",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FoamBg)
                )
            },
            confirmButton = {
                TextButton(onClick = { previewProofUrl = null }) { Text("Tutup") }
            }
        )
    }

    val previewBmp = pendingProofBitmap
    val previewBytes = pendingProofBytes
    if (previewBmp != null && previewBytes != null && order != null) {
        AlertDialog(
            onDismissRequest = {
                pendingProofBitmap = null
                pendingProofBytes = null
            },
            containerColor = PureWhite,
            title = { Text("Pratinjau Bukti Transfer", fontWeight = FontWeight.Bold, color = TankTeal) },
            text = {
                Image(
                    bitmap = previewBmp.asImageBitmap(),
                    contentDescription = "Pratinjau Bukti",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FoamBg)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val jenis = if (order.bolehDp && order.totalDibayar <= 0.0) "dp" else "pelunasan"
                        vm.uploadProofViaSupabase(order.kodePesanan, order.idPesanan, jenis, previewBytes)
                        pendingProofBitmap = null
                        pendingProofBytes = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShellRed)
                ) { Text("Kirim Bukti") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingProofBitmap = null
                    pendingProofBytes = null
                }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun CameraXScreen(
    mode: CameraMode,
    ui: MainUiState,
    vm: TamafarmViewModel,
    proofOrderCode: String? = null,
    proofOrderId: Int = 0,
    proofJenis: String = "pelunasan",
    onBack: () -> Unit,
    onQrDetected: (String) -> Unit,
    onOpenConsultWithScan: () -> Unit,
    onProofUploaded: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var qrFoundOnce by remember { mutableStateOf(false) }
    var capturedProofBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var capturedProofBytes by remember { mutableStateOf<ByteArray?>(null) }

    val galleryTfliteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            if (bmp != null) vm.classifyLobsterBitmap(bmp)
        }
    }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TankTeal)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
            }
            val title = when (mode) {
                CameraMode.TFLITE_SCAN -> "Cek Kondisi Lobster AI"
                CameraMode.QR_ORDER -> "Scan QR Pesanan"
                CameraMode.PROOF_CAPTURE -> "Foto Bukti Pembayaran"
            }
            Text(title, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val capture = ImageCapture.Builder().build()
                        imageCapture = capture

                        val useCases = mutableListOf<androidx.camera.core.UseCase>(preview, capture)
                        if (mode == CameraMode.QR_ORDER) {
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analyzer ->
                                    analyzer.setAnalyzer(executor) { image ->
                                        if (!qrFoundOnce) {
                                            decodeQrFromImageProxy(image)?.let { raw ->
                                                qrFoundOnce = true
                                                val orderCode = extractOrderCodeFromQr(raw)
                                                ContextCompat.getMainExecutor(ctx).execute {
                                                    onQrDetected(orderCode)
                                                }
                                            }
                                        }
                                        image.close()
                                    }
                                }
                            useCases.add(analysis)
                        }

                        runCatching {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                *useCases.toTypedArray()
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            if (mode == CameraMode.QR_ORDER) {
                Surface(
                    color = TankTeal.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                ) {
                    Text(
                        "Arahkan kamera ke QR Code pesanan Tamafarm",
                        color = PureWhite,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Surface(color = FoamBg, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (mode == CameraMode.TFLITE_SCAN) {
                    ui.lastScanResult?.let { res ->
                        Card(colors = CardDefaults.cardColors(containerColor = MistBorder)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Hasil Scan: ${res.label}", fontWeight = FontWeight.Bold, color = TankTeal)
                                    Text("Keyakinan: ${(res.confidence * 100).toInt()}%", fontSize = 12.sp, color = KelpGreen)
                                }
                                Spacer(Modifier.width(10.dp))
                                Button(
                                    onClick = onOpenConsultWithScan,
                                    colors = ButtonDefaults.buttonColors(containerColor = TankTeal)
                                ) { Text("Tanya AI", fontSize = 12.sp, maxLines = 1) }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val cap = imageCapture ?: return@Button
                                cap.takePicture(
                                    executor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = imageProxyToBitmap(image)
                                            image.close()
                                            if (bmp != null) vm.classifyLobsterBitmap(bmp)
                                        }

                                        override fun onError(exception: ImageCaptureException) {}
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                            modifier = Modifier.weight(1f)
                        ) { Text("Foto & Deteksi") }

                        OutlinedButton(
                            onClick = { galleryTfliteLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) { Text("Dari Galeri") }
                    }
                } else if (mode == CameraMode.PROOF_CAPTURE && proofOrderCode != null) {
                    val capBmp = capturedProofBitmap
                    val capBytes = capturedProofBytes
                    if (capBmp != null && capBytes != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Pratinjau Foto Bukti Pembayaran", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TankTeal)
                            Image(
                                bitmap = capBmp.asImageBitmap(),
                                contentDescription = "Pratinjau Bukti CameraX",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PureWhite)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        capturedProofBitmap = null
                                        capturedProofBytes = null
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Foto Ulang") }
                                Button(
                                    onClick = {
                                        vm.uploadProofViaSupabase(proofOrderCode, proofOrderId, proofJenis, capBytes)
                                        onProofUploaded()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Kirim Bukti", fontWeight = FontWeight.Bold) }
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                val cap = imageCapture ?: return@Button
                                cap.takePicture(
                                    executor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = imageProxyToBitmap(image)
                                            image.close()
                                            if (bmp != null) {
                                                val baos = ByteArrayOutputStream()
                                                bmp.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                                                val bytes = baos.toByteArray()
                                                ContextCompat.getMainExecutor(context).execute {
                                                    capturedProofBitmap = bmp
                                                    capturedProofBytes = bytes
                                                }
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {}
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("Ambil Foto Bukti", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(
    url: String,
    title: String,
    onBack: () -> Unit
) {
    var progress by remember { mutableIntStateOf(0) }
    var webError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(TankTeal).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = PureWhite)
            }
            Text(title, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        if (progress in 1..99) {
            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth(), color = ShellRed)
        }
        webError?.let { err ->
            Surface(color = ShellRed.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Gagal memuat halaman: $err",
                    color = ShellRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: android.webkit.WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                webError = error?.description?.toString() ?: "Koneksi gagal"
                            }
                        }
                    }
                    webChromeClient = object : android.webkit.WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    loadUrl(url)
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val plane = image.planes.firstOrNull() ?: return null
    val raw: Bitmap = if (image.format == ImageFormat.JPEG) {
        val buf = plane.buffer
        val bytes = ByteArray(buf.remaining())
        buf.get(bytes)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    } else {
        val yBuf = image.planes[0].buffer
        val uBuf = image.planes[1].buffer
        val vBuf = image.planes[2].buffer
        val ySize = yBuf.remaining()
        val uSize = uBuf.remaining()
        val vSize = vBuf.remaining()
        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuf.get(nv21, 0, ySize)
        vBuf.get(nv21, ySize, vSize)
        uBuf.get(nv21, ySize + vSize, uSize)
        val yuv = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuv.compressToJpeg(Rect(0, 0, image.width, image.height), 90, out)
        val bytes = out.toByteArray()
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    }
    val rot = image.imageInfo.rotationDegrees
    if (rot == 0) return raw
    val m = Matrix().apply { postRotate(rot.toFloat()) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
}

private fun decodeQrFromImageProxy(image: ImageProxy): String? {
    return runCatching {
        val yPlane = image.planes[0].buffer
        val data = ByteArray(yPlane.remaining())
        yPlane.get(data)
        val source = PlanarYUVLuminanceSource(
            data, image.width, image.height, 0, 0, image.width, image.height, false
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        MultiFormatReader().decode(bitmap).text
    }.getOrNull()
}
