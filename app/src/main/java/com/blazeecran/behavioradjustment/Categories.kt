package com.blazeecran.behavioradjustment

import android.content.Context
import android.content.pm.ApplicationInfo

enum class Cat(val label: String) {
    SOCIAL("📱 Social media"), GAME("🎮 Games"), VIDEO("📺 Video"), OTHER("Other apps")
}

object Categories {
    private val knownSocial = setOf(
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.instagram.android",
        "com.instagram.barcelona", "com.facebook.katana", "com.facebook.lite",
        "com.snapchat.android", "com.twitter.android", "com.reddit.frontpage",
        "com.pinterest", "com.discord", "com.bereal.ft", "com.tumblr",
    )
    private val knownVideo = setOf(
        "com.google.android.youtube", "tv.twitch.android.app", "com.netflix.mediaclient",
    )
    // Never treated as social, even if they say so: you need these
    private val messaging = setOf(
        "com.whatsapp", "org.telegram.messenger", "org.thoughtcrime.securesms",
        "com.google.android.apps.messaging", "com.samsung.android.messaging",
    )

    @Suppress("DEPRECATION")
    fun of(c: Context, pkg: String): Cat {
        if (pkg in messaging) return Cat.OTHER
        if (pkg in knownSocial) return Cat.SOCIAL
        if (pkg in knownVideo) return Cat.VIDEO
        val info = try { c.packageManager.getApplicationInfo(pkg, 0) } catch (e: Exception) { return Cat.OTHER }
        return when {
            info.category == ApplicationInfo.CATEGORY_GAME -> Cat.GAME
            info.flags and ApplicationInfo.FLAG_IS_GAME != 0 -> Cat.GAME
            info.category == ApplicationInfo.CATEGORY_SOCIAL -> Cat.SOCIAL
            info.category == ApplicationInfo.CATEGORY_VIDEO -> Cat.VIDEO
            else -> Cat.OTHER
        }
    }
}