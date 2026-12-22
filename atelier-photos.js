/* ATELIER — scontorno delle foto già salvate, con ripristino degli originali.
   Card in Profilo: la conversione usa atelier-cutout.js; gli originali restano nel campo originalBlob. */
(() => {
  'use strict';
  const setStatus = t => { const el = document.getElementById('photoStatus'); if (el) el.textContent = t; };

  async function convertPhotos() {
    const rows = await all('photos');
    let n = 0;
    for (let i = 0; i < rows.length; i++) {
      const e = rows[i];
      if (!e.blob || e.originalBlob) continue;
      setStatus('Scontorno ' + (i + 1) + ' di ' + rows.length + '…');
      try {
        const c = await window.atelierCutout?.(e.blob);
        if (!c) continue;
        await put({ ...e, blob: c, originalBlob: e.blob, at: Date.now() }, 'photos');
        forgetPhoto(e.id); n++;
      } catch { /* l'originale resta invariato */ }
    }
    await renderAll();
    setStatus(n ? n + ' foto scontornate. Gli originali sono conservati su questo dispositivo.' : 'Nessuna foto con sfondo uniforme da scontornare.');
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
    setStatus(n ? n + ' foto ripristinate.' : 'Non ci sono fotografie da ripristinare.');
    if (n) await window.atelierDriveSync?.();
  }

  function mountCard() {
    const body = document.getElementById('profileBody');
    if (!body || document.getElementById('photoCard')) return;
    const card = document.createElement('section');
    card.id = 'photoCard';
    card.className = 'studio-card';
    card.innerHTML = '<h3>Foto dei capi</h3>' +
      '<div class="studio-row"><button type="button" class="secondary" data-photo-action="cut">Scontorna foto esistenti</button>' +
      '<button type="button" class="secondary" data-photo-action="restore">Ripristina originali</button></div>' +
      '<p class="small" id="photoStatus" role="status"></p>';
    body.appendChild(card);
  }

  document.addEventListener('click', async e => {
    const b = e.target.closest('[data-photo-action]');
    if (!b) return;
    b.disabled = true;
    try {
      if (b.dataset.photoAction === 'cut') await convertPhotos(); else await restorePhotos();
    } finally { b.disabled = false; }
  });

  // La card va ricreata a ogni apertura: renderProfile sostituisce il contenuto di #profileBody.
  const baseShowTab = showTab;
  showTab = function (name) {
    baseShowTab(name);
    if (name === 'profile') setTimeout(mountCard, 0);
  };
})();
