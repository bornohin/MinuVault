package com.example.minuvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.ImportResult
import com.example.minuvault.ImportUiState
import com.example.minuvault.LedgerViewModel
import com.example.minuvault.ui.components.TransactionItem
import com.example.minuvault.ui.theme.MinuTheme

@Composable
fun LedgerScreen(viewModel: LedgerViewModel, onPickFile: () -> Unit) {
    val c = MinuTheme.palette
    val searchQuery by viewModel.searchQuery.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val importState by viewModel.importState.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Ledger", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
            IconButton(
                onClick = onPickFile,
                modifier = Modifier.background(c.accent.copy(alpha = 0.12f), CircleShape),
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = "Import statement", tint = c.accent)
            }
        }

        ImportStatusBanner(importState) { viewModel.dismissImportResult() }

        TextField(
            value = searchQuery,
            onValueChange = { viewModel.onSearchQueryChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            placeholder = { Text("Search transactions...", color = c.textSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = c.textSecondary) },
            shape = RoundedCornerShape(16.dp),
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

        if (transactions.isEmpty()) {
            EmptyLedgerHint(hasQuery = searchQuery.isNotBlank())
        } else {
            LazyColumn {
                items(transactions, key = { it.id }) { tx ->
                    TransactionItem(tx)
                    HorizontalDivider(color = c.outline)
                }
            }
        }
    }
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
        fontSize = 14.sp,
        modifier = Modifier.padding(vertical = 24.dp),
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
