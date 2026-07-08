package com.example.minuvault.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.BudgetType
import com.example.minuvault.DashboardUiState
import com.example.minuvault.DashboardViewModel
import com.example.minuvault.MonthlySummary
import com.example.minuvault.TrendPoint
import com.example.minuvault.ui.components.AreaTrendChart
import com.example.minuvault.ui.components.DonutChart
import com.example.minuvault.ui.components.DonutSegment
import com.example.minuvault.ui.components.MinuCard
import com.example.minuvault.ui.components.TransactionItem
import com.example.minuvault.ui.components.budgetTypeColor
import com.example.minuvault.ui.theme.MinuTheme
import com.example.minuvault.ui.theme.MinuType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val PERCENT_SCALE = 100.0
private const val RECENT_ACTIVITY_MAX = 4
private const val PROGRESS_ANIM_MS = 800
private const val SLIDE_FRACTION = 20
private const val PILL_BG_ALPHA = 0.14f
private const val WARN_THRESHOLD = 0.85
private const val TREND_CHART_HEIGHT = 110
private const val TOGGLE_ACTIVE_ALPHA = 0.24f
private const val MODE_FADE_IN_MS = 400
private const val MODE_FADE_OUT_MS = 200

private enum class AllocationMode { Donut, Bars }

@Composable
fun DashboardScreen(viewModel: DashboardViewModel, onSeeAll: () -> Unit, onImport: () -> Unit) {
    var detailType by rememberSaveable { mutableStateOf<BudgetType?>(null) }
    BackHandler(enabled = detailType != null) { detailType = null }

    AnimatedContent(
        targetState = detailType,
        transitionSpec = { (fadeIn() + slideInVertically { it / SLIDE_FRACTION }).togetherWith(fadeOut()) },
        label = "budgetDetail",
    ) { type ->
        if (type == null) {
            DashboardContent(viewModel, onSeeAll, onImport, onOpenDetail = { detailType = it })
        } else {
            BudgetDetailScreen(type, onBack = { detailType = null })
        }
    }
}

@Composable
private fun DashboardContent(
    viewModel: DashboardViewModel,
    onSeeAll: () -> Unit,
    onImport: () -> Unit,
    onOpenDetail: (BudgetType) -> Unit,
) {
    val state by viewModel.state.collectAsState()

    if (state.transactions.isEmpty()) {
        EmptyDashboard(onImport)
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            state.summary?.let {
                HeroCard(
                    summary = it,
                    monthlyBudget = state.monthlyBudget,
                    canGoPrevious = state.canGoPrevious,
                    canGoNext = state.canGoNext,
                    onPrevious = { viewModel.previousMonth() },
                    onNext = { viewModel.nextMonth() },
                )
            }
        }
        item { state.summary?.let { AllocationCard(it, onOpenDetail) } }
        item { TrendCard(state.trend) }
        item { BudgetsCard(state) }
        item { RecentCard(state, onSeeAll) }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

// --- HERO ---

private fun monthName(year: Int, month: Int, withYear: Boolean): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val pattern = if (withYear) "MMMM yyyy" else "MMMM"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(calendar.time)
}

private fun heroTitle(summary: MonthlySummary): String {
    if (summary.isCurrentMonth) return "SPENT THIS MONTH"
    val withYear = summary.year != Calendar.getInstance().get(Calendar.YEAR)
    return "SPENT IN ${monthName(summary.year, summary.month, withYear).uppercase(Locale.getDefault())}"
}

@Composable
private fun HeroCard(
    summary: MonthlySummary,
    monthlyBudget: Double?,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val c = MinuTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(c.heroTop, c.surface)))
            .border(1.dp, c.cardBorder, RoundedCornerShape(26.dp))
            .padding(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonthChevron(
                    icon = Icons.Default.ChevronLeft,
                    enabled = canGoPrevious,
                    contentDescription = "Previous month",
                    onClick = onPrevious,
                )
                AnimatedContent(
                    targetState = heroTitle(summary),
                    transitionSpec = { fadeIn(tween(MODE_FADE_IN_MS)) togetherWith fadeOut(tween(MODE_FADE_OUT_MS)) },
                    label = "heroMonth",
                ) { title ->
                    Text(title, style = MinuType.sectionLabel, color = c.textSecondary)
                }
                MonthChevron(
                    icon = Icons.Default.ChevronRight,
                    enabled = canGoNext,
                    contentDescription = "Next month",
                    onClick = onNext,
                )
            }
            monthlyBudget?.let {
                Text(
                    "of $${"%,.0f".format(it)} budget",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textTertiary,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "$",
                fontSize = 24.sp,
                style = MinuType.numberDisplay,
                color = c.textSecondary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Text(
                "%,d".format(summary.spend.toLong()),
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.5).sp,
                color = c.textPrimary,
            )
            Text(
                "." + "%.2f".format(summary.spend).substringAfterLast('.'),
                fontSize = 20.sp,
                style = MinuType.numberDisplay,
                color = c.textSecondary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (summary.previousSpend > 0) {
            DeltaRow(summary)
        } else {
            Text(
                "First month of data — nothing to compare against yet.",
                fontSize = 12.5.sp,
                color = c.textSecondary,
            )
        }
    }
}

