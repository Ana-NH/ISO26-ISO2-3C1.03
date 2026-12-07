# Diseño de casos de prueba — CU02 Cliente

## 1. Información general

- Caso de uso CU02 — Notificaciones y recordatorios del paciente.
- Requisito funcional RF02. Actor principal `PACIENTE`.
- Módulo `cliente`. Integración cliente-servidor en `servidor` con alcance `test`.
- Fase de Construcción, iteración 5, release objetivo `v0.5.0`.
- Rama `feature/CU02-cliente`. Diseño del 07/12/2026.
- Issue [#139](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/139). Resultados registrados el 08/12/2026. La verificación final de `1.14.0-SNAPSHOT` figura en la sección 14.4.

## 2. Objetivo

Verificar la consulta de todos los avisos propios y de los pendientes, la presentación de los tres tipos y el marcado como leído. Comprobar la confirmación, los errores, las transiciones asíncronas y el acceso desde la sesión de CU00. RF02 comprende también la generación, programación y entrega de avisos, cuyos acuerdos siguen pendientes. Los avisos precargados permiten verificar la consulta y el marcado de datos ya disponibles. [Diseño cliente](../diagramas/CU02-diseno-cliente.puml) · [Diseño y alcance del servidor](CU02-casos-prueba.md#objetivo-requisitos-y-clases-bajo-prueba)

## 3. Elementos objeto de prueba

| Elemento | Comportamiento observable |
| --- | --- |
| `VistaNotificacionesPaciente` | Tabla, selección simple, detalle del mensaje, controles, estados de carga y mensajes. |
| `EstadoNotificacionesPaciente` | Copia de los DTO, modo de consulta y resolución de la selección por ID. |
| `ControladorNotificacionesPaciente` | Delegación al contrato, confirmación y errores, refresco, serialización y descarte por sesión o activación. |
| `AplicacionCliente`, `ControladorAutenticacion`, `NavegadorAplicacion` | Composición opcional, enlace por referencia de sesión, tarjeta del paciente, vuelta y cierre comunes. |
| `NotificacionesPaciente`, `NotificacionDto` y `TipoNotificacionDto` | Tres operaciones compartidas, contenidos y tipos de transferencia. |
| `NotificacionesPacienteAdaptador`, `GestionNotificacionesPacienteService`, `ServicioSesiones` | Enlace a la sesión efectiva, titularidad, conversión, validación e idempotencia. |

## 4. Estrategia de pruebas

- JUnit Jupiter según el POM raíz. Las pruebas unitarias en `cliente/src/test/java` usan vista, estado, controladores y navegador reales. Se controlan únicamente las respuestas de las interfaces inyectadas y se observan secuencias, datos, llamadas y callbacks.
- Las pruebas de integración residen en `servidor/src/test/java`. Se componen en una JVM los componentes reales de ambos módulos. Se reutilizan el doble del proveedor SSO y el almacén de pruebas de CU02 para sus respectivas dependencias. El filtro y el marcado se ejercitan en el servicio real. [Decisiones D-007, D-0012 y D-0013](../../DECISIONS.md)
- Crear y manipular Swing, pulsar botones, seleccionar filas y leer sus propiedades mediante `SwingUtilities.invokeAndWait` desde el hilo de JUnit. Usar paneles y la composición headless existente sin abrir ventanas. Identificar botones por etiqueta y observar tablas, selección, modelo Swing y mensajes a través de los componentes públicos. Para el navegador headless, verificar la tarjeta activa y la visibilidad de los controles dentro de ella sin usar `isShowing()` como evidencia de una ventana abierta.
- Usar `CountDownLatch` o señales equivalentes de entrada y liberación fuera del EDT para retener llamadas. Esperar con límite a cambios observables mediante escuchas Swing o un `javax.swing.Timer` de prueba. En cada liberación comprobar tanto el orden de llamadas como el resultado visible. Registrar mutaciones de tabla, mensajes y callbacks durante los casos de descarte. En la reentrada de la misma sesión, la nueva consulta constituye una señal positiva de que terminó la anterior. Para el descarte puro, usar una observación negativa acotada tras liberar la respuesta y comprobar el estado de la sesión activa. La salida del doble y un único vaciado del EDT carecen de valor como señal de ejecución de `SwingWorker.done()`.
- Dejar la liberación de latches y la retirada de escuchas en la limpieza de cada prueba. Mantener libre el EDT, evitar `Thread.sleep` como sincronización y conservar la visibilidad de los métodos privados. Registrar si las llamadas al contrato ocurren fuera del EDT y si los callbacks observados llegan por el EDT.
- Cada fila del catálogo es un caso previsto. En los métodos parametrizados, el identificador de fila será el nombre de la invocación. Una secuencia con varios pasos cuenta como un caso.

## 5. Clases de equivalencia y datos de prueba

Cada caso usa una preparación nueva, salvo las transiciones que se indican dentro de la propia fila. A es el paciente `12345678A`. B usa `99999999X` y C usa `99999999Z`. C tiene cero avisos. En las pruebas de sesión con varios pacientes, un doble del límite `ProveedorSSO` añade las credenciales ficticias de B y C y conserva las del `ProveedorSSOMock` existente para A y los otros roles.

| Aviso | ID | Titular | Tipo | Mensaje | Fecha de envío | Lectura inicial de la preparación |
| --- | --- | --- | --- | --- | --- | --- |
| A1 | `NOTIF-001` | A | `RECORDATORIO_CITA` | `Recordatorio ficticio de cita` | `2026-04-14T09:00` | Pendiente |
| A2 | `NOTIF-002` | A | `PREPARACION_PREVIA` | `M2` | `2026-04-13T18:30` | Pendiente |
| A3 | `NOTIF-003` | A | `DISPONIBILIDAD_INFORME` | `Informe de prueba disponible` | `2026-04-12T12:15` | Leída |
| B1 | `NOTIF-004` | B | `DISPONIBILIDAD_INFORME` | `Aviso exclusivo de B` | `2026-04-15T08:20` | Pendiente |

`M2` se forma con `"Mensaje ficticio de preparación.\n"`, veinte repeticiones de `"Detalle de ejemplo. "` y el sufijo `"FIN-CU02"`. La vista debe conservar el contenido completo. En integración, A3 se prepara como leído mediante la operación del dominio antes de cargar el almacén de prueba. Los DTO carecen de DNI y referencia de sesión.

| Factor | Valores representativos y restricciones |
| --- | --- |
| Modo de consulta | `T` Todas y `P` Pendientes. Entrar o reabrir comienza en T. Actualizar y el refresco tras el marcado usan el modo activo. Los DTO leídos solo pertenecen a los listados de T. |
| Consulta | Lista de cero, uno o varios avisos, fallo técnico `IllegalStateException` o denegación `SecurityException`. El conjunto de pendientes puede estar vacío aunque existan avisos leídos. |
| Selección en Swing | Sin selección, aviso leído y aviso pendiente. El botón de marcado exige una selección pendiente y una instantánea vigente. Seleccionar solo muestra el mensaje. |
| ID enviado a la frontera compartida | `null`, `""`, `" "`, propio pendiente, propio leído, ajeno y ausente. Nulo, vacío y blanco se ejercitan directamente en el adaptador porque la vista carece de un campo editable para el ID. |
| Marcado | `true`, `false`, `IllegalArgumentException`, `IllegalStateException` y `SecurityException`. El refresco ocurre únicamente tras `true` o `false`. |
| Contexto de UI | Activación vigente, salida, reapertura con la misma instancia de sesión y cambio a otra sesión, aunque conserve el mismo rol. La sesión ligada puede faltar, estar vigente, expirar o revocarse. |
| Rol en CU00 | `PACIENTE`, `MEDICO`, `ADMINISTRATIVO` y `ADMINISTRADOR`. El acceso a CU02 exige además que exista un contrato ligado para la sesión activa. |

Los límites del catálogo son cero frente a un aviso, una selección frente a ninguna, el ID de longitud cero frente a un espacio, texto de más de una línea y el instante exacto de expiración en integración. Las validaciones de los campos del dominio corresponden al catálogo de servidor. [Casos del modelo de dominio](CU02-casos-prueba.md#modelo-real-matriz-del-constructor-y-transición)

## 6. Diseño Each-Use

Las matrices Q y M cubren respectivamente los 8 y 12 niveles de sus factores. Las siguientes pruebas complementarias cubren los 27 niveles representativos de siete factores. El recuento se hace por factor y nivel, aunque una misma fila cubra varios valores o sirva a más de un factor.

| Factor complementario | Niveles cubiertos | Testigos del catálogo |
| --- | --- | --- |
| Tipo de aviso | 3/3 | VIS01 e INT01 presentan los tres tipos. |
| Estado visible | 2/2 | VIS01 e INT02 comparan Pendiente y Leída. |
| Selección de la vista | 3/3 | CTR04 sin selección, CTR05 leído y CTR06 pendiente. |
| Tamaño de lista | 3/3 | VIS04 cero, VIS02 uno y VIS01 varios. |
| Rol | 4/4 | NAV01–NAV04. |
| Clase de ID en la frontera | 7/7 | INT03 propio pendiente y propio leído, INT04 ajeno, INT05 ausente e INT06–INT08 nulo, vacío y blanco. |
| Disponibilidad de la sesión o de su enlace | 5/5 | INT01 vigente, CTR02 sin sesión, CTR03 sin contrato ligado, INT12 expirada e INT11 revocada. |

## 7. Diseño Pairwise

### 7.1. Matriz Q — Consulta asíncrona

Los factores son modo (`T`, `P`), desenlace de la respuesta original (`D` datos, `F` fallo técnico, `S` denegación) y contexto al entregarla (`V` misma activación vigente, `R` tarjeta reabierta en la misma sesión, `N` sesión nueva). Todo el producto de estos tres factores es factible. Una lista vacía se verifica por separado en VIS04, VIS05 e INT10. La salida sin reabrir se verifica en CTR08.

La preparación Q parte de A con una primera consulta T ya terminada. Desde ese estado, **Actualizar** en T o cambiar a P inicia la petición que se retiene. El doble registra la llamada correspondiente y entrega A1 en `D`. En R se pulsa **Volver** y se activa otra vez con la misma instancia de sesión. Debe verse «Esperando a que termine la operación en curso…» y la consulta nueva T, con A2, solo empieza al liberar la anterior. En N se desactiva, sustituye la instancia por la sesión de B y se activa. La consulta nueva T de B, con B1, termina mientras la llamada de A sigue retenida. R y N deben omitir tabla, mensajes y callback de denegación de la respuesta antigua.

Suite prevista `ControladorNotificacionesPacienteTest`. El método `consultaAsincronaSegunContexto` se parametriza por fila.

| ID | Modo | Desenlace | Contexto | Precondiciones | Resultado esperado | Técnica | Método o invocación JUnit | Resultado real |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Q01 | T | D | V | Preparación Q y transición de la fila. | A1 visible y controles de consulta disponibles. | Pairwise, asincronía | `consultaAsincronaSegunContexto[1]` | Superada |
| Q02 | P | D | R | Preparación Q y transición de la fila. | Solo A2 de la consulta nueva T. La respuesta antigua A1 se descarta. | Pairwise, asincronía | `consultaAsincronaSegunContexto[2]` | Superada |
| Q03 | T | D | N | Preparación Q y transición de la fila. | Solo B1. A1 no aparece ni altera los controles de B. | Pairwise, asincronía | `consultaAsincronaSegunContexto[3]` | Superada |
| Q04 | P | F | V | Preparación Q y transición de la fila. | Mensaje «No se pudo consultar el listado. Pulse Actualizar.» y consulta habilitada. | Pairwise, asincronía | `consultaAsincronaSegunContexto[4]` | Superada |
| Q05 | T | F | R | Preparación Q y transición de la fila. | Solo A2. Se omite el error de la consulta anterior. | Pairwise, asincronía | `consultaAsincronaSegunContexto[5]` | Superada |
| Q06 | P | F | N | Preparación Q y transición de la fila. | Solo B1. Se omite el error de la consulta de A. | Pairwise, asincronía | `consultaAsincronaSegunContexto[6]` | Superada |
| Q07 | T | S | V | Preparación Q y transición de la fila. | Limpieza de tabla y selección. Una llamada al callback de acceso con (A, false). | Pairwise, asincronía | `consultaAsincronaSegunContexto[7]` | Superada |
| Q08 | P | S | R | Preparación Q y transición de la fila. | Solo A2. Cero callbacks de denegación de la activación anterior. | Pairwise, asincronía | `consultaAsincronaSegunContexto[8]` | Superada |
| Q09 | T | S | N | Preparación Q y transición de la fila. | Solo B1. Cero callbacks de denegación de la sesión de A. | Pairwise, asincronía | `consultaAsincronaSegunContexto[9]` | Superada |

### 7.2. Matriz M — Resultado del marcado y del refresco

Modo `T` o `P`. Resultado del marcado `C` confirmado (`true`), `R` rechazo (`false`), `I` argumento inválido, `F` fallo técnico y `S` denegación. Resultado del refresco `D` lista con datos, `V` lista vacía, `F` fallo técnico, `S` denegación y `NA` sin refresco. La letra F significa `IllegalStateException` y S, `SecurityException`, en ambos pasos. I significa `IllegalArgumentException`.

La preparación M tiene una instantánea autorizada con A1 pendiente y seleccionado en el modo de la fila. El test pulsa **Marcar como leída**. En todos los casos se comprueba el ID exacto, una sola escritura solicitada y llamadas al contrato fuera del EDT. Para C o R se registra después una sola consulta del modo de la fila. En M01 el refresco T devuelve A1 leída y A2 pendiente. En M05 el refresco P devuelve A2 pendiente. La pantalla refleja los DTO devueltos en el refresco. Un fallo del refresco mantiene la instantánea anterior, permite Actualizar y bloquea el marcado hasta una nueva consulta correcta. La denegación vigente borra los datos y llama una vez al callback con la sesión capturada y el valor que indica si el marcado quedó confirmado.

Las restricciones son `C/R → D/V/F/S` e `I/F/S → NA`. Así, son inviables C o R con NA y cualquiera de I, F o S del marcado con D, V, F o S del refresco. Los dos modos son posibles con todas las parejas factibles. La matriz se ejecuta con el controlador real y un contrato controlado. Las entradas nulas y vacías se documentan aparte en la integración con el servidor.

Suite prevista `ControladorNotificacionesPacienteTest`. El método `marcadoYRefrescoSegunResultado` se parametriza por fila.

| ID | Modo | Marcado | Refresco | Precondiciones | Resultado esperado | Técnica | Método o invocación JUnit | Resultado real |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| M01 | T | C | D | Preparación M con A1 pendiente y seleccionado. | A1 figura leída y aparece «Notificación marcada como leída.» como mensaje informativo. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[1]` | Superada |
| M02 | P | C | V | Preparación M con A1 pendiente y seleccionado. | La tabla queda vacía y muestra «Notificación marcada como leída.» como confirmación. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[2]` | Superada |
| M03 | T | C | F | Preparación M con A1 pendiente y seleccionado. | «Notificación marcada como leída. No se pudo actualizar el listado. Pulse Actualizar.» Un único marcado. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[3]` | Superada |
| M04 | P | C | S | Preparación M con A1 pendiente y seleccionado. | Tabla y selección limpias. Callback de acceso (A, true). | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[4]` | Superada |
| M05 | P | R | D | Preparación M con A1 pendiente y seleccionado. | Se muestra el listado del refresco y «La notificación ya no está disponible.» como error. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[5]` | Superada |
| M06 | T | R | V | Preparación M con A1 pendiente y seleccionado. | Tabla vacía y aviso «La notificación ya no está disponible.» como error. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[6]` | Superada |
| M07 | P | R | F | Preparación M con A1 pendiente y seleccionado. | «La notificación ya no está disponible. No se pudo actualizar el listado. Pulse Actualizar.» Un único marcado. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[7]` | Superada |
| M08 | T | R | S | Preparación M con A1 pendiente y seleccionado. | Tabla y selección limpias. Callback de acceso (A, false). | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[8]` | Superada |
| M09 | T | I | NA | Preparación M con A1 pendiente y seleccionado. | «La notificación seleccionada no es válida. Pulse Actualizar.» Sin refresco ni confirmación. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[9]` | Superada |
| M10 | P | I | NA | Preparación M con A1 pendiente y seleccionado. | «La notificación seleccionada no es válida. Pulse Actualizar.» Sin refresco ni confirmación. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[10]` | Superada |
| M11 | T | F | NA | Preparación M con A1 pendiente y seleccionado. | «No se pudo confirmar el marcado. Pulse Actualizar.» Sin refresco ni cambio local. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[11]` | Superada |
| M12 | P | F | NA | Preparación M con A1 pendiente y seleccionado. | «No se pudo confirmar el marcado. Pulse Actualizar.» Sin refresco ni cambio local. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[12]` | Superada |
| M13 | T | S | NA | Preparación M con A1 pendiente y seleccionado. | Tabla y selección limpias. Callback de acceso (A, false). Cero consultas de refresco. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[13]` | Superada |
| M14 | P | S | NA | Preparación M con A1 pendiente y seleccionado. | Tabla y selección limpias. Callback de acceso (A, false). Cero consultas de refresco. | Pairwise, clases de equivalencia | `marcadoYRefrescoSegunResultado[14]` | Superada |

### 7.3. Comprobación matemática

Sea E el conjunto de tuplas completas factibles y U el de filas de la matriz. Para cada par de factores se proyectan ambos conjuntos sobre esas dos columnas, se eliminan duplicados y se compara la igualdad de los conjuntos resultantes. Así se comprueba qué pares aparecen, además de su cantidad. Q usa el producto cartesiano completo. M enumera el producto y retira exactamente las tuplas que incumplen las dos restricciones de la sección anterior.

| Matriz | Par de factores | Pares factibles | Pares distintos diseñados |
| --- | --- | ---: | ---: |
| Q | Modo × desenlace | 2 × 3 = 6 | 6/6 |
| Q | Modo × contexto | 2 × 3 = 6 | 6/6 |
| Q | Desenlace × contexto | 3 × 3 = 9 | 9/9 |
| M | Modo × resultado del marcado | 2 × 5 = 10 | 10/10 |
| M | Modo × resultado del refresco | 2 × 5 = 10 | 10/10 |
| M | Resultado del marcado × resultado del refresco | 2 × 4 + 3 × 1 = 11 | 11/11 |

En Q, cada pareja desenlace–contexto aparece una vez. Al recorrer cualquiera de sus filas o columnas por desenlace o contexto aparecen los dos modos. Son 21/21 pares y 8/8 niveles Each-Use. Nueve casos son el mínimo porque cada caso aporta una única pareja desenlace–contexto.

En M, las filas M01–M08 cubren los cuatro resultados posibles del refresco para C y para R, alternando los modos de forma opuesta. M09–M14 cubren los tres resultados excepcionales con NA en ambos modos. Son 31/31 pares y 12/12 niveles Each-Use. Hacen falta al menos ocho casos para las parejas C/R con refresco y seis adicionales para cruzar I/F/S del marcado con los dos modos. Las catorce filas alcanzan esa cota.

Las matrices cubren **52 de 52 pares factibles** en sus respectivos espacios. El recuento expresa cobertura combinatoria del diseño. La cobertura de código medida con JaCoCo figura en la sección 14.2.

## 8. Casos adicionales del controlador

Suite prevista `ControladorNotificacionesPacienteTest` en `cliente/src/test/java`. Se usa un panel real y un contrato controlado. La preparación por defecto es iniciar el controlador en el EDT y activar A con el enlace disponible.

| ID | Entradas y acciones | Precondiciones | Resultado esperado | Técnica | Método o invocación JUnit | Resultado real |
| --- | --- | --- | --- | --- | --- | --- |
| CTR01 | Llamar dos veces a iniciar, activar y pulsar Actualizar tras la primera respuesta. | A y enlace disponibles. Ambas consultas T devuelven A1. | Dos consultas T en total, una por acción. Cero marcados. El contrato se invoca fuera del EDT. | Regresión, delegación | `inicializacionIdempotenteYActualizacion` | Superada |
| CTR02 | Activar y tratar de actualizar con sesión ausente. | El proveedor de sesión devuelve Optional.empty(). | Tabla limpia, consulta y marcado deshabilitados, cero llamadas al proveedor de enlace y al contrato. | Each-Use, alternativo | `activacionSinAcceso[1]` | Superada |
| CTR03 | Activar con una sesión instalada y enlace ausente. | La función de enlace devuelve Optional.empty() para A. | Consulta y marcado deshabilitados, cero llamadas a las operaciones de notificaciones. No se termina la sesión. | Each-Use, alternativo | `activacionSinAcceso[2]` | Superada |
| CTR04 | Intentar pulsar Marcar sin seleccionar una fila. | T devuelve A1. La instantánea es vigente. | El botón está inhabilitado y se registran cero marcados. | Each-Use, límite | `soloPermiteMarcarPendientesSeleccionados[1]` | Superada |
| CTR05 | Seleccionar A3 y tratar de marcar. | T devuelve A1 y A3 leída. | A3 puede verse en detalle. El botón queda inhabilitado y se registran cero marcados. | Each-Use, alternativo | `soloPermiteMarcarPendientesSeleccionados[2]` | Superada |
| CTR06 | Seleccionar A1 en P, pulsar Marcar dos veces e intentar Actualizar mientras se retiene la escritura. | Primera lectura P terminada. La escritura acabará en true y el refresco P devolverá A2. | Durante la espera se muestra «Marcando notificación como leída…» y se bloquean filtro, Actualizar y Marcar. El registro desde la selección contiene solo M(NOTIF-001), seguido de P. Se muestra A2 y la confirmación. | Concurrencia, Each-Use | `serializaMarcadoYRefresco` | Superada |
| CTR07 | Marcar A1 en T, volver a seleccionarla tras refrescar e intentar marcar otra vez. | El primer marcado devuelve true y T devuelve A1 ya leída. | Se muestra la confirmación en el primer marcado y el estado Leída. Tras volver a seleccionar A1, el botón queda inhabilitado. Se detecta una única escritura. | Regresión, transición | `bloqueaNuevoMarcadoDesdeUnaFilaYaLeida` | Superada |
| CTR08 | Pulsar Volver con el marcado en curso y liberar luego una respuesta true con refresco correcto. | Marcado de A1 en T retenido antes de devolver el resultado. La tarjeta queda fuera de servicio al volver. | Se invoca una vez el callback Volver. Se borran lista, detalle y mensajes. La operación ya lanzada puede acabar y realizar su refresco T, pero no reaparecen filas ni confirmaciones. | Concurrencia, transición | `descartaMarcadoAlSalirSinReabrir` | Superada |
| CTR09 | Cambiar de T a P, provocar fallo técnico y pulsar Actualizar. | T inicial con A1 y A3. La primera consulta P falla y la segunda devuelve A2. | Al cambiar el modo se limpia la lista anterior. Se muestra el error y se permite Actualizar. Las dos llamadas de la secuencia son P. Después aparece A2 sin estado de error y se puede seleccionar. | Inyección de fallo, regresión | `reintentaLaConsultaEnElModoActivo` | Superada |

## 9. Pruebas del modelo de presentación

Suite prevista `EstadoNotificacionesPacienteTest` en `cliente/src/test/java`. Se usa el modelo real y DTO inmutables.

| ID | Entradas y acciones | Precondiciones | Resultado esperado | Técnica | Método o invocación JUnit | Resultado real |
| --- | --- | --- | --- | --- | --- | --- |
| MOD01 | Construir el estado y consultar modo y selección. | Instancia nueva. | Modo T y Optional.empty() en la selección. | Límite, estado inicial | `parteSinSeleccionEnModoTodas` | Superada |
| MOD02 | Cargar A1 y A2, seleccionar NOTIF-002 y fijar P. | Estado inicial. | Se resuelve exactamente A2 mediante el ID y soloPendientes() devuelve true. | Each-Use, flujo normal | `resuelveLaSeleccionYConservaElModo` | Superada |
| MOD03 | Seleccionar null después de haber seleccionado A1. | A1 cargada y seleccionada. | Seleccionada devuelve Optional.empty(). El aviso sigue siendo seleccionable por su ID. | Clase de equivalencia, transición | `resuelveComoAusenteUnaSeleccionSinCoincidencia[1]` | Superada |
| MOD04 | Seleccionar "" o un ID ausente en pasos consecutivos. | A1 cargada. | Ambos pasos devuelven Optional.empty() y conservan A1 disponible. | Clases de equivalencia, límite de longitud cero | `resuelveComoAusenteUnaSeleccionSinCoincidencia[2]` | Superada |
| MOD05 | Cargar una lista mutable con A1, vaciar la lista original, seleccionar A1 y cargar después una instantánea con A2. | Estado con una selección previa. | La modificación de la lista externa no afecta a la selección de A1. La nueva instantánea deja la selección vacía, A1 ya no se resuelve y A2 se puede seleccionar. | Encapsulación, regresión | `copiaLasListasYRestableceLaSeleccion` | Superada |
| MOD06 | Limpiar en P con A2 seleccionada y tratar de volver a seleccionarla. | A2 cargada. | El modo vuelve a T. El ID de A2 ya no resuelve ninguna notificación. | Transición, regresión | `limpiaAvisosModoYSeleccion` | Superada |

## 10. Pruebas de navegación, autenticación y configuración en el cliente

Suite prevista `NavegacionNotificacionesPacienteTest` en `cliente/src/test/java`. Montar el navegador común y los controladores reales en el EDT. Instalar un doble de `GestionSesiones` y otro del contrato ligado. Para probar `AplicacionCliente` se usará la composición headless desde el paquete `configuracion`. En casos de rol se registran aperturas, referencias y enlaces.

| ID | Entradas y acciones | Precondiciones | Resultado esperado | Técnica | Método o invocación JUnit | Resultado real |
| --- | --- | --- | --- | --- | --- | --- |
| NAV01 | Iniciar sesión como A, entrar en Notificaciones, volver y reabrir. | Composición CU02 con doble que emite una referencia para A. | Una apertura y un enlace con esa referencia. Consultas T solo en las dos entradas. Volver limpia la tarjeta y regresa al área PACIENTE sin revocar la sesión. La navegación usa un único panel CardLayout. | Each-Use, navegación, regresión | `habilitaLaTarjetaYReutilizaLaSesionPaciente` | Superada |
| NAV02 | Iniciar sesión con rol MEDICO. | Composición CU02 con sesión válida del rol de la fila. | Área médica visible. Opción de Notificaciones ausente de las acciones visibles. Cero enlaces y consultas de CU02. | Each-Use, roles | `ocultaCu02ParaOtrosRoles[1]` | Superada |
| NAV03 | Iniciar sesión con rol ADMINISTRATIVO. | Composición CU02 con sesión válida del rol de la fila. | Área administrativa visible. Cero enlaces y consultas de CU02 y sin acceso visible a Notificaciones. | Each-Use, roles | `ocultaCu02ParaOtrosRoles[2]` | Superada |
| NAV04 | Iniciar sesión con rol ADMINISTRADOR. | Composición CU02 con sesión válida del rol de la fila. | Área de administrador visible. Cero enlaces y consultas de CU02 y sin acceso visible a Notificaciones. | Each-Use, roles | `ocultaCu02ParaOtrosRoles[3]` | Superada |
| NAV05 | Iniciar sesión como A en la factoría autenticada previa de CU01. | Composición con el enlace de citas y sin el de notificaciones. | Mis citas disponible y navegable. Notificaciones ausente. El registro opcional de CU02 no condiciona CU01. | Regresión, configuración | `conservaComposicionPreviaSinCu02` | Superada |
| NAV06 | Iniciar sesión como A y entrar y volver de Mis citas y Notificaciones. | Composición completa con ambos enlaces. Referencia emitida por GestiónSesiones. | Una autenticación y un enlace por contrato con la misma referencia. Cada tarjeta llama solo a su contrato y ambos retornos conservan la sesión. | Integración local de componentes, regresión | `comparteSesionConCu01` | Superada |
| NAV07 | Iniciar sesión como A con un enlace de notificaciones que devuelve null. | Se ha emitido una referencia, composición CU02. | Se solicita revocar la referencia emitida y aparece el error técnico de inicio de sesión. El formulario permanece visible y no se abre CU02. | Clase inválida, fiabilidad | `revocaLaSesionSiNoSePuedeEnlazarCu02` | Superada |
| NAV08 | Pulsar Iniciar sesión con DNI vacío y contraseña no vacía. | Formulario común preparado para CU02. | Se muestra «Introduzca el DNI y la contraseña.». Cero aperturas, enlaces y consultas. La contraseña se borra. | Límite, regresión CU00 | `mantieneLaValidacionDeCamposDeCu00` | Superada |
| NAV09 | Pulsar Cerrar sesión desde Notificaciones y observar el estado posterior. | A dentro de la tarjeta con una lista y un detalle visibles. | Vuelta al formulario común. Tabla, detalle y mensajes de CU02 limpios. Se solicita una revocación con la referencia activa. Tras terminar la revocación, el formulario se habilita. | Transición, regresión | `cierraSesionYLimpiaLaTarjeta` | Superada |

## 11. Pruebas de la vista

Suite prevista `VistaNotificacionesPacienteTest` en `cliente/src/test/java`. Se construye el panel real en el EDT. Para inspección de la tabla y los botones se emplean los componentes Swing públicos.

| ID | Entradas y acciones | Precondiciones | Resultado esperado | Técnica | Método o invocación JUnit | Resultado real |
| --- | --- | --- | --- | --- | --- | --- |
| VIS01 | Entregar A1, A2 y A3 a mostrarAvisos. | Vista activa en T. | Tres filas con tipo, mensaje, fechas 14/04/2026 09:00, 13/04/2026 18:30 y 12/04/2026 12:15, y estados Pendiente, Pendiente y Leída. Tabla no editable. Los textos de tipo son «Recordatorio de cita», «Preparación previa» e «Informe disponible». | Each-Use, formato | `muestraTipoMensajeFechaYEstado` | Superada |
| VIS02 | Entregar solo A2 y seleccionar su fila. | Vista con selección simple. A2 contiene M2. | Se devuelve NOTIF-002 y el detalle conserva M2, incluidos el salto de línea y el sufijo FIN-CU02. La selección emite el callback una vez. | Each-Use, límite de un aviso y texto largo | `muestraElMensajeCompletoDeLaSeleccion` | Superada |
| VIS03 | Borrar la selección después de seleccionar A2. | A2 visible y seleccionada. | idSeleccionado() queda vacío y el detalle queda en blanco. | Transición, límite de cero selecciones | `limpiaElDetalleAlDeseleccionar` | Superada |
| VIS04 | Entregar una lista vacía con selector T. | La vista puede partir de una lista con avisos. | Cero filas, detalle y selección limpios, marcado deshabilitado y mensaje «No hay notificaciones.» | Each-Use, límite de cero avisos | `distingueLasListasVaciasPorModo[1]` | Superada |
| VIS05 | Entregar una lista vacía con selector P. | P elegido. | Cero filas, marcado deshabilitado y mensaje «No hay notificaciones pendientes.» | Each-Use, límite de cero avisos | `distingueLasListasVaciasPorModo[2]` | Superada |
| VIS06 | Pulsar Actualizar, cambiar a P, pulsar Marcar y pulsar Volver. | Registrar los cuatro callbacks y habilitar los controles para la prueba de vista. | Una invocación por acción y llegada por el EDT. Cambiar a P hace que soloPendientes() devuelva true. | Delegación, flujo normal | `emiteLasAccionesDeLaVista` | Superada |
| VIS07 | Mostrar carga, deshabilitar consulta y marcado, y presentar un error. | Vista construida. | Se ve «Cargando notificaciones…». Selector, Actualizar y Marcar quedan inhabilitados y Volver sigue disponible. El texto y el color pasan al estado de error al mostrarlo. | Transición, control de estado | `presentaCargaControlesYError` | Superada |
| VIS08 | Llamar a limpiar en P con fila seleccionada y mensaje visible. | Callbacks de modo y selección registrados. Reiniciar el registro tras preparar el estado. | Cero filas, detalle y mensaje vacíos, modo T, selección vacía y botón de marcado inhabilitado. La limpieza no emite una consulta ni los callbacks de modo o selección. | Regresión, transición | `limpiaSinEmitirAccionesDeUsuario` | Superada |

## 12. Pruebas de integración cliente-servidor

Las suites previstas `NotificacionesPacienteClienteCu02IntegracionTest` y `NotificacionesPacienteAdaptadorIntegracionTest` se ubican en `servidor/src/test/java`. La suite Swing pertenece al paquete `es.uclm.esi.iso2.cliente.configuracion` para usar `crearNavegador()` como la integración de CU01. La suite del adaptador pertenece al paquete `es.uclm.esi.iso2.integracion.cu02`. Usan `AutenticacionSSOService`, `ServicioSesiones`, `NotificacionesPacienteAdaptador.paraSesion` y `GestionNotificacionesPacienteService` reales. Se pasa el enlace por referencia a `AplicacionCliente.conNotificacionesPaciente`. Se registran las lecturas y actualizaciones en `AlmacenNotificacionesDoble`, que entrega copias de los datos precargados. La referencia se observa en el enlace de prueba. Los fallos y pausas se inyectan en los límites de prueba y delegan las operaciones reales que correspondan. Una respuesta retenida para el cambio de paciente se libera fuera del monitor del almacén, de modo que B pueda consultar mientras A espera. Para las pruebas directas se abre una sesión real y se invoca el contrato compartido del adaptador.

En la columna JUnit, `Swing` indica `NotificacionesPacienteClienteCu02IntegracionTest` y `Adaptador` indica `NotificacionesPacienteAdaptadorIntegracionTest`.

| ID | Entradas y acciones | Precondiciones | Resultado esperado | Técnica | Método o invocación JUnit | Resultado real |
| --- | --- | --- | --- | --- | --- | --- |
| INT01 | Iniciar sesión como A, abrir Notificaciones en Todas, cambiar a Pendientes y seleccionar A2. | Composición real con los avisos base. | T muestra exactamente A1, A2 y A3, con los tipos, mensajes, fechas y estados de la preparación. P muestra A1 y A2. Se ve M2 completo al seleccionar A2. Dos lecturas por A y cero escrituras en el almacén, incluida la consulta de entrada en T. | Integración, Each-Use | `Swing.consultaYPresentaLosAvisosPropios` | Superada |
| INT02 | Marcar A1 como leída desde P, volver a T y seleccionar A1. | A tiene únicamente A1 pendiente y A3 leída. B1 sigue en el almacén. | Una escritura para el par A/NOTIF-001. P queda sin filas y se muestra «Notificación marcada como leída.». En T, A1 figura leída y no puede volver a marcarse desde la vista. B1 permanece pendiente. | Integración, transición, regresión | `Swing.confirmaMarcadoYRefrescaElModoActivo` | Superada |
| INT03 | Invocar dos veces marcarComoLeida(NOTIF-001) a través del contrato de A y consultar T y P. | A1 propio pendiente. Guardar además un DTO de A1 obtenido antes de marcar. | Ambas respuestas son true. Una nueva consulta T muestra A1 leída y P la excluye. La instantánea anterior conserva leida = false y la lista devuelta rechaza clear() con UnsupportedOperationException. Dos actualizaciones por el mismo par. | Integración, Each-Use, idempotencia D-007 | `Adaptador.conservaIdempotenciaYDevuelveInstantaneas` | Superada |
| INT04 | Marcar NOTIF-004 con el contrato de A. | A y B tienen avisos. NOTIF-004 pertenece a B. | false y una solicitud con el par A/NOTIF-004. B1 mantiene su estado pendiente. | Integración, Each-Use, titularidad | `Adaptador.rechazaAvisosAjenosOInexistentes[1]` | Superada |
| INT05 | Marcar NOTIF-INEXISTENTE con el contrato de A. | ID ausente para todos los pacientes. | false. Cero cambios en los avisos y mismo resultado público que para el ID ajeno. | Integración, Each-Use, clase ausente | `Adaptador.rechazaAvisosAjenosOInexistentes[2]` | Superada |
| INT06 | Invocar marcarComoLeida(null). | Referencia de A válida, medir el almacén desde antes de invocar. | IllegalArgumentException. Cero lecturas y actualizaciones del almacén. Ningún cambio de estado. | Integración, Each-Use, valor nulo | `Adaptador.rechazaIdentificadoresInvalidos[1]` | Superada |
| INT07 | Invocar marcarComoLeida(""). | Referencia de A válida, medir el almacén desde antes de invocar. | IllegalArgumentException y cero accesos al almacén. | Integración, Each-Use, límite de longitud cero | `Adaptador.rechazaIdentificadoresInvalidos[2]` | Superada |
| INT08 | Invocar marcarComoLeida(" "). | Referencia de A válida, medir el almacén desde antes de invocar. | IllegalArgumentException y cero accesos al almacén. | Integración, Each-Use, valor en blanco | `Adaptador.rechazaIdentificadoresInvalidos[3]` | Superada |
| INT09 | Consultar T con A y con B. Marcar NOTIF-001 con A y consultar otra vez con B. | Añadir a B un aviso pendiente con el mismo ID que A1 y mensaje exclusivamente de B. | Cada contrato devuelve el DTO de su titular aunque coincida el ID. Solo cambia el aviso de A. La fecha, el estado y el mensaje de B se conservan. | Integración, aislamiento por clave compuesta | `Adaptador.aislaAvisosConElMismoIdentificador` | Superada |
| INT10 | Iniciar sesión como C, abrir T y cambiar a P. | Almacén con registros para A y B y cero registros para C. | Dos consultas de C. Ambas tablas vacías, cada una con su mensaje de ausencia correspondiente y sin opción de marcar. | Integración, límite, lista vacía | `Swing.muestraListasVaciasDelTitular` | Superada |
| INT11 | Revocar la referencia activa y pulsar Actualizar en la tarjeta de A. | La primera lectura de A ya se mostró y la referencia se capturó en la composición. | La petición posterior se deniega antes de consultar el almacén. La tarjeta se limpia y aparece el formulario de CU00 con «La sesión ha finalizado. Vuelva a iniciar sesión.» | Integración, revocación, Each-Use | `Swing.cierraAccesoAlRevocarLaSesion` | Superada |
| INT12 | Actualizar a un nanosegundo del plazo de inactividad. Luego avanzar un plazo completo desde esa última admisión y actualizar de nuevo. | Sesiones reales con fuente monotónica inyectada y vida absoluta superior al recorrido. Se conoce el instante de la última admisión. | La primera actualización consulta el almacén y conserva el área. La segunda se deniega en el límite exacto, sin consultar de nuevo el almacén, y CU00 muestra el formulario. | Integración, análisis de valores límite, Each-Use | `Swing.respetaElLimiteDeExpiracion` | Superada |
| INT13 | Marcar A1 y revocar la referencia después de que la escritura real devuelva true y antes de devolver ese true al controlador. | Un decorador de prueba revoca la referencia en ese punto. A1 pendiente y visible. | El marcado queda aplicado y el refresco se deniega antes de leer el almacén. CU00 vuelve al formulario con «La operación se completó. Vuelva a iniciar sesión para consultar el resultado.». Hay una única escritura. | Integración, denegación durante el refresco | `Swing.informaDelMarcadoConfirmadoAunqueSeRevoqueLaSesion` | Superada |
| INT14 | Retener una consulta real de A, cerrar sesión, iniciar sesión como B y liberar la respuesta de A cuando B ya tenga resultados. | La respuesta de A se retiene después de que el adaptador lea el almacén. Las dos sesiones se abren mediante CU00. | Al cerrar se limpian filas, detalle y mensajes y se revoca la referencia de A. B puede consultar mientras A espera. Tras liberar A, permanecen exclusivamente B1 y el contexto de B, sin mensajes ni cierres de A. | Integración, concurrencia, aislamiento, regresión | `Swing.descartaRespuestaAlCambiarDePaciente` | Superada |
| INT15 | Intentar marcar A1 con un fallo técnico de escritura inyectado en el almacén. | A1 pendiente y visible. Configurar IllegalStateException antes del marcado. | Se registra la tentativa con el par A/NOTIF-001. A1 sigue pendiente, no se hace el refresco y la vista muestra el error de marcado sin confirmación. | Integración, inyección de fallo | `Swing.informaDelFalloDeEscrituraSinRefrescar` | Superada |
| INT16 | Marcar A1 con escritura operativa y fallo de lectura en el refresco. Restablecer la lectura y pulsar Actualizar. | A1 seleccionada. El fallo de lectura se instala después de la consulta inicial. | Primero, una escritura confirmada y mensaje combinado con error de refresco. Actualizar queda disponible y Marcar inhabilitado. Al recuperar la lectura, T muestra A1 leída sin una segunda escritura. | Integración, recuperación, regresión | `Swing.recuperaElListadoSinRepetirElMarcado` | Superada |
| INT17 | Consultar T directamente con un contrato construido con la referencia válida de un MEDICO. | Sesión real de médico. Avisos de A y B en el almacén. | SecurityException y cero lecturas o escrituras. La restricción del rol se aplica en el servidor aunque se invoque la frontera sin pasar por el navegador. | Integración, seguridad, rol no admitido | `Adaptador.exigeRolPacienteEnElServidor` | Superada |

## 13. Suites JUnit y criterios de aceptación

| Componente y suite | Módulo | Casos |
| --- | --- | ---: |
| Vista · `VistaNotificacionesPacienteTest` | `cliente` | 8 |
| Modelo · `EstadoNotificacionesPacienteTest` | `cliente` | 6 |
| Controlador · `ControladorNotificacionesPacienteTest` | `cliente` | 32 |
| Configuración, autenticación y navegación · `NavegacionNotificacionesPacienteTest` | `cliente` | 9 |
| Integración de la tarjeta y sesión · `NotificacionesPacienteClienteCu02IntegracionTest` | `servidor` | 9 |
| Integración del adaptador, titularidad e idempotencia · `NotificacionesPacienteAdaptadorIntegracionTest` | `servidor` | 8 |
| **Total** | **55 casos de cliente y 17 de integración** | **72** |

Las matrices Q y M y las variantes de roles y listas vacías usan `@ParameterizedTest` con `@CsvSource`. Para los identificadores inválidos del adaptador se usa `@MethodSource`. En los demás flujos puede emplearse `@Test` o parametrización con identificación unívoca. Comprobar la secuencia completa de llamadas y los campos de los DTO, incluidos lectura y fecha. Para las pruebas de navegación comprobar la tarjeta activa y los controles visibles. Reutilizar la lógica de configuración de los montajes existentes. [Referencia de CU00](CU00-casos-prueba-cliente.md) · [Referencia de CU01](CU01-casos-prueba-cliente.md)

Las suites se ejecutan con Java 21 y Surefire. Se puede usar `mvn -pl cliente -am test` para el cliente y `mvn -pl servidor -am test` para el recorrido conjunto. La aceptación exige comprobar los resultados esperados por identificador, revisar las regresiones de CU00/CU01 y registrar la cobertura JaCoCo según la configuración del proyecto.

## 14. Resultados de ejecución

### 14.1. Pruebas registradas el 08/12/2026

La ejecución de `mvn clean verify` con Java 21 y la unidad temporal `Z:` terminó con **BUILD SUCCESS**. Los XML de Surefire registran los siguientes resultados.

| Alcance | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
| --- | ---: | ---: | ---: | ---: | ---: |
| Módulo cliente | 1151 | 1151 | 0 | 0 | 0 |
| Módulo servidor | 1620 | 1620 | 0 | 0 | 0 |
| **Total global** | **2771** | **2771** | **0** | **0** | **0** |
| CU02 · Unitarias del cliente | 55 | 55 | 0 | 0 | 0 |
| CU02 · Integración cliente-servidor | 17 | 17 | 0 | 0 | 0 |

Los 72 casos de las tablas se contrastaron uno a uno con las seis suites de la sección 13. Para los casos parametrizados, el índice `[n]` es el que registra Surefire y se vinculó al identificador mediante el orden de los datos en JUnit. Los casos Each-Use identificados en la sección 6 y las 23 invocaciones de las matrices Q y M están entre los superados. Las matrices cubren los 52 pares factibles de la sección 7.3.

Informes XML `TEST-*.xml` en [cliente/target/surefire-reports](../../cliente/target/surefire-reports/) y [servidor/target/surefire-reports](../../servidor/target/surefire-reports/).

### 14.2. Cobertura JaCoCo

| Alcance | Líneas cubiertas / totales | Ramas cubiertas / totales |
| --- | ---: | ---: |
| Cliente global | 5372 / 5692 (94,38 %) | 1801 / 2207 (81,60 %) |
| Servidor global | 2092 / 2183 (95,83 %) | 938 / 1068 (87,83 %) |
| CU02 en cliente | 262 / 266 (98,50 %) | 97 / 109 (88,99 %) |
| CU02 en servidor | 74 / 79 (93,67 %) | 27 / 32 (84,38 %) |

Ambos módulos cumplen los objetivos globales de más del 80 % de líneas y al menos el 65 % de ramas. Los subtotales de CU02 usan los contadores por archivo fuente de sus clases y contabilizan una sola vez las líneas compartidas con clases internas.

Informes [cliente/target/site/jacoco/jacoco.xml](../../cliente/target/site/jacoco/jacoco.xml) y [servidor/target/site/jacoco/jacoco.xml](../../servidor/target/site/jacoco/jacoco.xml).

### 14.3. Duplicación mediante PMD CPD

| Módulo | Bloques detectados | Líneas físicas únicas duplicadas / analizadas | Duplicación | Objetivo inferior al 3 % |
| --- | ---: | ---: | ---: | --- |
| Cliente | 2 | 104 / 10921 | 0,95 % | Cumple |
| Servidor | 0 | 0 / 5987 | 0,00 % | Cumple |

Ningún bloque detectado afecta a CU02 ni a las clases compartidas de CU00 modificadas para integrarlo. El cálculo divide las líneas físicas únicas de los intervalos duplicados entre las líneas físicas de los archivos enumerados por CPD y multiplica por 100. Esta medición difiere de la de SonarQube, que aplica sus propias reglas de detección.

Informes [cliente/target/cpd.xml](../../cliente/target/cpd.xml) y [servidor/target/cpd.xml](../../servidor/target/cpd.xml).

### 14.4. Demostración gráfica y verificación final

- **Demostración gráfica realizada manualmente.** Las capturas representativas se incorporarán posteriormente a la Wiki.
- **Verificación final de `1.14.0-SNAPSHOT` pendiente.** Los resultados automáticos de este apartado corresponden a la ejecución anterior al incremento de versión, con el cliente en `1.13.0-SNAPSHOT`.
- **Revisión humana y confirmación de CI pendientes.** Queda por documentar la revisión y confirmar una ejecución satisfactoria de CI para la versión final de la rama. [Issue #139](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/139)

## 15. Observaciones y limitaciones

- La integración se ejecutó en una JVM con SSO y almacén como dependencias controladas. El comportamiento sobre persistencia definitiva, recuperación, transporte entre procesos y conexión al SSO corporativo queda fuera de lo que acredita el montaje.
- La generación, programación y entrega de los tres tipos sigue pendiente de los acuerdos de RF02. Los datos se precargan para probar lectura, presentación y marcado. [Pendientes del servidor](CU02-casos-prueba.md#trazabilidad)
- En la variante de P que agota los pendientes, la confirmación tiene prioridad sobre el aviso de lista vacía. INT02 y M02 comprueban simultáneamente la tabla vacía y el mensaje de marcado confirmado.
- El descarte sin efectos visibles se evalúa dentro de un límite de observación porque el controlador carece de una señal pública de finalización para respuestas obsoletas. En la reapertura con la misma sesión, la consulta nueva permite confirmar la finalización por un efecto externo.
