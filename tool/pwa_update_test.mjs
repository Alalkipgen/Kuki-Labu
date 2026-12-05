// Static contract gate for the staged PWA update flow. A browser test still
// belongs in a real-browser CI job; these checks prevent the dangerous
// regression where skipWaiting becomes unconditional again.
import { readFileSync } from 'node:fs';

const sw = readFileSync(new URL('../web-pwa/sw.js', import.meta.url), 'utf8');
const app = readFileSync(new URL('../web-pwa/app.js', import.meta.url), 'utf8');
const html = readFileSync(new URL('../web-pwa/index.html', import.meta.url), 'utf8');

const checks = [
  ['service worker does not take over unconditionally', !/\.then\(\(\)\s*=>\s*self\.skipWaiting\(\)\)/.test(sw)],
  ['service worker accepts explicit activation message', /type === ['"]SKIP_WAITING['"]/.test(sw)],
  ['page detects a waiting worker', /registration\.waiting/.test(app)],
  ['page offers a user reload action', /update-reload/.test(app) && /update-reload/.test(html)],
  ['page reloads only after controller change', /reloadWhenControlled/.test(app) && /controllerchange/.test(app)],
];

let passed = 0;
for (const [name, ok] of checks) {
  if (ok) passed += 1;
  else console.error(`FAIL: ${name}`);
}
console.log(`pwa update contract: ${passed}/${checks.length} checks pass`);
process.exit(passed === checks.length ? 0 : 1);
