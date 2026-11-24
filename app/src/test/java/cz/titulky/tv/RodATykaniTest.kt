package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RodATykaniTest {
    private fun u(mluvci: String?, t: String) = RodATykani.uprav(t, mluvci)

    @Test fun luciaMluviZensky() {
        assertEquals("Byla jsem připravená, ale řekla bych, že jsem to udělala špatně.",
            u("Lucia", "Byl jsem připravený, ale řekl bych, že jsem to udělal špatně."))
        assertEquals("Jsem si jistá. Sama jsem to viděla.", u("Lucia", "Jsem si jistý. Sám jsem to viděl."))
        assertEquals("Přišla jsem pozdě.", u("Lucia", "Přišel jsem pozdě."))
    }

    @Test fun jasonMluviMuzsky() {
        assertEquals("Byl jsem unavený a rád bych šel domů.", u("Jason", "Byla jsem unavená a ráda bych šla domů."))
        assertEquals("Jsem tvá noční můra.", u("Jason", "Jsem tvá noční můra."))
        assertEquals("Byl jsem tam sám.", u("Jason", "Byla jsem tam sama."))
        assertEquals("Byla jsem tam sama a jsem si tím jistá.", u("Lucia", "Byl jsem tam sám a jsem si tím jistý."))
    }

    @Test fun podstatnaJmenaNaLSeNemeni() {
        assertEquals("Byla jsem v hotelu. Jsem anděl.", u("Lucia", "Byl jsem v hotelu. Jsem anděl."))
    }

    @Test fun tykani() {
        assertEquals("Jsem ráda, že jsi tady. Máš to?", u("Lucia", "Jsem rád, že jste tady. Máte to?"))
        assertEquals("Pojď sem a podívej se. Vidím tě.", u("Cal", "Pojďte sem a podívejte se. Vidím vás."))
        assertEquals("Můžeš mi to dát pro tebe? Řekni mi, co chceš.", u("Boobie", "Můžete mi to dát pro vás? Řekněte mi, co chcete."))
        assertEquals("Jestli chceš, s tebou půjdu.", u("Dre'Quan", "Jestli chcete, s vámi půjdu."))
    }

    @Test fun naViceLidiZustavaVykani() {
        assertEquals("Jděte domů. Všichni.", RodATykani.uprav("Jděte domů. Všichni.", null, "Go home. All of you."))
        assertEquals("Vy lidi potřebujete hodně.", RodATykani.uprav("Vy lidi potřebujete hodně.", null, "You guys need a lot."))
        assertEquals("Rád vidím vás oba.", RodATykani.uprav("Rád vidím vás oba.", null, "Good to see you both."))
        assertEquals("Máš to?", RodATykani.uprav("Máte to?", null, "You got it?"))
        assertEquals("Chytím jednoho z vás!", RodATykani.uprav("Chytím jednoho z vás!", null, "I'll catch one of you!"))
        assertEquals("Hej, zamete se to.", RodATykani.uprav("Hej, zamete se to.", null, "Hey, it'll get swept up."))
        assertEquals("Pal, vezmi je ven!", RodATykani.uprav("Palte, vezměte je ven!", null, "Open fire, take 'em out!"))
        assertEquals("Měl bys to opravdu zkusit.", RodATykani.uprav("Měli byste to opravdu zkusit.", null, "You should really try it."))
        assertEquals("Nic z tebe nebude.", RodATykani.uprav("Nic z vás nebude.", null, "You're worthless."))
    }

    @Test fun mnozneCisloZustava() {
        assertEquals("Udělali jste to? Jste blázni.", u(null, "Udělali jste to? Jste blázni."))
    }

    @Test fun neznamyMluvciRodNemeni() {
        assertEquals("Byl jsem tam.", u("Sam", "Byl jsem tam."))
        assertNull(PostavyHry.rod("Sam"))
    }

    @Test fun jmenaAPrezdivky() {
        assertEquals(PostavyHry.Rod.ZENA, PostavyHry.rod("Bae-Luxe"))
        assertEquals(PostavyHry.Rod.MUZ, PostavyHry.rod("Méndez"))
        assertEquals(PostavyHry.Rod.MUZ, PostavyHry.rod("Pilot Pete"))
        assertEquals(PostavyHry.Rod.MUZ, PostavyHry.rod("DRE'QUAN"))
    }

    @Test fun vypnuto() {
        RodATykani.zapnuto = false
        try { assertEquals("Máte to?", u("Lucia", "Máte to?")) } finally { RodATykani.zapnuto = true }
    }
    @Test fun tykaniPodleKoncovek() {
        assertEquals("Vydej se na North Vice Ave.", u("Boobie", "Vydejte se na North Vice Ave."))
        assertEquals("Važ si toho, vždy hledej příležitosti.", u(null, "Važte si toho, vždy hledejte příležitosti."))
        assertEquals("Zamysli se nad tím.", u(null, "Zamyslete se nad tím."))
        assertEquals("Pojď se mnou a můžeš si o tom promluvit.", u(null, "Pojďte se mnou a můžete si o tom promluvit."))
        assertEquals("Tvoje dívka právě přijela ze zahraničí, že?", u(null, "Vaše dívka právě přijela ze zahraničí, že?"))
        assertEquals("Kam jedeš? Hledáš Kate?", u(null, "Kam jedete? Hledáte Kate?"))
        assertEquals("Sejdeme se zítra.", u(null, "Sejdeme se zítra."))
    }
}
