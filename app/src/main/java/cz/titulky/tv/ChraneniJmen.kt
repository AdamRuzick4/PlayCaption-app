package cz.titulky.tv

/**
 * Jména postav, míst a gangů, která se nemají překládat (Google z nich jinak dělá nesmysly).
 *
 * Před překladem se každé jméno nahradí značkou (NXAQ, NXBQ…), kterou překladač nechá být,
 * a po překladu se jméno vrátí. Když značka v překladu chybí nebo je pokažená, vrátí se null
 * a věta se přeloží normálně bez ochrany – nic se neztratí.
 *
 * Seznam je jen z veřejně oznámených jmen (oficiální web Rockstaru, potvrzené gangy).
 * Doplňuj podle fotek, kde se jméno přeložilo špatně.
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

    private val JMENA = listOf(
        // GTA 6 – místa (rockstargames.com/VI)
        "Leonida Penitentiary", "Leonida Keys", "Leonida", "Vice City", "Vice Beach", "Vice-Dale",
        "Grassrivers", "Port Gellhorn", "Ambrosia", "Mount Kalaga", "Ocean Beach", "Little Cuba",
        "VC Port", "Key Lento", "Leonard County", "Mariana County", "Tisha-Wocka",
        // GTA 6 – aplikace, firmy a místa ze hry (přehledy pojmů, egamers.io)
        "Mile Zero Air Station", "Scooter Bros", "Jack of Hearts", "BuckMe", "RydeMe", "WAiNK", "Snapmatic",
        "Peekhole", "LifeInvader", "Bleeter", "Fruit Pay", "WhatUp", "VCIA",
        // GTA 6 – další místa a podniky, které Google překládal jako běžná slova („Final Chapter“ → „závěrečná kapitola“)
        "Final Chapter", "Washington Beach", "Hamlet", "Waning Sands", "Pelican Valley", "Peacock Bay", "Kitty Litter",
        "Thrillbilly Mud", "Decor District", "Buckskin Swamp", "Emerald Springs", "Leaf Links", "Rusty Anchor",
        // GTA 6 – čtvrti, ostrovy a zátoky Leonidy (přehledy map beebom.com, gtaintel.com); hlavně ty z běžných slov
        "Tortoise Lake", "Venetian Islands", "Little Haiti", "Vice Point", "South Beach", "North Vice Ave",
        "Riquezas Keys", "Permit Keys", "Maroon Key", "Abismo Key", "Shoeless Keys", "Corsair Key", "Outer Keys",
        "Goose Key", "Bobcat Key", "Bobcat Bight", "Catalan Key", "Gloriana Key", "Crude Islands", "Wild Hog Point",
        "Starfish Island", "Waxman Island", "Manifest Canyon", "Gullet Marsh", "Wetman Bay", "Frogswater", "Southwind",
        "Belpoint", "Farm Fix", "Capri Sound", "Borrachero Sound", "Gambit Bay", "Peregrine Bay", "Partridge Bay",
        "Featherstone Islands", "Zephyr Islands", "Frampton Islands", "Draper Island", "Hyde Island", "Dalton Island",
        "Rialto Islands", "Tequesta Retreat", "Stockyard", "Crosstown", "Southside", "Bayside", "Rockridge",
        "El Joven Blvd", "Jay-son",
        // značky ze slovníku slangu (vrátí se jako české slovo)
        ZNACKA_PUSSY_PALACE, ZNACKA_PUSSY,
        // GTA 6 – gangy a skupiny
        "Final Chapter MC", "PTT Youngin\$", "San4San", "Only Raw Records", "Real Dimez",
        // GTA 6 – postavy
        "Jason Duval", "Lucia Caminos", "Cal Hampton", "Boobie Ike", "Dre'Quan Priest",
        "Raul Bautista", "Brian Heder", "Jason", "Lucia", "Boobie", "Dre'Quan", "Raul", "Brian"
    ).sortedByDescending { it.length }   // delší dřív („Leonida Keys“ před „Leonida“)

    /**
     * Víceslovné názvy („Vice City“) bez ohledu na velikost písmen (titulky bývají i VELKÝMI);
     * jednoslovná jména jen přesně tak, jak jsou napsaná – „vice“ nebo „boobie“ v běžné větě
     * se dál normálně přeloží.
     */
    private val vzory = JMENA.map { j ->
        Regex((if (' ' in j) "(?iu)" else "") + "(?<![\\p{L}\\p{N}])" + Regex.escape(j) + "(?![\\p{L}\\p{N}])")
    } + listOf(
        // „the Keys“ (souostroví v Leonidě, „I live in the Keys“) – jen s velkým K po „the“; klíče („the keys“) se přeloží
        Regex("(?<=\\b[Tt]he )Keys(?![\\p{L}\\p{N}])")
    )

    /** Jednoslovná jména a části jmen (malými písmeny → správný zápis) pro titulky psané VELKÝMI. */
    private val zapisJmen: Map<String, String> by lazy {
        val m = HashMap<String, String>()
        for (j in JMENA) if (!j.endsWith("CZ") && ' ' !in j && j.length >= 3) m.putIfAbsent(j.lowercase(), j)
        for (j in PostavyHry.vsechna) for (w in j.split(' ')) if (w.length >= 3) m.putIfAbsent(w.lowercase(), w)
        for (bezne in listOf("dunk", "iris", "scarlet", "fruit", "pay", "jack", "hearts", "bros", "zero", "air", "station", "mile", "real", "only", "raw", "records", "final", "chapter", "port", "key", "mount", "beach", "ocean", "little", "county", "keys")) m.remove(bezne)
        m
    }

    /**
     * Čtečka občas přečte první písmeno jména jako podtržítko, svislou čáru nebo I/1 („_ucia:“, „|ason“, „Iucia“).
     * Když po výměně za správné písmeno vznikne známé jméno postavy nebo místa, opraví se; jiná slova zůstanou.
     */
    fun opravPrecteneJmeno(text: String): String = podobneJmeno(bezSmetiPredJmenem(opravZacatek(text)))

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
