package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProductCategory
import com.example.data.model.StockStatus
import com.example.ui.AppMode
import com.example.ui.ToastEvent
import com.example.ui.ToastType
import com.example.ui.theme.IndigoInk
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.OrangeInk
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.RoseInk
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SkyInk
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SuperMartTheme
import com.example.ui.theme.TealInk
import com.example.ui.theme.TealSoft
import com.example.ui.theme.VioletInk
import com.example.ui.theme.VioletSoft

data class CategoryVisualStyle(
    val icon: ImageVector,
    val background: Color,
    val tint: Color
)

fun categoryVisualFor(categoryStored: String): CategoryVisualStyle {
    return when (ProductCategory.fromStored(categoryStored)) {
        ProductCategory.ALL -> CategoryVisualStyle(Icons.Rounded.LocalGroceryStore, IndigoSoft, IndigoInk)
        ProductCategory.GRAINS -> CategoryVisualStyle(Icons.Rounded.Grain, OrangeSoft, OrangeInk)
        ProductCategory.OILS_SPICES -> CategoryVisualStyle(Icons.Rounded.WaterDrop, RoseSoft, RoseInk)
        ProductCategory.DAIRY_SNACKS -> CategoryVisualStyle(Icons.Rounded.LocalGroceryStore, TealSoft, TealInk)
        ProductCategory.CLEANING -> CategoryVisualStyle(Icons.Rounded.CleaningServices, SkySoft, SkyInk)
        ProductCategory.ELECTRONICS -> CategoryVisualStyle(Icons.Rounded.Bolt, VioletSoft, VioletInk)
    }
}

@Composable
fun StatusBadge(
    status: StockStatus,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    val (bg, border, ink, label) = when (status) {
        StockStatus.IN_STOCK -> QuadColorLabel(sem.profitSoft, sem.profitBorder, sem.profitDark, "In Stock")
        StockStatus.LOW_STOCK -> QuadColorLabel(sem.warningSoft, sem.warningBorder, sem.warningDark, "Low Stock")
        StockStatus.KHATAM -> QuadColorLabel(sem.dangerSoft, sem.dangerBorder, sem.dangerDark, if (compact) "Khatam" else "Out of Stock / Khatam")
    }
    Surface(
        modifier = modifier,
        color = bg,
        border = BorderStroke(1.dp, border),
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(ink)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class QuadColorLabel(
    val bg: Color,
    val border: Color,
    val ink: Color,
    val label: String
)

@Composable
fun DealPill(tag: String, modifier: Modifier = Modifier) {
    if (tag.isBlank()) return
    val isReliance = tag.contains("Reliance", ignoreCase = true) || tag.contains("Smart", ignoreCase = true)
    val bg = if (isReliance) SuperMartTheme.semantic.royalSoft else IndigoSoft
    val ink = if (isReliance) MaterialTheme.colorScheme.primary else IndigoInk
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = ink,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun InstantSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("search_input"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sem.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ModeSwitchTopBar(
    storeName: String,
    storeAddressShort: String,
    mode: AppMode,
    cartItemCount: Int,
    alertBadgeCount: Int,
    restockAlertCount: Int = 0,
    onOpenDrawer: () -> Unit,
    onOpenRestockReminders: () -> Unit = {},
    onOpenStoreSettings: () -> Unit,
    onModeChange: (AppMode) -> Unit,
    onOpenCart: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onResetDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val sem = SuperMartTheme.semantic

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("drawer_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open menu and store address",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.ic_app_logo_fg),
                        contentDescription = "$storeName logo",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenDrawer)
                    ) {
                        Text(
                            text = storeName.ifBlank { "MKmart" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = storeAddressShort.ifBlank { "Tap menu to set shop address" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Restock Reminders Bell Icon with Badge
                    Box(contentAlignment = Alignment.TopEnd) {
                        IconButton(
                            onClick = onOpenRestockReminders,
                            modifier = Modifier.testTag("top_restock_bell_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Restock reminders",
                                tint = if (restockAlertCount > 0) sem.dangerDark else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        if (restockAlertCount > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(sem.danger),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (restockAlertCount > 9) "9+" else "$restockAlertCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (mode == AppMode.STOREFRONT) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            IconButton(
                                onClick = onOpenCart,
                                modifier = Modifier.testTag("top_cart_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingCart,
                                    contentDescription = "Open cart",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            if (cartItemCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (cartItemCount > 9) "9+" else "$cartItemCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("backup_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Backup and options",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Store Address & Settings") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenStoreSettings()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export JSON Backup") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExportBackup()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Restore JSON Backup") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = sem.profitDark)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onImportBackup()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reload Demo Data") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = sem.warningDark)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onResetDemo()
                                }
                            )
                        }
                    }
                }
            }

            // Segmented Mode Switch: Customer Storefront vs Shop Owner Admin
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                shape = RoundedCornerShape(14.dp),
                color = sem.surfaceMuted,
                border = BorderStroke(1.dp, sem.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModeTabPill(
                        selected = mode == AppMode.STOREFRONT,
                        label = "Customer Storefront",
                        icon = Icons.Rounded.Storefront,
                        badgeCount = 0,
                        onClick = { onModeChange(AppMode.STOREFRONT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_storefront_tab")
                    )
                    ModeTabPill(
                        selected = mode == AppMode.ADMIN,
                        label = "Shop Owner Admin",
                        icon = Icons.Rounded.AdminPanelSettings,
                        badgeCount = alertBadgeCount,
                        onClick = { onModeChange(AppMode.ADMIN) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_admin_tab")
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(sem.border)
            )
        }
    }
}

@Composable
private fun ModeTabPill(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeCount > 0) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(sem.danger),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingToastBanner(
    toast: ToastEvent?,
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        toast?.let { event ->
            val (bg, icon) = when (event.type) {
                ToastType.SUCCESS -> sem.profitDark to Icons.Rounded.CheckCircle
                ToastType.INFO -> MaterialTheme.colorScheme.primary to Icons.Rounded.Info
                ToastType.WARNING -> sem.warningDark to Icons.Rounded.WarningAmber
                ToastType.ERROR -> sem.dangerDark to Icons.Rounded.ErrorOutline
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = event.message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val sem = SuperMartTheme.semantic
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, sem.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(sem.surfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
