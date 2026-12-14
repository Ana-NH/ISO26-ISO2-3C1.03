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
