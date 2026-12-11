# Plan JUnit, integración y calidad

El [resumen de cierre](../CU18-resumen-testing-cliente.md) recoge los resultados de la ejecución automatizada y la confirmación humana. El resto del documento conserva el plan aprobado como referencia.

## Fuentes de trabajo

- HEAD cliente `cc7e9eef766c0ff94493f91106ebef23ffe7d755` en `feature/CU18-cliente`, copia `ISO26-ISO2-3C1.03-6`. La revisión parte de árbol limpio. Base servidor `76864b3ec9d32913a4ce990f6467e03d9fdde3e4` y `origin/develop` local `3aa7d8b74ef84884978c6cfea81a6b74e8b75e4d`. PR #154 abierta con servidor aún pendiente de integración. [PR #154](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/154)
- Maven padre 0.6.0-SNAPSHOT, contratos 0.9.0-SNAPSHOT, cliente 1.17.0-SNAPSHOT y servidor 1.9.0-SNAPSHOT.
- DECISIONS.md, diseños CU18 cliente y servidor, PlantUML cliente, catálogos CU18 servidor y regresión CU01, matrices existentes del servidor y clases MVC, autenticación, configuración, navegación y contrato del cliente. D-0014 conserva su estado pendiente de ratificación.
- CU01 aporta `RegresionCu01PorCu18Test` y `Cu18Cu01SwingIntegracionTest`. CU09 aporta `ControladorInformesImagenesTest` y su patrón de concurrencia. CU05 aporta `ControladorConsultaSeguimientoPacienteTest` y el montaje de navegación. CU04 aporta el precedente de pruebas de vista y modelo Swing.

## Clases propuestas

| Ámbito | Clase | Casos |
| --- | --- | --- |
| cliente/src/test/vista | VistaRolesPermisosTest | VIS-01 a VIS-04 |
| cliente/src/test/modelo | EstadoRolesPermisosTest | MOD-01 a MOD-04 |
| cliente/src/test/controlador | ControladorRolesPermisosConsultasTest | CON-02, PW-C |
| cliente/src/test/controlador | ControladorRolesPermisosCambiosTest | PW-R, PW-P |
| cliente/src/test/controlador | ControladorRolesPermisosErroresTest | ERR-01 a ERR-03, PW-E |
| cliente/src/test/controlador | ControladorRolesPermisosConcurrenciaTest | ASY-01 a ASY-05, PW-S |
| cliente/src/test/configuracion | AplicacionClienteRolesPermisosTest | NAV-02, PW-N |
| servidor/src/test, paquete de integración Swing | Cu18RolesPermisosSwingIntegracionTest | CON-01, ROL-01/02/04, PER-01 a PER-04, NAV-01, INT-01 a INT-03 |
| servidor/src/test, regresión existente | CambiosRolCu18Test | Evidencia para ROL-03 según la ruta pública y el fixture disponible |

Los caminos de la tabla indican ámbitos de prueba. Ubicar cada clase en `src/test/java` y en el paquete correspondiente del repositorio. Los CSV pueden alimentar `@MethodSource` con ID PW en el nombre de invocación. Mantener separadas las comprobaciones dirigidas cuyo oráculo incluye varias fases de la misma mutación.

### Integración y sincronización

1. Crear la semilla real con dos administradores, dos cuentas homónimas con UUID distintos, una cuenta deshabilitada y citas con al menos dos titulares. Crear `ComposicionSeguridad.enMemoria` con los servicios de CU18 y CU01 y un SSO sintético.
2. Inyectar `sesiones()` y `rolesPermisos` en la fábrica protegida. Autenticar y navegar en Swing mediante acciones de componentes en EDT. Las observaciones de dominio pueden usar otra sesión real como testigo. Emplear la fábrica protegida de CU01 o sus operaciones reales para comprobar la titularidad y revocación.
3. En pruebas del cliente sin servidor, usar dobles del contrato para provocar las ramas de presentación y fallos técnicos. Para probar decisiones del diálogo en headless sin sustituir el controlador ni los servicios reales, se propone una pequeña inyección de confirmador siguiendo el precedente de CU12. Su implementación y revisión quedan pendientes. El diálogo real se acredita en MAN-04/05/06/08/09.
4. Capturar llamadas con barreras y liberar respuestas controladas. Usar listeners para cambios de modelo y un centinela EDT para comprobar capacidad de respuesta; limitar las esperas con timeout. Los datos nuevos se verifican antes de soltar un trabajo obsoleto. Para una escritura retenida se observa tanto la exclusión durante la reentrada como la posterior consulta.
5. Contrastar estado y revisiones mediante el contrato real. Para SIN_CAMBIO y conflicto, distinguir los efectos de la modificación preparatoria de los efectos de la acción observada. Para negar de forma real resultados de sesión, reutilizar la revocación y las comprobaciones del catálogo de servidor.

### Riesgos de montaje

- La guarda de último administrador puede quedar antecedida por autoprotección en la ruta pública. Verificar el rechazo real visible y utilizar la evidencia servidor para aislar la invariante cuando el fixture lo permita.
- El contrato agrupa los motivos de ACCESO_DENEGADO. Los oráculos de cliente comprueban limpieza y ciclo de sesión, y los casos reales distinguen sus precondiciones.
- Coordinar el montaje en servidor/src/test preserva la dependencia de producción de cliente hacia contratos. La integración ejecutable y CU19 quedan fuera de esta disciplina.
- El futuro lanzamiento gráfico necesita un entorno de escritorio con las fuentes y aspecto del sistema. Conservar al menos una ejecución a tamaño mínimo y otra ampliada.

## QA y evidencia futura

| ID | Fuente y procedimiento propuesto | Criterio |
| --- | --- | --- |
| QA01 | Ejecutar el reactor con `mvn "-Djava.awt.headless=true" clean verify`. Guardar log y sumar los XML Surefire por módulo, conservando el detalle por ID. | 4.047 pruebas de referencia conservadas y crecimiento explicado. 100 % superadas, cero fallos, errores u omisiones injustificadas. |
| QA02 | Guardar HTML y XML JaCoCo del módulo cliente y la salida de los checks del POM. Anotar commit y contadores absolutos. | Líneas globales > 80 %, ramas ≥ 65 %. Comparar también con 86,40 % y 72,77 % de referencia. |
| QA03 | Guardar HTML y XML JaCoCo del módulo servidor. | Líneas globales > 80 %, ramas ≥ 65 %. Verificar suite de regresión protegida. |
| QA04 | Extraer LINE y BRANCH de JaCoCo para VistaRolesPermisos, EstadoRolesPermisos, ControladorRolesPermisos y sus clases internas. Reportar aparte los métodos nuevos de composición. | Identificar las ramas de negocio y seguridad aún sin evidencia; añadir casos con oráculo funcional. |
| QA05 | Ejecutar PMD CPD sobre Java de producción de cliente y servidor, con versión y umbral de tokens registrados antes de medir. Conservar el informe XML y calcular líneas distintas marcadas como duplicadas sobre líneas de Java escaneadas, con ambos valores y exclusiones explícitos. | Duplicación < 3 %. Mantener el alcance y umbral reproducibles, sin cambiar POM ni ocultar duplicados. |
| QA06 | Registrar enlace y SHA de CI del futuro commit de Testing. Contrastar orden, versiones, resultado y reportes disponibles con QA01. | CI verde para el mismo conjunto publicado. |

La cobertura de combinaciones se acredita ejecutando los dos verificadores del paquete. Los objetivos Each-Use y Pairwise son 100 % del espacio factible de cada familia. La cobertura de código y la ejecución de JUnit deberán acreditarse en su fase.
