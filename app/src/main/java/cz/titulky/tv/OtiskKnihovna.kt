package cz.titulky.tv

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.JsonReader
import java.io.Reader
import java.util.concurrent.atomic.AtomicInteger

/**
 * Knihovna překladů podle otisků (z PC Překladače, soubor .pck): otisk anglické věty → český překlad.
 * Anglický text v ní není; hledá se podle [OtiskVety.kandidati], takže drobné chyby čtečky nevadí.
 *
 * Formát (uvnitř šifrovaného .pck):
 * {"format":"playcaption-otisky","verze":1,"otisky":{"0123456789abcdef":"český překlad", …}}
 */
internal class OtiskKnihovna(context: Context) : SQLiteOpenHelper(context.applicationContext, "otisky.db", null, 1) {
    init { setWriteAheadLoggingEnabled(true) }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE o (h INTEGER PRIMARY KEY, cs TEXT NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) = error("Neznámá verze knihovny otisků")

    @Volatile private var pocetCache = -1

    fun pocet(): Int {
        if (pocetCache >= 0) return pocetCache
        return readableDatabase.rawQuery("SELECT COUNT(*) FROM o", null).use { it.moveToFirst(); it.getInt(0) }.also { pocetCache = it }
    }

    fun smaz() {
        writableDatabase.delete("o", null, null)
        pocetCache = 0
    }

    /** Načte knihovnu otisků (už rozšifrovanou) a PŘIDÁ ji k načteným (Příběh + Okolí + Minihry); stejné věty přepíše. Vrátí počet vět v souboru. */
    fun nacti(reader: Reader): Int {
        val db = writableDatabase
        var pocet = 0
        db.beginTransactionNonExclusive()
        try {
            db.compileStatement("INSERT OR REPLACE INTO o VALUES (?, ?)").use { vloz ->
                JsonReader(reader).use { json ->
                    json.beginObject()
                    var format = ""
                    while (json.hasNext()) {
                        when (json.nextName()) {
                            "format" -> format = json.nextString()
                            "otisky" -> {
                                require(format == FORMAT) { "není to knihovna otisků" }
                                json.beginObject()
                                while (json.hasNext()) {
                                    val h = java.lang.Long.parseUnsignedLong(json.nextName(), 16)
                                    val cs = json.nextString()
                                    if (cs.isBlank()) continue
                                    vloz.bindLong(1, h); vloz.bindString(2, cs)
                                    vloz.executeInsert()
                                    pocet++
                                }
                                json.endObject()
                            }
                            else -> json.skipValue()
                        }
                    }
                    json.endObject()
                }
            }
            require(pocet > 0) { "knihovna je prázdná" }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        pocetCache = -1  // přidáno k předchozím → spočítat znovu
        return pocet
    }

    /**
     * Přečtená replika („Lucia: I'm ready.“) → český překlad i s mluvčím („Lucia: Jsem připravená.“), nebo null.
     */
    fun najdi(precteno: String): String? {
        if (pocet() == 0) return null
        val (mluvci, _) = OtiskVety.rozdel(precteno)
        for (h in OtiskVety.kandidati(precteno)) {
            val cs = readableDatabase.rawQuery("SELECT cs FROM o WHERE h = ?", arrayOf(java.lang.Long.parseUnsignedLong(h, 16).toString()))
                .use { if (it.moveToFirst()) it.getString(0) else null } ?: continue
            return if (mluvci != null) "${ChraneniJmen.mluvciCesky(mluvci)}: $cs" else cs
        }
        return null
    }

    companion object {
        const val FORMAT = "playcaption-otisky"

        /** Je text (rozšifrovaný .pck) knihovna otisků? (jinak starý formát en/cs) */
        fun jeOtisky(text: String): Boolean = text.trimStart().startsWith("{") && FORMAT in text.take(200)

        @Volatile private var instance: OtiskKnihovna? = null
        fun pro(context: Context): OtiskKnihovna = instance ?: synchronized(this) {
            instance ?: OtiskKnihovna(context).also { instance = it }
        }
    }
}

/** Odkud byly překlady replik od spuštění (pro Záznam): knihovna / online / offline. */
internal object PocitadloPrekladu {
    val knihovna = AtomicInteger()
    val online = AtomicInteger()
    val offline = AtomicInteger()

    fun zapocitej(zdroj: String) {
        when (zdroj) {
            "knihovna", "gtafans" -> knihovna.incrementAndGet()
            "tv", "mlkit", "offline" -> offline.incrementAndGet()
            "" -> {}
            else -> online.incrementAndGet()
        }
    }

    fun text(): String {
        val k = knihovna.get(); val n = online.get(); val f = offline.get()
        val celkem = k + n + f
        val podil = if (celkem > 0) " (knihovna ${k * 100 / celkem} %)" else ""
        return "Překlad: knihovna ${k}× · online ${n}× · offline ${f}×$podil"
    }
}
