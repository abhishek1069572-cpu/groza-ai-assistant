package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ChatMessage
import com.example.data.DiagnosticLog
import androidx.compose.foundation.BorderStroke
import com.example.ui.GrozaTab
import com.example.ui.GrozaViewModel
import com.example.ui.HealingStep
import com.example.ui.FileItem
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070A0F)),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    GrozaMainDashboard(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

// --- Custom Theme Overrides ---
val CyberCyan = Color(0xFF00E5FF)
val CyberMint = Color(0xFF00FF88)
val CyberPink = Color(0xFFFF007F)
val SlateBackground = Color(0xFF070A0F)
val CardBackground = Color(0xFF0D1321)
val TerminalGreen = Color(0xFF39FF14)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun GrozaMainDashboard(
    modifier: Modifier = Modifier,
    viewModel: GrozaViewModel = viewModel()
) {
    val activeTabState by viewModel.activeTab.collectAsState()
    val isListening by viewModel.isListening.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val isAuthenticated by viewModel.isAuthenticated.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .drawBehind {
                // Background radial glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberCyan.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height / 4f),
                        radius = size.width
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Terminal Header
            GrozaSystemHeader(viewModel = viewModel)

            // Dynamic Segment Navigation Bar
            GrozaSegmentNavbar(viewModel = viewModel)

            // Animated Tab Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                AnimatedContent(
                    targetState = activeTabState,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) with fadeOut(animationSpec = tween(200))
                    },
                    label = "TabTransition"
                ) { tab ->
                    when (tab) {
                        GrozaTab.CONSOLE -> GrozaConsoleStage(viewModel = viewModel)
                        GrozaTab.DIAGNOSTICS -> GrozaDiagnosticsStage(viewModel = viewModel)
                        GrozaTab.RESOLVER -> GrozaResolverStage(viewModel = viewModel)
                        GrozaTab.TRUST_CORE -> GrozaTrustCoreStage(viewModel = viewModel)
                    }
                }
            }

            // Small glowing bottom bar indicating microphone state
            AnimatedVisibility(visible = isListening) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(CyberCyan, CyberPink, CyberCyan)
                            )
                        )
                )
            }
        }
    }
}

// --- System Telemetry Header ---
@Composable
fun GrozaSystemHeader(viewModel: GrozaViewModel) {
    val cpu by viewModel.cpuUsage.collectAsState()
    val ram by viewModel.ramUsage.collectAsState()
    val authState by viewModel.isAuthenticated.collectAsState()
    val authUser by viewModel.authenticatedUser.collectAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (authState) CyberMint else CyberCyan,
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GROZA v2.4.9 // COGNITIVE CORE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (authState) "SUBJECT: ${authUser.uppercase()}" else "CREDENTIAL STATE: GUEST SESSION",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        color = Color.LightGray.copy(alpha = 0.7f)
                    )
                )
            }

            // Quick live readouts
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "CPU",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            color = Color.LightGray
                        )
                    )
                    Text(
                        text = "$cpu%",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (cpu > 75) CyberPink else CyberMint
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "RAM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            color = Color.LightGray
                        )
                    )
                    Text(
                        text = "$ram%",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (ram > 80) CyberPink else CyberCyan
                        )
                    )
                }
            }
        }
    }
}

// --- Segment Navbar (Tabs) ---
@Composable
fun GrozaSegmentNavbar(viewModel: GrozaViewModel) {
    val activeTab by viewModel.activeTab.collectAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val tabs = listOf(
            Triple(GrozaTab.CONSOLE, Icons.Default.Chat, "Console"),
            Triple(GrozaTab.DIAGNOSTICS, Icons.Default.Hardware, "Telemetry"),
            Triple(GrozaTab.RESOLVER, Icons.Default.Build, "Healer"),
            Triple(GrozaTab.TRUST_CORE, Icons.Default.Security, "Lock")
        )

        tabs.forEach { (tab, icon, label) ->
            val isSelected = activeTab == tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSelected) CyberCyan.copy(alpha = 0.15f)
                        else CardBackground.copy(alpha = 0.4f)
                    )
                    .border(
                        BorderStroke(
                            1.dp,
                            if (isSelected) CyberCyan.copy(alpha = 0.6f) else Color.Transparent
                        ),
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { viewModel.activeTab.value = tab }
                    .padding(vertical = 10.dp)
                    .testTag("tab_${label.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        modifier = Modifier.size(20.dp),
                        tint = if (isSelected) CyberCyan else Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else Color.Gray,
                            fontSize = 10.sp
                        )
                    )
                }
            }
        }
    }
}

