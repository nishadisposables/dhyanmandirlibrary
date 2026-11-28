package com.dhyanmandir.library.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.dhyanmandir.library.R
import com.dhyanmandir.library.data.local.entity.Expense
import com.dhyanmandir.library.data.local.entity.Payment
import com.dhyanmandir.library.util.Money
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a clean, branded PDF summary report using Android's [PdfDocument] API.
 * Returns the saved [File]. [resolveStudentName] maps a student_id to a display name.
 *
 * The report header is text-only: library name, address, phone, title and period.
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595   // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    private const val LIBRARY_NAME = "Dhyan Mandir Library"
    private const val LIBRARY_ADDRESS = "Mehda Shahpur"
    private const val LIBRARY_PHONE = "9572989190"

    private val titlePaint = Paint().apply {
        color = Color.parseColor("#1B5E20"); textSize = 20f; isFakeBoldText = true; isAntiAlias = true
    }
    private val subtitlePaint = Paint().apply {
        color = Color.DKGRAY; textSize = 12f; isAntiAlias = true
    }
    private val headerPaint = Paint().apply {
        color = Color.WHITE; textSize = 11f; isFakeBoldText = true; isAntiAlias = true
    }
    private val cellPaint = Paint().apply {
        color = Color.BLACK; textSize = 10f; isAntiAlias = true
    }
    private val boldPaint = Paint().apply {
        color = Color.BLACK; textSize = 11f; isFakeBoldText = true; isAntiAlias = true
    }
    private val headerBgPaint = Paint().apply { color = Color.parseColor("#1B5E20") }
    private val rulePaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

    /**
     * Holds the *current* page so code drawing a table can ask for the live canvas.
     * Previously the canvas was captured by value, which meant that after a page break
     * the remaining rows were painted onto the already finished page and silently
     * disappeared from the generated PDF.
     */
    private class PageWriter(
        val document: PdfDocument,
        private val header: (Canvas) -> Float
    ) {
        var pageNumber = 1
            private set
        var page: PdfDocument.Page = startPage(1)
            private set
        var canvas: Canvas = page.canvas
            private set
        /** Y coordinate where the next element may be drawn on the current page. */
        var y: Float = 0f

        private fun startPage(n: Int): PdfDocument.Page =
            document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, n).create())

        /** Draws the header on the current page and records the content start Y. */
        fun drawHeader() {
            y = header(canvas)
        }

        /** Finishes the current page and continues on a fresh one. */
        fun newPage() {
            document.finishPage(page)
            pageNumber++
            page = startPage(pageNumber)
            canvas = page.canvas
            drawHeader()
        }

        fun finish() {
            document.finishPage(page)
        }

        /** Moves the content cursor to an absolute Y position. */
        fun moveTo(value: Float) {
            y = value
        }

        /** Moves the content cursor down by [delta] points. */
        fun advance(delta: Float) {
            y += delta
        }
    }

    fun generate(
        context: Context,
        title: String,
        periodLabel: String,
        income: List<Payment>,
        expenses: List<Expense>,
        incomeTotal: Double,
        expenseTotal: Double,
        resolveStudentName: (Long) -> String
    ): File {
        val document = PdfDocument()
        val writer = PageWriter(document) { c -> drawHeader(c, title, periodLabel) }
        writer.drawHeader()

        var y = drawSummary(writer.canvas, writer.y, incomeTotal, expenseTotal)
        writer.y = y

        if (income.isNotEmpty()) {
            y = drawSectionTitle(writer.canvas, y, "Income (Seat Fees)")
            writer.y = y
            y = drawTable(
                writer,
                listOf("Student", "Amount", "Mode", "From", "To"),
                income.map { p ->
                    listOf(resolveStudentName(p.studentId), formatAmount(p.amount),
                        p.paymentMode.name, DateUtils.display(p.fromDate), DateUtils.display(p.toDate))
                },
                floatArrayOf(0.34f, 0.14f, 0.14f, 0.19f, 0.19f)
            )
            writer.y = y
        }

        if (expenses.isNotEmpty()) {
            if (y > PAGE_HEIGHT - 120) writer.newPage()
            y = drawSectionTitle(writer.canvas, writer.y, "Expenses")
            writer.y = y
            y = drawTable(
                writer,
                listOf("Title", "Amount", "Mode", "Date"),
                expenses.map { e ->
                    listOf(e.title, formatAmount(e.amount), e.paymentMode.name, DateUtils.display(e.expenseDate))
                },
                floatArrayOf(0.44f, 0.16f, 0.16f, 0.24f)
            )
        writer.y = y
        }

        writer.finish()
        return writeToFile(context, document, "report")
    }

    /** Ledger report: date-wise income/expense with running balance. */
    fun generateLedger(
        context: Context,
        rows: List<com.dhyanmandir.library.ui.reports.LedgerRow>,
        incomeTotal: Double,
        expenseTotal: Double
    ): File {
        val document = PdfDocument()
        val writer = PageWriter(document) { c -> drawHeader(c, "Ledger Report", "") }
        writer.drawHeader()

        var y = drawSummary(writer.canvas, writer.y, incomeTotal, expenseTotal)
        writer.y = y

        if (rows.isNotEmpty()) {
            y = drawSectionTitle(writer.canvas, y, "Ledger Entries")
            writer.y = y
            y = drawTable(
                writer,
                listOf("Date", "Description", "Amount", "Kind", "Balance"),
                rows.map { r ->
                    listOf(
                        r.date,
                        r.description,
                        Money.format(r.amount),
                        if (r.kind == com.dhyanmandir.library.ui.reports.LedgerKind.Income) "Income" else "Expense",
                        Money.format(r.runningBalance)
                    )
                },
                floatArrayOf(0.18f, 0.34f, 0.14f, 0.14f, 0.20f)
            )
        writer.y = y
        }

        writer.finish()
        return writeToFile(context, document, "ledger")
    }

    /**
     * Seat-wise revenue report: a table of Seat, Student, Total, Cash, Online plus totals.
     * [rows] should already be filtered/searched by the caller.
     */
    fun generateSeatReport(
        context: Context,
        periodLabel: String,
        rows: List<com.dhyanmandir.library.data.local.dao.SeatRevenueRow>,
        total: Double,
        cash: Double,
        online: Double
    ): File {
        val document = PdfDocument()
        val writer = PageWriter(document) { c ->
            drawHeader(c, "Seat-wise Revenue Report", periodLabel)
        }
        writer.drawHeader()

        writer.canvas.drawText(
            "Total: ${formatAmount(total)}   Cash: ${formatAmount(cash)}   Online: ${formatAmount(online)}",
            MARGIN, writer.y, boldPaint
        )
        writer.advance(26f)

        drawTable(
            writer,
            listOf("Seat", "Student", "Total", "Cash", "Online"),
            rows.map { r ->
                listOf(r.seatNumber ?: "—", r.studentName, formatAmount(r.total),
                    formatAmount(r.cashTotal), formatAmount(r.onlineTotal))
            },
            floatArrayOf(0.12f, 0.34f, 0.18f, 0.18f, 0.18f)
        )

        writer.finish()
        return writeToFile(context, document, "seat_report")
    }
    private fun drawHeader(canvas: Canvas, title: String, periodLabel: String): Float {
        val textX = MARGIN
        canvas.drawText(LIBRARY_NAME, textX, MARGIN + 16, titlePaint)
        canvas.drawText("$LIBRARY_ADDRESS  •  $LIBRARY_PHONE", textX, MARGIN + 34, subtitlePaint)
        canvas.drawText(title, MARGIN, MARGIN + 56, boldPaint)
        canvas.drawText("Period: $periodLabel   |   Generated: ${DateUtils.nowDisplay()}", MARGIN, MARGIN + 72, subtitlePaint)
        val ruleY = MARGIN + 84
        canvas.drawLine(MARGIN, ruleY, PAGE_WIDTH - MARGIN, ruleY, rulePaint)
        return ruleY + 24
    }

    private fun drawSummary(canvas: Canvas, startY: Float, income: Double, expense: Double): Float {
        val net = income - expense
        val netLabel = if (net >= 0) "Net Profit" else "Net Loss"
        var y = startY
        canvas.drawText("Income Total:  ${formatAmount(income)}", MARGIN, y, cellPaint); y += 28
        canvas.drawText("Expense Total: ${formatAmount(expense)}", MARGIN, y, cellPaint); y += 28
        val netPaint = Paint(boldPaint).apply {
            color = if (net >= 0) Color.parseColor("#2E7D32") else Color.parseColor("#C62828")
        }
        canvas.drawText("$netLabel:  ${formatAmount(net)}", MARGIN, y, netPaint); y += 34
        return y
    }

    private fun drawSectionTitle(canvas: Canvas, startY: Float, text: String): Float {
        canvas.drawText(text, MARGIN, startY, boldPaint)
        return startY + 28
    }

    private fun drawTable(
        writer: PageWriter,
        headers: List<String>,
        rows: List<List<String>>,
        columnFractions: FloatArray
    ): Float {
        val tableWidth = PAGE_WIDTH - 2 * MARGIN
        val colX = FloatArray(headers.size)
        var x = MARGIN
        for (i in headers.indices) {
            colX[i] = x
            x += tableWidth * columnFractions[i]
        }
        val headerHeight = 28f
        val rowHeight = 30f

        // Paints the green column-header band. Called again on every continued page.
        fun drawColumnHeader(atY: Float) {
            writer.canvas.drawRect(MARGIN, atY, PAGE_WIDTH - MARGIN, atY + headerHeight, headerBgPaint)
            for (i in headers.indices) {
                // Vertically center header text: baseline at center + textSize/3
                val baseline = atY + headerHeight / 2 + headerPaint.textSize / 3
                writer.canvas.drawText(headers[i], colX[i] + 4, baseline, headerPaint)
            }
        }

        drawColumnHeader(writer.y)
        var y = writer.y + headerHeight

        for (row in rows) {
            if (y + rowHeight > PAGE_HEIGHT - MARGIN) {
                // Continue on a fresh page. The writer swaps in the new canvas, and the
                // column header is repeated so the table stays readable.
                writer.newPage()
                drawColumnHeader(writer.y)
                y = writer.y + headerHeight
            }
            for (i in headers.indices) {
                val text = ellipsize(row.getOrElse(i) { "" }, cellPaint, tableWidth * columnFractions[i] - 8)
                // Vertically center cell text: baseline at center + textSize/3
                val baseline = y + rowHeight / 2 + cellPaint.textSize / 3
                writer.canvas.drawText(text, colX[i] + 4, baseline, cellPaint)
            }
            writer.canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, rulePaint)
            y += rowHeight
            writer.canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)
        }
        writer.moveTo(y + 40)
        return y + 40
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var t = text
        while (t.isNotEmpty() && paint.measureText("$t…") > maxWidth) {
            t = t.dropLast(1)
        }
        return "$t…"
    }

    private fun formatAmount(value: Double): String = "₹ " + String.format("%,.2f", value)

    /**
     * Writes the finished [document] to a PDF file inside the "reports" folder of the
     * app's external files dir (falling back to the internal files dir). The path is
     * covered by the `reports/` FileProvider roots declared in `res/xml/file_paths.xml`.
     */
    private fun writeToFile(context: Context, document: PdfDocument, prefix: String): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "reports")
        if (!dir.exists() && !dir.mkdirs()) {
            document.close()
            throw IllegalStateException("Could not create report folder: ${dir.absolutePath}")
        }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.pdf")
        try {
            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
        }
        return file
    }

    /** Share a generated PDF via the FileProvider. */
    fun share(context: Context, file: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share report")
        // The chooser must run in a task of its own when started from a non-Activity
        // context (e.g. a service or a background coroutine).
        if (context !is android.app.Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}



