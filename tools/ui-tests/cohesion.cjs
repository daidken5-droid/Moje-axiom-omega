// Soudržnost před funkcemi (29. 11., pokyn uživatele) – ZÁPADKA: překryvy vstupů v UI a ruční kopie logiky nesmí růst.
// Snížení = přepiš číslo níž (jen dolů). Zvýšení jen s odůvodněním v docs/vega/PLAN-DEN.md. Pravidla: docs/vega/SOUDRZNOST.md.
const fs = require('node:fs'), path = require('node:path'), assert = require('node:assert/strict');
const root = path.join(__dirname, '../..');
const ui = fs.readFileSync(path.join(root, 'vega/src/main/assets/ui/app.js'), 'utf8');
const html = fs.readFileSync(path.join(root, 'vega/src/main/assets/ui/index.html'), 'utf8');
const body = n => { const i = ui.indexOf('function ' + n + '('); assert.ok(i >= 0, 'chybí ' + n); const j = ui.indexOf('\nfunction ', i + 10); return ui.slice(i, j < 0 ? undefined : j); };
const acts = s => new Set([...s.matchAll(/data-act="([a-zA-Z]+)"/g)].map(m => m[1]).filter(a => !['close', 'say', 'star', 'useTool', 'libTab'].includes(a)));
// povrchy, ze kterých laik spouští akce (Nastavení a Hardware celé, včetně „Pro pokročilé“)
const surfaces = { 'úvod': acts(body('emptyState')), '„+“': acts(body('plusSheet')), 'menu': acts(body('drawer')), 'Nastavení': acts(body('settingsSheet')),
  'Hardware': acts(body('hardwareSheet')), 'Kdo odpovídá': acts(body('modelSheet')), 'lišta': acts(html.split('<main')[0]) };
// „Bez sítě“ je přepínač (data-set), ne data-act – počítá se zvlášť
const airgapSwitches = (ui.match(/data-set="airgap"/g) || []).length;
const where = {}; for (const [s, set] of Object.entries(surfaces)) for (const a of set) (where[a] = where[a] || []).push(s);
const dup = Object.entries(where).filter(([, s]) => s.length > 1);
const walk = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(d, e.name)) : e.name.endsWith('.kt') ? [path.join(d, e.name)] : []);
const kt = [...walk(path.join(root, 'vega/src/main')), ...walk(path.join(root, 'vegacore/src/main'))].map(f => fs.readFileSync(f, 'utf8')).join('\n');
const foldCopies = (kt.match(/Text\.fold\([^)]*\)\)?\.lowercase\(\)\.trim\(\)/g) || []).length;

