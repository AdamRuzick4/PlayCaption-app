package cz.titulky.tv

import java.security.MessageDigest

/**
 * Otisk anglické věty pro knihovnu překladů: v knihovně (.pck) není anglický text, jen otisk.
 *
 * Sjednocení před otiskem (stejné v aplikaci i v PC Překladači):
 *  - pryč mluvčí („Lucia: “), kódy ~sl:…~, ~n~, interpunkce, mezery a velikost písmen,
 *  - znaky, které si čtečka plete, se sloučí: l/i/I/1/| → l, 0 → o, rn → m, vv → w.
 * Chyba čtečky v těchto znacích proto otisk nezmění.
 */
internal object OtiskVety {
    // i s malým písmenem: čtečka občas ukousne začátek jména („tranger:“ místo „Stranger:“)
    private val MLUVCI = Regex("^([A-Za-z][A-Za-z0-9 .'-]{1,24}):\\s+")
    private val KODY = Regex("~[a-z]+(:[0-9.:]*)?~", RegexOption.IGNORE_CASE)

    /** „Lucia: I'm ready.“ → („Lucia“, „I'm ready.“); bez mluvčího → (null, věta). */
    fun rozdel(en: String): Pair<String?, String> {
        val t = KODY.replace(en, " ").trim()
        val m = MLUVCI.find(t) ?: return null to t
        return m.groupValues[1].trim() to t.substring(m.value.length).trim()
    }

    /** Sjednocený text, ze kterého se počítá otisk („I'm ready.“ → „lmready“). */
    fun sjednot(veta: String): String {
        val s = KODY.replace(veta, " ").lowercase()
            .replace('’', '\'').replace('|', 'l').replace('1', 'l').replace('i', 'l').replace('0', 'o')
        val pismena = StringBuilder(s.length)
        for (c in s) if (c in 'a'..'z' || c in '0'..'9') pismena.append(c)
        return pismena.toString().replace("rn", "m").replace("vv", "w")
    }

    /** Otisk věty (64 bitů ze SHA-256) jako 16 znaků hex; null, když je věta moc krátká. */
    fun otisk(veta: String, mluvci: String? = null): String? {
        val s = sjednot(veta)
        if (s.length < 2) return null
        val vstup = if (mluvci.isNullOrBlank()) s else sjednot(mluvci) + "|" + s
        val h = MessageDigest.getInstance("SHA-256").digest(vstup.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(16)
        for (i in 0 until 8) sb.append("%02x".format(h[i].toInt() and 0xFF))
        return sb.toString()
    }

    /**
     * Otisky k hledání přečtené věty, od nejpřesnějšího: s mluvčím, bez mluvčího,
     * a bez jednoho „smetí“ znaku na začátku/konci (ikona tlačítka, kus rámečku).
     */
    fun kandidati(precteno: String): List<String> {
        val (mluvci, veta) = rozdel(precteno)
        val varianty = linkedSetOf(veta)
        // jeden znak navíc na začátku/konci („o BACK“, „e Leonida“), ale ne skutečná slova „I“ a „a“
        Regex("^([^\\sIiAa])\\s+(.+)$").find(veta)?.let { varianty += it.groupValues[2] }
        Regex("^(.+)\\s+([^\\sIiAa])$").find(veta)?.let { varianty += it.groupValues[1] }
        val vysledek = LinkedHashSet<String>()
        for (v in varianty) {
            if (mluvci != null) otisk(v, mluvci)?.let { vysledek += it }
            otisk(v)?.let { vysledek += it }
        }
        // celé, jak bylo přečteno (kdyby dvojtečka nepatřila mluvčímu)
        otisk(KODY.replace(precteno, " "))?.let { vysledek += it }
        return vysledek.toList()
    }
}
