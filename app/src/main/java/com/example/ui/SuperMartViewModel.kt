package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.FirestoreShopRepository
import com.example.data.cloud.RestockReminderUi
import com.example.data.cloud.StoreProfileCloudResult
import com.example.data.cloud.WholesalePurchaseLine
import com.example.data.local.StoreProfile
import com.example.data.model.InvoiceSummary
import com.example.data.model.ProductCategory
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.StockStatus
import com.example.data.model.UdhariEntity
import com.example.data.model.VyapariBillEntity
import com.example.data.model.formatInr
import com.example.data.model.formatMonthShort
import com.example.data.model.formatMonthYear
import com.example.data.model.formatShortDate
import com.example.data.model.formatTimeShort
import com.example.data.model.generateInvoiceNumber
import com.example.data.model.monthKeyOf
import com.example.ui.admin.ScanFeedbackState
import com.example.util.ReportExportHelper
import com.example.util.TopSellingProduct
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppMode { STOREFRONT, ADMIN }

enum class AdminTab(val label: String) {
    INVENTORY("Inventory"),
    BILLING("POS & P&L"),
    REPORTS("Reports"),
    UDHARI("Udhari"),
    VYAPARI("Vyapari")
}

enum class InventoryFilter(val label: String) {
    ALL("All"),
    KHATAM("Khatam"),
    LOW("Low Stock"),
    HEALTHY("In Stock")
}

enum class ToastType { SUCCESS, INFO, WARNING, ERROR }

data class ToastEvent(
    val message: String,
    val type: ToastType = ToastType.SUCCESS
)

data class CartItemUi(
    val product: ProductEntity,
    val quantity: Int
) {
    val lineMrp: Double get() = product.mrp * quantity
    val linePrice: Double get() = product.sellPrice * quantity
    val lineSavings: Double get() = (product.mrp - product.sellPrice).coerceAtLeast(0.0) * quantity
}

data class MonthOption(
    val key: String,
    val shortLabel: String,
    val fullLabel: String
)

