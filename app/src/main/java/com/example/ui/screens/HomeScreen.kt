package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DocType
import com.example.data.DocumentEntity
import com.example.data.TemplateId
import com.example.ui.DocFilter
import com.example.ui.HomeUiState
import com.example.ui.components.A1LogoImage
import com.example.ui.components.A1WordmarkHeader
import com.example.ui.components.DocTypeBadgeChip
import com.example.ui.components.RenameDocumentDialog
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.A1Crimson

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onCreateTemplate: (TemplateId) -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    onImportFile: () -> Unit,
    onFilterChange: (DocFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleStar: (DocumentEntity) -> Unit,
    onRename: (DocumentEntity, String) -> Unit,
    onDuplicate: (DocumentEntity) -> Unit,
    onDelete: (DocumentEntity) -> Unit,
    onShare: (DocumentEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSearch by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DocumentEntity?>(null) }

    renameTarget?.let { target ->
        RenameDocumentDialog(
            initialTitle = target.title,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                onRename(target, newName)
                renameTarget = null
            },
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    A1WordmarkHeader()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                showSearch = !showSearch
                                if (!showSearch) onSearchChange("")
                            },
                            modifier = Modifier.testTag("home_search_toggle"),
                        ) {
                            Icon(
                                if (showSearch) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search documents",
                            )
                        }
                        IconButton(
                            onClick = onImportFile,
                            modifier = Modifier.testTag("home_import_button"),
                        ) {
                            Icon(
                                Icons.Default.FileOpen,
                                contentDescription = "Import document from device",
                                tint = A1Crimson,
                            )
                        }
                    }
                }
            }

            // Expandable Search Field
            item {
                AnimatedVisibility(visible = showSearch) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search Word, Excel, PowerPoint…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
                    )
                }
            }

            // Editorial Suite Hero Banner
            item {
                SuiteHeroBanner(
                    totalDocs = uiState.documents.size,
                    onImportFile = onImportFile,
                )
            }

            // Quick Launch Trio: A1 DOC | A1 XLS | A1 PPT
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ModuleQuickTile(
                        type = DocType.WORD,
                        subtitle = "Docs",
                        count = uiState.documents.count { it.docType == DocType.WORD },
                        onClick = { onCreateTemplate(TemplateId.WORD_BLANK) },
                        modifier = Modifier.weight(1f).testTag("create_word_tile"),
                    )
                    ModuleQuickTile(
                        type = DocType.EXCEL,
                        subtitle = "Sheets",
                        count = uiState.documents.count { it.docType == DocType.EXCEL },
                        onClick = { onCreateTemplate(TemplateId.EXCEL_BLANK) },
                        modifier = Modifier.weight(1f).testTag("create_excel_tile"),
                    )
                    ModuleQuickTile(
                        type = DocType.PPT,
                        subtitle = "Slides",
                        count = uiState.documents.count { it.docType == DocType.PPT },
                        onClick = { onCreateTemplate(TemplateId.PPT_BLANK) },
                        modifier = Modifier.weight(1f).testTag("create_ppt_tile"),
                    )
                }
            }

            // Recent Header & Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Recent Files",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "${uiState.filteredDocuments.size} files",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DocFilter.entries.forEach { filter ->
                            val selected = uiState.activeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterChange(filter) },
                                label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when (filter) {
                                        DocFilter.WORD -> DocType.WORD.accent.copy(alpha = 0.14f)
                                        DocFilter.EXCEL -> DocType.EXCEL.accent.copy(alpha = 0.14f)
                                        DocFilter.PPT -> DocType.PPT.accent.copy(alpha = 0.14f)
                                        else -> A1Crimson.copy(alpha = 0.12f)
                                    },
                                    selectedLabelColor = when (filter) {
                                        DocFilter.WORD -> DocType.WORD.accent
                                        DocFilter.EXCEL -> DocType.EXCEL.accent
                                        DocFilter.PPT -> DocType.PPT.accent
                                        else -> A1Crimson
                                    },
                                ),
                                modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Empty State or Document Cards
            if (uiState.filteredDocuments.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp),
                            )
                            Text("No matching documents", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap DOC, XLS, PPT above to create a new file or import from your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(uiState.filteredDocuments, key = { it.id }) { doc ->
                    DocumentRowCard(
                        doc = doc,
                        onOpen = { onOpenDocument(doc) },
                        onToggleStar = { onToggleStar(doc) },
                        onRename = { renameTarget = doc },
                        onDuplicate = { onDuplicate(doc) },
                        onDelete = { onDelete(doc) },
                        onShareOffice = { onShare(doc, false) },
                        onSharePdf = { onShare(doc, true) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SuiteHeroBanner(
    totalDocs: Int,
    onImportFile: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_suite_hero) else null
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_suite_hero,
                contentDescription = "A1 Pro Office Suite illustration",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft left-side scrim for crisp text legibility regardless of light/dark mode
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.94f),
                                Color.White.copy(alpha = 0.72f),
                                Color.Transparent,
                            )
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = A1Crimson.copy(alpha = 0.1f),
                ) {
                    Text(
                        text = "A1 PRO OFFICE SUITE",
                        style = MaterialTheme.typography.labelSmall,
                        color = A1Crimson,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Create. Edit. Export.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFF14161D),
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "$totalDocs local files · Offline & PDF ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF14161D),
                    modifier = Modifier.clickable(onClick = onImportFile),
                ) {
                    Text(
                        text = "Open file from phone",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleQuickTile(
    type: DocType,
    subtitle: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, type.accent.copy(alpha = 0.22f)),
        tonalElevation = 1.dp,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            A1LogoImage(
                resId = type.logoRes,
                contentDescription = "Create new ${type.displayName}",
                size = 52.dp,
                cornerRadius = 13.dp,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (count == 0) "New $subtitle" else "$count saved",
                    style = MaterialTheme.typography.labelSmall,
                    color = type.accent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DocumentRowCard(
    doc: DocumentEntity,
    onOpen: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onShareOffice: () -> Unit,
    onSharePdf: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("doc_card_${doc.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            A1LogoImage(
                resId = doc.docType.logoRes,
                contentDescription = "${doc.docType.displayName} file",
                size = 46.dp,
                cornerRadius = 11.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DocTypeBadgeChip(doc.docType)
                    Text(
                        text = buildString {
                            if (doc.summary.isNotBlank()) append("${doc.summary} · ")
                            append(formatFileSize(doc.sizeBytes))
                            append(" · ")
                            append(formatRelativeTime(doc.updatedAt))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (doc.isStarred) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Toggle favorite",
                        tint = if (doc.isStarred) Color(0xFFE5A000) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Document options",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Share .${doc.docType.extension}") },
                            leadingIcon = { Icon(Icons.Default.Share, null) },
                            onClick = { menuExpanded = false; onShareOffice() },
                        )
                        DropdownMenuItem(
                            text = { Text("Export & Share PDF") },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, null, tint = A1Crimson) },
                            onClick = { menuExpanded = false; onSharePdf() },
                        )
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null) },
                            onClick = { menuExpanded = false; onRename() },
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                            onClick = { menuExpanded = false; onDuplicate() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}
