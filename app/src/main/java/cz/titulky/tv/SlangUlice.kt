package cz.titulky.tv

/**
 * Pouliční slang (GTA 6, Florida/Miami, rap) → obyčejná angličtina, ještě PŘED překladem.
 *
 * Proč před překladem: překladač pak dostane celou normální anglickou větu a česky ji poskládá
 * sám (pády, rod, slovosled). Náhrada až v češtině by věty rozbíjela („Nebuď taková srab“).
 *
 * Pravidla seznamu:
 *  - jen fráze a jednoznačná slova; slovo s běžným významem (bet, cap, whip, plug, heat…)
 *    jen v typickém spojení nebo jako samostatná odpověď, ať se nekazí normální věty,
 *  - náhrada je obyčejná angličtina, kterou překladač zná,
 *  - delší fráze jsou nahoře (zpracují se dřív než jejich kratší části).
 *
 * Seznam je vlastní práce PlayCaption (jednotlivá slova a ustálené výrazy), žádné texty ze hry.
 * Doplňuj podle fotek, kde se slang přeložil špatně: originál ze hry → co znamená.
 */
object SlangUlice {

    /** ⚙ Nastavení → Slovník slangu (vypnuto = text jde do překladače beze změny slangu). */
    @Volatile var zapnuto = true
    const val KLIC = "slovnikSlangu"

    /** Fráze nebo slovo kdekoli ve větě (bez ohledu na velikost písmen). */
    private val FRAZE = listOf(
        // přísahání a zdůrazňování
        "for real for real" to "seriously",
        "on my mama" to "I swear",
        "on my momma" to "I swear",
        "on my mother" to "I swear",
        "on god" to "I swear",
        "frfr" to "seriously",
        "fr fr" to "seriously",
        "deadass" to "seriously",
        "no cap" to "no lie",
        "no capping" to "no lying",
        "stop capping" to "stop lying",
        "that's cap" to "that's a lie",
        "thats cap" to "that's a lie",
        "ten toes down" to "fully committed",
        "say less" to "understood",
        "ya tu sabes" to "you already know",
        "ya feel me" to "you understand me",
        "you feel me" to "you understand me",
        "nuff said" to "enough said",
        "my bad" to "my mistake",

        // oslovení a lidé
        "big dawg" to "boss",
        "my dude" to "dude",
        "my g" to "dude",
        "homeboys" to "buddies",
        "homeboy" to "dude",
        "niggas" to "guys",
        "nigga" to "bro",
        "homegirl" to "girlfriend",
        "homies" to "buddies",
        "homie" to "dude",
        "bruh" to "dude",
        "dawg" to "dude",
        "acere" to "buddy",
        "asere" to "buddy",
        "shawty" to "chick",
        "shorty" to "chick",
        "jits" to "kids",
        "jit" to "kid",
        "opps" to "enemies",

        // nadávky, které Google překládá doslova
        "pussy-ass" to "shitty",
        "bitch-ass" to "shitty",
        "punk-ass" to "worthless fucking",
        "pussies" to "shitheads",
        "pussy" to "shithead",

        // policie a zločin
        "five-0" to "the cops",
        "five-o" to "the cops",
        "5-0" to "the cops",
        "the jakes" to "the cops",
        "snitches get stitches" to "informers get hurt",
        "drop a dime on" to "report to the police",
        "dropped a dime on" to "reported to the police",
        "too much heat" to "too much police attention",
        "hit a lick" to "do a robbery",
        "hitting a lick" to "doing a robbery",
        "hit that lick" to "do that robbery",
        "trap house" to "drug house",
        "trapping" to "selling drugs",
        "strapped in" to "buckled in",
        "strapped" to "armed",
        "chop shop" to "illegal car workshop",
        "smash 'n' grab" to "quick robbery",
        "smash-and-grab" to "quick robbery",
        "smash and grab" to "quick robbery",
        "stick-up" to "armed robbery",
        "stickup" to "armed robbery",
        "marked bills" to "traceable money",
        "dirty money" to "illegal money",
        "wheelman" to "getaway driver",
        "the feds" to "the federal agents",
        "feds" to "federal agents",
        "chopper" to "helicopter",
        "pull the plug" to "end it",

        // peníze
        "secure the bag" to "make the money",
        "get the bag" to "make the money",

        // odchod, boj, akce
        "let's bounce" to "let's leave",
        "lets bounce" to "let's leave",
        "let's dip" to "let's leave",
        "lets dip" to "let's leave",
        "we out here" to "we're here",
        "we out" to "we're leaving",
        "catch these hands" to "get beaten up",
        "throw hands" to "fight",
        "run it back" to "do it again",
        "ride or die" to "loyal to the end",
        "chill out" to "calm down",
        "pull up to" to "come to",

        // hodnocení
        "bussin" to "really good",
        "highkey" to "really",
        "lowkey" to "honestly",
        "hella" to "very",
        "wicked up" to "very drunk",
        "vibin" to "relaxing",
        "chillin" to "relaxing",

        // zkrácené tvary
        "finna" to "going to",
        "tryna" to "trying to",
        "boutta" to "about to",
        "bout to" to "about to",
        "imma" to "I'm going to",
        "aight" to "alright",
        "ight" to "alright",
        "wassup" to "what's up",
        "whaddup" to "what's up",
        "ya'll" to "you all",
        "bae" to "babe",
        "oye" to "hey",
        "ayo" to "hey",

        // stav a chování
        "tweakin'" to "acting crazy",
        "tweakin" to "acting crazy",
        "tweaking" to "acting crazy",
        "fiendin'" to "craving",
        "fiending" to "craving",
        "zooted" to "very high",

        // nadávky na ženy (Google dává „motyka“)
        "hoes" to "sluts",
        "hoe" to "slut",

        // policie
        "fuck the pigs" to "fuck the cops",
        "fuckin' pigs" to "fucking cops",
        "fucking pigs" to "fucking cops",
        "damn pigs" to "damn cops"
    )

