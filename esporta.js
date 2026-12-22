// Legge l'archivio di ATELIER in questo browser e lo scarica come zip con gli stessi nomi usati su Drive.
(() => {
  const bottone = document.querySelector('#crea');
  const esito = document.querySelector('#esito');

  const TABELLA = Array.from({ length: 256 }, (_, n) => {
    for (let k = 0; k < 8; k++) n = n & 1 ? 0xedb88320 ^ (n >>> 1) : n >>> 1;
    return n >>> 0;
  });
  const crc = dati => { let c = 0xffffffff; for (const b of dati) c = TABELLA[(c ^ b) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; };
  const campi = (lunghezza, lista) => {
    const v = new DataView(new ArrayBuffer(lunghezza));
    for (const [dove, valore, byte] of lista) byte === 4 ? v.setUint32(dove, valore, true) : v.setUint16(dove, valore, true);
    return new Uint8Array(v.buffer);
  };

  // Zip senza compressione: le foto sono già JPEG.
  function zip(file) {
    const parti = [], indice = [];
    let posizione = 0;
    for (const { nome, dati } of file) {
      const n = new TextEncoder().encode(nome), somma = crc(dati);
      const testa = campi(30, [[0, 0x04034b50, 4], [4, 20], [6, 0x800], [14, somma, 4], [18, dati.length, 4], [22, dati.length, 4], [26, n.length]]);
      indice.push(campi(46, [[0, 0x02014b50, 4], [4, 20], [6, 20], [8, 0x800], [16, somma, 4], [20, dati.length, 4], [24, dati.length, 4], [28, n.length], [42, posizione, 4]]), n);
      parti.push(testa, n, dati);
      posizione += testa.length + n.length + dati.length;
    }
    const grande = indice.reduce((t, p) => t + p.length, 0);
    const fine = campi(22, [[0, 0x06054b50, 4], [8, file.length], [10, file.length], [12, grande, 4], [16, posizione, 4]]);
    return new Blob([...parti, ...indice, fine], { type: 'application/zip' });
  }

  const apri = () => new Promise((si, no) => {
    const r = indexedDB.open('atelier-v1');
    r.onsuccess = () => si(r.result);
    r.onerror = () => no(r.error);
  });
  const leggi = (db, nome) => new Promise((si, no) => {
    if (!db.objectStoreNames.contains(nome)) return si([]);
    const r = db.transaction(nome).objectStore(nome).getAll();
    r.onsuccess = () => si(r.result);
    r.onerror = () => no(r.error);
  });

  bottone.addEventListener('click', async () => {
    bottone.disabled = true;
    esito.textContent = 'Preparo il file…';
    try {
      const db = await apri();
      const [capi, look, foto] = await Promise.all(['garments', 'looks', 'photos'].map(n => leggi(db, n)));
      if (!capi.length && !look.length) {
        esito.textContent = 'In questo browser non ci sono capi. Apri questa pagina nello stesso browser in cui usavi ATELIER.';
        return;
      }
      const testo = o => new TextEncoder().encode(JSON.stringify(o));
      const file = [
        ...capi.map(({ img, ...c }) => ({ nome: 'ATELIER/Guardaroba/garment-' + c.id + '.json', dati: testo(c) })),
        ...look.map(l => ({ nome: 'ATELIER/Looks/look-' + l.id + '.json', dati: testo(l) }))
      ];
      for (const f of foto) {
        if (f.blob) file.push({ nome: 'ATELIER/Foto/photo-' + f.id + '.jpg', dati: new Uint8Array(await f.blob.arrayBuffer()) });
      }
      const a = document.createElement('a');
      a.href = URL.createObjectURL(zip(file));
      a.download = 'atelier-capi.zip';
      a.click();
      esito.textContent = 'Fatto: ' + capi.length + ' capi e ' + look.length + ' look. Il file atelier-capi.zip è nei Download.';
    } catch {
      esito.textContent = 'Non sono riuscito a leggere l’archivio. Riprova.';
    } finally {
      bottone.disabled = false;
    }
  });
})();
