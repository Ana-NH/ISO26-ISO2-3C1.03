# Evidencias de CU18 cliente

Los 12 recorridos MAN-01 a MAN-12 están superados según confirmación humana del 10 de diciembre de 2026. La [guía gráfica](../../CU18-guia-verificacion-manual.md) conserva el procedimiento y los nombres de captura previstos.

Inventario al cierre: se han localizado dos imágenes locales de la implementación, `CU18-usuarios-y-roles.png` y `CU18-permisos-por-rol.png`. Son renderizados Swing headless anteriores a los ajustes de Testing. El directorio de evidencias de Testing contiene este índice y no se han aportado capturas de la ejecución manual identificadas por MAN. La confirmación humana acredita el resultado de los recorridos.

| Evidencia | Material que se debe incorporar al informe de pruebas |
| --- | --- |
| QA01 | Surefire, resumen del reactor y trazabilidad de las 118 invocaciones CU18 |
| QA02 | Contadores y cobertura de cliente en JaCoCo |
| QA03 | Contadores y cobertura de servidor en JaCoCo |
| QA04 | Contadores específicos de vista, modelo y controlador CU18 y sus clases anidadas |
| QA05 | PMD CPD 3.26.0, comparación con el commit de diseño y denominadores declarados |
| QA06 | Resultado de CI en el SHA de la futura PR. Pendiente de publicación. |

Para el histórico y las evidencias globales, usar el mismo SHA y los mismos XML que en el informe individual. Anotar los defectos y sus pruebas de regresión. Las capturas manuales acreditan la interacción real con la ventana y el diálogo.
