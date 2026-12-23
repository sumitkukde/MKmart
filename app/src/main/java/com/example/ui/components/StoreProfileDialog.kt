package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.StoreProfile

@Composable
fun StoreProfileDialog(
    initial: StoreProfile,
    onDismiss: () -> Unit,
    onSave: (StoreProfile) -> Unit
) {
    var storeName by remember { mutableStateOf(initial.storeName) }
    var ownerName by remember { mutableStateOf(initial.ownerName) }
    var phone by remember { mutableStateOf(initial.phoneNumber) }
    var address1 by remember { mutableStateOf(initial.addressLine1) }
    var cityPin by remember { mutableStateOf(initial.cityPincode) }
    var gstin by remember { mutableStateOf(initial.gstin) }
    var upiId by remember { mutableStateOf(initial.upiId) }
    var openHours by remember { mutableStateOf(initial.openHours) }
    var tagline by remember { mutableStateOf(initial.tagline) }
    var footer by remember { mutableStateOf(initial.receiptFooter) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Store Address & Settings",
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
                Text(
                    text = "Appears live on your Storefront, PDF receipts, GST CSV reports, and WhatsApp messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Store Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Store Tagline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("Owner Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("WhatsApp Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = address1,
                    onValueChange = { address1 = it },
                    label = { Text("Shop Address (Street / Building)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cityPin,
                    onValueChange = { cityPin = it },
                    label = { Text("City, State & Pincode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = { gstin = it },
                        label = { Text("GSTIN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (Optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = openHours,
                    onValueChange = { openHours = it },
                    label = { Text("Opening Hours") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footer,
                    onValueChange = { footer = it },
                    label = { Text("PDF Receipt Footer Note") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        StoreProfile(
                            storeName = storeName.trim().ifBlank { "MKmart" },
                            tagline = tagline.trim(),
                            ownerName = ownerName.trim(),
                            phoneNumber = phone.filter { it.isDigit() }.takeLast(10),
                            addressLine1 = address1.trim(),
                            cityPincode = cityPin.trim(),
                            gstin = gstin.trim().uppercase(),
                            upiId = upiId.trim(),
                            openHours = openHours.trim(),
                            receiptFooter = footer.trim()
                        )
                    )
                },
                enabled = storeName.isNotBlank()
            ) {
                Text("Save Details")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
