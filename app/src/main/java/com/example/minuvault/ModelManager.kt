package com.example.minuvault

import android.content.Context
import android.util.Log
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class ModelState {
    /** Startup check (or legacy-file migration) still running. */
    data object Checking : ModelState()
    data object Missing : ModelState()
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : ModelState()
    data object Ready : ModelState()
    data class Error(val message: String) : ModelState()
}

/** How the model expects its conversation formatted. */
enum class PromptTemplate { ChatML, Phi3, Gemma, PlainText }

/** Which on-device engine executes the model. */
enum class InferenceRuntime { LlamaCpp, MediaPipe, GeminiNano }

/**
 * A downloadable on-device model. GGUF models run through the llama.cpp
 * bridge on the CPU; LiteRT `.task` bundles run through MediaPipe with GPU
 * acceleration. Smaller models trade answer quality for faster responses.
 */
data class ModelSpec(
    val id: String,
    val displayName: String,
    /** Short label for the status badge, e.g. "QWEN 2.5 · 1.5B". */
    val badgeLabel: String,
    val fileName: String,
    val url: String,
    val sizeLabel: String,
    val description: String,
    val template: PromptTemplate,
    val runtime: InferenceRuntime = InferenceRuntime.LlamaCpp,
)

/**
 * Owns the lifecycle of every supported GGUF model: presence checks in
 * [Context.getFilesDir], secure (HTTPS-only, integrity-checked) downloads
 * with resume support, deletion, and the user's active-model selection.
 */
object ModelManager {
    val models = listOf(
        ModelSpec(
            id = "gemini-nano",
            displayName = "Gemini Nano · On-Device",
            badgeLabel = "GEMINI NANO",
            // AICore owns the model; nothing is fetched via ModelManager's
            // HTTPS downloader or stored under this file name.
            fileName = "",
            url = "",
            sizeLabel = "Managed by Android",
            description = "Google's system on-device model via AICore. No download " +
                "through this app — availability depends on your phone's AICore support.",
            template = PromptTemplate.PlainText,
            runtime = InferenceRuntime.GeminiNano,
        ),
        ModelSpec(
            id = "gemma3-1b-gpu",
            displayName = "Gemma 3 · 1B · GPU",
            badgeLabel = "GEMMA 3 · GPU",
            fileName = "gemma3-1b-it-int4.task",
            // Gated repo: downloading in-app requires a Hugging Face login,
            // so this generally must be side-loaded after accepting the
            // Gemma license. Kept for completeness.
            url = "https://huggingface.co/litert-community/Gemma3-1B-IT/resolve/main/" +
                "gemma3-1b-it-int4.task",
            sizeLabel = "~530 MB",
            description = "Google's Gemma 3 on the phone's GPU — the fastest option. " +
                "Requires accepting the Gemma license on Hugging Face.",
            template = PromptTemplate.Gemma,
            runtime = InferenceRuntime.MediaPipe,
        ),
        ModelSpec(
            id = "qwen2.5-1.5b",
            displayName = "Qwen 2.5 · 1.5B",
            badgeLabel = "QWEN 2.5 · 1.5B",
            fileName = "qwen2.5-1.5b.gguf",
            url = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/" +
                "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            sizeLabel = "~1.1 GB",
            description = "Fastest answers. Good for quick category and total questions.",
            template = PromptTemplate.ChatML,
        ),
        ModelSpec(
            id = "qwen2.5-3b",
            displayName = "Qwen 2.5 · 3B",
            badgeLabel = "QWEN 2.5 · 3B",
            fileName = "qwen2.5-3b.gguf",
            url = "https://huggingface.co/Qwen/Qwen2.5-3B-Instruct-GGUF/resolve/main/" +
                "qwen2.5-3b-instruct-q4_k_m.gguf",
            sizeLabel = "~2.0 GB",
            description = "Balanced quality and speed. The original MinuVault model.",
            template = PromptTemplate.ChatML,
        ),
        ModelSpec(
            id = "phi-3-mini",
            displayName = "Phi-3 Mini · 3.8B",
            badgeLabel = "PHI-3 · 3.8B",
            fileName = "phi-3-mini.gguf",
            url = "https://huggingface.co/microsoft/Phi-3-mini-4k-instruct-gguf/resolve/main/" +
                "Phi-3-mini-4k-instruct-q4.gguf",
            sizeLabel = "~2.3 GB",
            description = "Highest answer quality, slowest. Microsoft's reasoning-tuned mini model.",
            template = PromptTemplate.Phi3,
        ),
        ModelSpec(
            id = "gemma-2-2b-it-GGUF",
            displayName = "Gemma 2 · 2B",
            badgeLabel = "GEMMA 2 · 2B",
            fileName = "gemma-2-2b-it-Q4_K_M.gguf",
            url = "https://huggingface.co/bartowski/gemma-2-2b-it-GGUF/resolve/main/gemma-2-2b-it-Q4_K_M.gguf",
            sizeLabel = "~1.7 GB",
            description = "Google's ultra-efficient 2B model. Great for most tasks on mobile.",
            template = PromptTemplate.Gemma,
        ),
    )

