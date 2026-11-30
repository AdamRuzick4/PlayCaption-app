package cz.titulky.tv

/**
 * Telefon ve hře (GTA VI): zprávy, seznam konverzací.
 *
 * 1. [najdiDisplej] – v obraze hledá světlý obdélník na výšku (displej herního telefonu).
 * 2. [jeNapoveda] – telefon je opravdu otevřený, když hra vpravo dole ukazuje „BACK“ / „EXIT“
 *    (světlá zeď nebo obloha tak nic nespustí).
 * 3. [rozloz] – řádky přečtené z displeje rozdělí na hlavičku, bubliny (cizí / moje), místa,
 *    „Nové zprávy“, „Píše…“ nebo seznam konverzací.
 * 4. [doJson] / [zJson] – přenos na televizi (Android TV, LG, Samsung).
 *
 * Čistá logika bez Androidu – testy v TelefonHryTest.
 */
internal object TelefonHry {
    /** Telefon ve hře se čte vždy automaticky (bez přepínače). */
    @Volatile var zapnuto = true

    class Box(val l: Int, val t: Int, val r: Int, val b: Int) {
        val w get() = r - l
        val h get() = b - t
        val sy get() = (t + b) / 2
        override fun toString() = "[$l,$t,$r,$b]"
    }

    /** [volba] = sytě modré tlačítko (možnost odpovědi), [mojeBarva] = světle modrá bublina hráče (podle barvy pozadí). */
    /** okrajNad = y horního okraje bubliny nad řádkem (−1 = nezjištěno) – podle něj se poznají dvě bubliny těsně pod sebou. */
    class Radek(val text: String, val box: Box, val volba: Boolean = false, val mojeBarva: Boolean = false, val okrajNad: Int = -1)

    /** Typ položky v panelu. */
    enum class Typ(val kod: String) { CIZI("o"), MOJE("j"), PREDEL("d"), PISE("w"), SEKCE("s"), KONTAKT("k"), VOLBA("v") }

    class Polozka(val typ: Typ, val text: String, val misto: String = "", val nazev: String = "") {
        override fun toString() = "${typ.kod}:$nazev|$text|$misto"
    }

    class Obsah(val nazev: String, val podnazev: String, val polozky: List<Polozka>) {
        val prazdny get() = nazev.isEmpty() && polozky.isEmpty()
        /** Anglické texty, které je potřeba přeložit (bubliny a náhledy zpráv). */
        val kPrekladu get() = polozky.filter { it.typ == Typ.CIZI || it.typ == Typ.MOJE || it.typ == Typ.KONTAKT || it.typ == Typ.VOLBA }
            .map { it.text }.filter { it.isNotBlank() }.distinct()
        fun otisk() = nazev + "\u0001" + podnazev + "\u0001" + polozky.joinToString("\u0002")
    }

    /** Krátký výpadek OCR nebo čekající překlad nesmí smazat už zobrazený konec rozhovoru. */
    class StabilitaPanelu {
        private var nadpis = ""
        private var zpravy = emptyList<String>()
        @Volatile var cekaNaPotvrzeni = false
            private set
        private var kratsiPanel = emptyList<String>()
        private var od = 0L

        fun reset() {
            zpravy = emptyList()
            cekaNaPotvrzeni = false
        }

        fun prijmi(panel: Obsah, prekladChybi: Boolean, ted: Long): Boolean {
            // Strana bubliny a interpunkce mohou mezi čteními kolísat.
            val novyNadpis = panel.nazev.trim().lowercase()
            val nove = panel.polozky.map { p ->
                val typ = if (p.typ == Typ.MOJE) Typ.CIZI else p.typ
                "$typ:" + listOf(p.nazev, p.text, p.misto).joinToString("|") { s -> s.lowercase().filter { it.isLetterOrDigit() } }
            }
            if (nadpis == novyNadpis && nove.isNotEmpty() && nove.size < zpravy.size) {
                var i = 0
                for (zprava in zpravy) if (i < nove.size && nove[i] == zprava) i++
                if (i == nove.size) {
                    // Jestli už přišlo něco nového (posun chatu), podmínka podmnožiny neplatí.
                    if (!cekaNaPotvrzeni || nove != kratsiPanel) {
                        kratsiPanel = nove
                        od = ted
                    }
                    cekaNaPotvrzeni = true
                    // Překladač dostane čas na odpověď do opakování dotazu, při selhání starý panel nezůstane navždy.
                    val potvrditPo = if (prekladChybi) 6000L else 1500L
                    if (ted - od < potvrditPo) return false
                }
            }
            nadpis = novyNadpis
            zpravy = nove
            cekaNaPotvrzeni = false
            return true
        }
    }

