package com.example.util

import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.StoreProfile
import com.example.data.model.InvoiceSummary
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.StockStatus
import com.example.data.model.formatShortDate
import com.example.data.model.formatTimeShort
import java.io.OutputStream
import java.util.Locale

data class TopSellingProduct(
    val productName: String,
    val unitsSold: Int,
    val revenue: Double,
    val wholesaleCost: Double,
    val netProfit: Double,
    val sharePercent: Double,
    val currentStock: Int,
    val minStock: Int
)

object ReportExportHelper {

    fun computeTopSellingProducts(
        sales: List<SaleEntity>,
        products: List<ProductEntity>
    ): List<TopSellingProduct> {
        if (sales.isEmpty()) return emptyList()
        val totalRev = sales.sumOf { it.revenue }.coerceAtLeast(1.0)
        val stockByName = products.associateBy { it.name.lowercase() }
        return sales
            .groupBy { it.productName }
            .map { (name, lines) ->
                val units = lines.sumOf { it.quantity }
                val rev = lines.sumOf { it.revenue }
                val cost = lines.sumOf { it.cost }
                val match = stockByName[name.lowercase()]
                TopSellingProduct(
                    productName = name,
                    unitsSold = units,
                    revenue = rev,
                    wholesaleCost = cost,
                    netProfit = rev - cost,
                    sharePercent = (rev / totalRev) * 100.0,
                    currentStock = match?.stock ?: 0,
                    minStock = match?.minStock ?: 1
                )
            }
            .sortedWith(compareByDescending<TopSellingProduct> { it.unitsSold }.thenByDescending { it.revenue })
    }

    private fun fmtMoney(value: Double): String =
        String.format(Locale.US, "Rs. %.2f", value)

