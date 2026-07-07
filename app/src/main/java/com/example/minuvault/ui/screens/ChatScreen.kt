package com.example.minuvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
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

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val state by viewModel.uiState.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val currentId by viewModel.currentSessionId.collectAsState()
    val messages = sessions.find { it.id == currentId }?.messages ?: emptyList()

    var showHistory by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }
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
private fun SuggestedPrompts(onSelect: (String) -> Unit) {
    val c = MinuTheme.palette
    val prompts = listOf(
        "How much did I spend on groceries this month?",
        "Compare my spending to last month.",
        "What is my biggest expense?",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Try asking:", color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        prompts.forEach { prompt ->
            Surface(
                onClick = { onSelect(prompt) },
                color = c.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.outline),
            ) {
                Text(
                    text = prompt,
                    color = c.textPrimary,
                    modifier = Modifier.padding(12.dp),
                    fontSize = 13.sp,
                )
            }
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val title = if (showHistory) "Chat History" else "AI Vault Assistant"
            val sub = if (showHistory) "$sessionsCount saved sessions" else "Qwen 2.5 · Offline · Private"
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
            Text(sub, fontSize = 12.sp, color = c.textSecondary)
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
        Text(
            "One-time download (${ModelManager.MODEL_SIZE_LABEL}) — runs fully offline afterwards.",
            color = c.textSecondary,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onDownload,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
        ) {
            Text("Download AI Model", fontWeight = FontWeight.Bold)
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (messages.isEmpty() && state is ChatUiState.Ready) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Start a new conversation...", color = c.textSecondary)
            }
        }
        messages.forEach { msg -> ChatBubble(msg) }
        when (state) {
            is ChatUiState.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = c.accent, strokeWidth = 2.dp)
                Text("AI is thinking...", color = c.textSecondary, fontSize = 12.sp)
            }
            is ChatUiState.Error -> Text("Error: ${state.message}", color = c.negative)
            else -> {}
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextField(
            value = textInput,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Ask anything about your finances...", color = c.textSecondary) },
            shape = RoundedCornerShape(24.dp),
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
            modifier = Modifier.background(c.accent, CircleShape),
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = c.onAccent)
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val c = MinuTheme.palette
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        val bubbleColor = if (message.isUser) {
            c.accent.copy(alpha = 0.12f)
        } else {
            c.surface
        }
        val borderColor = if (message.isUser) c.accent.copy(alpha = 0.3f) else null
        val corner = 16.dp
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
                color = c.textPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                fontSize = 15.sp,
            )
        }
    }
}
