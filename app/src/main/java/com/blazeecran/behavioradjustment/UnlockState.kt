package com.blazeecran.behavioradjustment

object UnlockState {
    private val unlockedUntil = mutableMapOf<String, Long>()
    fun isUnlocked(pkg: String) = (unlockedUntil[pkg] ?: 0L) > System.currentTimeMillis()
    fun unlock(pkg: String, minutes: Int) {
        unlockedUntil[pkg] = System.currentTimeMillis() + minutes * 60_000L
    }
}