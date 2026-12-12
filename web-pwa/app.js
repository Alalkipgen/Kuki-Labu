/* Kuki-Labu web version (Phase 7 `web-pwa`, docs/PLAN.md §10).
   Zero-build vanilla JS. It loads the same hymns-pack.json the Android
   app ships, mirrors the Android domain rules (normalization, ranking
   tiers, number-jump — app/src/main/java/com/kukilabu/domain/), and
   stores favourites/history/settings in localStorage, entry-keyed by
   (bookId, number) like the app (see docs/DECISIONS.md). */
'use strict';

/* ---------- Pure logic (mirrors the Android domain layer) ---------- */

// docs/PLAN.md §4.6, domain/Normalize.kt: lowercase, apply the variant
// map (longest keys first), keep letters/digits/apostrophes/spaces.
function normalizeText(raw, variants) {
  // Fold typographic apostrophes to ASCII first (mirrors Normalize.kt):
  // corpus titles use ’ while users type ', and the filter below would
  // otherwise turn ’ into a space and break apostrophe searches.
  let s = String(raw || '').toLowerCase().replace(/[’‘ʼ]/g, "'");
  const keys = Object.keys(variants || {}).sort((a, b) => b.length - a.length);
  for (const from of keys) s = s.split(from).join(variants[from]);
  s = s.replace(/[^\p{L}\p{N}'\s]/gu, ' ');
  return s.replace(/\s+/g, ' ').trim();
}

// domain/DailyHymn.kt: the hymn of the day — a pure function of the
// day number and the entry list, identical to the app's pick. The step
// is the first number from 264 up that is coprime with the corpus size,
// so a full cycle visits every entry (test-data/daily-hymn.tsv).
function dailyStep(size) {
  const gcd = (a, b) => (b === 0 ? a : gcd(b, a % b));
  let step = 264;
  while (gcd(step, size) !== 1) step += 1;
  return step;
}

function hymnOfDay(entries, epochDay) {
  if (!entries.length) return null;
  const sorted = [...entries].sort((a, b) =>
    a.bookId === b.bookId ? a.number - b.number : (a.bookId < b.bookId ? -1 : 1));
  const size = sorted.length;
  const day = ((epochDay % size) + size) % size;
  const idx = (day * dailyStep(size)) % size;
  return sorted[idx];
}

// The local day number (days since the epoch, local time).
function localEpochDay() {
  const now = new Date();
  return Math.floor((now.getTime() - now.getTimezoneOffset() * 60000) / 86400000);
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
  const byBook = new Map();
  let bookOrder = 0;
  for (const book of pack.books || []) {
    bookOrder += 1;
    const list = [...(book.entries || [])].sort((a, b) => a.number - b.number);
    const bookEntries = [];
    byBook.set(book.id, bookEntries);
    for (const e of list) {
      const song = songs.get(e.songId);
      if (!song || song.status !== 'active') continue;
      const bodyLines = [song.title || '', song.firstLine || ''];
      for (const verse of song.verses || []) bodyLines.push(...verse);
      if (song.chorus) bodyLines.push(...song.chorus);
      const peopleNames = [];
      for (const person of [song.work && song.work.writer, song.work && song.work.composer]) {
        if (!person) continue;
        if (person.name) peopleNames.push(person.name);
        for (const aka of person.alsoKnownAs || []) peopleNames.push(aka);
      }
      const entry = {
        bookId: book.id, bookTitle: book.title, bookOrder, number: e.number, song,
        title: song.title || '', firstLine: song.firstLine || '',
        key: book.id + '/' + e.number,
        normTitle: normalizeText(song.title, variants),
        normFirstLine: normalizeText(song.firstLine, variants),
        normWriter: normalizeText(peopleNames.join(' '), variants),
        normLines: bodyLines.map(l => normalizeText(l, variants)),
        rawLines: bodyLines,
      };
      // The body is normalized as ONE string over the joined lines,
      // exactly as the app builds it (Normalize over the whole
      // PackImporter.searchBodyText, writer/composer names included): joining
      // per-line results with '\n' would keep a phrase that spans a
      // line break from ever matching, which the app does match.
      const bodyText = peopleNames.length
        ? [...bodyLines, peopleNames.join(' ')].join('\n')
        : bodyLines.join('\n');
      entry.normBody = normalizeText(bodyText, variants);
      entries.push(entry);
      bookEntries.push(entry);
      byKey.set(entry.key, entry);
    }
  }
  return { pack, variants, entries, byKey, byBook, books: pack.books || [] };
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

// Tiers (SearchRank): title 1 > first line 2 > lyric line 3 > people 4.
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
      e.bookTitle.toLowerCase().startsWith(jump.bookCode)) || null;
    // An unknown book code jumps nowhere (as on Android) instead of
    // silently opening the same number in the first book.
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
  // Ties break by the pack's book order, then number — the app's
  // order (books table order), not alphabetical bookId.
  hits.sort((a, b) => a.tier - b.tier ||
    a.entry.bookOrder - b.entry.bookOrder || a.entry.number - b.entry.number);
  return { jumpEntry, hits: hits.filter(h => !jumpEntry || h.entry.key !== jumpEntry.key) };
}

/* ---------- Setlists (mirrors the Android setlist rules) ---------- */

// A setlist is { id, name, keys: ["bookId/number", ...] } in play
// order. Pure functions over the whole collection, in the style of
// the favourites helpers below: they return a new array and never
// mutate. Adding a hymn already in the list is a no-op
// (HymnRepository.addToSetlist), removal closes the gap, and
// neighbours are the adjacent keys in play order (setlistNeighbours).
function createSetlist(lists, id, name) {
  return [...lists, { id, name: String(name || '').trim(), keys: [] }];
}
function renameSetlist(lists, id, name) {
  return lists.map(l => l.id === id ? { ...l, name: String(name || '').trim() } : l);
}
function deleteSetlist(lists, id) {
  return lists.filter(l => l.id !== id);
}
function addToSetlist(lists, id, key) {
  return lists.map(l => {
    if (l.id !== id || l.keys.includes(key)) return l;
    return { ...l, keys: [...l.keys, key] };
  });
}
function removeFromSetlist(lists, id, key) {
  return lists.map(l => l.id === id ? { ...l, keys: l.keys.filter(k => k !== key) } : l);
}
function moveInSetlist(lists, id, key, delta) {
  return lists.map(l => {
    if (l.id !== id) return l;
    const i = l.keys.indexOf(key);
    const j = i + delta;
    if (i < 0 || j < 0 || j >= l.keys.length) return l;
    const keys = [...l.keys];
    const tmp = keys[i]; keys[i] = keys[j]; keys[j] = tmp;
    return { ...l, keys };
  });
}
function setlistNeighbours(keys, key) {
  const i = keys.indexOf(key);
  if (i < 0) return { prev: null, next: null };
  return {
    prev: i > 0 ? keys[i - 1] : null,
    next: i < keys.length - 1 ? keys[i + 1] : null,
  };
}
// The entries of one setlist that exist in the current pack, in play
// order; a key whose hymn is gone from the data is skipped, not fatal.
function visibleSetlistEntries(index, list) {
  if (!list) return [];
  const out = [];
  for (const k of list.keys) {
    const e = index.byKey.get(k);
    if (e) out.push(e);
  }
  return out;
}

/* ---------- Persistent state (localStorage) ---------- */

const LS = {
  fav: 'kukilabu.favourites.v1', hist: 'kukilabu.history.v1',
  set: 'kukilabu.settings.v1', lists: 'kukilabu.setlists.v1',
};
function lsGet(name, fallback) {
  try { const v = localStorage.getItem(name); return v ? JSON.parse(v) : fallback; }
  catch (e) { return fallback; }
}
function lsSet(name, value) {
  try { localStorage.setItem(name, JSON.stringify(value)); } catch (e) { /* private mode */ }
}
const READER_SIZES = [16, 19, 22, 26, 30, 34]; // docs/DESIGN.md reader scale
const READER_LINE_HEIGHTS = [1.3, 1.5, 1.8]; // docs/DESIGN.md reader scale
const settings = Object.assign({ theme: 'system', sizeIdx: 2, spacingIdx: 1, solfa: true }, lsGet(LS.set, {}));
let favourites = lsGet(LS.fav, []);   // ["bookId/number", ...]
let history = lsGet(LS.hist, []);     // same keys, most recent first
let setlists = lsGet(LS.lists, []);   // [{id, name, keys: [...]}]

function saveSettings() { lsSet(LS.set, settings); }
function saveSetlists() { lsSet(LS.lists, setlists); }
function newSetlistId() {
  return 's' + Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
}
function findSetlist(id) { return setlists.find(l => l.id === id) || null; }
function isFav(key) { return favourites.includes(key); }
// The reader's star button: glyph, pressed state and spoken label
// all follow the open hymn's favourite state (a static "Favourite"
// label told screen-reader users nothing about the current state).
function syncFavButton() {
  const fav = $('reader-fav');
  const on = !!readerKey && isFav(readerKey);
  fav.textContent = on ? '★' : '☆';
  fav.classList.toggle('on', on);
  fav.setAttribute('aria-pressed', on ? 'true' : 'false');
  fav.setAttribute('aria-label', on ? 'Remove from favourites' : 'Add to favourites');
}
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
let currentSetlistId = null;
let readerSetlistId = null;   // setlist the reader is playing through, if any
let readerBackView = 'library';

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
  applySpacing();
}
function stepSize(delta) {
  settings.sizeIdx = Math.min(READER_SIZES.length - 1, Math.max(0, settings.sizeIdx + delta));
  saveSettings(); applySize();
}
function applySpacing() {
  const lh = READER_LINE_HEIGHTS[settings.spacingIdx] || 1.5;
  document.documentElement.style.setProperty('--reader-lh', lh);
  const label = $('setting-spacing-value');
  if (label) label.textContent = String(lh);
  $('setting-preview').style.lineHeight = lh;
}
function stepSpacing(delta) {
  settings.spacingIdx = Math.min(READER_LINE_HEIGHTS.length - 1, Math.max(0, settings.spacingIdx + delta));
  saveSettings(); applySpacing();
}

