package com.example.minuvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.BudgetType
import com.example.minuvault.ImportResult
import com.example.minuvault.ImportUiState
import com.example.minuvault.LedgerViewModel
import com.example.minuvault.Transaction
import com.example.minuvault.ui.components.MinuCard
import com.example.minuvault.ui.components.TransactionItem
import com.example.minuvault.ui.theme.MinuTheme
import com.example.minuvault.ui.theme.MinuType
import java.util.Calendar

private const val MONTHS_PER_YEAR = 12
private const val CHIP_ACTIVE_BG_ALPHA = 0.26f
private const val CHIP_ACTIVE_BORDER_ALPHA = 0.55f

@Composable
fun LedgerScreen(viewModel: LedgerViewModel, onPickFile: () -> Unit) {
    val c = MinuTheme.palette
    val searchQuery by viewModel.searchQuery.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val categoryFilter by viewModel.categoryFilter.collectAsState()
    val importState by viewModel.importState.collectAsState()
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchField(
                query = searchQuery,
                onQueryChange = { viewModel.onSearchQueryChange(it) },
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onPickFile,
                modifier = Modifier.background(c.accent.copy(alpha = 0.12f), CircleShape),
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = "Import statement", tint = c.accent)
            }
        }

        ImportStatusBanner(importState) { viewModel.dismissImportResult() }

        if (categories.isNotEmpty()) {
            FilterChipsRow(
                categories = categories,
                selected = categoryFilter,
                onSelect = { viewModel.onCategoryFilterChange(it) },
            )
        }

        if (transactions.isEmpty()) {
            EmptyLedgerHint(hasQuery = searchQuery.isNotBlank() || categoryFilter != null)
        } else {
            MonthGroupedList(
                transactions = transactions,
                expandedId = expandedId,
                onToggle = { id -> expandedId = if (expandedId == id) null else id },
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = MinuTheme.palette
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text("Search merchants…", color = c.textTertiary, fontSize = 13.5.sp) },
        leadingIcon = {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = c.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        },
        shape = CircleShape,
        singleLine = true,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.surface,
            unfocusedContainerColor = c.surface,
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary,
            cursorColor = c.accent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun FilterChipsRow(
    categories: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        FilterChipPill("All", active = selected == null) { onSelect(null) }
        categories.forEach { category ->
            FilterChipPill(category, active = selected == category) {
                onSelect(if (selected == category) null else category)
            }
        }
    }
}

@Composable
private fun FilterChipPill(label: String, active: Boolean, onClick: () -> Unit) {
    val c = MinuTheme.palette
    Text(
        label,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = if (active) c.textPrimary else c.textSecondary,
        modifier = Modifier
            .border(
                1.dp,
                if (active) c.accent.copy(alpha = CHIP_ACTIVE_BORDER_ALPHA) else c.cardBorder,
                CircleShape,
            )
            .background(
                if (active) c.accent.copy(alpha = CHIP_ACTIVE_BG_ALPHA) else c.surface,
                CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun MonthGroupedList(
    transactions: List<Transaction>,
    expandedId: String?,
    onToggle: (String) -> Unit,
) {
    val c = MinuTheme.palette
    val groups = transactions.groupBy { monthKeyOf(it.date) }

    LazyColumn {
        groups.forEach { (key, monthTransactions) ->
            item(key = "header_$key") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        monthDisplayName(key / MONTHS_PER_YEAR, key % MONTHS_PER_YEAR).uppercase(),
                        style = MinuType.sectionLabel,
                        color = c.textTertiary,
                    )
                    val spent = monthTransactions
                        .filter { it.budgetType != BudgetType.Income }
                        .sumOf { it.amount }
                    Text(
                        "$${"%,.0f".format(spent)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textTertiary,
                    )
                }
            }
            item(key = "card_$key") {
                MinuCard(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.dp, vertical = 4.dp,
                    ),
                ) {
                    monthTransactions.forEachIndexed { index, tx ->
                        if (index > 0) HorizontalDivider(color = c.outline)
                        TransactionItem(
                            tx = tx,
                            expanded = expandedId == tx.id,
                            onClick = { onToggle(tx.id) },
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

private fun monthKeyOf(timestamp: Long): Int {
    val calendar = Calendar.getInstance().apply { timeInMillis = timestamp }
    return calendar.get(Calendar.YEAR) * MONTHS_PER_YEAR + calendar.get(Calendar.MONTH)
}

@Composable
private fun EmptyLedgerHint(hasQuery: Boolean) {
    val c = MinuTheme.palette
    Text(
        if (hasQuery) {
            "No transactions match your search."
        } else {
            "No transactions yet. Tap the import button to add a PDF or CSV statement."
        },
        color = c.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
private fun ImportStatusBanner(state: ImportUiState, onDismiss: () -> Unit) {
    val c = MinuTheme.palette
    AnimatedVisibility(
        visible = state !is ImportUiState.Idle,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = c.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (state) {
                    is ImportUiState.Importing -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = c.accent,
                            strokeWidth = 2.dp,
                        )
                        Text(
                            "Reading statement privately on-device… scanned PDFs can take a bit longer.",
                            color = c.textPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    is ImportUiState.Done -> ImportResultRow(state.result, onDismiss)
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun RowScope.ImportResultRow(result: ImportResult, onDismiss: () -> Unit) {
    val c = MinuTheme.palette
    when (result) {
        is ImportResult.Success -> {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = c.positive,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${result.inserted} transactions added" +
                        if (result.duplicates > 0) " · ${result.duplicates} duplicates skipped" else "",
                    color = c.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Statement file securely shredded.", color = c.textSecondary, fontSize = 12.sp)
            }
        }
        is ImportResult.Failure -> {
            Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = c.negative,
                modifier = Modifier.size(20.dp),
            )
            Text(result.message, color = c.negative, fontSize = 13.sp, modifier = Modifier.weight(1f))
        }
    }
    TextButton(onClick = onDismiss) { Text("OK", color = c.accent, fontSize = 12.sp) }
}
