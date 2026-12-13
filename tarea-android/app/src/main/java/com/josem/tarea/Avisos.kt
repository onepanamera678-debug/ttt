package com.josem.tarea

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

object Avisos {
    private const val CANAL = "tareas"
    private const val PREFS = "avisos"

    fun crearCanal(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val c = NotificationChannel(CANAL, "Tareas pendientes", NotificationManager.IMPORTANCE_HIGH)
        c.enableVibration(true)
        nm.createNotificationChannel(c)
    }

    fun programar(ctx: Context, cuando: Long, titulo: String) {
        val id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(id.toString(), "$cuando\n$titulo").apply()
        alarma(ctx, id, cuando, titulo)
    }

    private fun alarma(ctx: Context, id: Int, cuando: Long, titulo: String) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val intent = Intent(ctx, AlarmReceiver::class.java)
            .putExtra("id", id).putExtra("titulo", titulo)
        val pi = PendingIntent.getBroadcast(
            ctx, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pi)
        }
    }

    fun mostrar(ctx: Context, id: Int, titulo: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        crearCanal(ctx)
        val abrir = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(ctx, CANAL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(titulo)
            .setContentText("Tarea pendiente")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        nm.notify(id, n)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(id.toString()).apply()
    }

    /** Tras reiniciar el móvil: reprograma los avisos pendientes (y lanza los que se pasaron). */
    fun restaurar(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ahora = System.currentTimeMillis()
        for ((k, v) in prefs.all) {
            val id = k.toIntOrNull() ?: continue
            val partes = (v as? String)?.split("\n", limit = 2) ?: continue
            val cuando = partes[0].toLongOrNull() ?: continue
            val titulo = partes.getOrElse(1) { "Tarea pendiente" }
            if (cuando <= ahora) mostrar(ctx, id, titulo) else alarma(ctx, id, cuando, titulo)
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Avisos.mostrar(ctx, intent.getIntExtra("id", 0), intent.getStringExtra("titulo") ?: "Tarea pendiente")
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Avisos.restaurar(ctx)
    }
}
