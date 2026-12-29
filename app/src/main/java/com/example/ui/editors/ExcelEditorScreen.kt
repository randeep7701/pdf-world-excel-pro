package com.example.ui.editors

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CellNumberFormat
import com.example.data.DocumentEntity
import com.example.data.DocumentRepository
import com.example.data.ExcelCell
import com.example.data.ExcelSheet
import com.example.data.ExcelWorkbookContent
import com.example.data.FormulaEngine
import com.example.data.TextAlignMode
import com.example.data.cellRef
import com.example.data.colIndexToLetter
import com.example.data.parseHexColor
import com.example.ui.components.A1LogoImage
import com.example.ui.theme.A1ExcelGreen
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExcelEditorScreen(
    docId: String,
    repository: DocumentRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var entity by remember { mutableStateOf<DocumentEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var workbook by remember { mutableStateOf(ExcelWorkbookContent()) }
    var activeSheetIdx by remember { mutableIntStateOf(0) }
    var activeRow by remember { mutableIntStateOf(0) }
    var activeCol by remember { mutableIntStateOf(0) }
    var formulaText by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<ExcelWorkbookContent>() }
    val redoStack = remember { mutableStateListOf<ExcelWorkbookContent>() }

    val activeSheet = workbook.sheets.getOrNull(activeSheetIdx) ?: workbook.sheets.first()
    val activeRef = cellRef(activeCol, activeRow)
    val activeCell = activeSheet.cells[activeRef] ?: ExcelCell()

    fun syncFormulaBar(sheet: ExcelSheet, ref: String) {
        formulaText = sheet.cells[ref]?.raw.orEmpty()
    }

    fun pushWorkbook(updated: ExcelWorkbookContent) {
        undoStack.add(workbook)
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()
        workbook = updated
    }

    fun updateActiveSheet(transform: (ExcelSheet) -> ExcelSheet) {
        val list = workbook.sheets.toMutableList()
        if (activeSheetIdx !in list.indices) return
        list[activeSheetIdx] = transform(list[activeSheetIdx])
        pushWorkbook(workbook.copy(sheets = list))
    }

    fun commitFormula(raw: String) {
        updateActiveSheet { sheet ->
            val newCells = sheet.cells.toMutableMap()
            val cur = newCells[activeRef] ?: ExcelCell()
            if (raw.isEmpty() && !cur.isBold && cur.bgColorHex.isEmpty() && cur.format == CellNumberFormat.GENERAL) {
                newCells.remove(activeRef)
            } else {
                newCells[activeRef] = cur.copy(raw = raw)
            }
            sheet.copy(cells = newCells)
        }
    }

    fun saveNow() {
        val e = entity ?: return
        scope.launch { repository.saveExcel(e.id, title, workbook) }
    }

    LaunchedEffect(docId) {
        val doc = repository.getDocument(docId)
        if (doc != null) {
            entity = doc
            title = doc.title
            val wb = repository.loadExcel(doc)
            workbook = wb
            syncFormulaBar(wb.sheets.first(), "A1")
        }
        loaded = true
    }

    LaunchedEffect(title, workbook, loaded) {
        if (!loaded || entity == null) return@LaunchedEffect
        delay(600)
        repository.saveExcel(entity!!.id, title, workbook)
    }

    val saveXlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        val e = entity ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                repository.saveExcel(e.id, title, workbook)
                val ok = repository.exportToSafUri(e.copy(title = title), uri, asPdf = false)
                snackbarHostState.showSnackbar(if (ok) "Exported .xlsx successfully" else "Export failed")
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val e = entity ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                repository.saveExcel(e.id, title, workbook)
                val ok = repository.exportToSafUri(e.copy(title = title), uri, asPdf = false, asCsv = true)
                snackbarHostState.showSnackbar(if (ok) "Exported .csv successfully" else "Export failed")
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val e = entity ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                repository.saveExcel(e.id, title, workbook)
                val ok = repository.exportToSafUri(e.copy(title = title), uri, asPdf = true)
                snackbarHostState.showSnackbar(if (ok) "Exported PDF successfully" else "Export failed")
            }
        }
    }

    BackHandler {
        saveNow()
        onBack()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = { saveNow(); onBack() }, modifier = Modifier.testTag("excel_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        A1LogoImage(R.drawable.img_logo_excel, "A1 XLS", size = 28.dp, cornerRadius = 7.dp)
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(A1ExcelGreen),
                            modifier = Modifier.weight(1f).testTag("excel_title_input"),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(workbook)
                                workbook = undoStack.removeAt(undoStack.lastIndex)
                                syncFormulaBar(workbook.sheets[activeSheetIdx], activeRef)
                            }
                        },
                        enabled = undoStack.isNotEmpty(),
                    ) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo") }
                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.add(workbook)
                                workbook = redoStack.removeAt(redoStack.lastIndex)
                                syncFormulaBar(workbook.sheets[activeSheetIdx], activeRef)
                            }
                        },
                        enabled = redoStack.isNotEmpty(),
                    ) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo") }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Share as XLSX") },
                                leadingIcon = { Icon(Icons.Default.Share, null) },
                                onClick = {
                                    showMenu = false
                                    entity?.let { e ->
                                        scope.launch {
                                            repository.saveExcel(e.id, title, workbook)
                                            val f = repository.exportToCache(e.copy(title = title), asPdf = false)
                                            context.startActivity(
                                                android.content.Intent.createChooser(
                                                    repository.buildShareIntent(f, e.docType.mimeType, title),
                                                    "Share XLSX",
                                                )
                                            )
                                        }
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Save .xlsx to Device") },
                                leadingIcon = { Icon(Icons.Default.Download, null) },
                                onClick = {
                                    showMenu = false
                                    saveXlsxLauncher.launch("${title.ifBlank { "Workbook" }}.xlsx")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export .csv") },
                                leadingIcon = { Icon(Icons.Default.TableChart, null) },
                                onClick = {
                                    showMenu = false
                                    saveCsvLauncher.launch("${title.ifBlank { "Workbook" }}.csv")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export Table PDF") },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, null, tint = Color(0xFFD91E18)) },
                                onClick = {
                                    showMenu = false
                                    savePdfLauncher.launch("${title.ifBlank { "Workbook" }}.pdf")
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Column {
                    // Formatting + Quick Formula Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = {
                            updateActiveSheet { s ->
                                val map = s.cells.toMutableMap()
                                val c = map[activeRef] ?: ExcelCell()
                                map[activeRef] = c.copy(isBold = !c.isBold)
                                s.copy(cells = map)
                            }
                        }) {
                            Icon(
                                Icons.Default.FormatBold,
                                contentDescription = "Bold cell",
                                tint = if (activeCell.isBold) A1ExcelGreen else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = {
                            updateActiveSheet { s ->
                                val map = s.cells.toMutableMap()
                                val c = map[activeRef] ?: ExcelCell()
                                val next = when (c.format) {
                                    CellNumberFormat.GENERAL -> CellNumberFormat.CURRENCY_INR
                                    CellNumberFormat.CURRENCY_INR -> CellNumberFormat.CURRENCY_USD
                                    CellNumberFormat.CURRENCY_USD -> CellNumberFormat.PERCENT
                                    CellNumberFormat.PERCENT -> CellNumberFormat.GENERAL
                                }
                                map[activeRef] = c.copy(format = next)
                                s.copy(cells = map)
                            }
                        }) {
                            Icon(
                                Icons.Default.CurrencyRupee,
                                contentDescription = "Cycle number format",
                                tint = if (activeCell.format != CellNumberFormat.GENERAL) A1ExcelGreen else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = {
                            updateActiveSheet { s ->
                                val map = s.cells.toMutableMap()
                                val c = map[activeRef] ?: ExcelCell()
                                val next = when (c.align) {
                                    TextAlignMode.LEFT -> TextAlignMode.CENTER
                                    TextAlignMode.CENTER -> TextAlignMode.RIGHT
                                    TextAlignMode.RIGHT -> TextAlignMode.LEFT
                                }
                                map[activeRef] = c.copy(align = next)
                                s.copy(cells = map)
                            }
                        }) {
                            Icon(
                                when (activeCell.align) {
                                    TextAlignMode.CENTER -> Icons.Default.FormatAlignCenter
                                    TextAlignMode.RIGHT -> Icons.AutoMirrored.Filled.FormatAlignRight
                                    else -> Icons.AutoMirrored.Filled.FormatAlignLeft
                                },
                                contentDescription = "Align cell",
                            )
                        }
                        IconButton(onClick = {
                            updateActiveSheet { s ->
                                val map = s.cells.toMutableMap()
                                val c = map[activeRef] ?: ExcelCell()
                                val nextBg = when (c.bgColorHex) {
                                    "" -> "#E8F6EE"
                                    "#E8F6EE" -> "#FFF0EB"
                                    "#FFF0EB" -> "#EAF2FF"
                                    else -> ""
                                }
                                map[activeRef] = c.copy(bgColorHex = nextBg)
                                s.copy(cells = map)
                            }
                        }) {
                            Icon(Icons.Default.FormatColorFill, contentDescription = "Highlight cell")
                        }
                        IconButton(onClick = {
                            formulaText = ""
                            commitFormula("")
                        }) {
                            Icon(Icons.Default.Backspace, contentDescription = "Clear cell")
                        }
                        Spacer(Modifier.width(4.dp))
                        listOf("SUM", "AVG", "MIN", "MAX", "COUNT").forEach { fn ->
                            TextButton(
                                onClick = {
                                    val colL = colIndexToLetter(activeCol)
                                    val suggested = if (activeRow > 0) "=$fn(${colL}1:${colL}$activeRow)" else "=$fn(A1:A5)"
                                    formulaText = suggested
                                    commitFormula(suggested)
                                },
                            ) {
                                Text(fn, color = A1ExcelGreen, fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Sheet Tabs Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        workbook.sheets.forEachIndexed { idx, s ->
                            val selected = idx == activeSheetIdx
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) A1ExcelGreen else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    activeSheetIdx = idx
                                    activeRow = 0
                                    activeCol = 0
                                    syncFormulaBar(s, "A1")
                                },
                            ) {
                                Text(
                                    text = s.name,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                val nextNum = workbook.sheets.size + 1
                                val newSheet = ExcelSheet(name = "Sheet$nextNum", rowCount = 20, colCount = 8)
                                pushWorkbook(workbook.copy(sheets = workbook.sheets + newSheet))
                                activeSheetIdx = workbook.sheets.lastIndex
                                activeRow = 0
                                activeCol = 0
                                formulaText = ""
                            },
                            modifier = Modifier.testTag("excel_add_sheet_btn"),
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp), tint = A1ExcelGreen)
                            Text("Sheet", color = A1ExcelGreen, style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { updateActiveSheet { it.copy(rowCount = (it.rowCount + 5).coerceAtMost(80)) } }) {
                            Text("+5 Rows", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { updateActiveSheet { it.copy(colCount = (it.colCount + 2).coerceAtMost(20)) } }) {
                            Text("+2 Cols", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Formula Bar (fx)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = A1ExcelGreen.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = activeRef,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = A1ExcelGreen,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Text(
                        text = "fx",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = A1ExcelGreen,
                        fontSize = 14.sp,
                    )
                    BasicTextField(
                        value = formulaText,
                        onValueChange = { formulaText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(A1ExcelGreen),
                        modifier = Modifier
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                            .border(0.75.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("excel_formula_input"),
                        decorationBox = { inner ->
                            Box {
                                if (formulaText.isEmpty()) {
                                    Text(
                                        "Value or formula (e.g. =SUM(B2:B5))",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    IconButton(
                        onClick = { commitFormula(formulaText) },
                        modifier = Modifier.testTag("excel_commit_cell_btn"),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Apply cell value", tint = A1ExcelGreen)
                    }
                }
            }

            // 2D Scrollable Spreadsheet Grid
            val hScroll = rememberScrollState()
            val vScroll = rememberScrollState()
            val colWidth = 104.dp
            val rowHeaderW = 42.dp
            val rowHeight = 38.dp
            val gridLine = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
            val headerBg = MaterialTheme.colorScheme.surfaceContainerHigh

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(hScroll),
            ) {
                // Column Headers
                Row(modifier = Modifier.background(headerBg)) {
                    Box(
                        modifier = Modifier
                            .width(rowHeaderW)
                            .height(32.dp)
                            .border(0.5.dp, gridLine),
                    )
                    for (c in 0 until activeSheet.colCount) {
                        val colActive = c == activeCol
                        Box(
                            modifier = Modifier
                                .width(colWidth)
                                .height(32.dp)
                                .background(if (colActive) A1ExcelGreen.copy(alpha = 0.16f) else headerBg)
                                .border(0.5.dp, gridLine),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = colIndexToLetter(c),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (colActive) A1ExcelGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Data Rows
                Column(modifier = Modifier.verticalScroll(vScroll)) {
                    for (r in 0 until activeSheet.rowCount) {
                        val rowActive = r == activeRow
                        Row {
                            // Row header
                            Box(
                                modifier = Modifier
                                    .width(rowHeaderW)
                                    .height(rowHeight)
                                    .background(if (rowActive) A1ExcelGreen.copy(alpha = 0.16f) else headerBg)
                                    .border(0.5.dp, gridLine),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${r + 1}",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (rowActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (rowActive) A1ExcelGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            // Cells
                            for (c in 0 until activeSheet.colCount) {
                                val ref = cellRef(c, r)
                                val cell = activeSheet.cells[ref]
                                val isSelected = r == activeRow && c == activeCol
                                val display = FormulaEngine.evaluateDisplay(activeSheet, ref)
                                val bgColor = when {
                                    cell?.bgColorHex?.isNotBlank() == true -> {
                                        val parsed = parseHexColor(cell.bgColorHex, MaterialTheme.colorScheme.surface)
                                        // Keep tint subtle in dark mode for contrast
                                        parsed.copy(alpha = 0.92f)
                                    }
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val textColor = if (cell?.bgColorHex?.isNotBlank() == true) {
                                    Color(0xFF14161D)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                                val alignment = when (cell?.align) {
                                    TextAlignMode.RIGHT -> Alignment.CenterEnd
                                    TextAlignMode.CENTER -> Alignment.Center
                                    else -> Alignment.CenterStart
                                }

                                Box(
                                    modifier = Modifier
                                        .width(colWidth)
                                        .height(rowHeight)
                                        .background(bgColor)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.5.dp,
                                            color = if (isSelected) A1ExcelGreen else gridLine,
                                        )
                                        .clickable {
                                            if (formulaText != activeCell.raw) {
                                                commitFormula(formulaText)
                                            }
                                            activeRow = r
                                            activeCol = c
                                            syncFormulaBar(activeSheet, ref)
                                        }
                                        .padding(horizontal = 7.dp),
                                    contentAlignment = alignment,
                                ) {
                                    Text(
                                        text = display,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (cell?.isBold == true) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = if (cell?.raw?.startsWith("=") == true || cell?.raw?.toDoubleOrNull() != null) MonoFontFamily else null,
                                        color = if (display.startsWith("#")) Color(0xFFD91E18) else textColor,
                                        textAlign = when (cell?.align) {
                                            TextAlignMode.RIGHT -> TextAlign.End
                                            TextAlignMode.CENTER -> TextAlign.Center
                                            else -> TextAlign.Start
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}
