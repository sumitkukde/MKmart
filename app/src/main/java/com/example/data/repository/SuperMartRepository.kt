package com.example.data.repository

import com.example.data.local.SeedData
import com.example.data.local.SuperMartDao
import com.example.data.model.BackupPayload
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.UdhariEntity
import com.example.data.model.VyapariBillEntity
import com.example.data.model.generateInvoiceNumber
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SuperMartRepository(
    private val dao: SuperMartDao
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val backupAdapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val sales: Flow<List<SaleEntity>> = dao.observeSales()
    val udhariEntries: Flow<List<UdhariEntity>> = dao.observeUdhariEntries()
    val vyapariBills: Flow<List<VyapariBillEntity>> = dao.observeVyapariBills()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getProductCount() == 0) {
            seedDemoData()
        } else {
            backfillMissingBarcodesAndInvoices()
        }
    }

    private suspend fun backfillMissingBarcodesAndInvoices() {
        val seedMap = SeedData.products().associateBy { it.name.lowercase() }
        val existingProducts = dao.getAllProductsOnce()
        existingProducts.forEach { product ->
            if (product.barcode.isBlank()) {
                val seed = seedMap[product.name.lowercase()]
                val fallbackBarcode = seed?.barcode ?: "89099${product.id.toString().padStart(8, '0')}"
                val gst = seed?.gstRate ?: product.gstRate
                dao.updateProduct(product.copy(barcode = fallbackBarcode, gstRate = gst))
            }
        }
        val productGstById = dao.getAllProductsOnce().associate { it.id to it.gstRate }
        val existingSales = dao.getAllSalesOnce()
        val missingInvoices = existingSales.filter { it.invoiceNumber.isBlank() }
        if (missingInvoices.isNotEmpty()) {
            val updated = missingInvoices.map { sale ->
                sale.copy(
                    invoiceNumber = generateInvoiceNumber(sale.timestampMillis),
                    gstRate = productGstById[sale.productId] ?: sale.gstRate
                )
            }
            dao.insertSales(updated)
        }
    }

    suspend fun seedDemoData() = withContext(Dispatchers.IO) {
        dao.clearProducts()
        dao.clearSales()
        dao.clearUdhari()
        dao.clearVyapariBills()
        dao.insertProducts(SeedData.products())
        val insertedProducts = dao.getAllProductsOnce()
        dao.insertSales(SeedData.initialSales(insertedProducts))
        dao.insertUdhariList(SeedData.udhariEntries())
        dao.insertVyapariBills(SeedData.vyapariBills())
    }

    suspend fun clearDemoTransactions() = withContext(Dispatchers.IO) {
        dao.clearSales()
        dao.clearUdhari()
        dao.clearVyapariBills()
    }

    suspend fun addProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        dao.insertProduct(product)
    }

    suspend fun updateProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        dao.updateProduct(product)
    }

    suspend fun findProductByBarcode(rawBarcode: String): ProductEntity? =
        withContext(Dispatchers.IO) {
            val trimmed = rawBarcode.trim()
            if (trimmed.isBlank()) return@withContext null
            dao.getProductByBarcode(trimmed)
        }

    suspend fun adjustStock(productId: Long, delta: Int) = withContext(Dispatchers.IO) {
        dao.adjustStock(productId, delta)
    }

    suspend fun deleteProduct(productId: Long) = withContext(Dispatchers.IO) {
        dao.deleteProductById(productId)
    }

    suspend fun recordCounterSale(
        productId: Long,
        quantity: Int,
        invoiceNumber: String,
        customerName: String
    ): SaleEntity? = withContext(Dispatchers.IO) {
        dao.recordCounterSaleAtomic(productId, quantity, invoiceNumber, customerName)
    }

    suspend fun undoSaleLine(saleId: Long): SaleEntity? = withContext(Dispatchers.IO) {
        dao.undoSaleLineAtomic(saleId)
    }

    suspend fun addUdhari(entry: UdhariEntity) = withContext(Dispatchers.IO) {
        dao.insertUdhari(entry)
    }

    suspend fun addMoreUdhari(entryId: Long, extraAmount: Double, noteAppend: String) =
        withContext(Dispatchers.IO) {
            val all = dao.getAllUdhariOnce()
            val target = all.firstOrNull { it.id == entryId } ?: return@withContext
            val mergedNote = if (noteAppend.isBlank()) target.itemsNote
            else "${target.itemsNote} • $noteAppend"
            dao.updateUdhari(
                target.copy(
                    totalGiven = target.totalGiven + extraAmount,
                    itemsNote = mergedNote,
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            )
        }

    suspend fun recordUdhariPayment(entryId: Long, amountReceived: Double) =
        withContext(Dispatchers.IO) {
            val all = dao.getAllUdhariOnce()
            val target = all.firstOrNull { it.id == entryId } ?: return@withContext
            val newPaid = (target.amountPaid + amountReceived).coerceAtMost(target.totalGiven)
            dao.updateUdhari(
                target.copy(
                    amountPaid = newPaid,
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            )
        }

    suspend fun deleteUdhari(entryId: Long) = withContext(Dispatchers.IO) {
        dao.deleteUdhariById(entryId)
    }

    suspend fun addVyapariBill(bill: VyapariBillEntity) = withContext(Dispatchers.IO) {
        dao.insertVyapariBill(bill)
    }

    suspend fun recordVyapariPayment(billId: Long, amountPaidNow: Double) =
        withContext(Dispatchers.IO) {
            val all = dao.getAllVyapariOnce()
            val target = all.firstOrNull { it.id == billId } ?: return@withContext
            val newPaid = (target.amountPaid + amountPaidNow).coerceAtMost(target.totalAmount)
            dao.updateVyapariBill(target.copy(amountPaid = newPaid))
        }

    suspend fun deleteVyapariBill(billId: Long) = withContext(Dispatchers.IO) {
        dao.deleteVyapariBillById(billId)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val payload = BackupPayload(
            version = 2,
            exportedAtMillis = System.currentTimeMillis(),
            products = dao.getAllProductsOnce(),
            sales = dao.getAllSalesOnce(),
            udhariEntries = dao.getAllUdhariOnce(),
            vyapariBills = dao.getAllVyapariOnce()
        )
        backupAdapter.toJson(payload)
    }

    suspend fun restoreBackupJson(json: String): Result<BackupPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = backupAdapter.fromJson(json)
                    ?: throw IllegalArgumentException("Backup file could not be parsed.")
                require(payload.products.isNotEmpty() || payload.udhariEntries.isNotEmpty() || payload.vyapariBills.isNotEmpty()) {
                    "Backup file contains no records."
                }
                dao.replaceAllData(
                    products = payload.products,
                    sales = payload.sales,
                    udhariEntries = payload.udhariEntries,
                    vyapariBills = payload.vyapariBills
                )
                payload
            }
        }
}
