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

    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    @OptIn(FlowPreview::class)
    val transactions: StateFlow<List<Transaction>> =
        combine(
            TransactionRepository.getAllFlow(),
            _searchQuery.debounce(SEARCH_DEBOUNCE_MS),
        ) { all, query ->
            if (query.isBlank()) all else TransactionRepository.search(query)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(FLOW_STOP_TIMEOUT_MS), emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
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
