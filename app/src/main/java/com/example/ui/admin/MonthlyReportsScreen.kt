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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ProductEntity
import com.example.data.model.StockStatus
import com.example.data.model.formatInr
import com.example.ui.SuperMartUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.SuperMartTheme
import com.example.util.TopSellingProduct
import java.util.Locale

@Composable
fun MonthlyReportsScreen(
    state: SuperMartUiState,
    onSelectMonth: (String) -> Unit,
    onExportMonthlyPdf: () -> Unit,
    onExportMonthlyCsv: () -> Unit,
    onExportGstCsv: () -> Unit,
    onOpenRestockReminders: () -> Unit,
    onOpenWholesalePurchase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    val topSellers = state.monthlyTopSellingProducts
    val maxUnits = topSellers.maxOfOrNull { it.unitsSold }?.coerceAtLeast(1) ?: 1
    val needRestore = (state.khatamProducts + state.lowStockProducts).sortedBy { it.stock }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Month Selector + Header Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, sem.border)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(sem.royalSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column {
                            Text(
                                text = "Monthly Business Reports",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Profit, Loss, Sales, Inventory & Top Sellers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.availableGstMonths.forEach { option ->
                            val selected = option.key == state.selectedMonthOption.key
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSelectMonth(option.key) }
                                    .testTag("report_month_${option.key}"),
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else sem.surfaceMuted
                            ) {
                                Text(
                                    text = option.fullLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly P&L KPIs (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportMetricBox(
                        label = "Monthly Sales",
                        value = formatInr(state.monthlyGrossTotal),
                        note = "${state.monthlyUnitsSold} units • ${state.monthlyInvoiceCount} bills",
                        accent = MaterialTheme.colorScheme.primary,
                        bg = sem.royalSoft,
                        border = sem.royalBorder,
                        modifier = Modifier.weight(1f)
                    )
                    ReportMetricBox(
                        label = "Wholesale Cost",
                        value = formatInr(state.monthlyCost),
                        note = "Cost of goods sold",
                        accent = sem.warningDark,
                        bg = sem.warningSoft,
                        border = sem.warningBorder,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isProfit = state.monthlyProfit >= 0
                    ReportMetricBox(
                        label = if (isProfit) "Net Profit" else "Net Loss",
                        value = "${if (isProfit) "+" else ""}${formatInr(state.monthlyProfit)}",
                        note = "${String.format(Locale.US, "%.1f", state.monthlyProfitMargin)}% profit margin",
                        accent = if (isProfit) sem.profitDark else sem.dangerDark,
                        bg = if (isProfit) sem.profitSoft else sem.dangerSoft,
                        border = if (isProfit) sem.profitBorder else sem.dangerBorder,
                        modifier = Modifier.weight(1f)
                    )
                    ReportMetricBox(
                        label = "Stock Value",
                        value = formatInr(state.totalShopStockCostValue),
                        note = "Retail: ${formatInr(state.totalShopStockRetailValue)}",
                        accent = MaterialTheme.colorScheme.primary,
                        bg = sem.surfaceSubtle,
                        border = sem.border,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 1-Tap Export Buttons (Monthly PDF, Full CSV, GST CSV)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, sem.border)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Download ${state.selectedMonthOption.fullLabel} Reports",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = onExportMonthlyPdf,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_monthly_pdf_report"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Download Full Monthly Report (PDF)", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportMonthlyCsv,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_monthly_full_csv"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, sem.border)
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Full CSV", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onExportGstCsv,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_monthly_gst_csv"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, sem.border)
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("GST CSV", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Dues Snapshot Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = sem.surfaceSubtle,
                    border = BorderStroke(1.dp, sem.border)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Udhari Pending", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatInr(state.totalUdhariPending),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (state.totalUdhariPending > 0) sem.dangerDark else sem.profitDark
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = sem.surfaceSubtle,
                    border = BorderStroke(1.dp, sem.border)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Vyapari Due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatInr(state.totalVyapariDue),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (state.totalVyapariDue > 0) sem.warningDark else sem.profitDark
                        )
                    }
                }
            }
        }

        // Top-Selling Products Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = sem.warningDark, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Top-Selling Items (${state.selectedMonthOption.shortLabel})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "By units sold",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (topSellers.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.TrendingUp,
                    title = "No sales in ${state.selectedMonthOption.shortLabel} yet",
                    subtitle = "Once you bill customers, your best-selling products appear ranked here."
                )
            }
        } else {
            itemsIndexed(topSellers, key = { idx, item -> "${idx}_${item.productName}" }) { idx, item ->
                TopSellerRowCard(rank = idx + 1, item = item, maxUnits = maxUnits)
            }
        }

        // Coming to End & Need Restore Watchlist
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = sem.dangerDark, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Coming to End / Need Restore (${needRestore.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (needRestore.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = sem.profitSoft,
                    border = BorderStroke(1.dp, sem.profitBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = sem.profitDark)
                        Text(
                            text = "All inventory items are well stocked right now!",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = sem.profitDark
                        )
                    }
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenWholesalePurchase,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reports_wholesale_stockin_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Buy Wholesale", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onOpenRestockReminders,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reports_restock_alerts_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, sem.dangerBorder)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp), tint = sem.dangerDark)
                        Spacer(Modifier.width(5.dp))
                        Text("Reminders", style = MaterialTheme.typography.labelLarge, color = sem.dangerDark)
                    }
                }
            }
            itemsIndexed(needRestore.take(10), key = { _, p -> "restore_${p.id}" }) { _, product ->
                RestoreWatchRow(product)
            }
        }
    }
}

@Composable
private fun ReportMetricBox(
    label: String,
    value: String,
    note: String,
    accent: Color,
    bg: Color,
    border: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun TopSellerRowCard(
    rank: Int,
    item: TopSellingProduct,
    maxUnits: Int
) {
    val sem = SuperMartTheme.semantic
    val progress = (item.unitsSold.toFloat() / maxUnits.toFloat()).coerceIn(0.08f, 1f)
    val rankBg = when (rank) {
        1 -> sem.warningSoft
        2 -> sem.royalSoft
        else -> sem.surfaceMuted
    }
    val rankInk = when (rank) {
        1 -> sem.warningDark
        2 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sem.border)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(rankBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = rankInk
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.productName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.unitsSold} sold • ${String.format(Locale.US, "%.1f", item.sharePercent)}% of sales • Profit +${formatInr(item.netProfit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = sem.profitDark
                    )
                }
                Text(
                    text = formatInr(item.revenue),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (rank == 1) sem.warningDark else MaterialTheme.colorScheme.primary,
                trackColor = sem.surfaceMuted
            )
            if (item.currentStock <= item.minStock) {
                Text(
                    text = if (item.currentStock == 0) "Fast mover is KHATAM — restock immediately!" else "Low stock (${item.currentStock} left) — consider buying more.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.currentStock == 0) sem.dangerDark else sem.warningDark
                )
            }
        }
    }
}

@Composable
private fun RestoreWatchRow(product: ProductEntity) {
    val sem = SuperMartTheme.semantic
    val isKhatam = product.stockStatus == StockStatus.KHATAM
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isKhatam) sem.dangerSoft.copy(alpha = 0.55f) else sem.warningSoft.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (isKhatam) sem.dangerBorder else sem.warningBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isKhatam) "KHATAM (0 left) • Order +${product.orderQtyNeeded}" else "LOW (${product.stock}/${product.minStock}) • Order +${product.orderQtyNeeded}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isKhatam) sem.dangerDark else sem.warningDark
                )
            }
            Text(
                text = "Est ${formatInr(product.orderQtyNeeded * product.wholesaleCost)}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
