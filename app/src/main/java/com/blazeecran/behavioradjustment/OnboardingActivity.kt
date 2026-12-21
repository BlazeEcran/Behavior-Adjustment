package com.blazeecran.behavioradjustment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Page(
    val icon: String, val title: String, val body: String,
    val action: String? = null, val onAction: (ComponentActivity) -> Unit = {},
)

private val pages = listOf(
    Page("🚫", "Welcome, Guest",
        "Behavior Adjustment seals the apps that eat your day.\n\n" +
                "To get back in, you earn it: put your phone down, walk, or finish today's tasks."),
    Page("👁", "Wake the Warden",
        "The warden needs the Accessibility permission to see which app is open. " +
                "It reads no text and sends nothing anywhere.\n\n" +
                "Find Behavior Adjustment in the list and turn it on.\n\n" +
                "Switch greyed out? Go to Settings › Apps › Behavior Adjustment › ⋮ › Allow restricted settings, then try again.",
        "Open Accessibility") { it.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
    Page("🔒", "Choose Your Seals",
        "Seal whole categories (social media, games, video) with one switch, or tick single apps.\n\n" +
                "Phone settings can never be sealed, so you can't lock yourself out."),
    Page("⏳", "Earn Your Time",
        "Opening a sealed app shows the wall. Pick an ordeal:\n\n" +
                "• Put the phone flat for 30 s: 10 minutes free.\n" +
                "• Walk 500 steps: 10 minutes free (Link Health App first).\n\n" +
                "Focus Timer: 25, 50 or 90 minutes with no ordeal at all. No escape."),
    Page("📜", "Daily Quests",
        "Turn on Daily Quest and your apps stay sealed until today's tasks are done.\n\n" +
                "• Set a step goal.\n" +
                "• Add tasks in the Task manager. Each one gets a QR code: print it and stick it where the task happens " +
                "(toothbrush, gym bag, cat litter). Scan it there to check the task off.\n" +
                "• You get a reminder at the task's time, and you're free at your safety time whatever happens."),
    Page("🛡", "Keep the Warden Awake",
        "Some phones kill background apps. Set battery use to Unrestricted so your seals keep working.\n\n" +
                "Want to be strict? Swear The Oath: your settings are frozen for 24 hours.",
        "Battery settings") {
        it.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${it.packageName}")))
    },
)

class OnboardingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BATheme {
                var i by remember { mutableIntStateOf(0) }
                val p = pages[i]
                val last = i == pages.lastIndex
                val done = { Prefs.setOnboarded(this); finish() }

                Box(Modifier.fillMaxSize().background(Plum).systemBarsPadding().padding(20.dp)) {
                    Column(
                        Modifier.fillMaxSize().ornateFrame().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${i + 1} / ${pages.size}", color = CoralDim, fontFamily = Caps, letterSpacing = 2.sp)
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(p.icon, fontSize = 56.sp)
                            Spacer(Modifier.height(12.dp))
                            Heading(p.title)
                            Ornament()
                            Spacer(Modifier.height(16.dp))
                            Text(p.body, color = Lilac, textAlign = TextAlign.Center, lineHeight = 22.sp)
                            p.action?.let { label ->
                                Spacer(Modifier.height(20.dp))
                                AccentButton(label) { p.onAction(this@OnboardingActivity) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { if (i > 0) i-- else done() }) {
                                Text(if (i > 0) "BACK" else "SKIP", color = CoralDim, fontFamily = Caps)
                            }
                            Spacer(Modifier.weight(1f))
                            AccentButton(if (last) "Begin" else "Next") { if (last) done() else i++ }
                        }
                    }
                }
            }
        }
    }
}