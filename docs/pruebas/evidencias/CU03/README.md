# Evidencias CU03

## Verificación automática

- Servidor:
  - `GestionHistorialPruebasPacienteService`: 19/19 líneas y 8/8 ramas.
  - `HistorialPruebasPacienteAdaptador`: 33/33 líneas y 8/8 ramas.
- Cliente:
  - `VistaHistorialPruebasPaciente`: 136/136 líneas y 28/36 ramas.
  - `ControladorHistorialPruebasPaciente`: 73/78 líneas y 22/30 ramas.
- Reactor: `mvn "-Djava.awt.headless=true" clean verify` finalizó `BUILD SUCCESS`.

## Surefire

| Clase | Ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| `GestionHistorialPruebasPacienteServiceTest` | 9 | 0 | 0 | 0 |
| `HistorialPruebasPacienteAdaptadorTest` | 6 | 0 | 0 | 0 |
| `HistorialPruebasCu03IntegracionTest` | 2 | 0 | 0 | 0 |
| `VistaHistorialPruebasPacienteTest` | 4 | 0 | 0 | 0 |
| `ControladorHistorialPruebasPacienteTest` | 6 | 0 | 0 | 0 |
| `NavegadorHistorialPruebasPacienteTest` | 2 | 0 | 0 | 0 |
| **Total** | **29** | **0** | **0** | **0** |

Los informes `.txt` están en `surefire/`, los XML específicos en `surefire/xml/` y los informes HTML en `surefire-servidor.html` y `surefire-cliente.html`.

## Capturas pendientes

Las siguientes capturas deben hacerse manualmente y reemplazar este estado:

- `QA01-surefire-servidor.png`
- `QA02-jacoco-servidor.png`
- `QA03-surefire-cliente.png`
- `QA04-jacoco-cliente.png`
- `MAN-CU03-historial.png`
- `MAN-CU03-detalle.png`
