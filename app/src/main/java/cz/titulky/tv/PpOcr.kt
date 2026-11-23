package cz.titulky.tv

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import java.nio.FloatBuffer

/**
 * Čtení jednoho řádku textu modelem PP-OCRv6 (rozpoznávací část, ONNX Runtime).
 *
 * Řádky najde ML Kit, tenhle model je jen přečte znovu (přesnější u malého a tenkého písma).
 * Modely nejsou v repozitáři: patří do app/src/main/assets/ocr/ (viz README v té složce).
 *
 * Vstup modelu: [1, 3, 48, šířka], BGR, (x/255 − 0.5) / 0.5. Výstup: [1, čas, třídy] –
 * třída 0 = prázdno (CTC), pak znaky slovníku, poslední = mezera.
 */
internal class PpOcr private constructor(
    private val env: OrtEnvironment,
    private val session: OrtSession,
    private val znaky: List<String>,
    val nazev: String
) : AutoCloseable {

    private val vstup = session.inputNames.first()

    /** Přečte řádek (výřez z [vyrez]); prázdný text = nic jistého. */
    @Synchronized
    fun precti(radek: Bitmap): String = prectiSJistotou(radek).first

    /** Text řádku a průměrná jistota přečtených znaků (0–1). */
    fun prectiSJistotou(radek: Bitmap): Pair<String, Float> = runCatching {
        val w = radek.width
        val h = radek.height
        val px = IntArray(w * h)
        radek.getPixels(px, 0, w, 0, 0, w, h)
        val plocha = w * h
        val data = FloatArray(3 * plocha)
        for (i in 0 until plocha) {
            val c = px[i]
            // BGR: kanál 0 = modrá
            data[i] = ((c and 0xFF) / 127.5f) - 1f
            data[plocha + i] = (((c shr 8) and 0xFF) / 127.5f) - 1f
            data[2 * plocha + i] = (((c shr 16) and 0xFF) / 127.5f) - 1f
        }
        OnnxTensor.createTensor(env, FloatBuffer.wrap(data), longArrayOf(1, 3, h.toLong(), w.toLong())).use { t ->
            session.run(mapOf(vstup to t)).use { vysledek ->
                @Suppress("UNCHECKED_CAST")
                val pravd = (vysledek[0].value as Array<Array<FloatArray>>)[0]
                dekoduj(pravd, znaky) to jistota(pravd)
            }
        }
    }.getOrDefault("" to 0f)

    @Synchronized
    override fun close() { runCatching { session.close() } }

    companion object {
        const val VYSKA = 48
        private const val MAX_SIRKA = 1280
        const val SLOZKA = "ocr"

        /** Soubory modelů v assets/ocr (typ čtečky → soubor). */
        val SOUBORY = mapOf("tiny" to "PP-OCRv6_rec_tiny.onnx", "small" to "PP-OCRv6_rec_small.onnx", "medium" to "PP-OCRv6_rec_medium.onnx")
        val NAZVY = mapOf("tiny" to "PP-OCRv6 Tiny", "small" to "PP-OCRv6 Small", "medium" to "PP-OCRv6 Medium")
        /** Slovník znaků, když ho model nemá v sobě (Tiny má menší vlastní slovník). */
        val SLOVNIKY = mapOf("tiny" to "ppocrv6_tiny_dict.txt", "small" to "ppocrv6_dict.txt", "medium" to "ppocrv6_dict.txt")
        /** Typy čtečky v režimu Výkon (od nejmenšího). */
        val TYPY = listOf("tiny", "small", "medium")

        /** Je model v aplikaci? (bez načítání) */
        fun dostupny(c: Context, typ: String): Boolean {
            val soubor = SOUBORY[typ] ?: return false
            return runCatching { c.assets.list(SLOZKA)?.contains(soubor) == true }.getOrDefault(false)
        }

        /** Načte model; null = soubor chybí nebo se nepovedlo (důvod v [chyba]). */
        fun nacti(c: Context, typ: String, chyba: (String) -> Unit = {}): PpOcr? {
            val soubor = SOUBORY[typ] ?: return null
            return try {
                val bajty = c.assets.open("$SLOZKA/$soubor").use { it.readBytes() }
                val env = OrtEnvironment.getEnvironment()
                val volby = OrtSession.SessionOptions().apply {
                    // Medium je ~4× větší – víc vláken, ať nezdržuje (telefony pro Výkon mají 8 jader)
                    setIntraOpNumThreads(if (typ == "medium") 4 else 2)
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                }
                val session = env.createSession(bajty, volby)
                // slovník: v modelu (RapidOCR ho ukládá do metadat "character"), jinak assets/ocr/ppocrv6_dict.txt
                val zModelu = runCatching { session.metadata.customMetadata["character"] }.getOrNull()
                val text = zModelu?.takeIf { it.isNotBlank() }
                    ?: runCatching { c.assets.open("$SLOZKA/${SLOVNIKY[typ]}").bufferedReader().use { it.readText() } }.getOrNull()
                if (text == null) { session.close(); chyba("chybí slovník znaků (${SLOVNIKY[typ]})"); return null }
                PpOcr(env, session, slovnik(text), NAZVY[typ] ?: typ)
            } catch (e: Throwable) {
                chyba("${e.javaClass.simpleName}: ${e.message?.take(120)}")
                null
            }
        }

        /** Řádky slovníku (Windows konce řádků pryč, prázdný poslední řádek pryč). */
        fun slovnik(text: String): List<String> =
            text.replace("\r", "").split("\n").let { if (it.lastOrNull()?.isEmpty() == true) it.dropLast(1) else it }

        /**
         * Výřez řádku s malým okrajem, zmenšený/zvětšený na výšku 48 px (poměr stran zůstává).
         * null = moc malý nebo mimo obrázek.
         */
        fun vyrez(obraz: Bitmap, left: Int, top: Int, right: Int, bottom: Int): Bitmap? = runCatching {
            // ML Kit dává těsný rámeček; PP-OCR čeká řádek s okrajem (u PaddleOCR detektor rámeček zvětšuje).
            // Malý okraj vlevo uřízl svislou čáru „L“ a zbylo „_“ („_ucia:“) – do stran proto víc než nahoru a dolů.
            val okraj = ((bottom - top) * 0.15f).toInt().coerceAtLeast(2)
            val boky = ((bottom - top) * 0.4f).toInt().coerceAtLeast(3)
            val l = (left - boky).coerceAtLeast(0)
            val t = (top - okraj).coerceAtLeast(0)
            val r = (right + boky).coerceAtMost(obraz.width)
            val b = (bottom + okraj).coerceAtMost(obraz.height)
            if (r - l < 4 || b - t < 4) return@runCatching null
            val sirka = ((r - l) * VYSKA.toFloat() / (b - t)).toInt().coerceIn(16, MAX_SIRKA)
            val kus = Bitmap.createBitmap(obraz, l, t, r - l, b - t)
            Bitmap.createScaledBitmap(kus, sirka, VYSKA, true).also { if (it !== kus) kus.recycle() }
        }.getOrNull()

        /** Průměr nejvyšší pravděpodobnosti v krocích, kde model vydal znak (prázdno se nepočítá). */
        fun jistota(pravd: Array<FloatArray>): Float {
            var soucet = 0f; var pocet = 0
            for (krok in pravd) {
                var nej = 0
                for (i in 1 until krok.size) if (krok[i] > krok[nej]) nej = i
                if (nej == 0) continue
                // model by měl vracet pravděpodobnosti (softmax); kdyby vracel surová skóre, přepočítat
                val p = if (krok[nej] in 0f..1.0001f && krok.all { it >= 0f }) krok[nej]
                    else 1f / krok.sumOf { kotlin.math.exp((it - krok[nej]).toDouble()) }.toFloat()
                soucet += p; pocet++
            }
            return if (pocet == 0) 0f else soucet / pocet
        }

        /**
         * Kdy radši nechat text od ML Kitu: PP-OCR si není jistý, nebo přečetl výrazně kratší text
         * (useknutý řádek). Hodnoty jsou opatrné – PP-OCR se použije, jen když je výsledek důvěryhodný.
         */
        fun radejiMlKit(pp: String, jistota: Float, ml: String): Boolean =
            pp.isBlank() || jistota < MIN_JISTOTA || (ml.length >= 8 && pp.length < ml.length * 0.6)

        const val MIN_JISTOTA = 0.80f

        /**
         * Pojistka: PP-OCR začne řádek znakem, který na začátku titulku nedává smysl („_“, „|“),
         * a ML Kit tam má písmeno → vezme se první písmeno od ML Kitu („_ucia:“ + „Lucia:“ → „Lucia:“).
         */
        fun spojSMlKit(pp: String, ml: String): String {
            val p = pp.firstOrNull() ?: return pp
            val m = ml.trimStart().firstOrNull() ?: return pp
            return if (p in "_|[(!¦" && m.isLetter()) m + pp.drop(1) else pp
        }

        /**
         * CTC: nejpravděpodobnější třída v každém kroku, opakování a prázdno pryč.
         * Třída 0 = prázdno, 1..N = znaky slovníku, N+1 (když je) = mezera.
         */
        fun dekoduj(pravd: Array<FloatArray>, znaky: List<String>): String {
            val sb = StringBuilder()
            var predchozi = -1
            for (krok in pravd) {
                var nej = 0
                for (i in 1 until krok.size) if (krok[i] > krok[nej]) nej = i
                if (nej != 0 && nej != predchozi) {
                    sb.append(if (nej - 1 < znaky.size) znaky[nej - 1] else " ")
                }
                predchozi = nej
            }
            return sb.toString().replace(Regex(" {2,}"), " ")
        }
    }
}

