# Preparación de la entrega 1.0.1

Borradores locales pendientes de revisión. No publicar hasta contar con CI verde y aprobación independiente.

La [PR #202 de Ana-NH](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/202) está abierta en borrador, de `hotfix/1.0.1-lanzador` a `main`. Su descripción y los dos commits citan la [issue #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106), creada por LuciaVilloldo y ya cerrada. No se identificó otra issue de Ana específica del lanzador. Mantener la referencia sin solicitar el cierre.

El nombre de la rama coincide. El HEAD local `2b8645a` precede a `origin/hotfix/1.0.1-lanzador` en dos commits, `35a9624` y `49b132a`. Se actualizaron las referencias remotas sin integrar cambios. Las mediciones y el JAR corresponden al árbol local sin esos dos commits. La PR sigue pendiente de sincronización, validación manual, capturas, nueva medición de CPD y CI sobre la versión combinada. La fusión requiere revisión y aprobación independientes.

## Sincronización manual de la rama existente

Trabajar desde la copia -6. Revisar el estado y cada diferencia antes de ejecutar los comandos. Detenerse ante cualquier cambio ajeno al hotfix. Los comandos siguientes son una propuesta para la persona responsable y no se han ejecutado como secuencia de integración.

```powershell
git status -sb
git branch --show-current
git fetch origin hotfix/1.0.1-lanzador
git rev-list --left-right --count HEAD...origin/hotfix/1.0.1-lanzador
git log --oneline HEAD..origin/hotfix/1.0.1-lanzador
```

Antes de confirmar cambios se espera la rama hotfix indicada y el recuento 0 local y 2 remotos. Si el remoto ha avanzado, revisar primero el nuevo delta.

```powershell
git add -- cliente/src/main/java/es/uclm/esi/iso2/cliente/modelo cliente/src/main/java/es/uclm/esi/iso2/cliente/vista
git diff --cached --check
git diff --cached --stat
git commit -m "refactor(cliente): compartir tablas y componentes Swing (#106)"

git add -- pom.xml cliente/pom.xml contratos/pom.xml servidor/pom.xml cliente/src/main/java servidor/src/main/java aplicacion/pom.xml aplicacion/src
git diff --cached --check
git diff --cached --stat
git commit -m "feat(aplicacion): integrar el lanzador de los 22 CU (#106)"

git add -- DECISIONS.md README.md docs/diagramas docs/pruebas docs/Entrega-1.0.1.md docs/Informe-1.0.1.md
git diff --cached --check
git diff --cached --stat
git commit -m "docs: registrar transición y validación de la PR #202 (#106)"
git status --short
```

Con el árbol limpio, reaplicar únicamente los commits locales aún no publicados sobre los dos commits remotos. No forzar el push.

```powershell
git rebase origin/hotfix/1.0.1-lanzador
```

Revisar `AplicacionCliente.java` aunque Git no detecte conflictos textuales. Conservar la fábrica remota de 21 parámetros y su prueba, la sobrecarga local `completa(Servicios)` y el historial de CU03. El constructor privado local recibe un último argumento adicional para el historial. En la llamada de la fábrica antigua, que carece de ese contrato, añadir el argumento final `null` únicamente para compatibilidad. La fábrica integrada debe seguir exigiendo los 22 contratos. Conservar el catálogo y el diagrama remotos de CU00. Si el rebase se detiene, resolver y revisar los archivos indicados por Git, añadirlos con `git add -- <ruta>` y ejecutar `git rebase --continue`. Si la adaptación se hace después del rebase, confirmarla en un commit local aparte.

```powershell
git status -sb
git diff --check origin/hotfix/1.0.1-lanzador...HEAD
mvn -B "-Djava.awt.headless=true" clean verify
Get-FileHash -Algorithm SHA256 aplicacion/target/radiodiagnostico-1.0.1.jar
```

Volver a medir CPD por módulo y global, ejecutar el JAR aislado, actualizar las cifras y confirmar los cambios documentales. Solo con la validación local correcta y después de revisar los commits, actualizar la misma rama de la PR.

```powershell
git push -u origin HEAD:hotfix/1.0.1-lanzador
```

Si Git rechaza el avance, revisar de nuevo el remoto. No usar force. Mantener el borrador hasta completar pruebas manuales, capturas, CPD y CI.

## Evidencia local antes de sincronizar

| Módulo | Estado | Grupos | Tokens | Líneas no vacías (CU07) | Líneas físicas totales |
|---|---|---:|---:|---:|---:|
| contratos | Inicial | 0 | 0 / 3394 (0,00 %) | 0 / 1349 (0,00 %) | 0 / 1596 (0,00 %) |
| contratos | Final | 0 | 0 / 3394 (0,00 %) | 0 / 1349 (0,00 %) | 0 / 1596 (0,00 %) |
| cliente | Inicial | 22 | 3138 / 84834 (3,70 %) | 541 / 14717 (3,68 %) | 541 / 17279 (3,13 %) |
| cliente | Final | 19 | 2238 / 84533 (2,65 %) | 402 / 14697 (2,74 %) | 402 / 17253 (2,33 %) |
| servidor | Inicial | 1 | 260 / 48308 (0,54 %) | 74 / 8846 (0,84 %) | 74 / 10381 (0,71 %) |
| servidor | Final | 1 | 260 / 48308 (0,54 %) | 74 / 8846 (0,84 %) | 74 / 10381 (0,71 %) |
| aplicacion | Inicial | 0 | 0 / 5280 (0,00 %) | 0 / 309 (0,00 %) | 0 / 338 (0,00 %) |
| aplicacion | Final | 0 | 0 / 5280 (0,00 %) | 0 / 309 (0,00 %) | 0 / 338 (0,00 %) |
| global | Inicial | 23 | 3398 / 141816 (2,40 %) | 615 / 25221 (2,44 %) | 615 / 29594 (2,08 %) |
| global | Final | 20 | 2498 / 141515 (1,77 %) | 476 / 25201 (1,89 %) | 476 / 29568 (1,61 %) |

| Módulo | Versión del reactor | Pruebas | Fallos | Errores | Omitidas | Líneas | Ramas | Duplicadas / analizadas | CPD |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| contratos | 1.0.0 | 0 | 0 | 0 | 0 | — | — | 0 / 1349 | 0,00 % |
| contratos | 1.0.1 | 0 | 0 | 0 | 0 | — | — | 0 / 1349 | 0,00 % |
| cliente | 1.0.0 | 1952 | 0 | 0 | 0 | 94,45 % | 83,04 % | 538 / 14609 | 3,68 % |
| cliente | 1.0.1 | 1952 | 0 | 0 | 0 | 93,68 % | 82,92 % | 402 / 14697 | 2,74 % |
| servidor | 1.0.0 | 3055 | 0 | 0 | 0 | 97,45 % | 90,50 % | 74 / 8833 | 0,84 % |
| servidor | 1.0.1 | 3055 | 0 | 0 | 0 | 97,43 % | 90,50 % | 74 / 8846 | 0,84 % |
| aplicacion | 1.0.1 | 8 | 0 | 0 | 0 | 92,13 % | 95,83 % | 0 / 309 | 0,00 % |
| global | 1.0.0 | 5007 | 0 | 0 | 0 | 95,39 % | 85,83 % | 612 / 24791 | 2,47 % |
| global | 1.0.1 | 5015 | 0 | 0 | 0 | 94,81 % | 85,80 % | 476 / 25201 | 1,89 % |

Ambas construcciones finalizaron con **BUILD SUCCESS**. Cobertura global ponderada por los contadores de JaCoCo de los módulos medidos. Contratos no genera datos de ejecución.

El ejecutable local `aplicacion/target/radiodiagnostico-1.0.1.jar` ocupa 2.338.267 bytes. SHA-256 `fd501a1bebcc0407db6bc0383bbf74463861e9eb4864d9c6e323e5e54a7d6959`. Arranque externo, cuatro roles, navegación de CU00 a CU21 y cierre con sesión activa comprobados mediante automatización. Ver [procedimiento y bloques eliminados](Informe-1.0.1.md). Las mediciones iniciales corresponden al hotfix anterior al ajuste de CPD. Los hashes cambiarán al reconstruir la entrega.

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

Consultar el [informe local](Informe-1.0.1.md) y ejecutar la [matriz de aceptación](pruebas/Transicion-1.0.1.md). La simulación es local, monousuario y volátil. Revisar la revocación de sesiones, las rutas de permisos aplicados, la independencia del JAR, la usabilidad en pantallas pequeñas y el cierre. Verificar de nuevo el objetivo inferior al 3 % en cliente y globalmente tras sincronizar la rama. Las pruebas locales no sustituyen CI.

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
