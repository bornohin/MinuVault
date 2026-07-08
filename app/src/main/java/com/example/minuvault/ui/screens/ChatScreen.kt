package com.example.minuvault.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.ChatMessage
import com.example.minuvault.ChatSession
import com.example.minuvault.ChatUiState
import com.example.minuvault.ChatViewModel
import com.example.minuvault.ModelManager
import com.example.minuvault.ui.theme.MinuTheme

private const val PERCENT_SCALE = 100
private const val MS_PER_SECOND = 1000.0
private const val USER_BUBBLE_BLEND = 0.30f
private const val DOT_COUNT = 3
private const val DOT_PERIOD_MS = 1100
private const val DOT_STAGGER_MS = 150
private const val DOT_MIN_ALPHA = 0.25f
private const val DOT_LIFT_DP = 3
private const val AI_TEXT_WIDTH_FRACTION = 0.92f

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val state by viewModel.uiState.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val currentId by viewModel.currentSessionId.collectAsState()
    val messages = sessions.find { it.id == currentId }?.messages ?: emptyList()

    var showHistory by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    LaunchedEffect(messages.size, state is ChatUiState.Loading) {
        if (messages.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).imePadding()) {
        ChatHeader(
            showHistory = showHistory,
            sessionsCount = sessions.size,
            isReady = (state is ChatUiState.Ready),
            onToggleHistory = { showHistory = !showHistory },
            onCreateNewChat = { viewModel.createNewChat() },
        )

        Box(modifier = Modifier.weight(1f)) {
            when {
                state is ChatUiState.ModelMissing -> ModelMissingView { viewModel.downloadModel() }
                state is ChatUiState.Downloading ->
                    DownloadingView((state as ChatUiState.Downloading).progress)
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
            SuggestionChips(enabled = state is ChatUiState.Ready) { viewModel.sendMessage(it) }
            ChatInputArea(
                textInput = textInput,
                onValueChange = { textInput = it },
                onSend = { viewModel.sendMessage(textInput); textInput = "" },
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ChatHeader(
    showHistory: Boolean,
    sessionsCount: Int,
    isReady: Boolean,
    onToggleHistory: () -> Unit,
    onCreateNewChat: () -> Unit,
) {
    val c = MinuTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val title = if (showHistory) "Chat History" else "AI Vault Assistant"
            val activeId by ModelManager.activeModelId.collectAsState()
            val sub = if (showHistory) {
                "$sessionsCount saved sessions"
            } else {
                "${ModelManager.spec(activeId).displayName} · runs on your phone"
            }
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
            Text(sub, fontSize = 12.sp, color = c.textTertiary)
        }
        Row {
            IconButton(onClick = onToggleHistory) {
                Icon(
                    if (showHistory) Icons.Default.Home else Icons.AutoMirrored.Filled.List,
                    contentDescription = "Toggle History",
                    tint = c.accent,
                )
            }
            if (!showHistory && isReady) {
                IconButton(onClick = onCreateNewChat) {
                    Icon(Icons.Default.Add, contentDescription = "New Chat", tint = c.accent)
                }
            }
        }
    }
}

@Composable
private fun SuggestionChips(enabled: Boolean, onAsk: (String) -> Unit) {
    val c = MinuTheme.palette
    val prompts = listOf(
        "Biggest expense this month?",
        "How's my 50/30/20?",
        "Compare my spending to last month.",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        prompts.forEach { prompt ->
            Text(
                prompt,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = c.textSecondary,
                modifier = Modifier
                    .border(1.dp, c.cardBorder, CircleShape)
                    .background(c.textPrimary.copy(alpha = 0.03f), CircleShape)
                    .clickable(enabled = enabled) { onAsk(prompt) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun ModelMissingView(onDownload: () -> Unit) {
    val c = MinuTheme.palette
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = c.accent, modifier = Modifier.size(36.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("AI model not installed", color = c.textPrimary, fontWeight = FontWeight.Bold)
        val spec = ModelManager.activeSpec
        Text(
            "One-time download (${spec.sizeLabel}) — runs fully offline afterwards.",
            color = c.textSecondary,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onDownload,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
        ) {
            Text("Download ${spec.displayName}", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DownloadingView(progress: Float) {
    val c = MinuTheme.palette
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Downloading AI Model...", color = c.textPrimary)
        Spacer(modifier = Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = c.accent,
            trackColor = c.outline,
        )
        val progressPercent = (progress * PERCENT_SCALE).toInt()
        Text("$progressPercent%", color = c.textSecondary, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ChatHistoryList(
    sessions: List<ChatSession>,
    currentId: String?,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val c = MinuTheme.palette
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (sessions.isEmpty()) {
            Text("No history yet.", color = c.textSecondary, modifier = Modifier.padding(16.dp))
        }
        sessions.forEach { session ->
            Card(
                onClick = { onSelect(session.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (session.id == currentId) {
                        c.accent.copy(alpha = 0.12f)
                    } else {
                        c.surface
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(session.title, color = c.textPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                        val msgCount = session.messages.size
                        Text("$msgCount messages", color = c.textSecondary, fontSize = 12.sp)
                    }
                    IconButton(onClick = { onDelete(session.id) }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = c.negative.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageList(
    messages: List<ChatMessage>,
    state: ChatUiState,
    scrollState: ScrollState,
) {
    val c = MinuTheme.palette
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (messages.isEmpty() && state is ChatUiState.Ready) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Ask anything about your money — it never leaves this phone.",
                    color = c.textSecondary,
                    fontSize = 13.sp,
                )
            }
        }
        messages.forEach { msg -> ChatBubble(msg) }
        when (state) {
            is ChatUiState.Loading -> ThinkingDots()
            is ChatUiState.Error -> Text("Error: ${state.message}", color = c.negative, fontSize = 13.sp)
            else -> {}
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun ThinkingDots() {
    val c = MinuTheme.palette
    val transition = rememberInfiniteTransition(label = "thinking")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 6.dp)) {
        repeat(DOT_COUNT) { index ->
            val phase by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(DOT_PERIOD_MS, delayMillis = index * DOT_STAGGER_MS, easing = LinearEasing),
                    RepeatMode.Restart,
                ),
                label = "dot$index",
            )
            val lift = kotlin.math.sin(phase * Math.PI).toFloat()
            Box(
                modifier = Modifier
                    .offset(y = (-DOT_LIFT_DP * lift).dp)
                    .size(7.dp)
                    .background(
                        c.accent.copy(alpha = DOT_MIN_ALPHA + (1f - DOT_MIN_ALPHA) * lift),
                        CircleShape,
                    ),
            )
        }
    }
}

/** Minimal markdown: renders **bold** spans inside model output. */
private fun markdownLite(text: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    val bold = Regex("""\*\*(.+?)\*\*""")
    bold.findAll(text).forEach { match ->
        append(text.substring(cursor, match.range.first))
        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
        append(match.groupValues[1])
        pop()
        cursor = match.range.last + 1
    }
    append(text.substring(cursor))
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val c = MinuTheme.palette
    if (message.isUser) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = message.text,
                color = c.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .background(
                        lerp(c.surfaceElevated, c.accent, USER_BUBBLE_BLEND),
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 5.dp),
                    )
                    .padding(horizontal = 15.dp, vertical = 11.dp),
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = markdownLite(message.text),
                color = c.textPrimary,
                fontSize = 13.5.sp,
                lineHeight = 21.sp,
                modifier = Modifier.fillMaxWidth(AI_TEXT_WIDTH_FRACTION),
            )
            message.durationMs?.let {
                Text(
                    "Answered in %.1fs · processed on-device".format(it / MS_PER_SECOND),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textFaint,
                )
            }
        }
    }
}

@Composable
private fun ChatInputArea(
    textInput: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    val c = MinuTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        TextField(
            value = textInput,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .border(1.dp, c.cardBorder, CircleShape),
            placeholder = { Text("Ask about your spending…", color = c.textTertiary, fontSize = 13.5.sp) },
            shape = CircleShape,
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
        IconButton(
            onClick = onSend,
            modifier = Modifier
                .size(46.dp)
                .background(c.accent, CircleShape),
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = c.onAccent)
        }
    }
}
