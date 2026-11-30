# Název PlayCaption, logo a grafika

© 2026 Adam Růžička. Všechna práva k názvu a grafice vyhrazena.

## Na co se vztahuje licence AGPLv3

Zdrojový kód PlayCaption je šířen pod licencí **GNU AGPLv3** (soubor [LICENSE](LICENSE)).
Tuhle licenci určuje knihovna Chiaki, na které spojení s PS5 stojí. Kód je proto možné číst,
upravovat a šířit **za podmínek AGPLv3**: kdo upravenou verzi šíří (i jako službu po síti),
musí zveřejnit její úplný zdrojový kód pod stejnou licencí a zachovat informace o autorech.

## Na co se licence AGPLv3 nevztahuje

Licence AGPLv3 **nedává** žádné právo k názvu a grafice projektu (čl. 7 písm. e AGPLv3).
Vyhrazeny autorovi (Adam Růžička) jsou:

- název **PlayCaption** a jeho podoby (např. „Play Caption“, „PlayCaption TV“),
- logo, ikony aplikace a bannery, zejména:
  - `app/src/main/res/drawable-nodpi/logo.png`
  - `app/src/main/res/drawable-nodpi/gamelingo_banner.png`
  - `app/src/main/res/drawable/banner.xml`
  - `webos/app/icon.png`, `webos/app/largeIcon.png`
  - další grafika s názvem nebo logem PlayCaption,
- vzhled úvodní obrazovky a ukázky s názvem PlayCaption.

## Co je dovoleno a co ne

Dovoleno (bez ptaní):
- stáhnout a používat oficiální verzi z [Releases](https://github.com/AdamRuzick4/PlayCaption-app/releases),
- upravovat kód podle AGPLv3 pro vlastní potřebu,
- psát o projektu, sdílet odkaz, natáčet návody a recenze se jménem PlayCaption.

Bez písemného souhlasu autora **není dovoleno**:
- šířit upravenou verzi pod názvem PlayCaption nebo s jeho logem, ikonami či bannerem,
- vydávat upravenou verzi tak, aby působila jako oficiální PlayCaption
  (podobný název, stejné logo s jinou barvou, „PlayCaption Pro/CZ/Mod“ apod.),
- nahrávat aplikaci nebo její upravenou verzi do obchodů s aplikacemi pod názvem PlayCaption,
- odstraňovat nebo měnit údaje o autorech v aplikaci a v kódu.

Kdo šíří upravenou verzi, musí jí dát **vlastní název a vlastní logo** a jasně uvést, že nejde
o oficiální PlayCaption a že vychází z projektu PlayCaption (s odkazem na tento repozitář).

## Označení upravených verzí (dodatečné podmínky podle čl. 7 AGPLv3)

Ke kódu PlayCaption platí tyto dodatečné podmínky povolené čl. 7 písm. b) a c) licence AGPLv3:

1. **Každá upravená verze a každá sestava, kterou nevydal autor**, musí být v aplikaci viditelně
   označena jako neoficiální, a to textem „Neoficiální sestava – vychází z PlayCaption“ s odkazem
   na původní repozitář (github.com/AdamRuzick4/PlayCaption-app). Označení musí být vidět na hlavní
   obrazovce telefonu a v Záznamu (diagnostice).
2. Toto označení (třída `Sestava` a místa, kde se zobrazuje) **se nesmí odstranit, skrýt ani změnit**
   tak, aby uživatel nepoznal, že nejde o oficiální PlayCaption.
3. **Údaje o autorech** (© Adam Růžička a přispěvatelé) v aplikaci, v README a v kódu se nesmí odstranit.

Oficiální sestavy vydává jen autor; poznají se tak, že označení „Neoficiální sestava“ nemají.

## Příspěvky dalších autorů

- Přijímač pro Samsung (Tizen): Michael Šubák (bestranger) – jeho texty o autorovi v přijímači zůstávají.
- Obnova spojení s LG, Story a další části: Rudolf (Rudolf247).
- Další přispěvatelé jsou uvedeni v historii repozitáře (git log).

Autorská práva k příspěvkům zůstávají jejich autorům; příspěvky jsou v projektu pod AGPLv3.

## Cizí ochranné známky

PlayCaption je neoficiální projekt a nemá nic společného se společnostmi Sony Interactive
Entertainment, Microsoft, LG Electronics, Samsung ani Rockstar Games. PlayStation, PS5, Xbox,
webOS, Tizen a Grand Theft Auto jsou ochranné známky jejich vlastníků.

## Kontakt

Žádosti o souhlas s použitím názvu nebo loga: přes [Issues](https://github.com/AdamRuzick4/PlayCaption-app/issues)
v tomto repozitáři.

---

## English summary

The **source code** is licensed under **GNU AGPLv3**. The **name "PlayCaption", its logo, icons
and banners are not** covered by that licence and remain reserved by Adam Růžička (AGPLv3 §7(e)).
Modified versions must use a different name and logo, must not look like the official PlayCaption,
must state that they are based on PlayCaption, and must keep author notices.
Additional terms under AGPLv3 §7(b),(c): every modified version or build not released by the author
must visibly show "Neoficiální sestava – vychází z PlayCaption" (unofficial build, based on PlayCaption)
with a link to the original repository on the phone's main screen and in the diagnostics, and must not
remove or hide this notice or the author attributions.
