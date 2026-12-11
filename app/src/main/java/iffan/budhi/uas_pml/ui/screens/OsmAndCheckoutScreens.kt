package iffan.budhi.uas_pml.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import iffan.budhi.uas_pml.ui.MainUiState
import iffan.budhi.uas_pml.ui.TamafarmViewModel
import iffan.budhi.uas_pml.ui.theme.*
import iffan.budhi.uas_pml.utils.formatRupiah
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

@Composable
fun CartScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onBack: () -> Unit,
    onBrowseProducts: () -> Unit,
    onCheckout: () -> Unit
) {
    val selectedItems = ui.cartItems.filter { it.idProduk !in ui.unselectedCartIds }
    val allSelected = ui.cartItems.isNotEmpty() && selectedItems.size == ui.cartItems.size
    val subtotal = selectedItems.sumOf { (it.harga * it.jumlah).toLong() }
    val totalKg = selectedItems.filter { it.satuan == "kg" }.sumOf { it.jumlah }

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
                Text("Keranjang Saya", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TankTeal, modifier = Modifier.weight(1f))
                if (ui.cartItems.isNotEmpty()) {
                    Text("${ui.cartItems.size} item", fontSize = 12.sp, color = SlateMuted, modifier = Modifier.padding(end = 12.dp))
                }
            }
        }

        if (ui.cartItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = MistBorder, modifier = Modifier.size(64.dp))
                    Text("Keranjang belanja masih kosong", fontWeight = FontWeight.Bold, color = TankTeal)
                    Text("Yuk pilih lobster segar atau paket kemitraan!", fontSize = 12.sp, color = SlateMuted)
                    Button(
                        onClick = onBrowseProducts,
                        colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Belanja Sekarang", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Surface(color = PureWhite, modifier = Modifier.fillMaxWidth().padding(top = 1.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = allSelected,
                        onCheckedChange = { vm.selectAllCart(!allSelected) },
                        colors = CheckboxDefaults.colors(checkedColor = ShellRed)
                    )
                    Text("Pilih Semua (${ui.cartItems.size})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TankTeal)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(ui.cartItems, key = { it.idProduk }) { item ->
                    val checked = item.idProduk !in ui.unselectedCartIds
                    val thumbUrl = remember(item.gambarUrl, ui.baseUrl) {
                        val raw = item.gambarUrl.orEmpty()
                        when {
                            raw.startsWith("http") -> raw
                            raw.isNotBlank() -> "${ui.baseUrl.trimEnd('/')}/${raw.trimStart('/')}"
                            else -> null
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { vm.toggleCartSelection(item.idProduk) },
                                colors = CheckboxDefaults.colors(checkedColor = ShellRed)
                            )
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MistBorder)
                            ) {
                                if (thumbUrl != null) {
                                    AsyncImage(
                                        model = thumbUrl,
                                        contentDescription = item.namaProduk,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.SetMeal, contentDescription = null, tint = KelpGreen)
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.namaProduk, fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${formatRupiah(item.harga)} / ${item.satuan}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ShellRed)
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = FoamBg, shape = RoundedCornerShape(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { vm.updateCartQty(item.idProduk, item.jumlah - 1.0) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Default.Remove, contentDescription = "Kurangi", tint = TankTeal, modifier = Modifier.size(14.dp))
                                            }
                                            Text("${item.jumlah.toInt()}", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))
                                            IconButton(onClick = { vm.updateCartQty(item.idProduk, item.jumlah + 1.0) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Default.Add, contentDescription = "Tambah", tint = KelpGreen, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { vm.removeFromCart(item.idProduk) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = SlateMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = PureWhite,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (totalKg > 0) "Total (${totalKg.toInt()} kg)" else "Total Harga",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                        Text(formatRupiah(subtotal), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = ShellRed)
                    }
                    Button(
                        onClick = onCheckout,
                        enabled = selectedItems.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Checkout (${selectedItems.size})", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OsmInteractiveMap(
    origin: GeoPoint,
    destination: GeoPoint,
    routePoints: List<GeoPoint>,
    interactivePicker: Boolean,
    onPickDestination: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(13.5)
                controller.setCenter(destination)
            }
        },
        update = { mapView ->
            mapView.overlays.clear()

            val deliveryZone = Polygon(mapView).apply {
                points = listOf(
                    GeoPoint(origin.latitude + 0.035, origin.longitude - 0.035),
                    GeoPoint(origin.latitude + 0.035, origin.longitude + 0.035),
                    GeoPoint(origin.latitude - 0.035, origin.longitude + 0.035),
                    GeoPoint(origin.latitude - 0.035, origin.longitude - 0.035)
                )
                fillPaint.color = AndroidColor.argb(45, 63, 111, 98)
                outlinePaint.color = AndroidColor.rgb(63, 111, 98)
                outlinePaint.strokeWidth = 3f
                title = "Zona Kirim Cepat Lobster Hidup Tamafarm"
            }
            mapView.overlays.add(deliveryZone)

            if (routePoints.size >= 2) {
                val line = Polyline(mapView).apply {
                    setPoints(routePoints)
                    outlinePaint.color = AndroidColor.rgb(14, 47, 59)
                    outlinePaint.strokeWidth = 9f
                }
                mapView.overlays.add(line)
            }

            val originMarker = Marker(mapView).apply {
                position = origin
                title = "Tambak Tamafarm (Asal)"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            mapView.overlays.add(originMarker)

            val destMarker = Marker(mapView).apply {
                position = destination
                title = "Titik Pengiriman Pembeli"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            mapView.overlays.add(destMarker)

            if (interactivePicker) {
                val tapOverlay = MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                        onPickDestination(p)
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint): Boolean = false
                })
                mapView.overlays.add(tapOverlay)
            }
            mapView.controller.animateTo(destination)
            mapView.invalidate()
        },
        modifier = modifier
    )
}

