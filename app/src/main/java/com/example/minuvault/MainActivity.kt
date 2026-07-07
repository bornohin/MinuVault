package com.example.minuvault

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- THE THEME COLORS ---
val MinuBackground = Color(0xFF101314)
val MinuSurface = Color(0xFF171C1D)
val AccentSage = Color(0xFF789584)
val TextPrimary = Color(0xFFECEFEE)
val TextSecondary = Color(0xFF9AA5A1)
val PositiveGreen = Color(0xFF7FA98E)
val NegativeRed = Color(0xFFC08585)
val SavingsBlue = Color(0xFF5C7285)

private const val SPLASH_DELAY = 2000L
private const val SURFACE_COLOR_ALPHA = 0.1f
private const val DELETE_ICON_ALPHA = 0.6f
private const val CHAT_BORDER_ALPHA = 0.3f
private const val PERCENT_SCALE = 100.0
private const val BUBBLE_TEXT_PADDING = 10
private const val CHAT_BUBBLE_CORNER = 16
private const val CHAT_INPUT_CORNER = 24
private const val ASK_INDICATOR_ALPHA = 0.28f
private const val LEDGER_INDICATOR_ALPHA = 0.28f
private const val HOME_INDICATOR_ALPHA = 0.28f
private const val BOTTOM_NAV_ELEVATION = 0
private const val BACKGROUND_COLOR_HEX = 0xFF131718
private const val BUDGET_ESTIMATE = 2800
private const val TREND_INDICATOR_SPACING = 8
private const val RECENT_ACTIVITY_MAX = 3

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        
        TransactionRepository.init(this)

        var keepSplash = true
        splashScreen.setKeepOnScreenCondition { keepSplash }
        
        lifecycleScope.launch {
            TransactionRepository.ensureSampleData()
            delay(SPLASH_DELAY.milliseconds)
            keepSplash = false
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = MinuBackground,
                    surface = MinuSurface,
                    primary = AccentSage,
                    onPrimary = Color.Black,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary,
                )
            ) {
                MinuVaultApp()
            }
        }
    }
}

@Composable
fun MinuVaultApp() {
    var currentScreen by remember { mutableStateOf(value = "home") }
    val chatViewModel: ChatViewModel = viewModel()

    Scaffold(
        bottomBar = { MinuBottomNav(currentScreen) { currentScreen = it } },
        containerColor = MinuBackground,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            TopPrivacyHeader()
            when (currentScreen) {
                "home" -> DashboardScreen { currentScreen = "ledger" }
                "ledger" -> LedgerScreen()
                "chat" -> ChatScreen(chatViewModel)
            }
        }
    }
}

@Composable
fun TopPrivacyHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("MinuVault", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
        Row(
            modifier = Modifier
                .border(1.dp, Color.White.copy(alpha = 0.09f), CircleShape)
                .background(Color.White.copy(alpha = 0.03f), CircleShape)
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(6.dp).background(AccentSage, CircleShape))
            Text(
                "ON-DEVICE · PRIVATE", 
                fontSize = 10.sp, 
                fontWeight = FontWeight.Bold, 
                color = TextSecondary, 
                letterSpacing = 0.5.sp,
            )
        }
    }
}

