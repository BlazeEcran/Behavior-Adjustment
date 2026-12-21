package com.blazeecran.behavioradjustment

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BlockerService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var current: String? = null
    private var lastQuestCheck = 0L
    private val ignored = setOf("com.android.systemui")

    private val tick = object : Runnable {
        override fun run() {
            current?.let { check(it) }
            val t = System.currentTimeMillis()
            if (t - lastQuestCheck >= 60_000) {
                lastQuestCheck = t
                scope.launch { Quest.backgroundCheck(this@BlockerService) }
            }
            handler.postDelayed(this, 5_000)
        }
    }

    override fun onServiceConnected() { handler.post(tick) }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignored) return
        current = pkg
        check(pkg)
    }

    private fun check(pkg: String) {
        if (pkg == packageName) return
        if (Prefs.shouldSeal(this, pkg)) {
            startActivity(Intent(this, BlockActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(BlockActivity.EXTRA_PACKAGE, pkg)
            })
        }
    }

    override fun onInterrupt() = Unit
    override fun onDestroy() {
        handler.removeCallbacks(tick)
        scope.cancel()
        super.onDestroy()
    }
}