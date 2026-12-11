"""Reconstruye la cobertura de diseño sin utilizar el algoritmo generador."""
import csv
import itertools
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent


def read_csv(name):
    with (ROOT / name).open(encoding="utf-8-sig", newline="") as handle:
        return list(csv.DictReader(handle))


def restriction_matches(row, restriction):
    for key, allowed in restriction.items():
        values = allowed if isinstance(allowed, list) else [allowed]
        if row[key] not in values:
            return False
    return True


def projections(rows, size):
    return {
        selection
        for row in rows
        for selection in itertools.combinations(row.items(), size)
    }


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def main():
    families = json.loads((ROOT / "factores.json").read_text(encoding="utf-8-sig"))
    declared = read_csv("Each-Use.csv")
    checked = set()
    seen_ids = set()
    totals = [0, 0, 0, 0, 0]
    for name, metadata in families.items():
        factors = metadata["f"]
        product = [
            dict(zip(factors, values))
            for values in itertools.product(*factors.values())
        ]
        legal = [
            row for row in product
            if not any(restriction_matches(row, rule) for rule in metadata["x"])
        ]
        csv_rows = read_csv(f"PW-{name}.csv")
        indexed = {}
        tuples = set()
        for row in csv_rows:
            identifier = row["id"]
            require(identifier.startswith(f"PW-{name}-"), f"ID fuera de familia: {identifier}")
            require(identifier not in seen_ids, f"ID repetido: {identifier}")
            require(row["oraculo"].strip(), f"Oráculo vacío: {identifier}")
            case = {key: row[key] for key in factors}
            require(case in legal, f"Fila inviable: {identifier} {case}")
            vector = tuple(case.values())
            require(vector not in tuples, f"Combinación repetida: {identifier}")
            seen_ids.add(identifier)
            tuples.add(vector)
            indexed[identifier] = case
        expected_levels = projections(legal, 1)
        expected_pairs = projections(legal, 2)
        actual_levels = projections(indexed.values(), 1)
        actual_pairs = projections(indexed.values(), 2)
        require(expected_levels == actual_levels, f"Niveles sin cubrir en {name}")
        require(expected_pairs == actual_pairs, f"Pares sin cubrir en {name}")
        for witness in (row for row in declared if row["familia"] == name):
            factor, level, identifier = (witness[k] for k in ("factor", "nivel", "testigo"))
            key = (name, factor, level)
            require(key not in checked, f"Testigo repetido: {key}")
            require(((factor, level),) in expected_levels, f"Nivel inviable: {key}")
            require(identifier in indexed and indexed[identifier].get(factor) == level,
                    f"Testigo incorrecto: {key} {identifier}")
            checked.add(key)
        require(
            {(name, pair[0][0], pair[0][1]) for pair in expected_levels}
            == {key for key in checked if key[0] == name},
            f"Testigos Each-Use incompletos en {name}",
        )
        values = [len(product), len(legal), len(csv_rows), len(actual_levels), len(actual_pairs)]
        totals = [total + value for total, value in zip(totals, values)]
        print(
            f"PW-{name}: producto {values[0]}, factibles {values[1]}, "
            f"filas {values[2]}, niveles {len(actual_levels)}/{len(expected_levels)}, "
            f"pares {len(actual_pairs)}/{len(expected_pairs)}"
        )
    require(len(checked) == len(declared), "Testigos desconocidos o repetidos")
    print(
        f"TOTAL: {totals[0]} combinaciones, {totals[1]} factibles, {totals[2]} filas, "
        f"{totals[3]} niveles y {totals[4]} pares cubiertos al 100 %. Cero filas inviables."
    )


if __name__ == "__main__":
    main()