// ==================== STAGE 1: CONSOLE VIEW ====================
@Composable
fun GrozaConsoleStage(viewModel: GrozaViewModel) {
    val messages by viewModel.chatMessages.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val isListening by viewModel.isListening.collectAsState()
    val voiceTranscript by viewModel.voiceTranscript.collectAsState()
    val voiceStateHint by viewModel.voiceStateHint.collectAsState()

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Preset command shortcuts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val quickPrompts = listOf(
                "System Health",
                "Fix Network Socket",
                "Launch Chrome Browser"
            )
            quickPrompts.forEach { text ->
                Box(
                    modifier = Modifier
                        .background(CardBackground, RoundedCornerShape(8.dp))
                        .border(BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f)), RoundedCornerShape(8.dp))
                        .clickable { viewModel.promptGroza(text) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            color = CyberCyan,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }

        // Messages Feed Block
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .border(BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)), RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(CardBackground.copy(alpha = 0.4f))
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    ChatBubbleItem(message = msg)
                }
                if (isThinking) {
                    item {
                        ThinkingIndicator()
                    }
                }
            }
        }

        // Interactive Voice Wave Visualizer Draw Area (Canvas)
        AnimatedVisibility(visible = isListening) {
            VoiceWaveCanvas(voiceTranscript = voiceTranscript, hintText = voiceStateHint)
        }

        // Bottom input console tray
        GrozaInputConsoleTray(viewModel = viewModel)
    }
}

