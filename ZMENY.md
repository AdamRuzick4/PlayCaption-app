# PlayCaption – co je v které verzi

Číslo verze se ukazuje v aplikaci vpravo nahoře (např. BETA 0.10) a v Záznamu (logu).
Od verze 0.10 se vyvíjí jen jedna aplikace (dřívější NextGen, větev `master`) – umí „Jen televize“ i „S telefonem“.
Při každé nové verzi se zvýší číslo v `app/build.gradle.kts` (versionCode + versionName) a sem se dopíše, co je nového.

## Nevydané změny

- LG: přijímač zpracuje souřadnice titulků, voleb a OCR rámečku i na televizích, kde chybí `Number.isFinite`.

## 0.23 (versionCode 36)

- ⚡ Výkon čte jen PP-OCRv6 Small (nejpřesnější); čtečka Tiny je zrušená. Kdo měl zapnutou Tiny, tomu se sama přepne na Small.

- Samsung (#35, Michal): průhlednost pozadí titulků jde měnit šipkami nahoru/dolů, platí i při vzhledu nastaveném z telefonu.

- Tykání: když postava mluví na víc lidí („you guys“, „all of you“, „one of you“), vykání zůstane; „z vás“ → „z tebe“, „Měli byste“ → „Měl bys“.

- Překlad: „Okay, okay“ už nedělá „Okay, Okay“; velké písmeno se nedává po „50.“ ani „Mr.“.

- Slang: bread → prachy i „můj chleba“, set of wheels → kára, noggin → hlava, Keys (čtvrť) i malým písmenem, that safe → trezor, got armor → mají vesty, Peace → Měj se, bitching → fňukat, bitchin' → bomba, life's a bitch → život je pes, that's a bitch → otrava, punk bitch → sráč.

- Vlastní knihovna překladů přijímá kromě polí original/czech i kratší en/cs.

- Rychlý náhled překladu je nově ve výchozím stavu vypnutý (titulky nepřeskakují z doslovného na hotový překlad); kdo má slabší připojení, zapne si ho v ⚙ Nastavení → Překlad. Kdo si ho už zapnul, tomu zůstane zapnutý.

- LG: po výpadku UDP nebo spojení aplikace se službou se příjem automaticky obnoví.
  Opakování mají rostoucí prodlevu a skončí při zavření přijímače.
  Při prvním hledání telefon aktivně osloví LG. Pokud ji síť neohlásí, lze běžící
  přijímač ověřit přímo podle IP a vybrat jej jako výstup titulků.
  Telefon po změně IP znovu najde vybranou LG podle jejího ID.
  Stav služby se pravidelně kontroluje i během ticha ve hře; po návratu zůstane Story na stejné
  stránce se zbývajícím časem. Formát UDP zpráv ani výstup do ostatních TV se nemění.

- Tykání: kromě seznamu slov i podle koncovek sloves (vydejte → vydej, važte → važ, hledejte → hledej, zamyslete → zamysli, jedete → jedeš, hledáte → hledáš); jména jako Kate zůstanou.

- Překlad podle mise (test16): Appreciate it, always looking for, hooking you up, green ass, shit up, hanging out over by, my bread → peníze, double iron → dvě bouchačky, they shit, a nigga like → chlap jako, twelve pull up → policajti, come to think of it, drive shithead, shit-for-brains, y'all can; chráněné El Joven Blvd a Jay-son.

- Další čtvrti, ostrovy a zátoky GTA 6 chráněné před překladem (Tortoise Lake, Venetian Islands, Little Haiti, Vice Point, Outer Keys, Goose Key, Starfish Island, Wild Hog Point, Stockyard, Crosstown, Southside, Bayside, Rockridge a další – celkem 46).

- Překlad podle mise s Boobiem a Dre'Quanem: good bread → slušné peníze, all up in there, innit, 'ey, mandem, spin a record, get you lit, turn the fuck up, fuck being shy, out this bitch, do you dirty, where we headed, throwing up money, fresh off the boat, ain't player, real project, homeboys, bad bitch → žhavá kočka; nigga → brácho; „fena“ → „mrcha“; „v Vice City“ → „ve Vice City“; jméno mluvčího s jedním chybným písmenem („Booble“, „DreQuan“) → známá postava.

- Překlad podle hraní (test15): „go fuck with somebody who cares“ → „běž otravovat někoho, koho to zajímá“, „Lookin' good“ → „vypadáš dobře“, „don't give a shit“ → „je mi to u prdele“, „a real peach“ → „zlatíčko“, „can of duster“ → „plechovka stlačeného vzduchu“, „scraggly ass roach“ → „vychrtlej zasranej šváb“, „chlape“ → „kámo“; po „!“ a „?“ další věta s velkým písmenem.

- Diagnostika: nahoře oddíl „poslední titulky (přečteno → česky)“ – posledních 30 přeložených titulků, co čtečka přečetla a co se ukázalo.

- Smetí před jménem mluvčího (ikona přečtená jako „69“, „©“, „-“) se zahodí: „69 Jason: …“ → „Jason: …“. Jen před známou postavou a jen když je oddělené mezerou.

- ⚡ Výkon (PP-OCRv6): když si čtečka u řádku není jistá (pod 80 %) nebo přečte výrazně kratší text, použije se text od ML Kitu. V Diagnostice je vidět „(ML Kit N×)“.

- Diagnostika (Záznam) na telefonu byla prázdná: nápověda ve spodní liště měla nulovou šířku, lámala se po písmenech a vytlačila záznam. Opraveno; přibylo tlačítko Kopírovat (celý záznam do schránky).

- Názvy míst a podniků z GTA 6, které Google překládal jako běžná slova, zůstanou: Final Chapter, Washington Beach, Hamlet, Waning Sands, Pelican Valley, Peacock Bay, Kitty Litter, Thrillbilly Mud, Decor District, Buckskin Swamp, Emerald Springs, Leaf Links, Rusty Anchor.
- „the Keys“ (souostroví v Leonidě) zůstane jako název – „I live in the Keys“ → „Bydlím v Keys“, ne „v Klíčích“; klíče („the keys“) se dál překládají.

- ⚡ Výkon (PP-OCRv6): širší výřez řádku do stran, aby se neuřízlo „L“ („_ucia“), a když PP-OCR začne řádek „_“ nebo „|“, vezme se první písmeno od ML Kitu.
- Jméno mluvčího přečtené s chybným prvním písmenem („_ucia:“, „|ason:“) se opraví na známou postavu („Lucia:“), aby fungoval rod, tykání i knihovna.

- **Integrace (#27, #53, #54, #56, #55, #57 + telefon-panel):** jedna vlastní knihovna překladů (SQLite) pro oba
  režimy; tlačítko v ⚙ Nastavení → Překlad i v Co překládat ji sdílí a knihovna má vždy přednost (slang, rod ani
  tykání ji nepřepisují). Jednoznačné fráze z profilu GTA přesunuté do assets/gtafans (platí i ve Standardním režimu,
  kde se hraje GTA 6); profil GTA ve Story řeší jen význam podle předchozích replik, rod mluvčího PostavyHry + RodATykani.
  Volba překladače pro Příběhový režim (Google / DeepL / offline) je v ⚙ Nastavení → Překlad. GTA Fans Čeština se
  používá jen při překladu do češtiny.
- Na telefonu a tabletu lze načíst vlastní JSON s poli `original` a `czech` přes Co překládat → Vlastní knihovna překladů. Nalezená replika má v českých dialozích přednost i před profilem GTA.

- V českém Příběhovém režimu lze zapnout místní profil GTA pro slang, význam podle předchozích replik a rod u označeného mluvčího. Ostatní věty překládá zvolený překladač.

- Story: volitelný DeepL s vlastním šifrovaně uloženým API klíčem a samostatným
  kontextem předchozích stabilních replik. Překládá a zobrazuje se pouze nový text;
  paměť rozlišuje překladač, jazyk a kontext. Nově lze zvolit také místní ML Kit.
  Výchozí Automaticky i Standardní režim zůstávají. Časové limity a protokoly TV
  se nemění; kvalita češtiny a fyzická přejímka s reálným DeepL účtem ještě zbývá.

- **LG: starší televize s webOS 3.x** (ověřeno na LG 43UH6107, webOS 3.4, Node 0.12, Chromium 38).
  Přijímač na nich padal kvůli chybějícím funkcím (`Buffer.from`, `dgram.send` se 4 argumenty,
  `Array.find`, `findIndex`, `Array.from`, `trimEnd`…). Doplněné náhrady (`webos/app/polyfill.js`,
  začátek `service.js` a `protocol.js`). Přijímač posílá vlastní UDP zprávy ve formátu, který podporuje
  i starý Node.js. Telefon ověřuje odpověď podle IP, ID vybrané LG a jednorázového kódu dotazu. Hlídá, jestli
  přijímač běží, a když ho TV zavře (stará LG to dělá zhruba po 2 minutách), spustí ho znovu
  nad aktuálním obrazem přes uložené spárování (`LgUdrzovani`).

- LG v nabídce zobrazuje stav příjmu i při odmítnutí prodloužení překryvu. Případná chyba přijímače zůstane čitelná také nad obrazem.

- LG průvodce při návratu z dalších možností instalace zachová rozepsanou IP. Chybnou adresu označí přímo v poli, takže při opravě není potřeba znovu opisovat Passphrase.

- Nadávky zůstávají sprosté (ověřeno živým Googlem): suck my dick → „Vykuř mi péro“, pussy → „sráč“ (Ty sráči!),
  lil punk → „malej spratek“, my shit → „moje zasrané věci“, homie/my dude → „kámo“, five-0/po-po → „policajti“,
  shawty → „kočka“, bitch ass motherfucker → „zasranej hajzl“, real/big ass X → „zasraná X“, got your back → „budu ti hlídat záda“,
  „lose my shit“ → vyšilovat; asi 40 celých nadávek přímo česky (fuck off, go fuck yourself, piece of shit, who gives a fuck…)
  a opravy doslovných chyb Googlu (vysát péro, Ty píchne, Sakra jo → Kurva jo, „, člověče“ → „, kámo“).
- Titulky psané celé VELKÝMI (ve hře přes 3 400 replik) Google vracel nepřeložené („SUCK MY DICK!“). Před překladem se
  převedou na běžný zápis; jména (JASON → Jason) a zkratky (WTF, VCPD, OG) zůstanou.
- GTA Fans: další hovorové výrazy podle četnosti ve hře – this shit, my shit (věci), , dog (kámo), nice ride (kára),
  fuck around, pissed, get your ass, chick, hell of a, kick your ass, the hood, got your back, real talk,
  „X ass“ zesílení, in this bitch, lil punk / punk, lil, španělské pendejo/cabrón/órale/vámonos; pořadí pravidel podle souboru.
- Překlad: rychlý (doslovný) náhled až po 0,4 s čekání na Google (dřív 0,15 s) a jde vypnout
  v ⚙ Nastavení → Překlad → Rychlý náhled překladu – titulek pak neproblikne nejdřív doslovně.
- Chráněná jména: víceslovné názvy (Vice City) i VELKÝMI písmeny, jednoslovná jen přesně – „vice“, „boobies“
  nebo „ambrosia“ v běžné větě se dál normálně přeloží.
- Překlad: **Vlastní knihovna překladů** (⚙ Nastavení → Překlad → Načíst soubor). Uživatel si nahraje vlastní
  JSON (original + czech, ostatní pole ignoruje); soubor zůstává jen v telefonu (files/vlastni_knihovna.tsv),
  v aplikaci ani v gitu žádné texty nejsou. Celá replika se najde bez ohledu na velikost písmen, apostrofy,
  interpunkci a herní značky (~sl~, [smích]); repliky po částech se uloží i po částech; zápor ani půlka věty
  se neshodují. Nalezená replika jde rovnou, bez překladače a beze změn. Chybný soubor = chyba, předchozí zůstane.
- Překlad: modul **GTA Fans Čeština** (assets/gtafans/cestina_gta.json + GtaCestina.kt, ⚙ Nastavení → Překlad).
  ~130 výrazů slangu (drogy, peníze, zbraně, policie, násilí, lidé, hodnocení, akce, zkratky), ~80 krátkých
  hlášek rovnou česky („Hell yeah!“ → „Kurva jo!“), pravidla tónu („as fuck“), opravy OCR a doslovných chyb
  překladače. Ověřeno na textech hry jen jako analýza (bez textů v aplikaci); ~14 µs na větu.
- Slovník slangu ověřený na textech ze hry (jen analýza, texty v aplikaci nejsou): „pussy“ podle souvislosti
  (nadávka → srab, jinak „piča“), „Pussy Palace“ jako název, „sus“ a „big dog“ jen ve slangovém spojení,
  slova se spojovníkem (Bae-Luxe) se nemění, nové výrazy: ayo, tweakin', zooted, hoe/ho, want smoke, beef,
  that's fire, drip, got smoked/clapped, get this bread, fuck the pigs.
- Telefon: posuvník „Délka“ i ve Standardním režimu (vlastní hodnota) – jak dlouho zůstane český titulek
  po zmizení anglického (50–200 %). Příběhový má dál svou délku.
- Překlad: slovník slangu + pojmy ze hry (smash 'n' grab, stick-up, marked bills, wheelman, feds, chopper);
  chráněné názvy aplikací a míst GTA 6 (BuckMe, RydeMe, WAiNK, Snapmatic, Scooter Bros, Jack of Hearts, VCIA…).
- Uvítání: místo odkazu na Facebook skupinu text, že stránka PlayCaption pro novinky a hlášení problémů se teprve připravuje.
- Překlad: ⚙ Nastavení → „Tykání a rod postav“ (výchozí zapnuto). Vykání z Google se převede na tykání
  („Máte to?“ → „Máš to?“) a podle jména před titulkem se opraví rod první osoby („Lucia: Byl jsem…“ →
  „Byla jsem…“). Knihovna postav GTA 6 s rodem (celá jména, křestní jména, přezdívky).
- Telefon: režim „Výkonné“ přejmenován na „⚡ Výkon“. V Nastavení tlačítko ZVOLIT (zelené Vyvážené / červený Výkon),
  pod Čtením titulků dioda „Režim výkonu dostupný / aktivní“ (v testu svítí všem), popis „Nastavení typu čtečky“.
- Telefon: ⚡ Výkonné čte vždy PP-OCRv6 (Typ čtečky jen Tiny / Small, výchozí Small); ML Kit v něm jen najde řádky.
- Telefon: Čtení titulků jen Vyvážené (DOPORUČENO) a ⚡ Výkonné; Úsporné odebráno (telefony ho nepotřebují).
- Telefon: výběry v ⚙ Nastavení (Čtení titulků, Typ čtečky, Pozadí titulků) se otevírají zvlášť, ťuk jen označí,
  „Uložit nastavení“ použije a vrátí do Nastavení. Pozadí titulků má ilustrační náhled. „Kam překlad voleb“
  (automaticky / ručně, červený rámeček) je zpět jen na hlavní obrazovce.
- Telefon (test): ⚙ Nastavení → Čtení titulků → Výkonné (blesková animace „Režim výkonu aktivní“) odemkne
  „⚡ Typ čtečky“: ML Kit / PP-OCRv6 Tiny / PP-OCRv6 Small. ML Kit dál najde řádky, PP-OCRv6 je přečte;
  přepnout jde během hry. Diagnostika ukazuje čas čtení („čtečka … ms“). Modely (assets/ocr) nejsou v gitu,
  bez nich čte ML Kit jako dřív. Nová závislost ONNX Runtime (MIT) – před vydáním doplnit licence.
- Telefon: ⚙ Nastavení → Vzhled titulků na televizi: velikost textu (jen písmo, šířka rámečku zůstává
  podle hlavní obrazovky), pozadí 1 bez / 2 střední / 3 plné (jako dřív) a „Přizpůsobit pozadí textu“
  (delší text se neusekne, pozadí se zvětší). Velikost textu jde v titulku, takže funguje se všemi televizemi;
  pozadí a přizpůsobení posílá telefon novou zprávou PCZ1 (Android TV; LG/Samsung od nového balíčku přijímače,
  starší přijímače ji ignorují). Písmo voleb je zpět na hlavní obrazovce.
- Telefon: ⚙ Nastavení → „Běžet i při zamčeném telefonu“. Zapnuté = titulky jdou do televize dál i se
  zhasnutým displejem (dřív jen u LG, jinak konec po minutě). Výchozí vypnuto.
- Telefon: nové ⚙ Nastavení (tlačítko vedle Režimu). Čtení titulků (Úsporné / Vyvážené – doporučeno /
  Výkonné – připravujeme), vyšší snímání obrazu 1080p, slovník slangu, písmo voleb a „kam překlad voleb ručně“.
  Hlavní obrazovka je kvůli tomu čistší. Úsporné čtení vypne druhé čtení světlých scén.
- Překlad: slovník pouličního slangu (GTA 6, Florida) – slang se před překladem nahradí obyčejnou
  angličtinou, ať věta dává smysl („Don't be such a pussy“ → „Nebuď takový srab“, ne „kočička“).
- Překlad: jména postav, míst a gangů z GTA 6 (Vice City, Leonida, Lucia, Jason…) se nepřekládají.
- Čtení: velké „I“ přečtené jako „|“ nebo malé „l“ (tenké písmo GTA 6) se před překladem opraví.
- Oprava: na tabletu (a telefonu, kde se hlavní obrazovka vejde bez posouvání) se zelený pruh Stav
  roztáhl přes celou obrazovku a zbytek nebyl vidět. Výplň pruhu už sama neurčuje jeho výšku.
- Volby odpovědí: nový červený rámeček „Kam překlad voleb“. Automaticky = jako dosud (vedle žlutého
  rámečku), Ručně = překlad voleb i textu (dopis, SMS) se na televizi ukáže tam, kde je červený rámeček.
  Zatím jen pro televize s Androidem; přijímače LG a Samsung ukazují překlad dál automaticky.
- Volby a text (dopis, SMS): posuvník „Písmo voleb“ (40–150 %, výchozí 70 %) – překlad už není
  zbytečně velký proti originálu. Jen televize s Androidem.
- Telefon: kompaktní horní panel – „Režim: Standardní ◯ Příběhový“ a „Snímání obrazu: nižší ◯ vyšší“
  jako dva malé přepínače vedle sebe, délka zobrazení na jednom řádku, stav při běhu jen jeden řádek
  (podrobnosti při potížích a v Diagnostice). Mini televize je vidět hned bez posouvání.
- Telefon: volba „Snímání obrazu nižší / vyšší“ (720p / 1080p). 1080p = ostřejší zdroj pro malé písmo (GTA 6), 10 Mb/s po Wi-Fi;
  ve Standardním režimu se čte v plné kvalitě, v Příběhovém zmenšené jako 720p (fronta stíhá). Výchozí zůstává 720p, platí od dalšího připojení k PS5.
- Telefon v režimu do televize: přepínač Standardní / Příběhový, délka zobrazení a stav se posouvají
  spolu se stránkou (nezabírají pevně místo nahoře). Stav televize je jeden krátký řádek
  „📺 název · titulky se posílají“.
- Když telefon nebo tablet na světlém obraze nepřečte dialog ani nápovědu,
  může jednou zopakovat OCR se zvýrazněnými bílými tahy písma.
  Jen ve Standardním režimu – v Příběhovém druhé čtení každého světlého snímku zahltilo frontu.

- LG: volitelné prodloužení Developer Mode přímo u LG, když při používání zbývá nejvýše týden.

## 0.22 (versionCode 35)

Co je nového pro hráče:
- **Nový, jednodušší vzhled.** Televize má všechno na jedné obrazovce: Jazyk, Stav, Konzole,
  Co překládat a velkou volbu „Jak chceš hrát?“. Telefon vede krok za krokem (1–4) až k tlačítku
  „▶ Hrát“. Stav spojení se při připojování plní zeleně a po připojení ukáže
  „PlayStation připravena“ / „Xbox připraven“.
- **Povolení zobrazení na TV** je velké pulzující tlačítko hned pod logem – stačí zmáčknout OK.
- **Diagnostika:** najeď ovladačem na logo PlayCaption a zmáčkni OK – záznam se ukáže přes celou
  obrazovku a posouvá se šipkami. Při potížích ho vyfoť a pošli.
- **PS5 se už nezasekne** při opakovaném připojování (dřív pomohl jen restart konzole)
  a na TV zmizel **dvojitý zvuk / ozvěna**.
- **Příběhový režim i na Android TV** v režimu „S telefonem“.
- **Víceřádkové titulky** se už neztrácejí a stav konzole ukazuje, co se opravdu děje
  (připojuji / čekám na obraz / obraz chodí).
- **Spolehlivější přihlášení PlayStation** přes telefon.
- **LG televize:** přijímač 0.2.3 (lepší vyhledání TV, instalace i na webOS 5).
  Aktualizace: v telefonu otevři průvodce LG, **krok 4** – ukáže, jestli máš aktuální verzi,
  nebo nabídne instalaci novější.
- Díky Rudolfu Nohalovi (LG, opravy chyb a vývoj celé aplikace) a Michaelu Šubákovi (Samsung).

Technické podrobnosti:
- Vzhled 0.22 (jen popisky a rozložení, funkce stejné): televize má hlavní obrazovku
  v mřížce (Jazyk | Stav, Konzole | Co překládat, Podpora | Jak chceš hrát?).
  Pruh Stav se při připojování plní průhledně zeleně a po připojení zezelená
  („PlayStation připravena“ / „Xbox připraven“); rozsvítí se i řádek konzole.
  Povolení zobrazení je velké tlačítko hned pod logem, po povolení zezelená.
  „Překrývat původní titulky“ → „Zakrýt anglické titulky“ (Ano / Ne).
  Telefon: očíslované kroky 1–4, nahoře jeden pruh stavu, „▶ Hrát“.
- Diagnostika: najetí na logo ukáže „DIAGNOSTIKA – Zmáčkni OK“, záznam je přes celou
  obrazovku a posouvá se šipkami ▲▼ (podržení OK dál přidá tlačítko Vývoj).
- LG průvodce: odstraněna zastaralá věta, že na LG je potřeba Standardní režim.
- Poděkování v aplikaci: Rudolf Nohal (LG, opravy chyb a vývoj celé aplikace) a Michael Šubák (Samsung).

- PC-001: Android zachová kompletní víceřádkový text, když OCR na nezměněném
  obrazu opakovaně vynechá již přečtené řádky. Při skutečné změně snímku zůstává
  původní potvrzování kratšího textu a zmizení; opravy a doplňování jsou zachované.
- Žlutý rámeček nepřijímá opožděné OCR po zahájení novějšího čtení. Záznam navíc
  rozlišuje počty řádků před/po výběru a stabilizaci. Původní scénu Alan Wake 2
  je ještě potřeba ověřit při hraní; LG protokol, přijímač ani FPS se nemění.
- PS5: pomocný Remote Play stream na telefonu ani Android TV neotevírá zvukové
  přehrávání a nepředává PCM do přehrávací fronty. Odstranění dvojitého zvuku
  nemění HDMI, systémovou hlasitost ani opravu sessionFree; dekodér dál odčerpává
  buffery a končí přes EOS. Nové nativní regrese ověřují obě přehrávací cesty.
- PS5: nativní oprava zámku audio dekodéru. Po nedostupném vstupním bufferu
  chybová větev nově odemkne mutex, na který jinak při ukončení čekal sessionFree.
  Stejná oprava v ARM knihovnách TV i telefonu; šest regresí se skutečnými vlákny.
  Časové limity, kodeky a síťové chování se nemění. Přejímka nových knihoven na TCL zbývá.
- GL plocha i YUV ImageReader patří konkrétní PS5 Session a zavírají se až po
  úspěšném dispose. Nový pokus ani konec služby výstup živého dekodéru nezavře;
  při blokujícím či chybném úklidu zůstává držený. Obsluha YUV pokračuje do
  dokončení posledního výstupu, aby starý dekodér mohl dokončit práci.
- Telefon i TV ignorují události již ukončené PS5 relace. Po třech připojených
  pokusech bez jediného snímku se opakování v procesu zastaví s návodem na
  Vynutit ukončení, bez mazání dat. První skutečný snímek průběžnou řadu selhání
  vyčistí; samotný handshake nikoli. Obsazení PS5 má samostatné počítadlo a log.
- PS5 diagnostika zaznamená první dekódovaný snímek z GL/YUV/paměti i na telefonu
  a velikost sdíleného nativního logu před/po vytvoření, po připojení a po úklidu.
  Prázdný chiaki.log se neinterpretuje jako důkaz chybějících video paketů.
- Diagnostika PS5 bez obrazu: ID relací, délky jednotlivých kroků ukončování,
  upozornění se stackem při překročení pěti sekund a záznam hlídače/YUV/GL.
  Adamův report z TCL potvrdil blokování `setSurface(null)` před `stop()`.
  Ukončení nově používá `stop()` → `dispose(join/free)` bez samostatného
  odpojování Surface. Nová oprava čeká na opakovanou přejímku stejné TCL.
  První selhání GL a stav příjmu titulků z telefonu jsou viditelné
  v Záznamu. Postup přejímky: `docs/PS5-BEZ-OBRAZU.md`.
- Automatická volba obrazu TV se potvrzuje skutečným snímkem, ne časovačem.
  Po doloženém YUV výpadek sám nepřepíná na GL; neověřený GL pokus bez snímků
  vrací stávající hlídač na YUV. Stará volba GL se nejprve zachovává a ověřuje,
  telefon, kodeky, časy připojení a spárování zůstávají. Přejímka TCL ještě zbývá.
- PSN přihlášení: staré karty a formuláře prohlížeče už nemohou odeslat použitý
  kód do nového pokusu. Otevřená stránka, formulář i QR patří jednomu pokusu;
  skutečné chyby jeho ověření zůstávají viditelné.
- PSN přihlášení: prohlížeč potvrzuje uložený účet až po ověření u Sony, kontrole
  Account ID a úspěšném zápisu na zařízení. Během ověřování ukazuje průběh;
  konkrétní chyba zůstává viditelná v aplikaci i na webové stránce.
- Opakované odeslání stejného kódu nespouští další výměnu. Zrušený pokus nesmí
  později přepsat účet; PIN párování čeká na dokončené přihlášení.
- Instrukce rozlišují telefon/tablet a Android TV. Telefon u LG/Samsungu zadává
  PIN z PS5 přímo, bez návratu přes Home na TV. Android TV zachovává přihlášení
  telefonem přes QR a místní síť. Verze APK ani TV přijímačů se tímto krokem nemění.

- Samsung: oprava nestabilního testu potvrzení dočtené Story repliky. Simulovaný
  čas ověřuje i případ, kdy 1 400 ms ještě nestačí kvůli fázi vykreslovacího tiku.
  Časování přijímače ani doba zobrazení titulků se nemění.
- Android TV v režimu „S telefonem“ nově umí Story: měří stránky podle boxu,
  zachovává čtecí čas při pauze, skrývá text mimo vstup a při volbách a potvrzuje
  dočtení poslední stránky. Opakované pakety čtení nerestartují; staré generace
  neobnoví zrušený text. PCS1 Story je oddělené od stávajícího předání spárování.
- U všech TV včetně Androidu se Story aktivuje až po platném PCA1 od
  zvoleného cíle. Do té doby pokračuje Standardní výstup; přenos se přepne až
  s první Story stránkou. Staré titulky se po návratu na Standardní neopakují,
  volby zůstávají funkční. Starší Android TV bez podpory zůstane na Standardním
  výstupu; je nutné aktualizovat telefon i TV. Místní Story, LG/Samsung protokol
  a režim „Jen televize“ se nemění. Přejímka na TCL zatím neproběhla.
- Stav konzole už nezelená pouhým spuštěním služby: rozlišuje čekání na spojení,
  čekání na první snímek, příjem a výpadek obrazu. V běžném UI jsou krátké hlášky;
  úplné důvody a technické podrobnosti zůstávají v Záznamu.
- Fatální důvod (např. požadavek PS5 na přihlašovací PIN) zůstává viditelný
  i po zastavení služby; nový pokus nebo ruční vypnutí jej vyčistí.
- Výstup do TV ukazuje chyby UDP odesílání a otevřeně uvádí, že přijetí a zobrazení
  nejsou potvrzené. Android přijímač hlásí chybu soketu, oprávnění či okna překryvu
  a skrytí mimo TV vstup. Aktuální stavy jsou i v Záznamu.
- Beze změny formátů paketů pro LG, Samsung a Android TV, kodeků a nastavení.

- LG průvodce odděluje úspěšnou instalaci a přijetí požadavku na spuštění od
  samostatné kontroly běžícího přijímače. Potvrdí jen LG se shodným ID i IP,
  ukáže čas kontroly a zapíše výsledek do Záznamu. Opožděné/zrušené hledání se ignoruje.
- Kontrola využívá stávající discovery včetně staršího ohlášení bez nového ACK.
  Nemění výstup titulků, přenosové protokoly ani instalační balíček.

## 0.21 (versionCode 33)

Co je nového pro hráče:
- **LG televize (webOS):** titulky z Android telefonu nebo tabletu se zobrazí i na LG. Telefon do LG sám nainstaluje přijímač titulků (TV musí mít zapnutý Developer Mode). Ověřeno na LG C5. Autor: Rudolf Nohal.
- **Příběhový režim (telefon/tablet, volitelný):** repliky se ukazují postupně za sebou, žádná se nepřeskočí a každá svítí tak dlouho, aby se dala přečíst. Rychlost čtení 50–200 %, při volbách ve hře se čtení zastaví. Když se fronta nahromadí, aplikace sama zrychlí a pak se vrátí k nastavené rychlosti. Výchozí je dál Standardní režim. Autor: Rudolf Nohal.
- **Více televizí v telefonu:** profily televizí s vlastním nastavením polohy a oblastí titulků.
- **Méně blikání a chyb ve Standardním režimu:** zkracující se nebo dopisovaný titulek se ukáže až po potvrzení dalším čtením, starý pomalý překlad už nepřepíše nový titulek.

Technické podrobnosti:
- Story experiment: konzervativní skládání nedokončených anglických vět před překladem, ID/revize zdrojů, omezené čekání a oddělení následující věty. Volby a přetížená fronta čekání ukončí; Standardní režim a LG protokol zůstávají. Bez oprav jednotlivých slov a bez AI služby. Herní přejímka ještě probíhá.

- Story: od tří čekajících replik se časování automaticky exponenciálně zkracuje, nejvýše na polovinu uživatelské doby a ne pod podporovaných 50 %. Platí od další stránky, bez zahazování replik; po odbavení se vrací nastavená rychlost. Stav ukazuje aktivní dohánění. LG aktualizace není potřeba.

- Story: podle herní přejímky GTA V je základní čtecí doba o 20 % kratší; výchozích 100 % nyní odpovídá předchozím 80 %. Shodný výpočet Android/LG 0.2.1, Standardní režim beze změny.

- Integrační větev Story spojuje správu TV profilů, instalátor a Developer Mode s Android čtecí frontou. LG 0.2.0 podporuje Standardní i Příběhový režim; jeho nabídka, skrytí a lokální test pozastaví Story bez falešného dočtení. Master ani veřejné vydání se tím nemění.

- Příběhový režim: kratší základní zobrazení při výchozích 100 %, posuvník délky 50–200 % po 5 % a výrazná tlačítka Standardní/Příběhový. Vyžaduje LG přijímač 0.2.0; rozčtená stránka se při změně času nerestartuje.

- Volitelný Příběhový režim pro Android tablet + LG 0.0.8: čtecí fronta a potvrzené dočtení všech stránek; Standardní režim zůstává výchozí. Herní přejímka zatím probíhá.

- Opakované OCR čtení stejné repliky se nespojí jako pokračování věty; regrese zachycená při telefonátu v GTA V.
- OCR zachovává příslušnost řádků k blokům; větší řádkování uvnitř jednoho bloku nemusí vyřadit začátek repliky.
- Jednorázově neúplný OCR snímek nepotvrdí zkrácení textu. Doplněný text lze znovu přeložit i bez závěrečné tečky.
- Opožděné překlady kontrolují platnost textu, nastavení oblasti a spojení. Ruční režim Text je chráněn proti jednorázově neúplnému čtení celého odstavce.
- Přidané JVM regresní testy a samostatný test skutečného ML Kit na Androidu; rozsah a omezení popisuje `docs/OCR-AUDIT.md`.
- Android LG: společné šifrované spárování pro správu přijímače a platnost Developer Mode. Skutečná verze se kontroluje před instalací; stejný přijímač se nepřeinstaluje a novější se nevrací na starší.

- Android LG: skutečný zbývající čas Developer Mode pro konkrétní TV, datum ověření, ruční kontrola a upozornění pod tři dny. Šifrované uložení relace, označení staršího/chybového údaje; bez prodlužování Developer Mode a bez změny TV přijímače.

- Android LG průvodce: oddělená tlačítka, upozornění na platnost Developer Mode u přípravy i instalace, záložní správce Aphanes pro Android před počítačem a uložení přibaleného IPK do zvolené složky.

- Android: průvodce připojením LG po jednotlivých krocích, odkazy na LG Developer a instalační nástroje, návrat k rozpracovanému kroku a vyhledání přijímače na konci. Přímý instalátor přibaleného IPK přes Developer Mode/Key Server ověřuje přenos i nainstalovanou verzi; ruční postup zůstává zálohou.
- Android telefon/tablet: oddělená volba TV platformy a konkrétního přijímače, vlastní nastavení polohy a oblastí pro každou TV, zachování původního profilu při změně IP. Přepnutí výstupu vyčistí starý přijímač; jazyk a účet konzole zůstávají společné.
- LG dokumentace: odstraněn interní pracovní plán z repozitáře i distribučního ZIPu, upřesněno předávání instalačního IPK přes Releases.
- LG 0.1.0 (kandidát P0): nabídka přes OK/Zpět, lokální test vykreslení, dočasné skrytí a diagnostika známých stavů včetně upozornění na nepodporovaný Story režim. Jeden aktivní zdroj do 5 s bez jeho dat. Reprodukovatelný IPK a manifest verze, schopností, velikosti a SHA256; bez změny Android kódu nebo Story protokolu.

- LG přijímač: jednotný název PlayCaption LG, Android ikona v obou velikostech launcheru a hlášení pro obecné odesílající zařízení. HDMI a discovery ověřené i s jinými vstupy/podsítěmi; aktualizovaný návod včetně možnosti instalace IPK z Android správce bez PC.

- LG přijímač 0.0.7: dialogy se střídají po nejvýše dvou řádcích, dlouhé repliky po stránkách. Nová replika ruší zbytek staré; text má nejvýše 18 % výšky obrazu.

- LG přijímač 0.0.6: dialogové volby a zvýraznění, dlouhé texty, žlutý/modrý rámeček oblasti čtení, zelený náhled polohy a barvy jmen. Matice funkcí rozlišuje shodu TV přijímačů a OCR/párování konzole na tabletu.

- LG přijímač nabízí výběr HDMI přímo na TV a po přepnutí obnoví překryv; počítač je potřeba pouze k instalaci.
- LG webOS: návod instalace a každodenního používání, lokální sestavení distribučního ZIPu a automatické testy; trvalá chybová signalizace prodlužování překryvu a ignorování opožděných odpovědí ze zrušených volání.
- LG webOS: přijímač obnovuje systémový časovač překryvu, aby jej TV při hraní automaticky nezavírala po 120 sekundách.
- LG webOS přijímač `webos/`: ohlašování do sítě pro stávající Android aplikaci, příjem titulků/nápovědy přes UDP, poloha a velikost podle tabletu, skrytí při výpadku spojení. Bez nutnosti upravovat Android APK.

## 0.20 (versionCode 31)
- PS5 na telefonu: obraz jde z dekodéru přímo do paměti (jako u Xboxu) – čtení titulků 20–40 ms místo ~80 ms. Televize beze změny.
- PS5 na telefonu: kodek H.265 (čistší obraz, ostřejší písmo) – automaticky, jen když ho telefon umí; jinak H.264.
- PS5: poškozený obraz po výpadku Wi-Fi se nečte (méně nesmyslů).
- Spojování rozdělených vět: jen když pokračování přijde hned; tři tečky zůstávají; useknutý titulek se po dočtení přeloží znovu; useknutý začátek („et“ místo „Let“) se přečte znovu.
- Titulky už nepřeblikávají (rychlý offline překlad jen když Google neodpoví do 0,15 s).
- Telefon: po „Připojit“ rámeček „Máš PlayCaption už přihlášenou v televizi?“ (Vyhledat televizi / Nemám televizi).
- Televize: nový návod „Titulky z telefonu“ pro obě cesty spárování telefonu.
- Telefon: Zpět aplikaci nezavře (spojení drží), displej nezhasne, když běží spojení; srozumitelné hlášení, když PS5 drží jiné zařízení.
- Záznam: přehled připojení a odpojení, delší výpis titulků.

## Stará beta (jen televize) – větev `beta-0.9` (už se nevyvíjí)

### 0.9.2 (versionCode 12)
- Lepší čtení: zkomolené slovo z rozmazaného snímku se nepřekládá hned, počká se na ostřejší snímek; úplný nesmysl se na televizi neukáže.
- Slabší televize: čtení titulků běží „v pozadí“ (spojení s PS5 má přednost), úsporný režim se zapne hned po prvním pomalém čtení nebo výpadku.
- Po výpadku obrazu delší pauza (8 s) před novým připojením – méně chyb „already in use“.
- Srozumitelné české zprávy při odpojení („připojím se znovu sám, nic nedělej“).

### 0.9.1 (versionCode 11)
- Televize, které nedávají obraz (Philips, Xiaomi): po 15 s se aplikace sama přepne na jiný způsob čtení obrazu (OpenGL).
- Bez povolení „Zobrazovat přes jiné aplikace“ už aplikace nespadne – ukáže návod.
- Pojistka proti opakovanému pádu po zapnutí televize.
- Poděkování projektu Chiaki / chiaki-ng v aplikaci.

### 0.9 (versionCode 10)
- První veřejná beta.

## Hlavní verze (televize + telefon) – větev `master`

### Beta 0.18 (versionCode 29)
- Oprava: televize už nespadne při předání PS5 telefonu („Translator has been closed“ – např. po přepnutí telefonu na foťák a zpět).
- Telefon se po 1 minutě odpojí od PS5 jen když je zamčený (zhasnutý displej). S otevřenou jinou aplikací (foťák – natáčení videa) překlad běží dál.
- Televize: v kartě „Připojit ke konzoli“ nové tlačítko „+ Přidat Android zařízení“ – okno s QR kódem ke stažení aplikace, 4místným kódem (platí 180 s, odpočet, „Nový kód“) a adresou televize. Po spárování okno samo zmizí.
- Dlaždice „Jen televize“: místo „Funguje každému“ teď „Slabší televize nemusí stíhat“.
- Slabá televize = do 2 GB paměti (dřív pod 1,8 GB) – ale jakmile televize při hraní 10× po sobě přečte titulek rychle, upozornění se už neukazuje. Upozornění má žlutočerné výstražné proužky, tlačítka „Zpět“ / „Pokračovat“.
- Upozornění „Televize má slabý výkon“ (jen na opravdu slabé televizi při volbě „Jen televize“) říká i to, že aplikace může přestat reagovat nebo se ukončit, a doporučuje Android telefon / tablet.
- „Menu a ovládací nápověda“ už nemá Ano/Ne (televize ani telefon) – menu, úkoly a dopisy si každý přeloží žlutým rámečkem v mobilní aplikaci.
- Když aplikace v režimu „Jen televize“ spadne, po dalším otevření se nepřipojí sama dokola: ukáže „⚠️ Aplikace minule spadla“ (výstražné proužky, Zpět / Pokračovat) a televizi si zapamatuje jako slabou.
- Uvítání je kratší a přátelštější („Ahoj a vítej v PlayCaption!“ – beta, zpětná vazba ve Facebook skupině) a při prvním spuštění se ukáže až po výběru jazyka, rovnou v tom jazyce. Nemizí samo – pokračuje se tlačítkem „OK, jdeme na to“.
- Televize: po kliknutí na „Připojit“ nejdřív čitelné upozornění, že s mobilní aplikací (Android telefon / tablet) se v televizi přihlašovat nemusí. Tlačítka „Zpět (budu používat mobilní aplikaci)“ → druhá tabulka „vyber dole dlaždici S telefonem“ (potvrdit OK), a „OK (přihlásit televizi)“.
- Telefon: tlačítko „📺 Vyhledat televizi“ – seznam nalezených televizí, klepnout na svoji a opsat kód. Nenajde-li televizi: „Zkusit znovu“ nebo „Zadat adresu televize“.
- Nespárovaný telefon, který v síti najde SPÁROVANOU televizi s PlayCaption, schová přihlašování („Připojit“) – stačí opsat kód z televize. Nespárovaná televize nevadí: telefon se spáruje s PS5 sám a televize jen ukazuje titulky.

### Beta 0.17 (versionCode 28)
- Režim s telefonem: jméno postavy má na televizi (i v telefonu) barvu jako ve hře – stejně jako v režimu Jen televize („Vivian:“ zeleně). Se starší verzí na druhém zařízení je jméno prostě bílé.

### Beta 0.16 (versionCode 27)
- Navazuje na 0.14 (zase jedna apka pro televize i telefony).
- Titulky jen v telefonu (📱 Telefon): telefon jde otočit na šířku → černá obrazovka jen s velkými titulky přes celou šířku a malou zelenou tečkou „Titulky aktivní“. Obrazovka s posuvníky (📺 Televize) zůstává jen na výšku.

### Beta 0.15 (versionCode 26) – jen pro test na Philipsu, odložená ve složce `NextUpdate_015`
- Dvě apky: TV (navíc „Zapnout přes Usnadnění“ pro televize se schovaným povolením) a Telefon (bez Usnadnění).

### Beta 0.14 (versionCode 25)
- Odebráno „Zapnout přes Usnadnění“ – telefony Xiaomi (HyperOS) kvůli němu verzi 0.13 odmítly nainstalovat („Aplikaci nelze nainstalovat“). Jinak stejné jako 0.13.

### Beta 0.13 (versionCode 24)
- Tlačítko „Povolit zobrazení přes jiné aplikace“ otevře nastavení vždy, když to jde (stránka povolení → seznam aplikací → nastavení PlayCaption); návod až když televize nastavení nemá.
- Zapnutí přes Usnadnění (pro televize se schovaným povolením) – v 0.14 zase odebráno.

### Beta 0.12 (versionCode 23)
- Už by nemělo být potřeba „Vynutit ukončení“: ukončování starého spojení běží zvlášť a nezablokuje hledání PS5; když PS5 v síti není vidět, aplikace se zkusí připojit přímo.
- PS5 se hledá i přímo na známé adrese – na sítích, kde hromadné hledání neprojde (oddělená 2,4/5 GHz Wi-Fi), už není potřeba pořád znovu párovat.
- Žlutý rámeček má nový režim „📄 Text“: přeloží celý text v rámečku najednou (dopis, SMS, popis úkolu) a ukáže ho na televizi jedním oknem.
- Volby odpovědí (žlutá tabulka) se ukážou jen, když hra opravdu ukazuje zvýrazněnou volbu – loga a nápisy (např. na načítací obrazovce) už na televizi nezůstanou viset.
- Při tažení rámečků v mini televizi se už nehýbe celá stránka.
- Visící staré spojení s PS5 (po výpadku Wi-Fi, zhasnutí telefonu…) se před novým připojením vždy ukončí – méně chyb „already in use“.

### Beta 0.11 (versionCode 22)
- Telefon může převzít spárování s PS5 od televize: na televizi „S telefonem“, v telefonu „📺 Převzít spárování z televize“ a opsat 4místný kód z televize. Bez přihlašování účtu a PINu z PS5.

### Beta 0.10 (versionCode 21) – dřívější NextGen
- Nově jedna aplikace pro všechny: „Jen televize“ i „S telefonem“.
- Vše z bety 0.9.2 (lepší čtení, slabší televize, české zprávy).
- Telefon dostává z PS5 ostřejší obraz (720p, víc dat) – přesnější čtení v akčních scénách.
- Přepínač v telefonu [📺 Televize | 📱 Telefon] – kde se ukazují titulky, jedním klepnutím.
- Modrý rámeček „Čtení titulků: RUČNĚ“ – čte se jen tam, kde jsou titulky; posuvníky šířky a výšky.
- Zámečky u zeleného, modrého i žlutého rámečku (zamčený rámeček nejde posunout, posuvníky se schovají).
- Šedá nápověda pod tlačítky; v režimu televize jen malý zelený řádek nahoře, nastavení jde posouvat.
- Nic nezamrzne na televizi: po uspání PS5 telefon smaže nápovědu i volby; pojistky 20 s / 45 s / 5 s.
- Otočení telefonu na bok už nepřeruší posílání do televize (aplikace jen na výšku).
- Slabá televize: aplikace doporučí režim s telefonem a upozorní, když člověk zvolí jen televizi.

### NextGen 0.1 (versionCode 20, jen testovací)
- Režim „S telefonem“, volby odpovědí (žlutý rámeček), úpravy polohy titulků z telefonu.
