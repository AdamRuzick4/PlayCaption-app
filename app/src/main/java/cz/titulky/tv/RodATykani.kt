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
    fun uprav(cesky: String, mluvci: String?, anglicky: String? = null): String {
        if (!zapnuto || cesky.isBlank()) return cesky
        var t = if (naViceLidi(anglicky, cesky)) cesky else tykani(cesky)
        when (PostavyHry.rod(mluvci)) {
            PostavyHry.Rod.ZENA -> t = naZenu(t)
            PostavyHry.Rod.MUZ -> t = naMuze(t)
            null -> {}
        }
        return t
    }

    // ------------------------------------------------------------------ rod

    /** Slova na -l, která nejsou slovesa („jsem anděl“, „jsem v hotelu“ se nemění). */
    private val NE_SLOVESA = setOf(
        "anděl", "cíl", "hotel", "kostel", "model", "styl", "sval", "kanál", "generál", "materiál", "ideál",
        "signál", "kapitál", "festival", "idol", "alkohol", "metal", "ďábel", "učitel", "přítel", "nepřítel",
        "ředitel", "obyvatel", "spasitel", "šampion", "orel", "kozel", "sokol", "stůl", "dál", "dl", "il"
    )
    private val MEZI = "(?:\\s+(?:se|si|to|ti|tě|mu|jí|ho|je|jim|tam|tu|tady|už|ještě|taky|také|nikdy|vždycky|jen|fakt|asi|prostě|zrovna|dneska|včera|ti|vám|tebe|tobě|mi|vás|nic|toho|tomu|tím|tak|moc|hrozně|úplně|fakt|tam|teď))*"

    private fun naZenu(text: String): String {
        var t = text
        // „byl jsem“, „řekl bych“ → „byla jsem“, „řekla bych“
        t = Regex("(?iu)$B(\\p{L}+l)(\\s+(?:jsem|bych))$B").replace(t) { m ->
            if (m.groupValues[1].lowercase() in NE_SLOVESA) m.value else zensky(m.groupValues[1]) + m.groupValues[2]
        }
        // „jsem to udělal“, „bych se vrátil“ → „…la“
        t = Regex("(?iu)$B(jsem|bych)($MEZI)\\s+(\\p{L}+l)$B").replace(t) { m ->
            val sloveso = m.groupValues[3]
            if (sloveso.lowercase() in NE_SLOVESA) m.value else "${m.groupValues[1]}${m.groupValues[2]} ${zensky(sloveso)}"
        }
        // „jsem rád / sám“, „rád bych“ → „ráda / sama“
        t = Regex("(?iu)$B(jsem|budu|bych)($MEZI\\s+)(rád|sám)$B").replace(t) { m ->
            m.groupValues[1] + m.groupValues[2] + zenskeRad(m.groupValues[3])
        }
        t = Regex("(?iu)$B(rád|sám)(\\s+(?:jsem|bych|budu))$B").replace(t) { m -> zenskeRad(m.groupValues[1]) + m.groupValues[2] }
        // „jsem připravený / si jistý“ → „připravená / jistá“
        t = Regex("(?iu)$B(jsem|budu)($MEZI\\s+)(\\p{L}{3,})ý$B")
            .replace(t) { m -> m.groupValues[1] + m.groupValues[2] + m.groupValues[3] + "á" }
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
    private val NE_PRIDAVNA = setOf("má", "tvá", "svá", "naše", "vaše", "jejich", "ta", "taková")

    private fun naMuze(text: String): String {
        var t = text
        t = Regex("(?iu)$B(\\p{L}+la)(\\s+(?:jsem|bych))$B").replace(t) { m -> muzsky(m.groupValues[1]) + m.groupValues[2] }
        t = Regex("(?iu)$B(jsem|bych)($MEZI)\\s+(\\p{L}+la)$B").replace(t) { m ->
            "${m.groupValues[1]}${m.groupValues[2]} ${muzsky(m.groupValues[3])}"
        }
        t = Regex("(?iu)$B(jsem|budu|bych)($MEZI\\s+)(ráda|sama)$B").replace(t) { m ->
            m.groupValues[1] + m.groupValues[2] + muzskeRad(m.groupValues[3])
        }
        t = Regex("(?iu)$B(ráda|sama)(\\s+(?:jsem|bych|budu))$B").replace(t) { m -> muzskeRad(m.groupValues[1]) + m.groupValues[2] }
        // „jsem připravená“ → „připravený“ (jen typické koncovky příčestí a přídavných jmen)
        t = Regex("(?iu)$B(jsem|budu)($MEZI\\s+)(\\p{L}{3,}(?:en|an|n|t|v|l))á$B")
            .replace(t) { m ->
                if ((m.groupValues[3] + "á").lowercase() in NE_PRIDAVNA) m.value
                else m.groupValues[1] + m.groupValues[2] + m.groupValues[3] + "ý"
            }
        return t
    }

    private fun muzskeRad(s: String) = when (s) { "ráda" -> "rád"; "Ráda" -> "Rád"; "sama" -> "sám"; "Sama" -> "Sám"; else -> s }

    // ------------------------------------------------------------------ tykání

    /** Vykání → tykání: celá slova (malým písmenem; velké první písmeno se zachová). */
    private val SLOVA = mapOf(
        "jste" to "jsi", "máte" to "máš", "chcete" to "chceš", "můžete" to "můžeš", "musíte" to "musíš",
        "víte" to "víš", "budete" to "budeš", "děláte" to "děláš", "jdete" to "jdeš", "myslíte" to "myslíš",
        "potřebujete" to "potřebuješ", "mluvíte" to "mluvíš", "vidíte" to "vidíš", "rozumíte" to "rozumíš",
        "znáte" to "znáš", "říkáte" to "říkáš", "dáte" to "dáš", "uděláte" to "uděláš", "byste" to "bys",
        "slyšíte" to "slyšíš", "pamatujete" to "pamatuješ", "jedete" to "jedeš", "pojedete" to "pojedeš",
        "půjdete" to "půjdeš", "děkujete" to "děkuješ", "chybíte" to "chybíš", "vypadáte" to "vypadáš",
        "zkoušíte" to "zkoušíš", "hledáte" to "hledáš", "čekáte" to "čekáš", "věříte" to "věříš",
        "děláte" to "děláš", "zvládnete" to "zvládneš", "dostanete" to "dostaneš", "přinesete" to "přineseš",
        // rozkazy
        "pojďte" to "pojď", "počkejte" to "počkej", "podívejte" to "podívej", "dejte" to "dej", "jděte" to "jdi",
        "stůjte" to "stůj", "přestaňte" to "přestaň", "poslouchejte" to "poslouchej", "řekněte" to "řekni",
        "sedněte" to "sedni", "běžte" to "běž", "zastavte" to "zastav", "vezměte" to "vezmi", "nechte" to "nech",
        "držte" to "drž", "zůstaňte" to "zůstaň", "pomozte" to "pomoz", "uklidněte" to "uklidni",
        "vypadněte" to "vypadni", "zmlkněte" to "zmlkni", "dívejte" to "dívej", "mlčte" to "mlč",
        "promiňte" to "promiň", "odpusťte" to "odpusť", "věřte" to "věř", "buďte" to "buď", "mějte" to "měj",
        "zavolejte" to "zavolej", "jeďte" to "jeď", "nastupte" to "nastup", "vystupte" to "vystup",
        "otevřete" to "otevři", "zavřete" to "zavři", "ukažte" to "ukaž", "vraťte" to "vrať", "utečte" to "uteč",
        "střílejte" to "střílej", "schovejte" to "schovej", "sledujte" to "sleduj", "hýbejte" to "hýbej",
        "zamyslete" to "zamysli", "pošlete" to "pošli", "vyšlete" to "vyšli", "přijďte" to "přijď", "najděte" to "najdi",
        "pusťte" to "pusť", "jezte" to "jez", "pijte" to "pij", "lezte" to "lez", "přestaňte" to "přestaň",
        // zájmena
        "vám" to "ti", "váš" to "tvůj", "vaše" to "tvoje", "vašeho" to "tvého", "vašemu" to "tvému",
        "vaši" to "tvoji", "vašich" to "tvých", "vaším" to "tvým", "vámi" to "tebou"
    )
    /** Zájmeno po předložce má jiný tvar („pro vás“ → „pro tebe“, „o vás“ → „o tobě“). */
    private val PREDLOZKY = listOf(
        "pro vás" to "pro tebe", "od vás" to "od tebe", "u vás" to "u tebe", "bez vás" to "bez tebe",
        "do vás" to "do tebe", "kvůli vám" to "kvůli tobě", "k vám" to "k tobě", "o vás" to "o tobě",
        "na vás" to "na tebe", "za vás" to "za tebe", "s vámi" to "s tebou", "před vámi" to "před tebou",
        "z vás" to "z tebe", "kolem vás" to "kolem tebe", "vedle vás" to "vedle tebe", "proti vám" to "proti tobě",
        "po vás" to "po tobě", "nad vámi" to "nad tebou", "pod vámi" to "pod tebou", "ve vás" to "v tobě"
    )

    private val VICE_EN = Regex("(?i)\\b(you guys|you two|you three|you both|both of you|all of you|you all|y'?all|you people|you boys|you girls|you ladies|you lot|you fellas|you kids|one of you|each of you|any of you|none of you|some of you|everybody|everyone|guys|fellas|folks|gentlemen|ladies)\\b")
    private val VICE_CS = Regex("(?iu)" + B + "(vy dva|vy tři|vy oba|vy všichni|vy lidi|vy kluci|vás oba|vás dva|vás všechny|všichni|lidi|kluci|chlapi|holky|děcka|pánové|dámy)" + B)

    /** Mluví se na víc lidí? */
    fun naViceLidi(anglicky: String?, cesky: String): Boolean =
        (anglicky != null && VICE_EN.containsMatchIn(anglicky)) || VICE_CS.containsMatchIn(cesky)

    private val slovoRegex = Regex("(?<![\\p{L}])(\\p{L}+)(?![\\p{L}])")

    private fun tykani(text: String): String {
        var t = text
        for ((z, na) in PREDLOZKY) t = Regex("(?iu)(?<![\\p{L}])" + Regex.escape(z) + "(?![\\p{L}])").replace(t) { m -> sVelikosti(m.value, na) }
        // „vás“ samo (vidím vás) → „tě“, „Vy“ → „Ty“
        t = Regex("(?<![\\p{L}])([Vv])ás(?![\\p{L}])").replace(t) { m -> if (m.groupValues[1] == "V") "Tě" else "tě" }
        t = Regex("(?<![\\p{L}])([Vv])y(?![\\p{L}])").replace(t) { m -> if (m.groupValues[1] == "V") "Ty" else "ty" }
        // „jste“ nechat u množného čísla („jste udělali“ = víc lidí)
        t = slovoRegex.replace(t) { m ->
            val s = m.value
            val na = SLOVA[s.lowercase()] ?: return@replace s
            if (s.lowercase() == "jste" && mnozne(t, m.range)) s else sVelikosti(s, na)
        }
        t = koncovky(t)
        // „Měli byste“ → „Měli bys“ → „Měl bys“ (příčestí do jednotného čísla)
        t = Regex("(?<![\\p{L}])(\\p{L}{2,})li (bys|jsi)(?![\\p{L}])").replace(t) { m -> m.groupValues[1] + "l " + m.groupValues[2] }
        return t
    }

    /** Je v okolí „jste“ příčestí množného čísla (-li, -ly)? */
    /**
     * Slovesa, která nejsou v seznamu: podle koncovky 2. osoby množného čísla.
     * Rozkaz („vydejte“ → „vydej“, „važte“ → „važ“, „vezměte“ → „vezmi“) a přítomný čas („hledáte“ → „hledáš“,
     * „jedete“ → „jedeš“). Jen slova od 5 písmen a malým písmenem nebo na začátku věty – jména („Kate“) zůstanou.
     */
    private val KONCOVKY = listOf(
        "ejte" to "ej", "ujte" to "uj", "ijte" to "ij", "lte" to "l", "ňte" to "ň", "ďte" to "ď", "ťte" to "ť",
        "žte" to "ž", "čte" to "č", "šte" to "š", "řte" to "ř", "zte" to "z", "ěte" to "i",
        "ujete" to "uješ", "áte" to "áš", "íte" to "íš", "ete" to "eš"
    )
    private val NE_SLOVESA_TE = setOf("kdekoliv", "ještě", "taste", "paste", "waste", "delete", "minute", "suite", "elite",
        // 3. osoba „zamete“, „smete“ (ne vykání)
        "zamete", "smete", "vymete", "rozmete", "uplete", "splete", "zaplete", "kvete")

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
