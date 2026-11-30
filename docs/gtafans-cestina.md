# GTA Fans Čeština – překladový modul PlayCaption

Vlastní slovník amerického pouličního slangu, frází, zkratek a hlášek v prostředí GTA.
**Neobsahuje žádné texty ze hry** – jen jednotlivé výrazy a vlastní ukázkové věty.

Soubor: `cestina_gta.bin` – slovník je v gitu i v APK **jen zašifrovaný** (AES-256-GCM, viz
`SifraSlovniku.kt`). Otevřená verze `cestina_gta.json` se do gitu ani do APK nedává.
Klíč má jen autor; do sestavy se dostane z `local.properties`:

    playcaption.slovnikKlic=<64 hex znaků>

Ve slovníku jsou i pravidla ostatních modulů (oddíl `kod`): slang z `SlangUlice`, tykání a rod
(`RodATykani`), chráněná jména a místa (`ChraneniJmen`), postavy (`PostavyHry`), zkratky
(`VelkaPismena`), opravy OCR a slangu v překladači a jména, která překladač plete. Kód těchto
modulů je jen „motor“ – seznamy načte přes `DataPravidel`.

Sestava **bez klíče** funguje normálně, jen bez slangu GTA Fans Čeština (a testy slovníku
se přeskočí). Načítá ho `GtaCestina.kt` při startu služby (`GtaCestina.nacti(context)`),
zapíná/vypíná se v ⚙ Nastavení → Překlad → GTA Fans Čeština. Stav vidíš v Záznamu
(„Slovník slangu: načten / tato sestava ho nemá“).

## Pořadí při překladu jedné repliky

1. `ocr` – opravy čtení (typické chyby čtečky)
2. `repliky` – krátká replika celá rovnou česky, bez překladače (celá replika → česky)
3. `ton` – zesílení (zesílení zachovat pro překladač), aby překladač zachoval tón
4. `slang` – výraz → obyčejná angličtina (výraz → obyčejná angličtina)
5. překladač (Google, Edge, …)
6. `po_prekladu` – opravy doslovných chyb překladače (doslovná chyba → správný tvar)

Základní slang je i v oddílu `kod.slang_ulice` – výrazy se nesmí opakovat v obou místech.

## Jak přidat výraz

```json
{"id": "kategorie.vyraz", "en": "výraz", "norm": "obyčejná angličtina", "cs": "český význam", "kat": "kategorie", "regex": false, "velka": false}
```

- `en` – výraz (nebo regulární výraz, když `"regex": true`; `$1`, `$2` v `norm` = zachované části)
- `norm` – obyčejná angličtina pro překladač
- `cs` – český význam (dokumentace a testy)
- `velka: true` – rozlišovat velikost písmen (zkratky jako OG, IDK)
- slovo s běžným významem dávej jen do typického spojení (regex), ať nekazí normální věty
- pravidla se použijí v pořadí souboru: delší a konkrétnější výraz musí být PŘED kratším (delší výraz před jeho částí)

Repliky: `{"id": "replika.x", "en": "anglicky", "cs": "česky"}` – interpunkce z originálu se doplní sama.

Pole `testy` = vlastní ukázkové věty; `GtaCestinaTest` je všechny ověří (`./gradlew testDebugUnitTest`).
