package com.blazeecran.behavioradjustment

import android.content.Intent
import android.os.Bundle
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

class BlockActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PACKAGE = "blocked_package"
        const val WAIT_SECONDS = 30
        const val UNLOCK_MINUTES = 10
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val blocked = intent.getStringExtra(EXTRA_PACKAGE) ?: ""
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })
        setContent {
            var secondsLeft by remember { mutableIntStateOf(-1) } // -1 = not started

            LaunchedEffect(secondsLeft) {
                if (secondsLeft > 0) {
                    delay(1000)
                    secondsLeft--
                } else if (secondsLeft == 0) {
                    UnlockState.unlock(blocked, UNLOCK_MINUTES)
                    openBlocked(blocked)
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
                        Text("📺 Sit through $WAIT_SECONDS s to unlock $UNLOCK_MINUTES min")
                    }
                } else {
                    Text("⏳ $secondsLeft", color = Color.White, fontSize = 64.sp,
                        fontWeight = FontWeight.Black)
                    Text("Think about your life choices.", color = Color(0xFFBBBBBB))
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { goHome() }) { Text("Leave", color = Color.White) }
            }
        }
    }

    private fun openBlocked(pkg: String) {
        packageManager.getLaunchIntentForPackage(pkg)?.let {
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