    private const val TAG = "ModelManager"
    private const val DEFAULT_MODEL_ID = "qwen2.5-3b"
    private const val LEGACY_FILE_NAME = "qwen2.5-3b-instruct-q4_k_m.gguf"
    private const val CONNECT_TIMEOUT_MS = 15000
    private const val READ_TIMEOUT_MS = 30000
    private const val BUFFER_SIZE = 256 * 1024
    private const val PROGRESS_UPDATE_BYTES = 4L * 1024 * 1024
    private const val HTTP_OK = 200
    private const val HTTP_PARTIAL = 206
    private val GGUF_MAGIC = byteArrayOf(0x47, 0x47, 0x55, 0x46) // "GGUF"
    private val ZIP_MAGIC = byteArrayOf(0x50, 0x4B) // "PK" — .task bundles are zip archives
    private const val HEADER_PROBE_BYTES = 16

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadJobs = mutableMapOf<String, Job>()

    private lateinit var filesDir: File

    private val _states = MutableStateFlow<Map<String, ModelState>>(
        models.associate { it.id to ModelState.Checking }
    )

    /** Per-model install/download state, keyed by [ModelSpec.id]. */
    val states: StateFlow<Map<String, ModelState>> = _states.asStateFlow()

    private val _activeModelId = MutableStateFlow(DEFAULT_MODEL_ID)
    val activeModelId: StateFlow<String> = _activeModelId.asStateFlow()

