package iffan.budhi.uas_pml.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import iffan.budhi.uas_pml.ui.MainUiState
import iffan.budhi.uas_pml.ui.TamafarmViewModel
import iffan.budhi.uas_pml.ui.theme.*
import iffan.budhi.uas_pml.utils.formatRupiah
import iffan.budhi.uas_pml.utils.resolveImageUrl
import kotlinx.coroutines.delay

private const val AI_PREFIX = "[Asisten AI] "

@Composable
fun ConsultScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onOpenCameraScan: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isAdminMode = ui.consultMode == "admin"

    LaunchedEffect(ui.isLoggedIn) {
        vm.ensureConsultSession()
    }

    LaunchedEffect(ui.consultCustomerId) {
        while (true) {
            delay(2500)
            vm.refreshConsultMessages()
        }
    }

    LaunchedEffect(ui.consultMessages.size, ui.isAiTyping) {
        if (ui.consultMessages.isNotEmpty()) {
            listState.animateScrollToItem(ui.consultMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        Surface(color = PureWhite, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isAdminMode) ShellRed else TankTeal),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isAdminMode) Icons.Default.SupportAgent else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAdminMode) "Admin Tamafarm" else "Asisten Tamafarm AI",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TankTeal
                    )
                    Text(
                        text = if (isAdminMode) "Terhubung ke Admin • Sinkron dengan Web"
                        else "Online • Cek stok real-time & konsultasi",
                        fontSize = 11.sp,
                        color = KelpGreen
                    )
                }
                if (isAdminMode) {
                    OutlinedButton(
                        onClick = { vm.sendConsultMessage("chat ai") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Kembali ke AI", fontSize = 11.sp, color = TankTeal)
                    }
                } else {
                    Surface(color = MistBorder, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = "AI Aktif",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TankTeal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        ui.lastScanResult?.let { scan ->
            Surface(
                color = MistBorder,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = KelpGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Hasil Scan TFLite: ${scan.label} (${(scan.confidence * 100).toInt()}%)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TankTeal
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (ui.consultMessages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(color = KelpGreen, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "Asisten AI",
                                    color = PureWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Halo! Saya Asisten Tamafarm AI. Tanyakan stok produk lobster yang tersedia, harga, MOQ, pengiriman, atau paket kemitraan. Jika ingin berbicara langsung dengan admin kami, ketik \"chat admin\".",
                                fontSize = 13.sp,
                                color = TankTeal
                            )
                        }
                    }
                }
            }

            items(ui.consultMessages, key = { "${it.idKonsultasi}_${it.isiPesan.hashCode()}" }) { msg ->
                val isBuyer = msg.pengirim == "pelanggan"
                val isAi = msg.isAi || msg.isiPesan.startsWith(AI_PREFIX)
                val cleanText = if (msg.isiPesan.startsWith(AI_PREFIX)) {
                    msg.isiPesan.removePrefix(AI_PREFIX)
                } else {
                    msg.isiPesan
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isBuyer) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isBuyer) 16.dp else 4.dp,
                            bottomEnd = if (isBuyer) 4.dp else 16.dp
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isBuyer) TankTeal else PureWhite
                        ),
                        modifier = Modifier.widthIn(max = 300.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!isBuyer) {
                                Surface(
                                    color = if (isAi) KelpGreen else ShellRed,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isAi) "Asisten AI" else "Admin Tamafarm",
                                        color = PureWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (!msg.namaProduk.isNullOrBlank()) {
                                Text(
                                    text = "Produk: ${msg.namaProduk}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isBuyer) MistBorder else KelpGreen
                                )
                            }
                            Text(
                                text = cleanText,
                                fontSize = 13.sp,
                                color = if (isBuyer) PureWhite else TankTeal
                            )
                        }
                    }
                }
            }

            if (ui.isAiTyping) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = KelpGreen)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Asisten AI sedang memeriksa stok & mengetik...",
                                fontSize = 12.sp,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val prompts = listOf(
                "Stok yang ready apa saja?",
                "Syarat paket kemitraan",
                "Cara kirim lobster hidup?",
                "chat admin"
            )
            items(prompts) { suggestion ->
                AssistChip(
                    onClick = { vm.sendConsultMessage(suggestion) },
                    label = {
                        Text(
                            suggestion,
                            fontSize = 11.sp,
                            fontWeight = if (suggestion == "chat admin") FontWeight.Bold else FontWeight.Normal,
                            color = if (suggestion == "chat admin") ShellRed else TankTeal
                        )
                    }
                )
            }
        }

        ui.consultProduct?.let { prod ->
            val prodImg = remember(prod.gambarUrl, ui.baseUrl) {
                resolveImageUrl(prod.gambarUrl, ui.baseUrl)
            }
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MistBorder)
                    ) {
                        if (prodImg != null) {
                            AsyncImage(
                                model = prodImg,
                                contentDescription = prod.namaProduk,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.SetMeal, contentDescription = null, tint = KelpGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Produk yang ditanyakan", fontSize = 10.sp, color = SlateMuted)
                        Text(prod.namaProduk, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TankTeal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${formatRupiah(prod.harga)} / ${prod.satuan}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ShellRed)
                    }
                    TextButton(onClick = { vm.setConsultProduct(null) }) {
                        Text("Lepas", fontSize = 11.sp, color = ShellRed)
                    }
                }
            }
        }

        Surface(color = PureWhite, shadowElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenCameraScan) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Scan Kamera", tint = KelpGreen)
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            if (isAdminMode) "Tulis pesan ke Admin (atau ketik 'chat ai')..."
                            else "Tanya stok/budidaya, atau ketik 'chat admin'...",
                            fontSize = 12.sp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        vm.sendConsultMessage(inputText)
                        inputText = ""
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim", tint = ShellRed)
                }
            }
        }
    }
}

