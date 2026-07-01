package com.example.controller

import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.net.URLEncoder

object PhoneSystemController {
    private const val TAG = "PhoneSystemController"

    // 1. Make Phone Call
    fun makePhoneCall(context: Context, phoneNumber: String) {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$phoneNumber")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } else {
            // Fallback to Dial intent if permission not granted
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Toast.makeText(context, "Opening dialer (Grant CALL_PHONE permission for direct calling)", Toast.LENGTH_LONG).show()
        }
    }

    // 2. Draft SMS
    fun draftSMS(context: Context, phoneNumber: String, message: String) {
        try {
            val uri = Uri.parse("smsto:$phoneNumber")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to draft SMS", e)
            Toast.makeText(context, "Failed to open SMS app: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // 3. Open Installed App
    fun openApp(context: Context, packageName: String): Boolean {
        val pm: PackageManager = context.packageManager
        val intent = pm.getLaunchIntentForPackage(packageName)
        return if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } else {
            // Redirect to Play Store
            try {
                val playStoreIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(playStoreIntent)
            } catch (e: Exception) {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
            }
            false
        }
    }

    // Common app packages helper
    fun openPopularApp(context: Context, appName: String): String {
        val appMap = mapOf(
            "whatsapp" to "com.whatsapp",
            "instagram" to "com.instagram",
            "youtube" to "com.google.android.youtube",
            "spotify" to "com.spotify.music",
            "facebook" to "com.facebook.katana",
            "twitter" to "com.twitter.android",
            "maps" to "com.google.android.apps.maps",
            "gmail" to "com.google.android.gm",
            "chrome" to "com.android.chrome"
        )
        val key = appName.lowercase()
        val packageName = appMap[key]
        return if (packageName != null) {
            val opened = openApp(context, packageName)
            if (opened) "Opening $appName..." else "$appName is not installed. Redirecting to Play Store."
        } else {
            "I couldn't locate the package for $appName."
        }
    }

    // 4. Contact Search (Requires permission)
    @SuppressLint("Range")
    fun searchContacts(context: Context, query: String): List<ContactInfo> {
        val contactList = mutableListOf<ContactInfo>()
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return contactList
        }

        val cr: ContentResolver = context.contentResolver
        val cursor: Cursor? = cr.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$query%"),
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )

        cursor?.use {
            while (it.moveToNext()) {
                val name = it.getString(it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                val number = it.getString(it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER))
                contactList.add(ContactInfo(name, number))
            }
        }
        return contactList.distinctBy { it.number }
    }

    data class ContactInfo(val name: String, val number: String)

    // 5. Open Camera
    fun openCamera(context: Context) {
        val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (intent.resolveActivity(context.packageManager) != null || true) {
            context.startActivity(intent)
        } else {
            Toast.makeText(context, "No camera application found", Toast.LENGTH_SHORT).show()
        }
    }

    // 6. Flashlight
    fun toggleFlashlight(context: Context, turnOn: Boolean): String {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList[0]
            cameraManager.setTorchMode(cameraId, turnOn)
            if (turnOn) "Flashlight turned ON." else "Flashlight turned OFF."
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle flashlight", e)
            "Sorry, I couldn't access the flashlight. ${e.localizedMessage}"
        }
    }

    // 7. WiFi control
    @SuppressLint("WifiManagerLeak")
    fun setWifiState(context: Context, enable: Boolean): String {
        return try {
            // Android 10+ programmatically toggling wifi is restricted, redirect to settings
            val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val intent = Intent(Settings.Panel.ACTION_WIFI).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                "Opening WiFi network control panel..."
            } else {
                @Suppress("DEPRECATION")
                wifiManager?.isWifiEnabled = enable
                "WiFi network state updated."
            }
        } catch (e: Exception) {
            Log.e(TAG, "WiFi toggle failed", e)
            "Could not modify WiFi state directly. Launching settings..."
        }
    }

    // 8. Bluetooth control
    fun setBluetoothState(context: Context, enable: Boolean): String {
        return try {
            val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
            if (bluetoothAdapter == null) {
                "Bluetooth is not supported on this device."
            } else {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    "Opening Bluetooth settings panel..."
                } else {
                    if (enable) {
                        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED) {
                            @Suppress("DEPRECATION")
                            bluetoothAdapter.enable()
                            "Enabling Bluetooth..."
                        } else {
                            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            context.startActivity(intent)
                            "Opening Bluetooth settings (requires permissions)..."
                        }
                    } else {
                        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED) {
                            @Suppress("DEPRECATION")
                            bluetoothAdapter.disable()
                            "Disabling Bluetooth..."
                        } else {
                            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            context.startActivity(intent)
                            "Opening Bluetooth settings (requires permissions)..."
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Bluetooth toggle failed", e)
            "Could not modify Bluetooth state. Opening settings..."
        }
    }

    // 9. Set Alarm
    fun setAlarm(context: Context, hour: Int, minutes: Int, message: String) {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minutes)
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    // 10. Add Calendar Event
    fun addCalendarEvent(context: Context, title: String, description: String, beginTimeMs: Long) {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginTimeMs)
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    // 11. Open Map Navigation
    fun startNavigation(context: Context, destination: String) {
        try {
            val encodedQuery = URLEncoder.encode(destination, "UTF-8")
            val uri = Uri.parse("google.navigation:q=$encodedQuery")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.google.android.apps.maps")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (intent.resolveActivity(context.packageManager) != null || true) {
                context.startActivity(intent)
            } else {
                val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedQuery")
                val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Map navigation failed", e)
        }
    }

    // 12. Play Music/Video
    fun playMedia(context: Context, query: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://www.youtube.com/results?search_query=" + URLEncoder.encode(query, "UTF-8"))
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    // 13. Open WhatsApp Chat with number and pre-filled text
    fun openWhatsAppChat(context: Context, phoneNumber: String, text: String) {
        try {
            // Remove + or space
            val cleanPhone = phoneNumber.replace(Regex("[^0-9]"), "")
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedText")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.whatsapp")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback: Web browser or play store
            val webUri = Uri.parse("https://wa.me/$phoneNumber?text=" + URLEncoder.encode(text, "UTF-8"))
            val intent = Intent(Intent.ACTION_VIEW, webUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    // 14. Open Instagram Profile Search
    fun openInstagramSearch(context: Context, username: String) {
        try {
            val cleanUser = username.replace("@", "").trim()
            val uri = Uri.parse("http://instagram.com/_u/$cleanUser")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.instagram")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            val webUri = Uri.parse("https://www.instagram.com/$username")
            val intent = Intent(Intent.ACTION_VIEW, webUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }
}