@Composable
fun DashboardScreen(onSeeAll: () -> Unit) {
    var thisMonthSpend by remember { mutableDoubleStateOf(0.0) }
    var lastMonthSpend by remember { mutableDoubleStateOf(0.0) }
    val transactions by TransactionRepository.getAllFlow().collectAsState(initial = emptyList())

    LaunchedEffect(transactions) {
        thisMonthSpend = TransactionRepository.getThisMonthSpend()
        lastMonthSpend = TransactionRepository.getLastMonthSpend()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DashboardHeroCard(thisMonthSpend, lastMonthSpend)

        Text("Spending Allocation", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        DashboardBreakdownCard(transactions)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Recent Activity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            TextButton(onClick = onSeeAll) {
                Text("See All", color = AccentSage, fontSize = 12.sp)
            }
        }
        
        transactions.take(RECENT_ACTIVITY_MAX).forEach { tx ->
            TransactionItem(tx)
        }
        
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun DashboardHeroCard(thisMonthSpend: Double, lastMonthSpend: Double) {
    val diff = lastMonthSpend - thisMonthSpend
    val diffPercent = if (lastMonthSpend > 0) (diff / lastMonthSpend) * PERCENT_SCALE else 0.0
    val isPositive = diff >= 0

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MinuSurface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ESTIMATED SPEND", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                Text("of $$BUDGET_ESTIMATE budget", fontSize = 12.sp, color = TextSecondary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                Text("%.0f".format(thisMonthSpend), fontSize = 46.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                val centsStr = "%.2f".format(thisMonthSpend).split(".")[1]
                Text(
                    ".$centsStr",
                    fontSize = 20.sp, 
                    fontWeight = FontWeight.Bold, 
                    color = TextSecondary, 
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            DashboardTrendIndicator(isPositive, diffPercent, lastMonthSpend)
        }
    }
}

@Composable
fun DashboardTrendIndicator(isPositive: Boolean, diffPercent: Double, lastMonthSpend: Double) {
    Row(
        verticalAlignment = Alignment.CenterVertically, 
        horizontalArrangement = Arrangement.spacedBy(TREND_INDICATOR_SPACING.dp),
    ) {
        Surface(
            color = (if (isPositive) PositiveGreen else NegativeRed).copy(alpha = 0.14f), 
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
                    tint = if (isPositive) PositiveGreen else NegativeRed,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "%.1f%%".format(kotlin.math.abs(diffPercent)), 
                    color = if (isPositive) PositiveGreen else NegativeRed, 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 12.sp,
                )
            }
        }
        val lastMonthText = "%.0f".format(lastMonthSpend)
        Text("vs last month ($$lastMonthText)", fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
fun DashboardBreakdownCard(transactions: List<Transaction>) {
    var breakdown by remember { mutableStateOf<Map<BudgetType, Double>>(emptyMap()) }
    
    LaunchedEffect(transactions) {
        breakdown = TransactionRepository.getBudgetTypeBreakdown()
    }
    
    val total = breakdown.values.sum()
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MinuSurface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BudgetTypeRow("Needs", breakdown[BudgetType.Needs] ?: 0.0, total, PositiveGreen)
            BudgetTypeRow("Wants", breakdown[BudgetType.Wants] ?: 0.0, total, AccentSage)
            BudgetTypeRow("Savings", breakdown[BudgetType.Savings] ?: 0.0, total, SavingsBlue)
        }
    }
}

@Composable
fun BudgetTypeRow(label: String, amount: Double, total: Double, color: Color) {
    val progress = if (total > 0) (amount / total).toFloat() else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = TextPrimary)
            Text("$${"%.0f".format(amount)}", fontSize = 12.sp, color = TextSecondary)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = color,
            trackColor = Color.White.copy(alpha = 0.05f),
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

@Composable
fun LedgerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf(value = "") }
    val allTransactions by TransactionRepository.getAllFlow().collectAsState(initial = emptyList())
    
    val transactions = allTransactions.filter { 
        it.title.contains(searchQuery, ignoreCase = true) || 
        it.merchant.contains(searchQuery, ignoreCase = true)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openInputStream(it)?.use { stream ->
                    val content = stream.bufferedReader().readText()
                    val parsed = StatementParser.parseCsv(content)
                    if (parsed.isNotEmpty()) {
                        TransactionRepository.insertTransactions(parsed)
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Ledger", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            IconButton(
                onClick = { filePicker.launch(arrayOf("text/comma-separated-values", "text/plain")) },
                modifier = Modifier.background(AccentSage.copy(alpha = SURFACE_COLOR_ALPHA), CircleShape),
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = "Import", tint = AccentSage)
            }
        }

        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            placeholder = { Text("Search transactions...", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
            shape = RoundedCornerShape(CHAT_BUBBLE_CORNER.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MinuSurface,
                unfocusedContainerColor = MinuSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = AccentSage,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )

        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            transactions.forEach { tx ->
                TransactionItem(tx)
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
            }
        }
    }
}

