package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.FirestoreShopRepository
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.signOutShopkeeper
import com.example.data.model.InvoiceSummary
import com.example.ui.AdminTab
import com.example.ui.AppMode
import com.example.ui.SuperMartViewModel
import com.example.ui.ToastEvent
import com.example.ui.admin.BarcodeScannerModal
import com.example.ui.admin.BillingPnlScreen
import com.example.ui.admin.CustomerBillDialog
import com.example.ui.admin.InventoryScreen
import com.example.ui.admin.MonthlyReportsScreen
import com.example.ui.admin.RestockReminderDialog
import com.example.ui.admin.UdhariKhataScreen
import com.example.ui.admin.VyapariDuesScreen
import com.example.ui.admin.WholesalePurchaseDialog
import com.example.ui.auth.ShopOnboardingDialog
import com.example.ui.auth.SignInScreen
import com.example.ui.components.CustomerSupportDialog
import com.example.ui.components.FloatingToastBanner
import com.example.ui.components.ModeSwitchTopBar
import com.example.ui.components.StoreDrawerContent
import com.example.ui.components.StoreProfileDialog
import com.example.ui.components.TermsConditionsDialog
import com.example.ui.storefront.CartBottomSheet
import com.example.ui.storefront.StorefrontScreen
import com.example.ui.theme.AToZSuperMartTheme
import com.example.ui.theme.SuperMartTheme
import com.example.util.ReportExportHelper
import com.example.util.RestockNotificationHelper
import com.example.util.ShareHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RestockNotificationHelper.ensureChannel(this)
        setContent {
            AToZSuperMartTheme {
                MKmartAuthGate()
            }
        }
    }
}

@Composable
private fun MKmartAuthGate() {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var showGuestSupport by remember { mutableStateOf(false) }
    var showGuestTerms by remember { mutableStateOf(false) }

    val user = currentUser
    if (user == null) {
        SignInScreen(
            onAuthSuccess = {
                // AuthStateListener updates currentUser reactively.
            },
            onOpenSupport = { showGuestSupport = true },
            onOpenTerms = { showGuestTerms = true }
        )
        if (showGuestSupport) {
            CustomerSupportDialog(onDismiss = { showGuestSupport = false })
        }
        if (showGuestTerms) {
            TermsConditionsDialog(
                onDismiss = { showGuestTerms = false },
                onOpenSupport = { showGuestSupport = true }
            )
        }
    } else {
        key(user.uid) {
            val viewModel: SuperMartViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        SuperMartViewModel(
                            repository = FirestoreShopRepository(db),
                            currentUserId = user.uid,
                            accountEmail = user.email.orEmpty(),
                            accountDisplayName = user.displayName.orEmpty()
                        )
                    }
                }
            )
            SuperMartAppRoot(viewModel = viewModel)
        }
    }
}

