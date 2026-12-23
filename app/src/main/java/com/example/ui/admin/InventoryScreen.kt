package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ProductCategory
import com.example.data.model.ProductEntity
import com.example.data.model.StockStatus
import com.example.data.model.formatInr
import com.example.ui.InventoryFilter
import com.example.ui.SuperMartUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InstantSearchBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.categoryVisualFor
import com.example.ui.theme.SuperMartTheme

@Composable
fun InventoryScreen(
    state: SuperMartUiState,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (InventoryFilter) -> Unit,
    onAdjustStock: (ProductEntity, Int) -> Unit,
    onAddProduct: (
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
        barcode: String,
        gstRate: Double
    ) -> Unit,
    onUpdateProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onCopyWholesaleOrder: () -> Unit,
    onSendWholesaleWhatsApp: () -> Unit,
    onOpenRestockReminders: () -> Unit = {},
    onRestockToTarget: (ProductEntity, Int) -> Unit = { p, qty -> onAdjustStock(p, qty) },
    onOpenWholesalePurchase: () -> Unit = {},
    onEditStoreDetails: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    var showAddDialog by remember { mutableStateOf(false) }
    var editCandidate by remember { mutableStateOf<ProductEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<ProductEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Priority Khatam & Low Stock Alert Banner
        if (state.khatamProducts.isNotEmpty() || state.lowStockProducts.isNotEmpty()) {
            item {
                PriorityAlertBanner(
                    khatamItems = state.khatamProducts,
                    lowItems = state.lowStockProducts,
                    onFilterKhatam = { onSelectFilter(InventoryFilter.KHATAM) },
                    onOpenReminders = onOpenRestockReminders,
                    onSendWhatsApp = onSendWholesaleWhatsApp
                )
            }
        }

        // Top Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_product_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Product", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onOpenWholesalePurchase,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("inventory_stockin_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = sem.profitDark, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Wholesale In", style = MaterialTheme.typography.labelLarge)
                    }
                }
                OutlinedButton(
                    onClick = onCopyWholesaleOrder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("copy_wholesale_order_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, sem.border)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy wholesale order list", modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Wholesale Order List (WhatsApp)", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Search
        item {
            InstantSearchBar(
                query = state.searchQuery,
                onQueryChange = onSearchChange,
                placeholder = "Search inventory items or categories..."
            )
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val counts = mapOf(
                    InventoryFilter.ALL to state.products.size,
                    InventoryFilter.KHATAM to state.khatamProducts.size,
                    InventoryFilter.LOW to state.lowStockProducts.size,
                    InventoryFilter.HEALTHY to (state.products.size - state.reorderProducts.size)
                )
                InventoryFilter.entries.forEach { filter ->
                    val selected = state.inventoryFilter == filter
                    val chipColor = when {
                        selected && filter == InventoryFilter.KHATAM -> sem.danger
                        selected && filter == InventoryFilter.LOW -> sem.warningDark
                        selected && filter == InventoryFilter.HEALTHY -> sem.profitDark
                        selected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectFilter(filter) },
                        shape = RoundedCornerShape(999.dp),
                        color = chipColor,
                        border = BorderStroke(1.dp, if (selected) chipColor else sem.border)
                    ) {
                        Text(
                            text = "${filter.label} (${counts[filter] ?: 0})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        val itemsList = state.inventoryProducts
        if (itemsList.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Inventory2,
                    title = "No inventory items here",
                    subtitle = "Switch filters or tap Add New Product to stock up."
                )
            }
        } else {
            items(itemsList, key = { it.id }) { product ->
                InventoryProductCard(
                    product = product,
                    onAdjustStock = { delta -> onAdjustStock(product, delta) },
                    onRestockToTarget = { qty -> onRestockToTarget(product, qty) },
                    onEditClick = { editCandidate = product },
                    onDeleteClick = { deleteCandidate = product }
                )
            }
        }

        // Compact Shop Address & Details Footer
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = sem.surfaceSubtle,
                border = BorderStroke(1.dp, sem.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.storeProfile.storeName.ifBlank { "MKmart" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = state.storeProfile.fullAddress.ifBlank { "Tap Edit to add your shop address" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.storeProfile.phoneNumber.isNotBlank()) {
                            Text(
                                text = "Ph: +91 ${state.storeProfile.phoneNumber} • ${state.storeProfile.openHours}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = onEditStoreDetails) {
                        Text("Edit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddProductDialog(
            editingProduct = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, brand, unit, cat, mrp, sell, cost, stock, minStock, tag, barcode, gst ->
                onAddProduct(name, brand, unit, cat, mrp, sell, cost, stock, minStock, tag, barcode, gst)
                showAddDialog = false
            }
        )
    }

    editCandidate?.let { existing ->
        AddProductDialog(
            editingProduct = existing,
            onDismiss = { editCandidate = null },
            onSave = { name, brand, unit, cat, mrp, sell, cost, stock, minStock, tag, barcode, gst ->
                onUpdateProduct(
                    existing.copy(
                        name = name.trim(),
                        brand = brand.trim().ifBlank { "Local" },
                        unit = unit.trim().ifBlank { "1 unit" },
                        category = cat.displayName,
                        mrp = mrp.coerceAtLeast(sell),
                        sellPrice = sell,
                        wholesaleCost = cost,
                        stock = stock.coerceAtLeast(0),
                        minStock = minStock.coerceAtLeast(1),
                        dealTag = tag.trim(),
                        barcode = barcode.trim(),
                        gstRate = gst
                    )
                )
                editCandidate = null
            }
        )
    }

    deleteCandidate?.let { product ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Remove Product?") },
            text = { Text("Delete \"${product.name}\" from inventory? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(product)
                        deleteCandidate = null
                    }
                ) {
                    Text("Delete", color = sem.dangerDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PriorityAlertBanner(
    khatamItems: List<ProductEntity>,
    lowItems: List<ProductEntity>,
    onFilterKhatam: () -> Unit,
    onOpenReminders: () -> Unit,
    onSendWhatsApp: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    val hasKhatam = khatamItems.isNotEmpty()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (hasKhatam) sem.dangerSoft else sem.warningSoft,
        border = BorderStroke(1.dp, if (hasKhatam) sem.dangerBorder else sem.warningBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Stock Alert",
                    tint = if (hasKhatam) sem.dangerDark else sem.warningDark,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (hasKhatam) {
                        "KHATAM ALERT: ${khatamItems.size} Finished • ${lowItems.size} Low"
                    } else {
                        "LOW STOCK ALERT: ${lowItems.size} items need reorder"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (hasKhatam) sem.dangerDark else sem.warningDark,
                    modifier = Modifier.weight(1f)
                )
            }

            if (khatamItems.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                khatamItems.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "• ${item.name} (${item.unit})",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = sem.dangerDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Order ${item.orderQtyNeeded}",
                            style = MaterialTheme.typography.labelSmall,
                            color = sem.dangerDark
                        )
                    }
                }
            }

            if (lowItems.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = sem.warningSoft,
                    border = BorderStroke(1.dp, sem.warningBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Low: " + lowItems.take(3).joinToString(", ") { "${it.name.split(" ").take(2).joinToString(" ")} (${it.stock})" } +
                            if (lowItems.size > 3) " +${lowItems.size - 3} more" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = sem.warningDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSendWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("whatsapp_wholesale_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasKhatam) sem.dangerDark else sem.warningDark,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp Order", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenReminders,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_restock_reminders_banner_btn"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (hasKhatam) sem.dangerBorder else sem.warningBorder)
                ) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (hasKhatam) sem.dangerDark else sem.warningDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Restock Alerts",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (hasKhatam) sem.dangerDark else sem.warningDark
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryProductCard(
    product: ProductEntity,
    onAdjustStock: (Int) -> Unit,
    onRestockToTarget: (Int) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    val visual = categoryVisualFor(product.category)
    val borderColor = when (product.stockStatus) {
        StockStatus.KHATAM -> sem.dangerBorder
        StockStatus.LOW_STOCK -> sem.warningBorder
        StockStatus.IN_STOCK -> sem.border
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_card_${product.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(visual.background),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("${product.category} • ${product.unit} • GST ${product.gstRate.toInt()}%")
                            if (product.barcode.isNotBlank()) append("\nBarcode: ${product.barcode}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onEditClick)
                            .testTag("edit_product_${product.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = sem.royalSoft,
                        border = BorderStroke(1.dp, sem.royalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit product",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete product",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Metrics Grid
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = sem.surfaceSubtle,
                border = BorderStroke(1.dp, sem.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniMetric("Buy Cost", formatInr(product.wholesaleCost))
                    MiniMetric("Sell Price", formatInr(product.sellPrice))
                    MiniMetric("Profit/Unit", "+${formatInr(product.unitProfit)}", valueColor = sem.profitDark)
                    MiniMetric(
                        "Order Qty",
                        if (product.orderQtyNeeded > 0) "${product.orderQtyNeeded}" else "—",
                        valueColor = if (product.orderQtyNeeded > 0) sem.dangerDark else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bottom Stock Row with -1 / +1 buttons (48dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusBadge(status = product.stockStatus, compact = true)
                        if (product.orderQtyNeeded > 0) {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onRestockToTarget(product.orderQtyNeeded) }
                                    .testTag("quick_restock_${product.id}"),
                                shape = RoundedCornerShape(999.dp),
                                color = sem.profitSoft,
                                border = BorderStroke(1.dp, sem.profitBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = sem.profitDark, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "Restock +${product.orderQtyNeeded}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = sem.profitDark
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Min Required: ${product.minStock}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = sem.surfaceMuted,
                    border = BorderStroke(1.dp, sem.border)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAdjustStock(-1) }
                                .testTag("stock_minus_${product.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease stock", modifier = Modifier.size(18.dp))
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Text(
                                text = "${product.stock}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = when (product.stockStatus) {
                                    StockStatus.KHATAM -> sem.dangerDark
                                    StockStatus.LOW_STOCK -> sem.warningDark
                                    StockStatus.IN_STOCK -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = "in stock",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAdjustStock(1) }
                                .testTag("stock_plus_${product.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase stock", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}

@Composable
private fun AddProductDialog(
    editingProduct: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (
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
        barcode: String,
        gstRate: Double
    ) -> Unit
) {
    var name by remember { mutableStateOf(editingProduct?.name ?: "") }
    var brand by remember { mutableStateOf(editingProduct?.brand ?: "") }
    var unit by remember { mutableStateOf(editingProduct?.unit ?: "1 kg") }
    var category by remember { mutableStateOf(editingProduct?.let { ProductCategory.fromStored(it.category) } ?: ProductCategory.GRAINS) }
    var mrp by remember { mutableStateOf(editingProduct?.mrp?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var sellPrice by remember { mutableStateOf(editingProduct?.sellPrice?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var wholesaleCost by remember { mutableStateOf(editingProduct?.wholesaleCost?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var stock by remember { mutableStateOf(editingProduct?.stock?.toString() ?: "10") }
    var minStock by remember { mutableStateOf(editingProduct?.minStock?.toString() ?: "5") }
    var dealTag by remember { mutableStateOf(editingProduct?.dealTag ?: "DMart Deal") }
    var barcode by remember { mutableStateOf(editingProduct?.barcode ?: "") }
    var gstRate by remember { mutableStateOf(editingProduct?.gstRate?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "5") }

    val sellVal = sellPrice.toDoubleOrNull()
    val costVal = wholesaleCost.toDoubleOrNull()
    val mrpVal = mrp.toDoubleOrNull() ?: sellVal ?: 0.0
    val canSave = name.isNotBlank() && sellVal != null && sellVal > 0 && costVal != null && costVal >= 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (editingProduct == null) "Add New Product" else "Edit Product",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Pack Size") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProductCategory.selectableCategories.forEach { cat ->
                        val selected = cat == category
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { category = cat },
                            color = if (selected) MaterialTheme.colorScheme.primary else SuperMartTheme.semantic.surfaceMuted,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = cat.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wholesaleCost,
                        onValueChange = { wholesaleCost = it },
                        label = { Text("Buy ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellPrice,
                        onValueChange = { sellPrice = it },
                        label = { Text("Sell ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mrp,
                        onValueChange = { mrp = it },
                        label = { Text("MRP ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it },
                        label = { Text("Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStock,
                        onValueChange = { minStock = it },
                        label = { Text("Min Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text("Barcode (EAN-13)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = gstRate,
                        onValueChange = { gstRate = it },
                        label = { Text("GST %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = dealTag,
                    onValueChange = { dealTag = it },
                    label = { Text("Deal Tag (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSave) {
                        onSave(
                            name, brand, unit, category,
                            mrpVal, sellVal ?: 0.0, costVal ?: 0.0,
                            stock.toIntOrNull() ?: 0,
                            minStock.toIntOrNull() ?: 5,
                            dealTag,
                            barcode,
                            gstRate.toDoubleOrNull()?.coerceIn(0.0, 28.0) ?: 5.0
                        )
                    }
                },
                enabled = canSave
            ) {
                Text("Save Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
