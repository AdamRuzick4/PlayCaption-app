package cz.titulky.tv

import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Testy pravidel překladu (slang, tykání, jména, zkratky, repliky, opravy).
 * Příklady jsou v šifrovaném slovníku (oddíl „testy_kod“), stejně jako pravidla samotná;
 * bez klíče (local.properties → playcaption.slovnikKlic) se test přeskočí.
 */
class PravidlaTest {
    @Before fun slovnik() = TestSlovnik.nactiNeboPreskoc()

    private fun spust(f: String, a: String, b: String?, c: String?): String? = when (f) {
        "slang" -> SlangUlice.uprav(a)
        "tykani" -> RodATykani.uprav(a, b, c)
        "jmeno" -> ChraneniJmen.opravPrecteneJmeno(a)
        "velka" -> VelkaPismena.uprav(a)
        "chran" -> ChraneniJmen.chran(a).let { (t, jm) -> t + "|" + jm.joinToString(",") }
        "prima" -> GtaCestina.prima(a)
        "pred" -> GtaCestina.predPrekladem(GtaCestina.opravOcr(a))
        "po" -> GtaCestina.poPrekladu(a)
        "dosad" -> ChraneniJmen.dosad(a)
        "mluvci" -> ChraneniJmen.mluvciCesky(a)
        else -> throw IllegalArgumentException("neznámý druh testu $f")
    }

    @Test fun vsechnyPripadySedi() {
        val koren = MiniJson.parse(TestSlovnik.json!!) as Map<*, *>
        val pripady = koren["testy_kod"] as? List<*> ?: emptyList<Any>()
        assertTrue("ve slovníku chybí testy", pripady.size > 100)
        val chyby = ArrayList<String>()
        pripady.forEachIndexed { i, p ->
            val m = p as Map<*, *>
            val f = m["f"] as String
            val vysledek = spust(f, m["a"] as String, m["b"] as String?, m["c"] as String?)
            if (vysledek != m["o"]) chyby += "#$i ($f): čekal ${m["o"]}, je $vysledek"
        }
        assertTrue("nesedí ${chyby.size} z ${pripady.size}:\n" + chyby.take(15).joinToString("\n"), chyby.isEmpty())
    }

    /** Vypnuté moduly nechají text beze změny. */
    @Test fun vypnuteModulyNicNemeni() {
        val koren = MiniJson.parse(TestSlovnik.json!!) as Map<*, *>
        val slang = (koren["testy_kod"] as List<*>).map { it as Map<*, *> }.first { it["f"] == "slang" && it["o"] != it["a"] }["a"] as String
        SlangUlice.zapnuto = false
        GtaCestina.zapnuto = false
        try {
            assertTrue(SlangUlice.uprav(slang) == slang)
            assertTrue(GtaCestina.prima(slang) == null)
        } finally { SlangUlice.zapnuto = true; GtaCestina.zapnuto = true }
    }
}
