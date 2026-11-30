# VEGA – kognitivní jádro a soudržnost před funkcemi (od 29. 11. 2026, pokyn uživatele)

> „VEGA se pokouší být příliš mnoha věcmi najednou. Její největší potenciál nemusí spočívat v přidávání dalších funkcí,
> ale ve sjednocení těch stávajících do skutečně soudržného systému.“ – platí pro všechna denní i noční kola.

> Druhý pokyn (29. 11.): „Největší slabinou je absence dostatečně soudržného kognitivního jádra, které by všechny tyto schopnosti
> spojovalo. Zachoval bych funkční komponenty, zpomalil přidávání dalších nástrojů a soustředil vývoj na vlastní inteligenci,
> sjednocení architektury a prokazatelnou spolehlivost.“

## Priorita vývoje (pořadí)

1. **Kognitivní jádro** (kroky K1–K6 níže) – hlavní práce denních i nočních kol.
2. **Prokazatelná spolehlivost** – každá změna jádra s měřením (rozhodovací tabulka, měřicí sady), žádná tichá špatná odpověď.
3. **Sjednocení architektury a UI** – překryvy P1–P7, kopie logiky.
4. Opravy chyb (vždy, ale na jednom společném místě). **Nové nástroje a funkce: zpomalit** – jen podle pravidla 1, nový
   `ToolDef` jen s odůvodněním (západka počtu nástrojů).

## Kognitivní jádro – stav 29. 11. a cíl

**Dnes:** o zprávě bez modelu rozhoduje **17 řádků v `Ops.kt`** (počítá `cohesion.cjs`) ve třech cestách (běžný chat, dočasný chat, Bez sítě) a
v pevném, nikde nepopsaném pořadí: útraty z výpisu → export → paměť → navazující otázka → přímý výpočet → router → kurz ČNB →
telefonní akce → rychlé výpočty → výtah (5 větví) → rychlé výpočty znovu → malé řeči. `offline()` se volá 3×, router 2×.
Každá schopnost je samostatný reflex; nic je nespojuje, nesdílí kontext ani neumí vysvětlit, proč odpověděla zrovna ona.

**Cíl:** jedno jádro (`vegacore`), které z obratu (`text`, přílohy, předchozí otázka, poslední tabulka / příloha, režim, paměť)
udělá jedno typované **rozhodnutí**: odpověď se zdrojem, jistotou a důvodem · nástroj · „potřebuji model“ s důvodem · doplňující
otázka. `Ops` rozhodnutí jen vykoná a zobrazí.

| Krok | Obsah | Hotovo, když |
|---|---|---|
| K1 | **Rozhodovací tabulka**: zlatá sada vstupů napříč schopnostmi s očekávaným „kdo odpoví“ (výpočet, kalendář, výtah, paměť, výpis, nástroj, model, doplňující otázka) – zachytí dnešní chování, aby šlo jádro bezpečně stavět | přejímací test přes `Ops` zelený na dnešním kódu |
| K2 | **Jádro** v `vegacore`: vstup obratu → rozhodnutí; schopnosti jako pojmenované dovednosti s pořadím a podmínkou; pořadí je jedno, popsané a testované | test jádra; Ops volá jádro pro aspoň jednu cestu |
| K3 | **Přesun větví** z `Ops` do jádra po jedné (rychlé výpočty, malé řeči, výtah, navazující otázky, paměť, výpisy, kurz) | západka rozhodovacích míst v Ops 17 → cíl 2 (zavolat jádro + vykonat) |
| K4 | **Sdílený kontext obratu**: jedna struktura místo rozptýlených dotazů (`prevUserText`, poslední tabulka, poslední příloha, režim) – dostupná všem dovednostem | žádná dovednost si kontext nesbírá sama |
| K5 | **Prokazatelná spolehlivost**: každé rozhodnutí nese zdroj a důvod („proč tahle dovednost“) do deníku `SelfTune`; při nejistotě doplňující otázka nebo poctivé „nevím“, nikdy tichý odhad; čísla měřicích sad (rozhodovací tabulka, router, fuzz) v každé uzávěrce | důvod viditelný v deníku i v testu |
| K6 | **Vlastní inteligence nad jádrem** (až po K3): kombinace dovedností v jedné odpovědi (výtah z přílohy + výpočet z tabulky), navazování napříč dovednostmi, paměť jako vstup pro všechny | přejímací scénáře s kombinací 2+ dovedností |