/* ---------- Navigation ---------- */

const VIEWS = ['library', 'search', 'favourites', 'settings', 'reader', 'setlists', 'setlist'];
function show(view) {
  for (const v of VIEWS) $('view-' + v).hidden = v !== view;
  document.querySelectorAll('.tab').forEach(t => {
    const active = t.dataset.nav === view;
    t.classList.toggle('active', active);
    if (active) t.setAttribute('aria-current', 'page');
    else t.removeAttribute('aria-current');
  });
  $('appbar-sub').textContent =
    { library: 'Library', search: 'Search', favourites: 'Favourites',
      settings: 'Settings', reader: 'Reader',
      setlists: 'Setlists', setlist: 'Setlist' }[view];
  window.scrollTo(0, 0);
  // Land keyboard / screen-reader users on the view they just opened
  // instead of leaving focus on a control inside a now-hidden view.
  const section = $('view-' + view);
  if (section) section.focus({ preventScroll: true });
}

/* ---------- Library ---------- */

// Rows rendered before the "Show all" button (see renderLibrary).
const LIBRARY_PAGE = 150;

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
// The apostrophe fold matches normalizeText one char for one char, so a
// query typed with ' still highlights a line written with ’ (review F4).
function highlighted(text, rawQuery) {
  const frag = document.createDocumentFragment();
  const q = normalizeText(rawQuery, INDEX ? INDEX.variants : {});
  const tokens = q.split(' ').filter(t => t.length >= 3);
  const lower = text.toLowerCase().replace(/[’‘ʼ]/g, "'");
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
  const daily = hymnOfDay(INDEX.entries, localEpochDay());
  const card = $('daily-card');
  if (daily) {
    $('daily-title').textContent = daily.number + '. ' + daily.title;
    $('daily-first').textContent = daily.bookTitle + ' · ' + daily.firstLine;
    card.hidden = false;
    card.onclick = () => openReader(daily.key);
  } else {
    card.hidden = true;
  }
  const chips = $('book-chips');
  chips.innerHTML = '';
  for (const book of INDEX.books) {
    const c = el('button', 'chip' + (book.id === currentBookId ? ' active' : ''), book.title);
    c.type = 'button';
    // Toggle buttons, not tabs: the container is a group and the
    // pressed state carries the selection (there is no tablist).
    c.setAttribute('aria-pressed', book.id === currentBookId ? 'true' : 'false');
    c.addEventListener('click', () => { currentBookId = book.id; renderLibrary(); });
    chips.appendChild(c);
  }
  $('sort-number').classList.toggle('active', sortMode === 'number');
  $('sort-az').classList.toggle('active', sortMode === 'az');
  let list = INDEX.byBook.get(currentBookId) || [];
  if (sortMode === 'az') list = [...list].sort((a, b) => a.title.localeCompare(b.title));
  const ul = $('hymn-list');
  ul.innerHTML = '';
  // Cap the first render — Houbungla alone is 517 rows, and building
  // them all up front is the library's slowest moment on a phone.
  // The rest are one tap away; search covers the whole book anyway.
  for (const e of list.slice(0, LIBRARY_PAGE)) ul.appendChild(hymnRow(e));
  if (list.length > LIBRARY_PAGE) {
    const li = el('li');
    const more = el('button', 'btn', 'Show all ' + list.length + ' hymns');
    more.type = 'button';
    more.addEventListener('click', () => {
      li.remove();
      for (const e of list.slice(LIBRARY_PAGE)) ul.appendChild(hymnRow(e));
    });
    li.appendChild(more);
    ul.appendChild(li);
  }
  // With no published book at all (a content-free holding deploy), say so
  // instead of implying that one book happens to be empty.
  $('library-empty').textContent = INDEX.books.length
    ? 'No hymns in this book yet.'
    : 'No hymn books are available yet. Please check back later.';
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

/* ---------- Setlists ---------- */

// Setlists live under Library (docs/DESIGN.md §2): a list of named
// lists, then one list's entries in play order.
function renderSetlists() {
  const ul = $('setlist-list');
  ul.innerHTML = '';
  for (const list of setlists) {
    const li = el('li');
    const btn = el('button', 'hymn-row');
    btn.type = 'button';
    const main = el('span', 'hymn-main');
    main.appendChild(el('span', 'hymn-title', list.name));
    const count = visibleSetlistEntries(INDEX, list).length;
    main.appendChild(el('span', 'hymn-first',
      count + (count === 1 ? ' hymn' : ' hymns')));
    btn.appendChild(main);
    btn.addEventListener('click', () => {
      currentSetlistId = list.id;
      renderSetlistDetail();
      show('setlist');
    });
    li.appendChild(btn);
    ul.appendChild(li);
  }
  $('setlists-empty').hidden = setlists.length > 0;
}

function setlistEntryRow(list, entry, pos, total) {
  const li = el('li', 'setlist-row');
  const btn = el('button', 'hymn-row');
  btn.type = 'button';
  btn.appendChild(el('span', 'hymn-num', String(entry.number)));
  const main = el('span', 'hymn-main');
  main.appendChild(el('span', 'hymn-title', entry.bookTitle + ' · ' + entry.title));
  main.appendChild(el('span', 'hymn-first', entry.firstLine));
  btn.appendChild(main);
  btn.addEventListener('click', () =>
    openReader(entry.key, { setlistId: list.id, backView: 'setlist' }));
  li.appendChild(btn);
  const tools = el('span', 'row-tools');
  const tool = (label, aria, fn, disabled) => {
    const b = el('button', 'btn small tool-btn', label);
    b.type = 'button';
    b.setAttribute('aria-label', aria);
    b.disabled = !!disabled;
    b.addEventListener('click', fn);
    tools.appendChild(b);
  };
  tool('↑', 'Move up', () => {
    setlists = moveInSetlist(setlists, list.id, entry.key, -1);
    saveSetlists(); renderSetlistDetail();
  }, pos === 0);
  tool('↓', 'Move down', () => {
    setlists = moveInSetlist(setlists, list.id, entry.key, 1);
    saveSetlists(); renderSetlistDetail();
  }, pos === total - 1);
  tool('✕', 'Remove from setlist', () => {
    setlists = removeFromSetlist(setlists, list.id, entry.key);
    saveSetlists(); renderSetlistDetail();
  });
  li.appendChild(tools);
  return li;
}

function renderSetlistDetail() {
  const list = findSetlist(currentSetlistId);
  if (!list) { renderSetlists(); show('setlists'); return; }
  $('setlist-name').textContent = list.name;
  const entries = visibleSetlistEntries(INDEX, list);
  const ul = $('setlist-entries');
  ul.innerHTML = '';
  entries.forEach((e, i) => ul.appendChild(setlistEntryRow(list, e, i, entries.length)));
  $('setlist-entries-empty').hidden = entries.length > 0;
  $('setlist-play').disabled = entries.length === 0;
}

// One name dialog serves create, rename and create-and-add; the
// caller supplies what a valid name does.
let nameDialogSave = null;
function openNameDialog(title, initial, onSave) {
  nameDialogSave = onSave;
  $('setlist-name-title').textContent = title;
  $('setlist-name-input').value = initial || '';
  $('setlist-name-error').hidden = true;
  $('setlist-name-dialog').showModal();
}

/* ---------- Reader ---------- */

function neighbours(entry) {
  const sibs = INDEX.byBook.get(entry.bookId) || [];
  const i = sibs.findIndex(e => e.key === entry.key);
  return { prev: i > 0 ? sibs[i - 1] : null, next: i >= 0 && i < sibs.length - 1 ? sibs[i + 1] : null };
}

function openReader(key, opts) {
  opts = opts || {};
  const entry = INDEX.byKey.get(key);
  if (!entry) return;
  readerKey = key;
  readerSetlistId = opts.setlistId || null;
  readerBackView = opts.backView || 'library';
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
  // The sol-fa line sits under the title, as in the app (the `tunes`
  // display half): shown exactly as stored, behind the same setting.
  const solfaEl = $('reader-solfa');
  if (song.solfa && settings.solfa !== false) {
    solfaEl.textContent = 'Solfa: ' + song.solfa;
    solfaEl.hidden = false;
  } else {
    solfaEl.hidden = true;
  }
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
    // Chorus placement mirrors the Android reader: after every verse
    // when chorusAfterEachVerse, otherwise once after the first verse
    // (the usual hymnal layout) — not after all verses.
    if (song.chorus && (song.chorusAfterEachVerse || vi === 0)) body.appendChild(chorusBlock());
  });
  // In setlist play mode prev/next follow the setlist's play order
  // (over the entries still in the data); otherwise book order.
  let prev = null, next = null;
  const playLabel = $('reader-setlist-name');
  if (readerSetlistId) {
    const list = findSetlist(readerSetlistId);
    const keys = visibleSetlistEntries(INDEX, list).map(e => e.key);
    const nb = setlistNeighbours(keys, key);
    prev = nb.prev ? INDEX.byKey.get(nb.prev) : null;
    next = nb.next ? INDEX.byKey.get(nb.next) : null;
    playLabel.textContent = list
      ? list.name + ' · ' + (keys.indexOf(key) + 1) + ' of ' + keys.length : '';
    playLabel.hidden = !list;
  } else {
    ({ prev, next } = neighbours(entry));
    playLabel.hidden = true;
  }
  $('reader-prev').disabled = !prev;
  $('reader-next').disabled = !next;
  const stepOpts = { setlistId: readerSetlistId, backView: readerBackView };
  $('reader-prev').onclick = prev ? () => openReader(prev.key, stepOpts) : null;
  $('reader-next').onclick = next ? () => openReader(next.key, stepOpts) : null;
  syncFavButton();
  show('reader');
}

