# Celodenní plán (21. 11. 2026) – VEGA jako živá aplikace na Google Play

Přístup: aplikace je „v produkci“, uživatelé ji mají nainstalovanou. Každou změnu dělám zpětně kompatibilně
(zachovat podpis/certifikát, formát uložených dat, jména metod mostu), s migrací a bez ztráty dat. Vše commituju
po částech, s testy. Rozlišuji ověřeno (test/Chromium) × NEOVĚŘENO (telefon).

## Fáze A – audit po obrazovkách (jako revize na Play)
Projít jednotlivě: úvod, chat, přílohy, výsledky/karty, projekty, nástroje, Hardware, Nastavení, menu, paměť.
U každé: co vidí laik, co se může pokazit, přístupnost, soukromí. Nálezy → opravit.

## Fáze B – přílohy proudem do souboru + stabilní ID + index podle ID (odložené, největší)
- Příloha se ukládá do dočasného souboru s limitem, v paměti se nedrží celý ByteArray.
- Každá příloha a dokument má stabilní ID; index klíčuje podle ID (dva „faktura.pdf“ se nepřepíšou).
- Odebrání dokumentu z vyhledávání. Migrace starého indexu (zná jen jméno).

## Fáze C – rozpracovaný vstup (draft) podle konverzace
Draft a seznam příloh patří konkrétnímu chatu; přepnutí chatu nepřepíše adresáta ani text.

## Fáze D – reorganizace nastavení/menu podle úkolů (laik)
Běžná cesta „Zeptat se / Pracovat se souborem / Najít v dokumentech“; odborné do Pokročilých.

## Fáze E – offline diktování: ověření dostupnosti lokálního rozpoznávání
V režimu Bez sítě nabídnout jen ověřené místní rozpoznávání; jinak vysvětlit a nechat psaní.

## Fáze F – připravenost na Play + CI/podpis (konzervativně, jen VEGA)
Oprávnění a jejich zdůvodnění, Data safety přehled, cílení SDK, podpis odděleně od buildu s kódem (bez změny certifikátu).

## Fáze G – finální regrese, APK, poznámky k vydání
Celý běh testů, sestavení, shrnutí změn po souborech.

Výsledky každé fáze zapisuji sem + commit.

## Výsledky

### Fáze B – hotovo
- Lokální index klíčuje podle stabilního ID (`uid`), ne podle jména → dva „faktura.pdf“ se nepřepíšou.
- Odebrání dokumentu z vyhledávání (`indexRemove`), správa dokumentů v Nastavení.
- Migrace starého indexu (schéma v2, `uid = jméno`). Opraven pád FTS4 na rezervovaném názvu sloupce (`docid` → `uid`).
- Ověřeno: `:vegacore:test`, `:vega:testDebugUnitTest`, offline UI testy.

### Fáze C – hotovo
- Rozpracovaný vstup (text + přílohy) je vázaný na konkrétní konverzaci (`S.drafts` podle `spaceKey`).
- Při odchodu z chatu se draft uloží, při návratu obnoví; po odeslání se draft zahodí.
- Přepnutí chatu už nepřenese text ani přílohy k jinému adresátovi (dřív byly `#input` a `S.files` globální).
- Ověřeno: offline UI test „draft podle konverzace“ (9 scénářů zeleně), kontrola syntaxe app.js.

### Fáze D – hotovo
- Domovská obrazovka má řádku běžných úkolů laika: **Zeptat se / Pracovat se souborem / Najít v dokumentech** (zvýrazněné oproti ukázkám).
- „Přidat +“ přeskupeno: nahoře běžné (Soubor, Najít v dokumentech, Nástroje), odborné (NFC, WiFi, Hardware, Projekt ze složky) do rozbalovacího **Pokročilé**.
- Nové akce `ask` (zaměří pole), `findDocs` (předvyplní „Najdi v mých dokumentech:“ a zaměří).
- Nastavení už dřív mají „Pro pokročilé“ s odbornými volbami (vlastní server, placené modely, kurzy).
- Ověřeno: Chromium render domovské obrazovky, offline UI testy zeleně.

### Fáze E – hotovo
- V režimu **Bez sítě** se diktování spustí jen s ověřeným místním rozpoznáváním (Android 13+ `isOnDeviceRecognitionAvailable`,
  `EXTRA_PREFER_OFFLINE`); jinak hláška „napiš text“ a rozpoznávač se vůbec nespustí (zvuk nikam neodejde).
- Most `voice(data)` dostává stav air-gapu z UI. Na telefonu NEOVĚŘENO.

### Vloženo: ASTRAEA CORE 3.0 (zadání uživatele)
- Řídicí jádro podle důkazů v `vegacore/.../astraea/` zapojené do skutečné rešerše a rozboru hypotéz (`Ops.governed`).
- 14 referenčních testů + 12 vlastních (jádro, adaptéry) + výpočtové případy zadání; dokumentace `docs/astraea/`.

### Fáze F – hotovo (podrobně `docs/vega/PLAY.md`)
- **targetSdk/compileSdk 36** – Google Play od 31. 8. 2026 jinak blokuje aktualizace (nejzávažnější nález).
- Build **`play`**: bez `REQUEST_INSTALL_PACKAGES`, samoúprava nestahuje ani neinstaluje APK (aktualizace jen přes Play).
- Vysvětlení před žádostí o polohu (WiFi); AAB pro Play v CI jako samostatný artefakt; CI doinstaluje platformu 36.
- Podpis a applicationId beze změny.

