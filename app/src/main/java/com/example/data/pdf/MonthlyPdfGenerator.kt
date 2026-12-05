package com.example.data.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.entity.AppSettingsEntity
import com.example.data.entity.DailyDutyEntity
import com.example.data.entity.DocumentWorkEntity
import com.example.domain.DutyCalculations
import com.example.domain.MonthlyFinancialSummary
import java.io.File
import java.io.FileOutputStream

open class MonthlyPdfGenerator {

    companion object {
        private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
        private const val PAGE_HEIGHT = 842 // A4 height in PostScript points
        private const val MARGIN_X = 28f
        private const val MARGIN_TOP = 28f
        private const val FOOTER_AREA_HEIGHT = 36f
        private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

        private val COLOR_PRIMARY = Color.parseColor("#135AAC")
        private val COLOR_PRIMARY_DARK = Color.parseColor("#0D3F7A")
        private val COLOR_PRIMARY_LIGHT = Color.parseColor("#EAF2FC")
        private val COLOR_SURFACE_TINT = Color.parseColor("#F6F9FE")
        private val COLOR_BORDER = Color.parseColor("#CBD8E8")
        private val COLOR_TEXT_DARK = Color.parseColor("#102033")
        private val COLOR_TEXT_MUTED = Color.parseColor("#54657A")
        private val COLOR_SUCCESS_BG = Color.parseColor("#E6F4EA")
        private val COLOR_SUCCESS_TEXT = Color.parseColor("#137333")
    }

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#DCEBFF")
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val sectionHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_PRIMARY_DARK
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 7.4f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_DARK
        textSize = 7.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_DARK
        textSize = 7.4f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val cellMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_MUTED
        textSize = 7.0f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val summaryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_DARK
        textSize = 8.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val summaryValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_DARK
        textSize = 8.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_MUTED
        textSize = 7.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.6f
        color = COLOR_BORDER
    }

    open fun generateMonthlyReport(
        outputFile: File,
        settings: AppSettingsEntity,
        summary: MonthlyFinancialSummary,
        duties: List<DailyDutyEntity>,
        documentWorks: List<DocumentWorkEntity>
    ): File {
        outputFile.parentFile?.mkdirs()

        val month = summary.month
        val monthTitle = "${DutyCalculations.monthName(month.month)} ${month.year}"
        val generatedDate = DutyCalculations.formatTodayDdMmYyyy()
        val sym = settings.currencySymbol.ifBlank { "₹" }

        val rowsToRender = duties
            .filter { it.isWorked }
            .sortedWith(compareBy<DailyDutyEntity> { it.dayOfMonth }.thenBy { it.createdAt }.thenBy { it.id })

        // First calculate total page count cleanly via two-pass rendering or page list tracking
        val renderedPages = buildPagePlans(
            settings = settings,
            summary = summary,
            rows = rowsToRender,
            documentWorks = documentWorks
        )
        val totalPages = renderedPages.size

        val pdfDocument = PdfDocument()
        try {
            renderedPages.forEachIndexed { pageIndex, drawBlock ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas
                drawBlock(canvas)
                drawFooter(
                    canvas = canvas,
                    pageNumber = pageIndex + 1,
                    totalPages = totalPages,
                    generatedDate = generatedDate,
                    monthTitle = monthTitle,
                    includeCredit = settings.pdfIncludeFooterCredit
                )
                pdfDocument.finishPage(page)
            }

            FileOutputStream(outputFile).use { fos ->
                pdfDocument.writeTo(fos)
            }
        } finally {
            pdfDocument.close()
        }
        return outputFile
    }

    private fun buildPagePlans(
        settings: AppSettingsEntity,
        summary: MonthlyFinancialSummary,
        rows: List<DailyDutyEntity>,
        documentWorks: List<DocumentWorkEntity>
    ): List<(Canvas) -> Unit> {
        val month = summary.month
        val monthTitle = "${DutyCalculations.monthName(month.month)} ${month.year}"
        val generatedDate = DutyCalculations.formatTodayDdMmYyyy()
        val sym = settings.currencySymbol.ifBlank { "₹" }
        val maxContentY = PAGE_HEIGHT - FOOTER_AREA_HEIGHT

        val includeRemarks = settings.pdfIncludeRemarks
        val colWidths = if (includeRemarks) {
            // Sum = 539f (exact CONTENT_WIDTH)
            floatArrayOf(24f, 56f, 94f, 40f, 38f, 38f, 38f, 38f, 38f, 46f, 89f)
        } else {
            floatArrayOf(28f, 64f, 137f, 44f, 44f, 44f, 44f, 44f, 44f, 46f)
        }
        val headers = if (includeRemarks) {
            arrayOf("Sl.", "Date", "Place", "Auto", "Metro", "Train", "Bus", "Lunch", "Other", "Total", "From / Remarks")
        } else {
            arrayOf("Sl.", "Date", "Place", "Auto", "Metro", "Train", "Bus", "Lunch", "Other", "Total")
        }

        val pages = mutableListOf<MutableList<(Canvas) -> Unit>>()
        var currentOps = mutableListOf<(Canvas) -> Unit>()
        pages.add(currentOps)

        fun startNewPage(withTableHeader: Boolean): Float {
            currentOps = mutableListOf()
            pages.add(currentOps)
            var y = MARGIN_TOP
            val bannerY = y
            currentOps.add { canvas ->
                drawContinuationHeader(canvas, bannerY, monthTitle, settings.fullName, settings.mobileNumber)
            }
            y += 30f
            if (withTableHeader) {
                val hdrY = y
                currentOps.add { canvas ->
                    drawTableHeader(canvas, hdrY, colWidths, headers)
                }
                y += 19f
            }
            return y
        }

        // Page 1 header & profile metadata
        var cursorY = MARGIN_TOP
        val headerY = cursorY
        currentOps.add { canvas ->
            drawPrimaryHeader(
                canvas = canvas,
                topY = headerY,
                monthTitle = monthTitle,
                generatedDate = generatedDate,
                settings = settings,
                summary = summary,
                sym = sym
            )
        }
        cursorY += 126f

        // Section 1 title: Daily Duty List
        val dutySectionY = cursorY
        currentOps.add { canvas ->
            canvas.drawText("DAILY DUTY & TRAVEL EXPENSE REGISTER", MARGIN_X, dutySectionY + 11f, sectionHeaderPaint)
        }
        cursorY += 18f

        // Table Header
        val firstTableHeaderY = cursorY
        currentOps.add { canvas ->
            drawTableHeader(canvas, firstTableHeaderY, colWidths, headers)
        }
        cursorY += 19f

        val rowHeight = 16.5f
        if (rows.isEmpty()) {
            val emptyRowY = cursorY
            currentOps.add { canvas ->
                fillPaint.color = Color.WHITE
                canvas.drawRect(MARGIN_X, emptyRowY, MARGIN_X + CONTENT_WIDTH, emptyRowY + rowHeight, fillPaint)
                canvas.drawRect(MARGIN_X, emptyRowY, MARGIN_X + CONTENT_WIDTH, emptyRowY + rowHeight, borderPaint)
                canvas.drawText("No work entries recorded for this month.", MARGIN_X + 8f, emptyRowY + 11.2f, cellMutedPaint)
            }
            cursorY += rowHeight
        } else {
            rows.forEachIndexed { idx, duty ->
                if (cursorY + rowHeight > maxContentY) {
                    cursorY = startNewPage(withTableHeader = true)
                }
                val rowY = cursorY
                val serialNo = idx + 1
                val isAlt = idx % 2 == 1
                currentOps.add { canvas ->
                    drawDutyRow(
                        canvas = canvas,
                        topY = rowY,
                        rowHeight = rowHeight,
                        colWidths = colWidths,
                        serialNumber = serialNo,
                        duty = duty,
                        year = month.year,
                        month = month.month,
                        sym = sym,
                        includeRemarks = includeRemarks,
                        isAlt = isAlt
                    )
                }
                cursorY += rowHeight
            }
        }

        // Totals Row
        if (cursorY + 20f > maxContentY) {
            cursorY = startNewPage(withTableHeader = true)
        }
        val totalsY = cursorY
        currentOps.add { canvas ->
            drawDutyTotalsRow(
                canvas = canvas,
                topY = totalsY,
                rowHeight = 19f,
                colWidths = colWidths,
                summary = summary,
                sym = sym,
                includeRemarks = includeRemarks
            )
        }
        cursorY += 28f

        // Section 2: Aadhar / PAN / Voter Work
        val docSectionHeight = 18f + 18f + (documentWorks.size.coerceAtLeast(1) * 16.5f) + 20f
        if (cursorY + docSectionHeight > maxContentY) {
            cursorY = startNewPage(withTableHeader = false)
        }
        val docTopY = cursorY
        currentOps.add { canvas ->
            drawDocumentWorkSection(
                canvas = canvas,
                startY = docTopY,
                year = month.year,
                month = month.month,
                documentWorks = documentWorks,
                summary = summary,
                sym = sym
            )
        }
        cursorY += docSectionHeight + 10f

        // Section 3: Monthly Financial Summary (12 rows + header + total)
        val summaryHeight = 250f
        if (cursorY + summaryHeight > maxContentY) {
            cursorY = startNewPage(withTableHeader = false)
        }
        val summaryTopY = cursorY
        currentOps.add { canvas ->
            drawFinancialSummarySection(
                canvas = canvas,
                startY = summaryTopY,
                summary = summary,
                sym = sym
            )
        }

        return pages.map { ops ->
            { canvas: Canvas -> ops.forEach { it(canvas) } }
        }
    }

    private fun drawPrimaryHeader(
        canvas: Canvas,
        topY: Float,
        monthTitle: String,
        generatedDate: String,
        settings: AppSettingsEntity,
        summary: MonthlyFinancialSummary,
        sym: String
    ) {
        // Blue banner
        val bannerRect = RectF(MARGIN_X, topY, MARGIN_X + CONTENT_WIDTH, topY + 52f)
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRoundRect(bannerRect, 6f, 6f, fillPaint)

        canvas.drawText("MONTHLY DUTY REPORT", MARGIN_X + 14f, topY + 23f, titlePaint)
        canvas.drawText("Your Duty List  •  $monthTitle", MARGIN_X + 14f, topY + 40f, subtitlePaint)

        val rightSubPaint = Paint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Report Date: $generatedDate", MARGIN_X + CONTENT_WIDTH - 14f, topY + 22f, rightSubPaint)
        canvas.drawText("Days in Month: ${summary.month.totalDaysInMonth}", MARGIN_X + CONTENT_WIDTH - 14f, topY + 39f, rightSubPaint)

        // Profile + KPI strip
        val infoTop = topY + 58f
        val infoRect = RectF(MARGIN_X, infoTop, MARGIN_X + CONTENT_WIDTH, infoTop + 58f)
        fillPaint.color = COLOR_SURFACE_TINT
        canvas.drawRoundRect(infoRect, 5f, 5f, fillPaint)
        canvas.drawRoundRect(infoRect, 5f, 5f, borderPaint)

        // Left: User details + Month's Daily Wage Rate
        val labelP = Paint(cellMutedPaint).apply { textSize = 7.3f }
        val valP = Paint(cellBoldPaint).apply { textSize = 9.5f }
        val wageStr = DutyCalculations.formatCurrency(summary.dailyWorkingRate, sym) +
            if (summary.hasMixedDailyWages) "/day (Mixed)" else "/day"
        canvas.drawText("EMPLOYEE / USER NAME", MARGIN_X + 12f, infoTop + 14f, labelP)
        canvas.drawText(settings.fullName.ifBlank { "—" }, MARGIN_X + 12f, infoTop + 26f, valP)
        canvas.drawText(
            "MOBILE: ${settings.mobileNumber.ifBlank { "—" }}   •   DAILY WAGE: $wageStr",
            MARGIN_X + 12f,
            infoTop + 44f,
            Paint(cellTextPaint).apply { textSize = 7.8f }
        )

        // Right: 4 compact KPI boxes
        val kpis = listOf(
            "WORKED DAYS" to "${summary.totalWorkingDays} / ${summary.month.totalDaysInMonth}",
            "EARNINGS" to DutyCalculations.formatCurrency(summary.totalWorkingEarnings + summary.additionalDocumentEarnings, sym),
            "EXPENSES" to DutyCalculations.formatCurrency(summary.totalMonthlyExpenses, sym),
            "OUTSTANDING" to DutyCalculations.formatCurrency(summary.totalOutstandingAmount, sym)
        )
        val kpiStartX = MARGIN_X + 215f
        val kpiWidth = (CONTENT_WIDTH - 225f) / 4f
        kpis.forEachIndexed { idx, (label, value) ->
            val left = kpiStartX + idx * kpiWidth
            val box = RectF(left + 3f, infoTop + 8f, left + kpiWidth - 3f, infoTop + 50f)
            fillPaint.color = if (idx == 3) COLOR_PRIMARY_LIGHT else Color.WHITE
            canvas.drawRoundRect(box, 4f, 4f, fillPaint)
            canvas.drawRoundRect(box, 4f, 4f, borderPaint)

            val kLabelP = Paint(cellMutedPaint).apply {
                textSize = 6.3f
                textAlign = Paint.Align.CENTER
            }
            val kValP = Paint(cellBoldPaint).apply {
                textSize = 8.5f
                color = if (idx == 3) COLOR_PRIMARY_DARK else COLOR_TEXT_DARK
                textAlign = Paint.Align.CENTER
            }
            val cx = (box.left + box.right) / 2f
            canvas.drawText(label, cx, box.top + 15f, kLabelP)
            canvas.drawText(value, cx, box.top + 32f, kValP)
        }
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        topY: Float,
        monthTitle: String,
        userName: String,
        mobile: String
    ) {
        fillPaint.color = COLOR_PRIMARY_LIGHT
        val rect = RectF(MARGIN_X, topY, MARGIN_X + CONTENT_WIDTH, topY + 22f)
        canvas.drawRoundRect(rect, 4f, 4f, fillPaint)
        canvas.drawRoundRect(rect, 4f, 4f, borderPaint)

        val leftP = Paint(cellBoldPaint).apply { color = COLOR_PRIMARY_DARK; textSize = 8.5f }
        val rightP = Paint(cellMutedPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 8f }
        canvas.drawText("MONTHLY DUTY REPORT  —  $monthTitle", MARGIN_X + 10f, topY + 14f, leftP)
        canvas.drawText("$userName  |  $mobile", MARGIN_X + CONTENT_WIDTH - 10f, topY + 14f, rightP)
    }

    private fun drawTableHeader(
        canvas: Canvas,
        topY: Float,
        colWidths: FloatArray,
        headers: Array<String>
    ) {
        val height = 19f
        fillPaint.color = COLOR_PRIMARY_DARK
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_WIDTH, topY + height, fillPaint)

        var x = MARGIN_X
        headers.forEachIndexed { index, title ->
            val w = colWidths[index]
            val p = Paint(tableHeaderPaint)
            val isNumeric = index in 3..9
            val textX = when {
                index == 0 -> { p.textAlign = Paint.Align.CENTER; x + w / 2f }
                isNumeric -> { p.textAlign = Paint.Align.RIGHT; x + w - 4f }
                else -> { p.textAlign = Paint.Align.LEFT; x + 4f }
            }
            canvas.drawText(title, textX, topY + 12.5f, p)
            canvas.drawLine(x, topY, x, topY + height, borderPaint)
            x += w
        }
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_WIDTH, topY + height, borderPaint)
    }

    private fun drawDutyRow(
        canvas: Canvas,
        topY: Float,
        rowHeight: Float,
        colWidths: FloatArray,
        serialNumber: Int,
        duty: DailyDutyEntity,
        year: Int,
        month: Int,
        sym: String,
        includeRemarks: Boolean,
        isAlt: Boolean
    ) {
        fillPaint.color = if (isAlt) Color.parseColor("#F8FAFD") else Color.WHITE
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_WIDTH, topY + rowHeight, fillPaint)

        val dateStr = DutyCalculations.formatDateDdMmYyyy(year, month, duty.dayOfMonth)
        fun fmtExp(v: Double): String = if (v > 0.0) DutyCalculations.formatCurrency(v, sym) else "-"

        val values = if (includeRemarks) {
            arrayOf(
                serialNumber.toString(),
                dateStr,
                duty.place.ifBlank { "Worked" },
                fmtExp(duty.autoTotoExpense),
                fmtExp(duty.metroExpense),
                fmtExp(duty.trainExpense),
                fmtExp(duty.busExpense),
                fmtExp(duty.lunchExpense),
                fmtExp(duty.otherExpense),
                DutyCalculations.formatCurrency(duty.totalDailyExpense, sym),
                duty.remarks.ifBlank { "-" }
            )
        } else {
            arrayOf(
                serialNumber.toString(),
                dateStr,
                duty.place.ifBlank { "Worked" },
                fmtExp(duty.autoTotoExpense),
                fmtExp(duty.metroExpense),
                fmtExp(duty.trainExpense),
                fmtExp(duty.busExpense),
                fmtExp(duty.lunchExpense),
                fmtExp(duty.otherExpense),
                DutyCalculations.formatCurrency(duty.totalDailyExpense, sym)
            )
        }

        var x = MARGIN_X
        val baselineY = topY + 11.2f
        values.forEachIndexed { idx, rawText ->
            val w = colWidths[idx]
            val paint = Paint(
                when {
                    idx == 9 -> cellBoldPaint
                    else -> cellTextPaint
                }
            )
            val isNumeric = idx in 3..9
            val text = ellipsize(rawText, paint, w - 7f)
            val textX = when {
                idx == 0 -> { paint.textAlign = Paint.Align.CENTER; x + w / 2f }
                isNumeric -> { paint.textAlign = Paint.Align.RIGHT; x + w - 3.5f }
                else -> { paint.textAlign = Paint.Align.LEFT; x + 3.5f }
            }
            canvas.drawText(text, textX, baselineY, paint)
            canvas.drawLine(x, topY, x, topY + rowHeight, borderPaint)
            x += w
        }
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_WIDTH, topY + rowHeight, borderPaint)
    }

    private fun drawDutyTotalsRow(
        canvas: Canvas,
        topY: Float,
        rowHeight: Float,
        colWidths: FloatArray,
        summary: MonthlyFinancialSummary,
        sym: String,
        includeRemarks: Boolean
    ) {
        fillPaint.color = COLOR_PRIMARY_LIGHT
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_WIDTH, topY + rowHeight, fillPaint)

        val values = if (includeRemarks) {
            arrayOf(
                "",
                "TOTAL",
                "Worked: ${summary.totalWorkingDays} days",
                DutyCalculations.formatCurrency(summary.totalAutoToto, sym),
                DutyCalculations.formatCurrency(summary.totalMetro, sym),
                DutyCalculations.formatCurrency(summary.totalTrain, sym),
                DutyCalculations.formatCurrency(summary.totalBus, sym),
                DutyCalculations.formatCurrency(summary.totalLunch, sym),
                DutyCalculations.formatCurrency(summary.totalOtherExpenses, sym),
                DutyCalculations.formatCurrency(summary.totalMonthlyExpenses, sym),
                "Journey: ${DutyCalculations.formatCurrency(summary.totalJourneyExpenses, sym)}"
            )
        } else {
            arrayOf(
                "",
                "TOTAL",
                "Worked: ${summary.totalWorkingDays} days",
                DutyCalculations.formatCurrency(summary.totalAutoToto, sym),
                DutyCalculations.formatCurrency(summary.totalMetro, sym),
                DutyCalculations.formatCurrency(summary.totalTrain, sym),
                DutyCalculations.formatCurrency(summary.totalBus, sym),
                DutyCalculations.formatCurrency(summary.totalLunch, sym),
                DutyCalculations.formatCurrency(summary.totalOtherExpenses, sym),
                DutyCalculations.formatCurrency(summary.totalMonthlyExpenses, sym)
            )
        }

        var x = MARGIN_X
        val baselineY = topY + 12.5f
        values.forEachIndexed { idx, rawText ->
            val w = colWidths[idx]
            val paint = Paint(cellBoldPaint).apply { color = COLOR_PRIMARY_DARK }
            val isNumeric = idx in 3..9
            val text = ellipsize(rawText, paint, w - 6f)
            val textX = when {
                isNumeric -> { paint.textAlign = Paint.Align.RIGHT; x + w - 3.5f }
                else -> { paint.textAlign = Paint.Align.LEFT; x + 3.5f }
            }
            canvas.drawText(text, textX, baselineY, paint)
            canvas.drawLine(x, topY, x, topY + rowHeight, borderPaint)
            x += w
        }
        canvas.drawRect(MARGIN_X, topY, MARGIN_X + CONTENT_WIDTH, topY + rowHeight, borderPaint)
    }

    private fun drawDocumentWorkSection(
        canvas: Canvas,
        startY: Float,
        year: Int,
        month: Int,
        documentWorks: List<DocumentWorkEntity>,
        summary: MonthlyFinancialSummary,
        sym: String
    ) {
        var y = startY
        canvas.drawText("AADHAR / PAN / VOTER WORK (ADDITIONAL EARNINGS)", MARGIN_X, y + 11f, sectionHeaderPaint)
        y += 18f

        val colWidths = floatArrayOf(35f, 82f, 75f, 75f, 85f, CONTENT_WIDTH - 352f)
        val headers = arrayOf("Sl.", "Date", "Documents", "Rate", "Total", "Remarks")

        // Header
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 18f, fillPaint)
        var x = MARGIN_X
        headers.forEachIndexed { idx, h ->
            val w = colWidths[idx]
            val p = Paint(tableHeaderPaint)
            val tx = when {
                idx == 0 -> { p.textAlign = Paint.Align.CENTER; x + w / 2f }
                idx in 2..4 -> { p.textAlign = Paint.Align.RIGHT; x + w - 4f }
                else -> { p.textAlign = Paint.Align.LEFT; x + 5f }
            }
            canvas.drawText(h, tx, y + 12f, p)
            canvas.drawLine(x, y, x, y + 18f, borderPaint)
            x += w
        }
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 18f, borderPaint)
        y += 18f

        val rowH = 16.5f
        if (documentWorks.isEmpty()) {
            fillPaint.color = Color.WHITE
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, fillPaint)
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, borderPaint)
            canvas.drawText("No document work entries recorded for this month.", MARGIN_X + 8f, y + 11f, cellMutedPaint)
            y += rowH
        } else {
            documentWorks.forEachIndexed { idx, doc ->
                fillPaint.color = if (idx % 2 == 0) Color.WHITE else COLOR_SURFACE_TINT
                canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, fillPaint)
                val vals = arrayOf(
                    (idx + 1).toString(),
                    DutyCalculations.formatDateDdMmYyyy(year, month, doc.dayOfMonth),
                    doc.documentCount.toString(),
                    DutyCalculations.formatCurrency(doc.ratePerDocument, sym),
                    DutyCalculations.formatCurrency(doc.totalAmount, sym),
                    doc.remarks.ifBlank { "-" }
                )
                var cx = MARGIN_X
                vals.forEachIndexed { colIdx, text ->
                    val w = colWidths[colIdx]
                    val p = Paint(if (colIdx == 4) cellBoldPaint else cellTextPaint)
                    val tx = when {
                        colIdx == 0 -> { p.textAlign = Paint.Align.CENTER; cx + w / 2f }
                        colIdx in 2..4 -> { p.textAlign = Paint.Align.RIGHT; cx + w - 4f }
                        else -> { p.textAlign = Paint.Align.LEFT; cx + 5f }
                    }
                    canvas.drawText(ellipsize(text, p, w - 8f), tx, y + 11f, p)
                    canvas.drawLine(cx, y, cx, y + rowH, borderPaint)
                    cx += w
                }
                canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, borderPaint)
                y += rowH
            }
        }

        // Document Work Total Row
        fillPaint.color = COLOR_PRIMARY_LIGHT
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 18f, fillPaint)
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 18f, borderPaint)
        val totalLabelP = Paint(cellBoldPaint).apply { color = COLOR_PRIMARY_DARK }
        val totalValP = Paint(cellBoldPaint).apply { color = COLOR_PRIMARY_DARK; textAlign = Paint.Align.RIGHT }
        canvas.drawText("Total Document Work (${summary.totalDocumentsProcessed} docs)", MARGIN_X + 8f, y + 12f, totalLabelP)
        canvas.drawText(
            DutyCalculations.formatCurrency(summary.additionalDocumentEarnings, sym),
            MARGIN_X + 352f - 4f,
            y + 12f,
            totalValP
        )
    }

    private fun drawFinancialSummarySection(
        canvas: Canvas,
        startY: Float,
        summary: MonthlyFinancialSummary,
        sym: String
    ) {
        var y = startY
        canvas.drawText("MONTHLY FINANCIAL SUMMARY", MARGIN_X, y + 11f, sectionHeaderPaint)
        y += 18f

        val wageRateDisplay = DutyCalculations.formatCurrency(summary.dailyWorkingRate, sym) +
            if (summary.hasMixedDailyWages) " / day (Mixed rates)" else " / day"
        val workingEarningsLabel = if (summary.hasMixedDailyWages) {
            "Total Working Earnings (${summary.totalWorkingDays} days, mixed rates)"
        } else {
            "Total Working Earnings (${summary.totalWorkingDays} × ${DutyCalculations.formatCurrency(summary.dailyWorkingRate, sym)})"
        }

        val rows = listOf(
            Triple("Total Working Days", "${summary.totalWorkingDays} Days", false),
            Triple("Daily Wage Rate", wageRateDisplay, false),
            Triple(workingEarningsLabel, DutyCalculations.formatCurrency(summary.totalWorkingEarnings, sym), false),
            Triple("Total Journey Expenses", DutyCalculations.formatCurrency(summary.totalJourneyExpenses, sym), false),
            Triple("Total Other Expenses", DutyCalculations.formatCurrency(summary.totalOtherExpenses, sym), false),
            Triple("Total Monthly Expenses", DutyCalculations.formatCurrency(summary.totalMonthlyExpenses, sym), false),
            Triple("Additional Document Earnings (Aadhar / PAN / Voter)", DutyCalculations.formatCurrency(summary.additionalDocumentEarnings, sym), false),
            Triple("Monthly Total (Earnings + Expenses + Document Work)", DutyCalculations.formatCurrency(summary.monthlyTotal, sym), true),
            Triple("Advance Received", "- ${DutyCalculations.formatCurrency(summary.advanceReceived, sym)}", false),
            Triple("Current Month Due (Monthly Total − Advance)", DutyCalculations.formatCurrency(summary.currentMonthDue, sym), true),
            Triple(
                if (summary.isPreviousDueAutoCarried) "Previous Month Due (Carried Forward)" else "Previous Month Due",
                DutyCalculations.formatCurrency(summary.previousMonthDue, sym),
                false
            )
        )

        val rowH = 17.5f
        rows.forEachIndexed { idx, (label, value, highlight) ->
            fillPaint.color = when {
                highlight -> COLOR_PRIMARY_LIGHT
                idx % 2 == 0 -> Color.WHITE
                else -> COLOR_SURFACE_TINT
            }
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, fillPaint)
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, borderPaint)

            val lp = Paint(summaryLabelPaint).apply {
                if (highlight) {
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    color = COLOR_PRIMARY_DARK
                }
            }
            val vp = Paint(summaryValuePaint).apply {
                if (highlight) color = COLOR_PRIMARY_DARK
            }
            canvas.drawText(label, MARGIN_X + 10f, y + 12f, lp)
            canvas.drawText(value, MARGIN_X + CONTENT_WIDTH - 10f, y + 12f, vp)
            y += rowH
        }

        // Grand Total Outstanding Banner Row
        val grandH = 24f
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + grandH, fillPaint)
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + grandH, borderPaint)

        val grandLabelP = Paint(summaryLabelPaint).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val grandValueP = Paint(summaryValuePaint).apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("TOTAL OUTSTANDING AMOUNT", MARGIN_X + 10f, y + 15.5f, grandLabelP)
        canvas.drawText(
            DutyCalculations.formatCurrency(summary.totalOutstandingAmount, sym),
            MARGIN_X + CONTENT_WIDTH - 10f,
            y + 15.5f,
            grandValueP
        )
    }

    private fun drawFooter(
        canvas: Canvas,
        pageNumber: Int,
        totalPages: Int,
        generatedDate: String,
        monthTitle: String,
        includeCredit: Boolean
    ) {
        val lineY = PAGE_HEIGHT - 28f
        canvas.drawLine(MARGIN_X, lineY, MARGIN_X + CONTENT_WIDTH, lineY, borderPaint)

        val textY = PAGE_HEIGHT - 14f
        val leftText = if (includeCredit) {
            "Your Duty List  •  Created by Soumajit Maity"
        } else {
            "Your Duty List  •  $monthTitle"
        }
        canvas.drawText(leftText, MARGIN_X, textY, footerPaint)

        val centerP = Paint(footerPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("Generated: $generatedDate", PAGE_WIDTH / 2f, textY, centerP)

        val rightP = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Page $pageNumber of $totalPages", MARGIN_X + CONTENT_WIDTH, textY, rightP)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val ellWidth = paint.measureText(ellipsis)
        var end = text.length
        while (end > 0 && paint.measureText(text, 0, end) + ellWidth > maxWidth) {
            end--
        }
        return if (end <= 0) ellipsis else text.substring(0, end) + ellipsis
    }
}
