# Guardaroba finto: sagome disegnate. I capi 1 e 3 hanno solo la foto, gli altri anche il ritaglio.
import json, os, time, datetime
from PIL import Image, ImageDraw
os.makedirs('.prova/out', exist_ok=True)
def sagoma(cat, tinta):
    i = Image.new('RGBA', (600, 720), (0,0,0,0)); d = ImageDraw.Draw(i)
    if cat in ('Maglieria', 'Camicie e T-shirt', 'Giacche e capispalla'):
        giu = 700 if cat.startswith('Gia') else 600
        d.polygon([(200,60),(400,60),(560,170),(590,500),(500,510),(460,260),(460,giu),(140,giu),(140,260),(100,510),(10,500),(40,170)], fill=tinta)
        d.ellipse((230,20,370,110), fill=(0,0,0,0))
        if cat != 'Maglieria': d.line([(300,110),(300,giu)], fill='#00000060', width=6)
    elif cat.startswith('Pan'): d.polygon([(170,20),(430,20),(480,700),(340,700),(300,240),(260,700),(120,700)], fill=tinta)
    elif cat == 'Scarpe':
        for y in (80,380): d.rounded_rectangle((60,y+60,560,y+200), 70, fill=tinta); d.rounded_rectangle((60,y,260,y+160), 40, fill=tinta); d.rectangle((70,y+190,550,y+215), fill='#ddd')
    else: d.rounded_rectangle((60,280,540,360), 30, fill=tinta); d.rectangle((60,270,130,370), fill='#c5a066')
    return i
tipi = [('Maglieria','Maglione'),('Camicie e T-shirt','Camicia'),('Pantaloni e jeans','Pantaloni'),('Scarpe','Stivaletti'),('Giacche e capispalla','Cappotto'),('Accessori','Cintura')]
colori = [('Blu','#2b4a6f'),('Panna','#cdbb95'),('Grigio','#777777'),('Marrone','#6b4a32'),('Verde','#3f5a45'),('Nero','#222222')]
occ = ['Lavoro', 'Serata, cena', 'Casual, weekend']
capi = []
for i in range(1, 19):
    cat, tipo = tipi[(i-1) % 6]; colore, tinta = colori[(i + i//6) % 6]
    capi.append({'id': f'c{i}', 'categoria': cat, 'tipo': tipo, 'colore': colore, 'materiale': 'Lana', 'stagione': 'Inverno', 'occasioni': occ[i % 3], 'indossato': ['2026-11-10'] * (i % 4)})
    s = sagoma(cat, tinta); f = Image.new('RGB', (900, 1100), '#b9a58c'); d = ImageDraw.Draw(f)
    if i % 3 == 1:
        for y in range(0, 1100, 90): d.line([(0,y),(900,y)], fill='#a08b70', width=5)
    f.paste(s, (150,190), s); f.save(f'.prova/out/c{i}.jpg')
    if i not in (1, 3): s.crop(s.getbbox()).save(f'.prova/out/c{i}-ritaglio.webp')
look = [{'id': 'l1', 'nome': 'Ufficio', 'capi': ['c1','c3','c4']}, {'id': 'l2', 'nome': 'Sabato', 'capi': ['c2','c9','c10'], 'posizioni': {'c2': {'x': .5, 'y': .3, 'scala': .6}, 'c9': {'x': .5, 'y': .7, 'scala': .5}, 'c10': {'x': .2, 'y': .85, 'scala': .3}}}]
json.dump({'capi': capi, 'look': look}, open('.prova/out/guardaroba.json', 'w'))
