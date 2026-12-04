# Diseño y resultados de pruebas de CU13 cliente

## 1. Información general

| Campo | Valor |
|---|---|
| Requisito | RF13 · Asignar, reprogramar y cancelar citas |
| Actor | Personal administrativo |
| Issue | #92 |
| Fase e iteración | Construcción, iteración 2 |
| Release objetivo | v0.2.0 |
| Versiones Maven para el PR | Cliente `1.7.0-SNAPSHOT`, servidor `1.1.0-SNAPSHOT`, contratos y padre `0.1.0-SNAPSHOT` |
| Referencia de integración | `f71b08f` |

Las búsquedas permiten seleccionar solicitudes, citas y huecos y comprobar los efectos de las escrituras. La verificación abarca los contratos y DTO, el adaptador, las consultas del servidor, el MVC Swing, la navegación y la composición con CU00, CU06, CU12 y CU14.

## 2. Estrategia

- JUnit Jupiter para contratos, adaptador, repositorios a través del servicio, modelo, vista, controlador y navegación.
- Swing en el EDT, ejecución headless, confirmación inyectada y esperas acotadas con latches y temporizadores Swing. Se verifica la ejecución del contrato fuera del EDT.
- Integración con adaptadores, servicios y repositorios reales compartidos. Se controlan SSO, identidad médica, catálogo y respuesta a la confirmación como dependencias de la prueba.
- Regresión de todas las suites mediante `mvn -Djava.awt.headless=true clean verify` con Java 21.
- Las comprobaciones visuales quedan pendientes de ejecución humana.

## 3. Particiones y límites

| Entrada | Valores |
|---|---|
| DNI e ID de médico | Vacío, blanco, válido de un carácter, con blancos exteriores, con y sin resultados. En servidor también nulo. |
| Fecha | Vacía, blanca, formato incorrecto, imposible (`2027-02-29`), válida (`2028-02-29`), nula en servidor. |
| Selección | Ausente, primera y última fila en un listado múltiple. Variar una selección cada vez. |
| Listados | Vacío, unitario y múltiple. Citas con todos los estados, incluida la cancelación histórica. |
| Sesión | Administrativa vigente, ausente, otro rol y nueva sesión administrativa con distinta identidad de objeto. |
| Respuesta | Con datos, vacía, rechazo funcional, fallo técnico. En escrituras confirmadas, resultados independientes de refresco. |

## 4. Each-Use y trazabilidad

Todos los casos trazan a RF13. Las letras A, R y C identifican asignación, reprogramación y cancelación.

