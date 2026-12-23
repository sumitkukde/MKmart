package com.example.data.local

import com.example.data.model.ProductCategory
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.UdhariEntity
import com.example.data.model.VyapariBillEntity
import com.example.data.model.daysFromNowMillis

object SeedData {

    fun products(): List<ProductEntity> = listOf(
        // Grains & Staples (6) — 0% / 5% GST
        ProductEntity(
            name = "Aashirvaad Shudh Chakki Atta",
            brand = "ITC",
            unit = "10 kg",
            category = ProductCategory.GRAINS.displayName,
            mrp = 495.0,
            sellPrice = 429.0,
            wholesaleCost = 385.0,
            stock = 5,
            minStock = 10,
            dealTag = "DMart Deal",
            barcode = "8901725123456",
            gstRate = 5.0
        ),
        ProductEntity(
            name = "India Gate Classic Basmati Rice",
            brand = "KRBL",
            unit = "5 kg",
            category = ProductCategory.GRAINS.displayName,
            mrp = 685.0,
            sellPrice = 579.0,
            wholesaleCost = 505.0,
            stock = 14,
            minStock = 6,
            dealTag = "Super Saver",
            barcode = "8901537012345",
            gstRate = 5.0
        ),
        ProductEntity(
            name = "Tata Sampann Unpolished Toor Dal",
            brand = "Tata",
            unit = "1 kg",
            category = ProductCategory.GRAINS.displayName,
            mrp = 215.0,
            sellPrice = 179.0,
            wholesaleCost = 152.0,
            stock = 22,
            minStock = 10,
            dealTag = "DMart Deal",
            barcode = "8904043901015",
            gstRate = 5.0
        ),
        ProductEntity(
            name = "Madhur Pure Sulphur-Free Sugar",
            brand = "Madhur",
            unit = "5 kg",
            category = ProductCategory.GRAINS.displayName,
            mrp = 280.0,
            sellPrice = 232.0,
            wholesaleCost = 208.0,
            stock = 18,
            minStock = 8,
            dealTag = "",
            barcode = "8906008940021",
            gstRate = 5.0
        ),
        ProductEntity(
            name = "Fortune Thick Poha",
            brand = "Fortune",
            unit = "1 kg",
            category = ProductCategory.GRAINS.displayName,
            mrp = 78.0,
            sellPrice = 62.0,
            wholesaleCost = 49.0,
            stock = 25,
            minStock = 8,
            dealTag = "",
            barcode = "8906007284455",
            gstRate = 0.0
        ),
        ProductEntity(
            name = "Rajdhani Kabuli Chana",
            brand = "Rajdhani",
            unit = "1 kg",
            category = ProductCategory.GRAINS.displayName,
            mrp = 185.0,
            sellPrice = 154.0,
            wholesaleCost = 128.0,
            stock = 12,
            minStock = 6,
            dealTag = "",
            barcode = "8906001380114",
            gstRate = 5.0
        ),

        // Oils & Spices (6) — 1 KHATAM item (5% / 12% GST)
        ProductEntity(
            name = "Fortune Sunlite Sunflower Oil",
            brand = "Fortune",
            unit = "1 L",
            category = ProductCategory.OILS_SPICES.displayName,
            mrp = 165.0,
            sellPrice = 138.0,
            wholesaleCost = 124.0,
            stock = 0, // KHATAM #1
            minStock = 12,
            dealTag = "DMart Deal",
            barcode = "8906007281119",
            gstRate = 5.0
        ),
        ProductEntity(
            name = "Amul Pure Cow Ghee",
            brand = "Amul",
            unit = "1 L",
            category = ProductCategory.OILS_SPICES.displayName,
            mrp = 665.0,
            sellPrice = 609.0,
            wholesaleCost = 555.0,
            stock = 3,
            minStock = 8,
            dealTag = "Reliance Smart",
            barcode = "8901262150118",
            gstRate = 12.0
        ),
        ProductEntity(
            name = "Saffola Gold Blended Oil Jar",
            brand = "Marico",
            unit = "5 L",
            category = ProductCategory.OILS_SPICES.displayName,
            mrp = 995.0,
            sellPrice = 819.0,
            wholesaleCost = 740.0,
            stock = 9,
            minStock = 4,
            dealTag = "Super Saver",
            barcode = "8901088001502",
            gstRate = 5.0
        ),
        ProductEntity(
            name = "Tata Salt Vacuum Evaporated",
            brand = "Tata",
            unit = "1 kg",
            category = ProductCategory.OILS_SPICES.displayName,
            mrp = 30.0,
            sellPrice = 26.0,
            wholesaleCost = 22.0,
            stock = 40,
            minStock = 15,
            dealTag = "",
            barcode = "8904043901022",
            gstRate = 0.0
        ),
        ProductEntity(
            name = "Everest Turmeric Powder",
            brand = "Everest",
            unit = "200 g",
            category = ProductCategory.OILS_SPICES.displayName,
            mrp = 88.0,
            sellPrice = 74.0,
            wholesaleCost = 58.0,
            stock = 19,
            minStock = 8,
            dealTag = "",
            barcode = "8901786101201",
            gstRate = 5.0
        ),
        ProductEntity(
            name = "MDH Kashmiri Lal Mirch",
            brand = "MDH",
            unit = "100 g",
            category = ProductCategory.OILS_SPICES.displayName,
            mrp = 105.0,
            sellPrice = 89.0,
            wholesaleCost = 70.0,
            stock = 16,
            minStock = 6,
            dealTag = "",
            barcode = "8902167002013",
            gstRate = 5.0
        ),

        // Dairy & Snacks (7) — 5% / 12% / 18% GST
        ProductEntity(
            name = "Tata Tea Gold Leaf",
            brand = "Tata",
            unit = "500 g",
            category = ProductCategory.DAIRY_SNACKS.displayName,
            mrp = 310.0,
            sellPrice = 259.0,
            wholesaleCost = 222.0,
            stock = 4,
            minStock = 10,
            dealTag = "DMart Deal",
            barcode = "8901052002019",
            gstRate = 5.0
        ),
        ProductEntity(
            name = "Amul Taaza Toned Milk Tetra",
            brand = "Amul",
            unit = "1 L",
            category = ProductCategory.DAIRY_SNACKS.displayName,
            mrp = 74.0,
            sellPrice = 69.0,
            wholesaleCost = 62.0,
            stock = 30,
            minStock = 12,
            dealTag = "",
            barcode = "8901262200011",
            gstRate = 0.0
        ),
        ProductEntity(
            name = "Amul Pasteurised Butter",
            brand = "Amul",
            unit = "500 g",
            category = ProductCategory.DAIRY_SNACKS.displayName,
            mrp = 295.0,
            sellPrice = 274.0,
            wholesaleCost = 248.0,
            stock = 11,
            minStock = 6,
            dealTag = "Fresh Stock",
            barcode = "8901262010016",
            gstRate = 12.0
        ),
        ProductEntity(
            name = "Maggi 2-Minute Masala Noodles",
            brand = "Nestle",
            unit = "Pack of 12",
            category = ProductCategory.DAIRY_SNACKS.displayName,
            mrp = 168.0,
            sellPrice = 148.0,
            wholesaleCost = 129.0,
            stock = 24,
            minStock = 10,
            dealTag = "DMart Deal",
            barcode = "8901058852429",
            gstRate = 12.0
        ),
        ProductEntity(
            name = "Haldiram's Aloo Bhujia",
            brand = "Haldiram's",
            unit = "400 g",
            category = ProductCategory.DAIRY_SNACKS.displayName,
            mrp = 115.0,
            sellPrice = 96.0,
            wholesaleCost = 76.0,
            stock = 20,
            minStock = 8,
            dealTag = "",
            barcode = "8904004400137",
            gstRate = 12.0
        ),
        ProductEntity(
            name = "Parle-G Gold Biscuits Mega",
            brand = "Parle",
            unit = "1 kg",
            category = ProductCategory.DAIRY_SNACKS.displayName,
            mrp = 140.0,
            sellPrice = 112.0,
            wholesaleCost = 94.0,
            stock = 17,
            minStock = 8,
            dealTag = "Best Value",
            barcode = "8901719125478",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Britannia Good Day Cashew",
            brand = "Britannia",
            unit = "600 g",
            category = ProductCategory.DAIRY_SNACKS.displayName,
            mrp = 150.0,
            sellPrice = 119.0,
            wholesaleCost = 96.0,
            stock = 15,
            minStock = 6,
            dealTag = "",
            barcode = "8901063010635",
            gstRate = 18.0
        ),

        // Home Cleaning (6) — 1 KHATAM item (18% GST)
        ProductEntity(
            name = "Surf Excel Easy Wash Detergent",
            brand = "HUL",
            unit = "1.5 kg",
            category = ProductCategory.CLEANING.displayName,
            mrp = 240.0,
            sellPrice = 199.0,
            wholesaleCost = 171.0,
            stock = 0, // KHATAM #2
            minStock = 8,
            dealTag = "DMart Deal",
            barcode = "8901030865412",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Vim Dishwash Liquid Gel Lemon",
            brand = "HUL",
            unit = "750 ml",
            category = ProductCategory.CLEANING.displayName,
            mrp = 215.0,
            sellPrice = 169.0,
            wholesaleCost = 138.0,
            stock = 18,
            minStock = 8,
            dealTag = "Reliance Smart",
            barcode = "8901030812348",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Harpic Power Plus Toilet Cleaner",
            brand = "Reckitt",
            unit = "1 L",
            category = ProductCategory.CLEANING.displayName,
            mrp = 225.0,
            sellPrice = 184.0,
            wholesaleCost = 152.0,
            stock = 14,
            minStock = 6,
            dealTag = "",
            barcode = "8901396115106",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Lizol Disinfectant Floor Cleaner",
            brand = "Reckitt",
            unit = "2 L",
            category = ProductCategory.CLEANING.displayName,
            mrp = 445.0,
            sellPrice = 349.0,
            wholesaleCost = 295.0,
            stock = 10,
            minStock = 5,
            dealTag = "Super Saver",
            barcode = "8901396387206",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Dettol Liquid Handwash Refill",
            brand = "Reckitt",
            unit = "675 ml",
            category = ProductCategory.CLEANING.displayName,
            mrp = 159.0,
            sellPrice = 119.0,
            wholesaleCost = 96.0,
            stock = 16,
            minStock = 6,
            dealTag = "",
            barcode = "8901396350309",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Ariel Matic Front Load Powder",
            brand = "P&G",
            unit = "2 kg",
            category = ProductCategory.CLEANING.displayName,
            mrp = 560.0,
            sellPrice = 449.0,
            wholesaleCost = 385.0,
            stock = 9,
            minStock = 5,
            dealTag = "DMart Deal",
            barcode = "4902430841528",
            gstRate = 18.0
        ),

        // Reliance Smart Electronics & Gadgets (5) — 1 KHATAM item (18% GST)
        ProductEntity(
            name = "Philips 9W Smart LED Bulb",
            brand = "Philips",
            unit = "Pack of 2",
            category = ProductCategory.ELECTRONICS.displayName,
            mrp = 498.0,
            sellPrice = 349.0,
            wholesaleCost = 260.0,
            stock = 0, // KHATAM #3
            minStock = 10,
            dealTag = "Reliance Smart",
            barcode = "8718696543210",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Anchor 4-Socket Extension Board",
            brand = "Panasonic",
            unit = "2 m Cable",
            category = ProductCategory.ELECTRONICS.displayName,
            mrp = 650.0,
            sellPrice = 449.0,
            wholesaleCost = 335.0,
            stock = 8,
            minStock = 4,
            dealTag = "Reliance Smart",
            barcode = "8904182004521",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Mi 10000mAh Fast Power Bank",
            brand = "Xiaomi",
            unit = "22.5W USB-C",
            category = ProductCategory.ELECTRONICS.displayName,
            mrp = 2199.0,
            sellPrice = 1199.0,
            wholesaleCost = 975.0,
            stock = 6,
            minStock = 3,
            dealTag = "Smart Deal",
            barcode = "6934177718523",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "boAt BassHeads 100 Earphones",
            brand = "boAt",
            unit = "3.5mm Wired",
            category = ProductCategory.ELECTRONICS.displayName,
            mrp = 999.0,
            sellPrice = 349.0,
            wholesaleCost = 245.0,
            stock = 2,
            minStock = 6,
            dealTag = "Reliance Smart",
            barcode = "8904130831249",
            gstRate = 18.0
        ),
        ProductEntity(
            name = "Signoraware Modular Containers",
            brand = "Signoraware",
            unit = "Set of 6",
            category = ProductCategory.ELECTRONICS.displayName,
            mrp = 799.0,
            sellPrice = 499.0,
            wholesaleCost = 365.0,
            stock = 12,
            minStock = 5,
            dealTag = "Best Value",
            barcode = "8901982041115",
            gstRate = 12.0
        )
    )

