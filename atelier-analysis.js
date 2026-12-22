/* ATELIER — Statistiche (vista Analisi). Estratto dal modulo precedente: calcola utilizzo, colori, stagioni e capi da riscoprire
   dai dati di app.js e plan.js. Si aggiorna quando si apre la tab Analisi. */
(() => {
  'use strict';
  const $ = s => document.querySelector(s);
  const $$ = s => [...document.querySelectorAll(s)];
  const DAY = 86400000;
  const PROFILE_KEY = 'atelier_profile';

  // Helper locali (non presenti in app.js)
  const escV = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const T = (it, en) => (typeof tr === 'function' ? tr(it, en) : it);
  const norm = s => String(s ?? '').trim().toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
  const known = v => { const n = norm(v); return n !== '' && n !== 'non determinabile' && n !== 'altro'; };
  const capit = s => s ? s.charAt(0).toUpperCase() + s.slice(1) : s;
  const thumb = (id, cls = '') => (typeof photoHtml === 'function' ? photoHtml(id, cls, '') : '');
  const profile = () => (typeof readJson === 'function' ? readJson(PROFILE_KEY, {}) : {});
  const saveProfile = p => (typeof writeJson === 'function' ? writeJson(PROFILE_KEY, p) : null);
  const aiOn = key => localStorage.getItem(key) !== '0';
  let anTab = 'use';
  let anDays = 30;
  const within = (d, days) => (Date.now() - new Date(d + 'T12:00:00').getTime()) <= days * DAY;
  const wearCount = (g, days) => (g.indossato || []).filter(d => !days || within(d, days)).length;

  async function renderAnalysis() {
    const body = $('#analysisBody');
    if (!body || typeof all !== 'function') return;
    let gs = [];
    try { gs = await all(); } catch { body.innerHTML = '<p class="small">' + escV(T('Impossibile leggere i dati.', 'Could not read the data.')) + '</p>'; return; }
    if (!gs.length) {
      body.innerHTML = '<div class="empty"><h2>' + escV(T('Ancora nessun dato', 'No data yet')) + '</h2><p>' + escV(T('Aggiungi qualche capo e registra cosa indossi: qui compariranno utilizzo, colori e stagioni.', 'Add some items and log what you wear: usage, colours and seasons will show here.')) + '</p></div>';
      return;
    }
    const total = gs.length;
    const anyWear = gs.some(g => (g.indossato || []).length);
    const loc = typeof appLocale === 'function' ? appLocale() : 'it-IT';
    const from = new Date(Date.now() - anDays * DAY).toLocaleDateString(loc, { day: 'numeric', month: 'short' });
    const to = new Date().toLocaleDateString(loc, { day: 'numeric', month: 'short' });
    let html = '<div class="v2-period"><span class="small">' + escV(T('Periodo: ', 'Period: ') + from + ' – ' + to) + '</span>' +
      '<select id="anDays" aria-label="' + escV(T('Periodo', 'Period')) + '"><option value="30"' + (anDays === 30 ? ' selected' : '') + '>' + escV(T('30 giorni', '30 days')) + '</option><option value="90"' + (anDays === 90 ? ' selected' : '') + '>' + escV(T('90 giorni', '90 days')) + '</option></select></div>';

    if (anTab === 'use') {
      const used = gs.filter(g => wearCount(g, anDays) > 0).length;
      const idle = total - used;
      const pct = Math.round(used / total * 100);
      const C = 2 * Math.PI * 46;
      html += '<div class="v2-usage"><div class="v2-donut" role="img" aria-label="' + escV(anyWear ? T('Utilizzo capi: ' + pct + '%', 'Item usage: ' + pct + '%') : T('Dati insufficienti', 'Insufficient data')) + '">' +
        '<svg viewBox="0 0 110 110"><circle cx="55" cy="55" r="46" fill="none" stroke="var(--surface-3)" stroke-width="10"/>' +
        (anyWear ? '<circle cx="55" cy="55" r="46" fill="none" stroke="var(--accent)" stroke-width="10" stroke-linecap="round" stroke-dasharray="' + (C * pct / 100).toFixed(1) + ' ' + C.toFixed(1) + '" transform="rotate(-90 55 55)"/>' : '') +
        '</svg><div class="v2-donut-t">' + (anyWear ? '<b>' + pct + '%</b><small>' + escV(T('Utilizzo', 'Usage')) + '</small>' : '<b>—</b><small>' + escV(T('Dati insufficienti', 'Insufficient data')) + '</small>') + '</div></div>' +
        '<div class="v2-stats"><div class="v2-stat"><b>' + total + '</b><span>' + escV(T('Capi totali', 'Total items')) + '</span></div>' +
        '<div class="v2-stat"><b>' + (anyWear ? used : '—') + '</b><span>' + escV(T('Usati di recente', 'Recently worn')) + '</span></div>' +
        '<div class="v2-stat"><b>' + (anyWear ? idle : '—') + '</b><span>' + escV(T('Poco utilizzati', 'Rarely used')) + '</span></div></div></div>';
      html += '<p class="v2-note">' + escV(anyWear
        ? T(used + ' capi su ' + total + ' indossati negli ultimi ' + anDays + ' giorni.', used + ' of ' + total + ' items worn in the last ' + anDays + ' days.')
        : T('Registra cosa indossi con «Indosso questo»: servono dati per calcolare l’utilizzo.', 'Log what you wear with “Wear this”: data is needed to compute usage.')) + '</p>';
      const top = gs.filter(g => (g.indossato || []).length).sort((a, b) => b.indossato.length - a.indossato.length).slice(0, 3);
      html += '<section class="v2-block"><h3>' + escV(T('I più indossati', 'Most worn')) + '</h3>' + (top.length
        ? '<div class="strip">' + top.map(g => '<button type="button" data-open="' + escV(g.id) + '">' + thumb(g.id, 'strip-img') + '<small>' + escV(g.tipo || '') + ' · ' + g.indossato.length + '×</small></button>').join('') + '</div>'
        : '<p class="small">' + escV(T('Nessun utilizzo registrato.', 'No recorded use.')) + '</p>') + '</section>';
    } else if (anTab === 'colors' || anTab === 'seasons') {
      const counts = new Map();
      if (anTab === 'colors') {
        gs.forEach(g => { const c = known(g.colore) ? norm(g.colore) : ''; counts.set(c || '?', (counts.get(c || '?') || 0) + 1); });
      } else {
        const S = [['primavera', 'Primavera', 'Spring'], ['estate', 'Estate', 'Summer'], ['autunno', 'Autunno', 'Autumn'], ['inverno', 'Inverno', 'Winter']];
        S.forEach(([k, it, en]) => counts.set(T(it, en), gs.filter(g => { const s = norm(g.stagione); return s.includes(k) || s.includes('tutto') || s.includes('all'); }).length));
        const unk = gs.filter(g => !known(g.stagione)).length;
        if (unk) counts.set(T('Non indicata', 'Not specified'), unk);
      }
      const max = Math.max(...counts.values(), 1);
      html += '<ul class="v2-bars">' + [...counts.entries()].sort((a, b) => b[1] - a[1]).map(([k, n]) =>
        '<li><span>' + escV(k === '?' ? T('Non indicato', 'Not specified') : capit(k)) + '</span><i style="--w:' + (n / max * 100).toFixed(0) + '%"></i><b>' + n + '</b></li>').join('') + '</ul>';
    } else {
      const items = [];
      gs.filter(g => !(typeof washing === 'function' && washing(g))).forEach(g => {
        const d = typeof daysSinceWorn === 'function' ? daysSinceWorn(g) : null;
        if (d != null && d >= anDays) items.push({ g, why: T('Non lo indossi da ' + d + ' giorni.', 'Not worn for ' + d + ' days.') });
      });
      gs.filter(g => anyWear && !(g.indossato || []).length && !(typeof washing === 'function' && washing(g))).slice(0, 5)
        .forEach(g => items.push({ g, why: T('Nessun utilizzo registrato.', 'No recorded use.') }));
      html += '<section class="v2-block"><h3>' + escV(T('Capi da riscoprire', 'Items to rediscover')) + '</h3>' + (items.length
        ? '<ul class="v2-insights">' + items.slice(0, 8).map(({ g, why }) => '<li><button type="button" data-open="' + escV(g.id) + '">' + thumb(g.id, 'v2-row-thumb') + '<span><strong>' + escV(g.tipo || '') + '</strong><small>' + escV(why) + '</small></span></button></li>').join('') + '</ul>'
        : '<p class="small">' + escV(anyWear ? T('Nessun capo sottoutilizzato: ottimo.', 'No underused items: great.') : T('Registra gli utilizzi per vedere i capi da riscoprire.', 'Log your wears to see items to rediscover.')) + '</p>') + '</section>';
      let gaps = [];
      try { gaps = typeof wardrobeGaps === 'function' && total >= 3 ? wardrobeGaps(gs) : []; } catch { gaps = []; }
      html += '<section class="v2-block"><h3>' + escV(T('Come ampliare le combinazioni', 'Ways to expand your outfits')) + '</h3>' + (total < 3
        ? '<p class="small">' + escV(T('Servono almeno tre capi per valutare le combinazioni.', 'At least three items are needed.')) + '</p>'
        : gaps.length ? '<ul class="v2-list">' + gaps.map(x => '<li>' + escV(x) + '</li>').join('') + '</ul>'
          : '<p class="small">' + escV(T('Il guardaroba è ben bilanciato per il tuo stile.', 'Your wardrobe is well balanced.')) + '</p>') + '</section>';
    }
    body.innerHTML = html;
    if (typeof revealImages === 'function') revealImages();
  }

  document.addEventListener('click', e => {
    const b = e.target.closest('#analysisTabs [data-an]');
    if (!b) return;
    anTab = b.dataset.an;
    $$('#analysisTabs [data-an]').forEach(x => x.setAttribute('aria-selected', String(x === b)));
    renderAnalysis();
  });
  document.addEventListener('change', e => {
    if (e.target.id === 'anDays') { anDays = Number(e.target.value) || 30; renderAnalysis(); }
  });

  // Aggancia showTab: la vista si aggiorna quando si apre la tab, da tap o da codice.
  const baseShowTab = showTab;
  showTab = function (name) { baseShowTab(name); if (name === 'analysis') renderAnalysis(); };
})();