    private fun fmtNum(value: Double): String =
        String.format(Locale.US, "%.2f", value)

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    /**
     * Generates a crisp, multi-item GST-inclusive PDF sales receipt using the shop's live StoreProfile.
     */
    fun writeInvoicePdf(
        invoice: InvoiceSummary,
        storeProfile: StoreProfile,
        outputStream: OutputStream
    ) {
        val pageWidth = 595 // A4 width at 72 dpi
        val pageHeight = 842 // A4 height at 72 dpi
        val doc = PdfDocument()
        val margin = 36f
        val contentWidth = pageWidth - (margin * 2f)

        val royalBlue = Color.rgb(37, 99, 235)
        val slate900 = Color.rgb(15, 23, 42)
        val slate600 = Color.rgb(71, 85, 105)
        val slate400 = Color.rgb(148, 163, 184)
        val softBg = Color.rgb(248, 250, 252)
        val borderGray = Color.rgb(226, 232, 240)
        val emerald = Color.rgb(4, 120, 87)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderGray
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(219, 234, 254)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate900
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate900
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate600
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate900
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate900
            textSize = 10f
            textAlign = Paint.Align.RIGHT
        }

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        // Top Royal Blue Header Band with real Store Address, Phone & GSTIN
        fillPaint.color = royalBlue
        canvas.drawRoundRect(
            RectF(margin, margin, pageWidth - margin, margin + 102f),
            12f,
            12f,
            fillPaint
        )
        canvas.drawText(storeProfile.storeName.ifBlank { "MKmart" }, margin + 20f, margin + 34f, titlePaint)
        val addrLine = storeProfile.fullAddress.take(62)
        if (addrLine.isNotBlank()) {
            canvas.drawText(addrLine, margin + 20f, margin + 54f, headerSubPaint)
        }
        val contactBits = listOfNotNull(
            storeProfile.phoneNumber.takeIf { it.isNotBlank() }?.let { "Ph: +91 $it" },
            storeProfile.gstin.takeIf { it.isNotBlank() }?.let { "GSTIN: $it" }
        ).joinToString("  |  ")
        canvas.drawText(
            contactBits.ifBlank { "Prices inclusive of applicable GST" },
            margin + 20f,
            margin + 71f,
            headerSubPaint
        )
        if (storeProfile.upiId.isNotBlank()) {
            canvas.drawText("UPI: ${storeProfile.upiId}", margin + 20f, margin + 87f, headerSubPaint)
        } else {
            canvas.drawText(storeProfile.openHours, margin + 20f, margin + 87f, headerSubPaint)
        }

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("TAX INVOICE", pageWidth - margin - 20f, margin + 34f, badgePaint)
        val invRightPaint = Paint(headerSubPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(invoice.invoiceNumber, pageWidth - margin - 20f, margin + 52f, invRightPaint)

        var y = margin + 124f

        // Metadata Box
        fillPaint.color = softBg
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 54f), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 54f), 8f, 8f, strokePaint)

        canvas.drawText("BILL TO", margin + 14f, y + 19f, mutedPaint)
        canvas.drawText(invoice.customerName.ifBlank { "Walk-in Customer" }, margin + 14f, y + 37f, headingPaint)

        val midX = pageWidth / 2f
        canvas.drawText("INVOICE DATE", midX, y + 19f, mutedPaint)
        canvas.drawText(formatTimeShort(invoice.timestampMillis), midX, y + 37f, bodyPaint)

        val rightMetaPaint = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("TOTAL ITEMS", pageWidth - margin - 14f, y + 19f, rightMetaPaint)
        canvas.drawText("${invoice.totalItems} units", pageWidth - margin - 14f, y + 37f, boldRightPaint)

        y += 74f

        // Table Header
        val colItem = margin + 8f
        val colQty = margin + contentWidth * 0.50f
        val colRate = margin + contentWidth * 0.64f
        val colGst = margin + contentWidth * 0.78f
        val colAmt = pageWidth - margin - 8f

        fillPaint.color = slate900
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 26f), 6f, 6f, fillPaint)

        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val thRight = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawText("ITEM DESCRIPTION", colItem, y + 17f, thPaint)
        canvas.drawText("QTY", colQty, y + 17f, thRight)
        canvas.drawText("RATE", colRate, y + 17f, thRight)
        canvas.drawText("GST %", colGst, y + 17f, thRight)
        canvas.drawText("AMOUNT", colAmt, y + 17f, thRight)

        y += 28f

        // Table Rows
        val maxRowsY = pageHeight - 230f
        invoice.lines.forEachIndexed { idx, line ->
            if (y > maxRowsY) return@forEachIndexed
            if (idx % 2 == 1) {
                fillPaint.color = softBg
                canvas.drawRect(margin, y, pageWidth - margin, y + 24f, fillPaint)
            }
            val displayName = if (line.productName.length > 34) {
                line.productName.take(31) + "..."
            } else line.productName

            canvas.drawText(displayName, colItem, y + 16f, bodyPaint)
            canvas.drawText("${line.quantity}", colQty, y + 16f, rightPaint)
            canvas.drawText(fmtNum(line.unitSellPrice), colRate, y + 16f, rightPaint)
            canvas.drawText("${fmtNum(line.gstRate)}%", colGst, y + 16f, rightPaint)
            canvas.drawText(fmtNum(line.revenue), colAmt, y + 16f, boldRightPaint)

            y += 24f
            strokePaint.color = borderGray
            canvas.drawLine(margin, y, pageWidth - margin, y, strokePaint)
        }

        y += 18f

        // GST Summary + Totals Box
        val summaryLeft = margin + contentWidth * 0.44f
        val boxTop = y
        val boxBottom = y + 112f
        fillPaint.color = softBg
        canvas.drawRoundRect(RectF(summaryLeft, boxTop, pageWidth - margin, boxBottom), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(summaryLeft, boxTop, pageWidth - margin, boxBottom), 8f, 8f, strokePaint)

        val cgstTotal = invoice.totalGst / 2.0
        val sgstTotal = invoice.totalGst / 2.0

        canvas.drawText("Taxable Value", summaryLeft + 14f, y + 22f, mutedPaint)
        canvas.drawText(fmtMoney(invoice.totalTaxable), pageWidth - margin - 14f, y + 22f, rightPaint)

        canvas.drawText("CGST (Central Tax)", summaryLeft + 14f, y + 42f, mutedPaint)
        canvas.drawText(fmtMoney(cgstTotal), pageWidth - margin - 14f, y + 42f, rightPaint)

        canvas.drawText("SGST (State Tax)", summaryLeft + 14f, y + 62f, mutedPaint)
        canvas.drawText(fmtMoney(sgstTotal), pageWidth - margin - 14f, y + 62f, rightPaint)

        strokePaint.color = borderGray
        canvas.drawLine(summaryLeft + 12f, y + 74f, pageWidth - margin - 12f, y + 74f, strokePaint)

        val grandLabelPaint = Paint(headingPaint).apply { textSize = 12.5f }
        val grandValuePaint = Paint(boldRightPaint).apply {
            textSize = 14f
            color = royalBlue
        }
        canvas.drawText("GRAND TOTAL", summaryLeft + 14f, y + 96f, grandLabelPaint)
        canvas.drawText(fmtMoney(invoice.totalAmount), pageWidth - margin - 14f, y + 96f, grandValuePaint)

        // Left Note Box
        val notePaint = Paint(mutedPaint).apply { color = emerald }
        canvas.drawText("Thank you for shopping!", margin, boxTop + 22f, headingPaint)
        canvas.drawText("• Prices above are inclusive of applicable GST.", margin, boxTop + 42f, mutedPaint)
        canvas.drawText("• Computer-generated invoice; no signature needed.", margin, boxTop + 58f, mutedPaint)
        canvas.drawText(
            storeProfile.receiptFooter.take(44),
            margin,
            boxTop + 74f,
            notePaint
        )

        // Bottom Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate400
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawLine(margin, pageHeight - 54f, pageWidth - margin, pageHeight - 54f, strokePaint)
        canvas.drawText(
            "${storeProfile.storeName}  •  Generated on ${formatShortDate(System.currentTimeMillis())}",
            pageWidth / 2f,
            pageHeight - 36f,
            footerPaint
        )

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }

    /**
     * Generates a complete monthly GST summary CSV containing store metadata, itemized ledger,
     * and the GST slab-wise summary table ready for Excel / Tally / GST filing.
     */
    fun generateMonthlyGstCsv(
        monthLabel: String,
        sales: List<SaleEntity>,
        storeProfile: StoreProfile
    ): String {
        val sb = StringBuilder()
        sb.appendLine("${csvEscape(storeProfile.storeName)} - Monthly GST Summary Report")
        sb.appendLine("Address,${csvEscape(storeProfile.fullAddress)}")
        sb.appendLine("GSTIN,${csvEscape(storeProfile.gstin)}")
        sb.appendLine("Phone,${csvEscape(storeProfile.phoneNumber)}")
        sb.appendLine("Report Period,${csvEscape(monthLabel)}")
        sb.appendLine("Generated On,${csvEscape(formatShortDate(System.currentTimeMillis()))}")
        sb.appendLine("Note,All retail prices are GST-inclusive")
        sb.appendLine()

        sb.appendLine("INVOICE LINE ITEMS")
        sb.appendLine("Invoice No,Date,Customer,Product Name,Qty,Unit Sell Price (INR),Gross Amount (INR),GST Rate (%),Taxable Value (INR),CGST (INR),SGST (INR),Total GST (INR),Net Profit (INR)")

        sales.sortedBy { it.timestampMillis }.forEach { sale ->
            val invoiceNo = sale.invoiceNumber.ifBlank { "INV-NA" }
            sb.appendLine(
                listOf(
                    csvEscape(invoiceNo),
                    csvEscape(formatShortDate(sale.timestampMillis)),
                    csvEscape(sale.customerName),
                    csvEscape(sale.productName),
                    sale.quantity.toString(),
                    fmtNum(sale.unitSellPrice),
                    fmtNum(sale.revenue),
                    fmtNum(sale.gstRate),
                    fmtNum(sale.taxableValue),
                    fmtNum(sale.cgstAmount),
                    fmtNum(sale.sgstAmount),
                    fmtNum(sale.gstAmount),
                    fmtNum(sale.netProfit)
                ).joinToString(",")
            )
        }

        sb.appendLine()
        sb.appendLine("GST SLAB-WISE SUMMARY")
        sb.appendLine("GST Slab (%),Taxable Value (INR),CGST (INR),SGST (INR),Total GST (INR),Gross Sales (INR),Line Items")

        val slabs = listOf(0.0, 5.0, 12.0, 18.0, 28.0)
        val grouped = sales.groupBy { it.gstRate }
        val allRates = (slabs + grouped.keys).distinct().sorted()
        allRates.forEach { rate ->
            val bucket = grouped[rate].orEmpty()
            if (bucket.isNotEmpty() || rate in listOf(0.0, 5.0, 12.0, 18.0)) {
                val taxable = bucket.sumOf { it.taxableValue }
                val cgst = bucket.sumOf { it.cgstAmount }
                val sgst = bucket.sumOf { it.sgstAmount }
                val gst = bucket.sumOf { it.gstAmount }
                val gross = bucket.sumOf { it.revenue }
                sb.appendLine(
                    listOf(
                        "${fmtNum(rate)}%",
                        fmtNum(taxable),
                        fmtNum(cgst),
                        fmtNum(sgst),
                        fmtNum(gst),
                        fmtNum(gross),
                        bucket.size.toString()
                    ).joinToString(",")
                )
            }
        }

        sb.appendLine()
        sb.appendLine("MONTHLY TOTALS")
        sb.appendLine(
            listOf(
                "ALL SLABS",
                fmtNum(sales.sumOf { it.taxableValue }),
                fmtNum(sales.sumOf { it.cgstAmount }),
                fmtNum(sales.sumOf { it.sgstAmount }),
                fmtNum(sales.sumOf { it.gstAmount }),
                fmtNum(sales.sumOf { it.revenue }),
                sales.size.toString()
            ).joinToString(",")
        )
        return sb.toString()
    }

    /**
     * Generates a comprehensive Monthly Business Report PDF covering Profit/Loss, Sales,
     * Inventory Valuation, Top-Selling Products, Items Needing Restock, and Ledger Dues.
     */
    fun writeMonthlyBusinessReportPdf(
        monthLabel: String,
        sales: List<SaleEntity>,
        products: List<ProductEntity>,
        udhariPending: Double,
        vyapariDue: Double,
        storeProfile: StoreProfile,
        outputStream: OutputStream
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 34f
        val contentWidth = pageWidth - (margin * 2f)
        val doc = PdfDocument()

        val royalBlue = Color.rgb(37, 99, 235)
        val slate900 = Color.rgb(15, 23, 42)
        val slate600 = Color.rgb(71, 85, 105)
        val softBg = Color.rgb(248, 250, 252)
        val borderGray = Color.rgb(226, 232, 240)
        val emerald = Color.rgb(4, 120, 87)
        val danger = Color.rgb(185, 28, 28)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderGray
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(219, 234, 254)
            textSize = 9.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate900
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate900
            textSize = 9.2f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate600
            textSize = 8.5f
        }
        val rightBold = Paint(bodyPaint).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rightPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        // Header Banner
        fillPaint.color = royalBlue
        canvas.drawRoundRect(RectF(margin, margin, pageWidth - margin, margin + 78f), 10f, 10f, fillPaint)
        canvas.drawText(storeProfile.storeName.ifBlank { "MKmart" }, margin + 18f, margin + 30f, titlePaint)
        canvas.drawText("Monthly Profit, Loss, Sales & Inventory Report — $monthLabel", margin + 18f, margin + 48f, subWhite)
        canvas.drawText(
            listOfNotNull(
                storeProfile.fullAddress.takeIf { it.isNotBlank() }?.take(58),
                storeProfile.phoneNumber.takeIf { it.isNotBlank() }?.let { "Ph: +91 $it" }
            ).joinToString(" | ").ifBlank { "Generated on ${formatShortDate(System.currentTimeMillis())}" },
            margin + 18f,
            margin + 64f,
            subWhite
        )

        var y = margin + 98f

        // Compute KPIs
        val revenue = sales.sumOf { it.revenue }
        val cost = sales.sumOf { it.cost }
        val profit = revenue - cost
        val marginPct = if (revenue > 0) (profit / revenue) * 100.0 else 0.0
        val stockCostVal = products.sumOf { it.wholesaleCost * it.stock }
        val stockRetailVal = products.sumOf { it.sellPrice * it.stock }
        val khatamList = products.filter { it.stockStatus == StockStatus.KHATAM }
        val lowList = products.filter { it.stockStatus == StockStatus.LOW_STOCK }
        val topSellers = computeTopSellingProducts(sales, products)

        // KPI Row (4 Boxes)
        val boxGap = 8f
        val boxW = (contentWidth - boxGap * 3f) / 4f
        val kpis = listOf(
            Triple("SALES REVENUE", fmtMoney(revenue), royalBlue),
            Triple("WHOLESALE COST", fmtMoney(cost), slate900),
            Triple(if (profit >= 0) "NET PROFIT" else "NET LOSS", "${fmtMoney(profit)} (${String.format(Locale.US, "%.1f", marginPct)}%)", if (profit >= 0) emerald else danger),
            Triple("STOCK VALUE (COST)", fmtMoney(stockCostVal), royalBlue)
        )
        kpis.forEachIndexed { i, (label, valText, accent) ->
            val left = margin + i * (boxW + boxGap)
            fillPaint.color = softBg
            canvas.drawRoundRect(RectF(left, y, left + boxW, y + 54f), 8f, 8f, fillPaint)
            canvas.drawRoundRect(RectF(left, y, left + boxW, y + 54f), 8f, 8f, strokePaint)
            canvas.drawText(label, left + 8f, y + 18f, mutedPaint)
            val valPaint = Paint(bodyPaint).apply {
                color = accent
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(valText.take(20), left + 8f, y + 38f, valPaint)
        }

        y += 72f

        // Dues & Inventory Health Strip
        fillPaint.color = softBg
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 40f), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 40f), 8f, 8f, strokePaint)
        canvas.drawText(
            "Retail Stock Value: ${fmtMoney(stockRetailVal)}   |   Khatam: ${khatamList.size}   |   Low Stock: ${lowList.size}   |   Udhari Pending: ${fmtMoney(udhariPending)}   |   Vyapari Due: ${fmtMoney(vyapariDue)}",
            margin + 12f,
            y + 24f,
            bodyPaint
        )

        y += 60f

        // Top-Selling Products Table
        canvas.drawText("TOP-SELLING PRODUCTS ($monthLabel)", margin, y, sectionPaint)
        y += 10f
        fillPaint.color = slate900
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 22f), 5f, 5f, fillPaint)
        val thWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val thWhiteR = Paint(thWhite).apply { textAlign = Paint.Align.RIGHT }
        val cName = margin + 8f
        val cUnits = margin + contentWidth * 0.50f
        val cRev = margin + contentWidth * 0.67f
        val cProf = margin + contentWidth * 0.83f
        val cShare = pageWidth - margin - 8f

        canvas.drawText("#  PRODUCT NAME", cName, y + 14f, thWhite)
        canvas.drawText("QTY SOLD", cUnits, y + 14f, thWhiteR)
        canvas.drawText("REVENUE", cRev, y + 14f, thWhiteR)
        canvas.drawText("PROFIT", cProf, y + 14f, thWhiteR)
        canvas.drawText("SHARE", cShare, y + 14f, thWhiteR)
        y += 22f

        if (topSellers.isEmpty()) {
            canvas.drawText("No sales recorded for this month yet.", cName, y + 16f, mutedPaint)
            y += 26f
        } else {
            topSellers.take(12).forEachIndexed { idx, item ->
                if (idx % 2 == 1) {
                    fillPaint.color = softBg
                    canvas.drawRect(margin, y, pageWidth - margin, y + 20f, fillPaint)
                }
                val label = "${idx + 1}. ${item.productName.take(38)}"
                canvas.drawText(label, cName, y + 13.5f, bodyPaint)
                canvas.drawText("${item.unitsSold}", cUnits, y + 13.5f, rightBold)
                canvas.drawText(fmtNum(item.revenue), cRev, y + 13.5f, rightPaint)
                canvas.drawText(fmtNum(item.netProfit), cProf, y + 13.5f, rightPaint)
                canvas.drawText("${String.format(Locale.US, "%.1f", item.sharePercent)}%", cShare, y + 13.5f, rightPaint)
                y += 20f
                canvas.drawLine(margin, y, pageWidth - margin, y, strokePaint)
            }
        }

        y += 24f

        // Items Coming to End / Need Restock Table
        canvas.drawText("ITEMS COMING TO END & NEED RESTOCK", margin, y, sectionPaint)
        y += 10f
        val needRestore = (khatamList + lowList).sortedBy { it.stock }
        fillPaint.color = Color.rgb(127, 29, 29)
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 22f), 5f, 5f, fillPaint)
        canvas.drawText("PRODUCT NAME", cName, y + 14f, thWhite)
        canvas.drawText("STATUS", cUnits, y + 14f, thWhiteR)
        canvas.drawText("IN STOCK", cRev, y + 14f, thWhiteR)
        canvas.drawText("ORDER QTY", cProf, y + 14f, thWhiteR)
        canvas.drawText("EST COST", cShare, y + 14f, thWhiteR)
        y += 22f

        if (needRestore.isEmpty()) {
            canvas.drawText("All inventory items are comfortably above minimum stock.", cName, y + 16f, mutedPaint)
            y += 24f
        } else {
            val maxY = pageHeight - 62f
            needRestore.take(12).forEachIndexed { idx, p ->
                if (y > maxY) return@forEachIndexed
                if (idx % 2 == 1) {
                    fillPaint.color = softBg
                    canvas.drawRect(margin, y, pageWidth - margin, y + 20f, fillPaint)
                }
                val st = if (p.stock == 0) "KHATAM" else "LOW"
                canvas.drawText(p.name.take(36), cName, y + 13.5f, bodyPaint)
                canvas.drawText(st, cUnits, y + 13.5f, rightBold)
                canvas.drawText("${p.stock} / ${p.minStock}", cRev, y + 13.5f, rightPaint)
                canvas.drawText("+${p.orderQtyNeeded}", cProf, y + 13.5f, rightBold)
                canvas.drawText(fmtNum(p.orderQtyNeeded * p.wholesaleCost), cShare, y + 13.5f, rightPaint)
                y += 20f
                canvas.drawLine(margin, y, pageWidth - margin, y, strokePaint)
            }
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawLine(margin, pageHeight - 44f, pageWidth - margin, pageHeight - 44f, strokePaint)
        canvas.drawText(
            "${storeProfile.storeName.ifBlank { "MKmart" }}  •  Monthly Business Report  •  Generated ${formatShortDate(System.currentTimeMillis())}",
            pageWidth / 2f,
            pageHeight - 28f,
            footerPaint
        )

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }

    /**
     * Generates a complete Monthly Business CSV with P&L summary, Top-Selling Products,
     * and full Inventory status + Restock recommendations.
     */
    fun generateMonthlyFullReportCsv(
        monthLabel: String,
        sales: List<SaleEntity>,
        products: List<ProductEntity>,
        udhariPending: Double,
        vyapariDue: Double,
        storeProfile: StoreProfile
    ): String {
        val revenue = sales.sumOf { it.revenue }
        val cost = sales.sumOf { it.cost }
        val profit = revenue - cost
        val marginPct = if (revenue > 0) (profit / revenue) * 100.0 else 0.0
        val topSellers = computeTopSellingProducts(sales, products)

        val sb = StringBuilder()
        sb.appendLine("${csvEscape(storeProfile.storeName.ifBlank { "MKmart" })} - Monthly Business Report ($monthLabel)")
        sb.appendLine("Address,${csvEscape(storeProfile.fullAddress)}")
        sb.appendLine("Generated On,${csvEscape(formatShortDate(System.currentTimeMillis()))}")
        sb.appendLine()

        sb.appendLine("MONTHLY PROFIT & LOSS SUMMARY")
        sb.appendLine("Metric,Amount (INR)")
        sb.appendLine("Total Sales Revenue,${fmtNum(revenue)}")
        sb.appendLine("Total Wholesale Cost of Goods Sold,${fmtNum(cost)}")
        sb.appendLine("Net Profit / Loss,${fmtNum(profit)}")
        sb.appendLine("Profit Margin (%),${fmtNum(marginPct)}")
        sb.appendLine("Total Units Sold,${sales.sumOf { it.quantity }}")
        sb.appendLine("Inventory Stock Value (Wholesale Cost),${fmtNum(products.sumOf { it.wholesaleCost * it.stock })}")
        sb.appendLine("Inventory Stock Value (Retail MRP/Sell),${fmtNum(products.sumOf { it.sellPrice * it.stock })}")
        sb.appendLine("Customer Udhari Pending,${fmtNum(udhariPending)}")
        sb.appendLine("Vyapari Balance Due,${fmtNum(vyapariDue)}")
        sb.appendLine()

        sb.appendLine("TOP-SELLING PRODUCTS ($monthLabel)")
        sb.appendLine("Rank,Product Name,Units Sold,Revenue (INR),Wholesale Cost (INR),Net Profit (INR),Revenue Share (%),Current Stock,Min Stock")
        topSellers.forEachIndexed { idx, t ->
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    csvEscape(t.productName),
                    t.unitsSold.toString(),
                    fmtNum(t.revenue),
                    fmtNum(t.wholesaleCost),
                    fmtNum(t.netProfit),
                    fmtNum(t.sharePercent),
                    t.currentStock.toString(),
                    t.minStock.toString()
                ).joinToString(",")
            )
        }
        sb.appendLine()

        sb.appendLine("INVENTORY & RESTOCK STATUS")
        sb.appendLine("Product Name,Category,Status,Current Stock,Min Stock,Order Qty Needed,Wholesale Cost (INR),Sell Price (INR),Est Restock Value (INR)")
        products.sortedBy { it.stock }.forEach { p ->
            val statusLabel = when (p.stockStatus) {
                StockStatus.KHATAM -> "Khatam"
                StockStatus.LOW_STOCK -> "Low Stock"
                StockStatus.IN_STOCK -> "In Stock"
            }
            sb.appendLine(
                listOf(
                    csvEscape(p.name),
                    csvEscape(p.category),
                    statusLabel,
                    p.stock.toString(),
                    p.minStock.toString(),
                    p.orderQtyNeeded.toString(),
                    fmtNum(p.wholesaleCost),
                    fmtNum(p.sellPrice),
                    fmtNum(p.orderQtyNeeded * p.wholesaleCost)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }
}
