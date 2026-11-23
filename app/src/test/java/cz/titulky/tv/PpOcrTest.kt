package cz.titulky.tv

import org.junit.Assert.assertEquals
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

    @Test fun viceMezerJedna() {
        assertEquals("H i", PpOcr.dekoduj(arrayOf(krok(1), krok(4), krok(0), krok(4), krok(2)), znaky))
    }

    @Test fun slovnikBezWindowsKoncuAPrazdnehoRadku() {
        assertEquals(listOf("a", "b", " "), PpOcr.slovnik("a\r\nb\r\n \n"))
    }
}
