"""Acredita los IDs CU18 y sus coberturas usando XML Surefire del reactor."""
import csv
import itertools
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

MATRICES = Path(__file__).resolve().parent
RAIZ = MATRICES.parents[2]
PATRON_DIRIGIDO = re.compile(r'@DisplayName\("([A-Z]+-\d{2})"\)\s+void\s+(\w+)\(')
METODOS = {
    "C": ("ControladorRolesPermisosConsultasTest", "consulta"),
    "E": ("ControladorRolesPermisosErroresTest", "respuesta"),
    "N": ("AplicacionClienteRolesPermisosTest", "menu"),
    "P": ("ControladorRolesPermisosCambiosTest", "editarPermiso"),
    "R": ("ControladorRolesPermisosCambiosTest", "cambiarRol"),
    "S": ("ControladorRolesPermisosConcurrenciaTest", "contexto"),
}


def csv_read(path):
    with path.open(encoding="utf-8-sig", newline="") as stream:
        return list(csv.DictReader(stream))


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def projections(rows, size):
    return {entry for row in rows for entry in itertools.combinations(row.items(), size)}


def reports():
    executions = {}
    counts = {}
    for module in ("cliente", "servidor"):
        count = dict.fromkeys(("tests", "failures", "errors", "skipped"), 0)
        counts[module] = count
        paths = sorted((RAIZ / module / "target/surefire-reports").glob("TEST-*.xml"))
        require(paths, f"Faltan XML Surefire de {module}")
        for path in paths:
            suite = ET.parse(path).getroot()
            for field in count:
                count[field] += int(suite.get(field, "0"))
            for case in suite.findall("testcase"):
                key = (case.get("classname").rsplit(".", 1)[-1], case.get("name"))
                executions.setdefault(key, []).append((module, path.name, case))
    return executions, counts


def index(expected):
    directed = {}
    for module in ("cliente", "servidor"):
        for path in (RAIZ / module / "src/test/java").rglob("*RolesPermisos*Test.java"):
            for case, method in PATRON_DIRIGIDO.findall(path.read_text(encoding="utf-8-sig")):
                require(case not in directed, f"ID dirigido repetido: {case}")
                directed[case] = (path.stem, method)
    parametrized = {}
    for family, (class_name, method) in METODOS.items():
        for number, row in enumerate(csv_read(MATRICES / f"PW-{family}.csv"), 1):
            parametrized[row["id"]] = (class_name, method, number, row)
    require(set(directed).isdisjoint(parametrized), "IDs dirigidos y matriciales duplicados")
    require(set(directed) | set(parametrized) == expected, "Faltan o sobran casos en JUnit")
    return directed, parametrized


def find_execution(executions, identifier, class_name, method, number=None):
    if number is None:
        keys = [(class_name, method), (class_name, identifier)]
    else:
        keys = [
            (class_name, name)
            for report_class, name in executions
            if report_class == class_name
            and (name == identifier or re.fullmatch(rf"{method}\(.*\)\[{number}\]", name))
        ]
    found = [report for key in keys for report in executions.get(key, [])]
    require(len(found) == 1, f"{identifier}: se esperaba una ejecución, hay {len(found)}")
    module, filename, case = found[0]
    require(not any(case.find(tag) is not None for tag in ("failure", "error", "skipped", "flakyFailure", "flakyError")),
            f"Resultado no superado: {identifier}")
    return [identifier, module, filename, case.get("classname"), case.get("name"), "superado"]


def main():
    require(len(sys.argv) == 2, "Uso: py -3 verificar-ejecuciones.py <evidencia.csv>")
    trace = csv_read(MATRICES / "trazabilidad.csv")
    expected = {row["id"] for row in trace if not row["id"].startswith("MAN-")}
    executions, counts = reports()
    directed, parametrized = index(expected)
    evidence = [find_execution(executions, case, *data) for case, data in directed.items()]
    evidence.extend(find_execution(executions, case, *data[:3]) for case, data in parametrized.items())
    passed = {row[0] for row in evidence}
    families = json.loads((MATRICES / "factores.json").read_text(encoding="utf-8-sig"))
    total_levels = total_pairs = 0
    for family, definition in families.items():
        factors = definition["f"]
        legal = []
        for values in itertools.product(*factors.values()):
            selection = dict(zip(factors, values))
            if not any(all(selection[key] in (value if isinstance(value, list) else [value])
                           for key, value in rule.items()) for rule in definition["x"]):
                legal.append(selection)
        observed = [
            {factor: row[factor] for factor in factors}
            for identifier, (_, _, _, row) in parametrized.items()
            if identifier.startswith(f"PW-{family}-") and identifier in passed
        ]
        for size in (1, 2):
            require(projections(legal, size) == projections(observed, size),
                    f"Cobertura de ejecución incompleta: PW-{family}")
        levels = len(projections(observed, 1))
        pairs = len(projections(observed, 2))
        total_levels += levels
        total_pairs += pairs
        print(f"PW-{family}: {len(observed)} filas ejecutadas, {levels} niveles y {pairs} pares cubiertos.")
    with Path(sys.argv[1]).open("w", encoding="utf-8", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["id", "modulo", "reporte_xml", "clase", "invocacion", "resultado"])
        writer.writerows(sorted(evidence))
    print(f"{len(directed)} dirigidos y {len(parametrized)} filas: {len(passed)} casos superados.")
    print(f"Each-Use {total_levels}/{total_levels}; Pairwise {total_pairs}/{total_pairs}.")
    for module, count in counts.items():
        print(f"{module}: {count}")
    require(sum(c["tests"] for c in counts.values()) == 4047 + len(passed),
            "El total no coincide con la regresión acreditada más los casos CU18")
    require(not any(c["failures"] or c["errors"] or c["skipped"] for c in counts.values()),
            "El reactor tiene fallos, errores u omisiones")


if __name__ == "__main__":
    main()
