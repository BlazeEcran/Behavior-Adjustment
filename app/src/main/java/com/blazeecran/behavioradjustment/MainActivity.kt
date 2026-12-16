package com.blazeecran.behavioradjustment

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

data class AppItem(val pkg: String, val label: String, val cat: Cat)

class MainActivity : ComponentActivity() {
    private var serviceOn by mutableStateOf(false)
    private val neverBlock = setOf("com.android.settings")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BATheme {
                Surface(Modifier.fillMaxSize(), color = Plum) {
                    val ctx = this@MainActivity
                    val apps = remember { loadApps() }
                    var blocked by remember { mutableStateOf(Prefs.blocked(ctx)) }
                    var cats by remember { mutableStateOf(Prefs.blockedCats(ctx)) }

                    LazyColumn(
                        Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        item {
                            Column(
                                Modifier.fillMaxWidth().ornateFrame().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                GlowTitle("BEHAVIOR\nADJUSTMENT")
                                Spacer(Modifier.height(10.dp))
                                CapsLine("LITERAL · ADULT · DAYCARE")
                                Spacer(Modifier.height(20.dp))
                                Heading(if (serviceOn) "The Warden Is Awake" else "The Warden Sleeps")
                                Ornament()
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (serviceOn) "Your chosen apps are sealed. Every minute must be earned."
                                    else "Grant the accessibility permission, and the warden will seal your apps.",
                                    color = Lilac, textAlign = TextAlign.Center,
                                )
                                if (!serviceOn) {
                                    Spacer(Modifier.height(16.dp))
                                    AccentButton("Wake the warden") {
                                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(16.dp))
                            Column(
                                Modifier.fillMaxWidth().ornateFrame().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Heading("The Seals")
                                Ornament()
                                listOf(Cat.SOCIAL, Cat.GAME, Cat.VIDEO).forEach { cat ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${cat.label} (${apps.count { it.cat == cat }})",
                                            color = Lilac, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = cat.name in cats,
                                            onCheckedChange = { Prefs.setCat(ctx, cat, it); cats = Prefs.blockedCats(ctx) },
                                        )
                                    }
                                }
                            }
                        }

                        Cat.values().forEach { cat ->
                            val group = apps.filter { it.cat == cat }
                            if (group.isNotEmpty()) {
                                item(key = "h_${cat.name}") {
                                    Column(
                                        Modifier.fillMaxWidth().padding(top = 20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Heading(cat.label)
                                        Ornament(140.dp)
                                    }
                                }
                                items(group, key = { it.pkg }) { app ->
                                    val byCat = cat.name in cats
                                    val toggle = {
                                        if (!byCat) {
                                            Prefs.setBlocked(ctx, app.pkg, app.pkg !in blocked)
                                            blocked = Prefs.blocked(ctx)
                                        }
                                    }
                                    Row(
                                        Modifier.fillMaxWidth().clickable { toggle() }.padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = byCat || app.pkg in blocked,
                                            enabled = !byCat,
                                            onCheckedChange = { toggle() },
                                        )
                                        Text(app.label, color = Lilac)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun loadApps(): List<AppItem> {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != packageName && it.packageName !in neverBlock }
            .map {
                AppItem(it.packageName, packageManager.getApplicationLabel(it).toString(),
                    Categories.of(this, it.packageName))
            }
            .sortedBy { it.label.lowercase() }
    }

    override fun onResume() { super.onResume(); serviceOn = isBlockerEnabled() }

    private fun isBlockerEnabled(): Boolean {
        val me = ComponentName(this, BlockerService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }
}