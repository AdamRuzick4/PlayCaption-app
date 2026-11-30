package cz.titulky.tv

import kotlin.math.abs

/** Malý jasový náhled samotného displeje. Porovnává se s přijatou stránkou, takže se pomalý posun nasčítá. */
internal class ObrazChatu(px: IntArray, w: Int, h: Int) {
    private val jas = IntArray(SX * SY)
    private val prumer: Int

    init {
        // Průměruj vnitřek každé buňky. Rámeček telefonu ani herní pozadí nás nezajímají.
        for (y in 0 until SY) for (x in 0 until SX) {
            var suma = 0
            for (dy in 0..1) for (dx in 0..1) {
                val xx = (4 + 4 * x + 2 * dx + 1) * w / (4 * (SX + 2))
                val yy = (4 + 4 * y + 2 * dy + 1) * h / (4 * (SY + 2))
                val rgb = px[yy * w + xx]
                suma += (77 * ((rgb ushr 16) and 255) + 150 * ((rgb ushr 8) and 255) + 29 * (rgb and 255)) ushr 8
            }
            jas[y * SX + x] = suma / 4
        }
        prumer = jas.sum() / jas.size
    }

    fun podobny(druhy: ObrazChatu): Boolean {
        val svetlo = prumer - druhy.prumer
        // Malé poskočení výřezu při detekci rámečku. Jeden posun musí sedět pro celý displej.
        for (dy in POSUN) for (dx in POSUN) {
            var celkem = 0
            var nejvetsi = 0
            for (by in 1 until SY - 1 step 6) for (bx in 1 until SX - 1 step 6) {
                var blok = 0
                for (y in by until by + 6) for (x in bx until bx + 6) {
                    blok += abs(jas[y * SX + x] - druhy.jas[(y + dy) * SX + x + dx] - svetlo)
                }
                nejvetsi = maxOf(nejvetsi, blok)
                celkem += blok
            }
            // Při pohybu herního telefonu kolísá jas a náklon. Lokální mez navíc zachytí přibylý řádek.
            if (celkem <= 17 * (SX - 2) * (SY - 2) && nejvetsi <= 57 * 36) return true
        }
        return false
    }

    companion object {
        private const val SX = 32
        private const val SY = 56
        private val POSUN = intArrayOf(0, -1, 1)
    }
}

/** Vybere zdrojové čtení ještě před tím, než se jednotlivé bubliny začnou překládat. */
internal class StabilitaChatu {
    private var obraz: ObrazChatu? = null
    var obsah: TelefonHry.Obsah? = null
        private set
    private var prijataSlova = emptyList<String>()
    private var minuly: List<String>? = null
    private var minulyNazev = ""
    private var pokusy = 0

    fun reset() {
        obraz = null
        obsah = null
        minuly = null
        prijataSlova = emptyList()
        pokusy = 0
    }

    fun vyber(novy: TelefonHry.Obsah, snimek: ObrazChatu): TelefonHry.Obsah? {
        val slova = novy.polozky.flatMap { p ->
            SLOVO.findAll("${p.nazev} ${p.text} ${p.misto}".lowercase()).map { it.value }.toList()
        }
        val nazev = novy.nazev.trim().lowercase()
        val potvrzeno = slova == minuly && nazev == minulyNazev
        minuly = slova
        minulyNazev = nazev
        val stary = obsah
        if (stary != null && (nazev.isEmpty() || nazev.equals(stary.nazev.trim(), ignoreCase = true)) &&
            (novy.podnazev.isEmpty() || novy.podnazev == stary.podnazev)) {
            // Rozpad řádků a změna strany bubliny samy o sobě zprávu nezměnily.
            if (slova == prijataSlova) { pokusy = 0; return stary }
            if (obraz?.podobny(snimek) == true) {
                var i = 0
                for (s in prijataSlova) if (i < slova.size && stejnePriCteni(slova[i], s)) i++
                if (i == slova.size || (nazev.isEmpty() && stary.nazev.isNotBlank()) || !potvrzeno) { pokusy = 0; return stary }
            }
        }
        // Nová stránka: dvě shodná čtení, při soustavném šumu zachovej původní možnost prvního zobrazení.
        if (!potvrzeno && ++pokusy < 3) return null
        pokusy = 0
        prijataSlova = slova
        obsah = novy
        obraz = snimek
        return novy
    }

    // Časté záměny OCR uvnitř slov; čísla ve zprávách včetně adres musí zůstat rozlišitelná.
    private fun stejnePriCteni(a: String, b: String): Boolean {
        if (a == b) return true
        if (minOf(a.length, b.length) < 4 || !a.all { it.isLetter() } || !b.all { it.isLetter() }) return false
        fun klic(s: String) = s.replace('i', 'l').replace("rn", "m")
        return klic(a) == klic(b)
    }

    companion object { private val SLOVO = Regex("[\\p{L}\\p{N}]+") }
}
