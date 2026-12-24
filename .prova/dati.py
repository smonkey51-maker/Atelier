# Guardaroba finto per le schermate: tinte unite al posto delle foto.
import json, os, struct, zlib
def pezzo(t, d): return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
def tinta_unita(f, tinta, l=600, a=650):
    riga = b'\0' + bytes.fromhex(tinta[1:]) * l
    open(f, 'wb').write(b'\x89PNG\r\n\x1a\n' + pezzo(b'IHDR', struct.pack('>IIBBBBB', l, a, 8, 2, 0, 0, 0)) + pezzo(b'IDAT', zlib.compress(riga * a)) + pezzo(b'IEND', b''))
os.makedirs('.prova/out', exist_ok=True)
tipi = [('Maglieria','Maglione'),('Camicie e T-shirt','Camicia'),('Pantaloni e jeans','Pantaloni'),('Scarpe','Stivaletti'),('Giacche e capispalla','Cappotto'),('Accessori','Sciarpa')]
colori = [('Blu','#2b4a6f'),('Panna','#e8dcc4'),('Grigio','#777777'),('Marrone','#6b4a32'),('Verde','#3f5a45'),('Nero','#222222')]
capi = []
for i in range(1, 13):
    cat, tipo = tipi[(i - 1) % 6]; colore, tinta = colori[(i + i // 6) % 6]
    capi.append({'id': f'c{i}', 'categoria': cat, 'tipo': tipo, 'colore': colore, 'materiale': 'Lana', 'stagione': 'Inverno', 'indossato': ['2026-12-10'] * (i % 4)})
    tinta_unita('.prova/out/c%d.jpg' % i, tinta)
look = [{'id': 'l1', 'nome': 'Ufficio', 'capi': ['c1', 'c3', 'c4']}, {'id': 'l2', 'nome': 'Sabato', 'capi': ['c2', 'c5', 'c6']}]
json.dump({'capi': capi, 'look': look}, open('.prova/out/guardaroba.json', 'w'))