    /** State of the currently selected model — what the chat engine runs on. */
    val state: StateFlow<ModelState> =
        combine(_states, _activeModelId) { all, active -> all[active] ?: ModelState.Missing }
            .stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, ModelState.Checking)

    val activeSpec: ModelSpec
        get() = spec(_activeModelId.value)

    val activeModelFile: File
        get() = fileFor(activeSpec)

    fun spec(id: String): ModelSpec = models.first { it.id == id }

    fun fileFor(spec: ModelSpec): File = File(filesDir, spec.fileName)

    private fun partFileFor(spec: ModelSpec): File = File(filesDir, "${spec.fileName}.part")

    fun init(context: Context) {
        if (::filesDir.isInitialized) return
        filesDir = context.applicationContext.filesDir
        // Saved ids can go stale when the catalog changes between versions.
        _activeModelId.value = SettingsRepository.readActiveModelId()
            ?.takeIf { saved -> models.any { it.id == saved } }
            ?: DEFAULT_MODEL_ID
        val legacy = context.getExternalFilesDir(null)?.let { File(it, LEGACY_FILE_NAME) }
        val qwen3b = spec(DEFAULT_MODEL_ID)
        if (!fileFor(qwen3b).exists() && legacy?.exists() == true) {
            scope.launch { migrateLegacyModel(legacy, qwen3b) }
        } else {
            refreshAll()
        }
        scope.launch { refreshGeminiNanoStatus() }
    }

    /** Re-checks every model file on disk and updates [states]. */
    fun refreshAll() {
        _states.value = models.associate { spec ->
            val current = _states.value[spec.id]
            spec.id to when {
                current is ModelState.Downloading -> current
                // Gemini Nano has no file on disk; its own async check owns this state.
                spec.runtime == InferenceRuntime.GeminiNano -> current ?: ModelState.Checking
                fileFor(spec).exists() && fileFor(spec).length() > 0 -> ModelState.Ready
                else -> ModelState.Missing
            }
        }
        // Self-heal a stale selection: if the chosen model isn't on disk but
        // another one is, use the installed one instead of gating the app.
        if (_states.value[_activeModelId.value] is ModelState.Missing) {
            _states.value.entries
                .firstOrNull { it.value is ModelState.Ready }
                ?.let { setActiveModel(it.key) }
        }
    }

    /** Queries AICore directly — Gemini Nano isn't a file this class downloads. */
    private suspend fun refreshGeminiNanoStatus() {
        val spec = models.first { it.runtime == InferenceRuntime.GeminiNano }
        val newState = runCatching {
            when (Generation.getClient().checkStatus()) {
                FeatureStatus.AVAILABLE -> ModelState.Ready
                FeatureStatus.UNAVAILABLE ->
                    ModelState.Error("Gemini Nano isn't available on this device")
                else -> ModelState.Missing // downloadable/downloading -> show a "Get" button
            }
        }.getOrElse { ModelState.Error(it.message ?: "Could not reach AICore") }
        update(spec.id, newState)
    }

    private fun update(id: String, newState: ModelState) {
        _states.value = _states.value.toMutableMap().apply { put(id, newState) }
    }

    /** Selects which installed model the chat engine should use. */
    fun setActiveModel(id: String) {
        if (models.none { it.id == id }) return
        _activeModelId.value = id
        SettingsRepository.saveActiveModelId(id)
    }

    /** Moves a model downloaded by older builds (external storage, HF filename) into filesDir. */
    private fun migrateLegacyModel(legacy: File, spec: ModelSpec) {
        val target = fileFor(spec)
        runCatching {
            if (!legacy.renameTo(target)) {
                // Different mount points: stream-copy, then remove the original.
                legacy.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                legacy.delete()
            }
        }.onFailure {
            Log.w(TAG, "Legacy model migration failed", it)
            target.delete()
        }
        refreshAll()
    }

    fun startDownload(id: String) {
        val spec = spec(id)
        if (_states.value[id] is ModelState.Downloading) return
        downloadJobs[id] = scope.launch {
            try {
                if (spec.runtime == InferenceRuntime.GeminiNano) {
                    runGeminiNanoDownload(spec)
                } else {
                    runDownload(spec)
                }
            } catch (e: IOException) {
                Log.e(TAG, "Model download failed: $id", e)
                update(id, ModelState.Error(e.message ?: "Download failed"))
            } catch (e: GenAiException) {
                Log.e(TAG, "AICore download failed: $id", e)
                update(id, ModelState.Error(e.message ?: "Download failed"))
            }
        }
    }

    /** Drives AICore's own model fetch instead of ModelManager's HTTPS downloader. */
    private suspend fun runGeminiNanoDownload(spec: ModelSpec) {
        update(spec.id, ModelState.Downloading(0f, 0L, 0L))
        Generation.getClient().download().collect { status ->
            when (status) {
                is DownloadStatus.DownloadStarted ->
                    update(spec.id, ModelState.Downloading(0f, 0L, status.bytesToDownload))
                is DownloadStatus.DownloadProgress -> {
                    val total = (_states.value[spec.id] as? ModelState.Downloading)?.totalBytes ?: 0L
                    val progress = if (total > 0) status.totalBytesDownloaded.toFloat() / total else 0f
                    update(
                        spec.id,
                        ModelState.Downloading(progress, status.totalBytesDownloaded, total),
                    )
                }
                is DownloadStatus.DownloadFailed -> throw status.e
                is DownloadStatus.DownloadCompleted -> update(spec.id, ModelState.Ready)
            }
        }
    }

    fun cancelDownload(id: String) {
        downloadJobs.remove(id)?.cancel()
        val spec = spec(id)
        if (spec.runtime == InferenceRuntime.GeminiNano) {
            update(id, ModelState.Missing)
            return
        }
        // The .part file is kept so the next attempt resumes where it stopped.
        update(id, if (fileFor(spec).exists()) ModelState.Ready else ModelState.Missing)
    }

    fun deleteModel(id: String) {
        cancelDownload(id)
        val spec = spec(id)
        if (spec.runtime == InferenceRuntime.GeminiNano) {
            // Nothing local to remove -- AICore owns the model, not this app.
            update(id, ModelState.Missing)
            if (_activeModelId.value == id) {
                _states.value.entries
                    .firstOrNull { it.value is ModelState.Ready }
                    ?.let { setActiveModel(it.key) }
            }
            return
        }
        fileFor(spec).delete()
        partFileFor(spec).delete()
        update(id, ModelState.Missing)
        // Keep the chat working: fall back to any other installed model.
        if (_activeModelId.value == id) {
            _states.value.entries
                .firstOrNull { it.value is ModelState.Ready }
                ?.let { setActiveModel(it.key) }
        }
    }

    private fun openConnection(spec: ModelSpec, resumeFrom: Long): HttpURLConnection {
        val url = URL(spec.url)
        require(url.protocol == "https") { "Model must be fetched over HTTPS" }
        val connection = url.openConnection() as HttpsURLConnection
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        connection.instanceFollowRedirects = true
        if (resumeFrom > 0) {
            connection.setRequestProperty("Range", "bytes=$resumeFrom-")
        }
        return connection
    }

    private suspend fun runDownload(spec: ModelSpec) {
        val partFile = partFileFor(spec)
        var resumeFrom = if (partFile.exists()) partFile.length() else 0L
        update(spec.id, ModelState.Downloading(0f, resumeFrom, 0L))

        val connection = openConnection(spec, resumeFrom)
        try {
            when (connection.responseCode) {
                HTTP_PARTIAL -> Unit
                HTTP_OK -> resumeFrom = 0L // Server ignored the Range header; start over.
                else -> throw IOException("Server returned HTTP ${connection.responseCode}")
            }
            val totalBytes = connection.contentLengthLong.let { if (it > 0) it + resumeFrom else 0L }
            Log.d(TAG, "Starting download: ${spec.id}, resumeFrom: $resumeFrom, totalBytes: $totalBytes")
            copyBody(spec, connection, resumeFrom, totalBytes)
            finalizeDownload(spec, totalBytes)
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun copyBody(
        spec: ModelSpec,
        connection: HttpURLConnection,
        startAt: Long,
        totalBytes: Long,
    ) {
        RandomAccessFile(partFileFor(spec), "rw").use { output ->
            output.setLength(startAt)
            output.seek(startAt)
            connection.inputStream.use { input ->
                copyStream(spec, input, output, startAt, totalBytes)
            }
        }
    }

    private suspend fun copyStream(
        spec: ModelSpec,
        input: java.io.InputStream,
        output: RandomAccessFile,
        startAt: Long,
        totalBytes: Long,
    ) {
        var downloaded = startAt
        var lastReported = 0L
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            kotlin.coroutines.coroutineContext.ensureActive()
            val read = input.read(buffer)
            if (read == -1) {
                if (totalBytes > 0 && downloaded < totalBytes) {
                    throw IOException("Connection closed prematurely ($downloaded / $totalBytes bytes)")
                }
                break
            }
            output.write(buffer, 0, read)
            downloaded += read
            if (downloaded - lastReported >= PROGRESS_UPDATE_BYTES) {
                lastReported = downloaded
                val progress = if (totalBytes > 0) downloaded.toFloat() / totalBytes else 0f
                update(spec.id, ModelState.Downloading(progress, downloaded, totalBytes))
            }
        }
    }

    private fun finalizeDownload(spec: ModelSpec, expectedBytes: Long) {
        val partFile = partFileFor(spec)
        val problem = when {
            expectedBytes > 0 && partFile.length() < expectedBytes ->
                "Connection lost before the download finished"
            !hasValidMagic(spec, partFile) -> {
                partFile.delete()
                "Downloaded file is not a valid model for this runtime"
            }
            else -> null
        }
        if (problem != null) throw IOException(problem)
        val target = fileFor(spec)
        target.delete()
        if (!partFile.renameTo(target)) {
            throw IOException("Could not finalize the model file")
        }
        update(spec.id, ModelState.Ready)
        // First installed model becomes active automatically.
        if (_states.value[_activeModelId.value] !is ModelState.Ready) {
            setActiveModel(spec.id)
        }
    }

    private fun hasValidMagic(spec: ModelSpec, file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val header = ByteArray(HEADER_PROBE_BYTES)
            val read = input.read(header)
            when (spec.runtime) {
                InferenceRuntime.LlamaCpp ->
                    read >= GGUF_MAGIC.size && header.copyOf(GGUF_MAGIC.size).contentEquals(GGUF_MAGIC)
                // .task bundles are zip archives, sometimes with a small
                // prefix before the "PK" signature — scan the probe window.
                InferenceRuntime.MediaPipe -> (0..read - ZIP_MAGIC.size).any { offset ->
                    header[offset] == ZIP_MAGIC[0] && header[offset + 1] == ZIP_MAGIC[1]
                }
                // Never reached: Gemini Nano downloads through AICore
                // (runGeminiNanoDownload), not this file-based path.
                InferenceRuntime.GeminiNano -> false
            }
        }
    }.getOrDefault(false)
}
