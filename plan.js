/* ATELIER — pianificazione: domani, prossimi giorni, cosa manca nel guardaroba (usa le funzioni di app.js) */

const PLAN_DAYS = 7; // da domani
let plans = new Map(); // data (AAAA-MM-GG) → piano del giorno
let plansSig = '';
let plansRepeat = false; // con i capi attuali non bastano combinazioni diverse per tutti i giorni

// Il «nucleo» di un outfit (sopra, pantaloni, scarpe): due giorni con lo stesso nucleo hanno lo stesso outfit
const CORE_CATS = ['Maglieria', 'Camicie e T-shirt', 'Pantaloni e jeans', 'Scarpe'];
const coreOf = (ids, byId) => new Set(ids.filter(id => byId.has(id) && CORE_CATS.includes(catOf(byId.get(id)))));
const coreOverlap = (a, b) => [...a].filter(id => b.has(id)).length;
const sameCore = (a, b) => a.size === b.size && coreOverlap(a, b) === a.size;

// Tra più proposte sceglie quella che non ripete un outfit già scelto e che cambia di più rispetto ai giorni vicini
function distinctOutfit(garments, tags, others, near) {
  const byId = new Map(garments.map(g => [g.id, g]));
  let best = null;
  for (let i = 0; i < 60; i++) {
    const o = generateOutfit(garments, tags);
    if (o.missing) return o;
    const core = coreOf(o.ids, byId);
    const score = (others.some(c => sameCore(c, core)) ? 1000 : 0) +
      near.reduce((n, c) => n + coreOverlap(c, core), 0) * 10 +
      others.reduce((n, c) => n + coreOverlap(c, core), 0);
    if (!best || score < best.score) best = { o, score };
    if (score === 0) break;
  }
  return best.o;
}

const dayKey = offset => { const d = new Date(); d.setDate(d.getDate() + offset); return ymd(d); };
const dayLabel = key => cap(new Date(key + 'T12:00:00').toLocaleDateString(appLocale(), { weekday: 'long', day: 'numeric', month: 'long' }));

// Piano di un giorno: occasioni, fasi (lavoro / dopo il lavoro), meteo previsto e outfit
// Gli outfit sono composti solo da capi attualmente disponibili: nessuna disponibilità futura presunta.
function buildPlan(offset, garments, avoid, others = [], near = []) {
  const key = dayKey(offset);
  garments = garments.filter(g => !washing(g));
  const events = eventsOnDay(allEvents, key);
  const matched = dayOccasions(events);
  const phases = dayPhases(matched);
  const tags = uniqueTags((phases ? matched.filter(m => !phases.afterEvents.has(m.ev)) : matched).map(m => m.occ));
  const wx = weekWx[offset] || null;
  const savedWx = wxNow;
  wxNow = wx ? wxProfile(wx) : null;
  avoidIds = avoid;
  let outfit, after = null;
  try {
    outfit = distinctOutfit(garments, tags, others, near);
    if (!outfit.missing && phases) after = deriveOutfit(garments, outfit.ids, phases.afterTags);
  } finally {
    wxNow = savedWx;
    avoidIds = new Set();
  }
  return { key, offset, events, matched, phases, tags, wx, outfit, after };
}

function idsOfPlan(p) {
  return p.outfit.missing ? [] : [...p.outfit.ids, ...(p.after?.ids || [])];
}

// Genera i piani solo se cambiano capi, eventi o meteo, così non si rimescolano a ogni aggiornamento
function ensurePlans(garments) {
  const sig = garments.map(g => g.id + ':' + (washing(g) ? 'lavatrice' : 'pronto')).join(',') + '|' + JSON.stringify(allEvents) + '|' + JSON.stringify(weekWx);
  if (sig === plansSig && plans.size) return;
  plansSig = sig;
  plans = new Map();
  const used = new Set();
  const byId = new Map(garments.map(g => [g.id, g]));
  // Anche l'outfit di oggi conta: domani non lo ripete
  const cores = typeof idea !== 'undefined' && idea?.ids && !idea.missing ? [coreOf(idea.ids, byId)] : [];
  for (let o = 1; o <= PLAN_DAYS; o++) {
    const p = buildPlan(o, garments, new Set(used), cores, cores.slice(-1));
    plans.set(p.key, p);
    idsOfPlan(p).forEach(id => used.add(id));
    if (!p.outfit.missing) cores.push(coreOf(p.outfit.ids, byId));
  }
  reviveForgotten(garments);
  plansRepeat = checkRepeats(byId);
}

