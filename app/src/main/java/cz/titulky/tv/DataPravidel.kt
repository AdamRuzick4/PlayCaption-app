package cz.titulky.tv

/**
 * Pravidla překladu PlayCaption (slang, tykání, jména, postavy…) – data, ne kód.
 *
 * Jsou součástí šifrovaného slovníku (assets/gtafans/cestina_gta.bin, oddíl „kod“). Kód modulů
 * (SlangUlice, RodATykani, ChraneniJmen…) je jen „motor“, který tato data použije; bez klíče
 * k slovníku jsou seznamy prázdné a překlad jde bez úprav.
 */
internal object DataPravidel {
    @Volatile private var koren: Map<*, *> = emptyMap<String, Any?>()

    /** Nová data → všechny moduly si přestaví pravidla. */
    fun nastav(kod: Map<*, *>?) {
        koren = kod ?: emptyMap<String, Any?>()
        PostavyHry.obnov()
        ChraneniJmen.obnov()
        VelkaPismena.obnov()
        SlangUlice.obnov()
        RodATykani.obnov()
        posluchaci.forEach { it() }
    }

    /** Moduly mimo čisté jádro (Prekladac, RemotePlayService) se přihlásí k obnově. */
    private val posluchaci = java.util.concurrent.CopyOnWriteArrayList<() -> Unit>()
    fun priObnove(f: () -> Unit) { posluchaci += f; f() }

    private fun sekce(cesta: String): Any? {
        var x: Any? = koren
        for (k in cesta.split('.')) x = (x as? Map<*, *>)?.get(k) ?: return null
        return x
    }

    fun texty(cesta: String): List<String> = (sekce(cesta) as? List<*>).orEmpty().mapNotNull { it as? String }

    fun dvojice(cesta: String): List<Pair<String, String>> = (sekce(cesta) as? List<*>).orEmpty().mapNotNull { p ->
        val l = p as? List<*> ?: return@mapNotNull null
        val a = l.getOrNull(0) as? String ?: return@mapNotNull null
        val b = l.getOrNull(1) as? String ?: return@mapNotNull null
        a to b
    }

    fun text(cesta: String): String = sekce(cesta) as? String ?: ""
}
