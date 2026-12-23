package com.example.data.local

import android.content.Context
import androidx.core.content.edit

data class StoreProfile(
    val storeName: String = "MKmart",
    val tagline: String = "Smart Savings & Everyday Fresh Stock",
    val ownerName: String = "MKmart Store Owner",
    val phoneNumber: String = "9876543210",
    val addressLine1: String = "Shop No. 12, Main Market Road",
    val cityPincode: String = "Pune, Maharashtra - 411001",
    val gstin: String = "27AABCM1234F1Z5",
    val upiId: String = "",
    val openHours: String = "8:00 AM – 10:00 PM (All Days)",
    val receiptFooter: String = "Thank you for shopping at MKmart! Exchange within 7 days with bill."
) {
    val fullAddress: String
        get() = listOf(addressLine1.trim(), cityPincode.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
}

class StoreProfileStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("mkmart_store_profile", Context.MODE_PRIVATE)

    fun load(): StoreProfile = StoreProfile(
        storeName = prefs.getString(KEY_STORE_NAME, "MKmart") ?: "MKmart",
        tagline = prefs.getString(KEY_TAGLINE, "Smart Savings & Everyday Fresh Stock")
            ?: "Smart Savings & Everyday Fresh Stock",
        ownerName = prefs.getString(KEY_OWNER_NAME, "MKmart Store Owner") ?: "MKmart Store Owner",
        phoneNumber = prefs.getString(KEY_PHONE, "9876543210") ?: "9876543210",
        addressLine1 = prefs.getString(KEY_ADDRESS_1, "Shop No. 12, Main Market Road")
            ?: "Shop No. 12, Main Market Road",
        cityPincode = prefs.getString(KEY_CITY_PIN, "Pune, Maharashtra - 411001")
            ?: "Pune, Maharashtra - 411001",
        gstin = prefs.getString(KEY_GSTIN, "27AABCM1234F1Z5") ?: "27AABCM1234F1Z5",
        upiId = prefs.getString(KEY_UPI, "") ?: "",
        openHours = prefs.getString(KEY_HOURS, "8:00 AM – 10:00 PM (All Days)")
            ?: "8:00 AM – 10:00 PM (All Days)",
        receiptFooter = prefs.getString(
            KEY_FOOTER,
            "Thank you for shopping at MKmart! Exchange within 7 days with bill."
        ) ?: "Thank you for shopping at MKmart! Exchange within 7 days with bill."
    )

    fun save(profile: StoreProfile) {
        prefs.edit {
            putString(KEY_STORE_NAME, profile.storeName.trim().ifBlank { "MKmart" })
            putString(KEY_TAGLINE, profile.tagline.trim())
            putString(KEY_OWNER_NAME, profile.ownerName.trim())
            putString(KEY_PHONE, profile.phoneNumber.filter { it.isDigit() }.takeLast(10))
            putString(KEY_ADDRESS_1, profile.addressLine1.trim())
            putString(KEY_CITY_PIN, profile.cityPincode.trim())
            putString(KEY_GSTIN, profile.gstin.trim().uppercase())
            putString(KEY_UPI, profile.upiId.trim())
            putString(KEY_HOURS, profile.openHours.trim())
            putString(KEY_FOOTER, profile.receiptFooter.trim())
        }
    }

    private companion object {
        const val KEY_STORE_NAME = "store_name"
        const val KEY_TAGLINE = "tagline"
        const val KEY_OWNER_NAME = "owner_name"
        const val KEY_PHONE = "phone"
        const val KEY_ADDRESS_1 = "address_1"
        const val KEY_CITY_PIN = "city_pin"
        const val KEY_GSTIN = "gstin"
        const val KEY_UPI = "upi"
        const val KEY_HOURS = "hours"
        const val KEY_FOOTER = "footer"
    }
}
