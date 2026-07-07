package com.example.minuvault

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class ImportUiState {
    data object Idle : ImportUiState()
    data object Importing : ImportUiState()
    data class Done(val result: ImportResult) : ImportUiState()
}

private const val SEARCH_DEBOUNCE_MS = 250L
private const val FLOW_STOP_TIMEOUT_MS = 5000L

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** Selected category chip; null = All. */
    private val _categoryFilter = MutableStateFlow<String?>(null)
    val categoryFilter: StateFlow<String?> = _categoryFilter.asStateFlow()

    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    /** Categories present in the ledger, for the filter chip row. */
    val categories: StateFlow<List<String>> = TransactionRepository.getAllFlow()
        .map { list -> list.map { it.category }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(FLOW_STOP_TIMEOUT_MS), emptyList())

    @OptIn(FlowPreview::class)
    val transactions: StateFlow<List<Transaction>> =
        combine(
            TransactionRepository.getAllFlow(),
            _searchQuery.debounce(SEARCH_DEBOUNCE_MS),
            _categoryFilter,
        ) { all, query, category ->
            val matches = if (query.isBlank()) all else TransactionRepository.search(query)
            if (category == null) matches else matches.filter { it.category == category }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(FLOW_STOP_TIMEOUT_MS), emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategoryFilterChange(category: String?) {
        _categoryFilter.value = category
    }

    fun importStatement(uri: Uri) {
        if (_importState.value is ImportUiState.Importing) return
        _importState.value = ImportUiState.Importing
        viewModelScope.launch {
            val result = StatementImporter.import(getApplication(), uri)
            _importState.value = ImportUiState.Done(result)
        }
    }

    fun dismissImportResult() {
        _importState.value = ImportUiState.Idle
    }
}
