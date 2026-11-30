package cz.titulky.tv

/**
 * Jména postav, míst a gangů, která se nemají překládat (Google z nich jinak dělá nesmysly).
 *
 * Před překladem se každé jméno nahradí značkou (NXAQ, NXBQ…), kterou překladač nechá být,
 * a po překladu se jméno vrátí. Když značka v překladu chybí nebo je pokažená, vrátí se null
 * a věta se přeloží normálně bez ochrany – nic se neztratí.
 *
 * Seznam jmen je v šifrovaném slovníku (DataPravidel, oddíl jmena); tady je jen kód.
 */
object ChraneniJmen {

    /** Značky ze slovníku slangu, které se po překladu vrátí jako české slovo (ne doslovný překlad). */
    const val ZNACKA_PUSSY = "PussyCZ"
    const val ZNACKA_PUSSY_PALACE = "PussyPalaceCZ"
    private val NAHRADY = mapOf(ZNACKA_PUSSY to "piča", ZNACKA_PUSSY_PALACE to "Pussy Palace")

    /** Když značka projde překladem bez ochrany (záložní překlad), nahradit ji i tak. */
    fun dosad(text: String): String {
        var t = text
        for ((z, na) in NAHRADY) t = t.replace(Regex("(?i)" + z + "\\p{Ll}{0,4}"), na)
        return t
    }

    @Volatile private var JMENA: List<String> = emptyList()

    /**
     * Víceslovné názvy („Vice City“) bez ohledu na velikost písmen (titulky bývají i VELKÝMI);
     * jednoslovná jména jen přesně tak, jak jsou napsaná – „vice“ nebo „boobie“ v běžné větě
     * se dál normálně přeloží.
     */
    @Volatile private var vzory: List<Regex> = emptyList()
    private fun vytvorVzory(): List<Regex> = JMENA.map { j ->
        Regex((if (' ' in j) "(?iu)" else "") + "(?<![\\p{L}\\p{N}])" + Regex.escape(j) + "(?![\\p{L}\\p{N}])")
    } + listOf(
        // „the Keys“ (souostroví v Leonidě, „I live in the Keys“) – jen s velkým K po „the“; klíče („the keys“) se přeloží
        Regex("(?<=\\b[Tt]he )Keys(?![\\p{L}\\p{N}])")
    )

    /** Jednoslovná jména a části jmen (malými písmeny → správný zápis) pro titulky psané VELKÝMI. */
    @Volatile private var zapisJmen: Map<String, String> = emptyMap()
    private fun vytvorZapis(): Map<String, String> {
        val m = HashMap<String, String>()
        for (j in JMENA) if (!j.endsWith("CZ") && ' ' !in j && j.length >= 3) m.putIfAbsent(j.lowercase(), j)
        for (j in PostavyHry.vsechna) for (w in j.split(' ')) if (w.length >= 3) m.putIfAbsent(w.lowercase(), w)
        for ((j, _) in DataPravidel.dvojice("jmena.mluvci")) if (' ' !in j && j.length >= 7) m.putIfAbsent(j.lowercase(), j)
        for (bezne in DataPravidel.texty("jmena.bezne")) m.remove(bezne)
        return m
    }

