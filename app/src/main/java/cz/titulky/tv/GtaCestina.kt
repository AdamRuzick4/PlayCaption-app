package cz.titulky.tv

import android.content.Context

/**
 * GTA Fans Čeština – překladový modul PlayCaption (⚙ Nastavení → Překlad → GTA Fans Čeština).
 *
 * Data jsou v assets/gtafans/cestina_gta.json (vlastní slovník, žádné texty ze hry), takže se dají
 * rozšiřovat bez změny kódu. Pořadí při překladu jedné repliky:
 *
 *  1. [opravOcr]       – typické chyby čtení („wiII“ → „will“, ’ → ')
 *  2. [prima]          – krátká replika rovnou česky, bez překladače („Hell yeah!“ → „Kurva jo!“)
 *  3. [predPrekladem]  – tón („cold as fuck“) a slang do obyčejné angličtiny („packing heat“ → „carrying a gun“)
 *  4. překladač (Google…)
 *  5. [poPrekladu]     – opravy doslovných chyb překladače („domácí kluk“ → „kámoš“)
 *
 * Pravidla se kompilují jednou; u každého je i rychlý předfiltr (hledané slovo), takže regex
 * se spouští jen u vět, kde slovo opravdu je.
 */
internal object GtaCestina {
    const val KLIC = "gtaFansCestina"
    const val SOUBOR = "gtafans/cestina_gta.json"

    @Volatile var zapnuto = true
    @Volatile private var data: Data? = null

    private class Pravidlo(val id: String, val vzor: Regex, val na: String, val predfiltr: String?)
    private class Data(
        val ocr: List<Pravidlo>, val ton: List<Pravidlo>, val slang: List<Pravidlo>,
        val repliky: Map<String, String>, val poPrekladu: List<Pravidlo>, val verze: Int
    )

    val nacteno get() = data != null
    val pocet get() = data?.let { it.slang.size + it.repliky.size + it.ton.size + it.ocr.size + it.poPrekladu.size } ?: 0

    /** Načte knihovnu z aplikace (jednou; chyba = modul se tiše vypne, překlad jede jako dřív). */
    fun nacti(c: Context) {
        if (data != null) return
        runCatching { c.assets.open(SOUBOR).bufferedReader(Charsets.UTF_8).use { nactiText(it.readText()) } }
    }

    private const val PRED = "(?<![\\p{L}\\p{N}'])(?<!\\p{L}-)"
    private const val ZA = "(?![\\p{L}\\p{N}])(?!-\\p{L})"

    /** Načte knihovnu z textu JSON (i pro testy). */
    @Synchronized
    fun nactiText(json: String) {
        @Suppress("UNCHECKED_CAST")
        val koren = MiniJson.parse(json) as Map<String, Any?>
        fun seznam(k: String) = (koren[k] as? List<*>).orEmpty().filterIsInstance<Map<String, Any?>>()
        fun Map<String, Any?>.s(k: String) = this[k] as? String
        fun Map<String, Any?>.b(k: String) = this[k] as? Boolean ?: false

        fun predfiltr(en: String, regex: Boolean): String? =
            if (!regex) en.lowercase() else
                // nejdelší kus bez regexových znaků (např. „salty“ z „(so|you) salty“)
                Regex("[\\p{L}' -]{3,}").findAll(en.replace(Regex("\\([^)]*\\)"), "|"))
                    .map { it.value.trim().lowercase() }.filter { it.length >= 3 }.maxByOrNull { it.length }

        val slang = seznam("slang").mapNotNull { m ->
            val en = m.s("en") ?: return@mapNotNull null
            val rx = m.b("regex")
            val vzor = (if (m.b("velka")) "" else "(?iu)") + PRED + (if (rx) en else Regex.escape(en)) + ZA
            Pravidlo(m.s("id") ?: en, Regex(vzor), m.s("norm") ?: return@mapNotNull null, predfiltr(en, rx))
        }   // pořadí jako v JSON: konkrétnější výrazy jsou tam vždy před obecnějšími
        val ton = seznam("ton").mapNotNull { m ->
            val v = m.s("vzor") ?: return@mapNotNull null
            Pravidlo(m.s("id") ?: v, Regex((if (m.b("velka")) "" else "(?iu)") + v), m.s("norm") ?: return@mapNotNull null, predfiltr(v, true))
        }
        val ocr = seznam("ocr").mapNotNull { m ->
            val v = m.s("vzor") ?: return@mapNotNull null
            Pravidlo(m.s("id") ?: v, if (m.b("regex")) Regex(v) else Regex(Regex.escape(v)), m.s("na") ?: return@mapNotNull null, null)
        }
        val repliky = seznam("repliky").mapNotNull { m ->
            val en = m.s("en") ?: return@mapNotNull null
            klicRepliky(en) to (m.s("cs") ?: return@mapNotNull null)
        }.toMap()
        val po = seznam("po_prekladu").mapNotNull { m ->
            val z = m.s("spatne") ?: return@mapNotNull null
            Pravidlo(m.s("id") ?: z, Regex("(?iu)" + PRED + Regex.escape(z) + ZA), m.s("dobre") ?: return@mapNotNull null, z.lowercase())
        }
        data = Data(ocr, ton, slang, repliky, po, (koren["verze"] as? Number)?.toInt() ?: 0)
    }

