# Preparación de la entrega 1.0.1

Borradores locales pendientes de revisión. No publicar hasta contar con CI verde y aprobación independiente.

La [PR #202 de Ana-NH](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/202) está abierta en borrador, de `hotfix/1.0.1-lanzador` a `main`. Su descripción y los dos commits citan la [issue #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106), creada por LuciaVilloldo y ya cerrada. No se identificó otra issue de Ana específica del lanzador. Mantener la referencia sin solicitar el cierre.

Los commits de Ana `35a9624` y `49b132a` están incorporados en la base local `eddd274`. Las cifras finales incluyen la corrección de compatibilidad y la prueba de construcción de Ana. La firma de 21 parámetros no recibe historial. El lanzador utiliza `completa(Servicios)` con el historial real de CU03. La comprobación externa verificó una fila en la tabla de pruebas del paciente. Mantener el borrador hasta completar revisión manual, capturas y CI.

## Evidencia local tras el rebase y la corrección de CU03

| Módulo | Estado | Grupos | Tokens | Líneas no vacías (CU07) | Líneas físicas totales |
|---|---|---:|---:|---:|---:|
| contratos | Inicial | 0 | 0 / 3394 (0,00 %) | 0 / 1349 (0,00 %) | 0 / 1596 (0,00 %) |
| contratos | Final | 0 | 0 / 3394 (0,00 %) | 0 / 1349 (0,00 %) | 0 / 1596 (0,00 %) |
| cliente | Inicial | 22 | 3138 / 84834 (3,70 %) | 541 / 14717 (3,68 %) | 541 / 17279 (3,13 %) |
| cliente | Final | 21 | 2480 / 84870 (2,92 %) | 433 / 14741 (2,94 %) | 433 / 17298 (2,50 %) |
| servidor | Inicial | 1 | 260 / 48308 (0,54 %) | 74 / 8846 (0,84 %) | 74 / 10381 (0,71 %) |
| servidor | Final | 1 | 260 / 48308 (0,54 %) | 74 / 8846 (0,84 %) | 74 / 10381 (0,71 %) |
| aplicacion | Inicial | 0 | 0 / 5280 (0,00 %) | 0 / 309 (0,00 %) | 0 / 338 (0,00 %) |
| aplicacion | Final | 0 | 0 / 5280 (0,00 %) | 0 / 309 (0,00 %) | 0 / 338 (0,00 %) |
| global | Inicial | 23 | 3398 / 141816 (2,40 %) | 615 / 25221 (2,44 %) | 615 / 29594 (2,08 %) |
| global | Final | 22 | 2740 / 141852 (1,93 %) | 507 / 25245 (2,01 %) | 507 / 29613 (1,71 %) |

| Módulo | Versión del reactor | Pruebas | Fallos | Errores | Omitidas | Líneas | Ramas | Duplicadas / analizadas | CPD |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| contratos | 1.0.0 | 0 | 0 | 0 | 0 | — | — | 0 / 1349 | 0,00 % |
| contratos | 1.0.1 | 0 | 0 | 0 | 0 | — | — | 0 / 1349 | 0,00 % |
| cliente | 1.0.0 | 1952 | 0 | 0 | 0 | 94,45 % | 83,04 % | 538 / 14609 | 3,68 % |
| cliente | 1.0.1 | 1953 | 0 | 0 | 0 | 93,70 % | 82,92 % | 433 / 14741 | 2,94 % |
| servidor | 1.0.0 | 3055 | 0 | 0 | 0 | 97,45 % | 90,50 % | 74 / 8833 | 0,84 % |
| servidor | 1.0.1 | 3055 | 0 | 0 | 0 | 97,43 % | 90,50 % | 74 / 8846 | 0,84 % |
| aplicacion | 1.0.1 | 8 | 0 | 0 | 0 | 92,13 % | 95,83 % | 0 / 309 | 0,00 % |
| global | 1.0.0 | 5007 | 0 | 0 | 0 | 95,39 % | 85,83 % | 612 / 24791 | 2,47 % |
| global | 1.0.1 | 5016 | 0 | 0 | 0 | 94,81 % | 85,80 % | 507 / 25245 | 2,01 % |

Ambas construcciones finalizaron con **BUILD SUCCESS**. Cobertura global ponderada por los contadores de JaCoCo de los módulos medidos. Contratos no genera datos de ejecución.

El ejecutable local `aplicacion/target/radiodiagnostico-1.0.1.jar` ocupa 2.338.703 bytes. SHA-256 `ee576df0fd064359ee15d6ef8e5592701ee367c632f8370cd85f5b750dd707c3`. Arranque externo, cuatro roles, navegación de CU00 a CU21 y cierre con sesión activa comprobados mediante automatización. Ver [procedimiento y bloques eliminados](Informe-1.0.1.md). Las mediciones iniciales corresponden al hotfix anterior al ajuste de CPD. Los hashes cambiarán al reconstruir la entrega.

## Texto para actualizar manualmente la PR #202 tras la sincronización

**Origen** `hotfix/1.0.1-lanzador` → **destino** `main`

### Motivo

La entrega v1.0.0 incluía demostraciones parciales. La transición requiere una única aplicación de escritorio con estado compartido y autorización en servidor. Referencia histórica [#106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106).

### Cambios

- Añadir la raíz de composición en una JVM, la fábrica completa y CU03 a la navegación.
- Compartir sesiones, datos sintéticos, agenda clínica, realizaciones, prescripciones y auditoría.
- Cerrar el programador de CU07 con la ventana y conservar el estado entre sesiones.
- Generar un JAR con Shade, servicios de ImageIO, avisos de terceros y tres simuladores seleccionados.
- Conservar las fábricas parciales, las demos, las pruebas existentes y los límites bloqueantes de JaCoCo.

### Verificación y riesgos

Consultar el [informe local](Informe-1.0.1.md) y ejecutar la [matriz de aceptación](pruebas/Transicion-1.0.1.md). La simulación es local, monousuario y volátil. Revisar la revocación de sesiones, las rutas de permisos aplicados, la independencia del JAR, la usabilidad en pantallas pequeñas y el cierre. Se verificó el objetivo inferior al 3 % en cliente y globalmente después del rebase. Las pruebas locales no sustituyen CI.

### Uso de IA y revisión humana

Codex extrajo componentes comunes de CU12, CU16, CU20 y CU21, midió CPD después de cada cambio, auditó las composiciones, escribió el código Java y Maven, añadió pruebas y documentación y ejecutó verificaciones locales. La persona revisora debe completar estos puntos antes de integrar.

- [ ] Identidad de la integrante independiente y alcance revisado
- [ ] Decisiones humanas, riesgos aceptados y cambios solicitados
- [ ] Resultados de la revisión visual por rol y de los recorridos entre roles
- [ ] Comparación de cobertura y duplicación, CI verde y aprobación explícita

## Notas propuestas de release

### v1.0.1 · Aplicación de escritorio integrada

Esta versión reúne los 22 casos de uso en una ventana Swing. Incluye cuatro perfiles de demostración, un circuito de solicitud, cita, realización e informe y una imagen DICOM sintética. Requiere Java 21 y entorno gráfico. Los datos se mantienen mientras la aplicación esté abierta. Las integraciones están simuladas y el sistema se destina únicamente a docencia.

Descargar `radiodiagnostico-1.0.1.jar` y ejecutar `java -jar radiodiagnostico-1.0.1.jar`. Consultar las cuentas y los pasos de prueba en el README de la etiqueta. Añadir a las notas el SHA-256 del archivo que finalmente se publique.

## Procedimiento humano de publicación

1. Tras la revisión y CI, integrar la PR hacia main. Verificar el commit resultante y preparar la nueva etiqueta v1.0.1 sobre ese commit conforme a Git Flow. Conservar v1.0.0.
2. En un checkout limpio de la entrega usar JDK 21 y `mvn "-Djava.awt.headless=true" clean verify`. Repetir el arranque en una carpeta temporal con solo el JAR y comprobar el cierre.
3. Calcular `Get-FileHash -Algorithm SHA256 aplicacion/target/radiodiagnostico-1.0.1.jar`. Cada construcción puede cambiar las marcas temporales y el hash.
4. En GitHub, abrir Releases, crear un borrador para la nueva etiqueta y adjuntar el archivo indicado sin el prefijo original-. Copiar las notas y el hash. Descargar y contrastar el archivo antes de anunciar la entrega.
5. Tras la publicación, crear una rama temporal desde origin/develop, incorporar el cambio revisado de main y resolver los POM conservando el padre 1.1.0-SNAPSHOT y las versiones de desarrollo compatibles. Alinear referencias del padre y dependencias, incluida la dependencia test del servidor. Conservar los cambios documentales posteriores y revisar el nombre del JAR generado. Abrir otra PR hacia develop, repetir verify, CPD y la prueba externa, obtener revisión independiente y CI verde.

## Fragmentos para la Wiki tras la publicación

### Manual de instalación y usuario

Descarga el archivo radiodiagnostico-1.0.1.jar de [v1.0.1](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/releases/tag/v1.0.1). En un escritorio con Java 21 ejecuta `java -jar radiodiagnostico-1.0.1.jar`. Consulta las [cuentas de demostración](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/v1.0.1/README.md). Cerrar sesión permite cambiar de rol sin perder el estado. Cerrar la ventana reinicia los datos para el siguiente arranque.

### Arquitectura y pruebas

El módulo aplicacion conecta cliente y servidor en una JVM mediante contratos. El programador se vincula al ciclo de vida de la ventana. El circuito sintético usa el paciente 12345678A, MED-001 y la referencia IMAGEN1 para la radiografía inicial. Véase la [matriz de aceptación](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/v1.0.1/docs/pruebas/Transicion-1.0.1.md).
