# GTA Fans Čeština – překladový modul PlayCaption

Vlastní slovník amerického pouličního slangu, frází, zkratek a hlášek v prostředí GTA.
**Neobsahuje žádné texty ze hry** – jen jednotlivé výrazy a vlastní ukázkové věty.

Soubor: `cestina_gta.json` (UTF-8). Načítá ho `GtaCestina.kt` při startu služby
(`GtaCestina.nacti(context)`), zapíná/vypíná se v ⚙ Nastavení → Překlad → GTA Fans Čeština.

## Pořadí při překladu jedné repliky

1. `ocr` – opravy čtení (’ → ', „wiII“ → „will“)
2. `repliky` – krátká replika celá rovnou česky, bez překladače („Hell yeah!“ → „Kurva jo!“)
3. `ton` – zesílení („cold as fuck“ → „fucking cold“), aby překladač zachoval tón
4. `slang` – výraz → obyčejná angličtina („packing heat“ → „carrying a gun“)
5. překladač (Google, Edge, …)
6. `po_prekladu` – opravy doslovných chyb překladače („domácí kluk“ → „kámoš“)

Základní slang je i v kódu (`SlangUlice.kt`) – výrazy se nesmí opakovat v obou místech.

## Jak přidat výraz

```json
{"id": "drogy.yayo", "en": "yayo", "norm": "cocaine", "cs": "kokain", "kat": "drogy", "regex": false, "velka": false}
```

- `en` – výraz (nebo regulární výraz, když `"regex": true`; `$1`, `$2` v `norm` = zachované části)
- `norm` – obyčejná angličtina pro překladač
- `cs` – český význam (dokumentace a testy)
- `velka: true` – rozlišovat velikost písmen (zkratky jako OG, IDK)
- slovo s běžným významem dávej jen do typického spojení (regex), ať nekazí normální věty
- pravidla se použijí v pořadí souboru: delší a konkrétnější výraz musí být PŘED kratším („bitch ass“ před „bitch“)

Repliky: `{"id": "replika.hell_yeah", "en": "hell yeah", "cs": "Kurva jo"}` – interpunkce z originálu se doplní sama.

Pole `testy` = vlastní ukázkové věty; `GtaCestinaTest` je všechny ověří (`./gradlew testDebugUnitTest`).
