package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.example.data.local.StoreProfile
import com.example.ui.theme.SuperMartTheme
import com.example.util.ShareHelper

const val MKMART_SUPPORT_EMAIL = "kukdesumit16@gmail.com"

private data class SupportFaqItem(val question: String, val answer: String)

private val supportFaqs = listOf(
    SupportFaqItem(
        "How do I give a bill after a customer purchases?",
        "Open POS & P&L, scan a barcode or pick an item and tap 'Add to Active Bill'. Then tap 'View Bill' to preview, share on WhatsApp, print, or save a GST PDF invoice."
    ),
    SupportFaqItem(
        "How do I add stock bought from a wholesale Vyapari?",
        "Open the Vyapari tab and tap 'Wholesale Purchase (Stock-In)'. Select all items purchased, quantities, and buy rates. Saving updates your stock AND logs the Vyapari due bill automatically."
    ),
    SupportFaqItem(
        "How can I check top-selling items and monthly profit?",
        "Open the Reports tab to see monthly Sales, Wholesale Cost, Net Profit/Loss, Inventory value, items running low, and the ranked list of best-selling products. You can export PDF or CSV reports."
    ),
    SupportFaqItem(
        "Is my shop data private from other shopkeepers?",
        "Yes. Every shopkeeper signs in with their own Google account and gets a completely separate, rule-protected cloud database for products, bills, Udhari, and Vyapari records."
    )
)

@Composable
fun CustomerSupportDialog(
    storeProfile: StoreProfile? = null,
    accountEmail: String = "",
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val sem = SuperMartTheme.semantic
    val topics = listOf("Billing & PDF", "Wholesale Stock-In", "Restock Alerts", "Sign-In / Cloud", "App Setup")
    var selectedTopic by remember { mutableStateOf(topics.first()) }
    var message by remember { mutableStateOf("") }
    var expandedFaqIndex by remember { mutableIntStateOf(-1) }

    val shopNameLabel = storeProfile?.storeName?.takeIf { it.isNotBlank() } ?: "MKmart User"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(sem.royalSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text("Customer Support", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "We are here to help every shopkeeper",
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
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Shop Customer Help Card (if shop phone is configured)
                if (storeProfile != null && storeProfile.phoneNumber.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = sem.profitSoft,
                        border = BorderStroke(1.dp, sem.profitBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = sem.profitDark, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${storeProfile.storeName} — Customer Helpdesk",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = sem.profitDark
                                )
                            }
                            Text(
                                text = "For order status, delivery, or billing queries, contact the shop directly (+91 ${storeProfile.phoneNumber}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { ShareHelper.dialPhone(context, storeProfile.phoneNumber) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("support_call_shop_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, sem.profitBorder)
                                ) {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(15.dp), tint = sem.profitDark)
                                    Spacer(Modifier.width(5.dp))
                                    Text("Call Shop", style = MaterialTheme.typography.labelMedium, color = sem.profitDark)
                                }
                                Button(
                                    onClick = {
                                        ShareHelper.shareOnWhatsApp(
                                            context,
                                            "Hello ${storeProfile.storeName} Support, I need assistance with my order/bill.",
                                            storeProfile.phoneNumber
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("support_whatsapp_shop_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = sem.profitDark, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Official MKmart Developer / App Support Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = sem.surfaceSubtle,
                    border = BorderStroke(1.dp, sem.border)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "MKmart App Support Team",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = MKMART_SUPPORT_EMAIL,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        ShareHelper.copyToClipboard(context, "MKmart Support Email", MKMART_SUPPORT_EMAIL)
                                        onNotify("Support email copied!")
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = sem.royalSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy email", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        Text(
                            text = "Topic",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            topics.forEach { topic ->
                                val selected = topic == selectedTopic
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { selectedTopic = topic },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.border)
                                ) {
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            label = { Text("Describe your issue or request") },
                            placeholder = { Text("e.g., Need help printing receipt or adding GST...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_message_input")
                        )

                        Button(
                            onClick = {
                                val body = buildString {
                                    appendLine("Hello MKmart Support Team,")
                                    appendLine()
                                    appendLine("Shop: $shopNameLabel")
                                    if (accountEmail.isNotBlank()) appendLine("Account: $accountEmail")
                                    appendLine("Topic: $selectedTopic")
                                    appendLine()
                                    appendLine(message.trim().ifBlank { "Please contact me regarding $selectedTopic." })
                                }
                                ShareHelper.sendEmail(
                                    context = context,
                                    toEmail = MKMART_SUPPORT_EMAIL,
                                    subject = "MKmart Support [$selectedTopic] - $shopNameLabel",
                                    body = body
                                )
                                onNotify("Opening email app for support...")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("support_send_email_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Send Support Request", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Helpful Quick FAQs
                Text(
                    text = "Quick Help & FAQs",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    supportFaqs.forEachIndexed { idx, faq ->
                        val expanded = expandedFaqIndex == idx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { expandedFaqIndex = if (expanded) -1 else idx },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, sem.border)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = faq.question,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Text(
                                        text = faq.answer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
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

@Composable
fun TermsConditionsDialog(
    onDismiss: () -> Unit,
    onOpenSupport: () -> Unit = {}
) {
    val sem = SuperMartTheme.semantic

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(sem.royalSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text("Terms & Conditions", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "MKmart Retail & Vyapar Cloud • Updated 2026",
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
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = sem.royalSoft,
                    border = BorderStroke(1.dp, sem.royalBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "By using MKmart, you agree to these Terms & Conditions and our privacy practices.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                TermsSection(
                    "1. Use of Service",
                    "MKmart is a shop management application designed for kirana stores, supermarkets, and wholesale/retail traders to manage inventory, counter billing, customer Udhari, Vyapari purchases, restock alerts, and monthly reports."
                )
                TermsSection(
                    "2. Account & Data Privacy",
                    "Each shopkeeper signs in using their own Google account. Your products, invoices, customer credit entries, and wholesale supplier bills are stored privately under your account ID. You retain full ownership of your business records and may export JSON/CSV/PDF backups at any time."
                )
                TermsSection(
                    "3. Billing, GST & Tax Accuracy",
                    "MKmart calculates GST-inclusive splits, invoices, and monthly profit/loss summaries based on the product prices, wholesale costs, and GST slabs you enter. Shop owners remain solely responsible for verifying invoice accuracy, HSN/GST rates, and filing tax returns with qualified accountants or government portals."
                )
                TermsSection(
                    "4. Udhari & Wholesale Records",
                    "Credit (Udhari) reminders and Vyapari payable balances are record-keeping tools provided for convenience. Always confirm payments and receipts directly with customers and wholesale distributors. MKmart is not a bank, lender, or payment processor."
                )
                TermsSection(
                    "5. Data Backups & Availability",
                    "While data syncs to secure cloud storage, shopkeepers are encouraged to export regular JSON backups and monthly CSV/PDF reports for accounting compliance and offline safekeeping."
                )
                TermsSection(
                    "6. Permissions & Acceptable Use",
                    "MKmart requests Camera access only for barcode scanning and Notification permission only for local restock reminders. You agree not to misuse the app for unlawful transactions, unauthorized sharing of other users' data, or fraudulent billing."
                )
                TermsSection(
                    "7. Support & Contact",
                    "For technical support, onboarding help, licensing inquiries, or account deletion requests, please reach our support team at $MKMART_SUPPORT_EMAIL."
                )

                HorizontalDivider(color = sem.border)
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSupport()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("terms_contact_support_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, sem.royalBorder)
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Contact Support Team", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("terms_accept_close_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("I Understand")
            }
        }
    )
}

@Composable
private fun TermsSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