**Souhrnný stav 30. 11. večer:** K1 ✔ (rozhodovací tabulka 34 vstupů × 14 kategorií) · K2 ✔ (jádro `Mind`, 25 dovedností ve třech souborech podle hlavních cest)
· K3 ✔ (v Ops nerozhoduje nic mimo jádro – rozhodovací místa 17 → 0; router je poslední dovednost) · K4 ✔ (jeden obrat se sdíleným kontextem; navazování
„a 20 %?“, „a v dolarech?“ i řetěz přes poslední rozhodnutí) · K5 ✔ (zdroj a důvod u jádra, modelu i routeru, „proč?“, deník pádů, fuzz 4 000 obratů < 500 ms)
· K6 rozpracováno (výpis + kurz, výpočet + kurz, výsledek + kurz, paměť + výpočet, přehled zpráv z chatu). Dál: K6 – další kombinace podle sond.

**Stav kroků:** K1 hotovo (`DecisionTableTest`, 28 vstupů × 14 kategorií). K2 začato: jádro `cz.axiom.vega.mind.Mind`
(obrat → `Answer` s dovedností, zdrojem a důvodem / `Pass`; dovednosti „telefon“ a „rychlé výpočty“; pád dovednosti nezabije obrat),
zapojeno v cestě rozhovoru, v cestě bez modelu, v dočasném chatu a pro navazující otázky; deník zapisuje „jádro: dovednost (zdroj)“. K5 začato: dovednost „vysvětlení“ – na „proč?“ / „odkud to víš?“ hned po odpovědi jádra řekne dovednost, zdroj a důvod (`Ops.mindReply` ukládá poslední rozhodnutí konverzace, platí jen pro bezprostředně předchozí odpověď). K3: dovednosti vysvětlení → výpis → export výpisu (první rozhodnutí o AKCI: jádro rozhodne `Mind.Act`, aplikace uloží a ohlásí skutečný výsledek) → paměť → navazující otázka → telefon → výtah (jen bez modelu) → kurz ČNB (jen se zdrojem kurzů, lístek se stahuje líně) → rychlé výpočty → malé řeči (jen bez modelu); obrat nese i přílohu (text čtený až při potřebě); obrat nese i paměť jako schopnost (`recall`); obrat nese i tabulku posledního výsledku konverzace; rozhodovací místa v Ops 17 → 3, samostatné reflexy offline(), currencyOnline() i exportFollowUp() z Ops odstraněny. Zbývá v Ops: přímý výpočet (decide()), router (2×). K4 začato: poslední výsledek
jen z této konverzace (`Ops.lastRunIn`). K4 (29. 11. večer): před routerem JEDNO volání jádra se sdíleným kontextem obratu (tabulka výpisu + předchozí zpráva + paměť + poslední rozhodnutí) místo dvou s useknutým kontextem; západka „volání jádra v Ops“ 5 → 2 (cíl splněn): před routerem jedno volání, v cestě rozhovoru jedna společná funkce `Ops.coreAnswer` pro hlavní i dočasný chat (dočasný chat dřív model první, jádro jen záloha). Součin („kolik je 12 × 250 Kč“) tarif roční vs. měsíční a bod zvratu / zisk z kusů včetně oprav, trvání na svém a tabulky pro počty kusů (uložená kalkulace jako kontext obratu s věkem, uložení jako akce `Remember`) přesunuty z decide() do jádra; také samoúprava („vylepši se: …“) a uložení projektu jako rozšíření (akce `SelfUpdate` / `SaveExtension`) a uložení poslední odpovědi jako Word / PDF (akce `SaveDocument`) a export zobrazené tabulky do CSV (akce `ExportResult`) ; noc 29./30. 11.: i hodnocení důkazů (akce `Evidence`, přílohy se čtou až při potřebě) – Ops.decide() zrušeno, rozhodovací místa v Ops 3 → **2 (cíl splněn: jádro + router)** (dovednost „součin“ před routerem) – hlavní i dočasný chat odpovídají stejně, s poznámkou o původu.