// Capi fermi da tempo: ogni settimana almeno uno (fino a due) rientra in un outfit dove ci sta bene
const IDLE_DAYS = 45;
const SLOT_CATS = { ...SLOTS, outer: ['Giacche e capispalla'] };

function reviveForgotten(garments) {
  const inPlans = new Set([...plans.values()].flatMap(idsOfPlan));
  const idle = garments.filter(g => !washing(g) && (idleDays(g) ?? 0) >= IDLE_DAYS && !inPlans.has(g.id))
    .sort((a, b) => idleDays(b) - idleDays(a));
  const byId = new Map(garments.map(g => [g.id, g]));
  let done = 0;
  for (const g of idle) {
    if (done >= 2) break;
    const slot = Object.keys(SLOT_CATS).find(s => SLOT_CATS[s].includes(catOf(g)));
    if (!slot) continue;
    const savedWx = wxNow;
    let target = null, at = -1;
    try {
      for (const p of plans.values()) {
        if (p.outfit.missing || p.revived) continue;
        const i = p.outfit.ids.findIndex(id => SLOT_CATS[slot].includes(catOf(byId.get(id))));
        if (i < 0) continue;
        wxNow = p.wx ? wxProfile(p.wx) : null;
        if (seasonFit(g) > 0 && styleFit(g, p.tags) >= 1) { target = p; at = i; break; }
      }
    } finally { wxNow = savedWx; }
    if (!target) continue;
    target.outfit.ids[at] = g.id;
    target.revived = { id: g.id, days: idleDays(g) };
    if (target.phases) {
      const prev = wxNow;
      wxNow = target.wx ? wxProfile(target.wx) : null;
      try { target.after = deriveOutfit(garments, target.outfit.ids, target.phases.afterTags); } finally { wxNow = prev; }
    }
    done++;
  }
}

function checkRepeats(byId) {
  const cores = [...plans.values()].filter(p => !p.outfit.missing).map(p => coreOf(p.outfit.ids, byId));
  return cores.some((c, i) => cores.slice(i + 1).some(d => sameCore(c, d)));
}

function planStrip(ids, byId) {
  return '<div class="strip">' + ids.map((id, i) => {
    const g = byId.get(id);
    return '<figure style="--i:' + i + '">' + photoHtml(id, 'strip-img fade', g.tipo || 'Capo') + (photoSrc(id) ? '<figcaption>' + esc(g.tipo || 'Capo') + '</figcaption>' : '') + '</figure>';
  }).join('') + '</div>';
}

const planNames = (ids, byId) => ids.map(id => (byId.get(id).tipo || 'capo').toLowerCase()).join(', ');

// Capi del piano ancora in lavatrice: vanno lavati prima di quel giorno
function washWarning(p, byId, when) {
  const dirty = [...new Set(idsOfPlan(p))].filter(id => byId.get(id) && washing(byId.get(id)));
  return dirty.length ? '<p class="warn">In lavatrice: ' + esc(planNames(dirty, byId)) + '. Lavali ' + esc(when) + '.</p>' : '';
}

function planOutfitsHtml(p, byId, when) {
  if (p.outfit.missing) return '<p class="muted">Per comporre un outfit servono ' + esc(p.outfit.missing.join(', ')) + '.</p>';
  let html = '';
  if (p.phases) html += '<p class="phase">Per il lavoro' + (p.phases.workEnd ? ', fino alle ' + hhmm(p.phases.workEnd) : '') + '</p>';
  html += planStrip(p.outfit.ids, byId);
  if (p.outfit.warn) html += '<p class="warn">' + esc(p.outfit.warn) + '</p>';
  if (p.revived && byId.get(p.revived.id)) html += '<p class="small">Rispolvero: ' + esc((byId.get(p.revived.id).tipo || 'capo').toLowerCase()) + ', fermo da ' + p.revived.days + ' giorni.</p>';
  if (p.after) {
    const nx = p.phases.next;
    html += '<div class="phase-block"><h4>Dopo il lavoro</h4><p class="phase">' + esc(nx.title) + (nx.manual ? '' : ', ' + esc(eventTime(nx))) + '</p>' +
      (p.after.same
        ? '<p class="small">Puoi tenere lo stesso outfit: non hai altri capi adatti da cambiare.</p>'
        : '<p class="small">Tieni ' + esc(planNames(p.after.kept, byId)) + '; cambia con ' + esc(planNames(p.after.changed, byId)) + '.</p>' + planStrip(p.after.ids, byId)) +
      '</div>';
  }
  return html + washWarning(p, byId, when);
}

