package iffan.budhi.uas_pml.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import iffan.budhi.uas_pml.data.remote.dto.ProdukDto
import iffan.budhi.uas_pml.ui.MainUiState
import iffan.budhi.uas_pml.ui.TamafarmViewModel
import iffan.budhi.uas_pml.ui.theme.*
import iffan.budhi.uas_pml.utils.formatRupiah

@Composable
fun HomeCatalogScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onOpenCart: () -> Unit,
    onOpenScanAi: () -> Unit,
    onOpenWebPortal: () -> Unit,
    onOpenAuth: () -> Unit
) {
    var selectedProduct by remember { mutableStateOf<ProdukDto?>(null) }
    var showServerDialog by remember { mutableStateOf(false) }

    val filteredProducts = remember(ui.products, ui.selectedCategoryId, ui.searchQuery) {
        ui.products.filter { prod ->
            val catOk = ui.selectedCategoryId == null || prod.idKategori == ui.selectedCategoryId
            val q = ui.searchQuery.trim()
            val queryOk = q.isEmpty() ||
                prod.namaProduk.contains(q, ignoreCase = true) ||
                (prod.deskripsi?.contains(q, ignoreCase = true) == true)
            catOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tamafarm",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TankTeal
                )
                Text(
                    text = if (ui.isLoggedIn) "Halo, ${ui.userName}" else "Lobster Segar & Kemitraan",
                    fontSize = 12.sp,
                    color = SlateMuted
                )
            }
            IconButton(onClick = onOpenWebPortal) {
                Icon(Icons.Default.Language, contentDescription = "Web Portal", tint = TankTeal)
            }
            IconButton(onClick = { showServerDialog = true }) {
                Icon(Icons.Default.Settings, contentDescription = "Server URL", tint = TankTeal)
            }
            BadgedBox(
                badge = {
                    val count = ui.cartItems.size
                    if (count > 0) {
                        Badge(containerColor = ShellRed, contentColor = PureWhite) {
                            Text("$count")
                        }
                    }
                }
            ) {
                IconButton(onClick = onOpenCart) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = "Keranjang", tint = TankTeal)
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = ui.searchQuery,
            onValueChange = vm::setSearchQuery,
            placeholder = { Text("Cari lobster segar atau paket kemitraan...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SlateMuted) },
            trailingIcon = {
                if (ui.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { vm.setSearchQuery("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Hapus")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PureWhite,
                unfocusedContainerColor = PureWhite,
                focusedBorderColor = KelpGreen,
                unfocusedBorderColor = MistBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(12.dp))

        // Featured Banner: Cek Kualitas Lobster AI (CameraX + TFLite)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = TankTeal),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cek Kualitas Lobster AI",
                        color = PureWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Deteksi kesegaran lobster offline via CameraX + TensorFlow Lite",
                        color = MistBorder,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onOpenScanAi,
                    colors = ButtonDefaults.buttonColors(containerColor = ShellRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan Foto", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Category Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = ui.selectedCategoryId == null,
                    onClick = { vm.selectCategory(null) },
                    label = { Text("Semua") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TankTeal,
                        selectedLabelColor = PureWhite
                    )
                )
            }
            items(ui.categories) { cat ->
                FilterChip(
                    selected = ui.selectedCategoryId == cat.idKategori,
                    onClick = { vm.selectCategory(cat.idKategori) },
                    label = { Text(cat.namaKategori) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TankTeal,
                        selectedLabelColor = PureWhite
                    )
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (!ui.isLoggedIn) {
            Surface(
                color = SandTint,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { onOpenAuth() }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = TankTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Masuk / Daftar akun pelanggan untuk checkout & lacak pesanan.",
                        fontSize = 12.sp,
                        color = TankTeal,
                        modifier = Modifier.weight(1f)
                    )
                    Text("Masuk", fontWeight = FontWeight.Bold, color = ShellRed, fontSize = 12.sp)
                }
            }
        }

        // Product Grid
        if (filteredProducts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Belum ada produk tampil.", color = SlateMuted)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { vm.loadCatalog() }) {
                        Text("Muat Ulang Katalog")
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredProducts, key = { it.idProduk }) { prod ->
                    ProductGridCard(
                        product = prod,
                        baseUrl = ui.baseUrl,
                        onClick = { selectedProduct = prod },
                        onAdd = { vm.addToCart(prod, 1.0) }
                    )
                }
            }
        }
    }

    // Product Detail Dialog
    selectedProduct?.let { prod ->
        AlertDialog(
            onDismissRequest = { selectedProduct = null },
            containerColor = PureWhite,
            title = { Text(prod.namaProduk, fontWeight = FontWeight.Bold, color = TankTeal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${formatRupiah(prod.harga)} / ${prod.satuan}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShellRed
                    )
                    if (!prod.ukuran.isNullOrBlank()) {
                        Text("Ukuran: ${prod.ukuran}", fontSize = 13.sp, color = TankTeal)
                    }
                    Text("Stok tersedia: ${prod.stok} ${prod.satuan}", fontSize = 13.sp, color = KelpGreen)
                    if (prod.satuan == "kg") {
                        Text(
                            "MOQ Restoran: ${prod.moqRestoran ?: 1} kg | Ekspor: ${prod.moqLuarNegeri ?: 1} kg",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                    if (!prod.deskripsi.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(prod.deskripsi, fontSize = 13.sp, color = SlateMuted)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.addToCart(prod, 1.0)
                        selectedProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShellRed)
                ) {
                    Text("+ Keranjang")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProduct = null }) {
                    Text("Tutup")
                }
            }
        )
    }

    // Server URL Dialog (untuk demo Emulator vs HP Fisik)
    if (showServerDialog) {
        var urlInput by remember { mutableStateOf(ui.baseUrl) }
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = { Text("Alamat Server Backend") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih preset sesuai perangkat demo:", fontSize = 12.sp, color = SlateMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { urlInput = "http://10.0.2.2:8088/" },
                            label = { Text("Emulator") }
                        )
                        AssistChip(
                            onClick = { urlInput = "http://localhost:8088/" },
                            label = { Text("USB adb reverse") }
                        )
                    }
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateServerUrl(urlInput)
                    showServerDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ProductGridCard(
    product: ProdukDto,
    baseUrl: String,
    onClick: () -> Unit,
    onAdd: () -> Unit
) {
    val resolvedImg = remember(product.gambarUrl, baseUrl) {
        val raw = product.gambarUrl.orEmpty()
        when {
            raw.startsWith("http") -> raw
            raw.isNotBlank() -> "${baseUrl.trimEnd('/')}/${raw.trimStart('/')}"
            else -> null
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .background(MistBorder)
            ) {
                if (resolvedImg != null) {
                    AsyncImage(
                        model = resolvedImg,
                        contentDescription = product.namaProduk,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.SetMeal, contentDescription = null, tint = KelpGreen, modifier = Modifier.size(40.dp))
                    }
                }
                if (product.isBestSeller) {
                    Surface(
                        color = ShellRed,
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "Terlaris",
                            color = PureWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.namaProduk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TankTeal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Stok: ${product.stok.toInt()} ${product.satuan}",
                    fontSize = 11.sp,
                    color = SlateMuted
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = formatRupiah(product.harga),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TankTeal
                        )
                        Text("/ ${product.satuan}", fontSize = 10.sp, color = SlateMuted)
                    }
                    Surface(
                        color = ShellRed,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { onAdd() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah", tint = PureWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onDone: () -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var nama by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var noHp by remember { mutableStateOf("") }

    LaunchedEffect(ui.isLoggedIn) {
        if (ui.isLoggedIn) onDone()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
            .padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Tamafarm Mobile", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TankTeal)
        Text("Masuk dengan akun pelanggan untuk Firebase & transaksi", fontSize = 13.sp, color = SlateMuted)
        Spacer(Modifier.height(18.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !isRegister,
                onClick = { isRegister = false },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) { Text("Masuk") }
            SegmentedButton(
                selected = isRegister,
                onClick = { isRegister = true },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) { Text("Daftar") }
        }

        Spacer(Modifier.height(16.dp))

        if (isRegister) {
            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                label = { Text("Nama Lengkap") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = noHp,
                onValueChange = { noHp = it },
                label = { Text("No. HP / WhatsApp") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                if (isRegister) vm.register(nama, username, password, noHp)
                else vm.login(username, password)
            },
            enabled = !ui.isLoading,
            colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(if (isRegister) "Daftar & Hubungkan Firebase" else "Masuk Sekarang", fontWeight = FontWeight.Bold)
        }
    }
}