Model (cloud / vlastní server) zůstává jednou z možností rozhodnutí – jádro rozhoduje, kdy ho potřebuje a s jakým kontextem.

## Pravidla pro každé kolo

1. **Nová funkce jen výjimečně.** Smí vzniknout, jen když (a) nahradí nebo sloučí něco existujícího, nebo (b) zacelí mezeru
   v jedné z hlavních cest níže a nejde to udělat stávajícími částmi. Jinak se zapíše do `PLAN-DEN.md` jako
   „Návrh (soudržnost): …“ s důvodem – bez implementace.
2. **Každý commit kola má řádek `Soudržnost:`** – co se sjednotilo, co ubylo (vstup, kopie logiky, varianta hlášky), nebo
   poctivě „beze změny“. Oprava chyby je v pořádku i bez sjednocení, ale přednost má oprava, která chybu odstraní na jednom
   společném místě (vzor: `Ops.gh()`, `Text.fold`, `Quick.withNote`), ne další `if` u jednoho volajícího.
3. **Kolo soudržnosti** aspoň 1× dopoledne a 1× odpoledne, v noci každé čtvrté kolo: odstranit jeden překryv z inventury níže
   nebo jednu kopii logiky. Může se počítat jako povinné kolo tvrdého refaktoringu, když mění kód.
4. **Západka `tools/ui-tests/cohesion.cjs`**: počet akcí dostupných z víc míst, ručních kopií normalizace textu,
   rozhodovacích míst v `Ops.kt` a nástrojů (`ToolDef`) nesmí růst. Snížení = zapsat nové číslo do testu (čísla jen klesají). Zvýšení jen s odůvodněním v `PLAN-DEN.md`.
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
| P1 | Najít v dokumentech | úvod, „+“, chat | **vědomě ponecháno (30. 11.)**: úvod zmizí po první zprávě, „+“ je jediný trvalý vstup – úvodní tlačítko je zkratka pro prázdný chat; chat poznává i „najdi mi v dokumentech…“, „kde mám tu fakturu…“ |
| P2 | Přiložit soubor | úvod, „+“ | **vědomě ponecháno (30. 11.)** – stejný důvod jako P1 (bez „+“ by v rozběhlé konverzaci nešlo přiložit soubor) |
| P3 | Čtení NFC štítku | ~~„+ › Pokročilé“, Hardware, chat~~ → jen Hardware + chat (30. 11. hotovo) | – |
| P4 | WiFi audit | ~~Nastavení › Pro pokročilé, Hardware~~ → jen Hardware (30. 11. noc hotovo) | – |
| P5 | Režim Bez sítě | ~~„Kdo odpovídá“, Nastavení~~ → jen „VEGA ▾ › Soukromí“, v Nastavení poznámka (29. 11. noc hotovo; i Veřejný web) | – |
| P6 | Dočasný chat | ~~menu, „Kdo odpovídá“~~ → jen menu (29. 11. hotovo) | – |
| P7 | Nastavení | ~~menu, avatar, „Vlastní server a klíče…“~~ → menu (+ nedostupný poskytovatel vede rovnou k doplnění klíče); v „Kdo odpovídá“ jen poznámka (30. 11. hotovo) | – |

Kód (už sjednoceno tento týden): kontrola Bez sítě u GitHubu (`Ops.gh`), poznámky pod odpovědí (`Quick.withNote`),
podmínka „bez modelu“ (`Engines.available`, `Ops.offlineOnly`), předchozí otázka (`Ops.prevUserText`), hlášky Bez sítě
(`AirgapText`), mezery a neviditelné znaky (`Text.fold`, `Text.clean`). Zbývalo: 18 ručních kopií
`Text.fold(…).lowercase().trim()` v různých modulech (cíl: jedna funkce pro „dotaz k porozumění“) – 29. 11. odpoledne `Text.query`, 30. 11. v noci zbylých 10 kopií → `Text.norm` (klíč pro porovnání); ruční kopie 0.

## Stav měřítek – uzávěrka 29. 11. (20:02)

