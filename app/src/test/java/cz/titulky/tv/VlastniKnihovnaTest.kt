package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** Vymyšlené věty – žádné texty ze hry. */
class VlastniKnihovnaTest {
    private val json = """
        [{"id":"T1","original":"Move!","czech":"Uhni!","category":"dialogue","hash":"AAAA0001"},
         {"id":"T2","original":"Don't move!","czech":"Ani hnout!","category":"dialogue","hash":"AAAA0002"},
         {"id":"T3","original":"I'm telling you, the boat's gone.","czech":"Říkám ti, že loď je pryč.","category":"dialogue"},
         {"id":"T4","original":"~sl:0:2.1~We wait here.~sl:0.4~Then we grab the van.","czech":"~sl:0:2.1~Počkáme tady.~sl:0.4~Pak sebereme dodávku.","category":"dialogue"},
         {"id":"T5","original":"Nice try.~tone~ [laughs] ~tone~","czech":"Dobrej pokus.~tone~ [smích] ~tone~"},
         {"id":"T6","original":"","czech":"prázdné"},
         {"id":"T7","original":"Bez překladu"}]
    """.trimIndent()

    @Before fun nacti() { VlastniKnihovna.zapnuto = true; assertEquals(5, VlastniKnihovna.nactiZTextu(json)) }

    @Test fun presnaShoda() {
        assertEquals("Uhni!", VlastniKnihovna.najdi("Move!"))
        assertEquals("Ani hnout!", VlastniKnihovna.najdi("Don't move!"))
        assertEquals("Říkám ti, že loď je pryč.", VlastniKnihovna.najdi("I'm telling you, the boat's gone."))
    }

    @Test fun toleranceCteni() {
        assertEquals("Říkám ti, že loď je pryč.", VlastniKnihovna.najdi("i’M TELLING YOU, THE BOAT’S GONE"))
        assertEquals("Říkám ti, že loď je pryč.", VlastniKnihovna.najdi("Im telling you the boats gone!"))
        assertEquals("Ani hnout!", VlastniKnihovna.najdi("Don’t move."))
    }

    @Test fun zaporAPulkaVetySeNeshoduji() {
        assertEquals("Uhni!", VlastniKnihovna.najdi("Move"))
        assertNull(VlastniKnihovna.najdi("I'm telling you,"))
        assertNull(VlastniKnihovna.najdi("Please move!"))
    }

    @Test fun repliky_po_castech() {
        assertEquals("Počkáme tady.", VlastniKnihovna.najdi("We wait here."))
        assertEquals("Pak sebereme dodávku.", VlastniKnihovna.najdi("Then we grab the van."))
        assertEquals("Počkáme tady. Pak sebereme dodávku.", VlastniKnihovna.najdi("We wait here. Then we grab the van."))
    }

    @Test fun herniZnackyPryc() {
        assertEquals("Dobrej pokus. [smích]", VlastniKnihovna.najdi("Nice try."))
        assertEquals("Dobrej pokus. [smích]", VlastniKnihovna.najdi("Nice try. [laughs]"))
    }

    @Test fun spatnySouborNechaPredchoziKnihovnu() {
        for (spatny in listOf("{ toto není json", "[]", """[{"id":"x"}]""", """{"a":1}""")) {
            try { VlastniKnihovna.nactiZTextu(spatny); fail("měla být chyba: $spatny") }
            catch (e: IllegalArgumentException) { /* krátká chyba pro uživatele */ }
        }
        assertEquals("Uhni!", VlastniKnihovna.najdi("Move!"))
        assertEquals(5, VlastniKnihovna.pocetReplik)
    }

    @Test fun vypnuto() {
        VlastniKnihovna.zapnuto = false
        try { assertNull(VlastniKnihovna.najdi("Move!")) } finally { VlastniKnihovna.zapnuto = true }
    }
}
