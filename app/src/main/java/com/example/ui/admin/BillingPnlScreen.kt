package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Wallet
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InvoiceSummary
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.formatDayMonth
import com.example.data.model.formatInr
import com.example.data.model.formatTimeShort
import com.example.ui.SuperMartUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.SuperMartTheme
import kotlin.math.max

@Composable
fun BillingPnlScreen(
    state: SuperMartUiState,
    onRecordSale: (ProductEntity, Int) -> Unit,
    onOpenScanner: () -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onUndoBillLine: (SaleEntity) -> Unit,
    onStartNewBill: () -> Unit,
    onPreviewInvoice: (InvoiceSummary) -> Unit = {},
    onShareInvoiceWhatsApp: (InvoiceSummary) -> Unit = {},
    onPrintInvoice: (InvoiceSummary) -> Unit = {},
    onDownloadInvoicePdf: (InvoiceSummary) -> Unit,
    onSelectGstMonth: (String) -> Unit,
    onExportGstCsv: () -> Unit,
    onOpenReports: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Fast Counter Sale + Barcode Scanner Widget
        item {
            FastCounterSaleCard(
                invoiceNumber = state.activeInvoiceNumber,
                customerName = state.activeCustomerName,
                products = state.products.filter { it.stock > 0 },
                onCustomerNameChange = onCustomerNameChange,
                onOpenScanner = onOpenScanner,
                onRecordSale = onRecordSale
            )
        }

        // Active Bill Card (appears as soon as an item is scanned or manually added)
        state.activeBillSummary?.let { activeBill ->
            item {
                ActiveBillSummaryCard(
                    invoice = activeBill,
                    onUndoLine = onUndoBillLine,
                    onPreviewBill = { onPreviewInvoice(activeBill) },
                    onShareWhatsApp = { onShareInvoiceWhatsApp(activeBill) },
                    onPrintBill = { onPrintInvoice(activeBill) },
                    onDownloadPdf = { onDownloadInvoicePdf(activeBill) },
                    onStartNewBill = onStartNewBill
                )
            }
        }

        // Monthly Reports & Top-Selling Products Quick Shortcut
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenReports)
                    .testTag("billing_open_reports_banner"),
                shape = RoundedCornerShape(14.dp),
                color = sem.royalSoft,
                border = BorderStroke(1.dp, sem.royalBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "View Monthly Reports & Top Sellers",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "See which items sell most, profit/loss & export PDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Open →",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Monthly GST Summary & Export Card
        item {
            GstReportExportCard(
                state = state,
                onSelectMonth = onSelectGstMonth,
                onExportCsv = onExportGstCsv
            )
        }

        // Live KPI Cards (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Live Profit & Loss Analytics",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Shop Stock Value",
                        value = formatInr(state.totalShopStockCostValue),
                        subtitle = "${state.totalUnitsInStock} units in stock",
                        icon = Icons.Rounded.ShoppingBag,
                        accent = MaterialTheme.colorScheme.primary,
                        accentSoft = sem.royalSoft,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Sales Revenue",
                        value = formatInr(state.totalSalesRevenue),
                        subtitle = "${state.groupedInvoices.size} invoices",
                        icon = Icons.Rounded.ReceiptLong,
                        accent = MaterialTheme.colorScheme.primary,
                        accentSoft = sem.royalSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Wholesale Cost",
                        value = formatInr(state.totalWholesaleCost),
                        subtitle = "Cost of goods sold",
                        icon = Icons.Rounded.Wallet,
                        accent = sem.warningDark,
                        accentSoft = sem.warningSoft,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = if (state.netProfit >= 0) "Net Profit" else "Net Loss",
                        value = "${if (state.netProfit >= 0) "+" else ""}${formatInr(state.netProfit)}",
                        subtitle = "${String.format(java.util.Locale.US, "%.1f", state.profitMarginPercent)}% margin",
                        icon = Icons.Rounded.TrendingUp,
                        accent = if (state.netProfit >= 0) sem.profitDark else sem.dangerDark,
                        accentSoft = if (state.netProfit >= 0) sem.profitSoft else sem.dangerSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Visual P&L Breakdown Chart
        item {
            PnlBreakdownChartCard(
                revenue = state.totalSalesRevenue,
                cost = state.totalWholesaleCost,
                profit = state.netProfit
            )
        }

        // Daily Profit Trend Bar Chart
        item {
            DailyProfitChartCard(sales = state.sales)
        }

        // Invoices History with 1-Tap PDF Receipt Download
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sales Invoices & Receipts",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap PDF to download",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.groupedInvoices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.PointOfSale,
                    title = "No invoices recorded yet",
                    subtitle = "Scan a barcode or bill an item above to generate receipts."
                )
            }
        } else {
            items(state.groupedInvoices, key = { it.invoiceNumber }) { invoice ->
                InvoiceHistoryCard(
                    invoice = invoice,
                    onPreviewBill = { onPreviewInvoice(invoice) },
                    onShareWhatsApp = { onShareInvoiceWhatsApp(invoice) },
                    onDownloadPdf = { onDownloadInvoicePdf(invoice) }
                )
            }
        }
    }
}

