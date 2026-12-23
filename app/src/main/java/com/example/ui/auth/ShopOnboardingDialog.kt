package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.local.StoreProfile
import com.example.ui.theme.SuperMartTheme

@Composable
fun ShopOnboardingDialog(
    initialOwnerName: String,
    accountEmail: String,
    onComplete: (profile: StoreProfile, loadDemoCatalog: Boolean) -> Unit
) {
    val sem = SuperMartTheme.semantic
    var storeName by remember { mutableStateOf("MKmart") }
    var ownerName by remember { mutableStateOf(initialOwnerName) }
    var phone by remember { mutableStateOf("") }
    var addressLine1 by remember { mutableStateOf("") }
    var cityPincode by remember { mutableStateOf("Nagpur, Maharashtra - 440001") }
    var gstin by remember { mutableStateOf("") }
    var openHours by remember { mutableStateOf("8:00 AM – 10:00 PM (All Days)") }
    var loadDemoCatalog by remember { mutableStateOf(true) }

    val canSubmit = storeName.isNotBlank() && addressLine1.isNotBlank() && cityPincode.isNotBlank()

    AlertDialog(
        onDismissRequest = { /* Mandatory first-time setup */ },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Set Up Your Shop", style = MaterialTheme.typography.headlineSmall)
                    if (accountEmail.isNotBlank()) {
                        Text(
                            accountEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "This creates your private cloud store database. Your address & details will appear cleanly at the bottom of your storefront and PDF receipts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Shop / SuperMart Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboard_store_name")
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
                    value = addressLine1,
                    onValueChange = { addressLine1 = it },
                    label = { Text("Shop No., Market / Street Address *") },
                    placeholder = { Text("e.g. Shop 12, Sitabuldi Main Road") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("onboard_address")
                )
                OutlinedTextField(
                    value = cityPincode,
                    onValueChange = { cityPincode = it },
                    label = { Text("City, State & Pincode *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = { gstin = it },
                        label = { Text("GSTIN (Optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = openHours,
                        onValueChange = { openHours = it },
                        label = { Text("Hours") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Starting Inventory Choice",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                SetupOptionCard(
                    selected = loadDemoCatalog,
                    title = "Start with Demo Catalog (30 Items)",
                    subtitle = "Ready-to-edit Atta, Oil, Soap, LED bulbs + sample alerts to test immediately.",
                    onClick = { loadDemoCatalog = true }
                )
                SetupOptionCard(
                    selected = !loadDemoCatalog,
                    title = "Start Clean Empty Shop",
                    subtitle = "Blank cloud store so you can add only your own real shop products.",
                    onClick = { loadDemoCatalog = false }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = storeName.trim().ifBlank { "MKmart" }
                    onComplete(
                        StoreProfile(
                            storeName = cleanName,
                            tagline = "Smart Savings & Everyday Fresh Stock",
                            ownerName = ownerName.trim().ifBlank { "Shop Owner" },
                            phoneNumber = phone.filter { it.isDigit() }.takeLast(10),
                            addressLine1 = addressLine1.trim(),
                            cityPincode = cityPincode.trim(),
                            gstin = gstin.trim().uppercase(),
                            upiId = "",
                            openHours = openHours.trim().ifBlank { "8:00 AM – 10:00 PM (All Days)" },
                            receiptFooter = "Thank you for shopping at $cleanName!"
                        ),
                        loadDemoCatalog
                    )
                },
                enabled = canSubmit,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("onboard_submit_button")
            ) {
                Text("Launch My Shop")
            }
        }
    )
}

@Composable
private fun SetupOptionCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) sem.royalSoft else sem.surfaceSubtle,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.border)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
