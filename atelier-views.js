/* ATELIER — viste Statistiche, Profilo e Diario.
   Modulo unico: sostituisce le parti di atelier-v2.js (analisi) e atelier-studio.js (profilo e diario).
   Usa le funzioni e lo stato di app.js e plan.js; i dati del profilo restano su questo dispositivo. */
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
  const chevron = '<svg class="row-chev" viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"/></svg>';

  /* ---------- Navigazione ---------- */
  const EXTRA = { analysis: 'view-analysis', profile: 'view-profile', diary: 'view-diary' };
  const coreShowTab = showTab;
  showTab = function (name) {
    coreShowTab(name);
    Object.entries(EXTRA).forEach(([k, id]) => { const el = document.getElementById(id); if (el) el.classList.toggle('hidden', k !== name); });
    if (EXTRA[name]) {
      $$('.tab').forEach(t => t.setAttribute('aria-selected', String(t.dataset.tab === name)));
      $('#profileBtn')?.classList.toggle('active', name === 'profile' || name === 'diary');
    }
    if (name === 'analysis') renderAnalysis();
    if (name === 'profile') renderProfile();
    if (name === 'diary') renderDiary();
  };
  $('#profileBtn')?.addEventListener('click', () => showTab('profile'));
  document.addEventListener('click', e => {
    const back = e.target.closest('[data-back]');
    if (back) { showTab(back.dataset.back); return; }
    const go = e.target.closest('[data-go-section]');
    if (go) {
      if (go.dataset.goSection === 'diary') showTab('diary');
      if (go.dataset.goSection === 'iconic') { showTab('wardrobe'); setTimeout(() => $('[data-availability="fav"]')?.click(), 0); }
    }
  });

  /* ---------- Statistiche ---------- */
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

  /* ---------- Profilo sartoriale ---------- */
  const SIZES = ['XS', 'S', 'M', 'L', 'XL', 'XXL'];
  const FITS = [['slim', 'Slim'], ['regular', 'Regular'], ['relaxed', 'Relaxed']];
  const card = (title, body) => '<section class="studio-card"><h3>' + title + '</h3>' + body + '</section>';

  function renderProfile() {
    const box = $('#profileBody');
    if (!box) return;
    const p = profile();
    const signed = !!window.atelierToken?.();
    const email = localStorage.getItem('atelier_google_email') || '';
    const account = signed
      ? '<p class="small">Collegato come ' + escV(email || 'account Google') + '.</p><div class="actions"><button class="btn secondary" data-account="sync">Sincronizza ora</button><button class="btn secondary" data-account="out">Esci</button></div>'
      : '<p class="small">Accedi con Google per ritrovare i capi su ogni dispositivo.</p><div class="actions"><button class="btn" data-account="in">Accedi con Google</button></div>';
    const where = (typeof place !== 'undefined' && place)
      ? '<p>' + (typeof weather !== 'undefined' && weather && typeof wxIcon === 'function' ? wxIcon(weather, 'studio-wx', true) : '') + escV(place.name) + '</p>'
      : '<p class="small">Nessun luogo impostato: il meteo non orienta ancora gli outfit.</p>';
    const theme = localStorage.getItem('atelier_theme') || 'auto';
    box.innerHTML =
      card('Account', account) +
      card('Luoghi per il meteo', where +
        '<form class="manual-form" id="profileCity"><input name="city" maxlength="60" autocomplete="off" placeholder="Scrivi la città" aria-label="Città"><button class="btn secondary" type="submit">Imposta</button></form>' +
        '<button class="link-btn" type="button" id="profileLocate">Usa la mia posizione</button>') +
      card('Misure', '<div class="studio-grid">' +
        '<label>Altezza (cm)<input type="number" inputmode="numeric" min="120" max="230" data-profile="altezza" value="' + escV(p.altezza || '') + '"></label>' +
        '<label>Taglia sopra<select data-profile="tagliaSopra"><option value="">—</option>' + SIZES.map(s => '<option' + (p.tagliaSopra === s ? ' selected' : '') + '>' + s + '</option>').join('') + '</select></label>' +
        '<label>Taglia pantaloni<input inputmode="numeric" maxlength="6" placeholder="Es. 48" data-profile="tagliaSotto" value="' + escV(p.tagliaSotto || '') + '"></label>' +
        '<label>Numero di scarpe<input inputmode="decimal" maxlength="5" placeholder="Es. 42" data-profile="scarpe" value="' + escV(p.scarpe || '') + '"></label></div>' +
        '<p class="small">Restano su questo dispositivo.</p>') +
      card('Fit preferito', '<div class="v2-seg" role="group" aria-label="Fit preferito">' + FITS.map(([k, v]) => '<button type="button" data-fit="' + k + '" aria-pressed="' + (p.fit === k) + '">' + v + '</button>').join('') + '</div>') +
      card('Il tuo stile',
        '<button class="studio-link" type="button" data-go-section="diary"><span><b>Il Diario di Stile</b><small>La cronologia delle tue scelte nel tempo.</small></span>' + chevron + '</button>' +
        '<button class="studio-link" type="button" data-go-section="iconic"><span><b>I Pezzi Iconici</b><small>I capi chiave attorno a cui costruire la tua identità.</small></span>' + chevron + '</button>') +
      card('Aspetto', '<div class="v2-seg" role="group" aria-label="Aspetto">' + [['auto', 'Automatico'], ['dark', 'Scuro'], ['light', 'Chiaro']].map(([k, v]) => '<button type="button" data-theme-choice="' + k + '" aria-pressed="' + (theme === k) + '">' + v + '</button>').join('') + '</div>') +
      card('Foto dei capi',
        '<p class="small">Ritaglia lo sfondo uniforme delle foto sul dispositivo. Gli originali restano conservati e si ripristinano in un tocco.</p>' +
        '<div class="v2-seg" role="group" aria-label="Foto dei capi"><button type="button" data-photo-action="convert">Scontorna foto esistenti</button><button type="button" data-photo-action="restore">Ripristina originali</button></div>' +
        '<p class="small" id="photoStatus" role="status"></p>');
      card('Sensazioni', '<label class="studio-toggle"><input type="checkbox" data-feel="atelier_haptics"' + (aiOn('atelier_haptics') ? ' checked' : '') + '><span><b>Vibrazione leggera</b><small>Un tocco secco quando scegli o indossi un capo. Solo Android.</small></span></label>') +
      card('Consulente AI',
        '<label class="studio-toggle"><input type="checkbox" data-ai="atelier_ai_illustrate"' + (aiOn('atelier_ai_illustrate') ? ' checked' : '') + '><span><b>Immagini per i capi senza foto</b><small>Una foto creata dalla descrizione.</small></span></label>' +
        '<label class="studio-toggle"><input type="checkbox" data-ai="atelier_ai_cutout"' + (aiOn('atelier_ai_cutout') ? ' checked' : '') + '><span><b>Ritaglio AI degli sfondi complessi</b><small>Per le foto su letti, pavimenti o sfondi non uniformi.</small></span></label>');
  }

  document.addEventListener('change', e => {
    const f = e.target.closest('[data-profile]');
    if (f) { const p = profile(); p[f.dataset.profile] = f.value.trim(); saveProfile(p); }
    const ai = e.target.closest('[data-ai]');
    if (ai) {
      localStorage.setItem(ai.dataset.ai, ai.checked ? '1' : '0');
      if (ai.checked && typeof scheduleIllustrations === 'function') scheduleIllustrations();
      if (ai.checked && typeof window.scheduleCutouts === 'function') window.scheduleCutouts();
    }
    const feel = e.target.closest('[data-feel]');
    if (feel) localStorage.setItem(feel.dataset.feel, feel.checked ? '1' : '0');
  });
  document.addEventListener('click', e => {
    const fit = e.target.closest('[data-fit]');
    if (fit) {
      const p = profile(); p.fit = p.fit === fit.dataset.fit ? '' : fit.dataset.fit; saveProfile(p);
      $$('[data-fit]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.fit === p.fit)));
    }
    const acc = e.target.closest('[data-account]');
    if (acc) document.querySelector({ in: '#connectDrive', sync: '#syncDrive', out: '#disconnectDrive' }[acc.dataset.account])?.click();
    if (e.target.closest('#profileLocate')) document.querySelector('#useLocation')?.click();
  });
  document.addEventListener('submit', e => {
    if (e.target.id !== 'profileCity') return;
    e.preventDefault();
    const city = e.target.city.value.trim();
    if (!city) return;
    const wc = $('#weatherCity'); if (wc) wc.value = city;
    $('#weatherForm')?.requestSubmit();
  });

  /* ---------- Diario di stile ---------- */
  async function renderDiary() {
    const box = $('#diaryBody');
    if (!box || typeof all !== 'function') return;
    const garments = await all();
    const days = new Map();
    for (const g of garments) for (const d of g.indossato || []) { if (!days.has(d)) days.set(d, []); days.get(d).push(g); }
    const dates = [...days.keys()].sort().reverse();
    if (!dates.length) { box.innerHTML = '<div class="empty"><p>Quando premi «Indosso questo», il look del giorno entra nel Diario.</p></div>'; return; }
    const loc = typeof appLocale === 'function' ? appLocale() : 'it-IT';
    let html = '';
    let month = '';
    for (const d of dates) {
      const date = new Date(d + 'T12:00:00');
      const m = capit(date.toLocaleDateString(loc, { month: 'long', year: 'numeric' }));
      if (m !== month) { month = m; html += '<h3 class="diary-month">' + escV(m) + '</h3>'; }
      const items = days.get(d);
      html += '<article class="diary-day"><div class="diary-date"><strong>' + date.getDate() + '</strong><small>' + escV(date.toLocaleDateString(loc, { weekday: 'short' }).replace('.', '')) + '</small></div>' +
        '<div class="diary-look">' + items.slice(0, 5).map(g => '<button class="diary-piece" type="button" data-open="' + escV(g.id) + '" aria-label="' + escV(g.tipo || 'Capo') + '">' + thumb(g.id, 'diary-img fade') + '</button>').join('') + '</div>' +
        '<p class="small">' + escV(items.map(g => g.tipo || 'Capo').join(' · ')) + '</p></article>';
    }
    box.innerHTML = html;
    if (typeof revealImages === 'function') revealImages();
  }
  document.addEventListener('click', e => {
    const b = e.target.closest('#diaryBody [data-open]');
    if (b && typeof openDetail === 'function') openDetail(b.dataset.open);
  });

  
  /* Foto dei capi: conversione manuale e ripristino (gli originali restano nel campo originalBlob) */
  const setPhotoStatus = t => { const el = document.getElementById('photoStatus'); if (el) el.textContent = t; };
  async function convertPhotos() {
    const rows = await all('photos');
    let n = 0;
    for (let i = 0; i < rows.length; i++) {
      const e = rows[i];
      if (!e.blob || e.originalBlob) continue;
      setPhotoStatus('Scontorno ' + (i + 1) + ' di ' + rows.length + '…');
      try {
        const c = await window.atelierCutout?.(e.blob);
        if (!c) continue;
        await put({ ...e, blob: c, originalBlob: e.blob, at: Date.now() }, 'photos');
        forgetPhoto(e.id); n++;
      } catch { /* l'originale resta invariato */ }
    }
    await renderAll();
    setPhotoStatus(n ? n + ' foto scontornate. Gli originali sono conservati su questo dispositivo.' : 'Nessuna foto con sfondo uniforme da scontornare.');
    if (n) await window.atelierDriveSync?.();
  }
  async function restorePhotos() {
    let n = 0;
    for (const e of await all('photos')) {
      if (!e.originalBlob) continue;
      await put({ id: e.id, blob: e.originalBlob, at: Date.now() }, 'photos');
      forgetPhoto(e.id); n++;
    }
    await renderAll();
    setPhotoStatus(n ? n + ' foto ripristinate.' : 'Non ci sono fotografie da ripristinare.');
    if (n) await window.atelierDriveSync?.();
  }
  document.addEventListener('click', e => {
    const b = e.target.closest('[data-photo-action]');
    if (!b) return;
    b.disabled = true;
    const run = b.dataset.photoAction === 'restore' ? restorePhotos : convertPhotos;
    run().catch(err => setPhotoStatus('Operazione non riuscita: ' + err.message)).finally(() => { b.disabled = false; });
  });

  window.atelierRefresh = name => (name === 'profile' ? renderProfile() : name === 'diary' ? renderDiary() : name === 'analysis' ? renderAnalysis() : null);

  /* ---------- Vibrazione leggera (sostituisce atelier-feel.js) ---------- */
  document.addEventListener('click', e => {
    if (localStorage.getItem('atelier_haptics') === '0') return;
    if (!e.target.closest('.btn, .chip, .card, .tab')) return;
    try { navigator.vibrate?.(8); } catch { /* non disponibile */ }
  }, true);
})();