    fun initialSales(seededProducts: List<ProductEntity>): List<SaleEntity> {
        fun idOf(namePart: String): ProductEntity =
            seededProducts.firstOrNull { it.name.contains(namePart, ignoreCase = true) }
                ?: seededProducts.first()

        val atta = idOf("Aashirvaad")
        val rice = idOf("Basmati")
        val oil = idOf("Saffola")
        val tea = idOf("Tata Tea")
        val powerBank = idOf("Power Bank")
        val lizol = idOf("Lizol")
        val container = idOf("Signoraware")

        return listOf(
            SaleEntity(
                productId = atta.id,
                productName = atta.name,
                quantity = 4,
                unitSellPrice = atta.sellPrice,
                unitWholesaleCost = atta.wholesaleCost,
                timestampMillis = daysFromNowMillis(-4) + 39_600_000L,
                invoiceNumber = "INV-261218-1001",
                gstRate = atta.gstRate,
                customerName = "Rajesh Sharma"
            ),
            SaleEntity(
                productId = rice.id,
                productName = rice.name,
                quantity = 3,
                unitSellPrice = rice.sellPrice,
                unitWholesaleCost = rice.wholesaleCost,
                timestampMillis = daysFromNowMillis(-3) + 43_200_000L,
                invoiceNumber = "INV-261219-1002",
                gstRate = rice.gstRate,
                customerName = "Sneha Kulkarni"
            ),
            SaleEntity(
                productId = oil.id,
                productName = oil.name,
                quantity = 2,
                unitSellPrice = oil.sellPrice,
                unitWholesaleCost = oil.wholesaleCost,
                timestampMillis = daysFromNowMillis(-2) + 54_000_000L,
                invoiceNumber = "INV-261220-1003",
                gstRate = oil.gstRate,
                customerName = "Amit Joshi"
            ),
            SaleEntity(
                productId = powerBank.id,
                productName = powerBank.name,
                quantity = 2,
                unitSellPrice = powerBank.sellPrice,
                unitWholesaleCost = powerBank.wholesaleCost,
                timestampMillis = daysFromNowMillis(-1) + 46_800_000L,
                invoiceNumber = "INV-261221-1004",
                gstRate = powerBank.gstRate,
                customerName = "Manoj Verma"
            ),
            SaleEntity(
                productId = tea.id,
                productName = tea.name,
                quantity = 5,
                unitSellPrice = tea.sellPrice,
                unitWholesaleCost = tea.wholesaleCost,
                timestampMillis = daysFromNowMillis(-1) + 61_200_000L,
                invoiceNumber = "INV-261221-1004",
                gstRate = tea.gstRate,
                customerName = "Manoj Verma"
            ),
            SaleEntity(
                productId = lizol.id,
                productName = lizol.name,
                quantity = 3,
                unitSellPrice = lizol.sellPrice,
                unitWholesaleCost = lizol.wholesaleCost,
                timestampMillis = daysFromNowMillis(0) + 36_000_000L,
                invoiceNumber = "INV-261222-1005",
                gstRate = lizol.gstRate,
                customerName = "Priya Deshmukh"
            ),
            SaleEntity(
                productId = container.id,
                productName = container.name,
                quantity = 2,
                unitSellPrice = container.sellPrice,
                unitWholesaleCost = container.wholesaleCost,
                timestampMillis = daysFromNowMillis(0) + 39_000_000L,
                invoiceNumber = "INV-261222-1005",
                gstRate = container.gstRate,
                customerName = "Priya Deshmukh"
            )
        )
    }

