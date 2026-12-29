package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.A1ExcelGreen
import com.example.ui.theme.A1ExcelGreenSoft
import com.example.ui.theme.A1PptOrange
import com.example.ui.theme.A1PptOrangeSoft
import com.example.ui.theme.A1WordBlue
import com.example.ui.theme.A1WordBlueSoft
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DocType(
    val displayName: String,
    val badge: String,
    val extension: String,
    val mimeType: String,
    val accent: Color,
    val softTint: Color,
    @param:DrawableRes val logoRes: Int,
) {
    WORD(
        displayName = "Word",
        badge = "DOC",
        extension = "docx",
        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        accent = A1WordBlue,
        softTint = A1WordBlueSoft,
        logoRes = R.drawable.img_logo_word,
    ),
    EXCEL(
        displayName = "Excel",
        badge = "XLS",
        extension = "xlsx",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        accent = A1ExcelGreen,
        softTint = A1ExcelGreenSoft,
        logoRes = R.drawable.img_logo_excel,
    ),
    PPT(
        displayName = "PowerPoint",
        badge = "PPT",
        extension = "pptx",
        mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        accent = A1PptOrange,
        softTint = A1PptOrangeSoft,
        logoRes = R.drawable.img_logo_ppt,
    );

    companion object {
        fun fromString(value: String): DocType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: WORD
    }
}

// ---------------------------------------------------------------------------
// WORD MODELS
// ---------------------------------------------------------------------------

enum class WordBlockType(val label: String) {
    H1("Title"),
    H2("Heading"),
    BODY("Body"),
    BULLET("Bullet"),
    NUMBERED("Number"),
    QUOTE("Quote");

    companion object {
        fun fromString(v: String): WordBlockType =
            entries.firstOrNull { it.name == v } ?: BODY
    }
}

enum class TextAlignMode {
    LEFT, CENTER, RIGHT;

    companion object {
        fun fromString(v: String): TextAlignMode =
            entries.firstOrNull { it.name == v } ?: LEFT
    }
}

data class WordBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: WordBlockType = WordBlockType.BODY,
    val text: String = "",
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val align: TextAlignMode = TextAlignMode.LEFT,
    val fontSizeSp: Int = 15,
    val colorHex: String = "#14161D",
)

data class WordDocumentContent(
    val blocks: List<WordBlock> = listOf(WordBlock(type = WordBlockType.H1), WordBlock()),
) {
    fun wordCount(): Int = blocks.sumOf { block ->
        block.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun charCount(): Int = blocks.sumOf { it.text.length }

    fun summary(): String {
        val wc = wordCount()
        return if (wc == 1) "1 word" else "$wc words"
    }

    fun toJson(): String {
        val root = JSONObject()
        val arr = JSONArray()
        blocks.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("type", b.type.name)
                    put("text", b.text)
                    put("isBold", b.isBold)
                    put("isItalic", b.isItalic)
                    put("isUnderline", b.isUnderline)
                    put("align", b.align.name)
                    put("fontSizeSp", b.fontSizeSp)
                    put("colorHex", b.colorHex)
                }
            )
        }
        root.put("blocks", arr)
        return root.toString()
    }

    companion object {
        fun fromJson(json: String): WordDocumentContent = runCatching {
            val root = JSONObject(json)
            val arr = root.optJSONArray("blocks") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        WordBlock(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            type = WordBlockType.fromString(o.optString("type", "BODY")),
                            text = o.optString("text", ""),
                            isBold = o.optBoolean("isBold", false),
                            isItalic = o.optBoolean("isItalic", false),
                            isUnderline = o.optBoolean("isUnderline", false),
                            align = TextAlignMode.fromString(o.optString("align", "LEFT")),
                            fontSizeSp = o.optInt("fontSizeSp", 15).coerceIn(11, 34),
                            colorHex = o.optString("colorHex", "#14161D"),
                        )
                    )
                }
            }
            WordDocumentContent(if (list.isEmpty()) listOf(WordBlock()) else list)
        }.getOrDefault(WordDocumentContent())
    }
}

