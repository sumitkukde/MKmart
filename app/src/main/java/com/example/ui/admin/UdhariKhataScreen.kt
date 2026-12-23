package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.UdhariEntity
import com.example.data.model.formatInr
import com.example.data.model.formatShortDate
import com.example.ui.SuperMartUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.SuperMartTheme

@Composable
fun UdhariKhataScreen(
    state: SuperMartUiState,
    onAddUdhari: (name: String, phone: String, notes: String, totalGiven: Double, initialPaid: Double) -> Unit,
    onUpdateUdhari: (UdhariEntity) -> Unit = {},
    onRecordPayment: (UdhariEntity, Double) -> Unit,
    onAddMoreCredit: (UdhariEntity, Double, String) -> Unit,
    onSendWhatsAppReminder: (UdhariEntity) -> Unit,
    onCallCustomer: (UdhariEntity) -> Unit,
    onDeleteUdhari: (UdhariEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    var showAddDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<UdhariEntity?>(null) }
    var paymentTarget by remember { mutableStateOf<UdhariEntity?>(null) }
    var extraCreditTarget by remember { mutableStateOf<UdhariEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary KPI Header
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, sem.border)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Pending Udhari",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatInr(state.totalUdhariPending),
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (state.totalUdhariPending > 0) sem.dangerDark else sem.profitDark
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (state.totalUdhariPending > 0) sem.dangerSoft else sem.profitSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (state.totalUdhariPending > 0) sem.dangerDark else sem.profitDark,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = sem.surfaceSubtle,
                            border = BorderStroke(1.dp, sem.border),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Total Given", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatInr(state.totalUdhariGiven), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = sem.profitSoft,
                            border = BorderStroke(1.dp, sem.profitBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Collected Back", style = MaterialTheme.typography.labelSmall, color = sem.profitDark)
                                Text(formatInr(state.totalUdhariCollected), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = sem.profitDark)
                            }
                        }
                    }
                }
            }
        }

        // Primary CTA
        item {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_udhari_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("+ Add Udhari Customer", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (state.udhariEntries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "No Udhari entries",
                    subtitle = "Track customer credit accounts and send polite WhatsApp reminders."
                )
            }
        } else {
            items(state.udhariEntries, key = { it.id }) { entry ->
                UdhariCustomerCard(
                    entry = entry,
                    onEdit = { editTarget = entry },
                    onRecordPayment = { paymentTarget = entry },
                    onAddMoreCredit = { extraCreditTarget = entry },
                    onSendReminder = { onSendWhatsAppReminder(entry) },
                    onCall = { onCallCustomer(entry) },
                    onDelete = { onDeleteUdhari(entry) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddUdhariDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, notes, total, paid ->
                onAddUdhari(name, phone, notes, total, paid)
                showAddDialog = false
            }
        )
    }

    editTarget?.let { editing ->
        AddUdhariDialog(
            editing = editing,
            onDismiss = { editTarget = null },
            onSave = { name, phone, notes, total, paid ->
                val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
                onUpdateUdhari(
                    editing.copy(
                        customerName = name.trim(),
                        mobileNumber = cleanPhone,
                        itemsNote = notes.trim(),
                        totalGiven = total,
                        amountPaid = paid.coerceIn(0.0, total),
                        lastUpdatedMillis = System.currentTimeMillis()
                    )
                )
                editTarget = null
            }
        )
    }

    paymentTarget?.let { entry ->
        RecordAmountDialog(
            title = "Payment from ${entry.customerName}",
            subtitle = "Pending Balance: ${formatInr(entry.pendingBalance)}",
            maxAmount = entry.pendingBalance,
            confirmLabel = "Record Payment",
            onDismiss = { paymentTarget = null },
            onConfirm = { amount, _ ->
                onRecordPayment(entry, amount)
                paymentTarget = null
            }
        )
    }

    extraCreditTarget?.let { entry ->
        RecordAmountDialog(
            title = "Add Credit for ${entry.customerName}",
            subtitle = "Current Pending: ${formatInr(entry.pendingBalance)}",
            maxAmount = null,
            showNoteField = true,
            confirmLabel = "Add Udhari",
            onDismiss = { extraCreditTarget = null },
            onConfirm = { amount, note ->
                onAddMoreCredit(entry, amount, note)
                extraCreditTarget = null
            }
        )
    }
}

