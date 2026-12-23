package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.UdhariEntity
import com.example.data.model.VyapariBillEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SuperMartDao {

    // Products
    @Query("SELECT * FROM products ORDER BY CASE WHEN stock <= 0 THEN 0 WHEN stock < minStock THEN 1 ELSE 2 END, name ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun getProductCount(): Int

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("UPDATE products SET stock = MAX(0, stock + :delta) WHERE id = :id")
    suspend fun adjustStock(id: Long, delta: Int)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    // Sales
    @Query("SELECT * FROM sales ORDER BY timestampMillis DESC")
    fun observeSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getSaleById(id: Long): SaleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(sales: List<SaleEntity>)

    @Query("DELETE FROM sales WHERE id = :id")
    suspend fun deleteSaleById(id: Long)

    @Query("DELETE FROM sales")
    suspend fun clearSales()

    // Udhari Khata
    @Query("SELECT * FROM udhari_entries ORDER BY (totalGiven - amountPaid) DESC, lastUpdatedMillis DESC")
    fun observeUdhariEntries(): Flow<List<UdhariEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUdhari(entry: UdhariEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUdhariList(entries: List<UdhariEntity>)

    @Update
    suspend fun updateUdhari(entry: UdhariEntity)

    @Query("DELETE FROM udhari_entries WHERE id = :id")
    suspend fun deleteUdhariById(id: Long)

    @Query("DELETE FROM udhari_entries")
    suspend fun clearUdhari()

    // Vyapari Bills
    @Query("SELECT * FROM vyapari_bills ORDER BY CASE WHEN (totalAmount - amountPaid) > 0 THEN 0 ELSE 1 END, dueDateMillis ASC")
    fun observeVyapariBills(): Flow<List<VyapariBillEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVyapariBill(bill: VyapariBillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVyapariBills(bills: List<VyapariBillEntity>)

    @Update
    suspend fun updateVyapariBill(bill: VyapariBillEntity)

    @Query("DELETE FROM vyapari_bills WHERE id = :id")
    suspend fun deleteVyapariBillById(id: Long)

    @Query("DELETE FROM vyapari_bills")
    suspend fun clearVyapariBills()

    // Snapshot Queries (for JSON Backup)
    @Query("SELECT * FROM products")
    suspend fun getAllProductsOnce(): List<ProductEntity>

    @Query("SELECT * FROM sales")
    suspend fun getAllSalesOnce(): List<SaleEntity>

    @Query("SELECT * FROM udhari_entries")
    suspend fun getAllUdhariOnce(): List<UdhariEntity>

    @Query("SELECT * FROM vyapari_bills")
    suspend fun getAllVyapariOnce(): List<VyapariBillEntity>

    @Transaction
    suspend fun recordCounterSaleAtomic(
        productId: Long,
        quantity: Int,
        invoiceNumber: String,
        customerName: String
    ): SaleEntity? {
        val product = getProductById(productId) ?: return null
        if (quantity <= 0 || product.stock < quantity) return null
        adjustStock(productId, -quantity)
        val sale = SaleEntity(
            productId = product.id,
            productName = product.name,
            quantity = quantity,
            unitSellPrice = product.sellPrice,
            unitWholesaleCost = product.wholesaleCost,
            timestampMillis = System.currentTimeMillis(),
            invoiceNumber = invoiceNumber,
            gstRate = product.gstRate,
            customerName = customerName.ifBlank { "Walk-in Customer" }
        )
        val id = insertSale(sale)
        return sale.copy(id = id)
    }

    @Transaction
    suspend fun undoSaleLineAtomic(saleId: Long): SaleEntity? {
        val sale = getSaleById(saleId) ?: return null
        adjustStock(sale.productId, sale.quantity)
        deleteSaleById(saleId)
        return sale
    }

    @Transaction
    suspend fun replaceAllData(
        products: List<ProductEntity>,
        sales: List<SaleEntity>,
        udhariEntries: List<UdhariEntity>,
        vyapariBills: List<VyapariBillEntity>
    ) {
        clearProducts()
        clearSales()
        clearUdhari()
        clearVyapariBills()
        insertProducts(products)
        insertSales(sales)
        insertUdhariList(udhariEntries)
        insertVyapariBills(vyapariBills)
    }
}
