package cz.titulky.tv

/**
 * Úprava českého překladu podle toho, kdo mluví (⚙ Nastavení → Překlad → Tykání a rod postav).
 *
 *  - rod: angličtina rod nemá („I was ready“), Google dává mužský. Mluví-li žena (Lucia: …),
 *    první osoba se převede na ženský tvar („byl jsem připravený“ → „byla jsem připravená“) a naopak,
 *  - tykání: Google často vyká („Máte to?“) – postavy ve hře si tykají („Máš to?“).
 *
 * Jsou to pravidla na nejčastější tvary, ne gramatika: co nepozná, nechá beze změny.
 */
internal object RodATykani {
    const val KLIC = "tykaniARod"
    /** Hranice slova i pro česká písmena (\\b v Javě bere jen ASCII písmena). */
    private const val B = "(?:(?<![\\p{L}])(?=\\p{L})|(?<=\\p{L})(?![\\p{L}]))"
    @Volatile var zapnuto = true

    /**
     * [anglicky] = původní věta: když mluví na víc lidí („you guys“, „all of you“), vykání je
     * množné číslo a nechá se („Jděte domů, všichni.“).
     */
    fun uprav(cesky: String, mluvci: String?, anglicky: String? = null, rod: PostavyHry.Rod? = PostavyHry.rod(mluvci)): String {
        if (!zapnuto || cesky.isBlank()) return cesky
        val vice = naViceLidi(anglicky, cesky)
        // angličtina je známá, mluví se na jednoho („you“ bez „guys/all“) → i „jste udělali“ je vykání jednomu
        val jednomu = !vice && anglicky != null && Regex("(?i)\\byou(?:'re|'ve|'d|'ll|r)?\\b").containsMatchIn(anglicky)
        val t = if (vice) cesky else tykani(cesky, jednomu)
        return jenRod(t, rod)
    }

    /** Jen rod mluvčího (bez tykání) – i pro hotové překlady z knihovny. */
    fun jenRod(cesky: String, rod: PostavyHry.Rod?): String {
        if (!zapnuto || cesky.isBlank()) return cesky
        return when (rod) {
            PostavyHry.Rod.ZENA -> naZenu(cesky)
            PostavyHry.Rod.MUZ -> naMuze(cesky)
            null -> cesky
        }
    }

    // ------------------------------------------------------------------ rod

    /** Slova na -l, která nejsou slovesa („jsem anděl“, „jsem v hotelu“ se nemění). */
    @Volatile private var NE_SLOVESA: Set<String> = emptySet()
    @Volatile private var MEZI = ""

    /**
     * Vzory skloňování podle rodu jsou v šifrovaném slovníku (oddíl „rod“), ne v kódu –
     * aby je kopie aplikace nedostala jako čitelný text. Kód je jen „motor“, který je použije.
     * Když chybí (bez klíče), rod se nemění.
     */
    @Volatile private var Z1: Regex? = null
    @Volatile private var Z2: Regex? = null
    @Volatile private var Z3: Regex? = null
    @Volatile private var Z4: Regex? = null
    @Volatile private var Z5: Regex? = null
    @Volatile private var Z6: Regex? = null
    @Volatile private var M1: Regex? = null
    @Volatile private var M2: Regex? = null
    @Volatile private var M3: Regex? = null
    @Volatile private var M4: Regex? = null
    @Volatile private var M5: Regex? = null

    /** Vzor ze slovníku: %B% a %MEZI% se nahradí; prázdný → null (pravidlo se přeskočí). */
    private fun vzor(klic: String): Regex? =
        DataPravidel.text(klic).takeIf { it.isNotEmpty() }?.let { Regex(it.replace("%B%", B).replace("%MEZI%", MEZI)) }

