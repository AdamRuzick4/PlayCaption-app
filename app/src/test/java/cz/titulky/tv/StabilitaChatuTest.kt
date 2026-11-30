package cz.titulky.tv

import org.junit.Assert.*
import org.junit.Test

class StabilitaChatuTest {
    // Tmavé řádky na displeji; posun, šum přenosu a změnu jednoho řádku ovládáme zvlášť.
    private fun obraz(posun: Int = 0, svetlo: Int = 0, sum: Boolean = false, nova: Boolean = false): ObrazChatu {
        val w = 160
        val h = 288
        return ObrazChatu(IntArray(w * h) { i ->
            val x = i % w
            val y = i / w + posun
            val text = x in 15..125 && y % 32 in 4..9 && x % 13 < 10
            val dalsi = nova && y in 225..252 && x in 40..128
            val jas = (if (text || dalsi) 45 else 201) + svetlo + if (sum) i % 5 - 2 else 0
            jas * 0x010101
        }, w, h)
    }

    private fun chat(vararg text: String, nazev: String = "Jason", vlastni: Boolean = false) =
        TelefonHry.Obsah(nazev, "", text.map {
            TelefonHry.Polozka(if (vlastni) TelefonHry.Typ.MOJE else TelefonHry.Typ.CIZI, it)
        })

    @Test fun obrazSnesePosunAJasAleZachytiLokalniNovouBublinu() {
        val a = obraz()
        assertTrue(a.podobny(obraz(posun = 1, svetlo = 16, sum = true)))
        assertFalse(a.podobny(obraz(nova = true)))
    }

    @Test fun stojiciChatNeprepiseAniOpakovanyVypadekNadpisuRadkuNeboBarvy() {
        val s = StabilitaChatu()
        val a = obraz()
        val podobny = obraz(posun = 1, svetlo = 12, sum = true)
        val plny = chat("Almost there", "Meet me outside", "See you tonight")
        assertNull(s.vyber(plny, a))
        assertSame(plny, s.vyber(plny, a))
        repeat(5) {
            assertSame(plny, s.vyber(chat("Almost there", "Meet me outside", nazev = ""), podobny))
            assertSame(plny, s.vyber(chat("Almost there Meet me", "outside See you tonight", vlastni = true), podobny))
            assertSame(plny, s.vyber(chat("Almost there", "See you tonight"), podobny))
        }
    }

    @Test fun podobnyObrazNespolkneNovouKratkouZpravuAniZmenuCisla() {
        val s = StabilitaChatu()
        val a = obraz()
        val prvni = chat("Call at 5")
        repeat(2) { s.vyber(prvni, a) }
        for (novy in listOf(chat("Call at 6"), chat("Call at 6", "OK"), chat("Call at 6", "OK", "OK"))) {
            val stary = s.obsah
            assertSame(stary, s.vyber(novy, a))
            assertSame(novy, s.vyber(novy, a))
        }
    }

    @Test fun skutecnyPosunJinyChatAZavreniUvolniStaryPanel() {
        val s = StabilitaChatu()
        val a = obraz()
        val b = obraz(nova = true)
        val cely = chat("See you there", "Come at six")
        repeat(2) { s.vyber(cely, a) }
        val kratky = chat("Come at six")
        assertNull(s.vyber(kratky, b))
        assertSame(kratky, s.vyber(kratky, b))
        val novy = chat("Come at six", nazev = "Lucia")
        assertNull(s.vyber(novy, b))
        assertSame(novy, s.vyber(novy, b))
        s.reset()
        assertNull(s.obsah)
        assertNull(s.vyber(cely, a))
    }
}
