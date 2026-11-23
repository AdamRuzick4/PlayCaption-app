package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Test

/** Titulky psané celé VELKÝMI – Google je jinak vrací nepřeložené. Vlastní věty. */
class VelkaPismenaTest {
    private fun v(t: String) = VelkaPismena.uprav(t)

    @Test fun beznaVetaZustane() = assertEquals("Get in the car, Jason.", v("Get in the car, Jason."))
    @Test fun velkaNaBeznyZapis() = assertEquals("Suck my dick!", v("SUCK MY DICK!"))
    @Test fun jmenaAZkratky() = assertEquals("Jason, WTF are you doing? I'm out.", v("JASON, WTF ARE YOU DOING? I'M OUT."))
    @Test fun mluvci() = assertEquals("Lucia: Get the fuck out!", v("LUCIA: GET THE FUCK OUT!"))
    @Test fun kratkeNechat() = assertEquals("OK", v("OK"))
}