@Composable
fun ChatBubbleItem(message: ChatMessage) {
    val isGroza = message.sender == "groza"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = if (isGroza) Arrangement.Start else Arrangement.End
    ) {
        if (isGroza) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(Color(0xFF0F172A), RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp))
                    .border(BorderStroke(1.dp, CyberCyan.copy(alpha = 0.25f)), RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp))
                    .drawBehind {
                        // Drawing static cyberpunk green left border
                        drawLine(
                            color = CyberCyan,
                            start = Offset(2f, 0f),
                            end = Offset(2f, size.height),
                            strokeWidth = 6f
                        )
                    }
                    .padding(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 10.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GROZA CPU FEED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = CyberCyan,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Memory state",
                            modifier = Modifier.size(14.dp),
                            tint = CyberCyan.copy(alpha = 0.5f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildAnnotatedStringWithMarkdown(message.text),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.SansSerif,
                            color = Color.White,
                            lineHeight = 22.sp
                        )
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .background(CyberCyan.copy(alpha = 0.12f), RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                    .border(BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)), RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

// Simple Parser for key bold markdown elements (e.g. **Text**)
@Composable
fun buildAnnotatedStringWithMarkdown(text: String) = buildAnnotatedString {
    val parts = text.split("**")
    parts.forEachIndexed { index, part ->
        if (index % 2 == 1) {
            withStyle(
                style = SpanStyle(
                    color = CyberMint,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    background = Color.Black.copy(alpha = 0.3f)
                )
            ) {
                append(part)
            }
        } else {
            append(part)
        }
    }
}

@Composable
fun ThinkingIndicator() {
    val transition = rememberInfiniteTransition(label = "thought")
    val translationY by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ), label = "thinking"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .background(CardBackground, RoundedCornerShape(8.dp))
                .border(BorderStroke(1.dp, CyberCyan.copy(alpha = 0.2f)), RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .offset(y = translationY.dp)
                        .background(CyberCyan, shape = CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .offset(y = (-translationY).dp)
                        .background(CyberCyan.copy(alpha = 0.6f), shape = CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .offset(y = translationY.dp)
                        .background(CyberCyan.copy(alpha = 0.3f), shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "GROZA COMPILING THOUGHTS...",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        color = Color.LightGray.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}

// Sine wave custom drawing when microphone is listening
@Composable
fun VoiceWaveCanvas(voiceTranscript: String, hintText: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "WaveformAnim")
    val phaseOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CyberPink.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                val path = Path()
                val midY = size.height / 2f
                val amplitude = 20f

                path.moveTo(0f, midY)
                for (x in 0..size.width.toInt() step 5) {
                    val angle = (x.toFloat() / size.width) * (3 * Math.PI).toFloat() + phaseOffset
                    val y = midY + sin(angle) * amplitude
                    path.lineTo(x.toFloat(), y)
                }

                drawPath(
                    path = path,
                    color = CyberCyan,
                    style = Stroke(width = 3.dp.toPx())
                )

                // Draw secondary phase wave
                val path2 = Path()
                path2.moveTo(0f, midY)
                for (x in 0..size.width.toInt() step 5) {
                    val angle = (x.toFloat() / size.width) * (3 * Math.PI).toFloat() - phaseOffset
                    val y = midY + sin(angle + Math.PI.toFloat() / 2) * (amplitude * 0.6f)
                    path2.lineTo(x.toFloat(), y)
                }
                drawPath(
                    path = path2,
                    color = CyberPink,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = hintText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    color = CyberCyan,
                    fontSize = 11.sp
                )
            )
            if (voiceTranscript.isNotEmpty()) {
                Text(
                    text = "\"$voiceTranscript\"",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun GrozaInputConsoleTray(viewModel: GrozaViewModel) {
    var textInput by remember { mutableStateOf("") }
    val isListening by viewModel.isListening.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    val submitAction = {
        if (textInput.isNotBlank() && !isThinking) {
            viewModel.promptGroza(textInput)
            textInput = ""
            keyboardController?.hide()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Voice mic button
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    if (isListening) CyberPink else CyberCyan.copy(alpha = 0.15f),
                    shape = CircleShape
                )
                .border(
                    BorderStroke(2.dp, if (isListening) CyberPink else CyberCyan),
                    shape = CircleShape
                )
                .clickable { viewModel.toggleVoiceListening() }
                .testTag("mic_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isListening) Icons.Filled.MicOff else Icons.Filled.Mic,
                contentDescription = "Voice controls",
                tint = if (isListening) Color.White else CyberCyan,
                modifier = Modifier.size(22.dp)
            )
        }

        // Text input field
        OutlinedTextField(
            value = textInput,
            onValueChange = { textInput = it },
            placeholder = {
                Text(
                    "Command shell input...",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            },
            modifier = Modifier
                .weight(1f)
                .testTag("message_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Black.copy(alpha = 0.3f),
                unfocusedContainerColor = Color.Black.copy(alpha = 0.1f),
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(24.dp),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Send
            ),
            keyboardActions = KeyboardActions(
                onSend = { submitAction() }
            ),
            trailingIcon = {
                if (textInput.isNotEmpty()) {
                    IconButton(
                        onClick = { submitAction() },
                        modifier = Modifier.testTag("send_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Execute CLI key",
                            tint = CyberCyan
                        )
                    }
                }
            }
        )

        // Clear Chat History button
        IconButton(
            onClick = { viewModel.clearChat() },
            modifier = Modifier
                .size(48.dp)
                .background(CardBackground, shape = CircleShape)
                .border(BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f)), shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Flush Memory",
                tint = Color.LightGray.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ==================== STAGE 2: DIAGNOSTICS & FILE CRUD SANDBOX ====================
@Composable
fun GrozaDiagnosticsStage(viewModel: GrozaViewModel) {
    val cpu by viewModel.cpuUsage.collectAsState()
    val ram by viewModel.ramUsage.collectAsState()
    val diskFree by viewModel.diskFree.collectAsState()
    val ping by viewModel.networkLatency.collectAsState()
    val historyLogs by viewModel.diagnosticLogs.collectAsState()
    val sandboxFiles by viewModel.sandboxFiles.collectAsState()
    val folderActionMsg by viewModel.folderActionMessage.collectAsState()

    var showCreateDirDialog by remember { mutableStateOf(false) }
    var folderInput by remember { mutableStateOf("") }

    var selectedFileItemForAction by remember { mutableStateOf<FileItem?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Metric Telemetry Gauges Block
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "LIVE SYSTEM METRICS SUMMARY",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = CyberCyan
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // CPU
                    HardwareStatProgressBar(title = "CPU Process Load", value = cpu, tint = if (cpu > 75) CyberPink else CyberCyan)
                    Spacer(modifier = Modifier.height(8.dp))

                    // RAM
                    HardwareStatProgressBar(title = "RAM Cluster Space", value = ram, tint = if (ram > 80) CyberPink else CyberCyan)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Network Latency
                    HardwareStatProgressBar(title = "Gateway Network Ping (${ping}ms)", value = (ping * 100) / 120, tint = CyberMint, isLatency = true)
                }
            }
        }

        // Folder/File CRUD Sandbox Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SANDBOX FILES AUTO-EXPLORER",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = "Manage real folder resources inside App Storage",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                    )
                }

                Button(
                    onClick = { showCreateDirDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, CyberCyan),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.CreateNewFolder, contentDescription = "Create Folders", modifier = Modifier.size(16.dp), tint = CyberCyan)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Dir", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        }

        // Folder operations feedback message
        if (folderActionMsg.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CyberCyan.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .border(BorderStroke(1.dp, CyberCyan.copy(alpha = 0.3f)), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = folderActionMsg,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = CyberMint,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
            }
        }

        // Sandbox Folder lists
        if (sandboxFiles.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.FolderOpen, contentDescription = "Empty sandbox", modifier = Modifier.size(36.dp), tint = Color.Gray.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No sandbox directories created. Tap New Dir to build one.", style = MaterialTheme.typography.bodyMedium.copy(color = Color.LightGray.copy(alpha = 0.6f)), textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(sandboxFiles) { fileItem ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedFileItemForAction = fileItem
                        },
                    colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.8f)),
                    border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (fileItem.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                contentDescription = "File Type Indicator",
                                tint = if (fileItem.isDirectory) CyberCyan else Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = fileItem.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                )
                                Text(
                                    text = "Modified: " + java.text.SimpleDateFormat("HH:mm:ss dd-MMM-yy", java.util.Locale.getDefault()).format(java.util.Date(fileItem.lastModified)),
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray, fontSize = 10.sp)
                                )
                            }
                        }

                        // Little operational indicators
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = {
                                selectedFileItemForAction = fileItem
                                renameInput = fileItem.name
                                showRenameDialog = true
                            }) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = "Rename folder metadata", tint = CyberCyan, modifier = Modifier.size(16.dp))
                            }

                            IconButton(onClick = {
                                viewModel.deleteSandboxFile(fileItem.name)
                            }) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete resource", tint = CyberPink, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Diagnostic Log History List Header
        item {
            Text(
                text = "LOG RECORDS HISTORIC LOGS",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        if (historyLogs.isEmpty()) {
            item {
                Text(
                    text = "No diagnostic events stored. Start diagnostic sweeps or compile directories to fill log records.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else {
            items(historyLogs) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "EVENT::" + log.type.uppercase(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberMint,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(log.timestamp)),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = Color.Gray,
                                    fontSize = 11.sp
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = log.title,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = log.details,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.LightGray.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }
        }
    }

    // CREATE FOLDER DIALOG
    if (showCreateDirDialog) {
        Dialog(onDismissRequest = { showCreateDirDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                border = BorderStroke(1.dp, CyberCyan),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CREATE SECURE DIRECTORY",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = folderInput,
                        onValueChange = { folderInput = it },
                        placeholder = { Text("directory_name", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f)
                        ),
                        singleLine = true,
                        modifier = Modifier.testTag("directory_name_input")
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = {
                                showCreateDirDialog = false
                                folderInput = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = Color.Gray)
                        }

                        Button(
                            onClick = {
                                if (folderInput.isNotBlank()) {
                                    viewModel.createSandboxFolder(folderInput)
                                    showCreateDirDialog = false
                                    folderInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            modifier = Modifier.weight(1f).testTag("folder_submit_btn")
                        ) {
                            Text("Create", color = Color.Black)
                        }
                    }
                }
            }
        }
    }

    // RENAME DIALOG
    if (showRenameDialog && selectedFileItemForAction != null) {
        Dialog(onDismissRequest = { showRenameDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                border = BorderStroke(1.dp, CyberCyan),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "RENAME LOCAL DIRECTORY",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f)
                        ),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = {
                                showRenameDialog = false
                                selectedFileItemForAction = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = Color.Gray)
                        }

                        Button(
                            onClick = {
                                if (renameInput.isNotBlank()) {
                                    viewModel.renameSandboxFile(selectedFileItemForAction!!.name, renameInput)
                                    showRenameDialog = false
                                    selectedFileItemForAction = null
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Rename", color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HardwareStatProgressBar(title: String, value: Int, tint: Color, isLatency: Boolean = false) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    color = Color.LightGray
                )
            )
            Text(
                text = if (isLatency) "$value" else "$value%",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { value.toFloat() / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = tint,
            trackColor = Color.Gray.copy(alpha = 0.2f)
        )
    }
}

// ==================== STAGE 3: RESOLVER WORKSHOP (8-step healing workflow) ====================
@Composable
fun GrozaResolverStage(viewModel: GrozaViewModel) {
    val healingStep by viewModel.healingStep.collectAsState()
    val progress by viewModel.healProgress.collectAsState()
    val activeScenario by viewModel.activeScenario.collectAsState()
    val statusMessage by viewModel.healingStatusMessage.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "ERROR RESOLUTION METHODOLOGY",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
            Text(
                text = "Diagnose, containerize, and apply emergency hot patches directly using Groza's 8-Step Healing pipeline.",
                style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
            )
        }

        if (healingStep == HealingStep.IDLE) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "SELECT DEPLOYMENT ANOMALY SCENARIO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = CyberCyan,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        viewModel.scenarios.forEach { scenario ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { viewModel.selectScenario(scenario) },
                                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.3f)),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = scenario.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = scenario.type,
                                            style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                                        )
                                    }
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Simulate", tint = CyberCyan, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Actively diagnosing
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0C0F16)),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ACTIVE EVENT: " + (activeScenario?.title?.uppercase() ?: ""),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberPink,
                                    fontWeight = FontWeight.Bold
                                )
                            )

                            IconButton(onClick = { viewModel.resetHealer() }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close diagnostic loop", tint = Color.Gray, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        // Visual Steps pipeline representation
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(Color.Gray.copy(alpha = 0.2f)),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val activeStepIndex = healingStep.ordinal
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(activeStepIndex.toFloat() / 8f)
                                    .fillMaxHeight()
                                    .background(CyberCyan)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Render Step Name badges Grid
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HealingPhaseBadge(label = "1. Detect", isActive = healingStep == HealingStep.DETECT, isDone = healingStep.ordinal > HealingStep.DETECT.ordinal)
                            HealingPhaseBadge(label = "2. Identify", isActive = healingStep == HealingStep.IDENTIFY, isDone = healingStep.ordinal > HealingStep.IDENTIFY.ordinal)
                            HealingPhaseBadge(label = "3. Explain", isActive = healingStep == HealingStep.EXPLAIN, isDone = healingStep.ordinal > HealingStep.EXPLAIN.ordinal)
                            HealingPhaseBadge(label = "4. Suggest", isActive = healingStep == HealingStep.SUGGEST, isDone = healingStep.ordinal > HealingStep.SUGGEST.ordinal)
                            HealingPhaseBadge(label = "5. Confirm", isActive = healingStep == HealingStep.CONFIRM_WAIT, isDone = healingStep.ordinal > HealingStep.CONFIRM_WAIT.ordinal)
                            HealingPhaseBadge(label = "6. Execute", isActive = healingStep == HealingStep.EXECUTE, isDone = healingStep.ordinal > HealingStep.EXECUTE.ordinal)
                            HealingPhaseBadge(label = "7. Verify", isActive = healingStep == HealingStep.VERIFY, isDone = healingStep.ordinal > HealingStep.VERIFY.ordinal)
                            HealingPhaseBadge(label = "8. Report", isActive = healingStep == HealingStep.REPORT, isDone = healingStep.ordinal >= HealingStep.REPORT.ordinal)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Monospace Status Monitor Window
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black)
                                .border(BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f)), RoundedCornerShape(4.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "MONITOR STACKTRACE // FEED:\n" + statusMessage,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = TerminalGreen,
                                    lineHeight = 16.sp
                                )
                            )
                        }

                        // STEP 5: ACTION REQUIREMENT PROMPT
                        if (healingStep == HealingStep.CONFIRM_WAIT) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.approveHealingWorkflow() },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberMint),
                                modifier = Modifier.fillMaxWidth().testTag("emergency_patch_btn"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Security, contentDescription = "Unlock command core", tint = Color.Black)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "AUTHORIZE EMERGENCY HOT-PATCH",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // STEP 6: PROGRESS INDICATOR
                        if (healingStep == HealingStep.EXECUTE) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Column(modifier = Modifier.fillMaxWidth()) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = CyberCyan,
                                    trackColor = Color.Gray.copy(alpha = 0.2f)
                                )
                            }
                        }

                        // STEP 8: RESOLVED METRIC SUMMARY
                        if (healingStep == HealingStep.REPORT) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = CardBackground),
                                border = BorderStroke(1.dp, CyberMint)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Resolved emblem", tint = CyberMint, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "DIAGNOSTIC ARCHIVE: FIXED",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Fixed code: " + (activeScenario?.outputFixed ?: ""),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            color = CyberMint,
                                            fontSize = 11.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Status check return status: 100% operational bounds. Swarm nodes synced.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.resetHealer() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, Color.Gray)
                            ) {
                                Text("Select Another Scenario", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HealingPhaseBadge(label: String, isActive: Boolean, isDone: Boolean) {
    Box(
        modifier = Modifier
            .background(
                color = when {
                    isDone -> CyberMint.copy(alpha = 0.15f)
                    isActive -> CyberCyan.copy(alpha = 0.25f)
                    else -> Color.Black.copy(alpha = 0.2f)
                },
                shape = RoundedCornerShape(6.dp)
            )
            .border(
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isDone -> CyberMint
                        isActive -> CyberCyan
                        else -> Color.Gray.copy(alpha = 0.15f)
                    }
                ),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isDone -> CyberMint
                    isActive -> CyberCyan
                    else -> Color.Gray
                }
            )
        )
    }
}

