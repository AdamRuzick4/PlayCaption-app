package cz.titulky.tv

import android.app.Activity
import android.app.Dialog
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged

/** Navigace je pouze rozpracovaný návod, nikoliv potvrzení instalace nebo spojení. */
internal class LgPruvodceStav(ulozeny: Int) {
    var krok = ulozeny.coerceIn(0, INSTALACE)
        private set
    fun dalsi(): Boolean {
        if (krok == POSLEDNI) return false
        krok++
        return true
    }
    fun zpet(): Boolean {
        if (krok == 0) return false
        krok--
        return true
    }
    fun prijimacMam() { krok = POSLEDNI }
    companion object { const val INSTALACE = 3; const val POSLEDNI = 4 }
}

/** LG průvodce s místním instalátorem; běžný Android TV průvodce zůstává beze změny. */
class LgPruvodce(private val activity: Activity, private val pripoj: (Propojeni.Televize) -> Unit, private val vyhledej: () -> Unit) {
    private val prefs = activity.getSharedPreferences("lg_pruvodce", Activity.MODE_PRIVATE)
    private val stav = LgPruvodceStav(prefs.getInt("krok", 0))
    private val ui = Handler(Looper.getMainLooper())
    private val otisky = activity.getSharedPreferences("lg_ssh_otisky", Activity.MODE_PRIVATE)
    private var manualni = false
    private var pocitac = false
    private var bezi = false
    private var faze = LgFaze.BALICEK
    private var vysledek: LgInstalaceVysledek? = null
    private var prijimac: LgKontrola? = null
    private var overenaIp = ""
    private var chyba: LgChyba? = null
    private var detailChyby: String? = null
    private var instalator: LgInstalator? = null
    private var stavInstalace: TextView? = null
    private val overeniPrijmu = LgOvereniPrijimace()
    private val uloziste = LgDevUloziste(activity)
    private var zadanaIp = TvProfily(activity).let { p -> p.posledniId?.let { p.najdi(it) } }
        ?.takeIf { it.platforma == TvPlatforma.WEBOS }?.ip.orEmpty()
    private var rozepsanaIp = zadanaIp
    private val dialog = object : Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar) {
        @Deprecated("Deprecated in Java")
        override fun onBackPressed() {
            if (bezi) { instalator?.zrus(); return }
            zpet()
        }
    }
    private fun t(klic: String) = Texty.t(activity, klic)
    private fun dp(v: Int) = (v * activity.resources.displayMetrics.density).toInt()

    fun ukaz() {
        if (activity.isFinishing || activity.isDestroyed) return
        dialog.setOwnerActivity(activity)
        dialog.setOnCancelListener { uloz() }
        dialog.setOnDismissListener { instalator?.zrus(); overeniPrijmu.zrus() }
        zapis("otevření: uložený krok=${prefs.getInt("krok", 0) + 1}, zobrazuji=${stav.krok + 1}")
        vykresli()
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog.window?.decorView?.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) { instalator?.zrus() }
        })
    }

    private fun uloz() { prefs.edit().putInt("krok", stav.krok).apply() }

    private fun zapis(zprava: String) = Zaznam.lgPrijem(activity, "průvodce: $zprava")

    private fun zpet() {
        overeniPrijmu.zrus()
        if (manualni) {
            manualni = false; pocitac = false
        } else {
            vysledek = null; prijimac = null; chyba = null; detailChyby = null
            if (!stav.zpet()) { dialog.dismiss(); return }
        }
        vykresli()
    }

    private fun otevri(url: String) {
        runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { Toast.makeText(activity, t("lgBezProhlizece") + "\n" + url, Toast.LENGTH_LONG).show() }
    }

    private fun text(popis: String, velikost: Float, barva: Int = Color.WHITE) = TextView(activity).apply {
        text = popis
        textSize = velikost
        setTextColor(barva)
        setLineSpacing(dp(3).toFloat(), 1.1f)
    }

    private fun tlacitko(popis: String, hlavni: Boolean = false, akce: () -> Unit) = text(popis, 17f).apply {
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        minimumHeight = dp(52)
        setPadding(dp(18), dp(12), dp(18), dp(12))
        background = GradientDrawable().apply {
            setColor(Color.parseColor(if (hlavni) "#E5091A" else "#33343E"))
            cornerRadius = dp(14).toFloat()
        }
        isFocusable = true
        setOnClickListener { akce() }
    }

    private fun vykresli() {
        uloz()
        stavInstalace = null
        val koren = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            keepScreenOn = true
            setBackgroundColor(Color.parseColor("#0B0B0E"))
            setPadding(dp(24), dp(24), dp(24), dp(20))
        }
        val hlavicka = LinearLayout(activity).apply { gravity = Gravity.CENTER_VERTICAL }
        hlavicka.addView(text("PlayCaption · LG webOS", 22f).apply { typeface = Typeface.DEFAULT_BOLD },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        hlavicka.addView(tlacitko(t("lgZavrit")) { dialog.dismiss() })
        koren.addView(hlavicka)
        koren.addView(text(t("lgKrok").replace("{n}", (stav.krok + 1).toString()), 14f, Color.parseColor("#B2B3BF")).apply {
            setPadding(0, dp(18), 0, dp(12))
        })
        val obsah = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, dp(20)) }
        obsah.addView(text(t("lgNadpis" + stav.krok), 27f).apply { typeface = Typeface.DEFAULT_BOLD })
        val popis = when {
            stav.krok == 3 && !manualni -> null
            stav.krok == 3 && pocitac -> "lgTextPc"
            else -> "lgText" + stav.krok
        }
        popis?.let { obsah.addView(text(t(it), 18f).apply { setPadding(0, dp(16), 0, dp(12)) }) }
        fun akce(popis: String, proved: () -> Unit) {
            obsah.addView(tlacitko(popis, akce = proved),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) })
        }
        fun odkaz(popis: String, url: String) = akce(t(popis) + "  ↗") { otevri(url) }
        if (stav.krok == 2) {
            obsah.addView(text(t("lgPlatnostNadpis"), 18f, Color.parseColor("#FFC978")).apply { typeface = Typeface.DEFAULT_BOLD })
            obsah.addView(text(t("lgPlatnostText"), 16f, Color.parseColor("#E2E2E8")).apply { setPadding(0, dp(8), 0, dp(20)) })
        }
        when (stav.krok) {
            0 -> obsah.addView(tlacitko(t("lgUzMam")) { dialog.dismiss(); vyhledej() })
            1 -> odkaz("lgUcetOdkaz", "https://webostv.developer.lge.com/")
            2 -> odkaz("lgOficialniNavod", "https://webostv.developer.lge.com/develop/getting-started/developer-mode-app")
            3 -> if (!manualni) {
                instalacniPole(obsah)
            } else {
                akce(t("lgUlozitIpk")) { activity.startActivity(Intent(activity, LgExportActivity::class.java)) }
                if (pocitac) odkaz("lgSpravce", "https://github.com/webosbrew/dev-manager-desktop/releases/latest")
                else odkaz("lgAphanesAndroid", "https://github.com/symonxdd/aphanes/releases/tag/v1.0.2")
                akce(t("lgNastroje")) {
                    val odkazy = if (pocitac) listOf(
                        "lgAphanesPc" to "https://github.com/symonxdd/aphanes/releases/tag/desktop-v1.0.0",
                        "lgBalicek" to "https://github.com/AdamRuzick4/PlayCaption-app/releases"
                    ) else listOf("lgAphanesNavod" to "https://symonxdd.github.io/aphanes/")
                    val nabidka = odkazy + ("lgCelyNavod" to "https://github.com/AdamRuzick4/PlayCaption-app/blob/master/webos/NAVOD-LG.md")
                    val zmena = t(if (pocitac) "lgPouzitAndroid" else "lgPouzitPc")
                    AlertDialog.Builder(activity).setItems((nabidka.map { t(it.first) } + zmena).toTypedArray()) { _, i ->
                        if (i < nabidka.size) otevri(nabidka[i].second)
                        else { pocitac = !pocitac; vykresli() }
                    }.show()
                }
            }
            4 -> {
                vysledek?.let { hotovo ->
                    obsah.addView(text(t(if (hotovo.zmeneno) "lgOvereno" else "lgBezPrepisu").replace("{verze}", hotovo.verze), 16f))
                    if (!hotovo.spusteno) obsah.addView(text(t("lgSpustRucne"), 17f))
                }
                if (overeniPrijmu.bezi) obsah.addView(text(t("lgPrijemHledam"), 17f))
                else if (overeniPrijmu.vysledek?.nalezen == false) {
                    obsah.addView(text(t("lgPrijemBezOdpovedi"), 17f))
                    akce(t("lgJineHledani")) { dialog.dismiss(); vyhledej() }
                }
            }
        }
        koren.addView(ScrollView(activity).apply { isFillViewport = true; addView(obsah) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val navigace = LinearLayout(activity).apply { gravity = Gravity.CENTER_VERTICAL }
        if (!bezi) navigace.addView(tlacitko(t(if (manualni) "lgZpetAutomatika" else "zpet")) { zpet() },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(12) })
        if (stav.krok != LgPruvodceStav.INSTALACE || manualni) {
            val posledni = stav.krok == LgPruvodceStav.POSLEDNI
            val klic = when {
                posledni -> "lgPripojitTv"
                manualni -> "lgRucneHotovo"
                else -> "lgDalsi"
            }
            if (!overeniPrijmu.bezi) navigace.addView(tlacitko(t(klic), hlavni = true) {
                if (!posledni) {
                    if (manualni) { manualni = false; pocitac = false; prijimac = null }
                    stav.dalsi(); vykresli()
                } else {
                    val cil = LgOvereniPrijimace.cil(prijimac, overenaIp, zadanaIp, emptyList(), null)
                    if (cil == null) { dialog.dismiss(); vyhledej() } else overPrijimac(cil)
                }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        koren.addView(navigace)
        dialog.setContentView(koren)
    }
    private fun instalacniPole(obsah: LinearLayout) {
        fun radek(view: View) {
            obsah.addView(view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) })
        }
        fun pole(popis: String, heslo: Boolean = false): EditText = EditText(activity).apply {
            hint = popis
            contentDescription = popis
            textSize = 18f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#B2B3BF"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            minimumHeight = dp(54)
            isSingleLine = true
            isEnabled = !bezi
            isSaveEnabled = false
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            inputType = InputType.TYPE_CLASS_TEXT or if (heslo) InputType.TYPE_TEXT_VARIATION_PASSWORD else InputType.TYPE_TEXT_VARIATION_URI
        }
        if (bezi) {
            stavInstalace = text(t("lgFaze" + faze.name), 17f).also(::radek)
            radek(ProgressBar(activity))
            radek(tlacitko(t("lgZrusitInstalaci")) { instalator?.zrus() })
            return
        }
        val kontrola = prijimac
        if (kontrola != null) {
            radek(text(t("lgPrijemCil").replace("{tv}", "LG").replace("{ip}", overenaIp), 17f))
            radek(text(t("lgVerze" + kontrola.stav.name).replace("{tv}", kontrola.verze.orEmpty()).replace("{apk}", kontrola.dostupna), 17f))
            val akce = when (kontrola.stav) {
                LgStavVerze.CHYBI -> "lgInstalovatNove"
                LgStavVerze.AKTUALIZACE -> "lgAktualizovat"
                else -> "lgSpustitPrijimac"
            }
            radek(tlacitko(t(akce), hlavni = true) { spustInstalaci(charArrayOf(), false) })
            radek(tlacitko(t("lgZmenitAdresu")) { prijimac = null; vykresli() })
            return
        }

        val ip = pole(t("lgIp"))
        val pass = pole(t("lgPassphrase"), true)
        val pokyn = text("", 17f)
        val chybaFormulare = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val overit = tlacitko(t("lgOveritTv"), hlavni = true) {
            zadanaIp = LgInstalacniProtokol.adresaZPole(rozepsanaIp)
            val secret = if (pass.visibility == View.VISIBLE) pass.text.toString().toCharArray() else charArrayOf()
            pass.text.clear()
            spustInstalaci(secret, true)
        }
        fun obnovPole() {
            val adresa = runCatching { LgInstalacniProtokol.adresaZPole(rozepsanaIp) }.getOrNull()
            val chybaAdresy = chyba.takeIf { adresa == zadanaIp }
            chybaFormulare.visibility = if (chybaAdresy != null) View.VISIBLE else View.GONE
            val jinaTv = chybaAdresy == LgChyba.IDENTITA
            val ulozene = adresa != null && uloziste.maParovani(adresa) &&
                chybaAdresy !in listOf(LgChyba.PAROVANI, LgChyba.SSH, LgChyba.PASSPHRASE)
            pass.visibility = if (adresa != null && !ulozene && !jinaTv) View.VISIBLE else View.GONE
            val napoveda = when {
                rozepsanaIp.isBlank() -> "lgKdeIp"
                adresa == null -> "lgChybaADRESA"
                ulozene -> "lgPouzitParovani"
                pass.length() != 6 -> "lgKdeKod"
                else -> "lgLzeOverit"
            }
            pokyn.visibility = if (jinaTv) View.GONE else View.VISIBLE
            pokyn.text = t(napoveda)
            overit.visibility = if (!jinaTv && adresa != null && (ulozene || pass.length() == 6)) View.VISIBLE else View.GONE
        }
        ip.setText(rozepsanaIp)
        ip.doAfterTextChanged { rozepsanaIp = it.toString(); obnovPole() }
        pass.doAfterTextChanged { obnovPole() }
        radek(ip); radek(pokyn); radek(pass); radek(overit)
        obnovPole()
        radek(text(t("lgInfoParovani"), 14f))
        chyba?.let { kod ->
            radek(chybaFormulare)
            chybaFormulare.addView(text(t("lgChyba" + kod.name), 17f, Color.parseColor("#FF9191")))
            detailChyby?.let { detail ->
                chybaFormulare.addView(tlacitko(t("lgChybaDetail")) {
                    AlertDialog.Builder(activity).setMessage(detail).setPositiveButton("OK", null).show()
                })
            }
            if (kod == LgChyba.IDENTITA) chybaFormulare.addView(tlacitko(t("lgNoveParovani")) {
                AlertDialog.Builder(activity).setTitle(t("lgNoveParovani"))
                    .setMessage(t("lgNoveParovaniPopis").replace("{ip}", zadanaIp))
                    .setPositiveButton(t("ano")) { _, _ ->
                        otisky.edit().remove(lgSha256(zadanaIp.toByteArray())).apply()
                        val profiles = TvProfily(activity)
                        val id = prijimac?.id ?: profiles.posledniId?.let { profiles.najdi(it) }?.takeIf { it.platforma == TvPlatforma.WEBOS && it.ip == zadanaIp }?.id
                        LgDevUloziste(activity).zapomenParovani(zadanaIp, id)
                        prijimac = null
                        chyba = null; vykresli()
                    }.setNegativeButton(t("zpet"), null).show()
            })
        }
        radek(tlacitko(t("lgRucniZaloha")) { manualni = true; pocitac = false; vykresli() })
    }

    private fun spustInstalaci(heslo: CharArray, jenKontrola: Boolean) {
        if (bezi) { heslo.fill('\u0000'); return }
        overeniPrijmu.zrus()
        bezi = true; chyba = null; detailChyby = null; vysledek = null; faze = LgFaze.BALICEK
        zapis(if (jenKontrola) "začátek kontroly TV" else "začátek instalace/spuštění")
        val ipOperace = zadanaIp
        val profiles = TvProfily(activity)
        val expected = prijimac?.takeIf { overenaIp == ipOperace }?.id
            ?: profiles.posledniId?.let { profiles.najdi(it) }?.takeIf { it.platforma == TvPlatforma.WEBOS && it.ip == ipOperace }?.id
        val job = LgInstalator.vytvor(activity, expected)
        instalator = job
        vykresli()
        Thread {
            try {
                val prubeh: (LgFaze) -> Unit = { f ->
                    ui.post { if (dialog.isShowing && !activity.isDestroyed && instalator === job) {
                        if (f != faze) zapis("fáze=$f")
                        faze = f; stavInstalace?.text = t("lgFaze" + f.name)
                    } }
                }
                if (jenKontrola) {
                    val stav = job.zkontroluj(ipOperace, heslo, prubeh)
                    val old = profiles.najdi(stav.id)
                    profiles.zapamatuj(stav.id, old?.jmeno ?: "LG PlayCaption · " + stav.id.removePrefix("lg-").uppercase(), ipOperace, TvPlatforma.WEBOS)
                    LgDevMode.obnov(activity, stav.id)
                    ui.post { if (dialog.isShowing && !activity.isDestroyed && instalator === job) {
                        kontrolaHotova(stav, ipOperace)
                    } }
                } else {
                    val hotovo = job.nainstaluj(ipOperace, heslo, prubeh)
                    prijimac?.id?.let { LgDevMode.obnov(activity, it) }
                    ui.post { if (dialog.isShowing && !activity.isDestroyed && instalator === job) {
                        instalaceHotova(hotovo)
                    } }
                }
            } catch (e: Exception) {
                val kod = (e as? LgInstalacniChyba)?.kod ?: LgChyba.OVERENI
                val detail = (e as? LgInstalacniChyba)?.detail
                ui.post { if (dialog.isShowing && !activity.isDestroyed && instalator === job) {
                    zapis("chyba=$kod, fáze=$faze")
                    bezi = false; chyba = kod; detailChyby = detail; prijimac = null; vykresli()
                } }
            } finally { heslo.fill('\u0000') }
        }.apply { isDaemon = true }.start()
    }

    internal fun kontrolaHotova(kontrola: LgKontrola, ip: String) {
        zapis("kontrola TV: stav=${kontrola.stav}")
        bezi = false; prijimac = kontrola; overenaIp = ip
        vykresli()
    }

    internal fun instalaceHotova(hotovo: LgInstalaceVysledek) {
        bezi = false; vysledek = hotovo
        prijimac = prijimac?.copy(verze = hotovo.verze)
        zapis("instalace ověřena, změna=${hotovo.zmeneno}, spuštěno=${hotovo.spusteno}, krok=5")
        stav.prijimacMam()
        vykresli()
    }

    private fun overPrijimac(cil: Propojeni.Televize) {
        if (bezi || overeniPrijmu.bezi) return
        val pokus = overeniPrijmu.zacni(cil)
        zapis("hledání přijímače")
        vykresli()
        Propojeni.hledej(activity) { nalezene -> ui.post {
            if (dialog.isShowing && !activity.isDestroyed && overeniPrijmu.dokonci(pokus, nalezene, System.currentTimeMillis())) {
                val tv = nalezene.firstOrNull { it.id == cil.id && it.ip == cil.ip }
                zapis(if (tv != null) "přijímač odpověděl, připojuji" else "přijímač bez odpovědi")
                if (tv == null) vykresli() else { dialog.dismiss(); pripoj(tv) }
            }
        } }
    }

}
