package com.blazeecran.behavioradjustment

import android.content.Context
import java.util.Calendar

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("ba_prefs", Context.MODE_PRIVATE)
    private fun now() = System.currentTimeMillis()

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
        val m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val today = cal.get(Calendar.DAY_OF_WEEK)
        val yesterday = if (today == Calendar.SUNDAY) Calendar.SATURDAY else today - 1
        val s = startMin(c)
        val e = endMin(c)
        val d = days(c)
        return if (s <= e) today in d && m >= s && m < e
        else (m >= s && today in d) || (m < e && yesterday in d) // overnight, e.g. 23:00–07:00
    }

    // ── The one rule the blocker follows ──
    fun shouldSeal(c: Context, pkg: String) =
        isBlocked(c, pkg) && (isFocus(c) || (inSchedule(c) && !isUnlocked(c, pkg)))
}