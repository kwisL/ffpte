package com.kwis.medidor

import android.os.Build

/** Clasifica la carga según la potencia real que entra a la batería y la marca del móvil. */
data class TipoCarga(val nivel: Int, val general: String, val marca: String, val color: Int)

object Carga {
    val fabricante: String = Build.MANUFACTURER.lowercase()

    fun clasificar(cargando: Boolean, vatios: Double, cargadorW: Double?): TipoCarga {
        if (!cargando) return TipoCarga(0, "No está cargando", "", ROJO)
        // Si el cargador declara su potencia, nos quedamos con la mayor de las dos para el nombre comercial
        val ref = maxOf(vatios, cargadorW ?: 0.0)
        val (n, g, c) = when {
            vatios < 5 -> Triple(1, "Carga lenta", 0xFFF59E0B.toInt())
            vatios < 12 -> Triple(2, "Carga normal", VERDE)
            vatios < 20 -> Triple(3, "Carga rápida", VERDE)
            vatios < 40 -> Triple(4, "Carga súper rápida", 0xFF38BDF8.toInt())
            else -> Triple(5, "Carga ultra rápida", 0xFFA78BFA.toInt())
        }
        return TipoCarga(n, g, nombreMarca(ref), c)
    }

    private fun nombreMarca(w: Double): String = when {
        fabricante.contains("oneplus") || fabricante.contains("oppo") ->
            if (w >= 15) "SUPERVOOC" else if (w >= 10) "VOOC" else "Carga estándar"
        fabricante.contains("realme") -> if (w >= 15) "SUPERVOOC" else "Carga estándar"
        fabricante.contains("samsung") -> when {
            w >= 35 -> "Carga súper rápida 2.0 (45 W)"
            w >= 20 -> "Carga súper rápida (25 W)"
            w >= 10 -> "Carga rápida (15 W)"
            else -> "Carga estándar" }
        fabricante.contains("xiaomi") || fabricante.contains("redmi") || fabricante.contains("poco") ->
            if (w >= 60) "HyperCharge" else if (w >= 18) "Carga turbo" else "Carga estándar"
        fabricante.contains("motorola") -> if (w >= 15) "TurboPower" else "Carga estándar"
        fabricante.contains("huawei") || fabricante.contains("honor") -> if (w >= 20) "SuperCharge" else "Carga estándar"
        fabricante.contains("google") -> if (w >= 15) "Carga rápida" else "Carga estándar"
        fabricante.contains("vivo") || fabricante.contains("iqoo") -> if (w >= 30) "FlashCharge" else "Carga estándar"
        else -> ""
    }

    /** Explica por qué la potencia baja aunque el cargador sea rápido. */
    fun consejo(nivel: Int, temp: Double): String = when {
        temp >= 40 -> "La batería está caliente: el móvil baja la potencia para protegerla."
        nivel >= 80 -> "Por encima del 80 % todos los móviles cargan despacio para cuidar la batería."
        nivel >= 50 -> "A partir del 50 % la potencia va bajando poco a poco. Es normal."
        else -> "Por debajo del 50 % es cuando el móvil carga a máxima potencia."
    }
}
