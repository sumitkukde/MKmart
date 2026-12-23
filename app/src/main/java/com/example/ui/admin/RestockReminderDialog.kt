package com.example.ui.admin

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.RestockReminderUi
import com.example.data.model.ProductEntity
import com.example.data.model.StockStatus
import com.example.data.model.daysFromNowMillis
import com.example.data.model.formatShortDate
import com.example.ui.SuperMartUiState
import com.example.ui.theme.SuperMartTheme
import com.example.util.RestockNotificationHelper

@Composable
fun RestockReminderDialog(
    state: SuperMartUiState,
    onDismiss: () -> Unit,
    onRestockSingle: (ProductEntity, Int) -> Unit,
    onRestockAllLow: () -> Unit,
    onAddReminder: (ProductEntity, Int, String, Long) -> Unit,
    onCompleteReminder: (RestockReminderUi) -> Unit,
    onDeleteReminder: (RestockReminderUi) -> Unit,
    onSendWhatsAppOrder: () -> Unit,
    onNotifyResult: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val sem = SuperMartTheme.semantic

    var showAddForm by remember { mutableStateOf(false) }
    var selectedProductId by remember {
        mutableStateOf(
            state.reorderProducts.firstOrNull()?.id ?: state.products.firstOrNull()?.id
        )
    }
    var targetQtyText by remember { mutableStateOf("10") }
    var noteText by remember { mutableStateOf("") }
    var scheduleOffsetDays by remember { mutableIntStateOf(1) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val sent = RestockNotificationHelper.showRestockSummaryNotification(
                context = context,
                storeName = state.storeProfile.storeName,
                khatamItems = state.khatamProducts,
                lowItems = state.lowStockProducts,
                customReminderCount = state.restockReminders.count { it.isPending }
            )
            if (sent) onNotifyResult("Restock reminder notification sent!", true)
            else onNotifyResult("Could not show notification on this device.", false)
        } else {
            onNotifyResult("Notification permission denied — enable it in Settings to get phone alerts.", false)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = if (state.khatamProducts.isNotEmpty()) sem.dangerDark else MaterialTheme.colorScheme.primary
                )
                Text("Restock Reminders", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Notification & WhatsApp Order Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !RestockNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = RestockNotificationHelper.showRestockSummaryNotification(
                                    context = context,
                                    storeName = state.storeProfile.storeName,
                                    khatamItems = state.khatamProducts,
                                    lowItems = state.lowStockProducts,
                                    customReminderCount = state.restockReminders.count { it.isPending }
                                )
                                if (sent) onNotifyResult("Restock reminder notification sent!", true)
                                else onNotifyResult("Notifications disabled for this app.", false)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("send_restock_notification_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Phone Alert", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSendWhatsAppOrder,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, sem.profitBorder)
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, tint = sem.profitDark, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("WhatsApp List", style = MaterialTheme.typography.labelMedium, color = sem.profitDark)
                    }
                }

                // Auto-Detected Items Needing Restore Stock
                if (state.reorderProducts.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Needs Restore (${state.reorderProducts.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = sem.dangerDark
                        )
                        TextButton(
                            onClick = onRestockAllLow,
                            modifier = Modifier.testTag("restock_all_low_button")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restock All", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    state.reorderProducts.forEach { product ->
                        val isKhatam = product.stockStatus == StockStatus.KHATAM
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isKhatam) sem.dangerSoft else sem.warningSoft,
                            border = BorderStroke(1.dp, if (isKhatam) sem.dangerBorder else sem.warningBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (isKhatam) sem.dangerDark else sem.warningDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Stock: ${product.stock} / Min ${product.minStock}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isKhatam) sem.dangerDark else sem.warningDark
                                    )
                                }
                                Button(
                                    onClick = { onRestockSingle(product, product.orderQtyNeeded.coerceAtLeast(product.minStock)) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("restock_item_${product.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isKhatam) sem.dangerDark else sem.warningDark,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("+${product.orderQtyNeeded}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = sem.profitSoft,
                        border = BorderStroke(1.dp, sem.profitBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = sem.profitDark)
                            Text(
                                text = "All products are above minimum stock!",
                                style = MaterialTheme.typography.bodySmall,
                                color = sem.profitDark
                            )
                        }
                    }
                }

                HorizontalDivider(color = sem.border)

                // Custom Scheduled Reminders Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Scheduled Reminders (${state.restockReminders.count { it.isPending }})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = { showAddForm = !showAddForm }) {
                        Icon(Icons.Rounded.AddAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showAddForm) "Hide" else "Add Reminder")
                    }
                }

                if (showAddForm && state.products.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = sem.surfaceSubtle,
                        border = BorderStroke(1.dp, sem.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Choose Item:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.products.take(20).forEach { prod ->
                                    val selected = prod.id == selectedProductId
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                selectedProductId = prod.id
                                                if (prod.orderQtyNeeded > 0) targetQtyText = prod.orderQtyNeeded.toString()
                                            },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.border)
                                    ) {
                                        Text(
                                            text = prod.name.split(" ").take(2).joinToString(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = targetQtyText,
                                    onValueChange = { targetQtyText = it },
                                    label = { Text("Qty") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.7f)
                                )
                                OutlinedTextField(
                                    value = noteText,
                                    onValueChange = { noteText = it },
                                    label = { Text("Supplier / Note") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0 to "Today", 1 to "Tomorrow", 3 to "+3 Days", 7 to "+7 Days").forEach { (days, label) ->
                                    val selected = scheduleOffsetDays == days
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { scheduleOffsetDays = days },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) sem.royalSoft else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.border)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val prod = state.products.firstOrNull { it.id == selectedProductId } ?: return@Button
                                    val qty = (targetQtyText.toIntOrNull() ?: 10).coerceAtLeast(1)
                                    onAddReminder(prod, qty, noteText, daysFromNowMillis(scheduleOffsetDays))
                                    noteText = ""
                                    showAddForm = false
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Save Reminder to Cloud")
                            }
                        }
                    }
                }

                if (state.restockReminders.isEmpty()) {
                    Text(
                        text = "No custom reminders scheduled yet. Tap \"Add Reminder\" to schedule stock orders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.restockReminders.forEach { reminder ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (reminder.isPending) MaterialTheme.colorScheme.surface else sem.profitSoft,
                            border = BorderStroke(1.dp, if (reminder.isPending) sem.border else sem.profitBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (reminder.isPending) sem.royalSoft else sem.profitSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (reminder.isPending) Icons.Rounded.Schedule else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (reminder.isPending) MaterialTheme.colorScheme.primary else sem.profitDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${reminder.productName} (+${reminder.targetQty})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(if (reminder.isPending) "Due ${formatShortDate(reminder.reminderDateMillis)}" else "Restocked")
                                            if (reminder.note.isNotBlank()) append(" • ${reminder.note}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (reminder.isPending) {
                                    TextButton(onClick = { onCompleteReminder(reminder) }) {
                                        Text("Done", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                                IconButton(onClick = { onDeleteReminder(reminder) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
