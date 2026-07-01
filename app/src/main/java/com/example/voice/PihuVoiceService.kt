package com.example.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.util.Locale

class PihuVoiceService : Service() {
    private val TAG = "PihuVoiceService"
    private val NOTIFICATION_ID = 1010
    private val CHANNEL_ID = "pihu_voice_service_channel"

    private var sttHelper: SpeechToTextHelper? = null
    private var isReceiverRegistered = false

    private val serviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PAUSE_LISTENING -> {
                    Log.d(TAG, "Received broadcast to pause listening")
                    sttHelper?.stopWakeWordDetection()
                }
                ACTION_RESUME_LISTENING -> {
                    Log.d(TAG, "Received broadcast to resume listening")
                    sttHelper?.startWakeWordDetection()
                }
            }
        }
    }

    companion object {
        const val ACTION_PAUSE_LISTENING = "com.example.voice.ACTION_PAUSE_LISTENING"
        const val ACTION_RESUME_LISTENING = "com.example.voice.ACTION_RESUME_LISTENING"
        const val ACTION_WAKE_WORD_DETECTED = "com.example.voice.ACTION_WAKE_WORD_DETECTED"

        fun startService(context: Context) {
            val intent = Intent(context, PihuVoiceService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, PihuVoiceService::class.java)
            context.stopService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "PihuVoiceService created")
        createNotificationChannel()
        startForegroundWithNotification()

        // Register receiver for internal communication
        val filter = IntentFilter().apply {
            addAction(ACTION_PAUSE_LISTENING)
            addAction(ACTION_RESUME_LISTENING)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(serviceReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(serviceReceiver, filter)
        }
        isReceiverRegistered = true

        initializeWakeWordHelper()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "PihuVoiceService onStartCommand")
        startForegroundWithNotification()
        sttHelper?.startWakeWordDetection()
        return START_STICKY
    }

    private fun initializeWakeWordHelper() {
        sttHelper = SpeechToTextHelper(
            context = this,
            onResults = { /* Not used in wake-word mode */ },
            onError = { err ->
                Log.e(TAG, "STT error: $err")
            },
            onPartialResults = { /* Not used in wake-word mode */ },
            onRmsChanged = { /* Not used in wake-word mode */ },
            onWakeWordDetected = {
                Log.d(TAG, "Wake-word triggered in Service!")
                
                // 1. Send Local Broadcast to update UI and VM if app is open
                val broadcastIntent = Intent(ACTION_WAKE_WORD_DETECTED).apply {
                    setPackage(packageName)
                }
                sendBroadcast(broadcastIntent)

                // 2. Launch MainActivity to bring it to foreground
                val launchIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra("WAKE_WORD_TRIGGERED", true)
                }
                try {
                    startActivity(launchIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to launch MainActivity directly", e)
                }
            }
        )
    }

    private fun startForegroundWithNotification() {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Pihu Assistant Active")
            .setContentText("Listening for 'Hey Pihu' in background...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pihu Voice Activation Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Runs background voice activation module for Pihu assistant"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "PihuVoiceService destroyed")
        if (isReceiverRegistered) {
            unregisterReceiver(serviceReceiver)
            isReceiverRegistered = false
        }
        sttHelper?.stopWakeWordDetection()
        sttHelper?.destroy()
    }
}