@Composable
fun CheckoutScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onBack: () -> Unit,
    onOrderCreated: (String) -> Unit
) {
    var nama by remember(ui.buyerProfile, ui.userName) {
        mutableStateOf(ui.buyerProfile?.nama ?: ui.userName)
    }
    var noHp by remember(ui.buyerProfile) {
        mutableStateOf(ui.buyerProfile?.noHp ?: "081234567890")
    }
    var alamat by remember(ui.buyerProfile) {
        mutableStateOf(ui.buyerProfile?.alamat?.takeIf { it != "-" } ?: "Jl. Mayor Bismo No. 27, Kediri")
    }
    var tipePembeli by remember(ui.buyerProfile) {
        mutableStateOf(ui.buyerProfile?.tipePembeli ?: "perorangan")
    }
    var catatan by remember { mutableStateOf("") }
    var osmSearch by remember { mutableStateOf("") }
    var showAddressDialog by remember { mutableStateOf(false) }

    val selectedItems = ui.cartItems.filter { it.idProduk !in ui.unselectedCartIds }
    val subtotal = selectedItems.sumOf { (it.harga * it.jumlah).toLong() }
    val ongkir = ui.selectedQuote?.cost ?: 0L

    LaunchedEffect(Unit) {
        vm.fetchOsrmRoute(ui.osmRoute.origin, ui.osmRoute.destination)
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
                Text("Checkout", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TankTeal)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Kartu Alamat Pengiriman Ringkas (ala Shopee/Tokopedia)
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = ShellRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Alamat Pengiriman", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 14.sp)
                        }
                        Text(
                            "Ubah",
                            color = ShellRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { showAddressDialog = true }
                        )
                    }
                    Text("$nama • $noHp", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TankTeal)
                    Text(alamat, fontSize = 12.sp, color = SlateMuted)
                    Text(
                        text = String.format("Pin Peta: %.5f, %.5f", ui.osmRoute.destination.latitude, ui.osmRoute.destination.longitude),
                        fontSize = 11.sp,
                        color = KelpGreen
                    )
                }
            }

            // 2. Peta Lokasi & Rute OpenStreetMaps
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Titik Antar & Rute Pengiriman (OpenStreetMaps)", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 13.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = osmSearch,
                            onValueChange = { osmSearch = it },
                            placeholder = { Text("Cari daerah / jalan di peta...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { vm.searchOsmPlace(osmSearch) { found -> alamat = found } },
                            colors = ButtonDefaults.buttonColors(containerColor = KelpGreen)
                        ) { Text("Cari", fontSize = 12.sp) }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp))) {
                        OsmInteractiveMap(
                            origin = ui.osmRoute.origin,
                            destination = ui.osmRoute.destination,
                            routePoints = ui.osmRoute.routePoints,
                            interactivePicker = true,
                            onPickDestination = { gp -> vm.setDestinationPoint(gp) },
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = TankTeal.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
                        ) {
                            Text(
                                text = String.format(
                                    "Jarak %.1f km • Est. %d mnt (Tap peta geser pin)",
                                    ui.osmRoute.distanceKm,
                                    ui.osmRoute.durationMinutes
                                ),
                                color = PureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 3. Daftar Barang yang Dibeli (dengan thumbnail)
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Produk Dipesan (${selectedItems.size})", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 14.sp)
                    selectedItems.forEach { item ->
                        val thumb = remember(item.gambarUrl, ui.baseUrl) {
                            val raw = item.gambarUrl.orEmpty()
                            when {
                                raw.startsWith("http") -> raw
                                raw.isNotBlank() -> "${ui.baseUrl.trimEnd('/')}/${raw.trimStart('/')}"
                                else -> null
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MistBorder)
                            ) {
                                if (thumb != null) {
                                    AsyncImage(model = thumb, contentDescription = item.namaProduk, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.SetMeal, contentDescription = null, tint = KelpGreen, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.namaProduk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TankTeal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${item.jumlah.toInt()} ${item.satuan} x ${formatRupiah(item.harga)}", fontSize = 11.sp, color = SlateMuted)
                            }
                            Text(formatRupiah((item.harga * item.jumlah).toLong()), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TankTeal)
                        }
                    }
                }
            }

            // 4. Tipe Pembeli & Catatan
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Opsi Pesanan & Catatan", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("perorangan", "restoran", "luar_negeri").forEach { tipe ->
                            FilterChip(
                                selected = tipePembeli == tipe,
                                onClick = { tipePembeli = tipe },
                                label = { Text(tipe.replace('_', ' '), fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = catatan,
                        onValueChange = { catatan = it },
                        placeholder = { Text("Tulis catatan untuk penjual (opsional)...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 5. Rincian Pembayaran
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rincian Pembayaran", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 14.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subtotal Produk", fontSize = 13.sp, color = SlateMuted)
                        Text(formatRupiah(subtotal), fontSize = 13.sp, color = TankTeal)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estimasi Ongkir", fontSize = 13.sp, color = SlateMuted)
                        Text(if (ongkir > 0) formatRupiah(ongkir) else "Ditentukan di Penawaran", fontSize = 12.sp, color = KelpGreen)
                    }
                    HorizontalDivider(color = MistBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Tagihan", fontWeight = FontWeight.Bold, color = TankTeal)
                        Text(formatRupiah(subtotal + ongkir), fontWeight = FontWeight.ExtraBold, color = ShellRed, fontSize = 16.sp)
                    }
                }
            }
        }

        // Sticky Bottom Bar Checkout
        Surface(color = PureWhite, shadowElevation = 8.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Total Pembayaran", fontSize = 11.sp, color = SlateMuted)
                    Text(formatRupiah(subtotal + ongkir), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = ShellRed)
                }
                Button(
                    onClick = { vm.submitOrder(nama, noHp, alamat, tipePembeli, catatan, onOrderCreated) },
                    enabled = !ui.isLoading && selectedItems.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Buat Pesanan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAddressDialog) {
        AlertDialog(
            onDismissRequest = { showAddressDialog = false },
            title = { Text("Ubah Alamat Pengiriman") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Penerima") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = noHp, onValueChange = { noHp = it }, label = { Text("No. HP / WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat Lengkap") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { showAddressDialog = false }) { Text("Simpan") }
            }
        )
    }
}
