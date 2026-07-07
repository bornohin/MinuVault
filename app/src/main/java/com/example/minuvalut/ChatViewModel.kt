package com.example.minuvalut

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// --- DATA MODELS ---
data class ChatMessage(val text: String, val isUser: Boolean)

data class ChatSession(
    val id: String,
    val title: String,
    val messages: List<ChatMessage>,
    val timestamp: Long = System.currentTimeMillis(),
)

sealed class ChatUiState {
    object Idle : ChatUiState()
    object Ready : ChatUiState()
    object Loading : ChatUiState()
    object ModelMissing : ChatUiState()
    object Downloading : ChatUiState()
    data class Error(val message: String) : ChatUiState()
}

private const val DOWNLOAD_MONITOR_DELAY = 1000L
private const val PROMPT_TITLE_LIMIT = 20
private const val LAST_N_MESSAGES = 6
private const val CONTEXT_TRANSACTIONS_LIMIT = 20

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val _sessions = MutableStateFlow<List<ChatSession>>(emptyList())
    val sessions: StateFlow<List<ChatSession>> = _sessions.asStateFlow()

    private val _currentSessionId = MutableStateFlow<String?>(null)
    val currentSessionId: StateFlow<String?> = _currentSessionId.asStateFlow()

    private val _uiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    private val llamaEngine = LlamaEngine()
    private val historyFile = File(application.filesDir, "chat_history_sessions.json")
    
    // Use getExternalFilesDir(null) safely
    private val modelFile: File? by lazy {
        application.getExternalFilesDir(null)?.let { dir ->
            File(dir, "qwen2.5-3b-instruct-q4_k_m.gguf")
        }
    }

    private val modelUrl = 
        "https://huggingface.co/Qwen/Qwen2.5-3B-Instruct-GGUF/resolve/main/qwen2.5-3b-instruct-q4_k_m.gguf"

    init {
        loadHistory()
        checkModelAndInit()
    }

    private fun checkModelAndInit() {
        val file = modelFile
        if (file == null || !file.exists()) {
            _uiState.value = ChatUiState.ModelMissing
            return
        }

        _uiState.value = ChatUiState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val success = llamaEngine.initModel(file.absolutePath)
            withContext(Dispatchers.Main) {
                if (success) {
                    _uiState.value = ChatUiState.Ready
                    if (_currentSessionId.value == null && _sessions.value.isNotEmpty()) {
                        _currentSessionId.value = _sessions.value.first().id
                    }
                } else {
                    _uiState.value = ChatUiState.Error("Failed to load model")
                }
            }
        }
    }

    fun downloadModel() {
        val context = getApplication<Application>()
        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: run {
            _uiState.value = ChatUiState.Error("Download Manager not available")
            return
        }

        _uiState.value = ChatUiState.Downloading
        
        val request = DownloadManager.Request(modelUrl.toUri())
            .setTitle("Downloading MinuVault AI")
            .setDescription("Downloading Qwen 2.5B Model (1.9GB)")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, null, "qwen2.5-3b-instruct-q4_k_m.gguf")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val downloadId = downloadManager.enqueue(request)

        viewModelScope.launch(Dispatchers.IO) {
            monitorDownload(downloadManager, downloadId)
        }
    }

    private suspend fun monitorDownload(downloadManager: DownloadManager, downloadId: Long) {
        var downloading = true
        while (downloading) {
            val query = DownloadManager.Query().setFilterById(downloadId)
            downloadManager.query(query)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    downloading = processDownloadStatus(cursor)
                }
            }
            if (downloading) delay(DOWNLOAD_MONITOR_DELAY.milliseconds)
        }
    }

    private suspend fun processDownloadStatus(cursor: android.database.Cursor): Boolean {
        val bytesDownloaded = cursor.getInt(
            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
        )
        val bytesTotal = cursor.getInt(
            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
        )
        val status = cursor.getInt(
            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
        )

        return when (status) {
            DownloadManager.STATUS_SUCCESSFUL -> {
                withContext(Dispatchers.Main) {
                    _downloadProgress.value = 1f
                    checkModelAndInit()
                }
                false
            }
            DownloadManager.STATUS_FAILED -> {
                withContext(Dispatchers.Main) {
                    _uiState.value = ChatUiState.Error("Download failed")
                }
                false
            }
            else -> {
                if (bytesTotal > 0) {
                    _downloadProgress.value = bytesDownloaded.toFloat() / bytesTotal.toFloat()
                }
                true
            }
        }
    }

    private fun loadHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (historyFile.exists()) {
                    val json = historyFile.readText()
                    val array = JSONArray(json)
                    val list = parseSessions(array)
                    withContext(Dispatchers.Main) {
                        _sessions.value = list.sortedByDescending { it.timestamp }
                    }
                }
            } catch (e: IOException) {
                e.printStackTrace()
            } catch (e: JSONException) {
                e.printStackTrace()
            }
        }
    }

    private fun parseSessions(array: JSONArray): List<ChatSession> {
        val list = mutableListOf<ChatSession>()
        for (i in 0 until array.length()) {
            val sessionObj = array.getJSONObject(i)
            val msgArray = sessionObj.getJSONArray("messages")
            val msgs = mutableListOf<ChatMessage>()
            for (j in 0 until msgArray.length()) {
                val m = msgArray.getJSONObject(j)
                msgs.add(ChatMessage(m.getString("text"), m.getBoolean("isUser")))
            }
            list.add(
                ChatSession(
                    id = sessionObj.getString("id"),
                    title = sessionObj.getString("title"),
                    messages = msgs,
                    timestamp = sessionObj.getLong("timestamp"),
                )
            )
        }
        return list
    }

    private fun saveHistory() {
        val sessionsToSave = _sessions.value
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val array = JSONArray()
                sessionsToSave.forEach { session ->
                    array.put(serializeSession(session))
                }
                historyFile.writeText(array.toString())
            } catch (e: IOException) {
                e.printStackTrace()
            } catch (e: JSONException) {
                e.printStackTrace()
            }
        }
    }

    private fun serializeSession(session: ChatSession): JSONObject {
        val sObj = JSONObject()
        sObj.put("id", session.id)
        sObj.put("title", session.title)
        sObj.put("timestamp", session.timestamp)
        val mArr = JSONArray()
        session.messages.forEach { m ->
            val mObj = JSONObject()
            mObj.put("text", m.text)
            mObj.put("isUser", m.isUser)
            mArr.put(mObj)
        }
        sObj.put("messages", mArr)
        return sObj
    }

    fun createNewChat() {
        val newId = UUID.randomUUID().toString()
        val newSession = ChatSession(newId, "New Chat", emptyList())
        _sessions.value = listOf(newSession) + _sessions.value
        _currentSessionId.value = newId
        saveHistory()
    }

    fun selectSession(id: String) {
        _currentSessionId.value = id
    }

    fun deleteSession(id: String) {
        _sessions.value = _sessions.value.filter { it.id != id }
        if (_currentSessionId.value == id) {
            _currentSessionId.value = null
        }
        saveHistory()
    }

    fun sendMessage(prompt: String) {
        if (prompt.isBlank()) return
        
        val sessionId = getOrCreateSessionId() ?: return
        val currentSession = _sessions.value.find { it.id == sessionId }
        
        if (currentSession != null) {
            val updatedMessages = currentSession.messages + ChatMessage(prompt, isUser = true)
            val sessionTitle = prompt.take(PROMPT_TITLE_LIMIT) + "..."
            
            _sessions.value = _sessions.value.map { 
                if (it.id == sessionId) it.copy(messages = updatedMessages, title = sessionTitle) else it 
            }
            
            _uiState.value = ChatUiState.Loading

            viewModelScope.launch(Dispatchers.IO) {
                performInference(sessionId, updatedMessages)
            }
        }
    }

    private fun getOrCreateSessionId(): String? {
        return _currentSessionId.value ?: run {
            createNewChat()
            _currentSessionId.value
        }
    }

    private suspend fun performInference(sessionId: String, updatedMessages: List<ChatMessage>) {
        try {
            val contextData = TransactionRepository.getAll().take(CONTEXT_TRANSACTIONS_LIMIT).joinToString("\n") {
                "${it.merchant}: $${it.amount} (${it.category})"
            }
            val builder = StringBuilder()
            builder.append("<|im_start|>system\nYou are a financial assistant for MinuVault. ")
            builder.append("Context (Recent Transactions):\n$contextData\n")
            builder.append("Answer concisely about the user's spending.\n<|im_end|>\n")
            
            updatedMessages.takeLast(LAST_N_MESSAGES).forEach { msg ->
                val role = if (msg.isUser) "user" else "assistant"
                builder.append("<|im_start|>$role\n${msg.text}<|im_end|>\n")
            }
            builder.append("<|im_start|>assistant\n")

            val response = llamaEngine.completion(builder.toString())
            val aiMsg = ChatMessage(response.trim(), isUser = false)
            
            withContext(Dispatchers.Main) {
                _sessions.value = _sessions.value.map { 
                    if (it.id == sessionId) it.copy(messages = it.messages + aiMsg) else it 
                }
                saveHistory()
                _uiState.value = ChatUiState.Ready
            }
        } catch (e: IOException) {
            withContext(Dispatchers.Main) {
                _uiState.value = ChatUiState.Error("Inference failed: ${e.message}")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Explicitly free native resources to avoid memory leaks
        viewModelScope.launch(Dispatchers.IO) {
            llamaEngine.freeModel()
        }
    }
}
