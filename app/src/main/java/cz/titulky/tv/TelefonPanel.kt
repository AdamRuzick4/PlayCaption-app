package cz.titulky.tv

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Panel „telefon ve hře“ na televizi: úzký průhledný panel na výšku vedle herního telefonu,
 * nahoře jméno konverzace, pod ním bubliny jako v SMS (cizí vlevo, moje vpravo zeleně),
 * místa se zeleným špendlíkem v originále. Velikosti se počítají z šířky obrazovky.
 */
internal class TelefonPanel(private val c: Context) {
    /** Kořen panelu (okno v OverlayService). */
    val view = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.INVISIBLE
    }

    /** Šířka panelu v pixelech (podle šířky obrazovky). */
    var sirka = 0
        private set

    private fun px(w: Float, podil: Float) = (w * podil).toInt()

    /**
     * Postaví panel z [p] pro obrazovku [w]×[h]; vrátí polohu levého horního rohu (x, y).
     * Panel je vlevo od telefonu, když se tam vejde, jinak vpravo.
     */
    fun nastav(p: TelefonHry.Panel, w: Float, h: Float): IntArray {
        // měřítko podle náhledu (obraz 2048 px široký)
        val k = w / 2048f
        sirka = (420 * k).toInt()
        val pismo = 24 * k
        view.removeAllViews()
        view.setPadding((26 * k).toInt(), (20 * k).toInt(), (26 * k).toInt(), (26 * k).toInt())
        view.background = GradientDrawable().apply {
            setColor(0x6B0C0C10); cornerRadius = 30 * k; setStroke((1.5f * k).toInt().coerceAtLeast(1), 0x1AFFFFFF)
        }
        // hlavička
        if (p.nazev.isNotEmpty()) {
            view.addView(text(p.nazev, 23 * k, Color.WHITE, tucne = true).apply {
                gravity = Gravity.CENTER_HORIZONTAL; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            }, lp())
            if (p.podnazev.isNotEmpty()) view.addView(text(p.podnazev, 17 * k, 0x99FFFFFF.toInt()).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }, lp(top = (2 * k).toInt()))
            view.addView(View(c).apply { setBackgroundColor(0x24FFFFFF) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (1.5f * k).toInt().coerceAtLeast(1)).apply { topMargin = (14 * k).toInt() })
        }
        var predchozi: TelefonHry.Typ? = null
        for (pol in p.polozky) {
            when (pol.typ) {
                TelefonHry.Typ.CIZI, TelefonHry.Typ.MOJE -> view.addView(bublina(pol, pismo, k),
                    lp(top = ((if (predchozi == pol.typ) 8 else 16) * k).toInt()).apply {
                        gravity = if (pol.typ == TelefonHry.Typ.MOJE) Gravity.END else Gravity.START
                        width = ViewGroup.LayoutParams.WRAP_CONTENT
                    })
                TelefonHry.Typ.VOLBA -> view.addView(text("▸ " + pol.text, pismo * 0.95f, Color.WHITE, tucne = true).apply {
                    setPadding((16 * k).toInt(), (10 * k).toInt(), (16 * k).toInt(), (10 * k).toInt())
                    maxWidth = (360 * k).toInt()
                    background = GradientDrawable().apply { setColor(0x662E9BFF); cornerRadius = 20 * k; setStroke((2 * k).toInt().coerceAtLeast(1), 0xFF2E9BFF.toInt()) }
                }, lp(top = ((if (predchozi == TelefonHry.Typ.VOLBA) 8 else 16) * k).toInt()).apply {
                    gravity = Gravity.END; width = ViewGroup.LayoutParams.WRAP_CONTENT
                })
                TelefonHry.Typ.PREDEL -> view.addView(text(pol.text, 17 * k, 0x99FFFFFF.toInt()).apply {
                    gravity = Gravity.CENTER_HORIZONTAL }, lp(top = (16 * k).toInt()))
                TelefonHry.Typ.PISE -> view.addView(text(pol.text, 20 * k, 0xB3FFFFFF.toInt()).apply {
                    setTypeface(typeface, Typeface.ITALIC) }, lp(top = (14 * k).toInt()))
                TelefonHry.Typ.SEKCE -> view.addView(text(pol.text.uppercase(), 16 * k, 0x99FFFFFF.toInt(), tucne = true),
                    lp(top = (18 * k).toInt()))
                TelefonHry.Typ.KONTAKT -> view.addView(LinearLayout(c).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(text(pol.nazev, pismo * 0.92f, Color.WHITE, tucne = true).apply { maxLines = 1 })
                    if (pol.text.isNotEmpty()) addView(text(pol.text, pismo * 0.8f, 0xB3FFFFFF.toInt()).apply {
                        maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END })
                }, lp(top = (10 * k).toInt()))
            }
            predchozi = pol.typ
        }
        // nevejde se do výšky telefonu → schovat nejstarší bubliny (nejnovější jsou dole)
        val f = p.telefon
        val maxVyska = ((f[3] - f[1]) * h).toInt().coerceAtLeast((h * 0.3f).toInt())
        val zacatek = if (p.nazev.isNotEmpty()) (if (p.podnazev.isNotEmpty()) 3 else 2) else 0
        fun vyska(): Int {
            view.measure(View.MeasureSpec.makeMeasureSpec(sirka, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            return view.measuredHeight
        }
        while (view.childCount > zacatek + 1 && vyska() > maxVyska) view.removeViewAt(zacatek)
        // vlevo od telefonu, když se tam vejde; jinak vpravo
        val mezera = 24 * k
        val vlevo = f[0] * w - mezera - sirka
        val x = if (vlevo >= 16 * k) vlevo else (f[2] * w + mezera).coerceAtMost(w - sirka - 16 * k)
        val y = (f[1] * h).coerceIn(16 * k, h - vyska().toFloat() - 16 * k)
        return intArrayOf(x.toInt(), y.toInt().coerceAtLeast(0))
    }

    private fun bublina(pol: TelefonHry.Polozka, pismo: Float, k: Float): View {
        val moje = pol.typ == TelefonHry.Typ.MOJE
        val obal = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((18 * k).toInt(), (13 * k).toInt(), (18 * k).toInt(), (13 * k).toInt())
            background = GradientDrawable().apply {
                // všechny zprávy zeleně jako WhatsApp (moje o kousek světlejší), odpovědi na výběr modře
                setColor(if (moje) 0xC22A6B40.toInt() else 0xC2245A36.toInt())
                val r = 22 * k; val s = 6 * k
                // „ocásek“ jako v SMS: menší zaoblení v dolním rohu u odesílatele
                setCornerRadii(if (moje) floatArrayOf(r, r, r, r, s, s, r, r) else floatArrayOf(r, r, r, r, r, r, s, s))
            }
        }
        obal.addView(text(pol.text, pismo, Color.WHITE).apply { maxWidth = (340 * k).toInt() })
        if (pol.misto.isNotEmpty()) {
            obal.addView(View(c).apply { setBackgroundColor(0x29FFFFFF) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (1.5f * k).toInt().coerceAtLeast(1)).apply { topMargin = (10 * k).toInt() })
            val s = SpannableStringBuilder("● ").apply { setSpan(ForegroundColorSpan(ZELENA), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
            s.append(pol.misto)
            obal.addView(text(s, pismo * 0.9f, Color.WHITE, tucne = true).apply { maxLines = 1 }, lp(top = (8 * k).toInt()))
        }
        return FrameLayout(c).apply { addView(obal) }
    }

    private fun text(t: CharSequence, velikostPx: Float, barva: Int, tucne: Boolean = false) = TextView(c).apply {
        text = t
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, velikostPx)
        setTextColor(barva)
        if (tucne) typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(0f, 1.15f)
        // stín, ať je text čitelný i na světlé scéně (panel je průhledný)
        setShadowLayer(velikostPx * 0.12f, 0f, velikostPx * 0.04f, 0xCC000000.toInt())
    }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = top }

    companion object {
        const val ZELENA = 0xFF3CFF6E.toInt()
    }
}
