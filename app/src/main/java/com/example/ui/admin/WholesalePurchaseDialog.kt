package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.cloud.WholesalePurchaseLine
import com.example.data.model.ProductEntity
import com.example.data.model.StockStatus
import com.example.data.model.daysFromNowMillis
import com.example.data.model.formatInr
import com.example.data.model.startOfTodayMillis
import com.example.ui.theme.SuperMartTheme

@Composable
fun WholesalePurchaseDialog(
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onSavePurchase: (
        agencyName: String,
        phone: String,
        billNumber: String,
        billDateMillis: Long,
        dueDateMillis: Long,
        amountPaid: Double,
        notes: String,
        lines: List<WholesalePurchaseLine>
    ) -> Unit
) {
    val sem = SuperMartTheme.semantic
    var agency by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var billNo by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("0") }
    var extraNote by remember { mutableStateOf("") }
    var dueOffsetDays by remember { mutableIntStateOf(15) }

    // Line-item picker state
    var pickerExpanded by remember { mutableStateOf(false) }
    val sortedProducts = remember(products) {
        products.sortedWith(compareBy<ProductEntity> { it.stockStatus == StockStatus.IN_STOCK }.thenBy { it.name.lowercase() })
    }
    var selectedProduct by remember(sortedProducts) { mutableStateOf(sortedProducts.firstOrNull()) }
    var qtyText by remember { mutableStateOf("10") }
    var unitCostText by remember(selectedProduct) {
        mutableStateOf(
            selectedProduct?.wholesaleCost?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: ""
        )
    }

    val cartLines = remember { mutableStateListOf<WholesalePurchaseLine>() }
    val grandTotal = cartLines.sumOf { it.lineTotal }
    val paidVal = (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, grandTotal)
    val balanceDue = (grandTotal - paidVal).coerceAtLeast(0.0)
    val canSave = agency.isNotBlank() && cartLines.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Wholesale Purchase", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Adds bought stock to inventory + logs Vyapari bill",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Supplier details
                OutlinedTextField(
                    value = agency,
                    onValueChange = { agency = it },
                    label = { Text("Big Vyapari / Wholesale Market Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("purchase_agency_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = billNo,
                        onValueChange = { billNo = it },
                        label = { Text("Bill No.") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Product picker box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = sem.royalSoft.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, sem.royalBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                "Add Purchased Item to Stock",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (sortedProducts.isEmpty()) {
                            Text(
                                "Add products in Inventory first before logging wholesale stock-in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { pickerExpanded = true }
                                        .testTag("purchase_product_picker"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, sem.border)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = selectedProduct?.name ?: "Select item",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            selectedProduct?.let { p ->
                                                Text(
                                                    text = "In stock: ${p.stock} • Need: +${p.orderQtyNeeded} • Buy ${formatInr(p.wholesaleCost)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (p.stock == 0) sem.dangerDark else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Pick item")
                                    }
                                }
                                DropdownMenu(
                                    expanded = pickerExpanded,
                                    onDismissRequest = { pickerExpanded = false },
                                    modifier = Modifier.heightIn(max = 260.dp)
                                ) {
                                    sortedProducts.forEach { p ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    val statusLabel = when (p.stockStatus) {
                                                        StockStatus.KHATAM -> "Khatam"
                                                        StockStatus.LOW_STOCK -> "Low Stock"
                                                        StockStatus.IN_STOCK -> "In Stock"
                                                    }
                                                    Text(
                                                        "$statusLabel (${p.stock}/${p.minStock}) • ${formatInr(p.wholesaleCost)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (p.stock == 0) sem.dangerDark else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            },
                                            onClick = {
                                                selectedProduct = p
                                                val suggested = if (p.orderQtyNeeded > 0) p.orderQtyNeeded else 10
                                                qtyText = suggested.toString()
                                                pickerExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = qtyText,
                                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Qty Bought") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = unitCostText,
                                    onValueChange = { unitCostText = it },
                                    label = { Text("Buy Rate ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val p = selectedProduct ?: return@OutlinedButton
                                    val qty = qtyText.toIntOrNull()?.coerceAtLeast(1) ?: return@OutlinedButton
                                    val cost = unitCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: p.wholesaleCost
                                    val existingIdx = cartLines.indexOfFirst { it.product.id == p.id }
                                    if (existingIdx >= 0) {
                                        val prev = cartLines[existingIdx]
                                        cartLines[existingIdx] = prev.copy(quantity = prev.quantity + qty, unitCost = cost)
                                    } else {
                                        cartLines.add(WholesalePurchaseLine(product = p, quantity = qty, unitCost = cost))
                                    }
                                    // Auto-advance picker to next low-stock item if available
                                    val remaining = sortedProducts.firstOrNull { cand ->
                                        cand.stockStatus != StockStatus.IN_STOCK && cartLines.none { it.product.id == cand.id }
                                    }
                                    if (remaining != null) {
                                        selectedProduct = remaining
                                        qtyText = remaining.orderQtyNeeded.coerceAtLeast(10).toString()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("purchase_add_line_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Add Item to Purchase Bill", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Selected Purchased Items List
                if (cartLines.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Items Buying (${cartLines.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        cartLines.forEachIndexed { idx, line ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = sem.surfaceSubtle,
                                border = BorderStroke(1.dp, sem.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = line.product.name,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "+${line.quantity} × ${formatInr(line.unitCost)} = ${formatInr(line.lineTotal)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = sem.profitDark
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (line.quantity > 1) {
                                                    cartLines[idx] = line.copy(quantity = line.quantity - 1)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { cartLines.removeAt(idx) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove item", tint = sem.danger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = sem.border)

                    // Payment & Due summary
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = paidText,
                            onValueChange = { paidText = it },
                            label = { Text("Paid Now ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = if (balanceDue > 0) sem.dangerSoft else sem.profitSoft,
                            border = BorderStroke(1.dp, if (balanceDue > 0) sem.dangerBorder else sem.profitBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (balanceDue > 0) "Balance Due" else "Paid Full",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (balanceDue > 0) sem.dangerDark else sem.profitDark
                                )
                                Text(
                                    text = formatInr(if (balanceDue > 0) balanceDue else grandTotal),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (balanceDue > 0) sem.dangerDark else sem.profitDark
                                )
                            }
                        }
                    }

                    Text("Payment Due Window", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "Today", 7 to "+7d", 15 to "+15d", 30 to "+30d").forEach { (days, label) ->
                            val selected = dueOffsetDays == days
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { dueOffsetDays = days },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else sem.surfaceMuted
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = extraNote,
                        onValueChange = { extraNote = it },
                        label = { Text("Transport / Market Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSave) {
                        onSavePurchase(
                            agency,
                            phone,
                            billNo,
                            startOfTodayMillis(),
                            daysFromNowMillis(dueOffsetDays),
                            paidVal,
                            extraNote,
                            cartLines.toList()
                        )
                    }
                },
                enabled = canSave,
                modifier = Modifier.testTag("purchase_save_button"),
                colors = ButtonDefaults.buttonColors(containerColor = sem.profitDark, contentColor = Color.White)
            ) {
                Text("Save & Add Stock (${formatInr(grandTotal)})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
