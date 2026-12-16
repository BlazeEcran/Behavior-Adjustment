package com.blazeecran.behavioradjustment

object Blocklist {
    val packages = setOf(
        "com.zhiliaoapp.musically",   // TikTok
        "com.ss.android.ugc.trill",   // TikTok (some regions)
        "com.instagram.android",      // Instagram
        "com.google.android.youtube", // YouTube
    )
    fun isBlocked(pkg: String) = pkg in packages
}