    private fun naZenu(text: String): String {
        var t = text
        // „byl jsem“, „řekl bych“ → „byla jsem“, „řekla bych“
        Z1?.let { t = it.replace(t) { m ->
            if (m.groupValues[1].lowercase() in NE_SLOVESA) m.value else zensky(m.groupValues[1]) + m.groupValues[2]
        } }
        // „jsem to udělal“, „bych se vrátil“ → „…la“
        Z2?.let { t = it.replace(t) { m ->
            val sloveso = m.groupValues[3]
            if (sloveso.lowercase() in NE_SLOVESA) m.value else "${m.groupValues[1]}${m.groupValues[2]} ${zensky(sloveso)}"
        } }
        // „jsem rád / sám“, „rád bych“ → „ráda / sama“
        Z3?.let { t = it.replace(t) { m -> m.groupValues[1] + m.groupValues[2] + zenskeRad(m.groupValues[3]) } }
        Z4?.let { t = it.replace(t) { m -> zenskeRad(m.groupValues[1]) + m.groupValues[2] } }
        // „jsem připravený / si jistý“ → „připravená / jistá“; i hovorově „připravenej“, „nasranej“
        Z5?.let { t = it.replace(t) { m -> m.groupValues[1] + m.groupValues[2] + m.groupValues[3] + "á" } }
        // „jsem unavená a ztracený“ → „… a ztracená“
        Z6?.let { t = it.replace(t) { m -> m.groupValues[1] + m.groupValues[2] + m.groupValues[3] + m.groupValues[4] + m.groupValues[5] + "á" } }
        return t
    }

    /** „byl“ → „byla“, „šel“ → „šla“ (přišel, odešel, našel…). */
    private fun zensky(sloveso: String) =
        if (sloveso.endsWith("šel", ignoreCase = true)) sloveso.dropLast(2) + "la" else sloveso + "a"

    /** „byla“ → „byl“, „šla“ → „šel“. */
    private fun muzsky(sloveso: String) =
        if (sloveso.endsWith("šla", ignoreCase = true)) sloveso.dropLast(2) + "el" else sloveso.dropLast(1)

    private fun zenskeRad(s: String) = when (s) { "rád" -> "ráda"; "Rád" -> "Ráda"; "sám" -> "sama"; "Sám" -> "Sama"; else -> s }

    /** Ženské tvary, které se u muže nemění (přivlastňovací apod.). */
    @Volatile private var NE_PRIDAVNA: Set<String> = emptySet()

    private fun naMuze(text: String): String {
        var t = text
        M1?.let { t = it.replace(t) { m -> muzsky(m.groupValues[1]) + m.groupValues[2] } }
        M2?.let { t = it.replace(t) { m -> "${m.groupValues[1]}${m.groupValues[2]} ${muzsky(m.groupValues[3])}" } }
        M3?.let { t = it.replace(t) { m -> m.groupValues[1] + m.groupValues[2] + muzskeRad(m.groupValues[3]) } }
        M4?.let { t = it.replace(t) { m -> muzskeRad(m.groupValues[1]) + m.groupValues[2] } }
        // „jsem připravená“ → „připravený“ (jen typické koncovky příčestí a přídavných jmen)
        M5?.let { t = it.replace(t) { m ->
            if ((m.groupValues[3] + "á").lowercase() in NE_PRIDAVNA) m.value
            else m.groupValues[1] + m.groupValues[2] + m.groupValues[3] + "ý"
        } }
        return t
    }

    private fun muzskeRad(s: String) = when (s) { "ráda" -> "rád"; "Ráda" -> "Rád"; "sama" -> "sám"; "Sama" -> "Sám"; else -> s }

    // ------------------------------------------------------------------ tykání

    /** Vykání → tykání: celá slova (malým písmenem; velké první písmeno se zachová). */
    @Volatile private var SLOVA: Map<String, String> = emptyMap()
    /** Zájmeno po předložce má jiný tvar („pro vás“ → „pro tebe“, „o vás“ → „o tobě“). */
    @Volatile private var PREDLOZKY: List<Pair<String, String>> = emptyList()

    @Volatile private var VICE_EN: Regex? = null
    @Volatile private var VICE_CS: Regex? = null

    /** Mluví se na víc lidí? */
    fun naViceLidi(anglicky: String?, cesky: String): Boolean =
        (anglicky != null && VICE_EN?.containsMatchIn(anglicky) == true) || VICE_CS?.containsMatchIn(cesky) == true

