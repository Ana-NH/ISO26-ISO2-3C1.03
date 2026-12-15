# Evidencias de pruebas y cobertura (`docs/pruebas/evidencias/`)

Este directorio centraliza las evidencias gráficas (capturas PNG de informes Surefire y JaCoCo) vinculadas a la verificación funcional y de cobertura del sistema **Gestión de Radiodiagnóstico e Imagen Médica** (`Ana-NH/ISO26-ISO2-3C1.03`, rama base `develop` en `1.1.0-SNAPSHOT` tras el cierre de `v1.0.0`).

> **Distinción documental:** Las capturas almacenadas en estas subcarpetas constituyen **evidencias visuales** extraídas de los informes HTML generados por Maven (`mvn "-Djava.awt.headless=true" clean verify` y `mvn "-Djava.awt.headless=true" site site:stage`), y complementan —sin sustituir— a los informes HTML/XML completos de Surefire (`target/staging/*/surefire.html`) y JaCoCo (`*/target/site/jacoco/index.html`) ni a los catálogos formales de casos de prueba en `docs/pruebas/CUxx-casos-prueba*.md`.

Las capturas son evidencias visuales reales, no simuladas.

## Índice de evidencias por caso de uso

| Caso de uso | Carpeta de evidencias | Documentación de casos de prueba | Capturas incorporadas | Alcance verificado |
| :--- | :--- | :--- | :---: | :--- |
| **CU03** — Consultar historial de pruebas realizadas | [`CU03/`](./CU03/README.md) | [`CU03-casos-prueba.md`](../CU03-casos-prueba.md) · [`CU03-casos-prueba-cliente.md`](../CU03-casos-prueba-cliente.md) | 6 nuevas (+ 6 históricas `QA01`–`QA03`) | 4 JaCoCo específicas de clase (S y C) + 2 resúmenes globales Surefire (S y C) |
| **CU04** — Comunicar incidencias y encuestas | [`CU04-cliente/`](./CU04-cliente/) | [`CU04-casos-prueba.md`](../CU04-casos-prueba.md) · [`CU04-casos-prueba-cliente.md`](../CU04-casos-prueba-cliente.md) | 17 | Evidencias funcionales Swing y cobertura JaCoCo/Surefire |
| **CU08** — Consultar estado de solicitudes y agendas | [`CU08-cliente/`](./CU08-cliente/) | [`CU08-casos-prueba.md`](../CU08-casos-prueba.md) · [`CU08-casos-prueba-cliente.md`](../CU08-casos-prueba-cliente.md) | 10 | Evidencias funcionales y de cobertura del cliente |
| **CU11** — Estadísticas y gestión asociada | [`CU11/`](./CU11/README.md) | [`CU11-casos-prueba.md`](../CU11-casos-prueba.md) · [`CU11-casos-prueba-cliente.md`](../CU11-casos-prueba-cliente.md) | 6 | 6 JaCoCo específicas de servicio, controlador y vista (S y C) |
| **CU14** — Gestionar agendas diarias de los médicos | [`CU14/`](./CU14/) | [`CU14-casos-prueba.md`](../CU14-casos-prueba.md) · [`CU14-casos-prueba-cliente.md`](../CU14-casos-prueba-cliente.md) | 12 | Evidencias funcionales y de cobertura |
| **CU17** — Configurar parámetros del sistema | [`CU17/`](./CU17/README.md) | [`CU17-casos-prueba.md`](../CU17-casos-prueba.md) · [`CU17-casos-prueba-cliente.md`](../CU17-casos-prueba-cliente.md) | 6 | 4 JaCoCo específicas de clase (S y C) + 2 resúmenes globales Surefire (S y C) |

## Resumen global de verificación contrastado (`1.1.0-SNAPSHOT` / `v1.0.0`)

- **Módulo `servidor` (Surefire):** `3.055` pruebas ejecutadas, `0` errores, `0` fallos, `0` omitidas (`100 %` éxito).
- **Módulo `cliente` (Surefire):** `1.952` pruebas ejecutadas, `0` errores, `0` fallos, `0` omitidas (`100 %` éxito).
- **Total del proyecto:** `5.007` pruebas superadas sin errores, fallos ni omisiones.
- **Cobertura global JaCoCo:** `97 %` instrucciones / `90 %` ramas en `servidor` y `95 %` instrucciones / `83 %` ramas en `cliente`.

Las cifras de Surefire corresponden a resúmenes globales de módulo, no exclusivamente a los casos de uso de esta página. El resumen recuperado del stash también indica `3.819/3.923` líneas cubiertas en `servidor` y `7.832/8.303` en `cliente`; los informes JaCoCo locales disponibles muestran respectivamente `3.820/3.923` y `8.131/8.611`, por lo que esas cifras históricas de líneas quedan pendientes de contrastar con sus informes originales.

El resultado PMD CPD documentado previamente en la rama fue `1,689 %` en `cliente` (`1.370/81.122` tokens) y `0,270 %` en `servidor` (`130/48.201` tokens), ambos inferiores al `3 %`. Son cifras de aquella ejecución, no necesariamente de una ejecución posterior.

## Casos asignados

- [CU03](CU03/README.md)
- [CU11](CU11/README.md)
- [CU17](CU17/README.md)

## Evidencias enlazables por caso de uso

Los informes automatizados se enlazan a continuación; las páginas individuales detallan también las capturas PNG disponibles y las evidencias pendientes.

### CU03

- [Surefire servidor](CU03/surefire-servidor.html)
- [Surefire cliente](CU03/surefire-cliente.html)
- [JaCoCo servidor](CU03/jacoco-servidor.csv)
- [JaCoCo cliente](CU03/jacoco-cliente.csv)
- [Resultados detallados](CU03/README.md)

Capturas adicionales pendientes: historial y detalle Swing; opcionalmente, Surefire filtrado por clase.

### CU11

- [Surefire servidor](CU11/surefire-servidor.html)
- [Surefire cliente](CU11/surefire-cliente.html)
- [JaCoCo servidor](CU11/jacoco-servidor.csv)
- [JaCoCo cliente](CU11/jacoco-cliente.csv)
- [CPD servidor](CU11/cpd-servidor.html)
- [CPD cliente](CU11/cpd-cliente.html)
- [Resultados detallados](CU11/README.md)

Capturas adicionales pendientes: demostración Swing, revocación de sesión, resumen Surefire y resumen JaCoCo/CPD.

### CU17

- [Surefire servidor](CU17/surefire-servidor.html)
- [Surefire cliente](CU17/surefire-cliente.html)
- [JaCoCo servidor](CU17/jacoco-servidor.csv)
- [JaCoCo cliente](CU17/jacoco-cliente.csv)
- [CPD servidor](CU17/cpd-servidor.html)
- [CPD cliente](CU17/cpd-cliente.html)
- [Resultados detallados](CU17/README.md)

Capturas adicionales pendientes: configuración Swing y resumen CPD; opcionalmente, Surefire filtrado por clase.