    // ------------------------------------------------------------------ 1. displej v obraze

    const val MRIZKA_W = 160
    const val MRIZKA_H = 90

    /**
     * [px] = celý snímek (ARGB) [w]×[h]. Vrátí obdélník displeje telefonu v pixelech snímku, nebo null.
     * Displej je světlý a skoro bez barvy i ve stínu (jas > 120, rozdíl kanálů < 35), velký,
     * na výšku (poměr 1,15–2,8) a nezabírá víc než 45 % šířky obrazu.
     */
    /**
     * Displej telefonu: nejdřív jasný a šedobílý (den), pak i tmavší a namodralý – v noci hra telefon ztlumí
     * (jas ~110–160, lehce do modra), a to by přísné meze nenašly.
     */
    fun najdiDisplej(px: IntArray, w: Int, h: Int): Box? =
        najdiDisplej(px, w, h, 120, 35) ?: najdiDisplej(px, w, h, 85, 50) ?: najdiDisplej(px, w, h, 70, 70, modrava = true)

    private fun najdiDisplej(px: IntArray, w: Int, h: Int, jasMin: Int, sytostMax: Int, modrava: Boolean = false): Box? {
        if (w < 32 || h < 32 || px.size < w * h) return null
        val gw = MRIZKA_W; val gh = MRIZKA_H
        val g = BooleanArray(gw * gh)
        for (gy in 0 until gh) for (gx in 0 until gw) {
            val x = ((gx + 0.5f) * w / gw).toInt().coerceIn(0, w - 1)
            val y = ((gy + 0.5f) * h / gh).toInt().coerceIn(0, h - 1)
            val c = px[y * w + x]
            val r = (c shr 16) and 255; val gg = (c shr 8) and 255; val b = c and 255
            val mx = maxOf(r, gg, b); val mn = minOf(r, gg, b)
            val jas = (r * 299 + gg * 587 + b * 114) / 1000
            // nejtmavší noc: displej se světle modrými bublinami (Dunk) – jen šedá až namodralá, ne do žluta/červena
            g[gy * gw + gx] = jas > jasMin && mx - mn < sytostMax && (!modrava || b >= r)
        }
        // díry po textu zaplnit: buňka se počítá, když je světlých aspoň 5 z 9 kolem
        val g2 = BooleanArray(gw * gh)
        for (y in 0 until gh) for (x in 0 until gw) {
            if (g[y * gw + x]) { g2[y * gw + x] = true; continue }
            var n = 0
            for (yy in maxOf(0, y - 1)..minOf(gh - 1, y + 1)) for (xx in maxOf(0, x - 1)..minOf(gw - 1, x + 1)) if (g[yy * gw + xx]) n++
            g2[y * gw + x] = n >= 5
        }
        val videno = BooleanArray(gw * gh)
        val zasobnik = IntArray(gw * gh)
        var nej: IntArray? = null
        var nejN = 0
        for (start in 0 until gw * gh) {
            if (!g2[start] || videno[start]) continue
            var sp = 0; zasobnik[sp++] = start; videno[start] = true
            var n = 0; var x0 = gw; var x1 = -1; var y0 = gh; var y1 = -1
            while (sp > 0) {
                val i = zasobnik[--sp]; n++
                val cx = i % gw; val cy = i / gw
                if (cx < x0) x0 = cx; if (cx > x1) x1 = cx; if (cy < y0) y0 = cy; if (cy > y1) y1 = cy
                if (cx + 1 < gw && g2[i + 1] && !videno[i + 1]) { videno[i + 1] = true; zasobnik[sp++] = i + 1 }
                if (cx > 0 && g2[i - 1] && !videno[i - 1]) { videno[i - 1] = true; zasobnik[sp++] = i - 1 }
                if (cy + 1 < gh && g2[i + gw] && !videno[i + gw]) { videno[i + gw] = true; zasobnik[sp++] = i + gw }
                if (cy > 0 && g2[i - gw] && !videno[i - gw]) { videno[i - gw] = true; zasobnik[sp++] = i - gw }
            }
            val bw = x1 - x0 + 1; val bh = y1 - y0 + 1
            val plneni = n.toFloat() / (bw * bh)
            val pomer = (bh.toFloat() * h / gh) / (bw.toFloat() * w / gw)
            val ok = bh >= gh * 0.30f && bh <= gh * 0.97f && bw <= gw * 0.45f && pomer in 1.15f..2.8f && plneni >= 0.38f
            if (ok && n > nejN) { nejN = n; nej = intArrayOf(x0, y0, x1, y1) }
        }
        val b = nej ?: return null
        return Box(b[0] * w / gw, b[1] * h / gh, minOf(w, (b[2] + 1) * w / gw), minOf(h, (b[3] + 1) * h / gh))
    }

