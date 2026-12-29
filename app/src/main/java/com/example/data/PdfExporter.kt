package com.example.data

import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream

/**
 * Generates clean, print-ready PDFs for Word docs, Excel workbooks, and PowerPoint decks.
 */
object PdfExporter {

    fun exportWordToPdf(title: String, content: WordDocumentContent, out: OutputStream) {
        val pageW = 595 // A4 pt
        val pageH = 842
        val margin = 48f
        val maxW = (pageW - margin * 2).toInt()
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas
        var y = margin

        fun drawFooter() {
            val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8A90A0")
                textSize = 9f
            }
            canvas.drawText("A1 Pro  •  $title", margin, pageH - 24f, fp)
            canvas.drawText("Page $pageNum", pageW - margin - 40f, pageH - 24f, fp)
        }

        fun newPage() {
            drawFooter()
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            y = margin
        }

        var numCounter = 1
        content.blocks.forEach { block ->
            val prefix = when (block.type) {
                WordBlockType.BULLET -> { numCounter = 1; "•  " }
                WordBlockType.NUMBERED -> "${numCounter++}.  "
                else -> { numCounter = 1; "" }
            }
            val text = prefix + block.text
            if (text.isBlank()) {
                y += 12f
                return@forEach
            }
            val style = when {
                (block.isBold || block.type == WordBlockType.H1 || block.type == WordBlockType.H2) &&
                    (block.isItalic || block.type == WordBlockType.QUOTE) -> Typeface.BOLD_ITALIC
                block.isBold || block.type == WordBlockType.H1 || block.type == WordBlockType.H2 -> Typeface.BOLD
                block.isItalic || block.type == WordBlockType.QUOTE -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.DEFAULT, style)
                textSize = when (block.type) {
                    WordBlockType.H1 -> maxOf(block.fontSizeSp, 22).toFloat()
                    WordBlockType.H2 -> maxOf(block.fontSizeSp, 17).toFloat()
                    else -> block.fontSizeSp.toFloat() * 0.85f
                }
                color = runCatching { Color.parseColor(block.colorHex) }.getOrDefault(Color.parseColor("#14161D"))
                isUnderlineText = block.isUnderline
            }
            val align = when (block.align) {
                TextAlignMode.CENTER -> Layout.Alignment.ALIGN_CENTER
                TextAlignMode.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                else -> Layout.Alignment.ALIGN_NORMAL
            }
            val quoteIndent = if (block.type == WordBlockType.QUOTE) 14f else 0f
            val layout = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, (maxW - quoteIndent).toInt())
                .setAlignment(align)
                .setLineSpacing(4f, 1.15f)
                .build()

            if (y + layout.height > pageH - 56f) newPage()
            if (block.type == WordBlockType.QUOTE) {
                val bar = Paint().apply { color = Color.parseColor("#1B5EBF") }
                canvas.drawRect(margin, y, margin + 4f, y + layout.height, bar)
            }
            canvas.save()
            canvas.translate(margin + quoteIndent, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + when (block.type) {
                WordBlockType.H1 -> 14f
                WordBlockType.H2 -> 10f
                else -> 8f
            }
        }
        drawFooter()
        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }

    fun exportExcelToPdf(title: String, content: ExcelWorkbookContent, out: OutputStream) {
        val pageW = 842 // A4 landscape
        val pageH = 595
        val margin = 36f
        val doc = PdfDocument()
        val sheet = content.sheets.firstOrNull() ?: ExcelSheet()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#147D44")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$title  —  ${sheet.name}", margin, margin + 12f, titlePaint)

        // Determine used bounds
        var maxR = 0
        var maxC = 0
        for (r in 0 until sheet.rowCount) {
            for (c in 0 until sheet.colCount) {
                if (sheet.cells[cellRef(c, r)]?.raw?.isNotBlank() == true) {
                    maxR = maxOf(maxR, r)
                    maxC = maxOf(maxC, c)
                }
            }
        }
        val cols = (maxC + 1).coerceIn(1, 10)
        val rows = (maxR + 1).coerceIn(1, 22)
        val cellW = (pageW - margin * 2) / cols
        val cellH = 22f
        val startY = margin + 32f

        val border = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val fill = Paint()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9.5f }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = margin + c * cellW
                val top = startY + r * cellH
                val ref = cellRef(c, r)
                val cell = sheet.cells[ref]
                val bgHex = cell?.bgColorHex.orEmpty()
                if (bgHex.isNotBlank()) {
                    fill.color = runCatching { Color.parseColor(bgHex) }.getOrDefault(Color.WHITE)
                    canvas.drawRect(left, top, left + cellW, top + cellH, fill)
                }
                canvas.drawRect(left, top, left + cellW, top + cellH, border)
                val display = FormulaEngine.evaluateDisplay(sheet, ref)
                if (display.isNotBlank()) {
                    textPaint.color = Color.parseColor("#14161D")
                    textPaint.typeface = if (cell?.isBold == true) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    val clipped = if (display.length > 22) display.take(21) + "…" else display
                    canvas.drawText(clipped, left + 6f, top + 14.5f, textPaint)
                }
            }
        }
        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }

    fun exportPptToPdf(content: PptPresentationContent, out: OutputStream) {
        val pageW = 960
        val pageH = 540
        val palette = PptThemePalette.byId(content.themeId)
        val doc = PdfDocument()
        content.slides.forEachIndexed { idx, slide ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create())
            val c = page.canvas
            c.drawColor(Color.parseColor(palette.bgHex))
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(palette.accentHex) }
            val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(palette.surfaceHex) }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(palette.titleHex)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = if (slide.layout == SlideLayout.STAT) 72f else if (slide.layout == SlideLayout.TITLE) 46f else 34f
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(palette.accentHex)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 22f
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(palette.bodyHex)
                textSize = 20f
            }
            c.drawRect(0f, 0f, 16f, pageH.toFloat(), accentPaint)
            c.drawRoundRect(RectF(pageW - 110f, pageH - 48f, pageW - 28f, pageH - 20f), 10f, 10f, surfacePaint)
            val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(palette.bodyHex)
                textSize = 13f
            }
            c.drawText("${idx + 1} / ${content.slides.size}", pageW - 92f, pageH - 29f, numPaint)

            val pad = 72f
            val titleLayout = StaticLayout.Builder.obtain(slide.title, 0, slide.title.length, titlePaint, pageW - 144).build()
            var y = if (slide.layout == SlideLayout.TITLE || slide.layout == SlideLayout.STAT || slide.layout == SlideLayout.QUOTE) 150f else 64f
            c.save()
            c.translate(pad, y)
            titleLayout.draw(c)
            c.restore()
            y += titleLayout.height + 20f

            if (slide.subtitle.isNotBlank()) {
                val sl = StaticLayout.Builder.obtain(slide.subtitle, 0, slide.subtitle.length, subPaint, pageW - 144).build()
                c.save()
                c.translate(pad, y)
                sl.draw(c)
                c.restore()
                y += sl.height + 24f
            }
            val bulletLines = slide.body.split("\n").filter { it.isNotBlank() }
            if (bulletLines.isNotEmpty()) {
                val bText = bulletLines.joinToString("\n") { "•  $it" }
                val bl = StaticLayout.Builder.obtain(bText, 0, bText.length, bodyPaint, if (slide.layout == SlideLayout.TWO_COLUMN) (pageW / 2 - 96) else (pageW - 144)).setLineSpacing(6f, 1.25f).build()
                c.save()
                c.translate(pad, y)
                bl.draw(c)
                c.restore()
            }
            if (slide.layout == SlideLayout.TWO_COLUMN && slide.rightBody.isNotBlank()) {
                val rText = slide.rightBody.split("\n").filter { it.isNotBlank() }.joinToString("\n") { "•  $it" }
                val rl = StaticLayout.Builder.obtain(rText, 0, rText.length, bodyPaint, pageW / 2 - 96).setLineSpacing(6f, 1.25f).build()
                c.save()
                c.translate(pageW / 2f + 16f, y)
                rl.draw(c)
                c.restore()
            }
            doc.finishPage(page)
        }
        doc.writeTo(out)
        doc.close()
    }
}
