package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AssistantViewModel
import com.example.ui.screens.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val wakeWordTriggered = intent?.getBooleanExtra("WAKE_WORD_TRIGGERED", false) ?: false
        setContent {
            MyApplicationTheme {
                var bootComplete by remember { mutableStateOf(false) }

                if (!bootComplete) {
                    SciFiSplashScreen(onBootComplete = { bootComplete = true })
                } else {
                    AppContent(wakeWordTriggered = wakeWordTriggered)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val wakeWordTriggered = intent.getBooleanExtra("WAKE_WORD_TRIGGERED", false)
        if (wakeWordTriggered) {
            val broadcastIntent = Intent(com.example.voice.PihuVoiceService.ACTION_WAKE_WORD_DETECTED).apply {
                setPackage(packageName)
            }
            sendBroadcast(broadcastIntent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContent(wakeWordTriggered: Boolean = false) {
    val viewModel: AssistantViewModel = viewModel()
    val isPinLocked by viewModel.isPinLocked.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val voiceEnabled by viewModel.voiceEnabled.collectAsStateWithLifecycle()
    val isBubbleFloating by viewModel.isBubbleFloating.collectAsStateWithLifecycle()

    val context = LocalContext.current

    LaunchedEffect(wakeWordTriggered) {
        if (wakeWordTriggered) {
            val broadcastIntent = Intent(com.example.voice.PihuVoiceService.ACTION_WAKE_WORD_DETECTED).apply {
                setPackage(context.packageName)
            }
            context.sendBroadcast(broadcastIntent)
        }
    }

    // Request permissions dynamically
    val permissionsToRequest = arrayOf(
        android.Manifest.permission.RECORD_AUDIO,
        android.Manifest.permission.CALL_PHONE,
        android.Manifest.permission.SEND_SMS,
        android.Manifest.permission.READ_CONTACTS,
        android.Manifest.permission.CAMERA,
        android.Manifest.permission.POST_NOTIFICATIONS
    )

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[android.Manifest.permission.RECORD_AUDIO] ?: false
        if (micGranted) {
            viewModel.startWakeWordDetection()
        } else {
            Toast.makeText(context, "Microphone permission is required for Voice features.", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        permissionsLauncher.launch(permissionsToRequest)
    }

    if (isPinLocked) {
        SciFiLockScreen(viewModel = viewModel, onUnlock = { /* Lock screen handles internally */ })
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "PIHU AI",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF00E5FF),
                                    letterSpacing = 2.sp
                                )
                            }
                            Text(
                                text = "Ji $userName, kaise madad karun?",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    },
                    actions = {
                        // Real-time Clock Indicator
                        var currentTime by remember { mutableStateOf("") }
                        LaunchedEffect(Unit) {
                            while (true) {
                                currentTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                                kotlinx.coroutines.delay(1000)
                            }
                        }

                        Text(
                            text = currentTime,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 16.dp)
                        )

                        // Quick speech toggle
                        IconButton(onClick = { viewModel.setVoiceEnabled(!voiceEnabled) }) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Toggle Speech Out",
                                tint = if (voiceEnabled) Color(0xFF00E676) else Color.Red
                            )
                        }

                        // Lock app button
                        IconButton(onClick = { viewModel.lockApp() }) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Lock assistant screen",
                                tint = Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF040814),
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xFF040814),
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = currentTab == "chat",
                        onClick = { viewModel.setCurrentTab("chat") },
                        icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Chat") },
                        label = { Text("Chat", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = Color(0xFF00E5FF),
                            indicatorColor = Color(0xFF00E5FF),
                            unselectedIconColor = Color.White.copy(alpha = 0.5f),
                            unselectedTextColor = Color.White.copy(alpha = 0.5f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentTab == "features",
                        onClick = { viewModel.setCurrentTab("features") },
                        icon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Smart Tools") },
                        label = { Text("Tools", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = Color(0xFF00E5FF),
                            indicatorColor = Color(0xFF00E5FF),
                            unselectedIconColor = Color.White.copy(alpha = 0.5f),
                            unselectedTextColor = Color.White.copy(alpha = 0.5f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentTab == "todo",
                        onClick = { viewModel.setCurrentTab("todo") },
                        icon = { Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Todos") },
                        label = { Text("Reminders", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = Color(0xFF00E5FF),
                            indicatorColor = Color(0xFF00E5FF),
                            unselectedIconColor = Color.White.copy(alpha = 0.5f),
                            unselectedTextColor = Color.White.copy(alpha = 0.5f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentTab == "settings",
                        onClick = { viewModel.setCurrentTab("settings") },
                        icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = Color(0xFF00E5FF),
                            indicatorColor = Color(0xFF00E5FF),
                            unselectedIconColor = Color.White.copy(alpha = 0.5f),
                            unselectedTextColor = Color.White.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040814))
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                // Animated page transitions
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                    },
                    label = "tab_transitions"
                ) { targetTab ->
                    when (targetTab) {
                        "chat" -> ChatScreen(viewModel = viewModel)
                        "features" -> FeaturesScreen(viewModel = viewModel)
                        "todo" -> TodoScreen(viewModel = viewModel)
                        "settings" -> SettingsScreen(viewModel = viewModel)
                    }
                }

                // Drag-and-drop hovering bubble overlay
                if (isBubbleFloating) {
                    FloatingBubbleOverlay(viewModel = viewModel)
                }
            }
        }
    }
}
