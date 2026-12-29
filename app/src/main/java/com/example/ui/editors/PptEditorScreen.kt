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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DocumentEntity
import com.example.data.DocumentRepository
import com.example.data.PptPresentationContent
import com.example.data.PptSlide
import com.example.data.PptThemePalette
import com.example.data.SlideLayout
import com.example.data.parseHexColor
import com.example.ui.components.A1LogoImage
import com.example.ui.theme.A1PptOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PptEditorScreen(
    docId: String,
    repository: DocumentRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var entity by remember { mutableStateOf<DocumentEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var deck by remember { mutableStateOf(PptPresentationContent()) }
    var activeSlideIdx by remember { mutableIntStateOf(0) }
    var isPresenting by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    val palette = PptThemePalette.byId(deck.themeId)
    val slide = deck.slides.getOrNull(activeSlideIdx) ?: deck.slides.first()

    fun updateActiveSlide(transform: (PptSlide) -> PptSlide) {
        val list = deck.slides.toMutableList()
        if (activeSlideIdx !in list.indices) return
        list[activeSlideIdx] = transform(list[activeSlideIdx])
        deck = deck.copy(slides = list)
    }

    fun saveNow() {
        val e = entity ?: return
        scope.launch { repository.savePpt(e.id, title, deck) }
    }

    LaunchedEffect(docId) {
        val doc = repository.getDocument(docId)
        if (doc != null) {
            entity = doc
            title = doc.title
            deck = repository.loadPpt(doc)
        }
        loaded = true
    }

    LaunchedEffect(title, deck, loaded) {
        if (!loaded || entity == null) return@LaunchedEffect
        delay(600)
        repository.savePpt(entity!!.id, title, deck)
    }

    val savePptxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.presentationml.presentation")
    ) { uri ->
        val e = entity ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                repository.savePpt(e.id, title, deck)
                val ok = repository.exportToSafUri(e.copy(title = title), uri, asPdf = false)
                snackbarHostState.showSnackbar(if (ok) "Exported .pptx successfully" else "Export failed")
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val e = entity ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                repository.savePpt(e.id, title, deck)
                val ok = repository.exportToSafUri(e.copy(title = title), uri, asPdf = true)
                snackbarHostState.showSnackbar(if (ok) "Exported PDF slides successfully" else "Export failed")
            }
        }
    }

    if (isPresenting) {
        SlideshowOverlay(
            deck = deck,
            initialIndex = activeSlideIdx,
            onDismiss = { isPresenting = false },
        )
        return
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
                    IconButton(onClick = { saveNow(); onBack() }, modifier = Modifier.testTag("ppt_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        A1LogoImage(R.drawable.img_logo_ppt, "A1 PPT", size = 28.dp, cornerRadius = 7.dp)
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(A1PptOrange),
                            modifier = Modifier.weight(1f).testTag("ppt_title_input"),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { isPresenting = true },
                        modifier = Modifier.testTag("ppt_present_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Start slideshow", tint = A1PptOrange)
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Share as PPTX") },
                                leadingIcon = { Icon(Icons.Default.Share, null) },
                                onClick = {
                                    showMenu = false
                                    entity?.let { e ->
                                        scope.launch {
                                            repository.savePpt(e.id, title, deck)
                                            val f = repository.exportToCache(e.copy(title = title), asPdf = false)
                                            context.startActivity(
                                                android.content.Intent.createChooser(
                                                    repository.buildShareIntent(f, e.docType.mimeType, title),
                                                    "Share PPTX",
                                                )
                                            )
                                        }
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Save .pptx to Device") },
                                leadingIcon = { Icon(Icons.Default.Download, null) },
                                onClick = {
                                    showMenu = false
                                    savePptxLauncher.launch("${title.ifBlank { "Presentation" }}.pptx")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export Slides PDF") },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, null, tint = Color(0xFFD91E18)) },
                                onClick = {
                                    showMenu = false
                                    savePdfLauncher.launch("${title.ifBlank { "Presentation" }}.pdf")
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            // Slide Filmstrip
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        itemsIndexed(deck.slides, key = { _, s -> s.id }) { idx, s ->
                            val selected = idx == activeSlideIdx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = parseHexColor(palette.bgHex),
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) A1PptOrange else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier
                                    .width(116.dp)
                                    .aspectRatio(16f / 9f)
                                    .clickable { activeSlideIdx = idx },
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    Box(
                                        Modifier
                                            .width(4.dp)
                                            .fillMaxSize()
                                            .align(Alignment.CenterStart)
                                            .background(parseHexColor(palette.accentHex))
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            text = s.title.ifBlank { "Slide ${idx + 1}" },
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = parseHexColor(palette.titleHex),
                                        )
                                        if (s.subtitle.isNotBlank()) {
                                            Text(
                                                text = s.subtitle,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 7.sp,
                                                color = parseHexColor(palette.accentHex),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${idx + 1}",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = parseHexColor(palette.bodyHex),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp),
                                    )
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = A1PptOrange.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, A1PptOrange.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .width(86.dp)
                                    .aspectRatio(16f / 9f)
                                    .clickable {
                                        val newSlide = PptSlide(
                                            layout = SlideLayout.BULLETS,
                                            title = "New Slide ${deck.slides.size + 1}",
                                            body = "Add key point here",
                                        )
                                        deck = deck.copy(slides = deck.slides + newSlide)
                                        activeSlideIdx = deck.slides.lastIndex
                                    }
                                    .testTag("ppt_add_slide_btn"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add slide", tint = A1PptOrange)
                                    Text("Slide", style = MaterialTheme.typography.labelSmall, color = A1PptOrange)
                                }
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
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live 16:9 Slide Canvas
            Surface(
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 4.dp,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            ) {
                SlideCanvasView(
                    slide = slide,
                    palette = palette,
                    slideNumber = activeSlideIdx + 1,
                    totalSlides = deck.slides.size,
                )
            }

            // Slide Action Bar (Duplicate / Reorder / Delete)
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Slide ${activeSlideIdx + 1} of ${deck.slides.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = A1PptOrange,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        enabled = activeSlideIdx > 0,
                        onClick = {
                            val list = deck.slides.toMutableList()
                            val tmp = list[activeSlideIdx]
                            list[activeSlideIdx] = list[activeSlideIdx - 1]
                            list[activeSlideIdx - 1] = tmp
                            deck = deck.copy(slides = list)
                            activeSlideIdx--
                        },
                    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move slide left", modifier = Modifier.size(18.dp)) }
                    IconButton(
                        enabled = activeSlideIdx < deck.slides.lastIndex,
                        onClick = {
                            val list = deck.slides.toMutableList()
                            val tmp = list[activeSlideIdx]
                            list[activeSlideIdx] = list[activeSlideIdx + 1]
                            list[activeSlideIdx + 1] = tmp
                            deck = deck.copy(slides = list)
                            activeSlideIdx++
                        },
                    ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move slide right", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = {
                        val copy = slide.copy(id = java.util.UUID.randomUUID().toString())
                        val list = deck.slides.toMutableList()
                        list.add(activeSlideIdx + 1, copy)
                        deck = deck.copy(slides = list)
                        activeSlideIdx++
                    }) { Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate slide", modifier = Modifier.size(18.dp)) }
                    IconButton(
                        enabled = deck.slides.size > 1,
                        onClick = {
                            val list = deck.slides.toMutableList()
                            list.removeAt(activeSlideIdx)
                            deck = deck.copy(slides = list)
                            activeSlideIdx = activeSlideIdx.coerceAtMost(list.lastIndex)
                        },
                    ) { Icon(Icons.Default.DeleteOutline, contentDescription = "Delete slide", modifier = Modifier.size(18.dp)) }
                }
            }

            // Layout Picker
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SlideLayout.entries.forEach { layout ->
                    FilterChip(
                        selected = slide.layout == layout,
                        onClick = { updateActiveSlide { it.copy(layout = layout) } },
                        label = { Text(layout.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            // Theme Swatches
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Theme", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PptThemePalette.ALL.forEach { t ->
                    val selected = t.id == deck.themeId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = parseHexColor(t.bgHex),
                        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) A1PptOrange else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clickable { deck = deck.copy(themeId = t.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(parseHexColor(t.accentHex)))
                            Text(t.name, fontSize = 11.sp, color = parseHexColor(t.titleHex), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Slide Content Editors
            Column(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = slide.title,
                    onValueChange = { v -> updateActiveSlide { it.copy(title = v) } },
                    label = { Text(if (slide.layout == SlideLayout.STAT) "Big Stat / Headline" else "Slide Title") },
                    singleLine = slide.layout != SlideLayout.QUOTE,
                    modifier = Modifier.fillMaxWidth().testTag("ppt_slide_title_input"),
                )
                OutlinedTextField(
                    value = slide.subtitle,
                    onValueChange = { v -> updateActiveSlide { it.copy(subtitle = v) } },
                    label = { Text(if (slide.layout == SlideLayout.QUOTE) "Author / Attribution" else "Subtitle") },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (slide.layout == SlideLayout.BULLETS || slide.layout == SlideLayout.TWO_COLUMN) {
                    OutlinedTextField(
                        value = slide.body,
                        onValueChange = { v -> updateActiveSlide { it.copy(body = v) } },
                        label = { Text(if (slide.layout == SlideLayout.TWO_COLUMN) "Left Column (one bullet per line)" else "Bullets (one per line)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (slide.layout == SlideLayout.TWO_COLUMN) {
                    OutlinedTextField(
                        value = slide.rightBody,
                        onValueChange = { v -> updateActiveSlide { it.copy(rightBody = v) } },
                        label = { Text("Right Column (one bullet per line)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = slide.notes,
                    onValueChange = { v -> updateActiveSlide { it.copy(notes = v) } },
                    label = { Text("Speaker Notes (private)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SlideCanvasView(
    slide: PptSlide,
    palette: PptThemePalette,
    slideNumber: Int,
    totalSlides: Int,
    modifier: Modifier = Modifier,
) {
    val bg = parseHexColor(palette.bgHex)
    val surface = parseHexColor(palette.surfaceHex)
    val accent = parseHexColor(palette.accentHex)
    val titleColor = parseHexColor(palette.titleHex)
    val bodyColor = parseHexColor(palette.bodyHex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg),
    ) {
        // Left accent stripe
        Box(
            modifier = Modifier
                .width(8.dp)
                .fillMaxSize()
                .align(Alignment.CenterStart)
                .background(accent),
        )
        // Subtle corner card accent
        Box(
            modifier = Modifier
                .size(110.dp)
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(bottomStart = 90.dp))
                .background(surface),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 26.dp, end = 22.dp, top = 20.dp, bottom = 22.dp),
            verticalArrangement = when (slide.layout) {
                SlideLayout.TITLE, SlideLayout.STAT, SlideLayout.QUOTE -> Arrangement.Center
                else -> Arrangement.Top
            },
        ) {
            when (slide.layout) {
                SlideLayout.TITLE -> {
                    Box(Modifier.width(36.dp).height(4.dp).background(accent))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = slide.title.ifBlank { "Presentation Title" },
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                    )
                    if (slide.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = slide.subtitle,
                            fontSize = 13.sp,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                SlideLayout.STAT -> {
                    Text(
                        text = slide.title.ifBlank { "100%" },
                        fontSize = 42.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = slide.subtitle.ifBlank { "Key takeaway metric" },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = bodyColor,
                    )
                }
                SlideLayout.QUOTE -> {
                    Text(
                        text = "“${slide.title.ifBlank { "Inspiring quote goes here." }}”",
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                    )
                    if (slide.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(slide.subtitle, fontSize = 12.sp, color = accent, fontWeight = FontWeight.Bold)
                    }
                }
                SlideLayout.BULLETS -> {
                    Text(
                        text = slide.title.ifBlank { "Slide Heading" },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                    )
                    if (slide.subtitle.isNotBlank()) {
                        Text(slide.subtitle, fontSize = 11.sp, color = accent, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(10.dp))
                    slide.body.split("\n").filter { it.isNotBlank() }.take(5).forEach { line ->
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text("• ", color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(line, color = bodyColor, fontSize = 11.5.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                SlideLayout.TWO_COLUMN -> {
                    Text(
                        text = slide.title.ifBlank { "Comparison" },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(surface)
                                .padding(8.dp),
                        ) {
                            slide.body.split("\n").filter { it.isNotBlank() }.take(5).forEach { line ->
                                Text(line, fontSize = 10.5.sp, lineHeight = 14.sp, color = bodyColor)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(surface)
                                .padding(8.dp),
                        ) {
                            slide.rightBody.split("\n").filter { it.isNotBlank() }.take(5).forEach { line ->
                                Text(line, fontSize = 10.5.sp, lineHeight = 14.sp, color = bodyColor)
                            }
                        }
                    }
                }
            }
        }

        // Slide number badge
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = surface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
        ) {
            Text(
                text = "$slideNumber / $totalSlides",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = bodyColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun SlideshowOverlay(
    deck: PptPresentationContent,
    initialIndex: Int,
    onDismiss: () -> Unit,
) {
    val palette = PptThemePalette.byId(deck.themeId)
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { deck.slides.size })
    val scope = rememberCoroutineScope()

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0E)),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 72.dp),
        ) { page ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                ) {
                    SlideCanvasView(
                        slide = deck.slides[page],
                        palette = palette,
                        slideNumber = page + 1,
                        totalSlides = deck.slides.size,
                    )
                }
            }
        }

        // Top close control
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 40.dp, end = 12.dp)
                .background(Color.White.copy(alpha = 0.14f), CircleShape),
        ) {
            Icon(Icons.Default.Close, contentDescription = "Exit slideshow", tint = Color.White)
        }

        // Bottom controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            IconButton(
                enabled = pagerState.currentPage > 0,
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous slide", tint = Color.White) }
            Text(
                "${pagerState.currentPage + 1} / ${deck.slides.size}",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(
                enabled = pagerState.currentPage < deck.slides.lastIndex,
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
            ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next slide", tint = Color.White) }
        }
    }
}
