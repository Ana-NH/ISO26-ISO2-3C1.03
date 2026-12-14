# Evidencias CU11

## Verificación automática

- Ejecución completa: `mvn "-Djava.awt.headless=true" clean verify` finalizó `BUILD SUCCESS`.
- PMD CPD: cliente `1.689 %`; servidor `0.270 %`.
- `ServicioEstadisticasMedico`: 204/208 líneas y 122/138 ramas.
- `GestionEstadisticasMedicoAdaptador`: 21/21 líneas y 8/10 ramas.
- `VistaEstadisticasMedico`: 227/227 líneas y 36/42 ramas.
- `ControladorEstadisticasMedico`: 134/139 líneas y 55/60 ramas.

## Surefire

| Clase | Ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| `ServicioEstadisticasMedicoTest` | 6 | 0 | 0 | 0 |
| `GestionEstadisticasMedicoAdaptadorTest` | 6 | 0 | 0 | 0 |
| `EstadisticasMedicoClienteIntegracionTest` | 4 | 0 | 0 | 0 |
| `VistaEstadisticasMedicoTest` | 4 | 0 | 0 | 0 |
| `ControladorEstadisticasMedicoTest` | 15 | 0 | 0 | 0 |
| `NavegacionEstadisticasMedicoTest` | 4 | 0 | 0 | 0 |
| **Total** | **39** | **0** | **0** | **0** |

Los informes `.txt` originales están en `surefire/`.

## Evidencias pendientes

- Exportar capturas de Surefire servidor y cliente.
- Exportar capturas de los CSV/HTML JaCoCo de las clases anteriores.
- Exportar la captura o informe PMD CPD.
- Ejecutar y capturar manualmente `DemoEstadisticasMedicoCu11` si se incorpora al manual.
- Añadir una captura de la integración de revocación de sesión.
