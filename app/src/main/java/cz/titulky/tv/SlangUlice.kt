package cz.titulky.tv

/**
 * Pouliční slang (GTA 6, Florida/Miami, rap) → obyčejná angličtina, ještě PŘED překladem.
 *
 * Proč před překladem: překladač pak dostane celou normální anglickou větu a česky ji poskládá
 * sám (pády, rod, slovosled). Náhrada až v češtině by věty rozbíjela („Nebuď taková srab“).
 *
 * Pravidla seznamu:
 *  - jen fráze a jednoznačná slova; slovo s běžným významem (bet, cap, whip, plug, heat…)
 *    jen v typickém spojení nebo jako samostatná odpověď, ať se nekazí normální věty,
 *  - náhrada je obyčejná angličtina, kterou překladač zná,
 *  - delší fráze jsou nahoře (zpracují se dřív než jejich kratší části).
 *
 * Seznamy jsou vlastní práce PlayCaption a jsou v šifrovaném slovníku (DataPravidel, oddíl slang_ulice);
 * tady je jen kód, který je použije. Bez slovníku se slang neupravuje.
 */
object SlangUlice {

    /** ⚙ Nastavení → Slovník slangu (vypnuto = text jde do překladače beze změny slangu). */
    @Volatile var zapnuto = true
    const val KLIC = "slovnikSlangu"

    /** Fráze nebo slovo kdekoli ve větě (bez ohledu na velikost písmen). */
    @Volatile private var FRAZE: List<Pair<String, String>> = emptyList()

    /** Slovo jen v typickém spojení (samo má i běžný význam). `$1` = zachované slovo před ním. */
    @Volatile private var SPOJENI: List<Pair<String, String>> = emptyList()

    /** Slovo, které je slangem jen jako celá odpověď („Bet.“ = „Jasně.“). */
    @Volatile private var ODPOVED: List<Pair<String, String>> = emptyList()

    // slovo nesmí být částí spojení se spojovníkem („Bae-Luxe“, „pussy-whipped“)
    private const val PRED = "(?<![\\p{L}\\p{N}'])(?<!\\p{L}-)"
    private const val ZA = "(?![\\p{L}\\p{N}])(?!-\\p{L})"

    /** „pussy“ ve smyslu ženského přirození → značka, kterou ochrana jmen vrátí jako české slovo. */
    @Volatile private var SEXUALNI: Regex? = null
    /** Název podniku – nesmí se změnit na „coward“. */
    private val PUSSY_PALACE = Regex("(?i)${PRED}pussy palace$ZA")

    @Volatile private var frazeRegex: List<Pair<Regex, String>> = emptyList()
    @Volatile private var spojeniRegex: List<Pair<Regex, String>> = emptyList()
    @Volatile private var odpovedRegex: List<Pair<Regex, String>> = emptyList()

    /** Seznamy ze šifrovaného slovníku (DataPravidel, oddíl slang_ulice). */
    fun obnov() {
        FRAZE = DataPravidel.dvojice("slang_ulice.fraze")
        SPOJENI = DataPravidel.dvojice("slang_ulice.spojeni")
        ODPOVED = DataPravidel.dvojice("slang_ulice.odpoved")
        SEXUALNI = DataPravidel.text("slang_ulice.sexualni").takeIf { it.isNotEmpty() }
            ?.let { Regex("(?i)$PRED($it) pussy$ZA") }
        frazeRegex = FRAZE.map { (z, na) -> Regex("(?i)" + PRED + Regex.escape(z) + ZA) to na }
        spojeniRegex = SPOJENI.map { (z, na) -> Regex("(?i)$PRED$z$ZA") to na }
        odpovedRegex = ODPOVED.map { (z, na) ->
            Regex("(?i)^\\s*" + Regex.escape(z) + "\\s*[.!]*\\s*$") to na
        }
    }

    /** Velké první písmeno zůstane velké. */
    private fun sVelikosti(puvodni: String, nahrada: String): String =
        if (puvodni.firstOrNull()?.isUpperCase() == true && nahrada.isNotEmpty())
            nahrada.replaceFirstChar { it.uppercaseChar() } else nahrada

    fun uprav(text: String): String {
        if (!zapnuto || text.isBlank()) return text
        for ((r, na) in odpovedRegex) if (r.matches(text)) return na
        var t = text
        t = PUSSY_PALACE.replace(t, ChraneniJmen.ZNACKA_PUSSY_PALACE)
        SEXUALNI?.let { r -> t = r.replace(t) { m -> m.groupValues[1] + " " + ChraneniJmen.ZNACKA_PUSSY } }
        for ((r, na) in frazeRegex) t = r.replace(t) { m -> sVelikosti(m.value, na) }
        for ((r, na) in spojeniRegex) t = r.replace(t) { m ->
            var v = na
            m.groupValues.drop(1).forEachIndexed { i, g -> v = v.replace("$" + (i + 1), g) }
            sVelikosti(m.value, v)
        }
        // „broke-ass car“ → „broke car“ (zesilující „-ass“ překladač plete)
        t = t.replace(Regex("(?i)(?<=\\p{L})-ass(?![\\p{L}])"), "")
        return t
    }
}