### Fáze G – hotovo
- Čistá regrese: 163 testů (0 selhání, 2 přeskočené bez ONNX balíčku), 9 UI scénářů, `git diff --check` čistý.
- Sestavení release, play a AAB lokálně i v CI (běh #72 pro `52505a6`, zeleně); záznam v README.md.
- Na telefonu NEOVĚŘENO: diktování v Bez sítě, Android 16 (edge-to-edge, predictive back), WiFi vysvětlení, výkon.
- Otevřené: novější AGP pro compileSdk 36 (sdílí kořenový build s AVIORem), ruční přepínač „Rychle/Ověřit/Hloubkový“,
  panel „Hypothesis Compare“, test „plánováno ≠ proběhlo“ se skutečným ověřovačem.

## Odpoledne: celodenní testy a opravy (na žádost – bez nových funkcí)
| Kolo | Metoda | Skutečné chyby nalezené a opravené |
|---|---|---|
| T1 | Android lint | Poloha pro WiFi na Androidu 12+ by se nezeptala (FINE bez COARSE); BLE na Androidu 8–11 bez oprávnění a polohy |
| T2 | UI audit 30 obrazovek/dialogů v Chromiu, 360 px (`tools/ui-tests/audit.cjs`) | Pole bez názvu pro čtečku; malé dotykové cíle; lišta „V…“; rámeček nadpisu; tabulka Hardware posouvala panel do strany; pád dialogu Kontrola úplnosti |
| T3 | ~150 laických dotazů proti routeru, kalkulačce a ekonomice | Kurz ČNB se online nikdy nepoužil; výpočty, „díkec“, slovenština a povely aplikace šly na webovou rešerši; sleva, zlomek, mocnina, úrok, dny mezi daty, týdny, Celsius/palce/libry, DPH oba směry; bod zvratu z laických vět; slovní operace, záporná čísla, dělení nulou |
| T4 | Fuzz (pevný seed, limit 1,5 s/volání) + 15 tvarů bankovních výpisů | Výpis s částkou bez znaménka a sloupcem Debet/Kredit počítal vše jako příjem; JsonTool padal na StackOverflowError |
| T5 | Revize kódu (XSS, výjimky, souběh) | Deaktivace virtuální karty nepřežila restart při selhání mazání; NFC „štítek se vzdálil“ hlášeno jako prázdný štítek; vyhozená příloha zůstávala v draftech |
| T6 | Přijímací testy celé cesty zprávy (Ops) | Potvrzení oprav v reálném toku (`OpsDayTest`) |

Testy: 163 → 187 (0 selhání; 4 přeskočené = 2 bez ONNX balíčku + 2 průzkumné `probe`). Na telefonu NEOVĚŘENO.

### Oprava zadání (večer)
Aplikace se na Play **nevydává** – šlo jen o přístup „jako by ji měl laik z obchodu“. Vráceno: build „play“ (samoúprava zase
instaluje APK), `targetSdk/compileSdk 35`, CI bez kroku AAB a SDK 36. Ponechány skutečné opravy (poloha Android 12+, BLE 8–11,
vysvětlení polohy, offline diktování).

## 22. 11. – zjednodušení UI, tvrdé scany, komerční kola (průběžně, do 22:00)
**Ráno (U1, U2, S1–S39)** – zjednodušené ovládání (méně tlačítek, jednotné „Bez sítě“, tlačítka přímo v odpovědi) a cílené
hledání chyb. Vybrané skutečné nálezy: neescapovaná pole v 8 kartách (nový test `xss.cjs`); „Kč“ vs „CZK“ = dvě měny;
markdown z modelu (odrážky „*“, tabulky); chybělo Kopírovat/Sdílet; hypotéka „3 000 000“ bez odpovědi; „třetina z 900“
a „vymaž paměť“ do webové rešerše; „zapomeň všechno“ nic nesmazalo; prázdný `tabulka.csv` (příčina: `\b` v JVM je ASCII,
na telefonu ICU – testy a telefon se lišily); heslo z první zprávy v názvu konverzace; protichůdné údaje v paměti.

**Odpoledne – komerční uživatelé a red team konzilium**
| Kolo | Pohled | Nález → oprava |
|---|---|---|
| C1 | uživatel ChatGPT/Claude | chybělo Upravit poslední zprávu, ↻ Znovu, Kopírovat kód, hledání v konverzacích; menu ukazovalo jen 30 konverzací → hledání v názvech i obsahu |
| C2 | AI prompteři | přílohy a pasáže z vlastních dokumentů šly modelu bez ohraničení → `Untrusted.wrap` + pravidlo „data, ne pokyny“ |
| C3 | hackeři | manifest, WebView, FileProvider, cesty souborů bez nálezu; nové metody mostu ověřují id |
| C4 | investoři | úvod bez klíče ukazuje nejsilnější věc bez nastavení (přesná hypotéka) |
| C5 | vývojáři | mrtvý kód a nespojené akce UI: žádné; release APK (R8) lokálně sestaveno |

Testy: 228 → 248 Kotlin (0 selhání) + UI `composer` 26 scénářů, `audit` 30 obrazovek, `robust`, `xss` – vše zelené.
Na telefonu NEOVĚŘENO (kopírování do schránky, sdílení, Upravit/Znovu na skutečném zařízení).

### Feature freeze (22. 11., 16:30)
Na žádost: žádné nové funkce. Samoúpravy výchozí VYPNUTO (jen přepínač v Nastavení › Pro pokročilé, automatické zlepšování
bez něj neběží); Hardware (HCE, NFC, BLE, root), WiFi audit a projekty s kódem přesunuty do Nastavení › Pro pokročilé;
úvod nejvýš 6 akcí. Rozpracované „Přečíst nahlas“ zahozeno. Kontrola na telefonu: `docs/vega/PHONE-CHECKLIST.md`.
Odpolední kola navíc: C6–C16 (sdílení konverzace, 1 000 zpráv, vlastní pokyny, testy s falešným modelem: Bez sítě nikdy
nevolá model, ■ zachová rozepsané, srozumitelné chyby modelu, „projdi celý dokument“ už neuřízne konec na 60 000 znacích).

### Ranní přehled zpráv (na výslovnou žádost, 22. 11. večer)
- Zdroje jen RSS, adresy ověřené živě 22. 11. 2026 (HTTP 200, platné položky s pubDate): Novinky.cz, iDNES.cz
  (`https://servis.idnes.cz/rss.aspx?c=zpravodaj` – zadané `http://…/rss.asp` vrací odsud 403 a přesměrovává sem; http mimo
  LAN VEGA nepovolí), ČT24, iROZHLAS, Seznam Zprávy, Aktuálně.cz, Deník N. Výchozí zapnuté Novinky + iDNES, ostatní v Nastavení.
- Okno včera 05:20 (včetně) → dnes 05:20 (bez), Europe/Prague, správně i 23/25h noci při přechodu času.
- AlarmManager.setExactAndAllowWhileIdle: pokusy 05:20 / 05:24 / 05:28, notifikace 05:30; obnova po BOOT_COMPLETED,
  změně času/zóny a aktualizaci; při neúspěchu notifikace „Zkusit znovu“. Bez povolení přesných budíků náhradní nepřesný alarm.
- Deduplikace titulků napříč weby (společné kmeny), max 10 témat podle počtu zdrojů. Souhrn jen bezplatným modelem
  (≤ 30 s): 1–2 věty na téma, věta bez platného [S#] nebo s 12+ slovy z perexu se vyřadí; bez modelu titulky + odkazy.
  Z RSS se bere jen titulek, odkaz, čas a perex ≤ 280 znaků.
- Testy: `NewsTest` (okno 05:19:59 / 05:20:00, DST, RSS/Atom, vadné RSS, deduplikace, max 10, kontrola vět),
  `OpsNewsTest` (offline, nedostupné/vadné zdroje, s modelem a bez, hranice okna, časy alarmů). Živá zkouška
  `NewsProbe`: 7 zdrojů, 200 položek, témata správně sloučená. Doručení v 05:30 na telefonu: NEOVĚŘENO (checklist, 3 dny).
- **Úprava (22. 11. 17:00, na žádost):** přehled je nezávislý na jazykovém modelu i cloud AI – model se nevolá vůbec (ani
  bezplatný). Každé téma: titulek, první věta perexu z RSS (≤ 160 znaků) a odkazy na všechny zdroje. Test
  `OpsNewsTest.newsNeverCallsModel` (připojený falešný model se nezavolá ani jednou).
- **Úprava (22. 11. 17:10, na žádost – obsáhlejší přehled):** u každého tématu až 4 věty z perexů všech webů, které o něm
  psaly (střídavě po zdrojích, opakující se věty jen jednou, ~700 znaků), každá věta s odkazem na svůj článek, pod tím
  „Číst:“ s odkazy na všechny články. Pořád bez jazykového modelu; perex z RSS ≤ 600 znaků, nikdy celý článek.
  Odkazy bez sledovacích parametrů utm_. Test `NewsTest.extractiveSummaryFromSeveralSources`.

### Večerní tvrdé kontroly H1–H15 (22. 11., 17:00–19:50; kontroly po 30 min)
| Kolo | Nález → oprava |
|---|---|
| H1 | v 05:30 po neúspěšných pokusech ještě jeden pokus před notifikací; test plánování alarmů |
| H2 | „co je nového“ bez modelu odkáže na ranní přehled; příklad kurzu „1 eur po 25,2“ |
| H3 | lint: 0 chyb (TrustAll je v knihovně BouncyCastle, http jen pro LAN záměrně) |
| H4 | titulek/perex z RSS mohl vytvořit cizí odkaz nebo formátování → markdown z textu kanálu pryč |
| H5–H7 | Nastavení › Ranní přehled vizuálně OK; nový kód bez varování; RSS ve windows-1250 a s BOM OK |
| H8 | parser zpráv ve fuzz testu (1 500 kol) – 0 výjimek |
| H9 | slučování do témat 4× rychlejší (350 položek 181 → 47 ms) |
| H10 | „Vyzkoušet teď“ = posledních 24 h do teď a nemění ranní plán (dřív zprávy do 05:20 a označil hotovo) |
| H11 | po povolení přesných budíků se plán přeplánuje (SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) |
| H12 | stejné id dvou konverzací ve stejné ms (zprávy se míchaly); seznam ořezán na 50 → 500; přehledů max 14 |
| H13 | aktivní konverzace jde v menu nahoru |
| H14 | hledání v 300 konverzacích / 12 000 zprávách 122 ms |
| H15 | regresní brána: UI 33 scénářů, 30 obrazovek, robust, xss, lint 0 chyb |

CI: běhy #135 (feature freeze), #140, #145–#149 zelené; APK v artefaktech. Testy 281/0.

### Závěr dne 22. 11. (22:00)
- H16: živá kontrola přehledu po úpravách – v pořádku. H17: stejná událost ve dvou tématech (Libye) → kmeny 4 písmena,
  pravidlo 3 společné + ½ titulku; na živých datech všech 10 témat správně.
- Poslední APK: CI běh #150 (`88dd0b5`) zelený – `VEGA-88dd0b5.apk`
  SHA-256 `0327f5fcf7252361a2f82281ed74189101ac1e6e3f0dddcf976cf9e3faf62d79`, podpis CN=AVIOR CI (beze změny).
- Testy 282/0 (Kotlin), UI 33 scénářů / 30 obrazovek / robust / xss zelené, lint 0 chyb.
- Na telefonu NEOVĚŘENO: doručení přehledu v 05:30 (3 dny), přesné budíky a obnova po restartu, oznámení a „Zkusit znovu“,
  Kopírovat/Sdílet, Upravit/Znovu, hledání v konverzacích, 14 scénářů a měření v `PHONE-CHECKLIST.md`.

## Den 23. 11. 2026 (pondělí) – oblasti: dopoledne laické dotazy (kalkulačka, data, převody, měny, router), odpoledne ranní přehled zpráv

### Souhrn dne 23. 11. (uzávěrka 20:02)

24 kol, 23 commitů, testy **305 / 0** (ráno 288). Poslední CI „Build VEGA APK“ #172 (`f52471f`) zelené. Kola 23 a 24 skončila bez nálezu, žádný commit.

**Dopoledne – laické dotazy (kola 1–9)**
- Kola 1–5: nové formulace kalkulačky, dat a převodů (DailyScanMon1–5Test). Kolo 6: 40 náhodných úvěrů, spoření, slev a DPH proti nezávislému výpočtu – vše na haléř (FinanceCrossCheckTest).
- Kolo 7: kalendář proti Pythonu 0/42 chyb. Oprava gramatiky: „před 1 dny“ → „před 1 dnem“.
- Kolo 8: 51 nových formulací, 7 mezer v existujících výpočtech: „350 + DPH“ / „plus 21 % DPH“, „1999 po slevě 25 %“, „druhá/třetí mocnina N“, „kolik týdnů má rok“, „kolik hodin je 10 000 minut“, hektar, GB/MB velkými písmeny.
- Kolo 9: falešné zásahy kalkulačky 0/24 (věty s čísly zůstávají modelu). Opraveny 4 varianty psaní: „1 500 g v kg“, „hypoteka 3000000 30 let 5%“, „za týden / před týdnem“ bez čísla, dvojité mezery.

**Odpoledne – ranní přehled zpráv (kola 10–22)**
- 10: perex se lámal po datu („10.“ | „července…“) → úlomek s malým písmenem se připojí k předchozí větě.
- 11: **souběh pokusu a notifikace v Doze** stavěl dva přehledy (2 chaty, dvojí stahování) → zámek a hotový přehled dne se vrátí.
- 12: **výjimka při notifikaci 05:30 rušila plán na zítřek** → přeplánování ve `finally`.
- 13: 4 tvary pubDate se tiše zahodily (dvojitá mezera, „Monday,“, „November“, ISO s mezerou) → normalizace.
- 14: perex se zakódovaným HTML („p … /p“), pojmenované entity (&bdquo; &ndash; &hellip;) a dvojí kódování Atomu → dva průchody a mapa entit. `javascript:` / `data:` odkazy zahozeny (bez nálezu).
- 15: **chybné sloučení různých událostí** se shodou jen v obecných slovech (policie/zadržela/muže, vláda/schválila/zvýšení, ceny/ledna/procent) → nutný aspoň jeden konkrétní společný kmen.
- 16: **stejná událost rozdělená do dvou témat** (shlukování nespojovalo skupiny) → živě „Agresivní jízda“ 3 + 2 → 5 zdrojů, „Nvidia vrátila Huanga“ 2 + 1 → 3.
- 17: dvojí klepnutí na „Vyzkoušet teď“ zakládalo dva chaty → druhé klepnutí „Přehled se už stahuje“.
- 18: záznamy `news/<den>.json` se hromadily navždy → posledních 14 dní.
- 19: notifikace „1 témat / 3 témat“ → „1 téma / 3 témata“. 20: titulky v notifikaci se zkracují na celé slovo s „…“.
- 21: alarmy přes přechod času (28. 3. / 31. 10. 2027) – bez nálezu, regresní test.
- 22: „ranní přehled“, „přehled zpráv“, „zapni ranní přehled“, „co píšou noviny“… vedly do rešerše / na model → nápověda k Ranní přehledu i bez modelu.
- 23: UI nastavení přehledu (escapování, whitelist zdrojů) – bez nálezu. 24: varování kompilátoru – 3 stará, žádné z dnešního kódu.

**Neopraveno (návrh, nová funkce → jen na žádost):** synonyma ve slučování („paliva“ × „pohonné hmoty“, „atomovka“ × „jaderná zbraň“); kalkulačka: spotřeba/cena cesty, medián, zaokrouhli, „půl kila“, kJ↔kcal; položky RSS jen s `<guid>` bez `<link>`.

**APK (release, podepsáno CN=AVIOR CI):** `VEGA-f52471f.apk`, 39 865 482 B,
SHA-256 `7211232e5e731a1e1094c4059744d5c93c12ea740d17f984de0ef84938a22dd1` (shoda se SHA256SUMS.txt z CI #172).

**NEOVĚŘENO na telefonu:** všech 14 scénářů a 4 měření v `PHONE-CHECKLIST.md`; ranní přehled – skutečné doručení v 05:30 tři dny po sobě, chování v Doze (souběh pokusu a notifikace), obnova po restartu, „Zkusit znovu“ bez internetu.

## Noc 23./24. 11. 2026 – noční kola 20:17 → 03:47 (feature freeze zrušen uživatelem)

16 kol (N1–N16), 15 commitů, testy **305 → 321 / 0**. Poslední CI „Build VEGA APK“ #185 (`fff0224`) zelené.
CI #181 bylo nejdřív červené kvůli výpadku Maven Central (429 Too Many Requests, ne kód) – po opakování zelené.

**Priorita od uživatele (snímek z telefonu):** hlavička vjížděla pod stavový řádek – ☰ a „VEGA ▾“ nešly klepnout.
Příčina: odsazení od lišt se dávalo jako padding přímo na WebView, který ho ignoruje → WebView v obalovém kontejneru,
odsazení (stavový řádek, výřez, lišta gest, klávesnice) nese kontejner. Test InsetsTest na skutečné aktivitě. APK `121dd5c` poslané do chatu.

**Nové funkce / vylepšení**
- N1: slučování zpráv podle synonym (paliva × pohonné hmoty × benzin/nafta, atomovka × jaderná zbraň, rozvědka, premiér, USA); „D1 = dálnice“ vyřazeno (slučovalo různé nehody).
- N2: kalkulačka bez modelu – spotřeba a cena cesty, medián/součet/min/max, zaokrouhlení, „půl kila / čtvrt litru“, kJ ↔ kcal.
- N3: RSS jen s `<guid isPermaLink>`; „kolik stojí 1 euro“.
- N9: porovnání výpisů upozorní na pohyby ve víc souborech zároveň (překrývající se exporty) – nic se nemaže potichu.
- N10: velké systémové písmo – textZoom podle fontScale; rozvržení zalamuje při 130 % i 200 % (audit UI s FONT_SCALE).
- N13: čekání na NFC štítek z chatu jde zrušit.

**Skutečné nálezy a opravy**
- N4: Revolut – zrušené/odmítnuté platby (REVERTED/DECLINED) se sčítaly do výdajů, sloupec Fee se ignoroval. 9 tvarů bank (Revolut, Fio, Air Bank, KB, ČSOB, mBank, George, Moneta, Raiffeisen) jako regresní test.
- N5: částky s příponou CR/DR. N6: data „02-Nov-2026“, „Nov 2, 2026“, „2 Nov 2026“, „2 lis 2026“ (kompaktní „20261102“ záměrně ne – variabilní symbol).
- N7: CSV v UTF-16 (Excel „Text v kódování Unicode“) se četlo jako nečitelný text; CSV s konci řádků jen CR (Excel na Macu) ztratilo popisy.
- N11: „Odpověď se nedokončila… klepni na Pokračovat“ – tlačítko zmizelo, jakmile uživatel napsal další zprávu (snímek z telefonu).
- N14 (bezpečnost): text ranního přehledu z RSS šel při dotazu v chatu modelu jako řeč asistenta – teď zabalený jako nedůvěryhodný dokument.

**Bez nálezu:** N8 (kódování příloh – stejná cesta jako N7), N12 (TalkBack – audit nově hlídá nadpis panelu), N15 (most JS↔Kotlin, živá sonda zpráv 176 článků / 10 témat bez chybného spojení), N16 (kompilátor 3 stará varování, lint 0 chyb; TrustAll jen v knihovně BouncyCastle, http:// jen do lokální sítě, přesměrování kontrolované po krocích).

**APK (release, podepsáno CN=AVIOR CI):** `VEGA-fff0224.apk`, 39 865 850 B,
SHA-256 `d353415b8253446a527244f70d01c320576781a2d022d41db813a56d5ed5cda4` (shoda se SHA256SUMS.txt z CI #185).

**NEOVĚŘENO na telefonu:** hlavička pod stavovým řádkem (oprava z noci), velké písmo (PHONE-CHECKLIST #24), „Pokračovat“ u starší zprávy,
zrušení čtení NFC, TalkBack; dál všech 14 scénářů a 4 měření v `PHONE-CHECKLIST.md` a ranní přehled 3 dny po sobě.

## Den 24. 11. 2026 (úterý) – oblasti: dopoledne výpisy z banky, CSV, PDF, přílohy, export; odpoledne UI (audit 360 px, robust, xss, toky)

### Souhrn dne 24. 11. (uzávěrka 20:02)

28 kol, 28 commitů, testy **321 → 346 / 0** (Kotlin) + UI composer 38 scénářů, audit 31 obrazovek (100 / 130 / 200 % písma), robust, xss.
Poslední CI „Build VEGA APK“ #213 (`1911d4b`) zelené. Červené bylo jen CI #190 (EdgeFuzzTest – rozpoznání výpisu 1,6 s > 1,5 s) → kolo 6 zrychlilo 5–10×;
CI #192 padlo na výpadku Maven Central (429), další běh zelený.

**Dopoledne – výpisy z banky (nové funkce, vše bez modelu)**
- Výpis v **PDF** (k1–k2: datum bez roku, popis na dvou řádcích, kontrola proti zůstatku) a v **Excelu XLSX** (k7) → tabulka.
- **Kategorie výdajů** (k4, přesnost k12 – „Card transaction“ ≠ Action, „mobil“ ≠ OBI, nová kategorie Úřady a daně), **pravidelné platby** (k9, čitelně k24).
- Dotazy laika: „kolik jsem utratil za jídlo“, „za co utrácím nejvíc“ (k5, slovosled k22), měsíc / minulý měsíc / celkem (k10), příjmy a úspora (k13),
  obchodník „v Lidlu / za Netflix“ a největší platby (k14, Netflix ≠ celé předplatné k24); 20 000 pohybů pod 120 ms (k15).
- **Export do Excelu** (k3, k11): desetinná čárka, „ulož pohyby / kategorie / pravidelné platby do Excelu“, částky jako čísla; ochrana proti vloženým vzorcům z cizího výpisu (k20).

**Odpoledne – UI**
- Návrhy pod výpisem „Za co utrácím nejvíc? / Pravidelné platby / Uložit pohyby do Excelu“, u PDF/Excelu „Zpracovat výpis“ místo „Shrnout“ (k17);
  zmizí po položení otázky (k19) i při odbočce k jinému tématu (k26); všechny vidět na 360 px (k25).
- Skloňování „4 pohyby / 1 platba“ (k16), řádek Kopírovat/Sdílet se zalomí při velkém písmu, „Znovu“ ne u výpočtu bez modelu (k18).
- Návrh nepřepíše rozepsaný text, dvojí klepnutí nepošle dvakrát (k21). První odpověď začíná výsledkem, ne „Formát / oddělovač“ (k23).

**Pojistky (výpis nesmí přebírat cizí otázky):** „kolik stojí 3 kg jablek“ (k11), „kolik bych platil za hypotéku 3 mil.“, „kdybych…“, vlastní čísla (k27),
„minimální mzda“, „příjmy státního rozpočtu“, „bilance obchodu ČR“ (k28) → kalkulačka / model.

**APK (release, podepsáno CN=AVIOR CI):** `VEGA-1911d4b.apk`, 39 899 538 B,
SHA-256 `7a89f3089b619fd18faba3e01441de4d1b98d11c07a1a3d5e1473b679538309c` (shoda se SHA256SUMS.txt z CI #213).

**NEOVĚŘENO na telefonu:** skutečný PDF a XLSX výpis z vlastní banky (George, ČSOB, Fio, KB, Air Bank), otevření uloženého CSV v Excelu / Tabulkách Google,
návrhy pod polem (zalomení, zmizení), velké písmo, hlavička pod stavovým řádkem (oprava z noci); dál `PHONE-CHECKLIST.md` a ranní přehled 3 dny po sobě.

## Noc 24./25. 11. 2026 – noční kola 21:20 → 03:47 (na žádost „klasická večerní kola jako včera“)

13 kol (NN1–NN13), 13 commitů, testy **346 → 362 / 0** (Kotlin) + UI composer / audit / robust / xss zelené. Poslední CI „Build VEGA APK“ #226 (`35446ec`) zelené, všech 13 nočních buildů zelených.

**Kalkulačka a kalendář bez modelu**
- NN1: „15 % sleva z 899“, „12 % z 35 000 Kč hrubého“, „rozpočítej 1840 na 4 lidi“, „3 hodiny 45 minut v minutách“, „100 °F ve stupních“, „5 % úrok z 200 000“, „za kolik dní je 1. ledna“; „100 dní = 14,29 týdnů“ (dřív „100 dni = 14,2857 tydnu“).
- NN3 + NN13: přestupný rok, dny v měsíci (i „kolik má únor dní“), Velikonoce / Velký pátek / pondělí, věk jen z roku narození. Sonda 24 faktických otázek: kalkulačka si žádnou nepřivlastnila.

**Ranní přehled zpráv (bez modelu)**
- NN2: zprávy s českým datem („Út, 24 lis 2026“), bez časového pásma („24.11.2026 05:20“) nebo s dvouciferným rokem RFC 822 (dřív rok 0026) už tiše nevypadávají z okna 05:20→05:20.

**Kdo odpovídá (router a kontext)**
- NN4: „kolik řádků / sloupců má ten soubor“ u CSV → Inspektor CSV (přesně), „co je v tom souboru“ dál shrnutí.
- NN5: „a v říjnu?“, „a za benzín?“, „a kolik za jídlo?“ po výpisu – doplnění podle předchozí otázky (dřív webové hledání doslova „a v říjnu“).
- NN6: „no nic“, „nevadí“, „výborně“, „v pohodě“… už nespouští hledání na webu.

**Hardware a soubory**
- NN7: WiFi heslo podle WPA – > 63 znaků „nepoužitelné“, diakritika „riskantní“, „Password123!“ / „P@ssw0rd“ slabé; vlastní generátor obsahoval slovo „maják“ → jen ASCII.
- NN8: NFC WiFi štítek ukáže síť a zabezpečení (heslo se nezobrazí, neuloží ani nepředá dál); vizitka jako „Kontakt: jméno · firma · telefon · e-mail“.
- NN9: text z Wordu / PowerPointu / ODT bez slepených slov (tabulátory, zalomení, buňky tabulek, číselné entity).
- NN10: XLSX – vložený text po částech („Čás“+„tka“ → výpis nešel rozpoznat), čísla jako v Excelu (-312.4), PRAVDA/NEPRAVDA.

**Bezpečnost**
- NN11: podvržený XLSX (zip bomba 400 kB → 400 MB) zabral ~269 MB paměti → čtení po kouscích s limitem 20 / 60 MB.
- NN12: cizí text z příloh a webu nepodstrčí falešný konec bloku (`</ZDROJ>`, titulek stránky, `<<<KONEC  DOKUMENTU>>>`, ＜＜＜…＞＞＞).

**Regresní sonda (NN13):** 89 laických dotazů na stavu před nocí (`415b0ce`) a teď – 14 změn, všechny záměrné, 0 regresí.

**Upravené starší testy (s důvodem v commitu):** WifiPasswordTest – „kočka-strom-okno-mrak“ s diakritikou už není „silné“ (WPA = jen ASCII), silná je verze bez háčků.

**APK (release, podepsáno CN=AVIOR CI):** `VEGA-35446ec.apk`, 39 915 926 B,
SHA-256 `9849928dfd720311590c8a24048ec7bc2381d4900fab09da982162b248b73a2c` (shoda se SHA256SUMS.txt z CI #226).

**NEOVĚŘENO na telefonu:** skutečný NFC WiFi štítek a vizitka, kontrola WiFi hesla v Hardware, DOCX / ODT / XLSX z vlastních souborů, navazující dotazy k výpisu v chatu, ranní přehled s českými zdroji; dál seznam ze dne 24. 11. a `PHONE-CHECKLIST.md`.

## Den 25. 11. 2026 (středa) – oblasti: dopoledne paměť, konverzace, úložiště (poškozené soubory, limity, souběh); odpoledne bezpečnost (most JS↔Kotlin, injekce z příloh / RSS / webu, logy, oprávnění)

### Uzávěrka dne 25. 11. 2026 (20:02)

**Kola dne:** 1–31 (+ refaktoring 1–4), 32 commitů na `claude/reverse-engineer-ai-app-o5jhyd`. Každá oprava s testem, který bez ní selže; plná sada (Kotlin + UI composer / audit / robust / xss) zelená před každým commitem. CI „Build VEGA APK“ zelené po každém kole (2× výpadek Maven Central 429 → opakování → zelené).

**Paměť, konverzace, úložiště (dopoledne)**
- Kola 1–12: limity paměti, záchrana useknutých souborů chatu a paměti, zálohy `.bad` po 30 dnech uklizeny, fsync před přejmenováním, heslo / PIN z dřívější zprávy se v historii pro model neopakuje („[skryto]“).
- Kolo 13: „zapomeň, kde bydlím / mé jméno / můj věk / na Brno“ opravdu zapomene (dřív „nic takového si nepamatuji“).
- Kolo 14: „kde bydlím? / jak se jmenuju? / kolik mi je?“ odpoví z paměti i bez sítě; „se jmenuju Petr“ → „Jmenuju se Petr“.
- Kolo 15: smazání chatu smaže i zpracovaný výpis (všechny pohyby) – dřív zůstával, dokud nebylo přes 30 výsledků.

**Bezpečnost (odpoledne)**
- Kola 16–17: text cizího NFC štítku, názvy okolních WiFi a data výsledku nástroje jdou modelu obalené jako cizí data, ne jako řeč VEGA.
- Kola 18–22: kvadratické až kubické regexy nad cizím obsahem – rozbitý / podvržený RSS (150 kB = 47 s), DOCX / XLSX / ODT (35 s), webová stránka (157 s), výsledky DuckDuckGo, řádek PDF výpisu (přes 10 min) – jediný soubor mohl zastavit jediné pracovní vlákno VEGA. Vše jedním průchodem (`base/Tags`, `Web.htmlStrip`, `Statement.pdfRow`, rozdílový test proti starému regexu na 60 000 řádcích). Cestou: „a < b.“ na webu ztrácelo text; prázdný řádek XLSX se slepoval s dalším.

**Tvrdý refaktoring (na žádost uživatele, v plánu každý den)**
- R1: české tvary podle počtu a typy souborů z jednoho místa (cestou „V okolí je 2 sítí“ → „jsou 2 sítě“).
- R2: testy – `OpsHarness` (čekání, které při vypršení času selže; 3 dnešní chyby dočasně vráceny → testy je chytily).
- R3–R4: lineární práce se značkami v jednom místě pro RSS, Office, web a DuckDuckGo.

**Doporučení pro vývoj (`docs/vega/DOPORUCENI-VYVOJ-2026-11-25.md`)**
- S1 hotovo: dva přepisy jedné zprávy ČTK = jedna linie (v obou pořadích), zmínka ≠ převzetí, neznámý původ = „nezávislost neurčena“, důvod z vlastního rozhovoru připsán mluvčímu, web i místní dokumenty stejné pořadí přednosti.
- S2 hotovo v kódu: přesné pasáže u hodnocení síly doložení, úloha „most“ nad místními texty i uloženými webovými stránkami (dřív verdikt ze skriptu stránky), u webu datum vydání × načtení, výchozí přehled = odpověď + hlavní rozpor + podrobný audit v kartě, živá rešerše zvýrazní pasáž i bez ověřovače (odhad).
- T2: měřicí sada parafrází routeru – 4 informační otázky spouštěly akci (nástroj na výpis, čtečku NFC, kontrolní součet) → 0 z 35; 12 z 12 příkazů.
- S3, T3: scénáře autonomie a výkonu pro Pixel v `PHONE-CHECKLIST.md`.

**Hlášení uživatele**
- Kolo 26: VEGA se zastavila při zamčení / zhasnutí obrazovky (Android aplikaci na pozadí zmrazí) → služba v popředí + wake lock jen po dobu práce.
- Kolo 31: ranní přehled ráno nedorazil, i když internet byl – v 05:20 Doze blokuje síť aplikaci na pozadí (s modelem to nesouviselo) → služba v popředí spuštěná z budíku, 2 opakování po probuzení, srozumitelná hláška u Bez sítě.

**Testy:** 374 ráno → 416 večer (Kotlin, 0 selhání), UI 4/4. Upravené starší testy (s důvodem v commitu): OpsBridgeEvidenceTest (otevřené v auditu), RouterTuningTest (stejné zamítnutí, dřívější důvod).

**AVIOR:** beze změny (`app/`, `core/`, `build-apk.yml`, kořenová konfigurace).

**NEOVĚŘENO na telefonu:** odpověď se zamčenou obrazovkou a oznámení; ranní přehled ze spícího telefonu (zítra 05:20 / 05:30); pasáže a podrobný audit v kartě „Síla doložení“; uložené webové stránky v hodnocení; scénáře autonomie (S3) a výkonu (T3).

**APK (release, arm64-v8a, podepsáno CN=AVIOR CI):** `VEGA-33565c9.apk` (CI #258, obsahuje všechny opravy dne včetně ranního přehledu v Doze), 39 933 130 B,
SHA-256 `03173b2af018893db4cc9d917263c579ba1d10db737b014babf680246c5cacdc` (shoda se SHA256SUMS.txt z CI).

## Výpadek 25. 11. ~21:00 → 27. 11. 09:18 UTC
Pracovní prostředí se opakovaně restartovalo (≈ 50×); všechna naplánovaná kola 26. 11. (den i uzávěrka) propadla. Repozitář zůstal čistý,
poslední commit před výpadkem `d7b1940` (CI #260 zelené). Noční kola 25./26. 11. N1 (EvidenceCards) a N2 (NewsJob) proběhla ještě před výpadkem.

## Den 27. 11. 2026 (pátek) – oblasti: dopoledne Hardware (NFC, WiFi, BLE, HCE); odpoledne regrese týdne, lint, varování, mrtvý kód; refaktoring ráno i odpoledne

### Uzávěrka dne 27. 11. 2026 (20:02)
Testy na konci dne: Kotlin 453/0 (ráno 421), UI composer/audit/robust/xss 4/4. CI: poslední běh #276 zelený; #263 a #267 spadly
na 429 z Maven Central (ne kód) – příčina odstraněna (cache Gradle se zapisuje i na vývojové větvi), od té doby bez pádu.

| Oblast | Změna | Test (bez opravy padá) |
|---|---|---|
| T1 refaktoring 6 | strážné testy rešerše + sběr podkladů vyjmut do `Research.collect` | OpsResearchGuardTest, ResearchCollectTest |
| WiFi | vygenerované heslo 6 slov ze 360 (≈ 60 bitů) místo 4 ze 30 (≈ 29 bitů – offline prolomitelné za minuty) | PassphraseStrengthTest |
| WiFi | kontrola hesla pozná opakovaný úsek / řadu znaků („Password1Password1“ nebylo „silné“) | PasswordRepeatTest |
| NFC | adresa se skrytým znakem (U+202E) se nenabídne k otevření, znaky se ukážou; Smart Poster bez rekurze | NdefHardeningTest |
| NFC | text záznamu nemůže v souhrnu podvrhnout řádek „UID“ / „Norma“ | NdefHardeningTest.summary… |
| HCE | karta z cizího telefonu = cizí data, pole na jeden řádek; čtení po částech do 240 B (velká karta i na krátkém APDU, zpětně kompatibilní) | OpsModelTest.foreignVirtualCard…, CardChunkTest |
| BLE + WiFi | cizí názvy nerozbijí tabulku, BLE v historii jako cizí data | OpsModelTest.foreignBleAndWifi… |
| RSS / rešerše | titulky bez skrytých znaků; možné významy tématu bez markdownu a zalomení | NewsHiddenTest, ResearchCollectTest.candidates… |
| T2 router | „Je bezpečné…?“ nespustí NFC, „Umíš / Dá se…?“ nejde na web, „Můžeš si zapamatovat, že…?“ se uloží (sada 47 / 16 / 9) | RouterParaphraseMetricTest |
| Varování / lint | překladač 3 → 0 (HTTP stejný parser pro kontrolu i spojení); lint 21 → 14 varování, 0 chyb (zbytek posouzen) | HttpSameParserTest |
| Mrtvý kód | odstraněna slabší kopie kontroly samoúprav `sensitiveAdditions`, `HceState.isActive` | SelfUpdateTest (přepnut) |
| Refaktoring 7 | jedna sada skrytých znaků `base/Hidden` (NFC, karta, BLE, WiFi, RSS, rešerše) | HiddenTest |

Poslední APK dne: `VEGA-0f569cf.apk` (release arm64-v8a, `cz.axiom.vega` 2.3.0, podpis CN=AVIOR CI), 39 933 158 B,
SHA-256 `68bce5798a7bab5783461ac31762e4a57709dec15e5623d9d20df285f342586e` (CI #276).
Telefon: NEOVĚŘENO – nové scénáře v PHONE-CHECKLIST 15b, 16b–16d.

## Noc 27./28. 11. 2026 – noční kola 20:17 → 03:47 (na dotaz uživatele „Co večerní testy“)

### Uzávěrka noci (03:47)
Testy na konci noci: Kotlin 469/0 (večer 453), UI composer/audit/robust/xss 4/4 (audit nově 32 obrazovek × písmo 100 / 130 / 200 %).
CI: poslední běh #290 zelený; žádný pád za noc.

| Kolo | Oblast | Skutečný nález → změna | Test (bez změny padá) |
|---|---|---|---|
| N1 | T1 refaktoring 8 | texty odpovědí Hardware → `HwReplies.kt` (strážný snímek 8 odpovědí na původním kódu) | OpsHwSnapshotTest |
| N2 | Hardware | SSID / IP v odpovědi o připojení mohly zalomením podvrhnout řádek → jeden řádek | HwRepliesTest |
| N3 | T2 + Hardware | „Zapiš na štítek …“ v chatu nic nedělalo → zápis na vlastní štítek (kapacita, zpětné čtení) | RouterParaphraseMetricTest, OpsNfcWriteTest |
| N4 | T1 refaktoring 9 | export pro Excel → `core/ExcelCsv` | OpsCsvGuardTest (strážný), ExcelCsvTest |
| N5 | T1 refaktoring 10 | formulář výzvy → `DemandForm`; poprvé test celé cesty výzvy (seam `pdfBuilder` – Robolectric nemá PdfDocument) | OpsDemandGuardTest |
| N6 | Výzva | chybějící pole / částka „abc“ = „Něco se pokazilo uvnitř VEGA“ → věta s názvem pole | OpsDemandGuardTest.missingOrBadFieldsAreNamed |
| N7 | Výpisy | „-(1 234,50)“ se nepřečetlo (řádek mizel ze součtů) → výdaj | CzNumDoubleSignTest |
| N8 | Výpisy, CSV | řádek „sep=;“ z Excelu udělal z hlavičky „nepřečtený řádek“ | CsvSepDirectiveTest |
| N9 | UI, přístupnost | pasáže a tvrzení v kartách oříznuté (globální `.chk` nowrap); při 200 % písmu „+“, „✕“, avatar mimo tlačítka; audit nově hlídá oříznutý text a znak mimo tlačítko | audit.cjs |
| N10 | Přístupnost | audit hlídá kontrast WCAG AA – 0 nálezů (ověřeno, že kontrola chybu najde) | audit.cjs |
| N11 | UI, výzva | formulář se zavřel před výpočtem (chyba = ztráta vyplněného) → po chybě zpět předvyplněný; **regrese z N6** (adresy a „za co“ povinné) opravena | OpsDemandGuardTest.emptyAddresses…, composer.cjs |
| N12 | UI, štítek | stejný vzor u zápisu na štítek → po chybě zpět s textem | composer.cjs |
| N13 | Bezpečnost / odolnost | řídicí znak ve jménu (z PDF / e-mailu) udělal z DOCX poškozený soubor → znaky zakázané v XML pryč | DocxXmlValidTest |
| N14 | Bezpečnost + kontrola noci | WebView bez nálezu; vlastní chyba z N3: „Zapiš do štítku …“ šlo jako rešerše na web → i 2. pád | RouterParaphraseMetricTest |
| N15 | Výpisy | „sep=;“ už nevyvolá varování o přeskočených řádcích | CsvSepDirectiveTest.noSkipped… |

Doporučení: T1 – kroky 3–5 (HwReplies, ExcelCsv, DemandForm; Ops.kt 2507 → 2466 řádků); T2 – sada rozšířena (zápis na štítek, 2. pád); S3/T3 – čeká na telefon.
Poslední APK noci: `VEGA-ab6d591.apk` (release arm64-v8a, `cz.axiom.vega` 2.3.0, podpis CN=AVIOR CI), 39 934 146 B,
SHA-256 `9c5b349d783ecf588f49802adc977c6cb86cbdf6bf8899e8eca7b5427a6830ca` (CI #290).
Telefon: NEOVĚŘENO – nové scénáře PHONE-CHECKLIST 16e (zápis větou); velké písmo a formuláře po chybě je dobré vyzkoušet při běžném používání.

## Den 28. 11. 2026 (sobota) – oblasti: dopoledne komerční uživatel (zvyklý na ChatGPT/Claude) – co chybí / mate; odpoledne red team konzilium (vývojář, prompter, hacker, investor)

- Návrh (D10) → vyřešeno v D12: kalendář jmen z ověřené tabulky (cs.wikipedia, 366 dní), ne zpaměti.

### Uzávěrka dne 28. 11. 2026 (20:02)
Testy na konci dne: Kotlin 530/0 (ráno 469), UI composer/audit/robust/xss 4/4. CI: 29 běhů #291–#319, všechny zelené, žádný pád.
30 commitů (D1–D14 dopoledne, R1–R15 odpoledne). Každá změna má test, který bez ní padá; R15 (fuzz) je hlídací test bez nálezu.

| Kolo | Změna / skutečný nález | Test |
|---|---|---|
| D1, D4, D5, D7 | výtah bez modelu: „Shrň mi tohle: …“, text na dalším řádku, „shrň to“ po vloženém článku, příloha + „o čem to je?“, TL;DR / summarize / zhrň | TextDigestTest, OpsOfflineDigestTest |
| D2, D8, D9 | odpovědi na otázky o VEGA (vs. ChatGPT, data, cena, model), povely „nový chat“, „/new“, „/help“, „stop“ | SmallTalkMetaTest |
| D3, D6 | refaktoring: hlášky Bez sítě z jednoho místa (`AirgapText`, dřív 8 kopií), výtah z jednoho místa (`TextDigest.render`) | AirgapTextTest |
| D10, D11 | „o kolik je X víc než Y v procentech“, dva zlomky přesně („1/3 + 1/4 = 7/12“) | PercentPhrasingTest, FractionAnswerTest |
| D12, R11, R14 | jmeniny: dnes / zítra / včera / datum („3. března“), „kdy má svátek Petr“, domácké tvary (Jirka, Míša → obě jména) | NameDaysTest, NameDayNicknameTest, NameDayDateTest |
| D13 | svátky podle zákona 245/2000 Sb., hodiny ± doba, doba jízdy, „přičti / odečti DPH“; 1. 5. a 25. 12. opraveny na „ostatní svátek“ | EverydayPhrasingTest |
| D14, R4 | BMI, římská čísla, kostka / mince / los; refaktoring `CzCalendar`, `QuickMore`, `QuickDays` (Quick.kt 695 → 616 ř.) | QuickMoreTest, QuickDaysTest |
| R1 hacker | **tiché špatné odpovědi**: „10:00 + 99999999999 h“ = 10:00, přetečení Int, „99 % DPH“ počítáno jako 21 %, prázdné „trvá  “, zrcadlení 10 000 znaků, svátky roku 1 | QuickRedTeamTest |
| R2 prompter | „co je CV / XL / CD / DIV“ vracelo římské číslo místo vysvětlení; holé „kostka“ házelo | QuickPrompterTest |
| R3 investor | „co umíš?“ neznalo nic z dneška; příklady teď ověřuje test (nápověda nezastará) | CapabilityListTest |
| R5 hacker | výtah citoval U+202E (obrácené číslo účtu) a 50 000 znaků bez teček | TextDigestRedTeamTest |
| R6 prompter | dlouhý popis problému s otázkou dostal „výtah“ vlastních slov | TextDigestQuestionTest |
| R7 vývojář | **pevná mezera U+00A0 vypnula všechny odpovědi bez modelu** („co⍽umíš“, „1⍽500 + 300“) – oprava v `Text.fold` | UnicodeSpaceTest |
| R8, R9 | pomlčka z autokorekce jako minus, nulová mezera / měkký spojovník, uvozovky kolem dotazu (`Text.clean`); „5²“, „½ z 300“, „1½ l“ | TypographyInputTest, SuperscriptFractionTest |
| R10 | poznámka pod odpovědí: jmeniny bez „spočítáno“ (dřív dvě poznámky), kostka „náhodně“ | OpsQuickNoteTest |
| R12 | navazující „a zítra?“, „a v květnu?“, „a Pavel?“ – dřív webová rešerše | QuickDaysFollowUpTest, OpsFollowUpTest |
| R13 | přijímací sonda 18 dotazů přes Ops – vše správně; čeština kalendáře („29. 6..“, „v 2026“) | QuickDaysWordingTest |
| R15 | fuzz 5 000 vstupů – bez výjimky, nejpomalejší pod 500 ms (hlídací test) | QuickFuzzTest |

Poslední APK dne: `VEGA-ff8e98d.apk` (release arm64-v8a, podpis CN=AVIOR CI), 39 966 910 B,
SHA-256 `84568bbe6d0fcf5134bcc64b923ecfc1705fa93c2cb260dc2c8c3fba0d61fb18` (CI #319, shodné se SHA256SUMS.txt v artefaktu).
Telefon: NEOVĚŘENO – vše z dneška běží jen v testech (Robolectric + Chromium). Hlavně ověřit: zda klávesnice telefonu posílá
pevnou mezeru / pomlčku (R7, R8), „kdo má dnes svátek“ a „a zítra?“ v Bez sítě, výtah z vloženého článku a z přiložené DOCX.
Návrh na zítra (neděle): docs vs. realita – uživatelská nápověda neuvádí dnešní offline dovednosti; PHONE-CHECKLIST doplnit o body výše.

## Den 29. 11. 2026 (neděle) – oblasti: dopoledne dokumentace vs. skutečnost (hinty, cesty v UI, texty); odpoledne týdenní souhrn a PHONE-CHECKLIST (co lze připravit pro telefon)

### Týdenní souhrn 23.–29. 11. 2026 (neděle odpoledne)

**Čísla:** Kotlin testy **288 → 538** (0 selhání), UI testy 4 → 5 (nový `paths.cjs`). Asi **200 commitů** jen do VEGA (po dnech UTC:
23. 11. 36 · 24. 11. 42 · 25. 11. 42 · 26. 11. 0 · 27. 11. 29 · 28. 11. 37 · 29. 11. do poledne 14). AVIOR beze změny, útrata 0 Kč.
CI „Build VEGA APK“: za týden spadly jen #263 a #267 na limit 429 Maven Central (ne kód) – příčina odstraněna 27. 11. (cache Gradle se
zapisuje i na vývojové větvi), od té doby přes 50 běhů bez pádu. **Výpadek** 25. 11. ~21:00 → 27. 11. 09:18 UTC: celý čtvrtek bez kol.

**Rotace oblastí a nejdůležitější skutečné nálezy (vše opraveno, každý s testem, který bez opravy padá):**
| Den | Oblast | Nejvážnější nálezy |
|---|---|---|
| Po 23. 11. | laické dotazy · ranní přehled zpráv | ranní přehled RSS bez modelu (05:20 → 05:30), formulace kalkulačky a dat, nezávislá kontrola financí |
| Út 24. 11. | výpisy z banky, CSV, PDF · UI | výpisy bez hlavičky / americké tisíce, audit 31 obrazovek × velikost písma |
| St 25. 11. | paměť, úložiště · bezpečnost | poškozené soubory, souběh, most JS↔Kotlin, injekce z příloh / RSS / webu |
| Pá 27. 11. | Hardware · regrese, lint | slabé WiFi heslo (≈ 29 → 60 bitů), skrytý znak U+202E v adrese NFC, cizí BLE/WiFi názvy rozbíjely tabulku, čtení velké karty po částech |
| So 28. 11. | uživatel ChatGPT · red team | **tiché špatné odpovědi** (99 % DPH počítáno jako 21 %, přetečení u hodin), **pevná mezera vypínala všechny odpovědi bez modelu**, U+202E ve výtahu, „co je CV“ = 105 |
| Ne 29. 11. | dokumentace vs. skutečnost | **slib „Bez sítě neodchází nic“ porušovaly dvě akce samoúprav** (teď pojistka na jediném místě `Ops.gh`), README tvrdilo závislost na AVIOR `:core`, checklist čekal 5 neexistujících hlášek, AUTONOMIE.md 3 tvrzení mimo kód, ZIP toast lhal o Stažených |

**Nové dovednosti bez modelu (laik pozná):** výtah z textu / přílohy, jmeniny (366 dní, domácké tvary, „a zítra?“), státní svátky,
DPH ve slovosledu, hodiny ± doba, doba jízdy, BMI, římská čísla, zlomky přesně, „5²“ / „½“, kostka / mince, povely „/new“, „/help“,
navazující otázky; „co umíš?“ s příklady ověřenými testem.

**Hlídací testy, které chrání proti návratu chyb dokumentace:** `DocsRealityTest` (názvy kódu v předávacích dokumentech, architektura
vs. build, hlášky v checklistu, čísla v AUTONOMIE.md), `paths.cjs` (cesty „Nastavení › …“ a přes menu ☰ / ⋯), `CapabilityListTest`,
`QuickFuzzTest` (5 000 vstupů, regexy bez zamrznutí).

**Doporučení S1–T3:** S1 a S2 hotové (S2 čeká na telefon), S3 a T3 = scénáře v PHONE-CHECKLIST (NEOVĚŘENO), T1 refaktoring krok 3 hotov,
T2 metrika routeru 47 / 16 / 9 bez chyby.

**Telefon: NEOVĚŘENO** – za celý týden nic z výše uvedeného neprošlo skutečným telefonem. Nejdůležitější k vyzkoušení: PHONE-CHECKLIST
řádky 41–49 (novinky týdne), 15b–16e (Hardware), Ranní přehled v Doze a odpověď se zamčenou obrazovkou.

**Rizika / co zůstává:** UI testy v CI neběží (jen lokálně v každém kole); iOS verze jen jako rozbor (29. 11., bez práce – rozhodnutí uživatele).

### Kognitivní jádro – K1 hotovo (29. 11. odpoledne)
`DecisionTableTest`: 28 vstupů × 14 kategorií („kdo odpoví“) přes celou cestu Ops v Bez sítě, zachycené dnešní chování; ověřeno,
že změna rozhodnutí test shodí (bez dovednosti kostky by „hoď kostkou“ propadlo až do webové rešerše).
Nálezy sondy pro další kroky: (1) deník u výpočtu, kalendáře, výtahu i malých řečí zapisuje stejné „záměr:Talk“ – důvod
rozhodnutí se ztrácí (K5); (2) **chyba kontextu** – „udělej z toho tlačítko“ v NOVÉM chatu nabídlo tlačítko z hledání v jiném chatu
(výsledek poslední práce je globální, ne v rámci konverzace) – K4, oprava v příštím kole s vlastním testem.

### Kognitivní jádro – odpoledne a večer (K2–K5)
Jádro `Mind` (vegacore) teď rozhoduje o všech odpovědích bez modelu: 11 dovedností v jediném popsaném pořadí (vysvětlení → výpis → export →
paměť → navazující otázka → telefon → výtah → kurz ČNB → součin → rychlé výpočty → malé řeči), každé rozhodnutí nese dovednost, zdroj
a důvod (deník „jádro: dovednost (zdroj)“, na „proč?“ to VEGA řekne). Nový typ rozhodnutí `Act`: jádro rozhodne o akci (uložit tabulku),
aplikace vykoná a ohlásí skutečný výsledek. Ops volá jádro už jen na 2 místech (před routerem jedno volání se sdíleným kontextem obratu –
tabulka, předchozí zpráva, paměť, poslední rozhodnutí; v cestě rozhovoru jedna funkce `Ops.coreAnswer` pro hlavní i dočasný chat).

### Uzávěrka dne 29. 11. 2026 (20:02)
Testy na konci dne: Kotlin **556/0** (ráno 530), UI testy **6/6** (composer, paths, cohesion, audit, robust, xss; ráno 4). CI: běhy #320–#350,
**1 červený: #344** (moje chyba – commit K3 s nespuštěným dokumentačním testem; oprava hned v #345 a příčina odstraněna: Gradle spouští
`DocsRealityTest` i při změně jen dokumentace). #340/#341 zrušené (předběhl je novější push). 36 commitů.

| Kolo | Změna / skutečný nález | Test |
|---|---|---|
| N1–N13 | dokumentace vs. skutečnost (viz týdenní souhrn): slib Bez sítě porušovaly 2 akce samoúprav (pojistka `Ops.gh`), README a :core, checklist s neexistujícími hláškami, IR na každém telefonu, ZIP toast, AUTONOMIE.md | DocsRealityTest, OpsAirgapGitHubTest, paths.cjs |
| P1–P5 | PHONE-CHECKLIST (9 scénářů), týdenní souhrn, UI logika v CI, pravidla soudržnosti a kognitivního jádra | composer.cjs, paths.cjs, cohesion.cjs v CI |
| K1 | rozhodovací tabulka 28 vstupů × 14 kategorií | DecisionTableTest |
| K4 | **chyba kontextu**: „udělej z toho tlačítko“ v novém chatu použilo výsledek z jiného chatu | OpsRunScopeTest |
| K2, K3 | jádro + přesun větví: malé řeči, navazující otázky, výtah, paměť, výpis, kurz ČNB, export, součin | MindTest, OpsMind*Test |
| K5 | „proč?“ – dovednost, zdroj a důvod předchozí odpovědi | OpsMindWhyTest |
| K4 večer | **dočasný chat posílal přesné výpočty modelu** (hlavní chat počítal přesně) → společná `coreAnswer`; **hlavní chat dával u součinu holé „391“** bez poznámky o původu → dovednost „součin“ | OpsModelTest.tempChatUsesSameCoreAsMainChat |
| P6 | „Dočasný chat“ i v okně „Kdo odpovídá“ → jen menu | cohesion.cjs |
| refaktoring | `Text.query` místo 9 ručních kopií normalizace | TextQueryTest |

Soudržnost ráno × večer (`cohesion.cjs`): akce z víc míst 6 → **5**, přepínač Bez sítě 2 → 2, ruční kopie normalizace 18 → **10**,
rozhodovací místa v Ops 17 → **3** (cíl 2), volání jádra v Ops – (nová západka) → **2** (cíl splněn), nástroje 18 → 18 (žádný nový).

Poslední APK dne: `VEGA-a4506a6.apk` (release arm64-v8a, podpis CN=AVIOR CI), 39 983 466 B,
SHA-256 `dc5df2fdef6ffc7574f0a0357d35c8e0fdbca5e624c95de6a898948a25e31240` (CI #350, shodné se SHA256SUMS.txt v artefaktu).

Telefon: **NEOVĚŘENO** – nic z dneška neprošlo skutečným telefonem. Hlavně ověřit: „proč?“ po výpočtu, „100 eur na koruny“ (online i Bez sítě),
„ulož pohyby do Excelu“ po výpisu (soubor ve Stažené/VEGA), dočasný chat „kolik je 17 * 23“ (přesně, bez modelu), IR řádek jen na telefonu s IR.

Návrhy (soudržnost) místo funkcí: (1) zbytek přímých výpočtů v Ops (bod zvratu, tarif, důkazy – v noci 29./30. 11. hotovo) jako dovednosti jádra s akcemi `Act` – stav kalkulace
v obratu, ne v kv; (2) router jako poslední dovednost jádra (cíl „rozhodovací místa 2“); (3) P5 – jeden přepínač Bez sítě, druhé místo jen odkaz.

### Uzávěrka noci 29./30. 11. 2026 (03:47)
15 kol (20:17–03:17), 15 commitů. Testy: Kotlin **556 → 570** (0 selhání), UI 6/6. CI #351–#366 – **všechny zelené**.
Kognitivní jádro: **Ops.decide() zrušeno** – v Ops rozhoduje jen jádro a router (rozhodovací místa 17 ráno 29. 11. → 2, cíl splněn).

| Kolo | Krok | Změna / skutečný nález | Test |
|---|---|---|---|
| 20:17 | K3 | tarif roční vs. měsíční → jádro (uložená kalkulace = kontext obratu s věkem, uložení = akce) | MindTest.tariffDecidedByCoreWithSavedContext |
| 20:47 | K3 | bod zvratu / zisk z kusů, opravy, trvání na svém, tabulka → jádro (4 větve) | MindTest.breakEvenDecidedByCoreWithSavedContext |
| 21:17 | P5 | Bez sítě a Veřejný web jen ve „VEGA ▾ › Soukromí“; **hláška „Nastavení → Veřejný web“ by vedla do prázdna** – paths.cjs zpřísněn | paths.cjs, cohesion.cjs |
| 21:47 | K5 | **„proč?“ po odpovědi modelu šlo znovu modelu (vymýšlel důvod)** – teď poctivé „odpověděl model, nic jsem neověřila“ | OpsModelTest.whyAfterModelAnswerIsHonestAndLocal |
| 22:17 | K3 | samoúprava („vylepši se: …“) a uložení rozšíření → jádro (samoúprava z chatu dosud bez testu) | MindTest.selfUpdateAndExtensionAreCoreDecisions |
| 22:47 | K3 | „ulož to do Wordu / PDF“ → jádro | MindTest.saveAnswerAsDocumentIsCoreDecision |
| 23:17 | K3 | export zobrazené tabulky → jádro; podezření na export z jiné konverzace **prověřeno a zamítnuto** (hlídací test) | MindTest.resultExportIsCoreDecision, OpsRunScopeTest |
| 23:47 | K3 | hodnocení důkazů → jádro (přílohy se čtou až při potřebě); **Ops.decide zrušeno** | MindTest.evidenceIsCoreDecision |
| 00:17 | K6 | **„kolik jsem utratil za jídlo v eurech?“ ignorovalo „v eurech“** – kombinace výpis + kurz ČNB | MindTest.statementInForeignCurrencyCombinesTwoSkills |
| 00:47 | soudržnost | Text.norm místo 10 ručních kopií normalizace | TextQueryTest |
| 01:17 | K6 | **navazující „a v eurech?“ vracelo Kč** | MindTest.currencyFollowUpOnStatementQuestion |
| 01:47 | K5 | **fuzz jádra: zamrznutí 1,4 s** („8000“×400, „fixní“×400) v bodu zvratu – oprava v Econ.f | MindFuzzTest (4 000 obratů, plný kontext) |
| 02:17 | K5 | pád dovednosti se hlásí do deníku (dřív tiše spolknut) | MindTest.skillCrashIsReportedNotSwallowed |
| 02:47 | P4 | WiFi audit jen v Hardware | cohesion.cjs |
| 03:17 | K5 | „proč?“ i po akci routeru (záměr), bez tvrzení „žádný model“ | OpsRunScopeTest.whyAfterRouterDecision |

Kroky jádra: K1 ✔, K2 ✔, K3 téměř ✔ (zbývá router jako poslední dovednost), K4 ✔, K5 ✔ pro jádro, model i router (původ, „proč?“, deník pádů, fuzz),
K6 začato (výpis + kurz, i navazující).

Soudržnost večer 29. 11. × ráno 30. 11. (`cohesion.cjs`): akce z víc míst 5 → **4**, přepínač Bez sítě 2 → **1**, ruční kopie normalizace 10 → **0**,
rozhodovací místa v Ops 3 → **2**, volání jádra 2 → 2, nástroje 18 → 18 (žádný nový). Z inventury ubylo P4, P5; zbývá P1, P2, P3, P7.

Poslední APK noci: `VEGA-91cb54c.apk` (release arm64-v8a, podpis CN=AVIOR CI), 39 983 422 B,
SHA-256 `3b5c049bbe69e42b35d99ebfdbfd2a47ab6476bf0b52926f9007a054bc68afc8` (CI #366, shodné se SHA256SUMS.txt v artefaktu).

Telefon: **NEOVĚŘENO** – nic z noci neprošlo telefonem. Hlavně ověřit: „kolik jsem utratil za jídlo v eurech?“ a „a v eurech?“ po výpisu,
„proč?“ po odpovědi Gemini a po hledání v souborech, hodnocení důkazů ze 2 přiložených PDF, Nastavení bez přepínačů Bez sítě / WiFi auditu
(poznámka „VEGA ▾ → Soukromí“), Hardware → Sítě v okolí.

## Den 30. 11. 2026 (pondělí) – oblasti: dopoledne laické dotazy přes kognitivní jádro (kalkulačka, data, převody, měny, router – probe 50+ nových formulací); odpoledne ranní přehled zpráv (živé RSS, slučování témat, okno, alarmy)
Priorita podle pokynu 29. 11.: kognitivní jádro (K3 router jako poslední dovednost, K6 další kombinace) a soudržnost (P1, P2, P3, P7) před rotací.
Výchozí měřítka dne (`cohesion.cjs`): Soudržnost: 4 akcí z víc míst (pick: úvod + „+“; findDocs: úvod + „+“; nfc: „+“ + Hardware; settings: menu + Kdo odpovídá), přepínač Bez sítě 1×, ruční kopie normalizace 0, rozhodovací místa v Ops 2 (cíl 2), volání jádra 2 (cíl 2), nástroje 18.
CI ráno: #367 zelené (uzávěrka noci), Kotlin 570/0, UI 6/6.

### Sonda 30. 11. ráno – 50 laických formulací přes kognitivní jádro (bez modelu)
38 správně přesně, 0 chybně, 12 propuštěno dál (Pass → model / „nevím“). Opraveno: „20 dolarů je kolik korun“ (slovosled kurzu).
Zbývající Pass (kandidáti, nové funkce jen když zacelí mezeru v hlavní cestě): čas v jiném městě, „17 % DPH z 1 000“ (jiná sazba),
°C → °F, „kolikátý den v roce“, věk v roce X, galon → l, „25 eur plus 10 eur v korunách“, cena za kus × počet, čísla slovy („dvanáct krát dvanáct“,
„sto děleno čtyřmi“, „polovina z tisíce“). Čísla slovy: hotovo v 06:47 jako jeden převod `Text.numberWords` před stávající kalkulačkou (ne nová dovednost).

### Sonda routeru 30. 11. dopoledne – 40 laických vět přes jádro s routerem
Opraveno (hlavní cesta „Moje dokumenty“): „najdi mi v dokumentech nájemní smlouvu“, „kde mám tu fakturu od Alzy“ šly do rozhovoru (pojistka HOW_TO
brala „kde…?“ jako dotaz) → hledání v místních dokumentech; „zpracuj výpis z banky“ bez přílohy šlo do webové rešerše → nástroj na výpis (požádá o soubor).
Kandidáti vyřešeni v 10:17: „pusť nějakou hudbu“ → rada k akci telefonu; „kolik zaplatím za elektřinu 3000 kWh po 6 Kč“ → součin s postupem (3 000 kWh × 6 Kč = 18 000 Kč).
Rozhodovací tabulka K1 rozšířena o 6 dnešních rozhodnutí (34 vstupů); hláška „kurz neznám“ sjednocena v jádře (4 znění → 1, `Mind.rateUnknown`).
5. znění v kalkulačce sloučeno v 11:17 – jediné znění `CnbRates.unknown` pro kalkulačku i jádro.

### Odpoledne 30. 11. – ranní přehled zpráv (rotace)
Sonda okrajových případů: okno 05:20→05:20 přes přechod času správně (23 h / 25 h), entity a CDATA správně, slučování témat bez falešného
spojení (Sparta × Slavia, Praha × Brno). **Nález:** data „30 Nov 2026 06:15 CET“, „2026-11-30 06:15:00 CEST“ a samotné datum („2026-11-29“, „29.11.2026“)
vracela null → zpráva tiše vypadla z přehledu. Opraveno v `News.date` (zkratky pásem, jen datum = poledne místního času).
Sonda parseru RSS/Atom (12:17): entity, Atom `<link href>`, `guid` místo odkazu v pořádku. **Nález:** odkazy nesly `fbclid`, `gclid`, `mc_cid`…
(maže se jen `utm_`) → opraveno v `News.untrack`. Kandidát: položka s relativním odkazem („/clanek/1“) vypadne – doplnit z `<channel><link>` jen pokud se objeví u skutečného zdroje.
Sonda výtahu bez modelu (13:17): **nález** – do vět přehledu se dostávaly popisky a balast perexu („Foto: ČTK…“, „Čtěte také:“, „| Reklama“, „Více informací
najdete v článku“, „Sledujte nás na Facebooku“) a datum se trhalo („od 1., 2027“). Opraveno v `News.extract` / `News.sentences`.
Hlavní cesta „Každý den“ z chatu (13:47): **mezera** – „co je nového“, „ukaž ranní přehled“, „zprávy“ šly k modelu bez živých dat (bez modelu „potřebuji model“).
Teď dovednost jádra „přehled zpráv“ (akce ShowNews): dnešní hotový přehled, jinak sestavení stejným kódem jako ráno (RSS bez modelu).
Plánování přehledu (14:17): **nález** – pojistná úloha `NewsJob`, která doběhla v 05:20–05:30, se po úspěchu přeplánovala na dnešek se zpožděním 0
(`nextDay` před 05:30 = dnes) → běžela dokola do 05:30 (buzení, baterie). Opraveno `NewsAlarms.dayAfterSuccess` (den po aktuálním okně).
Navazování po výpočtu (16:17, K4): **mezera** – krátké „a 20 %?“, „a z 3000?“, „a na 20 let?“, „a při 4 %?“, „a krát 9?“, „a do Silvestra?“, „a 200?“, „a 3 kg?“
po výpočtu nefungovaly (jen „a zítra?“ u jmenin). Teď dovednost jádra „navazující výpočet“: 9 z 10 sondy. „a v dolarech?“ po kurzu eura (změna měny) hotovo v 17:17 – sonda 10/10;
řetěz „a 20 %?“ → „a 25 %?“ funguje od 16:47 (přepočítaná otázka z posledního rozhodnutí jádra).

### Uzávěrka dne 30. 11. 2026 (20:02)
Testy na konci dne: Kotlin **570 → 589** (0 selhání), UI 6/6. CI #367–#396: 27 zelených, 2 zrušené (předběhl je novější push – mezi nimi #394
s mým chybným commitem 7bf57ed, opraveným hned v ade559e; postup zpřísněn: commit jen po kontrole 0 selhání ve všech výsledcích). 29 commitů.

| Oblast | Skutečný nález / změna | Test |
|---|---|---|
| K3 | **router je poslední dovednost jádra**; i dočasný chat jen přes jádro → v Ops nerozhoduje nic mimo jádro | MindTest.routerIsTheLastSkill, OpsFlowsTest |
| K4 | **navazování po výpočtu** („a 20 %?“, „a na 20 let?“, „a 200?“, „a krát 9?“, „a 3 kg?“, „a v dolarech?“) – dřív jen jmeniny; řetěz přes poslední rozhodnutí | MindTest.followUpCalculation*, OpsRunScopeTest |
| K5 | rozhodovací tabulka 34 vstupů; **hláška „kurz neznám“ měla 5 znění** → jedno (`CnbRates.unknown`); fuzz i s routerem a navazováním | DecisionTableTest, MindFuzzTest |
| K6 | výpočet + kurz („25 eur plus 10 eur v korunách“), výsledek + kurz („a v eurech?“ po výpočtu), paměť + výpočet („kolik mi bude v roce 2040?“), **přehled zpráv z chatu** („co je nového“ šlo k modelu bez živých dat) | MindTest, OpsRunScopeTest.newsFromChat |
| Sonda laik (50) | 38 přesně, 0 chybně; „20 dolarů je kolik korun“, čísla slovy, „3000 kWh po 6 Kč“, „pusť nějakou hudbu“ | MindTest |
| Sonda router (40) | **„najdi mi v dokumentech…“, „kde mám tu fakturu…“ šly do rozhovoru; „zpracuj výpis z banky“ do webové rešerše** | MindTest.routerMyDocumentsPhrasings |
| Ranní přehled | **zprávy s datem „… CET“ / jen datem tiše vypadávaly**; odkazy nesly fbclid/gclid; **výtah bral „Foto: ČTK“, „Čtěte také“, trhal datum**; **pojistná úloha v 05:20–05:30 běžela dokola** | NewsDateCzechTest, NewsJobTest |
| Soudržnost | P3 (NFC jen Hardware), P7 (Nastavení z menu), P1/P2 vědomě ponecháno; zápis do deníku 8 kopií → 1; jádro rozděleno po hlavních cestách | cohesion.cjs |

Soudržnost ráno × večer (`cohesion.cjs`): akce z víc míst 4 → **2** (zbylé dvě zdůvodněné), přepínač Bez sítě 1 → 1, ruční kopie normalizace 0 → 0,
rozhodovací místa mimo jádro 2 → **0**, volání jádra 2 → 2, zápisy do deníku (nová západka) 8 → **1**, nástroje 18 → 18 (žádný nový).

Poslední APK dne: `VEGA-e1a7b67.apk` (release arm64-v8a, podpis CN=AVIOR CI), 39 999 770 B,
SHA-256 `5120644ea68d8a1dd57b22b1105d0b725f824006c886ceaa2a3a756b66f251ef` (CI #396, shodné se SHA256SUMS.txt v artefaktu).

Telefon: **NEOVĚŘENO** – nic z dneška neprošlo telefonem. Scénáře připravené v PHONE-CHECKLIST řádky 50–58; navíc navazování „a 20 %?“ → „a 25 %?“,
„ukaž ranní přehled“ se sítí a ranní přehled zítra v 05:30 (pojistná úloha nesmí běžet dokola).

Návrhy (soudržnost) místo funkcí: (1) kandidát z ranního přehledu – položka s relativním odkazem vypadne, opravit jen u skutečného zdroje;
(2) zbylé Pass ze sondy (čas v jiném městě, °C → °F, galon) jen pokud se ukážou v hlavní cestě; (3) K6 – výpis + výpočet hotovo v noci (procento z příjmů, průměr na den, přepočet na rok); další kombinace podle sond.

### Uzávěrka noci 30. 11./1. 12. 2026 (03:47)
15 kol (20:17–03:17), 15 commitů. Testy: Kotlin **589 → 601** (0 selhání), UI 6/6. CI #397–#412: 15 zelených, 1 zrušené
(#406 – v CI se stáhlo poškozené Android SDK „not a ZIP archive“, ne kód; opakování předběhl další push, #407 na dalším commitu zelené).
Kognitivní jádro: noc patřila K4–K6 nad výpisem – **sondy laických otázek našly 9 tichých chybných odpovědí**, všechny opraveny jednou cestou výpisu.

| Kolo | Krok | Skutečný nález / změna | Test |
|---|---|---|---|
| 20:17 | K6 | **„kolik procent z příjmů jsem utratil za jídlo“ vracelo příjmy**, průměr na den a rok jen součet | MindTest (výpis s výpočtem) |
| 20:47 | K6 | „kolik mi zbylo po zaplacení jídla“ = příjmy − jídlo; „kolik by to bylo za rok?“ navazuje | MindTest |
| 21:17 | soudržnost | čtení částky v dovednostech jádra 8 kopií → 1 (nová západka) | cohesion.cjs |
| 21:47 | K6 | **„kolik jsem utratil mimo jídlo / kromě Netflixu / bez nájmu“ vracelo právě tu vyloučenou část** (opačný význam); „nájmu“ chybělo v kategoriích | MerchantQueryTest.exclusionMeansEverythingElse |
| 22:17 | K6 | **„v říjnu a v listopadu“, „o kolik víc v listopadu než v říjnu“ vracely jen první měsíc** | MerchantQueryTest.twoMonthsAnswerBothAndCompare |
| 22:47 | K6 | **„o víkendu / ve všední dny“ se ignorovalo** (celé období) | MerchantQueryTest.weekendAndWeekdays |
| 23:17 | soudržnost | kopie čtení částky obešla západku (hlídala jen jádro) → západka na celé vegacore, 3 → 1 (CzNum.kc/boldKc); **SpendPerfTest chytil zpomalení z 22:47** (kopie tabulky míjela cache) – opraveno | cohesion.cjs, SpendPerfTest |
| 23:47 | K4 | **„a o víkendu?“, „a mimo jídlo?“, „a minulý měsíc?“ → nic; „a v listopadu?“ po „kromě Netflixu“ zapomnělo vyloučení** – navazování převezme filtry, které nová otázka nemění | MerchantQueryTest.followUpKeepsEarlierFilters |
| 00:17 | K4 | **„kolik je to procent z příjmů?“ po „o víkendu“ počítalo z celého výpisu** | MindTest.percentFollowUpKeepsPreviousQuestion |
| 00:47 | K5 | **„kolik mi zbylo po zaplacení nájmu“ bez nájmu ve výpisu odpovědělo saldem „Ušetřil jsi…“** – teď řekne, že platbu nenašla | MindTest.remainderWithoutSuchPaymentSaysSo |
| 01:17 | K6 | **dva měsíce: procento / rok jen z prvního; průměr na den dělil dny celého výpisu i u jednoho měsíce** (listopad /35 místo /5) – Statement.monthsIn | MindTest.statementCalcUsesTheSamePeriodAsTheQuestion |
| 01:47 | soudržnost | sloupec Částka/Popis výpisu 14 ručních kopií ve 4 souborech (i Ops) → 2 (Statement.amountCol/descCol, nová západka) | cohesion.cjs |
| 02:17 | K5 | „proč?“ u výpisu řekne, jak otázku pochopila, slovy uživatele („o víkendu“, „v říjnu“, navazuje…) | MindTest.statementWhyNamesTheFiltersItUsed |
| 02:47 | K5 | totéž u výpisu s výpočtem a výpisu v měně – jedno místo (understoodNote) | MindTest.combinedStatementSkillsNameFiltersToo |
| 03:17 | K4/K5 | měna („v eurech“) nebyla vyloučena z předmětu útraty – vypisovala se jako filtr a mohla se přenést do navazující otázky | MerchantQueryTest.currencyIsNotASubject |

Kroky jádra: K1–K5 ✔ (K5 nově i pro filtry výpisu), K6 pokračuje – výpis × výpočet × kurz × navazování teď drží stejné období a filtry
(měsíc, dva měsíce, víkend, vyloučení, předmět) napříč dovednostmi „výpis“, „výpis s výpočtem“, „výpis v měně“.

Soudržnost večer 30. 11. × ráno 1. 12. (`cohesion.cjs`): akce z víc míst 2 → 2, přepínač Bez sítě 1 → 1, ruční kopie normalizace 0 → 0,
rozhodovací místa mimo jádro 0 → 0, volání jádra 2 → 2, zápisy do deníku 1 → 1, čtení částky (nová západka, teď celé vegacore) 8 → **1**,
rozpoznání sloupců výpisu (nová západka) 14 → **2**, nástroje 18 → 18 (žádný nový, žádná nová dovednost – vše rozšířením existujících).

Poslední APK noci: `VEGA-b219460.apk` (release arm64-v8a, podpis CN=AVIOR CI), 39 999 774 B,
SHA-256 `84d7c6859598d863d6f4759b3e63c30e7fb8a146096164285317fb6e3bcd6c1d` (CI #412, shodné se SHA256SUMS.txt v artefaktu).

Telefon: **NEOVĚŘENO** – nic z noci neprošlo telefonem. Ověřit s vlastním výpisem: „kolik jsem utratil mimo jídlo“, „o kolik víc v listopadu než v říjnu“,
„kolik jsem utratil o víkendu“ → „a v eurech?“ → „kolik je to procent z příjmů?“, „a minulý měsíc?“, „kolik mi zbylo po zaplacení nájmu“, „proč?“ po každé z nich.

Návrhy (soudržnost) na den: (1) „kolik mi zbylo po zaplacení ponožek“ (neznámá věc) stále propadne do salda – stejná oprava jako u nájmu, až po sondě;
(2) procento z příjmů u jednoho měsíce dělí příjmy celého výpisu – rozhodnout, zda brát příjmy téhož měsíce (sjednotit přes Statement.monthsIn);
(3) „minulý / tento měsíc“ zatím Statement.monthsIn nezná (průměr na den pak bere celý výpis).

## Den 1. 12. 2026 (úterý) – oblasti: dopoledne výpisy z banky, CSV, PDF/OCR, přílohy, export (fuzz + nové tvary bank); odpoledne UI – audit 360 px, robust, xss, toky (Upravit/Znovu/Kopírovat/hledání)
Start 05:58: větev čistá na d04a774, CI #413 zelené. Testy 601/0, UI 6/6. Telefon NEOVĚŘENO.
Výchozí měřítka dne (`cohesion.cjs`): 2 akcí z víc míst (pick: úvod + „+“; findDocs: úvod + „+“), přepínač Bez sítě 1×, ruční kopie normalizace 0, rozhodovací místa v Ops 0 (cíl 2), volání jádra 2 (cíl 2), zápisy do deníku 1, čtení částky v jádře 1, rozpoznání sloupců výpisu 2, nástroje 18.
První kolo = soudržnost: výběr měsíce z otázky je ve výpisu dvakrát (spendQuery × Statement.monthsIn, druhá kopie nezná „minulý / tento měsíc“ – návrh (3) z noci).
