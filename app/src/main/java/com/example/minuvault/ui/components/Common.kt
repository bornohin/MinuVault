package com.example.minuvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.BudgetType
import com.example.minuvault.Transaction
import com.example.minuvault.ui.theme.MinuTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TopPrivacyHeader() {
    val c = MinuTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("MinuVault", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = c.textPrimary)
        Row(
            modifier = Modifier
                .border(1.dp, c.outline, CircleShape)
                .background(c.surface.copy(alpha = 0.4f), CircleShape)
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(6.dp).background(c.accent, CircleShape))
            Text(
                "ON-DEVICE · PRIVATE",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = c.textSecondary,
                letterSpacing = 0.5.sp,
            )
        }
    }
}

@Composable
fun TransactionItem(tx: Transaction) {
    val c = MinuTheme.palette
    val dateFormat = remember { SimpleDateFormat("MMM dd", Locale.getDefault()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Surface(
                modifier = Modifier.size(40.dp),
                color = c.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.outline),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        tx.merchant.take(1).uppercase(),
                        color = c.accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tx.merchant, color = c.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    if (tx.notes != null) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.ChatBubbleOutline,
                            contentDescription = "Has note",
                            modifier = Modifier.size(12.dp),
                            tint = c.textSecondary,
                        )
                    }
                }
                val dateStr = dateFormat.format(Date(tx.date))
                Text("$dateStr · ${tx.category}", color = c.textSecondary, fontSize = 12.sp)
            }
        }
        val prefix = if (tx.budgetType == BudgetType.Income) "+" else "-"
        val amountText = "%.2f".format(tx.amount)
        Text(
            "$prefix$$amountText",
            color = if (tx.budgetType == BudgetType.Income) c.positive else c.textPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}
