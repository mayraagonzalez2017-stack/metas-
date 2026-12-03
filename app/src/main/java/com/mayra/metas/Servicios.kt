package com.mayra.metas

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import java.util.Calendar

object Imagen {
    fun cargar(c: Context, uri: String, max: Int): Bitmap? = try {
        val u = Uri.parse(uri)
        val o = BitmapFactory.Options(); o.inJustDecodeBounds = true
        c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
        var s = 1
        while (o.outWidth / (s * 2) >= max && o.outHeight / (s * 2) >= max) s *= 2
        val o2 = BitmapFactory.Options(); o2.inSampleSize = s
        c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o2) }
    } catch (e: Exception) { null }
}

object Avisos {
    private const val CANAL = "metas"
    const val ACCION = "com.mayra.metas.AVISO_DIARIO"

    fun programar(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            c, 0, Intent(c, AvisoReceiver::class.java).setAction(ACCION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        am.cancel(pi)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    private fun canal(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CANAL, "Recordatorios de metas", NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    fun revisar(c: Context) {
        Datos.cargar(c)
        val hoy = Calendar.getInstance()
        val esLunes = hoy.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY
        val esDia1 = hoy.get(Calendar.DAY_OF_MONTH) == 1
        val txtHoy = Fechas.hoy()
        val avisar = Datos.metas.filter { m ->
            !m.cumplida && when (m.aviso) {
                "Semanal" -> esLunes
                "Mensual" -> esDia1
                "Un día" -> m.avisoFecha == txtHoy
                else -> false
            }
        }
        if (avisar.isEmpty()) return
        canal(c)
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        for (m in avisar) {
            val abrir = PendingIntent.getActivity(
                c, m.id.toInt(),
                Intent(c, MainActivity::class.java).putExtra("meta", m.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val paso = m.proximoPaso()
            val cuerpo = if (paso != null) "Próximo paso: $paso" else "¿Cómo venís con esta meta?"
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CANAL) else Notification.Builder(c)
            b.setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(m.titulo)
                .setContentText(cuerpo)
                .setContentIntent(abrir)
                .setAutoCancel(true)
            try { nm.notify(m.id.toInt(), b.build()) } catch (e: SecurityException) { }
        }
    }
}

class AvisoReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.action) {
            Avisos.ACCION -> { Avisos.revisar(c); Widget.actualizar(c) }
            else -> Avisos.programar(c)
        }
    }
}

class Widget : AppWidgetProvider() {
    override fun onUpdate(c: Context, am: AppWidgetManager, ids: IntArray) { pintar(c, am, ids) }

    companion object {
        fun actualizar(c: Context) {
            val am = AppWidgetManager.getInstance(c)
            val ids = am.getAppWidgetIds(ComponentName(c, Widget::class.java))
            if (ids.isNotEmpty()) pintar(c, am, ids)
        }

        fun pintar(c: Context, am: AppWidgetManager, ids: IntArray) {
            Datos.cargar(c)
            val rv = RemoteViews(c.packageName, R.layout.widget)
            val m = Datos.metaSemana()
            if (m != null) {
                rv.setTextViewText(R.id.wTitulo, m.titulo)
                val paso = m.proximoPaso()
                rv.setTextViewText(R.id.wSub, if (paso != null) "Próximo: $paso" else "${m.pasosHechos()} de ${m.pasos.size} pasos")
                val pr = if (m.pasos.isEmpty()) 0 else m.pasosHechos() * 100 / m.pasos.size
                rv.setProgressBar(R.id.wBarra, 100, pr, false)
            } else {
                rv.setTextViewText(R.id.wTitulo, "Elegí una meta para esta semana")
                rv.setTextViewText(R.id.wSub, "")
                rv.setProgressBar(R.id.wBarra, 100, 0, false)
            }
            val foco = Datos.edadFoco(c)
            val delFoco = Datos.metas.filter { it.edad == foco }
            rv.setTextViewText(R.id.wEdad, "Tus $foco: ${delFoco.count { it.cumplida }} de ${delFoco.size} cumplidas")
            val pi = PendingIntent.getActivity(
                c, 0, Intent(c, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            rv.setOnClickPendingIntent(R.id.wRaiz, pi)
            am.updateAppWidget(ids, rv)
        }
    }
}