function firstEventLine(p) {
  const timed = p.events.filter(e => !e.manual && !e.allDay);
  const first = timed[0];
  if (first) return first.title + ', alle ' + eventTime(first);
  const day = p.events[0];
  return day ? day.title : 'Nessun impegno';
}

function renderTomorrow(byId) {
  const box = $('#tomorrow');
  const p = plans.get(dayKey(1));
  box.classList.toggle('hidden', !p || allEvents === null);
  if (!p || allEvents === null) return;
  box.innerHTML = '<h2>Domani</h2><p class="phase">' + esc(firstEventLine(p)) + '</p>' +
    (p.wx ? '<p class="small">Meteo: ' + esc(wxText(p.wx)) + '</p>' : '') +
    planOutfitsHtml(p, byId, 'entro stasera') +
    '<div class="actions"><button class="btn secondary" data-regen="' + p.key + '">Altro look</button>' +
    '<button class="btn secondary" data-go="week">Vedi i prossimi giorni</button></div>';
}

function dayCardHtml(p, byId) {
  const labels = new Map();
  for (const m of p.matched) labels.set(m.ev, [...(labels.get(m.ev) || []), m.occ.tag]);
  const list = p.events.length
    ? '<ul class="agenda-list">' + p.events.map(ev => '<li><span class="time">' + esc(eventTime(ev)) + '</span><span>' + esc(ev.title) + '</span>' +
        (labels.has(ev) ? '<span class="occ">' + esc(labels.get(ev).join(', ')) + '</span>' : '') + '</li>').join('') + '</ul>'
    : '<p class="small">Nessun impegno.</p>';
  return '<article class="idea-card day-card"><h3>' + esc(dayLabel(p.key)) + '</h3>' +
    (p.wx ? '<p class="small">Meteo: ' + esc(wxText(p.wx)) + '</p>' : '') + list +
    planOutfitsHtml(p, byId, 'prima di ' + new Date(p.key + 'T12:00:00').toLocaleDateString('it-IT', { weekday: 'long' })) +
    '<div class="actions"><button class="btn secondary" data-regen="' + p.key + '">Altro look</button></div></article>';
}

function renderWeek(byId) {
  let html = '';
  if (allEvents === null) {
    html += '<p class="muted">Collega Google Calendar (dalla sezione «Home») per avere gli outfit in base ai tuoi impegni. Intanto ecco un\'idea per ogni giorno.</p>';
  }
  if (!place) html += '<p class="small">Indica dove sei in «Home» per tener conto anche del meteo.</p>';
  html += [...plans.values()].map(p => dayCardHtml(p, byId)).join('');
  $('#weekList').innerHTML = html;
}

/* ---------- Cosa manca nel guardaroba ---------- */

const SHOES_FORMAL = startsWith(['mocassin', 'stringat', 'derby', 'oxford', 'loafer', 'chelsea', 'francesin']);
const SHOES_CASUAL = startsWith(['sneaker', 'ginnastica', 'running', 'tela\\b', 'converse', 'vans']);