data class SuperMartUiState(
    val isLoading: Boolean = true,
    val needsOnboarding: Boolean = false,
    val cloudError: String? = null,
    val accountEmail: String = "",
    val accountDisplayName: String = "",
    val mode: AppMode = AppMode.STOREFRONT,
    val adminTab: AdminTab = AdminTab.INVENTORY,
    val searchQuery: String = "",
    val selectedCategory: ProductCategory = ProductCategory.ALL,
    val inventoryFilter: InventoryFilter = InventoryFilter.ALL,
    val products: List<ProductEntity> = emptyList(),
    val sales: List<SaleEntity> = emptyList(),
    val udhariEntries: List<UdhariEntity> = emptyList(),
    val vyapariBills: List<VyapariBillEntity> = emptyList(),
    val restockReminders: List<RestockReminderUi> = emptyList(),
    val cartMap: Map<Long, Int> = emptyMap(),
    val isCartOpen: Boolean = false,
    val activeInvoiceNumber: String = generateInvoiceNumber(),
    val activeCustomerName: String = "",
    val isScannerOpen: Boolean = false,
    val lastScanFeedback: ScanFeedbackState? = null,
    val selectedGstMonthKey: String = monthKeyOf(System.currentTimeMillis()),
    val storeProfile: StoreProfile = StoreProfile()
) {
    val storefrontProducts: List<ProductEntity>
        get() = products.filter { p ->
            val catMatch = selectedCategory == ProductCategory.ALL ||
                p.category.equals(selectedCategory.displayName, ignoreCase = true)
            val queryMatch = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.brand.contains(searchQuery, ignoreCase = true) ||
                p.category.contains(searchQuery, ignoreCase = true) ||
                p.barcode.contains(searchQuery, ignoreCase = true)
            catMatch && queryMatch
        }

    val inventoryProducts: List<ProductEntity>
        get() = products.filter { p ->
            val filterMatch = when (inventoryFilter) {
                InventoryFilter.ALL -> true
                InventoryFilter.KHATAM -> p.stockStatus == StockStatus.KHATAM
                InventoryFilter.LOW -> p.stockStatus == StockStatus.LOW_STOCK
                InventoryFilter.HEALTHY -> p.stockStatus == StockStatus.IN_STOCK
            }
            val queryMatch = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.brand.contains(searchQuery, ignoreCase = true) ||
                p.category.contains(searchQuery, ignoreCase = true) ||
                p.barcode.contains(searchQuery, ignoreCase = true)
            filterMatch && queryMatch
        }

    val khatamProducts: List<ProductEntity>
        get() = products.filter { it.stockStatus == StockStatus.KHATAM }

    val lowStockProducts: List<ProductEntity>
        get() = products.filter { it.stockStatus == StockStatus.LOW_STOCK }

    val reorderProducts: List<ProductEntity>
        get() = products.filter { it.stockStatus != StockStatus.IN_STOCK }

    val pendingReminderCount: Int
        get() = restockReminders.count { it.isPending }

    val restockBadgeCount: Int
        get() = khatamProducts.size + lowStockProducts.size + pendingReminderCount

    val cartItems: List<CartItemUi>
        get() = cartMap.mapNotNull { (productId, qty) ->
            val product = products.firstOrNull { it.id == productId }
            if (product != null && qty > 0) CartItemUi(product, qty.coerceAtMost(product.stock.coerceAtLeast(1)))
            else null
        }.filter { it.product.stock > 0 }

    val cartItemCount: Int get() = cartItems.sumOf { it.quantity }
    val cartTotalMrp: Double get() = cartItems.sumOf { it.lineMrp }
    val cartTotalPrice: Double get() = cartItems.sumOf { it.linePrice }
    val cartTotalSavings: Double get() = cartItems.sumOf { it.lineSavings }

    val activeBillLines: List<SaleEntity>
        get() = sales.filter { it.invoiceNumber == activeInvoiceNumber }

    val activeBillSummary: InvoiceSummary?
        get() = if (activeBillLines.isEmpty()) null else InvoiceSummary(
            invoiceNumber = activeInvoiceNumber,
            customerName = activeCustomerName.ifBlank { "Walk-in Customer" },
            timestampMillis = activeBillLines.maxOf { it.timestampMillis },
            lines = activeBillLines.sortedBy { it.timestampMillis }
        )

    val groupedInvoices: List<InvoiceSummary>
        get() = sales
            .groupBy { it.invoiceNumber.ifBlank { "INV-LEGACY-${it.id}" } }
            .map { (invNo, lines) ->
                InvoiceSummary(
                    invoiceNumber = invNo,
                    customerName = lines.first().customerName,
                    timestampMillis = lines.maxOf { it.timestampMillis },
                    lines = lines.sortedBy { it.timestampMillis }
                )
            }
            .sortedByDescending { it.timestampMillis }

    val availableGstMonths: List<MonthOption>
        get() {
            val fromSales = sales.map { it.timestampMillis } + listOf(System.currentTimeMillis())
            return fromSales
                .groupBy { monthKeyOf(it) }
                .entries
                .sortedByDescending { it.key }
                .map { (key, list) ->
                    val sample = list.first()
                    MonthOption(
                        key = key,
                        shortLabel = formatMonthShort(sample),
                        fullLabel = formatMonthYear(sample)
                    )
                }
        }

    val selectedMonthOption: MonthOption
        get() = availableGstMonths.firstOrNull { it.key == selectedGstMonthKey }
            ?: availableGstMonths.first()

    val gstSalesForSelectedMonth: List<SaleEntity>
        get() = sales.filter { monthKeyOf(it.timestampMillis) == selectedMonthOption.key }

    val monthlyTaxableValue: Double get() = gstSalesForSelectedMonth.sumOf { it.taxableValue }
    val monthlyGstTotal: Double get() = gstSalesForSelectedMonth.sumOf { it.gstAmount }
    val monthlyGrossTotal: Double get() = gstSalesForSelectedMonth.sumOf { it.revenue }
    val monthlyCost: Double get() = gstSalesForSelectedMonth.sumOf { it.cost }
    val monthlyProfit: Double get() = monthlyGrossTotal - monthlyCost
    val monthlyProfitMargin: Double
        get() = if (monthlyGrossTotal > 0) (monthlyProfit / monthlyGrossTotal) * 100.0 else 0.0
    val monthlyUnitsSold: Int get() = gstSalesForSelectedMonth.sumOf { it.quantity }
    val monthlyInvoiceCount: Int
        get() = gstSalesForSelectedMonth.map { it.invoiceNumber.ifBlank { "INV-${it.id}" } }.distinct().size
    val monthlyTopSellingProducts: List<TopSellingProduct>
        get() = ReportExportHelper.computeTopSellingProducts(gstSalesForSelectedMonth, products)

    val totalShopStockCostValue: Double get() = products.sumOf { it.wholesaleCost * it.stock }
    val totalShopStockRetailValue: Double get() = products.sumOf { it.sellPrice * it.stock }
    val totalUnitsInStock: Int get() = products.sumOf { it.stock }
    val totalSalesRevenue: Double get() = sales.sumOf { it.revenue }
    val totalWholesaleCost: Double get() = sales.sumOf { it.cost }
    val netProfit: Double get() = totalSalesRevenue - totalWholesaleCost
    val profitMarginPercent: Double
        get() = if (totalSalesRevenue > 0) (netProfit / totalSalesRevenue) * 100.0 else 0.0

    val totalUdhariPending: Double get() = udhariEntries.sumOf { it.pendingBalance }
    val totalUdhariGiven: Double get() = udhariEntries.sumOf { it.totalGiven }
    val totalUdhariCollected: Double get() = udhariEntries.sumOf { it.amountPaid }

    val totalVyapariDue: Double get() = vyapariBills.sumOf { it.balanceDue }
    val overdueVyapariCount: Int get() = vyapariBills.count { it.isOverdue }
    val alertBadgeCount: Int get() = khatamProducts.size + overdueVyapariCount
}

