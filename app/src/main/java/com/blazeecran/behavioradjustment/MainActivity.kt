package com.blazeecran.behavioradjustment

import android.Manifest
import android.app.TimePickerDialog
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import kotlinx.coroutines.delay
import java.util.Calendar

data class AppItem(val pkg: String, val label: String, val cat: Cat)

fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
fun mmss(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }
fun hms(ms: Long): String { val s = ms / 1000; return "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60) }

private val week = listOf(
    Calendar.MONDAY to "M", Calendar.TUESDAY to "T", Calendar.WEDNESDAY to "W",
    Calendar.THURSDAY to "T", Calendar.FRIDAY to "F", Calendar.SATURDAY to "S", Calendar.SUNDAY to "S",
)

@Composable
private fun TimeChip(label: String, minutes: Int, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        modifier.alpha(if (enabled) 1f else 0.4f).border(1.dp, Coral)
            .clickable(enabled = enabled) { onClick() }.padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = CoralDim, fontFamily = Caps, fontSize = 11.sp, letterSpacing = 2.sp)
        Text(hhmm(minutes), color = Violet, fontFamily = Caps, fontSize = 22.sp)
    }
}

@Composable
private fun SmallBox(
    text: String, modifier: Modifier = Modifier, filled: Boolean = false,
    enabled: Boolean = true, onClick: () -> Unit,
) {
    Box(
        modifier.alpha(if (enabled) 1f else 0.4f).height(40.dp).border(1.dp, Coral)
            .background(if (filled) Coral else Color.Transparent)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (filled) Plum else Coral, fontFamily = Caps, letterSpacing = 1.sp)
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Column(
            Modifier.fillMaxWidth().ornateFrame().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Heading(title)
            Ornament()
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

class MainActivity : ComponentActivity() {
    private var serviceOn by mutableStateOf(false)
    private val neverBlock = setOf("com.android.settings")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Prefs.onboarded(this)) startActivity(Intent(this, OnboardingActivity::class.java))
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

                    var questOn by remember { mutableStateOf(Prefs.questOn(ctx)) }
                    var qStart by remember { mutableIntStateOf(Prefs.winStart(ctx)) }
                    var qEnd by remember { mutableIntStateOf(Prefs.winEnd(ctx)) }
                    var qSteps by remember { mutableStateOf(Prefs.questSteps(ctx)) }
                    var goal by remember { mutableIntStateOf(Prefs.stepGoal(ctx)) }
                    var questFree by remember { mutableStateOf(Prefs.questDone(ctx)) }
                    var tasksToday by remember { mutableIntStateOf(Tasks.today(ctx).size) }

                    var lockLeft by remember { mutableLongStateOf(Prefs.settingsLockLeftMs(ctx)) }
                    val locked = lockLeft > 0
                    var confirmLock by remember { mutableStateOf(false) }

                    var hcLinked by remember { mutableStateOf(false) }
                    val hcLauncher = rememberLauncherForActivityResult(
                        PermissionController.createRequestPermissionResultContract()
                    ) { granted -> hcLinked = granted.containsAll(Health.PERMS) }
                    val notifLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission()
                    ) { }

                    LaunchedEffect(Unit) { hcLinked = Health.granted(ctx) }
                    LaunchedEffect(Unit) {
                        while (true) {
                            focusLeft = Prefs.focusLeftMs(ctx)
                            questFree = Prefs.questDone(ctx)
                            tasksToday = Tasks.today(ctx).size
                            lockLeft = Prefs.settingsLockLeftMs(ctx)
                            delay(1000)
                        }
                    }

                    LazyColumn(
                        Modifier.fillMaxSize().systemBarsPadding().padding(16.dp),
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
                                TextButton(onClick = { startActivity(Intent(ctx, OnboardingActivity::class.java)) }) {
                                    Text("HOW IT WORKS", color = CoralDim, fontFamily = Caps, letterSpacing = 2.sp)
                                }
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

                        // ── The Oath (settings lock) ──
                        item {
                            Section("The Oath") {
                                if (locked) {
                                    GlowTitle(hms(lockLeft), 40.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Your settings are sealed. No changes until the time is served.",
                                        color = Lilac, textAlign = TextAlign.Center)
                                } else {
                                    Text("Seal your settings for 24 hours: no turning off quests, no lowering goals, no unsealing apps.",
                                        color = Lilac, textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(12.dp))
                                    AccentButton("Seal settings for 24h") { confirmLock = true }
                                }
                            }
                        }

                        // ── Focus timer ──
                        item {
                            Section("Focus Timer") {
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
                                            SmallBox("$m MIN", Modifier.weight(1f)) {
                                                Prefs.startFocus(ctx, m); focusLeft = Prefs.focusLeftMs(ctx)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ── Daily quest ──
                        item {
                            Section("Daily Quest") {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (questOn) "Sealed apps stay locked until today's quest is done."
                                        else "Lock your apps every day until your tasks are done.",
                                        color = Lilac, modifier = Modifier.weight(1f),
                                    )
                                    Switch(checked = questOn, enabled = !locked, onCheckedChange = {
                                        Prefs.setQuestOn(ctx, it); questOn = it
                                        if (it && Build.VERSION.SDK_INT >= 33) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    })
                                }
                                if (questOn) {
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        if (questFree) "✅ QUEST DONE. YOU'RE FREE." else "⏳ QUEST IN PROGRESS",
                                        color = if (questFree) Coral else Violet,
                                        fontFamily = Caps, letterSpacing = 2.sp, textAlign = TextAlign.Center,
                                    )

                                    Spacer(Modifier.height(16.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TimeChip("LOCK FROM", qStart, Modifier.weight(1f), enabled = !locked) {
                                            pickTime(qStart) { qStart = it; Prefs.setWindow(ctx, it, qEnd) }
                                        }
                                        TimeChip("FREE AT", qEnd, Modifier.weight(1f), enabled = !locked) {
                                            pickTime(qEnd) { qEnd = it; Prefs.setWindow(ctx, qStart, it) }
                                        }
                                    }
                                    Text("Whatever happens, you're free at ${hhmm(qEnd)}.",
                                        color = CoralDim, fontSize = 12.sp, textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 4.dp))

                                    Spacer(Modifier.height(20.dp))
                                    Text("STEP GOAL", color = CoralDim, fontFamily = Caps, fontSize = 11.sp, letterSpacing = 2.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Switch(checked = qSteps, enabled = !locked, onCheckedChange = {
                                            Prefs.setQuestSteps(ctx, it); qSteps = it
                                        })
                                        Spacer(Modifier.weight(1f))
                                        SmallBox("−", Modifier.width(44.dp), enabled = !locked) {
                                            goal = (goal - 500).coerceAtLeast(500); Prefs.setStepGoal(ctx, goal)
                                        }
                                        Text("$goal", color = if (qSteps) Violet else CoralDim,
                                            fontFamily = Caps, fontSize = 20.sp, textAlign = TextAlign.Center,
                                            modifier = Modifier.width(80.dp))
                                        SmallBox("+", Modifier.width(44.dp)) { // raising the goal is always allowed
                                            goal = (goal + 500).coerceAtMost(20_000); Prefs.setStepGoal(ctx, goal)
                                        }
                                    }
                                    if (qSteps && !hcLinked) Text(
                                        "Link your Health app below so steps can count.",
                                        color = Color(0xFFFF3B6B), fontSize = 12.sp,
                                    )

                                    Spacer(Modifier.height(20.dp))
                                    Text("TASKS", color = CoralDim, fontFamily = Caps, fontSize = 11.sp, letterSpacing = 2.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        AccentButton("Task manager · $tasksToday today") {
                                            startActivity(Intent(ctx, TasksActivity::class.java))
                                        }
                                    }
                                    Text("Each task has its own QR code and a reminder.",
                                        color = CoralDim, fontSize = 12.sp, textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }

                        // ── Health link ──
                        item {
                            Section("Move Your Ass") {
                                when {
                                    !Health.available(ctx) -> {
                                        Text("Health Connect isn't on this phone yet.",
                                            color = Lilac, textAlign = TextAlign.Center)
                                        Spacer(Modifier.height(12.dp))
                                        AccentButton("Install Health Connect") {
                                            try {
                                                startActivity(Intent(Intent.ACTION_VIEW,
                                                    Uri.parse("market://details?id=com.google.android.apps.healthdata")))
                                            } catch (e: Exception) { }
                                        }
                                    }
                                    hcLinked -> Text(
                                        "Linked. Your steps count for quests and ordeals.",
                                        color = Lilac, textAlign = TextAlign.Center,
                                    )
                                    else -> {
                                        Text("Link your steps, and walking becomes a way to earn your time.",
                                            color = Lilac, textAlign = TextAlign.Center)
                                        Spacer(Modifier.height(12.dp))
                                        AccentButton("Link Health App") {
                                            hcLauncher.launch(Health.PERMS + Health.BG_PERM)
                                        }
                                    }
                                }
                            }
                        }

                        // ── Working hours ──
                        item {
                            Section("Working Hours") {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (schedOn) "Seals hold only during these hours."
                                        else "Seals hold all day, every day.",
                                        color = Lilac, modifier = Modifier.weight(1f),
                                    )
                                    Switch(checked = schedOn, enabled = !locked, onCheckedChange = {
                                        Prefs.setScheduleOn(ctx, it); schedOn = it
                                    })
                                }
                                if (schedOn) {
                                    Spacer(Modifier.height(12.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TimeChip("FROM", start, Modifier.weight(1f), enabled = !locked) {
                                            pickTime(start) { start = it; Prefs.setHours(ctx, it, end) }
                                        }
                                        TimeChip("TO", end, Modifier.weight(1f), enabled = !locked) {
                                            pickTime(end) { end = it; Prefs.setHours(ctx, start, it) }
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        week.forEach { (d, l) ->
                                            SmallBox(l, Modifier.weight(1f), filled = d in days, enabled = !locked) {
                                                Prefs.toggleDay(ctx, d); days = Prefs.days(ctx)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ── Category seals ──
                        item {
                            Section("The Seals") {
                                listOf(Cat.SOCIAL, Cat.GAME, Cat.VIDEO).forEach { cat ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${cat.label} (${apps.count { it.cat == cat }})",
                                            color = Lilac, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = cat.name in cats,
                                            enabled = !locked,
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
                                        if (!byCat && !locked) {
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
                                            enabled = !byCat && !locked,
                                            onCheckedChange = { toggle() },
                                        )
                                        Text(app.label, color = Lilac)
                                    }
                                }
                            }
                        }
                    }

                    if (confirmLock) AlertDialog(
                        onDismissRequest = { confirmLock = false },
                        containerColor = Plum,
                        title = { Text("Seal for 24 hours?", fontFamily = Caps, color = Coral) },
                        text = {
                            Text(
                                "For 24 hours you can't change your seals, quest, hours or tasks. " +
                                        "Focus Timer, new tasks and scanning still work. There's no undo.",
                                color = Lilac,
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                Prefs.lockSettings(ctx, 24)
                                lockLeft = Prefs.settingsLockLeftMs(ctx)
                                confirmLock = false
                            }) { Text("SEAL IT", color = Coral, fontFamily = Caps) }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmLock = false }) {
                                Text("CANCEL", color = CoralDim, fontFamily = Caps)
                            }
                        },
                    )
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

    override fun onResume() { super.onResume(); serviceOn = isBlockerEnabled(); Reminders.scheduleAll(this) }

    private fun isBlockerEnabled(): Boolean {
        val me = ComponentName(this, BlockerService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }
}