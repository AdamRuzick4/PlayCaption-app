package cz.titulky.tv

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Šifrovaný slovník slangu (assets/gtafans/cestina_gta.bin).
 *
 * Slovník je součástí aplikace, ale v APK i v gitu je jen zašifrovaný (AES-256-GCM).
 * Klíč se do sestavy dostane z `local.properties` (playcaption.slovnikKlic) – v gitu není.
 * Sestava bez klíče funguje normálně, jen bez slangu GTA Fans Čeština.
 *
 * Formát: "PCS1" + 12 B IV + šifrovaný gzip JSONu (s 16 B GCM tagem na konci).
 */
internal object SifraSlovniku {
    private val ZNACKA = "PCS1".toByteArray(Charsets.US_ASCII)
    private const val IV = 12

    /** Je soubor zašifrovaný naším formátem (slovník nebo knihovna překladů)? */
    fun jeSifrovany(data: ByteArray): Boolean =
        data.size > ZNACKA.size && data.copyOfRange(0, ZNACKA.size).contentEquals(ZNACKA)

    fun klicZHex(hex: String): ByteArray? {
        val h = hex.trim()
        if (h.length != 64 || !h.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return ByteArray(32) { h.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    /** Rozšifruje slovník; null = špatný klíč nebo poškozený soubor. */
    fun desifruj(data: ByteArray, klic: ByteArray): String? = runCatching {
        require(data.size > ZNACKA.size + IV + 16 && data.copyOfRange(0, ZNACKA.size).contentEquals(ZNACKA))
        val sifra = Cipher.getInstance("AES/GCM/NoPadding")
        sifra.init(Cipher.DECRYPT_MODE, SecretKeySpec(klic, "AES"),
            GCMParameterSpec(128, data, ZNACKA.size, IV))
        val gz = sifra.doFinal(data, ZNACKA.size + IV, data.size - ZNACKA.size - IV)
        GZIPInputStream(ByteArrayInputStream(gz)).use { it.readBytes() }.toString(Charsets.UTF_8)
    }.getOrNull()

    /** Zašifruje slovník (pro nástroj na přípravu cestina_gta.bin a testy). */
    fun sifruj(text: String, klic: ByteArray, iv: ByteArray): ByteArray {
        require(iv.size == IV)
        val gz = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(text.toByteArray(Charsets.UTF_8)) } }.toByteArray()
        val sifra = Cipher.getInstance("AES/GCM/NoPadding")
        sifra.init(Cipher.ENCRYPT_MODE, SecretKeySpec(klic, "AES"), GCMParameterSpec(128, iv))
        return ZNACKA + iv + sifra.doFinal(gz)
    }

    /** Klíč z sestavy (v BuildConfig je zamaskovaný, aby nebyl vidět jako obyčejný text). */
    fun klicSestavy(maskovany: String): ByteArray? {
        if (maskovany.isEmpty()) return null
        val b = runCatching { java.util.Base64.getDecoder().decode(maskovany) }.getOrNull() ?: return null
        if (b.size != 32) return null
        return ByteArray(32) { (b[it].toInt() xor MASKA[it % MASKA.size].toInt()).toByte() }
    }

    /** Maska pro klíč v BuildConfig (stejná v app/build.gradle.kts). */
    val MASKA: ByteArray = byteArrayOf(0x5A, 0x13, 0x7C, 0x29, 0x44, 0x0E, 0x61, 0x37)
}
