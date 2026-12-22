package com.blazeecran.behavioradjustment

import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.util.Calendar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

private val weekDays = listOf(
    Calendar.MONDAY to "MON", Calendar.TUESDAY to "TUE", Calendar.WEDNESDAY to "WED",
    Calendar.THURSDAY to "THU", Calendar.FRIDAY to "FRI", Calendar.SATURDAY to "SAT", Calendar.SUNDAY to "SUN",
)
private val everyDay = weekDays.map { it.first }.toSet()
private val workDays = setOf(
    Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY,
)

@Composable
private fun Pill(text: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(36.dp).border(1.dp, Coral)
            .background(if (on) Coral else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (on) Plum else Coral, fontFamily = Caps, fontSize = 12.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun TaskRow(
    t: Task, done: Boolean, canScan: Boolean,
    onEdit: () -> Unit, onQr: () -> Unit, onScan: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable { onEdit() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(hhmm(t.minute), color = Violet, fontFamily = Caps, fontSize = 18.sp, modifier = Modifier.width(64.dp))
        Text((if (done) "✓ " else "") + t.name, color = if (done) Coral else Lilac, modifier = Modifier.weight(1f))
        if (canScan && !done) {
            Pill("SCAN", true, Modifier.width(64.dp)) { onScan() }
            Spacer(Modifier.width(6.dp))
        }
        Pill("QR", false, Modifier.width(48.dp)) { onQr() }
    }
}

@Composable
private fun TaskEditor(
    task: Task, isNew: Boolean,
    onSave: (Task) -> Unit, onDelete: () -> Unit, onCancel: () -> Unit,
) {
    val context = LocalContext.current
    var name by remember(task.id) { mutableStateOf(task.name) }
    var minute by remember(task.id) { mutableIntStateOf(task.minute) }
    var days by remember(task.id) { mutableStateOf(task.days) }

    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier.fillMaxWidth().background(Plum).ornateFrame().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Heading(if (isNew) "New Task" else "Edit Task")
            Ornament()
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Task, e.g. Brush teeth") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.fillMaxWidth().border(1.dp, Coral).clickable {
                    TimePickerDialog(context, { _, h, m -> minute = h * 60 + m }, minute / 60, minute % 60, true).show()
                }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("REMINDER AT", color = CoralDim, fontFamily = Caps, fontSize = 11.sp, letterSpacing = 2.sp)
                Text(hhmm(minute), color = Violet, fontFamily = Caps, fontSize = 22.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                weekDays.forEach { (d, l) ->
                    Pill(l.take(1), d in days, Modifier.weight(1f)) {
                        days = if (d in days) days - d else days + d
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("EVERY DAY", days == everyDay, Modifier.weight(1f)) { days = everyDay }
                Pill("WEEKDAYS", days == workDays, Modifier.weight(1f)) { days = workDays }
            }
            Spacer(Modifier.height(16.dp))
            AccentButton("Save") {
                if (name.isNotBlank() && days.isNotEmpty()) {
                    onSave(task.copy(name = name.trim(), minute = minute, days = days))
                }
            }
            if (!isNew) TextButton(onClick = onDelete) {
                Text("DELETE", color = Color(0xFFFF3B6B), fontFamily = Caps)
            }
            TextButton(onClick = onCancel) { Text("CANCEL", color = CoralDim, fontFamily = Caps) }
        }
    }
}

@Composable
private fun QrDialog(t: Task, onClose: () -> Unit) {
    val context = LocalContext.current
    val bmp = remember(t.code) { Qr.bitmap(t.code) }
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().background(Plum).ornateFrame().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Heading(t.name)
            Ornament()
            Spacer(Modifier.height(12.dp))
            Image(bmp.asImageBitmap(), contentDescription = t.name, modifier = Modifier.size(220.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                "Print it and stick it where the task happens. Scanning it checks the task off.",
                color = Lilac, fontSize = 13.sp, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            AccentButton("Save to Photos") {
                val ok = Qr.saveToPhotos(context, t.name, bmp)
                Toast.makeText(
                    context,
                    if (ok) "Saved in Pictures › BehaviorAdjustment" else "Take a screenshot to save it",
                    Toast.LENGTH_LONG,
                ).show()
            }
            TextButton(onClick = onClose) { Text("CLOSE", color = CoralDim, fontFamily = Caps) }
        }
    }
}

class TasksActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BATheme {
                val ctx = this@TasksActivity
                val today = Tasks.todayDow()
                val locked = remember { Prefs.isSettingsLocked(ctx) }
                var tasks by remember { mutableStateOf(Tasks.all(ctx)) }
                var doneIds by remember {
                    mutableStateOf(Tasks.today(ctx).filter { Tasks.isDone(ctx, it.id) }.map { it.id }.toSet())
                }
                var weekly by remember { mutableStateOf(false) }
                var day by remember { mutableIntStateOf(today) }
                var editing by remember { mutableStateOf<Task?>(null) }
                var qrFor by remember { mutableStateOf<Task?>(null) }
                var printing by remember { mutableStateOf(false) }
                var picked by remember { mutableStateOf(tasks.map { it.id }.toSet()) }
                val pdfLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/pdf")
                ) { uri ->
                    if (uri != null) {
                        val ok = QrSheet.write(ctx, tasks.filter { it.id in picked }, uri)
                        Toast.makeText(ctx, if (ok) "QR sheet saved. Print it!" else "Couldn't make the PDF",
                            Toast.LENGTH_LONG).show()
                    }
                }

                val scanTask: (Task) -> Unit = { t ->
                    Quest.scan(ctx) { code ->
                        when {
                            code == null -> Unit
                            code == t.code -> {
                                Quest.completeTask(ctx, t)
                                doneIds = doneIds + t.id
                                Toast.makeText(ctx, "✓ ${t.name} done!", Toast.LENGTH_SHORT).show()
                            }
                            else -> Toast.makeText(ctx, "Wrong code. Nice try.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                Box(Modifier.fillMaxSize().background(Plum).systemBarsPadding().padding(16.dp)) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        item {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Heading("Task Manager")
                                Ornament()
                                Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Pill("DAY", !weekly, Modifier.weight(1f)) { weekly = false }
                                    Pill("WEEK", weekly, Modifier.weight(1f)) { weekly = true }
                                }
                                if (!weekly) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        weekDays.forEach { (d, l) ->
                                            Pill(l.take(2), d == day, Modifier.weight(1f)) { day = d }
                                        }
                                    }
                                }
                                if (locked) Text(
                                    "🔒 Settings are sealed: you can add and scan tasks, not edit or delete them.",
                                    color = CoralDim, fontSize = 12.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                        }

                        val shown = if (weekly) weekDays else weekDays.filter { it.first == day }
                        shown.forEach { (d, label) ->
                            val list = tasks.filter { d in it.days }
                            if (weekly) item(key = "h$d") {
                                Text(if (d == today) "$label · TODAY" else label,
                                    color = Coral, fontFamily = Caps, letterSpacing = 2.sp,
                                    modifier = Modifier.padding(top = 12.dp))
                            }
                            if (list.isEmpty()) item(key = "e$d") {
                                Text("No tasks.", color = CoralDim, fontSize = 13.sp)
                            }
                            items(list, key = { "$d-${it.id}" }) { t ->
                                TaskRow(
                                    t,
                                    done = d == today && t.id in doneIds,
                                    canScan = d == today,
                                    onEdit = {
                                        if (locked) Toast.makeText(ctx, "Settings are sealed.", Toast.LENGTH_SHORT).show()
                                        else editing = t
                                    },
                                    onQr = { qrFor = t },
                                    onScan = { scanTask(t) },
                                )
                            }
                        }

                        item {
                            Column(
                                Modifier.fillMaxWidth().padding(top = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AccentButton("+ New task") {
                                    editing = Task(Tasks.newId(), "", Tasks.newCode(), 8 * 60, everyDay)
                                }
                                if (tasks.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    AccentButton("🖨 Print QR sheet") {
                                        picked = tasks.map { it.id }.toSet(); printing = true
                                    }
                                }
                                TextButton(onClick = { finish() }) {
                                    Text("BACK", color = CoralDim, fontFamily = Caps)
                                }
                            }
                        }
                    }
                }

                editing?.let { e ->
                    val isNew = tasks.none { it.id == e.id }
                    TaskEditor(
                        e, isNew,
                        onSave = {
                            Tasks.upsert(ctx, it); tasks = Tasks.all(ctx); editing = null
                            if (isNew) qrFor = it
                        },
                        onDelete = { Tasks.delete(ctx, e.id); tasks = Tasks.all(ctx); editing = null },
                        onCancel = { editing = null },
                    )
                }
                qrFor?.let { QrDialog(it) { qrFor = null } }
                if (printing) Dialog(onDismissRequest = { printing = false }) {
                    Column(
                        Modifier.fillMaxWidth().background(Plum).ornateFrame().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Heading("QR Sheet")
                        Ornament()
                        Spacer(Modifier.height(8.dp))
                        Text("Tick the codes to print. 12 per A4 page, cut along the lines.",
                            color = Lilac, fontSize = 13.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                            tasks.forEach { t ->
                                val toggle = { picked = if (t.id in picked) picked - t.id else picked + t.id }
                                Row(
                                    Modifier.fillMaxWidth().clickable { toggle() },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = t.id in picked, onCheckedChange = { toggle() })
                                    Text(t.name, color = Lilac)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AccentButton("Make PDF (${picked.size})") {
                            if (picked.isNotEmpty()) { printing = false; pdfLauncher.launch("BehaviorAdjustment-QR.pdf") }
                        }
                        TextButton(onClick = { printing = false }) { Text("CANCEL", color = CoralDim, fontFamily = Caps) }
                    }
                }
            }
        }
    }
}