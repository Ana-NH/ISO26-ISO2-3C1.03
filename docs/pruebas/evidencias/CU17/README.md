# Evidencias CU17

## Verificación automática

- Ejecución completa: `mvn "-Djava.awt.headless=true" clean verify` finalizó `BUILD SUCCESS`.
- PMD CPD: cliente `1.689 %`; servidor `0.270 %`.
- `GestionParametrosSistemaImpl`: 27/28 líneas y 22/24 ramas.
- `GestionParametrosSistemaAdaptador`: 15/15 líneas y 0/0 ramas.
- `ParametroSistema`: 32/32 líneas y 20/20 ramas.
- `RepositorioParametrosSistema`: 17/17 líneas y 10/10 ramas.
- `VistaConfiguracionParametros`: 164/164 líneas y 22/24 ramas.
- `ControladorConfiguracionParametros`: 93/96 líneas y 37/48 ramas.

## Surefire

| Clase | Ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| `ParametroSistemaTest` | 10 | 0 | 0 | 0 |
| `RepositorioParametrosSistemaTest` | 2 | 0 | 0 | 0 |
| `GestionParametrosSistemaTest` | 13 | 0 | 0 | 0 |
| `GestionParametrosSistemaAdaptadorTest` | 4 | 0 | 0 | 0 |
| `ConfiguracionParametrosCu17IntegracionTest` | 2 | 0 | 0 | 0 |
| `VistaConfiguracionParametrosTest` | 4 | 0 | 0 | 0 |
| `ControladorConfiguracionParametrosTest` | 10 | 0 | 0 | 0 |
| `NavegadorConfiguracionParametrosTest` | 2 | 0 | 0 | 0 |
| **Total de clases listadas** | **47** | **0** | **0** | **0** |

Los informes `.txt` disponibles están en `surefire/`.

## Evidencias pendientes

- `QA01-surefire-servidor.png`
- `QA02-jacoco-servidor.png`
- `QA03-jacoco-cliente.png`
- `QA04-cpd.png`
- `MAN-CU17-configuracion.png`