    /** Seznamy ze šifrovaného slovníku (DataPravidel, oddíl tykani). */
    fun obnov() {
        NE_SLOVESA = DataPravidel.texty("tykani.ne_slovesa").toSet()
        NE_PRIDAVNA = DataPravidel.texty("tykani.ne_pridavna").toSet()
        NE_SLOVESA_TE = DataPravidel.texty("tykani.ne_slovesa_te").toSet()
        SLOVA = DataPravidel.dvojice("tykani.slova").toMap()
        PREDLOZKY = DataPravidel.dvojice("tykani.predlozky")
        KONCOVKY = DataPravidel.dvojice("tykani.koncovky")
        MEZI = DataPravidel.text("tykani.mezi").takeIf { it.isNotEmpty() }?.let { "(?:\\s+(?:$it))*" } ?: ""
        VICE_EN = DataPravidel.text("tykani.vice_en").takeIf { it.isNotEmpty() }?.let { Regex("(?i)\\b($it)\\b") }
        VICE_CS = DataPravidel.text("tykani.vice_cs").takeIf { it.isNotEmpty() }?.let { Regex("(?iu)" + B + "($it)" + B) }
        // vzory skloňování (až po MEZI – vzor() ho dosazuje)
        Z1 = vzor("rod.z1"); Z2 = vzor("rod.z2"); Z3 = vzor("rod.z3"); Z4 = vzor("rod.z4"); Z5 = vzor("rod.z5"); Z6 = vzor("rod.z6")
        M1 = vzor("rod.m1"); M2 = vzor("rod.m2"); M3 = vzor("rod.m3"); M4 = vzor("rod.m4"); M5 = vzor("rod.m5")
    }

    /** Slova na -li, která nejsou příčestí. */
    private val NE_PRICESTI = setOf("jestli", "zdali", "kdeli", "pokudli", "chceli", "lili", "mali", "ali",
        "kvůli", "chvíli", "vůli", "posteli", "soli", "holi", "oceli", "neli", "dáli", "dali")

    /** „kvůli“, „chvíli“, „cokoli“, „kdykoli“… nejsou příčestí – nepřevádět na „-l“. */
    private fun nePricesti(slovo: String): Boolean {
        val s = slovo.lowercase()
        return s in NE_PRICESTI || s.endsWith("koli") || s.endsWith("koli")
    }

    /** Příčestí do jednotného čísla: „dělali“ → „dělal“, „odešli“ → „odešel“, „přišli“ → „přišel“. */
    private fun jednotne(kmen: String): String = if (kmen.endsWith("š")) kmen + "el" else kmen + "l"

    private val slovoRegex = Regex("(?<![\\p{L}])(\\p{L}+)(?![\\p{L}])")

