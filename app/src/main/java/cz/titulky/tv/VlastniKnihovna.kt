package cz.titulky.tv

import android.content.Context
import java.io.File

/**
 * Vlastní knihovna překladů (⚙ Nastavení → Překlad → Vlastní knihovna překladů → Načíst soubor).
 *
 * Uživatel si do telefonu nahraje vlastní soubor s překlady celých replik (JSON pole objektů
 * s „original“ a „czech“, ostatní pole se ignorují). Aplikace sama žádné texty neobsahuje ani
 * nestahuje; soubor zůstává jen v telefonu (files/vlastni_knihovna.tsv).
 *
 * Když přečtená replika přesně odpovídá větě v knihovně, ukáže se její překlad – bez překladače
 * a beze změn (slang, tykání). Porovnává se celá věta: bez ohledu na velká/malá písmena,
 * apostrofy, interpunkci a herní značky (~sl…~, [smích]). Část věty ani věta s „Don't“
 * navíc se nikdy neshodují. Repliky, které hra ukazuje po částech (~sl…~), se uloží i po částech.
 */
internal object VlastniKnihovna {
    const val KLIC = "vlastniKnihovna"
    private const val SOUBOR = "vlastni_knihovna.tsv"
    private const val PREFS = "obraz"
    /** Největší soubor, který jde načíst (velká knihovna = hodně paměti). */
    const val MAX_BAJTU = 40L * 1024 * 1024

    @Volatile var zapnuto = true
    @Volatile private var mapa: Map<String, String> = emptyMap()
    /** Kolik replik bylo v posledním načteném souboru. */
    @Volatile var pocetReplik = 0
        private set
    val velikost get() = mapa.size

    private val ZNACKA_CASTI = Regex("~sl[^~]*~")
    private val ZNACKA = Regex("~[^~]*~")
    private val POZNAMKA = Regex("\\[[^\\]]*]")

    /** Klíč pro hledání: bez značek, apostrofů a interpunkce, malými písmeny. */
    fun klic(text: String): String = text
        .replace(ZNACKA, " ")
        .replace(POZNAMKA, " ")
        .lowercase()
        .replace(Regex("['’‘`´]"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

    /** Český text k zobrazení: herní značky pryč (části za sebou na jeden řádek). */
    fun cisty(cesky: String): String = cesky
        .replace(ZNACKA, " ")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex(" *\\n *"), "\n")
        .trim()

    /** Rozparsuje soubor; při chybě vyhodí IllegalArgumentException s krátkým popisem. */
    fun parsuj(json: String): Pair<Map<String, String>, Int> {
        val koren = try { MiniJson.parse(json) } catch (e: Exception) {
            throw IllegalArgumentException("Soubor není platný JSON")
        }
        val seznam = koren as? List<*>
            ?: (koren as? Map<*, *>)?.values?.firstOrNull { it is List<*> } as? List<*>
            ?: throw IllegalArgumentException("Soubor neobsahuje seznam replik")
        val repliky = seznam.mapNotNull { o ->
            val x = o as? Map<*, *> ?: return@mapNotNull null
            val en = (x["original"] ?: x["en"]) as? String ?: return@mapNotNull null
            val cz = (x["czech"] ?: x["cs"]) as? String ?: return@mapNotNull null
            if (en.isBlank() || cz.isBlank()) null else en to cz
        }
        if (repliky.isEmpty()) throw IllegalArgumentException("V souboru nejsou žádné repliky (original + czech)")
        val m = HashMap<String, String>(repliky.size * 2)
        // 1) celé repliky (první výskyt vyhrává)
        for ((en, cz) in repliky) { val k = klic(en); if (k.isNotEmpty()) m.putIfAbsent(k, cisty(cz)) }
        // 2) části replik, které hra ukazuje postupně – jen když české části sedí počtem
        for ((en, cz) in repliky) {
            val ce = en.split(ZNACKA_CASTI).filter { klic(it).isNotEmpty() }
            val cc = cz.split(ZNACKA_CASTI).filter { klic(it).isNotEmpty() }
            if (ce.size > 1 && ce.size == cc.size) ce.indices.forEach { i -> m.putIfAbsent(klic(ce[i]), cisty(cc[i])) }
        }
        return m to repliky.size
    }

    /** Načte knihovnu z textu (bez ukládání) – i pro testy. Vrací počet replik. */
    @Synchronized
    fun nactiZTextu(json: String): Int {
        val (m, n) = parsuj(json)   // chyba = předchozí knihovna zůstane
        mapa = m; pocetReplik = n
        return n
    }

    /** Import souboru z telefonu: uloží ho do aplikace. Při chybě vyhodí výjimku a nic nezmění. */
    @Synchronized
    fun importuj(c: Context, json: String): Int {
        val (m, n) = parsuj(json)
        val cil = File(c.filesDir, SOUBOR)
        val docasny = File(c.filesDir, "$SOUBOR.novy")
        docasny.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("#repliky\t$n\n")
            for ((k, v) in m) w.write(k + "\t" + v.replace("\t", " ").replace("\n", "\\n") + "\n")
        }
        if (!docasny.renameTo(cil)) { cil.delete(); docasny.renameTo(cil) }
        mapa = m; pocetReplik = n
        return n
    }

    /** Načte uloženou knihovnu při startu (jednou). */
    @Synchronized
    fun nacti(c: Context) {
        zapnuto = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KLIC, true)
        if (mapa.isNotEmpty()) return
        val f = File(c.filesDir, SOUBOR)
        if (!f.exists()) return
        runCatching {
            val m = HashMap<String, String>()
            var n = 0
            f.forEachLine(Charsets.UTF_8) { r ->
                val tab = r.indexOf('\t')
                if (tab <= 0) return@forEachLine
                if (r.startsWith("#repliky\t")) { n = r.substring(tab + 1).trim().toIntOrNull() ?: 0; return@forEachLine }
                m[r.substring(0, tab)] = r.substring(tab + 1).replace("\\n", "\n")
            }
            mapa = m; pocetReplik = n
        }
    }

    @Synchronized
    fun smaz(c: Context) {
        File(c.filesDir, SOUBOR).delete()
        mapa = emptyMap(); pocetReplik = 0
    }

    /** Překlad celé repliky z knihovny; null = není v knihovně (pokračuje běžný překlad). */
    fun najdi(text: String): String? {
        if (!zapnuto || text.isBlank()) return null
        val m = mapa
        if (m.isEmpty()) return null
        return m[klic(text)]
    }
}
