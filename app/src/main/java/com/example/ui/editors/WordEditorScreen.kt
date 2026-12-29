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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DocumentEntity
import com.example.data.DocumentRepository
import com.example.data.TextAlignMode
import com.example.data.WordBlock
import com.example.data.WordBlockType
import com.example.data.WordDocumentContent
import com.example.data.parseHexColor
import com.example.ui.components.A1LogoImage
import com.example.ui.theme.A1WordBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val wordSwatches = listOf(
    "#14161D", "#475569", "#1B5EBF", "#D91E18", "#147D44", "#D84A1B"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordEditorScreen(
    docId: String,
    repository: DocumentRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var entity by remember { mutableStateOf<DocumentEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf(WordDocumentContent()) }
    var activeBlockIdx by remember { mutableIntStateOf(0) }
    var isPreviewMode by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showColorBar by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<WordDocumentContent>() }
    val redoStack = remember { mutableStateListOf<WordDocumentContent>() }

    fun saveNow() {
        val current = entity ?: return
        scope.launch {
            repository.saveWord(current.id, title, content)
        }
    }

    fun pushChange(newContent: WordDocumentContent, recordUndo: Boolean = true) {
        if (recordUndo) {
            undoStack.add(content)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        content = newContent
    }

    fun updateActiveBlock(transform: (WordBlock) -> WordBlock) {
        if (activeBlockIdx !in content.blocks.indices) return
        val updated = content.blocks.toMutableList()
        updated[activeBlockIdx] = transform(updated[activeBlockIdx])
        pushChange(content.copy(blocks = updated))
    }

    LaunchedEffect(docId) {
        val doc = repository.getDocument(docId)
        if (doc != null) {
            entity = doc
            title = doc.title
            content = repository.loadWord(doc)
        }
        loaded = true
    }

    // Auto-save debounce
    LaunchedEffect(title, content, loaded) {
        if (!loaded || entity == null) return@LaunchedEffect
        delay(600)
        repository.saveWord(entity!!.id, title, content)
    }

    val saveDocxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    ) { uri ->
        val e = entity ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                repository.saveWord(e.id, title, content)
                val ok = repository.exportToSafUri(e.copy(title = title), uri, asPdf = false)
                snackbarHostState.showSnackbar(if (ok) "Exported .docx successfully" else "Export failed")
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val e = entity ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                repository.saveWord(e.id, title, content)
                val ok = repository.exportToSafUri(e.copy(title = title), uri, asPdf = true)
                snackbarHostState.showSnackbar(if (ok) "Exported PDF successfully" else "Export failed")
            }
        }
    }

    BackHandler {
        saveNow()
        onBack()
    }

    val activeBlock = content.blocks.getOrNull(activeBlockIdx) ?: content.blocks.firstOrNull()

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { saveNow(); onBack() },
                        modifier = Modifier.testTag("word_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        A1LogoImage(
                            resId = R.drawable.img_logo_word,
                            contentDescription = "A1 DOC",
                            size = 28.dp,
                            cornerRadius = 7.dp,
                        )
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(A1WordBlue),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("word_title_input"),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(content)
                                content = undoStack.removeAt(undoStack.lastIndex)
                            }
                        },
                        enabled = undoStack.isNotEmpty(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { isPreviewMode = !isPreviewMode },
                        modifier = Modifier.testTag("word_preview_toggle"),
                    ) {
                        Icon(
                            if (isPreviewMode) Icons.Default.Edit else Icons.Default.Visibility,
                            contentDescription = if (isPreviewMode) "Edit mode" else "Preview mode",
                            tint = if (isPreviewMode) A1WordBlue else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Share as DOCX") },
                                leadingIcon = { Icon(Icons.Default.Share, null) },
                                onClick = {
                                    showMenu = false
                                    entity?.let { e ->
                                        scope.launch {
                                            repository.saveWord(e.id, title, content)
                                            val f = repository.exportToCache(e.copy(title = title), asPdf = false)
                                            context.startActivity(
                                                android.content.Intent.createChooser(
                                                    repository.buildShareIntent(f, e.docType.mimeType, title),
                                                    "Share DOCX",
                                                )
                                            )
                                        }
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Save .docx to Device") },
                                leadingIcon = { Icon(Icons.Default.Download, null) },
                                onClick = {
                                    showMenu = false
                                    saveDocxLauncher.launch("${title.ifBlank { "Document" }}.docx")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export to PDF") },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, null, tint = Color(0xFFD91E18)) },
                                onClick = {
                                    showMenu = false
                                    savePdfLauncher.launch("${title.ifBlank { "Document" }}.pdf")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Share PDF") },
                                leadingIcon = { Icon(Icons.Default.Description, null) },
                                onClick = {
                                    showMenu = false
                                    entity?.let { e ->
                                        scope.launch {
                                            repository.saveWord(e.id, title, content)
                                            val f = repository.exportToCache(e.copy(title = title), asPdf = true)
                                            context.startActivity(
                                                android.content.Intent.createChooser(
                                                    repository.buildShareIntent(f, "application/pdf", title),
                                                    "Share PDF",
                                                )
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isPreviewMode) {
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
                        if (showColorBar) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                wordSwatches.forEach { hex ->
                                    val selected = activeBlock?.colorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) A1WordBlue else MaterialTheme.colorScheme.outline,
                                                shape = CircleShape,
                                            )
                                            .clickable {
                                                updateActiveBlock { it.copy(colorHex = hex) }
                                                showColorBar = false
                                            },
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Block style selector
                            IconButton(
                                onClick = { updateActiveBlock { it.copy(isBold = !it.isBold) } },
                                modifier = Modifier.testTag("word_bold_btn"),
                            ) {
                                Icon(
                                    Icons.Default.FormatBold,
                                    contentDescription = "Bold",
                                    tint = if (activeBlock?.isBold == true) A1WordBlue else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(onClick = { updateActiveBlock { it.copy(isItalic = !it.isItalic) } }) {
                                Icon(
                                    Icons.Default.FormatItalic,
                                    contentDescription = "Italic",
                                    tint = if (activeBlock?.isItalic == true) A1WordBlue else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(onClick = { updateActiveBlock { it.copy(isUnderline = !it.isUnderline) } }) {
                                Icon(
                                    Icons.Default.FormatUnderlined,
                                    contentDescription = "Underline",
                                    tint = if (activeBlock?.isUnderline == true) A1WordBlue else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(onClick = { showColorBar = !showColorBar }) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "A",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = parseHexColor(activeBlock?.colorHex ?: "#14161D", MaterialTheme.colorScheme.onSurface),
                                        ),
                                    )
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(top = 18.dp)
                                            .width(16.dp)
                                            .height(3.dp)
                                            .background(parseHexColor(activeBlock?.colorHex ?: "#14161D", A1WordBlue))
                                    )
                                }
                            }
                            IconButton(onClick = {
                                updateActiveBlock {
                                    val next = when (it.fontSizeSp) {
                                        in 0..14 -> 16
                                        in 15..17 -> 20
                                        in 18..22 -> 25
                                        else -> 13
                                    }
                                    it.copy(fontSizeSp = next)
                                }
                            }) {
                                Icon(Icons.Default.FormatSize, contentDescription = "Cycle font size")
                            }
                            IconButton(onClick = {
                                updateActiveBlock {
                                    val next = when (it.align) {
                                        TextAlignMode.LEFT -> TextAlignMode.CENTER
                                        TextAlignMode.CENTER -> TextAlignMode.RIGHT
                                        TextAlignMode.RIGHT -> TextAlignMode.LEFT
                                    }
                                    it.copy(align = next)
                                }
                            }) {
                                Icon(
                                    when (activeBlock?.align) {
                                        TextAlignMode.CENTER -> Icons.Default.FormatAlignCenter
                                        TextAlignMode.RIGHT -> Icons.AutoMirrored.Filled.FormatAlignRight
                                        else -> Icons.AutoMirrored.Filled.FormatAlignLeft
                                    },
                                    contentDescription = "Cycle alignment",
                                )
                            }
                            IconButton(onClick = {
                                updateActiveBlock {
                                    it.copy(type = if (it.type == WordBlockType.BULLET) WordBlockType.BODY else WordBlockType.BULLET)
                                }
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.FormatListBulleted,
                                    contentDescription = "Bullet list",
                                    tint = if (activeBlock?.type == WordBlockType.BULLET) A1WordBlue else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(onClick = {
                                updateActiveBlock {
                                    it.copy(type = if (it.type == WordBlockType.NUMBERED) WordBlockType.BODY else WordBlockType.NUMBERED)
                                }
                            }) {
                                Icon(
                                    Icons.Default.FormatListNumbered,
                                    contentDescription = "Numbered list",
                                    tint = if (activeBlock?.type == WordBlockType.NUMBERED) A1WordBlue else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(onClick = {
                                updateActiveBlock {
                                    it.copy(type = if (it.type == WordBlockType.QUOTE) WordBlockType.BODY else WordBlockType.QUOTE)
                                }
                            }) {
                                Icon(
                                    Icons.Default.FormatQuote,
                                    contentDescription = "Quote block",
                                    tint = if (activeBlock?.type == WordBlockType.QUOTE) A1WordBlue else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        undoStack.add(content)
                                        content = redoStack.removeAt(redoStack.lastIndex)
                                    }
                                },
                                enabled = redoStack.isNotEmpty(),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                            }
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
            // Subtle stats bar + block type strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!isPreviewMode) {
                        WordBlockType.entries.forEach { bt ->
                            FilterChip(
                                selected = activeBlock?.type == bt,
                                onClick = {
                                    updateActiveBlock {
                                        it.copy(
                                            type = bt,
                                            isBold = bt == WordBlockType.H1 || bt == WordBlockType.H2 || it.isBold,
                                            fontSizeSp = when (bt) {
                                                WordBlockType.H1 -> 24
                                                WordBlockType.H2 -> 18
                                                else -> if (it.fontSizeSp > 17) 15 else it.fontSizeSp
                                            },
                                        )
                                    }
                                },
                                label = { Text(bt.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${content.wordCount()} words · ${content.charCount()} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Crisp A4 Paper Canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(content.blocks, key = { _, b -> b.id }) { index, block ->
                            val isSelected = !isPreviewMode && index == activeBlockIdx
                            val numberedPos = remember(content.blocks, index) {
                                var count = 0
                                for (i in index downTo 0) {
                                    if (content.blocks[i].type == WordBlockType.NUMBERED) count++ else break
                                }
                                count.coerceAtLeast(1)
                            }
                            val textAlign = when (block.align) {
                                TextAlignMode.CENTER -> TextAlign.Center
                                TextAlignMode.RIGHT -> TextAlign.End
                                else -> TextAlign.Start
                            }
                            val resolvedColor = if (block.colorHex.equals("#14161D", ignoreCase = true)) {
                                MaterialTheme.colorScheme.onSurface
                            } else parseHexColor(block.colorHex, MaterialTheme.colorScheme.onSurface)

                            val textStyle = TextStyle(
                                fontSize = when (block.type) {
                                    WordBlockType.H1 -> maxOf(block.fontSizeSp, 22).sp
                                    WordBlockType.H2 -> maxOf(block.fontSizeSp, 18).sp
                                    else -> block.fontSizeSp.sp
                                },
                                fontWeight = if (block.isBold || block.type == WordBlockType.H1 || block.type == WordBlockType.H2) {
                                    FontWeight.Bold
                                } else FontWeight.Normal,
                                fontStyle = if (block.isItalic || block.type == WordBlockType.QUOTE) {
                                    FontStyle.Italic
                                } else FontStyle.Normal,
                                textDecoration = if (block.isUnderline) TextDecoration.Underline else TextDecoration.None,
                                textAlign = textAlign,
                                color = resolvedColor,
                                lineHeight = (block.fontSizeSp * 1.48f).sp,
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (block.type == WordBlockType.QUOTE) {
                                            Modifier
                                                .background(A1WordBlue.copy(alpha = 0.06f))
                                                .padding(start = 0.dp)
                                        } else Modifier
                                    )
                                    .then(
                                        if (isSelected) Modifier.border(1.dp, A1WordBlue.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                        else Modifier
                                    )
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (block.type == WordBlockType.QUOTE) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(A1WordBlue)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                } else if (block.type == WordBlockType.BULLET) {
                                    Text(
                                        "•",
                                        style = textStyle.copy(color = A1WordBlue, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                } else if (block.type == WordBlockType.NUMBERED) {
                                    Text(
                                        "$numberedPos.",
                                        style = textStyle.copy(color = A1WordBlue, fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                }

                                if (isPreviewMode) {
                                    Text(
                                        text = block.text.ifEmpty { " " },
                                        style = textStyle,
                                        modifier = Modifier.weight(1f),
                                    )
                                } else {
                                    BasicTextField(
                                        value = block.text,
                                        onValueChange = { newText ->
                                            val updated = content.blocks.toMutableList()
                                            updated[index] = block.copy(text = newText)
                                            pushChange(content.copy(blocks = updated), recordUndo = false)
                                        },
                                        textStyle = textStyle,
                                        cursorBrush = SolidColor(A1WordBlue),
                                        modifier = Modifier
                                            .weight(1f)
                                            .onFocusChanged { if (it.isFocused) activeBlockIdx = index },
                                        decorationBox = { inner ->
                                            Box {
                                                if (block.text.isEmpty()) {
                                                    Text(
                                                        text = when (block.type) {
                                                            WordBlockType.H1 -> "Document title…"
                                                            WordBlockType.H2 -> "Section heading…"
                                                            WordBlockType.QUOTE -> "Add a quote…"
                                                            else -> "Start writing…"
                                                        },
                                                        style = textStyle.copy(
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                        ),
                                                    )
                                                }
                                                inner()
                                            }
                                        },
                                    )
                                    if (isSelected && content.blocks.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val updated = content.blocks.toMutableList()
                                                updated.removeAt(index)
                                                activeBlockIdx = (index - 1).coerceAtLeast(0)
                                                pushChange(content.copy(blocks = updated))
                                            },
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Remove paragraph",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!isPreviewMode) {
                            item {
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = {
                                            val newList = content.blocks + WordBlock(type = WordBlockType.BODY)
                                            pushChange(content.copy(blocks = newList))
                                            activeBlockIdx = newList.lastIndex
                                        },
                                        modifier = Modifier.testTag("word_add_paragraph_btn"),
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Paragraph")
                                    }
                                    TextButton(
                                        onClick = {
                                            val newList = content.blocks + WordBlock(type = WordBlockType.H2, isBold = true, fontSizeSp = 18)
                                            pushChange(content.copy(blocks = newList))
                                            activeBlockIdx = newList.lastIndex
                                        },
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Heading")
                                    }
                                    TextButton(
                                        onClick = {
                                            val newList = content.blocks + WordBlock(type = WordBlockType.BULLET)
                                            pushChange(content.copy(blocks = newList))
                                            activeBlockIdx = newList.lastIndex
                                        },
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Bullet")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
