package com.kwis.medidor

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import kotlin.math.abs

data class Lectura(
    val ma: Int, val voltaje: Double, val temp: Double, val nivel: Int, val cargando: Boolean,
    val enchufe: String, val salud: String, val tecnologia: String, val ciclos: Int?,
    val mahAhora: Int?, val mahLlena: Int?, val minutosLlena: Long?, val cargadorW: Double?,
    val nivelExacto: Double = nivel.toDouble()
) { val vatios get() = abs(ma) * voltaje / 1000.0 }

object Battery {
    fun leer(ctx: Context): Lectura {
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))!!
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val cargando = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        var raw = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW).toLong()
        if (raw == Long.MIN_VALUE || raw == Int.MIN_VALUE.toLong()) raw = 0
        var ma = if (abs(raw) > 20000) (raw / 1000).toInt() else raw.toInt()   // µA o mA según el fabricante
        ma = if (cargando) abs(ma) else -abs(ma)
        val enchufe = when (i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
            BatteryManager.BATTERY_PLUGGED_AC -> "Cargador AC"; BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Inalámbrico"; else -> "Desconectado" }
        val salud = when (i.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Buena"; BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Sobrecalentada"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Agotada"; BatteryManager.BATTERY_HEALTH_COLD -> "Fría"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Sobrevoltaje"; else -> "Desconocida" }
        val ciclos = if (Build.VERSION.SDK_INT >= 34) i.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1).takeIf { it >= 0 } else null
        val cc = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val mahAhora = if (cc > 0 && cc != Int.MIN_VALUE) (if (cc > 100000) cc / 1000 else cc) else null
        val mahLlena = if (mahAhora != null && nivel > 5) mahAhora * 100 / nivel else null
        var min: Long? = null
        if (cargando && Build.VERSION.SDK_INT >= 28) bm.computeChargeTimeRemaining().takeIf { it > 0 }?.let { min = it / 60000 }
        if (min == null && cargando && ma > 50 && mahAhora != null && mahLlena != null) min = ((mahLlena - mahAhora) * 60L / ma).coerceAtLeast(0)
        val maxI = i.getIntExtra("max_charging_current", 0).toDouble()   // µA que declara el cargador
        val maxV = i.getIntExtra("max_charging_voltage", 0).toDouble()   // µV
        val cargadorW = if (maxI > 0 && maxV > 0) (maxI / 1e6) * (maxV / 1e6) else null
        val factor = ctx.getSharedPreferences("ajustes", Context.MODE_PRIVATE).getInt("factor", 1)
        ma *= factor
        val exacto = Precision.calcular(nivel, cc.toLong().takeIf { it > 0 && cc != Int.MIN_VALUE }, ma, mahLlena)
        return Lectura(ma, i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000.0, i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0,
            nivel, cargando, enchufe, salud, i.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "—", ciclos, mahAhora, mahLlena, min, cargadorW?.takeIf { it in 2.0..300.0 }, exacto)
    }

    fun capacidadDiseno(ctx: Context): Int? = try {
        val c = Class.forName("com.android.internal.os.PowerProfile")
        val p = c.getConstructor(Context::class.java).newInstance(ctx)
        (c.getMethod("getBatteryCapacity").invoke(p) as Double).toInt().takeIf { it > 0 }
    } catch (e: Exception) { null }
}

/** Calcula el % con decimales: usa el contador de carga (µAh) y, si no cambia, integra los mA. */
object Precision {
    private var nivelAnt = -1; private var ccEnCambio = -1L; private var porPct = 0.0
    private var extra = 0.0; private var t = 0L
    fun calcular(nivel: Int, cc: Long?, ma: Int, mahLlena: Int?): Double {
        val ahora = android.os.SystemClock.elapsedRealtime()
        if (porPct <= 0 && mahLlena != null) porPct = mahLlena / 100.0 * 1000   // µAh por 1 %
        if (nivel != nivelAnt) {
            if (nivelAnt >= 0 && cc != null && ccEnCambio > 0) {
                val d = kotlin.math.abs(cc - ccEnCambio).toDouble() / kotlin.math.abs(nivel - nivelAnt)
                if (d > porPct * 0.5 && d < porPct * 1.5) porPct = d
            }
            nivelAnt = nivel; ccEnCambio = cc ?: -1; extra = if (ma >= 0) 0.0 else 0.99; t = ahora
            return nivel.toDouble() + extra
        }
        if (porPct <= 0) return nivel.toDouble()
        val dt = if (t == 0L) 0.0 else (ahora - t) / 3_600_000.0; t = ahora
        extra += ma * 1000.0 * dt / porPct
        if (cc != null && ccEnCambio > 0 && cc != ccEnCambio) extra = (cc - ccEnCambio) / porPct + (if (ma >= 0) 0.0 else 0.99)
        extra = extra.coerceIn(0.0, 0.99)
        return nivel + extra
    }
}
