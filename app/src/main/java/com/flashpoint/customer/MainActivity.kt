package com.flashpoint.customer

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.flashpoint.customer.ui.CustomerApp
import com.flashpoint.customer.ui.theme.FlashPointTheme

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // Set from a tapped notification: push campaigns can carry custom data  screen = orders | notifications | requests
    private val launchScreen = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        launchScreen.value = intent?.getStringExtra("screen")
        if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            FlashPointTheme {
                Surface(Modifier.fillMaxSize()) {
                    CustomerApp(startScreen = launchScreen.value, onStartHandled = { launchScreen.value = null })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchScreen.value = intent.getStringExtra("screen")
    }
}
