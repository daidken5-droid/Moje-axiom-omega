// Neděle 29. 11. (dokumentace vs. skutečnost): každá cesta „Nastavení → A → B“ v hláškách Kotlinu musí v UI opravdu existovat
// (každý díl je popisek v app.js). Komentáře v kódu a „Nastavení telefonu“ (systém Androidu) se nekontrolují.
const fs = require('node:fs'), path = require('node:path'), assert = require('node:assert/strict');
const root = path.join(__dirname, '../..');
const ui = fs.readFileSync(path.join(root, 'vega/src/main/assets/ui/app.js'), 'utf8').toLowerCase();
// 29. 11. noc: první díl „Nastavení › X“ musí být přímo v okně Nastavení (dřív stačil popisek kdekoli v UI – „Nastavení → Veřejný web“ prošlo, i když přepínač je jen v „VEGA ▾“)
const fnBody = name => { const i = ui.indexOf(`function ${name}(`); return i < 0 ? '' : ui.slice(i, ui.indexOf('\nfunction ', i + 10)); };
const settingsUi = (fnBody('settingssheet') + fnBody('newssettingshtml')).replace(/<p class="note[^"]*">[\s\S]*?<\/p>/g, ''); // poznámky („přepneš nahoře…“) nejsou ovládací prvek
const walk = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(d, e.name)) : e.name.endsWith('.kt') ? [path.join(d, e.name)] : []);
const files = (process.env.PATHS_EXTRA ? [process.env.PATHS_EXTRA] : []).concat(walk(path.join(root, 'vega/src/main')), walk(path.join(root, 'vegacore/src/main')));
const bad = [], seen = [];
for (const f of files) {
  const src = fs.readFileSync(f, 'utf8').split('\n').filter(l => !/^\s*(\/\/|\*|\/\*\*)/.test(l)).join('\n');
  for (const m of src.matchAll(/\(?Nastavení\s*[→›]\s*([^)"\n]+)/g)) {
    const segs = m[1].split(/\s*[→›]\s*/).map(s => s.split(/\s+a\s+„|\s+\(|[.;]/)[0].replace(/[„“"]/g, '').trim()).filter(Boolean);
    seen.push(segs.join(' › '));
    for (const s of segs) if (!ui.includes(s.toLowerCase())) bad.push(`${path.basename(f)}: „Nastavení › ${segs.join(' › ')}“ – v UI chybí „${s}“`);
    if (segs[0] && !settingsUi.includes(segs[0].toLowerCase())) bad.push(`${path.basename(f)}: „Nastavení › ${segs.join(' › ')}“ – v okně Nastavení není „${segs[0]}“`);
  }
}
// neděle 29. 11.: i cesty přes menu („menu ☰ vlevo nahoře → „＋ Nová konverzace““, „⋯ → Smazat“) – cíl musí být popisek v UI
const menu = [];
for (const f of files) {
  const src = fs.readFileSync(f, 'utf8').split('\n').filter(l => !/^\s*(\/\/|\*|\/\*\*)/.test(l)).join('\n');
  for (const m of src.matchAll(/(?:menu ☰|názvu klepni na ⋯)[^→"\n]{0,40}→\s*„?([^“".)\n–→\\]+)/g)) { // jen menu VEGA (ne návody k cizím aplikacím, např. bance)
    const target = m[1].replace(/[„“]/g, '').trim().split(/\s+a\s+/)[0]; menu.push(target);
    if (target && !ui.includes(target.toLowerCase())) bad.push(`${path.basename(f)}: „…→ ${target}“ – v UI chybí`);
  }
}
assert.ok(menu.length >= 3, `našel jsem jen ${menu.length} cest přes menu`);
assert.ok(seen.length >= 8, `našel jsem jen ${seen.length} cest – změnil se tvar hlášek?`);
assert.deepEqual(bad, [], bad.join('\n'));
console.log(`${seen.length} cest „Nastavení › …“ a ${menu.length} cest přes menu (☰, ⋯) z hlášek existuje v UI.`);