    fun udhariEntries(): List<UdhariEntity> = listOf(
        UdhariEntity(
            customerName = "Rajesh Sharma",
            mobileNumber = "9820451123",
            itemsNote = "Aashirvaad Atta 10kg, Amul Ghee 1L, Sugar 5kg",
            totalGiven = 2450.0,
            amountPaid = 800.0,
            lastUpdatedMillis = daysFromNowMillis(-2)
        ),
        UdhariEntity(
            customerName = "Priya Deshmukh",
            mobileNumber = "9765320987",
            itemsNote = "Monthly ration pack + Vim Gel & Lizol 2L",
            totalGiven = 1890.0,
            amountPaid = 1200.0,
            lastUpdatedMillis = daysFromNowMillis(-1)
        ),
        UdhariEntity(
            customerName = "Manoj Verma",
            mobileNumber = "9890123456",
            itemsNote = "Mi 10000mAh Power Bank + Anchor Extension Board",
            totalGiven = 1648.0,
            amountPaid = 0.0,
            lastUpdatedMillis = daysFromNowMillis(-5)
        )
    )

    fun vyapariBills(): List<VyapariBillEntity> = listOf(
        VyapariBillEntity(
            agencyName = "Shree Ganesh Agro Traders",
            contactPhone = "9822104455",
            billNumber = "SG-2026-418",
            billDateMillis = daysFromNowMillis(-14),
            dueDateMillis = daysFromNowMillis(-4), // Overdue alert!
            totalAmount = 42500.0,
            amountPaid = 25000.0,
            notes = "Atta sacks, Basmati rice, Sunflower oil cartons"
        ),
        VyapariBillEntity(
            agencyName = "Bharat FMCG & Smart Distributors",
            contactPhone = "9811907788",
            billNumber = "BF-2026-892",
            billDateMillis = daysFromNowMillis(-3),
            dueDateMillis = daysFromNowMillis(11),
            totalAmount = 28400.0,
            amountPaid = 10000.0,
            notes = "HUL detergents, Reckitt cleaners & Philips LED lot"
        )
    )
}
