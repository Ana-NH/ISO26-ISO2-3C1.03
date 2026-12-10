"""Comprueba que cada ID tenga una ficha, una fuente y una traza única."""
import csv
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent
CATALOGUES = {
    "CU18-casos-prueba-cliente.md": r"(?m)^\| ((?:VIS|MOD|CON|ROL|PER|ERR|ASY|NAV|INT)-\d{2}) \|",
    "Pruebas-manuales-y-evidencias.md": r"(?m)^\| (MAN-\d{2}) \|",
}


def rows(filename):
    with (ROOT / filename).open(encoding="utf-8-sig", newline="") as handle:
        return list(csv.DictReader(handle))


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def main():
    expected = {}
    for filename, pattern in CATALOGUES.items():
        directory = ROOT.parent if filename == "CU18-casos-prueba-cliente.md" else ROOT
        body = (directory / filename).read_text(encoding="utf-8-sig")
        for identifier in re.findall(pattern, body):
            require(identifier not in expected, f"Caso repetido en catálogo: {identifier}")
            expected[identifier] = (filename, None)
    for path in sorted(ROOT.glob("PW-*.csv")):
        for case in rows(path.name):
            identifier = case["id"]
            require(identifier not in expected, f"Caso repetido en matriz: {identifier}")
            expected[identifier] = (path.name, case["oraculo"])
    registered = set()
    rules = {f"RN-CU18-{number:02}" for number in range(1, 14)}
    covered = set()
    for row in rows("trazabilidad.csv"):
        identifier = row["id"]
        require(identifier not in registered and identifier in expected, f"Traza duplicada o ajena: {identifier}")
        source, oracle = expected[identifier]
        require(row["fuente"] == source, f"Fuente incorrecta: {identifier}")
        require(oracle is None or row["oraculo"] == oracle, f"Oráculo incoherente: {identifier}")
        require(all(row[key].strip() for key in ("flujo_RF18", "nivel", "destino", "oraculo")),
                f"Traza incompleta: {identifier}")
        case_rules = set(row["reglas"].split(", "))
        require(case_rules and case_rules <= rules, f"Regla desconocida: {identifier}")
        registered.add(identifier)
        covered.update(case_rules)
    require(registered == set(expected), f"Casos sin traza: {sorted(set(expected) - registered)}")
    require(covered == rules, f"Reglas sin traza: {sorted(rules - covered)}")
    print(f"{len(registered)} IDs únicos trazados; {len(covered)} reglas cubiertas por el diseño.")


if __name__ == "__main__":
    main()
