# Evidencias de pruebas

Las capturas PNG son evidencia visual manual y deben añadirse únicamente después de ejecutar el software o la pantalla correspondiente. Este directorio no contiene capturas simuladas.

La ejecución reproducible del reactor se acredita mediante:

- `mvn "-Djava.awt.headless=true" clean verify`
- Surefire: `cliente/target/surefire-reports/` y `servidor/target/surefire-reports/`
- JaCoCo: `cliente/target/site/jacoco/` y `servidor/target/site/jacoco/`
- PMD CPD: `cliente/target/reports/cpd.html` y `servidor/target/reports/cpd.html`
- Surefire: informes HTML `surefire-cliente.html` y `surefire-servidor.html`; resúmenes `.txt` y XML originales en `surefire/`

## Resultado PMD CPD reproducible

- Cliente: `1370` tokens duplicados sobre `81122` tokens totales, `1.689 %`.
- Servidor: `130` tokens duplicados sobre `48201` tokens totales, `0.270 %`.
- Ambos módulos cumplen el objetivo de duplicación inferior al `3 %`.

## Casos asignados

- [CU03](CU03/README.md)
- [CU11](CU11/README.md)
- [CU17](CU17/README.md)

## Evidencias enlazables por caso de uso

Las páginas individuales deben presentar primero los enlaces permanentes a los informes automatizados y reservar las capturas PNG para una segunda etapa.

### CU03

- [Surefire servidor](CU03/surefire-servidor.html)
- [Surefire cliente](CU03/surefire-cliente.html)
- [JaCoCo servidor](CU03/jacoco-servidor.csv)
- [JaCoCo cliente](CU03/jacoco-cliente.csv)
- [Resultados detallados](CU03/README.md)

Capturas manuales pendientes: historial Swing, detalle Swing, Surefire servidor/cliente y JaCoCo servidor/cliente.

### CU11

- [Surefire servidor](CU11/surefire-servidor.html)
- [Surefire cliente](CU11/surefire-cliente.html)
- [JaCoCo servidor](CU11/jacoco-servidor.csv)
- [JaCoCo cliente](CU11/jacoco-cliente.csv)
- [CPD servidor](CU11/cpd-servidor.html)
- [CPD cliente](CU11/cpd-cliente.html)
- [Resultados detallados](CU11/README.md)

Capturas manuales pendientes: demostración Swing, revocación de sesión, resumen Surefire y resumen JaCoCo/CPD.

### CU17

- [Surefire servidor](CU17/surefire-servidor.html)
- [Surefire cliente](CU17/surefire-cliente.html)
- [JaCoCo servidor](CU17/jacoco-servidor.csv)
- [JaCoCo cliente](CU17/jacoco-cliente.csv)
- [CPD servidor](CU17/cpd-servidor.html)
- [CPD cliente](CU17/cpd-cliente.html)
- [Resultados detallados](CU17/README.md)

Capturas manuales pendientes: configuración Swing, resumen Surefire, resumen JaCoCo y resumen CPD.
