package com.shamar.adblocker

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.view.View

/** Shared "frosted glass" look: palette, glass drawables and the aurora background. */
object Glass {
    // midnight base + aurora accents
    // the original dark navy + green, now with a calm glass finish
    val BASE_TOP = 0xFF0B1220.toInt()
    val BASE_BOTTOM = 0xFF0E1A2B.toInt()
    val ORB_GREEN = 0xFF22C55E.toInt()
    val ORB_BLUE = 0xFF0EA5E9.toInt()
    val ORB_EMERALD = 0xFF10B981.toInt()

    val MINT = 0xFF22C55E.toInt()      // "on" / allowed accent
    val DANGER = 0xFFEF4444.toInt()    // blocked accent
    val TXT = 0xFFE5E7EB.toInt()
    val MUTED = 0xFF94A3B8.toInt()

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density + 0.5f).toInt()

    /** Translucent white panel with a light edge, like frosted glass. */
    fun glass(ctx: Context, radius: Int, strong: Boolean = false): GradientDrawable {
        val g = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(if (strong) 0x40FFFFFF else 0x2BFFFFFF, if (strong) 0x16FFFFFF else 0x0AFFFFFF)
        )
        g.cornerRadius = dp(ctx, radius).toFloat()
        g.setStroke(dp(ctx, 1), if (strong) 0x59FFFFFF else 0x2EFFFFFF)
        return g
    }

    /** Glass tinted with a colour (selected states, badges, primary buttons). */
    fun tint(ctx: Context, color: Int, radius: Int): GradientDrawable {
        val rgb = color and 0xFFFFFF
        val g = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf((0x59 shl 24) or rgb, (0x24 shl 24) or rgb)
        )
        g.cornerRadius = dp(ctx, radius).toFloat()
        g.setStroke(dp(ctx, 1), (0xA6 shl 24) or rgb)
        return g
    }

    /** Slightly darker inset used for text fields. */
    fun field(ctx: Context, radius: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(0x33000000)
        g.cornerRadius = dp(ctx, radius).toFloat()
        g.setStroke(dp(ctx, 1), 0x2EFFFFFF)
        return g
    }

    /** Opaque-ish dark panel for dropdown popups (they have nothing behind them to blur). */
    fun popup(ctx: Context, radius: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(0xFF152033.toInt())
        g.cornerRadius = dp(ctx, radius).toFloat()
        g.setStroke(dp(ctx, 1), 0x40FFFFFF)
        return g
    }
}

/** Deep gradient with soft glowing orbs; the glass panels sit on top of this. */
class GlassBackground(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.shader = LinearGradient(0f, 0f, w * 0.35f, h, Glass.BASE_TOP, Glass.BASE_BOTTOM, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        orb(c, w * 0.92f, h * 0.06f, w * 0.80f, Glass.ORB_GREEN, 0x45)
        orb(c, w * 0.00f, h * 0.45f, w * 0.85f, Glass.ORB_BLUE, 0x30)
        orb(c, w * 0.95f, h * 0.92f, w * 0.90f, Glass.ORB_EMERALD, 0x28)
        p.shader = null
    }

    private fun orb(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, alpha: Int) {
        val rgb = color and 0xFFFFFF
        p.shader = RadialGradient(
            cx, cy, r, intArrayOf((alpha shl 24) or rgb, rgb), null, Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, r, p)
    }
}
