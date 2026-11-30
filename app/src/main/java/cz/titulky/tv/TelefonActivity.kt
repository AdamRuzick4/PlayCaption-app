package cz.titulky.tv

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * PlayCaption na telefonu: černá obrazovka, na ní velkým písmem překlad toho, co se ve hře říká.
 * Telefon stojí u televize, displej nezhasíná. Zavřením obrazovky se spojení s PS5 ukončí.
 */
class TelefonActivity : Activity() {

    private val ui = Handler(Looper.getMainLooper())
    private val nast by lazy { Nastaveni(this) }
    private fun t(klic: String) = Texty.t(nast.jazykNeboCs, klic)
    private val televize by lazy { TvProfily(this) }
    private val tvPrefs get() = TvProfily.nastaveni(this)
    private val prefs by lazy { getSharedPreferences("gamelingo", MODE_PRIVATE) }

    private lateinit var titulek: TextView
    private lateinit var obalTitulku: FrameLayout
    private lateinit var posunUprav: android.widget.ScrollView
    private lateinit var napoveda: TextView
    private lateinit var stav: TextView
    private lateinit var tecka: View
    private lateinit var tvTlacitko: LinearLayout
    private lateinit var segTv: TextView
    private lateinit var segTel: TextView
    private lateinit var tip: TextView
    private lateinit var horniPanel: View
    /** Režimy + stav pod lištou; v režimu „do televize“ se přesouvají do posuvné části [obsahUprav]. */
    private lateinit var spodekPanelu: LinearLayout
    private lateinit var obsahUprav: LinearLayout
    /** Tlačítko ⇄ Xbox / ⇄ PS5 (jen když jsou zapnuté obě konzole). */
    private var prepnoutKonzoli: TextView? = null
    /** Na šířku (jen titulky v telefonu): malá zelená tečka „Titulky aktivní“ v rohu. */
    private lateinit var sirkaZnacka: LinearLayout
    private lateinit var sirkaTecka: View
    /** Telefon je otočený na šířku a titulky se ukazují jen v telefonu → černá obrazovka jen s titulky. */
    private var naSirku = false

    /** Velikosti písma – ťuknutím na text se přepínají. */
    private val VELIKOSTI = floatArrayOf(28f, 36f, 46f)
    private var velikost: Int
        get() = prefs.getInt("telefonPismo", 1).coerceIn(0, VELIKOSTI.size - 1)
        set(v) = prefs.edit().putInt("telefonPismo", v).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Titulky do televize (obrazovka s posuvníky) → jen na výšku.
        // Titulky jen v telefonu → jde otočit na šířku (černá obrazovka jen s titulky).
        // Otočení obrazovku nestaví znovu (configChanges v manifestu) → spojení se nepřeruší.
        nastavOtaceni(Propojeni.Vysilac.cilIp != null)
        Pady.hlidej(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (savedInstanceState == null) TvProfily.lokalne()
        rucneJenTelefon = televize.pouzeTelefon
        Volby.nacti(this)
        OblastTitulku.nacti(this)
        SlangUlice.zapnuto = getSharedPreferences("obraz", MODE_PRIVATE).getBoolean(SlangUlice.KLIC, true)
        RodATykani.zapnuto = getSharedPreferences("obraz", MODE_PRIVATE).getBoolean(RodATykani.KLIC, true)
        GtaCestina.zapnuto = getSharedPreferences("obraz", MODE_PRIVATE).getBoolean(GtaCestina.KLIC, true)
        GtaCestina.nacti(this)
        TelefonPozadi.priZamceni = getSharedPreferences("obraz", MODE_PRIVATE).getBoolean(TelefonPozadi.KLIC_ZAMCENY, false)
        VzhledTitulku.nacti(this)
        PpOcrVolba.obnov(this)
        // televize musí znát polohu rámečku voleb (český seznam ukazuje vedle něj)
        Propojeni.Vysilac.trvaleOblast = Volby.zapnuto && Volby.ukazatNaTv
        Propojeni.Vysilac.upravujiOblast(Volby.oblast, ukazat = false)
        Propojeni.Vysilac.nastavVystupVoleb(Volby.vystupProTv, ukazat = false)
        Propojeni.Vysilac.nastavPismoVoleb(Volby.pismoProcent / 100f)
        postav()
        // spuštěno rovnou na šířku (jen telefon) → hned černá obrazovka s titulky
        prepniSirku(resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE &&
            Propojeni.Vysilac.cilIp == null)
        // spustit spojení s PS5 (bez kreslení přes jiné aplikace)
        RemotePlayService.pozastaveno = false
        TelefonTitulky.odpojeno = false
        // obrazovka jen postavená znovu (savedInstanceState) → spojení s televizí nechat, jak je
        if (savedInstanceState == null) {
            TelefonTitulky.nastav("", 0)
            TelefonTitulky.napoveda = ""
            // televize, která čeká na titulky z telefonu, se najde a připojí sama
            Propojeni.Vysilac.nastavCil(null, "")
        }
        obnovTvTlacitko()
        ui.postDelayed(hledaniTv, 500)
        // převzít PS5 – když je připojená televize, sama se odpojí
        runCatching { startForegroundService(Intent(this, RemotePlayService::class.java).putExtra(RemotePlayService.EXTRA_PREVZIT, true)) }
    }

    override fun onResume() {
        super.onResume()
        ui.removeCallbacks(obnova)
        ui.post(obnova)
    }

    override fun onPause() {
        ui.removeCallbacks(obnova)
        super.onPause()
    }

    // ---------------------------------------------------------------- automatické hledání televize

    /** Uživatel ručně zvolil "jen telefon" → automaticky do televize neposílat. */
    private var rucneJenTelefon = false
    @Volatile private var hledam = false