    /** Oblast nápovědy ovládání vpravo dole (podíl obrazu): vlevo, nahoře, vpravo, dole. */
    val OBLAST_NAPOVEDY = floatArrayOf(0.74f, 0.74f, 1f, 1f)

    private val NAPOVEDA = Regex("\\b(BACK|EXIT)\\b")

    /** Řádky z rohu vpravo dole → je otevřený telefon? (anglicky, i když OCR přidá ikonu tlačítka) */
    fun jeNapoveda(radky: List<String>): Boolean = radky.any { NAPOVEDA.containsMatchIn(it.uppercase()) }

    // ------------------------------------------------------------------ 2. rozložení displeje

    private val CLENOVE = Regex("^(\\d+)\\s*members?$", RegexOption.IGNORE_CASE)
    private val NOVE = Regex("^new\\s+messages?$", RegexOption.IGNORE_CASE)
    private val PISE = Regex("^\\W*typing\\W*$", RegexOption.IGNORE_CASE)
    private val SEKCE = mapOf("suggested" to "Navrhované", "messages" to "Zprávy", "contacts" to "Kontakty",
        "favorites" to "Oblíbené", "all contacts" to "Všechny kontakty", "recent" to "Nedávné", "today" to "Dnes", "yesterday" to "Včera")
    private val KONEC_VETY = Regex("[.!?,…:;]$")
    /** Systémové řádky chatu („Messages encrypted“, „Randy started a group chat“) – nepřekládat. */
    private val SYSTEM = Regex("(messages?\\s+(are\\s+)?encrypted|started\\s+a\\s+(group\\s+)?chat|joined\\s+the\\s+(group|chat)|left\\s+the\\s+(group|chat)|named\\s+the\\s+(group|chat)|(map\\s+)?pin\\s+expired|added\\s+.+\\s+to\\s+the\\s+(group|chat))", RegexOption.IGNORE_CASE)
    /** Jméno odesílatele nad bublinou („Randy“) – jedno slovo s velkým písmenem. */
    private val ODESILATEL = Regex("^[A-Z][a-zA-Z'’-]{1,15}$")

    /** Ikona na začátku řádku („@“, „(@)“, „<“, „●●●“) pryč. */
    fun ocisti(t: String): String = t.trim()
        .replace(Regex("^[^\\p{L}\\p{N}\"'„“(]+"), "")
        .replace(Regex("^\\(\\W*\\)\\s*"), "")
        .replace(" | ", " I ").replace(Regex("(?<=\\s)\\|(?=\\s)"), "I")
        .trim()

    /** Logo / nápis v obrázku ve zprávě: jedno slovo VELKÝMI písmeny od 6 znaků („GRANFORMA“, „ZORRUSSO“). */
    fun jeLogo(t: String): Boolean {
        val s = t.trim()
        return ' ' !in s && s.length >= 6 && s.all { it.isUpperCase() || it == '-' }
    }

