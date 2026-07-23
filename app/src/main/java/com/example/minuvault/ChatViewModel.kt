package com.example.minuvault

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// --- DATA MODELS ---
data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    /** Wall-clock inference time for AI replies, shown as response metadata. */
    val durationMs: Long? = null,
)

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
    data class Downloading(val progress: Float) : ChatUiState()
    data class Error(val message: String) : ChatUiState()
}

private const val PROMPT_TITLE_LIMIT = 24
private const val LAST_N_MESSAGES = 6
private const val CONTEXT_TRANSACTIONS_LIMIT = 12
private const val TOP_EXPENSES_LIMIT = 5
private const val MONTHLY_BREAKDOWN_LIMIT = 24

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val _sessions = MutableStateFlow<List<ChatSession>>(emptyList())
    val sessions: StateFlow<List<ChatSession>> = _sessions.asStateFlow()

    private val _currentSessionId = MutableStateFlow<String?>(null)
    val currentSessionId: StateFlow<String?> = _currentSessionId.asStateFlow()

    private val _uiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var engine: InferenceEngine? = null
    private var engineLoaded = false
    private var loadedModelId: String? = null
    private val historyFile = File(application.filesDir, "chat_history_sessions.json")

    init {
        loadHistory()
        observeModelState()
    }

    /**
     * Mirrors the active model's state into chat UI state and (re)loads the
     * engine — including when the user switches to a different installed model.
     */
    private fun observeModelState() {
        viewModelScope.launch {
            combine(ModelManager.state, ModelManager.activeModelId) { state, id -> state to id }
                .collect { (modelState, modelId) ->
                    when (modelState) {
                        is ModelState.Ready ->
                            if (!engineLoaded || loadedModelId != modelId) initEngine(modelId)
                        is ModelState.Missing -> {
                            unloadEngineIfNeeded()
                            _uiState.value = ChatUiState.ModelMissing
                        }
                        is ModelState.Downloading ->
                            _uiState.value = ChatUiState.Downloading(modelState.progress)
                        is ModelState.Error -> _uiState.value = ChatUiState.Error(modelState.message)
                        is ModelState.Checking -> _uiState.value = ChatUiState.Idle
                    }
                }
        }
    }

    private suspend fun initEngine(modelId: String) {
        _uiState.value = ChatUiState.Loading
        unloadEngineIfNeeded()
        val spec = ModelManager.spec(modelId)
        val success = withContext(Dispatchers.IO) {
            val newEngine = when (spec.runtime) {
                InferenceRuntime.LlamaCpp -> LlamaCppEngine()
                InferenceRuntime.MediaPipe -> MediaPipeEngine()
                InferenceRuntime.GeminiNano -> GeminiNanoEngine()
            }
            engine = newEngine
            newEngine.load(getApplication(), ModelManager.fileFor(spec).absolutePath)
        }
        if (success) {
            engineLoaded = true
            loadedModelId = modelId
            _uiState.value = ChatUiState.Ready
            if (_currentSessionId.value == null && _sessions.value.isNotEmpty()) {
                _currentSessionId.value = _sessions.value.first().id
            }
        } else {
            _uiState.value = ChatUiState.Error("Failed to load the AI model")
        }
    }

    private suspend fun unloadEngineIfNeeded() {
        if (engineLoaded) {
            engineLoaded = false
            withContext(Dispatchers.IO) { engine?.unload() }
            engine = null
        }
    }

    fun downloadModel() {
        ModelManager.startDownload(ModelManager.activeModelId.value)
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
                msgs.add(
                    ChatMessage(
                        text = m.getString("text"),
                        isUser = m.getBoolean("isUser"),
                        durationMs = m.optLong("durationMs", -1L).takeIf { it >= 0 },
                    )
                )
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
            m.durationMs?.let { mObj.put("durationMs", it) }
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

    fun clearAllSessions() {
        _sessions.value = emptyList()
        _currentSessionId.value = null
        saveHistory()
    }

    fun sendMessage(prompt: String) {
        // Ready guard also prevents overlapping completions on the single
        // native llama context while a previous answer is still generating.
        if (prompt.isBlank() || !engineLoaded || _uiState.value !is ChatUiState.Ready) return

        val sessionId = getOrCreateSessionId() ?: return
        val currentSession = _sessions.value.find { it.id == sessionId } ?: return

        val updatedMessages = currentSession.messages + ChatMessage(prompt, isUser = true)
        val sessionTitle = if (currentSession.messages.isEmpty()) {
            prompt.take(PROMPT_TITLE_LIMIT)
        } else {
            currentSession.title
        }

        _sessions.value = _sessions.value.map {
            if (it.id == sessionId) it.copy(messages = updatedMessages, title = sessionTitle) else it
        }

        _uiState.value = ChatUiState.Loading

        viewModelScope.launch(Dispatchers.IO) {
            performInference(sessionId, updatedMessages)
        }
    }

    private fun getOrCreateSessionId(): String? {
        return _currentSessionId.value ?: run {
            createNewChat()
            _currentSessionId.value
        }
    }

    /**
     * Compact but complete picture of the user's finances. Handing the model
     * only the most recent rows made it answer questions like "what's my
     * biggest expense?" confidently and wrongly — aggregates and extremes
     * must be computed here, not left for the model to guess. The same
     * applies to per-month questions: without an explicit month-by-month
     * breakdown, every model latched onto the one all-time "Total spent"
     * figure and repeated it for every month asked, since it was the only
     * total in the context.
     */
    private suspend fun buildFinancialContext(): String {
        val all = TransactionRepository.getAll() // newest first
        if (all.isEmpty()) return "The user has not imported any transactions yet."
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
        val expenses = all.filter { it.budgetType != BudgetType.Income }
        val income = all.filter { it.budgetType == BudgetType.Income }.sumOf { it.amount }
        val byCategory = expenses.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
        val largest = expenses.sortedByDescending { it.amount }.take(TOP_EXPENSES_LIMIT)
        val byMonth = TransactionRepository.getBudgetTypeMonths().take(MONTHLY_BREAKDOWN_LIMIT)
        fun money(value: Double) = "$%.2f".format(Locale.US, value)
        fun monthLabel(spending: MonthSpending): String {
            val calendar = Calendar.getInstance().apply { set(spending.year, spending.month, 1) }
            return monthFormat.format(calendar.time)
        }
        return buildString {
            appendLine(
                "${all.size} transactions from ${dateFormat.format(Date(all.last().date))} " +
                    "to ${dateFormat.format(Date(all.first().date))}. " +
                    "ALL-TIME total spent across every imported month: ${money(expenses.sumOf { it.amount })}. " +
                    "ALL-TIME total income: ${money(income)}."
            )
            appendLine(
                "The user has data for EXACTLY ${byMonth.size} month(s): " +
                    "${byMonth.joinToString(", ") { monthLabel(it) }}. " +
                    "If asked how many months of data exist, answer ${byMonth.size} -- " +
                    "do not count or estimate it yourself."
            )
            appendLine(
                "Spending by month (this is the ONLY source for a single month's total " +
                    "-- never answer a month-specific question with the all-time total above):"
            )
            byMonth.forEach { m ->
                appendLine("- ${monthLabel(m)}: ${money(m.total)} (${m.transactions.size} transactions)")
            }
            appendLine("Spending by category (all-time):")
            byCategory.forEach { (category, sum) -> appendLine("- $category: ${money(sum)}") }
            appendLine("Largest expenses (all-time):")
            largest.forEach {
                appendLine("- ${dateFormat.format(Date(it.date))} ${it.merchant}: ${money(it.amount)}")
            }
            appendLine("Most recent transactions:")
            all.take(CONTEXT_TRANSACTIONS_LIMIT).forEach {
                appendLine(
                    "- ${dateFormat.format(Date(it.date))} ${it.merchant}: " +
                        "${money(it.amount)} (${it.category})"
                )
            }
        }
    }

    /** Formats the conversation for the loaded model's expected template. */
    private fun buildPrompt(systemText: String, messages: List<ChatMessage>): String {
        val template = loadedModelId?.let { ModelManager.spec(it).template } ?: PromptTemplate.ChatML
        return when (template) {
            PromptTemplate.ChatML -> buildChatMlPrompt(systemText, messages)
            PromptTemplate.Phi3 -> buildPhi3Prompt(systemText, messages)
            PromptTemplate.Gemma -> buildGemmaPrompt(systemText, messages)
            PromptTemplate.PlainText -> buildPlainTextPrompt(systemText, messages)
        }
    }

    private suspend fun performInference(sessionId: String, updatedMessages: List<ChatMessage>) {
        try {
            val systemText = "You are a financial assistant for MinuVault. " +
                "Answer using ONLY this transaction data:\n${buildFinancialContext()}" +
                "If the user asks about a specific month, find that exact month in " +
                "'Spending by month' and answer with only that month's figure -- " +
                "never the all-time total, even if no month has data.\n" +
                "Answer concisely about the user's spending.\n"
            val prompt = buildPrompt(systemText, updatedMessages.takeLast(LAST_N_MESSAGES))

            val startedAt = System.currentTimeMillis()
            val response = engine?.completion(prompt) ?: error("Engine not loaded")
            val aiMsg = ChatMessage(
                text = response.trim(),
                isUser = false,
                durationMs = System.currentTimeMillis() - startedAt,
            )

            withContext(Dispatchers.Main) {
                _sessions.value = _sessions.value.map {
                    if (it.id == sessionId) it.copy(messages = it.messages + aiMsg) else it
                }
                saveHistory()
                _uiState.value = ChatUiState.Ready
            }
        } catch (e: Exception) {
            // The JNI completion call can surface arbitrary runtime failures;
            // report them instead of crashing the app.
            withContext(Dispatchers.Main) {
                _uiState.value = ChatUiState.Error("Inference failed: ${e.message}")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here, so free the native model
        // on a standalone scope to avoid leaking it.
        if (engineLoaded) {
            engineLoaded = false
            val doomed = engine
            engine = null
            CoroutineScope(Dispatchers.IO).launch { doomed?.unload() }
        }
    }
}

private fun buildChatMlPrompt(systemText: String, messages: List<ChatMessage>): String =
    buildString {
        append("<|im_start|>system\n$systemText<|im_end|>\n")
        messages.forEach { msg ->
            val role = if (msg.isUser) "user" else "assistant"
            append("<|im_start|>$role\n${msg.text}<|im_end|>\n")
        }
        append("<|im_start|>assistant\n")
    }

private fun buildPhi3Prompt(systemText: String, messages: List<ChatMessage>): String =
    buildString {
        append("<|system|>\n$systemText<|end|>\n")
        messages.forEach { msg ->
            val role = if (msg.isUser) "user" else "assistant"
            append("<|$role|>\n${msg.text}<|end|>\n")
        }
        append("<|assistant|>\n")
    }

// Gemma has no system role; fold instructions into the first turn.
private fun buildGemmaPrompt(systemText: String, messages: List<ChatMessage>): String =
    buildString {
        messages.forEachIndexed { index, msg ->
            val role = if (msg.isUser) "user" else "model"
            val text = if (index == 0) "$systemText\n\n${msg.text}" else msg.text
            append("<start_of_turn>$role\n$text<end_of_turn>\n")
        }
        append("<start_of_turn>model\n")
    }

// Gemini Nano's Prompt API takes plain natural-language text -- special
// tokens from the other templates would just be noise to it.
private fun buildPlainTextPrompt(systemText: String, messages: List<ChatMessage>): String =
    buildString {
        append("$systemText\n\n")
        messages.forEach { msg ->
            val role = if (msg.isUser) "User" else "Assistant"
            append("$role: ${msg.text}\n")
        }
        append("Assistant:")
    }