// ---------------------------------------------------------------------------
// EXCEL MODELS
// ---------------------------------------------------------------------------

enum class CellNumberFormat(val label: String) {
    GENERAL("General"),
    CURRENCY_INR("₹ INR"),
    CURRENCY_USD("$ USD"),
    PERCENT("% Pct");

    companion object {
        fun fromString(v: String): CellNumberFormat =
            entries.firstOrNull { it.name == v } ?: GENERAL
    }
}

data class ExcelCell(
    val raw: String = "",
    val isBold: Boolean = false,
    val align: TextAlignMode = TextAlignMode.LEFT,
    val format: CellNumberFormat = CellNumberFormat.GENERAL,
    val bgColorHex: String = "",
)

data class ExcelSheet(
    val name: String = "Sheet1",
    val rowCount: Int = 20,
    val colCount: Int = 8,
    val cells: Map<String, ExcelCell> = emptyMap(),
)

data class ExcelWorkbookContent(
    val sheets: List<ExcelSheet> = listOf(ExcelSheet()),
) {
    fun summary(): String {
        val sc = sheets.size
        val filled = sheets.sumOf { s -> s.cells.values.count { it.raw.isNotBlank() } }
        val sheetLabel = if (sc == 1) "1 sheet" else "$sc sheets"
        return "$sheetLabel · $filled cells"
    }

    fun toJson(): String {
        val root = JSONObject()
        val arr = JSONArray()
        sheets.forEach { sheet ->
            val cellsObj = JSONObject()
            sheet.cells.forEach { (ref, cell) ->
                if (cell.raw.isNotEmpty() || cell.isBold || cell.bgColorHex.isNotEmpty() || cell.format != CellNumberFormat.GENERAL) {
                    cellsObj.put(
                        ref,
                        JSONObject().apply {
                            put("raw", cell.raw)
                            put("isBold", cell.isBold)
                            put("align", cell.align.name)
                            put("format", cell.format.name)
                            put("bgColorHex", cell.bgColorHex)
                        }
                    )
                }
            }
            arr.put(
                JSONObject().apply {
                    put("name", sheet.name)
                    put("rowCount", sheet.rowCount)
                    put("colCount", sheet.colCount)
                    put("cells", cellsObj)
                }
            )
        }
        root.put("sheets", arr)
        return root.toString()
    }

    companion object {
        fun fromJson(json: String): ExcelWorkbookContent = runCatching {
            val root = JSONObject(json)
            val arr = root.optJSONArray("sheets") ?: JSONArray()
            val sheets = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cellsObj = o.optJSONObject("cells") ?: JSONObject()
                    val cellMap = mutableMapOf<String, ExcelCell>()
                    val keys = cellsObj.keys()
                    while (keys.hasNext()) {
                        val ref = keys.next()
                        val co = cellsObj.getJSONObject(ref)
                        cellMap[ref] = ExcelCell(
                            raw = co.optString("raw", ""),
                            isBold = co.optBoolean("isBold", false),
                            align = TextAlignMode.fromString(co.optString("align", "LEFT")),
                            format = CellNumberFormat.fromString(co.optString("format", "GENERAL")),
                            bgColorHex = co.optString("bgColorHex", ""),
                        )
                    }
                    add(
                        ExcelSheet(
                            name = o.optString("name", "Sheet${i + 1}"),
                            rowCount = o.optInt("rowCount", 20).coerceIn(5, 100),
                            colCount = o.optInt("colCount", 8).coerceIn(3, 26),
                            cells = cellMap,
                        )
                    )
                }
            }
            ExcelWorkbookContent(if (sheets.isEmpty()) listOf(ExcelSheet()) else sheets)
        }.getOrDefault(ExcelWorkbookContent())
    }
}

