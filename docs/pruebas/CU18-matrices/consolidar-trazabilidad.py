import csv, json, re
from collections import defaultdict
from pathlib import Path
p=Path(__file__).resolve().parent
docs={"servidor":"CU18-casos-prueba.md","swing":"CU18-casos-prueba-regresion-cliente-CU01.md"}
dirigidos=[json.loads(line) for line in (p/"casos-dirigidos.jsonl").read_text(encoding="utf-8").splitlines()]
familias={
"PW-A":("F1/F2","01,02,08,11","H04/A-07","servidor","AdmisionCombinatoriaCu18Test","ServicioSesiones, ServicioRolesPermisos"),
"PW-R":("F2","02,03,04,05,07,08,09,10","H02/H07/A-03","servidor","CambiosRolCombinatoriosCu18Test","ServicioRolesPermisos"),
"PW-P":("F3","02,04,06,08,09,10","H06/A-02/A-04","servidor","PermisosCombinatoriosCu18Test","ServicioRolesPermisos, PoliticaAutorizacion"),
"PW-V":("F2/F3","08,09,10,13","A-05","servidor","RevisionesCombinatoriasCu18Test","ServicioRolesPermisos"),
"PW-C":("F3","01,10,12","H01/A-02","servidor","CitasCombinatoriasCu18Test","CitasPacienteProtegida, GestionCitasPacienteService"),
"PW-S":("F3","01,10,12,13","H03/A-01/A-06","swing","RegresionCu01PorCu18Test","ControladorCitasPaciente")}
def op(f,x):
    if f=="PW-A": return "consultarUsuarios" if x["operacion"]=="consulta" else "cambiarRolUsuario"
    if f=="PW-R": return "cambiarRolUsuario"
    if f=="PW-P" or f=="PW-V":
        return {"conceder":"concederPermiso","retirar":"retirarPermiso","rol":"cambiarRolUsuario"}[x["operacion"]]
    if f=="PW-C": return {"Q":"consultarCitas","F":"confirmarCita","S":"solicitarCambioCita","X":"cancelarCita"}[x["operacion"]]
    return "consultarCitas" if x["etapa"]=="consulta" else "confirmarCita y refresco consultarCitas si procede"
def componente(m):
    if m["doc"] == "swing":
        return "ControladorCitasPaciente / SwingWorker"
    if m["id"].startswith("CT"):
        return "Módulo contratos"
    if m["id"].startswith("MAN"):
        return "ComposicionSeguridad / ServicioRolesPermisos / CitasPacienteProtegida"
    return "ServicioRolesPermisos / ServicioSesiones / EstadoSeguridadEnMemoria"
trazas=[]
for m in dirigidos:
    trazas.append(dict(m,fuente="../"+docs[m["doc"]],componente=m["op"].split(" → ")[-1] if " → " in m["op"] else componente(m), clase_fila=("manual" if m["n"]==0 else "dirigido")))
for f,(fl,r,ha,d,cl,comp) in familias.items():
    with (p/(f+".csv")).open(encoding="utf-8",newline="") as stream:
        for x in csv.DictReader(stream):
            trazas.append(dict(id=x["ID"],doc=d,f=fl,r=r,ha=ha,cl=cl,op=op(f,x),tech="Each-Use y Pairwise",expected=x["Oráculo"],n=1,fuente=f+".csv",componente=comp,clase_fila="fila Pairwise"))
ids=[x["id"] for x in trazas]
assert len(ids)==len(set(ids))
for d,archivo in docs.items():
    contenido=(p.parent/archivo).read_text(encoding="utf-8")
    en_doc=re.findall(r"^\| ((?:(?:CT|AU|Q|R|P|V|RV|C|D|K|FP|SW)-\d+|MAN-[SC]\d+)) \|",contenido,re.M)
    en_traza=[x["id"] for x in dirigidos if x["doc"]==d]
    assert set(en_doc)==set(en_traza) and len(en_doc)==len(en_traza),(d,set(en_doc)^set(en_traza))
with (p/"trazabilidad-cu18.tsv").open("w",encoding="utf-8",newline="") as f:
    w=csv.writer(f,delimiter="\t",lineterminator="\n")
    w.writerow(["ID","RF","Modulo Maven previsto","Flujo","Reglas RN-CU18","H/A","Operación pública o frontera interna","Componente","Técnica","Resultado esperado","Clase JUnit prevista","Unidad de catálogo","Invocaciones previstas","Estado","Documento"])
    for x in trazas:
        w.writerow([x["id"],"RF18",("manual" if x["n"]==0 else "servidor" if x["doc"]=="servidor" or x["id"]=="SW-15" else "cliente"),x["f"],x["r"],x["ha"],x["op"],x["componente"],x["tech"],x["expected"],x["cl"],x["clase_fila"],x["n"],"Pendiente",x["fuente"]])
def indices(campo,patron):
    rev=defaultdict(list)
    for x in trazas:
        for k in set(re.findall(patron,x[campo])):
            rev[k].append(x["id"])
    return rev
rn=indices("r",r"\d\d"); ha=indices("ha",r"[HA]\d\d|A-\d\d")
assert set(rn)=={f"{n:02}" for n in range(1,14)}
assert {f"H{n:02}" for n in range(1,8)} | {f"A-{n:02}" for n in range(1,8)} <= set(ha)
def resumir(xs):
    ids=[x for x in xs if not x.startswith("PW-")]
    grupos=sorted({x.rsplit("-",1)[0] for x in xs if x.startswith("PW-")})
    return ", ".join(ids + grupos)
out=["# Índice consolidado RF18", "", "Trazas de casos dirigidos y manuales por ID. Para las matrices se muestra la familia; las filas por ID, resultado y operación están en trazabilidad-cu18.tsv.", "",
     "| Regla | IDs o familias |","|---|---|"]
out += [f"| RN-CU18-{k} | {resumir(v)} |" for k,v in sorted(rn.items())]
out += ["","| Revisión | IDs o familias |","|---|---|"]
out += [f"| {k} | {resumir(v)} |" for k,v in sorted(ha.items())]
total=[sum(x["clase_fila"]==k for x in trazas) for k in ("dirigido","fila Pairwise","manual")]
servidor=sum(x["n"] for x in trazas if x["doc"]=="servidor" or x["id"]=="SW-15")
cliente=sum(x["n"] for x in trazas if x["doc"]=="swing" and x["id"]!="SW-15")
assert (servidor,cliente)==(481,43)
out += ["", f"Invocaciones futuras por m?dulo Maven (incluye SW-15 en servidor): servidor {servidor}, cliente {cliente}; con la referencia hist?rica, {2038+servidor} y {1485+cliente}, reactor {3523+servidor+cliente}."]
out += ["",f"IDs dirigidos: {total[0]}; filas Pairwise: {total[1]}; escenarios manuales: {total[2]}; invocaciones JUnit previstas: {sum(x['n'] for x in trazas)}. Ejecutadas en esta fase: cero."]
(p/"Indice-de-trazabilidad.md").write_text("\n".join(out)+"\n",encoding="utf-8")
print("Totales auditados:",*total,"invocaciones",sum(x["n"] for x in trazas))
