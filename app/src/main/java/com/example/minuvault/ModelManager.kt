package com.example.minuvault

import android.content.Context
import android.util.Log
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

/**
 * Owns the on-device GGUF model lifecycle: presence check in [Context.getFilesDir],
 * secure (HTTPS-only, integrity-checked) download with resume support, and
 * deletion. The model file is always named exactly [MODEL_FILE_NAME].
 */
object ModelManager {
    const val MODEL_FILE_NAME = "qwen2.5-3b.gguf"
    const val MODEL_SIZE_LABEL = "~2.0 GB"

    private const val TAG = "ModelManager"
    private const val MODEL_URL =
        "https://huggingface.co/Qwen/Qwen2.5-3B-Instruct-GGUF/resolve/main/qwen2.5-3b-instruct-q4_k_m.gguf"
    private const val LEGACY_FILE_NAME = "qwen2.5-3b-instruct-q4_k_m.gguf"
    private const val CONNECT_TIMEOUT_MS = 15000
    private const val READ_TIMEOUT_MS = 30000
    private const val BUFFER_SIZE = 256 * 1024
    private const val PROGRESS_UPDATE_BYTES = 4L * 1024 * 1024
    private const val HTTP_OK = 200
    private const val HTTP_PARTIAL = 206
    private val GGUF_MAGIC = byteArrayOf(0x47, 0x47, 0x55, 0x46) // "GGUF"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    lateinit var modelFile: File
        private set
    private lateinit var partFile: File

    private val _state = MutableStateFlow<ModelState>(ModelState.Checking)
    val state: StateFlow<ModelState> = _state.asStateFlow()

    fun init(context: Context) {
        if (::modelFile.isInitialized) return
        modelFile = File(context.filesDir, MODEL_FILE_NAME)
        partFile = File(context.filesDir, "$MODEL_FILE_NAME.part")
        val legacy = context.getExternalFilesDir(null)?.let { File(it, LEGACY_FILE_NAME) }
        if (!modelFile.exists() && legacy?.exists() == true) {
            scope.launch { migrateLegacyModel(legacy) }
        } else {
            refresh()
        }
    }

    /** Re-checks the filesDir for the model and updates [state]. */
    fun refresh() {
        if (_state.value is ModelState.Downloading) return
        _state.value = if (modelFile.exists() && modelFile.length() > 0) {
            ModelState.Ready
        } else {
            ModelState.Missing
        }
    }

    /** Moves a model downloaded by older builds (external storage, HF filename) into filesDir. */
    private fun migrateLegacyModel(legacy: File) {
        runCatching {
            if (!legacy.renameTo(modelFile)) {
                // Different mount points: stream-copy, then remove the original.
                legacy.inputStream().use { input ->
                    modelFile.outputStream().use { output -> input.copyTo(output) }
                }
                legacy.delete()
            }
        }.onFailure {
            Log.w(TAG, "Legacy model migration failed", it)
            modelFile.delete()
        }
        refresh()
    }

    fun startDownload() {
        if (_state.value is ModelState.Downloading) return
        downloadJob = scope.launch {
            try {
                runDownload()
            } catch (e: IOException) {
                Log.e(TAG, "Model download failed", e)
                _state.value = ModelState.Error(e.message ?: "Download failed")
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        // The .part file is kept so the next attempt resumes where it stopped.
        refresh()
    }

    fun deleteModel() {
        cancelDownload()
        modelFile.delete()
        partFile.delete()
        _state.value = ModelState.Missing
    }

    private fun openConnection(resumeFrom: Long): HttpURLConnection {
        val url = URL(MODEL_URL)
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

    private suspend fun runDownload() {
        var resumeFrom = if (partFile.exists()) partFile.length() else 0L
        _state.value = ModelState.Downloading(0f, resumeFrom, 0L)

        val connection = openConnection(resumeFrom)
        try {
            when (connection.responseCode) {
                HTTP_PARTIAL -> Unit
                HTTP_OK -> resumeFrom = 0L // Server ignored the Range header; start over.
                else -> throw IOException("Server returned HTTP ${connection.responseCode}")
            }
            val totalBytes = connection.contentLengthLong.let { if (it > 0) it + resumeFrom else 0L }
            copyBody(connection, resumeFrom, totalBytes)
            finalizeDownload(totalBytes)
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun copyBody(connection: HttpURLConnection, startAt: Long, totalBytes: Long) {
        RandomAccessFile(partFile, "rw").use { output ->
            output.setLength(startAt)
            output.seek(startAt)
            connection.inputStream.use { input ->
                copyStream(input, output, startAt, totalBytes)
            }
        }
    }

    private suspend fun copyStream(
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
            if (read == -1) break
            output.write(buffer, 0, read)
            downloaded += read
            if (downloaded - lastReported >= PROGRESS_UPDATE_BYTES) {
                lastReported = downloaded
                val progress = if (totalBytes > 0) downloaded.toFloat() / totalBytes else 0f
                _state.value = ModelState.Downloading(progress, downloaded, totalBytes)
            }
        }
    }

    private fun finalizeDownload(expectedBytes: Long) {
        val problem = when {
            expectedBytes > 0 && partFile.length() < expectedBytes ->
                "Connection lost before the download finished"
            !looksLikeGguf(partFile) -> {
                partFile.delete()
                "Downloaded file is not a valid GGUF model"
            }
            else -> null
        }
        if (problem != null) throw IOException(problem)
        modelFile.delete()
        if (!partFile.renameTo(modelFile)) {
            throw IOException("Could not finalize the model file")
        }
        _state.value = ModelState.Ready
    }

    private fun looksLikeGguf(file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val header = ByteArray(GGUF_MAGIC.size)
            input.read(header) == GGUF_MAGIC.size && header.contentEquals(GGUF_MAGIC)
        }
    }.getOrDefault(false)
}
