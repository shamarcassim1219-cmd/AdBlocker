package com.shamar.adblocker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

class PowerButton(ctx: Context) : View(ctx) {
    var on = false
        set(v) {
            if (field != v) {
                field = v
                invalidate()
            }
        }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2
        val cy = h / 2
        val r = Math.min(w, h) / 2
        val col = if (on) 0xFF22C55E.toInt() else 0xFF475569.toInt()
        val rgb = col and 0x00FFFFFF
        p.style = Paint.Style.FILL
        p.color = rgb or 0x22000000
        c.drawCircle(cx, cy, r, p)
        p.color = rgb or 0x55000000
        c.drawCircle(cx, cy, r * 0.82f, p)
        p.color = col
        c.drawCircle(cx, cy, r * 0.64f, p)
        p.style = Paint.Style.STROKE
        p.color = 0xFFFFFFFF.toInt()
        p.strokeWidth = r * 0.09f
        p.strokeCap = Paint.Cap.ROUND
        val ar = r * 0.26f
        c.drawArc(RectF(cx - ar, cy - ar, cx + ar, cy + ar), -60f, 300f, false, p)
        c.drawLine(cx, cy - ar * 1.2f, cx, cy, p)
    }
}
