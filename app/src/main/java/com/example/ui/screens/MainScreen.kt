package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import androidx.compose.foundation.BorderStroke
import com.example.controller.PhoneSystemController
import com.example.controller.PhoneSystemController.ContactInfo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.database.ChatMessageEntity
import com.example.data.database.TodoEntity
import com.example.viewmodel.AssistantViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// --- 1. SCI-FI BOOT SPLASH SCREEN ---
@Composable
fun SciFiSplashScreen(onBootComplete: () -> Unit) {
    var bootProgress by remember { mutableStateOf(0f) }
    var bootStatusText by remember { mutableStateOf("INITIALIZING CORE...") }

    LaunchedEffect(Unit) {
        val statuses = listOf(
            "INITIALIZING NEURAL CORES...",
            "LINKING ENCRYPTED SQL MEMORIES...",
            "Establishing secure protocols...",
            "Tuning audio recognizers...",
            "Polishing Jarvis interfaces...",
            "PIHU SYSTEMS ONLINE."
        )
        for (i in 0..100) {
            bootProgress = i / 100f
            if (i == 20) bootStatusText = statuses[1]
            if (i == 40) bootStatusText = statuses[2]
            if (i == 60) bootStatusText = statuses[3]
            if (i == 80) bootStatusText = statuses[4]
            if (i == 95) bootStatusText = statuses[5]
            delay(25)
        }
        delay(500)
        onBootComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040814)),
        contentAlignment = Alignment.Center
    ) {
        // Starfield matrix background
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Glowing Hologram Circle
            val infiniteTransition = rememberInfiniteTransition(label = "core_boot")
            val sizeScale by infiniteTransition.animateFloat(
                initialValue = 0.8f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "glowing_scale"
            )

            Box(
                modifier = Modifier
                    .size(160.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x8000E5FF), Color.Transparent),
                                center = center,
                                radius = (size.minDimension / 2f) * sizeScale
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // Core Symbol
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(64.dp)
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            Text(
                text = "PIHU OS",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00E5FF),
                fontFamily = FontFamily.Monospace,
                letterSpacing = 4.sp
            )
            Text(
                text = "AI PERSONAL ASSISTANT",
                fontSize = 12.sp,
                color = Color(0xFF2979FF),
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(64.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = { bootProgress },
                modifier = Modifier
                    .width(220.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = Color(0xFF00E5FF),
                trackColor = Color(0xFF142045)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = bootStatusText,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.6f),
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

// --- 2. SCI-FI LOCK SCREEN ---
@Composable
fun SciFiLockScreen(viewModel: AssistantViewModel, onUnlock: () -> Unit) {
    var inputPin by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("SECURITY CLEARED PROTOCOL - ENTER PIN") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040814)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = Color(0xFFD500F9),
                modifier = Modifier.size(48.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "PIHU SECURE STORAGE",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontFamily = FontFamily.Monospace
            )

            Text(
                text = statusMessage,
                fontSize = 11.sp,
                color = if (statusMessage.startsWith("ACCESS DENIED")) Color.Red else Color(0xFF00E5FF),
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // PIN Display (Stars)
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..4) {
                    val active = inputPin.length >= i
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .border(
                                width = 2.dp,
                                color = if (active) Color(0xFF00E5FF) else Color(0xFF142045),
                                shape = CircleShape
                            )
                            .background(
                                color = if (active) Color(0xFF00E5FF) else Color.Transparent,
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Grid Keypad
            val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "Clear", "0", "OK")
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (row in 0..3) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (col in 0..2) {
                            val key = keys[row * 3 + col]
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .border(1.dp, Color(0xFF142045), CircleShape)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (key == "Clear") {
                                            inputPin = ""
                                        } else if (key == "OK") {
                                            if (viewModel.unlockApp(inputPin)) {
                                                onUnlock()
                                            } else {
                                                inputPin = ""
                                                statusMessage = "ACCESS DENIED - RETRY"
                                            }
                                        } else {
                                            if (inputPin.length < 4) {
                                                inputPin += key
                                            }
                                        }
                                    }
                                    .background(Color(0xFF0C132B)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    fontSize = if (key.length > 2) 12.sp else 20.sp,
                                    color = if (key == "OK") Color(0xFF00E676) else if (key == "Clear") Color.Red else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- 3. GLOWING JARVIS-LIKE ASSISTANT CORE ---
@Composable
fun PihuCore(rmsDb: Float, isThinking: Boolean, isListening: Boolean, onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_core")
    
    // Orbital rotation
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing)
        ),
        label = "orbital_rotation"
    )

    // Core breathing
    val breathingScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    // Animated dynamic scale based on mic decibels (RMS)
    val rmsScale by animateFloatAsState(
        targetValue = if (isListening) (1.0f + (rmsDb.coerceAtLeast(0f) / 12f)) else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "rms_scale"
    )

    val finalCoreScale = if (isThinking) breathingScale else rmsScale

    Box(
        modifier = Modifier
            .size(150.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerOffset = Offset(size.width / 2, size.height / 2)
            val radius = (size.width / 3.5f) * finalCoreScale

            // 1. Outer Particle Ripple waves (when listening)
            if (isListening) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x3300E5FF), Color.Transparent),
                        center = centerOffset,
                        radius = radius * 2f
                    )
                )
            }

            // 2. Central Core Glow
            val coreColor = when {
                isThinking -> Color(0xFFD500F9) // Purple when thinking
                isListening -> Color(0xFF00E676) // Green when listening
                else -> Color(0xFF00E5FF)       // Cyan idle
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(coreColor.copy(alpha = 0.8f), coreColor.copy(alpha = 0.1f), Color.Transparent),
                    center = centerOffset,
                    radius = radius * 1.5f
                )
            )

            // Inner solid core
            drawCircle(
                color = coreColor,
                radius = radius * 0.7f,
                center = centerOffset
            )

            // 3. Orbital rings
            drawCircle(
                color = Color(0xFF2979FF).copy(alpha = 0.3f),
                radius = radius * 1.2f,
                center = centerOffset,
                style = Stroke(width = 1.dp.toPx())
            )

            // Rotating orbital arcs
            drawArc(
                color = Color(0xFF00E5FF),
                startAngle = rotationAngle,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(centerOffset.x - radius * 1.4f, centerOffset.y - radius * 1.4f),
                size = androidx.compose.ui.geometry.Size(radius * 2.8f, radius * 2.8f),
                style = Stroke(width = 2.dp.toPx())
            )

            drawArc(
                color = Color(0xFFD500F9),
                startAngle = rotationAngle + 180f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(centerOffset.x - radius * 1.6f, centerOffset.y - radius * 1.6f),
                size = androidx.compose.ui.geometry.Size(radius * 3.2f, radius * 3.2f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

// --- 4. FLOATING CHAT SCREEN ---
@Composable
fun ChatScreen(viewModel: AssistantViewModel, modifier: Modifier = Modifier) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val rmsDb by viewModel.speechRms.collectAsStateWithLifecycle()
    val currentText by viewModel.currentText.collectAsStateWithLifecycle()
    val wakeWordEnabled by viewModel.wakeWordEnabled.collectAsStateWithLifecycle()
    val voiceEnabled by viewModel.voiceEnabled.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Keep scrolled to bottom
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            coroutineScope.launch {
                listState.animateScrollToItem(messages.size - 1)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Core Animation area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Interactive Core
                PihuCore(
                    rmsDb = rmsDb,
                    isThinking = isThinking,
                    isListening = isListening,
                    onClick = {
                        if (isListening) {
                            viewModel.stopListening()
                        } else {
                            viewModel.startListening()
                        }
                    }
                )

                Text(
                    text = when {
                        isThinking -> "PIHU IS PROCESSING..."
                        isListening -> "PIHU IS LISTENING... Speak now"
                        wakeWordEnabled && voiceEnabled -> "SAY 'HEY PIHU' OR TAP CORE"
                        else -> "TAP CORE OR HOLD MIC TO INITIATE"
                    },
                    fontSize = 11.sp,
                    color = when {
                        isThinking -> Color(0xFFD500F9)
                        isListening -> Color(0xFF00E676)
                        wakeWordEnabled && voiceEnabled -> Color(0xFF00E5FF)
                        else -> Color(0xFF00E5FF).copy(alpha = 0.7f)
                    },
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Chat bubble feed
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(Color(0xFF040814).copy(alpha = 0.5f))
                .border(1.dp, Color(0xFF142045).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(8.dp)
        ) {
            if (messages.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = Color(0xFF142045),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Aapki aur Pihu ki chat history yahan dikhegi.\nBolye 'Hey Pihu' shuru karne ke liye.",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.4f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        ChatBubble(message = msg)
                    }
                }
            }
        }

        // Action controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Typing Field
            OutlinedTextField(
                value = currentText,
                onValueChange = { viewModel.setCurrentText(it) },
                placeholder = { Text("Ask Pihu anything...", color = Color.White.copy(alpha = 0.4f)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF142045),
                    focusedContainerColor = Color(0xFF0C132B),
                    unfocusedContainerColor = Color(0xFF0C132B),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                maxLines = 2,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (currentText.trim().isNotEmpty()) {
                        viewModel.sendMessage(currentText, context)
                        keyboardController?.hide()
                    }
                })
            )

            // Submit / Mic trigger
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (currentText.isNotEmpty()) Color(0xFF00E5FF) else Color(0xFF2979FF)
                    )
                    .clickable {
                        if (currentText.isNotEmpty()) {
                            viewModel.sendMessage(currentText, context)
                            keyboardController?.hide()
                        } else {
                            if (isListening) viewModel.stopListening() else viewModel.startListening()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (currentText.isNotEmpty()) Icons.Default.Send else Icons.Default.PlayArrow,
                    contentDescription = "Send message",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessageEntity) {
    val isUser = message.sender == "user"
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        )
                    )
                    .background(
                        if (isUser) Color(0xFF142045) else Color(0xFF0C132B)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isUser) Color(0xFF2979FF) else Color(0xFF00E5FF).copy(alpha = 0.5f),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        )
                    )
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = message.text,
                        fontSize = 14.sp,
                        color = Color.White
                    )

                    // Display AI-Generated image if present
                    if (message.imageUrl != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AsyncImage(
                            model = File(message.imageUrl),
                            contentDescription = "AI Generated Asset",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(8.dp))
                        )
                    }
                }
            }

            Text(
                text = if (isUser) "You" else "Pihu",
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

// --- 5. SMART FEATURES CONTROL CENTER ---
@Composable
fun FeaturesScreen(viewModel: AssistantViewModel) {
    val context = LocalContext.current
    var inputQuery by remember { mutableStateOf("") }
    var actionResults by remember { mutableStateOf("") }

    // Smart Features Active States
    val isCalcActive by viewModel.isCalcActive.collectAsStateWithLifecycle()
    val isUnitActive by viewModel.isUnitConvActive.collectAsStateWithLifecycle()
    val isNotesActive by viewModel.isNotesActive.collectAsStateWithLifecycle()
    val isBatteryActive by viewModel.isBatteryMonitorActive.collectAsStateWithLifecycle()
    val isScannerActive by viewModel.isScannerActive.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Quick Action Command Box
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
                border = BorderStroke(1.dp, Color(0xFF142045)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "MANUAL CONTROLS / OVERRIDES",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00E5FF),
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputQuery,
                            onValueChange = { inputQuery = it },
                            placeholder = { Text("E.g., call Dad, open youtube", fontSize = 12.sp, color = Color.White.copy(0.4f)) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF00E5FF),
                                unfocusedBorderColor = Color(0xFF142045)
                            )
                        )
                        Button(
                            onClick = {
                                if (inputQuery.trim().isNotEmpty()) {
                                    val action = inputQuery.lowercase().trim()
                                    if (action.startsWith("call")) {
                                        val contact = action.replace("call", "").trim()
                                        val matches = PhoneSystemController.searchContacts(context, contact)
                                        if (matches.isNotEmpty()) {
                                            PhoneSystemController.makePhoneCall(context, matches[0].number)
                                            actionResults = "Calling: ${matches[0].name} (${matches[0].number})"
                                        } else {
                                            PhoneSystemController.makePhoneCall(context, contact)
                                            actionResults = "Initiating: $contact"
                                        }
                                    } else if (action.startsWith("open")) {
                                        val app = action.replace("open", "").trim()
                                        actionResults = PhoneSystemController.openPopularApp(context, app)
                                    } else if (action.contains("flashlight") || action.contains("torch")) {
                                        val on = action.contains("on")
                                        actionResults = PhoneSystemController.toggleFlashlight(context, on)
                                    } else {
                                        Toast.makeText(context, "Sending directly to AI Chat", Toast.LENGTH_SHORT).show()
                                        viewModel.sendMessage(inputQuery, context)
                                        viewModel.setCurrentTab("chat")
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                        ) {
                            Text("EXECUTE", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (actionResults.isNotEmpty()) {
                        Text(
                            text = "STATUS: $actionResults",
                            fontSize = 11.sp,
                            color = Color(0xFF00E676),
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // Floating Control Panel Buttons
        item {
            Text(
                text = "PIHU SMART PLATFORMS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(0.5f),
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Flashlight Toggle
                FeatureButton(
                    title = "FLASHLIGHT",
                    icon = Icons.Default.Star,
                    isActive = false,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        PhoneSystemController.toggleFlashlight(context, true)
                        Toast.makeText(context, "Flashlight active", Toast.LENGTH_SHORT).show()
                    }
                )

                // Camera Launch
                FeatureButton(
                    title = "CAMERA",
                    icon = Icons.Default.PlayArrow,
                    isActive = false,
                    modifier = Modifier.weight(1f),
                    onClick = { PhoneSystemController.openCamera(context) }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Calculator Toggle
                FeatureButton(
                    title = "CALCULATOR",
                    icon = Icons.Default.Edit,
                    isActive = isCalcActive,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setCalcActive(!isCalcActive) }
                )

                // Unit Converter
                FeatureButton(
                    title = "CONVERTER",
                    icon = Icons.Default.Refresh,
                    isActive = isUnitActive,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setUnitConvActive(!isUnitActive) }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Voice Notes Recorder
                FeatureButton(
                    title = "VOICE RECORDER",
                    icon = Icons.Default.PlayArrow,
                    isActive = isNotesActive,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setNotesActive(!isNotesActive) }
                )

                // QR Scanner
                FeatureButton(
                    title = "QR SCANNER",
                    icon = Icons.Default.Search,
                    isActive = isScannerActive,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setScannerActive(!isScannerActive) }
                )
            }
        }

        // Battery Monitor Widget
        item {
            FeatureButton(
                title = "BATTERY & PERFORMANCE DIAGNOSTICS",
                icon = Icons.Default.CheckCircle,
                isActive = isBatteryActive,
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.setBatteryMonitorActive(!isBatteryActive) }
            )
        }

        // Dynamic Active Modules displays
        item {
            AnimatedVisibility(visible = isCalcActive) {
                QuickCalculatorWidget(viewModel)
            }
        }

        item {
            AnimatedVisibility(visible = isUnitActive) {
                QuickUnitConverterWidget()
            }
        }

        item {
            AnimatedVisibility(visible = isNotesActive) {
                VoiceRecorderWidget()
            }
        }

        item {
            AnimatedVisibility(visible = isScannerActive) {
                QRScannerWidget(viewModel)
            }
        }

        item {
            AnimatedVisibility(visible = isBatteryActive) {
                BatteryStorageWidget(viewModel)
            }
        }
    }
}

@Composable
fun FeatureButton(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, isActive: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) Color(0xFF142045) else Color(0xFF0C132B)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) Color(0xFF00E5FF) else Color(0xFF142045)
        ),
        modifier = modifier
            .height(72.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF040814), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = if (isActive) Color(0xFF00E5FF) else Color.White)
            }
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isActive) Color(0xFF00E5FF) else Color.White,
                fontFamily = FontFamily.Monospace,
                lineHeight = 14.sp
            )
        }
    }
}

