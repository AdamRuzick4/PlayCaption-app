package cz.titulky.tv

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * Malá ikona vydání TESSERACT: drátěný teserakt (čtyřrozměrná krychle – vnější a vnitřní krychle
 * spojené v rozích), který jemně pulzuje modrou září.
 */
internal class TesseraktIkona(context: Context) : View(context) {
    private val hrana = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = MODRA }
    private val zare = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = MODRA }
    private var puls = 0f

    private val animace = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1400
        repeatMode = ValueAnimator.REVERSE
        repeatCount = ValueAnimator.INFINITE
        interpolator = AccelerateDecelerateInterpolator()
        addUpdateListener { puls = it.animatedValue as Float; invalidate() }
    }

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) } // BlurMaskFilter (záře) potřebuje softwarové vykreslení

    override fun onAttachedToWindow() { super.onAttachedToWindow(); animace.start() }
    override fun onDetachedFromWindow() { animace.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(c: Canvas) {
        val s = minOf(width, height).toFloat()
        if (s <= 0f) return
        val cx = width / 2f; val cy = height / 2f
        val sila = s * 0.032f
        hrana.strokeWidth = sila
        zare.strokeWidth = sila * 1.8f
        zare.maskFilter = BlurMaskFilter(s * (0.04f + 0.07f * puls), BlurMaskFilter.Blur.NORMAL)
        zare.alpha = (110 + 145 * puls).toInt()
        hrana.alpha = (200 + 55 * puls).toInt()
        // vnější a vnitřní krychle v kosoúhlém promítání
        val vnejsi = krychle(cx, cy, s * 0.24f, s * 0.11f)
        val vnitrni = krychle(cx, cy, s * 0.115f, s * 0.05f)
        for (p in listOf(zare, hrana)) {
            hrany(c, vnejsi, p); hrany(c, vnitrni, p)
            for (i in 0 until 8) c.drawLine(vnejsi[i * 2], vnejsi[i * 2 + 1], vnitrni[i * 2], vnitrni[i * 2 + 1], p)
        }
    }

    /** 8 rohů krychle (x, y) – přední čtverec a posunutý zadní. */
    private fun krychle(cx: Float, cy: Float, pul: Float, hloubka: Float): FloatArray {
        val x0 = cx - pul - hloubka / 2; val y0 = cy - pul + hloubka / 2
        val a = pul * 2
        return floatArrayOf(
            x0, y0, x0 + a, y0, x0 + a, y0 + a, x0, y0 + a,
            x0 + hloubka, y0 - hloubka, x0 + a + hloubka, y0 - hloubka, x0 + a + hloubka, y0 + a - hloubka, x0 + hloubka, y0 + a - hloubka)
    }

    private fun hrany(c: Canvas, k: FloatArray, p: Paint) {
        fun l(i: Int, j: Int) = c.drawLine(k[i * 2], k[i * 2 + 1], k[j * 2], k[j * 2 + 1], p)
        for (i in 0 until 4) { l(i, (i + 1) % 4); l(i + 4, (i + 1) % 4 + 4); l(i, i + 4) }
    }

    companion object {
        const val MODRA = 0xFF2E9BFF.toInt()
    }
}
