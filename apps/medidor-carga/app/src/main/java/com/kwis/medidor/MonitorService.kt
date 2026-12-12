package com.kwis.medidor

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class MonitorService : Service() {
    private val h = Handler(Looper.getMainLooper())
    private var avisoLleno = false; private var avisoBajo = false; private var avisoCalor = false
    private val loop = object : Runnable { override fun run() { try { actualizar() } catch (e: Exception) { Fallos.guardar(this@MonitorService, e) }; h.postDelayed(this, 2000) } }

    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("vivo", "Lectura en vivo", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel("alertas", "Alertas de batería", NotificationManager.IMPORTANCE_HIGH))
        val n = noti("Midiendo…", "")
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)
        h.post(loop)
    }
    override fun onDestroy() { h.removeCallbacks(loop); super.onDestroy() }

    private fun noti(t: String, s: String): Notification {
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "vivo").setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle(t).setContentText(s).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(pi).build()
    }
    private fun alerta(id: Int, t: String, s: String) {
        val n = Notification.Builder(this, "alertas").setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(t).setContentText(s).setAutoCancel(true).build()
        getSystemService(NotificationManager::class.java).notify(id, n)
    }

    private fun actualizar() {
        val l = Battery.leer(this)
        val p = getSharedPreferences("ajustes", Context.MODE_PRIVATE)
        val lim = p.getInt("limite", 80); val bajo = p.getInt("bajo", 20); val calor = p.getInt("calor", 42)
        val t = Carga.clasificar(l.cargando, l.vatios, l.cargadorW)
        Widget.refrescar(this)
        val titulo = if (l.cargando) "${t.general} · ${l.ma} mA · %.1f W".format(l.vatios) else "Descargando ${-l.ma} mA"
        getSystemService(NotificationManager::class.java).notify(1, noti(titulo, "%.2f %% · %.1f °C · %.2f V · %s".format(l.nivelExacto, l.temp, l.voltaje, t.marca)))
        if (l.cargando && l.nivel >= lim && !avisoLleno) { avisoLleno = true; alerta(2, "Batería al ${l.nivel} %", "Ya puedes desconectar el cargador para cuidar la batería.") }
        if (!l.cargando) avisoLleno = false
        if (!l.cargando && l.nivel <= bajo && !avisoBajo) { avisoBajo = true; alerta(3, "Batería baja: ${l.nivel} %", "Conecta el cargador.") }
        if (l.cargando) avisoBajo = false
        if (l.temp >= calor && !avisoCalor) { avisoCalor = true; alerta(4, "Batería caliente: %.1f °C".format(l.temp), "Quita la funda o deja de usar el móvil mientras carga.") }
        if (l.temp < calor - 2) avisoCalor = false
    }
}