fun colIndexToLetter(index: Int): String {
    var n = index
    val sb = StringBuilder()
    while (n >= 0) {
        sb.insert(0, ('A'.code + (n % 26)).toChar())
        n = n / 26 - 1
    }
    return sb.toString()
}

fun cellRef(colIndex: Int, rowIndex: Int): String = "${colIndexToLetter(colIndex)}${rowIndex + 1}"

// ---------------------------------------------------------------------------
// POWERPOINT MODELS
// ---------------------------------------------------------------------------

enum class SlideLayout(val label: String) {
    TITLE("Title Slide"),
    BULLETS("Bullets"),
    TWO_COLUMN("Two Column"),
    STAT("Key Metric"),
    QUOTE("Quote");

    companion object {
        fun fromString(v: String): SlideLayout =
            entries.firstOrNull { it.name == v } ?: BULLETS
    }
}

data class PptThemePalette(
    val id: String,
    val name: String,
    val bgHex: String,
    val surfaceHex: String,
    val accentHex: String,
    val titleHex: String,
    val bodyHex: String,
) {
    companion object {
        val ALL = listOf(
            PptThemePalette("crimson", "A1 Crimson", "#FFFFFF", "#FDF2F2", "#D91E18", "#18181B", "#4B5563"),
            PptThemePalette("orange", "Sunset Pro", "#FFFDFB", "#FFF0EB", "#D84A1B", "#1F1410", "#5C4033"),
            PptThemePalette("navy", "Executive Navy", "#0F1E3A", "#192D52", "#4F94FF", "#FFFFFF", "#CBD5E1"),
            PptThemePalette("emerald", "Growth Green", "#F7FCF9", "#E6F5EC", "#147D44", "#0C2919", "#355C45"),
            PptThemePalette("midnight", "Midnight", "#111318", "#1E222B", "#FF6B5B", "#F8FAFC", "#B6C0D1"),
            PptThemePalette("paper", "Warm Paper", "#FAF7F2", "#F0EAE0", "#B45309", "#1C1917", "#57534E"),
        )

        fun byId(id: String): PptThemePalette = ALL.firstOrNull { it.id == id } ?: ALL.first()
    }
}

data class PptSlide(
    val id: String = UUID.randomUUID().toString(),
    val layout: SlideLayout = SlideLayout.BULLETS,
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val rightBody: String = "",
    val notes: String = "",
)

data class PptPresentationContent(
    val themeId: String = "crimson",
    val slides: List<PptSlide> = listOf(
        PptSlide(layout = SlideLayout.TITLE, title = "Presentation Title", subtitle = "Subtitle or presenter name")
    ),
) {
    fun summary(): String {
        val sc = slides.size
        return if (sc == 1) "1 slide" else "$sc slides"
    }

    fun toJson(): String {
        val root = JSONObject()
        root.put("themeId", themeId)
        val arr = JSONArray()
        slides.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("layout", s.layout.name)
                    put("title", s.title)
                    put("subtitle", s.subtitle)
                    put("body", s.body)
                    put("rightBody", s.rightBody)
                    put("notes", s.notes)
                }
            )
        }
        root.put("slides", arr)
        return root.toString()
    }

    companion object {
        fun fromJson(json: String): PptPresentationContent = runCatching {
            val root = JSONObject(json)
            val themeId = root.optString("themeId", "crimson")
            val arr = root.optJSONArray("slides") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        PptSlide(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            layout = SlideLayout.fromString(o.optString("layout", "BULLETS")),
                            title = o.optString("title", ""),
                            subtitle = o.optString("subtitle", ""),
                            body = o.optString("body", ""),
                            rightBody = o.optString("rightBody", ""),
                            notes = o.optString("notes", ""),
                        )
                    )
                }
            }
            PptPresentationContent(
                themeId = themeId,
                slides = if (list.isEmpty()) listOf(PptSlide(layout = SlideLayout.TITLE, title = "Slide 1")) else list,
            )
        }.getOrDefault(PptPresentationContent())
    }
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF14161D)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
