package com.example.minuvault.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HighlightOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.BudgetType
import com.example.minuvault.Category
import com.example.minuvault.ModelManager
import com.example.minuvault.ModelState
import com.example.minuvault.SettingsViewModel
import com.example.minuvault.ui.theme.MinuTheme
import com.example.minuvault.ui.theme.ThemeMode

private const val PERCENT = 100
private const val BYTES_PER_GB = 1024f * 1024f * 1024f

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val c = MinuTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Settings",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        AppearanceSection(viewModel)
        ModelSection(viewModel)
        BudgetLimitsSection(viewModel)
        CategoriesSection(viewModel)
        DataSection(viewModel)
        AboutSection()
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = MinuTheme.palette
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                title.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = c.textSecondary,
                letterSpacing = 0.8.sp,
            )
            content()
        }
    }
}

// --- APPEARANCE ---

@Composable
private fun AppearanceSection(viewModel: SettingsViewModel) {
    val c = MinuTheme.palette
    val mode by viewModel.themeMode.collectAsState()
    SettingsCard("Appearance") {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, entry ->
                SegmentedButton(
                    selected = mode == entry,
                    onClick = { viewModel.setThemeMode(entry) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = c.accent.copy(alpha = 0.2f),
                        activeContentColor = c.textPrimary,
                        inactiveContainerColor = Color.Transparent,
                        inactiveContentColor = c.textSecondary,
                    ),
                ) {
                    Text(entry.name, fontSize = 13.sp)
                }
            }
        }
    }
}

// --- AI MODEL ---

@Composable
private fun ModelSection(viewModel: SettingsViewModel) {
    val c = MinuTheme.palette
    val state by viewModel.modelState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    SettingsCard("AI Model") {
        ModelStatusRow(state)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state) {
                is ModelState.Ready -> {
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Text("Delete model", color = c.negative, fontSize = 13.sp)
                    }
                }
                is ModelState.Missing, is ModelState.Error -> {
                    TextButton(onClick = { viewModel.downloadModel() }) {
                        Text("Download (${ModelManager.MODEL_SIZE_LABEL})", color = c.accent, fontSize = 13.sp)
                    }
                }
                is ModelState.Downloading -> {
                    TextButton(onClick = { ModelManager.cancelDownload() }) {
                        Text("Pause download", color = c.negative, fontSize = 13.sp)
                    }
                }
                is ModelState.Checking -> Unit
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete AI model?",
            body = "This frees about 2 GB of storage. The Ask tab will stop working " +
                "until you download the model again. Your transactions are not affected.",
            confirmLabel = "Delete",
            onConfirm = { viewModel.deleteModel(); showDeleteConfirm = false },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun ModelStatusRow(state: ModelState) {
    val c = MinuTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        when (state) {
            is ModelState.Ready -> {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = c.positive,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        ModelManager.MODEL_FILE_NAME,
                        color = c.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                    val sizeGb = ModelManager.modelFile.length() / BYTES_PER_GB
                    Text("Installed · %.1f GB on device".format(sizeGb), color = c.textSecondary, fontSize = 12.sp)
                }
            }
            is ModelState.Downloading -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Downloading… ${(state.progress * PERCENT).toInt()}%", color = c.textPrimary, fontSize = 14.sp)
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        color = c.accent,
                        trackColor = c.outline,
                    )
                }
            }
            is ModelState.Error -> {
                Icon(
                    Icons.Default.HighlightOff,
                    contentDescription = null,
                    tint = c.negative,
                    modifier = Modifier.size(20.dp),
                )
                Text(state.message, color = c.negative, fontSize = 13.sp)
            }
            else -> {
                Icon(
                    Icons.Default.HighlightOff,
                    contentDescription = null,
                    tint = c.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Text("Not installed — the Ask tab needs this model.", color = c.textSecondary, fontSize = 13.sp)
            }
        }
    }
}

// --- BUDGET LIMITS ---

