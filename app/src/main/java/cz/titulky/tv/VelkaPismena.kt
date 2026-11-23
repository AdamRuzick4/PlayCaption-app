package cz.titulky.tv

/** Titulky psané celé VELKÝMI → běžný zápis před překladem. */
internal object VelkaPismena {
    private val ZKRATKY = setOf("IDK", "IMO", "TBH", "LMAO", "LMFAO", "SMH", "WTF", "OMG", "BRB", "NGL", "IRL", "FYI", "OG",
        "HMU", "DL", "VCIA", "FBI", "DEA", "CIA", "ATM", "GPS", "ID", "OK", "USA", "VC", "MC", "DJ", "TV", "PTT", "VCPD", "LSPD", "FIB", "IAA", "NOOSE", "HQ", "SUV", "AK", "AR", "DUI", "ER", "VIP", "CEO", "LCPD")

    /**
     * Titulky psané celé VELKÝMI („SUCK MY DICK!“) Google vrací nepřeložené. Převedeme je na běžný zápis:
     * malá písmena, velké na začátku věty, „I“, známá jména („JASON“ → „Jason“) a zkratky (WTF, OG) zůstanou.
     */
    fun uprav(text: String): String {
        val pismena = text.count { it.isLetter() }
        if (pismena < 4 || text.count { it.isUpperCase() } * 10 < pismena * 9) return text
        var t = Regex("\\p{L}[\\p{L}'’\\-]*").replace(text) { m ->
            val w = m.value
            when {
                w in ZKRATKY -> w
                else -> ChraneniJmen.zapisJmena(w) ?: w.lowercase()
            }
        }
        t = Regex("(?<![\\p{L}'’])i(?=(?:['’](?:m|ll|ve|d))?(?![\\p{L}'’]))").replace(t, "I")
        t = Regex("(^|[.!?…:]\\s+|^[^\\p{L}]*)(\\p{Ll})").replace(t) { it.groupValues[1] + it.groupValues[2].uppercase() }
        return t
    }
}
