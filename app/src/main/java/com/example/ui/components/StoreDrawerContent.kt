package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.formatInr
import com.example.ui.AdminTab
import com.example.ui.AppMode
import com.example.ui.SuperMartUiState
import com.example.ui.theme.SuperMartTheme

@Composable
fun StoreDrawerContent(
    state: SuperMartUiState,
    onSelectStorefront: () -> Unit,
    onSelectAdminTab: (AdminTab) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenRestockReminders: () -> Unit,
    onOpenStoreSettings: () -> Unit,
    onExportGstCsv: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onStartFresh: () -> Unit,
    onReloadDemo: () -> Unit,
    onOpenSupport: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val sem = SuperMartTheme.semantic
    val profile = state.storeProfile

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        modifier = Modifier.width(316.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            // Store Identity & Address Header Card (Gmail-style Account/Shop Card)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenStoreSettings)
                    .testTag("drawer_store_header"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_app_logo_fg),
                                contentDescription = profile.storeName,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = profile.storeName,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile.ownerName.ifBlank { "Shop Owner" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit store address",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                    Spacer(Modifier.height(10.dp))

                    DrawerAddressLine(Icons.Rounded.LocationOn, profile.fullAddress.ifBlank { "Tap to set shop address" })
                    Spacer(Modifier.height(5.dp))
                    DrawerAddressLine(
                        Icons.Rounded.Phone,
                        if (profile.phoneNumber.isNotBlank()) "+91 ${profile.phoneNumber}" else "Tap to add WhatsApp number"
                    )
                    Spacer(Modifier.height(5.dp))
                    DrawerAddressLine(Icons.Rounded.Schedule, profile.openHours)
                    if (profile.gstin.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "GSTIN: ${profile.gstin}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (state.accountEmail.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Account: ${state.accountEmail}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            DrawerSectionLabel("STORE & MODULES")

            // Gmail-style Rounded Active Pill Items
            DrawerPillRow(
                icon = Icons.Rounded.Storefront,
                label = "Customer Storefront",
                badgeText = "${state.products.size}",
                selected = state.mode == AppMode.STOREFRONT,
                onClick = onSelectStorefront,
                modifier = Modifier.testTag("drawer_storefront")
            )
            DrawerPillRow(
                icon = Icons.Rounded.Inventory2,
                label = "Inventory & Khatam",
                badgeText = if (state.khatamProducts.isNotEmpty()) "${state.khatamProducts.size} out" else "${state.products.size}",
                badgeAlert = state.khatamProducts.isNotEmpty(),
                selected = state.mode == AppMode.ADMIN && state.adminTab == AdminTab.INVENTORY,
                onClick = { onSelectAdminTab(AdminTab.INVENTORY) },
                modifier = Modifier.testTag("drawer_inventory")
            )
            DrawerPillRow(
                icon = Icons.Rounded.PointOfSale,
                label = "POS Billing & P&L",
                badgeText = "${state.groupedInvoices.size} bills",
                selected = state.mode == AppMode.ADMIN && state.adminTab == AdminTab.BILLING,
                onClick = { onSelectAdminTab(AdminTab.BILLING) },
                modifier = Modifier.testTag("drawer_billing")
            )
            DrawerPillRow(
                icon = Icons.Rounded.Assessment,
                label = "Monthly Reports & Top",
                badgeText = state.selectedMonthOption.shortLabel,
                selected = state.mode == AppMode.ADMIN && state.adminTab == AdminTab.REPORTS,
                onClick = { onSelectAdminTab(AdminTab.REPORTS) },
                modifier = Modifier.testTag("drawer_reports")
            )
            DrawerPillRow(
                icon = Icons.Rounded.AccountBalanceWallet,
                label = "Customer Udhari",
                badgeText = if (state.totalUdhariPending > 0) formatInr(state.totalUdhariPending) else "Clear",
                badgeAlert = state.totalUdhariPending > 0,
                selected = state.mode == AppMode.ADMIN && state.adminTab == AdminTab.UDHARI,
                onClick = { onSelectAdminTab(AdminTab.UDHARI) },
                modifier = Modifier.testTag("drawer_udhari")
            )
            DrawerPillRow(
                icon = Icons.Rounded.LocalShipping,
                label = "Vyapari Dues",
                badgeText = if (state.overdueVyapariCount > 0) "${state.overdueVyapariCount} overdue" else formatInr(state.totalVyapariDue),
                badgeAlert = state.overdueVyapariCount > 0,
                selected = state.mode == AppMode.ADMIN && state.adminTab == AdminTab.VYAPARI,
                onClick = { onSelectAdminTab(AdminTab.VYAPARI) },
                modifier = Modifier.testTag("drawer_vyapari")
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = sem.border)
            Spacer(Modifier.height(10.dp))
            DrawerSectionLabel("QUICK ACTIONS")

            DrawerPillRow(
                icon = Icons.Rounded.NotificationsActive,
                label = "Restock Reminders",
                badgeText = if (state.restockBadgeCount > 0) "${state.restockBadgeCount} alert" else "OK",
                badgeAlert = state.khatamProducts.isNotEmpty(),
                selected = false,
                onClick = onOpenRestockReminders,
                modifier = Modifier.testTag("drawer_restock_reminders")
            )
            DrawerPillRow(
                icon = Icons.Rounded.QrCodeScanner,
                label = "Scan Barcode (POS)",
                selected = false,
                onClick = onOpenScanner,
                modifier = Modifier.testTag("drawer_scan_barcode")
            )
            DrawerPillRow(
                icon = Icons.Rounded.Settings,
                label = "Edit Address & Shop Details",
                selected = false,
                onClick = onOpenStoreSettings,
                modifier = Modifier.testTag("drawer_store_settings")
            )
            DrawerPillRow(
                icon = Icons.Rounded.Download,
                label = "Export Monthly GST CSV",
                badgeText = state.selectedMonthOption.shortLabel,
                selected = false,
                onClick = onExportGstCsv
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = sem.border)
            Spacer(Modifier.height(10.dp))
            DrawerSectionLabel("DATA & BACKUP")

            DrawerPillRow(
                icon = Icons.Rounded.CloudUpload,
                label = "Export JSON Backup",
                selected = false,
                onClick = onExportBackup
            )
            DrawerPillRow(
                icon = Icons.Rounded.CloudDownload,
                label = "Restore JSON Backup",
                selected = false,
                onClick = onImportBackup
            )
            DrawerPillRow(
                icon = Icons.Rounded.CleaningServices,
                label = "Start Fresh (Clear Demo Bills)",
                selected = false,
                onClick = onStartFresh,
                modifier = Modifier.testTag("drawer_start_fresh")
            )
            DrawerPillRow(
                icon = Icons.Rounded.RestartAlt,
                label = "Reload Demo Data",
                selected = false,
                onClick = onReloadDemo
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = sem.border)
            Spacer(Modifier.height(8.dp))
            DrawerSectionLabel("HELP & LEGAL")

            DrawerPillRow(
                icon = Icons.Rounded.SupportAgent,
                label = "Customer Support",
                selected = false,
                onClick = onOpenSupport,
                modifier = Modifier.testTag("drawer_customer_support")
            )
            DrawerPillRow(
                icon = Icons.Rounded.Gavel,
                label = "Terms & Conditions",
                selected = false,
                onClick = onOpenTerms,
                modifier = Modifier.testTag("drawer_terms_conditions")
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = sem.border)
            Spacer(Modifier.height(8.dp))

            DrawerPillRow(
                icon = Icons.Rounded.Logout,
                label = "Sign Out / Switch Shop",
                selected = false,
                onClick = onSignOut,
                modifier = Modifier.testTag("drawer_sign_out")
            )

            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = sem.profitSoft,
                border = BorderStroke(1.dp, sem.profitBorder)
            ) {
                Text(
                    text = "Synced privately to your cloud shop account. Every shopkeeper gets separate stock, bills & ledgers.",
                    style = MaterialTheme.typography.labelSmall,
                    color = sem.profitDark,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun DrawerAddressLine(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerPillRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeAlert: Boolean = false
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) sem.royalSoft else Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        badgeAlert -> sem.dangerSoft
                        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else -> sem.surfaceMuted
                    }
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            badgeAlert -> sem.dangerDark
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