@Composable
fun ProfileAccountScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onOpenAuth: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenConsult: () -> Unit,
    onOpenWebPortal: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
            .verticalScroll(rememberScrollState())
    ) {
        // Header Akun Marketplace
        Surface(color = TankTeal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ShellRed),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = (ui.userName.firstOrNull() ?: 'T').uppercase()
                    Text(initial, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = PureWhite)
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (ui.isLoggedIn) {
                        Text(ui.userName, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = PureWhite)
                        Text("@${ui.username} • Pelanggan Tamafarm", fontSize = 12.sp, color = MistBorder)
                    } else {
                        Text("Selamat Datang di Tamafarm", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = PureWhite)
                        Text("Masuk untuk kelola pesanan & profil", fontSize = 12.sp, color = MistBorder)
                    }
                }
                if (!ui.isLoggedIn) {
                    Button(
                        onClick = onOpenAuth,
                        colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Masuk", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Menu Utama Pembeli
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column {
                    if (ui.isLoggedIn) {
                        AccountMenuRow(
                            icon = Icons.Default.Person,
                            title = "Edit Profil & Alamat",
                            subtitle = ui.buyerProfile?.alamat?.takeIf { it != "-" } ?: "Atur nama, nomor HP & alamat kirim",
                            onClick = onOpenEditProfile
                        )
                        HorizontalDivider(color = FoamBg)
                    }
                    AccountMenuRow(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "Pesanan Saya",
                        subtitle = "Pantau penawaran, pembayaran & pengiriman",
                        onClick = onOpenOrders
                    )
                    HorizontalDivider(color = FoamBg)
                    AccountMenuRow(
                        icon = Icons.Default.SupportAgent,
                        title = "Pusat Bantuan & Konsultasi",
                        subtitle = "Tanya Asisten AI atau Admin Tamafarm",
                        onClick = onOpenConsult
                    )
                    HorizontalDivider(color = FoamBg)
                    AccountMenuRow(
                        icon = Icons.Default.Language,
                        title = "Portal Web Tamafarm",
                        subtitle = "Buka versi web resmi Tamafarm",
                        onClick = onOpenWebPortal
                    )
                }
            }

            Text("Pengaturan Lanjutan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateMuted, modifier = Modifier.padding(start = 4.dp))

            // Sub-menu terpisah untuk Diagnostik & Keamanan Sistem (UAS)
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column {
                    AccountMenuRow(
                        icon = Icons.Default.Security,
                        title = "Pengaturan & Keamanan Sistem",
                        subtitle = "Server URL, Firebase, Enkripsi AES & Coroutine CRUD",
                        onClick = onOpenDiagnostics
                    )
                    if (ui.isLoggedIn) {
                        HorizontalDivider(color = FoamBg)
                        AccountMenuRow(
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            title = "Keluar dari Akun",
                            subtitle = "Akhiri sesi login perangkat ini",
                            tint = ShellRed,
                            onClick = { vm.logout() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: androidx.compose.ui.graphics.Color = TankTeal,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tint)
            Text(subtitle, fontSize = 11.sp, color = SlateMuted, maxLines = 1)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SlateMuted)
    }
}

@Composable
fun EditProfileScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onBack: () -> Unit
) {
    var nama by remember(ui.buyerProfile, ui.userName) {
        mutableStateOf(ui.buyerProfile?.nama ?: ui.userName)
    }
    var noHp by remember(ui.buyerProfile) { mutableStateOf(ui.buyerProfile?.noHp ?: "") }
    var alamat by remember(ui.buyerProfile) { mutableStateOf(ui.buyerProfile?.alamat ?: "") }
    var tipePembeli by remember(ui.buyerProfile) { mutableStateOf(ui.buyerProfile?.tipePembeli ?: "perorangan") }

    Column(modifier = Modifier.fillMaxSize().background(FoamBg)) {
        Surface(color = PureWhite, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TankTeal)
                }
                Text("Edit Profil & Alamat", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TankTeal)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = noHp, onValueChange = { noHp = it }, label = { Text("No. HP / WhatsApp") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat Pengiriman") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                    Text("Tipe Pembeli", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TankTeal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("perorangan", "restoran", "luar_negeri").forEach { tipe ->
                            FilterChip(
                                selected = tipePembeli == tipe,
                                onClick = { tipePembeli = tipe },
                                label = { Text(tipe.replace('_', ' '), fontSize = 11.sp) }
                            )
                        }
                    }
                    Button(
                        onClick = { vm.updateProfile(nama, noHp, alamat, tipePembeli) },
                        enabled = !ui.isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = ShellRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Simpan Perubahan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SystemDiagnosticsScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onBack: () -> Unit
) {
    var urlInput by remember(ui.baseUrl) { mutableStateOf(ui.baseUrl) }
    var txNote by remember { mutableStateOf("Batch uji Coroutine + AES") }

    Column(modifier = Modifier.fillMaxSize().background(FoamBg)) {
        Surface(color = PureWhite, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TankTeal)
                }
                Text("Pengaturan & Keamanan Sistem", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TankTeal)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Pengaturan Server URL
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Koneksi Server Backend", fontWeight = FontWeight.Bold, color = TankTeal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { urlInput = "http://10.0.2.2:8088/" }, label = { Text("Emulator") })
                        AssistChip(onClick = { urlInput = "http://localhost:8088/" }, label = { Text("USB adb reverse") })
                    }
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Base URL Server") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { vm.updateServerUrl(urlInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = TankTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Simpan Server URL") }
                }
            }

            // 2. Status Firebase Auth & Firestore
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Integrasi Firebase", fontWeight = FontWeight.Bold, color = TankTeal)
                    Text("Firebase Auth UID: ${ui.firebaseUid.ifBlank { "Belum login" }}", fontSize = 12.sp, color = KelpGreen)
                    Text("Firestore Listener: ${ui.firestoreSnapshots.size} dokumen pesanan terpantau", fontSize = 12.sp, color = SlateMuted)
                }
            }

            // 3. Inspektor Enkripsi AES Master
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Enkripsi AES-256-GCM (Data Master)", fontWeight = FontWeight.Bold, color = TankTeal)
                    val enc = ui.encryptedMaster
                    if (enc != null) {
                        Text("Plaintext HP: ${enc.noHpPlain}", fontSize = 12.sp, color = KelpGreen)
                        Text("Ciphertext HP: ${enc.noHpCipher}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = SlateMuted)
                        Text("Ciphertext Alamat: ${enc.alamatCipher}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = SlateMuted)
                    } else {
                        Text("Login & simpan profil untuk melihat hasil enkripsi AES data master.", fontSize = 12.sp, color = SlateMuted)
                    }
                }
            }

            // 4. Threads - Coroutine CRUD & Transaksi AES
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Threads – Coroutine CRUD & Transaksi AES", fontWeight = FontWeight.Bold, color = TankTeal)
                    Text(
                        "Menjalankan Insert -> Update -> Select SQLite di Dispatchers.IO dengan payload AES & sinkron ke /api/pembeli/thread-transactions.",
                        fontSize = 12.sp,
                        color = SlateMuted
                    )
                    OutlinedTextField(
                        value = txNote,
                        onValueChange = { txNote = it },
                        label = { Text("Catatan Transaksi (AES)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = { vm.runCoroutineCrudBenchmark(ui.products.firstOrNull(), 2, txNote) },
                        colors = ButtonDefaults.buttonColors(containerColor = KelpGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Jalankan Coroutine CRUD + Sync Server") }

                    ui.lastBenchmarkSummary?.let { summary ->
                        Text(summary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TankTeal)
                    }

                    ui.localTransactions.take(5).forEach { tx ->
                        Card(colors = CardDefaults.cardColors(containerColor = FoamBg)) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${tx.namaProdukPlain} (${tx.jumlah}x)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TankTeal)
                                    IconButton(onClick = { vm.deleteLocalTransaction(tx.idTran) }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = ShellRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text("Total: ${formatRupiah(tx.total)} • Mode: ${tx.mode} • Sync: ${if (tx.synced) "Ya" else "Lokal"}", fontSize = 11.sp, color = SlateMuted)
                                Text("Dekripsi: ${tx.catatanPlain}", fontSize = 11.sp, color = KelpGreen)
                                Text("AES Cipher: ${tx.catatanCipher.take(44)}...", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = SlateMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
