package com.blazeecran.behavioradjustment

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Task(
    val id: String,
    val name: String,
    val code: String,
    val minute: Int,     // reminder time, minutes after midnight
    val days: Set<Int>,  // Calendar.MONDAY … Calendar.SUNDAY
)

object Tasks {
    private fun sp(c: Context) = c.getSharedPreferences("ba_tasks", Context.MODE_PRIVATE)
    private fun stamp(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    fun todayDow() = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)

    fun all(c: Context): List<Task> {
        val arr = JSONArray(sp(c).getString("list", "[]"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val d = o.getJSONArray("days")
            Task(
                o.getString("id"), o.getString("name"), o.getString("code"), o.getInt("minute"),
                (0 until d.length()).map { d.getInt(it) }.toSet(),
            )
        }.sortedBy { it.minute }
    }

    private fun saveAll(c: Context, list: List<Task>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id); put("name", t.name); put("code", t.code); put("minute", t.minute)
                put("days", JSONArray(t.days.toList()))
            })
        }
        sp(c).edit().putString("list", arr.toString()).apply()
        Reminders.scheduleAll(c)
    }

    fun newId() = UUID.randomUUID().toString()
    fun newCode() = "BA-" + UUID.randomUUID().toString().take(8).uppercase()

    fun upsert(c: Context, t: Task) = saveAll(c, all(c).filter { it.id != t.id } + t)
    fun delete(c: Context, id: String) = saveAll(c, all(c).filter { it.id != id })

    fun today(c: Context) = all(c).filter { todayDow() in it.days }

    fun isDone(c: Context, id: String) = sp(c).getString("done_$id", "") == stamp()
    fun markDone(c: Context, id: String) = sp(c).edit().putString("done_$id", stamp()).apply()

    fun allDoneToday(c: Context) = today(c).all { isDone(c, it.id) }
}