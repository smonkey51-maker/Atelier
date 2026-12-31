/* Interazioni del livello minimal: look apribili, gruppi del guardaroba richiudibili con ricerca, lingua nel Profilo. */
(() => {
  'use strict';
  const $ = (s, r = document) => r.querySelector(s);
  const norm = s => String(s || '').toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');

  /* Look: un tocco apre/chiude la composizione */
  document.addEventListener('click', e => {
    const look = e.target.closest('#looks .look');
    if (!look || e.target.closest('button, .look-menu, a, input')) return;
    const open = look.classList.toggle('is-open');
    look.setAttribute('aria-expanded', String(open));
  });

  /* Guardaroba: gruppi richiudibili + ricerca */
  const collapsed = new Set();
  let query = '';
  function applyGroups() {
    document.querySelectorAll('#wardrobe .min-group').forEach(g => {
      const name = g.querySelector('h3')?.firstChild?.textContent.trim() || '';
      g.classList.toggle('is-collapsed', collapsed.has(name));
      let shown = 0;
      g.querySelectorAll('.v3-piece').forEach(p => {
        const id = p.dataset.open;
        const hit = (!query || (window.__v2Search ? window.__v2Search(id, query) : norm(p.textContent).includes(query))) && (window.__v2Filter ? window.__v2Filter(id) : true);
        p.hidden = !hit; if (hit) shown++;
      });
      g.hidden = (!!query || !!window.__v2FilterOn?.()) && !shown;
      const n = g.querySelector('h3 span'); if (n) n.textContent = shown;
      if (query || window.__v2FilterOn?.()) g.classList.remove('is-collapsed');
    });
  }
  document.addEventListener('click', e => {
    const h = e.target.closest('#wardrobe .min-group h3');
    if (!h) return;
    const name = h.firstChild?.textContent.trim() || '';
    collapsed.has(name) ? collapsed.delete(name) : collapsed.add(name);
    applyGroups();
  });
  function initWardrobe() {
    const wardrobe = $('#wardrobe');
    if (!wardrobe || $('#wardSearch')) return;
    const input = document.createElement('input');
    input.id = 'wardSearch'; input.type = 'search'; input.autocomplete = 'off';
    input.placeholder = 'Cerca un capo, colore, materiale…'; input.setAttribute('aria-label', 'Cerca nei capi');
    const row = document.createElement('div'); row.className = 'v2-searchrow';
    const fb = document.createElement('button'); fb.id = 'v2FilterBtn'; fb.type = 'button'; fb.setAttribute('aria-label', 'Filtri');
    fb.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h10M18 7h2M4 17h2M10 17h10"/><circle cx="16" cy="7" r="2"/><circle cx="8" cy="17" r="2"/></svg>';
    row.append(input, fb); $('#chips')?.before(row);
    input.addEventListener('input', () => { query = norm(input.value.trim()); applyGroups(); });
    new MutationObserver(() => { if (!applying) { applying = true; applyGroups(); applying = false; } }).observe(wardrobe, { childList: true });
  }
  let applying = false;
  window.__v2Refresh = applyGroups;

  /* Lingua: nelle preferenze del Profilo (il selettore nell'header è nascosto) */
  function langCard() {
    const body = $('#profileBody');
    if (!body || $('#langCard', body)) return;
    const card = document.createElement('section');
    card.className = 'studio-card'; card.id = 'langCard';
    card.innerHTML = '<h2>Lingua</h2><div class="studio-seg" role="group" aria-label="Lingua"><button type="button" data-lang="it">Italiano</button><button type="button" data-lang="en">English</button></div>';
    body.append(card);
    const stat = document.createElement('section');
    stat.className = 'studio-card'; stat.id = 'statCard';
    stat.innerHTML = '<h2>Statistiche</h2><button type="button" class="studio-link" data-v2-go="analysis"><span><b>Utilizzo, colori e stagioni</b><small>Calcolati sui capi e sugli utilizzi registrati.</small></span><svg class="row-chev" viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"/></svg></button>';
    body.prepend(stat);
    // L'app del Play Store apre il sito con ?canale=play: lì gli aggiornamenti li fa Play.
    if (new URLSearchParams(location.search).get('canale') === 'play') sessionStorage.setItem('atelierCanale', 'play');
    if (/Android/i.test(navigator.userAgent) && sessionStorage.getItem('atelierCanale') !== 'play') body.append(appCard());
    sync();
  }
  /* Apre la schermata di aggiornamento dell'app Android; dove l'app non c'è (o è vecchia) scarica l'APK. */
  function appCard() {
    const card = document.createElement('section');
    card.className = 'studio-card'; card.id = 'appCard';
    const apk = encodeURIComponent(location.origin + '/app/Atelier.apk');
    card.innerHTML = '<h2>App</h2><a class="studio-link" style="text-decoration:none;color:inherit" href="intent://aggiorna#Intent;scheme=atelier;package=app.atelier.wardrobe;S.browser_fallback_url=' + apk + ';end"><span><b>Cerca aggiornamenti</b><small>Controlla se c’è una versione nuova.</small></span><svg class="row-chev" viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"/></svg></a>';
    card.querySelector('a').addEventListener('click', () => { navigator.serviceWorker?.getRegistration().then(r => r?.update()); });
    return card;
  }
  function sync() {
    const cur = window.atelierLanguage?.() || 'it';
    document.querySelectorAll('#langCard [data-lang]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.lang === cur)));
  }
  document.addEventListener('click', e => {
    const b = e.target.closest('#langCard [data-lang]');
    if (!b) return;
    if ((window.atelierLanguage?.() || 'it') !== b.dataset.lang) $('#atelierLanguage')?.click();
    setTimeout(sync, 0);
  });
  document.addEventListener('atelier:languagechange', sync);
  document.addEventListener('click', e => { const g = e.target.closest('[data-v2-go]'); if (g) showTab(g.dataset.v2Go); });

  /* Riquadri delle categorie in cima al Guardaroba: filtrano l'elenco dei capi */
  const CAT_FILTER = { Maglieria: 'Maglieria', Camicie: 'Camicie e T-shirt', Capispalla: 'Giacche e capispalla', Pantaloni: 'Pantaloni e jeans', Scarpe: 'Scarpe', Accessori: 'Accessori' };
  document.addEventListener('click', e => {
    const t = e.target.closest('.atelier-category[data-category]');
    if (!t) return;
    const key = CAT_FILTER[t.dataset.category];
    const chip = key && [...document.querySelectorAll('#chips [data-filter]')].find(c => c.dataset.filter === key);
    if (!chip) { toast(document.documentElement.lang === 'en' ? 'No items in this category yet' : 'Ancora nessun capo in questa categoria'); return; }
    chip.click();
    setTimeout(() => document.querySelector('#wardrobe')?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 80);
  });

  /* Filtro di categoria attivo: un'unica etichetta «Sopra ✕» sopra l'elenco (le chip sono nascoste) */
  function syncActiveFilter() {
    const pressed = document.querySelector('#chips [data-filter][aria-pressed="true"]');
    let pill = document.getElementById('v2ActiveFilter');
    if (!pressed || pressed.dataset.filter === 'Tutti') { pill?.remove(); return; }
    if (!pill) {
      pill = document.createElement('button');
      pill.id = 'v2ActiveFilter'; pill.type = 'button'; pill.className = 'chip'; pill.setAttribute('aria-pressed', 'true');
      document.querySelector('#wardrobe')?.before(pill);
    }
    const label = (pressed.firstChild?.textContent || pressed.textContent).trim();
    pill.textContent = label + '  ✕';
    pill.setAttribute('aria-label', (document.documentElement.lang === 'en' ? 'Remove filter ' : 'Rimuovi il filtro ') + label);
  }
  document.addEventListener('click', e => {
    if (e.target.closest('#v2ActiveFilter')) { document.querySelector('#chips [data-filter="Tutti"]')?.click(); }
    setTimeout(syncActiveFilter, 40);
  });
  const chipsBox = document.getElementById('chips');
  if (chipsBox) new MutationObserver(syncActiveFilter).observe(chipsBox, { subtree: true, attributes: true, attributeFilter: ['aria-pressed'], childList: true });

  /* Profilo: sezioni che si aprono una alla volta (tutto il Profilo sta in una vista) */
  document.addEventListener('click', e => {
    const h = e.target.closest('#profileBody .studio-card > h2');
    if (!h) return;
    const card = h.parentElement, open = !card.classList.contains('is-open');
    document.querySelectorAll('#profileBody .studio-card.is-open').forEach(c => c.classList.remove('is-open'));
    card.classList.toggle('is-open', open);
    h.setAttribute('aria-expanded', String(open));
    if (open) setTimeout(() => card.scrollIntoView({ block: 'nearest', behavior: 'smooth' }), 30);
  });
  new MutationObserver(() => document.querySelectorAll('#profileBody .studio-card > h2:not([role])').forEach(h => { h.setAttribute('role', 'button'); h.setAttribute('tabindex', '0'); h.setAttribute('aria-expanded', 'false'); }))
    .observe(document.getElementById('profileBody') || document.body, { childList: true });
  document.addEventListener('keydown', e => { if ((e.key === 'Enter' || e.key === ' ') && e.target.matches?.('#profileBody .studio-card > h2')) { e.preventDefault(); e.target.click(); } });

  /* Barra superiore: trasparente sopra la foto della Home, piena quando si scorre oltre */
  const onScroll = () => document.body.classList.toggle('is-scrolled', window.scrollY > window.innerHeight * 0.55);
  window.addEventListener('scroll', onScroll, { passive: true });
  onScroll();

  function init() {
    initWardrobe();
    const body = $('#profileBody');
    if (body) new MutationObserver(langCard).observe(body, { childList: true });
    langCard();
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init, { once: true }); else init();
})();
