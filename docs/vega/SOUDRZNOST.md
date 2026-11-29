# VEGA – soudržnost před funkcemi (od 29. 11. 2026, pokyn uživatele)

> „VEGA se pokouší být příliš mnoha věcmi najednou. Její největší potenciál nemusí spočívat v přidávání dalších funkcí,
> ale ve sjednocení těch stávajících do skutečně soudržného systému.“ – platí pro všechna denní i noční kola.

## Pravidla pro každé kolo

1. **Nová funkce jen výjimečně.** Smí vzniknout, jen když (a) nahradí nebo sloučí něco existujícího, nebo (b) zacelí mezeru
   v jedné z hlavních cest níže a nejde to udělat stávajícími částmi. Jinak se zapíše do `PLAN-DEN.md` jako
   „Návrh (soudržnost): …“ s důvodem – bez implementace.
2. **Každý commit kola má řádek `Soudržnost:`** – co se sjednotilo, co ubylo (vstup, kopie logiky, varianta hlášky), nebo
   poctivě „beze změny“. Oprava chyby je v pořádku i bez sjednocení, ale přednost má oprava, která chybu odstraní na jednom
   společném místě (vzor: `Ops.gh()`, `Text.fold`, `Quick.withNote`), ne další `if` u jednoho volajícího.
3. **Kolo soudržnosti** aspoň 1× dopoledne a 1× odpoledne, v noci každé čtvrté kolo: odstranit jeden překryv z inventury níže
   nebo jednu kopii logiky. Může se počítat jako povinné kolo tvrdého refaktoringu, když mění kód.
4. **Západka `tools/ui-tests/cohesion.cjs`**: počet akcí dostupných z víc míst a počet ručních kopií normalizace textu nesmí
   růst. Snížení = zapsat nové číslo do testu (čísla jen klesají). Zvýšení jen s odůvodněním v `PLAN-DEN.md`.
5. **Uzávěrka dne / noci** zapíše stav měřítek (výstup `cohesion.cjs`) a co z inventury ubylo.

## Hlavní cesty (osa produktu) – pracovní hypotéza, uživatel může změnit

| Cesta | Co laik dělá | Části, které ji tvoří |
|---|---|---|
| **Zeptat se** | napíše otázku – dostane přesnou odpověď bez modelu, nebo s modelem | chat, `Quick`/`QuickDays`/`QuickMore`, `SmallTalk`, router, modely, paměť |
| **Moje dokumenty** | přiloží soubor / vloží text → výtah, výpis z banky, hledání, export | přílohy, `TextDigest`, výpisy, lokální index, nástroje, export |
| **Doložit** | rešerše → odpověď s citací a sílou doložení | rešerše, ověřovač citací, Evidence |
| **Každý den** | ranní přehled zpráv | RSS, notifikace |

Okrajové (neprohlubovat, jen udržovat a sjednocovat s hlavními cestami): Hardware (NFC, WiFi, BLE, HCE, root),
samoúpravy aplikace, projekty s kódem, rozšíření.

## Inventura překryvů (29. 11.) – stejná věc z více míst

| # | Akce | Vstupy dnes | Směr sjednocení (návrh) |
|---|---|---|---|
| P1 | Najít v dokumentech | úvod, „+“, chat „najdi v mých souborech“; správa v Nastavení | jeden vstup v UI + chat |
| P2 | Přiložit soubor | úvod, „+“ | ponechat „+“ (u pole), úvod jen jako nápověda |
| P3 | Čtení NFC štítku | „+ › Pokročilé“, Hardware, chat | jen Hardware + chat |
| P4 | WiFi audit | Nastavení › Pro pokročilé, Hardware | jen Hardware |
| P5 | Režim Bez sítě | „Kdo odpovídá“, Nastavení | jeden přepínač, druhé místo odkaz |
| P6 | Dočasný chat | menu, „Kdo odpovídá“ | jen menu |
| P7 | Nastavení | menu, avatar, „Vlastní server a klíče…“ | menu + avatar (běžný vzor), třetí odkaz zrušit |

Kód (už sjednoceno tento týden): kontrola Bez sítě u GitHubu (`Ops.gh`), poznámky pod odpovědí (`Quick.withNote`),
podmínka „bez modelu“ (`Engines.available`, `Ops.offlineOnly`), předchozí otázka (`Ops.prevUserText`), hlášky Bez sítě
(`AirgapText`), mezery a neviditelné znaky (`Text.fold`, `Text.clean`). Zbývá: 18 ručních kopií
`Text.fold(…).lowercase().trim()` v různých modulech (cíl: jedna funkce pro „dotaz k porozumění“).
