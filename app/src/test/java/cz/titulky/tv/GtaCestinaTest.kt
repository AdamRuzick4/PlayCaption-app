package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class GtaCestinaTest {
    companion object {
        private lateinit var json: String

        @BeforeClass @JvmStatic fun nacti() {
            // slovník je jen zašifrovaný – bez klíče (local.properties) se testy přeskočí
            json = TestSlovnik.json ?: ""
            org.junit.Assume.assumeTrue("bez klíče ke slovníku slangu", json.isNotEmpty())
            GtaCestina.nactiText(json)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun koren() = MiniJson.parse(json) as Map<String, Any?>

    @Test fun knihovnaSeNacte() {
        assertTrue(GtaCestina.nacteno)
        assertTrue("málo pravidel: ${GtaCestina.pocet}", GtaCestina.pocet > 200)
    }

    @Test fun idJsouUnikatni() {
        val k = koren()
        val id = listOf("ocr", "repliky", "ton", "slang", "po_prekladu").flatMap { s ->
            (k[s] as List<*>).map { (it as Map<*, *>)["id"] as String }
        }
        assertEquals(id.size, id.toSet().size)
        val en = (k["slang"] as List<*>).map { ((it as Map<*, *>)["en"] as String).lowercase() }
        assertEquals("duplicitní výraz ve slangu", en.size, en.toSet().size)
    }

    /** Vlastní testovací věty přímo z knihovny (pole „testy“). */
    @Test fun testyZKnihovny() {
        for (t in koren()["testy"] as List<*>) {
            val m = t as Map<*, *>
            val en = m["en"] as String
            if (m["primo"] == true) assertEquals(en, m["cs"], GtaCestina.prima(en))
            else assertEquals(en, m["norm"], GtaCestina.predPrekladem(GtaCestina.opravOcr(en)))
        }
    }
}