// kognitivní jádro (29. 11., druhý pokyn): řádky v Ops.kt, kde o zprávě rozhoduje jednotlivý reflex mimo jádro – cíl 2
const ops = fs.readFileSync(path.join(root, 'vega/src/main/java/cz/axiom/vega/Ops.kt'), 'utf8').split('\n').filter(l => !/^\s*(\/\/|\*)/.test(l) && !/private fun /.test(l));
// řádky, které jen předávají schopnost jádru (recall = { … memory.recall … }), nejsou rozhodnutí mimo jádro
const decisionPoints = ops.filter(l => !/recall = \{/.test(l)).filter(l => /offline\(text\)|SmallTalk\.(answer|phoneAction|isForgetAll)|TD\.(summarize|request|followUp|isPastedText)|QuickDays\.followUp|Router\.route\(|memory\.recall\(|Statement\.spendQuery|currencyOnline\(text\)|Econ\.(isTariffQuestion|parseTariff|simpleProduct|isUnitQuestion|isUnitCorrection|isTableRequest|isInsisting)\(|vylepsi se\||\)rozšířen"|word\\\\p\{L\}\*\||\(csv\|excel\|export\|tabulk\)|decide\(chatId|exportFollowUp\(/.test(l)).length;
// K4: kolikrát Ops volá jádro – každé volání s jiným (useknutým) kontextem obratu je místo, kde se jádro rozhoduje naslepo; cíl 2 (před routerem + bez modelu)
const coreCalls = ops.filter(l => /Mind\.decide\(/.test(l)).length;
// 30. 11.: zápis rozhodnutí jádra do deníku z jednoho místa (deník + „proč?“) – ruční kopie v Ops nesmí růst
const journalCopies = ops.filter(l => /selftune\.routed\("jádro/.test(l)).length;
// 30. 11. noc: čtení částky „1 250,00 Kč“ (pevné / úzké mezery) v dovednostech jádra jen přes společnou funkci (MindMoney.kc)
const mindSrc = fs.readdirSync(path.join(root, 'vegacore/src/main/kotlin/cz/axiom/vega/mind')).map(f => fs.readFileSync(path.join(root, 'vegacore/src/main/kotlin/cz/axiom/vega/mind', f), 'utf8')).join('\n');
// 30. 11. noc (kolo soudržnosti): hlídá celé vegacore, ne jen dovednosti jádra – kopie se objevila v Statement.kt (dva měsíce v otázce)
const ktWalk = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? ktWalk(path.join(d, e.name)) : e.name.endsWith('.kt') ? [fs.readFileSync(path.join(d, e.name), 'utf8')] : []);
const coreSrc = ktWalk(path.join(root, 'vegacore/src/main/kotlin')).join('\n');
const amountCopies = (coreSrc.match(/u00A0.{0,4}u202F/g) || []).length;
// 1. 12. noc (kolo soudržnosti): sloupec „Částka“ / „Popis“ výpisu se pozná jen v Statement.amountCol / descCol (dřív 14 ručních kopií ve 4 souborech, každá s jinou zálohou)
const columnCopies = (kt.match(/startsWith\("(castk|popis)"\)/g) || []).length;
// 1. 12. dopoledne (kolo soudržnosti): pohyby výpisu (datum, částka, popis) se čtou z tabulky jen ve Statement.moves (dřív 6 ručních kopií: kategorie, pravidelné, příjmy, útraty, celkem, MindMoney)
const moveCopies = (kt.match(/getOrNull\((ai|amtI|amountCol)\)\?\.let \{ *(?:\w+ ->)? *(?:cz\.axiom\.vega\.core\.)?CzNum\.parse/g) || []).length;
// 1. 12. odpoledne (kolo soudržnosti): normalizace textu v UI jen ve fold() (dřív normQ návrhů + hledání chatů zvlášť, bez diakritiky / s ní) – zbývá fold a přípona souboru
const uiFoldCopies = (fs.readFileSync(path.join(root, 'vega/src/main/assets/ui/app.js'), 'utf8').match(/toLowerCase\(\)/g) || []).length;
// zpomalit nástroje: nový ToolDef jen s odůvodněním v PLAN-DEN.md
const tools = (fs.readFileSync(path.join(root, 'vegacore/src/main/kotlin/cz/axiom/vega/core/Tools.kt'), 'utf8').match(/ToolDef\("/g) || []).length;
const BUDGET = { duplicateActions: 2, airgapSwitches: 1, foldCopies: 0, decisionPoints: 0, coreCalls: 2, journalCopies: 1, amountCopies: 1, columnCopies: 2, moveCopies: 1, uiFoldCopies: 2, tools: 18 }; // 29. 11. – jen dolů
console.log(`Soudržnost: ${dup.length} akcí z víc míst (${dup.map(([a, s]) => `${a}: ${s.join(' + ')}`).join('; ')}), přepínač Bez sítě ${airgapSwitches}×, ruční kopie normalizace ${foldCopies}, rozhodovací místa v Ops ${decisionPoints} (cíl 2), volání jádra ${coreCalls} (cíl 2), zápisy do deníku ${journalCopies}, čtení částky v jádře ${amountCopies}, rozpoznání sloupců výpisu ${columnCopies}, čtení pohybů výpisu ${moveCopies}, normalizace v UI ${uiFoldCopies}, nástroje ${tools}.`);
assert.ok(dup.length <= BUDGET.duplicateActions, `přibyl překryv vstupů (${dup.length} > ${BUDGET.duplicateActions}) – viz SOUDRZNOST.md`);
assert.ok(airgapSwitches <= BUDGET.airgapSwitches, `přibyl další přepínač Bez sítě (${airgapSwitches})`);
assert.ok(foldCopies <= BUDGET.foldCopies, `přibyla ruční kopie normalizace textu (${foldCopies} > ${BUDGET.foldCopies}) – použij společnou funkci`);
assert.ok(decisionPoints <= BUDGET.decisionPoints, `přibylo rozhodovací místo v Ops mimo jádro (${decisionPoints} > ${BUDGET.decisionPoints}) – patří do jádra (SOUDRZNOST.md K3)`);
assert.ok(coreCalls <= BUDGET.coreCalls, `přibylo volání jádra v Ops (${coreCalls} > ${BUDGET.coreCalls}) – rozšiř kontext obratu jednoho volání (SOUDRZNOST.md K4)`);
assert.ok(journalCopies <= BUDGET.journalCopies, `přibyla ruční kopie zápisu rozhodnutí do deníku (${journalCopies} > ${BUDGET.journalCopies}) – použij Ops.coreDone`);
assert.ok(amountCopies <= BUDGET.amountCopies, `přibyla ruční kopie čtení částky v jádře (${amountCopies} > ${BUDGET.amountCopies}) – použij společnou funkci CzNum.kc / CzNum.boldKc`);
assert.ok(columnCopies <= BUDGET.columnCopies, `přibyla ruční kopie rozpoznání sloupce výpisu (${columnCopies} > ${BUDGET.columnCopies}) – použij Statement.amountCol / descCol`);
assert.ok(moveCopies <= BUDGET.moveCopies, `přibyla ruční kopie čtení pohybů výpisu (${moveCopies} > ${BUDGET.moveCopies}) – použij Statement.moves`);
assert.ok(uiFoldCopies <= BUDGET.uiFoldCopies, `přibyla ruční normalizace textu v UI (${uiFoldCopies} > ${BUDGET.uiFoldCopies}) – použij fold()`);
assert.ok(tools <= BUDGET.tools, `přibyl nástroj (${tools} > ${BUDGET.tools}) – nové nástroje zpomalit, odůvodni v PLAN-DEN.md`);
