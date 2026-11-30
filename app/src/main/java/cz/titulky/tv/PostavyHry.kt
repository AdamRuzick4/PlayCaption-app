package cz.titulky.tv

import java.text.Normalizer

/**
 * Postavy GTA 6 a jejich rod – podle jména před titulkem („Lucia: …“) se pozná, kdo mluví.
 *
 * Zdroj jmen: veřejné přehledy postav (gtabase.com/gta-6/characters, gtavice.net/characters).
 * Rod je podle popisu postavy tam, kde ho přehled uvádí, jinak odhad podle křestního jména.
 * Jméno může být celé, křestní nebo přezdívka („Dre'Quan Priest“, „Dre'Quan“, „Cisco“).
 * Postavy s neurčitým jménem (Sam, Kai, Rudi…) tu záměrně nejsou – rod se pak nemění.
 */
internal object PostavyHry {
    enum class Rod { MUZ, ZENA }

    @Volatile private var MUZI: List<String> = emptyList()
    @Volatile private var ZENY: List<String> = emptyList()

    /** Všechna jména (muži i ženy) – pro obnovení zápisu u titulků VELKÝMI. */
    internal val vsechna: List<String> get() = MUZI + ZENY

    private fun klic(s: String) = Normalizer.normalize(s.trim().lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('’', '\'')

    @Volatile private var rody: Map<String, Rod> = emptyMap()

    /** Seznamy ze šifrovaného slovníku (DataPravidel, oddíl postavy). */
    fun obnov() {
        MUZI = DataPravidel.texty("postavy.muzi")
        ZENY = DataPravidel.texty("postavy.zeny")
        rody = buildMap {
            for (j in MUZI) put(klic(j), Rod.MUZ)
            for (j in ZENY) put(klic(j), Rod.ZENA)
        }
    }

    /** Rod mluvčího podle jména před dvojtečkou; null = neznámá postava. */
    fun rod(jmeno: String?): Rod? {
        if (jmeno.isNullOrBlank()) return null
        val k = klic(jmeno)
        rody[k]?.let { return it }
        // „Jason D.“, „Pilot Pete“ → zkusit jednotlivá slova
        return k.split(' ', '.').filter { it.length >= 2 }.firstNotNullOfOrNull { rody[it] }
    }
}
