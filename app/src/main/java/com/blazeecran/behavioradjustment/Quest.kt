package com.blazeecran.behavioradjustment

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

object Quest {
    private const val CHANNEL = "quests"

    suspend fun refreshSteps(c: Context): Long {
        if (!Prefs.questOn(c) || !Prefs.questSteps(c)) return 0L
        val steps = Health.stepsToday(c)
        if (!Prefs.stepsDone(c) && steps >= Prefs.stepGoal(c)) {
            Prefs.markStepsDone(c)
            notifyProgress(c, "🚶 ${Prefs.stepGoal(c)} steps done!")
        }
        return steps
    }

    suspend fun backgroundCheck(c: Context) {
        if (Prefs.questOn(c) && Prefs.questSteps(c) && !Prefs.stepsDone(c)) refreshSteps(c)
    }

    fun completeTask(c: Context, t: Task) {
        Tasks.markDone(c, t.id)
        notifyProgress(c, "✓ ${t.name} done!")
    }

    fun remind(c: Context, t: Task) =
        notify(c, t.id.hashCode(), "⏰ ${t.name}", "Time to do it. Scan your code to check it off.")

    fun scan(c: Context, onResult: (String?) -> Unit) {
        val opts = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        GmsBarcodeScanning.getClient(c, opts).startScan()
            .addOnSuccessListener { onResult(it.rawValue) }
            .addOnCanceledListener { onResult(null) }
            .addOnFailureListener { onResult(null) }
    }

    private fun notifyProgress(c: Context, what: String) {
        val free = Prefs.questDone(c)
        notify(
            c, 1,
            if (free) "Quest complete. You're free 🎉" else what,
            if (free) "Your apps are unsealed for the rest of the day." else "Keep going, there's more to do.",
        )
    }

    private fun notify(c: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Quests", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.star_on)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}