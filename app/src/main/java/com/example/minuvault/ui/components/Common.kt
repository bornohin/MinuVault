package com.example.minuvault.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.BudgetType
import com.example.minuvault.ModelManager
import com.example.minuvault.ModelState
import com.example.minuvault.Transaction
import com.example.minuvault.ui.theme.MinuPalette
import com.example.minuvault.ui.theme.MinuTheme
import com.example.minuvault.ui.theme.MinuType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PULSE_MS = 1400
private const val PULSE_MIN_ALPHA = 0.45f
private const val ICON_TINT_ALPHA = 0.16f

/** Color used for a budget bucket everywhere in the app. */
fun budgetTypeColor(type: BudgetType, palette: MinuPalette): Color = when (type) {
    BudgetType.Needs -> palette.needs
    BudgetType.Wants -> palette.wants
    BudgetType.Savings -> palette.savings
    BudgetType.Income -> palette.slate
}

/** Standard MinuVault card: 26dp corners, hairline border, low elevation. */
@Composable
fun MinuCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = MinuTheme.palette
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Persistent status monitor: brand mark on the left, and on the right a
 * low-contrast badge with a pulsing dot reflecting local AI engine health.
 */
@Composable
fun TopPrivacyHeader() {
    val c = MinuTheme.palette
    val modelState by ModelManager.state.collectAsState()
    val activeId by ModelManager.activeModelId.collectAsState()

    val (dotColor, label) = when (modelState) {
        is ModelState.Ready -> c.accent to ModelManager.spec(activeId).badgeLabel
        is ModelState.Downloading -> c.warn to "FETCHING MODEL"
        is ModelState.Checking -> c.textTertiary to "STARTING"
        else -> c.negative to "AI OFFLINE"
    }
    val pulse by rememberInfiniteTransition(label = "aiPulse").animateFloat(
        initialValue = 1f,
        targetValue = PULSE_MIN_ALPHA,
        animationSpec = infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse),
        label = "aiPulseAlpha",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                Icons.Outlined.Shield,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(22.dp),
            )
            Text(
                "MinuVault",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                color = c.textPrimary,
            )
        }
        Row(
            modifier = Modifier
                .border(1.dp, c.cardBorder, CircleShape)
                .background(c.textPrimary.copy(alpha = 0.03f), CircleShape)
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor.copy(alpha = pulse), CircleShape),
            )
            Text(
                label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = c.textSecondary,
            )
        }
    }
}

/**
 * Ledger row: bucket-tinted merchant tile, category metadata, and a
 * monospace, sign-colored amount. When [expanded], reveals the private note.
 */
@Composable
fun TransactionItem(
    tx: Transaction,
    expanded: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = MinuTheme.palette
    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val bucketColor = budgetTypeColor(tx.budgetType, c)
    val isIncome = tx.budgetType == BudgetType.Income

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(bucketColor.copy(alpha = ICON_TINT_ALPHA), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    tx.merchant.take(1).uppercase(),
                    color = bucketColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tx.merchant,
                        color = c.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    if (tx.notes != null) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.ChatBubbleOutline,
                            contentDescription = "Has note",
                            modifier = Modifier.size(12.dp),
                            tint = c.accent,
                        )
                    }
                }
                Text(
                    "${tx.category} · ${dateFormat.format(Date(tx.date))}",
                    color = c.textTertiary,
                    fontSize = 11.5.sp,
                )
            }
            Text(
                (if (isIncome) "+$" else "−$") + "%.2f".format(tx.amount),
                style = MinuType.currencyCell,
                color = if (isIncome) c.positive else c.textPrimary,
            )
        }
        AnimatedVisibility(visible = expanded && tx.notes != null) {
            Column(
                modifier = Modifier
                    .padding(start = 50.dp, bottom = 12.dp)
                    .background(c.accent.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                    .border(1.dp, c.accent.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 13.dp, vertical = 9.dp),
            ) {
                Text("“${tx.notes}”", color = c.textSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                Text(
                    "PERSONAL NOTE · ONLY ON THIS DEVICE",
                    color = c.textTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
    }
}