class SuperMartViewModel(
    private val repository: FirestoreShopRepository,
    private val currentUserId: String,
    private val accountEmail: String,
    private val accountDisplayName: String
) : ViewModel() {

    private data class UiControlState(
        val mode: AppMode = AppMode.STOREFRONT,
        val adminTab: AdminTab = AdminTab.INVENTORY,
        val searchQuery: String = "",
        val selectedCategory: ProductCategory = ProductCategory.ALL,
        val inventoryFilter: InventoryFilter = InventoryFilter.ALL,
        val cartMap: Map<Long, Int> = emptyMap(),
        val isCartOpen: Boolean = false,
        val activeInvoiceNumber: String = generateInvoiceNumber(),
        val activeCustomerName: String = "",
        val isScannerOpen: Boolean = false,
        val lastScanFeedback: ScanFeedbackState? = null,
        val selectedGstMonthKey: String = monthKeyOf(System.currentTimeMillis()),
        val cloudError: String? = null
    )

    private val controls = MutableStateFlow(UiControlState())
    private val _toastEvents = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<ToastEvent> = _toastEvents.asSharedFlow()

    private fun <T> Flow<T>.unwrapFirestoreErrors(label: String, fallback: T): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $label", rootError)
            controls.value = controls.value.copy(
                cloudError = rootError.localizedMessage ?: "Cloud sync error ($label)"
            )
            emit(fallback)
        }

    private data class CloudSnapshotBundle(
        val profileResult: StoreProfileCloudResult,
        val products: List<ProductEntity>,
        val sales: List<SaleEntity>,
        val udhari: List<UdhariEntity>,
        val vyapari: List<VyapariBillEntity>,
        val reminders: List<RestockReminderUi>
    )

    private val profileFlow = repository.observeStoreProfile(currentUserId)
        .unwrapFirestoreErrors(
            "store_profile",
            StoreProfileCloudResult(
                exists = true,
                setupCompleted = true,
                profile = StoreProfile(storeName = "MKmart", ownerName = accountDisplayName)
            )
        )
    private val productsFlow = repository.observeProducts(currentUserId)
        .unwrapFirestoreErrors("products", emptyList())
    private val salesFlow = repository.observeSales(currentUserId)
        .unwrapFirestoreErrors("sales", emptyList())
    private val udhariFlow = repository.observeUdhariEntries(currentUserId)
        .unwrapFirestoreErrors("udhari_entries", emptyList())
    private val vyapariFlow = repository.observeVyapariBills(currentUserId)
        .unwrapFirestoreErrors("vyapari_bills", emptyList())
    private val remindersFlow = repository.observeRestockReminders(currentUserId)
        .unwrapFirestoreErrors("restock_reminders", emptyList())

    private val cloudFlow: Flow<CloudSnapshotBundle> = combine(
        profileFlow,
        productsFlow,
        salesFlow,
        combine(udhariFlow, vyapariFlow, remindersFlow) { u, v, r -> Triple(u, v, r) }
    ) { prof, prods, sales, (udhari, vyapari, reminders) ->
        CloudSnapshotBundle(
            profileResult = prof,
            products = prods,
            sales = sales,
            udhari = udhari,
            vyapari = vyapari,
            reminders = reminders
        )
    }

    val uiState: StateFlow<SuperMartUiState> = combine(
        controls,
        cloudFlow
    ) { ctrl, cloud ->
        SuperMartUiState(
            isLoading = false,
            needsOnboarding = !cloud.profileResult.exists || !cloud.profileResult.setupCompleted,
            cloudError = ctrl.cloudError,
            accountEmail = accountEmail,
            accountDisplayName = accountDisplayName,
            mode = ctrl.mode,
            adminTab = ctrl.adminTab,
            searchQuery = ctrl.searchQuery,
            selectedCategory = ctrl.selectedCategory,
            inventoryFilter = ctrl.inventoryFilter,
            products = cloud.products,
            sales = cloud.sales,
            udhariEntries = cloud.udhari,
            vyapariBills = cloud.vyapari,
            restockReminders = cloud.reminders,
            cartMap = ctrl.cartMap,
            isCartOpen = ctrl.isCartOpen,
            activeInvoiceNumber = ctrl.activeInvoiceNumber,
            activeCustomerName = ctrl.activeCustomerName,
            isScannerOpen = ctrl.isScannerOpen,
            lastScanFeedback = ctrl.lastScanFeedback,
            selectedGstMonthKey = ctrl.selectedGstMonthKey,
            storeProfile = cloud.profileResult.profile
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SuperMartUiState(
            isLoading = true,
            accountEmail = accountEmail,
            accountDisplayName = accountDisplayName
        )
    )

    private fun emitToast(message: String, type: ToastType = ToastType.SUCCESS) {
        _toastEvents.tryEmit(ToastEvent(message, type))
    }

    fun dismissCloudError() {
        controls.value = controls.value.copy(cloudError = null)
    }

    fun completeOnboarding(profile: StoreProfile, loadDemoCatalog: Boolean) {
        viewModelScope.launch {
            repository.setupNewShop(currentUserId, profile, loadDemoCatalog)
                .onSuccess {
                    emitToast(
                        if (loadDemoCatalog) "Cloud shop ready with 30 starter items!"
                        else "Clean cloud shop created — add your first item!"
                    )
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Failed to set up shop.", ToastType.ERROR)
                }
        }
    }

    fun switchMode(mode: AppMode) {
        controls.value = controls.value.copy(
            mode = mode,
            searchQuery = "",
            isCartOpen = false,
            isScannerOpen = false
        )
    }

    fun selectAdminTab(tab: AdminTab) {
        controls.value = controls.value.copy(adminTab = tab, searchQuery = "")
    }

    fun updateSearchQuery(query: String) {
        controls.value = controls.value.copy(searchQuery = query)
    }

    fun selectCategory(category: ProductCategory) {
        controls.value = controls.value.copy(selectedCategory = category)
    }

    fun selectInventoryFilter(filter: InventoryFilter) {
        controls.value = controls.value.copy(inventoryFilter = filter)
    }

    fun setCartOpen(open: Boolean) {
        controls.value = controls.value.copy(isCartOpen = open)
    }

    // Barcode Scanner & Active Bill Controls
    fun openScanner() {
        controls.value = controls.value.copy(isScannerOpen = true, lastScanFeedback = null)
    }

    fun closeScanner() {
        controls.value = controls.value.copy(isScannerOpen = false)
    }

    fun updateActiveCustomerName(name: String) {
        controls.value = controls.value.copy(activeCustomerName = name)
    }

    fun startNewBill() {
        controls.value = controls.value.copy(
            activeInvoiceNumber = generateInvoiceNumber(System.currentTimeMillis()),
            activeCustomerName = "",
            lastScanFeedback = null
        )
        emitToast("Ready for next customer bill", ToastType.INFO)
    }

    fun selectGstMonth(monthKey: String) {
        controls.value = controls.value.copy(selectedGstMonthKey = monthKey)
    }

    fun onBarcodeScanned(rawBarcode: String) {
        val code = rawBarcode.trim()
        if (code.isBlank()) return
        val matchedProduct = uiState.value.products.firstOrNull { it.barcode.equals(code, ignoreCase = true) }
        if (matchedProduct == null) {
            controls.value = controls.value.copy(
                lastScanFeedback = ScanFeedbackState(code, "No inventory item matched this barcode", false)
            )
            emitToast("Barcode $code not found in inventory", ToastType.WARNING)
            return
        }
        if (matchedProduct.stock <= 0) {
            controls.value = controls.value.copy(
                lastScanFeedback = ScanFeedbackState(code, "${matchedProduct.name} is Out of Stock (Khatam)", false)
            )
            emitToast("${matchedProduct.name} is out of stock (Khatam)", ToastType.ERROR)
            return
        }

        val ctrl = controls.value
        viewModelScope.launch {
            repository.recordCounterSale(
                userId = currentUserId,
                product = matchedProduct,
                quantity = 1,
                invoiceNumber = ctrl.activeInvoiceNumber,
                customerName = ctrl.activeCustomerName.ifBlank { "Walk-in Customer" }
            ).onSuccess { sale ->
                if (sale != null) {
                    val left = (matchedProduct.stock - 1).coerceAtLeast(0)
                    controls.value = controls.value.copy(
                        lastScanFeedback = ScanFeedbackState(code, "Added ${matchedProduct.name} • Stock left: $left", true)
                    )
                    emitToast("Scanned ${matchedProduct.name} • Stock now $left")
                } else {
                    controls.value = controls.value.copy(
                        lastScanFeedback = ScanFeedbackState(code, "Could not deduct stock for ${matchedProduct.name}", false)
                    )
                }
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Failed to record scanned item", ToastType.ERROR)
            }
        }
    }

    fun undoActiveBillLine(sale: SaleEntity) {
        viewModelScope.launch {
            repository.undoSaleLine(currentUserId, sale.id)
                .onSuccess { undone ->
                    if (undone != null) {
                        emitToast("Removed ${undone.productName} & restored +${undone.quantity} stock", ToastType.INFO)
                    }
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Could not undo sale line", ToastType.ERROR)
                }
        }
    }

    // Shopping Cart Actions
    fun addToCart(product: ProductEntity) {
        if (product.stock <= 0) {
            emitToast("${product.name} is currently out of stock (Khatam)", ToastType.WARNING)
            return
        }
        val current = controls.value.cartMap.toMutableMap()
        val existing = current[product.id] ?: 0
        if (existing >= product.stock) {
            emitToast("Only ${product.stock} left in stock for ${product.name}", ToastType.WARNING)
            return
        }
        current[product.id] = existing + 1
        controls.value = controls.value.copy(cartMap = current)
        if (existing == 0) emitToast("Added ${product.name} to cart")
    }

    fun decrementFromCart(productId: Long) {
        val current = controls.value.cartMap.toMutableMap()
        val existing = current[productId] ?: return
        if (existing <= 1) current.remove(productId) else current[productId] = existing - 1
        controls.value = controls.value.copy(cartMap = current)
    }

    fun clearCart() {
        controls.value = controls.value.copy(cartMap = emptyMap())
        emitToast("Cart cleared", ToastType.INFO)
    }

    // Inventory Actions
    fun adjustStock(product: ProductEntity, delta: Int) {
        viewModelScope.launch {
            repository.adjustStock(currentUserId, product.id, delta)
                .onSuccess { newQty ->
                    val statusNote = when {
                        newQty == 0 -> " (Now KHATAM!)"
                        newQty < product.minStock && delta < 0 -> " (Low Stock)"
                        else -> ""
                    }
                    emitToast(
                        "${product.name}: stock $newQty$statusNote",
                        if (newQty == 0) ToastType.WARNING else ToastType.INFO
                    )
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Stock update failed", ToastType.ERROR)
                }
        }
    }

    fun restockProductToTarget(product: ProductEntity, addQty: Int) {
        adjustStock(product, addQty.coerceAtLeast(1))
    }

    fun restockAllLowItems() {
        val list = uiState.value.reorderProducts
        if (list.isEmpty()) return
        viewModelScope.launch {
            repository.restockAllLowItems(currentUserId, list)
                .onSuccess { count ->
                    emitToast("Restocked $count Khatam / low-stock items to target!")
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Bulk restock failed", ToastType.ERROR)
                }
        }
    }

    // Restock Reminders Actions
    fun addRestockReminder(product: ProductEntity, targetQty: Int, note: String, reminderDateMillis: Long) {
        viewModelScope.launch {
            repository.addRestockReminder(currentUserId, product, targetQty, note, reminderDateMillis)
                .onSuccess { emitToast("Reminder saved for ${product.name}") }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Could not save reminder", ToastType.ERROR) }
        }
    }

    fun completeRestockReminder(reminder: RestockReminderUi) {
        viewModelScope.launch {
            repository.completeRestockReminder(currentUserId, reminder)
                .onSuccess { emitToast("Restocked +${reminder.targetQty} ${reminder.productName}!") }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Could not update reminder", ToastType.ERROR) }
        }
    }

    fun deleteRestockReminder(reminder: RestockReminderUi) {
        viewModelScope.launch {
            repository.deleteRestockReminder(currentUserId, reminder.docId)
                .onSuccess { emitToast("Reminder removed", ToastType.INFO) }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Could not delete reminder", ToastType.ERROR) }
        }
    }

    fun addProduct(
        name: String,
        brand: String,
        unit: String,
        category: ProductCategory,
        mrp: Double,
        sellPrice: Double,
        wholesaleCost: Double,
        stock: Int,
        minStock: Int,
        dealTag: String,
        barcode: String = "",
        gstRate: Double = 5.0
    ) {
        viewModelScope.launch {
            repository.addProduct(
                currentUserId,
                ProductEntity(
                    name = name.trim(),
                    brand = brand.trim().ifBlank { "Local" },
                    unit = unit.trim().ifBlank { "1 unit" },
                    category = category.displayName,
                    mrp = mrp.coerceAtLeast(sellPrice),
                    sellPrice = sellPrice,
                    wholesaleCost = wholesaleCost,
                    stock = stock.coerceAtLeast(0),
                    minStock = minStock.coerceAtLeast(1),
                    dealTag = dealTag.trim(),
                    barcode = barcode.trim(),
                    gstRate = gstRate
                )
            ).onSuccess {
                emitToast("Added \"$name\" to cloud inventory")
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Failed to add product", ToastType.ERROR)
            }
        }
    }

    fun updateStoreProfile(profile: StoreProfile) {
        viewModelScope.launch {
            repository.saveStoreProfile(currentUserId, profile, setupCompleted = true)
                .onSuccess { emitToast("Shop address & details saved to cloud!") }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Failed to save store details", ToastType.ERROR) }
        }
    }

    fun updateProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.updateProduct(currentUserId, product)
                .onSuccess { emitToast("Updated \"${product.name}\"") }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Failed to update product", ToastType.ERROR) }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(currentUserId, product.id)
                .onSuccess {
                    val nextCart = controls.value.cartMap - product.id
                    controls.value = controls.value.copy(cartMap = nextCart)
                    emitToast("Removed \"${product.name}\"", ToastType.INFO)
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Failed to delete product", ToastType.ERROR)
                }
        }
    }

    // Counter Billing Action
    fun recordCounterSale(product: ProductEntity, quantity: Int) {
        viewModelScope.launch {
            val ctrl = controls.value
            repository.recordCounterSale(
                userId = currentUserId,
                product = product,
                quantity = quantity,
                invoiceNumber = ctrl.activeInvoiceNumber,
                customerName = ctrl.activeCustomerName.ifBlank { "Walk-in Customer" }
            ).onSuccess { recorded ->
                if (recorded != null) {
                    emitToast("Added $quantity× ${product.name} • Profit +${formatInr(recorded.netProfit)}")
                } else {
                    emitToast("Insufficient stock for ${product.name}", ToastType.ERROR)
                }
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Failed to record sale", ToastType.ERROR)
            }
        }
    }

    // Udhari Khata Actions
    fun addUdhariEntry(
        customerName: String,
        mobileNumber: String,
        itemsNote: String,
        totalGiven: Double,
        initialPaid: Double
    ) {
        viewModelScope.launch {
            repository.addUdhari(
                currentUserId,
                UdhariEntity(
                    customerName = customerName.trim(),
                    mobileNumber = mobileNumber.filter { it.isDigit() }.takeLast(10),
                    itemsNote = itemsNote.trim(),
                    totalGiven = totalGiven,
                    amountPaid = initialPaid.coerceIn(0.0, totalGiven),
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            ).onSuccess {
                emitToast("Udhari entry saved for $customerName")
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Failed to save Udhari", ToastType.ERROR)
            }
        }
    }

    fun updateUdhariEntry(entry: UdhariEntity) {
        viewModelScope.launch {
            repository.updateUdhari(currentUserId, entry)
                .onSuccess { emitToast("Updated Udhari for ${entry.customerName}") }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Failed to update Udhari", ToastType.ERROR) }
        }
    }

    fun addMoreUdhariToCustomer(entry: UdhariEntity, extraAmount: Double, note: String) {
        val mergedNote = if (note.isBlank()) entry.itemsNote else "${entry.itemsNote} • ${note.trim()}"
        updateUdhariEntry(
            entry.copy(
                totalGiven = entry.totalGiven + extraAmount,
                itemsNote = mergedNote,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        )
    }

    fun recordUdhariPayment(entry: UdhariEntity, amountReceived: Double) {
        val newPaid = (entry.amountPaid + amountReceived).coerceAtMost(entry.totalGiven)
        val remaining = (entry.totalGiven - newPaid).coerceAtLeast(0.0)
        viewModelScope.launch {
            repository.updateUdhari(
                currentUserId,
                entry.copy(amountPaid = newPaid, lastUpdatedMillis = System.currentTimeMillis())
            ).onSuccess {
                emitToast(
                    if (remaining == 0.0) "${entry.customerName}'s Udhari fully settled!"
                    else "Received ${formatInr(amountReceived)} • Due ${formatInr(remaining)}"
                )
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Payment update failed", ToastType.ERROR)
            }
        }
    }

    fun deleteUdhari(entry: UdhariEntity) {
        viewModelScope.launch {
            repository.deleteUdhari(currentUserId, entry.id)
                .onSuccess { emitToast("Removed ${entry.customerName} from ledger", ToastType.INFO) }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Delete failed", ToastType.ERROR) }
        }
    }

    // Vyapari Bill Actions
    fun addVyapariBill(
        agencyName: String,
        phone: String,
        billNumber: String,
        billDateMillis: Long,
        dueDateMillis: Long,
        totalAmount: Double,
        amountPaid: Double,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addVyapariBill(
                currentUserId,
                VyapariBillEntity(
                    agencyName = agencyName.trim(),
                    contactPhone = phone.filter { it.isDigit() }.takeLast(10),
                    billNumber = billNumber.trim(),
                    billDateMillis = billDateMillis,
                    dueDateMillis = dueDateMillis,
                    totalAmount = totalAmount,
                    amountPaid = amountPaid.coerceIn(0.0, totalAmount),
                    notes = notes.trim()
                )
            ).onSuccess {
                emitToast("Saved bill from $agencyName")
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Failed to save bill", ToastType.ERROR)
            }
        }
    }

    fun updateVyapariBill(bill: VyapariBillEntity) {
        viewModelScope.launch {
            repository.updateVyapariBill(currentUserId, bill)
                .onSuccess { emitToast("Updated bill from ${bill.agencyName}") }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Failed to update bill", ToastType.ERROR) }
        }
    }

    fun recordVyapariPayment(bill: VyapariBillEntity, amountPaidNow: Double) {
        val newPaid = (bill.amountPaid + amountPaidNow).coerceAtMost(bill.totalAmount)
        val remaining = (bill.totalAmount - newPaid).coerceAtLeast(0.0)
        viewModelScope.launch {
            repository.updateVyapariBill(currentUserId, bill.copy(amountPaid = newPaid))
                .onSuccess {
                    emitToast(
                        if (remaining == 0.0) "Bill paid in full to ${bill.agencyName}!"
                        else "Paid ${formatInr(amountPaidNow)} • Balance ${formatInr(remaining)}"
                    )
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Payment update failed", ToastType.ERROR)
                }
        }
    }

    fun deleteVyapariBill(bill: VyapariBillEntity) {
        viewModelScope.launch {
            repository.deleteVyapariBill(currentUserId, bill.id)
                .onSuccess { emitToast("Removed bill from ${bill.agencyName}", ToastType.INFO) }
                .onFailure { err -> emitToast(err.localizedMessage ?: "Delete failed", ToastType.ERROR) }
        }
    }

    fun recordWholesalePurchase(
        agencyName: String,
        contactPhone: String,
        billNumber: String,
        billDateMillis: Long,
        dueDateMillis: Long,
        amountPaid: Double,
        extraNotes: String,
        lines: List<WholesalePurchaseLine>
    ) {
        viewModelScope.launch {
            repository.recordWholesalePurchase(
                userId = currentUserId,
                agencyName = agencyName,
                contactPhone = contactPhone,
                billNumber = billNumber,
                billDateMillis = billDateMillis,
                dueDateMillis = dueDateMillis,
                amountPaid = amountPaid,
                extraNotes = extraNotes,
                lines = lines
            ).onSuccess {
                val units = lines.sumOf { it.quantity }
                emitToast("Added +$units units to stock & logged bill from $agencyName!")
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Wholesale purchase failed", ToastType.ERROR)
            }
        }
    }

    // Message Builders
    fun buildInvoiceWhatsAppMessage(invoice: InvoiceSummary): String {
        val profile = uiState.value.storeProfile
        return buildString {
            appendLine("🧾 *${profile.storeName.ifBlank { "MKmart" }} — Tax Bill*")
            if (profile.fullAddress.isNotBlank()) appendLine("📍 ${profile.fullAddress}")
            if (profile.phoneNumber.isNotBlank()) appendLine("📞 +91 ${profile.phoneNumber}")
            if (profile.gstin.isNotBlank()) appendLine("GSTIN: ${profile.gstin}")
            appendLine("-------------------------")
            appendLine("Bill No: ${invoice.invoiceNumber}")
            appendLine("Customer: ${invoice.customerName.ifBlank { "Walk-in Customer" }}")
            appendLine("Date: ${formatTimeShort(invoice.timestampMillis)}")
            appendLine("-------------------------")
            invoice.lines.forEachIndexed { idx, line ->
                appendLine("${idx + 1}. ${line.productName} — ${line.quantity} × ${formatInr(line.unitSellPrice)} = ${formatInr(line.revenue)}")
            }
            appendLine("-------------------------")
            appendLine("Taxable: ${formatInr(invoice.totalTaxable, showDecimals = true)}")
            appendLine("CGST + SGST: ${formatInr(invoice.totalGst, showDecimals = true)}")
            appendLine("*GRAND TOTAL: ${formatInr(invoice.totalAmount, showDecimals = true)}*")
            if (profile.upiId.isNotBlank()) appendLine("Pay via UPI: ${profile.upiId}")
            appendLine()
            append(profile.receiptFooter.ifBlank { "Thank you for shopping with us! Visit again." })
        }
    }
    fun buildCartWhatsAppMessage(customerName: String = ""): String {
        val state = uiState.value
        val profile = state.storeProfile
        val items = state.cartItems
        return buildString {
            appendLine("🛒 *${profile.storeName} Order*")
            if (profile.fullAddress.isNotBlank()) appendLine("📍 ${profile.fullAddress}")
            if (customerName.isNotBlank()) appendLine("Customer: $customerName")
            appendLine("-------------------------")
            items.forEachIndexed { idx, item ->
                appendLine("${idx + 1}. ${item.product.name} (${item.product.unit}) × ${item.quantity} = ${formatInr(item.linePrice)}")
            }
            appendLine("-------------------------")
            appendLine("MRP Total: ${formatInr(state.cartTotalMrp)}")
            appendLine("You Save: ${formatInr(state.cartTotalSavings)} 🎉")
            appendLine("*Final Payable: ${formatInr(state.cartTotalPrice)}*")
            if (profile.upiId.isNotBlank()) appendLine("UPI Payment: ${profile.upiId}")
            appendLine()
            append("Please confirm delivery / pickup time. Thank you!")
        }
    }

    fun buildWholesaleOrderMessage(): String {
        val profile = uiState.value.storeProfile
        val reorder = uiState.value.reorderProducts
        if (reorder.isEmpty()) {
            return "${profile.storeName}: All stock levels are currently healthy! No urgent reorder required."
        }
        val khatam = reorder.filter { it.stockStatus == StockStatus.KHATAM }
        val low = reorder.filter { it.stockStatus == StockStatus.LOW_STOCK }
        return buildString {
            appendLine("📦 *${profile.storeName} — Wholesale Restock Order*")
            if (profile.fullAddress.isNotBlank()) appendLine("Delivery: ${profile.fullAddress}")
            if (profile.phoneNumber.isNotBlank()) appendLine("Contact: +91 ${profile.phoneNumber}")
            appendLine("Date: ${formatShortDate(System.currentTimeMillis())}")
            if (khatam.isNotEmpty()) {
                appendLine()
                appendLine("🔴 *URGENT / KHATAM (0 Stock):*")
                khatam.forEachIndexed { i, p ->
                    appendLine("${i + 1}. ${p.name} (${p.unit}) — Order Qty: *${p.orderQtyNeeded}*")
                }
            }
            if (low.isNotEmpty()) {
                appendLine()
                appendLine("🟡 *LOW STOCK (Below Min):*")
                low.forEachIndexed { i, p ->
                    appendLine("${i + 1}. ${p.name} (${p.unit}) — Have ${p.stock}, Order Qty: *${p.orderQtyNeeded}*")
                }
            }
            val estTotal = reorder.sumOf { it.orderQtyNeeded * it.wholesaleCost }
            appendLine()
            appendLine("Estimated Order Value: *${formatInr(estTotal)}*")
            append("Please confirm availability & dispatch.")
        }
    }

    fun buildUdhariReminderMessage(entry: UdhariEntity): String {
        val profile = uiState.value.storeProfile
        return buildString {
            appendLine("Namaste ${entry.customerName} ji,")
            appendLine()
            appendLine("This is a gentle reminder from *${profile.storeName}* regarding your pending Udhari Khata balance:")
            appendLine("• Total Khata: ${formatInr(entry.totalGiven)}")
            appendLine("• Paid so far: ${formatInr(entry.amountPaid)}")
            appendLine("• *Pending Balance: ${formatInr(entry.pendingBalance)}*")
            if (entry.itemsNote.isNotBlank()) appendLine("• Note: ${entry.itemsNote}")
            if (profile.upiId.isNotBlank()) appendLine("• Pay via UPI: *${profile.upiId}*")
            appendLine()
            append("Kindly clear the balance at your convenience. ${profile.fullAddress.takeIf { it.isNotBlank() }?.let { "($it)" } ?: ""} Thank you! 🙏")
        }
    }

    fun buildSelectedMonthGstCsv(): String {
        val state = uiState.value
        return ReportExportHelper.generateMonthlyGstCsv(
            monthLabel = state.selectedMonthOption.fullLabel,
            sales = state.gstSalesForSelectedMonth,
            storeProfile = state.storeProfile
        )
    }

    fun buildMonthlyFullReportCsv(): String {
        val state = uiState.value
        return ReportExportHelper.generateMonthlyFullReportCsv(
            monthLabel = state.selectedMonthOption.fullLabel,
            sales = state.gstSalesForSelectedMonth,
            products = state.products,
            udhariPending = state.totalUdhariPending,
            vyapariDue = state.totalVyapariDue,
            storeProfile = state.storeProfile
        )
    }

    suspend fun buildBackupJson(): String {
        val state = uiState.value
        return repository.exportBackupJson(state.products, state.sales, state.udhariEntries, state.vyapariBills)
    }

    fun notifyBackupExported() = emitToast("JSON backup exported successfully!")
    fun notifyPdfSaved(invoiceNo: String) = emitToast("Saved PDF receipt for $invoiceNo")
    fun notifyGstCsvSaved(monthLabel: String) = emitToast("Exported GST CSV for $monthLabel")
    fun notifyMonthlyPdfSaved(monthLabel: String) = emitToast("Saved Monthly PDF Report for $monthLabel")
    fun notifyMonthlyCsvSaved(monthLabel: String) = emitToast("Exported Monthly Report CSV for $monthLabel")

    fun restoreFromJson(json: String) {
        viewModelScope.launch {
            repository.restoreBackupJson(currentUserId, json)
                .onSuccess { payload ->
                    controls.value = controls.value.copy(cartMap = emptyMap())
                    emitToast("Restored ${payload.products.size} items, ${payload.udhariEntries.size} Udhari & ${payload.vyapariBills.size} bills to cloud!")
                }
                .onFailure { err ->
                    emitToast("Restore failed: ${err.message ?: "Invalid JSON"}", ToastType.ERROR)
                }
        }
    }

    fun startFreshTransactions() {
        viewModelScope.launch {
            repository.clearDemoTransactions(currentUserId)
                .onSuccess {
                    controls.value = controls.value.copy(
                        activeInvoiceNumber = generateInvoiceNumber(System.currentTimeMillis()),
                        activeCustomerName = "",
                        lastScanFeedback = null
                    )
                    emitToast("Demo bills, Udhari & Vyapari cleared — ready for Day 1!")
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Clear failed", ToastType.ERROR)
                }
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.seedDemoData(currentUserId)
                .onSuccess {
                    controls.value = controls.value.copy(
                        cartMap = emptyMap(),
                        selectedCategory = ProductCategory.ALL,
                        searchQuery = "",
                        activeInvoiceNumber = generateInvoiceNumber(),
                        activeCustomerName = ""
                    )
                    emitToast("Fresh demo data loaded into your cloud shop!", ToastType.INFO)
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Reload demo failed", ToastType.ERROR)
                }
        }
    }

    fun notifyInfo(message: String) = emitToast(message, ToastType.INFO)
    fun notifyError(message: String) = emitToast(message, ToastType.ERROR)

    private companion object {
        const val TAG = "SuperMartVM"
    }
}
