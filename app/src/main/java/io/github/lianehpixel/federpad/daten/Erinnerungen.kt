package io.github.lianehpixel.federpad.daten

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.lianehpixel.federpad.MainActivity
import io.github.lianehpixel.federpad.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Erinnerungen: Wecker (AlarmManager) für jede offene Aufgabe mit Erinnerung.
 * Alle 15 Minuten wird neu geplant, damit Änderungen vom Laptop (über HiDrive und Files) ankommen.
 */
object Erinnerungen {
    const val KANAL = "erinnerungen"
    private const val AKTION_ZEIGEN = "io.github.lianehpixel.federpad.ZEIGEN"
    const val AKTION_ERLEDIGT = "io.github.lianehpixel.federpad.ERLEDIGT"

    fun kanal(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(KANAL, "Erinnerungen", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Erinnerungen an Aufgaben"
        })
    }

    fun arbeitPlanen(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<PruefArbeit>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("pruefen", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    private fun code(datei: String, id: String) = (datei + "|" + id).hashCode()

    private fun absicht(ctx: Context, datei: String, a: Aufgabe, listenName: String): PendingIntent {
        val i = Intent(ctx, ErinnerungEmpfaenger::class.java).setAction(AKTION_ZEIGEN)
            .putExtra("datei", datei).putExtra("id", a.id).putExtra("titel", a.titel)
            .putExtra("text", listOfNotNull(listenName, a.details).joinToString(" · "))
            .putExtra("zeit", a.erinnerung)
        return PendingIntent.getBroadcast(ctx, code(datei, a.id), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Plant alle Wecker neu und meldet verpasste Erinnerungen der letzten 12 Stunden. */
    fun planen(ctx: Context) {
        val pad = Pad(ctx)
        if (!pad.ablage.bereit) return
        val prefs = ctx.getSharedPreferences("feder-pad", Context.MODE_PRIVATE)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val alt = prefs.getStringSet("geplant", emptySet())!!.toMutableSet()
        val gemeldet = prefs.getStringSet("gemeldet", emptySet())!!.toMutableSet()
        val neu = mutableSetOf<String>()
        val jetzt = Wiederholen.jetzt()
        for (l in pad.listen()) for (a in l.aufgaben) {
            // Erledigte wiederkehrende behalten ihre nächste Erinnerung.
            if (a.erledigt && a.wdh == null) continue
            val t = Wiederholen.parse(a.erinnerung) ?: continue
            val schluessel = a.id + "@" + a.erinnerung
            if (!t.isAfter(jetzt)) {
                if (Duration.between(t, jetzt).toHours() < 12 && schluessel !in gemeldet) {
                    zeigen(ctx, l.datei, a.id, a.titel, listOfNotNull(l.name, a.details).joinToString(" · "))
                    gemeldet += schluessel
                }
                continue
            }
            val ms = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val pi = absicht(ctx, l.datei, a, l.name)
            try {
                if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            } catch (e: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            }
            neu += l.datei + "|" + a.id
        }
        for (k in alt - neu) {
            val (datei, id) = k.split("|", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
            val i = Intent(ctx, ErinnerungEmpfaenger::class.java).setAction(AKTION_ZEIGEN)
            PendingIntent.getBroadcast(ctx, code(datei, id), i, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                ?.let { am.cancel(it); it.cancel() }
        }
        // Gemeldete Einträge nicht endlos sammeln.
        val behalten = gemeldet.toList().takeLast(300).toSet()
        prefs.edit().putStringSet("geplant", neu).putStringSet("gemeldet", behalten).apply()
    }

    fun zeigen(ctx: Context, datei: String, id: String, titel: String, text: String) {
        if (ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        kanal(ctx)
        val oeffnen = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val erledigt = PendingIntent.getBroadcast(ctx, code(datei, id) + 1,
            Intent(ctx, ErinnerungEmpfaenger::class.java).setAction(AKTION_ERLEDIGT).putExtra("datei", datei).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, KANAL)
            .setSmallIcon(R.drawable.ic_benachrichtigung)
            .setColor(0xFF17797E.toInt())
            .setContentTitle(titel)
            .setContentText(text)
            .setContentIntent(oeffnen)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Erledigt", erledigt)
            .build()
        NotificationManagerCompat.from(ctx).notify(code(datei, id), n)
    }
}

class ErinnerungEmpfaenger : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val datei = intent.getStringExtra("datei") ?: return
        val id = intent.getStringExtra("id") ?: return
        val warten = goAsync()
        Thread {
            try {
                when (intent.action) {
                    Erinnerungen.AKTION_ERLEDIGT -> {
                        NotificationManagerCompat.from(ctx).cancel((datei + "|" + id).hashCode())
                        runCatching { Pad(ctx).abhaken(datei, id) }
                    }
                    else -> {
                        val prefs = ctx.getSharedPreferences("feder-pad", Context.MODE_PRIVATE)
                        val schluessel = id + "@" + intent.getStringExtra("zeit")
                        val gemeldet = prefs.getStringSet("gemeldet", emptySet())!!.toMutableSet()
                        if (schluessel !in gemeldet) {
                            Erinnerungen.zeigen(ctx, datei, id, intent.getStringExtra("titel") ?: "Erinnerung", intent.getStringExtra("text") ?: "")
                            gemeldet += schluessel
                            prefs.edit().putStringSet("gemeldet", gemeldet).apply()
                        }
                    }
                }
            } finally { warten.finish() }
        }.start()
    }
}

class StartEmpfaenger : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Erinnerungen.arbeitPlanen(ctx)
        val warten = goAsync()
        Thread { try { runCatching { Erinnerungen.planen(ctx) } } finally { warten.finish() } }.start()
    }
}

class PruefArbeit(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        runCatching { Erinnerungen.planen(applicationContext) }
        Result.success()
    }
}
