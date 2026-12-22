import json,sys
capi=[("a","Maglieria","Maglione intrecciato bordeaux","knit-bordeaux"),("b","Camicie e T-shirt","Camicia grigio-blu","shirt-slate-blue"),
("c","Pantaloni e jeans","Jeans azzurro chiaro","denim-light-blue"),("d","Maglieria","Maglione lilla","knit-lilac"),
("e","Pantaloni e jeans","Gurkha sabbia","gurkha-sand"),("f","Scarpe","Mocassini neri","leather-loafers"),("g","Scarpe","Sneakers panna","sneakers-cream")]
json.dump({"capi":[{"id":i,"categoria":c,"tipo":t,"colore":t.split()[-1],"stagione":"Autunno","createdAt":n,"updatedAt":n,"indossato":["2026-12-20"] if i in "af" else []} for n,(i,c,t,_) in enumerate(capi)],
"look":[{"id":"l1","nome":"Lilac & Gurkha","capi":["d","e","g"]},{"id":"l2","nome":"Burgundy Denim","capi":["a","c","f"]}]},open(".prova/guardaroba.json","w"))
open(".prova/foto.txt","w").write("\n".join(f"{i} {f}" for i,_,_,f in capi)+"\n")