| Měřítko (`cohesion.cjs`) | ráno 29. 11. | večer 29. 11. | cíl |
|---|---|---|---|
| akce dostupné z víc míst | 6 | 5 (P6 hotovo) | ↓ |
| přepínač Bez sítě | 2 | 2 | 1 (P5) |
| ruční kopie normalizace textu | 18 | 10 (`Text.query`) | ↓ |
| rozhodovací místa v Ops mimo jádro | 17 | 3 | 2 |
| volání jádra v Ops | – | 2 | 2 ✔ |
| nástroje (`ToolDef`) | 18 | 18 | neroste |

Z inventury ubylo: P6. Zbývá P1–P5, P7. Kroky jádra: K1 ✔, K2 ✔, K3 téměř (zbývá zbytek decide() a router), K4 ✔ pro hlavní cesty,
K5 začato (fuzz jádra MindFuzzTest: 4 000 obratů s plným kontextem, žádný pád, každé rozhodnutí s důvodem, < 500 ms – našel 1,4 s zamrznutí v „bod zvratu“, opraveno v Econ.f; pád dovednosti se hlásí do deníku „jádro: pád dovednosti …“ místo tichého spolknutí; „proč?“ vysvětlí i akci routeru (záměr); důvod v deníku a na „proč?“; od noci 29./30. 11. i po odpovědi modelu – poctivé „odpověděl model, nic jsem neověřila“ bez dalšího volání modelu), K6 nezačato.

### Noc 29./30. 11. – stav jádra
Ops.decide() zrušeno: bod zvratu, tarif, součin, samoúprava, rozšíření, uložení odpovědi jako dokumentu, export tabulky a hodnocení důkazů
jsou dovednosti jádra (14 dovedností + akce, které vykoná aplikace). V Ops rozhoduje jen jádro (2 volání) a router (2 volání) –
rozhodovací místa 2 (cíl splněn). K6: „přehled zpráv“ z chatu (hlavní cesta „Každý den“); dovednost „výpis v měně“ – „kolik jsem utratil za jídlo v eurech?“ = výpis (útraty v Kč) + kurz ČNB (dřív „v eurech“ tiše ignorováno, odpověď jen v Kč); Bez sítě poctivě „kurz neznám“; navazující „a v eurech?“ po otázce na útraty (dřív ztraceno); 30. 11.: „výpočet v měně“ – „kolik je 25 eur plus 10 eur v korunách“ = výpočet + kurz (různé měny se naslepo nesčítají); „výsledek v měně“ – „a v eurech?“ i po výpočtu v Kč; „věk z paměti“ – paměť jako vstup výpočtu („kolik mi bude v roce 2040?“). Další krok: router jako poslední dovednost jádra (K3 dokončení), další kombinace (K6).

### 30. 11. – K3 dokončeno: router je poslední dovednost jádra
Hlavní cesta zprávy má jediné rozhodovací místo – jádro (`Mind`): přesné dovednosti, akce, a nakonec router záměrů (akce `Route`, zdroj „záměr“),
včetně rozhovoru s modelem. Ops jen vykoná. Odpoledne i dočasný chat: router jen přes jádro (společná funkce `Ops.coreDecision`) – rozhodovací místa mimo jádro 0.
Rozhodovací místa v Ops 2 → 1.

### 30. 11. – struktura jádra
`Mind.kt` (102 ř.) drží jen kostru: obrat, rozhodnutí, akce, zdroje, jediné pořadí dovedností a `decide`. Dovednosti po oblastech hlavních cest:
soubory MindMoney.kt (peníze a výpočty), MindDocs.kt (moje dokumenty) a MindTalk.kt (rozhovor, kontext, router). Dřív 504 řádků v jednom souboru.

## Stav měřítek – uzávěrka 30. 11. (20:02)

| Měřítko (`cohesion.cjs`) | ráno 30. 11. | večer 30. 11. | cíl |
|---|---|---|---|
| akce dostupné z víc míst | 4 | 2 (P3, P7 hotovo; P1/P2 zdůvodněno) | ↓ |
| přepínač Bez sítě | 1 | 1 | 1 ✔ |
| ruční kopie normalizace textu | 0 | 0 | 0 ✔ |
| rozhodovací místa mimo jádro | 2 | 0 | ✔ |
| volání jádra v Ops | 2 | 2 | 2 ✔ |
| zápisy rozhodnutí do deníku | – | 1 (z 8) | ↓ |
| nástroje (`ToolDef`) | 18 | 18 | neroste |
