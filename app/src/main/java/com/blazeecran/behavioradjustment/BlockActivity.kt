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
    }

    private lateinit var sensors: SensorManager
    private var lyingFlat by mutableStateOf(false)
    private var blocked = ""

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
            var secondsLeft by remember { mutableIntStateOf(-1) } // -1 = not started
            var focusLeft by remember { mutableLongStateOf(Prefs.focusLeftMs(ctx)) }

            LaunchedEffect(Unit) {
                while (true) { focusLeft = Prefs.focusLeftMs(ctx); delay(1000) }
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

            BATheme {
                Box(Modifier.fillMaxSize().background(Plum).padding(20.dp)) {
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
                        } else {
                            Heading("The Invitation")
                            Ornament()
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "DEAR GUEST: THIS APP IS SEALED.\nAN ORDEAL AWAITS YOU.\n" +
                                        "PUT YOUR PHONE DOWN AND DO NOT TOUCH IT.\n" +
                                        "ENDURE IT, AND THE SEAL LIFTS FOR $UNLOCK_MINUTES MINUTES.",
                                color = Lilac, textAlign = TextAlign.Center, lineHeight = 24.sp,
                            )
                            Spacer(Modifier.height(32.dp))
                            if (secondsLeft < 0) {
                                AccentButton("Accept the ordeal (${WAIT_SECONDS}s)") { secondsLeft = WAIT_SECONDS }
                            } else {
                                GlowTitle("$secondsLeft", 72.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (lyingFlat) "GOOD. STAY STILL." else "PUT IT DOWN.",
                                    fontFamily = Caps, letterSpacing = 2.sp,
                                    color = if (lyingFlat) Coral else Color(0xFFFF3B6B),
                                )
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

    // Leaving the wall = countdown lost, start again next time
    override fun onStop() { super.onStop(); if (!isChangingConfigurations) finish() }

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