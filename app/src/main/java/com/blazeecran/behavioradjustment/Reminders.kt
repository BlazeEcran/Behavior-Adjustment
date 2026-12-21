package com.blazeecran.behavioradjustment

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

object Reminders {
    fun scheduleAll(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java)
        Tasks.all(c).forEach { t ->
            val next = nextTime(t) ?: return@forEach
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending(c, t))
        }
    }

    private fun pending(c: Context, t: Task) = PendingIntent.getBroadcast(
        c, t.id.hashCode(),
        Intent(c, ReminderReceiver::class.java).putExtra("id", t.id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun nextTime(t: Task): Long? {
        if (t.days.isEmpty()) return null
        val now = System.currentTimeMillis()
        for (d in 0..7) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, d)
            cal.set(Calendar.HOUR_OF_DAY, t.minute / 60)
            cal.set(Calendar.MINUTE, t.minute % 60)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.get(Calendar.DAY_OF_WEEK) in t.days && cal.timeInMillis > now) return cal.timeInMillis
        }
        return null
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getStringExtra("id")
        val t = Tasks.all(c).firstOrNull { it.id == id }
        if (t != null && !Tasks.isDone(c, t.id)) Quest.remind(c, t)
        Reminders.scheduleAll(c) // next occurrence (also runs after a phone restart)
    }
}