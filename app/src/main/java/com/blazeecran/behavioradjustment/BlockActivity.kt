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
import androidx.compose.ui.text.font.FontWeight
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
            var secondsLeft by remember { mutableIntStateOf(-1) } // -1 = not started

            LaunchedEffect(secondsLeft, lyingFlat) {
                if (secondsLeft > 0 && lyingFlat) {
                    delay(1000)
                    secondsLeft--
                } else if (secondsLeft == 0) {
                    Prefs.unlock(this@BlockActivity, blocked, UNLOCK_MINUTES)
                    openBlocked()
                }
            }

            Column(
                Modifier.fillMaxSize().background(Color(0xFF111111)).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("🚫", fontSize = 72.sp)
                Spacer(Modifier.height(16.dp))
                Text("MOVE YOUR ASS", color = Color.White, fontSize = 36.sp,
                    fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text("This app is locked. Earn your time.",
                    color = Color(0xFFBBBBBB), textAlign = TextAlign.Center)
                Spacer(Modifier.height(32.dp))

                if (secondsLeft < 0) {
                    Button(onClick = { secondsLeft = WAIT_SECONDS }) {
                        Text("📵 Put the phone down $WAIT_SECONDS s → $UNLOCK_MINUTES min")
                    }
                } else {
                    Text("⏳ $secondsLeft", color = Color.White, fontSize = 64.sp,
                        fontWeight = FontWeight.Black)
                    Text(
                        if (lyingFlat) "Good. Don't touch it." else "⚠️ Put your phone down flat!",
                        color = if (lyingFlat) Color(0xFFBBBBBB) else Color(0xFFFF5555),
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { goHome() }) { Text("Leave", color = Color.White) }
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