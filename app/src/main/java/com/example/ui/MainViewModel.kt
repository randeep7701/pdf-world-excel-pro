package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.DocType
import com.example.data.DocumentEntity
import com.example.data.DocumentRepository
import com.example.data.TemplateId
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DocFilter(val label: String) {
    ALL("All"),
    WORD("Word"),
    EXCEL("Excel"),
    PPT("PowerPoint"),
    STARRED("Starred"),
}

data class HomeUiState(
    val documents: List<DocumentEntity> = emptyList(),
    val filteredDocuments: List<DocumentEntity> = emptyList(),
    val activeFilter: DocFilter = DocFilter.ALL,
    val searchQuery: String = "",
    val storageBytes: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val isLoading: Boolean = true,
)

class MainViewModel(
    val repository: DocumentRepository,
) : ViewModel() {

    private val activeFilter = MutableStateFlow(DocFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private val storageBytes = MutableStateFlow(0L)
    private val isLoading = MutableStateFlow(true)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.allDocuments,
        activeFilter,
        searchQuery,
        storageBytes,
        repository.themeMode,
    ) { docs, filter, query, bytes, theme ->
        val filtered = docs.filter { doc ->
            val matchesFilter = when (filter) {
                DocFilter.ALL -> true
                DocFilter.WORD -> doc.docType == DocType.WORD
                DocFilter.EXCEL -> doc.docType == DocType.EXCEL
                DocFilter.PPT -> doc.docType == DocType.PPT
                DocFilter.STARRED -> doc.isStarred
            }
            val matchesQuery = query.isBlank() ||
                doc.title.contains(query, ignoreCase = true) ||
                doc.docType.displayName.contains(query, ignoreCase = true) ||
                doc.docType.badge.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
        HomeUiState(
            documents = docs,
            filteredDocuments = filtered,
            activeFilter = filter,
            searchQuery = query,
            storageBytes = bytes,
            themeMode = theme,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(),
    )

    init {
        viewModelScope.launch {
            repository.seedInitialDocumentsIfEmpty()
            refreshStorage()
            isLoading.value = false
        }
    }

    fun setFilter(filter: DocFilter) {
        activeFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun refreshStorage() {
        viewModelScope.launch { storageBytes.value = repository.totalStorageBytes() }
    }

    fun createFromTemplate(template: TemplateId, onCreated: (DocumentEntity) -> Unit) {
        viewModelScope.launch {
            val doc = repository.createFromTemplate(template)
            refreshStorage()
            onCreated(doc)
        }
    }

    fun toggleStar(doc: DocumentEntity) {
        viewModelScope.launch { repository.toggleStar(doc) }
    }

    fun rename(doc: DocumentEntity, newTitle: String) {
        viewModelScope.launch {
            repository.renameDocument(doc.id, newTitle)
            _messages.tryEmit("Renamed to \"$newTitle\"")
        }
    }

    fun duplicate(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.duplicateDocument(doc)
            refreshStorage()
            _messages.tryEmit("Duplicated \"${doc.title}\"")
        }
    }

    fun delete(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.deleteDocument(doc)
            refreshStorage()
            _messages.tryEmit("Deleted \"${doc.title}\"")
        }
    }

    fun importUri(uri: Uri, onImported: (DocumentEntity) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { repository.importFromUri(uri) }.getOrNull()
            if (result != null) {
                refreshStorage()
                _messages.tryEmit("Imported \"${result.title}\"")
                onImported(result)
            } else {
                _messages.tryEmit("Could not open this file format")
            }
        }
    }

    fun shareDocument(context: Context, doc: DocumentEntity, asPdf: Boolean, asCsv: Boolean = false) {
        viewModelScope.launch {
            runCatching {
                val file = repository.exportToCache(doc, asPdf = asPdf, asCsv = asCsv)
                val mime = when {
                    asPdf -> "application/pdf"
                    asCsv -> "text/csv"
                    else -> doc.docType.mimeType
                }
                val intent = repository.buildShareIntent(file, mime, doc.title)
                context.startActivity(Intent.createChooser(intent, "Share ${doc.title}"))
            }.onFailure {
                _messages.tryEmit("Export failed: ${it.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun saveExportToUri(doc: DocumentEntity, uri: Uri, asPdf: Boolean, asCsv: Boolean = false) {
        viewModelScope.launch {
            val ok = repository.exportToSafUri(doc, uri, asPdf = asPdf, asCsv = asCsv)
            _messages.tryEmit(
                if (ok) "Saved ${if (asPdf) "PDF" else if (asCsv) "CSV" else doc.docType.badge} successfully"
                else "Could not save file"
            )
        }
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    class Factory(private val repository: DocumentRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
