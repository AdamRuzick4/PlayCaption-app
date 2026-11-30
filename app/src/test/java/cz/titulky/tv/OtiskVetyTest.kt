package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtiskVetyTest {
    private fun o(s: String) = OtiskVety.otisk(OtiskVety.rozdel(s).second)

    @Test fun chybyCteckyOtiskNemeni() {
        val vzor = o("I'm telling you, it's still in the car.")
        assertEquals(vzor, o("l'm telling you, it's stiII in the car"))
        assertEquals(vzor, o("1'm telIing you, it's still in the car!"))
        assertEquals(vzor, o("I’m telling  you , it's still in the car..."))
        assertEquals(o("Turn left at the corner."), o("Tum left at the comer."))
        assertEquals(o("Go to the boat."), o("Go to the b0at."))
    }

    @Test fun ruzneVetyRuzneOtisky() {
        assertNotEquals(o("I'm ready."), o("I'm not ready."))
        assertNotEquals(o("Let's go."), o("Let's go home."))
        assertNull(OtiskVety.otisk("!"))
    }

    @Test fun mluvci() {
        assertEquals("Lucia" to "I'm ready.", OtiskVety.rozdel("Lucia: I'm ready."))
        assertEquals(null to "I'm ready.", OtiskVety.rozdel("I'm ready."))
        val k = OtiskVety.kandidati("Lucia: I'm ready.")
        assertEquals(OtiskVety.otisk("I'm ready.", "Lucia"), k[0])
        assertTrue(OtiskVety.otisk("I'm ready.") in k)
        // čtečka zkomolila jméno → najde se aspoň věta bez mluvčího
        assertTrue(OtiskVety.otisk("I'm ready.") in OtiskVety.kandidati("tranger: I'm ready."))
    }

    @Test fun smetiNaKraji() {
        val k = OtiskVety.kandidati("e Get in the car.")
        assertTrue(OtiskVety.otisk("Get in the car.") in k)
        // „I“ a „a“ jsou slova, ne smetí
        assertEquals(o("I know."), OtiskVety.kandidati("I know.").first())
    }

    @Test fun kodyHry() {
        assertEquals(o("Hey. What's up?"), o("~sl:1.2~Hey. What's up?~n~"))
    }
}