@Composable
private fun MonthChevron(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val c = MinuTheme.palette
    Icon(
        icon,
        contentDescription = contentDescription,
        tint = if (enabled) c.textSecondary else c.textFaint.copy(alpha = 0.4f),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(2.dp)
            .size(20.dp),
    )
}

@Composable
private fun DeltaRow(summary: MonthlySummary) {
    val c = MinuTheme.palette
    val diff = summary.previousSpend - summary.spend
    val down = diff >= 0
    val pct = kotlin.math.abs(diff / summary.previousSpend * PERCENT_SCALE)
    val tint = if (down) c.positive else c.negative
    val previousMonth = if (summary.month == 0) "December" else monthName(summary.year, summary.month - 1, false)

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            (if (down) "▼ " else "▲ ") + "%.1f%%".format(pct),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = tint,
            modifier = Modifier
                .background(tint.copy(alpha = PILL_BG_ALPHA), CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Text(
            "vs $previousMonth ($${"%,.0f".format(summary.previousSpend)})",
            fontSize = 12.5.sp,
            color = c.textSecondary,
        )
    }
}

// --- 50/30/20 ALLOCATION ---

@Composable
private fun AllocationCard(summary: MonthlySummary, onOpenDetail: (BudgetType) -> Unit) {
    val c = MinuTheme.palette
    var mode by rememberSaveable { mutableStateOf(AllocationMode.Donut) }
    val buckets = listOf(BudgetType.Needs, BudgetType.Wants, BudgetType.Savings)
    val amounts = buckets.associateWith { summary.breakdown[it] ?: 0.0 }
    val total = amounts.values.sum()

    MinuCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("50 / 30 / 20 rule", style = MinuType.cardHeader, color = c.textPrimary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "${monthName(summary.year, summary.month, false)} allocation",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textTertiary,
                )
                ModeToggle(mode) { mode = it }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (total <= 0) {
            Text("No spending recorded this month yet.", fontSize = 12.5.sp, color = c.textSecondary)
            return@MinuCard
        }
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(MODE_FADE_IN_MS)) togetherWith fadeOut(tween(MODE_FADE_OUT_MS)) },
            label = "allocationMode",
        ) { current ->
            when (current) {
                AllocationMode.Donut -> DonutAllocation(buckets, amounts, total, onOpenDetail)
                AllocationMode.Bars -> BarsAllocation(buckets, amounts, total, onOpenDetail)
            }
        }
    }
}

@Composable
private fun ModeToggle(mode: AllocationMode, onChange: (AllocationMode) -> Unit) {
    val c = MinuTheme.palette
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, c.cardBorder, CircleShape),
    ) {
        AllocationMode.entries.forEach { candidate ->
            val active = candidate == mode
            Icon(
                if (candidate == AllocationMode.Donut) Icons.Default.DonutLarge else Icons.Default.BarChart,
                contentDescription = candidate.name,
                tint = if (active) c.textPrimary else c.textTertiary,
                modifier = Modifier
                    .clickable { onChange(candidate) }
                    .background(if (active) c.accent.copy(alpha = TOGGLE_ACTIVE_ALPHA) else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .size(14.dp),
            )
        }
    }
}

