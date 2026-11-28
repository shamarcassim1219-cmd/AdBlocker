package com.shamar.adblocker

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View

/** Big round power button: a glass disc with a glowing mint core when protection is on. */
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
        val accent = if (on) Glass.MINT else 0xFF8793B8.toInt()
        val rgb = accent and 0xFFFFFF

        // soft glow
        p.style = Paint.Style.FILL
        val glowAlpha = if (on) 0x73 else 0x26
        p.shader = RadialGradient(
            cx, cy, r, intArrayOf((glowAlpha shl 24) or rgb, rgb), floatArrayOf(0.45f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, r, p)
        p.shader = null

        // glass disc
        p.shader = LinearGradient(
            cx - r * 0.8f, cy - r * 0.8f, cx + r * 0.8f, cy + r * 0.8f,
            0x4DFFFFFF, 0x12FFFFFF, Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, r * 0.76f, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = Math.max(2f, r * 0.015f)
        p.color = 0x66FFFFFF
        c.drawCircle(cx, cy, r * 0.76f, p)

        // inner button
        p.style = Paint.Style.FILL
        if (on) {
            p.shader = LinearGradient(
                cx, cy - r * 0.55f, cx, cy + r * 0.55f, Glass.MINT, 0xFF12B5A0.toInt(), Shader.TileMode.CLAMP
            )
        } else {
            p.color = 0x2EFFFFFF
        }
        c.drawCircle(cx, cy, r * 0.55f, p)
        p.shader = null

        // power icon
        p.style = Paint.Style.STROKE
        p.color = if (on) 0xFF05231E.toInt() else 0xFFE8ECFA.toInt()
        p.strokeWidth = r * 0.085f
        p.strokeCap = Paint.Cap.ROUND
        val ar = r * 0.24f
        c.drawArc(RectF(cx - ar, cy - ar, cx + ar, cy + ar), -60f, 300f, false, p)
        c.drawLine(cx, cy - ar * 1.25f, cx, cy - ar * 0.1f, p)
    }
}
