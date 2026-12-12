package com.kwis.medidor

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import kotlin.math.abs

class MainActivity : Activity() {
    private val h = Handler(Looper.getMainLooper())
    private lateinit var medidor: Medidor; private lateinit var grafica: Grafica
    private lateinit var tMa: TextView; private lateinit var tEstado: TextView; private lateinit var tNivel: TextView
    private lateinit var tSesion: TextView; private lateinit var tCap: TextView
    private lateinit var tMarca: TextView; private lateinit var tConsejo: TextView; private lateinit var tCargador: TextView
    private val celdas = HashMap<String, TextView>()
    private var maxMa = Int.MIN_VALUE; private var minMa = Int.MAX_VALUE; private var suma = 0L; private var n = 0
    private var mahSesion = 0.0; private var ultimo = 0L; private var lectura: Lectura? = null
    private val prefs by lazy { getSharedPreferences("ajustes", Context.MODE_PRIVATE) }
    private val dp get() = resources.displayMetrics.density
    private val loop = object : Runnable { override fun run() { try { actualizar() } catch (e: Exception) { Fallos.guardar(this@MainActivity, e) }; h.postDelayed(this, 1000) } }

    private fun txt(s: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun tarjeta(vararg hijos: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; val pd = (16 * dp).toInt(); setPadding(pd, pd, pd, pd)
        background = GradientDrawable().apply { setColor(0xFF1A1F2B.toInt()); cornerRadius = 22 * dp }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (12 * dp).toInt() }
        hijos.forEach { addView(it) } }
    private fun celda(nombre: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; val pd = (10 * dp).toInt(); setPadding(pd, pd, pd, pd)
        background = GradientDrawable().apply { setColor(0xFF1A1F2B.toInt()); cornerRadius = 18 * dp }
        addView(txt(nombre, 12f, TEXTO2).apply { gravity = Gravity.CENTER })
        addView(txt("—", 18f, bold = true).apply { gravity = Gravity.CENTER; celdas[nombre] = this })
    }
    private fun rejilla(vararg nombres: String) = GridLayout(this).apply {
        columnCount = 3
        nombres.forEach { addView(celda(it), GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply {
            width = 0; val m = (4 * dp).toInt(); setMargins(m, m, m, m) }) }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (12 * dp).toInt() }
    }
    private fun deslizador(clave: String, titulo: String, def: Int, min: Int, max: Int, unidad: String): View {
        val t = txt("", 15f)
        fun pinta(v: Int) { t.text = "$titulo: $v$unidad" }
        pinta(prefs.getInt(clave, def))
        val sb = SeekBar(this).apply { this.max = max - min; progress = prefs.getInt(clave, def) - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { pinta(p + min); prefs.edit().putInt(clave, p + min).apply() }
                override fun onStartTrackingTouch(s: SeekBar?) {}; override fun onStopTrackingTouch(s: SeekBar?) {} }) }
        return LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, (8 * dp).toInt(), 0, 0); addView(t); addView(sb) }
    }
    private fun boton(s: String, click: () -> Unit) = Button(this).apply { text = s; isAllCaps = false; setOnClickListener { click() } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fallos.instalar(this)
        window.statusBarColor = 0xFF0E1117.toInt()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; val pd = (16 * dp).toInt(); setPadding(pd, pd, pd, pd * 2) }
        col.addView(txt("Medidor de carga", 28f, bold = true))
        tNivel = txt("", 15f, TEXTO2); col.addView(tNivel)
        medidor = Medidor(this); tMa = txt("—", 56f, bold = true).apply { gravity = Gravity.CENTER }
        tEstado = txt("", 18f, VERDE, true).apply { gravity = Gravity.CENTER }
        tMarca = txt("", 15f, TEXTO2).apply { gravity = Gravity.CENTER }
        tSesion = txt("", 14f, TEXTO2).apply { setPadding(0, (8 * dp).toInt(), 0, 0) }
        col.addView(tarjeta(medidor, tMa, txt("mA", 16f, TEXTO2).apply { gravity = Gravity.CENTER }, tEstado, tMarca, tSesion,
            boton("Reiniciar máximos") { maxMa = Int.MIN_VALUE; minMa = Int.MAX_VALUE; suma = 0; n = 0; mahSesion = 0.0; grafica.datos.clear() }))
        grafica = Grafica(this)
        col.addView(tarjeta(txt("Corriente en vivo", 17f, bold = true), grafica))
        col.addView(rejilla("Potencia", "Voltaje", "Temperatura", "Nivel", "Llena en", "Conectado", "Salud", "Tecnología", "Ciclos"))
        tCargador = txt("", 15f); tConsejo = txt("", 14f, TEXTO2).apply { setPadding(0, (6 * dp).toInt(), 0, 0) }
        col.addView(tarjeta(txt("Tipo de carga", 17f, bold = true), tCargador, tConsejo))
        tCap = txt("", 15f)
        col.addView(tarjeta(txt("Capacidad de la batería", 17f, bold = true), tCap))
        col.addView(tarjeta(txt("Alertas (con el monitor activo)", 17f, bold = true),
            deslizador("limite", "Avisar al cargar hasta", 80, 50, 100, " %"),
            deslizador("bajo", "Avisar con batería baja", 20, 5, 50, " %"),
            deslizador("calor", "Avisar si la temperatura pasa de", 42, 35, 50, " °C"),
            deslizador("factor", "Corrección de corriente (x2 en baterías de doble celda)", 1, 1, 2, "x"),
            deslizador("diseno", "Capacidad de diseño", Battery.capacidadDiseno(this) ?: 6000, 1000, 10000, " mAh")))
        val monitor = Switch(this).apply { text = "Monitor en segundo plano (notificación con mA)"; setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("monitor", false)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("monitor", on).apply(); servicio(on) } }
        val pantalla = Switch(this).apply { text = "Mantener pantalla encendida"; setTextColor(Color.WHITE)
            setOnCheckedChangeListener { _, on -> if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
        col.addView(tarjeta(monitor, pantalla, boton("Compartir lectura") { compartir() }))
        col.addView(txt("Widget: mantén pulsada la pantalla de inicio → Widgets → Medidor de carga. Para que se actualice en tiempo real activa el monitor en segundo plano.", 13f, TEXTO2))
        val raiz = ScrollView(this).apply { setBackgroundColor(0xFF0E1117.toInt()); addView(col) }
        raiz.setOnApplyWindowInsetsListener { v, ins ->
            val pd = (16 * dp).toInt()
            v.setPadding(0, ins.systemWindowInsetTop, 0, ins.systemWindowInsetBottom); col.setPadding(pd, pd, pd, pd * 2); ins }
        raiz.clipToPadding = true
        setContentView(raiz)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        Fallos.leer(this)?.let { col.addView(tarjeta(txt("Último error guardado (mándame captura):", 15f, ROJO, true), txt(it, 12f, TEXTO2),
            boton("Borrar error") { Fallos.borrar(this); recreate() }), 1) }
        if (prefs.getBoolean("monitor", false)) servicio(true)
    }

    private fun servicio(on: Boolean) {
        val i = Intent(this, MonitorService::class.java)
        try { if (on) startForegroundService(i) else stopService(i) }
        catch (e: Exception) { Fallos.guardar(this, e); prefs.edit().putBoolean("monitor", false).apply()
            Toast.makeText(this, "No se pudo iniciar el monitor: ${e.message}", Toast.LENGTH_LONG).show() }
    }
    override fun onResume() { super.onResume(); h.post(loop) }
    override fun onPause() { h.removeCallbacks(loop); super.onPause() }

    private fun actualizar() {
        val l = Battery.leer(this); lectura = l
        val ahora = SystemClock.elapsedRealtime()
        if (ultimo > 0) mahSesion += l.ma * (ahora - ultimo) / 3_600_000.0
        ultimo = ahora
        maxMa = maxOf(maxMa, l.ma); minMa = minOf(minMa, l.ma); suma += l.ma; n++
        medidor.ma = l.ma; medidor.invalidate(); grafica.add(l.ma)
        tMa.text = "${l.ma}"
        val t = Carga.clasificar(l.cargando, l.vatios, l.cargadorW)
        tEstado.text = t.general; tEstado.setTextColor(t.color); medidor.color = t.color
        tMarca.text = t.marca
        tCargador.text = buildString {
            append("Potencia real a la batería: %.1f W\n".format(l.vatios))
            append("El cargador ofrece: ${l.cargadorW?.let { "%.0f W".format(it) } ?: "el móvil no lo informa"}\n")
            append("Escala: lenta <5 W · normal <12 W · rápida <20 W · súper rápida <40 W · ultra rápida ≥40 W")
        }
        tConsejo.text = if (l.cargando) Carga.consejo(l.nivel, l.temp) else ""
        Widget.refrescar(this)
        tNivel.text = "${if (l.cargando) "Cargando" else "Descargando"} · %.2f %%".format(l.nivelExacto)
        tSesion.text = "Máximo ${maxMa} mA · Mínimo ${minMa} mA · Media ${suma / n} mA\nEn esta sesión: %+.0f mAh".format(mahSesion)
        fun set(k: String, v: String) { celdas[k]?.text = v }
        set("Potencia", "%.1f W".format(l.vatios)); set("Voltaje", "%.2f V".format(l.voltaje))
        set("Temperatura", "%.1f °C".format(l.temp)); set("Nivel", "%.2f %%".format(l.nivelExacto))
        set("Llena en", l.minutosLlena?.let { if (it >= 60) "${it / 60} h ${it % 60} min" else "$it min" } ?: "—")
        set("Conectado", l.enchufe); set("Salud", l.salud); set("Tecnología", l.tecnologia); set("Ciclos", l.ciclos?.toString() ?: "—")
        celdas["Temperatura"]?.setTextColor(if (l.temp >= prefs.getInt("calor", 42)) ROJO else Color.WHITE)
        val diseno = prefs.getInt("diseno", Battery.capacidadDiseno(this) ?: 6000)
        tCap.text = buildString {
            append("En la batería ahora: ${l.mahAhora?.let { "≈ $it mAh" } ?: "no disponible"}\n")
            append("Con carga completa: ${l.mahLlena?.let { "≈ $it mAh" } ?: "no disponible"}\n")
            append("Capacidad de diseño: $diseno mAh")
            l.mahLlena?.let { append("\nSalud estimada: ${it * 100 / diseno} %") }
        }
    }

    private fun compartir() {
        val l = lectura ?: return
        val t = "Mi móvil carga a ${abs(l.ma)} mA (%.1f W) · ${l.nivel}%% · %.1f °C".format(l.vatios, l.temp)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "Compartir"))
    }
}
