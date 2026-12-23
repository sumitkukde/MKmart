package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

enum class ProductCategory(
    val displayName: String,
    val shortName: String
) {
    ALL("All Items", "All"),
    GRAINS("Grains & Staples", "Grains"),
    OILS_SPICES("Oils & Spices", "Oils & Spices"),
    DAIRY_SNACKS("Dairy & Snacks", "Dairy & Snacks"),
    CLEANING("Home Cleaning", "Cleaning"),
    ELECTRONICS("Electronics & Gadgets", "Electronics");

    companion object {
        fun fromStored(value: String): ProductCategory =
            entries.firstOrNull { it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) }
                ?: GRAINS

        val selectableCategories: List<ProductCategory> =
            entries.filter { it != ALL }
    }
}

enum class StockStatus {
    IN_STOCK,
    LOW_STOCK,
    KHATAM
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String,
    val unit: String,
    val category: String,
    val mrp: Double,
    val sellPrice: Double,
    val wholesaleCost: Double,
    val stock: Int,
    val minStock: Int,
    val dealTag: String = "",
    val barcode: String = "",
    val gstRate: Double = 5.0
) {
    val discountPercent: Int
        get() = if (mrp > sellPrice && mrp > 0) {
            (((mrp - sellPrice) / mrp) * 100.0).roundToInt()
        } else 0

    val stockStatus: StockStatus
        get() = when {
            stock <= 0 -> StockStatus.KHATAM
            stock < minStock -> StockStatus.LOW_STOCK
            else -> StockStatus.IN_STOCK
        }

    val orderQtyNeeded: Int
        get() = max(0, (minStock * 2) - stock).takeIf { stock < minStock } ?: 0

    val unitProfit: Double
        get() = sellPrice - wholesaleCost
}

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productName: String,
    val quantity: Int,
    val unitSellPrice: Double,
    val unitWholesaleCost: Double,
    val timestampMillis: Long = System.currentTimeMillis(),
    val invoiceNumber: String = "",
    val gstRate: Double = 5.0,
    val customerName: String = "Walk-in Customer"
) {
    val revenue: Double get() = quantity * unitSellPrice
    val cost: Double get() = quantity * unitWholesaleCost
    val netProfit: Double get() = revenue - cost
    val taxableValue: Double
        get() = if (gstRate > 0.0) revenue / (1.0 + (gstRate / 100.0)) else revenue
    val gstAmount: Double get() = (revenue - taxableValue).coerceAtLeast(0.0)
    val cgstAmount: Double get() = gstAmount / 2.0
    val sgstAmount: Double get() = gstAmount / 2.0
}

@Entity(tableName = "udhari_entries")
data class UdhariEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerName: String,
    val mobileNumber: String,
    val itemsNote: String,
    val totalGiven: Double,
    val amountPaid: Double,
    val lastUpdatedMillis: Long = System.currentTimeMillis()
) {
    val pendingBalance: Double get() = max(0.0, totalGiven - amountPaid)
}

@Entity(tableName = "vyapari_bills")
data class VyapariBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agencyName: String,
    val contactPhone: String = "",
    val billNumber: String = "",
    val billDateMillis: Long,
    val dueDateMillis: Long,
    val totalAmount: Double,
    val amountPaid: Double,
    val notes: String = ""
) {
    val balanceDue: Double get() = max(0.0, totalAmount - amountPaid)

    val isOverdue: Boolean
        get() = balanceDue > 0.0 && dueDateMillis < startOfTodayMillis()

    val daysDeltaFromToday: Long
        get() = TimeUnit.MILLISECONDS.toDays(dueDateMillis - startOfTodayMillis())
}

data class BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val products: List<ProductEntity> = emptyList(),
    val sales: List<SaleEntity> = emptyList(),
    val udhariEntries: List<UdhariEntity> = emptyList(),
    val vyapariBills: List<VyapariBillEntity> = emptyList()
)

private val inrLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()

fun formatInr(amount: Double, showDecimals: Boolean = false): String {
    val formatter = NumberFormat.getCurrencyInstance(inrLocale).apply {
        maximumFractionDigits = if (showDecimals) 2 else 0
        minimumFractionDigits = if (showDecimals) 2 else 0
    }
    return formatter.format(amount)
}

fun formatShortDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun formatDayMonth(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun formatTimeShort(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun startOfTodayMillis(): Long {
    val cal = java.util.Calendar.getInstance()
    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun daysFromNowMillis(daysOffset: Int): Long {
    return startOfTodayMillis() + TimeUnit.DAYS.toMillis(daysOffset.toLong())
}

fun monthKeyOf(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
    return sdf.format(Date(millis))
}

fun formatMonthYear(millis: Long): String {
    val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun formatMonthShort(millis: Long): String {
    val sdf = SimpleDateFormat("MMM yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun generateInvoiceNumber(timestampMillis: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyMMdd", Locale.US)
    val suffix = ((timestampMillis / 1000L) % 10000L).toString().padStart(4, '0')
    return "INV-${sdf.format(Date(timestampMillis))}-$suffix"
}

data class InvoiceSummary(
    val invoiceNumber: String,
    val customerName: String,
    val timestampMillis: Long,
    val lines: List<SaleEntity>
) {
    val totalAmount: Double get() = lines.sumOf { it.revenue }
    val totalTaxable: Double get() = lines.sumOf { it.taxableValue }
    val totalGst: Double get() = lines.sumOf { it.gstAmount }
    val totalProfit: Double get() = lines.sumOf { it.netProfit }
    val totalItems: Int get() = lines.sumOf { it.quantity }
}