    /** Ikona špendlíku přečtená jako písmena („HO Los Bollos Deli“) pryč. */
    fun bezIkony(t: String): String = ocisti(t).replace(Regex("^(?:[(\\[{@©®]*[A-Z0-9ĚŠČŘŽÝÁÍÉÚŮĎŤŇ]{1,3}[)\\]}]?|[(\\[{@©®]+)\\s+(?=[A-Z][a-z'])"), "")

    /** Štítek místa: 2–4 slova, každé s velkým písmenem nebo číslem, bez interpunkce na konci. */
    fun jeMisto(t: String): Boolean {
        var s = bezIkony(t)
        // adresa s čárkami může končit tečkou: „Mamey Circle, Waning Sands, Leonida.“
        if (',' in s) s = s.removeSuffix(".").replace(",", " ")
        if (s.isEmpty() || KONEC_VETY.containsMatchIn(s)) return false
        val slova = s.trim().split(Regex("\\s+"))
        if (slova.size !in 2..9) return false
        if (slova.none { it.length >= 3 }) return false
        // „Hit 'n' Run VC - Salton“, „Donovan Banks & Co“, „Casa de Empeño“
        return slova.all { sl -> sl.first().isUpperCase() || sl.first().isDigit() ||
            sl.lowercase() in setOf("of", "de", "la", "del", "and", "&", "-", "–", "'n'", "’n’", "n") }
    }

    /**
     * [radky] = řádky přečtené z výřezu displeje (souřadnice ve výřezu), [dw]×[dh] = velikost výřezu.
     */
    fun rozloz(radky: List<Radek>, dw: Int, dh: Int): Obsah {
        val vse = radky.map { Radek(ocisti(it.text), it.box, it.volba, it.mojeBarva, it.okrajNad) }
            .filter { r -> r.text.count { it.isLetterOrDigit() } >= 2 && !SYSTEM.containsMatchIn(r.text) }
            .sortedBy { it.box.t }
        if (vse.isEmpty()) return Obsah("", "", emptyList())
        // nadpis bývá v horní pětině (nad ním může být kus rámečku telefonu)
        val hranice = dh * 0.22f
        val hlavicka = vse.filter { it.box.sy < hranice && sekce(it.text) == null }
        var podnazev = ""
        val nazvy = mutableListOf<String>()
        val pouzite = HashSet<Radek>()
        for (r in hlavicka) {
            val m = CLENOVE.find(r.text.trim())
            if (m != null) { podnazev = clenove(m.groupValues[1].toInt()); pouzite += r; continue }
            // nadpis konverzace je na středu; řádek bubliny (zarovnaný vlevo) nadpis není a patří do zpráv
            val odStredu = kotlin.math.abs((r.box.l + r.box.r) / 2f - dw / 2f)
            // nadpis: přesně na středu, nebo kratší řádek kolem středu (ne široký řádek bubliny od levého okraje)
            // v seznamu konverzací má jméno pod sebou náhled zprávy zarovnaný stejně vlevo („Halifax, Jason, Lucia“ / „Yeah you better“) → není to nadpis
            val nahledPod = vse.any { o -> o !== r && kotlin.math.abs(o.box.l - r.box.l) < dw * 0.03f &&
                o.box.t >= r.box.b - 2 && o.box.t - r.box.b < r.box.h * 0.6f }
            if (nazvy.isEmpty() && !nahledPod && (odStredu < dw * 0.04f || (r.box.l > dw * 0.15f && odStredu < dw * 0.15f))) { nazvy += r.text; pouzite += r }
        }
        val telo = vse.filter { it !in pouzite }
        // nejvýš položený (pod ním bývá štítek „Map Pin Expired“ apod.)
        val nazev = nazvy.firstOrNull() ?: ""
        // seznam konverzací: nadpis sekce („Messages“), nebo v těle řádek se jmény skupiny („Yasmani, Jason, Lucia“)
        // – ten je jen v seznamu (v konverzaci je jen nahoře), i když nadpisy sekcí odjely pryč
        // + seznam odscrollovaný dolů: jen jména a useknuté náhledy zpráv („Last chance. You will be in…“)
        // (počítá se i řádek, který se tváří jako nadpis – useknutý náhled zprávy může být náhodou kolem středu)
        val useknute = vse.count { Regex("(\\.\\.\\.|…)$").containsMatchIn(it.text.trim()) }
        val seznam = telo.any { sekce(it.text) != null } || telo.any { jeSkupina(it.text) } || useknute >= 3 || (nazev.isEmpty() && useknute >= 2)
        // seznam konverzací se nepřekládá (jen jména a útržky; při procházení by panel blikal)
        if (seznam) return Obsah("", "", emptyList())
        val jmena = nazev.split(',').map { it.trim().trimEnd('.').lowercase() }.filter { it.length >= 2 }.toSet()
        val zpravy = zpravy(telo, dw, jmena)
        // bez nadpisu (nadpis se nepřečetl / je mimo výřez): jen když jsou vidět aspoň 2 skutečné zprávy
        // (věty od 4 slov) – mapa ani plocha telefonu takové nemají
        if (nazev.isEmpty()) {
            val vety = zpravy.count { (it.typ == Typ.CIZI || it.typ == Typ.MOJE) && it.text.split(' ').size >= 4 }
            if (vety < 2) return Obsah("", "", emptyList())
        }
        return Obsah(nazev, podnazev, zpravy)
    }

