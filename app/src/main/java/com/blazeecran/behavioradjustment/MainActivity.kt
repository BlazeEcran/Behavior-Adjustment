package com.blazeecran.behavioradjustment

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AppItem(val pkg: String, val label: String, val isGame: Boolean)

class MainActivity : ComponentActivity() {
    private var serviceOn by mutableStateOf(false)
    private val neverBlock = setOf("com.android.settings")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val apps = remember { loadApps() }
                    var blocked by remember { mutableStateOf(Prefs.blocked(this@MainActivity)) }

                    Column(Modifier.padding(16.dp)) {
                        Text("Behavior Adjustment", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(if (serviceOn) "✅ Blocker is ON" else "❌ Blocker is OFF")
                        if (!serviceOn) Button(onClick = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }) { Text("Turn on the blocker") }
                        Spacer(Modifier.height(16.dp))
                        Text("Block these (${blocked.size})", fontWeight = FontWeight.Bold)

                        LazyColumn(Modifier.weight(1f)) {
                            items(apps, key = { it.pkg }) { app ->
                                val toggle = {
                                    Prefs.setBlocked(this@MainActivity, app.pkg, app.pkg !in blocked)
                                    blocked = Prefs.blocked(this@MainActivity)
                                }
                                Row(
                                    Modifier.fillMaxWidth().clickable { toggle() }.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = app.pkg in blocked, onCheckedChange = { toggle() })
                                    Text((if (app.isGame) "🎮 " else "") + app.label)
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
                    it.category == ApplicationInfo.CATEGORY_GAME)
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