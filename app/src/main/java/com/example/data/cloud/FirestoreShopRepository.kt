package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.SeedData
import com.example.data.local.StoreProfile
import com.example.data.model.BackupPayload
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.UdhariEntity
import com.example.data.model.VyapariBillEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

data class StoreProfileCloudResult(
    val exists: Boolean,
    val setupCompleted: Boolean,
    val profile: StoreProfile
)

data class WholesalePurchaseLine(
    val product: ProductEntity,
    val quantity: Int,
    val unitCost: Double
) {
    val lineTotal: Double get() = quantity * unitCost
}

/**
 * Multi-tenant Cloud Firestore repository isolating every shopkeeper under /users/{uid}/...
 * Uses only the provisioned named database ID (R.string.firestore_database_id).
 */
class FirestoreShopRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val backupAdapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    // Thread-safe bidirectional mappings between Firestore String docIds and UI Long IDs
    private val idCounter = AtomicLong(1L)
    private val productDocToLong = ConcurrentHashMap<String, Long>()
    private val productLongToDoc = ConcurrentHashMap<Long, String>()
    private val saleDocToLong = ConcurrentHashMap<String, Long>()
    private val saleLongToDoc = ConcurrentHashMap<Long, String>()
    private val udhariDocToLong = ConcurrentHashMap<String, Long>()
    private val udhariLongToDoc = ConcurrentHashMap<Long, String>()
    private val vyapariDocToLong = ConcurrentHashMap<String, Long>()
    private val vyapariLongToDoc = ConcurrentHashMap<Long, String>()

    private fun mapDocId(docId: String, toLong: ConcurrentHashMap<String, Long>, toDoc: ConcurrentHashMap<Long, String>): Long {
        if (docId.isBlank()) return idCounter.getAndIncrement()
        return toLong.computeIfAbsent(docId) {
            val nextId = idCounter.getAndIncrement()
            toDoc[nextId] = docId
            nextId
        }
    }

    fun getProductDocId(longId: Long): String? = productLongToDoc[longId]
    fun getSaleDocId(longId: Long): String? = saleLongToDoc[longId]
    fun getUdhariDocId(longId: Long): String? = udhariLongToDoc[longId]
    fun getVyapariDocId(longId: Long): String? = vyapariLongToDoc[longId]

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access cloud shop data.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Signed-in account changed; cancelling write.")
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)
    private fun profileDoc(uid: String) = userRoot(uid).collection("store_profile").document("main")
    private fun productsCol(uid: String) = userRoot(uid).collection("products")
    private fun salesCol(uid: String) = userRoot(uid).collection("sales")
    private fun udhariCol(uid: String) = userRoot(uid).collection("udhari_entries")
    private fun vyapariCol(uid: String) = userRoot(uid).collection("vyapari_bills")
    private fun remindersCol(uid: String) = userRoot(uid).collection("restock_reminders")

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Real-time Observers ---

    fun observeStoreProfile(userId: String): Flow<StoreProfileCloudResult> = flow {
        val docRef = profileDoc(userId)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        StoreProfileCloudResult(
                            exists = false,
                            setupCompleted = false,
                            profile = StoreProfile(
                                storeName = "MKmart",
                                ownerName = auth.currentUser?.displayName.orEmpty().ifBlank { "Shop Owner" },
                                cityPincode = "Nagpur, Maharashtra - 440001",
                                addressLine1 = ""
                            )
                        )
                    } else {
                        val doc = snap.toObject(
                            StoreProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        StoreProfileCloudResult(
                            exists = true,
                            setupCompleted = doc?.setupCompleted ?: true,
                            profile = StoreProfile(
                                storeName = doc?.storeName?.ifBlank { "MKmart" } ?: "MKmart",
                                tagline = doc?.tagline ?: "Smart Savings & Everyday Fresh Stock",
                                ownerName = doc?.ownerName.orEmpty(),
                                phoneNumber = doc?.phoneNumber.orEmpty(),
                                addressLine1 = doc?.addressLine1.orEmpty(),
                                cityPincode = doc?.cityPincode.orEmpty(),
                                gstin = doc?.gstin.orEmpty(),
                                upiId = doc?.upiId.orEmpty(),
                                openHours = doc?.openHours?.ifBlank { "8:00 AM – 10:00 PM (All Days)" }
                                    ?: "8:00 AM – 10:00 PM (All Days)",
                                receiptFooter = doc?.receiptFooter.orEmpty()
                            )
                        )
                    }
                }
                .logAndRethrow(userId, OperationType.GET, docRef.path)
        )
    }

    fun observeProducts(userId: String): Flow<List<ProductEntity>> = flow {
        val col = productsCol(userId)
        emitAll(
            col.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { docSnap ->
                        val doc = docSnap.toObject(
                            ProductDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val localId = mapDocId(docSnap.id, productDocToLong, productLongToDoc)
                        ProductEntity(
                            id = localId,
                            name = doc.name,
                            brand = doc.brand,
                            unit = doc.unit,
                            category = doc.category,
                            mrp = doc.mrp,
                            sellPrice = doc.sellPrice,
                            wholesaleCost = doc.wholesaleCost,
                            stock = doc.stock.toInt(),
                            minStock = doc.minStock.toInt().coerceAtLeast(1),
                            dealTag = doc.dealTag,
                            barcode = doc.barcode,
                            gstRate = doc.gstRate.coerceIn(0.0, 28.0)
                        )
                    }.sortedBy { it.name.lowercase() }
                }
                .logAndRethrow(userId, OperationType.LIST, col.path)
        )
    }

    fun observeSales(userId: String): Flow<List<SaleEntity>> = flow {
        val col = salesCol(userId)
        emitAll(
            col.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { docSnap ->
                        val doc = docSnap.toObject(
                            SaleDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val localSaleId = mapDocId(docSnap.id, saleDocToLong, saleLongToDoc)
                        val localProductId = mapDocId(doc.productDocId, productDocToLong, productLongToDoc)
                        SaleEntity(
                            id = localSaleId,
                            productId = localProductId,
                            productName = doc.productName,
                            quantity = doc.quantity.toInt().coerceAtLeast(1),
                            unitSellPrice = doc.unitSellPrice,
                            unitWholesaleCost = doc.unitWholesaleCost,
                            timestampMillis = doc.timestampMillis,
                            invoiceNumber = doc.invoiceNumber,
                            gstRate = doc.gstRate.coerceIn(0.0, 28.0),
                            customerName = doc.customerName
                        )
                    }.sortedByDescending { it.timestampMillis }
                }
                .logAndRethrow(userId, OperationType.LIST, col.path)
        )
    }

    fun observeUdhariEntries(userId: String): Flow<List<UdhariEntity>> = flow {
        val col = udhariCol(userId)
        emitAll(
            col.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { docSnap ->
                        val doc = docSnap.toObject(
                            UdhariDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val localId = mapDocId(docSnap.id, udhariDocToLong, udhariLongToDoc)
                        UdhariEntity(
                            id = localId,
                            customerName = doc.customerName,
                            mobileNumber = doc.mobileNumber,
                            itemsNote = doc.itemsNote,
                            totalGiven = doc.totalGiven,
                            amountPaid = doc.amountPaid,
                            lastUpdatedMillis = doc.lastUpdatedMillis
                        )
                    }.sortedByDescending { (it.totalGiven - it.amountPaid) }
                }
                .logAndRethrow(userId, OperationType.LIST, col.path)
        )
    }

    fun observeVyapariBills(userId: String): Flow<List<VyapariBillEntity>> = flow {
        val col = vyapariCol(userId)
        emitAll(
            col.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { docSnap ->
                        val doc = docSnap.toObject(
                            VyapariBillDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val localId = mapDocId(docSnap.id, vyapariDocToLong, vyapariLongToDoc)
                        VyapariBillEntity(
                            id = localId,
                            agencyName = doc.agencyName,
                            contactPhone = doc.contactPhone,
                            billNumber = doc.billNumber,
                            billDateMillis = doc.billDateMillis,
                            dueDateMillis = doc.dueDateMillis,
                            totalAmount = doc.totalAmount,
                            amountPaid = doc.amountPaid,
                            notes = doc.notes
                        )
                    }.sortedBy { it.dueDateMillis }
                }
                .logAndRethrow(userId, OperationType.LIST, col.path)
        )
    }

    fun observeRestockReminders(userId: String): Flow<List<RestockReminderUi>> = flow {
        val col = remindersCol(userId)
        emitAll(
            col.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { docSnap ->
                        val doc = docSnap.toObject(
                            RestockReminderDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val safeStatus = if (doc.status == RestockReminderDoc.STATUS_RESTOCKED) {
                            RestockReminderDoc.STATUS_RESTOCKED
                        } else {
                            RestockReminderDoc.STATUS_PENDING
                        }
                        RestockReminderUi(
                            docId = docSnap.id,
                            productDocId = doc.productDocId,
                            productName = doc.productName,
                            targetQty = doc.targetQty.toInt().coerceAtLeast(1),
                            note = doc.note,
                            reminderDateMillis = doc.reminderDateMillis,
                            status = safeStatus
                        )
                    }.sortedWith(compareBy<RestockReminderUi> { !it.isPending }.thenBy { it.reminderDateMillis })
                }
                .logAndRethrow(userId, OperationType.LIST, col.path)
        )
    }

    // --- Store Profile & First-Time Shop Setup ---

    suspend fun saveStoreProfile(userId: String, profile: StoreProfile, setupCompleted: Boolean = true): Result<Unit> {
        val path = "users/$userId/store_profile/main"
        return try {
            val uid = requireUserId(userId)
            val ref = profileDoc(uid)
            val snap = ref.get().await()
            val cleanName = profile.storeName.trim().ifBlank { "MKmart" }.take(80)
            val fields = mapOf(
                "storeName" to cleanName,
                "tagline" to profile.tagline.trim().take(140),
                "ownerName" to profile.ownerName.trim().take(80),
                "phoneNumber" to profile.phoneNumber.filter { it.isDigit() }.takeLast(10),
                "addressLine1" to profile.addressLine1.trim().take(200),
                "cityPincode" to profile.cityPincode.trim().take(140),
                "gstin" to profile.gstin.trim().uppercase().take(32),
                "upiId" to profile.upiId.trim().take(100),
                "openHours" to profile.openHours.trim().take(100),
                "receiptFooter" to profile.receiptFooter.trim().take(240),
                "setupCompleted" to setupCompleted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                ref.set(
                    fields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setupNewShop(userId: String, profile: StoreProfile, loadDemoCatalog: Boolean): Result<Unit> {
        return try {
            saveStoreProfile(userId, profile, setupCompleted = true).getOrThrow()
            if (loadDemoCatalog) {
                seedDemoData(userId).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Products CRUD ---

    private fun productPayload(uid: String, product: ProductEntity, isCreate: Boolean): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "name" to product.name.trim().ifBlank { "Unnamed Item" }.take(120),
            "brand" to product.brand.trim().take(80),
            "unit" to product.unit.trim().take(50),
            "category" to product.category.trim().ifBlank { "Grains & Staples" }.take(60),
            "mrp" to product.mrp.coerceIn(0.0, 10_000_000.0),
            "sellPrice" to product.sellPrice.coerceIn(0.0, 10_000_000.0),
            "wholesaleCost" to product.wholesaleCost.coerceIn(0.0, 10_000_000.0),
            "stock" to product.stock.coerceIn(0, 1_000_000).toLong(),
            "minStock" to product.minStock.coerceIn(1, 100_000).toLong(),
            "dealTag" to product.dealTag.trim().take(50),
            "barcode" to product.barcode.trim().take(64),
            "gstRate" to product.gstRate.coerceIn(0.0, 28.0),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) {
            base["userId"] = uid
            base["createdAt"] = FieldValue.serverTimestamp()
        }
        return base
    }

    suspend fun addProduct(userId: String, product: ProductEntity): Result<Unit> {
        val colPath = "users/$userId/products"
        return try {
            val uid = requireUserId(userId)
            val docRef = productsCol(uid).document()
            docRef.set(productPayload(uid, product, isCreate = true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun updateProduct(userId: String, product: ProductEntity): Result<Unit> {
        val docId = getProductDocId(product.id)
        val path = "users/$userId/products/${docId ?: "missing"}"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Product reference missing." }
            productsCol(uid).document(docId).update(productPayload(uid, product, isCreate = false)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustStock(userId: String, productId: Long, delta: Int): Result<Int> {
        val docId = getProductDocId(productId)
        val path = "users/$userId/products/${docId ?: "missing"}"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Product reference missing." }
            val ref = productsCol(uid).document(docId)
            val newStock = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val current = (snap.getLong("stock") ?: 0L).toInt()
                val updated = (current + delta).coerceIn(0, 1_000_000)
                tx.update(ref, mapOf("stock" to updated.toLong(), "updatedAt" to FieldValue.serverTimestamp()))
                updated
            }.await()
            Result.success(newStock)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun restockAllLowItems(userId: String, products: List<ProductEntity>): Result<Int> {
        val path = "users/$userId/products"
        return try {
            val uid = requireUserId(userId)
            val toRestock = products.filter { it.orderQtyNeeded > 0 }
            if (toRestock.isEmpty()) return Result.success(0)
            toRestock.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { product ->
                    val docId = getProductDocId(product.id) ?: return@forEach
                    val newStock = (product.stock + product.orderQtyNeeded).coerceIn(0, 1_000_000).toLong()
                    batch.update(
                        productsCol(uid).document(docId),
                        mapOf("stock" to newStock, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
                batch.commit().await()
            }
            Result.success(toRestock.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(userId: String, productId: Long): Result<Unit> {
        val docId = getProductDocId(productId)
        val path = "users/$userId/products/${docId ?: "missing"}"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Product reference missing." }
            productsCol(uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Counter Sales (Atomic Stock Deduction & Undo) ---

    suspend fun recordCounterSale(
        userId: String,
        product: ProductEntity,
        quantity: Int,
        invoiceNumber: String,
        customerName: String
    ): Result<SaleEntity?> {
        val docId = getProductDocId(product.id)
        val path = "users/$userId/sales"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Product reference missing." }
            require(quantity >= 1) { "Quantity must be at least 1." }
            val prodRef = productsCol(uid).document(docId)
            val saleRef = salesCol(uid).document()
            val now = System.currentTimeMillis()
            val cleanCustomer = customerName.trim().ifBlank { "Walk-in Customer" }.take(100)
            val cleanInv = invoiceNumber.trim().ifBlank { "INV-WALKIN" }.take(64)

            val saleResult = db.runTransaction { tx ->
                val snap = tx.get(prodRef)
                if (!snap.exists()) return@runTransaction null
                val currentStock = (snap.getLong("stock") ?: 0L).toInt()
                if (currentStock < quantity) return@runTransaction null

                val pName = (snap.getString("name") ?: product.name).take(120)
                val pSell = snap.getDouble("sellPrice") ?: product.sellPrice
                val pCost = snap.getDouble("wholesaleCost") ?: product.wholesaleCost
                val pGst = (snap.getDouble("gstRate") ?: product.gstRate).coerceIn(0.0, 28.0)

                tx.update(
                    prodRef,
                    mapOf(
                        "stock" to (currentStock - quantity).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    saleRef,
                    mapOf(
                        "userId" to uid,
                        "productDocId" to docId,
                        "productName" to pName,
                        "quantity" to quantity.toLong(),
                        "unitSellPrice" to pSell,
                        "unitWholesaleCost" to pCost,
                        "timestampMillis" to now,
                        "invoiceNumber" to cleanInv,
                        "gstRate" to pGst,
                        "customerName" to cleanCustomer,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                SaleEntity(
                    id = mapDocId(saleRef.id, saleDocToLong, saleLongToDoc),
                    productId = product.id,
                    productName = pName,
                    quantity = quantity,
                    unitSellPrice = pSell,
                    unitWholesaleCost = pCost,
                    timestampMillis = now,
                    invoiceNumber = cleanInv,
                    gstRate = pGst,
                    customerName = cleanCustomer
                )
            }.await()
            Result.success(saleResult)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun undoSaleLine(userId: String, saleId: Long): Result<SaleEntity?> {
        val saleDocId = getSaleDocId(saleId)
        val path = "users/$userId/sales/${saleDocId ?: "missing"}"
        return try {
            val uid = requireUserId(userId)
            require(!saleDocId.isNullOrBlank()) { "Sale reference missing." }
            val saleRef = salesCol(uid).document(saleDocId)

            val undone = db.runTransaction { tx ->
                val saleSnap = tx.get(saleRef)
                if (!saleSnap.exists()) return@runTransaction null
                val productDocId = saleSnap.getString("productDocId").orEmpty()
                val qty = (saleSnap.getLong("quantity") ?: 0L).toInt()
                val pName = saleSnap.getString("productName").orEmpty()
                if (productDocId.isNotBlank() && qty > 0) {
                    val prodRef = productsCol(uid).document(productDocId)
                    val prodSnap = tx.get(prodRef)
                    if (prodSnap.exists()) {
                        val cur = (prodSnap.getLong("stock") ?: 0L).toInt()
                        tx.update(
                            prodRef,
                            mapOf(
                                "stock" to (cur + qty).coerceIn(0, 1_000_000).toLong(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                tx.delete(saleRef)
                SaleEntity(
                    id = saleId,
                    productId = mapDocId(productDocId, productDocToLong, productLongToDoc),
                    productName = pName,
                    quantity = qty,
                    unitSellPrice = saleSnap.getDouble("unitSellPrice") ?: 0.0,
                    unitWholesaleCost = saleSnap.getDouble("unitWholesaleCost") ?: 0.0,
                    timestampMillis = saleSnap.getLong("timestampMillis") ?: 0L,
                    invoiceNumber = saleSnap.getString("invoiceNumber").orEmpty(),
                    gstRate = saleSnap.getDouble("gstRate") ?: 5.0,
                    customerName = saleSnap.getString("customerName").orEmpty()
                )
            }.await()
            Result.success(undone)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Udhari CRUD ---

    suspend fun addUdhari(userId: String, entry: UdhariEntity): Result<Unit> {
        val path = "users/$userId/udhari_entries"
        return try {
            val uid = requireUserId(userId)
            val total = entry.totalGiven.coerceIn(0.0, 100_000_000.0)
            val paid = entry.amountPaid.coerceIn(0.0, total)
            udhariCol(uid).document().set(
                mapOf(
                    "userId" to uid,
                    "customerName" to entry.customerName.trim().ifBlank { "Customer" }.take(100),
                    "mobileNumber" to entry.mobileNumber.filter { it.isDigit() }.takeLast(10),
                    "itemsNote" to entry.itemsNote.trim().take(500),
                    "totalGiven" to total,
                    "amountPaid" to paid,
                    "lastUpdatedMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUdhari(userId: String, entry: UdhariEntity): Result<Unit> {
        val docId = getUdhariDocId(entry.id)
        val path = "users/$userId/udhari_entries/${docId ?: "missing"}"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Udhari reference missing." }
            val total = entry.totalGiven.coerceIn(0.0, 100_000_000.0)
            val paid = entry.amountPaid.coerceIn(0.0, total)
            udhariCol(uid).document(docId).update(
                mapOf(
                    "customerName" to entry.customerName.trim().ifBlank { "Customer" }.take(100),
                    "mobileNumber" to entry.mobileNumber.filter { it.isDigit() }.takeLast(10),
                    "itemsNote" to entry.itemsNote.trim().take(500),
                    "totalGiven" to total,
                    "amountPaid" to paid,
                    "lastUpdatedMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUdhari(userId: String, entryId: Long): Result<Unit> {
        val docId = getUdhariDocId(entryId)
        val path = "users/$userId/udhari_entries/${docId ?: "missing"}"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Udhari reference missing." }
            udhariCol(uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Vyapari Bills CRUD ---

    suspend fun addVyapariBill(userId: String, bill: VyapariBillEntity): Result<Unit> {
        val path = "users/$userId/vyapari_bills"
        return try {
            val uid = requireUserId(userId)
            val total = bill.totalAmount.coerceIn(0.0, 100_000_000.0)
            val paid = bill.amountPaid.coerceIn(0.0, total)
            vyapariCol(uid).document().set(
                mapOf(
                    "userId" to uid,
                    "agencyName" to bill.agencyName.trim().ifBlank { "Distributor" }.take(120),
                    "contactPhone" to bill.contactPhone.filter { it.isDigit() }.takeLast(10),
                    "billNumber" to bill.billNumber.trim().take(64),
                    "billDateMillis" to bill.billDateMillis.coerceAtLeast(1L),
                    "dueDateMillis" to bill.dueDateMillis.coerceAtLeast(1L),
                    "totalAmount" to total,
                    "amountPaid" to paid,
                    "notes" to bill.notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVyapariBill(userId: String, bill: VyapariBillEntity): Result<Unit> {
        val docId = getVyapariDocId(bill.id)
        val path = "users/$userId/vyapari_bills/${docId ?: "missing"}"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Vyapari bill reference missing." }
            val total = bill.totalAmount.coerceIn(0.0, 100_000_000.0)
            val paid = bill.amountPaid.coerceIn(0.0, total)
            vyapariCol(uid).document(docId).update(
                mapOf(
                    "agencyName" to bill.agencyName.trim().ifBlank { "Distributor" }.take(120),
                    "contactPhone" to bill.contactPhone.filter { it.isDigit() }.takeLast(10),
                    "billNumber" to bill.billNumber.trim().take(64),
                    "billDateMillis" to bill.billDateMillis.coerceAtLeast(1L),
                    "dueDateMillis" to bill.dueDateMillis.coerceAtLeast(1L),
                    "totalAmount" to total,
                    "amountPaid" to paid,
                    "notes" to bill.notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVyapariBill(userId: String, billId: Long): Result<Unit> {
        val docId = getVyapariDocId(billId)
        val path = "users/$userId/vyapari_bills/${docId ?: "missing"}"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Vyapari bill reference missing." }
            vyapariCol(uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically records a wholesale purchase from a big Vyapari:
     * 1. Logs the Vyapari bill (tracking paid vs balance due).
     * 2. Adds bought quantities straight into Inventory stock & updates wholesale cost.
     * 3. Marks matching pending restock reminders as RESTOCKED.
     */
    suspend fun recordWholesalePurchase(
        userId: String,
        agencyName: String,
        contactPhone: String,
        billNumber: String,
        billDateMillis: Long,
        dueDateMillis: Long,
        amountPaid: Double,
        extraNotes: String,
        lines: List<WholesalePurchaseLine>
    ): Result<Unit> {
        val path = "users/$userId/vyapari_bills"
        return try {
            val uid = requireUserId(userId)
            require(lines.isNotEmpty()) { "Add at least one purchased item." }
            val totalAmount = lines.sumOf { it.lineTotal }.coerceIn(0.0, 100_000_000.0)
            val paid = amountPaid.coerceIn(0.0, totalAmount)
            val itemsSummary = lines.joinToString(", ") { "${it.product.name} ×${it.quantity} @ ₹${it.unitCost.toInt()}" }
            val fullNotes = listOfNotNull(
                itemsSummary,
                extraNotes.trim().takeIf { it.isNotBlank() }
            ).joinToString(" | ").take(500)

            val purchasedDocIds = lines.mapNotNull { getProductDocId(it.product.id) }.toSet()

            // Query matching pending reminders outside the transaction so updates remain atomic
            val pendingRemSnap = if (purchasedDocIds.isNotEmpty()) {
                remindersCol(uid).whereEqualTo("status", RestockReminderDoc.STATUS_PENDING).get().await()
            } else null

            val matchingReminderRefs = pendingRemSnap?.documents
                ?.filter { it.getString("productDocId") in purchasedDocIds }
                ?.map { it.reference }
                .orEmpty()

            val billRef = vyapariCol(uid).document()
            db.runTransaction { tx ->
                // Read phase first (Firestore requirement)
                val prodRefsAndLines = lines.mapNotNull { line ->
                    val docId = getProductDocId(line.product.id) ?: return@mapNotNull null
                    Triple(productsCol(uid).document(docId), tx.get(productsCol(uid).document(docId)), line)
                }

                // Write phase: increment stock & update wholesaleCost
                prodRefsAndLines.forEach { (prodRef, snap, line) ->
                    if (snap.exists()) {
                        val curStock = (snap.getLong("stock") ?: 0L).toInt()
                        val nextStock = (curStock + line.quantity).coerceIn(0, 1_000_000).toLong()
                        tx.update(
                            prodRef,
                            mapOf(
                                "stock" to nextStock,
                                "wholesaleCost" to line.unitCost.coerceIn(0.0, 10_000_000.0),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                // Write phase: log Vyapari bill
                tx.set(
                    billRef,
                    mapOf(
                        "userId" to uid,
                        "agencyName" to agencyName.trim().ifBlank { "Wholesale Vyapari" }.take(120),
                        "contactPhone" to contactPhone.filter { it.isDigit() }.takeLast(10),
                        "billNumber" to billNumber.trim().take(64),
                        "billDateMillis" to billDateMillis.coerceAtLeast(1L),
                        "dueDateMillis" to dueDateMillis.coerceAtLeast(1L),
                        "totalAmount" to totalAmount,
                        "amountPaid" to paid,
                        "notes" to fullNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // Write phase: resolve matching pending restock reminders
                matchingReminderRefs.forEach { remRef ->
                    tx.update(
                        remRef,
                        mapOf(
                            "status" to RestockReminderDoc.STATUS_RESTOCKED,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Restock Reminders CRUD ---

    suspend fun addRestockReminder(
        userId: String,
        product: ProductEntity,
        targetQty: Int,
        note: String,
        reminderDateMillis: Long
    ): Result<Unit> {
        val docId = getProductDocId(product.id)
        val path = "users/$userId/restock_reminders"
        return try {
            val uid = requireUserId(userId)
            require(!docId.isNullOrBlank()) { "Product reference missing." }
            remindersCol(uid).document().set(
                mapOf(
                    "userId" to uid,
                    "productDocId" to docId,
                    "productName" to product.name.trim().take(120),
                    "targetQty" to targetQty.coerceIn(1, 100_000).toLong(),
                    "note" to note.trim().take(300),
                    "reminderDateMillis" to reminderDateMillis.coerceAtLeast(1L),
                    "status" to RestockReminderDoc.STATUS_PENDING,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeRestockReminder(userId: String, reminder: RestockReminderUi): Result<Unit> {
        val remPath = "users/$userId/restock_reminders/${reminder.docId}"
        return try {
            val uid = requireUserId(userId)
            val prodRef = productsCol(uid).document(reminder.productDocId)
            val remRef = remindersCol(uid).document(reminder.docId)
            db.runTransaction { tx ->
                val prodSnap = tx.get(prodRef)
                if (prodSnap.exists()) {
                    val cur = (prodSnap.getLong("stock") ?: 0L).toInt()
                    val next = (cur + reminder.targetQty).coerceIn(0, 1_000_000).toLong()
                    tx.update(prodRef, mapOf("stock" to next, "updatedAt" to FieldValue.serverTimestamp()))
                }
                tx.update(
                    remRef,
                    mapOf(
                        "status" to RestockReminderDoc.STATUS_RESTOCKED,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, remPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRestockReminder(userId: String, reminderDocId: String): Result<Unit> {
        val path = "users/$userId/restock_reminders/$reminderDocId"
        return try {
            val uid = requireUserId(userId)
            remindersCol(uid).document(reminderDocId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Seeding / Launch-Day Clear / JSON Backup & Restore ---

    private suspend fun clearCollection(uid: String, collectionName: String) {
        val snap = userRoot(uid).collection(collectionName).get().await()
        snap.documents.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    suspend fun seedDemoData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            clearCollection(uid, "products")
            clearCollection(uid, "sales")
            clearCollection(uid, "udhari_entries")
            clearCollection(uid, "vyapari_bills")
            clearCollection(uid, "restock_reminders")

            val seedProducts = SeedData.products()
            val productNameToDocId = mutableMapOf<String, String>()
            val seededWithIds = mutableListOf<ProductEntity>()

            val pBatch = db.batch()
            seedProducts.forEachIndexed { idx, p ->
                val ref = productsCol(uid).document()
                val localId = mapDocId(ref.id, productDocToLong, productLongToDoc)
                productNameToDocId[p.name] = ref.id
                seededWithIds.add(p.copy(id = localId))
                pBatch.set(ref, productPayload(uid, p, isCreate = true))
            }
            pBatch.commit().await()

            val txBatch = db.batch()
            val sales = SeedData.initialSales(seededWithIds)
            sales.forEach { s ->
                val prodDocId = productNameToDocId[s.productName] ?: productNameToDocId.values.first()
                txBatch.set(
                    salesCol(uid).document(),
                    mapOf(
                        "userId" to uid,
                        "productDocId" to prodDocId,
                        "productName" to s.productName.take(120),
                        "quantity" to s.quantity.toLong(),
                        "unitSellPrice" to s.unitSellPrice,
                        "unitWholesaleCost" to s.unitWholesaleCost,
                        "timestampMillis" to s.timestampMillis,
                        "invoiceNumber" to s.invoiceNumber.take(64),
                        "gstRate" to s.gstRate.coerceIn(0.0, 28.0),
                        "customerName" to s.customerName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            SeedData.udhariEntries().forEach { u ->
                txBatch.set(
                    udhariCol(uid).document(),
                    mapOf(
                        "userId" to uid,
                        "customerName" to u.customerName.take(100),
                        "mobileNumber" to u.mobileNumber.take(20),
                        "itemsNote" to u.itemsNote.take(500),
                        "totalGiven" to u.totalGiven,
                        "amountPaid" to u.amountPaid,
                        "lastUpdatedMillis" to u.lastUpdatedMillis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            SeedData.vyapariBills().forEach { b ->
                txBatch.set(
                    vyapariCol(uid).document(),
                    mapOf(
                        "userId" to uid,
                        "agencyName" to b.agencyName.take(120),
                        "contactPhone" to b.contactPhone.take(20),
                        "billNumber" to b.billNumber.take(64),
                        "billDateMillis" to b.billDateMillis,
                        "dueDateMillis" to b.dueDateMillis,
                        "totalAmount" to b.totalAmount,
                        "amountPaid" to b.amountPaid,
                        "notes" to b.notes.take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            // Pre-create one helpful pending restock reminder for the first Khatam item
            seededWithIds.firstOrNull { it.stock == 0 }?.let { khatamItem ->
                val prodDocId = productNameToDocId[khatamItem.name]
                if (!prodDocId.isNullOrBlank()) {
                    txBatch.set(
                        remindersCol(uid).document(),
                        mapOf(
                            "userId" to uid,
                            "productDocId" to prodDocId,
                            "productName" to khatamItem.name.take(120),
                            "targetQty" to khatamItem.orderQtyNeeded.coerceAtLeast(10).toLong(),
                            "note" to "Urgent Khatam item — order from wholesale distributor",
                            "reminderDateMillis" to System.currentTimeMillis(),
                            "status" to RestockReminderDoc.STATUS_PENDING,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            txBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearDemoTransactions(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            clearCollection(uid, "sales")
            clearCollection(uid, "udhari_entries")
            clearCollection(uid, "vyapari_bills")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun exportBackupJson(
        products: List<ProductEntity>,
        sales: List<SaleEntity>,
        udhariEntries: List<UdhariEntity>,
        vyapariBills: List<VyapariBillEntity>
    ): String = withContext(Dispatchers.IO) {
        val payload = BackupPayload(
            version = 3,
            exportedAtMillis = System.currentTimeMillis(),
            products = products,
            sales = sales,
            udhariEntries = udhariEntries,
            vyapariBills = vyapariBills
        )
        backupAdapter.toJson(payload)
    }

    suspend fun restoreBackupJson(userId: String, json: String): Result<BackupPayload> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val payload = withContext(Dispatchers.IO) {
                backupAdapter.fromJson(json)
                    ?: throw IllegalArgumentException("Backup file could not be parsed.")
            }
            require(payload.products.isNotEmpty() || payload.udhariEntries.isNotEmpty() || payload.vyapariBills.isNotEmpty()) {
                "Backup file contains no records."
            }
            clearCollection(uid, "products")
            clearCollection(uid, "sales")
            clearCollection(uid, "udhari_entries")
            clearCollection(uid, "vyapari_bills")

            val oldIdToDocId = mutableMapOf<Long, String>()
            payload.products.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { p ->
                    val ref = productsCol(uid).document()
                    oldIdToDocId[p.id] = ref.id
                    batch.set(ref, productPayload(uid, p, isCreate = true))
                }
                batch.commit().await()
            }
            payload.sales.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { s ->
                    val mappedDocId = oldIdToDocId[s.productId] ?: oldIdToDocId.values.firstOrNull() ?: "unknown"
                    batch.set(
                        salesCol(uid).document(),
                        mapOf(
                            "userId" to uid,
                            "productDocId" to mappedDocId,
                            "productName" to s.productName.take(120),
                            "quantity" to s.quantity.coerceAtLeast(1).toLong(),
                            "unitSellPrice" to s.unitSellPrice.coerceAtLeast(0.0),
                            "unitWholesaleCost" to s.unitWholesaleCost.coerceAtLeast(0.0),
                            "timestampMillis" to s.timestampMillis.coerceAtLeast(1L),
                            "invoiceNumber" to s.invoiceNumber.ifBlank { "INV-BACKUP" }.take(64),
                            "gstRate" to s.gstRate.coerceIn(0.0, 28.0),
                            "customerName" to s.customerName.ifBlank { "Walk-in Customer" }.take(100),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            payload.udhariEntries.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { u ->
                    val total = u.totalGiven.coerceAtLeast(0.0)
                    batch.set(
                        udhariCol(uid).document(),
                        mapOf(
                            "userId" to uid,
                            "customerName" to u.customerName.ifBlank { "Customer" }.take(100),
                            "mobileNumber" to u.mobileNumber.filter { it.isDigit() }.takeLast(10),
                            "itemsNote" to u.itemsNote.take(500),
                            "totalGiven" to total,
                            "amountPaid" to u.amountPaid.coerceIn(0.0, total),
                            "lastUpdatedMillis" to u.lastUpdatedMillis.coerceAtLeast(1L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            payload.vyapariBills.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { b ->
                    val total = b.totalAmount.coerceAtLeast(0.0)
                    batch.set(
                        vyapariCol(uid).document(),
                        mapOf(
                            "userId" to uid,
                            "agencyName" to b.agencyName.ifBlank { "Distributor" }.take(120),
                            "contactPhone" to b.contactPhone.filter { it.isDigit() }.takeLast(10),
                            "billNumber" to b.billNumber.take(64),
                            "billDateMillis" to b.billDateMillis.coerceAtLeast(1L),
                            "dueDateMillis" to b.dueDateMillis.coerceAtLeast(1L),
                            "totalAmount" to total,
                            "amountPaid" to b.amountPaid.coerceIn(0.0, total),
                            "notes" to b.notes.take(500),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(payload)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
