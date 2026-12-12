package iffan.budhi.uas_pml.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import iffan.budhi.uas_pml.utils.resolveImageUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCatalogScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    isCatalogTab: Boolean,
    onOpenCart: () -> Unit,
    onOpenScanAi: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onOpenCatalogAll: () -> Unit,
    onOpenConsult: () -> Unit,
    onOpenAuth: () -> Unit
) {
    var sortMode by remember { mutableStateOf("default") }

    val filteredProducts = remember(ui.products, ui.selectedCategoryId, ui.searchQuery, sortMode) {
        val base = ui.products.filter { prod ->
            val catOk = ui.selectedCategoryId == null || prod.idKategori == ui.selectedCategoryId
            val q = ui.searchQuery.trim()
            val queryOk = q.isEmpty() ||
                prod.namaProduk.contains(q, ignoreCase = true) ||
                (prod.deskripsi?.contains(q, ignoreCase = true) == true) ||
                (prod.ukuran?.contains(q, ignoreCase = true) == true)
            catOk && queryOk
        }
        when (sortMode) {
            "cheapest" -> base.sortedBy { it.harga }
            "bestseller" -> base.sortedByDescending { it.isBestSeller }
            "ready" -> base.sortedByDescending { it.stok }
            else -> base
        }
    }

    val bestSellers = remember(ui.products) {
        ui.products.filter { it.isBestSeller }.ifEmpty { ui.products.take(4) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        // Marketplace Top Header: Search Bar (dengan ikon Scan Kamera) + Chat + Keranjang
        Surface(color = TankTeal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        androidx.compose.foundation.text.BasicTextField(
                            value = ui.searchQuery,
                            onValueChange = vm::setSearchQuery,
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(color = TankTeal, fontSize = 13.sp),
                            decorationBox = { inner ->
                                if (ui.searchQuery.isEmpty()) {
                                    Text("Cari lobster segar / kemitraan...", color = SlateMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                inner()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (ui.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { vm.setSearchQuery("") }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus", tint = SlateMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = onOpenScanAi, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = "Scan AI", tint = KelpGreen, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onOpenConsult) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Chat", tint = PureWhite)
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
                        Icon(Icons.Default.ShoppingCart, contentDescription = "Keranjang", tint = PureWhite)
                    }
                }
            }
        }

        if (filteredProducts.isEmpty() && ui.products.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = KelpGreen, modifier = Modifier.size(44.dp))
                    Text("Belum ada produk tampil.", color = SlateMuted)
                    OutlinedButton(onClick = { vm.loadCatalog() }) {
                        Text("Muat Ulang Katalog")
                    }
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = ui.isRefreshingCatalog,
                onRefresh = { vm.loadCatalog(showRefreshing = true) },
                modifier = Modifier.fillMaxSize()
            ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (!isCatalogTab) {
                    // Banner Sambutan Marketplace + Quick Action Scan AI
                    item(span = { GridItemSpan(2) }) {
                        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!ui.isLoggedIn) {
                                Surface(
                                    color = SandTint,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .clickable { onOpenAuth() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = TankTeal, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Masuk untuk checkout & lacak pesanan.",
                                            fontSize = 12.sp,
                                            color = TankTeal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("Masuk >", fontWeight = FontWeight.Bold, color = ShellRed, fontSize = 12.sp)
                                    }
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = TankTeal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(color = ShellRed, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                "TAMAFARM SEGAR",
                                                color = PureWhite,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Panen Lobster Langsung dari Tambak",
                                            color = PureWhite,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Cek kesegaran lobster dengan Kamera AI sebelum pesan.",
                                            color = MistBorder,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    FilledTonalButton(
                                        onClick = onOpenScanAi,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = PureWhite,
                                            contentColor = TankTeal
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Scan AI", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Carousel Produk Terlaris
                    if (bestSellers.isNotEmpty() && ui.searchQuery.isBlank() && ui.selectedCategoryId == null) {
                        item(span = { GridItemSpan(2) }) {
                            Column(modifier = Modifier.padding(top = 4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Produk Terlaris", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TankTeal)
                                    Text(
                                        "Lihat Semua >",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ShellRed,
                                        modifier = Modifier.clickable { onOpenCatalogAll() }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(bestSellers, key = { "best_${it.idProduk}" }) { prod ->
                                        Box(modifier = Modifier.width(156.dp)) {
                                            ProductGridCard(
                                                product = prod,
                                                baseUrl = ui.baseUrl,
                                                onClick = { onOpenProduct(prod.idProduk) },
                                                onAdd = { vm.addToCart(prod, 1.0) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Filter Kategori + Sort (pada tab Katalog)
                item(span = { GridItemSpan(2) }) {
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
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

                        if (isCatalogTab) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val sorts = listOf(
                                    "default" to "Urutan Default",
                                    "cheapest" to "Termurah",
                                    "bestseller" to "Terlaris",
                                    "ready" to "Stok Terbanyak"
                                )
                                items(sorts) { (key, label) ->
                                    FilterChip(
                                        selected = sortMode == key,
                                        onClick = { sortMode = key },
                                        label = { Text(label, fontSize = 11.sp) }
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Rekomendasi untuk Anda",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TankTeal,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Grid Produk 2 Kolom
                if (filteredProducts.isEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("Produk tidak ditemukan untuk pencarian ini.", color = SlateMuted, fontSize = 13.sp)
                        }
                    }
                } else {
                    items(filteredProducts, key = { it.idProduk }) { prod ->
                        Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                            ProductGridCard(
                                product = prod,
                                baseUrl = ui.baseUrl,
                                onClick = { onOpenProduct(prod.idProduk) },
                                onAdd = { vm.addToCart(prod, 1.0) }
                            )
                        }
                    }
                }
            }
            }
        }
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
        resolveImageUrl(product.gambarUrl, baseUrl)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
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
                if (product.stok <= 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(TankTeal.copy(alpha = 0.58f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = ShellRed.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Produk Habis",
                                color = PureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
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
                if (!product.ukuran.isNullOrBlank()) {
                    Text(
                        text = product.ukuran,
                        fontSize = 10.sp,
                        color = KelpGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatRupiah(product.harga),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ShellRed
                        )
                        Text(
                            text = "Stok ${product.stok.toInt()} ${product.satuan}",
                            fontSize = 10.sp,
                            color = SlateMuted
                        )
                    }
                    Surface(
                        color = TankTeal,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(30.dp)
                            .clickable(enabled = product.stok > 0.0) { onAdd() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah", tint = PureWhite, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductDetailScreen(
    productId: Int,
    ui: MainUiState,
    vm: TamafarmViewModel,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onBuyNow: () -> Unit,
    onAskProduct: () -> Unit
) {
    val product = ui.products.find { it.idProduk == productId }
    var qty by remember(productId) { mutableIntStateOf(1) }

    if (product == null) {
        Box(modifier = Modifier.fillMaxSize().background(FoamBg), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Produk tidak ditemukan.", color = SlateMuted)
                Button(onClick = onBack) { Text("Kembali") }
            }
        }
        return
    }

    val resolvedImg = remember(product.gambarUrl, ui.baseUrl) {
        resolveImageUrl(product.gambarUrl, ui.baseUrl)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // Hero Image + Floating Top Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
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
                        Icon(Icons.Default.SetMeal, contentDescription = null, tint = KelpGreen, modifier = Modifier.size(72.dp))
                    }
                }

                if (product.stok <= 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(TankTeal.copy(alpha = 0.58f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = ShellRed.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Produk Habis",
                                color = PureWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = PureWhite.copy(alpha = 0.9f),
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp).clickable { onBack() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TankTeal)
                        }
                    }

                    BadgedBox(
                        badge = {
                            if (ui.cartItems.isNotEmpty()) {
                                Badge(containerColor = ShellRed, contentColor = PureWhite) {
                                    Text("${ui.cartItems.size}")
                                }
                            }
                        }
                    ) {
                        Surface(
                            color = PureWhite.copy(alpha = 0.9f),
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp).clickable { onOpenCart() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Keranjang", tint = TankTeal)
                            }
                        }
                    }
                }
            }

            // Harga & Nama Produk
            Surface(color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = formatRupiah(product.harga),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ShellRed
                        )
                        Text("/ ${product.satuan}", fontSize = 13.sp, color = SlateMuted)
                        Spacer(Modifier.weight(1f))
                        if (product.isBestSeller) {
                            Surface(color = SandTint, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    "Terlaris",
                                    color = TankTeal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = product.namaProduk,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TankTeal
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = FoamBg, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "Stok: ${product.stok} ${product.satuan}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (product.stok > 0) KelpGreen else ShellRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        product.kategori?.namaKategori?.let { cat ->
                            Surface(color = FoamBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    color = TankTeal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Spesifikasi & MOQ
            Surface(color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Spesifikasi Produk", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 15.sp)
                    DetailSpecRow("Satuan Penjualan", product.satuan)
                    if (!product.ukuran.isNullOrBlank()) {
                        DetailSpecRow("Ukuran / Isi", product.ukuran)
                    }
                    if (product.satuan == "kg") {
                        DetailSpecRow("MOQ Restoran", "${product.moqRestoran ?: 1} kg")
                        DetailSpecRow("MOQ Luar Negeri", "${product.moqLuarNegeri ?: 1} kg")
                    }
                    if (!product.deskripsi.isNullOrBlank()) {
                        HorizontalDivider(color = MistBorder)
                        Text("Deskripsi", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 14.sp)
                        Text(product.deskripsi, fontSize = 13.sp, color = SlateMuted, lineHeight = 19.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Kartu Tanya Produk ke Asisten AI / Admin
            Surface(
                color = PureWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        vm.setConsultProduct(product)
                        onAskProduct()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = KelpGreen)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tanya Produk Ini", fontWeight = FontWeight.Bold, color = TankTeal, fontSize = 14.sp)
                        Text("Cek stok, ongkir, atau konsultasi budidaya ke AI & Admin", fontSize = 11.sp, color = SlateMuted)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SlateMuted)
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Sticky Bottom Bar Marketplace (+ Keranjang & Beli Langsung)
        Surface(color = PureWhite, shadowElevation = 8.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FoamBg)
                        .padding(horizontal = 4.dp)
                ) {
                    IconButton(onClick = { if (qty > 1) qty-- }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Remove, contentDescription = "Kurangi", tint = TankTeal, modifier = Modifier.size(16.dp))
                    }
                    Text("$qty", fontWeight = FontWeight.Bold, color = TankTeal, modifier = Modifier.padding(horizontal = 6.dp))
                    IconButton(onClick = { qty++ }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah", tint = TankTeal, modifier = Modifier.size(16.dp))
                    }
                }

                OutlinedButton(
                    onClick = { vm.addToCart(product, qty.toDouble()) },
                    enabled = product.stok > 0.0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text("+ Keranjang", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TankTeal)
                }

                Button(
                    onClick = {
                        vm.addToCart(product, qty.toDouble(), silent = true) {
                            onBuyNow()
                        }
                    },
                    enabled = product.stok > 0.0,
                    colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text("Beli Langsung", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DetailSpecRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = SlateMuted)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TankTeal)
    }
}

@Composable
fun AuthScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onBack: () -> Unit,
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
                Text("Akun Pelanggan", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TankTeal)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
        Text("Masuk ke Tamafarm", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TankTeal)
        Text("Belanja lobster segar & pantau pesanan langsung dari tambak", fontSize = 13.sp, color = SlateMuted)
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
            Text(if (isRegister) "Daftar Sekarang" else "Masuk Sekarang", fontWeight = FontWeight.Bold)
        }
        }
    }
}