| ID | Precondición y entrada | Resultado esperado |
|---|---|---|
| DTO-01 | Cita y solicitud con valores distinguibles. Cada estado y prioridad. | Mapeo campo a campo e histórico conservado. Los DTO administrativos omiten indicación y justificación clínicas. |
| ADP-01 | Invocar cada método con servicio controlado. | Se delegan los argumentos exactos y se conserva la distinción entre rechazo y fallo técnico. |
| SRV-01 | Solicitudes pendientes y citadas de más de un DNI. Alterar la copia consultada. | Solo pendientes del DNI solicitado. El registro real permanece intacto. |
| SRV-02 | Citas de distintos DNI y estados. Alterar la cita histórica devuelta. | Histórico completo del DNI y copia defensiva. El paciente inactivo se cubre en INT-03. |
| SRV-03 | Huecos de distintos médicos, fechas y estados, con asociación incompatible. | Solo huecos disponibles sin cita del médico y fecha solicitados. Copia defensiva. |
| SRV-04 | IDs nulos, vacíos y blancos, fecha nula y criterios sin coincidencias. | Rechazo de parámetros inválidos; lista vacía con criterios válidos sin coincidencias. |
| MOD-01 | Cambiar listas de origen tras guardar los resultados y limpiar el modelo. | Instantáneas protegidas y estado vacío tras limpiar. |
| VIS-01 | Mostrar listados y seleccionar una cita; cambiar el DNI con un mensaje visible. | Estado y columnas correctos, histórico visible, tablas de paciente y selecciones vacías y mensaje retirado. |
| VAL-01 | Recorrer las clases de DNI, médico y fecha en Swing. | Rechazo local de blancos y fechas inválidas; normalización de blancos y conversión de fecha en las válidas. |
| ESC-A | Solicitud y hueco seleccionados, ausencia de solicitud sola y ausencia de hueco solo. | Una invocación con los IDs seleccionados cuando ambos existen. Cero escrituras en las dos variantes incompletas. |
| ESC-R | Cita y hueco seleccionados, ausencia de cita sola y ausencia de hueco solo. | Una invocación con los IDs seleccionados cuando ambos existen. Cero escrituras en cada variante incompleta. |
| ESC-C | Cita seleccionada con confirmación afirmativa, negativa o contexto cambiado. Repetir sin cita. | Solo una confirmación afirmativa vigente escribe. Sin cita no hay escritura ni confirmación. |
| ESC-ERR | Cada escritura con rechazo funcional y fallo técnico. | Una invocación, sin reintento ni confirmación. Se invalidan las selecciones antiguas y se permite consultar de nuevo. |
| REF-01 | Escritura confirmada sin agenda consultada. | Refresca al paciente, sin consultar agenda ni avisar sobre ella. |
| ASI-01 | Escritura detenida con latch e intento de una segunda operación. | El EDT atiende eventos y la segunda operación queda bloqueada. |
| ASI-02 | Consulta y escritura pendientes; abandonar el panel o sustituir sesión por otra administrativa. | Se descarta el resultado anterior, incluido el mensaje. El bloqueo se conserva hasta que termina la operación. |
| NAV-01 | Todos los roles, acceso sin sesión y composición sin CU13. | Solo se entra con tarjeta y sesión administrativas, si CU13 está registrado. |
| NAV-02 | Salir mediante Volver con sesión válida, ir al inicio, cambiar al rol médico y pulsar Volver tras perder la sesión. | Cada salida oculta CU13 y lo desactiva una sola vez. Quedan visibles, respectivamente, el área administrativa, el login, el área médica y el login. |
| NAV-03 | Recorrer los cuatro constructores públicos y las seis sobrecargas de las fábricas anteriores. Autenticar con CU00 y abrir y cerrar las pantallas configuradas. Comprobar también la fábrica conjunta de CU13. | Las composiciones anteriores conservan el login y las rutas de entrada y vuelta según el rol, sin registrar CU13 ni su botón. La fábrica conjunta registra una vez cada pantalla del flujo de citación. |

## 5. Matrices Pairwise

### PW-REF · Refresco tras escritura confirmada

Precondición común: operación confirmada con paciente y agenda previamente consultados. Cada refresco se intenta aunque falle el otro. Se conserva el éxito de la escritura y cada listado válido. Un fallo vacía el listado afectado y señala que requiere volver a consultarse. La escritura se ejecuta una sola vez. Sin agenda previa se aplica REF-01.

| ID | Operación | Refresco paciente | Refresco agenda |
|---|---|---|---|
| PW-REF-01 | A | OK | OK |
| PW-REF-02 | A | Fallo | Fallo |
| PW-REF-03 | R | OK | Fallo |
| PW-REF-04 | R | Fallo | OK |
| PW-REF-05 | C | OK | OK |
| PW-REF-06 | C | Fallo | Fallo |

Pares aplicables y cubiertos: operación/paciente 6/6, operación/agenda 6/6, paciente/agenda 4/4. Total 16/16 (100 %). El éxito de reprogramación con ambos refrescos correctos se incluye en INT-02.

### PW-CON · Consultas asíncronas

Precondición común: sesión administrativa vigente y criterio válido al iniciar. En contexto vigente se publica el resultado o el tipo de error. En contexto obsoleto no se muestra la respuesta anterior.

| ID | Consulta | Resultado | Contexto al finalizar |
|---|---|---|---|
| PW-CON-01 | Paciente | Con datos | Vigente |
| PW-CON-02 | Agenda | Con datos | Obsoleto |
| PW-CON-03 | Paciente | Vacío | Obsoleto |
| PW-CON-04 | Agenda | Vacío | Vigente |
| PW-CON-05 | Paciente | Rechazo funcional | Vigente |
| PW-CON-06 | Agenda | Rechazo funcional | Obsoleto |
| PW-CON-07 | Paciente | Fallo técnico | Obsoleto |
| PW-CON-08 | Agenda | Fallo técnico | Vigente |

