// Hymn of the day parity (see docs/DECISIONS.md): the PWA's hymnOfDay must pick what the
// Android app's DailyHymn picks (same fixture: test-data/daily-hymn.tsv),
// and a full cycle must visit every entry for any corpus size.
// Usage: node tool/web_daily_test.mjs   (exit 0 = pass)
import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { hymnOfDay, dailyStep } = require('../web-pwa/app.js');

const corpus = (size) => Array.from({ length: size }, (_, i) => ({ bookId: 'book', number: i + 1 }));
const failures = [];

const rows = readFileSync(new URL('../test-data/daily-hymn.tsv', import.meta.url), 'utf8')
  .split('\n').filter((l) => l.trim() && !l.startsWith('#') && !l.startsWith('size\t'));
for (const row of rows) {
  const [size, day, step, number] = row.split('\t').map((c) => Number(c.trim()));
  if (dailyStep(size) !== step) failures.push(`step for ${size}: got ${dailyStep(size)}, want ${step}`);
  const got = hymnOfDay(corpus(size), day);
  if (!got || got.number !== number) failures.push(`size ${size} day ${day}: got ${got && got.number}, want ${number}`);
}
if (!rows.length) failures.push('fixture has no rows');

for (const size of [1, 2, 264, 528, 754, 755, 756, 760, 800, 1000]) {
  const entries = corpus(size);
  const seen = new Set();
  for (let d = 0; d < size; d += 1) seen.add(hymnOfDay(entries, 20000 + d).number);
  if (seen.size !== size) failures.push(`size ${size}: a cycle visits ${seen.size} entries`);
}
if (hymnOfDay([], 20000) !== null) failures.push('empty corpus must have no pick');

for (const f of failures) console.log(`FAIL ${f}`);
console.log(`web daily hymn: ${rows.length} fixture rows, ${failures.length ? `${failures.length} failure(s)` : 'PASS'}`);
process.exit(failures.length ? 1 : 0);