    /** Slovo jen v typickém spojení (samo má i běžný význam). `$1` = zachované slovo před ním. */
    private val SPOJENI = listOf(
        // „whip“ = auto, „crib“ = byt, „strap“ = zbraň, „plug“ = dealer, „dope“ = super
        "(my|your|his|her|their|our|the|a|nice|new) whip" to "$1 car",
        "(my|your|his|her|their|our|the) crib" to "$1 place",
        "(my|your|his|her|the|a) strap" to "$1 gun",
        "(my|your|his|her|the|our) plug" to "$1 dealer",
        "(that's|thats|was|is|so|pretty|real|hella) dope" to "$1 great",
        "(it's|its|that's|thats|so) lit" to "$1 great",
        "(rat|ratted|ratting) (me|him|her|us|them|you) out" to "$1 $2 out to the police",
        // „racks/bands“ = tisíce dolarů jen s číslem („bands“ samo jsou i kapely)
        "(\\d+|ten|twenty|fifty|a hundred|a few|a couple|couple) (racks|bands)" to "$1 thousand dollars",
        // „sus“ = podezřelé jen po slovese/příslovci (španělské „sus“ = jeho/její)
        "(is|so|looking|lookin'|acting|actin'|real|kinda|super|extremely|mad|hella|that's|thats|being|was|seems|sounds|pretty|mighty) sus" to "$1 suspicious",
        // „big dog“ = šéfe jen jako oslovení (jinak je to pes)
        "(yo|hey|thanks|sup|what's up|my|later|aight|alright)(,? )big dog" to "$1$2boss",
        "(a|that|you|dumb|stupid|bitch|this|fuckin'|fucking|lil'|ol') ho" to "$1 slut",
        "(want|wants|wanted|catch|catching|want some|wants some) smoke" to "$1 a fight",
        "(no|any) beef" to "$1 conflict",
        "(got|have|has|had) beef" to "$1 a conflict",
        "(that's|thats|so|straight) fire" to "$1 amazing",
        "(my|the|that|your|his|her|this|nice|fresh) drip" to "$1 style",
        "(got|get|gets|getting) (smoked|clapped|merked|capped|bodied)" to "$1 killed",
        "(smoked|clapped|merked|capped|bodied) (him|her|them|that|his|you|me)" to "killed $2",
        "(get|getting|got|make|making|secure|securing) (?:(?:this|that|the) )?bread" to "$1 the money"
    )

    /** Slovo, které je slangem jen jako celá odpověď („Bet.“ = „Jasně.“). */
    private val ODPOVED = listOf(
        "bet" to "Okay.",
        "facts" to "True.",
        "word" to "True.",
        "word up" to "True.",
        "copy that" to "Understood.",
        "roger that" to "Understood.",
        "say less" to "Understood."
    )

    // slovo nesmí být částí spojení se spojovníkem („Bae-Luxe“, „pussy-whipped“)
    private const val PRED = "(?<![\\p{L}\\p{N}'])(?<!\\p{L}-)"
    private const val ZA = "(?![\\p{L}\\p{N}])(?!-\\p{L})"

    /** „pussy“ ve smyslu ženského přirození → značka, kterou ochrana jmen vrátí jako české slovo. */
    private val SEXUALNI = Regex("(?i)$PRED(my|her|your|some|eat|eating|ate|wet|tight|fresh|smells? like|smelled like|tastes? like|get|gettin'|getting|got) pussy$ZA")
    /** Název podniku – nesmí se změnit na „coward“. */
    private val PUSSY_PALACE = Regex("(?i)${PRED}pussy palace$ZA")

    private val frazeRegex = FRAZE.map { (z, na) -> Regex("(?i)" + PRED + Regex.escape(z) + ZA) to na }
    private val spojeniRegex = SPOJENI.map { (z, na) -> Regex("(?i)$PRED$z$ZA") to na }
    private val odpovedRegex = ODPOVED.map { (z, na) ->
        Regex("(?i)^\\s*" + Regex.escape(z) + "\\s*[.!]*\\s*$") to na
    }

    /** Velké první písmeno zůstane velké („Homie, …“ → „Friend, …“). */
    private fun sVelikosti(puvodni: String, nahrada: String): String =
        if (puvodni.firstOrNull()?.isUpperCase() == true && nahrada.isNotEmpty())
            nahrada.replaceFirstChar { it.uppercaseChar() } else nahrada

    fun uprav(text: String): String {
        if (!zapnuto || text.isBlank()) return text
        for ((r, na) in odpovedRegex) if (r.matches(text)) return na
        var t = text
        t = PUSSY_PALACE.replace(t, ChraneniJmen.ZNACKA_PUSSY_PALACE)
        t = SEXUALNI.replace(t) { m -> m.groupValues[1] + " " + ChraneniJmen.ZNACKA_PUSSY }
        for ((r, na) in frazeRegex) t = r.replace(t) { m -> sVelikosti(m.value, na) }
        for ((r, na) in spojeniRegex) t = r.replace(t) { m ->
            var v = na
            m.groupValues.drop(1).forEachIndexed { i, g -> v = v.replace("$" + (i + 1), g) }
            sVelikosti(m.value, v)
        }
        // „broke-ass car“ → „broke car“ (zesilující „-ass“ překladač plete)
        t = t.replace(Regex("(?i)(?<=\\p{L})-ass(?![\\p{L}])"), "")
        return t
    }
}
