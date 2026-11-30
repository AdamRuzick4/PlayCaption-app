package cz.titulky.tv

/**
 * Oficiální sestava PlayCaption = má klíč k šifrovaným pravidlům překladu.
 * Sestava bez klíče (kopie ze zdrojových kódů) je neoficiální a musí to být vidět
 * (podmínka pro upravené verze v ZNACKA.md, čl. 7 písm. c AGPLv3).
 */
internal object Sestava {
    val oficialni: Boolean by lazy { SifraSlovniku.klicSestavy(BuildConfig.SLOVNIK_KLIC) != null }

    const val NEOFICIALNI = "Neoficiální sestava – vychází z PlayCaption (github.com/AdamRuzick4/PlayCaption-app)"
}