    /** „Randy, Jason, Lucia“ – jména skupinové konverzace (řádek v seznamu konverzací). */
    // čtečka čte čárky i jako tečky: „Raul. Jason. LuCia“
    private val SKUPINA = Regex("^[A-Z][\\p{L}'’-]+(?:[,.]\\s*[A-Z][\\p{L}'’-]*){1,4}(?:\\.\\.\\.|…)?$")

    /**
     * Řádek seznamu se skupinou: jména oddělená čárkou a mezi nimi Jason nebo Lucia (hráči jsou v každé skupině).
     * Adresa „Mamey Circle, Waning Sands, Leonida.“ skupina není.
     */
    private fun jeSkupina(t: String): Boolean {
        val s = t.trim()
        val l = s.lowercase()
        return (SKUPINA.matches(s) && ("jason" in l || "lucia" in l)) ||
            // řádek seznamu „Halifax, Jason, Lucia Jo vuu…“ (jméno skupiny + začátek zprávy)
            ("jason" in l && "lucia" in l && Regex("jason[,.]\\s*lucia").containsMatchIn(l))
    }

    fun clenove(n: Int) = when (n) { 1 -> "1 člen"; 2, 3, 4 -> "$n členové"; else -> "$n členů" }

    private fun sekce(t: String): String? {
        val k = t.trim().trimEnd(':').lowercase()
        // ikona před nadpisem („e Suggested“, „@ Messages“)
        return SEKCE[k] ?: SEKCE[k.replace(Regex("^\\S{1,2}\\s+"), "")]
    }

