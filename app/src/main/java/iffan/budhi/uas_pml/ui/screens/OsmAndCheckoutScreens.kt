package iffan.budhi.uas_pml.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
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
    onCheckout: () -> Unit
) {
    val subtotal = ui.cartItems.sumOf { (it.harga * it.jumlah).toLong() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = TankTeal)
            }
            Text("Keranjang (Coroutine SQLite)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TankTeal)
        }

        if (ui.cartItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Keranjang Anda masih kosong.", color = SlateMuted)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(ui.cartItems, key = { it.idProduk }) { item ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.namaProduk, fontWeight = FontWeight.Bold, color = TankTeal)
                                Text("${formatRupiah(item.harga)} / ${item.satuan}", fontSize = 12.sp, color = SlateMuted)
                            }
                            IconButton(onClick = { vm.updateCartQty(item.idProduk, item.jumlah - 1.0) }) {
                                Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Kurangi", tint = TankTeal)
                            }
                            Text("${item.jumlah.toInt()}", fontWeight = FontWeight.Bold, color = TankTeal)
                            IconButton(onClick = { vm.updateCartQty(item.idProduk, item.jumlah + 1.0) }) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = "Tambah", tint = KelpGreen)
                            }
                            IconButton(onClick = { vm.removeFromCart(item.idProduk) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = ShellRed)
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Produk", color = SlateMuted)
                        Text(formatRupiah(subtotal), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = TankTeal)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onCheckout,
                        colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Lanjut Checkout & Pilih Peta OSM", fontWeight = FontWeight.Bold)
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

            // 1. Polygon / Area jangkauan kurir langsung Tamafarm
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

            // 2. Polyline Rute OSRM
            if (routePoints.size >= 2) {
                val line = Polyline(mapView).apply {
                    setPoints(routePoints)
                    outlinePaint.color = AndroidColor.rgb(14, 47, 59)
                    outlinePaint.strokeWidth = 9f
                }
                mapView.overlays.add(line)
            }

            // 3. Marker Tambak Tamafarm
            val originMarker = Marker(mapView).apply {
                position = origin
                title = "Tambak Tamafarm (Asal)"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            mapView.overlays.add(originMarker)

            // 4. Marker Pembeli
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
    var tipePembeli by remember { mutableStateOf("perorangan") }
    var catatan by remember { mutableStateOf("") }
    var osmSearch by remember { mutableStateOf("") }

    val subtotal = ui.cartItems.sumOf { (it.harga * it.jumlah).toLong() }
    val ongkir = ui.selectedQuote?.cost ?: 0L

    LaunchedEffect(Unit) {
        vm.fetchOsrmRoute(ui.osmRoute.origin, ui.osmRoute.destination)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = TankTeal)
            }
            Text("Checkout & Lokasi Kirim", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TankTeal)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // OpenStreetMaps Card + Floating Distance/ETA Pill
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    OsmInteractiveMap(
                        origin = ui.osmRoute.origin,
                        destination = ui.osmRoute.destination,
                        routePoints = ui.osmRoute.routePoints,
                        interactivePicker = true,
                        onPickDestination = { gp -> vm.setDestinationPoint(gp) },
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = TankTeal.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = String.format(
                                "Jarak %.1f km • Estimasi %d mnt (Tap peta untuk geser pin)",
                                ui.osmRoute.distanceKm,
                                ui.osmRoute.durationMinutes
                            ),
                            color = PureWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Cari lokasi di Nominatim OSM
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = osmSearch,
                    onValueChange = { osmSearch = it },
                    placeholder = { Text("Cari daerah di OpenStreetMaps...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { vm.searchOsmPlace(osmSearch) { found -> alamat = found } },
                    colors = ButtonDefaults.buttonColors(containerColor = KelpGreen)
                ) {
                    Text("Cari")
                }
            }

            // Ringkasan Alamat & Tipe Pembeli
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Data Penerima & Pengiriman", fontWeight = FontWeight.Bold, color = TankTeal)
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Penerima") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = noHp, onValueChange = { noHp = it }, label = { Text("No. HP / WhatsApp") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat Lengkap") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                    Text(
                        text = String.format("Koordinat OSM: %.5f, %.5f", ui.osmRoute.destination.latitude, ui.osmRoute.destination.longitude),
                        fontSize = 11.sp,
                        color = KelpGreen
                    )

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
                        label = { Text("Catatan Pesanan (opsional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            // Ringkasan Biaya
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Ringkasan Pesanan (${ui.cartItems.size} item)", fontWeight = FontWeight.Bold, color = TankTeal)
                    ui.cartItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.jumlah.toInt()} ${item.satuan} ${item.namaProduk}", fontSize = 12.sp, color = SlateMuted)
                            Text(formatRupiah((item.harga * item.jumlah).toLong()), fontSize = 12.sp, color = TankTeal)
                        }
                    }
                    HorizontalDivider(color = MistBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estimasi Total", fontWeight = FontWeight.Bold, color = TankTeal)
                        Text(formatRupiah(subtotal + ongkir), fontWeight = FontWeight.ExtraBold, color = ShellRed, fontSize = 16.sp)
                    }
                }
            }

            Button(
                onClick = { vm.submitOrder(nama, noHp, alamat, tipePembeli, catatan, onOrderCreated) },
                enabled = !ui.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Buat Pesanan & Lanjut Bayar", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