// Simple FlowRow helper to wrap items onto multiple lines cleanly
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) {
        content()
    }
}

// ==================== STAGE 4: TRUST CORE (Authentication Panel) ====================
@Composable
fun GrozaTrustCoreStage(viewModel: GrozaViewModel) {
    val isAuthenticated by viewModel.isAuthenticated.collectAsState()
    val isOtpSent by viewModel.isOtpSent.collectAsState()
    val authUser by viewModel.authenticatedUser.collectAsState()
    val verifCode by viewModel.keyValidationCode.collectAsState()

    val gmail by viewModel.gmailInput.collectAsState()
    val otp by viewModel.otpInput.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "Lock core validation",
                    tint = if (isAuthenticated) CyberMint else CyberCyan,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isAuthenticated) "ROOT ADMINISTRATIVE ACCESS GRANTED" else "SECURE ENVIRONMENT BOUNDS LOCKED",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                )
                Text(
                    text = if (isAuthenticated) "Authorized as owner of certified resources" else "Verify administrative identity parameters to allow privileged script execution",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray, textAlign = TextAlign.Center),
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        if (!isAuthenticated) {
            if (!isOtpSent) {
                // Phase A: Gmail and OTP setup
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "GOOGLE REGISTER CREDENTIAL DIAG",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = gmail,
                                onValueChange = { viewModel.gmailInput.value = it },
                                label = { Text("Gmail Address", color = Color.Gray) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f)
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth().testTag("gmail_input")
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.requestGmailOtp() },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                modifier = Modifier.fillMaxWidth().testTag("req_otp_btn"),
                                shape = RoundedCornerShape(8.dp),
                                enabled = gmail.contains("@") && gmail.length > 5
                            ) {
                                Text("REQUEST VERIFICATION CODE", color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            } else {
                // Phase B: Entering OTP Code (Predefined validation: '10695' or '12345')
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = BorderStroke(1.dp, CyberPink.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "CRYPTO KEY MFA ENTRY REQUIRED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberPink,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "A simulated OTP code of [10695] was dispatched on target channel for: $authUser",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            OutlinedTextField(
                                value = otp,
                                onValueChange = { viewModel.otpInput.value = it },
                                label = { Text("MFA Verification Pin (5-Digit)", color = Color.Gray) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = CyberPink,
                                    unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f)
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("otp_input")
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.verifySecureOtp() },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberPink),
                                modifier = Modifier.fillMaxWidth().testTag("verify_otp_btn"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("VALIDATE CERTIFIED STATUS", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        } else {
            // Logged in owner certified details
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = BorderStroke(1.dp, CyberMint)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "SECURITY METRICS VERIFIED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = CyberMint,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        HardwareKeyRecord(field = "AUTHORIZED MAIL", valStr = authUser)
                        HardwareKeyRecord(field = "SYSTEM KEY ID", valStr = verifCode)
                        HardwareKeyRecord(field = "ACCESS LEVEL", valStr = "LEVEL_9_ADMIN_SECURE")

                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { viewModel.signOffOwner() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color.Gray)
                        ) {
                            Text("SIGN OFF SYSTEM OWNER", color = Color.White, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HardwareKeyRecord(field: String, valStr: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = field,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                color = Color.LightGray
            )
        )
        Text(
            text = valStr,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
    }
}
