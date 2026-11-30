package cz.titulky.tv

import org.junit.Assert.*
import org.junit.Test

class TelefonPozadiTest {
    @Test fun selectedLgKeepsActiveSenderAfterScreenOff() {
        assertTrue(TelefonPozadi.pokracovatNaLg(true, "lg-001122334455", TvPlatforma.WEBOS))
    }

    @Test fun androidTvLocalSamsungAndUnknownKeepOriginalStopPolicy() {
        for (platforma in listOf(TvPlatforma.ANDROID_TV, TvPlatforma.SAMSUNG, TvPlatforma.NEZNAMA, null)) {
            assertFalse(TelefonPozadi.pokracovatNaLg(true, "lg-001122334455", platforma))
        }
    }

    @Test fun stoppingOrRemovingLgOutputReleasesBackgroundExemption() {
        assertTrue(TelefonPozadi.pokracovatNaLg(true, "lg-001122334455", TvPlatforma.WEBOS))
        assertFalse(TelefonPozadi.pokracovatNaLg(false, "lg-001122334455", TvPlatforma.WEBOS))
        assertFalse(TelefonPozadi.pokracovatNaLg(true, null, TvPlatforma.WEBOS))
        assertFalse(TelefonPozadi.pokracovatNaLg(true, "", TvPlatforma.WEBOS))
    }

    @Test fun lockedPhoneSettingKeepsAnyTvRunning() {
        for (platforma in listOf(TvPlatforma.ANDROID_TV, TvPlatforma.SAMSUNG, TvPlatforma.NEZNAMA, null)) {
            assertTrue(TelefonPozadi.pokracovat(true, "192.168.1.20", null, platforma, priZamceni = true))
            assertFalse(TelefonPozadi.pokracovat(true, "192.168.1.20", null, platforma, priZamceni = false))
        }
        // LG pokračuje vždy, bez televize nebo po zastavení nikdy
        assertTrue(TelefonPozadi.pokracovat(true, null, "lg-001122334455", TvPlatforma.WEBOS, priZamceni = false))
        assertFalse(TelefonPozadi.pokracovat(true, null, null, TvPlatforma.ANDROID_TV, priZamceni = true))
        assertFalse(TelefonPozadi.pokracovat(false, "192.168.1.20", null, TvPlatforma.ANDROID_TV, priZamceni = true))
    }
}