@Composable
private fun FastCounterSaleCard(
    invoiceNumber: String,
    customerName: String,
    products: List<ProductEntity>,
    onCustomerNameChange: (String) -> Unit,
    onOpenScanner: () -> Unit,
    onRecordSale: (ProductEntity, Int) -> Unit
) {
    val sem = SuperMartTheme.semantic
    var expanded by remember { mutableStateOf(false) }
    var selectedId by remember(products) { mutableStateOf(products.firstOrNull()?.id) }
    var quantity by remember { mutableIntStateOf(1) }

    val selectedProduct = products.firstOrNull { it.id == selectedId } ?: products.firstOrNull()
    val safeQty = quantity.coerceIn(1, (selectedProduct?.stock ?: 1).coerceAtLeast(1))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sem.royalBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(sem.royalSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PointOfSale,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Quick Counter Billing",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = invoiceNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Prominent Barcode Scanner CTA
            Button(
                onClick = onOpenScanner,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("open_barcode_scanner_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0F172A),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Scan Barcode with Camera", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = customerName,
                onValueChange = onCustomerNameChange,
                label = { Text("Customer Name (Optional for PDF Receipt)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            if (selectedProduct == null) {
                Text(
                    text = "All products are out of stock. Restock in Inventory to bill.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sem.dangerDark
                )
            } else {
                // Manual Product Picker Dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { expanded = true }
                            .testTag("billing_product_selector"),
                        shape = RoundedCornerShape(12.dp),
                        color = sem.surfaceSubtle,
                        border = BorderStroke(1.dp, sem.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedProduct.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatInr(selectedProduct.sellPrice)} • GST ${selectedProduct.gstRate.toInt()}% • ${selectedProduct.stock} left",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Pick product")
                        }
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        products.forEach { product ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(product.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                        Text(
                                            "${formatInr(product.sellPrice)} • ${product.stock} left • ${product.barcode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    selectedId = product.id
                                    quantity = 1
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Quantity & Live Profit Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = sem.surfaceMuted,
                        border = BorderStroke(1.dp, sem.border)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { if (safeQty > 1) quantity = safeQty - 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Less qty", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "$safeQty",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { if (safeQty < selectedProduct.stock) quantity = safeQty + 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "More qty", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Line: ${formatInr(selectedProduct.sellPrice * safeQty)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Profit: +${formatInr(selectedProduct.unitProfit * safeQty)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = sem.profitDark
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onRecordSale(selectedProduct, safeQty)
                        quantity = 1
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("record_counter_sale_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add to Active Bill & Deduct Stock", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ActiveBillSummaryCard(
    invoice: InvoiceSummary,
    onUndoLine: (SaleEntity) -> Unit,
    onPreviewBill: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onPrintBill: () -> Unit,
    onDownloadPdf: () -> Unit,
    onStartNewBill: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_bill_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, sem.profitBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Active Bill • ${invoice.invoiceNumber}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = sem.profitDark
                    )
                    Text(
                        text = "${invoice.totalItems} units • ${invoice.customerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onStartNewBill,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, sem.border)
                ) {
                    Text("New Bill", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = sem.border)
            Spacer(Modifier.height(8.dp))

            invoice.lines.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${line.quantity}× ${line.productName}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "GST ${line.gstRate.toInt()}% • Profit +${formatInr(line.netProfit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = sem.profitDark
                        )
                    }
                    Text(
                        text = formatInr(line.revenue),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { onUndoLine(line) },
                        modifier = Modifier.testTag("undo_bill_line_${line.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove line and restore stock",
                            tint = sem.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = sem.surfaceSubtle,
                border = BorderStroke(1.dp, sem.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Taxable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatInr(invoice.totalTaxable, showDecimals = true), style = MaterialTheme.typography.labelLarge)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CGST + SGST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatInr(invoice.totalGst, showDecimals = true), style = MaterialTheme.typography.labelLarge)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Bill Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            formatInr(invoice.totalAmount),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPreviewBill,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("preview_active_bill_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Give Bill", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onShareWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("whatsapp_active_bill_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = sem.profitDark, contentColor = Color.White)
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPrintBill,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("print_active_bill_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, sem.border)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Print", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("download_active_pdf_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, sem.royalBorder)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(5.dp))
                    Text("Save PDF", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun GstReportExportCard(
    state: SuperMartUiState,
    onSelectMonth: (String) -> Unit,
    onExportCsv: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sem.border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(sem.royalSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.TableChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Monthly GST Reports",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Slab-wise CGST/SGST summary & CSV export",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Month Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.availableGstMonths.forEach { option ->
                    val selected = option.key == state.selectedMonthOption.key
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectMonth(option.key) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else sem.surfaceMuted
                    ) {
                        Text(
                            text = option.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = sem.surfaceSubtle,
                border = BorderStroke(1.dp, sem.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Taxable Sales", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatInr(state.monthlyTaxableValue, showDecimals = true), style = MaterialTheme.typography.labelLarge)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total GST", style = MaterialTheme.typography.labelSmall, color = sem.warningDark)
                        Text(formatInr(state.monthlyGstTotal, showDecimals = true), style = MaterialTheme.typography.labelLarge, color = sem.warningDark)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Gross Sales", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(formatInr(state.monthlyGrossTotal), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onExportCsv,
                enabled = state.gstSalesForSelectedMonth.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("export_gst_csv_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Export ${state.selectedMonthOption.shortLabel} GST CSV",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    accentSoft: Color,
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sem.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PnlBreakdownChartCard(
    revenue: Double,
    cost: Double,
    profit: Double
) {
    val sem = SuperMartTheme.semantic
    val maxVal = max(1.0, maxOf(revenue, cost, kotlin.math.abs(profit)))
    val primaryColor = MaterialTheme.colorScheme.primary
    val warnColor = sem.warning
    val profitColor = if (profit >= 0) sem.profit else sem.danger

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sem.border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Revenue vs Cost vs Net Profit",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                val trackColor = Color(0xFFF1F5F9)
                val barHeight = 20.dp.toPx()
                val gap = (size.height - barHeight * 3f) / 2f

                val ratios = listOf(
                    (revenue / maxVal).toFloat().coerceIn(0.03f, 1f) to primaryColor,
                    (cost / maxVal).toFloat().coerceIn(0.03f, 1f) to warnColor,
                    (kotlin.math.abs(profit) / maxVal).toFloat().coerceIn(0.03f, 1f) to profitColor
                )

                ratios.forEachIndexed { idx, (ratio, barColor) ->
                    val y = idx * (barHeight + gap)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, y),
                        size = Size(size.width, barHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(0f, y),
                        size = Size(size.width * ratio, barHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendDot("Revenue", formatInr(revenue), primaryColor)
                LegendDot("Cost", formatInr(cost), warnColor)
                LegendDot("Profit", formatInr(profit), profitColor)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun DailyProfitChartCard(sales: List<SaleEntity>) {
    val sem = SuperMartTheme.semantic
    val grouped = remember(sales) {
        sales
            .groupBy { formatDayMonth(it.timestampMillis) }
            .entries
            .map { (day, list) -> day to list.sumOf { it.netProfit } }
            .reversed()
            .takeLast(6)
    }
    if (grouped.isEmpty()) return

    val maxProfit = max(1.0, grouped.maxOf { it.second })
    val barColor = sem.profit

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sem.border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Daily Net Profit Trend",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                grouped.forEach { (day, profit) ->
                    val frac = (profit / maxProfit).toFloat().coerceIn(0.1f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = formatInr(profit),
                            style = MaterialTheme.typography.labelSmall,
                            color = sem.profitDark,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .height((82 * frac).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(barColor)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceHistoryCard(
    invoice: InvoiceSummary,
    onPreviewBill: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onPreviewBill)
            .testTag("invoice_card_${invoice.invoiceNumber}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sem.border)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(sem.royalSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = invoice.invoiceNumber,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "${invoice.customerName} • ${invoice.totalItems} items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatTimeShort(invoice.timestampMillis)} • +${formatInr(invoice.totalProfit)} profit",
                        style = MaterialTheme.typography.labelSmall,
                        color = sem.profitDark
                    )
                }
                Text(
                    text = formatInr(invoice.totalAmount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPreviewBill,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("view_bill_${invoice.invoiceNumber}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, sem.border),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("View", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onShareWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("wa_bill_${invoice.invoiceNumber}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, sem.profitBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(14.dp), tint = sem.profitDark)
                    Spacer(Modifier.width(4.dp))
                    Text("Send", style = MaterialTheme.typography.labelMedium, color = sem.profitDark)
                }
                OutlinedButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("download_pdf_${invoice.invoiceNumber}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, sem.royalBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(
                        Icons.Rounded.PictureAsPdf,
                        contentDescription = "Download PDF receipt",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
