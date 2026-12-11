# Verificador de diseño. Lee el modelo declarado y las filas publicadas.
# No importa el generador ni usa sus proyecciones para calcular el universo.
import csv, json, math
from pathlib import Path
from itertools import product

p = Path(__file__).resolve().parent
modelos = json.loads((p/"factores.json").read_text(encoding="utf-8"))
res = []
detalle = []
for nombre, m in modelos.items():
    dims = list(m["factors"].items())
    legales = []
    for valores in product(*(niveles for _, niveles in dims)):
        candidato = dict(zip(m["factors"], valores))
        if not any(regla.items() <= candidato.items() for regla in m["exclude"]):
            legales.append(candidato)
    with (p/(nombre+".csv")).open(encoding="utf-8", newline="") as stream:
        filas = list(csv.DictReader(stream))
    vistas = [{k: f[k] for k,_ in dims} for f in filas]
    ids = [f["ID"] for f in filas]
    assert len(set(ids)) == len(filas) and len({tuple(x.items()) for x in vistas}) == len(filas)
    assert all(f["Oráculo"] and f["Estado"]=="Pendiente" for f in filas)
    assert all(v in legales for v in vistas)
    n = nc = q = qc = 0
    usados = []
    for i, (k, niveles) in enumerate(dims):
        for v in niveles:
            if any(row[k] == v for row in legales):
                n += 1
                hits = [f["ID"] for f in filas if f[k] == v]
                nc += bool(hits)
                detalle.append((nombre, k, v, " ".join(hits)))
        for kk, nn in dims[i+1:]:
            for a in niveles:
                for b in nn:
                    if any(row[k] == a and row[kk] == b for row in legales):
                        q += 1
                        qc += any(row[k] == a and row[kk] == b for row in vistas)
    bruto = math.prod(len(v) for _,v in dims)
    res.append([nombre, bruto, bruto-len(legales), len(legales),len(filas), n,nc,q,qc,q-qc])
    assert n == nc and q == qc, nombre
(p/"resumen-matrices.json").write_text(json.dumps(res,ensure_ascii=False,indent=2),encoding="utf-8")
with (p/"Each-Use.tsv").open("w",encoding="utf-8",newline="") as f:
    w=csv.writer(f,delimiter="\t",lineterminator="\n")
    w.writerow(["Familia","Factor","Nivel factible","Filas testigo"])
    w.writerows(detalle)

def tabla(filas):
    return "\n".join("| "+" | ".join(str(x).replace("|","\\|") for x in f)+" |" for f in filas)
cab = ["Familia","Producto","Excluidas","Factibles","Filas","Niveles","Niveles cubiertos","Pares","Pares cubiertos","Pendientes"]
out = ["# CU18 · Each-Use y Pairwise", "",
       "Verificación matemática de diseño. Las filas están pendientes de JUnit. El producto incluye todas las elecciones independientes; las exclusiones son la unión de las condiciones de cada familia.", "",
       tabla([cab,["---"]*len(cab),*res]), "",
       "El verificador reconstruye el producto factible desde factores.json, comprueba que las filas CSV son legales y verifica cada nivel y par por búsquedas independientes. Each-Use.tsv identifica sus filas testigo. Los CSV conservan el oráculo y estado por fila."]
for nombre,m in modelos.items():
    out.extend(["", "## "+nombre, "", m["notes"], "",
                tabla([["Factor","Niveles"],["---","---"],*[(k,", ".join(v)) for k,v in m["factors"].items()]]), "",
                "Restricciones exactas en factores.json. Cada objeto de exclude es una conjunción prohibida, y la lista representa su unión."])
    with (p/(nombre+".csv")).open(encoding="utf-8",newline="") as f:
        filas=list(csv.reader(f))
    out.extend(["",tabla([filas[0],["---"]*len(filas[0]),*filas[1:]])])
informe = p/"Matrices-Each-Use-Pairwise.md"
marca = "## Montaje previsto por familia"
anterior = informe.read_text(encoding="utf-8") if informe.exists() else ""
anexo = anterior.partition(marca)
if anexo[1]:
    out.extend(["", anexo[1]+anexo[2].rstrip()])
informe.write_text("\n".join(out)+"\n",encoding="utf-8")
for r in res: print(*r)
