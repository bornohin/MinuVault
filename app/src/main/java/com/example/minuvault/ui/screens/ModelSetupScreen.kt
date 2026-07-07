package com.example.minuvault.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.ModelManager
import com.example.minuvault.ModelState
import com.example.minuvault.ui.theme.MinuTheme

private const val BYTES_PER_MB = 1024f * 1024f
private const val PERCENT = 100

/**
 * Dedicated FTUE screen for fetching the on-device AI model
 * (qwen2.5-3b.gguf) into the app's private files directory.
 */
@Composable
fun ModelSetupScreen(onContinue: () -> Unit) {
    val c = MinuTheme.palette
    val state by ModelManager.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(96.dp)
                .background(c.accent.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = c.accent, modifier = Modifier.size(40.dp))
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            "Set up your private AI",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "MinuVault uses a local AI model to answer questions about your money. " +
                "This is a one-time download — after it finishes, the AI runs fully " +
                "offline and your data never leaves this device.",
            fontSize = 14.sp,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 21.sp,
        )
        Spacer(modifier = Modifier.height(24.dp))

        ModelInfoCard()
        Spacer(modifier = Modifier.height(24.dp))

        AnimatedContent(
            targetState = state,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "modelSetupState",
        ) { modelState ->
            ModelSetupActions(modelState, onContinue)
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ModelInfoCard() {
    val c = MinuTheme.palette
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoRow("Model", "Qwen 2.5 · 3B Instruct")
            InfoRow("File", ModelManager.MODEL_FILE_NAME)
            InfoRow("Download size", ModelManager.MODEL_SIZE_LABEL)
            InfoRow("Storage", "Private app storage only")
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val c = MinuTheme.palette
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = c.textSecondary)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
    }
}

@Composable
private fun ModelSetupActions(state: ModelState, onContinue: () -> Unit) {
    when (state) {
        is ModelState.Missing -> MissingActions(onContinue)
        is ModelState.Downloading -> DownloadingActions(state, onContinue)
        is ModelState.Ready -> ReadyActions(onContinue)
        is ModelState.Error -> ErrorActions(state.message, onContinue)
        is ModelState.Checking -> CircularProgressIndicator(color = MinuTheme.palette.accent)
    }
}

@Composable
private fun MissingActions(onSkip: () -> Unit) {
    val c = MinuTheme.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = { ModelManager.startDownload() },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
        ) {
            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Download AI Model", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onSkip) {
            Text("Not now — I'll track expenses without AI", color = c.textSecondary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun DownloadingActions(state: ModelState.Downloading, onContinue: () -> Unit) {
    val c = MinuTheme.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = c.accent,
            trackColor = c.outline,
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        Spacer(modifier = Modifier.height(10.dp))
        val downloadedMb = state.downloadedBytes / BYTES_PER_MB
        val totalMb = state.totalBytes / BYTES_PER_MB
        val label = if (state.totalBytes > 0) {
            "%.0f MB of %.0f MB · %d%%".format(downloadedMb, totalMb, (state.progress * PERCENT).toInt())
        } else {
            "%.0f MB downloaded".format(downloadedMb)
        }
        Text(label, fontSize = 13.sp, color = c.textSecondary)
        Row {
            TextButton(onClick = { ModelManager.cancelDownload() }) {
                Text("Pause", color = c.negative)
            }
            TextButton(onClick = onContinue) {
                Text("Continue in background", color = c.textSecondary)
            }
        }
    }
}

@Composable
private fun ReadyActions(onContinue: () -> Unit) {
    val c = MinuTheme.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = c.positive)
            Spacer(modifier = Modifier.size(8.dp))
            Text("AI model ready", color = c.positive, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
        ) {
            Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ErrorActions(message: String, onSkip: () -> Unit) {
    val c = MinuTheme.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = c.negative)
            Spacer(modifier = Modifier.size(8.dp))
            Text(message, color = c.negative, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { ModelManager.startDownload() },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
        ) {
            Text("Retry Download", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onSkip) {
            Text("Skip for now", color = c.textSecondary, fontSize = 13.sp)
        }
    }
}
