package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelefonHryTest {
    private fun r(t: String, l: Int, top: Int, rr: Int, b: Int) = TelefonHry.Radek(t, TelefonHry.Box(l, top, rr, b))

    private fun chat(vararg zpravy: String, jmeno: String = "Jason") =
        TelefonHry.Obsah(jmeno, "", zpravy.map { TelefonHry.Polozka(TelefonHry.Typ.CIZI, it) })

    @Test fun posledniZpravaNezmiziPriSekundovemVypadkuCteni() {
        val panel = TelefonHry.StabilitaPanelu()
        val cely = chat("Almost there", "Come help", "See you tonight")
        val kratsi = chat("Almost there", "Come help")
        assertTrue(panel.prijmi(cely, false, 0))
        assertFalse(panel.prijmi(kratsi, false, 300))
        assertFalse(panel.prijmi(kratsi, false, 1300))
        assertTrue(panel.prijmi(cely, false, 1500))
        assertFalse(panel.cekaNaPotvrzeni)
        assertFalse(panel.prijmi(kratsi, false, 3000))
        assertTrue(panel.prijmi(kratsi, false, 4500))
    }

    @Test fun cekaniNaPrekladNevymazeKonecAleNovaZpravaAPosunSeUkazou() {
        val panel = TelefonHry.StabilitaPanelu()
        assertTrue(panel.prijmi(chat("Going now", "Meet me outside"), false, 0))
        assertFalse(panel.prijmi(chat("Going now"), true, 100))
        assertFalse(panel.prijmi(chat("Going now!"), true, 2200))
        assertTrue(panel.prijmi(chat("Going now", "Meet me outside", "Arrived"), false, 2500))
        assertTrue(panel.prijmi(chat("Arrived", "Thanks"), false, 2600))
        assertTrue(panel.prijmi(chat("Thanks", jmeno = "Lucia"), false, 2700))
    }

    @Test fun kratsiCteniSeMusiShodnoutASmazaniPaneluRusiCekani() {
        val panel = TelefonHry.StabilitaPanelu()
        assertTrue(panel.prijmi(chat("Hi", "Hello", "Hi"), false, 0))
        assertFalse(panel.prijmi(chat("Hi", "Hi"), false, 100))
        assertFalse(panel.prijmi(chat("Hello", "Hi"), false, 1500))
        assertFalse(panel.prijmi(chat("Hello", "Hi"), true, 4000))
        assertTrue(panel.prijmi(chat("Hello", "Hi"), true, 7500))
        assertFalse(panel.prijmi(chat("Hi"), false, 7600))
        panel.reset()
        assertTrue(panel.prijmi(chat("Hi"), false, 7700))
    }

    @Test fun napoveda() {
        assertTrue(TelefonHry.jeNapoveda(listOf("SCROLL", "SET DESTINATION ⓧ", "BACK O")))
        assertTrue(TelefonHry.jeNapoveda(listOf("REMINDERS", "SELECT", "Exit")))
        assertFalse(TelefonHry.jeNapoveda(listOf("Map updated", "BACKPACK")))
    }

    @Test fun skupinovyChat() {
        val o = TelefonHry.rozloz(listOf(
            r("Moses Watkins, Jason, L...", 78, 38, 640, 96),
            r("<", 37, 85, 55, 116),
            r("3 Members", 219, 94, 422, 128),
            r("something special about it", 73, 161, 553, 210),
            r("if they got customs", 74, 213, 427, 262),
            r("interested. That kind of", 75, 265, 501, 308),
            r("heat ain't nothing | can get", 75, 318, 567, 358),
            r("close to though. That's all", 76, 368, 548, 410),
            r("you.", 75, 418, 145, 466),
            r("@ Leonida Customs", 97, 519, 504, 567),
            r("Aside from that, some", 78, 675, 489, 706),
            r("asshole I used to know has", 79, 727, 582, 756),
            r("a Yosemite 1500 I been", 80, 779, 518, 810),
            r("wanting for a while. Lives", 79, 832, 549, 869),
            r("on Bastion Street, right off", 80, 885, 589, 926),
            r("Gellhorn Avenue.", 81, 936, 395, 970),
            r("Bastion St", 181, 1040, 379, 1075),
        ), 700, 1200)
        assertEquals("Moses Watkins, Jason, L...", o.nazev)
        assertEquals("3 členové", o.podnazev)
        assertEquals(2, o.polozky.size)
        val a = o.polozky[0]; val b = o.polozky[1]
        assertEquals(TelefonHry.Typ.CIZI, a.typ)
        assertTrue(a.text.startsWith("something special") && a.text.endsWith("That's all you."))
        assertTrue("heat ain't nothing I can get" in a.text)
        assertEquals("Leonida Customs", a.misto)
        assertEquals("Bastion St", b.misto)
        assertTrue(b.text.endsWith("Gellhorn Avenue."))
    }

    @Test fun odpovediVpravoPredelAPise() {
        val o = TelefonHry.rozloz(listOf(
            r("Donnie", 358, 28, 456, 56),
            r("Sorry bro", 442, 254, 577, 293),
            r("New messages", 248, 407, 458, 451),
            r("Signal is beeping near this", 141, 487, 507, 544),
            r("fishing spot.", 135, 535, 300, 569),
            r("Hamlet Jetty", 160, 615, 384, 660),
            r("BUT dropoff is to me NOT", 101, 732, 476, 781),
            r("Brian", 114, 782, 163, 805),
            r("••• Typing...", 70, 862, 245, 910),
        ), 700, 1092)
        assertEquals("Donnie", o.nazev)
        val typy = o.polozky.map { it.typ }
        assertEquals(listOf(TelefonHry.Typ.MOJE, TelefonHry.Typ.PREDEL, TelefonHry.Typ.CIZI, TelefonHry.Typ.CIZI, TelefonHry.Typ.PISE), typy)
        assertEquals("Signal is beeping near this fishing spot.", o.polozky[2].text)
        assertEquals("Hamlet Jetty", o.polozky[2].misto)
        assertEquals("BUT dropoff is to me NOT Brian", o.polozky[3].text)
        assertEquals("", o.polozky[3].misto)
        assertEquals("Píše…", o.polozky[4].text)
    }

    @Test fun seznamKonverzaci() {
        val o = TelefonHry.rozloz(listOf(
            r("Suggested", 120, 140, 300, 175),
            r("Brian", 230, 200, 320, 235),
            r("Her address", 230, 240, 400, 270),
            r("Messages", 120, 300, 300, 335),
            r("Chuck's Gun Shop", 230, 360, 480, 395),
            r("Paradise Taxi", 230, 520, 420, 555),
            r("Hi. Your driver has arrived...", 230, 560, 600, 590),
        ), 700, 1063)
        // seznam konverzací se nepřekládá → prázdný obsah (panel se schová)
        assertTrue(o.prazdny)
    }

    @Test fun systemOdesilatelVolby() {
        val o = TelefonHry.rozloz(listOf(
            TelefonHry.Radek("Randy, Jason, Lucia", TelefonHry.Box(230, 30, 470, 60)),
            TelefonHry.Radek("3 Members", TelefonHry.Box(290, 66, 410, 92)),
            TelefonHry.Radek("6 Messages encrypted", TelefonHry.Box(200, 300, 500, 325)),
            TelefonHry.Radek("Randy started a group chat", TelefonHry.Box(180, 350, 520, 375)),
            TelefonHry.Radek("Randy", TelefonHry.Box(60, 410, 140, 432)),
            TelefonHry.Radek("Setting up the chat. I have some", TelefonHry.Box(60, 440, 600, 474)),
            TelefonHry.Radek("plans for you two.", TelefonHry.Box(60, 478, 330, 512)),
            TelefonHry.Radek("Hey. And thanks.", TelefonHry.Box(420, 600, 640, 634), volba = true),
            TelefonHry.Radek("Yeah, let us know.", TelefonHry.Box(300, 660, 640, 694), volba = true),
        ), 700, 1100)
        assertEquals("Randy, Jason, Lucia", o.nazev)
        assertEquals(listOf(TelefonHry.Typ.CIZI, TelefonHry.Typ.MOJE, TelefonHry.Typ.MOJE), o.polozky.map { it.typ })
        assertEquals("Setting up the chat. I have some plans for you two.", o.polozky[0].text)
        assertEquals(listOf("Setting up the chat. I have some plans for you two.", "Hey. And thanks.", "Yeah, let us know."), o.kPrekladu)
    }

    @Test fun misto() {
        assertTrue(TelefonHry.jeMisto("@ Leonida Customs"))
        assertTrue(TelefonHry.jeMisto("Bastion St"))
        assertEquals("Los Bollos Deli", TelefonHry.bezIkony("HO Los Bollos Deli"))
        assertFalse(TelefonHry.jeMisto("Sorry bro"))
        assertFalse(TelefonHry.jeMisto("Gellhorn Avenue."))
        assertFalse(TelefonHry.jeMisto("Brian"))
        assertTrue(TelefonHry.jeMisto("Hit 'n' Run VC - Salton"))
        assertEquals("Hit 'n' Run VC - La Perle", TelefonHry.bezIkony("END Hit 'n' Run VC - La Perle"))
        assertTrue(TelefonHry.jeMisto("Casa de Empeño"))
        assertFalse(TelefonHry.jeMisto("whoevers looking to race, pull up"))
    }

    @Test fun jsonTamAZpet() {
        val o = TelefonHry.Obsah("Donnie", "", listOf(
            TelefonHry.Polozka(TelefonHry.Typ.CIZI, "Signal is \"beeping\".", "Hamlet Jetty"),
            TelefonHry.Polozka(TelefonHry.Typ.PISE, "Píše…")))
        val j = TelefonHry.doJson(o, mapOf("Signal is \"beeping\"." to "Signál „pípá“."), floatArrayOf(0.35f, 0.2f, 0.6f, 0.9f))
        val p = TelefonHry.zJson(j)
        assertNotNull(p)
        assertEquals("Donnie", p!!.nazev)
        assertEquals("Signál „pípá“.", p.polozky[0].text)
        assertEquals("Hamlet Jetty", p.polozky[0].misto)
        assertEquals(0.35f, p.telefon[0], 0.001f)
        assertNull(TelefonHry.zJson("nesmysl"))
    }

    @Test fun displejVObraze() {
        // tmavá scéna 320×180, světlý displej 60×110 na výšku vpravo
        val w = 320; val h = 180
        val px = IntArray(w * h) { 0xFF202830.toInt() }
        for (y in 40 until 150) for (x in 200 until 260) px[y * w + x] = 0xFFD8D8DC.toInt()
        // text v displeji (tmavé tečky)
        for (y in 60 until 140 step 9) for (x in 205 until 250 step 4) px[y * w + x] = 0xFF303030.toInt()
        val b = TelefonHry.najdiDisplej(px, w, h)
        assertNotNull(b)
        assertTrue(b!!.l in 190..205 && b.r in 255..270 && b.t in 34..45 && b.b in 145..156)
        // světlá široká zeď → není telefon
        val zed = IntArray(w * h) { 0xFFE0E0E0.toInt() }
        assertNull(TelefonHry.najdiDisplej(zed, w, h))
    }

    @Test fun odesilatelZNadpisuANadpisNahore() {
        // jen jméno odesílatele (zpráva se ještě nepřečetla) → nic k překladu, ne „Raule!“
        val a = TelefonHry.rozloz(listOf(
            r("Raul, Jason, Lucia", 230, 30, 470, 60),
            r("3 Members", 290, 66, 410, 92),
            r("Raul", 80, 700, 150, 740),
        ), 700, 1100)
        assertTrue(a.kPrekladu.isEmpty())
        val b = TelefonHry.rozloz(listOf(
            r("Raul, Jason, Lucia", 230, 30, 470, 60),
            r("Raul", 80, 700, 150, 740),
            r("You two do ok under pressure.", 60, 750, 620, 790),
            r("I'll be in touch.", 60, 795, 330, 835),
        ), 700, 1100)
        assertEquals(listOf("You two do ok under pressure. I'll be in touch."), b.kPrekladu)
        // „Dunk“ nahoře, pod ním štítek „Map Pin Expired“
        val c = TelefonHry.rozloz(listOf(
            r("Dunk", 310, 20, 390, 50),
            r("Map Pin Expired", 200, 80, 500, 110),
            r("Check the trunk when you get a", 60, 500, 620, 540),
            r("minute.", 60, 545, 200, 585),
        ), 700, 1100)
        assertEquals("Dunk", c.nazev)
        assertEquals(listOf("Check the trunk when you get a minute."), c.kPrekladu)
    }

    @Test fun kontaktySIkonouABezNadpisu() {
        val k = TelefonHry.rozloz(listOf(
            r("All Contacts", 150, 60, 420, 100),
            r("e Suggested", 60, 200, 330, 240),
            r("Jason", 160, 330, 300, 370),
            r("Halifax", 160, 480, 320, 520),
        ), 700, 1100)
        assertTrue(k.prazdny)
        // mapa / jiný světlý obraz bez nadpisu konverzace → nic
        val m = TelefonHry.rozloz(listOf(
            r("Capri Sound", 40, 400, 300, 440),
            r("Evelyn said she has info on where", 100, 700, 650, 740),
        ), 700, 1100)
        assertTrue(m.prazdny)
    }

    @Test fun jenNadpisNespadne() {
        val o = TelefonHry.rozloz(listOf(r("Andy", 310, 20, 390, 50)), 700, 1100)
        assertEquals("Andy", o.nazev)
        assertTrue(o.kPrekladu.isEmpty())
    }

    @Test fun seznamBezNadpisuSekce() {
        // odscrollovaný seznam: nahoře náhled „Hang on“, pod ním řádky konverzací
        val o = TelefonHry.rozloz(listOf(
            r("Hang on", 300, 20, 420, 50),
            r("Andy", 160, 120, 260, 150),
            r("Me again! You comin?", 160, 155, 480, 185),
            r("Randy, Jason, Lucia", 160, 230, 470, 260),
            r("This car but ours is RED.", 160, 265, 520, 295),
        ), 700, 1100)
        assertTrue(o.prazdny)
    }

    @Test fun konverzaceBezNadpisu() {
        val o = TelefonHry.rozloz(listOf(
            r("Boobie", 60, 20, 160, 50),
            r("Yo I still can't believe them jits", 60, 60, 560, 95),
            r("tried us. This the community", 60, 100, 520, 135),
            r("Southside, SW 13th St, by the", 60, 400, 560, 435),
            r("Ron Gas. Them same jits got a", 60, 440, 560, 475),
        ), 700, 1100)
        assertEquals("", o.nazev)
        assertEquals(2, o.kPrekladu.size)
        // mapa: krátké popisky → nic
        val m = TelefonHry.rozloz(listOf(r("Capri Sound", 40, 400, 300, 440), r("164 mi", 300, 600, 420, 640)), 700, 1100)
        assertTrue(m.prazdny)
    }

    @Test fun adresaNeniSeznam() {
        val o = TelefonHry.rozloz(listOf(
            r("Andy", 310, 20, 390, 50),
            r("Here's where you're going:", 60, 500, 500, 535),
            r("Mamey Circle, Waning Sands,", 60, 540, 520, 575),
            r("Leonida.", 60, 580, 200, 615),
            r("Hey I just dropped off the sticks.", 300, 700, 650, 735),
        ), 700, 1100)
        assertEquals("Andy", o.nazev)
        assertFalse(o.prazdny)
    }

    @Test fun zalomenaAdresa() {
        assertTrue(TelefonHry.jeMisto("Mamey Circle, Waning Sands, Leonida."))
        assertTrue(TelefonHry.jeMisto("Hit 'n' Run VC - Ocean Beach"))
        assertFalse(TelefonHry.jeMisto("Cool. See you soon."))
        val o = TelefonHry.rozloz(listOf(
            r("Hit 'n' Run VC", 300, 20, 450, 50),
            r("ay!! pull up to Ocean Beach!", 60, 500, 560, 535),
            r("LETS GET IT!!", 60, 540, 300, 575),
            r("Hit 'n' Run VC - Ocean", 120, 620, 520, 655),
            r("Beach", 120, 660, 230, 695),
        ), 700, 1100)
        assertEquals(1, o.polozky.size)
        assertEquals("Hit 'n' Run VC - Ocean Beach", o.polozky[0].misto)
    }

    @Test fun seznamSTeckamiAUseknutymi() {
        val a = TelefonHry.rozloz(listOf(
            r("Raul. Jason. LuCia", 250, 20, 450, 50),
            r("Brian, Jason, Lucia", 160, 120, 470, 150),
            r("Billy, Jason. Lucia", 160, 155, 470, 185),
            r("Halifax. Jason. Lucia Jo vuu lepsi", 160, 230, 600, 260),
        ), 700, 1100)
        assertTrue("a", a.prazdny)
        val b = TelefonHry.rozloz(listOf(
            r("Vicki", 160, 20, 260, 50),
            r("Fuckin Dunk, that dumbas...", 160, 55, 600, 85),
            r("Cal", 160, 200, 230, 230),
            r("If anyone asks me anythin...", 160, 235, 600, 265),
            r("Parole Officer", 160, 330, 400, 360),
            r("Last chance. You will be in...", 160, 365, 600, 395),
        ), 700, 1100)
        assertTrue("b", b.prazdny)
        // skupinová konverzace s nadpisem jmen zůstává
        val c = TelefonHry.rozloz(listOf(
            r("Raul, Jason, Lucia", 230, 30, 470, 60),
            r("You two do ok under pressure.", 60, 750, 620, 790),
        ), 700, 1100)
        assertFalse("c", c.prazdny)
    }

    @Test fun modraViceradkovaBublinaDrziPohromade() {
        // hráčovy zprávy v modré bublině (2 a 3 řádky) – dřív každý řádek zvlášť; okraj bubliny je odděluje
        val o = TelefonHry.rozloz(listOf(
            TelefonHry.Radek("Mia", TelefonHry.Box(330, 40, 390, 70)),
            TelefonHry.Radek("I just can't believe I have to write", TelefonHry.Box(60, 300, 560, 334)),
            TelefonHry.Radek("off that house. Luciaaaa!?!?!?", TelefonHry.Box(60, 342, 480, 376)),
            TelefonHry.Radek("Walk away mami! You do", TelefonHry.Box(300, 420, 640, 454), volba = true),
            TelefonHry.Radek("not want to mess with", TelefonHry.Box(300, 462, 620, 496), volba = true),
            TelefonHry.Radek("M7.", TelefonHry.Box(300, 504, 360, 538), volba = true),
            TelefonHry.Radek("It's condemned Mami.", TelefonHry.Box(340, 580, 660, 614), volba = true, okrajNad = 562),
            TelefonHry.Radek("No one gonna live in", TelefonHry.Box(340, 622, 640, 656), volba = true),
            TelefonHry.Radek("that.", TelefonHry.Box(340, 664, 420, 698), volba = true),
        ), 720, 1000)
        assertEquals(listOf(TelefonHry.Typ.CIZI, TelefonHry.Typ.MOJE, TelefonHry.Typ.MOJE), o.polozky.map { it.typ })
        assertEquals("Walk away mami! You do not want to mess with M7.", o.polozky[1].text)
        assertEquals("It's condemned Mami. No one gonna live in that.", o.polozky[2].text)
    }

    @Test fun dveBublinyTesnePodSebouPodleOkraje() {
        val o = TelefonHry.rozloz(listOf(
            TelefonHry.Radek("Mia", TelefonHry.Box(330, 40, 390, 70)),
            TelefonHry.Radek("What are you doing?", TelefonHry.Box(60, 300, 400, 334)),
            TelefonHry.Radek("Cool", TelefonHry.Box(560, 400, 640, 434), mojeBarva = true),
            TelefonHry.Radek("Sweet I'll come to you", TelefonHry.Box(330, 452, 640, 486), mojeBarva = true, okrajNad = 440),
        ), 720, 1000)
        assertEquals(listOf("What are you doing?", "Cool", "Sweet I'll come to you"), o.polozky.map { it.text })
    }

    @Test fun stitekSIkonouVZavorce() {
        assertEquals("Jack of Hearts", TelefonHry.bezIkony("(0 Jack of Hearts"))
        assertEquals("Jack of Hearts", TelefonHry.bezIkony("(GŘ Jack of Hearts"))
        assertTrue(TelefonHry.jeMisto("(0 Jack of Hearts"))
    }

    @Test fun seznamSeSkupinouNahoreNeniKonverzace() {
        // noční seznam: horní položka „Halifax, Jason, Lucia“ kolem středu, pod ní náhled → nesmí být nadpis
        val o = TelefonHry.rozloz(listOf(
            TelefonHry.Radek("Halifax, Jason, Lucia", TelefonHry.Box(150, 40, 470, 72)),
            TelefonHry.Radek("Yeah you better", TelefonHry.Box(150, 80, 380, 108)),
            TelefonHry.Radek("Moses Watkins, Jason, Lucia", TelefonHry.Box(150, 160, 560, 192)),
            TelefonHry.Radek("All good.", TelefonHry.Box(150, 200, 290, 228)),
            TelefonHry.Radek("Wyman, Jason, Lucia", TelefonHry.Box(150, 280, 460, 312)),
            TelefonHry.Radek("Youll see", TelefonHry.Box(150, 320, 300, 348)),
        ), 720, 1000)
        assertTrue(o.polozky.none { it.typ == TelefonHry.Typ.CIZI || it.typ == TelefonHry.Typ.MOJE })
    }
}