    private fun tykani(text: String, jednomu: Boolean = false): String {
        var t = text
        for ((z, na) in PREDLOZKY) t = Regex("(?iu)(?<![\\p{L}])" + Regex.escape(z) + "(?![\\p{L}])").replace(t) { m -> sVelikosti(m.value, na) }
        // „vás“ samo (vidím vás) → „tě“, „Vy“ → „Ty“
        t = Regex("(?<![\\p{L}])([Vv])ás(?![\\p{L}])").replace(t) { m -> if (m.groupValues[1] == "V") "Tě" else "tě" }
        t = Regex("(?<![\\p{L}])([Vv])y(?![\\p{L}])").replace(t) { m -> if (m.groupValues[1] == "V") "Ty" else "ty" }
        // „jste“ nechat u množného čísla („jste udělali“ = víc lidí)
        t = slovoRegex.replace(t) { m ->
            val s = m.value
            val na = SLOVA[s.lowercase()] ?: return@replace s
            if (s.lowercase() == "jste" && !jednomu && mnozne(t, m.range)) s else sVelikosti(s, na)
        }
        t = koncovky(t)
        // „Měli byste“ → „Měli bys“ → „Měl bys“ (příčestí do jednotného čísla)
        t = Regex("(?<![\\p{L}])(\\p{L}{2,})li (bys|jsi)(?![\\p{L}])").replace(t) { m ->
            if (nePricesti(m.groupValues[1] + "li")) m.value else jednotne(m.groupValues[1]) + " " + m.groupValues[2]
        }
        // „jsi připraveni“ → „jsi připravený“ (přídavné jméno po převodu z množného čísla)
        t = Regex("(?<![\\p{L}])([Jj]si\\s+)(\\p{L}{3,}(?:en|an|t))i(?![\\p{L}])").replace(t) { m -> m.groupValues[1] + m.groupValues[2] + "ý" }
        if (jednomu) {
            // „jsi se skousli a přemýšleli“ → „jsi se skousl a přemýšlel“ (příčestí do jednotného čísla, jen blízko „jsi/bys“)
            t = Regex("(?<![\\p{L}])([Jj]si|[Bb]ys|[Aa]bys|[Kk]dybys)((?:\\s+\\p{L}+){0,4}?)\\s+(\\p{L}{2,})li(?![\\p{L}])").replace(t) { m ->
                if (nePricesti(m.groupValues[3] + "li")) m.value
                else m.groupValues[1] + m.groupValues[2] + " " + jednotne(m.groupValues[3])
            }
            // „… a přemýšleli“ ve stejné větě za „jsi/bys“ → „a přemýšlel“
            t = Regex("(?<![\\p{L}])(?:[Jj]si|[Aa]?[Bb]ys)(?![\\p{L}])[^.!?]*").replace(t) { veta ->
                Regex("(\\s+a\\s+)(\\p{L}{2,})li(?![\\p{L}])").replace(veta.value) { m ->
                    if (nePricesti(m.groupValues[2] + "li")) m.value else m.groupValues[1] + jednotne(m.groupValues[2])
                }
            }
        }
        // „abys se / bys si / kdybys se“ → „aby ses / by sis / kdyby ses“
        t = Regex("(?<![\\p{L}])([Aa]|[Kk]dy)?([Bb])ys (s)([ei])(?![\\p{L}])").replace(t) { m ->
            m.groupValues[1] + m.groupValues[2] + "y " + m.groupValues[3] + (if (m.groupValues[4] == "e") "es" else "is")
        }
        return t
    }

    /** Je v okolí „jste“ příčestí množného čísla (-li, -ly)? */
    /**
     * Slovesa, která nejsou v seznamu: podle koncovky 2. osoby množného čísla.
     * Rozkaz („vydejte“ → „vydej“, „važte“ → „važ“, „vezměte“ → „vezmi“) a přítomný čas („hledáte“ → „hledáš“,
     * „jedete“ → „jedeš“). Jen slova od 5 písmen a malým písmenem nebo na začátku věty – jména („Kate“) zůstanou.
     */
    @Volatile private var KONCOVKY: List<Pair<String, String>> = emptyList()
    @Volatile private var NE_SLOVESA_TE: Set<String> = emptySet()

    private fun koncovky(text: String): String = slovoRegex.replace(text) { m ->
        val s = m.value
        val male = s.lowercase()
        if (male.length < 5 || male in NE_SLOVESA_TE || !male.endsWith("te")) return@replace s
        val zacatekVety = m.range.first == 0 || Regex("[.!?…:]\\s*$").containsMatchIn(text.substring(0, m.range.first))
        if (s[0].isUpperCase() && !zacatekVety) return@replace s
        if (male == "jste") return@replace s
        val (z, na) = KONCOVKY.firstOrNull { male.endsWith(it.first) } ?: return@replace s
        sVelikosti(s, male.dropLast(z.length) + na)
    }

    private fun mnozne(text: String, kde: IntRange): Boolean {
        val okoli = text.substring((kde.first - 25).coerceAtLeast(0), (kde.last + 25).coerceAtMost(text.length - 1) + 1)
        return Regex("\\p{L}{2,}(?:li|ly)(?![\\p{L}])").containsMatchIn(okoli)
    }

    private fun sVelikosti(puvodni: String, nahrada: String) =
        if (puvodni.firstOrNull()?.isUpperCase() == true) nahrada.replaceFirstChar { it.uppercaseChar() } else nahrada
}
