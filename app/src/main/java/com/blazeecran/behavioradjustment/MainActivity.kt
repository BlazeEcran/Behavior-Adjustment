package com.blazeecran.behavioradjustment

import android.app.TimePickerDialog
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar

data class AppItem(val pkg: String, val label: String, val cat: Cat)

fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
fun mmss(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }

private val week = listOf(
    Calendar.MONDAY to "M", Calendar.TUESDAY to "T", Calendar.WEDNESDAY to "W",
    Calendar.THURSDAY to "T", Calendar.FRIDAY to "F", Calendar.SATURDAY to "S", Calendar.SUNDAY to "S",
)

@Composable
private fun TimeChip(label: String, minutes: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.border(1.dp, Coral).clickable { onClick() }.padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = CoralDim, fontFamily = Caps, fontSize = 11.sp, letterSpacing = 2.sp)
        Text(hhmm(minutes), color = Violet, fontFamily = Caps, fontSize = 22.sp)
    }
}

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
                    var focusLeft by remember { mutableLongStateOf(Prefs.focusLeftMs(ctx)) }
                    var schedOn by remember { mutableStateOf(Prefs.scheduleOn(ctx)) }
                    var start by remember { mutableIntStateOf(Prefs.startMin(ctx)) }
                    var end by remember { mutableIntStateOf(Prefs.endMin(ctx)) }
                    var days by remember { mutableStateOf(Prefs.days(ctx)) }

                    LaunchedEffect(Unit) {
                        while (true) { focusLeft = Prefs.focusLeftMs(ctx); delay(1000) }
                    }

                    LazyColumn(
                        Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // ── Header ──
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

                        // ── Focus timer ──
                        item {
                            Spacer(Modifier.height(16.dp))
                            Column(
                                Modifier.fillMaxWidth().ornateFrame().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Heading("Focus Timer")
                                Ornament()
                                Spacer(Modifier.height(8.dp))
                                if (focusLeft > 0) {
                                    GlowTitle(mmss(focusLeft), 48.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Your seals cannot be lifted until then.",
                                        color = Lilac, textAlign = TextAlign.Center)
                                } else {
                                    Text("Seal your apps for a set time. No ordeal, no escape.",
                                        color = Lilac, textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(12.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(25, 50, 90).forEach { m ->
                                            Box(
                                                Modifier.weight(1f).height(44.dp).border(1.dp, Coral)
                                                    .clickable { Prefs.startFocus(ctx, m); focusLeft = Prefs.focusLeftMs(ctx) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text("$m MIN", color = Coral, fontFamily = Caps, letterSpacing = 1.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ── Working hours ──
                        item {
                            Spacer(Modifier.height(16.dp))
                            Column(
                                Modifier.fillMaxWidth().ornateFrame().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Heading("Working Hours")
                                Ornament()
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (schedOn) "Seals hold only during these hours."
                                        else "Seals hold all day, every day.",
                                        color = Lilac, modifier = Modifier.weight(1f),
                                    )
                                    Switch(checked = schedOn, onCheckedChange = {
                                        Prefs.setScheduleOn(ctx, it); schedOn = it
                                    })
                                }
                                if (schedOn) {
                                    Spacer(Modifier.height(12.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TimeChip("FROM", start, Modifier.weight(1f)) {
                                            pickTime(start) { start = it; Prefs.setHours(ctx, it, end) }
                                        }
                                        TimeChip("TO", end, Modifier.weight(1f)) {
                                            pickTime(end) { end = it; Prefs.setHours(ctx, start, it) }
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        week.forEach { (d, l) ->
                                            val on = d in days
                                            Box(
                                                Modifier.weight(1f).height(36.dp).border(1.dp, Coral)
                                                    .background(if (on) Coral else Color.Transparent)
                                                    .clickable { Prefs.toggleDay(ctx, d); days = Prefs.days(ctx) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(l, color = if (on) Plum else Coral, fontFamily = Caps)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ── Category seals ──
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

                        // ── App list ──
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

    private fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(this, { _, h, m -> onPicked(h * 60 + m) }, current / 60, current % 60, true).show()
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