Pares aplicables y cubiertos: consulta/resultado 8/8, consulta/contexto 4/4, resultado/contexto 8/8. Total 20/20 (100 %).

## 6. Integración y regresión

| ID | Precondición y acción | Resultado esperado |
|---|---|---|
| INT-01 · RF13-A | Alta por CU12, solicitud por CU06 y hueco por CU14. Autenticar mediante CU00 y asignar en Swing. | La solicitud desaparece de pendientes, la cita aparece PROGRAMADA y CU14 refleja la ocupación. |
| INT-02 · RF13-R | Cita programada y segundo hueco real. Reprogramar. | Se conserva el ID, se cambia fecha y hueco, se libera el origen, se ocupa el destino y se actualizan ambos listados. |
| INT-03 · RF13-C | Inactivar por CU12 al paciente con cita. Consultar y confirmar cancelación. | Se conserva la cita CANCELADA, la solicitud vuelve a pendientes y CU14 refleja la liberación. |
| INT-04 · RF13-A/R | Bloquear mediante CU14 el hueco que Swing ya había consultado. Intentar asignación y reprogramación. | Rechazo y conservación de las asociaciones previas. En reprogramación se mantiene ocupado el origen. |
| REG-01 | Ejecutar la verificación completa. | Registrar Surefire y JaCoCo por módulo; comprobar regresiones en los CU anteriores. |

## 7. Correspondencia con JUnit

| Clase | Casos |
|---|---|
| `GestionCitasAdministrativasAdaptadorTest` | DTO-01, ADP-01 |
| `ConsultasGestionCitasAdministrativoTest` | SRV-01 a SRV-04 |
| `EstadoGestionCitasAdministrativasTest` | MOD-01 |
| `ControladorGestionCitasAdministrativasTest` | VIS-01, VAL-01, ESC-A/R/C, ESC-ERR, REF-01, ASI-01/02 y ambas matrices |
| `AplicacionClienteGestionCitasTest` | NAV-01 a NAV-03 |
| `GestionCitasClienteCu13IntegracionTest` | INT-01 a INT-04 |

## 8. Comprobaciones manuales

| ID | Acción | Verificación | Estado |
|---|---|---|---|
| MAN-01 | Entrar como administrativo y recorrer las consultas con teclado y ratón. Redimensionar. | Foco, tabulación, legibilidad de tablas y mensajes. | Pendiente |
| MAN-02 | Asignar, reprogramar, rechazar y confirmar cancelaciones. Cambiar DNI y salir. | Confirmación comprensible, histórico visible y retirada de información al cambiar de contexto. | Pendiente |

## 9. Calidad y limitaciones

Cero fallos, errores u omisiones. Líneas al menos 75 %, con objetivo superior al 80 %. Ramas al menos 65 %. Duplicación inferior al 3 %, evaluada mediante PMD CPD con el procedimiento de CU14. Se mantienen pendientes la autorización efectiva del servidor, la coordinación con bajas concurrentes de CU12 y la migración de CU01. La restricción de rol probada es gráfica. El contrato de CU06 usa la identidad médica proporcionada en la composición.

## 10. Resultados de ejecución

Verificación definitiva del 04/12/2026 con Java 21.0.13.1 y Maven 3.9.16. Después de incorporar `origin/develop` (`7728b53`), se verificaron el cliente `1.7.0-SNAPSHOT`, el servidor `1.1.0-SNAPSHOT` y los contratos `0.1.0-SNAPSHOT`. `mvn -Djava.awt.headless=true clean verify` terminó con `BUILD SUCCESS`. Los XML de Surefire registran los siguientes resultados.

| Módulo | Pruebas nuevas | Total | Fallos | Errores | Omisiones |
|---|---:|---:|---:|---:|---:|
| Cliente | 49 | 466 | 0 | 0 | 0 |
| Servidor | 23 | 897 | 0 | 0 | 0 |
| Total | 72 | 1363 | 0 | 0 | 0 |

