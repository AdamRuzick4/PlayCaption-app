package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Test

/** Lucia (žena) mluví o sobě – i u hotových vět z knihovny se převede na ženský rod. */
class RodZenyKnihovnaTest {
    private fun z(t: String): String { TestSlovnik.nactiNeboPreskoc(); return RodATykani.jenRod(t, PostavyHry.Rod.ZENA) }

    @Test fun zenaOSobe() {
        assertEquals("Myslela jsem si, že to nebude takový problém.", z("Myslel jsem si, že to nebude takový problém."))
        assertEquals("Jsem si myslela, že přijdeš.", z("Jsem si myslel, že přijdeš."))
        assertEquals("Já jsem tam byla.", z("Já jsem tam byl."))
        assertEquals("Udělala jsem to sama.", z("Udělal jsem to sám."))
        assertEquals("Já bych to neudělala.", z("Já bych to neudělal."))
        assertEquals("Kdybych to věděla, přišla bych.", z("Kdybych to věděl, přišel bych."))
        assertEquals("Jsem unavená a ztracená.", z("Jsem unavený a ztracený."))
    }

    @Test fun oJinychNemeni() {
        assertEquals("Byl tam Jason a viděl mě.", z("Byl tam Jason a viděl mě."))
        assertEquals("Myslela jsem, že jsi mrtvý.", z("Myslel jsem, že jsi mrtvý."))
    }

    @Test fun uriznuteJmenoMluvciho() {
        TestSlovnik.nactiNeboPreskoc()
        assertEquals("Ranger: Get out of here!", ChraneniJmen.opravPrecteneJmeno("ranger: Get out of here!"))
        assertEquals("Stranger: Hey!", ChraneniJmen.opravPrecteneJmeno("tranger: Hey!"))
        assertEquals("Strážník", ChraneniJmen.mluvciCesky("Ranger"))
        assertEquals("Turista", ChraneniJmen.mluvciCesky("Tourist"))
        assertEquals("Turisté", ChraneniJmen.mluvciCesky("TOURISTS"))
        assertEquals("Dispatch, I might have something.", ChraneniJmen.opravPrecteneJmeno("p: Dispatch, I might have something."))
    }

    @Test fun mluvciCeskyIsChybou() {
        TestSlovnik.nactiNeboPreskoc()
        assertEquals("Poldové", ChraneniJmen.mluvciCesky("Cops"))
        assertEquals("Obsluha", ChraneniJmen.mluvciCesky("Attendant"))
        assertEquals("Dělník", ChraneniJmen.mluvciCesky("Warker"))
        assertEquals("Lucia", ChraneniJmen.mluvciCesky("Lucia"))
    }

    @Test fun hovoroveNaZenu() {
        assertEquals("Ty vole, byla bych nasraná!", z("Ty vole, byl bych nasranej!"))
        assertEquals("Jsem připravená.", z("Jsem připravenej."))
    }
}
