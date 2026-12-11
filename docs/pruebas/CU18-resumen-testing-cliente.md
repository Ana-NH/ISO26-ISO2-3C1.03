# CU18 cliente · Cierre de Testing

RF18 · Rama `feature/CU18-cliente` · Confirmación manual recibida el 10 de diciembre de 2026.

## Resumen para la Wiki

| Evidencia | Resultado acreditado |
| --- | --- |
| QA01 · Surefire | 4.165 pruebas globales superadas, con 0 fallos, errores u omisiones. Se mantienen las 4.047 de referencia. Se añadieron y superaron 118 pruebas de CU18 cliente, 105 en el módulo cliente y 13 de integración real en el ámbito test de servidor. |
| Cobertura combinatoria de ejecución | 87 filas Pairwise superadas, con trazabilidad individual en Surefire. Each-Use 73/73 y Pairwise 240/240 pares factibles. |
| QA04 · JaCoCo MVC de CU18 cliente | 540/586 líneas (92,15 %) y 283/339 ramas (83,48 %), incluidas las clases internas. |
| QA05 · PMD CPD 3.26.0 | 136/23.568 líneas duplicadas en Java de producción (0,5771 %). Los tres grupos detectados son preexistentes. |
| Verificación gráfica | MAN-01 a MAN-12, 12/12 superados según confirmación humana del 10 de diciembre de 2026. |
| QA06 · Integración continua | Pendiente de vincular al SHA publicado de la PR. |

La verificación manual confirmó los recorridos de autenticación, acceso desde el menú, listado, cuentas homónimas, cambio de rol, cancelación, catálogo, retirada y restitución de permisos, restricciones, conflicto, regreso y cierre. El [registro de evidencias](evidencias/CU18-cliente/README.md) recoge dos imágenes locales anteriores a Testing. Las imágenes de los recorridos MAN no se han aportado para esta actualización.

[Catálogo de pruebas](CU18-casos-prueba-cliente.md) · [Guía manual](CU18-guia-verificacion-manual.md) · [Verificador Surefire](CU18-matrices-cliente/verificar-ejecuciones.py)

## Texto para la Pull Request

Se completa Testing del cliente Swing de CU18 (RF18). Las 118 pruebas nuevas pasaron, incluidas 105 del módulo cliente y 13 de integración con el servidor real. El reactor superó 4.165 pruebas sin fallos, errores ni omisiones. Las 87 filas parametrizadas acreditan 73/73 niveles Each-Use y 240/240 pares Pairwise. JaCoCo MVC registró 92,15 % de líneas y 83,48 % de ramas. PMD CPD registró 0,5771 % de duplicación global, con todos los grupos detectados ya presentes en la base.

La ingeniera confirmó los 12 recorridos MAN-01 a MAN-12 como superados el 10 de diciembre de 2026. El catálogo, la guía manual y el índice de evidencias acompañan la entrega. QA06 se vinculará al resultado de CI de la PR.