    /**
     * Dokud se titulky neposílají do televize, každých 8 s se podívat, jestli v síti nečeká
     * televize v režimu "Titulky čte telefon". Jedna → připojit sama. Víc → nabídnout výběr
     * (jednou). U vybrané LG dál sleduj její ID pro případ změny adresy.
     */
    private var nabidnutVyber = true
    private val hledaniTv: Runnable = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            val ip = Propojeni.Vysilac.cilIp
            val lg = TvProfily.aktivniId?.takeIf { TvProfily.maIdLg(it) }
            if (!hledam && (lg != null || (!rucneJenTelefon && ip == null))) {
                hledam = true
                val generace = Propojeni.Vysilac.generace
                Propojeni.hledej(this@TelefonActivity, 2500) { seznam ->
                    ui.post {
                        hledam = false
                        if (isFinishing || isDestroyed || generace != Propojeni.Vysilac.generace) return@post
                        if (lg != null) {
                            if (televize.obnovAdresuLg(lg, ip, seznam)) obnovTvTlacitko()
                            return@post
                        }
                        if (rucneJenTelefon || Propojeni.Vysilac.cilIp != null) return@post
                        val tv = televize.automaticky(seznam)
                        when {
                            tv != null -> pripojTv(tv)
                            seznam.size > 1 && nabidnutVyber -> { nabidnutVyber = false; vyberTelevizi() }
                        }
                    }
                }
            }
            ui.postDelayed(this, 8000)
        }
    }

    private fun pripojTv(tv: Propojeni.Televize, platforma: TvPlatforma? = null) {
        ui.removeCallbacks(konecUprav)
        Propojeni.Vysilac.nastavCil(null, "")
        televize.zapamatuj(tv.id, tv.jmeno, tv.ip, platforma)
        televize.vyber(tv.id)
        Volby.nacti(this)
        OblastTitulku.nacti(this)
        nactiRozvrh()
        Propojeni.Vysilac.nastavRozvrh(rozvrh.copyOf())
        Propojeni.Vysilac.trvaleOblast = Volby.zapnuto && Volby.ukazatNaTv
        Propojeni.Vysilac.upravujiOblast(Volby.oblast, ukazat = false)
        Propojeni.Vysilac.nastavVystupVoleb(Volby.vystupProTv, ukazat = false)
        Propojeni.Vysilac.nastavPismoVoleb(Volby.pismoProcent / 100f)
        Propojeni.Vysilac.nastavCil(tv.ip, tv.jmeno)
        obnovUpravy()
        android.widget.Toast.makeText(this, t("tvPosilam").replace("{tv}", tv.jmeno), android.widget.Toast.LENGTH_LONG).show()
        obnovTvTlacitko()
    }

    /** Původní předávání Android TV ponechává minutový limit; LG potřebuje telefon dál.
     *  Se zapnutým „Běžet i při zamčeném telefonu“ pokračuje každá televize. */
    private fun pokracovatNaLg() = TelefonPozadi.pokracovat(RemotePlayService.aktivni,
        Propojeni.Vysilac.cilIp, TvProfily.aktivniId, TvProfily.aktivniId?.let { televize.najdi(it)?.platforma }, TelefonPozadi.priZamceni)

    private val odlozeno = Runnable {
        // Cíl se mohl změnit i po naplánování tohoto callbacku.
        if (!isFinishing && !pokracovatNaLg()) finish()
    }

    /** PlayCaption je v pozadí (foťák, jiná aplikace…). */
    private var vPozadi = false

    /**
     * Odpojit se jen když je telefon ZAMČENÝ (displej zhasl) – ne když je jen otevřená jiná
     * aplikace (třeba foťák při natáčení videa). Aktivní výstup do LG pokračuje.
     */
    private val displej = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context?, i: Intent?) {
            when (i?.action) {
                Intent.ACTION_SCREEN_OFF -> if (vPozadi && !pokracovatNaLg()) { ui.removeCallbacks(odlozeno); ui.postDelayed(odlozeno, 60_000) }
                Intent.ACTION_SCREEN_ON -> ui.removeCallbacks(odlozeno)
            }
        }
    }
    private var displejHlidam = false

    override fun onStart() {
        super.onStart()
        vPozadi = false
        ui.removeCallbacks(odlozeno)
        if (!displejHlidam) runCatching {
            registerReceiver(displej, android.content.IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON)
            })
            displejHlidam = true
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations && !isFinishing) {
            vPozadi = true
            // displej už nesvítí (telefon zamčený) → za 1 min konec; svítí (jiná aplikace) → čekat na zhasnutí
            val sviti = runCatching { (getSystemService(POWER_SERVICE) as android.os.PowerManager).isInteractive }.getOrDefault(false)
            if (!sviti && !pokracovatNaLg()) ui.postDelayed(odlozeno, 60_000)
        }
        super.onStop()
    }

    /**
     * Zpět (tlačítko / gesto) dřív aplikaci zavřelo a tím i ukončilo spojení s PS5/Xboxem.
     * Teď ji jen schová do pozadí – titulky běží dál. Ukončit jde tlačítkem v aplikaci.
     */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (RemotePlayService.aktivni) moveTaskToBack(true)
        else @Suppress("DEPRECATION") super.onBackPressed()
    }

    /** Otevřené ⚙ Nastavení – po načtení knihovny se znovu otevře s novým počtem. */
    private var otevreneNastaveni: android.app.Dialog? = null
    private val KOD_KNIHOVNA = 4711

    /** Vybraný soubor vlastní knihovny: načíst na pozadí, ohlásit počet, při chybě nechat předchozí. */
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != KOD_KNIHOVNA) return
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        Thread {
            // jedna knihovna (SQLite, VlastniKnihovna.pro): čte po replikách, celou výměnu udělá jednou transakcí
            val zprava = try {
                val data = (contentResolver.openInputStream(uri) ?: throw IllegalArgumentException("Soubor nejde otevřít"))
                    .use { it.readBytes() }
                // zašifrovaná knihovna (.pck) jde otevřít jen v PlayCaption se stejným klíčem jako slovník
                val text = if (SifraSlovniku.jeSifrovany(data)) {
                    val klic = SifraSlovniku.klicSestavy(BuildConfig.SLOVNIK_KLIC)
                        ?: throw SecurityException("bez klíče")
                    SifraSlovniku.desifruj(data, klic) ?: throw SecurityException("špatný klíč")
                } else String(data, Charsets.UTF_8)
                // knihovna otisků (z PC Překladače: bez angličtiny) / starý formát en + cs
                val otisky = OtiskKnihovna.jeOtisky(text)
                if (otisky) OtiskKnihovna.pro(this).nacti(text.reader()) else VlastniKnihovna.pro(this).nacti(text.reader())
                nast.vlastniPreklady = true
                // místo počtu vět jen krátký název souboru („GTA balíček 1“) – ať je vidět, co je nahrané
                val nazev = kratkyNazev(uri)
                ulozNazevKnihovny(nazev)
                "Načteno: $nazev"
            } catch (e: SecurityException) {
                "Šifrovanou knihovnu tahle verze aplikace neumí otevřít. Zůstává předchozí."
            } catch (e: IllegalArgumentException) {
                "Knihovnu nejde načíst (zkontroluj JSON s poli original/czech nebo en/cs). Zůstává předchozí."
            } catch (e: IllegalStateException) {
                "Knihovnu nejde načíst (zkontroluj JSON s poli original/czech nebo en/cs). Zůstává předchozí."
            } catch (e: Throwable) {
                "Knihovnu nejde načíst (${e.javaClass.simpleName}). Zůstává předchozí."
            }
            ui.post {
                android.widget.Toast.makeText(this, zprava, android.widget.Toast.LENGTH_LONG).show()
                otevreneNastaveni?.let { d -> if (d.isShowing) { d.dismiss(); ukazNastaveni() } }
                otevreneNastaveni = null
            }
        }.start()
    }

    /** „GTA balíček 1.pck“ → „GTA balíček 1“ (bez přípony, nejvýš 28 znaků). */
    private fun kratkyNazev(uri: android.net.Uri): String {
        val jmeno = runCatching {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "knihovna"
        val bez = jmeno.substringBeforeLast('.').replace('_', ' ').trim().ifEmpty { "knihovna" }
        return if (bez.length > 28) bez.take(27) + "…" else bez
    }

    private val prefsKnihovny get() = getSharedPreferences("knihovny", MODE_PRIVATE)
    private fun nazvyKnihoven(): List<String> = prefsKnihovny.getString("nazvy", "").orEmpty().split('\n').filter { it.isNotBlank() }
    private fun ulozNazevKnihovny(n: String) {
        val v = (nazvyKnihoven() - n) + n
        prefsKnihovny.edit().putString("nazvy", v.joinToString("\n")).apply()
    }

    override fun onDestroy() {
        ui.removeCallbacks(hledaniTv)
        if (displejHlidam) { runCatching { unregisterReceiver(displej) }; displejHlidam = false }
        if (isFinishing) zastav()
        super.onDestroy()
    }

    private fun zastav() {
        // televizi říct, ať titulek schová, a přestat jí posílat
        Propojeni.Vysilac.zmena("", 0, "")
        Propojeni.Vysilac.nastavCil(null, "")
        TvProfily.lokalne()
        runCatching {
            startService(Intent(this, RemotePlayService::class.java).setAction(RemotePlayService.ACTION_STOP))
        }
    }

    private fun obnovTvTlacitko() {
        RemotePlayService.obnovNapajeni(this)
        if (!::tvTlacitko.isInitialized) return
        // přepínač "Titulky: 📺 Televize | 📱 Telefon" – zeleně to, kde se titulky právě ukazují
        val naTv = Propojeni.Vysilac.cilIp != null
        segTv.background = zaobleni(Color.parseColor(if (naTv) "#14A23C" else "#00000000"))
        segTel.background = zaobleni(Color.parseColor(if (!naTv) "#14A23C" else "#00000000"))
        segTv.alpha = if (naTv) 1f else 0.6f
        segTel.alpha = if (!naTv) 1f else 0.6f
    }

    /** Přepínač: titulky do televize. Poslední televize (nebo jediná v síti) se připojí hned. */
    private fun prepniNaTv() {
        rucneJenTelefon = false
        televize.pouzeTelefon = false
        if (Propojeni.Vysilac.cilIp != null) { spravaTelevize(); return }
        segTv.alpha = 0.85f
        Propojeni.hledej(this, 2500) { seznam ->
            ui.post {
                if (isFinishing || rucneJenTelefon || Propojeni.Vysilac.cilIp != null) return@post
                val tv = televize.automaticky(seznam)
                when {
                    tv != null -> pripojTv(tv)
                    else -> spravaTelevize()
                }
                obnovTvTlacitko()
            }
        }
    }

    /** Přepínač: titulky jen v telefonu (televizi titulek schovat a přestat jí posílat). */
    private fun prepniNaTelefon() {
        rucneJenTelefon = true
        televize.pouzeTelefon = true
        Propojeni.Vysilac.nastavCil(null, "")
        TvProfily.lokalne()
        Volby.nacti(this)
        OblastTitulku.nacti(this)
        nactiRozvrh()
        obnovUpravy()
        obnovTvTlacitko()
    }

    private fun spravaTelevize() {
        rucneJenTelefon = true
        TvVyber(this, { tv, platforma ->
            rucneJenTelefon = false
            pripojTv(tv, platforma)
        }, { prepniNaTelefon() }).ukaz()
    }

    private fun vyberTelevizi() = spravaTelevize()

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    private fun zaobleni(barva: Int) = GradientDrawable().apply {
        setColor(barva)
        cornerRadius = 999f * resources.displayMetrics.density
    }

    // ---------------------------------------------------------------- poloha titulků na televizi

    /** (střed X, spodní hrana Y, šířka, velikost písma) – stejné jako výchozí poloha na televizi. */
    private var rozvrh = floatArrayOf(0.5f, 0.93f, 0.62f, 1f)
    private lateinit var upravy: LinearLayout
    /** Zámeček zeleného boxu (poloha českých titulků na televizi). */
    private var zelenaZamcena: Boolean
        get() = tvPrefs.getBoolean("rozvrhZamek", false)
        set(v) = tvPrefs.edit().putBoolean("rozvrhZamek", v).apply()

    /** Kulaté tlačítko se zámečkem: zamčeno = plné barvou, odemčeno = jen obrys. */
    private fun zamek(barva: Int, zamceno: Boolean, prepni: () -> Unit) = TextView(this).apply {
        text = if (zamceno) "🔒" else "🔓"
        textSize = 20f
        gravity = Gravity.CENTER
        alpha = if (zamceno) 1f else 0.55f
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            if (zamceno) setColor(barva) else { setColor(Color.TRANSPARENT); setStroke(dp(2), barva) }
        }
        setOnClickListener { prepni(); obnovUpravy() }
    }

    private fun nactiRozvrh() {
        rozvrh = floatArrayOf(
            tvPrefs.getFloat("tvX", 0.5f), tvPrefs.getFloat("tvY", 0.93f),
            tvPrefs.getFloat("tvSirka", 0.62f), tvPrefs.getFloat("tvPismo", 1f))
    }

    private fun ulozAPosliRozvrh(ukazat: Boolean = true) {
        tvPrefs.edit().putFloat("tvX", rozvrh[0]).putFloat("tvY", rozvrh[1])
            .putFloat("tvSirka", rozvrh[2]).putFloat("tvPismo", rozvrh[3]).apply()
        Propojeni.Vysilac.nastavRozvrh(rozvrh.copyOf())
        // na televizi ukázat ukázkový titulek, ať je vidět, kam se posunul
        if (ukazat) Propojeni.Vysilac.ukazka(t("tvUkazka"))
    }

    /**
     * Malá "televize" s polohou titulků: tažením prstem se titulky posunou,
     * posuvníky změní šířku a velikost písma. Vše se hned ukáže i na skutečné televizi.
     */
    private fun postavUpravy(): LinearLayout {
        nactiRozvrh()
        val zelena = Color.parseColor("#3CFF6E")
        val obal = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(6), dp(20), dp(10))
            visibility = View.GONE
        }
        obal.addView(TextView(this).apply {
            text = "⚙ " + t("tvNastaveni") + " · " + Propojeni.Vysilac.cilJmeno
            textSize = 16f
            setTextColor(Color.WHITE)
            background = zaobleni(Color.parseColor("#333338"))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { spravaTelevize() }
        })
        obal.addView(LgDevModeView(this) {
            TvProfily.aktivniId?.let { TvProfily(this).najdi(it) }
        })
        obal.addView(TextView(this).apply {
            text = t("tvUpravit")
            textSize = 14f
            setTextColor(Color.parseColor("#AAAAAA"))
            setPadding(0, 0, 0, dp(6))
        })
        val obrazovka = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A1C26"))
                cornerRadius = 10 * resources.displayMetrics.density
                setStroke(dp(2), Color.parseColor("#555A78"))
            }
        }
        val box = TextView(this).apply {
            text = t("tvTitulky")
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply { setColor(zelena); cornerRadius = 6 * resources.displayMetrics.density }
        }
        obrazovka.addView(box, FrameLayout.LayoutParams(10, 10))
        // žlutý šrafovaný rámeček voleb odpovědí (jen když jsou volby zapnuté)
        val ramecek = SrafovanyRamecek(this, t("volbyRamecek")).apply {
            visibility = if (Volby.zapnuto) View.VISIBLE else View.GONE
        }
        obrazovka.addView(ramecek, FrameLayout.LayoutParams(10, 10))
        // modrý šrafovaný rámeček ruční oblasti titulků (jen když je čtení titulků ručně)
        val modry = SrafovanyRamecek(this, t("titOblRamecek"), OblastTitulku.MODRA).apply {
            visibility = if (OblastTitulku.rucne) View.VISIBLE else View.GONE
        }
        obrazovka.addView(modry, FrameLayout.LayoutParams(10, 10))
        // červený šrafovaný rámeček „kam překlad voleb“ (jen volby zapnuté + ruční poloha)
        val cerveny = SrafovanyRamecek(this, t("vystupRamecek"), Volby.CERVENA).apply {
            visibility = if (Volby.zapnuto && Volby.vystupRucne) View.VISIBLE else View.GONE
        }
        obrazovka.addView(cerveny, FrameLayout.LayoutParams(10, 10))
        fun prekresli() {
            val w = obrazovka.width.toFloat()
            val h = obrazovka.height.toFloat()
            if (w <= 0 || h <= 0) return
            val bw = rozvrh[2] * w
            val bh = (h * 0.12f * rozvrh[3]).coerceIn(h * 0.06f, h * 0.35f)
            box.layoutParams = (box.layoutParams as FrameLayout.LayoutParams).apply {
                width = bw.toInt(); height = bh.toInt()
                leftMargin = (rozvrh[0] * w - bw / 2).coerceIn(0f, w - bw).toInt()
                topMargin = (rozvrh[1] * h - bh).coerceIn(0f, h - bh).toInt()
            }
            box.textSize = (9f * rozvrh[3]).coerceIn(7f, 20f)
            val o = Volby.oblast
            ramecek.layoutParams = (ramecek.layoutParams as FrameLayout.LayoutParams).apply {
                width = ((o[2] - o[0]) * w).toInt().coerceAtLeast(10); height = ((o[3] - o[1]) * h).toInt().coerceAtLeast(10)
                leftMargin = (o[0] * w).toInt(); topMargin = (o[1] * h).toInt()
            }
            val m = OblastTitulku.oblast
            modry.layoutParams = (modry.layoutParams as FrameLayout.LayoutParams).apply {
                width = ((m[2] - m[0]) * w).toInt().coerceAtLeast(10); height = ((m[3] - m[1]) * h).toInt().coerceAtLeast(10)
                leftMargin = (m[0] * w).toInt(); topMargin = (m[1] * h).toInt()
            }
            val c = Volby.vystup
            cerveny.layoutParams = (cerveny.layoutParams as FrameLayout.LayoutParams).apply {
                width = ((c[2] - c[0]) * w).toInt().coerceAtLeast(10); height = ((c[3] - c[1]) * h).toInt().coerceAtLeast(10)
                leftMargin = (c[0] * w).toInt(); topMargin = (c[1] * h).toInt()
            }
        }
        // výška = 16:9 podle šířky
        obrazovka.addOnLayoutChangeListener { v, l, _, r, _, ol, _, or_, _ ->
            val w = r - l
            val chci = w * 9 / 16
            if (v.layoutParams.height != chci) { v.layoutParams = v.layoutParams.apply { height = chci }; v.requestLayout() }
            if (w != or_ - ol) v.post { prekresli() } else prekresli()
        }
        var posledniPoslani = 0L
        // táhne se rámeček voleb (prst začal v něm), nebo titulky?
        var tahamVolby = false
        var tahamModry = false
        var tahamCerveny = false
        var zamcenyDotyk = false
        var chytX = 0f; var chytY = 0f
        obrazovka.setOnTouchListener { v, e ->
            // prst v mini televizi posouvá rámečky – stránka (ScrollView) se při tom nesmí hýbat
            if (e.action == android.view.MotionEvent.ACTION_DOWN) v.parent?.requestDisallowInterceptTouchEvent(true)
            val w = v.width.toFloat(); val h = v.height.toFloat()
            if (e.action == android.view.MotionEvent.ACTION_DOWN) ui.removeCallbacks(konecUprav)
            // prst puštěn → rámečky na televizi za chvilku schovat (při tažení je vidět, kam to jde)
            if (e.action == android.view.MotionEvent.ACTION_UP || e.action == android.view.MotionEvent.ACTION_CANCEL)
                ui.postDelayed(konecUprav, 1000)
            if (w > 0 && h > 0 && e.action == android.view.MotionEvent.ACTION_DOWN) {
                val o = Volby.oblast
                val m = OblastTitulku.oblast
                val fx = e.x / w; val fy = e.y / h
                val c = Volby.vystup
                // přednost má modrý rámeček (titulky), pak žlutý (volby), červený (kam překlad), jinak poloha českých titulků
                val vModrem = OblastTitulku.rucne && fx in m[0]..m[2] && fy in m[1]..m[3]
                val vZlutem = !vModrem && Volby.zapnuto && fx in o[0]..o[2] && fy in o[1]..o[3]
                val vCervenem = !vModrem && !vZlutem && Volby.zapnuto && Volby.vystupRucne &&
                    fx in c[0]..c[2] && fy in c[1]..c[3]
                // zamčený rámeček se nehne (a prst v něm nepohne ani ničím jiným); červený patří k zámku voleb
                zamcenyDotyk = (vModrem && OblastTitulku.zamceno) || ((vZlutem || vCervenem) && Volby.zamceno) ||
                    (!vModrem && !vZlutem && !vCervenem && zelenaZamcena)
                tahamModry = vModrem && !OblastTitulku.zamceno
                tahamVolby = vZlutem && !Volby.zamceno
                tahamCerveny = vCervenem && !Volby.zamceno
                when {
                    tahamModry -> { chytX = fx - m[0]; chytY = fy - m[1] }
                    tahamCerveny -> { chytX = fx - c[0]; chytY = fy - c[1] }
                    else -> { chytX = fx - o[0]; chytY = fy - o[1] }
                }
            }
            if (zamcenyDotyk) {
                // nic – rámeček je zamčený
            } else if (w > 0 && h > 0 && tahamModry) {
                val m = OblastTitulku.oblast.copyOf()
                val mw = m[2] - m[0]; val mh = m[3] - m[1]
                m[0] = (e.x / w - chytX).coerceIn(0f, 1f - mw); m[1] = (e.y / h - chytY).coerceIn(0f, 1f - mh)
                m[2] = m[0] + mw; m[3] = m[1] + mh
                OblastTitulku.oblast = m
                prekresli()
                val ted = System.currentTimeMillis()
                if (e.action == android.view.MotionEvent.ACTION_UP || ted - posledniPoslani > 150) {
                    posledniPoslani = ted
                    ulozAPosliOblastTitulku()
                }
            } else if (w > 0 && h > 0 && tahamCerveny) {
                val c = Volby.vystup.copyOf()
                val cw = c[2] - c[0]; val ch = c[3] - c[1]
                c[0] = (e.x / w - chytX).coerceIn(0f, 1f - cw); c[1] = (e.y / h - chytY).coerceIn(0f, 1f - ch)
                c[2] = c[0] + cw; c[3] = c[1] + ch
                Volby.vystup = c
                prekresli()
                val ted = System.currentTimeMillis()
                if (e.action == android.view.MotionEvent.ACTION_UP || ted - posledniPoslani > 150) {
                    posledniPoslani = ted
                    ulozAPosliVystup()
                }
            } else if (w > 0 && h > 0 && tahamVolby) {
                val o = Volby.oblast.copyOf()
                val ow = o[2] - o[0]; val oh = o[3] - o[1]
                o[0] = (e.x / w - chytX).coerceIn(0f, 1f - ow); o[1] = (e.y / h - chytY).coerceIn(0f, 1f - oh)
                o[2] = o[0] + ow; o[3] = o[1] + oh
                Volby.oblast = o
                prekresli()
                val ted = System.currentTimeMillis()
                if (e.action == android.view.MotionEvent.ACTION_UP || ted - posledniPoslani > 150) {
                    posledniPoslani = ted
                    ulozAPosliVolby()
                }
            } else if (w > 0 && h > 0) {
                rozvrh[0] = (e.x / w).coerceIn(0f, 1f)
                // prst je uprostřed boxu → spodní hrana o půl boxu níž
                val pulBoxu = (0.06f * rozvrh[3]).coerceIn(0.03f, 0.17f)
                rozvrh[1] = (e.y / h + pulBoxu).coerceIn(0.1f, 1f)
                prekresli()
                val ted = System.currentTimeMillis()
                if (e.action == android.view.MotionEvent.ACTION_UP || ted - posledniPoslani > 150) {
                    posledniPoslani = ted
                    ulozAPosliRozvrh()
                }
            }
            true
        }
        obal.addView(obrazovka, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)))

        fun posuvnik(popis: String, od: Int, doo: Int, hodnota: () -> Int, nastav: (Int) -> Unit, posli: () -> Unit = { ulozAPosliRozvrh() }) {
            val radek = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val stitek = TextView(this).apply { textSize = 14f; setTextColor(Color.WHITE) }
            fun popisek() { stitek.text = "$popis ${hodnota()} %" }
            popisek()
            radek.addView(stitek, LinearLayout.LayoutParams(dp(130), ViewGroup.LayoutParams.WRAP_CONTENT))
            radek.addView(android.widget.SeekBar(this).apply {
                max = doo - od
                progress = hodnota() - od
                setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: android.widget.SeekBar, p: Int, odUzivatele: Boolean) {
                        if (!odUzivatele) return
                        nastav(p + od); popisek(); prekresli()
                        // posílat do televize už během posouvání (max ~6× za sekundu), ať je změna hned vidět
                        val ted = System.currentTimeMillis()
                        if (ted - posledniPoslani > 150) { posledniPoslani = ted; posli() }
                    }
                    override fun onStartTrackingTouch(sb: android.widget.SeekBar) { ui.removeCallbacks(konecUprav) }
                    override fun onStopTrackingTouch(sb: android.widget.SeekBar) { posli(); ui.postDelayed(konecUprav, 1000) }
                })
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            obal.addView(radek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        }
        // šedá nápověda pod tlačítkem (mění se podle stavu)
        fun sedaNapoveda(text: String) = obal.addView(TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(Color.parseColor("#AAAAAA"))
            setPadding(dp(4), dp(6), 0, 0)
        })

        // ---- poloha českých titulků (zelený box) + zámeček
        val radekZeleny = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        radekZeleny.addView(TextView(this).apply {
            text = t("zelenaPoloha")
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            background = GradientDrawable().apply { cornerRadius = 999f; setColor(zelena) }
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        radekZeleny.addView(zamek(zelena, zelenaZamcena) { zelenaZamcena = !zelenaZamcena },
            LinearLayout.LayoutParams(dp(46), dp(46)).apply { leftMargin = dp(10) })
        obal.addView(radekZeleny, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        sedaNapoveda(if (zelenaZamcena) t("zelenaNapZamceno") else t("zelenaNap"))
        if (!zelenaZamcena) {
            posuvnik(t("tvSirka"), 20, 100, { (rozvrh[2] * 100).toInt() }, { rozvrh[2] = it / 100f })
            posuvnik(t("tvPismo"), 50, 250, { (rozvrh[3] * 100).toInt() }, { rozvrh[3] = it / 100f })
        }

        // ---- čtení titulků: automaticky / ručně (modrý rámeček) + zámeček vedle
        val radekModry = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        radekModry.addView(TextView(this).apply {
            text = if (OblastTitulku.rucne) t("titOblZap") else t("titOblVyp")
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(if (OblastTitulku.rucne) Color.BLACK else OblastTitulku.MODRA)
            background = GradientDrawable().apply {
                cornerRadius = 999f
                if (OblastTitulku.rucne) setColor(OblastTitulku.MODRA) else { setColor(Color.TRANSPARENT); setStroke(dp(2), OblastTitulku.MODRA) }
            }
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener {
                OblastTitulku.rucne = !OblastTitulku.rucne
                OblastTitulku.uloz(this@TelefonActivity)
                if (OblastTitulku.rucne) { ulozAPosliOblastTitulku(); ui.removeCallbacks(konecUprav); ui.postDelayed(konecUprav, 3000) }
                else Propojeni.Vysilac.oblastTitulku(OblastTitulku.oblast, ukazat = false)
                obnovUpravy()
            }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (OblastTitulku.rucne) {
            // zámeček: zamčeno = svítí modře, rámeček nejde posunout
            radekModry.addView(zamek(OblastTitulku.MODRA, OblastTitulku.zamceno) {
                OblastTitulku.zamceno = !OblastTitulku.zamceno
                OblastTitulku.uloz(this@TelefonActivity)
            }, LinearLayout.LayoutParams(dp(46), dp(46)).apply { leftMargin = dp(10) })
        }
        obal.addView(radekModry, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })
        sedaNapoveda(when {
            !OblastTitulku.rucne -> t("titOblNapAuto")
            OblastTitulku.zamceno -> t("titOblNapZamceno")
            else -> t("titOblNavod")
        })
        if (OblastTitulku.rucne && !OblastTitulku.zamceno) {
            fun zmenModry(sirka: Float?, vyska: Float?) {
                val o = OblastTitulku.oblast.copyOf()
                if (sirka != null) {
                    val cx = (o[0] + o[2]) / 2
                    o[0] = (cx - sirka / 2).coerceIn(0f, 1f - sirka); o[2] = o[0] + sirka
                }
                if (vyska != null) {
                    val cy = (o[1] + o[3]) / 2
                    o[1] = (cy - vyska / 2).coerceIn(0f, 1f - vyska); o[3] = o[1] + vyska
                }
                OblastTitulku.oblast = o
            }
            posuvnik(t("titOblSirka"), 20, 100, { ((OblastTitulku.oblast[2] - OblastTitulku.oblast[0]) * 100).toInt() },
                { zmenModry(it / 100f, null) }, { ulozAPosliOblastTitulku() })
            posuvnik(t("titOblVyska"), 5, 60, { ((OblastTitulku.oblast[3] - OblastTitulku.oblast[1]) * 100).toInt() },
                { zmenModry(null, it / 100f) }, { ulozAPosliOblastTitulku() })
        }

        // ---- volby odpovědí: vypínač + zámeček + velikost žlutého rámečku
        val radekZluty = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        radekZluty.addView(TextView(this).apply {
            text = if (Volby.zapnuto) t("volbyZap") else t("volbyVyp")
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(if (Volby.zapnuto) Color.BLACK else Volby.ZLUTA)
            background = GradientDrawable().apply {
                cornerRadius = 999f
                if (Volby.zapnuto) setColor(Volby.ZLUTA) else { setColor(Color.TRANSPARENT); setStroke(dp(2), Volby.ZLUTA) }
            }
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener {
                Volby.zapnuto = !Volby.zapnuto
                Volby.uloz(this@TelefonActivity)
                Propojeni.Vysilac.trvaleOblast = Volby.zapnuto && Volby.ukazatNaTv
                if (Volby.zapnuto) { ulozAPosliVolby(); ui.removeCallbacks(konecUprav); ui.postDelayed(konecUprav, 3000) }
                else {
                    Propojeni.Vysilac.upravujiOblast(Volby.oblast, ukazat = false)
                    Propojeni.Vysilac.nastavVolby(emptyList(), -1)
                }
                obnovUpravy()
            }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (Volby.zapnuto) radekZluty.addView(zamek(Volby.ZLUTA, Volby.zamceno) {
            Volby.zamceno = !Volby.zamceno
            Volby.uloz(this@TelefonActivity)
        }, LinearLayout.LayoutParams(dp(46), dp(46)).apply { leftMargin = dp(10) })
        obal.addView(radekZluty, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })
        sedaNapoveda(when {
            !Volby.zapnuto -> t("volbyNapVyp")
            Volby.zamceno -> t("volbyNapZamceno")
            else -> t("volbyNavod")
        })
        // režim žlutého rámečku: Volby (seznam odpovědí) / Text (dopis, SMS, popis úkolu jako celek)
        if (Volby.zapnuto) {
            val radekRezim = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                background = GradientDrawable().apply { cornerRadius = 999f; setColor(Color.parseColor("#333338")) }
                setPadding(dp(2), dp(2), dp(2), dp(2))
            }
            fun rezim(popis: String, text: Boolean) = TextView(this).apply {
                this.text = popis
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                val zvoleno = Volby.rezimText == text
                setTextColor(if (zvoleno) Color.BLACK else Color.WHITE)
                alpha = if (zvoleno) 1f else 0.6f
                background = GradientDrawable().apply { cornerRadius = 999f; setColor(if (zvoleno) Volby.ZLUTA else Color.TRANSPARENT) }
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener {
                    if (Volby.rezimText != text) {
                        Volby.rezimText = text
                        Volby.uloz(this@TelefonActivity)
                        Propojeni.Vysilac.nastavVolby(emptyList(), -1)
                        obnovUpravy()
                    }
                }
            }
            radekRezim.addView(rezim(t("rezimVolby"), false), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            radekRezim.addView(rezim(t("rezimText"), true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            obal.addView(radekRezim, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
            sedaNapoveda(if (Volby.rezimText) t("rezimTextNap") else t("rezimVolbyNap"))
        }
        if (Volby.zapnuto && !Volby.zamceno) {
            // ukazovat rámeček na televizi pořád (jen když chci vidět, kde je), jinak jen při posouvání
            obal.addView(TextView(this).apply {
                text = if (Volby.ukazatNaTv) t("volbyUkazatZap") else t("volbyUkazatVyp")
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(if (Volby.ukazatNaTv) Color.BLACK else Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = 999f
                    if (Volby.ukazatNaTv) setColor(Volby.ZLUTA) else { setColor(Color.TRANSPARENT); setStroke(dp(1), Color.parseColor("#888888")) }
                }
                setPadding(dp(14), dp(8), dp(14), dp(8))
                setOnClickListener {
                    Volby.ukazatNaTv = !Volby.ukazatNaTv
                    Volby.uloz(this@TelefonActivity)
                    Propojeni.Vysilac.nastavTrvaleOblast(Volby.ukazatNaTv)
                    obnovUpravy()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
            // šířka / výška rámečku – mění se kolem středu
            fun zmenRamecek(sirka: Float?, vyska: Float?) {
                val o = Volby.oblast.copyOf()
                if (sirka != null) {
                    val cx = (o[0] + o[2]) / 2
                    o[0] = (cx - sirka / 2).coerceIn(0f, 1f - sirka); o[2] = o[0] + sirka
                }
                if (vyska != null) {
                    val cy = (o[1] + o[3]) / 2
                    o[1] = (cy - vyska / 2).coerceIn(0f, 1f - vyska); o[3] = o[1] + vyska
                }
                Volby.oblast = o
            }
            posuvnik(t("volbySirka"), 10, 100, { ((Volby.oblast[2] - Volby.oblast[0]) * 100).toInt() },
                { zmenRamecek(it / 100f, null) }, { ulozAPosliVolby() })
            posuvnik(t("volbyVyska"), 10, 100, { ((Volby.oblast[3] - Volby.oblast[1]) * 100).toInt() },
                { zmenRamecek(null, it / 100f) }, { ulozAPosliVolby() })
        }

        // ---- velikost písma překladu voleb na televizi (ať není moc velké proti originálu)
        if (Volby.zapnuto) posuvnik(t("volbyPismo"), 40, 150, { Volby.pismoProcent }, { Volby.pismoProcent = it }, {
            Volby.uloz(this@TelefonActivity)
            Propojeni.Vysilac.nastavPismoVoleb(Volby.pismoProcent / 100f)
        })

        // ---- kam překlad voleb: automaticky (vedle žlutého) / ručně (červený rámeček) + jeho šířka
        if (Volby.zapnuto) {
            obal.addView(TextView(this).apply {
                text = if (Volby.vystupRucne) t("vystupRucne") else t("vystupAuto")
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(if (Volby.vystupRucne) Color.BLACK else Volby.CERVENA)
                background = GradientDrawable().apply {
                    cornerRadius = 999f
                    if (Volby.vystupRucne) setColor(Volby.CERVENA) else { setColor(Color.TRANSPARENT); setStroke(dp(2), Volby.CERVENA) }
                }
                setPadding(dp(16), dp(10), dp(16), dp(10))
                setOnClickListener {
                    Volby.vystupRucne = !Volby.vystupRucne
                    if (Volby.vystupRucne) { ulozAPosliVystup(); ui.removeCallbacks(konecUprav); ui.postDelayed(konecUprav, 3000) }
                    else { Volby.uloz(this@TelefonActivity); Propojeni.Vysilac.nastavVystupVoleb(null, ukazat = false) }
                    obnovUpravy()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })
            sedaNapoveda(if (Volby.vystupRucne) t("vystupNap") else t("vystupNapAuto"))
        }
        if (Volby.zapnuto && Volby.vystupRucne) {
            if (!Volby.zamceno) {
                posuvnik(t("vystupSirka"), 15, 90, { ((Volby.vystup[2] - Volby.vystup[0]) * 100).toInt() }, { sirka ->
                    val c = Volby.vystup.copyOf()
                    val s = sirka / 100f
                    c[0] = c[0].coerceIn(0f, 1f - s); c[2] = c[0] + s
                    Volby.vystup = c
                }, { ulozAPosliVystup() })
            }
        }

        obal.addView(TextView(this).apply {
            text = t("tvVychozi")
            textSize = 13f
            setTextColor(Color.parseColor("#888888"))
            setPadding(0, dp(8), 0, 0)
            setOnClickListener {
                rozvrh = floatArrayOf(0.5f, 0.93f, 0.62f, 1f)
                ulozAPosliRozvrh(); obnovUpravy()
            }
        })
        return obal
    }

    /** Prst puštěn → zelený i žlutý rámeček na televizi schovat (pokud žlutý nemá svítit pořád). */
    private val konecUprav = Runnable {
        Propojeni.Vysilac.konecUkazky()
        Propojeni.Vysilac.konecOblasti()
        Propojeni.Vysilac.oblastTitulku(OblastTitulku.oblast, ukazat = false)
    }

    /** Uložit modrý rámeček (oblast titulků) a ukázat ho na televizi (do puštění prstu). */
    private fun ulozAPosliOblastTitulku() {
        OblastTitulku.uloz(this)
        Propojeni.Vysilac.oblastTitulku(OblastTitulku.oblast, ukazat = true)
    }

    /** Uložit rámeček voleb a ukázat ho na televizi (žlutý šrafovaný, do puštění prstu). */
    private fun ulozAPosliVolby() {
        Volby.uloz(this)
        Propojeni.Vysilac.upravujiOblast(Volby.oblast)
    }

    /** Uložit červený rámeček (kam překlad) a ukázat ho na televizi (do puštění prstu). */
    private fun ulozAPosliVystup() {
        Volby.uloz(this)
        Propojeni.Vysilac.nastavVystupVoleb(Volby.vystupProTv)
    }

    /** Nastavení obrazu a čtení (sdílené s RemotePlayService přes soubor "obraz"). */
    private val prefsObraz get() = getSharedPreferences("obraz", MODE_PRIVATE)

    /** ⚙ Nastavení přes celou obrazovku: čtení titulků, snímání, slovník slangu, volby a text. */
    private fun ukazNastaveni() {
        val dlg = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val seda = Color.parseColor("#9A9AA6")
        val obsah = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#111114"))
            setPadding(0, 0, 0, dp(24))
        }
        obsah.addView(TextView(this).apply {
            text = "‹  ⚙ Nastavení"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(18), dp(18), dp(18), dp(8))
            contentDescription = "Zpět"
            setOnClickListener { dlg.dismiss() }
        })
        fun sekce(nazev: String) = obsah.addView(TextView(this).apply {
            text = nazev.uppercase()
            textSize = 12f
            letterSpacing = 0.08f
            setTextColor(seda)
            setPadding(dp(18), dp(16), dp(18), dp(4))
        })
        /** Řádek: nadpis + popis vlevo, vpravo vlastní prvek (přepínač, hodnota…). Vrací popis (dá se měnit). */
        fun radek(nadpis: String, popis: String, vpravo: View?, klik: (() -> Unit)? = null): TextView {
            val popisTv = TextView(this).apply { text = popis; textSize = 13f; setTextColor(seda) }
            obsah.addView(View(this).apply { setBackgroundColor(Color.parseColor("#222228")) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1))
            obsah.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(18), dp(12), dp(18), dp(12))
                addView(LinearLayout(this@TelefonActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(this@TelefonActivity).apply {
                        text = nadpis; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
                    })
                    addView(popisTv)
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                if (vpravo != null) addView(vpravo, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(10) })
                if (klik != null) setOnClickListener { klik() }
            })
            return popisTv
        }
        /** Přepínač s nápisem: zelené „● Zapnuto“ / šedé „○ Vypnuto“, ať je hned vidět stav. */
        fun prepinac(zapnuto: Boolean, zmena: (Boolean) -> Unit) = android.widget.Switch(this).apply {
            val zelena = Color.parseColor("#3CFF6E")
            val seda = Color.parseColor("#7A7A86")
            fun popis(ano: Boolean) {
                text = if (ano) "● Zapnuto  " else "○ Vypnuto  "
                setTextColor(if (ano) zelena else seda)
            }
            isChecked = zapnuto
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            popis(zapnuto)
            thumbTintList = android.content.res.ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.WHITE, Color.parseColor("#B0B0BA")))
            trackTintList = android.content.res.ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.parseColor("#22C55E"), Color.parseColor("#3A3A44")))
            setOnCheckedChangeListener { _, ano -> popis(ano); zmena(ano) }
        }

        // ---- Čtení titulků
        sekce("Čtení titulků")
        val zelenaZ = Color.parseColor("#3CFF6E")
        val cervenaZ = Color.parseColor("#FF4D4D")
        /** Kulaté tlačítko vpravo: malé „ZVOLIT“ nad aktuální volbou (zelené Vyvážené / červený Výkon). */
        fun pilulka(text: String, barva: Int, textBarva: Int, nadpis: String?) = TextView(this).apply {
            val sb = android.text.SpannableStringBuilder()
            if (nadpis != null) {
                sb.append(nadpis)
                sb.setSpan(android.text.style.RelativeSizeSpan(0.7f), 0, sb.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.append("\n")
            }
            sb.append(text)
            this.text = sb
            textSize = 14f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(textBarva)
            background = GradientDrawable().apply { setColor(barva); cornerRadius = 999f }
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }
        val rezimCteni = prefsObraz.getString(RemotePlayService.KLIC_REZIM_CTENI, "vyvazene")
        val vykon = rezimCteni == "vykonne"
        val tlacitkoCteni = if (vykon) pilulka("⚡ Výkon ▾", cervenaZ, Color.WHITE, "ZVOLIT")
            else pilulka("Vyvážené ▾", zelenaZ, Color.BLACK, "ZVOLIT")
        // po změně Nastavení znovu otevřít (Výkon přidá/ubere řádek Typ čtečky)
        fun znovu() { dlg.dismiss(); ukazNastaveni() }
        val popisCteni = radek("Čtení titulků", "Nastavení typu čtečky", tlacitkoCteni) { vyberCteni { znovu() } }
        // dioda pod popisem: zelená = Výkon jde zapnout / čtečka běží, oranžová = načítá, červená = nejede
        val oranzovaZ = Color.parseColor("#FFB020")
        fun barevne(zaklad: String, dioda: String, barva: Int): CharSequence {
            val sb = android.text.SpannableStringBuilder(zaklad)
            val od = sb.length
            sb.append(dioda)
            sb.setSpan(android.text.style.ForegroundColorSpan(barva), od, sb.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(android.text.style.StyleSpan(Typeface.BOLD), od, sb.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            return sb
        }
        if (!vykon) popisCteni.text = barevne("Nastavení typu čtečky\n", "●  ⚡ Režim výkonu dostupný", zelenaZ)
        if (vykon) {
            val popisTypu = radek("⚡ Čtečka", "PP-OCRv6 Small (nejpřesnější)",
                pilulka("Small", cervenaZ, Color.WHITE, null))
            // živý stav čtečky (načítání trvá chvíli): obnovuje se, dokud je Nastavení otevřené
            val stavCtecky = object : Runnable {
                override fun run() {
                    if (!dlg.isShowing) return
                    val stav = PpOcrVolba.stav
                    val (barva, dioda) = when {
                        PpOcrVolba.aktivni != null -> zelenaZ to "●  ⚡ Režim výkonu aktivní – čtečka běží"
                        stav.contains("načítám") || stav.isBlank() -> oranzovaZ to "◌  ⚡ Načítám čtečku…"
                        else -> cervenaZ to "●  Čtečka nejede – čte ML Kit"
                    }
                    popisCteni.text = barevne("Nastavení typu čtečky\n", dioda, barva)
                    popisTypu.text = barevne("", stav.ifBlank { "čtečka: načítám…" }, barva)
                    ui.postDelayed(this, 500)
                }
            }
            stavCtecky.run()
        }
        radek("Vyšší snímání obrazu (1080p)", "Ostřejší malé písmo. Platí od dalšího připojení k PS5.",
            prepinac(prefsObraz.getBoolean(RemotePlayService.KLIC_1080P, false)) { ano ->
                prefsObraz.edit().putBoolean(RemotePlayService.KLIC_1080P, ano).apply()
                android.widget.Toast.makeText(this, "Platí od příštího připojení k PS5 (Zastavit a znovu spustit).",
                    android.widget.Toast.LENGTH_LONG).show()
            })

        // ---- Překlad
        sekce("Překlad")
        radek("Slovník slangu", "Hovorové a pouliční výrazy srozumitelně pro překladač",
            prepinac(SlangUlice.zapnuto) { ano ->
                SlangUlice.zapnuto = ano
                prefsObraz.edit().putBoolean(SlangUlice.KLIC, ano).apply()
            })
        radek("Rychlý náhled", "📶 Doporučeno pro slabší připojení.",
            prepinac(prefsObraz.getBoolean(RemotePlayService.KLIC_NAHLED, false)) { ano ->
                prefsObraz.edit().putBoolean(RemotePlayService.KLIC_NAHLED, ano).apply()
            })
        radek("GTA Fans Čeština", "Knihovna slangu, frází a hlášek GTA (${GtaCestina.pocet} pravidel)",
            prepinac(GtaCestina.zapnuto) { ano ->
                GtaCestina.zapnuto = ano
                prefsObraz.edit().putBoolean(GtaCestina.KLIC, ano).apply()
            })
        // vlastní knihovna překladů: soubor uživatele (JSON: original + czech), jen v telefonu
        val pocetVlastni = runCatching { VlastniKnihovna.pro(this).pocet() }.getOrDefault(0)
        val pocetOtisku = runCatching { OtiskKnihovna.pro(this).pocet() }.getOrDefault(0)
        val pocetKnihovny = pocetVlastni + pocetOtisku
        val nazvy = nazvyKnihoven()
        radek("Vlastní knihovna překladů",
            if (pocetKnihovny > 0) (if (nazvy.isNotEmpty()) "Nahráno: " + nazvy.joinToString(" · ") + "." else "Nahráno.") +
                " Známé věty se ukážou rovnou z knihovny."
            else "Žádná. Načti vlastní soubor s překlady (JSON: original + czech, nebo en + cs).",
            prepinac(nast.vlastniPreklady) { ano -> nast.vlastniPreklady = ano })
        obsah.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(18), 0, dp(18), dp(10))
            fun tlacitko(text: String, akce: () -> Unit) = TextView(this@TelefonActivity).apply {
                this.text = text; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
                gravity = Gravity.CENTER; setPadding(dp(12), dp(9), dp(12), dp(9))
                background = GradientDrawable().apply { setColor(Color.parseColor("#303038")); cornerRadius = dp(10).toFloat() }
                setOnClickListener { akce() }
            }
            addView(tlacitko("📂 Načíst soubor") {
                otevreneNastaveni = dlg
                runCatching {
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
                    }, KOD_KNIHOVNA)
                }.onFailure { android.widget.Toast.makeText(this@TelefonActivity, "Výběr souboru nejde otevřít.", android.widget.Toast.LENGTH_LONG).show() }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (pocetKnihovny > 0) addView(tlacitko("🗑 Smazat") {
                runCatching { VlastniKnihovna.pro(this@TelefonActivity).smaz() }
                runCatching { OtiskKnihovna.pro(this@TelefonActivity).smaz() }
                prefsKnihovny.edit().remove("nazvy").apply()
                nast.vlastniPreklady = false
                android.widget.Toast.makeText(this@TelefonActivity, "Vlastní knihovna smazána.", android.widget.Toast.LENGTH_SHORT).show()
                znovu()
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(8) })
        })
        // Příběhový režim: volba překladače (Google / DeepL / offline) a kontext GTA z předchozích replik
        obsah.addView(TextView(this).apply {
            text = "Překladač v Příběhovém režimu: ${nast.motorPribehu.nazev}"
            textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(dp(12), dp(9), dp(12), dp(9))
            background = GradientDrawable().apply { setColor(Color.parseColor("#303038")); cornerRadius = dp(10).toFloat() }
            setOnClickListener { PrekladPribehuDialog(this@TelefonActivity, nast) { text = "Překladač v Příběhovém režimu: ${nast.motorPribehu.nazev}" }.ukaz() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(18); rightMargin = dp(18); bottomMargin = dp(10)
        })
        if (nast.jazykNeboCs == "cs") radek("GTA · kontext dialogů", "Víceznačné repliky („We're good“, „I'm on the clock“) podle předchozích replik – ve Standardním i Příběhovém režimu.",
            prepinac(nast.gtaProfilPribehu) { ano -> nast.gtaProfilPribehu = ano })
        radek("Tykání a rod postav", "Postavy si tykají; Lucia mluví v ženském rodě, Jason v mužském (podle jména před titulkem).",
            prepinac(RodATykani.zapnuto) { ano ->
                RodATykani.zapnuto = ano
                prefsObraz.edit().putBoolean(RodATykani.KLIC, ano).apply()
            })

        // ---- Vzhled titulků na televizi
        sekce("Vzhled titulků")
        fun popisVelikosti() = "${VzhledTitulku.pismoProcent} % – jen písmo, rámeček zůstává podle hlavní obrazovky"
        val popisVelikostiTv = radek("Velikost textu titulků", popisVelikosti(), null)
        obsah.addView(android.widget.SeekBar(this).apply {
            max = (VzhledTitulku.MAX_PISMO - VzhledTitulku.MIN_PISMO) / 5
            progress = (VzhledTitulku.pismoProcent - VzhledTitulku.MIN_PISMO) / 5
            setPadding(dp(24), dp(4), dp(24), dp(8))
            contentDescription = "Velikost textu titulků v procentech"
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: android.widget.SeekBar, p: Int, odUzivatele: Boolean) {
                    if (!odUzivatele) return
                    VzhledTitulku.pismoProcent = VzhledTitulku.MIN_PISMO + p * 5
                    popisVelikostiTv.text = popisVelikosti()
                }
                override fun onStartTrackingTouch(sb: android.widget.SeekBar) {}
                override fun onStopTrackingTouch(sb: android.widget.SeekBar) {
                    VzhledTitulku.uloz(this@TelefonActivity)
                    Propojeni.Vysilac.nastavVzhled()
                }
            })
        })
        // pozadí titulků: výběr s náhledem (1 bez pozadí / 2 střední / 3 plné jako dřív)
        val hodnotaPozadi = TextView(this).apply {
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.parseColor("#3CFF6E"))
            text = when (VzhledTitulku.pozadi) { 1 -> "Bez pozadí ›"; 2 -> "Střední ›"; else -> "Plné ›" }
        }
        radek("Pozadí titulků", "Jak vypadá podklad pod českými titulky na televizi", hodnotaPozadi) {
            vyberPozadi { znovu() }
        }
        radek("Přizpůsobit pozadí textu", "Když se delší text nevejde, pozadí se zvětší a ukáže ho celý.",
            prepinac(VzhledTitulku.prizpusobit) { ano ->
                VzhledTitulku.prizpusobit = ano
                VzhledTitulku.uloz(this@TelefonActivity)
                Propojeni.Vysilac.nastavVzhled()
            })

        // ---- Telefon
        sekce("Telefon")
        radek("Běžet i při zamčeném telefonu",
            "Titulky jdou do televize dál i se zhasnutým displejem. Víc baterie – nastav u PlayCaption Baterie → Bez omezení.",
            prepinac(TelefonPozadi.priZamceni) { ano ->
                TelefonPozadi.priZamceni = ano
                prefsObraz.edit().putBoolean(TelefonPozadi.KLIC_ZAMCENY, ano).apply()
                RemotePlayService.obnovNapajeni(this)
                if (ano) android.widget.Toast.makeText(this,
                    "Funguje, když se titulky posílají do televize. Na telefonech Xiaomi/POCO nastav Baterie → Bez omezení.",
                    android.widget.Toast.LENGTH_LONG).show()
            })

        dlg.setContentView(android.widget.ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#111114"))
            addView(obsah)
        })
        dlg.setOnDismissListener { obnovUpravy() }
        dlg.show()
    }

    /** Položka výběru v dialogu (klíč null = zatím nejde vybrat). */
    private class VolbaDialogu(val klic: String?, val nazev: String, val popis: String,
                               val stitek: String? = null, val stitekBarva: Int = 0)

    /**
     * Výběr jedné možnosti (Čtení titulků, Typ čtečky, Pozadí titulků): ťuk jen označí,
     * [nahled] ukáže pod volbami, jak to bude vypadat, a „Uložit nastavení“ volbu použije
     * a vrátí do ⚙ Nastavení.
     */
    private fun dialogVyberu(nadpis: String, aktualni: String?, volby: List<VolbaDialogu>, poznamka: String,
                             nahled: ((String, FrameLayout) -> Unit)? = null, ulozit: (String) -> Unit) {
        val dlg = android.app.Dialog(this)
        val zelena = Color.parseColor("#3CFF6E")
        val oranzova = Color.parseColor("#FF9F1C")
        var vybrany = aktualni
        val obal = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(12))
            background = GradientDrawable().apply { setColor(Color.parseColor("#17171D")); cornerRadius = dp(18).toFloat() }
        }
        obal.addView(TextView(this).apply {
            text = nadpis; textSize = 21f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            setPadding(dp(2), 0, 0, dp(6))
        })
        val polozky = mutableListOf<Triple<VolbaDialogu, LinearLayout, TextView>>()
        val nahledPlocha = FrameLayout(this)
        fun prekresli() {
            for ((v, karta, nazev) in polozky) {
                val oznacena = v.klic == vybrany
                (karta.background as GradientDrawable).setStroke(dp(2), if (oznacena) zelena else Color.TRANSPARENT)
                nazev.text = (if (oznacena) "● " else "○ ") + v.nazev
                nazev.setTextColor(if (oznacena) zelena else Color.WHITE)
            }
            nahledPlocha.removeAllViews()
            vybrany?.let { k -> nahled?.invoke(k, nahledPlocha) }
        }
        for (v in volby) {
            val dostupne = v.klic != null
            val nazev = TextView(this).apply { textSize = 17f; typeface = Typeface.DEFAULT_BOLD }
            val karta = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                alpha = if (dostupne) 1f else 0.4f
                background = GradientDrawable().apply { setColor(Color.parseColor("#1F1F26")); cornerRadius = dp(14).toFloat() }
                addView(LinearLayout(this@TelefonActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(nazev)
                    if (v.stitek != null) addView(TextView(this@TelefonActivity).apply {
                        text = v.stitek; textSize = 11f; typeface = Typeface.DEFAULT_BOLD
                        setTextColor(if (v.stitekBarva == oranzova || v.stitekBarva == zelena) Color.BLACK else Color.parseColor("#DDDDDD"))
                        background = GradientDrawable().apply { setColor(v.stitekBarva); cornerRadius = 999f }
                        setPadding(dp(8), dp(2), dp(8), dp(2))
                    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                        .apply { leftMargin = dp(8) })
                })
                addView(TextView(this@TelefonActivity).apply {
                    text = v.popis; textSize = 13.5f; setTextColor(Color.parseColor("#B6B6C2")); setPadding(0, dp(4), 0, 0)
                })
                if (dostupne) setOnClickListener { vybrany = v.klic; prekresli() }
            }
            polozky += Triple(v, karta, nazev)
            obal.addView(karta, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(10) })
        }
        if (nahled != null) obal.addView(nahledPlocha, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120))
            .apply { topMargin = dp(12) })
        obal.addView(TextView(this).apply {
            text = "Uložit nastavení"; textSize = 16f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setTextColor(Color.BLACK)
            background = GradientDrawable().apply { setColor(zelena); cornerRadius = dp(12).toFloat() }
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener {
                dlg.dismiss()
                vybrany?.let { if (it != aktualni) ulozit(it) }
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(14) })
        obal.addView(TextView(this).apply {
            text = poznamka; textSize = 12f; setTextColor(Color.parseColor("#9A9AA6"))
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0)
        })
        prekresli()
        dlg.setContentView(android.widget.ScrollView(this).apply { addView(obal) })
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dlg.show()
    }

    /** Pozadí titulků na televizi s malým náhledem (herní obraz + ukázkový titulek). */
    private fun vyberPozadi(hotovo: () -> Unit) {
        dialogVyberu("Pozadí titulků", VzhledTitulku.pozadi.toString(), listOf(
            VolbaDialogu("1", "Bez pozadí", "Jen písmo se stínem, hra je vidět celá."),
            VolbaDialogu("2", "Střední", "Poloprůhledný podklad – čitelné i na světlé scéně."),
            VolbaDialogu("3", "Plné", "Černý podklad jako dosud, nejlépe čitelné.")
        ), "Náhled je jen ilustrační", nahled = { klic, plocha ->
            plocha.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(
                Color.parseColor("#7FB6E6"), Color.parseColor("#CFE3F0"), Color.parseColor("#E9D7B0"), Color.parseColor("#C9A874")
            )).apply { cornerRadius = dp(10).toFloat() }
            plocha.addView(TextView(this).apply {
                text = "Pozadí titulků"
                textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); gravity = Gravity.CENTER
                setPadding(dp(12), dp(6), dp(12), dp(6))
                when (klic) {
                    "1" -> setShadowLayer(8f, 2f, 2f, Color.BLACK)
                    "2" -> { setBackgroundColor(0x99000000.toInt()); setShadowLayer(6f, 0f, 0f, Color.BLACK) }
                    else -> setBackgroundColor(Color.BLACK)
                }
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(12) })
        }) { klic ->
            VzhledTitulku.pozadi = klic.toInt()
            VzhledTitulku.uloz(this)
            Propojeni.Vysilac.nastavVzhled()
            hotovo()
        }
    }

    /** Výběr režimu čtení: Vyvážené (DOPORUČENO) / Výkon (odemkne Typ čtečky). */
    private fun vyberCteni(hotovo: () -> Unit) {
        val aktualni = prefsObraz.getString(RemotePlayService.KLIC_REZIM_CTENI, "vyvazene")
        dialogVyberu("Čtení titulků", aktualni, listOf(
            VolbaDialogu("vyvazene", "Vyvážené", "Přesnější čtení u těžkých scén (světlé pozadí).",
                "DOPORUČENO", Color.parseColor("#FF9F1C")),
            VolbaDialogu("vykonne", "⚡ Výkon", "Odemkne výběr čtečky (PP-OCRv6). Náročné na výkon.",
                "⚡ TEST", Color.parseColor("#3CFF6E"))
        ), "Platí hned po uložení") { klic ->
            prefsObraz.edit().putString(RemotePlayService.KLIC_REZIM_CTENI, klic).apply()
            PpOcrVolba.obnov(this)
            hotovo()
            if (klic == "vykonne" && aktualni != "vykonne") ukazRezimVykonu()
        }
    }

    /** Výkon zapnut: blesk, „Režim výkonu aktivní“ a upozornění na spotřebu. */
    private fun ukazRezimVykonu() {
        val dlg = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val zluta = Color.parseColor("#FFD23F")
        val koren = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#D9000000")) }
        val obsah = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val blesk = TextView(this).apply {
            text = "⚡"; textSize = 110f; gravity = Gravity.CENTER; setTextColor(zluta)
            setShadowLayer(48f, 0f, 0f, zluta)
            alpha = 0f; translationY = -dp(160).toFloat(); scaleX = 0.6f; scaleY = 0.6f
        }
        val nadpis = TextView(this).apply {
            text = "Režim výkonu aktivní"; textSize = 26f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); gravity = Gravity.CENTER; alpha = 0f; translationY = dp(14).toFloat()
            setPadding(dp(16), dp(20), dp(16), 0)
        }
        val pod = TextView(this).apply {
            text = "Zvýšená spotřeba energie\nPřipoj nabíječku 🔌"; textSize = 15f
            setTextColor(Color.parseColor("#C9C9D4")); gravity = Gravity.CENTER; alpha = 0f
            setPadding(dp(16), dp(10), dp(16), 0)
        }
        obsah.addView(blesk); obsah.addView(nadpis); obsah.addView(pod)
        val zablesk = View(this).apply { setBackgroundColor(Color.parseColor("#FFF3B0")); alpha = 0f }
        koren.addView(obsah, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        koren.addView(zablesk, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        koren.setOnClickListener { runCatching { dlg.dismiss() } }
        dlg.setContentView(koren)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dlg.show()
        // úder blesku → záblesk → nápis → podnápis → po 3,4 s zmizí
        blesk.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setStartDelay(150).setDuration(260)
            .setInterpolator(android.view.animation.DecelerateInterpolator())
            .withEndAction {
                zablesk.alpha = 0.85f
                zablesk.animate().alpha(0f).setDuration(260).start()
                blesk.animate().scaleX(1.12f).scaleY(1.12f).setDuration(140).withEndAction {
                    blesk.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
                }.start()
                nadpis.animate().alpha(1f).translationY(0f).setStartDelay(250).setDuration(350).start()
                pod.animate().alpha(1f).setStartDelay(650).setDuration(350).start()
            }.start()
        ui.postDelayed({
            if (dlg.isShowing) koren.animate().alpha(0f).setDuration(400).withEndAction { runCatching { dlg.dismiss() } }.start()
        }, 3400)
    }

    private fun obnovUpravy() {
        // znovu postavit (posuvníky se nastaví na nové hodnoty)
        val rodic = upravy.parent as? LinearLayout ?: return
        val i = rodic.indexOfChild(upravy)
        val viditelne = upravy.visibility
        rodic.removeView(upravy)
        upravy = postavUpravy().apply { visibility = viditelne }
        rodic.addView(upravy, i, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun postav() {
        upravy = postavUpravy()
        // horní lišta: logo, stav, Zastavit
        tecka = View(this).apply { background = zaobleni(Color.GRAY) }
        stav = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#BBBBBB"))
        }
        val zastavit = TextView(this).apply {
            text = t("zastavit")
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = zaobleni(Color.parseColor("#E5091A"))
            setPadding(dp(14), dp(7), dp(14), dp(7))
            setOnClickListener { finish() }
        }
        // kde ukazovat titulky: dvě volby vedle sebe (jedním klepnutím)
        fun segment(popis: String, akce: () -> Unit) = TextView(this).apply {
            text = popis
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setOnClickListener { akce() }
        }
        segTv = segment(t("segTv")) { prepniNaTv() }
        segTel = segment(t("segTel")) { prepniNaTelefon() }
        tvTlacitko = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = zaobleni(Color.parseColor("#333338"))
            setPadding(dp(2), dp(2), dp(2), dp(2))
            addView(segTv)
            addView(segTel)
            // podržet → seznam televizí (když jich je v síti víc)
            setOnLongClickListener { spravaTelevize(); true }
            segTv.setOnLongClickListener { spravaTelevize(); true }
        }
        val lista = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(4))
            addView(ImageView(this@TelefonActivity).apply {
                setImageResource(R.drawable.logo)
                adjustViewBounds = true
                // podržet logo → záznam (pro hledání chyb)
                setOnLongClickListener { Zaznam.ukaz(this@TelefonActivity); true }
            }, LinearLayout.LayoutParams(dp(84), ViewGroup.LayoutParams.WRAP_CONTENT))
            // mezera – tlačítka doprava
            addView(View(this@TelefonActivity), LinearLayout.LayoutParams(0, 1, 1f))
            addView(tvTlacitko, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = dp(10) })
            addView(zastavit)
        }

        // velký text překladu uprostřed
        titulek = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            // co nejtučnější písmo, ať je titulek výrazný
            typeface = if (android.os.Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.DEFAULT, 900, false) else Typeface.DEFAULT_BOLD
            setLineSpacing(0f, 1.15f)
            setPadding(dp(20), dp(20), dp(20), dp(20))
            // zvolená velikost je horní hranice; když se dlouhá věta nevejde (hlavně na šířku), písmo se samo zmenší
            nastavVelikost(this)
            setOnClickListener {
                velikost = (velikost + 1) % VELIKOSTI.size
                nastavVelikost(this)
            }
        }
        // nápověda k ovládání (když je zapnutá)
        napoveda = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 18f
            setTextColor(Color.parseColor("#FFD54A"))
            setBackgroundColor(Color.parseColor("#1E1A0C"))
            setPadding(dp(16), dp(10), dp(16), dp(10))
            visibility = View.GONE
        }
        // stav spojení na samostatném řádku pod lištou (jinak se text mačkal po písmenech pod sebe)
        val stavRadek = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(2), dp(12), dp(6))
            addView(tecka, LinearLayout.LayoutParams(dp(9), dp(9)).apply { rightMargin = dp(8) })
            addView(stav, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            // obě konzole zapnuté → přepnout (stejně jako na televizi)
            addView(TextView(this@TelefonActivity).apply {
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                background = zaobleni(Color.parseColor("#E5091A"))
                setPadding(dp(14), dp(6), dp(14), dp(6))
                visibility = View.GONE
                setOnClickListener { RemotePlayService.prepni(this@TelefonActivity, naXbox = !RemotePlayService.naXboxu) }
                prepnoutKonzoli = this
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(8) })
        }
        val horni = LinearLayout(this).apply {
            horniPanel = this
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#111114"))
            addView(lista, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            val rezimy = LinearLayout(this@TelefonActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(4), dp(12), dp(4))
            }
            val zelenaSvit = Color.parseColor("#3CFF6E")
            val sedaTlum = Color.parseColor("#6B6B78")
            /** Malý blok „Nadpis / vlevo ◯ vpravo“ – ťuknutí na přepínač nebo na stranu přepne. */
            fun prepinacBlok(nadpis: String, vlevo: String, vpravo: String, popis: String,
                             jeVpravo: () -> Boolean, nastav: (Boolean) -> Unit): Pair<LinearLayout, () -> Unit> {
                val titulekBloku = TextView(this@TelefonActivity).apply { textSize = 11f; setTextColor(Color.parseColor("#9A9AA6")) }
                val levy = TextView(this@TelefonActivity).apply { text = vlevo; textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
                val pravy = TextView(this@TelefonActivity).apply { text = vpravo; textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
                val prepinac = android.widget.Switch(this@TelefonActivity).apply {
                    showText = false
                    thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
                    trackTintList = android.content.res.ColorStateList(
                        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                        intArrayOf(Color.parseColor("#2A8F4A"), Color.parseColor("#4A4A55")))
                }
                fun obnov() {
                    val vpr = jeVpravo()
                    titulekBloku.text = nadpis
                    if (prepinac.isChecked != vpr) prepinac.isChecked = vpr
                    levy.setTextColor(if (vpr) sedaTlum else zelenaSvit)
                    pravy.setTextColor(if (vpr) zelenaSvit else sedaTlum)
                    prepinac.contentDescription = "$popis: " + if (vpr) vpravo else vlevo
                }
                prepinac.setOnCheckedChangeListener { _, ano -> if (ano != jeVpravo()) { nastav(ano); obnov() } }
                levy.setOnClickListener { if (jeVpravo()) { nastav(false); obnov() } }
                pravy.setOnClickListener { if (!jeVpravo()) { nastav(true); obnov() } }
                val blok = LinearLayout(this@TelefonActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    background = GradientDrawable().apply { setColor(Color.parseColor("#1C1C22")); cornerRadius = dp(8).toFloat() }
                    setPadding(dp(8), dp(3), dp(8), dp(1))
                    addView(titulekBloku)
                    addView(LinearLayout(this@TelefonActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        addView(levy)
                        addView(prepinac, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                            .apply { leftMargin = dp(2); rightMargin = dp(2) })
                        addView(pravy)
                    })
                }
                obnov()
                return blok to { obnov() }
            }
            val casObal = LinearLayout(this@TelefonActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val casPopis = TextView(this@TelefonActivity).apply { textSize = 12f; setTextColor(Color.parseColor("#9A9AA6")) }
            // „Délka“ je u obou režimů, každý má vlastní hodnotu (posuvník se přepne s režimem)
            var obnovPosuvnikCasu: () -> Unit = {}
            fun obnovRezim() { obnovPosuvnikCasu() }
            // režim: Standardní / Příběhový
            val (blokRezim, _) = prepinacBlok("Režim", "Standardní", "Příběhový", "Režim titulků",
                { nast.pribehovy }, { nast.pribehovy = it; obnovRezim() })
            // ⚙ Nastavení: čtení titulků, snímání, slovník slangu, volby (pokročilé věci mimo hlavní obrazovku)
            val tlacitkoNastaveni = TextView(this@TelefonActivity).apply {
                text = "⚙ Nastavení"
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply { setColor(Color.parseColor("#303038")); cornerRadius = dp(10).toFloat() }
                setPadding(dp(14), dp(10), dp(14), dp(10))
                contentDescription = "Nastavení"
                setOnClickListener { ukazNastaveni() }
            }
            rezimy.addView(LinearLayout(this@TelefonActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(blokRezim, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) })
                addView(tlacitkoNastaveni, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            })
            fun casProcenta() = if (nast.pribehovy) nast.casPribehuProcenta else nast.casStandardProcenta
            fun obnovCas() { casPopis.text = "Délka ${casProcenta()} %" }
            obnovCas()
            casObal.addView(casPopis)
            val posuvnikCasu = android.widget.SeekBar(this@TelefonActivity)
            obnovPosuvnikCasu = {
                posuvnikCasu.progress = (casProcenta() - CasovaniPribehu.MIN_PROCENT) / 5
                obnovCas()
            }
            casObal.addView(posuvnikCasu.apply {
                max = (CasovaniPribehu.MAX_PROCENT - CasovaniPribehu.MIN_PROCENT) / 5
                progress = (casProcenta() - CasovaniPribehu.MIN_PROCENT) / 5
                contentDescription = "Délka zobrazení titulků v procentech (100 % = výchozí čas)"
                setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: android.widget.SeekBar, p: Int, odUzivatele: Boolean) {
                        if (!odUzivatele) return
                        val v = CasovaniPribehu.MIN_PROCENT + p * 5
                        if (nast.pribehovy) nast.casPribehuProcenta = v else nast.casStandardProcenta = v
                        obnovCas()
                    }
                    override fun onStartTrackingTouch(sb: android.widget.SeekBar) {}
                    override fun onStopTrackingTouch(sb: android.widget.SeekBar) {}
                })
            }, LinearLayout.LayoutParams(0, dp(32), 1f))
            rezimy.addView(casObal, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
            obnovRezim()
            // režimy + stav: v režimu „do televize“ se přesouvají do posuvné části (lišta zůstává nahoře)
            addView(LinearLayout(this@TelefonActivity).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#111114"))
                spodekPanelu = this
                addView(rezimy, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addView(stavRadek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        tip = TextView(this).apply {
            text = t("telefonTip")
            gravity = Gravity.CENTER
            textSize = 13f
            setTextColor(Color.parseColor("#555555"))
            setPadding(0, dp(6), 0, dp(10))
        }

        val koren = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            addView(horni, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            obalTitulku = FrameLayout(this@TelefonActivity).apply {
                addView(titulek, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                // na šířku: malá zelená tečka v rohu, ať to neruší
                sirkaTecka = View(this@TelefonActivity).apply { background = zaobleni(Color.parseColor("#3CFF6E")) }
                sirkaZnacka = LinearLayout(this@TelefonActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    alpha = 0.6f
                    visibility = View.GONE
                    addView(sirkaTecka, LinearLayout.LayoutParams(dp(7), dp(7)).apply { rightMargin = dp(6) })
                    addView(TextView(this@TelefonActivity).apply {
                        text = t("titulkyAktivni")
                        textSize = 11f
                        setTextColor(Color.parseColor("#3CFF6E"))
                    })
                }
                addView(sirkaZnacka, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END).apply { topMargin = dp(10); rightMargin = dp(16) })
            }
            addView(obalTitulku, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            // nastavení (mini televize, rámečky, posuvníky) jde posouvat, ať se vejde i na menší telefon
            posunUprav = android.widget.ScrollView(this@TelefonActivity).apply {
                visibility = View.GONE
                addView(LinearLayout(this@TelefonActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    obsahUprav = this
                    addView(upravy, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                })
            }
            addView(posunUprav, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(napoveda, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(tip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        // sestava bez klíče = neoficiální kopie; musí to být vidět (ZNACKA.md)
        if (!Sestava.oficialni) koren.addView(TextView(this).apply {
            text = Sestava.NEOFICIALNI
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#B00010"))
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }, 0, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(koren)
    }

    // ---------------------------------------------------------------- na šířku (jen titulky v telefonu)

    /** Do televize → jen na výšku. Jen telefon → otáčí se podle telefonu. */
    private fun nastavOtaceni(doTv: Boolean) {
        val chci = if (doTv) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                   else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR
        runCatching { if (requestedOrientation != chci) requestedOrientation = chci }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        prepniSirku(newConfig.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE &&
            Propojeni.Vysilac.cilIp == null)
    }

    /**
     * Do televize → režimy, délka zobrazení a stav jedou s posuvnou částí, ať nezabírají místo
     * pevně nahoře (lišta s logem a Zastavit zůstává). Jen telefon → zpátky pevně pod lištu.
     */
    private fun presunHorniPanel(doPosuvne: Boolean) {
        if (!::spodekPanelu.isInitialized || !::obsahUprav.isInitialized) return
        val horni = horniPanel as? LinearLayout ?: return
        val cil = if (doPosuvne) obsahUprav else horni
        if (spodekPanelu.parent === cil) return
        (spodekPanelu.parent as? ViewGroup)?.removeView(spodekPanelu)
        // do posuvné části navrch, do horního panelu hned pod lištu
        cil.addView(spodekPanelu, if (doPosuvne) 0 else 1,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    /** Na šířku: černá obrazovka jen s titulky přes celou šířku + malá zelená tečka. */
    private fun prepniSirku(ano: Boolean) {
        if (!::horniPanel.isInitialized || naSirku == ano) return
        naSirku = ano
        horniPanel.visibility = if (ano) View.GONE else View.VISIBLE
        tip.visibility = if (ano || Propojeni.Vysilac.cilIp != null) View.GONE else View.VISIBLE
        if (ano) napoveda.visibility = View.GONE
        sirkaZnacka.visibility = if (ano) View.VISIBLE else View.GONE
        titulek.setPadding(dp(if (ano) 32 else 20), dp(20), dp(if (ano) 32 else 20), dp(20))
        // schovat horní a spodní lištu systému (hodiny, tlačítka) – přejetím od kraje se ukážou
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val c = window.insetsController
                if (ano) {
                    c?.hide(android.view.WindowInsets.Type.systemBars())
                    c?.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                } else c?.show(android.view.WindowInsets.Type.systemBars())
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = if (ano)
                    (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
                else View.SYSTEM_UI_FLAG_VISIBLE
            }
        }
    }

    /** Jméno postavy ("Vivian:") v barvě jako ve hře, zbytek bíle. */
    private fun obarviJmena(text: String, barvy: IntArray?): CharSequence {
        if (barvy == null || barvy.none { it != 0 }) return text
        val sb = android.text.SpannableStringBuilder(text)
        var zacatek = 0
        text.split("\n").forEachIndexed { i, radek ->
            val barva = barvy.getOrNull(i) ?: 0
            val dvojtecka = radek.indexOf(':')
            if (barva != 0 && dvojtecka in 1..25)
                sb.setSpan(android.text.style.ForegroundColorSpan(barva), zacatek, zacatek + dvojtecka + 1,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            zacatek += radek.length + 1
        }
        return sb
    }

    private fun nastavVelikost(t: TextView) {
        t.setAutoSizeTextTypeUniformWithConfiguration(
            14, VELIKOSTI[velikost].toInt(), 1, android.util.TypedValue.COMPLEX_UNIT_SP)
    }

    private var posledni: String? = null
    private var posledniDoTv = false

    private val obnova: Runnable = object : Runnable {
        override fun run() {
            // PS5 si mezitím vzala televize → zavřít
            if (TelefonTitulky.odpojeno) {
                TelefonTitulky.odpojeno = false
                android.widget.Toast.makeText(this@TelefonActivity, t("prevzato"), android.widget.Toast.LENGTH_LONG).show()
                finish()
                return
            }
            // stav spojení
            val spojeni = RemotePlayService.prehledSpojeni()
            val barva = when (spojeni.uroven) {
                UrovenSpojeni.OK -> Color.parseColor("#14A23C")
                UrovenSpojeni.CHYBA -> Color.parseColor("#D32F2F")
                UrovenSpojeni.CEKANI -> Color.parseColor("#E08A00")
                UrovenSpojeni.VYPNUTO -> Color.GRAY
            }
            // vše v pořádku → jeden krátký řádek; podrobnosti (stáří snímku, fronta) jen při potížích a v Diagnostice
            stav.text = if (spojeni.uroven == UrovenSpojeni.OK) Texty.t(nast.jazykNeboCs, spojeni.klic)
                else Texty.spojeni(nast.jazykNeboCs, spojeni)
            val pribehStav = RemotePlayService.pribehStav
            if (nast.pribehovy && pribehStav.isNotBlank() && !pribehStav.startsWith("Příběh: čtecí fronta"))
                stav.append("\n" + pribehStav)
            if (nast.pribehovy && RemotePlayService.pribehPrekladStav.isNotBlank()) stav.append("\n" + RemotePlayService.pribehPrekladStav)
            tecka.background = zaobleni(barva)
            prepnoutKonzoli?.let { b ->
                val ukazat = RemotePlayService.obeZapnute && RemotePlayUdaje(this@TelefonActivity).sparovano &&
                    XboxUcet.konzole(this@TelefonActivity) != null
                b.visibility = if (ukazat) View.VISIBLE else View.GONE
                b.text = if (RemotePlayService.naXboxu) "⇄ Xbox" else "⇄ PS5"
            }

            // titulky jdou do televize → telefon jen ukazuje stav a ztlumí displej (šetří baterii)
            val doTv = Propojeni.Vysilac.cilIp != null
            if (doTv != posledniDoTv) {
                posledniDoTv = doTv
                // do televize → zpátky na výšku (obrazovka s posuvníky); jen telefon → jde otočit
                if (doTv) prepniSirku(false)
                nastavOtaceni(doTv)
                upravy.visibility = if (doTv) View.VISIBLE else View.GONE
                tip.visibility = if (doTv) View.GONE else View.VISIBLE
                presunHorniPanel(doTv)
                if (doTv) {
                    // titulky jdou do televize → nahoře jen malý zelený řádek, víc místa pro nastavení
                    titulek.setAutoSizeTextTypeWithDefaults(android.widget.TextView.AUTO_SIZE_TEXT_TYPE_NONE)
                    titulek.textSize = 13f
                    titulek.setPadding(dp(20), dp(4), dp(20), dp(4))
                    obalTitulku.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    posunUprav.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
                } else {
                    titulek.setPadding(dp(20), dp(20), dp(20), dp(20))
                    nastavVelikost(titulek)
                    obalTitulku.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
                    posunUprav.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                }
                posunUprav.visibility = if (doTv) View.VISIBLE else View.GONE
                if (doTv) Propojeni.Vysilac.nastavRozvrh(rozvrh.copyOf())
                window.attributes = window.attributes.apply {
                    screenBrightness = if (doTv) 0.05f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                posledni = null
            }
            if (doTv) {
                val prenos = Propojeni.Vysilac.stavPrenosu
                // jeden krátký řádek „📺 název · stav“ (chyba má vlastní řádky s důvodem)
                val s = "📺 " + Propojeni.Vysilac.cilJmeno + " · " + Texty.prenos(nast.jazykNeboCs, prenos)
                if (titulek.text.toString() != s) {
                    titulek.text = s
                    titulek.setTextColor(Color.parseColor(if (prenos.chyba != null) "#FF7272" else "#FFC24B"))
                }
                napoveda.visibility = View.GONE
                ui.postDelayed(this, 300)
                return
            }

            // překlad
            val text = TelefonTitulky.aktualni()
            if (text != posledni) {
                posledni = text
                if (text.isEmpty()) {
                    titulek.text = t("telefonCekam")
                    titulek.setTextColor(Color.parseColor("#555555"))
                } else {
                    titulek.text = obarviJmena(text, TelefonTitulky.barvy)
                    titulek.setTextColor(Color.WHITE)
                }
            }
            val n = if (nast.napovedy) TelefonTitulky.napoveda else ""
            napoveda.text = n
            napoveda.visibility = if (n.isEmpty() || naSirku) View.GONE else View.VISIBLE
            // na šířku: tečka zelená = spojeno s PS5, oranžová = připojuji
            if (naSirku) sirkaTecka.background = zaobleni(barva)
            ui.postDelayed(this, 100)
        }
    }
}
