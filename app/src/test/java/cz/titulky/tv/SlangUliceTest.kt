package cz.titulky.tv

import org.junit.Assert.*
import org.junit.Test

class SlangUliceTest {
    private fun u(s: String) = SlangUlice.uprav(s)

    @Test fun nadavkyASlangDavajiSmysluplnouAnglictinu() {
        assertEquals("Don't be such a fucking coward, man.", u("Don't be such a pussy, man."))
        assertEquals("No lie, this job is easy money.", u("No cap, this job is easy money."))
        assertEquals("My mistake, dude, I didn't know.", u("My bad, homie, I didn't know."))
        assertEquals("I swear, I'm going to do a robbery tonight.", u("On God, I'm finna hit a lick tonight."))
        assertEquals("The cops! Let's leave!", u("Five-0! Let's bounce!"))
        assertEquals("That broke car won't make it.", u("That broke-ass car won't make it."))
    }

    @Test fun slovaSBeznymVyznamemJenVeSpojeni() {
        assertEquals("Okay.", u("Bet."))
        assertEquals("I bet you didn't see that coming.", u("I bet you didn't see that coming."))
        assertEquals("Nice car, dude!", u("Nice whip, bruh!"))
        assertEquals("The bands at the club were loud.", u("The bands at the club were loud."))
        assertEquals("That's fifty thousand dollars, seriously.", u("That's fifty racks, deadass."))
        assertEquals("Buckled in? Let's go.", u("Strapped in? Let's go."))
        assertEquals("The word on the street is bad.", u("The word on the street is bad."))
        assertEquals("Susan is here.", u("Susan is here."))
    }

    @Test fun jmenaSeSchovajiAVrati() {
        val (t, jmena) = ChraneniJmen.chran("Meet me in Vice City, Lucia.")
        assertEquals(listOf("Vice City", "Lucia"), jmena)
        assertEquals("Meet me in NXAQ, NXBQ.", t)
        assertEquals("Sejdeme se ve Vice City, Lucia.", ChraneniJmen.obnov("Sejdeme se ve NXAQ, NXBQ.", jmena))
        assertEquals("Řekni to Lucia.", ChraneniJmen.obnov("Řekni to NXAQu.", listOf("Lucia")))
        assertNull(ChraneniJmen.obnov("Sejdeme se ve městě.", jmena))
        assertEquals("Leonida Keys", ChraneniJmen.chran("Leonida Keys")
            .let { (tt, j) -> ChraneniJmen.obnov(tt, j) })
    }

    @Test fun pojmyZeHry() {
        assertEquals("We need a quick robbery, then call the getaway driver.", u("We need a smash 'n' grab, then call the wheelman."))
        assertEquals("The federal agents have a helicopter.", u("The feds have a chopper."))
        assertEquals("Those are traceable money.", u("Those are marked bills."))
    }

    @Test fun aplikaceZeHrySeNeprekladaji() {
        val (t, jmena) = ChraneniJmen.chran("Pay with BuckMe and call RydeMe from the Jack of Hearts.")
        // delší jména se schovají první (pořadí značek = pořadí v seznamu jmen)
        assertEquals(setOf("BuckMe", "RydeMe", "Jack of Hearts"), jmena.toSet())
        assertFalse(t.contains("BuckMe") || t.contains("RydeMe") || t.contains("Hearts"))
        assertEquals("Zaplať přes BuckMe a zavolej RydeMe z Jack of Hearts.",
            ChraneniJmen.obnov(t.replace("Pay with", "Zaplať přes").replace("and call", "a zavolej")
                .replace("from the", "z").removeSuffix("."), jmena) + ".")
    }

    @Test fun pussyPodleSouvislosti() {
        assertEquals("Don't be a fucking coward.", u("Don't be a pussy."))
        assertEquals("It smells like ${ChraneniJmen.ZNACKA_PUSSY}.", u("It smells like pussy."))
        assertEquals("Meet me at the ${ChraneniJmen.ZNACKA_PUSSY_PALACE}.", u("Meet me at the Pussy Palace."))
        val (t, jmena) = ChraneniJmen.chran(u("It smells like pussy."))
        assertEquals("Voní to jako piča.", ChraneniJmen.obnov(t.replace("It smells like", "Voní to jako"), jmena))
        assertEquals("Voní to jako piča.", ChraneniJmen.dosad("Voní to jako PussyCZ."))
    }

    @Test fun jmenaSeSpojovnikemSeNemeni() {
        assertEquals("Bae-Luxe is here, babe.", u("Bae-Luxe is here, bae."))
    }

    @Test fun dalsiSlangZeHry() {
        assertEquals("You're acting crazy, bro.", u("You're tweakin', bro."))
        assertEquals("Hey, you want a fight?", u("Ayo, you want smoke?"))
        assertEquals("That's amazing.", u("That's fire."))
        assertEquals("He got killed last night.", u("He got smoked last night."))
        assertEquals("Let's get the money.", u("Let's get this bread."))
        assertEquals("That guy is looking suspicious.", u("That guy is looking sus."))
        assertEquals("Extiende sus alas.", u("Extiende sus alas."))
        assertEquals("The big dog barked.", u("The big dog barked."))
        assertEquals("Yo, boss!", u("Yo, big dog!"))
    }

    @Test fun jmenaJenVKontextu() {
        assertEquals(listOf("Vice City"), ChraneniJmen.chran("Welcome to Vice City.").second)
        assertEquals(listOf("VICE CITY"), ChraneniJmen.chran("WELCOME TO VICE CITY.").second)
        assertEquals(emptyList<String>(), ChraneniJmen.chran("Gambling is his only vice.").second)
        assertEquals(emptyList<String>(), ChraneniJmen.chran("She has a vice grip on him.").second)
        assertEquals(emptyList<String>(), ChraneniJmen.chran("Nice boobies, lady.").second)
        assertEquals(emptyList<String>(), ChraneniJmen.chran("I ate some ambrosia salad.").second)
    }
}