/* ---------- About ---------- */

function renderAbout() {
  $('about-data-version').textContent = String(INDEX.pack.dataVersion);
  const wrap = $('about-books');
  wrap.innerHTML = '';
  for (const book of INDEX.books) {
    const p = el('p');
    const count = (INDEX.byBook.get(book.id) || []).length;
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
  $('reader-back').addEventListener('click', () => {
    if (readerBackView === 'setlist') { renderSetlistDetail(); show('setlist'); }
    else if (readerBackView === 'setlists') { renderSetlists(); show('setlists'); }
    else show('library');
  });
  $('reader-fav').addEventListener('click', () => {
    if (!readerKey) return;
    toggleFav(readerKey);
    syncFavButton();
  });
  $('reader-size-minus').addEventListener('click', () => stepSize(-1));
  $('reader-size-plus').addEventListener('click', () => stepSize(1));
  $('setting-size-minus').addEventListener('click', () => stepSize(-1));
  $('setting-size-plus').addEventListener('click', () => stepSize(1));
  $('setting-spacing-minus').addEventListener('click', () => stepSpacing(-1));
  $('setting-spacing-plus').addEventListener('click', () => stepSpacing(1));
  $('setting-theme').addEventListener('change', e => {
    settings.theme = e.target.value; saveSettings(); applyTheme();
  });
  $('setting-solfa').addEventListener('change', e => {
    settings.solfa = e.target.checked; saveSettings();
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

  // Setlists: list + detail navigation.
  $('setlists-open').addEventListener('click', () => { renderSetlists(); show('setlists'); });
  $('setlists-back').addEventListener('click', () => show('library'));
  $('setlist-back').addEventListener('click', () => { renderSetlists(); show('setlists'); });
  $('setlist-new').addEventListener('click', () =>
    openNameDialog('New setlist', '', name => {
      setlists = createSetlist(setlists, newSetlistId(), name);
      saveSetlists(); renderSetlists();
    }));
  $('setlist-play').addEventListener('click', () => {
    const first = visibleSetlistEntries(INDEX, findSetlist(currentSetlistId))[0];
    if (first) openReader(first.key, { setlistId: currentSetlistId, backView: 'setlist' });
  });
  $('setlist-rename').addEventListener('click', () => {
    const list = findSetlist(currentSetlistId);
    if (!list) return;
    openNameDialog('Rename setlist', list.name, name => {
      setlists = renameSetlist(setlists, list.id, name);
      saveSetlists(); renderSetlistDetail();
    });
  });
  $('setlist-delete').addEventListener('click', () => {
    const list = findSetlist(currentSetlistId);
    if (!list) return;
    $('setlist-delete-name').textContent = list.name;
    $('setlist-delete-dialog').showModal();
  });
  $('setlist-delete-cancel').addEventListener('click', () =>
    $('setlist-delete-dialog').close());
  $('setlist-delete-form').addEventListener('submit', e => {
    e.preventDefault();
    setlists = deleteSetlist(setlists, currentSetlistId);
    currentSetlistId = null;
    saveSetlists();
    $('setlist-delete-dialog').close();
    renderSetlists(); show('setlists');
  });

  // The shared name dialog (create / rename / create-and-add).
  $('setlist-name-cancel').addEventListener('click', () =>
    $('setlist-name-dialog').close());
  $('setlist-name-form').addEventListener('submit', e => {
    e.preventDefault();
    const name = $('setlist-name-input').value.trim();
    if (!name) { $('setlist-name-error').hidden = false; return; }
    $('setlist-name-dialog').close();
    if (nameDialogSave) nameDialogSave(name);
  });

  // Reader -> setlist picker: tap a list to add the open hymn, or make
  // a new list with the hymn already in it.
  $('reader-add-setlist').addEventListener('click', () => {
    const wrap = $('setlist-picker-list');
    wrap.innerHTML = '';
    if (!setlists.length) {
      wrap.appendChild(el('p', 'empty', 'No setlists yet — create one below.'));
    }
    for (const list of setlists) {
      const b = el('button', 'btn',
        list.name + (list.keys.includes(readerKey) ? ' ✓' : ''));
      b.type = 'button';
      b.addEventListener('click', () => {
        setlists = addToSetlist(setlists, list.id, readerKey);
        saveSetlists();
        $('setlist-picker-dialog').close();
      });
      wrap.appendChild(b);
    }
    $('setlist-picker-dialog').showModal();
  });
  $('setlist-picker-cancel').addEventListener('click', () =>
    $('setlist-picker-dialog').close());
  $('setlist-picker-new').addEventListener('click', () =>
    openNameDialog('New setlist', '', name => {
      const id = newSetlistId();
      setlists = addToSetlist(createSetlist(setlists, id, name), id, readerKey);
      saveSetlists();
      $('setlist-picker-dialog').close();
    }));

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

// Keep service-worker updates staged. The current document remains on its
// known-good shell until the user explicitly reloads, which avoids mixing an
// old page with a newly activated worker during a service or setlist edit.
function watchServiceWorker(registration) {
  const banner = $('update-banner');
  const reload = $('update-reload');
  if (!banner || !reload) return;
  let reloadWhenControlled = false;
  const showUpdate = () => { banner.hidden = false; };

  if (registration.waiting && navigator.serviceWorker.controller) showUpdate();
  registration.addEventListener('updatefound', () => {
    const worker = registration.installing;
    if (!worker) return;
    worker.addEventListener('statechange', () => {
      if (worker.state === 'installed' && navigator.serviceWorker.controller) showUpdate();
    });
  });
  reload.addEventListener('click', () => {
    reloadWhenControlled = true;
    if (registration.waiting) registration.waiting.postMessage({ type: 'SKIP_WAITING' });
  });
  navigator.serviceWorker.addEventListener('controllerchange', () => {
    if (reloadWhenControlled) window.location.reload();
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
  $('setting-solfa').checked = settings.solfa !== false;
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
    navigator.serviceWorker.register('sw.js').then(watchServiceWorker).catch(() => {});
  }
}

if (typeof document !== 'undefined') {
  document.addEventListener('DOMContentLoaded', boot);
}
// Pure-logic export for the Node smoke test (test-data/golden-search.tsv).
if (typeof module !== 'undefined' && module.exports) {
  module.exports = {
    normalizeText, parseNumberJump, buildIndex, searchEntries, matchedLine, hymnOfDay, dailyStep,
    createSetlist, renameSetlist, deleteSetlist, addToSetlist,
    removeFromSetlist, moveInSetlist, setlistNeighbours, visibleSetlistEntries,
  };
}
