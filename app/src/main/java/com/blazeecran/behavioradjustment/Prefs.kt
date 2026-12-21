package com.blazeecran.behavioradjustment

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("ba_prefs", Context.MODE_PRIVATE)
    private fun now() = System.currentTimeMillis()
    private fun today(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    private fun minutesNow(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    // ── Blocklist ──
    fun blocked(c: Context): Set<String> =
        sp(c).getStringSet("blocked", emptySet())!!.toSet()

    fun setBlocked(c: Context, pkg: String, on: Boolean) {
        val s = blocked(c).toMutableSet()
        if (on) s.add(pkg) else s.remove(pkg)
        sp(c).edit().putStringSet("blocked", s).apply()
    }

    fun blockedCats(c: Context): Set<String> =
        sp(c).getStringSet("cats", emptySet())!!.toSet()

    fun setCat(c: Context, cat: Cat, on: Boolean) {
        val s = blockedCats(c).toMutableSet()
        if (on) s.add(cat.name) else s.remove(cat.name)
        sp(c).edit().putStringSet("cats", s).apply()
    }

    fun isBlocked(c: Context, pkg: String) =
        pkg in blocked(c) || Categories.of(c, pkg).name in blockedCats(c)

    // ── Earned unlocks ──
    fun isUnlocked(c: Context, pkg: String) = sp(c).getLong("until_$pkg", 0L) > now()

    fun unlock(c: Context, pkg: String, minutes: Int) {
        sp(c).edit().putLong("until_$pkg", now() + minutes * 60_000L).apply()
    }

    // ── Step ordeal (non-quest mode) ──
    fun stepStart(c: Context, pkg: String) = sp(c).getLong("steps_start_$pkg", 0L)
    fun setStepStart(c: Context, pkg: String, ms: Long) =
        sp(c).edit().putLong("steps_start_$pkg", ms).apply()

    // ── Focus timer ──
    fun focusLeftMs(c: Context) = (sp(c).getLong("focus_until", 0L) - now()).coerceAtLeast(0L)
    fun isFocus(c: Context) = focusLeftMs(c) > 0

    fun startFocus(c: Context, minutes: Int) {
        sp(c).edit().putLong("focus_until", now() + minutes * 60_000L).apply()
    }

    // ── Working hours ──
    fun scheduleOn(c: Context) = sp(c).getBoolean("sched_on", false)
    fun setScheduleOn(c: Context, on: Boolean) = sp(c).edit().putBoolean("sched_on", on).apply()

    fun startMin(c: Context) = sp(c).getInt("sched_start", 9 * 60)
    fun endMin(c: Context) = sp(c).getInt("sched_end", 18 * 60)
    fun setHours(c: Context, start: Int, end: Int) =
        sp(c).edit().putInt("sched_start", start).putInt("sched_end", end).apply()

    // Calendar.MONDAY = 2 … SUNDAY = 1. Default: Mon–Fri
    fun days(c: Context): Set<Int> =
        sp(c).getStringSet("sched_days", setOf("2", "3", "4", "5", "6"))!!.map { it.toInt() }.toSet()

    fun toggleDay(c: Context, day: Int) {
        val s = days(c).toMutableSet()
        if (day in s) s.remove(day) else s.add(day)
        sp(c).edit().putStringSet("sched_days", s.map { it.toString() }.toSet()).apply()
    }

    fun inSchedule(c: Context): Boolean {
        if (!scheduleOn(c)) return true
        val cal = Calendar.getInstance()
        val m = minutesNow()
        val today = cal.get(Calendar.DAY_OF_WEEK)
        val yesterday = if (today == Calendar.SUNDAY) Calendar.SATURDAY else today - 1
        val s = startMin(c)
        val e = endMin(c)
        val d = days(c)
        return if (s <= e) today in d && m >= s && m < e
        else (m >= s && today in d) || (m < e && yesterday in d)
    }

    // ── Daily quest ──
    fun questOn(c: Context) = sp(c).getBoolean("q_on", false)
    fun setQuestOn(c: Context, on: Boolean) = sp(c).edit().putBoolean("q_on", on).apply()

    fun winStart(c: Context) = sp(c).getInt("q_start", 8 * 60)
    fun winEnd(c: Context) = sp(c).getInt("q_end", 20 * 60)
    fun setWindow(c: Context, start: Int, end: Int) =
        sp(c).edit().putInt("q_start", start).putInt("q_end", end).apply()

    fun inWindow(c: Context): Boolean {
        val m = minutesNow()
        val s = winStart(c)
        val e = winEnd(c)
        return if (s <= e) m >= s && m < e else m >= s || m < e
    }

    fun questSteps(c: Context) = sp(c).getBoolean("q_steps_on", true)
    fun setQuestSteps(c: Context, on: Boolean) = sp(c).edit().putBoolean("q_steps_on", on).apply()

    fun stepGoal(c: Context) = sp(c).getInt("q_goal", 3000)
    fun setStepGoal(c: Context, n: Int) = sp(c).edit().putInt("q_goal", n).apply()

    fun stepsDone(c: Context) = sp(c).getString("q_steps_done", "") == today()
    fun markStepsDone(c: Context) = sp(c).edit().putString("q_steps_done", today()).apply()

    fun qrCode(c: Context): String? = sp(c).getString("q_qr", null)
    fun setQrCode(c: Context, code: String?) = sp(c).edit().putString("q_qr", code).apply()

    fun qrDone(c: Context) = sp(c).getString("q_qr_done", "") == today()
    fun markQrDone(c: Context) = sp(c).edit().putString("q_qr_done", today()).apply()

    fun questDone(c: Context) =
        (!questSteps(c) || stepsDone(c)) && Tasks.allDoneToday(c)

    // ── Settings oath ──
    fun settingsLockLeftMs(c: Context) =
        (sp(c).getLong("settings_lock_until", 0L) - now()).coerceAtLeast(0L)
    fun isSettingsLocked(c: Context) = settingsLockLeftMs(c) > 0
    fun lockSettings(c: Context, hours: Int) =
        sp(c).edit().putLong("settings_lock_until", now() + hours * 3_600_000L).apply()
    // ── The one rule the blocker follows ──
    fun shouldSeal(c: Context, pkg: String): Boolean {
        if (!isBlocked(c, pkg)) return false
        if (isFocus(c)) return true
        if (questOn(c)) return inWindow(c) && !questDone(c)
        return inSchedule(c) && !isUnlocked(c, pkg)
    }
    // ── Tutorial ──
    fun onboarded(c: Context) = sp(c).getBoolean("onboarded", false)
    fun setOnboarded(c: Context) = sp(c).edit().putBoolean("onboarded", true).apply()
}