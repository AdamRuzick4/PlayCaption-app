package cz.titulky.tv

import java.io.File
import java.util.Properties

/**
 * Slovník slangu pro testy. Je v gitu jen zašifrovaný (assets/gtafans/cestina_gta.bin);
 * testy ho rozšifrují klíčem z local.properties (playcaption.slovnikKlic) nebo z proměnné
 * PLAYCAPTION_SLOVNIK_KLIC. Bez klíče je null a testy slangu GTA Fans se přeskočí.
 */
internal object TestSlovnik {
    private fun prvni(vararg cesty: String) = cesty.map { File(it) }.firstOrNull { it.exists() }

    val json: String? by lazy {
        val p = Properties()
        prvni("local.properties", "../local.properties")?.inputStream()?.use { p.load(it) }
        val hex = p.getProperty("playcaption.slovnikKlic") ?: System.getenv("PLAYCAPTION_SLOVNIK_KLIC") ?: return@lazy null
        val klic = SifraSlovniku.klicZHex(hex) ?: return@lazy null
        val bin = prvni("src/main/assets/${GtaCestina.SOUBOR_SIFROVANY}", "app/src/main/assets/${GtaCestina.SOUBOR_SIFROVANY}") ?: return@lazy null
        SifraSlovniku.desifruj(bin.readBytes(), klic)
    }

    @Volatile private var nacteno = false

    /** Načte slovník (slang, tykání, jména…) do aplikace; bez klíče se test přeskočí. */
    fun nactiNeboPreskoc() {
        val j = json
        org.junit.Assume.assumeTrue("bez klíče ke slovníku pravidel (local.properties)", j != null)
        if (!nacteno) { GtaCestina.nactiText(j!!); nacteno = true }
    }
}
