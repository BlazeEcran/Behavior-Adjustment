package com.blazeecran.behavioradjustment

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("ba_prefs", Context.MODE_PRIVATE)

    fun blocked(c: Context): Set<String> =
        sp(c).getStringSet("blocked", emptySet())!!.toSet()

    fun setBlocked(c: Context, pkg: String, on: Boolean) {
        val s = blocked(c).toMutableSet()
        if (on) s.add(pkg) else s.remove(pkg)
        sp(c).edit().putStringSet("blocked", s).apply()
    }

    fun isUnlocked(c: Context, pkg: String) =
        sp(c).getLong("until_$pkg", 0L) > System.currentTimeMillis()

    fun unlock(c: Context, pkg: String, minutes: Int) {
        sp(c).edit().putLong("until_$pkg", System.currentTimeMillis() + minutes * 60_000L).apply()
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
}