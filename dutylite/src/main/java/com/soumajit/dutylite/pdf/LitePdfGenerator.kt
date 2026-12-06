package com.soumajit.dutylite.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.soumajit.dutylite.data.LiteProfileEntity
import com.soumajit.dutylite.data.LiteWorkEntryEntity
import com.soumajit.dutylite.domain.LiteCalculations
import com.soumajit.dutylite.domain.LiteMonthSummary
import java.io.File
import java.io.FileOutputStream

open class LitePdfGenerator {

    companion object {
        private const val PAGE_W = 595
        private const val PAGE_H = 842
        private const val MARGIN_X = 28f
        private const val MARGIN_TOP = 28f
        private const val FOOTER_H = 34f
        private const val CONTENT_W = PAGE_W - MARGIN_X * 2

        private val GREEN_PRIMARY = Color.parseColor("#16803C")
        private val GREEN_DARK = Color.parseColor("#0F5A2A")
        private val GREEN_LIGHT = Color.parseColor("#E8F7EE")
        private val SURFACE_TINT = Color.parseColor("#F5FBF7")
        private val BORDER = Color.parseColor("#C7DFCE")
        private val TEXT_DARK = Color.parseColor("#122118")
        private val TEXT_MUTED = Color.parseColor("#54685B")
    }

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 15.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D8F3E1")
        textSize = 9.2f
    }
    private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = GREEN_DARK
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 7.3f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_DARK
        textSize = 7.2f
    }
    private val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_DARK
        textSize = 7.4f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_MUTED
        textSize = 7.2f
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.6f
        color = BORDER
    }

    open fun generateReport(
        outputFile: File,
        profile: LiteProfileEntity,
        summary: LiteMonthSummary,
        entries: List<LiteWorkEntryEntity>
    ): File {
        outputFile.parentFile?.mkdirs()

        val sorted = entries.sortedWith(compareBy<LiteWorkEntryEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })
        val pages = buildPages(profile, summary, sorted)
        val generatedDate = LiteCalculations.formatToday()

        val document = PdfDocument()
        try {
            pages.forEachIndexed { idx, drawBlock ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, idx + 1).create()
                val page = document.startPage(pageInfo)
                drawBlock(page.canvas)
                drawFooter(page.canvas, idx + 1, pages.size, generatedDate)
                document.finishPage(page)
            }
            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
        return outputFile
    }

    private fun buildPages(
        profile: LiteProfileEntity,
        summary: LiteMonthSummary,
        entries: List<LiteWorkEntryEntity>
    ): List<(Canvas) -> Unit> {
        val maxY = PAGE_H - FOOTER_H
        // Sum = 539f (CONTENT_W)
        val colWidths = floatArrayOf(24f, 56f, 94f, 40f, 38f, 38f, 38f, 38f, 38f, 46f, 89f)
        val headers = arrayOf("Sl.", "Date", "Place", "Auto", "Metro", "Train", "Bus", "Lunch", "Other", "Total", "Remarks")

        val pages = mutableListOf<MutableList<(Canvas) -> Unit>>()
        var ops = mutableListOf<(Canvas) -> Unit>()
        pages.add(ops)

        fun newPage(withTableHeader: Boolean): Float {
            ops = mutableListOf()
            pages.add(ops)
            var y = MARGIN_TOP
            val hy = y
            ops.add { c ->
                fillPaint.color = GREEN_LIGHT
                val r = RectF(MARGIN_X, hy, MARGIN_X + CONTENT_W, hy + 22f)
                c.drawRoundRect(r, 4f, 4f, fillPaint)
                c.drawRoundRect(r, 4f, 4f, strokePaint)
                c.drawText("DUTY LITE REPORT — ${summary.title}", MARGIN_X + 8f, hy + 14f, sectionPaint)
            }
            y += 28f
            if (withTableHeader) {
                val ty = y
                ops.add { c -> drawTableHeader(c, ty, colWidths, headers) }
                y += 18f
            }
            return y
        }

        var y = MARGIN_TOP
        val topY = y
        ops.add { c -> drawHeaderBanner(c, topY, profile, summary) }
        y += 110f

        val secY = y
        ops.add { c -> c.drawText("WORK ENTRIES & DAILY EXPENSES", MARGIN_X, secY + 11f, sectionPaint) }
        y += 18f

        val hdrY = y
        ops.add { c -> drawTableHeader(c, hdrY, colWidths, headers) }
        y += 18f

        val rowH = 16.5f
        if (entries.isEmpty()) {
            val ey = y
            ops.add { c ->
                fillPaint.color = Color.WHITE
                c.drawRect(MARGIN_X, ey, MARGIN_X + CONTENT_W, ey + rowH, fillPaint)
                c.drawRect(MARGIN_X, ey, MARGIN_X + CONTENT_W, ey + rowH, strokePaint)
                c.drawText("No work entries recorded for this month.", MARGIN_X + 8f, ey + 11f, mutedPaint)
            }
            y += rowH
        } else {
            entries.forEachIndexed { idx, entry ->
                if (y + rowH > maxY) {
                    y = newPage(withTableHeader = true)
                }
                val ry = y
                val sl = idx + 1
                val alt = idx % 2 == 1
                ops.add { c ->
                    drawEntryRow(c, ry, rowH, colWidths, sl, entry, summary.month.year, summary.month.month, alt)
                }
                y += rowH
            }
        }

        // Totals row
        if (y + 19f > maxY) y = newPage(withTableHeader = true)
        val totY = y
        ops.add { c -> drawTotalsRow(c, totY, 19f, colWidths, summary) }
        y += 28f

        // Financial Summary
        val summaryH = 205f
        if (y + summaryH > maxY) y = newPage(withTableHeader = false)
        val sumY = y
        ops.add { c -> drawFinancialSummary(c, sumY, summary) }

        return pages.map { list -> { canvas: Canvas -> list.forEach { it(canvas) } } }
    }

    private fun drawHeaderBanner(
        canvas: Canvas,
        topY: Float,
        profile: LiteProfileEntity,
        summary: LiteMonthSummary
    ) {
        val banner = RectF(MARGIN_X, topY, MARGIN_X + CONTENT_W, topY + 48f)
        fillPaint.color = GREEN_PRIMARY
        canvas.drawRoundRect(banner, 6f, 6f, fillPaint)
        canvas.drawText("DUTY LITE — MONTHLY REPORT", MARGIN_X + 12f, topY + 21f, titlePaint)
        canvas.drawText(summary.title, MARGIN_X + 12f, topY + 38f, subPaint)

        val rightSub = Paint(subPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Generated: ${LiteCalculations.formatToday()}", MARGIN_X + CONTENT_W - 12f, topY + 21f, rightSub)
        canvas.drawText("Entries: ${summary.totalWorkEntries}", MARGIN_X + CONTENT_W - 12f, topY + 38f, rightSub)

        val infoTop = topY + 54f
        val infoBox = RectF(MARGIN_X, infoTop, MARGIN_X + CONTENT_W, infoTop + 46f)
        fillPaint.color = SURFACE_TINT
        canvas.drawRoundRect(infoBox, 5f, 5f, fillPaint)
        canvas.drawRoundRect(infoBox, 5f, 5f, strokePaint)

        canvas.drawText("USER: ${profile.fullName.ifBlank { "—" }}", MARGIN_X + 12f, infoTop + 18f, cellBoldPaint.apply { textSize = 8.6f })
        canvas.drawText(
            "MOBILE: ${profile.mobileNumber.ifBlank { "—" }}   •   DAILY WAGE: ${LiteCalculations.formatCurrency(summary.dailyWageRate)}/entry",
            MARGIN_X + 12f,
            infoTop + 34f,
            mutedPaint.apply { textSize = 8.0f }
        )
        cellBoldPaint.textSize = 7.4f
        mutedPaint.textSize = 7.2f

        val rightVal = Paint(cellBoldPaint).apply {
            textAlign = Paint.Align.RIGHT
            textSize = 9.5f
            color = GREEN_DARK
        }
        canvas.drawText("OUTSTANDING: ${LiteCalculations.formatCurrency(summary.totalOutstandingAmount)}", MARGIN_X + CONTENT_W - 12f, infoTop + 28f, rightVal)
    }

    private fun drawTableHeader(canvas: Canvas, topY: Float, colWidths: FloatArray, headers: Array<String>) {
        val h = 18f
        fillPaint.color = GREEN_DARK
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_W, topY + h, fillPaint)
        var x = MARGIN_X
        headers.forEachIndexed { i, text ->
            val w = colWidths[i]
            val p = Paint(headerPaint)
            val tx = when {
                i == 0 -> { p.textAlign = Paint.Align.CENTER; x + w / 2f }
                i in 3..9 -> { p.textAlign = Paint.Align.RIGHT; x + w - 3.5f }
                else -> { p.textAlign = Paint.Align.LEFT; x + 3.5f }
            }
            canvas.drawText(text, tx, topY + 12f, p)
            canvas.drawLine(x, topY, x, topY + h, strokePaint)
            x += w
        }
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_W, topY + h, strokePaint)
    }

    private fun drawEntryRow(
        canvas: Canvas,
        topY: Float,
        rowH: Float,
        colWidths: FloatArray,
        serial: Int,
        entry: LiteWorkEntryEntity,
        year: Int,
        month: Int,
        alt: Boolean
    ) {
        fillPaint.color = if (alt) SURFACE_TINT else Color.WHITE
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_W, topY + rowH, fillPaint)

        fun fmt(v: Double) = if (v > 0.0) LiteCalculations.formatCurrency(v) else "-"
        val vals = arrayOf(
            serial.toString(),
            LiteCalculations.formatDate(year, month, entry.dayOfMonth),
            entry.place.ifBlank { "Work" },
            fmt(entry.autoToto),
            fmt(entry.metro),
            fmt(entry.train),
            fmt(entry.bus),
            fmt(entry.lunch),
            fmt(entry.other),
            LiteCalculations.formatCurrency(entry.totalExpense),
            entry.remarks.ifBlank { "-" }
        )

        var x = MARGIN_X
        vals.forEachIndexed { idx, raw ->
            val w = colWidths[idx]
            val p = Paint(if (idx == 9) cellBoldPaint else cellPaint)
            val tx = when {
                idx == 0 -> { p.textAlign = Paint.Align.CENTER; x + w / 2f }
                idx in 3..9 -> { p.textAlign = Paint.Align.RIGHT; x + w - 3f }
                else -> { p.textAlign = Paint.Align.LEFT; x + 3f }
            }
            canvas.drawText(ellipsize(raw, p, w - 6f), tx, topY + 11f, p)
            canvas.drawLine(x, topY, x, topY + rowH, strokePaint)
            x += w
        }
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_W, topY + rowH, strokePaint)
    }

    private fun drawTotalsRow(canvas: Canvas, topY: Float, h: Float, colWidths: FloatArray, summary: LiteMonthSummary) {
        fillPaint.color = GREEN_LIGHT
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_W, topY + h, fillPaint)
        val vals = arrayOf(
            "",
            "TOTAL",
            "${summary.totalWorkEntries} entries",
            LiteCalculations.formatCurrency(summary.totalAutoToto),
            LiteCalculations.formatCurrency(summary.totalMetro),
            LiteCalculations.formatCurrency(summary.totalTrain),
            LiteCalculations.formatCurrency(summary.totalBus),
            LiteCalculations.formatCurrency(summary.totalLunch),
            LiteCalculations.formatCurrency(summary.totalOtherExpenses),
            LiteCalculations.formatCurrency(summary.totalExpenses),
            "Journey: ${LiteCalculations.formatCurrency(summary.totalJourneyExpenses)}"
        )
        var x = MARGIN_X
        vals.forEachIndexed { idx, raw ->
            val w = colWidths[idx]
            val p = Paint(cellBoldPaint).apply { color = GREEN_DARK }
            val tx = if (idx in 3..9) {
                p.textAlign = Paint.Align.RIGHT; x + w - 3f
            } else {
                p.textAlign = Paint.Align.LEFT; x + 3f
            }
            canvas.drawText(ellipsize(raw, p, w - 6f), tx, topY + 12.5f, p)
            canvas.drawLine(x, topY, x, topY + h, strokePaint)
            x += w
        }
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_W, topY + h, strokePaint)
    }

    private fun drawFinancialSummary(canvas: Canvas, startY: Float, summary: LiteMonthSummary) {
        var y = startY
        canvas.drawText("MONTHLY FINANCIAL SUMMARY", MARGIN_X, y + 11f, sectionPaint)
        y += 18f

        val rows = listOf(
            Triple("Total Working Entries", "${summary.totalWorkEntries}", false),
            Triple("Daily Wage Rate", LiteCalculations.formatCurrency(summary.dailyWageRate), false),
            Triple("Working Earnings", LiteCalculations.formatCurrency(summary.workingEarnings), false),
            Triple("Total Journey Expenses", LiteCalculations.formatCurrency(summary.totalJourneyExpenses), false),
            Triple("Other Expenses", LiteCalculations.formatCurrency(summary.totalOtherExpenses), false),
            Triple("Advance Received", "- ${LiteCalculations.formatCurrency(summary.advanceReceived)}", false),
            Triple("Previous Month Due", LiteCalculations.formatCurrency(summary.previousMonthDue), false),
            Triple("Current Month Due", LiteCalculations.formatCurrency(summary.currentMonthDue), true)
        )

        val rowH = 17f
        val labelP = Paint(cellPaint).apply { textSize = 8.4f }
        val valP = Paint(cellBoldPaint).apply { textSize = 8.4f; textAlign = Paint.Align.RIGHT }

        rows.forEachIndexed { idx, (label, value, highlight) ->
            fillPaint.color = when {
                highlight -> GREEN_LIGHT
                idx % 2 == 0 -> Color.WHITE
                else -> SURFACE_TINT
            }
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_W, y + rowH, fillPaint)
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_W, y + rowH, strokePaint)
            labelP.color = if (highlight) GREEN_DARK else TEXT_DARK
            valP.color = if (highlight) GREEN_DARK else TEXT_DARK
            canvas.drawText(label, MARGIN_X + 10f, y + 12f, labelP)
            canvas.drawText(value, MARGIN_X + CONTENT_W - 10f, y + 12f, valP)
            y += rowH
        }

        // Grand Total Row
        val grandH = 23f
        fillPaint.color = GREEN_PRIMARY
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_W, y + grandH, fillPaint)
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_W, y + grandH, strokePaint)
        val gLabel = Paint(cellBoldPaint).apply { color = Color.WHITE; textSize = 9.5f }
        val gVal = Paint(cellBoldPaint).apply { color = Color.WHITE; textSize = 10.5f; textAlign = Paint.Align.RIGHT }
        canvas.drawText("TOTAL OUTSTANDING AMOUNT", MARGIN_X + 10f, y + 15f, gLabel)
        canvas.drawText(LiteCalculations.formatCurrency(summary.totalOutstandingAmount), MARGIN_X + CONTENT_W - 10f, y + 15f, gVal)
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, totalPages: Int, generatedDate: String) {
        val lineY = PAGE_H - 26f
        canvas.drawLine(MARGIN_X, lineY, MARGIN_X + CONTENT_W, lineY, strokePaint)
        val textY = PAGE_H - 13f
        canvas.drawText("Duty Lite  •  Created by Soumajit Maity", MARGIN_X, textY, mutedPaint)
        val centerP = Paint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("Generated: $generatedDate", PAGE_W / 2f, textY, centerP)
        val rightP = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Page $pageNum of $totalPages", MARGIN_X + CONTENT_W, textY, rightP)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val ellW = paint.measureText(ellipsis)
        var end = text.length
        while (end > 0 && paint.measureText(text, 0, end) + ellW > maxWidth) end--
        return if (end <= 0) ellipsis else text.substring(0, end) + ellipsis
    }
}
