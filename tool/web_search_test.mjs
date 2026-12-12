// The web golden-search gate (docs/PLAN.md §3, search parity):
// runs the PWA's own search code (web-pwa/app.js exports its pure
// logic under Node) against the same golden set the Android
// GoldenSearchTest gates on, with the same bar — the actual top-3
// must equal the expected top-3 for at least 90% of rows — so web
// web ranking cannot drift from the app's silently. Run by CI's
// web-search job; locally: node tool/web_search_test.mjs PACK.json
import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { buildIndex, searchEntries } = require('../web-pwa/app.js');

const packPath = process.argv[2] || new URL('../app/build/generated/hymnpack/debug/hymns-pack.json', import.meta.url);
const pack = JSON.parse(readFileSync(packPath, 'utf8'));
const index = buildIndex(pack);

const lines = readFileSync(new URL('../test-data/golden-search.tsv', import.meta.url), 'utf8').split('\n');
let total = 0;
let passed = 0;
for (const line of lines) {
  if (!line.trim() || line.startsWith('#') || line.startsWith('query\t')) continue;
  const cols = line.split('\t');
  const query = cols[0];
  const expected = (cols[1] || '').split(',').map((s) => s.trim()).filter(Boolean);
  const { jumpEntry, hits } = searchEntries(index, query);
  const ordered = [...(jumpEntry ? [jumpEntry] : []), ...hits.map((h) => h.entry)];
  const got = ordered.slice(0, 3).map((e) => e.key);
  total += 1;
  if (JSON.stringify(got) === JSON.stringify(expected)) {
    passed += 1;
  } else {
    console.log(`FAIL "${query}": expected [${expected.join(', ')}] got [${got.join(', ')}]`);
  }
}
console.log(`web golden search: ${passed}/${total} rows pass (gate: >= 90%)`);
process.exit(total > 0 && passed * 10 >= total * 9 ? 0 : 1);