@Composable
private fun UdhariCustomerCard(
    entry: UdhariEntity,
    onEdit: () -> Unit,
    onRecordPayment: () -> Unit,
    onAddMoreCredit: () -> Unit,
    onSendReminder: () -> Unit,
    onCall: () -> Unit,
    onDelete: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    val isSettled = entry.pendingBalance <= 0.0
    val paidRatio = if (entry.totalGiven > 0) (entry.amountPaid / entry.totalGiven).toFloat().coerceIn(0f, 1f) else 1f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("udhari_card_${entry.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isSettled) sem.profitBorder else sem.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (isSettled) sem.profitSoft else sem.royalSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = entry.customerName.take(2).uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isSettled) sem.profitDark else MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "+91 ${entry.mobileNumber} • ${formatShortDate(entry.lastUpdatedMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.mobileNumber.isNotBlank()) {
                        IconButton(onClick = onCall) {
                            Icon(Icons.Rounded.Phone, contentDescription = "Call customer", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Udhari entry", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (entry.itemsNote.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = entry.itemsNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))

            // Repayment Progress
            LinearProgressIndicator(
                progress = { paidRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (isSettled) sem.profit else MaterialTheme.colorScheme.primary,
                trackColor = sem.surfaceMuted
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Given", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatInr(entry.totalGiven), style = MaterialTheme.typography.labelLarge)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Paid Back", style = MaterialTheme.typography.labelSmall, color = sem.profitDark)
                    Text(formatInr(entry.amountPaid), style = MaterialTheme.typography.labelLarge, color = sem.profitDark)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (isSettled) "Status" else "Pending Due",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSettled) sem.profitDark else sem.dangerDark
                    )
                    if (isSettled) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = sem.profitDark, modifier = Modifier.size(14.dp))
                            Text("Settled", style = MaterialTheme.typography.labelLarge, color = sem.profitDark)
                        }
                    } else {
                        Text(
                            formatInr(entry.pendingBalance),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = sem.dangerDark
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            if (!isSettled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRecordPayment,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("record_payment_${entry.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Pay", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onSendReminder,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("whatsapp_reminder_${entry.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = sem.profitDark, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Remind", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_udhari_${entry.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, sem.royalBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = sem.royalSoft,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    OutlinedButton(
                        onClick = onAddMoreCredit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, sem.border)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+ Credit", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_udhari_${entry.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, sem.royalBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = sem.royalSoft,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    OutlinedButton(
                        onClick = onAddMoreCredit,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, sem.border)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add New Credit", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddUdhariDialog(
    editing: UdhariEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, notes: String, totalGiven: Double, initialPaid: Double) -> Unit
) {
    var name by remember(editing) { mutableStateOf(editing?.customerName ?: "") }
    var phone by remember(editing) { mutableStateOf(editing?.mobileNumber ?: "") }
    var notes by remember(editing) { mutableStateOf(editing?.itemsNote ?: "") }
    var totalGiven by remember(editing) {
        mutableStateOf(
            editing?.totalGiven?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
        )
    }
    var paid by remember(editing) {
        mutableStateOf(
            editing?.amountPaid?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "0"
        )
    }

    val totalVal = totalGiven.toDoubleOrNull()
    val paidVal = paid.toDoubleOrNull() ?: 0.0
    val valid = name.isNotBlank() && phone.filter { it.isDigit() }.length >= 10 && totalVal != null && totalVal > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (editing == null) "Add Udhari Entry" else "Edit Udhari Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number (10 digits) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Items / Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalGiven,
                        onValueChange = { totalGiven = it },
                        label = { Text("Udhari Given ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paid,
                        onValueChange = { paid = it },
                        label = { Text("Paid Now ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid) onSave(name, phone, notes, totalVal ?: 0.0, paidVal) },
                enabled = valid
            ) { Text("Save Entry") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun RecordAmountDialog(
    title: String,
    subtitle: String,
    maxAmount: Double?,
    confirmLabel: String,
    showNoteField: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, note: String) -> Unit
) {
    var amount by remember { mutableStateOf(maxAmount?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var note by remember { mutableStateOf("") }
    val amountVal = amount.toDoubleOrNull()
    val valid = amountVal != null && amountVal > 0 && (maxAmount == null || amountVal <= maxAmount + 0.01)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showNoteField) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Items / Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid) onConfirm(amountVal ?: 0.0, note) },
                enabled = valid
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
