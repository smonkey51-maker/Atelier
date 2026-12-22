// ATELIER · Android 16: fa scorrere la pillola della barra e anima il cambio di sezione.
// Guarda solo le classi delle sezioni e la voce scelta, così non pesa mentre le immagini caricano.
(() => {
  const barra = document.querySelector('.tabs');
  const ordine = ['today', 'wardrobe', 'add', 'looks', 'analysis', 'week', 'profile', 'diary'];
  const sezioni = ordine.map(v => document.getElementById('view-' + v)).filter(Boolean);

  if (barra) {
    const pillola = () => {
      const voci = [...barra.querySelectorAll('.tab')].filter(t => !t.hidden && !t.classList.contains('hidden'));
      const i = voci.findIndex(t => t.getAttribute('aria-selected') === 'true');
      barra.style.setProperty('--n', voci.length);
      barra.style.setProperty('--pillola', i < 0 ? 0 : 1);
      if (i >= 0) barra.style.setProperty('--i', i);
    };
    new MutationObserver(pillola).observe(barra, { subtree: true, childList: true, attributes: true, attributeFilter: ['aria-selected', 'class', 'hidden'] });
    pillola();
  }

  if (matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  const visibile = () => sezioni.find(s => !s.classList.contains('hidden'));
  let attuale = visibile();
  const osserva = new MutationObserver(() => {
    const nuova = visibile();
    if (!nuova || nuova === attuale) return;
    const classe = sezioni.indexOf(nuova) > sezioni.indexOf(attuale) ? 'entra-destra' : 'entra-sinistra';
    attuale = nuova;
    nuova.classList.add(classe);
    nuova.addEventListener('animationend', function fine(e) {
      if (e.target !== nuova) return;
      nuova.classList.remove(classe);
      nuova.removeEventListener('animationend', fine);
    });
  });
  sezioni.forEach(s => osserva.observe(s, { attributes: true, attributeFilter: ['class'] }));
})();