@Composable
private fun BudgetLimitsSection(viewModel: SettingsViewModel) {
    val c = MinuTheme.palette
    val monthlyBudget by viewModel.monthlyBudget.collectAsState()
    val limits by viewModel.categoryLimits.collectAsState()
    val categories by viewModel.categories.collectAsState()
    var editingBudget by remember { mutableStateOf(false) }
    var editingLimit by remember { mutableStateOf<String?>(null) }
    var addingLimit by remember { mutableStateOf(false) }

    SettingsCard("Budgets & Limits") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Monthly budget", color = c.textPrimary, fontSize = 14.sp)
                Text(
                    monthlyBudget?.let { "$${"%,.0f".format(it)} per month" } ?: "Not set",
                    color = c.textSecondary,
                    fontSize = 12.sp,
                )
            }
            TextButton(onClick = { editingBudget = true }) {
                Text(if (monthlyBudget == null) "Set" else "Edit", color = c.accent, fontSize = 13.sp)
            }
        }
        Text(
            "Category limits appear as budget bars on the dashboard.",
            fontSize = 12.sp,
            color = c.textSecondary,
        )
        limits.entries.sortedBy { it.key }.forEach { (category, cap) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(category, color = c.textPrimary, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$${"%,.0f".format(cap)}", color = c.textSecondary, fontSize = 13.sp)
                    TextButton(onClick = { editingLimit = category }) {
                        Text("Edit", color = c.textSecondary, fontSize = 12.sp)
                    }
                    IconButton(onClick = { viewModel.setCategoryLimit(category, null) }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Remove limit",
                            tint = c.negative.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        TextButton(onClick = { addingLimit = true }) {
            Icon(Icons.Default.Add, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("New category limit", color = c.accent, fontSize = 13.sp)
        }
    }

    if (editingBudget) {
        AmountDialog(
            title = "Monthly budget",
            initial = monthlyBudget,
            onSave = { viewModel.setMonthlyBudget(it); editingBudget = false },
            onDismiss = { editingBudget = false },
        )
    }
    editingLimit?.let { category ->
        AmountDialog(
            title = "$category limit",
            initial = limits[category],
            onSave = { viewModel.setCategoryLimit(category, it); editingLimit = null },
            onDismiss = { editingLimit = null },
        )
    }
    if (addingLimit) {
        NewLimitDialog(
            categories = categories.map { it.name }.filterNot { limits.containsKey(it) },
            onSave = { category, cap -> viewModel.setCategoryLimit(category, cap); addingLimit = false },
            onDismiss = { addingLimit = false },
        )
    }
}

@Composable
private fun AmountDialog(
    title: String,
    initial: Double?,
    onSave: (Double?) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MinuTheme.palette
    var text by remember { mutableStateOf(initial?.let { "%.0f".format(it) } ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text(title, color = c.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            TextField(
                value = text,
                onValueChange = { text = it.filter { ch -> ch.isDigit() || ch == '.' } },
                placeholder = { Text("Amount in dollars", color = c.textSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.surfaceElevated,
                    unfocusedContainerColor = c.surfaceElevated,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary,
                    cursorColor = c.accent,
                ),
                shape = RoundedCornerShape(12.dp),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.toDoubleOrNull()) }) {
                Text("Save", color = c.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        },
    )
}

@Composable
private fun NewLimitDialog(
    categories: List<String>,
    onSave: (String, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MinuTheme.palette
    var selected by remember { mutableStateOf(categories.firstOrNull()) }
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text("New category limit", color = c.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selected == category,
                            onClick = { selected = category },
                            label = { Text(category, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.accent.copy(alpha = 0.2f),
                                selectedLabelColor = c.textPrimary,
                                labelColor = c.textSecondary,
                            ),
                        )
                    }
                }
                TextField(
                    value = text,
                    onValueChange = { text = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    placeholder = { Text("Monthly cap in dollars", color = c.textSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = c.surfaceElevated,
                        unfocusedContainerColor = c.surfaceElevated,
                        focusedTextColor = c.textPrimary,
                        unfocusedTextColor = c.textPrimary,
                        cursorColor = c.accent,
                    ),
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cap = text.toDoubleOrNull()
                    val category = selected
                    if (cap != null && cap > 0 && category != null) onSave(category, cap)
                },
                enabled = selected != null && text.toDoubleOrNull() != null,
            ) {
                Text("Save", color = c.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        },
    )
}

// --- CATEGORIES ---

@Composable
private fun CategoriesSection(viewModel: SettingsViewModel) {
    val c = MinuTheme.palette
    val categories by viewModel.categories.collectAsState()
    var editing by remember { mutableStateOf<Category?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    SettingsCard("Budget Categories") {
        Text(
            "Categories map your spending onto the 50/30/20 buckets. " +
                "Add your own or re-bucket the defaults.",
            fontSize = 12.sp,
            color = c.textSecondary,
            lineHeight = 17.sp,
        )
        categories.forEach { category ->
            CategoryRow(
                category = category,
                onEdit = { editing = category },
                onDelete = { viewModel.deleteCategory(category) },
            )
        }
        TextButton(onClick = { showAdd = true }) {
            Icon(Icons.Default.Add, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("New category", color = c.accent, fontSize = 13.sp)
        }
    }

    if (showAdd) {
        CategoryDialog(
            initial = null,
            onSave = { name, type -> viewModel.saveCategory(name, type); showAdd = false },
            onDismiss = { showAdd = false },
        )
    }
    editing?.let { category ->
        CategoryDialog(
            initial = category,
            onSave = { name, type -> viewModel.saveCategory(name, type); editing = null },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun CategoryRow(category: Category, onEdit: () -> Unit, onDelete: () -> Unit) {
    val c = MinuTheme.palette
    val typeColor = when (category.budgetType) {
        BudgetType.Needs -> c.positive
        BudgetType.Wants -> c.accent
        BudgetType.Savings -> c.savings
        BudgetType.Income -> c.slate
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(category.name, color = c.textPrimary, fontSize = 14.sp)
            androidx.compose.material3.Surface(
                color = typeColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    category.budgetType.name,
                    color = typeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Row {
            TextButton(onClick = onEdit) { Text("Edit", color = c.textSecondary, fontSize = 12.sp) }
            if (!category.isDefault) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete category",
                        tint = c.negative.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryDialog(
    initial: Category?,
    onSave: (String, BudgetType) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MinuTheme.palette
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var budgetType by remember { mutableStateOf(initial?.budgetType ?: BudgetType.Wants) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = {
            Text(
                if (initial == null) "New category" else "Edit category",
                color = c.textPrimary,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    enabled = initial == null,
                    placeholder = { Text("Category name", color = c.textSecondary) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = c.surfaceElevated,
                        unfocusedContainerColor = c.surfaceElevated,
                        disabledContainerColor = c.surfaceElevated,
                        focusedTextColor = c.textPrimary,
                        unfocusedTextColor = c.textPrimary,
                        disabledTextColor = c.textSecondary,
                        cursorColor = c.accent,
                    ),
                    shape = RoundedCornerShape(12.dp),
                )
                Text("Counts toward", fontSize = 12.sp, color = c.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(BudgetType.Needs, BudgetType.Wants, BudgetType.Savings, BudgetType.Income).forEach { type ->
                        FilterChip(
                            selected = budgetType == type,
                            onClick = { budgetType = type },
                            label = { Text(type.name, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.accent.copy(alpha = 0.2f),
                                selectedLabelColor = c.textPrimary,
                                labelColor = c.textSecondary,
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, budgetType) }, enabled = name.isNotBlank()) {
                Text("Save", color = c.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        },
    )
}

// --- DATA MANAGEMENT ---

@Composable
private fun DataSection(viewModel: SettingsViewModel) {
    val c = MinuTheme.palette
    val count by viewModel.transactionCount.collectAsState()
    var showWipeConfirm by remember { mutableStateOf(false) }

    SettingsCard("Data") {
        Text("$count transactions stored locally", fontSize = 13.sp, color = c.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { viewModel.loadDemoData() }) {
                Text("Load demo data", color = c.accent, fontSize = 13.sp)
            }
            TextButton(onClick = { showWipeConfirm = true }) {
                Text("Wipe all transactions", color = c.negative, fontSize = 13.sp)
            }
        }
    }

    if (showWipeConfirm) {
        ConfirmDialog(
            title = "Wipe all transaction data?",
            body = "This permanently deletes every transaction from this device. " +
                "There is no cloud backup — this cannot be undone.",
            confirmLabel = "Wipe everything",
            onConfirm = { viewModel.wipeAllTransactions(); showWipeConfirm = false },
            onDismiss = { showWipeConfirm = false },
        )
    }
}

@Composable
private fun AboutSection() {
    val c = MinuTheme.palette
    SettingsCard("About") {
        Text("MinuVault 1.0", fontSize = 13.sp, color = c.textPrimary, fontWeight = FontWeight.SemiBold)
        Text(
            "100% offline personal finance. Your transactions, statements, and AI " +
                "conversations never leave this device. The only network access this " +
                "app ever performs is the one-time AI model download you control.",
            fontSize = 12.sp,
            color = c.textSecondary,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MinuTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text(title, color = c.textPrimary, fontWeight = FontWeight.Bold) },
        text = { Text(body, color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = c.negative, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        },
    )
}