    /** Konverzace: řádky → bubliny (blízko pod sebou a stejně zarovnané). */
    private fun zpravy(telo: List<Radek>, dw: Int, jmena: Set<String> = emptySet()): List<Polozka> {
        if (telo.isEmpty()) return emptyList()   // jen nadpis (zprávy ještě nenačtené) – dřív tu aplikace spadla
        val vyskaRadku = telo.map { it.box.h }.sorted().let { it[it.size / 2] }.coerceAtLeast(1)
        val skupiny = mutableListOf<MutableList<Radek>>()
        for (r in telo) {
            val s = skupiny.lastOrNull()
            val p = s?.last()
            // mezi dvěma bublinami („Cool“ / „Sweet I'll come to you“) je vidět okraj bubliny; bez něj rozhoduje mezera
            val mezera = if (p != null) r.box.t - p.box.b else 0
            val okraj = p != null && r.okrajNad >= 0 && r.okrajNad > p.box.b + vyskaRadku * 0.15f
            val blizko = p != null && !okraj && mezera < vyskaRadku * (if (p.volba && r.volba) 0.7f else 0.9f)
            val zarovnane = p != null && (kotlin.math.abs(r.box.l - s.first().box.l) < dw * 0.08f ||
                kotlin.math.abs(r.box.r - s.first().box.r) < dw * 0.06f && r.box.l > dw * 0.3f)
            val zvlastni = NOVE.matches(r.text) || PISE.matches(r.text) || (p != null && (NOVE.matches(p.text) || PISE.matches(p.text)))
            val stejnyDruh = p != null && p.volba == r.volba  // modrá bublina (i víc řádků) drží pohromadě
                && !(s.size == 1 && ODESILATEL.matches(p.text) && p.box.h < vyskaRadku * 0.9f)  // jméno odesílatele je samo
                && !(s.size == 1 && p.text.trimEnd('.', ':').lowercase() in jmena)
            if (s != null && blizko && zarovnane && !zvlastni && stejnyDruh) s += r else skupiny += mutableListOf(r)
        }
        val vysledek = mutableListOf<Polozka>()
        for ((i, s) in skupiny.withIndex()) {
            val text = s.joinToString(" ") { it.text }.replace(Regex("\\s+"), " ").trim()
            val l = s.minOf { it.box.l }; val r = s.maxOf { it.box.r }
            when {
                // modrá bublina / odpověď hráče → na TV zeleně jako ostatní (vpravo), přání: vše jako WhatsApp
                s.any { it.volba } -> vysledek += Polozka(Typ.MOJE, text)
                // jméno účastníka z nadpisu samo na řádku = jméno odesílatele, ne zpráva („Raul“ → ne „Raule!“)
                s.size == 1 && text.trimEnd('.', ':').lowercase() in jmena -> {}
                // jméno odesílatele nad další bublinou → nepřekládat („Randy“ by Google přeložil jako „Chlípný“)
                s.size == 1 && i < skupiny.size - 1 && ODESILATEL.matches(text) && s[0].box.h < vyskaRadku * 0.9f -> {}
                NOVE.matches(text) -> vysledek += Polozka(Typ.PREDEL, "Nové zprávy")
                PISE.matches(text) -> vysledek += Polozka(Typ.PISE, "Píše…")
                // štítek místa pod bublinou → patří k předchozí bublině
                // (i štítek zalomený na 2 řádky: „Hit 'n' Run VC - Ocean“ / „Beach“)
                // (štítek je vždy vlevo v bublině; vpravo je to odpověď hráče, např. „Not Much“)
                s.size <= 2 && l < dw * 0.35f && !(r > dw * 0.85f && l > dw * 0.2f) && jeMisto(text) && vysledek.lastOrNull()?.let { (it.typ == Typ.CIZI || it.typ == Typ.MOJE) && it.misto.isEmpty() } == true -> {
                    val p = vysledek.removeAt(vysledek.size - 1)
                    vysledek += Polozka(p.typ, p.text, bezIkony(text))
                }
                else -> {
                    // poslední řádek bubliny může být štítek místa uvnitř bubliny
                    var t = text; var misto = ""
                    val dva = if (s.size >= 3) s.takeLast(2).joinToString(" ") { it.text } else ""
                    if (s.size >= 2 && jeMisto(s.last().text)) {
                        misto = bezIkony(s.last().text)
                        t = s.dropLast(1).joinToString(" ") { it.text }.replace(Regex("\\s+"), " ").trim()
                    } else if (dva.isNotEmpty() && jeMisto(dva)) {
                        misto = bezIkony(dva).replace(Regex("\\s+"), " ")
                        t = s.dropLast(2).joinToString(" ") { it.text }.replace(Regex("\\s+"), " ").trim()
                    }
                    val moje = s.any { it.mojeBarva } || (l > dw * 0.38f && r > dw * 0.72f)
                    vysledek += Polozka(if (moje) Typ.MOJE else Typ.CIZI, t, misto)
                }
            }
        }
        // „Píše…“ dává smysl jen na konci; víc než 8 bublin se na TV nevejde → nejnovější
        return vysledek.takeLast(8)
    }

