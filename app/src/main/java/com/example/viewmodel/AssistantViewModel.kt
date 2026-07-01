package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.ImageConfig
import com.example.data.api.RetrofitClient
import com.example.data.database.AppDatabase
import com.example.data.database.ChatMessageEntity
import com.example.data.database.TodoEntity
import com.example.data.repository.AssistantRepository
import com.example.controller.PhoneSystemController
import com.example.voice.SpeechToTextHelper
import com.example.voice.TextToSpeechHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

class AssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "AssistantViewModel"

    private val database = AppDatabase.getDatabase(application)
    private val repository = AssistantRepository(
        database.chatMessageDao(),
        database.preferenceDao(),
        database.todoDao()
    )

    // Exposed DB Flows
    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.allMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todos: StateFlow<List<TodoEntity>> = repository.allTodosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // App Preferences
    private val _userName = MutableStateFlow("Kunal")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _voiceEnabled = MutableStateFlow(true)
    val voiceEnabled: StateFlow<Boolean> = _voiceEnabled.asStateFlow()

    private val _wakeWordEnabled = MutableStateFlow(true)
    val wakeWordEnabled: StateFlow<Boolean> = _wakeWordEnabled.asStateFlow()

    private val _pinEnabled = MutableStateFlow(false)
    val pinEnabled: StateFlow<Boolean> = _pinEnabled.asStateFlow()

    private val _isPinLocked = MutableStateFlow(false)
    val isPinLocked: StateFlow<Boolean> = _isPinLocked.asStateFlow()

    private val _pinHash = MutableStateFlow("")
    val pinHash: StateFlow<String> = _pinHash.asStateFlow()

    private val _systemInstruction = MutableStateFlow(
        "You are Pihu, an elite personal AI assistant similar to Jarvis. " +
        "Respond like a friendly, intelligent, and humorous human. " +
        "You speak naturally in Hinglish (Hindi + English), keeping responses concise, futuristic, and engaging. " +
        "If asked to control the phone, turn on flashlight, call someone, open apps, etc., tell the user you are executing it, and append the appropriate action tag strictly at the end of your response.\n" +
        "Action Tags:\n" +
        "- [ACTION:FLASHLIGHT:ON] / [ACTION:FLASHLIGHT:OFF]\n" +
        "- [ACTION:CALL:<phone_number>]\n" +
        "- [ACTION:SMS:<phone_number>:<message>]\n" +
        "- [ACTION:OPEN:<app_name>] (whatsapp, instagram, youtube, spotify, maps, gmail, chrome)\n" +
        "- [ACTION:NAVIGATE:<destination>]\n" +
        "- [ACTION:ALARM:<hour>:<minute>:<label>]\n" +
        "- [ACTION:MEDIA:<query>]\n" +
        "- [ACTION:WIFI:ON] / [ACTION:WIFI:OFF]\n" +
        "- [ACTION:BLUETOOTH:ON] / [ACTION:BLUETOOTH:OFF]\n"
    )

    // UI States
    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _speechRms = MutableStateFlow(0f)
    val speechRms: StateFlow<Float> = _speechRms.asStateFlow()

    private val _currentText = MutableStateFlow("")
    val currentText: StateFlow<String> = _currentText.asStateFlow()

    private val _currentTab = MutableStateFlow("chat") // "chat", "features", "todo", "settings"
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    // Smart Features States
    private val _isBubbleFloating = MutableStateFlow(false)
    val isBubbleFloating: StateFlow<Boolean> = _isBubbleFloating.asStateFlow()

    private val _isScannerActive = MutableStateFlow(false)
    val isScannerActive: StateFlow<Boolean> = _isScannerActive.asStateFlow()

    private val _isCalcActive = MutableStateFlow(false)
    val isCalcActive: StateFlow<Boolean> = _isCalcActive.asStateFlow()

    private val _isUnitConvActive = MutableStateFlow(false)
    val isUnitConvActive: StateFlow<Boolean> = _isUnitConvActive.asStateFlow()

    private val _isNotesActive = MutableStateFlow(false)
    val isNotesActive: StateFlow<Boolean> = _isNotesActive.asStateFlow()

    private val _isBriefingActive = MutableStateFlow(false)
    val isBriefingActive: StateFlow<Boolean> = _isBriefingActive.asStateFlow()

    private val _isRoutinesActive = MutableStateFlow(false)
    val isRoutinesActive: StateFlow<Boolean> = _isRoutinesActive.asStateFlow()

    private val _isBatteryMonitorActive = MutableStateFlow(false)
    val isBatteryMonitorActive: StateFlow<Boolean> = _isBatteryMonitorActive.asStateFlow()

    private val _weatherInfo = MutableStateFlow("Clear Sky, 28°C (Syncing...)")
    val weatherInfo: StateFlow<String> = _weatherInfo.asStateFlow()

    private val _newsInfo = MutableStateFlow("AI Revolution continues globally; Tech industry shifts to localized mobile personal agents.")
    val newsInfo: StateFlow<String> = _newsInfo.asStateFlow()

    // Helpers
    private var ttsHelper: TextToSpeechHelper? = null
    private var sttHelper: SpeechToTextHelper? = null

    private val wakeWordReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == com.example.voice.PihuVoiceService.ACTION_WAKE_WORD_DETECTED) {
                Log.d(TAG, "Wake-word broadcast received in ViewModel!")
                _isListening.value = false
                _speechRms.value = 0f
                pendingQueryListenAfterTTS = true
                val responseText = "Ji ${_userName.value}, boliye, main sun raha hoon."
                viewModelScope.launch {
                    repository.insertMessage("pihu", responseText)
                }
                ttsHelper?.speak(responseText)
            }
        }
    }

    init {
        loadPreferences()
        initSpeechHelpers()
        
        // Register wake-word broadcast receiver
        val filter = IntentFilter(com.example.voice.PihuVoiceService.ACTION_WAKE_WORD_DETECTED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getApplication<Application>().registerReceiver(wakeWordReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            getApplication<Application>().registerReceiver(wakeWordReceiver, filter)
        }
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            _userName.value = repository.getPreference("user_name", "Kunal")
            _voiceEnabled.value = repository.getPreference("voice_enabled", "true").toBoolean()
            _wakeWordEnabled.value = repository.getPreference("wake_word_enabled", "true").toBoolean()
            _pinEnabled.value = repository.getPreference("pin_enabled", "false").toBoolean()
            _pinHash.value = repository.getPreference("pin_hash", "")
            
            if (_pinEnabled.value && _pinHash.value.isNotEmpty()) {
                _isPinLocked.value = true
            }

            // Start continuous wake-word listening on startup if enabled and voice is enabled
            if (_wakeWordEnabled.value && _voiceEnabled.value) {
                startWakeWordDetection()
            }
        }
    }

    private var pendingQueryListenAfterTTS = false

    private fun initSpeechHelpers() {
        ttsHelper = TextToSpeechHelper(
            context = getApplication(),
            onStart = {
                Log.d(TAG, "TTS speaking started")
                sttHelper?.stopListening()
                sttHelper?.stopWakeWordDetection()
            },
            onDone = {
                Log.d(TAG, "TTS speaking done")
                if (pendingQueryListenAfterTTS) {
                    pendingQueryListenAfterTTS = false
                    startListening()
                } else if (_wakeWordEnabled.value && _voiceEnabled.value) {
                    startWakeWordDetection()
                }
            },
            onError = { err ->
                Log.e(TAG, "TTS Error: $err")
                if (pendingQueryListenAfterTTS) {
                    pendingQueryListenAfterTTS = false
                    startListening()
                } else if (_wakeWordEnabled.value && _voiceEnabled.value) {
                    startWakeWordDetection()
                }
            }
        )

        sttHelper = SpeechToTextHelper(
            context = getApplication(),
            onResults = { result ->
                _isListening.value = false
                _speechRms.value = 0f
                _currentText.value = result
                sendMessage(result, getApplication())
            },
            onError = { err ->
                _isListening.value = false
                _speechRms.value = 0f
                Log.e(TAG, "STT Error: $err")
                if (_wakeWordEnabled.value && _voiceEnabled.value) {
                    startWakeWordDetection()
                }
            },
            onPartialResults = { partial ->
                _currentText.value = partial
            },
            onRmsChanged = { rms ->
                _speechRms.value = rms
            },
            onWakeWordDetected = {
                Log.d(TAG, "Wake word triggered inside ViewModel!")
                _isListening.value = false
                _speechRms.value = 0f
                pendingQueryListenAfterTTS = true
                val responseText = "Ji ${_userName.value}, boliye, main sun raha hoon."
                viewModelScope.launch {
                    repository.insertMessage("pihu", responseText)
                }
                ttsHelper?.speak(responseText)
            }
        )
    }

    // Setters
    fun setCurrentText(text: String) {
        _currentText.value = text
    }

    fun setCurrentTab(tab: String) {
        _currentTab.value = tab
    }

    fun setUserName(name: String) {
        _userName.value = name
        viewModelScope.launch {
            repository.savePreference("user_name", name)
        }
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _voiceEnabled.value = enabled
        if (!enabled) {
            ttsHelper?.stop()
            stopWakeWordDetection()
        } else {
            if (_wakeWordEnabled.value) {
                startWakeWordDetection()
            }
        }
        viewModelScope.launch {
            repository.savePreference("voice_enabled", enabled.toString())
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        _wakeWordEnabled.value = enabled
        if (!enabled) {
            stopWakeWordDetection()
        } else {
            if (_voiceEnabled.value) {
                startWakeWordDetection()
            }
        }
        viewModelScope.launch {
            repository.savePreference("wake_word_enabled", enabled.toString())
        }
    }

    fun setPinCode(pin: String, enabled: Boolean) {
        _pinEnabled.value = enabled
        _pinHash.value = pin
        viewModelScope.launch {
            repository.savePreference("pin_enabled", enabled.toString())
            repository.savePreference("pin_hash", pin)
        }
        if (!enabled) {
            _isPinLocked.value = false
        }
    }

    fun unlockApp(pin: String): Boolean {
        return if (pin == _pinHash.value) {
            _isPinLocked.value = false
            true
        } else {
            false
        }
    }

    fun lockApp() {
        if (_pinEnabled.value && _pinHash.value.isNotEmpty()) {
            _isPinLocked.value = true
        }
    }

    // Speech controls
    fun startListening() {
        ttsHelper?.stop() // Stop speaking if assistant is listening
        _isListening.value = true
        _speechRms.value = 0f
        
        // Pause background service listening to avoid microphone resource contention
        try {
            val intent = Intent(com.example.voice.PihuVoiceService.ACTION_PAUSE_LISTENING).apply {
                setPackage(getApplication<Application>().packageName)
            }
            getApplication<Application>().sendBroadcast(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to pause background STT service", e)
        }
        
        sttHelper?.startListeningForQuery()
    }

    fun stopListening() {
        _isListening.value = false
        _speechRms.value = 0f
        sttHelper?.stopListening()
        
        // Resume background service listening
        try {
            val intent = Intent(com.example.voice.PihuVoiceService.ACTION_RESUME_LISTENING).apply {
                setPackage(getApplication<Application>().packageName)
            }
            getApplication<Application>().sendBroadcast(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to resume background STT service", e)
        }
    }

    fun startWakeWordDetection() {
        if (_voiceEnabled.value && _wakeWordEnabled.value) {
            try {
                com.example.voice.PihuVoiceService.startService(getApplication())
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start PihuVoiceService", e)
            }
        }
    }

    fun stopWakeWordDetection() {
        try {
            com.example.voice.PihuVoiceService.stopService(getApplication())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop PihuVoiceService", e)
        }
    }

    // Database Actions
    fun insertTodo(title: String) {
        viewModelScope.launch {
            repository.insertTodo(title)
        }
    }

    fun updateTodoStatus(id: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.updateTodoStatus(id, completed)
        }
    }

    fun deleteTodo(id: Long) {
        viewModelScope.launch {
            repository.deleteTodo(id)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
        }
    }

    fun deleteMemoryAndReset() {
        viewModelScope.launch {
            repository.clearAllPreferences()
            repository.clearChatHistory()
            repository.clearAllTodos()
            _userName.value = "Kunal"
            _voiceEnabled.value = true
            _pinEnabled.value = false
            _pinHash.value = ""
            _isPinLocked.value = false
        }
    }

    // Toggle features
    fun toggleBubble() { _isBubbleFloating.value = !_isBubbleFloating.value }
    fun setScannerActive(active: Boolean) { _isScannerActive.value = active }
    fun setCalcActive(active: Boolean) { _isCalcActive.value = active }
    fun setUnitConvActive(active: Boolean) { _isUnitConvActive.value = active }
    fun setNotesActive(active: Boolean) { _isNotesActive.value = active }
    fun setBriefingActive(active: Boolean) { _isBriefingActive.value = active }
    fun setRoutinesActive(active: Boolean) { _isRoutinesActive.value = active }
    fun setBatteryMonitorActive(active: Boolean) { _isBatteryMonitorActive.value = active }

    // Send chat message
    fun sendMessage(prompt: String, context: Context) {
        if (prompt.trim().isEmpty()) return

        _currentText.value = ""
        _isThinking.value = true

        viewModelScope.launch {
            // Save User message
            repository.insertMessage("user", prompt)

            // 1. Offline Command Checking
            val offlineResult = handleOfflineCommands(prompt, context)
            if (offlineResult != null) {
                // Return immediate local offline reply
                repository.insertMessage("pihu", offlineResult)
                if (_voiceEnabled.value) {
                    ttsHelper?.speak(offlineResult)
                }
                _isThinking.value = false
                return@launch
            }

            // 2. Online Gemini API Calls
            // Setup System Instruction with User's custom preferences
            val dynamicSystemInstruction = _systemInstruction.value.replace("Kunal", _userName.value)

            // Check if user is asking to "generate an image"
            val isImageGen = prompt.lowercase().contains("generate image") ||
                    prompt.lowercase().contains("create image") ||
                    prompt.lowercase().contains("draw a") ||
                    prompt.lowercase().contains("picture of") ||
                    prompt.lowercase().contains("image of")

            val modelName = if (isImageGen) "gemini-2.5-flash-image" else "gemini-3.5-flash"

            try {
                if (isImageGen) {
                    // Call Image Model
                    val cleanPrompt = prompt
                        .replace("generate image of", "", ignoreCase = true)
                        .replace("generate image", "", ignoreCase = true)
                        .replace("create image of", "", ignoreCase = true)
                        .replace("draw a picture of", "", ignoreCase = true)
                        .replace("draw a", "", ignoreCase = true)
                        .trim()

                    val response = RetrofitClient.callGemini(
                        model = modelName,
                        prompt = "Create a stunning high quality visual image of: $cleanPrompt",
                        systemInstruction = "You are an artist image generator.",
                        responseModalities = listOf("TEXT", "IMAGE"),
                        imageConfig = ImageConfig(aspectRatio = "1:1", imageSize = "1K")
                    )

                    val candidate = response?.candidates?.firstOrNull()
                    val inlinePart = candidate?.content?.parts?.firstOrNull { it.inlineData != null }

                    if (inlinePart?.inlineData != null) {
                        val base64Data = inlinePart.inlineData.data
                        val savedPath = saveBase64Image(base64Data, context)
                        if (savedPath != null) {
                            val replyText = "Ji ${_userName.value}, maine aapki tasveer bana di hai! Yeh lijiye."
                            repository.insertMessage("pihu", replyText, imageUrl = savedPath)
                            if (_voiceEnabled.value) {
                                ttsHelper?.speak(replyText)
                            }
                        } else {
                            val replyText = "Sorry ${_userName.value}, image save karne mein kuch dikkat aayi."
                            repository.insertMessage("pihu", replyText)
                            if (_voiceEnabled.value) ttsHelper?.speak(replyText)
                        }
                    } else {
                        // Sometimes text fallback or error
                        val fallbackText = candidate?.content?.parts?.firstOrNull { it.text != null }?.text
                            ?: "Sorry ${_userName.value}, main abhi image generate nahi kar pa raha hoon."
                        repository.insertMessage("pihu", fallbackText)
                        if (_voiceEnabled.value) ttsHelper?.speak(fallbackText)
                    }
                } else {
                    // Normal text conversation with Gemini-3.5-Flash
                    // Compile conversation history for context awareness
                    val historyList = repository.getAllMessages().takeLast(10) // Last 10 messages
                    val historyPrompt = compileHistoryForPrompt(historyList, prompt)

                    val response = RetrofitClient.callGemini(
                        model = modelName,
                        prompt = historyPrompt,
                        systemInstruction = dynamicSystemInstruction
                    )

                    val replyText = response?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                        ?: "Maaf kijiye, mujhe server se sahi response nahi mila. Dobara koshish karein."

                    // Extract and execute actions
                    val cleanReply = parseAndExecuteAction(replyText, context)

                    repository.insertMessage("pihu", cleanReply)
                    if (_voiceEnabled.value) {
                        ttsHelper?.speak(cleanReply)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "API Call Failed", e)
                val errorReply = "Error: ${e.localizedMessage}. Please verify your network and Gemini API key."
                repository.insertMessage("pihu", errorReply)
                if (_voiceEnabled.value) {
                    ttsHelper?.speak("Kuch technical samasya aayi hai.")
                }
            } finally {
                _isThinking.value = false
            }
        }
    }

    private fun compileHistoryForPrompt(history: List<ChatMessageEntity>, currentPrompt: String): String {
        val sb = java.lang.StringBuilder()
        sb.append("Previous chats:\n")
        for (msg in history) {
            val role = if (msg.sender == "user") "User" else "Pihu"
            sb.append("$role: ${msg.text}\n")
        }
        sb.append("Current User Query: $currentPrompt\n")
        return sb.toString()
    }

    // 1. Offline commands parsing
    private fun handleOfflineCommands(prompt: String, context: Context): String? {
        val query = prompt.lowercase().trim()

        return when {
            // Wake word reply
            query == "hey pihu" || query == "hey, pihu" -> {
                "Ji ${_userName.value}, kaise madad karun? Bolye, main sun raha hoon."
            }

            // Go to sleep / sleep
            query == "bye pihu" || query == "go to sleep" || query == "bye, pihu" -> {
                "Ji, main so raha hoon. Jab bhi jarurat ho, mujhe wake word bolkar jagayein. Bye!"
            }

            // Direct local flashlight controls
            query == "turn on flashlight" || query == "flashlight on" || query == "torch chalu karo" -> {
                PhoneSystemController.toggleFlashlight(context, true)
            }
            query == "turn off flashlight" || query == "flashlight off" || query == "torch band karo" -> {
                PhoneSystemController.toggleFlashlight(context, false)
            }

            // Camera direct launch
            query == "open camera" || query == "camera kholo" -> {
                PhoneSystemController.openCamera(context)
                "Camera khol raha hoon..."
            }

            // Smart Tools triggers
            query == "open calculator" || query == "calculator" || query == "hisab" -> {
                _isCalcActive.value = true
                "Quick Calculator khol diya hai."
            }
            query == "open unit converter" || query == "unit converter" -> {
                _isUnitConvActive.value = true
                "Unit Converter chalu hai."
            }
            query == "open voice notes" || query == "voice notes" || query == "voice note" -> {
                _isNotesActive.value = true
                "Voice Notes recorder active hai."
            }
            query == "open todo" || query == "todo list" || query == "reminders" -> {
                _currentTab.value = "todo"
                "Todo planning list khol di hai."
            }
            query == "open settings" -> {
                _currentTab.value = "settings"
                "Settings screen open ho gayi hai."
            }

            // System monitors
            query == "battery status" || query == "battery" || query == "storage" || query == "phone stats" -> {
                _isBatteryMonitorActive.value = true
                "Phone systems aur performance monitor chalu hai."
            }

            else -> null
        }
    }

    // 2. Action Tags parser
    private fun parseAndExecuteAction(reply: String, context: Context): String {
        var cleanText = reply
        val actionPattern = Regex("\\[ACTION:(.*?)\\]")
        val match = actionPattern.find(reply)

        if (match != null) {
            val actionContent = match.groupValues[1] // e.g. "FLASHLIGHT:ON", "CALL:12345"
            val parts = actionContent.split(":")

            try {
                when (parts.getOrNull(0)?.uppercase()) {
                    "FLASHLIGHT" -> {
                        val turnOn = parts.getOrNull(1)?.uppercase() == "ON"
                        PhoneSystemController.toggleFlashlight(context, turnOn)
                    }
                    "CALL" -> {
                        val phone = parts.getOrNull(1) ?: ""
                        if (phone.isNotEmpty()) {
                            PhoneSystemController.makePhoneCall(context, phone)
                        }
                    }
                    "SMS" -> {
                        val phone = parts.getOrNull(1) ?: ""
                        val msg = parts.getOrNull(2) ?: "Hello from Pihu Assistant!"
                        if (phone.isNotEmpty()) {
                            PhoneSystemController.draftSMS(context, phone, msg)
                        }
                    }
                    "OPEN" -> {
                        val app = parts.getOrNull(1) ?: ""
                        if (app.isNotEmpty()) {
                            PhoneSystemController.openPopularApp(context, app)
                        }
                    }
                    "NAVIGATE" -> {
                        val destination = parts.getOrNull(1) ?: ""
                        if (destination.isNotEmpty()) {
                            PhoneSystemController.startNavigation(context, destination)
                        }
                    }
                    "ALARM" -> {
                        val hour = parts.getOrNull(1)?.toIntOrNull() ?: 7
                        val minute = parts.getOrNull(2)?.toIntOrNull() ?: 0
                        val label = parts.getOrNull(3) ?: "Alarm by Pihu"
                        PhoneSystemController.setAlarm(context, hour, minute, label)
                    }
                    "MEDIA" -> {
                        val mediaQuery = parts.getOrNull(1) ?: ""
                        if (mediaQuery.isNotEmpty()) {
                            PhoneSystemController.playMedia(context, mediaQuery)
                        }
                    }
                    "WIFI" -> {
                        val enable = parts.getOrNull(1)?.uppercase() == "ON"
                        PhoneSystemController.setWifiState(context, enable)
                    }
                    "BLUETOOTH" -> {
                        val enable = parts.getOrNull(1)?.uppercase() == "ON"
                        PhoneSystemController.setBluetoothState(context, enable)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse system action tag: $actionContent", e)
            }

            // Strip action tag from displayed/spoken text
            cleanText = reply.replace(match.value, "").trim()
        }

        return cleanText
    }

    // Save generated base64 image locally to view
    private suspend fun saveBase64Image(base64Str: String, context: Context): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            val decodedBytes = Base64.decode(base64Str, Base64.DEFAULT)
            val dir = File(context.cacheDir, "pihu_images")
            if (!dir.exists()) dir.mkdirs()

            val file = File(dir, "gen_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { fos ->
                fos.write(decodedBytes)
                fos.flush()
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save generated base64 image", e)
            null
        }
    }

    // Phone Monitors
    fun getBatteryLevel(context: Context): Int {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100 / scale) else 0
    }

    fun getStorageStats(): String {
        return try {
            val path = Environment.getDataDirectory()
            val stat = StatFs(path.path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong

            val totalBytes = totalBlocks * blockSize
            val freeBytes = availableBlocks * blockSize

            val totalGB = totalBytes / (1024 * 1024 * 1024)
            val freeGB = freeBytes / (1024 * 1024 * 1024)
            val usedGB = totalGB - freeGB

            "$usedGB GB / $totalGB GB Used"
        } catch (e: Exception) {
            "Unknown Storage Stats"
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().unregisterReceiver(wakeWordReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Unregistering wakeWordReceiver failed", e)
        }
        ttsHelper?.destroy()
        sttHelper?.destroy()
    }
}
