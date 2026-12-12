package com.kwis.medidor

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

const val VERDE = 0xFF22C55E.toInt(); const val ROJO = 0xFFEF4444.toInt(); const val TEXTO2 = 0xFFB4BCC8.toInt()

class Medidor(c: Context) : View(c) {
    var ma = 0; var max = 6000; var color = VERDE
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(w: Int, h: Int) { val s = MeasureSpec.getSize(w); setMeasuredDimension(s, (s * 0.66).toInt()) }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val r = w * 0.36f; val cx = w / 2; val cy = r * 1.15f
        val o = RectF(cx - r, cy - r, cx + r, cy + r)
        p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.16f; p.strokeCap = Paint.Cap.ROUND
        p.color = 0xFF374151.toInt(); c.drawArc(o, 180f, 180f, false, p)
        val f = (abs(ma).toFloat() / max).coerceIn(0f, 1f); val s = if (ma < 0) -1f else 1f
        p.color = if (ma >= 0) color else ROJO
        c.drawArc(o, 270f, 90f * f * s, false, p)
        val a = Math.toRadians(270.0 + 90.0 * f * s)
        p.strokeWidth = r * 0.04f; p.color = Color.WHITE
        c.drawLine(cx, cy, cx + (r * 0.8f * cos(a)).toFloat(), cy + (r * 0.8f * sin(a)).toFloat(), p)
        p.style = Paint.Style.FILL; c.drawCircle(cx, cy, r * 0.07f, p)
        p.textSize = w * 0.04f; p.color = TEXTO2
        p.textAlign = Paint.Align.LEFT; c.drawText("Descargando", cx - r - p.strokeWidth * 2, cy + r * 0.32f, p)
        p.textAlign = Paint.Align.RIGHT; c.drawText("Cargando", cx + r + p.strokeWidth * 2, cy + r * 0.32f, p)
    }
}

class Grafica(c: Context) : View(c) {
    val datos = ArrayList<Int>()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(w: Int, h: Int) { val s = MeasureSpec.getSize(w); setMeasuredDimension(s, (s * 0.42).toInt()) }
    fun add(v: Int) { datos.add(v); if (datos.size > 300) datos.removeAt(0); invalidate() }
    override fun onDraw(c: Canvas) {
        if (datos.size < 2) return
        val w = width.toFloat(); val h = height.toFloat(); val top = 40f; val bot = h - 10f
        val hi = max(datos.max(), 0) * 1.15f; val lo = min(datos.min(), 0) * 1.15f
        val span = max(hi - lo, 200f)
        fun y(v: Float) = bot - (v - lo) / span * (bot - top)
        p.style = Paint.Style.STROKE; p.color = 0xFF374151.toInt(); p.strokeWidth = 2f; c.drawLine(0f, y(0f), w, y(0f), p)
        val path = Path()
        datos.forEachIndexed { i, v -> val x = w * i / (datos.size - 1); if (i == 0) path.moveTo(x, y(v.toFloat())) else path.lineTo(x, y(v.toFloat())) }
        p.strokeWidth = 5f; p.color = if (datos.last() >= 0) VERDE else ROJO; c.drawPath(path, p)
        p.style = Paint.Style.FILL; p.textSize = 30f; p.color = TEXTO2; p.textAlign = Paint.Align.RIGHT
        c.drawText("máx ${datos.max()} mA · últimos ${datos.size} s", w, 30f, p)
    }
}

/** Dibuja el círculo del widget: anillo con el %, mA y tipo de carga. */
fun dibujarCirculo(l: Lectura, t: TipoCarga, lado: Int = 600): Bitmap {
    val b = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888); val c = Canvas(b)
    val p = Paint(Paint.ANTI_ALIAS_FLAG); val cx = lado / 2f; val r = lado * 0.42f
    p.color = 0xE6101521.toInt(); c.drawCircle(cx, cx, lado / 2f, p)
    p.style = Paint.Style.STROKE; p.strokeWidth = lado * 0.05f; p.strokeCap = Paint.Cap.ROUND
    p.color = 0xFF2A3140.toInt(); c.drawCircle(cx, cx, r, p)
    p.shader = SweepGradient(cx, cx, intArrayOf(t.color, Color.WHITE, t.color), null)
    c.drawArc(RectF(cx - r, cx - r, cx + r, cx + r), -90f, 360f * l.nivelExacto.toFloat() / 100f, false, p); p.shader = null
    p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.color = Color.WHITE
    p.typeface = Typeface.DEFAULT_BOLD; p.textSize = lado * 0.19f; c.drawText("%.2f%%".format(l.nivelExacto), cx, cx + lado * 0.02f, p)
    p.typeface = Typeface.DEFAULT; p.textSize = lado * 0.075f
    c.drawText(if (l.cargando) "⚡ ${l.ma} mA · %.1f W".format(l.vatios) else "${l.ma} mA", cx, cx + lado * 0.13f, p)
    p.color = t.color; p.typeface = Typeface.DEFAULT_BOLD; p.textSize = lado * 0.065f
    c.drawText(t.general, cx, cx + lado * 0.22f, p)
    if (t.marca.isNotEmpty()) { p.textSize = lado * 0.055f; p.color = TEXTO2; c.drawText(t.marca, cx, cx + lado * 0.30f, p) }
    return b
}
