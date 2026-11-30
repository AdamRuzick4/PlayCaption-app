package cz.titulky.tv

import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class LgPruvodceIpTest {
    private fun prvky(v: View): List<View> = listOf(v) + if (v is ViewGroup)
        (0 until v.childCount).flatMap { prvky(v.getChildAt(it)) } else emptyList()

    @Test fun staryPosledniKrokVyzadujeKontroluAPoInstalaciRovnouNabidnePripojeni() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("lg_pruvodce", Context.MODE_PRIVATE)
        val puvodni = prefs.all["krok"] as? Int
        try {
            prefs.edit().putInt("krok", 4).commit()
            ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario ->
                scenario.onActivity { activity ->
                    val pruvodce = LgPruvodce(activity, {}) {}
                    pruvodce.ukaz()
                    fun zobrazen(klic: String) = WindowInspector.getGlobalWindowViews().flatMap(::prvky)
                        .filterIsInstance<TextView>().any { it.isShown && it.text == Texty.t(activity, klic) }
                    assertTrue(zobrazen("lgNadpis3"))
                    assertFalse(zobrazen("lgPripojitTv"))
                    val akce = mapOf(LgStavVerze.CHYBI to "lgInstalovatNove", LgStavVerze.AKTUALIZACE to "lgAktualizovat",
                        LgStavVerze.AKTUALNI to "lgSpustitPrijimac", LgStavVerze.NOVEJSI to "lgSpustitPrijimac")
                    for ((stav, tlacitko) in akce) {
                        val verze = if (stav == LgStavVerze.CHYBI) null else "1.0"
                        pruvodce.kontrolaHotova(LgKontrola("lg-001122334455", verze, "1.1", stav), "192.168.1.23")
                        assertEquals(listOf(tlacitko), akce.values.distinct().filter(::zobrazen))
                        assertFalse(zobrazen("lgDalsi"))
                    }
                    pruvodce.kontrolaHotova(LgKontrola("lg-001122334455", null, "1.1", LgStavVerze.CHYBI), "192.168.1.23")
                    pruvodce.instalaceHotova(LgInstalaceVysledek("1.1", false))
                    assertTrue(zobrazen("lgPripojitTv"))
                    assertTrue(zobrazen("lgSpustRucne"))
                    assertFalse(zobrazen("lgInstalovatNove"))
                }
            }
        } finally {
            val edit = prefs.edit()
            if (puvodni == null) edit.remove("krok") else edit.putInt("krok", puvodni)
            edit.commit()
        }
    }

    @Test fun navratZJinehoKrokuZachovaAdresuAChybaNesmazePassphrase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("lg_pruvodce", Context.MODE_PRIVATE)
        val puvodni = prefs.all["krok"] as? Int
        try {
            prefs.edit().putInt("krok", 3).commit()
            ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario ->
                scenario.onActivity { activity ->
                    LgPruvodce(activity, {}) {}.ukaz()
                    fun pole() = WindowInspector.getGlobalWindowViews().flatMap(::prvky)
                        .filterIsInstance<EditText>().filter { it.contentDescription == Texty.t(activity, "lgIp") ||
                            it.contentDescription == Texty.t(activity, "lgPassphrase") }
                    fun klik(klic: String) {
                        WindowInspector.getGlobalWindowViews().flatMap(::prvky).filterIsInstance<TextView>()
                            .last { it.isClickable && it.text.toString() == Texty.t(activity, klic) }.performClick()
                    }
                    pole().first().setText("192.168.1.23")
                    klik("lgRucniZaloha")
                    klik("lgZpetAutomatika")
                    assertEquals("192.168.1.23", pole().first().text.toString())
                    klik("zpet")
                    klik("lgDalsi")
                    assertEquals("192.168.1.23", pole().first().text.toString())
                    pole().first().setText("192.168.1.999")
                    pole().last().setText("ABC123")
                    fun pokyn(klic: String) = WindowInspector.getGlobalWindowViews().flatMap(::prvky)
                        .filterIsInstance<TextView>().last { it.text == Texty.t(activity, klic) }
                    assertFalse(pokyn("lgOveritTv").isShown)
                    assertTrue(pokyn("lgChybaADRESA").isShown)
                    pole().first().setText("192.168.1.23")
                    assertTrue(pokyn("lgOveritTv").isShown)
                    assertEquals("ABC123", pole().last().text.toString())
                    pole().first().setText("")
                    assertFalse(pokyn("lgOveritTv").isShown)
                    assertTrue(pokyn("lgKdeIp").isShown)
                    klik("lgZavrit")
                }
            }
        } finally {
            val edit = prefs.edit()
            if (puvodni == null) edit.remove("krok") else edit.putInt("krok", puvodni)
            edit.commit()
        }
    }
}
