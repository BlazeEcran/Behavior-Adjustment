package com.blazeecran.behavioradjustment

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs

class BlockActivity : ComponentActivity(), SensorEventListener {
    companion object {
        const val EXTRA_PACKAGE = "blocked_package"
        const val WAIT_SECONDS = 30
        const val UNLOCK_MINUTES = 10
        const val STEP_GOAL = 500
        const val STEP_MINUTES = 10
    }

    private lateinit var sensors: SensorManager
    private var lyingFlat by mutableStateOf(false)
    private var blocked = ""
    private var scanning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        blocked = intent.getStringExtra(EXTRA_PACKAGE) ?: ""
        sensors = getSystemService(SENSOR_SERVICE) as SensorManager
        if (sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) == null) lyingFlat = true
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })

        setContent {
            val ctx = this@BlockActivity
            val questMode = remember { Prefs.questOn(ctx) }
            var secondsLeft by remember { mutableIntStateOf(-1) } // -1 = not started
            var focusLeft by remember { mutableLongStateOf(Prefs.focusLeftMs(ctx)) }
            var hcReady by remember { mutableStateOf(false) }
            var steps by remember { mutableLongStateOf(0L) }
            var todaySteps by remember { mutableLongStateOf(0L) }
            val todays = remember { Tasks.today(ctx) }
            var doneIds by remember {
                mutableStateOf(todays.filter { Tasks.isDone(ctx, it.id) }.map { it.id }.toSet())
            }
            var qrMsg by remember { mutableStateOf("") }
            var stepStart by remember {
                val s = Prefs.stepStart(ctx, blocked)
                mutableLongStateOf(if (System.currentTimeMillis() - s > 3_600_000L) 0L else s)
            }

            LaunchedEffect(Unit) { hcReady = Health.granted(ctx) }

            LaunchedEffect(Unit) {
                while (true) { focusLeft = Prefs.focusLeftMs(ctx); delay(1000) }
            }

            // Quest mode: check steps every 10 s, leave as soon as the quest is done
            LaunchedEffect(Unit) {
                if (questMode) while (true) {
                    todaySteps = Quest.refreshSteps(ctx)
                    if (!Prefs.shouldSeal(ctx, blocked)) { openBlocked(); break }
                    delay(10_000)
                }
            }

            LaunchedEffect(secondsLeft, lyingFlat) {
                if (secondsLeft > 0 && lyingFlat) {
                    delay(1000)
                    secondsLeft--
                } else if (secondsLeft == 0) {
                    Prefs.unlock(ctx, blocked, UNLOCK_MINUTES)
                    openBlocked()
                }
            }

            LaunchedEffect(stepStart) {
                if (stepStart > 0) while (true) {
                    steps = Health.stepsSince(ctx, stepStart)
                    if (steps >= STEP_GOAL && focusLeft == 0L) {
                        Prefs.setStepStart(ctx, blocked, 0L)
                        Prefs.unlock(ctx, blocked, STEP_MINUTES)
                        openBlocked()
                        break
                    }
                    delay(10_000)
                }
            }

            BATheme {
                Box(Modifier.fillMaxSize().background(Plum).systemBarsPadding().padding(20.dp)) {
                    Column(
                        Modifier.fillMaxSize().ornateFrame().padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (focusLeft > 0) {
                            Heading("Focus Mode")
                            Ornament()
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "YOU SWORE AN OATH.\nNO ORDEAL CAN LIFT THIS SEAL.\nRETURN WHEN THE TIME IS SERVED.",
                                color = Lilac, textAlign = TextAlign.Center, lineHeight = 24.sp,
                            )
                            Spacer(Modifier.height(32.dp))
                            GlowTitle(mmss(focusLeft), 56.sp)
                        } else if (questMode) {
                            Heading("Daily Quest")
                            Ornament()
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "THIS APP STAYS SEALED\nUNTIL TODAY'S QUEST IS DONE.",
                                color = Lilac, textAlign = TextAlign.Center, lineHeight = 24.sp,
                            )
                            Spacer(Modifier.height(24.dp))

                            if (Prefs.questSteps(ctx)) {
                                val goal = Prefs.stepGoal(ctx)
                                if (Prefs.stepsDone(ctx)) {
                                    Text("✓ $goal STEPS", fontFamily = Caps, letterSpacing = 2.sp, color = Coral)
                                } else {
                                    GlowTitle("$todaySteps / $goal", 36.sp)
                                    Text("STEPS TODAY", fontFamily = Caps, letterSpacing = 2.sp, color = Coral)
                                    if (!hcReady) Text(
                                        "Link your Health app in Behavior Adjustment first.",
                                        color = CoralDim, fontSize = 12.sp, textAlign = TextAlign.Center,
                                    )
                                }
                                Spacer(Modifier.height(20.dp))
                            }

                            if (todays.isNotEmpty()) {
                                todays.forEach { t ->
                                    val done = t.id in doneIds
                                    Text(
                                        (if (done) "✓  " else "○  ") + "${hhmm(t.minute)}  ${t.name}",
                                        color = if (done) Coral else Lilac, fontFamily = Caps,
                                    )
                                }
                                if (todays.any { it.id !in doneIds }) {
                                    Spacer(Modifier.height(12.dp))
                                    AccentButton("Scan a task code") {
                                        scanning = true
                                        Quest.scan(ctx) { code ->
                                            scanning = false
                                            val t = todays.firstOrNull { it.code == code && it.id !in doneIds }
                                            when {
                                                code == null -> qrMsg = ""
                                                t != null -> {
                                                    Quest.completeTask(ctx, t)
                                                    doneIds = doneIds + t.id
                                                    qrMsg = ""
                                                    if (!Prefs.shouldSeal(ctx, blocked)) openBlocked()
                                                }
                                                else -> qrMsg = "WRONG CODE. NICE TRY."
                                            }
                                        }
                                    }
                                }
                                if (qrMsg.isNotEmpty()) Text(qrMsg, color = Color(0xFFFF3B6B), fontFamily = Caps)
                                Spacer(Modifier.height(20.dp))
                            }

                            Text(
                                "SAFETY: FREE AT ${hhmm(Prefs.winEnd(ctx))} WHATEVER HAPPENS.",
                                color = CoralDim, fontSize = 12.sp, fontFamily = Caps, textAlign = TextAlign.Center,
                            )
                        } else {
                            Heading("The Invitation")
                            Ornament()
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "DEAR GUEST: THIS APP IS SEALED.\nCHOOSE YOUR ORDEAL.",
                                color = Lilac, textAlign = TextAlign.Center, lineHeight = 24.sp,
                            )
                            Spacer(Modifier.height(28.dp))

                            if (secondsLeft < 0) {
                                AccentButton("Phone down ${WAIT_SECONDS}s → $UNLOCK_MINUTES min") {
                                    secondsLeft = WAIT_SECONDS
                                }
                            } else {
                                GlowTitle("$secondsLeft", 72.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (lyingFlat) "GOOD. STAY STILL." else "PUT IT DOWN.",
                                    fontFamily = Caps, letterSpacing = 2.sp,
                                    color = if (lyingFlat) Coral else Color(0xFFFF3B6B),
                                )
                            }

                            if (hcReady && secondsLeft < 0) {
                                Spacer(Modifier.height(16.dp))
                                if (stepStart == 0L) {
                                    AccentButton("Walk $STEP_GOAL steps → $STEP_MINUTES min") {
                                        val t = System.currentTimeMillis()
                                        Prefs.setStepStart(ctx, blocked, t)
                                        stepStart = t
                                    }
                                } else {
                                    GlowTitle("$steps / $STEP_GOAL", 40.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Text("STEPS. KEEP MOVING.", fontFamily = Caps, letterSpacing = 2.sp, color = Coral)
                                    Text("Steps can take a minute to show up.",
                                        color = CoralDim, fontSize = 12.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        TextButton(onClick = { goHome() }) {
                            Text("LEAVE", fontFamily = Caps, color = CoralDim, letterSpacing = 2.sp)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() { sensors.unregisterListener(this); super.onPause() }

    // Leaving the wall = countdown lost (but not while the scanner is open)
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !scanning) finish()
    }

    override fun onSensorChanged(e: SensorEvent) {
        val (x, y, z) = Triple(e.values[0], e.values[1], e.values[2])
        lyingFlat = abs(x) < 1.5f && abs(y) < 1.5f && abs(z) > 8.5f
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit

    private fun openBlocked() {
        packageManager.getLaunchIntentForPackage(blocked)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(it)
        }
        finish()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}