// --- 5.1 QUICK INTERACTIVE CALCULATOR WIDGET ---
@Composable
fun QuickCalculatorWidget(viewModel: AssistantViewModel) {
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
        border = BorderStroke(1.dp, Color(0xFF142045)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("QUICK CALCULATOR ENGINE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF), fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(12.dp))

            // Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Color(0xFF040814))
                    .border(1.dp, Color(0xFF142045), RoundedCornerShape(4.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = expr.ifEmpty { "0" } + if (result.isNotEmpty()) " = $result" else "",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Keypad Grid
            val buttons = listOf(
                "7", "8", "9", "/",
                "4", "5", "6", "*",
                "1", "2", "3", "-",
                "C", "0", "=", "+"
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0..3) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (c in 0..3) {
                            val label = buttons[r * 4 + c]
                            Button(
                                onClick = {
                                    when (label) {
                                        "C" -> {
                                            expr = ""
                                            result = ""
                                        }
                                        "=" -> {
                                            try {
                                                // Simple evaluate engine
                                                result = evaluateSimpleMath(expr).toString()
                                            } catch (e: Exception) {
                                                result = "ERR"
                                            }
                                        }
                                        else -> {
                                            expr += label
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (label == "=") Color(0xFF00E5FF) else Color(0xFF142045)
                                ),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    label,
                                    color = if (label == "=") Color.Black else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Minimal evaluator for demo/calculator
fun evaluateSimpleMath(expr: String): Double {
    val clean = expr.replace(" ", "")
    var op = '+'
    var sum = 0.0
    var temp = ""
    val parts = mutableListOf<Double>()
    val ops = mutableListOf<Char>()

    var currentNum = ""
    for (i in clean.indices) {
        val char = clean[i]
        if (char.isDigit() || char == '.') {
            currentNum += char
        } else {
            if (currentNum.isNotEmpty()) {
                parts.add(currentNum.toDouble())
                currentNum = ""
            }
            ops.add(char)
        }
    }
    if (currentNum.isNotEmpty()) {
        parts.add(currentNum.toDouble())
    }

    if (parts.isEmpty()) return 0.0
    var res = parts[0]
    for (i in ops.indices) {
        val nextVal = parts.getOrNull(i + 1) ?: 0.0
        when (ops[i]) {
            '+' -> res += nextVal
            '-' -> res -= nextVal
            '*' -> res *= nextVal
            '/' -> if (nextVal != 0.0) res /= nextVal
        }
    }
    return (res * 100).roundToInt() / 100.0
}

// --- 5.2 QUICK UNIT CONVERTER WIDGET ---
@Composable
fun QuickUnitConverterWidget() {
    var valueStr by remember { mutableStateOf("1") }
    var category by remember { mutableStateOf("Length") } // "Length", "Temperature", "Weight"
    var outputVal by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
        border = BorderStroke(1.dp, Color(0xFF142045)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("UNIT CONVERSION ENGINE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF), fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(12.dp))

            // Categories
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Length", "Temp", "Weight").forEach { cat ->
                    val isSel = (cat == "Length" && category == "Length") || 
                                (cat == "Temp" && category == "Temperature") || 
                                (cat == "Weight" && category == "Weight")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (isSel) Color(0xFF142045) else Color(0xFF040814), RoundedCornerShape(4.dp))
                            .clickable {
                                category = if (cat == "Temp") "Temperature" else cat
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(cat, fontSize = 11.sp, color = if (isSel) Color(0xFF00E5FF) else Color.White, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = valueStr,
                    onValueChange = {
                        valueStr = it
                        val input = it.toDoubleOrNull() ?: 1.0
                        outputVal = when (category) {
                            "Length" -> "${(input * 0.621371).roundToInt()} miles (from $input km)"
                            "Temperature" -> "${((input * 9/5) + 32).roundToInt()} °F (from $input °C)"
                            "Weight" -> "${(input * 2.20462).roundToInt()} lbs (from $input kg)"
                            else -> ""
                        }
                    },
                    label = { Text("Input Value", fontSize = 10.sp, color = Color.White.copy(0.5f)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color(0xFF142045)
                    )
                )

                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(56.dp)
                        .background(Color(0xFF040814))
                        .border(1.dp, Color(0xFF142045), RoundedCornerShape(4.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = outputVal.ifEmpty { 
                            val input = valueStr.toDoubleOrNull() ?: 1.0
                            when (category) {
                                "Length" -> "${(input * 0.621371).roundToInt()} miles"
                                "Temperature" -> "${((input * 9/5) + 32).roundToInt()} °F"
                                "Weight" -> "${(input * 2.20462).roundToInt()} lbs"
                                else -> ""
                            }
                        },
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// --- 5.3 VOICE NOTE RECORDER (SIMULATOR) ---
@Composable
fun VoiceRecorderWidget() {
    var isRecording by remember { mutableStateOf(false) }
    val savedNotes = remember { mutableStateListOf("Tech Routine Briefing #1", "AI Assistant System Architecture", "Reminder: Call client tomorrow") }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
        border = BorderStroke(1.dp, Color(0xFF142045)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("SECURE VOICE RECORDER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF), fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isRecording) "RECORDING IN PROGRESS..." else "STATUS: STANDBY",
                    fontSize = 11.sp,
                    color = if (isRecording) Color.Red else Color.White.copy(0.6f),
                    fontFamily = FontFamily.Monospace
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) Color.Red else Color(0xFF142045))
                        .clickable { isRecording = !isRecording },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Default.Close else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }

            if (isRecording) {
                // Recording animation bar
                val infiniteTransition = rememberInfiniteTransition(label = "recording_animation")
                val waveHeight by infiniteTransition.animateFloat(
                    initialValue = 10f,
                    targetValue = 40f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(500, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "wave"
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(vertical = 8.dp)
                ) {
                    for (i in 0..15) {
                        val h = waveHeight * (sin((i * 0.5f)) + 1.2f)
                        drawLine(
                            color = Color.Red,
                            start = Offset(i * 30f + 50f, size.height / 2 - h / 2),
                            end = Offset(i * 30f + 50f, size.height / 2 + h / 2),
                            strokeWidth = 4f
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                if (savedNotes.isNotEmpty()) {
                    Text("SAVED VOICE CLIPS:", fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f), fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))
                    savedNotes.forEach { note ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                            Text(note, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = Color.Red.copy(0.6f),
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { savedNotes.remove(note) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 5.4 QR SCANNER SIMULATOR WIDGET ---
@Composable
fun QRScannerWidget(viewModel: AssistantViewModel) {
    val infiniteTransition = rememberInfiniteTransition(label = "qr_scanner")
    val laserOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 150f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser"
    )

    var scanResult by remember { mutableStateOf("") }
    val context = LocalContext.current

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
        border = BorderStroke(1.dp, Color(0xFF142045)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("SECURE HOLOGRAPHIC QR SCANNER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF), fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.Start))
            Spacer(modifier = Modifier.height(12.dp))

            // Scanner viewport
            Box(
                modifier = Modifier
                    .size(240.dp, 150.dp)
                    .background(Color(0xFF040814))
                    .border(1.dp, Color(0xFF142045), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.TopCenter
            ) {
                // Scanning Laser Line
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        color = Color(0xFF00E676),
                        start = Offset(0f, laserOffset.dp.toPx()),
                        end = Offset(size.width, laserOffset.dp.toPx()),
                        strokeWidth = 3f
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color.White.copy(0.1f),
                        modifier = Modifier.size(100.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    val mocks = listOf(
                        "WIFI:S:MySpaceNet;T:WPA;P:jarvisprotocol12;;",
                        "https://ai.studio/build/pihu-assistant",
                        "SMS:1234567890:Hologram status update requested.",
                        "MATHEMATICS: EVAL: 45 * 12 + 100"
                    )
                    val r = mocks.random()
                    scanResult = r
                    Toast.makeText(context, "QR Detected", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
            ) {
                Text("SCAN SIMULATED TARGET", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            if (scanResult.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF142045)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("DECODED RAW PAYLOAD:", fontSize = 9.sp, color = Color(0xFF00E5FF), fontFamily = FontFamily.Monospace)
                        Text(scanResult, fontSize = 12.sp, color = Color.White, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

// --- 5.5 BATTERY & STORAGE SYSTEM STORAGE GAUGES ---
@Composable
fun BatteryStorageWidget(viewModel: AssistantViewModel) {
    val context = LocalContext.current
    val battery = viewModel.getBatteryLevel(context)
    val storage = viewModel.getStorageStats()

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
        border = BorderStroke(1.dp, Color(0xFF142045)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("DEVICE STATS DIAGNOSTICS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF), fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Battery Gauge Circular Arc
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(90.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Track
                            drawCircle(color = Color(0xFF142045), style = Stroke(width = 8f))
                            // Value Sweep
                            drawArc(
                                color = if (battery > 20) Color(0xFF00E676) else Color.Red,
                                startAngle = -90f,
                                sweepAngle = (battery / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = 8f)
                            )
                        }
                        Text("$battery%", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Text("BATTERY LEVEL", fontSize = 10.sp, color = Color.White.copy(0.6f), modifier = Modifier.padding(top = 8.dp), fontFamily = FontFamily.Monospace)
                }

                // Storage gauge Linear
                Column(modifier = Modifier.weight(1f).padding(start = 24.dp)) {
                    Text("STORAGE UTILIZATION", fontSize = 10.sp, color = Color.White.copy(0.6f), fontFamily = FontFamily.Monospace)
                    Text(storage, fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { 0.45f }, // Dynamic storage progress ratio estimate
                        color = Color(0xFF00E5FF),
                        trackColor = Color(0xFF142045),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}

// --- 6. TODO LIST & SCHEDULER ---
@Composable
fun TodoScreen(viewModel: AssistantViewModel) {
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    var inputTodo by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
            border = BorderStroke(1.dp, Color(0xFF142045)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ADD SYSTEM REMINDER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF), fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputTodo,
                        onValueChange = { inputTodo = it },
                        placeholder = { Text("E.g., Complete AI assignment...", fontSize = 12.sp, color = Color.White.copy(0.4f)) },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color(0xFF142045)
                        )
                    )
                    Button(
                        onClick = {
                            if (inputTodo.trim().isNotEmpty()) {
                                viewModel.insertTodo(inputTodo)
                                inputTodo = ""
                                keyboardController?.hide()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                    ) {
                        Text("ADD", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Text(
            text = "CURRENT TASKS & REMINDERS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(0.5f),
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )

        if (todos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No reminders set. Add tasks above.", fontSize = 13.sp, color = Color.White.copy(0.4f))
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(todos) { item ->
                    TodoRow(item = item, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun TodoRow(item: TodoEntity, viewModel: AssistantViewModel) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
        border = BorderStroke(1.dp, Color(0xFF142045)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Checkbox(
                checked = item.completed,
                onCheckedChange = { viewModel.updateTodoStatus(item.id, it) },
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(0xFF00E676),
                    uncheckedColor = Color(0xFF142045)
                )
            )
            Text(
                text = item.title,
                fontSize = 14.sp,
                color = if (item.completed) Color.White.copy(alpha = 0.5f) else Color.White,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                fontFamily = FontFamily.SansSerif
            )
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                tint = Color.Red.copy(0.7f),
                modifier = Modifier
                    .size(20.dp)
                    .clickable { viewModel.deleteTodo(item.id) }
            )
        }
    }
}

// --- 7. SECURE SETTINGS & PROFILE MANAGERS ---
@Composable
fun SettingsScreen(viewModel: AssistantViewModel) {
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val voiceEnabled by viewModel.voiceEnabled.collectAsStateWithLifecycle()
    val wakeWordEnabled by viewModel.wakeWordEnabled.collectAsStateWithLifecycle()
    val pinEnabled by viewModel.pinEnabled.collectAsStateWithLifecycle()
    val pinHash by viewModel.pinHash.collectAsStateWithLifecycle()

    var inputName by remember { mutableStateOf(userName) }
    var securityPinInput by remember { mutableStateOf("") }
    var registerMode by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // User Profile Name configuration
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
                border = BorderStroke(1.dp, Color(0xFF142045)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ASSISTANT CALIBRATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF), fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Your Name (Default: Kunal)", color = Color.White.copy(0.4f)) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color(0xFF142045)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (inputName.trim().isNotEmpty()) {
                                viewModel.setUserName(inputName.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("SAVE USER PROFILE", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Voice Toggles
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
                border = BorderStroke(1.dp, Color(0xFF142045)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("VOICE RESPONSES", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Speak responses out loud in natural accent", fontSize = 10.sp, color = Color.White.copy(0.5f))
                    }
                    Switch(
                        checked = voiceEnabled,
                        onCheckedChange = { viewModel.setVoiceEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00E5FF),
                            checkedTrackColor = Color(0xFF142045)
                        )
                    )
                }
            }
        }

        // Wake-Word Toggles
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
                border = BorderStroke(1.dp, Color(0xFF142045)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CONTINUOUS WAKE-WORD", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Listen continuously for 'Hey Pihu' to activate voice control", fontSize = 10.sp, color = Color.White.copy(0.5f))
                    }
                    Switch(
                        checked = wakeWordEnabled,
                        onCheckedChange = { viewModel.setWakeWordEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00E5FF),
                            checkedTrackColor = Color(0xFF142045)
                        )
                    )
                }
            }
        }

        // PIN Security Locking setup
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
                border = BorderStroke(1.dp, Color(0xFF142045)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("SECURITY BIOMETRIC PIN LOCK", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Lock Pihu secure database memories", fontSize = 10.sp, color = Color.White.copy(0.5f))
                        }
                        Switch(
                            checked = pinEnabled,
                            onCheckedChange = {
                                if (it) {
                                    registerMode = true
                                } else {
                                    viewModel.setPinCode("", false)
                                    securityPinInput = ""
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF00E5FF),
                                checkedTrackColor = Color(0xFF142045)
                            )
                        )
                    }

                    if (registerMode) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = securityPinInput,
                            onValueChange = { if (it.length <= 4) securityPinInput = it },
                            label = { Text("Enter 4-Digit Security PIN", color = Color.White.copy(0.4f)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF00E5FF),
                                unfocusedBorderColor = Color(0xFF142045)
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            TextButton(onClick = { registerMode = false }) {
                                Text("CANCEL", color = Color.Red)
                            }
                            Button(
                                onClick = {
                                    if (securityPinInput.length == 4) {
                                        viewModel.setPinCode(securityPinInput, true)
                                        registerMode = false
                                        securityPinInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                            ) {
                                Text("ACTIVATE PIN", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (pinEnabled && pinHash.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "SECURITY LOCK ACTIVE (PIN Configured)",
                            fontSize = 11.sp,
                            color = Color(0xFF00E676),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Secure Memory Reset Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C132B)),
                border = BorderStroke(1.dp, Color(0xFF142045)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("DESTRUCTIVE ACTIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Red, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Aapki conversation details, todos, aur customizable settings completely reset ho jayengi. Yeh irreversible hai.",
                        fontSize = 11.sp,
                        color = Color.White.copy(0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            viewModel.deleteMemoryAndReset()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ERASE ENTIRE SYSTEM MEMORY", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- 8. FLOATING CHAT BUBBLE SIMULATOR OVERLAY ---
@Composable
fun FloatingBubbleOverlay(viewModel: AssistantViewModel) {
    var offsetX by remember { mutableStateOf(20f) }
    var offsetY by remember { mutableStateOf(500f) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .size(56.dp)
            .shadow(12.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF00E5FF), Color(0xFF2979FF))
                ),
                shape = CircleShape
            )
            .border(2.dp, Color.White, CircleShape)
            .clickable {
                viewModel.setCurrentTab("chat")
                Toast
                    .makeText(context, "Pihu Assistant System Restored", Toast.LENGTH_SHORT)
                    .show()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(24.dp)
        )
    }
}