@Composable
fun TransactionItem(tx: Transaction) {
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
                color = MinuSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        tx.merchant.take(1).uppercase(), 
                        color = AccentSage, 
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tx.merchant, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    if (tx.notes != null) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.ChatBubbleOutline, 
                            contentDescription = "Has note", 
                            modifier = Modifier.size(12.dp),
                            tint = TextSecondary,
                        )
                    }
                }
                val dateStr = dateFormat.format(Date(tx.date))
                Text("$dateStr · ${tx.category}", color = TextSecondary, fontSize = 12.sp)
            }
        }
        val prefix = if (tx.budgetType == BudgetType.Income) "+" else "-"
        val amountText = "%.2f".format(tx.amount)
        Text(
            "$prefix$$amountText", 
            color = if (tx.budgetType == BudgetType.Income) PositiveGreen else TextPrimary, 
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val state by viewModel.uiState.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val currentId by viewModel.currentSessionId.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val messages = sessions.find { it.id == currentId }?.messages ?: emptyList()
    
    var showHistory by remember { mutableStateOf(value = false) }
    var textInput by remember { mutableStateOf(value = "") }
    val scrollState = rememberScrollState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).imePadding()) {
        ChatHeader(
            showHistory = showHistory, 
            sessionsCount = sessions.size, 
            isReady = (state is ChatUiState.Ready),
            onToggleHistory = { showHistory = !showHistory },
            onCreateNewChat = { viewModel.createNewChat() },
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            when {
                state is ChatUiState.ModelMissing -> ModelMissingView { viewModel.downloadModel() }
                state is ChatUiState.Downloading -> DownloadingView(downloadProgress ?: 0f)
                showHistory -> ChatHistoryList(
                    sessions = sessions, 
                    currentId = currentId, 
                    onSelect = { viewModel.selectSession(it); showHistory = false },
                    onDelete = { viewModel.deleteSession(it) },
                )
                else -> MessageList(
                    messages = messages, 
                    state = state, 
                    scrollState = scrollState,
                )
            }
        }

        if (!showHistory && (state !is ChatUiState.ModelMissing) && (state !is ChatUiState.Downloading)) {
            if (messages.isEmpty()) {
                SuggestedPrompts { textInput = it }
            }
            Spacer(modifier = Modifier.height(16.dp))
            ChatInputArea(
                textInput = textInput,
                onValueChange = { textInput = it },
                onSend = { viewModel.sendMessage(textInput); textInput = "" },
            )
        }
    }
}

@Composable
fun SuggestedPrompts(onSelect: (String) -> Unit) {
    val prompts = listOf(
        "How much did I spend on groceries this month?",
        "Compare my spending to last month.",
        "What is my biggest expense?",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Try asking:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        prompts.forEach { prompt ->
            Surface(
                onClick = { onSelect(prompt) },
                color = MinuSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
            ) {
                Text(
                    text = prompt, 
                    color = TextPrimary, 
                    modifier = Modifier.padding(12.dp), 
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
fun ChatHeader(
    showHistory: Boolean,
    sessionsCount: Int,
    isReady: Boolean,
    onToggleHistory: () -> Unit,
    onCreateNewChat: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(), 
        horizontalArrangement = Arrangement.SpaceBetween, 
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val title = if (showHistory) "Chat History" else "AI Vault Assistant"
            val sub = if (showHistory) "$sessionsCount saved sessions" else "Qwen 2.5B · Offline · Private"
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(sub, fontSize = 12.sp, color = TextSecondary)
        }
        
        Row {
            IconButton(onClick = onToggleHistory) {
                Icon(
                    if (showHistory) Icons.Default.Home else Icons.AutoMirrored.Filled.List, 
                    contentDescription = "Toggle History", 
                    tint = AccentSage,
                )
            }
            if (!showHistory && isReady) {
                IconButton(onClick = onCreateNewChat) {
                    Icon(Icons.Default.Add, contentDescription = "New Chat", tint = AccentSage)
                }
            }
        }
    }
}

@Composable
fun ModelMissingView(onDownload: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(), 
        horizontalAlignment = Alignment.CenterHorizontally, 
        verticalArrangement = Arrangement.Center,
    ) {
        Text("AI Model Missing", color = TextPrimary, fontWeight = FontWeight.Bold)
        Text("Size: ~2.1 GB", color = TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onDownload, colors = ButtonDefaults.buttonColors(containerColor = AccentSage)) {
            Text("Download Qwen 2.5 (2.1GB)", color = Color.Black)
        }
    }
}

@Composable
fun DownloadingView(progress: Float) {
    Column(
        modifier = Modifier.fillMaxSize(), 
        horizontalAlignment = Alignment.CenterHorizontally, 
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Downloading AI Model...", color = TextPrimary)
        Spacer(modifier = Modifier.height(16.dp))
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = AccentSage)
        val progressPercent = (progress * PERCENT_SCALE).toInt()
        Text("$progressPercent%", color = TextSecondary, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
fun ChatHistoryList(
    sessions: List<ChatSession>,
    currentId: String?,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), 
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (sessions.isEmpty()) {
            Text("No history yet.", color = TextSecondary, modifier = Modifier.padding(16.dp))
        }
        sessions.forEach { session ->
            Card(
                onClick = { onSelect(session.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (session.id == currentId) {
                        AccentSage.copy(alpha = SURFACE_COLOR_ALPHA)
                    } else {
                        MinuSurface
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(session.title, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                        val msgCount = session.messages.size
                        Text("$msgCount messages", color = TextSecondary, fontSize = 12.sp)
                    }
                    IconButton(onClick = { onDelete(session.id) }) {
                        val tint = NegativeRed.copy(alpha = DELETE_ICON_ALPHA)
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = tint)
                    }
                }
            }
        }
    }
}

@Composable
fun MessageList(
    messages: List<ChatMessage>,
    state: ChatUiState,
    scrollState: androidx.compose.foundation.ScrollState,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState), 
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (messages.isEmpty() && state is ChatUiState.Ready) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Start a new conversation...", color = TextSecondary)
            }
        }
        messages.forEach { msg -> ChatBubble(msg) }
        when (state) {
            is ChatUiState.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically, 
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = AccentSage, strokeWidth = 2.dp)
                Text("AI is thinking...", color = TextSecondary, fontSize = 12.sp)
            }
            is ChatUiState.Error -> Text("Error: ${state.message}", color = NegativeRed)
            else -> {}
        }
    }
}