/**
 * Která čtečka je zapnutá (⚙ Nastavení → Výkon → Typ čtečky). Model se načítá na pozadí,
 * do té doby (a když chybí) čte ML Kit jako dřív.
 */
internal object PpOcrVolba {
    const val KLIC = "typCtecky"
    /** Výkon čte vždy PP-OCRv6: "tiny" / "small" (výchozí) / "medium". Mimo Výkon "mlkit". */
    const val VYCHOZI = "small"
    @Volatile var typ = "mlkit"
        private set
    @Volatile var aktivni: PpOcr? = null
        private set
    /** Pro Diagnostiku: co se stalo při načítání / poslední čtení. */
    @Volatile var stav = ""
    @Volatile var posledni = ""

    private val vlakno = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "pp-nacteni") }

    /** Podle nastavení: PP-OCR jen v režimu Výkon. */
    fun obnov(c: Context) {
        val p = c.getSharedPreferences("obraz", Context.MODE_PRIVATE)
        val vykonne = p.getString(RemotePlayService.KLIC_REZIM_CTENI, "vyvazene") == "vykonne"
        val zvoleny = p.getString(KLIC, VYCHOZI).takeIf { it in PpOcr.TYPY } ?: VYCHOZI
        nastav(c, if (vykonne) zvoleny else "mlkit")
    }

    @Synchronized
    fun nastav(c: Context, novy: String) {
        if (novy == typ) return
        typ = novy
        val app = c.applicationContext
        val stary = aktivni
        aktivni = null
        vlakno.execute {
            runCatching { stary?.close() }
            if (novy == "mlkit") { stav = "čtečka: ML Kit"; return@execute }
            stav = "čtečka: načítám ${PpOcr.NAZVY[novy]}…"
            val t0 = android.os.SystemClock.elapsedRealtime()
            val model = PpOcr.nacti(app, novy) { stav = "čtečka ${PpOcr.NAZVY[novy]}: $it – čte ML Kit" }
            if (model != null) {
                if (typ == novy) {
                    aktivni = model
                    stav = "čtečka: ${model.nazev} (načteno za ${android.os.SystemClock.elapsedRealtime() - t0} ms)"
                } else model.close()
            }
        }
    }
}