El módulo contratos carece de suite propia. El mapeo y el uso de los contratos se ejercitaron desde cliente y servidor.

| Suite nueva | Invocaciones superadas |
|---|---:|
| `ControladorGestionCitasAdministrativasTest` | 41 |
| `AplicacionClienteGestionCitasTest` | 7 |
| `EstadoGestionCitasAdministrativasTest` | 1 |
| `GestionCitasAdministrativasAdaptadorTest` | 11 |
| `ConsultasGestionCitasAdministrativoTest` | 7 |
| `GestionCitasClienteCu13IntegracionTest` | 5 |

Se ejecutaron los casos automáticos de las tablas Each-Use, las seis filas de PW-REF y las ocho de PW-CON. La prueba `matricesCubrenTodosLosPares` enumeró las parejas de las filas ejecutables y verificó 16/16 y 20/20. Las ausencias de solicitud y hueco al asignar, cita y hueco al reprogramar, y cita al cancelar se ejecutaron por separado y produjeron cero escrituras. Las escrituras pendientes se probaron con abandono del panel, cambio de sesión con reentrada y cambio de sesión sin reentrada. Las pruebas PW-REF y VIS-01 cubren el refresco independiente y el borrado del mensaje al cambiar el DNI.

La verificación definitiva incluye las aserciones de destino de NAV-02 y las rutas de login, entrada y vuelta de las diez composiciones anteriores de NAV-03. Las siete pruebas de `AplicacionClienteGestionCitasTest` se superaron.

### JaCoCo

Se comprobaron los XML de `target/site/jacoco/jacoco.xml` de cliente y servidor. Los totales específicos agrupan las clases de producción nuevas y adaptadas de esta etapa y sus clases anidadas. Las filas de clases comunes reflejan su cobertura completa. Las interfaces sin código ejecutable quedan fuera de los contadores.

| Alcance | Líneas cubiertas/total | Ramas cubiertas/total |
|---|---:|---:|
| Cliente global | 2315/2409 (96,10 %) | 643/754 (85,28 %) |
| Servidor global | 933/985 (94,72 %) | 430/485 (88,66 %) |
| Cliente CU13 con clases comunes adaptadas | 667/692 (96,39 %) | 200/234 (85,47 %) |
| Servidor, etapa cliente CU13 | 194/194 (100,00 %) | 75/77 (97,40 %) |
| EstadoGestionCitasAdministrativas | 17/17 | 0/0 |
| VistaGestionCitasAdministrativas | 124/127 | 13/16 |
| ControladorGestionCitasAdministrativas | 169/179 | 84/98 |
| AplicacionCliente | 115/126 | 20/24 |
| NavegadorAplicacion | 242/243 | 83/96 |
| GestionCitasAdministrativasAdaptador | 20/20 | 0/0 |
| GestionCitasAdministrativoImpl | 118/118 | 58/60 |
| RepositorioSolicitudesEnMemoria | 29/29 | 14/14 |
| GestionAgendasAdaptador | 20/20 | 3/3 |
| ComposicionCitasAdministrativas | 7/7 | 0/0 |

El módulo contratos no generó un informe JaCoCo propio. Los informes disponibles cumplen el mínimo de líneas y ramas y el objetivo superior al 80 % de líneas.

### PMD CPD

La medición de cierre ejecutó `mvn org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd` con `BUILD SUCCESS`. Como en CU14, se contaron las líneas físicas únicas de los intervalos duplicados de cada `target/cpd.xml` y se dividieron por las líneas no vacías de Java de producción del módulo.

| Módulo | Duplicadas/total | Duplicación |
|---|---:|---:|
| Cliente | 38/3892 | 0,98 % |
| Servidor | 0/2331 | 0,00 % |
| Contratos | 0/326 | 0,00 % |

Los tres módulos cumplen el objetivo de duplicación inferior al 3 %. No se detectaron defectos de producción en los casos ejecutados. MAN-01 y MAN-02 siguen pendientes de ejecución humana.
