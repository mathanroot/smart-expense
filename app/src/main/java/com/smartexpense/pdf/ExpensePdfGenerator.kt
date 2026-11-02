package com.smartexpense.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.smartexpense.core.utils.CurrencyFormatter
import com.smartexpense.core.utils.DateTimeUtils
import com.smartexpense.data.model.CategorySpending
import com.smartexpense.data.model.ExpenseWithDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class ExpensePdfGenerator(private val context: Context) {

    // Standard A4 dimensions in PostScript points (72 points/inch)
    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 40f
    private val contentWidth = pageWidth - (margin * 2)

    private val primaryColor = Color.rgb(21, 155, 92) // #159B5C
    private val darkTextColor = Color.rgb(24, 35, 28)
    private val mutedTextColor = Color.rgb(100, 115, 105)
    private val tableBorderColor = Color.rgb(220, 228, 222)
    private val rowAltColor = Color.rgb(248, 250, 248)

    suspend fun generateReportPdf(
        reportTitle: String,
        dateRangeLabel: String,
        expenses: List<ExpenseWithDetails>,
        categorySummary: List<CategorySpending>
    ): File = withContext(Dispatchers.IO) {
        val pdfDocument = PdfDocument()

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkTextColor
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkTextColor
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tableBorderColor
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        var currentPageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        var yPosition = margin

        // --- PAGE HEADER FUNCTION ---
        fun drawHeader() {
            // App Title
            canvas.drawText("SMART EXPENSE TRACKER", margin, yPosition + 14f, titlePaint)
            yPosition += 24f

            // Report Title & Date Range
            boldPaint.textSize = 13f
            canvas.drawText(reportTitle, margin, yPosition + 12f, boldPaint)
            boldPaint.textSize = 11f

            textPaint.color = mutedTextColor
            textPaint.textSize = 9f
            val dateLabel = "Period: $dateRangeLabel | Generated: ${DateTimeUtils.formatDate(System.currentTimeMillis())}"
            canvas.drawText(dateLabel, margin, yPosition + 26f, textPaint)
            textPaint.color = darkTextColor
            textPaint.textSize = 10f

            yPosition += 36f

            // Green header separator
            linePaint.color = primaryColor
            linePaint.strokeWidth = 2f
            canvas.drawLine(margin, yPosition, pageWidth - margin, yPosition, linePaint)
            linePaint.color = tableBorderColor
            linePaint.strokeWidth = 1f
            yPosition += 16f
        }

        fun drawFooter(pageNum: Int) {
            val footerY = pageHeight - margin + 15f
            textPaint.color = mutedTextColor
            textPaint.textSize = 8f
            canvas.drawLine(margin, footerY - 10f, pageWidth - margin, footerY - 10f, linePaint)
            canvas.drawText("Smart Expense • Realme Narzo 70 Turbo Edition", margin, footerY, textPaint)
            val pageStr = "Page $pageNum"
            val pageStrWidth = textPaint.measureText(pageStr)
            canvas.drawText(pageStr, pageWidth - margin - pageStrWidth, footerY, textPaint)
            textPaint.color = darkTextColor
            textPaint.textSize = 10f
        }

        // Draw initial header
        drawHeader()

        // --- FINANCIAL SUMMARY CARDS ---
        val totalSpent = expenses.sumOf { it.expense.amount }
        val count = expenses.size
        val avg = if (count > 0) totalSpent / count else 0.0
        val highest = expenses.maxOfOrNull { it.expense.amount } ?: 0.0

        val cardWidth = contentWidth / 4f
        val cardHeight = 44f

        val summaryMetrics = listOf(
            "TOTAL SPENDING" to CurrencyFormatter.format(totalSpent),
            "TRANSACTIONS" to "$count",
            "AVERAGE EXPENSE" to CurrencyFormatter.format(avg),
            "HIGHEST" to CurrencyFormatter.format(highest)
        )

        summaryMetrics.forEachIndexed { index, (label, value) ->
            val cardX = margin + (index * cardWidth)
            fillPaint.color = rowAltColor
            canvas.drawRect(cardX, yPosition, cardX + cardWidth - 4f, yPosition + cardHeight, fillPaint)
            canvas.drawRect(cardX, yPosition, cardX + cardWidth - 4f, yPosition + cardHeight, linePaint)

            textPaint.color = mutedTextColor
            textPaint.textSize = 7.5f
            canvas.drawText(label, cardX + 6f, yPosition + 14f, textPaint)

            boldPaint.textSize = 10f
            boldPaint.color = if (index == 0) primaryColor else darkTextColor
            canvas.drawText(value, cardX + 6f, yPosition + 32f, boldPaint)
        }
        boldPaint.color = darkTextColor
        boldPaint.textSize = 11f
        textPaint.color = darkTextColor
        textPaint.textSize = 10f

        yPosition += cardHeight + 20f

        // --- CATEGORY SUMMARY BREAKDOWN ---
        if (categorySummary.isNotEmpty()) {
            boldPaint.textSize = 12f
            canvas.drawText("CATEGORY BREAKDOWN", margin, yPosition + 10f, boldPaint)
            boldPaint.textSize = 11f
            yPosition += 18f

            val catColWidth = contentWidth / 3f
            fillPaint.color = primaryColor
            canvas.drawRect(margin, yPosition, pageWidth - margin, yPosition + 20f, fillPaint)

            val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Category", margin + 8f, yPosition + 14f, headerTextPaint)
            canvas.drawText("Share (%)", margin + catColWidth + 8f, yPosition + 14f, headerTextPaint)
            canvas.drawText("Total Amount", margin + (catColWidth * 2) + 8f, yPosition + 14f, headerTextPaint)
            yPosition += 20f

            categorySummary.take(6).forEachIndexed { idx, cat ->
                if (idx % 2 == 1) {
                    fillPaint.color = rowAltColor
                    canvas.drawRect(margin, yPosition, pageWidth - margin, yPosition + 18f, fillPaint)
                }
                canvas.drawRect(margin, yPosition, pageWidth - margin, yPosition + 18f, linePaint)

                canvas.drawText(cat.categoryName, margin + 8f, yPosition + 13f, textPaint)
                canvas.drawText("${String.format(Locale.getDefault(), "%.1f", cat.percentage)}%", margin + catColWidth + 8f, yPosition + 13f, textPaint)
                canvas.drawText(CurrencyFormatter.format(cat.amount), margin + (catColWidth * 2) + 8f, yPosition + 13f, boldPaint)
                yPosition += 18f
            }

            yPosition += 16f
        }

        // --- TRANSACTION DETAILS TABLE ---
        boldPaint.textSize = 12f
        canvas.drawText("TRANSACTION DETAILS", margin, yPosition + 10f, boldPaint)
        boldPaint.textSize = 11f
        yPosition += 18f

        // Table column widths
        val colDateW = 75f
        val colReasonW = 165f
        val colCatW = 95f
        val colPayW = 80f
        val colAmtW = contentWidth - (colDateW + colReasonW + colCatW + colPayW)

        fun drawTableHeader() {
            fillPaint.color = primaryColor
            canvas.drawRect(margin, yPosition, pageWidth - margin, yPosition + 22f, fillPaint)

            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            var x = margin + 6f
            canvas.drawText("Date", x, yPosition + 15f, thPaint); x += colDateW
            canvas.drawText("Reason", x, yPosition + 15f, thPaint); x += colReasonW
            canvas.drawText("Category", x, yPosition + 15f, thPaint); x += colCatW
            canvas.drawText("Payment", x, yPosition + 15f, thPaint); x += colPayW
            canvas.drawText("Amount", x, yPosition + 15f, thPaint)
            yPosition += 22f
        }

        drawTableHeader()

        val rowHeight = 20f

        expenses.forEachIndexed { index, item ->
            // Check if page overflow
            if (yPosition + rowHeight > pageHeight - margin - 30f) {
                drawFooter(currentPageNumber)
                pdfDocument.finishPage(page)

                currentPageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                yPosition = margin

                drawHeader()
                drawTableHeader()
            }

            if (index % 2 == 1) {
                fillPaint.color = rowAltColor
                canvas.drawRect(margin, yPosition, pageWidth - margin, yPosition + rowHeight, fillPaint)
            }
            canvas.drawRect(margin, yPosition, pageWidth - margin, yPosition + rowHeight, linePaint)

            var x = margin + 6f
            val dateStr = DateTimeUtils.formatDate(item.expense.expenseDate, "dd-MM-yyyy")
            canvas.drawText(dateStr, x, yPosition + 14f, textPaint); x += colDateW

            val reasonStr = if (item.expense.reason.length > 22) item.expense.reason.take(20) + "…" else item.expense.reason
            canvas.drawText(reasonStr, x, yPosition + 14f, textPaint); x += colReasonW

            val catStr = item.category?.name ?: "Other"
            canvas.drawText(catStr, x, yPosition + 14f, textPaint); x += colCatW

            val payStr = item.paymentMethod?.name ?: "Other"
            canvas.drawText(payStr, x, yPosition + 14f, textPaint); x += colPayW

            val amtStr = CurrencyFormatter.format(item.expense.amount)
            canvas.drawText(amtStr, x, yPosition + 14f, boldPaint)

            yPosition += rowHeight
        }

        // Grand Total row
        fillPaint.color = Color.rgb(235, 248, 240)
        canvas.drawRect(margin, yPosition, pageWidth - margin, yPosition + 24f, fillPaint)
        canvas.drawRect(margin, yPosition, pageWidth - margin, yPosition + 24f, linePaint)

        boldPaint.textSize = 11f
        canvas.drawText("Grand Total", margin + 8f, yPosition + 16f, boldPaint)
        val grandTotalStr = CurrencyFormatter.format(totalSpent)
        val gtWidth = boldPaint.measureText(grandTotalStr)
        canvas.drawText(grandTotalStr, pageWidth - margin - gtWidth - 8f, yPosition + 16f, boldPaint)

        drawFooter(currentPageNumber)
        pdfDocument.finishPage(page)

        // Write to cache file
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val sanitizedTitle = reportTitle.lowercase().replace(" ", "_")
        val fileName = "smart_expense_${sanitizedTitle}_${System.currentTimeMillis()}.pdf"
        val outputFile = File(reportsDir, fileName)

        FileOutputStream(outputFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        outputFile
    }

    fun sharePdf(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Smart Expense Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Expense Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
