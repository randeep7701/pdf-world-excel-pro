package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private val Context.a1PrefsDataStore by preferencesDataStore(name = "a1_pro_prefs")

class DocumentRepository(
    private val context: Context,
    private val dao: DocumentDao,
) {
    private val docsDir: File = File(context.filesDir, "a1_documents").apply { mkdirs() }
    private val exportsDir: File = File(context.cacheDir, "exports").apply { mkdirs() }
    private val themeKey = stringPreferencesKey("theme_mode")

    val allDocuments: Flow<List<DocumentEntity>> = dao.observeAll()

    val themeMode: Flow<ThemeMode> = context.a1PrefsDataStore.data.map { prefs ->
        val raw = prefs[themeKey] ?: ThemeMode.LIGHT.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.LIGHT
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.a1PrefsDataStore.edit { prefs -> prefs[themeKey] = mode.name }
    }

    suspend fun seedInitialDocumentsIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.count() > 0) return@withContext
        val now = System.currentTimeMillis()
        // Seed 3 real starter documents showcasing Word, Excel & PowerPoint
        createFromTemplate(TemplateId.WORD_MEETING, customTitle = "A1 Pro Welcome Notes", updatedAtOffset = 0L)
        createFromTemplate(TemplateId.EXCEL_BUDGET, customTitle = "Monthly Budget 2026", updatedAtOffset = -3_600_000L)
        createFromTemplate(TemplateId.PPT_PITCH, customTitle = "A1 Pro Pitch Deck", updatedAtOffset = -7_200_000L)
        // Ensure timestamps remain ordered nicely
        val _unused = now
    }

    suspend fun createFromTemplate(
        template: TemplateId,
        customTitle: String? = null,
        updatedAtOffset: Long = 0L,
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val title = customTitle ?: TemplateFactory.defaultTitle(template)
        val (json, summary) = when (template.type) {
            DocType.WORD -> {
                val c = TemplateFactory.buildWord(template)
                c.toJson() to c.summary()
            }
            DocType.EXCEL -> {
                val c = TemplateFactory.buildExcel(template)
                c.toJson() to c.summary()
            }
            DocType.PPT -> {
                val c = TemplateFactory.buildPpt(template)
                c.toJson() to c.summary()
            }
        }
        val relPath = "$id.json"
        val file = File(docsDir, relPath)
        file.writeText(json, Charsets.UTF_8)
        val now = System.currentTimeMillis() + updatedAtOffset
        val entity = DocumentEntity(
            id = id,
            title = title,
            type = template.type.name,
            contentPath = relPath,
            sizeBytes = file.length(),
            summary = summary,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsert(entity)
        entity
    }

    suspend fun getDocument(id: String): DocumentEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    suspend fun loadWord(entity: DocumentEntity): WordDocumentContent = withContext(Dispatchers.IO) {
        val file = File(docsDir, entity.contentPath)
        if (!file.exists()) return@withContext WordDocumentContent()
        WordDocumentContent.fromJson(file.readText(Charsets.UTF_8))
    }

    suspend fun saveWord(id: String, title: String, content: WordDocumentContent) = withContext(Dispatchers.IO) {
        val existing = dao.getById(id) ?: return@withContext
        val file = File(docsDir, existing.contentPath)
        val json = content.toJson()
        file.writeText(json, Charsets.UTF_8)
        dao.upsert(
            existing.copy(
                title = title.ifBlank { "Untitled Document" },
                sizeBytes = file.length(),
                summary = content.summary(),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun loadExcel(entity: DocumentEntity): ExcelWorkbookContent = withContext(Dispatchers.IO) {
        val file = File(docsDir, entity.contentPath)
        if (!file.exists()) return@withContext ExcelWorkbookContent()
        ExcelWorkbookContent.fromJson(file.readText(Charsets.UTF_8))
    }

    suspend fun saveExcel(id: String, title: String, content: ExcelWorkbookContent) = withContext(Dispatchers.IO) {
        val existing = dao.getById(id) ?: return@withContext
        val file = File(docsDir, existing.contentPath)
        val json = content.toJson()
        file.writeText(json, Charsets.UTF_8)
        dao.upsert(
            existing.copy(
                title = title.ifBlank { "Untitled Workbook" },
                sizeBytes = file.length(),
                summary = content.summary(),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun loadPpt(entity: DocumentEntity): PptPresentationContent = withContext(Dispatchers.IO) {
        val file = File(docsDir, entity.contentPath)
        if (!file.exists()) return@withContext PptPresentationContent()
        PptPresentationContent.fromJson(file.readText(Charsets.UTF_8))
    }

    suspend fun savePpt(id: String, title: String, content: PptPresentationContent) = withContext(Dispatchers.IO) {
        val existing = dao.getById(id) ?: return@withContext
        val file = File(docsDir, existing.contentPath)
        val json = content.toJson()
        file.writeText(json, Charsets.UTF_8)
        dao.upsert(
            existing.copy(
                title = title.ifBlank { "Untitled Deck" },
                sizeBytes = file.length(),
                summary = content.summary(),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun toggleStar(entity: DocumentEntity) = withContext(Dispatchers.IO) {
        dao.setStarred(entity.id, !entity.isStarred)
    }

    suspend fun renameDocument(id: String, newTitle: String) = withContext(Dispatchers.IO) {
        val clean = newTitle.trim()
        if (clean.isNotEmpty()) dao.rename(id, clean, System.currentTimeMillis())
    }

    suspend fun duplicateDocument(entity: DocumentEntity): DocumentEntity = withContext(Dispatchers.IO) {
        val newId = UUID.randomUUID().toString()
        val src = File(docsDir, entity.contentPath)
        val destRel = "$newId.json"
        val dest = File(docsDir, destRel)
        if (src.exists()) src.copyTo(dest, overwrite = true) else dest.writeText("{}", Charsets.UTF_8)
        val now = System.currentTimeMillis()
        val copy = entity.copy(
            id = newId,
            title = "${entity.title} (Copy)",
            contentPath = destRel,
            sizeBytes = dest.length(),
            isStarred = false,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsert(copy)
        copy
    }

    suspend fun deleteDocument(entity: DocumentEntity) = withContext(Dispatchers.IO) {
        File(docsDir, entity.contentPath).delete()
        dao.deleteById(entity.id)
    }

    suspend fun totalStorageBytes(): Long = withContext(Dispatchers.IO) {
        docsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    // -----------------------------------------------------------------------
    // REAL FILE IMPORT (SAF)
    // -----------------------------------------------------------------------
    suspend fun importFromUri(uri: Uri): DocumentEntity? = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri) ?: "Imported File"
        val ext = displayName.substringAfterLast('.', "").lowercase()
        val title = displayName.substringBeforeLast('.').ifBlank { displayName }
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()

        val docType: DocType
        val json: String
        val summary: String

        context.contentResolver.openInputStream(uri)?.use { stream ->
            when {
                ext == "xlsx" || mime.contains("spreadsheet") -> {
                    docType = DocType.EXCEL
                    val c = OfficeFileCodec.importXlsx(stream)
                    json = c.toJson(); summary = c.summary()
                }
                ext == "csv" || mime.contains("csv") -> {
                    docType = DocType.EXCEL
                    val c = OfficeFileCodec.importCsv(stream)
                    json = c.toJson(); summary = c.summary()
                }
                ext == "pptx" || mime.contains("presentation") -> {
                    docType = DocType.PPT
                    val c = OfficeFileCodec.importPptx(stream)
                    json = c.toJson(); summary = c.summary()
                }
                ext == "docx" || mime.contains("wordprocessing") -> {
                    docType = DocType.WORD
                    val c = OfficeFileCodec.importDocx(stream)
                    json = c.toJson(); summary = c.summary()
                }
                else -> {
                    docType = DocType.WORD
                    val c = OfficeFileCodec.importTxt(stream)
                    json = c.toJson(); summary = c.summary()
                }
            }
        } ?: return@withContext null

        val id = UUID.randomUUID().toString()
        val relPath = "$id.json"
        val file = File(docsDir, relPath)
        file.writeText(json, Charsets.UTF_8)
        val now = System.currentTimeMillis()
        val entity = DocumentEntity(
            id = id,
            title = title,
            type = docType.name,
            contentPath = relPath,
            sizeBytes = file.length(),
            summary = summary,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsert(entity)
        entity
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    // -----------------------------------------------------------------------
    // REAL EXPORT & SHARE
    // -----------------------------------------------------------------------
    suspend fun exportToCache(entity: DocumentEntity, asPdf: Boolean, asCsv: Boolean = false): File =
        withContext(Dispatchers.IO) {
            val safeName = entity.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "A1_Document" }
            val ext = when {
                asPdf -> "pdf"
                asCsv -> "csv"
                else -> entity.docType.extension
            }
            val outFile = File(exportsDir, "$safeName.$ext")
            FileOutputStream(outFile).use { fos ->
                when (entity.docType) {
                    DocType.WORD -> {
                        val content = loadWord(entity)
                        if (asPdf) PdfExporter.exportWordToPdf(entity.title, content, fos)
                        else OfficeFileCodec.exportDocx(content, fos)
                    }
                    DocType.EXCEL -> {
                        val content = loadExcel(entity)
                        when {
                            asPdf -> PdfExporter.exportExcelToPdf(entity.title, content, fos)
                            asCsv -> OfficeFileCodec.exportCsv(content, fos)
                            else -> OfficeFileCodec.exportXlsx(content, fos)
                        }
                    }
                    DocType.PPT -> {
                        val content = loadPpt(entity)
                        if (asPdf) PdfExporter.exportPptToPdf(content, fos)
                        else OfficeFileCodec.exportPptx(content, fos)
                    }
                }
            }
            outFile
        }

    suspend fun exportToSafUri(entity: DocumentEntity, destUri: Uri, asPdf: Boolean, asCsv: Boolean = false): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    when (entity.docType) {
                        DocType.WORD -> {
                            val content = loadWord(entity)
                            if (asPdf) PdfExporter.exportWordToPdf(entity.title, content, out)
                            else OfficeFileCodec.exportDocx(content, out)
                        }
                        DocType.EXCEL -> {
                            val content = loadExcel(entity)
                            when {
                                asPdf -> PdfExporter.exportExcelToPdf(entity.title, content, out)
                                asCsv -> OfficeFileCodec.exportCsv(content, out)
                                else -> OfficeFileCodec.exportXlsx(content, out)
                            }
                        }
                        DocType.PPT -> {
                            val content = loadPpt(entity)
                            if (asPdf) PdfExporter.exportPptToPdf(content, out)
                            else OfficeFileCodec.exportPptx(content, out)
                        }
                    }
                }
                true
            }.getOrDefault(false)
        }

    fun buildShareIntent(file: File, mimeType: String, title: String): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
