package com.blazeecran.behavioradjustment

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class PrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BATheme {
                Box(Modifier.fillMaxSize().background(Plum).padding(20.dp)) {
                    Column(
                        Modifier.fillMaxSize().ornateFrame().padding(24.dp).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Heading("Privacy")
                        Ornament()
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Behavior Adjustment has no account, no server and no tracking.\n\n" +
                                    "• Steps: read from Health Connect only while a seal is open, to check you walked " +
                                    "enough to lift it. Never stored, never sent anywhere.\n\n" +
                                    "• Accessibility: used only to see which app is in front, so a sealed app can be covered. " +
                                    "It reads no text and records nothing.\n\n" +
                                    "• Your settings (sealed apps, hours, timers) stay on your phone.\n\n" +
                                    "Uninstall the app and everything is gone.",
                            color = Lilac,
                        )
                        Spacer(Modifier.height(16.dp))
                        AccentButton("Close") { finish() }
                    }
                }
            }
        }
    }
}