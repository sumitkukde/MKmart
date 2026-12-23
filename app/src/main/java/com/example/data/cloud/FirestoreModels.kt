package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StoreProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeName: String = "MKmart",
    val tagline: String = "Smart Savings & Everyday Fresh Stock",
    val ownerName: String = "",
    val phoneNumber: String = "",
    val addressLine1: String = "",
    val cityPincode: String = "",
    val gstin: String = "",
    val upiId: String = "",
    val openHours: String = "8:00 AM – 10:00 PM (All Days)",
    val receiptFooter: String = "Thank you for shopping at MKmart! Exchange within 7 days with bill.",
    val setupCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val brand: String = "",
    val unit: String = "",
    val category: String = "",
    val mrp: Double = 0.0,
    val sellPrice: Double = 0.0,
    val wholesaleCost: Double = 0.0,
    val stock: Long = 0L,
    val minStock: Long = 1L,
    val dealTag: String = "",
    val barcode: String = "",
    val gstRate: Double = 5.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SaleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productDocId: String = "",
    val productName: String = "",
    val quantity: Long = 1L,
    val unitSellPrice: Double = 0.0,
    val unitWholesaleCost: Double = 0.0,
    val timestampMillis: Long = 0L,
    val invoiceNumber: String = "",
    val gstRate: Double = 5.0,
    val customerName: String = "Walk-in Customer",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UdhariDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val mobileNumber: String = "",
    val itemsNote: String = "",
    val totalGiven: Double = 0.0,
    val amountPaid: Double = 0.0,
    val lastUpdatedMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VyapariBillDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val agencyName: String = "",
    val contactPhone: String = "",
    val billNumber: String = "",
    val billDateMillis: Long = 0L,
    val dueDateMillis: Long = 0L,
    val totalAmount: Double = 0.0,
    val amountPaid: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RestockReminderDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productDocId: String = "",
    val productName: String = "",
    val targetQty: Long = 1L,
    val note: String = "",
    val reminderDateMillis: Long = 0L,
    val status: String = STATUS_PENDING,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_RESTOCKED = "RESTOCKED"
    }
}

data class RestockReminderUi(
    val docId: String,
    val productDocId: String,
    val productName: String,
    val targetQty: Int,
    val note: String,
    val reminderDateMillis: Long,
    val status: String
) {
    val isPending: Boolean get() = status == RestockReminderDoc.STATUS_PENDING
}
