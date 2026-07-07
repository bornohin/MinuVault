package com.example.minuvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.BudgetType
import com.example.minuvault.MonthSpending
import com.example.minuvault.TransactionRepository
import com.example.minuvault.ui.components.TransactionItem
import com.example.minuvault.ui.theme.MinuPalette
import com.example.minuvault.ui.theme.MinuTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Color used for a budget bucket everywhere in the app. */
fun budgetTypeColor(type: BudgetType, palette: MinuPalette): Color = when (type) {
    BudgetType.Needs -> palette.positive
    BudgetType.Wants -> palette.accent
    BudgetType.Savings -> palette.savings
    BudgetType.Income -> palette.slate
}

fun monthDisplayName(year: Int, month: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time)
}

/**
 * Month-by-month breakdown for one 50/30/20 bucket. Each month expands in
 * place to show its transactions.
 */
@Composable
fun BudgetDetailScreen(type: BudgetType, onBack: () -> Unit) {
    val c = MinuTheme.palette
    var months by remember { mutableStateOf<List<MonthSpending>>(emptyList()) }
    var expandedKey by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(type) {
        months = TransactionRepository.getBudgetTypeMonths(type)
        expandedKey = months.firstOrNull()?.let { it.year * MONTHS_IN_YEAR + it.month }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = c.textPrimary,
                )
            }
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(budgetTypeColor(type, c), CircleShape),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(type.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
                }
                Text("Month by month", fontSize = 12.sp, color = c.textSecondary)
            }
        }

        if (months.isEmpty()) {
            Text(
                "No ${type.name.lowercase()} transactions yet.",
                color = c.textSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 24.dp),
            )
            return@Column
        }

        val maxTotal = months.maxOf { it.total }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(months, key = { it.year * MONTHS_IN_YEAR + it.month }) { month ->
                val key = month.year * MONTHS_IN_YEAR + month.month
                MonthCard(
                    month = month,
                    color = budgetTypeColor(type, c),
                    ratioOfMax = if (maxTotal > 0) (month.total / maxTotal).toFloat() else 0f,
                    expanded = expandedKey == key,
                    onToggle = { expandedKey = if (expandedKey == key) null else key },
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

private const val MONTHS_IN_YEAR = 12

@Composable
private fun MonthCard(
    month: MonthSpending,
    color: Color,
    ratioOfMax: Float,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val c = MinuTheme.palette
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onToggle)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    monthDisplayName(month.year, month.month),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "$${"%.2f".format(month.total)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = c.textSecondary,
                        modifier = Modifier.padding(start = 6.dp).size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratioOfMax },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = color,
                trackColor = c.outline,
                strokeCap = StrokeCap.Round,
            )
            Text(
                "${month.transactions.size} transactions",
                fontSize = 12.sp,
                color = c.textSecondary,
                modifier = Modifier.padding(top = 8.dp),
            )
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    month.transactions.forEachIndexed { index, transaction ->
                        if (index > 0) HorizontalDivider(color = c.outline)
                        TransactionItem(transaction)
                    }
                }
            }
        }
    }
}
