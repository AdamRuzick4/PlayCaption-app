package cz.titulky.tv

import android.content.Context

/**
 * Vzhled českých titulků na televizi (⚙ Nastavení → Vzhled titulků).
 *
 *  - velikost textu: jen písmo, šířka rámečku zůstává podle hlavní obrazovky. Telefon ji
 *    přinásobí k „Písmu“ zeleného boxu, takže funguje i se staršími přijímači (beze změny protokolu),
 *  - pozadí: 1 = bez pozadí (jen stín písma), 2 = střední (poloprůhledné), 3 = plné (jako dřív),
 *  - přizpůsobit: delší text se nevejde → pozadí se zvětší, aby byl vidět celý (jinak nejvýš 3 řádky).
 *
 * Pozadí a přizpůsobení jde do televize zprávou PCZ1 (starší přijímače ji ignorují).
 */
internal object VzhledTitulku {
    const val ZPRAVA = "PCZ1"
    const val MIN_PISMO = 60
    const val MAX_PISMO = 160
    const val VYCHOZI_PISMO = 100
    const val VYCHOZI_POZADI = 3

    @Volatile var pismoProcent = VYCHOZI_PISMO
    @Volatile var pozadi = VYCHOZI_POZADI
    @Volatile var prizpusobit = false

    val nasobek get() = pismoProcent / 100f

    /** Písmo zeleného boxu × velikost textu (meze stejné jako u přijímačů). */
    fun pismoProTv(pismoBoxu: Float) = (pismoBoxu * nasobek).coerceIn(0.5f, 2.5f)

    /** Kolik řádků se smí ukázat: s přizpůsobením víc, ať se text neusekne. */
    fun maxRadku(zakladni: Int) = if (prizpusobit) maxOf(zakladni, 6) else zakladni

    fun barvaPozadi(): Int = when (pozadi) {
        1 -> 0x00000000
        2 -> 0x99000000.toInt()
        else -> 0xFF000000.toInt()
    }

    private const val PREFS = "obraz"
    fun nacti(c: Context) {
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        pismoProcent = p.getInt("vzhledPismo", VYCHOZI_PISMO).coerceIn(MIN_PISMO, MAX_PISMO)
        pozadi = p.getInt("vzhledPozadi", VYCHOZI_POZADI).coerceIn(1, 3)
        prizpusobit = p.getBoolean("vzhledPrizpusobit", false)
    }

    fun uloz(c: Context) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("vzhledPismo", pismoProcent).putInt("vzhledPozadi", pozadi)
            .putBoolean("vzhledPrizpusobit", prizpusobit).apply()
    }

    fun zprava() = "$ZPRAVA\t$pozadi\t${if (prizpusobit) 1 else 0}"

    /** Zpráva z telefonu; true = něco se změnilo (překreslit). Neplatná zpráva nic nemění. */
    fun prijmi(casti: List<String>): Boolean {
        if (casti.size < 3 || casti[0] != ZPRAVA) return false
        val p = casti[1].trim().toIntOrNull()?.takeIf { it in 1..3 } ?: return false
        val f = when (casti[2].trim()) { "1" -> true; "0" -> false; else -> return false }
        if (p == pozadi && f == prizpusobit) return false
        pozadi = p; prizpusobit = f
        return true
    }
}
