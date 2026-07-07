package com.example.minuvault.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.ui.theme.MinuTheme
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 4
private const val LAST_PAGE = PAGE_COUNT - 1
private const val NEEDS_RATIO = 0.5f
private const val WANTS_RATIO = 0.3f
private const val SAVINGS_RATIO = 0.2f

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val body: String,
)

private val pages = listOf(
    OnboardingPage(
        icon = Icons.Default.Lock,
        title = "Your money.\nYour device. Only.",
        body = "MinuVault is an AI-powered expense tracker that is 100% private. " +
            "Every transaction, every insight, and the AI itself live on this phone — " +
            "nothing is ever uploaded, synced, or shared.",
    ),
    OnboardingPage(
        icon = Icons.Default.UploadFile,
        title = "Import statements\nin seconds",
        body = "1. Download a PDF statement from your bank.\n" +
            "2. Tap the import button on the Transactions tab and pick the file.\n" +
            "3. MinuVault reads it offline, adds the transactions, then securely " +
            "shreds the file so no trace is left behind.",
    ),
    OnboardingPage(
        icon = Icons.Default.PieChart,
        title = "Budget with\nthe 50/30/20 rule",
        body = "A calm, proven way to budget: about 50% of income on Needs " +
            "(rent, groceries, bills), 30% on Wants (dining, fun), and 20% " +
            "toward Savings. MinuVault sorts your spending into these buckets " +
            "automatically — and you can customize the categories anytime.",
    ),
    OnboardingPage(
        icon = Icons.Default.AutoAwesome,
        title = "A private AI\nthat knows your money",
        body = "Ask questions like “What was my biggest expense last month?” " +
            "and get answers from an AI running entirely on your device. " +
            "One quick model download and you're set — after that, no internet needed.",
    ),
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val c = MinuTheme.palette
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("MinuVault", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.textPrimary)
            if (pagerState.currentPage < LAST_PAGE) {
                TextButton(onClick = onFinished) {
                    Text("Skip", color = c.textSecondary)
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { pageIndex ->
            OnboardingPageContent(pages[pageIndex], showBudgetBars = pageIndex == 2)
        }

        PageIndicator(current = pagerState.currentPage)
        Spacer(modifier = Modifier.height(20.dp))

        val isLast = pagerState.currentPage == LAST_PAGE
        Button(
            onClick = {
                if (isLast) {
                    onFinished()
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
        ) {
            Text(
                if (isLast) "Get Started" else "Continue",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage, showBudgetBars: Boolean) {
    val c = MinuTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(c.accent.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(page.icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(40.dp))
        }
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            page.title,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
            lineHeight = 34.sp,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            page.body,
            fontSize = 15.sp,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
        )
        if (showBudgetBars) {
            Spacer(modifier = Modifier.height(24.dp))
            BudgetRuleBars()
        }
    }
}

@Composable
private fun BudgetRuleBars() {
    val c = MinuTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        BudgetRuleBar("Needs", "50%", NEEDS_RATIO, c.positive)
        BudgetRuleBar("Wants", "30%", WANTS_RATIO, c.accent)
        BudgetRuleBar("Savings", "20%", SAVINGS_RATIO, c.savings)
    }
}

@Composable
private fun BudgetRuleBar(label: String, percent: String, ratio: Float, color: Color) {
    val c = MinuTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Text(percent, fontSize = 12.sp, color = c.textSecondary)
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = color,
            trackColor = c.outline,
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

@Composable
private fun PageIndicator(current: Int) {
    val c = MinuTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(PAGE_COUNT) { index ->
            val selected = index == current
            val width by animateDpAsState(if (selected) 22.dp else 8.dp, tween(), label = "dotWidth")
            val color by animateColorAsState(
                if (selected) c.accent else c.textSecondary.copy(alpha = 0.3f),
                label = "dotColor",
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(width)
                    .background(color, CircleShape),
            )
        }
    }
}
