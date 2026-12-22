// ATELIER · Android 16: anima il cambio di sezione. Guarda quale sezione diventa visibile,
// così vale per tutte le strade che la aprono (barra, pulsanti, frecce indietro).
(() => {
  const main = document.querySelector('main');
  if (!main || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  const ordine = ['today', 'wardrobe', 'add', 'looks', 'analysis', 'week', 'profile', 'diary'];
  const visibile = () => ordine.find(v => {
    const s = document.getElementById('view-' + v);
    return s && !s.classList.contains('hidden') && getComputedStyle(s).display !== 'none';
  });
  let attuale = visibile();

  const anima = (el, classe) => {
    el.classList.add(classe);
    el.addEventListener('animationend', function fine(e) {
      if (e.target !== el) return;
      el.classList.remove(classe);
      el.removeEventListener('animationend', fine);
    });
  };

  new MutationObserver(() => {
    const nuova = visibile();
    if (!nuova || nuova === attuale) return;
    const avanti = ordine.indexOf(nuova) > ordine.indexOf(attuale);
    attuale = nuova;
    const sezione = document.getElementById('view-' + nuova);
    anima(sezione, avanti ? 'entra-destra' : 'entra-sinistra');
    sezione.querySelectorAll('.idea-card, .view-head, .look, .card').forEach((el, i) => {
      if (i > 7) return;
      el.style.setProperty('--ritardo', `${60 + i * 45}ms`);
      anima(el, 'entra-scheda');
    });
  }).observe(main, { subtree: true, attributes: true, attributeFilter: ['class'] });
})();
