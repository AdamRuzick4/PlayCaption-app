package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PpOcrTest {
    private val znaky = listOf("H", "i", "!")

    /** Krok s jedničkou na dané třídě (0 = prázdno, 1..3 = znaky, 4 = mezera). */
    private fun krok(trida: Int) = FloatArray(5).also { it[trida] = 1f }

    @Test fun ctcSlouciOpakovaniAZahodiPrazdno() {
        val kroky = arrayOf(krok(1), krok(1), krok(0), krok(2), krok(4), krok(4), krok(2), krok(0), krok(2), krok(3))
        assertEquals("Hi ii!", PpOcr.dekoduj(kroky, znaky))
    }

    @Test fun prvniZnakOdMlKituKdyzPpZacneCarou() {
        assertEquals("Lucia: Get in.", PpOcr.spojSMlKit("_ucia: Get in.", "Lucia: Get in"))
        assertEquals("(laughs)", PpOcr.spojSMlKit("(laughs)", "(laughs)"))
        assertEquals("Jason: Go.", PpOcr.spojSMlKit("Jason: Go.", "_ason: Go"))
    }

    @Test fun jistotaJenZVydanychZnaku() {
        val kroky = arrayOf(FloatArray(5).also { it[1] = 0.9f }, FloatArray(5).also { it[0] = 1f }, FloatArray(5).also { it[2] = 0.7f })
        assertEquals(0.8f, PpOcr.jistota(kroky), 0.001f)
    }

    @Test fun nejistyNeboUseknutyRadekNechaMlKit() {
        assertTrue(PpOcr.radejiMlKit("Get in the car", 0.5f, "Get in the car"))
        assertTrue(PpOcr.radejiMlKit("Get in", 0.95f, "Get in the car now"))
        assertFalse(PpOcr.radejiMlKit("Get in the car.", 0.95f, "Get in the car"))
    }

    @Test fun viceMezerJedna() {
        assertEquals("H i", PpOcr.dekoduj(arrayOf(krok(1), krok(4), krok(0), krok(4), krok(2)), znaky))
    }

    @Test fun slovnikBezWindowsKoncuAPrazdnehoRadku() {
        assertEquals(listOf("a", "b", " "), PpOcr.slovnik("a\r\nb\r\n \n"))
    }
}
