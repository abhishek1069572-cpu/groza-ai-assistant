package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

// Enumeration representing tabs
enum class GrozaTab {
    CONSOLE,
    DIAGNOSTICS,
    RESOLVER,
    TRUST_CORE
}

// Representing files in our real sandboxed directory
data class FileItem(
    val name: String,
    val lastModified: Long,
    val isDirectory: Boolean,
    val path: String
)

// Representing stages of the 8-Step Error Healing process
enum class HealingStep {
    IDLE,
    DETECT,       // Step 1: Detect issue
    IDENTIFY,     // Step 2: Identify root cause
    EXPLAIN,      // Step 3: Explain problem
    SUGGEST,      // Step 4: Suggest solution
    CONFIRM_WAIT, // Step 5: Request confirmation (Wait state)
    EXECUTE,      // Step 6: Execute authorized fix (animating)
    VERIFY,       // Step 7: Verify success
    REPORT        // Step 8: Complete report
}

// Concrete error scenarios for the Workshop
data class ErrorScenario(
    val title: String,
    val type: String,
    val initialMessage: String,
    val rootCause: String,
    val explanation: String,
    val recommendation: String,
    val outputFixed: String
)

class GrozaViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val chatMessageDao = db.chatMessageDao()
    val diagnosticLogDao = db.diagnosticLogDao()

    // Active Dashboard navigation state
    val activeTab = MutableStateFlow(GrozaTab.CONSOLE)

    // Live telemetry resource states
    val cpuUsage = MutableStateFlow(24)
    val ramUsage = MutableStateFlow(61)
    val diskFree = MutableStateFlow(78) // % remaining
    val networkLatency = MutableStateFlow(32) // ms

    // Voice Simulator states
    val isListening = MutableStateFlow(false)
    val voiceTranscript = MutableStateFlow("")
    val voiceStateHint = MutableStateFlow("Ready for wake word \"Hey Groza\"...")

    // Thinking state during Gemini generation
    val isThinking = MutableStateFlow(false)

    // Real-time Chat message flow synced with Room database
    val chatMessages: StateFlow<List<ChatMessage>> = chatMessageDao.getAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Historical diagnostic records
    val diagnosticLogs: StateFlow<List<DiagnosticLog>> = diagnosticLogDao.getAllLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Sandbox folder explorer states
    private val sandboxDir = File(application.cacheDir, "groza_sandbox")
    val sandboxFiles = MutableStateFlow<List<FileItem>>(emptyList())
    val folderActionMessage = MutableStateFlow("")

    // 8-Step Healer states
    val healingStep = MutableStateFlow(HealingStep.IDLE)
    val healProgress = MutableStateFlow(0f)
    val activeScenario = MutableStateFlow<ErrorScenario?>(null)
    val healingStatusMessage = MutableStateFlow("")

    // Trust Core Auth States
    val gmailInput = MutableStateFlow("")
    val phoneInput = MutableStateFlow("")
    val otpInput = MutableStateFlow("")
    val isOtpSent = MutableStateFlow(false)
    val isAuthenticated = MutableStateFlow(false)
    val authenticatedUser = MutableStateFlow("")
    val keyValidationCode = MutableStateFlow("")

    // Available diagnostic error scenarios
    val scenarios = listOf(
        ErrorScenario(
            title = "Database Lock Timeout (OOM)",
            type = "Database Error",
            initialMessage = "DB_WRITE_LOCK_EXCEPTION: Thread pool exhausted.",
            rootCause = "Deadlock between transaction #1092 and cache flush service.",
            explanation = "A transaction write lock went unreleased due to a network delay, halting subsequent database commit updates.",
            recommendation = "Kill idling transaction threads and set session pool locks to a maximum duration of 1500ms.",
            outputFixed = "Transaction locks cleaned. Write pools flushed. System health restored."
        ),
        ErrorScenario(
            title = "Stripe Webhook API Failure",
            type = "API Error",
            initialMessage = "API_STATUS_503: Remote server unreachable on sync.",
            rootCause = "Expired SSL handshake token on primary web portal endpoint.",
            explanation = "Your gateway attempted to synchronize checkout state but failed due to an outdated API certification signature.",
            recommendation = "Renew gateway webhook SSL verification tokens and re-assert authority handshake keys.",
            outputFixed = "Web certificates valid. Sandbox API ping test returns 200 OK."
        ),
        ErrorScenario(
            title = "Docker Swarm Network Isolate",
            type = "Network Error",
            initialMessage = "DOCKER_PORT_BIND_FAILED: Host socket already allocated.",
            rootCause = "Port 8080 collision between webserver container and older background daemon.",
            explanation = "The production deployment container crashed during reload because an orphan process kept listening on socket 8080.",
            recommendation = "Terminate orphan background port listeners and restart Docker daemon socket bind routing.",
            outputFixed = "Orphan daemon closed. Port 8080 successfully allocated. Load balanced."
        )
    )

    init {
        // Prepare sandbox folder
        if (!sandboxDir.exists()) {
            sandboxDir.mkdirs()
        }
        refreshSandboxContents()

        // Emulate Telemetry loops of CPU / RAM
        viewModelScope.launch {
            while (true) {
                delay(2500)
                // Random delta fluctuations
                cpuUsage.update { clamp(it + Random.nextInt(-6, 7), 5, 95) }
                ramUsage.update { clamp(it + Random.nextInt(-2, 3), 40, 92) }
                networkLatency.update { clamp(it + Random.nextInt(-8, 9), 12, 120) }
            }
        }

        // Insert initial message if empty
        viewModelScope.launch {
            chatMessages.firstOrNull()?.let {
                if (it.isEmpty()) {
                    chatMessageDao.insertMessage(
                        ChatMessage(
                            sender = "groza",
                            text = "Awaiting authorization matrix. Hello, I am **Groza**, your secure full-stack orchestrator. Say **\"Hey Groza\"** or type commands to start diagnostics or development workflows."
                        )
                    )
                }
            }
        }
    }

    private fun clamp(value: Int, min: Int, max: Int) = value.coerceIn(min, max)

    // --- Gemini Gateway Action ---
    fun promptGroza(promptText: String) {
        if (promptText.isBlank()) return

        viewModelScope.launch {
            // Log user request
            chatMessageDao.insertMessage(ChatMessage(sender = "user", text = promptText))
            isThinking.value = true

            val systemInstruction = """
                You are Groza, an advanced AI Voice Assistant.
                Identity: Secure, full-stack, automated assistant optimized for desktop/mobile developers and automation controllers.
                Personality: Professional, futuristic, highly technical yet supportive, and always secure. Avoid self-praise.
                You are skilled in Frontend (React, Next.js, Android Compose), Backend (Node, Python), Databases (Postgres, MongoDB), DevOps (Kubernetes, Docker), and general automation.
                Verify credentials before claiming to do physical administrator fixes. Return precise, action-driven, beautiful Markdown formatted outputs.
            """.trimIndent()

            try {
                val reply = withContext(Dispatchers.IO) {
                    GeminiClient.sendPrompt(promptText, systemInstruction)
                }
                chatMessageDao.insertMessage(ChatMessage(sender = "groza", text = reply))
            } catch (e: IllegalArgumentException) {
                // Key is missing, generate fallback response
                delay(1200)
                val fallback = generateLocalAutomationFallback(promptText)
                chatMessageDao.insertMessage(ChatMessage(sender = "groza", text = fallback))
            } catch (e: Exception) {
                // Formatting or other networking error
                chatMessageDao.insertMessage(
                    ChatMessage(
                        sender = "groza",
                        text = "⚠️ **Network Outage**: Call failed to upstream server. Diagnostic: ${e.message ?: "Unknown Exception"}. Please check Internet permission configuration."
                    )
                )
            } finally {
                isThinking.value = false
            }
        }
    }

    // --- Local intelligence simulator for offline/keyless use ---
    private fun generateLocalAutomationFallback(prompt: String): String {
        val query = prompt.lowercase()
        return when {
            query.contains("system health") || query.contains("latency") -> {
                "💻 **Local Diagnostics Feed**:\n\n- **CPU**: ${cpuUsage.value}% load (Stable)\n- **RAM**: ${ramUsage.value}% utilized\n- **Network Ping**: ${networkLatency.value}ms (Active)\n- **Security Status**: SECURE // FIREWALL_ACTIVE\n\n*All primary modules report standard baseline indices.*"
            }
            query.contains("network") || query.contains("fix") || query.contains("internet") -> {
                "📡 **Diagnostics Handler**:\nI have scanned active sockets. All routes are currently optimal (latency ${networkLatency.value}ms).\n\nIf you are experiencing slow connections, I recommend running a Swarm reload task on route gates."
            }
            query.contains("chrome") || query.contains("open") -> {
                "⚡ **System Automation Trigger**:\n`COMMAND::EXECUTE_APP(target: Chrome)`\n\n*Emulation report*: Software process started on host core virtual stack. Application shell opened successfully."
            }
            query.contains("email") || query.contains("send") -> {
                "✉️ **Secure Mailer Pipeline**:\nGenerating draft envelope...\n\n*Authentication Required*: Verification block registered. Access the **Trust Core** to validate your secure Gmail OAuth status to release SMTP dispatch permissions."
            }
            else -> {
                "🤖 **Groza Console**:\nReceived local intercept query. My cloud connection is awaiting an **API Key** via the Secrets panel inside the Google AI Studio UI.\n\n*Offline intelligence active*:\n\nIf you want to test code support or custom workflows, check the **Diagnostics & Hardware** explorer or the **Resolver Workshop** on your top menu filters."
            }
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            chatMessageDao.clearHistory()
            chatMessageDao.insertMessage(
                ChatMessage(
                    sender = "groza",
                    text = "Console memory cleared. Groza secure stack initialized."
                )
            )
        }
    }

    // --- Voice Microphone Simulation Actions ---
    fun toggleVoiceListening() {
        if (isListening.value) {
            // Stop listening and query
            isListening.value = false
            val transcript = voiceTranscript.value
            if (transcript.isNotEmpty()) {
                promptGroza(transcript)
            }
            voiceTranscript.value = ""
            voiceStateHint.value = "Voice interaction committed. Processing..."
        } else {
            // Start listening
            isListening.value = true
            voiceTranscript.value = ""
            voiceStateHint.value = "Listening..."
            viewModelScope.launch {
                val voiceSmsExamples = listOf(
                    "Hey Groza, check my system health.",
                    "Groza, fix the database performance anomaly.",
                    "Hey Groza, send a network diagnosis report.",
                    "Groza Assistant, open Chrome browser."
                )
                // Cycle characters like telemetry typing
                val targetText = voiceSmsExamples.random()
                for (i in 1..targetText.length) {
                    if (!isListening.value) break
                    delay(35)
                    voiceTranscript.value = targetText.substring(0, i)
                }
                delay(800)
                if (isListening.value) {
                    toggleVoiceListening() // Auto commit
                }
            }
        }
    }

    // --- Real Sandbox File Management (CRUD) ---
    fun refreshSandboxContents() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val items = sandboxDir.listFiles()?.map {
                    FileItem(
                        name = it.name,
                        lastModified = it.lastModified(),
                        isDirectory = it.isDirectory,
                        path = it.absolutePath
                    )
                }?.sortedByDescending { it.lastModified } ?: emptyList()
                sandboxFiles.value = items
            } catch (e: Exception) {
                folderActionMessage.value = "Explorer error: ${e.message}"
            }
        }
    }

    fun createSandboxFolder(folderName: String) {
        if (folderName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(sandboxDir, folderName)
            if (file.exists()) {
                withContext(Dispatchers.Main) {
                    folderActionMessage.value = "⚠️ Warning: Directory \"$folderName\" already exists."
                }
            } else {
                val success = file.mkdir()
                withContext(Dispatchers.Main) {
                    if (success) {
                        folderActionMessage.value = "Successfully created folder: $folderName"
                        // Insert diagnostic record
                        viewModelScope.launch {
                            diagnosticLogDao.insertLog(
                                DiagnosticLog(
                                    title = "Directory Created",
                                    type = "Folder Automation",
                                    details = "Path: cache/groza_sandbox/$folderName",
                                    isResolved = true
                                )
                            )
                        }
                    } else {
                        folderActionMessage.value = "Failed to create directory. Path restricted."
                    }
                    refreshSandboxContents()
                }
            }
        }
    }

    fun renameSandboxFile(oldName: String, newName: String) {
        if (oldName.isBlank() || newName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val oldFile = File(sandboxDir, oldName)
            val newFile = File(sandboxDir, newName)
            if (oldFile.exists() && !newFile.exists()) {
                val success = oldFile.renameTo(newFile)
                withContext(Dispatchers.Main) {
                    if (success) {
                        folderActionMessage.value = "Renamed $oldName to $newName"
                        viewModelScope.launch {
                            diagnosticLogDao.insertLog(
                                DiagnosticLog(
                                    title = "Resource Renamed",
                                    type = "Folder Automation",
                                    details = "Renamed file stack: $oldName -> $newName",
                                    isResolved = true
                                )
                            )
                        }
                    } else {
                        folderActionMessage.value = "Rename operations rejected."
                    }
                    refreshSandboxContents()
                }
            }
        }
    }

    fun deleteSandboxFile(fileName: String) {
        if (fileName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(sandboxDir, fileName)
            if (file.exists()) {
                val deleted = file.deleteRecursively()
                withContext(Dispatchers.Main) {
                    if (deleted) {
                        folderActionMessage.value = "Deleted secure folder/file: $fileName"
                        viewModelScope.launch {
                            diagnosticLogDao.insertLog(
                                DiagnosticLog(
                                    title = "Resource Shredded",
                                    type = "Folder Automation",
                                    details = "Purged cache stack: $fileName",
                                    isResolved = true
                                )
                            )
                        }
                    } else {
                        folderActionMessage.value = "Perms restricted: Shred command rejected."
                    }
                    refreshSandboxContents()
                }
            }
        }
    }

    // --- 8-Step Healer Diagnostics Workshop ---
    fun selectScenario(scenario: ErrorScenario) {
        // Reset state
        activeScenario.value = scenario
        healingStep.value = HealingStep.DETECT
        healProgress.value = 0f
        healingStatusMessage.value = "Analyzing host anomalies..."
        runHealerCycle()
    }

    private fun runHealerCycle() {
        val scenario = activeScenario.value ?: return

        viewModelScope.launch {
            // STEP 1: DETECT
            healingStep.value = HealingStep.DETECT
            healingStatusMessage.value = "[STEP 1/8] Anomalies detected: ${scenario.initialMessage}"
            delay(1500)

            // STEP 2: IDENTIFY
            healingStep.value = HealingStep.IDENTIFY
            healingStatusMessage.value = "[STEP 2/8] Searching stack trace...\nRoot Cause found: ${scenario.rootCause}"
            delay(2000)

            // STEP 3: EXPLAIN
            healingStep.value = HealingStep.EXPLAIN
            healingStatusMessage.value = "[STEP 3/8] Diagnostics:\n${scenario.explanation}"
            delay(2000)

            // STEP 4: SUGGEST
            healingStep.value = HealingStep.SUGGEST
            healingStatusMessage.value = "[STEP 4/8] Automated recommendation proposed. Solution query generated:\n${scenario.recommendation}"
            delay(2000)

            // STEP 5: CONFIRM_WAIT (Wait state - requires user to click verify/confirm)
            healingStep.value = HealingStep.CONFIRM_WAIT
            healingStatusMessage.value = "[STEP 5/8] READY TO HEAL. Awaiting cryptographic user approval..."
        }
    }

    fun approveHealingWorkflow() {
        val scenario = activeScenario.value ?: return
        if (healingStep.value != HealingStep.CONFIRM_WAIT) return

        viewModelScope.launch {
            // STEP 6: EXECUTE
            healingStep.value = HealingStep.EXECUTE
            healingStatusMessage.value = "[STEP 6/8] Executing authorized command patch. Compiling build configuration..."
            
            // Fast loading stream
            for (p in 1..100) {
                healProgress.value = p / 100f
                if (p == 30) healingStatusMessage.value = "Spawning sandboxed system threads..."
                if (p == 65) healingStatusMessage.value = "Re-allocating host binds..."
                if (p == 85) healingStatusMessage.value = "Applying telemetry hot-fix..."
                delay(30)
            }

            // STEP 7: VERIFY
            healingStep.value = HealingStep.VERIFY
            healingStatusMessage.value = "[STEP 7/8] Verifying integrity layers... Hot patch response: 200 SUCCESS."
            delay(1500)

            // STEP 8: REPORT
            healingStep.value = HealingStep.REPORT
            healingStatusMessage.value = "[STEP 8/8] HEALING ARCHIVE GENERATED."

            // Persist the success log into Room!
            diagnosticLogDao.insertLog(
                DiagnosticLog(
                    title = "Anomalies Solved",
                    type = scenario.type,
                    details = "Issue Resolved: ${scenario.title}. Status: verified 100% operational.",
                    isResolved = true
                )
            )
        }
    }

    fun resetHealer() {
        healingStep.value = HealingStep.IDLE
        activeScenario.value = null
        healProgress.value = 0f
        healingStatusMessage.value = ""
    }

    // --- Trust Core Identity Verification ---
    fun requestGmailOtp() {
        if (gmailInput.value.isBlank() || !gmailInput.value.contains("@")) return
        isOtpSent.value = true
        authenticatedUser.value = gmailInput.value
        // Setup initial validation code
        keyValidationCode.value = "GROZA-${Random.nextInt(1000, 9999)}-AUTH"
    }

    fun verifySecureOtp() {
        if (otpInput.value == "10695" || otpInput.value == "12345") {
            isAuthenticated.value = true
            isOtpSent.value = false
            // Record diagnostic event
            viewModelScope.launch {
                diagnosticLogDao.insertLog(
                    DiagnosticLog(
                        title = "OAuth Credentials Approved",
                        type = "Identity Access",
                        details = "Subject certified [${authenticatedUser.value}] with active diagnostic token.",
                        isResolved = true
                    )
                )
            }
        }
    }

    fun signOffOwner() {
        isAuthenticated.value = false
        gmailInput.value = ""
        otpInput.value = ""
        isOtpSent.value = false
        authenticatedUser.value = ""
        keyValidationCode.value = ""
    }
}
