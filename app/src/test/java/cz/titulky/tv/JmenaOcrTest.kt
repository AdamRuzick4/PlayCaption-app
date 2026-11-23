package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Test

/** První písmeno jména přečtené jako znak („_ucia:“). Vlastní věty. */
class JmenaOcrTest {
    private fun o(t: String) = ChraneniJmen.opravPrecteneJmeno(t)

    @Test fun podtrzitkoACara() {
        assertEquals("Lucia: Get in the car.", o("_ucia: Get in the car."))
        assertEquals("Jason: Move!", o("|ason: Move!"))
        assertEquals("LUCIA: GO!", o("_UCIA: GO!"))
    }
    @Test fun velkeIJenUJmenaMluvciho() {
        assertEquals("Lucia: I was there.", o("Iucia: I was there."))
        assertEquals("I like it, like, a lot.", o("I like it, like, a lot."))
    }
    @Test fun spravnaJmenaANeznamaSlovaZustanou() {
        assertEquals("Lucia: fine", o("Lucia: fine"))
        assertEquals("_ike: yo", o("_ike: yo"))
    }
    @Test fun souostroviKeysAleNeKlice() {
        assertEquals("I live in the NXAQ." to listOf("Keys"), ChraneniJmen.chran("I live in the Keys."))
        assertEquals("Where are the keys?" to emptyList<String>(), ChraneniJmen.chran("Where are the keys?"))
        assertEquals("Keys are on the table.", ChraneniJmen.chran("Keys are on the table.").first)
    }
    @Test fun smetiPredJmenemPryc() {
        assertEquals("Jason: Get in.", o("69 Jason: Get in."))
        assertEquals("Lucia: Go!", o("© Lucia: Go!"))
        assertEquals("Lucia: Go!", o("- _ucia: Go!"))
        assertEquals("69 dollars: that's the price.", o("69 dollars: that's the price."))
        assertEquals("1. Get the car", o("1. Get the car"))
    }
    @Test fun podobneJmenoMluvciho() {
        assertEquals("Boobie: Jason! We out.", o("Booble: Jason! We out."))
        assertEquals("Dre'Quan: Believe me.", o("DreQuan: Believe me."))
        assertEquals("Vagrant: Hey.", o("Vagrant: Hey."))
        assertEquals("Locals: Hey.", o("Locals: Hey."))
    }
}
