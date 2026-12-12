package com.kwis.medidor

import android.content.Context

/** Guarda el último error para poder verlo en pantalla en vez de que la app se cierre sin más. */
object Fallos {
    private fun p(c: Context) = c.getSharedPreferences("fallos", Context.MODE_PRIVATE)
    fun guardar(c: Context, e: Throwable) { p(c).edit().putString("ultimo", e.stackTraceToString().take(1500)).commit() }
    fun leer(c: Context) = p(c).getString("ultimo", null)
    fun borrar(c: Context) = p(c).edit().remove("ultimo").apply()
    fun instalar(c: Context) {
        val app = c.applicationContext; val previo = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            guardar(app, e); app.getSharedPreferences("ajustes", Context.MODE_PRIVATE).edit().putBoolean("monitor", false).commit()
            previo?.uncaughtException(t, e) }
    }
}
