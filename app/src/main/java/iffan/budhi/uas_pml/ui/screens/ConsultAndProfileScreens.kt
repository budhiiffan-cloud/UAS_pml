package iffan.budhi.uas_pml.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import iffan.budhi.uas_pml.ui.MainUiState
import iffan.budhi.uas_pml.ui.TamafarmViewModel
import iffan.budhi.uas_pml.ui.theme.*
import iffan.budhi.uas_pml.utils.formatRupiah

@Composable
fun ConsultScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onOpenCameraScan: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Gemini AI, 1: Chat Admin
    var inputText by remember { mutableStateOf("") }

    LaunchedEffect(selectedTab, ui.isLoggedIn) {
        if (selectedTab == 1) vm.loadAdminConsultation()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Konsultasi Tamafarm", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TankTeal)
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Asisten Gemini AI", fontSize = 12.sp) }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Chat Admin", fontSize = 12.sp) }
            }
        }

        if (selectedTab == 0) {
            ui.lastScanResult?.let { scan ->
                Surface(
                    color = MistBorder,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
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
                Spacer(Modifier.height(8.dp))
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(ui.aiMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (msg.isUser) TankTeal else PureWhite
                            ),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (!msg.isUser && msg.sourceLabel != null) {
                                    Text(
                                        msg.sourceLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KelpGreen
                                    )
                                    Spacer(Modifier.height(3.dp))
                                }
                                if (msg.scanBadge != null) {
                                    Surface(color = KelpGreen, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            msg.scanBadge,
                                            color = PureWhite,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = msg.text,
                                    fontSize = 13.sp,
                                    color = if (msg.isUser) PureWhite else TankTeal
                                )
                            }
                        }
                    }
                }
            }

            // Quick Suggestion Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val prompts = listOf(
                    "Cara kirim lobster hidup?",
                    "Syarat paket kemitraan",
                    "Suhu air ideal lobster?"
                )
                items(prompts) { suggestion ->
                    AssistChip(
                        onClick = { vm.askGeminiAi(suggestion) },
                        label = { Text(suggestion, fontSize = 11.sp) }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(ui.adminMessages, key = { it.idKonsultasi }) { m ->
                    val isBuyer = m.pengirim == "pelanggan"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isBuyer) Arrangement.End else Arrangement.Start
                    ) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isBuyer) TankTeal else PureWhite),
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    if (isBuyer) "Anda" else "Admin Tamafarm",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isBuyer) MistBorder else KelpGreen
                                )
                                Text(
                                    m.isiPesan,
                                    fontSize = 13.sp,
                                    color = if (isBuyer) PureWhite else TankTeal
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Input Bar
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
                    placeholder = { Text("Tanya seputar lobster atau budidaya...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (selectedTab == 0) vm.askGeminiAi(inputText)
                        else vm.sendAdminConsultation(inputText)
                        inputText = ""
                    }
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Kirim", tint = ShellRed)
                }
            }
        }
    }
}

@Composable
fun ProfileAndSecurityScreen(
    ui: MainUiState,
    vm: TamafarmViewModel,
    onOpenAuth: () -> Unit
) {
    var nama by remember(ui.buyerProfile, ui.userName) {
        mutableStateOf(ui.buyerProfile?.nama ?: ui.userName)
    }
    var noHp by remember(ui.buyerProfile) { mutableStateOf(ui.buyerProfile?.noHp ?: "") }
    var alamat by remember(ui.buyerProfile) { mutableStateOf(ui.buyerProfile?.alamat ?: "") }
    var txNote by remember { mutableStateOf("Batch uji Coroutine + AES") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FoamBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Profil, AES & Coroutine", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TankTeal)

        // Akun & Firebase Status Card
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (ui.isLoggedIn) {
                    Text("Akun: ${ui.userName} (@${ui.username})", fontWeight = FontWeight.Bold, color = TankTeal)
                    Text(
                        "Firebase Auth UID: ${ui.firebaseUid.ifBlank { "Menunggu sesi..." }}",
                        fontSize = 12.sp,
                        color = KelpGreen
                    )
                    Text("Server API: ${ui.baseUrl}", fontSize = 11.sp, color = SlateMuted)
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(onClick = { vm.logout() }) {
                        Text("Keluar", color = ShellRed)
                    }
                } else {
                    Text("Belum masuk ke akun pelanggan.", color = SlateMuted)
                    Button(
                        onClick = onOpenAuth,
                        colors = ButtonDefaults.buttonColors(containerColor = ShellRed)
                    ) { Text("Masuk / Daftar") }
                }
            }
        }

        // Data Master Terenkripsi AES
        if (ui.isLoggedIn) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Profil Master (Enkripsi AES-256-GCM)", fontWeight = FontWeight.Bold, color = TankTeal)
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = noHp, onValueChange = { noHp = it }, label = { Text("No. HP") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                    Button(
                        onClick = { vm.updateProfile(nama, noHp, alamat, ui.buyerProfile?.tipePembeli ?: "perorangan") },
                        colors = ButtonDefaults.buttonColors(containerColor = TankTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Simpan Profil & Enkripsi AES") }

                    ui.encryptedMaster?.let { enc ->
                        HorizontalDivider(color = MistBorder)
                        Text("Bukti Ciphertext di SQLite Lokal:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelpGreen)
                        Text("no_hp_enc: ${enc.noHpCipher}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = SlateMuted)
                        Text("alamat_enc: ${enc.alamatCipher}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = SlateMuted)
                    }
                }
            }
        }

        // Coroutine CRUD + Thread Transactions
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Threads – Coroutine CRUD & Transaksi AES", fontWeight = FontWeight.Bold, color = TankTeal)
                Text(
                    "Menjalankan Insert -> Update -> Select SQLite di Dispatchers.IO dengan payload terenkripsi AES & sinkron ke /api/pembeli/thread-transactions.",
                    fontSize = 12.sp,
                    color = SlateMuted
                )
                OutlinedTextField(
                    value = txNote,
                    onValueChange = { txNote = it },
                    label = { Text("Catatan Transaksi (akan dienkripsi AES)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = { vm.runCoroutineCrudBenchmark(ui.products.firstOrNull(), 2, txNote) },
                    colors = ButtonDefaults.buttonColors(containerColor = KelpGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Jalankan Coroutine CRUD + Sync Server")
                }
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
        Spacer(Modifier.height(16.dp))
    }
}
