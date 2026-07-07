package com.example.minuvault.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.BudgetType
import com.example.minuvault.MonthlySummary
import com.example.minuvault.TransactionRepository
import com.example.minuvault.ui.components.TransactionItem
import com.example.minuvault.ui.theme.MinuTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val PERCENT_SCALE = 100.0
private const val RECENT_ACTIVITY_MAX = 3
private const val TREND_INDICATOR_SPACING = 8
private const val PROGRESS_ANIM_MS = 600

@Composable
fun DashboardScreen(onSeeAll: () -> Unit, onImport: () -> Unit) {
    var detailType by rememberSaveable { mutableStateOf<BudgetType?>(null) }
    BackHandler(enabled = detailType != null) { detailType = null }

    AnimatedContent(
        targetState = detailType,
        transitionSpec = { (fadeIn() + slideInVertically { it / SLIDE_FRACTION }).togetherWith(fadeOut()) },
        label = "budgetDetail",
    ) { type ->
        if (type == null) {
            DashboardContent(onSeeAll, onImport, onOpenDetail = { detailType = it })
        } else {
            BudgetDetailScreen(type, onBack = { detailType = null })
        }
    }
}

private const val SLIDE_FRACTION = 20

@Composable
private fun DashboardContent(
    onSeeAll: () -> Unit,
    onImport: () -> Unit,
    onOpenDetail: (BudgetType) -> Unit,
) {
    var summary by remember { mutableStateOf<MonthlySummary?>(null) }
    val transactions by TransactionRepository.getAllFlow().collectAsState(initial = emptyList())
    val c = MinuTheme.palette

    LaunchedEffect(transactions) {
        summary = TransactionRepository.getMonthlySummary()
    }

    if (transactions.isEmpty()) {
        EmptyDashboard(onImport)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        summary?.let { DashboardHeroCard(it) }

        Text("Spending Allocation", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
        DashboardBreakdownCard(summary?.breakdown ?: emptyMap(), onOpenDetail)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Recent Activity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
            TextButton(onClick = onSeeAll) {
                Text("See All", color = c.accent, fontSize = 12.sp)
            }
        }

        transactions.take(RECENT_ACTIVITY_MAX).forEach { tx ->
            TransactionItem(tx)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun EmptyDashboard(onImport: () -> Unit) {
    val c = MinuTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(c.accent.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.UploadFile, contentDescription = null, tint = c.accent, modifier = Modifier.size(32.dp))
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            "Let's see where your money goes",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Import a PDF bank statement to get started. It's parsed on this device " +
                "and the file is securely shredded afterwards.",
            fontSize = 14.sp,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onImport,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
        ) {
            Text("Import a statement", fontWeight = FontWeight.Bold)
        }
    }
}

/** "SPENT IN JUNE" for anchored past months, "SPENT THIS MONTH" otherwise. */
private fun heroTitle(summary: MonthlySummary): String {
    if (summary.isCurrentMonth) return "SPENT THIS MONTH"
    val calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, summary.year)
        set(Calendar.MONTH, summary.month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val sameYear = summary.year == Calendar.getInstance().get(Calendar.YEAR)
    val pattern = if (sameYear) "MMMM" else "MMMM yyyy"
    val label = SimpleDateFormat(pattern, Locale.getDefault()).format(calendar.time)
    return "SPENT IN ${label.uppercase(Locale.getDefault())}"
}

@Composable
private fun DashboardHeroCard(summary: MonthlySummary) {
    val c = MinuTheme.palette
    val diff = summary.previousSpend - summary.spend
    val diffPercent = if (summary.previousSpend > 0) (diff / summary.previousSpend) * PERCENT_SCALE else 0.0
    val isPositive = diff >= 0

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(heroTitle(summary), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.textSecondary)
                if (summary.income > 0) {
                    Text("income $${"%.0f".format(summary.income)}", fontSize = 12.sp, color = c.textSecondary)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.textSecondary)
                Text(
                    "%.0f".format(summary.spend),
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )
                val centsStr = "%.2f".format(summary.spend).split(".")[1]
                Text(
                    ".$centsStr",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textSecondary,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (summary.previousSpend > 0) {
                DashboardTrendIndicator(isPositive, diffPercent, summary.previousSpend)
            } else {
                Text(
                    "First month of data — nothing to compare against yet.",
                    fontSize = 12.sp,
                    color = c.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun DashboardTrendIndicator(isPositive: Boolean, diffPercent: Double, lastMonthSpend: Double) {
    val c = MinuTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TREND_INDICATOR_SPACING.dp),
    ) {
        Surface(
            color = (if (isPositive) c.positive else c.negative).copy(alpha = 0.14f),
            shape = CircleShape,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(
                    if (isPositive) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (isPositive) c.positive else c.negative,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "%.1f%%".format(kotlin.math.abs(diffPercent)),
                    color = if (isPositive) c.positive else c.negative,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }
        }
        val lastMonthText = "%.0f".format(lastMonthSpend)
        Text("vs last month ($$lastMonthText)", fontSize = 12.sp, color = c.textSecondary)
    }
}

@Composable
private fun DashboardBreakdownCard(
    breakdown: Map<BudgetType, Double>,
    onOpenDetail: (BudgetType) -> Unit,
) {
    val c = MinuTheme.palette
    val total = breakdown.values.sum()
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(BudgetType.Needs, BudgetType.Wants, BudgetType.Savings).forEach { type ->
                BudgetTypeRow(
                    type = type,
                    amount = breakdown[type] ?: 0.0,
                    total = total,
                    color = budgetTypeColor(type, c),
                    onClick = { onOpenDetail(type) },
                )
            }
        }
    }
}

@Composable
private fun BudgetTypeRow(
    type: BudgetType,
    amount: Double,
    total: Double,
    color: Color,
    onClick: () -> Unit,
) {
    val c = MinuTheme.palette
    val target = if (total > 0) (amount / total).toFloat() else 0f
    val progress by animateFloatAsState(target, tween(PROGRESS_ANIM_MS), label = "budgetProgress")
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(type.name, fontSize = 12.sp, color = c.textPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$${"%.0f".format(amount)}", fontSize = 12.sp, color = c.textSecondary)
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "See ${type.name} by month",
                    tint = c.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = color,
            trackColor = c.outline,
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}
