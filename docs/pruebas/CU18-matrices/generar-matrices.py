import csv, json
from itertools import product, combinations
from pathlib import Path

here = Path(__file__).resolve().parent
spec = json.loads((here / "factores.json").read_text(encoding="utf-8"))
role_for = dict(zip(("01C","01G","06","12C","18C","17C"), ("PAC","PAC","MED","ADM","ADMIN","ADMIN")))

def oracle(f, x):
    if f == "PW-A":
        if x["sesion"] != "vigente" or x["actor"] != "ADMIN": return "ACCESO_DENEGADO; sin exposición ni escritura"
        return "lista de usuarios autorizada" if x["operacion"] == "consulta" else "SIN_CAMBIO; actividad renovada"
    if f == "PW-R":
        if x["actor"] == "propio" or x["cuenta"] == "deshabilitada": return "CAMBIO_NO_PERMITIDO; estado intacto"
        if x["origen"] == x["destino"]: return "SIN_CAMBIO; misma revisión y sesiones"
        if x["vinculo"] == "ausente": return "CAMBIO_NO_PERMITIDO; estado intacto"
        return "CAMBIO_APLICADO; rol destino, r+1; revoca solo al objetivo"
    if f == "PW-P":
        if x["actor"] != "ADMIN": return "ACCESO_DENEGADO; estado intacto"
        if x["rol"] != "PAC" or x["permiso"] not in ("01C","01G") or role_for[x["permiso"]] != x["rol"]:
            return "CAMBIO_NO_PERMITIDO; estado intacto"
        if (x["operacion"] == "conceder") == (x["presencia"] == "si"):
            return "SIN_CAMBIO; misma revisión y sesiones"
        if x["revision"] != "vigente": return "CONFLICTO; estado intacto"
        return "CAMBIO_APLICADO; r+1; revoca todo PAC"
    if f == "PW-V":
        if x["revision"] == "-1": return "ENTRADA_INVALIDA; estado intacto"
        if x["estado"] == "repetido": return "SIN_CAMBIO; r=1, sin revocación, renueva actor"
        if x["revision"] != "1": return "CONFLICTO; r=1 y referencias conservadas"
        return "CAMBIO_APLICADO; r=2 y revocación correspondiente"
    if f == "PW-C":
        if x["referencia"] == "revocada": return "SESION_INVALIDA; dominio intacto"
        op, estado = x["operacion"], x["estado"]
        if x["consulta"] == "no" or (op != "Q" and x["gestion"] == "no"):
            return "ACCESO_DENEGADO; sesión vigente, dominio intacto"
        if op == "Q": return "lista de citas propias, sin filas ajenas"
        if op == "S" and x["motivo"] == "invalido": return "IllegalArgumentException; dominio intacto"
        if x["objetivo"] != "propia": return "false neutro; dominio intacto"
        cambio = {"F":({"P"}, "CONFIRMADA"),"S":({"P","C"},"CAMBIO_SOLICITADO"),"X":({"P","C","K"},"CANCELADA")}
        admitidos, destino = cambio[op]
        return "true; " + destino if estado in admitidos else "false; estado y dominio intactos"
    contexto, fase, respuesta = x["contexto"], x["etapa"], x["respuesta"]
    if contexto in ("sesion-anterior","trabajador-reemplazado"):
        return "descarta efectos del trabajador anterior; sesión nueva intacta"
    if contexto in ("misma-inactiva","misma-reentrada"):
        pista = ("conserva bloqueo de gestión" if fase == "mutacion" and respuesta == "acceso-denegado"
                 else "sin efecto visual del trabajador obsoleto")
        return pista + ("; consulta fresca, sin reintentar escritura" if contexto == "misma-reentrada" else "; vista limpia")
    prefijo = "conserva confirmación; " if fase == "refresco-tras-exito" else ""
    if respuesta == "sesion-invalida":
        return prefijo + "cierra solo contexto vigente; ninguna repetición"
    if respuesta == "tecnico":
        return prefijo + "aviso técnico; sesión intacta, ninguna repetición"
    if respuesta == "acceso-denegado":
        return prefijo + ("bloquea gestión, conserva sesión y lectura" if fase == "mutacion"
                          else "limpia filas y selección, conserva sesión")
    return prefijo + ("aplica listado de la sesión" if fase != "mutacion" else "muestra resultado confirmado y su refresco")

def tokens(row):
    return {(i, row[i]) for i in range(len(row))} | {
        (i, row[i], j, row[j]) for i, j in combinations(range(len(row)), 2)}

for fam, d in spec.items():
    keys = list(d["factors"])
    filas = [r for r in product(*(d["factors"][k] for k in keys))
             if not any(all(r[keys.index(k)] == v for k,v in e.items()) for e in d["exclude"])]
    candidatos = [(r, tokens(r)) for r in filas]
    pendiente = set().union(*(t for _,t in candidatos))
    elegidas = []
    while pendiente:
        r, cubre = max(candidatos, key=lambda a:len(a[1] & pendiente))
        elegidas.append(r)
        pendiente -= cubre
    # Eliminar filas redundantes si conservarlas no aporta niveles ni pares.
    for fila in elegidas[:]:
        resto = elegidas.copy()
        resto.remove(fila)
        if tokens(fila) <= set().union(*(tokens(r) for r in resto)):
            elegidas = resto
    with (here / (fam + ".csv")).open("w", encoding="utf-8", newline="") as f:
        w=csv.writer(f, lineterminator="\n")
        w.writerow(["ID", *keys, "Oráculo", "Estado"])
        for i,r in enumerate(elegidas,1):
            w.writerow([f"{fam}-{i:02}", *r, oracle(fam, dict(zip(keys,r))), "Pendiente"])