    /** Klíč celé repliky: malá písmena, bez interpunkce a nadbytečných mezer. */
    fun klicRepliky(text: String) = text.lowercase().replace('’', '\'')
        .replace(Regex("[^\\p{L}\\p{N}' ,]"), " ").replace(Regex("\\s*,\\s*"), ", ")
        .replace(Regex("\\s+"), " ").trim().trim(',').trim()

    private fun pouzij(t: String, pravidla: List<Pravidlo>): String {
        var v = t
        var mala = v.lowercase()
        for (p in pravidla) {
            if (p.predfiltr != null && !mala.contains(p.predfiltr)) continue
            val nove = p.vzor.replace(v) { m ->
                var s = p.na
                m.groupValues.drop(1).forEachIndexed { i, g -> s = s.replace("$" + (i + 1), g) }
                // na začátku věty zůstane velké písmeno („Packing heat“ → „Carrying a gun“); zkratky (OG) ne
                val zacatekVety = m.range.first == 0 || Regex("[.!?…]\\s*$").containsMatchIn(v.substring(0, m.range.first))
                if (zacatekVety && m.value.firstOrNull()?.isUpperCase() == true && s.isNotEmpty()) s.replaceFirstChar { it.uppercaseChar() } else s
            }
            if (nove != v) { v = nove; mala = v.lowercase() }
        }
        return v
    }

    /** 1) Oprava typických chyb čtení. */
    fun opravOcr(text: String): String {
        val d = data ?: return text
        if (!zapnuto || text.isBlank()) return text
        return pouzij(text, d.ocr)
    }

    /** 2) Krátká replika přímo česky (zachová !/?/… z originálu); null = přeložit normálně. */
    fun prima(text: String): String? {
        val d = data ?: return null
        if (!zapnuto || text.isBlank() || text.length > 40) return null
        val cs = d.repliky[klicRepliky(opravOcr(text))] ?: return null
        val konec = Regex("[.!?…]+$").find(text.trim())?.value ?: ""
        return if (cs.lastOrNull()?.let { it in ".!?…" } == true) cs else cs + konec
    }

    /** 3) Tón a slang → obyčejná angličtina (před překladačem). */
    fun predPrekladem(text: String): String {
        val d = data ?: return text
        if (!zapnuto || text.isBlank()) return text
        return pouzij(pouzij(text, d.ton), d.slang)
    }

    /** 5) Opravy doslovných chyb překladače. */
    fun poPrekladu(cesky: String): String {
        val d = data ?: return cesky
        if (!zapnuto || cesky.isBlank()) return cesky
        return pouzij(cesky, d.poPrekladu)
    }
}

/** Malý čtecí JSON parser (objekty, pole, texty, čísla, true/false/null) – bez závislostí. */
internal object MiniJson {
    fun parse(s: String): Any? {
        val p = Cteni(s)
        val v = p.hodnota()
        p.mezery()
        require(p.i == s.length) { "JSON: nečekaný znak na pozici ${p.i}" }
        return v
    }

    private class Cteni(val s: String) {
        var i = 0
        fun mezery() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun hodnota(): Any? {
            mezery()
            require(i < s.length) { "JSON: konec textu" }
            return when (s[i]) {
                '{' -> objekt()
                '[' -> pole()
                '"' -> text()
                't' -> slovo("true", true)
                'f' -> slovo("false", false)
                'n' -> slovo("null", null)
                else -> cislo()
            }
        }
        fun slovo(w: String, v: Any?): Any? { require(s.startsWith(w, i)) { "JSON: čekám $w na $i" }; i += w.length; return v }
        fun objekt(): Map<String, Any?> {
            val m = LinkedHashMap<String, Any?>(); i++
            mezery(); if (s[i] == '}') { i++; return m }
            while (true) {
                mezery(); val k = text(); mezery()
                require(s[i] == ':') { "JSON: čekám : na $i" }; i++
                m[k] = hodnota(); mezery()
                when (s[i]) { ',' -> i++; '}' -> { i++; return m }; else -> error("JSON: čekám , nebo } na $i") }
            }
        }
        fun pole(): List<Any?> {
            val l = ArrayList<Any?>(); i++
            mezery(); if (s[i] == ']') { i++; return l }
            while (true) {
                l += hodnota(); mezery()
                when (s[i]) { ',' -> i++; ']' -> { i++; return l }; else -> error("JSON: čekám , nebo ] na $i") }
            }
        }
        fun text(): String {
            require(s[i] == '"') { "JSON: čekám \" na $i" }; i++
            val sb = StringBuilder()
            while (true) {
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> when (val e = s[i++]) {
                        'n' -> sb.append('\n'); 't' -> sb.append('\t'); 'r' -> sb.append('\r'); 'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C'); 'u' -> { sb.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }
                        else -> sb.append(e)
                    }
                    else -> sb.append(c)
                }
            }
        }
        fun cislo(): Number {
            val z = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            val t = s.substring(z, i)
            return t.toLongOrNull() ?: t.toDouble()
        }
    }
}