@Composable
private fun DonutAllocation(
    buckets: List<BudgetType>,
    amounts: Map<BudgetType, Double>,
    total: Double,
    onOpenDetail: (BudgetType) -> Unit,
) {
    val c = MinuTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        DonutChart(
            segments = buckets.map {
                DonutSegment(fraction = ((amounts[it] ?: 0.0) / total).toFloat(), color = budgetTypeColor(it, c))
            },
            trackColor = c.outline,
            modifier = Modifier.size(132.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$${"%,.0f".format(total)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )
                Text(
                    "ALLOCATED",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = c.textTertiary,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            buckets.forEach { bucket ->
                LegendRow(bucket, amounts[bucket] ?: 0.0, total, onOpenDetail)
            }
        }
    }
}

@Composable
private fun LegendRow(
    bucket: BudgetType,
    amount: Double,
    total: Double,
    onOpenDetail: (BudgetType) -> Unit,
) {
    val c = MinuTheme.palette
    val color = budgetTypeColor(bucket, c)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier.clickable { onOpenDetail(bucket) },
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, RoundedCornerShape(3.dp)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Text(bucket.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
                Text(
                    " · ${(amount / total * PERCENT_SCALE).toInt()}%",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textTertiary,
                )
            }
            Text("$${"%,.0f".format(amount)}", fontSize = 11.5.sp, color = c.textSecondary)
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = "See ${bucket.name} by month",
            tint = c.textTertiary,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun BarsAllocation(
    buckets: List<BudgetType>,
    amounts: Map<BudgetType, Double>,
    total: Double,
    onOpenDetail: (BudgetType) -> Unit,
) {
    val c = MinuTheme.palette
    val largest = amounts.values.max().coerceAtLeast(1.0)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        buckets.forEach { bucket ->
            val amount = amounts[bucket] ?: 0.0
            val progress by animateFloatAsState(
                (amount / largest).toFloat(),
                tween(PROGRESS_ANIM_MS),
                label = "allocBar",
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable { onOpenDetail(bucket) },
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row {
                        Text(bucket.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
                        Text(
                            " · ${(amount / total * PERCENT_SCALE).toInt()}%",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textTertiary,
                        )
                    }
                    Text("$${"%,.0f".format(amount)}", fontSize = 12.sp, color = c.textSecondary)
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = budgetTypeColor(bucket, c),
                    trackColor = c.outline,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

// --- TREND ---

@Composable
private fun TrendCard(trend: List<TrendPoint>) {
    val c = MinuTheme.palette
    if (trend.size < 2) return
    val monthFormat = remember { SimpleDateFormat("MMM", Locale.getDefault()) }
    val first = trend.first()
    val last = trend.last()

    MinuCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Monthly spend", style = MinuType.cardHeader, color = c.textPrimary)
            Text(
                "${shortMonth(monthFormat, first)} – ${shortMonth(monthFormat, last)} ${last.year}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textTertiary,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        AreaTrendChart(
            values = trend.map { it.total },
            lineColor = c.accent,
            dotRingColor = c.surface,
            modifier = Modifier
                .fillMaxWidth()
                .height(TREND_CHART_HEIGHT.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            trend.forEachIndexed { index, point ->
                Text(
                    shortMonth(monthFormat, point),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = if (index == trend.lastIndex) c.accent else c.textFaint,
                )
            }
        }
    }
}

private fun shortMonth(format: SimpleDateFormat, point: TrendPoint): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, point.year)
        set(Calendar.MONTH, point.month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return format.format(calendar.time)
}

// --- BUDGET LIMITS ---

@Composable
private fun BudgetsCard(state: DashboardUiState) {
    val c = MinuTheme.palette
    MinuCard {
        Text("Budgets", style = MinuType.cardHeader, color = c.textPrimary)
        Spacer(modifier = Modifier.height(14.dp))
        if (state.categoryLimits.isEmpty()) {
            Text(
                "Set category limits in Settings to track budgets here.",
                fontSize = 12.5.sp,
                color = c.textSecondary,
            )
            return@MinuCard
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            state.categoryLimits.entries.sortedBy { it.key }.forEach { (category, cap) ->
                BudgetLimitRow(category, state.categorySpend[category] ?: 0.0, cap)
            }
        }
    }
}

@Composable
private fun BudgetLimitRow(category: String, spent: Double, cap: Double) {
    val c = MinuTheme.palette
    val fraction = if (cap > 0) spent / cap else 0.0
    val color = when {
        fraction > 1.0 -> c.negative
        fraction > WARN_THRESHOLD -> c.warn
        else -> c.accent
    }
    val progress by animateFloatAsState(
        fraction.toFloat().coerceIn(0f, 1f),
        tween(PROGRESS_ANIM_MS),
        label = "budgetLimit",
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(category, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
            Row {
                Text(
                    "$${"%,.0f".format(spent)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )
                Text(" / $${"%,.0f".format(cap)}", fontSize = 12.sp, color = c.textSecondary)
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp),
            color = color,
            trackColor = c.outline,
            strokeCap = StrokeCap.Round,
        )
    }
}

// --- RECENT ---

@Composable
private fun RecentCard(state: DashboardUiState, onSeeAll: () -> Unit) {
    val c = MinuTheme.palette
    MinuCard(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 22.dp, end = 22.dp, top = 20.dp, bottom = 10.dp,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Recent", style = MinuType.cardHeader, color = c.textPrimary)
            Text(
                "View all →",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = c.accent,
                modifier = Modifier.clickable(onClick = onSeeAll),
            )
        }
        state.transactions.take(RECENT_ACTIVITY_MAX).forEachIndexed { index, tx ->
            if (index > 0) HorizontalDivider(color = c.outline)
            TransactionItem(tx)
        }
    }
}

// --- EMPTY STATE ---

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
