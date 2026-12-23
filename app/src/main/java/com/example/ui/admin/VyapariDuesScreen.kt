package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VyapariBillEntity
import com.example.data.model.daysFromNowMillis
import com.example.data.model.formatInr
import com.example.data.model.formatShortDate
import com.example.data.model.startOfTodayMillis
import com.example.ui.SuperMartUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.SuperMartTheme
import kotlin.math.abs

@Composable
fun VyapariDuesScreen(
    state: SuperMartUiState,
    onAddBill: (
        agencyName: String,
        phone: String,
        billNumber: String,
        billDateMillis: Long,
        dueDateMillis: Long,
        totalAmount: Double,
        amountPaid: Double,
        notes: String
    ) -> Unit,
    onUpdateBill: (VyapariBillEntity) -> Unit = {},
    onRecordPayment: (VyapariBillEntity, Double) -> Unit,
    onCallSupplier: (VyapariBillEntity) -> Unit,
    onDeleteBill: (VyapariBillEntity) -> Unit,
    onOpenWholesalePurchase: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    var showAddDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<VyapariBillEntity?>(null) }
    var payTarget by remember { mutableStateOf<VyapariBillEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Wholesale Banner Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (state.overdueVyapariCount > 0) sem.dangerBorder else sem.border),
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wholesale_banner),
                        contentDescription = "Wholesale supplier management",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color.White.copy(alpha = 0.96f),
                                    0.58f to Color.White.copy(alpha = 0.85f),
                                    1.0f to Color.White.copy(alpha = 0.2f)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (state.overdueVyapariCount > 0) {
                            Surface(
                                color = sem.dangerSoft,
                                border = BorderStroke(1.dp, sem.dangerBorder),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = sem.dangerDark, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "${state.overdueVyapariCount} OVERDUE BILL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = sem.dangerDark
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = sem.profitSoft,
                                border = BorderStroke(1.dp, sem.profitBorder),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "ALL DUES ON TRACK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = sem.profitDark,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Total Balance Due to Vyaparis",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatInr(state.totalVyapariDue),
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Wholesale Purchase (Stock-In) + Manual Bill CTA
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenWholesalePurchase,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("vyapari_wholesale_purchase_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = sem.profitDark, contentColor = Color.White)
                ) {
                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buy Wholesale & Add Stock (Vyapari)", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_vyapari_bill_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, sem.border)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Manual Vyapari Bill Only", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (state.vyapariBills.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LocalShipping,
                    title = "No wholesale bills tracked",
                    subtitle = "Log distributor invoices to get overdue alerts and balance tracking."
                )
            }
        } else {
            items(state.vyapariBills, key = { it.id }) { bill ->
                VyapariBillCard(
                    bill = bill,
                    onEditClick = { editTarget = bill },
                    onPayClick = { payTarget = bill },
                    onCallClick = { onCallSupplier(bill) },
                    onDeleteClick = { onDeleteBill(bill) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddVyapariBillDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, billNo, billDate, dueDate, total, paid, notes ->
                onAddBill(name, phone, billNo, billDate, dueDate, total, paid, notes)
                showAddDialog = false
            }
        )
    }

    editTarget?.let { editing ->
        AddVyapariBillDialog(
            editing = editing,
            onDismiss = { editTarget = null },
            onSave = { name, phone, billNo, billDate, dueDate, total, paid, notes ->
                onUpdateBill(
                    editing.copy(
                        agencyName = name.trim(),
                        contactPhone = phone.filter { it.isDigit() }.takeLast(10),
                        billNumber = billNo.trim(),
                        billDateMillis = billDate,
                        dueDateMillis = dueDate,
                        totalAmount = total,
                        amountPaid = paid.coerceIn(0.0, total),
                        notes = notes.trim()
                    )
                )
                editTarget = null
            }
        )
    }

    payTarget?.let { bill ->
        RecordAmountDialog(
            title = "Pay ${bill.agencyName}",
            subtitle = "Balance Due: ${formatInr(bill.balanceDue)}",
            maxAmount = bill.balanceDue,
            confirmLabel = "Record Payment",
            onDismiss = { payTarget = null },
            onConfirm = { amount, _ ->
                onRecordPayment(bill, amount)
                payTarget = null
            }
        )
    }
}

@Composable
private fun VyapariBillCard(
    bill: VyapariBillEntity,
    onEditClick: () -> Unit,
    onPayClick: () -> Unit,
    onCallClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    val isPaid = bill.balanceDue <= 0.0
    val progress = if (bill.totalAmount > 0) (bill.amountPaid / bill.totalAmount).toFloat().coerceIn(0f, 1f) else 1f
    val borderColor = when {
        bill.isOverdue -> sem.dangerBorder
        isPaid -> sem.profitBorder
        else -> sem.border
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vyapari_card_${bill.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (bill.isOverdue) sem.dangerSoft else sem.royalSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = if (bill.isOverdue) sem.dangerDark else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bill.agencyName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            bill.billNumber.takeIf { it.isNotBlank() }?.let { "Bill #$it" },
                            "Billed ${formatShortDate(bill.billDateMillis)}"
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (bill.contactPhone.isNotBlank()) {
                        IconButton(onClick = onCallClick) {
                            Icon(Icons.Rounded.Phone, contentDescription = "Call supplier", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bill", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Due Date Alert Pill
            val (badgeBg, badgeBorder, badgeInk, badgeText) = when {
                isPaid -> QuadStyle(sem.profitSoft, sem.profitBorder, sem.profitDark, "Paid in Full")
                bill.isOverdue -> QuadStyle(sem.dangerSoft, sem.dangerBorder, sem.dangerDark, "Overdue by ${abs(bill.daysDeltaFromToday)} days • Due ${formatShortDate(bill.dueDateMillis)}")
                else -> QuadStyle(sem.warningSoft, sem.warningBorder, sem.warningDark, "Due in ${bill.daysDeltaFromToday} days • ${formatShortDate(bill.dueDateMillis)}")
            }
            Surface(
                color = badgeBg,
                border = BorderStroke(1.dp, badgeBorder),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isPaid -> Icons.Rounded.CheckCircle
                            bill.isOverdue -> Icons.Rounded.WarningAmber
                            else -> Icons.Rounded.Schedule
                        },
                        contentDescription = null,
                        tint = badgeInk,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(badgeText, style = MaterialTheme.typography.labelSmall, color = badgeInk)
                }
            }

            if (bill.notes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = bill.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = when {
                    isPaid -> sem.profit
                    bill.isOverdue -> sem.danger
                    else -> MaterialTheme.colorScheme.primary
                },
                trackColor = sem.surfaceMuted
            )

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Total Bill", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatInr(bill.totalAmount), style = MaterialTheme.typography.labelLarge)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Amount Paid", style = MaterialTheme.typography.labelSmall, color = sem.profitDark)
                    Text(formatInr(bill.amountPaid), style = MaterialTheme.typography.labelLarge, color = sem.profitDark)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Balance Due", style = MaterialTheme.typography.labelSmall, color = if (isPaid) sem.profitDark else sem.dangerDark)
                    Text(
                        formatInr(bill.balanceDue),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isPaid) sem.profitDark else sem.dangerDark
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .then(if (isPaid) Modifier.fillMaxWidth() else Modifier.weight(0.85f))
                        .height(48.dp)
                        .testTag("edit_vyapari_${bill.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, sem.royalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = sem.royalSoft,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Edit", style = MaterialTheme.typography.labelLarge)
                }
                if (!isPaid) {
                    Button(
                        onClick = onPayClick,
                        modifier = Modifier
                            .weight(1.45f)
                            .height(48.dp)
                            .testTag("pay_vyapari_${bill.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (bill.isOverdue) sem.dangerDark else MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pay Vyapari", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private data class QuadStyle(
    val bg: Color,
    val border: Color,
    val ink: Color,
    val label: String
)

@Composable
private fun AddVyapariBillDialog(
    editing: VyapariBillEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        agencyName: String,
        phone: String,
        billNumber: String,
        billDateMillis: Long,
        dueDateMillis: Long,
        totalAmount: Double,
        amountPaid: Double,
        notes: String
    ) -> Unit
) {
    var agency by remember(editing) { mutableStateOf(editing?.agencyName ?: "") }
    var phone by remember(editing) { mutableStateOf(editing?.contactPhone ?: "") }
    var billNo by remember(editing) { mutableStateOf(editing?.billNumber ?: "") }
    var total by remember(editing) {
        mutableStateOf(
            editing?.totalAmount?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
        )
    }
    var paid by remember(editing) {
        mutableStateOf(
            editing?.amountPaid?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "0"
        )
    }
    var notes by remember(editing) { mutableStateOf(editing?.notes ?: "") }
    var dueOffsetDays by remember(editing) { mutableStateOf<Int?>(if (editing == null) 15 else null) }

    val totalVal = total.toDoubleOrNull()
    val paidVal = paid.toDoubleOrNull() ?: 0.0
    val valid = agency.isNotBlank() && totalVal != null && totalVal > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (editing == null) "Add Wholesale Bill" else "Edit Wholesale Bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = agency, onValueChange = { agency = it }, label = { Text("Vyapari / Agency Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = billNo, onValueChange = { billNo = it }, label = { Text("Bill No.") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = total,
                        onValueChange = { total = it },
                        label = { Text("Total Bill ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paid,
                        onValueChange = { paid = it },
                        label = { Text("Paid ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = if (editing != null && dueOffsetDays == null)
                        "Due Date (Current: ${formatShortDate(editing.dueDateMillis)}) — tap to change"
                    else "Payment Due Window",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(7 to "+7 days", 15 to "+15 days", 30 to "+30 days", -2 to "Overdue").forEach { (days, label) ->
                        val selected = dueOffsetDays == days
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { dueOffsetDays = days },
                            color = if (selected) MaterialTheme.colorScheme.primary else SuperMartTheme.semantic.surfaceMuted,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Stock Items / Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (valid) {
                        val finalBillDate = editing?.billDateMillis ?: startOfTodayMillis()
                        val finalDueDate = dueOffsetDays?.let { daysFromNowMillis(it) }
                            ?: editing?.dueDateMillis
                            ?: daysFromNowMillis(15)
                        onSave(
                            agency, phone, billNo,
                            finalBillDate,
                            finalDueDate,
                            totalVal ?: 0.0,
                            paidVal,
                            notes
                        )
                    }
                },
                enabled = valid
            ) { Text(if (editing == null) "Save Bill" else "Update Bill") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
