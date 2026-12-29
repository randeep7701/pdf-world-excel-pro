package com.example.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pure Kotlin OOXML (.docx, .xlsx, .pptx) and CSV/TXT codec.
 * Zero heavy dependencies, fast on mobile, generates real Microsoft Office-compatible ZIP archives.
 */
object OfficeFileCodec {

    private fun escapeXml(s: String): String =
        s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun ZipOutputStream.writeTextEntry(name: String, xml: String) {
        putNextEntry(ZipEntry(name))
        write(xml.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    // -----------------------------------------------------------------------
    // EXPORT DOCX
    // -----------------------------------------------------------------------
    fun exportDocx(content: WordDocumentContent, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            zip.writeTextEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""
            )
            zip.writeTextEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""
            )
            val bodyXml = StringBuilder()
            var numIdx = 1
            content.blocks.forEach { block ->
                val prefix = when (block.type) {
                    WordBlockType.BULLET -> {
                        numIdx = 1
                        "• "
                    }
                    WordBlockType.NUMBERED -> "${numIdx++}. "
                    WordBlockType.QUOTE -> "“"
                    else -> {
                        numIdx = 1
                        ""
                    }
                }
                val suffix = if (block.type == WordBlockType.QUOTE) "”" else ""
                val jc = when (block.align) {
                    TextAlignMode.CENTER -> "center"
                    TextAlignMode.RIGHT -> "right"
                    else -> "left"
                }
                val sizeHalfPts = when (block.type) {
                    WordBlockType.H1 -> maxOf(block.fontSizeSp, 22) * 2
                    WordBlockType.H2 -> maxOf(block.fontSizeSp, 17) * 2
                    else -> block.fontSizeSp * 2
                }
                val boldTag = if (block.isBold || block.type == WordBlockType.H1 || block.type == WordBlockType.H2) "<w:b/>" else ""
                val italicTag = if (block.isItalic || block.type == WordBlockType.QUOTE) "<w:i/>" else ""
                val underTag = if (block.isUnderline) "<w:u w:val=\"single\"/>" else ""
                val color = block.colorHex.removePrefix("#").ifBlank { "14161D" }

                val lines = (prefix + block.text + suffix).split("\n")
                lines.forEach { line ->
                    bodyXml.append(
                        """<w:p><w:pPr><w:jc w:val="$jc"/></w:pPr><w:r><w:rPr>$boldTag$italicTag$underTag<w:color w:val="$color"/><w:sz w:val="$sizeHalfPts"/></w:rPr><w:t xml:space="preserve">${escapeXml(line)}</w:t></w:r></w:p>"""
                    )
                }
            }
            zip.writeTextEntry(
                "word/document.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>$bodyXml<w:sectPr/></w:body>
</w:document>"""
            )
        }
    }

    // -----------------------------------------------------------------------
    // EXPORT XLSX
    // -----------------------------------------------------------------------
    fun exportXlsx(content: ExcelWorkbookContent, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            val sheetOverrides = content.sheets.indices.joinToString("\n") { i ->
                """  <Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            zip.writeTextEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
$sheetOverrides
</Types>"""
            )
            zip.writeTextEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            val sheetsXml = content.sheets.mapIndexed { i, s ->
                """    <sheet name="${escapeXml(s.name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("\n")
            zip.writeTextEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheetsXml
  </sheets>
</workbook>"""
            )
            val wbRels = content.sheets.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            }
            zip.writeTextEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$wbRels
</Relationships>"""
            )
            content.sheets.forEachIndexed { idx, sheet ->
                val rowsXml = StringBuilder()
                for (r in 0 until sheet.rowCount) {
                    val rowCells = StringBuilder()
                    for (c in 0 until sheet.colCount) {
                        val ref = cellRef(c, r)
                        val cell = sheet.cells[ref] ?: continue
                        if (cell.raw.isEmpty()) continue
                        if (cell.raw.startsWith("=")) {
                            val evaluated = FormulaEngine.evaluateRaw(sheet, cell.raw)
                            val formulaBody = escapeXml(cell.raw.removePrefix("="))
                            if (evaluated is Double) {
                                rowCells.append("""<c r="$ref"><f>$formulaBody</f><v>$evaluated</v></c>""")
                            } else {
                                rowCells.append("""<c r="$ref" t="str"><f>$formulaBody</f><v>${escapeXml(evaluated.toString())}</v></c>""")
                            }
                        } else {
                            val num = cell.raw.toDoubleOrNull()
                            if (num != null) {
                                rowCells.append("""<c r="$ref"><v>$num</v></c>""")
                            } else {
                                rowCells.append("""<c r="$ref" t="inlineStr"><is><t>${escapeXml(cell.raw)}</t></is></c>""")
                            }
                        }
                    }
                    if (rowCells.isNotEmpty()) {
                        rowsXml.append("""<row r="${r + 1}">$rowCells</row>""")
                    }
                }
                zip.writeTextEntry(
                    "xl/worksheets/sheet${idx + 1}.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>$rowsXml</sheetData>
</worksheet>"""
                )
            }
        }
    }

    fun exportCsv(content: ExcelWorkbookContent, out: OutputStream) {
        val sheet = content.sheets.firstOrNull() ?: return
        val sb = StringBuilder()
        for (r in 0 until sheet.rowCount) {
            val rowVals = (0 until sheet.colCount).map { c ->
                val ref = cellRef(c, r)
                val valStr = FormulaEngine.evaluateDisplay(sheet, ref)
                if (valStr.contains(",") || valStr.contains("\"") || valStr.contains("\n")) {
                    "\"${valStr.replace("\"", "\"\"")}\""
                } else valStr
            }
            if (rowVals.any { it.isNotEmpty() }) {
                sb.appendLine(rowVals.joinToString(","))
            }
        }
        out.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    // -----------------------------------------------------------------------
    // EXPORT PPTX
    // -----------------------------------------------------------------------
    fun exportPptx(content: PptPresentationContent, out: OutputStream) {
        val palette = PptThemePalette.byId(content.themeId)
        val bg = palette.bgHex.removePrefix("#")
        val accent = palette.accentHex.removePrefix("#")
        val titleCol = palette.titleHex.removePrefix("#")
        val bodyCol = palette.bodyHex.removePrefix("#")

        ZipOutputStream(out).use { zip ->
            val slideOverrides = content.slides.indices.joinToString("\n") { i ->
                """  <Override PartName="/ppt/slides/slide${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>"""
            }
            zip.writeTextEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>
$slideOverrides
</Types>"""
            )
            zip.writeTextEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>"""
            )
            val sldIds = content.slides.indices.joinToString("\n") { i ->
                """    <p:sldId id="${256 + i}" r:id="rId${i + 1}"/>"""
            }
            zip.writeTextEntry(
                "ppt/presentation.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:sldIdLst>
$sldIds
  </p:sldIdLst>
  <p:sldSz cx="12192000" cy="6858000"/>
  <p:notesSz cx="6858000" cy="9144000"/>
</p:presentation>"""
            )
            val presRels = content.slides.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${i + 1}.xml"/>"""
            }
            zip.writeTextEntry(
                "ppt/_rels/presentation.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$presRels
</Relationships>"""
            )

            content.slides.forEachIndexed { idx, slide ->
                val textBody = buildString {
                    append("""<a:p><a:r><a:rPr lang="en-US" sz="3600" b="1"><a:solidFill><a:srgbClr val="$titleCol"/></a:solidFill></a:rPr><a:t>${escapeXml(slide.title)}</a:t></a:r></a:p>""")
                    if (slide.subtitle.isNotBlank()) {
                        append("""<a:p><a:r><a:rPr lang="en-US" sz="2000"><a:solidFill><a:srgbClr val="$accent"/></a:solidFill></a:rPr><a:t>${escapeXml(slide.subtitle)}</a:t></a:r></a:p>""")
                    }
                    slide.body.split("\n").filter { it.isNotBlank() }.forEach { line ->
                        append("""<a:p><a:r><a:rPr lang="en-US" sz="1800"><a:solidFill><a:srgbClr val="$bodyCol"/></a:solidFill></a:rPr><a:t>• ${escapeXml(line)}</a:t></a:r></a:p>""")
                    }
                    slide.rightBody.split("\n").filter { it.isNotBlank() }.forEach { line ->
                        append("""<a:p><a:r><a:rPr lang="en-US" sz="1800"><a:solidFill><a:srgbClr val="$bodyCol"/></a:solidFill></a:rPr><a:t>• ${escapeXml(line)}</a:t></a:r></a:p>""")
                    }
                }
                zip.writeTextEntry(
                    "ppt/slides/slide${idx + 1}.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:bg><p:bgPr><a:solidFill><a:srgbClr val="$bg"/></a:solidFill></p:bgPr></p:bg>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr/>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="2" name="Content"/><p:cNvSpPr txBox="1"/><p:nvPr/></p:nvSpPr>
        <p:spPr><a:xfrm><a:off x="685800" y="685800"/><a:ext cx="10820400" cy="5486400"/></a:xfrm></p:spPr>
        <p:txBody><a:bodyPr/><a:lstStyle/>$textBody</p:txBody>
      </p:sp>
    </p:spTree>
  </p:cSld>
</p:sld>"""
                )
            }
        }
    }

    // -----------------------------------------------------------------------
    // IMPORT REAL FILES (.docx, .xlsx, .pptx, .csv, .txt)
    // -----------------------------------------------------------------------
    fun importDocx(input: InputStream): WordDocumentContent {
        val entries = unzipTextEntries(input)
        val docXml = entries["word/document.xml"] ?: return WordDocumentContent()
        val blocks = mutableListOf<WordBlock>()
        val parser = Xml.newPullParser()
        parser.setInput(docXml.reader())
        var inP = false
        var inT = false
        val paraText = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name.substringAfter(':')) {
                    "p" -> {
                        inP = true
                        paraText.clear()
                    }
                    "t" -> if (inP) inT = true
                }
                XmlPullParser.TEXT -> if (inP && inT) paraText.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name.substringAfter(':')) {
                    "t" -> inT = false
                    "p" -> {
                        inP = false
                        val t = paraText.toString().trim()
                        if (t.isNotEmpty()) {
                            blocks.add(
                                WordBlock(
                                    type = if (blocks.isEmpty()) WordBlockType.H1 else WordBlockType.BODY,
                                    text = t,
                                    isBold = blocks.isEmpty(),
                                    fontSizeSp = if (blocks.isEmpty()) 22 else 15,
                                )
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }
        return WordDocumentContent(if (blocks.isEmpty()) listOf(WordBlock()) else blocks)
    }

    fun importXlsx(input: InputStream): ExcelWorkbookContent {
        val entries = unzipTextEntries(input)
        val sharedStrings = parseSharedStrings(entries["xl/sharedStrings.xml"])
        val sheetEntry = entries.entries.firstOrNull { it.key.startsWith("xl/worksheets/sheet") && it.key.endsWith(".xml") }
            ?: return ExcelWorkbookContent()
        val parser = Xml.newPullParser()
        parser.setInput(sheetEntry.value.reader())
        val cells = linkedMapOf<String, ExcelCell>()
        var currentRef = ""
        var currentType = ""
        var inV = false
        var inF = false
        var inT = false
        val buf = StringBuilder()
        var formula = ""
        var maxR = 19
        var maxC = 7
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name.substringAfter(':')) {
                    "c" -> {
                        currentRef = parser.getAttributeValue(null, "r") ?: ""
                        currentType = parser.getAttributeValue(null, "t") ?: ""
                        formula = ""
                    }
                    "v" -> {
                        inV = true
                        buf.clear()
                    }
                    "f" -> {
                        inF = true
                        buf.clear()
                    }
                    "t" -> {
                        inT = true
                        buf.clear()
                    }
                }
                XmlPullParser.TEXT -> if (inV || inF || inT) buf.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name.substringAfter(':')) {
                    "f" -> {
                        inF = false
                        formula = buf.toString()
                    }
                    "v" -> {
                        inV = false
                        val rawVal = if (currentType == "s") {
                            buf.toString().toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: ""
                        } else buf.toString()
                        if (currentRef.isNotBlank()) {
                            cells[currentRef] = ExcelCell(raw = if (formula.isNotBlank()) "=$formula" else rawVal)
                        }
                    }
                    "t" -> {
                        inT = false
                        if (currentType == "inlineStr" && currentRef.isNotBlank()) {
                            cells[currentRef] = ExcelCell(raw = buf.toString())
                        }
                    }
                }
            }
            event = parser.next()
        }
        cells.keys.forEach { ref ->
            val colLetters = ref.takeWhile { it.isLetter() }.uppercase()
            val rowNum = ref.dropWhile { it.isLetter() }.toIntOrNull() ?: 1
            var colIdx = 0
            colLetters.forEach { colIdx = colIdx * 26 + (it.code - 'A'.code + 1) }
            maxC = maxOf(maxC, colIdx)
            maxR = maxOf(maxR, rowNum)
        }
        return ExcelWorkbookContent(listOf(ExcelSheet("Sheet1", maxR.coerceAtMost(60), maxC.coerceAtMost(20), cells)))
    }

    fun importCsv(input: InputStream): ExcelWorkbookContent {
        val text = input.bufferedReader().readText()
        val cells = linkedMapOf<String, ExcelCell>()
        val lines = text.lines().filter { it.isNotBlank() }
        var maxCols = 8
        lines.forEachIndexed { r, line ->
            val cols = parseCsvLine(line)
            maxCols = maxOf(maxCols, cols.size)
            cols.forEachIndexed { c, value ->
                if (value.isNotBlank()) {
                    cells[cellRef(c, r)] = ExcelCell(raw = value.trim(), isBold = r == 0)
                }
            }
        }
        return ExcelWorkbookContent(
            listOf(ExcelSheet("Sheet1", maxOf(20, lines.size + 4), maxCols.coerceAtMost(20), cells))
        )
    }

    fun importPptx(input: InputStream): PptPresentationContent {
        val entries = unzipTextEntries(input)
        val slideEntries = entries.entries
            .filter { it.key.startsWith("ppt/slides/slide") && it.key.endsWith(".xml") }
            .sortedBy { Regex("\\d+").find(it.key)?.value?.toIntOrNull() ?: 0 }
        if (slideEntries.isEmpty()) return PptPresentationContent()
        val slides = slideEntries.mapIndexed { idx, (_, xml) ->
            val texts = mutableListOf<String>()
            val parser = Xml.newPullParser()
            parser.setInput(xml.reader())
            var inT = false
            val buf = StringBuilder()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> if (parser.name.substringAfter(':') == "t") {
                        inT = true
                        buf.clear()
                    }
                    XmlPullParser.TEXT -> if (inT) buf.append(parser.text)
                    XmlPullParser.END_TAG -> if (parser.name.substringAfter(':') == "t") {
                        inT = false
                        val t = buf.toString().trim()
                        if (t.isNotEmpty()) texts.add(t)
                    }
                }
                event = parser.next()
            }
            PptSlide(
                layout = if (idx == 0) SlideLayout.TITLE else SlideLayout.BULLETS,
                title = texts.firstOrNull() ?: "Slide ${idx + 1}",
                subtitle = if (idx == 0) texts.getOrNull(1).orEmpty() else "",
                body = if (idx == 0) texts.drop(2).joinToString("\n") else texts.drop(1).joinToString("\n"),
            )
        }
        return PptPresentationContent(themeId = "crimson", slides = slides)
    }

    fun importTxt(input: InputStream): WordDocumentContent {
        val lines = input.bufferedReader().readLines()
        val blocks = lines.mapIndexedNotNull { idx, line ->
            val t = line.trim()
            if (t.isEmpty()) null else WordBlock(
                type = if (idx == 0) WordBlockType.H1 else WordBlockType.BODY,
                text = t,
                isBold = idx == 0,
                fontSizeSp = if (idx == 0) 22 else 15,
            )
        }
        return WordDocumentContent(if (blocks.isEmpty()) listOf(WordBlock()) else blocks)
    }

    private fun parseSharedStrings(xml: String?): List<String> {
        if (xml == null) return emptyList()
        val out = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(xml.reader())
        var inSi = false
        var inT = false
        val buf = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name.substringAfter(':')) {
                    "si" -> {
                        inSi = true
                        buf.clear()
                    }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) buf.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name.substringAfter(':')) {
                    "t" -> inT = false
                    "si" -> {
                        inSi = false
                        out.add(buf.toString())
                    }
                }
            }
            event = parser.next()
        }
        return out
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        result.add(cur.toString())
        return result
    }

    private fun unzipTextEntries(input: InputStream): Map<String, String> {
        val map = mutableMapOf<String, String>()
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            val buffer = ByteArray(4096)
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".xml")) {
                    val baos = ByteArrayOutputStream()
                    var len: Int
                    while (zis.read(buffer).also { len = it } > 0) {
                        baos.write(buffer, 0, len)
                    }
                    map[entry.name] = baos.toString("UTF-8")
                }
                entry = zis.nextEntry
            }
        }
        return map
    }
}
