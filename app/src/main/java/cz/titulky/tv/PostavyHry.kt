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

    private val MUZI = listOf(
        // hlavní a vedlejší postavy (rod z přehledu postav)
        "Jason Duval", "Jason", "Cal Hampton", "Cal", "Boobie Ike", "Boobie", "Dre'Quan Priest", "Dre'Quan",
        "Raul Bautista", "Raul", "Brian Heder", "Brian", "Wyman", "Donnie", "Dunk", "Frankie Delight", "Frankie",
        "Joey", "Kodak Black", "Kordell Grant", "Kordell", "Kyle", "Mattia Tauro", "Mattia", "Moses", "Mo",
        "Nate", "Nathan", "Niko Bellic", "Niko", "Rafa", "Tomas Caminos", "Tomas", "Tomás", "Kenton", "Kirk",
        "Tyrone", "Aldo Mendez", "Aldo", "Mendez", "Méndez", "Ernesto", "Raymond", "Ray", "Andres de Leon",
        "Andrés de León", "Andres", "Andrés", "Gustavo", "Phil", "Yago Jimenez", "Yago", "Sam the Bookie",
        // odhad podle křestního jména
        "Pilot Pete", "Pete", "Billy", "Randy", "Andy", "Abe Gonzalez", "Abe", "Abraham", "Arnold",
        "Benedict Halifax", "Benedict", "Bret Vogel", "Bret", "Doctor Bill", "Bill", "Eddie Acosta", "Eddie",
        "Felipe", "Francisco Delgado", "Francisco", "Cisco", "Giorgio Gallo", "Giorgio", "Karim", "Manuel",
        "Santino", "Vinny Capsik", "Vinny", "Camillo", "Camilo", "Cesar", "César", "Danny", "Gustavo",
        "Yasmani", "Elonzo", "Ricky", "Ian", "Rocco", "Omar", "Dardan", "Kevin", "Rocky", "Donatello", "Kent",
        "Percy", "Kamal", "Mario", "Mike", "Big Mike", "Andre", "Judd", "Royce", "Nayib", "Arlo", "Jimmy",
        "Alvan", "Zeek", "Gil", "Marcel", "Leif", "Felix", "Erjon", "Zach", "Chester", "Dale"
    )
    private val ZENY = listOf(
        "Lucia Caminos", "Lucia", "Bae-Luxe", "Roxy", "Andrea", "Evelyn Andrews", "Evelyn", "Katerina Rosselli",
        "Katerina", "Kat", "Linda", "Lori Heder", "Lori", "Mandy", "Nicole Park", "Nicole", "Petra Navarro",
        "Petra", "Shayna", "Shirley", "Stefanie Gates", "Stefanie", "Valentina", "Val", "Vicki", "Vicky",
        "Mia Caminos", "Mia", "Shanese", "Aunt Tee", "Erin Henshaw", "Erin", "Lorena Caminos", "Lorena",
        // odhad podle křestního jména
        "Sarah", "Liz", "Isabella", "Camila", "Bianca", "Peggy", "Alicia", "Jenna", "Megan", "Marissa", "Cassie",
        "Brittney", "Annabelle", "Raina", "Scarlet", "Iris", "Jacki", "Ri Ri", "Zaria"
    )

    /** Všechna jména (muži i ženy) – pro obnovení zápisu u titulků VELKÝMI. */
    internal val vsechna: List<String> get() = MUZI + ZENY

    private fun klic(s: String) = Normalizer.normalize(s.trim().lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('’', '\'')

    private val rody: Map<String, Rod> = buildMap {
        for (j in MUZI) put(klic(j), Rod.MUZ)
        for (j in ZENY) put(klic(j), Rod.ZENA)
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
