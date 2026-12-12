package com.kwis.medidor

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class Widget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, m: AppWidgetManager, ids: IntArray) = refrescar(ctx)
    companion object {
        fun refrescar(ctx: Context) {
            val m = AppWidgetManager.getInstance(ctx)
            val ids = m.getAppWidgetIds(ComponentName(ctx, Widget::class.java)); if (ids.isEmpty()) return
            val l = Battery.leer(ctx); val t = Carga.clasificar(l.cargando, l.vatios, l.cargadorW)
            val v = RemoteViews(ctx.packageName, R.layout.widget)
            v.setImageViewBitmap(R.id.circulo, dibujarCirculo(l, t, 400))
            v.setOnClickPendingIntent(R.id.circulo, PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            m.updateAppWidget(ids, v)
        }
    }
}