private data class AdminNavItem(
    val tab: AdminTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val adminNavItems = listOf(
    AdminNavItem(AdminTab.INVENTORY, "Stock", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    AdminNavItem(AdminTab.BILLING, "Billing", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale),
    AdminNavItem(AdminTab.REPORTS, "Reports", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    AdminNavItem(AdminTab.UDHARI, "Udhari", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    AdminNavItem(AdminTab.VYAPARI, "Vyapari", Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping)
)

@Composable
fun SuperMartAppRoot(
    viewModel: SuperMartViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = SuperMartTheme.semantic
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeToast by remember { mutableStateOf<ToastEvent?>(null) }
    var pendingPdfInvoice by remember { mutableStateOf<InvoiceSummary?>(null) }
    var previewInvoice by remember { mutableStateOf<InvoiceSummary?>(null) }
    var showStoreSettingsDialog by remember { mutableStateOf(false) }
    var showRestockDialog by remember { mutableStateOf(false) }
    var showWholesalePurchaseDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showStartFreshConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { event ->
            activeToast = event
            delay(2600)
            if (activeToast == event) {
                activeToast = null
            }
        }
    }

    // Back handler order: Drawer -> Restock Dialog -> Scanner -> Cart -> Admin back to Storefront
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && showRestockDialog) {
        showRestockDialog = false
    }
    BackHandler(enabled = !drawerState.isOpen && !showRestockDialog && state.isScannerOpen) {
        viewModel.closeScanner()
    }
    BackHandler(enabled = !drawerState.isOpen && !showRestockDialog && !state.isScannerOpen && state.isCartOpen) {
        viewModel.setCartOpen(false)
    }
    BackHandler(
        enabled = !drawerState.isOpen && !showRestockDialog && !state.isScannerOpen && !state.isCartOpen && state.mode == AppMode.ADMIN
    ) {
        viewModel.switchMode(AppMode.STOREFRONT)
    }

    // Zero-permission Storage Access Framework launchers for Backup, PDF Receipt & GST CSV
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.buildBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open backup destination.")
                    }
                }.onSuccess {
                    viewModel.notifyBackupExported()
                }.onFailure { err ->
                    viewModel.notifyError("Export failed: ${err.message}")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("Could not read selected file.")
                    }
                }.onSuccess { json ->
                    viewModel.restoreFromJson(json)
                }.onFailure { err ->
                    viewModel.notifyError("Import failed: ${err.message}")
                }
            }
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val invoice = pendingPdfInvoice
        pendingPdfInvoice = null
        val profileSnapshot = state.storeProfile
        if (uri != null && invoice != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            ReportExportHelper.writeInvoicePdf(invoice, profileSnapshot, stream)
                        } ?: error("Could not open PDF destination.")
                    }
                }.onSuccess {
                    viewModel.notifyPdfSaved(invoice.invoiceNumber)
                }.onFailure { err ->
                    viewModel.notifyError("PDF export failed: ${err.message}")
                }
            }
        }
    }

    val exportGstCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val monthLabel = state.selectedMonthOption.fullLabel
            scope.launch {
                runCatching {
                    val csv = viewModel.buildSelectedMonthGstCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open CSV destination.")
                    }
                }.onSuccess {
                    viewModel.notifyGstCsvSaved(monthLabel)
                }.onFailure { err ->
                    viewModel.notifyError("CSV export failed: ${err.message}")
                }
            }
        }
    }

    val exportMonthlyPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val monthLabel = state.selectedMonthOption.fullLabel
            val salesSnapshot = state.gstSalesForSelectedMonth
            val productsSnapshot = state.products
            val udhariSnapshot = state.totalUdhariPending
            val vyapariSnapshot = state.totalVyapariDue
            val profileSnapshot = state.storeProfile
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            ReportExportHelper.writeMonthlyBusinessReportPdf(
                                monthLabel = monthLabel,
                                sales = salesSnapshot,
                                products = productsSnapshot,
                                udhariPending = udhariSnapshot,
                                vyapariDue = vyapariSnapshot,
                                storeProfile = profileSnapshot,
                                outputStream = stream
                            )
                        } ?: error("Could not open PDF destination.")
                    }
                }.onSuccess {
                    viewModel.notifyMonthlyPdfSaved(monthLabel)
                }.onFailure { err ->
                    viewModel.notifyError("Report PDF export failed: ${err.message}")
                }
            }
        }
    }

    val exportMonthlyCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val monthLabel = state.selectedMonthOption.fullLabel
            scope.launch {
                runCatching {
                    val csv = viewModel.buildMonthlyFullReportCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open CSV destination.")
                    }
                }.onSuccess {
                    viewModel.notifyMonthlyCsvSaved(monthLabel)
                }.onFailure { err ->
                    viewModel.notifyError("Report CSV export failed: ${err.message}")
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            StoreDrawerContent(
                state = state,
                onSelectStorefront = {
                    scope.launch { drawerState.close() }
                    viewModel.switchMode(AppMode.STOREFRONT)
                },
                onSelectAdminTab = { tab ->
                    scope.launch { drawerState.close() }
                    viewModel.switchMode(AppMode.ADMIN)
                    viewModel.selectAdminTab(tab)
                },
                onOpenScanner = {
                    scope.launch { drawerState.close() }
                    viewModel.switchMode(AppMode.ADMIN)
                    viewModel.selectAdminTab(AdminTab.BILLING)
                    viewModel.openScanner()
                },
                onOpenRestockReminders = {
                    scope.launch { drawerState.close() }
                    showRestockDialog = true
                },
                onOpenStoreSettings = {
                    scope.launch { drawerState.close() }
                    showStoreSettingsDialog = true
                },
                onExportGstCsv = {
                    scope.launch { drawerState.close() }
                    if (state.gstSalesForSelectedMonth.isEmpty()) {
                        viewModel.notifyInfo("No sales recorded for ${state.selectedMonthOption.shortLabel} yet.")
                    } else {
                        exportGstCsvLauncher.launch("MKmart_GST_Summary_${state.selectedMonthOption.key}.csv")
                    }
                },
                onExportBackup = {
                    scope.launch { drawerState.close() }
                    exportBackupLauncher.launch("mkmart_backup.json")
                },
                onImportBackup = {
                    scope.launch { drawerState.close() }
                    importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                },
                onStartFresh = {
                    scope.launch { drawerState.close() }
                    showStartFreshConfirm = true
                },
                onReloadDemo = {
                    scope.launch { drawerState.close() }
                    viewModel.resetDemoData()
                },
                onOpenSupport = {
                    scope.launch { drawerState.close() }
                    showSupportDialog = true
                },
                onOpenTerms = {
                    scope.launch { drawerState.close() }
                    showTermsDialog = true
                },
                onSignOut = {
                    scope.launch { drawerState.close() }
                    signOutShopkeeper(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isExpanded = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    ModeSwitchTopBar(
                        storeName = state.storeProfile.storeName,
                        storeAddressShort = state.storeProfile.fullAddress,
                        mode = state.mode,
                        cartItemCount = state.cartItemCount,
                        alertBadgeCount = state.alertBadgeCount,
                        restockAlertCount = state.restockBadgeCount,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenRestockReminders = { showRestockDialog = true },
                        onOpenStoreSettings = { showStoreSettingsDialog = true },
                        onModeChange = viewModel::switchMode,
                        onOpenCart = { viewModel.setCartOpen(true) },
                        onExportBackup = {
                            exportBackupLauncher.launch("mkmart_backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        onResetDemo = viewModel::resetDemoData
                    )
                },
                bottomBar = {
                    if (state.mode == AppMode.ADMIN && !isExpanded) {
                        AdminBottomBar(
                            selectedTab = state.adminTab,
                            khatamCount = state.khatamProducts.size,
                            overdueVyapariCount = state.overdueVyapariCount,
                            onSelectTab = viewModel::selectAdminTab
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (state.isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Non-blocking Cloud Sync Error Banner
                            state.cloudError?.let { err ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    color = sem.dangerSoft,
                                    border = BorderStroke(1.dp, sem.dangerBorder),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = sem.dangerDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = sem.dangerDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = viewModel::dismissCloudError) {
                                            Text("Dismiss", color = sem.dangerDark)
                                        }
                                    }
                                }
                            }

                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (state.mode == AppMode.ADMIN && isExpanded) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        adminNavItems.forEach { item ->
                                            val selected = state.adminTab == item.tab
                                            val badge = when (item.tab) {
                                                AdminTab.INVENTORY -> state.khatamProducts.size
                                                AdminTab.VYAPARI -> state.overdueVyapariCount
                                                else -> 0
                                            }
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.selectAdminTab(item.tab) },
                                                icon = {
                                                    AdminTabIcon(item, selected, badge, sem.danger)
                                                },
                                                label = {
                                                    Text(item.label, style = MaterialTheme.typography.labelSmall)
                                                },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = sem.royalSoft
                                                )
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val maxContentWidth = if (state.mode == AppMode.STOREFRONT) 1080.dp else 820.dp
                                    Crossfade(
                                        targetState = state.mode to state.adminTab,
                                        animationSpec = tween(durationMillis = 180),
                                        modifier = Modifier
                                            .weight(1f)
                                            .widthIn(max = maxContentWidth),
                                        label = "main_content_crossfade"
                                    ) { (mode, tab) ->
                                        when (mode) {
                                            AppMode.STOREFRONT -> {
                                                StorefrontScreen(
                                                    state = state,
                                                    onSearchChange = viewModel::updateSearchQuery,
                                                    onSelectCategory = viewModel::selectCategory,
                                                    onAddToCart = viewModel::addToCart,
                                                    onDecrementFromCart = viewModel::decrementFromCart,
                                                    onOpenCart = { viewModel.setCartOpen(true) },
                                                    onCallShop = {
                                                        ShareHelper.dialPhone(context, state.storeProfile.phoneNumber)
                                                    },
                                                    onWhatsAppShop = {
                                                        ShareHelper.shareOnWhatsApp(
                                                            context,
                                                            "Hello ${state.storeProfile.storeName}, I would like to inquire about product availability.",
                                                            state.storeProfile.phoneNumber
                                                        )
                                                    },
                                                    onEditStoreDetails = { showStoreSettingsDialog = true },
                                                    onManageItems = {
                                                        viewModel.switchMode(AppMode.ADMIN)
                                                        viewModel.selectAdminTab(AdminTab.INVENTORY)
                                                    },
                                                    onOpenSupport = { showSupportDialog = true },
                                                    onOpenTerms = { showTermsDialog = true }
                                                )
                                            }
                                            AppMode.ADMIN -> {
                                                when (tab) {
                                                    AdminTab.INVENTORY -> {
                                                        InventoryScreen(
                                                            state = state,
                                                            onSearchChange = viewModel::updateSearchQuery,
                                                            onSelectFilter = viewModel::selectInventoryFilter,
                                                            onAdjustStock = viewModel::adjustStock,
                                                            onAddProduct = viewModel::addProduct,
                                                            onUpdateProduct = viewModel::updateProduct,
                                                            onDeleteProduct = viewModel::deleteProduct,
                                                            onCopyWholesaleOrder = {
                                                                val msg = viewModel.buildWholesaleOrderMessage()
                                                                ShareHelper.copyToClipboard(context, "Wholesale Order", msg)
                                                                viewModel.notifyInfo("Wholesale order list copied for WhatsApp!")
                                                            },
                                                            onSendWholesaleWhatsApp = {
                                                                val msg = viewModel.buildWholesaleOrderMessage()
                                                                ShareHelper.shareOnWhatsApp(context, msg)
                                                            },
                                                            onOpenRestockReminders = { showRestockDialog = true },
                                                            onRestockToTarget = viewModel::restockProductToTarget,
                                                            onOpenWholesalePurchase = { showWholesalePurchaseDialog = true },
                                                            onEditStoreDetails = { showStoreSettingsDialog = true }
                                                        )
                                                    }
                                                    AdminTab.BILLING -> {
                                                        BillingPnlScreen(
                                                            state = state,
                                                            onRecordSale = viewModel::recordCounterSale,
                                                            onOpenScanner = viewModel::openScanner,
                                                            onCustomerNameChange = viewModel::updateActiveCustomerName,
                                                            onUndoBillLine = viewModel::undoActiveBillLine,
                                                            onStartNewBill = viewModel::startNewBill,
                                                            onPreviewInvoice = { invoice -> previewInvoice = invoice },
                                                            onShareInvoiceWhatsApp = { invoice ->
                                                                val msg = viewModel.buildInvoiceWhatsAppMessage(invoice)
                                                                ShareHelper.shareOnWhatsApp(context, msg)
                                                            },
                                                            onPrintInvoice = { invoice ->
                                                                ShareHelper.printInvoicePdf(context, invoice, state.storeProfile)
                                                            },
                                                            onDownloadInvoicePdf = { invoice ->
                                                                pendingPdfInvoice = invoice
                                                                val safeName = invoice.invoiceNumber.replace("[^A-Za-z0-9_-]".toRegex(), "_")
                                                                exportPdfLauncher.launch("${state.storeProfile.storeName.replace("\\s+".toRegex(), "_")}_Receipt_$safeName.pdf")
                                                            },
                                                            onSelectGstMonth = viewModel::selectGstMonth,
                                                            onExportGstCsv = {
                                                                val key = state.selectedMonthOption.key
                                                                exportGstCsvLauncher.launch("MKmart_GST_Summary_$key.csv")
                                                            },
                                                            onOpenReports = { viewModel.selectAdminTab(AdminTab.REPORTS) }
                                                        )
                                                    }
                                                    AdminTab.REPORTS -> {
                                                        MonthlyReportsScreen(
                                                            state = state,
                                                            onSelectMonth = viewModel::selectGstMonth,
                                                            onExportMonthlyPdf = {
                                                                val key = state.selectedMonthOption.key
                                                                exportMonthlyPdfLauncher.launch("MKmart_Monthly_Report_$key.pdf")
                                                            },
                                                            onExportMonthlyCsv = {
                                                                val key = state.selectedMonthOption.key
                                                                exportMonthlyCsvLauncher.launch("MKmart_Monthly_Report_$key.csv")
                                                            },
                                                            onExportGstCsv = {
                                                                val key = state.selectedMonthOption.key
                                                                exportGstCsvLauncher.launch("MKmart_GST_Summary_$key.csv")
                                                            },
                                                            onOpenRestockReminders = { showRestockDialog = true },
                                                            onOpenWholesalePurchase = { showWholesalePurchaseDialog = true }
                                                        )
                                                    }
                                                    AdminTab.UDHARI -> {
                                                        UdhariKhataScreen(
                                                            state = state,
                                                            onAddUdhari = viewModel::addUdhariEntry,
                                                            onUpdateUdhari = viewModel::updateUdhariEntry,
                                                            onRecordPayment = viewModel::recordUdhariPayment,
                                                            onAddMoreCredit = viewModel::addMoreUdhariToCustomer,
                                                            onSendWhatsAppReminder = { entry ->
                                                                val msg = viewModel.buildUdhariReminderMessage(entry)
                                                                ShareHelper.shareOnWhatsApp(context, msg, entry.mobileNumber)
                                                            },
                                                            onCallCustomer = { entry ->
                                                                ShareHelper.dialPhone(context, entry.mobileNumber)
                                                            },
                                                            onDeleteUdhari = viewModel::deleteUdhari
                                                        )
                                                    }
                                                    AdminTab.VYAPARI -> {
                                                        VyapariDuesScreen(
                                                            state = state,
                                                            onAddBill = viewModel::addVyapariBill,
                                                            onUpdateBill = viewModel::updateVyapariBill,
                                                            onRecordPayment = viewModel::recordVyapariPayment,
                                                            onCallSupplier = { bill ->
                                                                ShareHelper.dialPhone(context, bill.contactPhone)
                                                            },
                                                            onDeleteBill = viewModel::deleteVyapariBill,
                                                            onOpenWholesalePurchase = { showWholesalePurchaseDialog = true }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // First-Time Shopkeeper Cloud Onboarding Dialog
            if (!state.isLoading && state.needsOnboarding) {
                ShopOnboardingDialog(
                    initialOwnerName = state.accountDisplayName,
                    accountEmail = state.accountEmail,
                    onComplete = { profile, loadDemoCatalog ->
                        viewModel.completeOnboarding(profile, loadDemoCatalog)
                    }
                )
            }

            // Wholesale Purchase (Stock-In) Dialog
            if (showWholesalePurchaseDialog) {
                WholesalePurchaseDialog(
                    products = state.products,
                    onDismiss = { showWholesalePurchaseDialog = false },
                    onSavePurchase = { agency, phone, billNo, billDate, dueDate, paid, note, lines ->
                        viewModel.recordWholesalePurchase(
                            agencyName = agency,
                            contactPhone = phone,
                            billNumber = billNo,
                            billDateMillis = billDate,
                            dueDateMillis = dueDate,
                            amountPaid = paid,
                            extraNotes = note,
                            lines = lines
                        )
                        showWholesalePurchaseDialog = false
                    }
                )
            }

            // Customer Bill Preview / Print / Share Dialog
            previewInvoice?.let { inv ->
                CustomerBillDialog(
                    invoice = inv,
                    storeProfile = state.storeProfile,
                    onDismiss = { previewInvoice = null },
                    onShareWhatsApp = {
                        val msg = viewModel.buildInvoiceWhatsAppMessage(inv)
                        ShareHelper.shareOnWhatsApp(context, msg)
                    },
                    onPrintBill = {
                        ShareHelper.printInvoicePdf(context, inv, state.storeProfile)
                    },
                    onDownloadPdf = {
                        pendingPdfInvoice = inv
                        val safeName = inv.invoiceNumber.replace("[^A-Za-z0-9_-]".toRegex(), "_")
                        exportPdfLauncher.launch("${state.storeProfile.storeName.replace("\\s+".toRegex(), "_")}_Receipt_$safeName.pdf")
                        previewInvoice = null
                    }
                )
            }

            // Customer Support Dialog
            if (showSupportDialog) {
                CustomerSupportDialog(
                    storeProfile = state.storeProfile,
                    accountEmail = state.accountEmail,
                    onDismiss = { showSupportDialog = false },
                    onNotify = { viewModel.notifyInfo(it) }
                )
            }

            // Terms & Conditions Dialog
            if (showTermsDialog) {
                TermsConditionsDialog(
                    onDismiss = { showTermsDialog = false },
                    onOpenSupport = { showSupportDialog = true }
                )
            }

            // Restock & Restore Stock Reminders Dialog
            if (showRestockDialog) {
                RestockReminderDialog(
                    state = state,
                    onDismiss = { showRestockDialog = false },
                    onRestockSingle = viewModel::restockProductToTarget,
                    onRestockAllLow = viewModel::restockAllLowItems,
                    onAddReminder = viewModel::addRestockReminder,
                    onCompleteReminder = viewModel::completeRestockReminder,
                    onDeleteReminder = viewModel::deleteRestockReminder,
                    onSendWhatsAppOrder = {
                        val msg = viewModel.buildWholesaleOrderMessage()
                        ShareHelper.shareOnWhatsApp(context, msg)
                    },
                    onNotifyResult = { message, isError ->
                        if (isError) viewModel.notifyError(message) else viewModel.notifyInfo(message)
                    }
                )
            }

            // Camera Barcode Scanner Modal
            if (state.isScannerOpen) {
                BarcodeScannerModal(
                    activeBillItemCount = state.activeBillLines.sumOf { it.quantity },
                    lastFeedback = state.lastScanFeedback,
                    onBarcodeScanned = viewModel::onBarcodeScanned,
                    onDismiss = viewModel::closeScanner
                )
            }

            // Slide-over / Modal Shopping Cart Sheet
            if (state.isCartOpen) {
                CartBottomSheet(
                    state = state,
                    onDismiss = { viewModel.setCartOpen(false) },
                    onIncrement = viewModel::addToCart,
                    onDecrement = viewModel::decrementFromCart,
                    onClearCart = viewModel::clearCart,
                    onCopySummary = { name ->
                        val summary = viewModel.buildCartWhatsAppMessage(name)
                        ShareHelper.copyToClipboard(context, "${state.storeProfile.storeName} Order", summary)
                        viewModel.notifyInfo("Order summary copied!")
                    },
                    onSendWhatsApp = { name ->
                        val summary = viewModel.buildCartWhatsAppMessage(name)
                        ShareHelper.shareOnWhatsApp(context, summary, state.storeProfile.phoneNumber)
                    }
                )
            }

            // Store Address & Settings Dialog
            if (showStoreSettingsDialog) {
                StoreProfileDialog(
                    initial = state.storeProfile,
                    onDismiss = { showStoreSettingsDialog = false },
                    onSave = { updated ->
                        viewModel.updateStoreProfile(updated)
                        showStoreSettingsDialog = false
                    }
                )
            }

            // Start Fresh Launch-Day Confirmation Dialog
            if (showStartFreshConfirm) {
                AlertDialog(
                    onDismissRequest = { showStartFreshConfirm = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = { Text("Start Fresh for Launch?") },
                    text = {
                        Text("This clears sample sales bills, Udhari entries, and Vyapari bills while keeping your product catalog & store address intact. Recommended right before real Day 1 billing.")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.startFreshTransactions()
                                showStartFreshConfirm = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = sem.dangerDark, contentColor = Color.White)
                        ) {
                            Text("Clear Demo Bills")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showStartFreshConfirm = false }) { Text("Cancel") }
                    }
                )
            }

            // Top Floating Toast Banner
            FloatingToastBanner(
                toast = activeToast,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 64.dp)
            )
        }
    }
}

@Composable
private fun AdminBottomBar(
    selectedTab: AdminTab,
    khatamCount: Int,
    overdueVyapariCount: Int,
    onSelectTab: (AdminTab) -> Unit
) {
    val sem = SuperMartTheme.semantic
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        adminNavItems.forEach { item ->
            val selected = selectedTab == item.tab
            val badgeCount = when (item.tab) {
                AdminTab.INVENTORY -> khatamCount
                AdminTab.VYAPARI -> overdueVyapariCount
                else -> 0
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(item.tab) },
                modifier = Modifier.testTag("admin_tab_${item.tab.name.lowercase()}"),
                icon = {
                    AdminTabIcon(item, selected, badgeCount, sem.danger)
                },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = sem.royalSoft
                )
            )
        }
    }
}

@Composable
private fun AdminTabIcon(
    item: AdminNavItem,
    selected: Boolean,
    badgeCount: Int,
    badgeColor: Color
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = badgeColor, contentColor = Color.White) {
                    Text("$badgeCount")
                }
            }
        ) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label
            )
        }
    } else {
        Icon(
            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = item.label
        )
    }
}