function wardrobeGaps(garments) {
  const by = c => garments.filter(g => catOf(g) === c);
  const txt = g => [g.tipo, g.materiale, g.compatibilita].filter(Boolean).join(' ').toLowerCase();
  const tops = [...by('Maglieria'), ...by('Camicie e T-shirt')];
  const bottoms = by('Pantaloni e jeans');
  const shoes = by('Scarpe');
  const outers = by('Giacche e capispalla');
  const out = [];
  const few = (n, min, what, hint) => { if (n < min) out.push('Hai ' + n + ' ' + what + ': ' + hint); };
  few(tops.length, 5, tops.length === 1 ? 'capo sopra (maglieria, camicie, t-shirt)' : 'capi sopra (maglieria, camicie, t-shirt)', 'per cinque giorni senza ripetizioni ne servono almeno 5.');
  few(bottoms.length, 3, bottoms.length === 1 ? 'paio di pantaloni o jeans' : 'pantaloni o jeans', 'con più alternative avresti più combinazioni.');
  few(shoes.length, 3, shoes.length === 1 ? 'paio di scarpe' : 'paia di scarpe', 'con più scelte copriresti meglio lavoro e tempo libero.');
  few(outers.length, 2, outers.length === 1 ? 'capospalla' : 'capispalla', 'uno leggero e uno più caldo ti darebbero più combinazioni.');
  if (shoes.length && !shoes.some(g => SHOES_FORMAL.test(txt(g)))) out.push('Non hai scarpe da lavoro sobrie (mocassini, stringate, derby): per i giorni in ufficio sono la base.');
  if (shoes.length && !shoes.some(g => SHOES_CASUAL.test(txt(g)))) out.push('Non hai sneakers: servono per il dopo lavoro e il tempo libero.');
  const sober = [...tops, ...bottoms].filter(g => garmentStyle(g) === 'sobrio').length;
  if (tops.length + bottoms.length >= 4 && sober < 3) out.push('Per il lavoro (sartoriale sobrio e autorevole) hai solo ' + sober + ' capi tra sopra e pantaloni: qualcuno in più renderebbe più facili i look da lavoro.');
  const retro = garments.filter(g => garmentStyle(g) === 'retro').length;
  if (garments.length >= 6 && retro < 2) out.push('Per il tempo libero (rétro, più espressivo) hai solo ' + retro + ' capi con carattere: qualcuno in più darebbe più varietà al tempo libero.');
  return out;
}

function renderGaps(garments) {
  const box = $('#gaps');
  box.classList.toggle('hidden', garments.length < 3);
  if (garments.length < 3) return;
  const gaps = wardrobeGaps(garments);
  box.innerHTML = '<h2>Come ampliare le combinazioni</h2>' + (gaps.length
    ? '<ul class="gaps">' + gaps.map(g => '<li>' + esc(g) + '</li>').join('') + '</ul>'
    : '<p class="small">Il guardaroba è ben bilanciato per il tuo stile.</p>');
}

function renderPlans(garments) {
  renderGaps(garments);
  if (!garments.length) {
    $('#tomorrow').classList.add('hidden');
    $('#weekList').innerHTML = '<p class="muted">Aggiungi dei capi per avere un outfit per ogni giorno.</p>';
    return;
  }
  ensurePlans(garments);
  const byId = new Map(garments.map(g => [g.id, g]));
  renderTomorrow(byId);
  renderWeek(byId);
}

async function regeneratePlan(key) {
  const garments = await all();
  const p0 = plans.get(key);
  if (!p0) return;
  const avoid = new Set();
  for (const [k, p] of plans) if (k !== key) idsOfPlan(p).forEach(id => avoid.add(id));
  const byId = new Map(garments.map(g => [g.id, g]));
  // «Cambia outfit» propone un outfit diverso da quello attuale e da tutti gli altri giorni
  const others = [...plans.values()].filter(p => !p.outfit.missing).map(p => coreOf(p.outfit.ids, byId));
  const near = [plans.get(dayKey(p0.offset - 1)), plans.get(dayKey(p0.offset + 1))].filter(p => p && !p.outfit.missing).map(p => coreOf(p.outfit.ids, byId));
  plans.set(key, buildPlan(p0.offset, garments, avoid, others, near));
  plansRepeat = checkRepeats(byId);
  renderPlans(garments);
  revealImages();
}

document.addEventListener('click', e => {
  const regen = e.target.closest('[data-regen]');
  if (regen) regeneratePlan(regen.dataset.regen);
  if (e.target.closest('[data-go=week]')) showTab('week');
});