@Composable
fun ChatInputArea(
    textInput: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(), 
        verticalAlignment = Alignment.CenterVertically, 
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextField(
            value = textInput,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Ask anything about your finances...", color = TextSecondary) },
            shape = RoundedCornerShape(CHAT_INPUT_CORNER.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MinuSurface,
                unfocusedContainerColor = MinuSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = AccentSage,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        IconButton(
            onClick = onSend, 
            modifier = Modifier.background(AccentSage, CircleShape),
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.Black)
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    Box(
        modifier = Modifier.fillMaxWidth(), 
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        val bubbleColor = if (message.isUser) {
            AccentSage.copy(alpha = SURFACE_COLOR_ALPHA)
        } else {
            MinuSurface
        }
        val borderColor = if (message.isUser) AccentSage.copy(alpha = CHAT_BORDER_ALPHA) else null
        val corner = CHAT_BUBBLE_CORNER.dp
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = corner, 
                topEnd = corner, 
                bottomStart = if (message.isUser) corner else 0.dp, 
                bottomEnd = if (message.isUser) 0.dp else corner,
            ),
            border = borderColor?.let { BorderStroke(1.dp, it) },
        ) {
            Text(
                text = message.text, 
                color = TextPrimary, 
                modifier = Modifier.padding(horizontal = 16.dp, vertical = BUBBLE_TEXT_PADDING.dp), 
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
fun MinuBottomNav(currentScreen: String, onNavigate: (String) -> Unit) {
    NavigationBar(
        containerColor = Color(BACKGROUND_COLOR_HEX), 
        contentColor = TextSecondary, 
        tonalElevation = BOTTOM_NAV_ELEVATION.dp,
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
            label = { Text("Home", fontSize = 11.sp) },
            selected = currentScreen == "home",
            onClick = { onNavigate("home") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = TextPrimary, 
                indicatorColor = AccentSage.copy(alpha = HOME_INDICATOR_ALPHA),
            ),
        )
        NavigationBarItem(
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Transactions") },
            label = { Text("Transactions", fontSize = 11.sp) },
            selected = currentScreen == "ledger",
            onClick = { onNavigate("ledger") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = TextPrimary, 
                indicatorColor = AccentSage.copy(alpha = LEDGER_INDICATOR_ALPHA),
            ),
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Ask") },
            label = { Text("Ask", fontSize = 11.sp) },
            selected = currentScreen == "chat",
            onClick = { onNavigate("chat") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = TextPrimary, 
                indicatorColor = AccentSage.copy(alpha = ASK_INDICATOR_ALPHA),
            ),
        )
    }
}
