package iffan.budhi.uas_pml

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import iffan.budhi.uas_pml.ui.TamafarmViewModel
import iffan.budhi.uas_pml.ui.screens.*
import iffan.budhi.uas_pml.ui.theme.*
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialOrderCode = intent?.getStringExtra("order_code")

        setContent {
            TamafarmTheme {
                TamafarmRoot(initialOrderCode = initialOrderCode)
            }
        }
    }
}

@Composable
private fun TamafarmRoot(
    initialOrderCode: String?,
    vm: TamafarmViewModel = viewModel()
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        val perms = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permLauncher.launch(perms.toTypedArray())
    }

    LaunchedEffect(initialOrderCode) {
        if (!initialOrderCode.isNullOrBlank()) {
            nav.navigate("order_detail/$initialOrderCode")
        }
    }

    LaunchedEffect(ui.message, ui.error) {
        val text = ui.error ?: ui.message
        if (!text.isNullOrBlank()) {
            snackbarHostState.showSnackbar(text)
            vm.clearBanner()
        }
    }

    val tabs = listOf(
        BottomTab("home", "Beranda", Icons.Default.Home),
        BottomTab("catalog", "Katalog", Icons.Default.Storefront),
        BottomTab("orders", "Pesanan", Icons.AutoMirrored.Filled.ReceiptLong),
        BottomTab("consult", "Chat", Icons.Default.ChatBubbleOutline),
        BottomTab("profile", "Akun", Icons.Default.PersonOutline)
    )

    val navBackStackEntry by nav.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val showBottomBar = tabs.any { it.route == currentDest?.route }

    Scaffold(
        containerColor = FoamBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = PureWhite) {
                    tabs.forEach { tab ->
                        val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab.route == "home") {
                                    nav.popBackStack("home", inclusive = false)
                                } else {
                                    nav.navigate(tab.route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ShellRed,
                                selectedTextColor = TankTeal,
                                indicatorColor = MistBorder
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = nav,
                startDestination = "home",
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) {
                composable("home") {
                    HomeCatalogScreen(
                        ui = ui,
                        vm = vm,
                        isCatalogTab = false,
                        onOpenCart = { nav.navigate("cart") },
                        onOpenScanAi = { nav.navigate("scan_ai") },
                        onOpenProduct = { prodId -> nav.navigate("product_detail/$prodId") },
                        onOpenCatalogAll = { nav.navigate("catalog") },
                        onOpenConsult = { nav.navigate("consult") },
                        onOpenAuth = { nav.navigate("auth") }
                    )
                }

                composable("catalog") {
                    HomeCatalogScreen(
                        ui = ui,
                        vm = vm,
                        isCatalogTab = true,
                        onOpenCart = { nav.navigate("cart") },
                        onOpenScanAi = { nav.navigate("scan_ai") },
                        onOpenProduct = { prodId -> nav.navigate("product_detail/$prodId") },
                        onOpenCatalogAll = {},
                        onOpenConsult = { nav.navigate("consult") },
                        onOpenAuth = { nav.navigate("auth") }
                    )
                }

                composable(
                    route = "product_detail/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) { backStack ->
                    val prodId = backStack.arguments?.getInt("id") ?: 0
                    ProductDetailScreen(
                        productId = prodId,
                        ui = ui,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onOpenCart = { nav.navigate("cart") },
                        onBuyNow = {
                            if (ui.isLoggedIn) nav.navigate("checkout")
                            else nav.navigate("auth")
                        },
                        onAskProduct = { nav.navigate("consult") }
                    )
                }

                composable("auth") {
                    AuthScreen(ui = ui, vm = vm, onBack = { nav.popBackStack() }, onDone = { nav.popBackStack() })
                }

                composable("cart") {
                    CartScreen(
                        ui = ui,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onBrowseProducts = {
                            nav.navigate("catalog") {
                                popUpTo("home")
                            }
                        },
                        onCheckout = {
                            if (ui.isLoggedIn) nav.navigate("checkout")
                            else nav.navigate("auth")
                        }
                    )
                }

                composable("checkout") {
                    CheckoutScreen(
                        ui = ui,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onOrderCreated = { code ->
                            nav.navigate("order_detail/$code") {
                                popUpTo("home")
                            }
                        }
                    )
                }

                composable("orders") {
                    OrdersScreen(
                        ui = ui,
                        vm = vm,
                        onOpenDetail = { code -> nav.navigate("order_detail/$code") },
                        onOpenAuth = { nav.navigate("auth") }
                    )
                }

                composable(
                    route = "order_detail/{code}",
                    arguments = listOf(navArgument("code") { type = NavType.StringType })
                ) { backStack ->
                    val code = backStack.arguments?.getString("code").orEmpty()
                    OrderDetailScreen(
                        code = code,
                        ui = ui,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onOpenWebView = { url, title ->
                            val eUrl = URLEncoder.encode(url, StandardCharsets.UTF_8.name())
                            val eTitle = URLEncoder.encode(title, StandardCharsets.UTF_8.name())
                            nav.navigate("webview?url=$eUrl&title=$eTitle")
                        },
                        onCaptureProof = { oCode, oId, jenis ->
                            nav.navigate("proof_capture/$oCode/$oId/$jenis")
                        },
                        onOpenScanAi = { nav.navigate("scan_ai") }
                    )
                }

                composable("scan_ai") {
                    CameraXScreen(
                        mode = CameraMode.TFLITE_SCAN,
                        ui = ui,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onQrDetected = {},
                        onOpenConsultWithScan = {
                            vm.askAiAboutLastScan()
                            nav.navigate("consult") {
                                popUpTo("home") { saveState = false }
                                launchSingleTop = true
                            }
                        },
                        onProofUploaded = {}
                    )
                }

                composable("qr_scanner") {
                    CameraXScreen(
                        mode = CameraMode.QR_ORDER,
                        ui = ui,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onQrDetected = { code ->
                            nav.navigate("order_detail/$code") {
                                popUpTo("orders")
                            }
                        },
                        onOpenConsultWithScan = {},
                        onProofUploaded = {}
                    )
                }

                composable(
                    route = "proof_capture/{code}/{orderId}/{jenis}",
                    arguments = listOf(
                        navArgument("code") { type = NavType.StringType },
                        navArgument("orderId") { type = NavType.IntType },
                        navArgument("jenis") { type = NavType.StringType }
                    )
                ) { backStack ->
                    val code = backStack.arguments?.getString("code").orEmpty()
                    val orderId = backStack.arguments?.getInt("orderId") ?: 0
                    val jenis = backStack.arguments?.getString("jenis") ?: "pelunasan"
                    CameraXScreen(
                        mode = CameraMode.PROOF_CAPTURE,
                        ui = ui,
                        vm = vm,
                        proofOrderCode = code,
                        proofOrderId = orderId,
                        proofJenis = jenis,
                        onBack = { nav.popBackStack() },
                        onQrDetected = {},
                        onOpenConsultWithScan = {},
                        onProofUploaded = { nav.popBackStack() }
                    )
                }

                composable("consult") {
                    ConsultScreen(
                        ui = ui,
                        vm = vm,
                        onOpenCameraScan = { nav.navigate("scan_ai") }
                    )
                }

                composable("profile") {
                    ProfileAccountScreen(
                        ui = ui,
                        vm = vm,
                        onOpenAuth = { nav.navigate("auth") },
                        onOpenEditProfile = { nav.navigate("edit_profile") },
                        onOpenOrders = { nav.navigate("orders") },
                        onOpenConsult = { nav.navigate("consult") },
                        onOpenWebPortal = {
                            val guideUrl = "https://digitani.ipb.ac.id/tips-budidaya-lobster-air-tawar-di-kolam-terpal/"
                            val encodedUrl = URLEncoder.encode(guideUrl, StandardCharsets.UTF_8.name())
                            nav.navigate("webview?url=$encodedUrl&title=Panduan+Budidaya+Lobster")
                        },
                        onOpenDiagnostics = { nav.navigate("system_diagnostics") }
                    )
                }

                composable("edit_profile") {
                    EditProfileScreen(
                        ui = ui,
                        vm = vm,
                        onBack = { nav.popBackStack() }
                    )
                }

                composable("system_diagnostics") {
                    SystemDiagnosticsScreen(
                        ui = ui,
                        vm = vm,
                        onBack = { nav.popBackStack() }
                    )
                }

                composable(
                    route = "webview?url={url}&title={title}",
                    arguments = listOf(
                        navArgument("url") { type = NavType.StringType; defaultValue = ui.baseUrl },
                        navArgument("title") { type = NavType.StringType; defaultValue = "Tamafarm Web" }
                    )
                ) { backStack ->
                    val rawUrl = backStack.arguments?.getString("url").orEmpty().ifBlank { ui.baseUrl }
                    val url = if (rawUrl.contains("%3A", ignoreCase = true) || rawUrl.contains("%2F", ignoreCase = true)) {
                        runCatching { java.net.URLDecoder.decode(rawUrl, StandardCharsets.UTF_8.name()) }.getOrDefault(rawUrl)
                    } else rawUrl
                    val rawTitle = backStack.arguments?.getString("title").orEmpty().ifBlank { "Tamafarm Web" }
                    val title = rawTitle.replace('+', ' ')
                    WebViewScreen(
                        url = url,
                        title = title,
                        onBack = { nav.popBackStack() }
                    )
                }
            }
        }
    }
}
