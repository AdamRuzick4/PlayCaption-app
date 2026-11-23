package cz.titulky.tv

import org.junit.Assert.*
import org.junit.Test

class TelefonPozadiTest {
    @Test fun selectedLgKeepsActiveSenderAfterScreenOff() {
        assertTrue(TelefonPozadi.pokracovatNaLg(true, "192.168.1.20", TvPlatforma.WEBOS))
    }

    @Test fun androidTvLocalSamsungAndUnknownKeepOriginalStopPolicy() {
        for (platforma in listOf(TvPlatforma.ANDROID_TV, TvPlatforma.SAMSUNG, TvPlatforma.NEZNAMA, null)) {
            assertFalse(TelefonPozadi.pokracovatNaLg(true, "192.168.1.20", platforma))
        }
    }

    @Test fun stoppingOrRemovingLgOutputReleasesBackgroundExemption() {
        assertTrue(TelefonPozadi.pokracovatNaLg(true, "192.168.1.20", TvPlatforma.WEBOS))
        assertFalse(TelefonPozadi.pokracovatNaLg(false, "192.168.1.20", TvPlatforma.WEBOS))
        assertFalse(TelefonPozadi.pokracovatNaLg(true, null, TvPlatforma.WEBOS))
        assertFalse(TelefonPozadi.pokracovatNaLg(true, "", TvPlatforma.WEBOS))
    }

    @Test fun lockedPhoneSettingKeepsAnyTvRunning() {
        for (platforma in listOf(TvPlatforma.ANDROID_TV, TvPlatforma.SAMSUNG, TvPlatforma.NEZNAMA, null)) {
            assertTrue(TelefonPozadi.pokracovat(true, "192.168.1.20", platforma, priZamceni = true))
            assertFalse(TelefonPozadi.pokracovat(true, "192.168.1.20", platforma, priZamceni = false))
        }
        // LG pokračuje vždy, bez televize nebo po zastavení nikdy
        assertTrue(TelefonPozadi.pokracovat(true, "192.168.1.20", TvPlatforma.WEBOS, priZamceni = false))
        assertFalse(TelefonPozadi.pokracovat(true, null, TvPlatforma.ANDROID_TV, priZamceni = true))
        assertFalse(TelefonPozadi.pokracovat(false, "192.168.1.20", TvPlatforma.ANDROID_TV, priZamceni = true))
    }
}