    /** Seznam konverzací: nadpisy sekcí a dvojice jméno + náhled poslední zprávy. */
    private fun seznamKonverzaci(telo: List<Radek>, dw: Int): List<Polozka> {
        val vysledek = mutableListOf<Polozka>()
        if (telo.isEmpty()) return emptyList()   // jen nadpis (zprávy ještě nenačtené) – dřív tu aplikace spadla
        val vyskaRadku = telo.map { it.box.h }.sorted().let { it[it.size / 2] }.coerceAtLeast(1)
        var jmeno: Radek? = null
        fun uzavri() { jmeno?.let { vysledek += Polozka(Typ.KONTAKT, "", nazev = it.text) }; jmeno = null }
        for (r in telo) {
            val s = sekce(r.text)
            if (s != null) { uzavri(); vysledek += Polozka(Typ.SEKCE, s); continue }
            val j = jmeno
            // náhled zprávy je hned pod jménem; když pod jménem nic není (jen smajlík), je to další jméno
            if (j != null && r.box.t - j.box.b < vyskaRadku * 0.8f) { vysledek += Polozka(Typ.KONTAKT, r.text, nazev = j.text); jmeno = null }
            else { uzavri(); jmeno = r }
        }
        uzavri()
        return vysledek.take(10)
    }

    // ------------------------------------------------------------------ 3. přenos

    /**
     * Přeložený obsah + kde je telefon (podíl obrazu: l, t, r, b) → JSON pro televizi.
     * Typy položek: o = cizí bublina, j = moje, d = předěl, w = píše, s = sekce, k = kontakt, v = možnost odpovědi.
     */
    fun doJson(o: Obsah, preklady: Map<String, String>, telefon: FloatArray): String {
        val sb = StringBuilder("{\"n\":").append(q(o.nazev)).append(",\"p\":").append(q(o.podnazev))
        sb.append(",\"f\":[").append(telefon.joinToString(",") { "%.3f".format(java.util.Locale.ROOT, it) }).append("],\"m\":[")
        o.polozky.forEachIndexed { i, p ->
            if (i > 0) sb.append(',')
            val text = if (p.typ == Typ.CIZI || p.typ == Typ.MOJE || p.typ == Typ.KONTAKT || p.typ == Typ.VOLBA) preklady[p.text] ?: p.text else p.text
            sb.append("{\"t\":\"").append(p.typ.kod).append("\",\"x\":").append(q(text))
            if (p.misto.isNotEmpty()) sb.append(",\"l\":").append(q(p.misto))
            if (p.nazev.isNotEmpty()) sb.append(",\"a\":").append(q(p.nazev))
            sb.append('}')
        }
        return sb.append("]}").toString()
    }

    class Panel(val nazev: String, val podnazev: String, val telefon: FloatArray, val polozky: List<Polozka>)

    fun zJson(json: String): Panel? = runCatching {
        val m = MiniJson.parse(json) as? Map<*, *> ?: return null
        val f = (m["f"] as? List<*>)?.mapNotNull { (it as? Number)?.toFloat() }?.takeIf { it.size == 4 }?.toFloatArray()
            ?: floatArrayOf(0.55f, 0.2f, 0.8f, 0.9f)
        val pol = (m["m"] as? List<*>).orEmpty().mapNotNull { p ->
            val pm = p as? Map<*, *> ?: return@mapNotNull null
            val typ = Typ.values().firstOrNull { it.kod == pm["t"] } ?: return@mapNotNull null
            Polozka(typ, pm["x"] as? String ?: "", pm["l"] as? String ?: "", pm["a"] as? String ?: "")
        }
        Panel(m["n"] as? String ?: "", m["p"] as? String ?: "", f, pol)
    }.getOrNull()

    private fun q(s: String): String {
        val sb = StringBuilder("\"")
        for (ch in s) when {
            ch == '"' -> sb.append("\\\"")
            ch == '\\' -> sb.append("\\\\")
            ch == '\n' -> sb.append("\\n")
            ch < ' ' -> sb.append(' ')
            else -> sb.append(ch)
        }
        return sb.append('"').toString()
    }
}
