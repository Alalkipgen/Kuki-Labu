/* Kuki-Labu web version (Phase 7 `web-pwa`, docs/PLAN.md §10).
   Zero-build vanilla JS. It loads the same hymns-pack.json the Android
   app ships, mirrors the Android domain rules (normalization, ranking
   tiers, number-jump — app/src/main/java/com/kukilabu/domain/), and
   stores favourites/history/settings in localStorage, entry-keyed by
   (bookId, number) like the app (D-19). */
'use strict';

/* ---------- Pure logic (mirrors the Android domain layer) ---------- */

// docs/PLAN.md §4.6, domain/Normalize.kt: lowercase, apply the variant
// map (longest keys first), keep letters/digits/apostrophes/spaces.
function normalizeText(raw, variants) {
  let s = String(raw || '').toLowerCase();
  const keys = Object.keys(variants || {}).sort((a, b) => b.length - a.length);
  for (const from of keys) s = s.split(from).join(variants[from]);
  s = s.replace(/[^\p{L}\p{N}'\s]/gu, ' ');
  return s.replace(/\s+/g, ' ').trim();
}

// domain/NumberJump.kt: "145", "HB 145", "Houbungla 145".
const JUMP_PATTERN = /^\s*(?:([A-Za-z]{1,12})\s+)?(\d{1,4})\s*$/;
function parseNumberJump(raw) {
  const m = JUMP_PATTERN.exec(String(raw || ''));
  if (!m) return null;
  const number = parseInt(m[2], 10);
  if (!number || number <= 0) return null;
  return { bookCode: m[1] ? m[1].toLowerCase() : null, number };
}

// Build the entry index from a parsed hymns-pack.json. One entry is one
// (book, number) pointing at a text; withdrawn texts are left out of
// library and search, as in the app.
function buildIndex(pack) {
  const variants = pack.normalization || {};
  const songs = new Map((pack.songs || []).map(s => [s.id, s]));
  const entries = [];
  const byKey = new Map();
  for (const book of pack.books || []) {
    const list = [...(book.entries || [])].sort((a, b) => a.number - b.number);
    for (const e of list) {
      const song = songs.get(e.songId);
      if (!song || song.status === 'withdrawn') continue;
      const bodyLines = [song.title || '', song.firstLine || ''];
      for (const verse of song.verses || []) bodyLines.push(...verse);
      if (song.chorus) bodyLines.push(...song.chorus);
      const writerNames = [];
      for (const person of [song.work && song.work.writer, song.work && song.work.composer]) {
        if (!person) continue;
        if (person.name) writerNames.push(person.name);
        for (const aka of person.alsoKnownAs || []) writerNames.push(aka);
      }
      const entry = {
        bookId: book.id, bookTitle: book.title, number: e.number, song,
        title: song.title || '', firstLine: song.firstLine || '',
        key: book.id + '/' + e.number,
        normTitle: normalizeText(song.title, variants),
        normFirstLine: normalizeText(song.firstLine, variants),
        normWriter: normalizeText(writerNames.join(' '), variants),
        normLines: bodyLines.map(l => normalizeText(l, variants)),
        rawLines: bodyLines,
      };
      entry.normBody = entry.normLines.join('\n');
      entries.push(entry);
      byKey.set(entry.key, entry);
    }
  }
  return { pack, variants, entries, byKey, books: pack.books || [] };
}

// domain/SearchRank.kt: the first body line containing a query token.
function matchedLine(entry, normQuery) {
  const tokens = normQuery.split(' ').filter(t => t.length >= 3);
  if (!tokens.length) return null;
  for (let i = 0; i < entry.normLines.length; i++) {
    if (tokens.some(t => entry.normLines[i].includes(t))) return entry.rawLines[i];
  }
  return null;
}

// Tiers (SearchRank): title 1 > first line 2 > lyric line 3 > writer 4.
// Candidate selection is a client-side substring index (docs/PLAN.md
// §10); like the app's trigram floor, queries under 3 normalized
// characters return nothing (number-jump covers the short case).
function searchEntries(index, rawQuery) {
  const q = normalizeText(rawQuery, index.variants);
  const jump = parseNumberJump(rawQuery);
  let jumpEntry = null;
  if (jump) {
    const candidates = index.entries.filter(e => e.number === jump.number);
    jumpEntry = candidates.find(e =>
      !jump.bookCode ||
      e.bookId.toLowerCase().startsWith(jump.bookCode) ||
      e.bookTitle.toLowerCase().startsWith(jump.bookCode)) || candidates[0] || null;
  }
  if (q.length < 3) return { jumpEntry, hits: [] };
  let pool = index.entries.filter(e => e.normBody.includes(q));
  if (!pool.length && q.includes(' ')) {
    const tokens = q.split(' ').filter(t => t.length >= 3);
    if (tokens.length) pool = index.entries.filter(e => tokens.every(t => e.normBody.includes(t)));
  }
  const hits = pool.map(e => {
    const line = matchedLine(e, q);
    let tier = 3;
    if (e.normTitle.includes(q)) tier = 1;
    else if (e.normFirstLine.includes(q)) tier = 2;
    else if (e.normWriter.includes(q) && !line) tier = 4;
    return { entry: e, tier, snippet: line };
  });
  hits.sort((a, b) => a.tier - b.tier ||
    a.entry.bookId.localeCompare(b.entry.bookId) || a.entry.number - b.entry.number);
  return { jumpEntry, hits: hits.filter(h => !jumpEntry || h.entry.key !== jumpEntry.key) };
}

/* ---------- Persistent state (localStorage) ---------- */

const LS = { fav: 'kukilabu.favourites.v1', hist: 'kukilabu.history.v1', set: 'kukilabu.settings.v1' };
function lsGet(name, fallback) {
  try { const v = localStorage.getItem(name); return v ? JSON.parse(v) : fallback; }
  catch (e) { return fallback; }
}
function lsSet(name, value) {
  try { localStorage.setItem(name, JSON.stringify(value)); } catch (e) { /* private mode */ }
}
const READER_SIZES = [16, 19, 22, 26, 30, 34]; // docs/DESIGN.md reader scale
const settings = Object.assign({ theme: 'system', sizeIdx: 2 }, lsGet(LS.set, {}));
let favourites = lsGet(LS.fav, []);   // ["bookId/number", ...]
let history = lsGet(LS.hist, []);     // same keys, most recent first

function saveSettings() { lsSet(LS.set, settings); }
function isFav(key) { return favourites.includes(key); }
function toggleFav(key) {
  favourites = isFav(key) ? favourites.filter(k => k !== key) : [...favourites, key];
  lsSet(LS.fav, favourites);
}
function recordHistory(key) {
  history = [key, ...history.filter(k => k !== key)].slice(0, 100);
  lsSet(LS.hist, history);
}

/* ---------- App state ---------- */

let INDEX = null;
let currentBookId = null;
let sortMode = 'number';
let favSegment = 'favourites';
let readerKey = null;

const $ = id => document.getElementById(id);
function el(tag, cls, text) {
  const n = document.createElement(tag);
  if (cls) n.className = cls;
  if (text != null) n.textContent = text;
  return n;
}

/* ---------- Theme & text size ---------- */

function applyTheme() {
  let theme = settings.theme;
  if (theme === 'system') {
    theme = window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }
  document.documentElement.dataset.theme = theme;
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.content = theme === 'dark' ? '#000000' : theme === 'sepia' ? '#F4ECD8' : '#315C2B';
}
function applySize() {
  const px = READER_SIZES[settings.sizeIdx];
  document.documentElement.style.setProperty('--reader-size', px + 'px');
  $('setting-size-value').textContent = px + ' pt';
  $('setting-preview').style.fontSize = px + 'px';
}
function stepSize(delta) {
  settings.sizeIdx = Math.min(READER_SIZES.length - 1, Math.max(0, settings.sizeIdx + delta));
  saveSettings(); applySize();
}

/* ---------- Navigation ---------- */

const VIEWS = ['library', 'search', 'favourites', 'settings', 'reader'];
function show(view) {
  for (const v of VIEWS) $('view-' + v).hidden = v !== view;
  document.querySelectorAll('.tab').forEach(t =>
    t.classList.toggle('active', t.dataset.nav === view));
  $('appbar-sub').textContent =
    { library: 'Library', search: 'Search', favourites: 'Favourites',
      settings: 'Settings', reader: 'Reader' }[view];
  window.scrollTo(0, 0);
}

/* ---------- Library ---------- */

function hymnRow(entry, opts) {
  opts = opts || {};
  const li = el('li');
  const btn = el('button', 'hymn-row');
  btn.type = 'button';
  btn.appendChild(el('span', 'hymn-num', String(entry.number)));
  const main = el('span', 'hymn-main');
  main.appendChild(el('span', 'hymn-title',
    (opts.showBook ? entry.bookTitle + ' · ' : '') + entry.title));
  if (opts.snippet) {
    const snip = el('span', 'hymn-snippet');
    snip.appendChild(highlighted(opts.snippet, opts.query || ''));
    main.appendChild(snip);
  } else {
    main.appendChild(el('span', 'hymn-first', entry.firstLine));
  }
  btn.appendChild(main);
  btn.addEventListener('click', () => openReader(entry.key));
  li.appendChild(btn);
  return li;
}

// Wrap the first case-insensitive occurrence of any query token in <mark>.
function highlighted(text, rawQuery) {
  const frag = document.createDocumentFragment();
  const q = normalizeText(rawQuery, INDEX ? INDEX.variants : {});
  const tokens = q.split(' ').filter(t => t.length >= 3);
  const lower = text.toLowerCase();
  let at = -1, len = 0;
  for (const t of tokens) {
    const i = lower.indexOf(t);
    if (i >= 0 && (at < 0 || i < at)) { at = i; len = t.length; }
  }
  if (at < 0) { frag.appendChild(document.createTextNode(text)); return frag; }
  frag.appendChild(document.createTextNode(text.slice(0, at)));
  const mark = el('mark', null, text.slice(at, at + len));
  frag.appendChild(mark);
  frag.appendChild(document.createTextNode(text.slice(at + len)));
  return frag;
}

function renderLibrary() {
  const chips = $('book-chips');
  chips.innerHTML = '';
  for (const book of INDEX.books) {
    const c = el('button', 'chip' + (book.id === currentBookId ? ' active' : ''), book.title);
    c.type = 'button';
    c.addEventListener('click', () => { currentBookId = book.id; renderLibrary(); });
    chips.appendChild(c);
  }
  $('sort-number').classList.toggle('active', sortMode === 'number');
  $('sort-az').classList.toggle('active', sortMode === 'az');
  let list = INDEX.entries.filter(e => e.bookId === currentBookId);
  if (sortMode === 'az') list = [...list].sort((a, b) => a.title.localeCompare(b.title));
  const ul = $('hymn-list');
  ul.innerHTML = '';
  for (const e of list) ul.appendChild(hymnRow(e));
  $('library-empty').hidden = list.length > 0;
}

/* ---------- Search ---------- */

let searchTimer = null;
function renderSearch() {
  const raw = $('search-input').value;
  const { jumpEntry, hits } = searchEntries(INDEX, raw);
  const ul = $('search-results');
  ul.innerHTML = '';
  if (jumpEntry) ul.appendChild(hymnRow(jumpEntry, { showBook: true }));
  for (const h of hits.slice(0, 50)) {
    ul.appendChild(hymnRow(h.entry, { showBook: true, snippet: h.snippet, query: raw }));
  }
  const hasQuery = raw.trim().length > 0;
  $('search-hint').hidden = hasQuery;
  $('search-empty').hidden = !hasQuery || !!jumpEntry || hits.length > 0;
}

/* ---------- Favourites & history ---------- */

function renderFavourites() {
  $('fav-seg-fav').classList.toggle('active', favSegment === 'favourites');
  $('fav-seg-history').classList.toggle('active', favSegment === 'history');
  const showFav = favSegment === 'favourites';
  $('fav-list').hidden = !showFav;
  $('fav-empty').hidden = !showFav;
  $('history-list').hidden = showFav;
  $('history-empty').hidden = showFav;
  $('history-clear').hidden = showFav;
  if (showFav) {
    const keys = [...favourites].sort((a, b) => {
      const ea = INDEX.byKey.get(a), eb = INDEX.byKey.get(b);
      if (!ea || !eb) return 0;
      return ea.bookId.localeCompare(eb.bookId) || ea.number - eb.number;
    });
    const ul = $('fav-list');
    ul.innerHTML = '';
    let shown = 0;
    for (const k of keys) {
      const e = INDEX.byKey.get(k);
      if (e) { ul.appendChild(hymnRow(e, { showBook: true })); shown++; }
    }
    $('fav-empty').hidden = shown > 0;
    $('fav-empty').textContent = favourites.length
      ? 'These favourites are not in the current hymn data.'
      : 'No favourites yet. Open a hymn and tap the star to keep it here.';
  } else {
    const ul = $('history-list');
    ul.innerHTML = '';
    let shown = 0;
    for (const k of history) {
      const e = INDEX.byKey.get(k);
      if (e) { ul.appendChild(hymnRow(e, { showBook: true })); shown++; }
    }
    $('history-empty').hidden = shown > 0;
  }
}

/* ---------- Reader ---------- */

function neighbours(entry) {
  const sibs = INDEX.entries.filter(e => e.bookId === entry.bookId);
  const i = sibs.findIndex(e => e.key === entry.key);
  return { prev: i > 0 ? sibs[i - 1] : null, next: i >= 0 && i < sibs.length - 1 ? sibs[i + 1] : null };
}

function openReader(key) {
  const entry = INDEX.byKey.get(key);
  if (!entry) return;
  readerKey = key;
  recordHistory(key);
  const song = entry.song;
  $('reader-heading').textContent = entry.number + '. ' + entry.title;
  const meta = [];
  if (song.work) {
    if (song.work.tune) meta.push('Tune: ' + song.work.tune);
    if (song.work.meter) meta.push('Meter: ' + song.work.meter);
    if (song.work.scripture) meta.push(song.work.scripture);
    if (song.work.writer && song.work.writer.name) meta.push('Words: ' + song.work.writer.name);
    if (song.work.composer && song.work.composer.name) meta.push('Music: ' + song.work.composer.name);
  }
  $('reader-meta').textContent = meta.join(' · ');
  const body = $('reader-body');
  body.innerHTML = '';
  const chorusBlock = () => {
    const wrap = el('div', 'chorus');
    wrap.appendChild(el('div', 'chorus-label', 'Chorus'));
    for (const line of song.chorus) wrap.appendChild(el('p', null, line));
    return wrap;
  };
  (song.verses || []).forEach((verse, vi) => {
    const v = el('div', 'verse');
    verse.forEach((line, li) => {
      const p = el('p');
      if (li === 0) p.appendChild(el('span', 'verse-num', String(vi + 1)));
      p.appendChild(document.createTextNode(line));
      v.appendChild(p);
    });
    body.appendChild(v);
    if (song.chorus && song.chorusAfterEachVerse) body.appendChild(chorusBlock());
  });
  if (song.chorus && !song.chorusAfterEachVerse) body.appendChild(chorusBlock());
  if (song.solfa) body.appendChild(el('p', 'meta', 'Solfa: ' + song.solfa));
  const { prev, next } = neighbours(entry);
  $('reader-prev').disabled = !prev;
  $('reader-next').disabled = !next;
  $('reader-prev').onclick = prev ? () => openReader(prev.key) : null;
  $('reader-next').onclick = next ? () => openReader(next.key) : null;
  const fav = $('reader-fav');
  fav.textContent = isFav(key) ? '★' : '☆';
  fav.classList.toggle('on', isFav(key));
  show('reader');
}

/* ---------- About ---------- */

function renderAbout() {
  $('about-data-version').textContent = String(INDEX.pack.dataVersion);
  const wrap = $('about-books');
  wrap.innerHTML = '';
  for (const book of INDEX.books) {
    const p = el('p');
    const count = INDEX.entries.filter(e => e.bookId === book.id).length;
    p.appendChild(el('strong', null, book.title));
    p.appendChild(document.createTextNode(
      ' — ' + count + ' hymns · Rights: ' + book.rightsStatus +
      (book.edition ? ' · ' + book.edition : '')));
    wrap.appendChild(p);
  }
}

/* ---------- Boot & events ---------- */

function wireEvents() {
  document.querySelectorAll('.tab').forEach(t =>
    t.addEventListener('click', () => {
      const v = t.dataset.nav;
      if (v === 'favourites') renderFavourites();
      show(v);
    }));
  $('sort-number').addEventListener('click', () => { sortMode = 'number'; renderLibrary(); });
  $('sort-az').addEventListener('click', () => { sortMode = 'az'; renderLibrary(); });
  $('search-input').addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(renderSearch, 120); // DESIGN.md: debounce 120 ms
  });
  $('fav-seg-fav').addEventListener('click', () => { favSegment = 'favourites'; renderFavourites(); });
  $('fav-seg-history').addEventListener('click', () => { favSegment = 'history'; renderFavourites(); });
  $('history-clear').addEventListener('click', () => {
    history = []; lsSet(LS.hist, history); renderFavourites();
  });
  $('reader-back').addEventListener('click', () => show('library'));
  $('reader-fav').addEventListener('click', () => {
    if (!readerKey) return;
    toggleFav(readerKey);
    $('reader-fav').textContent = isFav(readerKey) ? '★' : '☆';
    $('reader-fav').classList.toggle('on', isFav(readerKey));
  });
  $('reader-size-minus').addEventListener('click', () => stepSize(-1));
  $('reader-size-plus').addEventListener('click', () => stepSize(1));
  $('setting-size-minus').addEventListener('click', () => stepSize(-1));
  $('setting-size-plus').addEventListener('click', () => stepSize(1));
  $('setting-theme').addEventListener('change', e => {
    settings.theme = e.target.value; saveSettings(); applyTheme();
  });
  window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyTheme);

  const dialog = $('jump-dialog');
  $('jump-open').addEventListener('click', () => {
    $('jump-error').hidden = true; $('jump-input').value = ''; dialog.showModal();
  });
  $('jump-cancel').addEventListener('click', () => dialog.close());
  $('jump-form').addEventListener('submit', e => {
    e.preventDefault();
    const target = parseNumberJump($('jump-input').value);
    const entry = target && INDEX.entries.find(
      x => x.bookId === currentBookId && x.number === target.number);
    if (!entry) { $('jump-error').hidden = false; return; }
    dialog.close(); openReader(entry.key);
  });

  // iOS has no install prompt (docs/PLAN.md §10): teach Share -> Add to
  // Home Screen, once, until dismissed.
  const isIOS = /iphone|ipad|ipod/i.test(navigator.userAgent);
  const standalone = window.matchMedia('(display-mode: standalone)').matches ||
    window.navigator.standalone === true;
  if (isIOS && !standalone && !lsGet('kukilabu.installCardDismissed', false)) {
    $('install-card').hidden = false;
  }
  $('install-dismiss').addEventListener('click', () => {
    $('install-card').hidden = true;
    lsSet('kukilabu.installCardDismissed', true);
  });
}

async function boot() {
  applyTheme();
  try {
    const resp = await fetch('hymns-pack.json');
    if (!resp.ok) throw new Error('pack fetch failed: ' + resp.status);
    INDEX = buildIndex(await resp.json());
  } catch (err) {
    $('appbar-sub').textContent = 'Could not load the hymn data — check your connection and reload.';
    return;
  }
  currentBookId = INDEX.books.length ? INDEX.books[0].id : null;
  $('setting-theme').value = settings.theme;
  wireEvents();
  applySize();
  renderLibrary();
  renderAbout();
  show('library');
  // Ask the browser to keep the offline data (docs/PLAN.md §10).
  if (navigator.storage && navigator.storage.persist) {
    navigator.storage.persist().catch(() => {});
  }
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('sw.js').catch(() => {});
  }
}

if (typeof document !== 'undefined') {
  document.addEventListener('DOMContentLoaded', boot);
}
// Pure-logic export for the Node smoke test (test-data/golden-search.tsv).
if (typeof module !== 'undefined' && module.exports) {
  module.exports = { normalizeText, parseNumberJump, buildIndex, searchEntries, matchedLine };
}
