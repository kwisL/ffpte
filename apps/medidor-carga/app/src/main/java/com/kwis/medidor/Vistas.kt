package com.kwis.medidor

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

const val VERDE = 0xFF22C55E.toInt(); const val ROJO = 0xFFEF4444.toInt(); const val TEXTO2 = 0xFF9CA3AF.toInt()

class Medidor(c: Context) : View(c) {
    var ma = 0; var max = 4000
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(w: Int, h: Int) { val s = MeasureSpec.getSize(w); setMeasuredDimension(s, (s * 0.62).toInt()) }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val r = w * 0.38f; val cx = w / 2; val cy = height * 0.88f
        val o = RectF(cx - r, cy - r, cx + r, cy + r)
        p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.16f; p.strokeCap = Paint.Cap.ROUND
        p.color = 0xFF374151.toInt(); c.drawArc(o, 180f, 180f, false, p)
        val f = (abs(ma).toFloat() / max).coerceIn(0f, 1f)
        p.color = if (ma >= 0) VERDE else ROJO
        if (ma >= 0) c.drawArc(o, 270f, 90f * f, false, p) else c.drawArc(o, 270f, -90f * f, false, p)
        val a = Math.toRadians(270.0 + 90.0 * f * sign(ma.toDouble()).let { if (it == 0.0) 1.0 else it })
        p.strokeWidth = r * 0.04f; p.color = Color.WHITE
        c.drawLine(cx, cy, cx + (r * 0.8f * cos(a)).toFloat(), cy + (r * 0.8f * sin(a)).toFloat(), p)
        p.style = Paint.Style.FILL; c.drawCircle(cx, cy, r * 0.07f, p)
        p.textSize = r * 0.13f; p.color = TEXTO2; p.textAlign = Paint.Align.CENTER
        c.drawText("Descargando", cx - r, cy + r * 0.25f, p); c.drawText("Cargando", cx + r, cy + r * 0.25f, p)
    }
}

class Grafica(c: Context) : View(c) {
    val datos = ArrayList<Int>()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(w: Int, h: Int) { val s = MeasureSpec.getSize(w); setMeasuredDimension(s, (s * 0.4).toInt()) }
    fun add(v: Int) { datos.add(v); if (datos.size > 200) datos.removeAt(0); invalidate() }
    override fun onDraw(c: Canvas) {
        if (datos.size < 2) return
        val mx = max(datos.maxOf { abs(it) }, 100).toFloat(); val w = width.toFloat(); val h = height.toFloat(); val mid = h / 2
        p.color = 0xFF374151.toInt(); p.strokeWidth = 2f; c.drawLine(0f, mid, w, mid, p)
        val path = Path()
        datos.forEachIndexed { i, v -> val x = w * i / (datos.size - 1); val y = mid - v / mx * mid * 0.9f; if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = if (datos.last() >= 0) VERDE else ROJO; c.drawPath(path, p)
        p.style = Paint.Style.FILL; p.textSize = 30f; p.color = TEXTO2
        c.drawText("+${mx.toInt()} mA", 8f, 32f, p); c.drawText("-${mx.toInt()} mA", 8f, h - 8f, p)
    }
}
