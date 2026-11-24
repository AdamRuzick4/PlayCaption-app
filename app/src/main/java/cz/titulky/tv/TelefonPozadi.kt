package cz.titulky.tv

/**
 * Běh při zamčeném telefonu. LG potřebuje telefon jako zdroj OCR vždy; ostatní televize
 * jen se zapnutým ⚙ Nastavení → „Běžet i při zamčeném telefonu“ (jinak minutový limit).
 */
internal object TelefonPozadi {
    /** Klíč v nastavení "obraz". */
    const val KLIC_ZAMCENY = "behPriZamceni"

    /** ⚙ Nastavení → Běžet i při zamčeném telefonu (výchozí vypnuto). */
    @Volatile var priZamceni = false

    fun pokracovatNaLg(aktivni: Boolean, idVybraneTv: String?, platforma: TvPlatforma?): Boolean =
        aktivni && !idVybraneTv.isNullOrBlank() && platforma == TvPlatforma.WEBOS

    /** Běžet dál i se zhasnutým displejem: LG vždy, ostatní televize jen se zapnutým nastavením. */
    fun pokracovat(aktivni: Boolean, cilIp: String?, idVybraneTv: String?, platforma: TvPlatforma?, priZamceni: Boolean): Boolean =
        pokracovatNaLg(aktivni, idVybraneTv, platforma) || (priZamceni && aktivni && !cilIp.isNullOrBlank())
}