    /** Obecní mluvčí („Local:“, „Stranger:“, „Staff Member:“) → česky; jména postav zůstanou. */
    @Volatile private var MLUVCI: Map<String, String> = emptyMap()
    /** Liší se nejvýš jedním písmenem (záměna, vynechání, přidání). */
    private fun jednaZmena(a: String, b: String): Boolean {
        if (a == b) return true
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0; var j = 0; var rozdil = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            if (++rozdil > 1) return false
            when {
                a.length > b.length -> i++
                a.length < b.length -> j++
                else -> { i++; j++ }
            }
        }
        return rozdil + (a.length - i) + (b.length - j) <= 1
    }

    fun mluvciCesky(jmeno: String): String {
        val j = jmeno.trim()
        // „Local“, „LOCAL“, „local“ → vždy „Místní“ (čtečka čte velikost písmen různě)
        MLUVCI[j]?.let { return it }
        MLUVCI.entries.firstOrNull { it.key.equals(j, ignoreCase = true) }?.let { return it.value }
        // chyba čtečky v jednom písmenu („Warker“ → Worker → Dělník), jen u delších a jednoznačných
        if (j.length >= 5) {
            val blizke = MLUVCI.entries.filter { kotlin.math.abs(it.key.length - j.length) <= 1 && jednaZmena(it.key.lowercase(), j.lowercase()) }
            blizke.singleOrNull()?.let { return it.value }
        }
        return jmeno
    }

    /** Seznamy ze šifrovaného slovníku (DataPravidel, oddíl jmena). */
    fun obnov() {
        MLUVCI = DataPravidel.dvojice("jmena.mluvci").toMap()
        JMENA = DataPravidel.texty("jmena.jmena").sortedByDescending { it.length }   // delší dřív („Leonida Keys“ před „Leonida“)
        vzory = if (JMENA.isEmpty()) emptyList() else vytvorVzory()
        zapisJmen = vytvorZapis()
    }

    /**
     * Čtečka občas přečte první písmeno jména jako podtržítko, svislou čáru nebo I/1 („_ucia:“, „|ason“, „Iucia“).
     * Když po výměně za správné písmeno vznikne známé jméno postavy nebo místa, opraví se; jiná slova zůstanou.
     */
    fun opravPrecteneJmeno(text: String): String =
        podobneJmeno(bezSmetiPredJmenem(opravZacatek(bezUtrzenehoJmena(text.replaceFirst(Regex("^[|¦]+\\s*(?=\\p{Lu})"), "")))))

    /** Čtečka uřízla začátek jména („Cop:“ → „p:“) – zbytek 1–2 malých písmen před dvojtečkou zahodit. */
    fun bezUtrzenehoJmena(text: String): String {
        // „ranger:“ → „Stranger:“, „ocal:“ → „Local:“ – konec známého mluvčího, jen když sedí na jediného
        Regex("^([a-z][a-z'’]{2,20}):").find(text)?.let { m ->
            val konec = m.groupValues[1]
            // celé známé jméno jen malým písmenem („ranger:“ = Ranger, strážník) → nedoplňovat
            MLUVCI.keys.firstOrNull { it.equals(konec, ignoreCase = true) }?.let { return it + text.substring(konec.length) }
            val kandidati = (MLUVCI.keys + zapisJmen.values).filter { it.length > konec.length && it.endsWith(konec, ignoreCase = true) && ' ' !in it }.distinct()
            kandidati.singleOrNull()?.let { return it + text.substring(konec.length) }
        }
        return text.replaceFirst(Regex("^[a-z]{1,2}:\\s+"), "")
    }

    /**
     * Jméno mluvčího přečtené s jedním chybným písmenem nebo bez apostrofu („Booble:“, „DreQuan:“)
     * → nejbližší známá postava („Boobie:“, „Dre'Quan:“). Jen před dvojtečkou a jen u jmen od 5 písmen.
     */
    fun podobneJmeno(text: String): String {
        val m = Regex("^([\\p{L}][\\p{L}'’]{4,20}):").find(text) ?: return text
        val precteno = m.groupValues[1]
        if (zapisJmen.containsKey(precteno.lowercase()) || PostavyHry.rod(precteno) != null) return text
        fun bez(x: String) = x.lowercase().replace("'", "").replace("’", "")
        val p = bez(precteno)
        val kandidati = zapisJmen.values.filter { it.length >= 5 && ' ' !in it }.distinct()
        val shoda = kandidati.firstOrNull { bez(it) == p }
            ?: kandidati.filter { vzdalenost(bez(it), p) == 1 }.singleOrNull()
            ?: return text
        return shoda + text.substring(m.groups[1]!!.range.last + 1)
    }

    /** Levenshteinova vzdálenost (počet změn písmen) – jen pro krátká jména. */
    private fun vzdalenost(a: String, b: String): Int {
        if (kotlin.math.abs(a.length - b.length) > 1) return 2
        var pred = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val ted = IntArray(b.length + 1); ted[0] = i
            for (j in 1..b.length) ted[j] = minOf(pred[j] + 1, ted[j - 1] + 1, pred[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            pred = ted
        }
        return pred[b.length]
    }

    /**
     * Smetí před jménem mluvčího: čtečka přečte ikonu nebo okraj jako „69“, „©“, „-“ („69 Jason: …“).
     * Krátký úsek z číslic a znaků před známým jménem s dvojtečkou se zahodí; jiné texty zůstanou.
     */
    fun bezSmetiPredJmenem(text: String): String {
        val m = Regex("^[^\\p{L}]{1,6}?\\s*([\\p{L}][\\p{L}'’ .-]{1,24}):").find(text) ?: return text
        val predJmenem = text.substring(0, m.groups[1]!!.range.first)
        // smetí musí být oddělené mezerou („69 Jason:“); „_ike“ bez mezery je chyba písmene, ne smetí
        if (predJmenem.isBlank() || predJmenem.any { it.isLetter() } || !predJmenem.last().isWhitespace()) return text
        val jmeno = m.groupValues[1].trim()
        val zname = jmeno.split(' ').any { zapisJmen.containsKey(it.lowercase()) } || PostavyHry.rod(jmeno) != null
        return if (zname) text.substring(m.groups[1]!!.range.first) else text
    }

    private fun opravZacatek(text: String): String =
        Regex("(?<![\\p{L}\\p{N}])([_|!\\[(1Il])([\\p{L}'’]{2,})(:?)").replace(text) { m ->
            val (znak, zbytek, dvojtecka) = m.destructured
            // písmeno I/l jen u jména mluvčího před dvojtečkou („Iucia:“), jinak by „like“ bylo „Mike“
            if (znak in "Il" && dvojtecka.isEmpty()) return@replace m.value
            if (zapisJmen.containsKey((znak + zbytek).lowercase())) return@replace m.value   // „Iris“ – už správně
            for (prvni in "LJI") {
                val jmeno = zapisJmen[(prvni + zbytek).lowercase()] ?: continue
                return@replace (if (zbytek.all { it.isUpperCase() }) jmeno.uppercase() else jmeno) + dvojtecka
            }
            m.value
        }

    /** „JASON“ → „Jason“; null = není známé jméno. */
    fun zapisJmena(slovo: String): String? = zapisJmen[slovo.lowercase()]

    /** Značka pro i-té jméno ve větě: NXAQ, NXBQ… (jen písmena – překladač je nechává být). */
    private fun znacka(i: Int) = "NX" + ('A' + i) + "Q"

    /** Text se značkami místo jmen + seznam schovaných jmen (prázdný = nic k ochraně). */
    fun chran(text: String): Pair<String, List<String>> {
        if (text.isBlank()) return text to emptyList()
        val schovana = mutableListOf<String>()
        var t = text
        for (r in vzory) {
            t = r.replace(t) { m ->
                if (schovana.size >= 20) m.value
                else { schovana += m.value; znacka(schovana.size - 1) }
            }
        }
        return t to schovana
    }

    /**
     * Vrátí jména do překladu. Překladač může ke značce přidat českou koncovku („NXAQu“, „NXAQ-u“) –
     * ta se zahodí. Když některá značka chybí, vrátí null (přeložit znovu bez ochrany).
     */
    fun obnov(preklad: String, schovana: List<String>): String? {
        var t = preklad
        schovana.forEachIndexed { i, jmeno ->
            val r = Regex("(?i)" + znacka(i) + "(?:-?\\p{Ll}{1,4})?(?![\\p{L}\\p{N}])")
            if (!r.containsMatchIn(t)) return null
            t = r.replace(t) { NAHRADY[jmeno] ?: jmeno }   // náhrada z lambdy se bere doslova
        }
        // zbylá cizí značka = překladač si něco vymyslel
        return if (Regex("NX[A-Z]Q").containsMatchIn(t)) null else t
    }
}
