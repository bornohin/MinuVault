package com.example.minuvault.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minuvault.ModelManager
import com.example.minuvault.ModelSpec
import com.example.minuvault.ModelState
import com.example.minuvault.ui.components.MinuCard
import com.example.minuvault.ui.theme.MinuTheme

private const val BYTES_PER_MB = 1024f * 1024f
private const val PERCENT = 100

/**
 * Dedicated FTUE screen for installing an on-device AI model. Any one model
 * is enough to unlock the assistant; more can be added later in Settings.
 */
@Composable
fun ModelSetupScreen(onContinue: () -> Unit) {
    val c = MinuTheme.palette
    val states by ModelManager.states.collectAsState()
    val anyReady = states.values.any { it is ModelState.Ready }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(c.accent.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = c.accent, modifier = Modifier.size(34.dp))
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            "Set up your private AI",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Pick a model to run on this phone. One download is enough — " +
                "smaller models answer faster, bigger ones answer better. " +
                "After the download, everything runs fully offline.",
            fontSize = 14.sp,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 21.sp,
        )
        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ModelManager.models.forEach { spec ->
                ModelChoiceCard(spec, states[spec.id] ?: ModelState.Checking)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        if (anyReady) {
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
        } else {
            TextButton(onClick = onContinue) {
                Text("Not now — I'll track expenses without AI", color = c.textSecondary, fontSize = 13.sp)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ModelChoiceCard(spec: ModelSpec, state: ModelState) {
    val c = MinuTheme.palette
    MinuCard(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 18.dp, vertical = 14.dp,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.padding(end = 10.dp)) {
                Text(spec.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.textPrimary)
                Text(spec.sizeLabel, fontSize = 11.5.sp, color = c.textTertiary)
            }
            ModelChoiceAction(spec, state)
        }
        Text(
            spec.description,
            fontSize = 12.sp,
            color = c.textSecondary,
            lineHeight = 17.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (state is ModelState.Downloading) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = c.accent,
                trackColor = c.outline,
                strokeCap = StrokeCap.Round,
            )
            val downloadedMb = state.downloadedBytes / BYTES_PER_MB
            val totalMb = state.totalBytes / BYTES_PER_MB
            val label = if (state.totalBytes > 0) {
                "%.0f MB of %.0f MB · %d%%".format(downloadedMb, totalMb, (state.progress * PERCENT).toInt())
            } else {
                "%.0f MB downloaded".format(downloadedMb)
            }
            Text(label, fontSize = 11.5.sp, color = c.textSecondary, modifier = Modifier.padding(top = 6.dp))
        }
        if (state is ModelState.Error) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Icon(
                    Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = c.negative,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(state.message, color = c.negative, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun ModelChoiceAction(spec: ModelSpec, state: ModelState) {
    val c = MinuTheme.palette
    when (state) {
        is ModelState.Ready -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = c.positive,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(5.dp))
            Text("Installed", color = c.positive, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        is ModelState.Downloading -> TextButton(onClick = { ModelManager.cancelDownload(spec.id) }) {
            Text("Pause", color = c.negative, fontSize = 12.sp)
        }
        else -> Button(
            onClick = { ModelManager.startDownload(spec.id) },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = c.accent.copy(alpha = 0.16f),
                contentColor = c.accent,
            ),
        ) {
            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(if (state is ModelState.Error) "Retry" else "Get", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
