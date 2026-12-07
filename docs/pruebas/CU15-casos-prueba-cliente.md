# Diseño de casos de prueba — CU15 Cliente

## 1. Información general

| Campo | Valor |
|---|---|
| Caso de uso | CU15 — Gestionar listas de espera, prioridades y huecos de agenda |
| Requisito y actor | RF15 · Personal administrativo |
| Módulo principal | `cliente` · Java 21 y Swing |
| Iteración y fase | Construcción · Iteración 3 |
| Estado | 70 casos de cliente y seis casos de integración implementados y superados. |

Referencias del repositorio. [Pruebas del cliente de CU00](CU00-casos-prueba-cliente.md) · [Diseño del cliente de CU15](../diagramas/CU15-diseno-cliente.puml) · [Pruebas del servidor de CU15](CU15-casos-prueba.md) · [D-0012 y D-0013](../../DECISIONS.md)

## 2. Alcance y estrategia

| Elemento | Comportamiento que se comprueba |
|---|---|
| `VistaGestionListasEspera` | Tablas de solo lectura y selección única, captura de entradas, eventos, cuatro tipos de mensaje, carga y limpieza. |
| `ControladorGestionListasEspera` | Validación de presentación, delegación de las cuatro operaciones, recargas, tratamiento de excepciones, ciclo de vida y respuestas tardías. |
| `EstadoGestionListasEspera` | Copias inmutables de las listas, orden recibido y asociación de los huecos al médico y la fecha consultados. |
| `AplicacionCliente`, `ControladorAutenticacion`, `SesionUsuario` y `NavegadorAplicacion` | Composición opcional, vínculo a la instancia de sesión, entrada por rol, vuelta al área administrativa y cierre común. |
| `GestionListasEspera` y su adaptador real | Correspondencia de argumentos y DTO, autorización del servidor y coherencia de las escrituras y recargas. |

Las pruebas unitarias usan las clases Swing reales. Un doble del contrato permite observar argumentos, ordenar las respuestas y provocar errores de forma reproducible. Las pruebas de integración usan `ComposicionCitasAdministrativas.ConCitasPaciente`, `ServicioSesiones`, el adaptador de CU15, los servicios y los repositorios reales en memoria.

### Ejecución de Swing y sincronización

- Construir los paneles y usar `SwingUtilities.invokeAndWait` para rellenar campos, activar botones, cambiar selecciones y leer estados de componentes. La composición usará `crearNavegador()` en modo *headless* para trabajar con el `CardLayout` sin abrir ventanas.
- Coordinar las llamadas lentas mediante `CountDownLatch` o futuros con tiempo límite en el hilo de JUnit. El doble señalará la entrada al contrato, comprobará que está fuera del EDT y esperará una señal de liberación. Mientras esté retenido, un evento encolado en el EDT permitirá comprobar que la interfaz sigue respondiendo. Liberar los trabajos desde `finally`.
- Para esperar un cambio visible, observar eventos de componente o comprobar una condición con un temporizador acotado y lecturas en el EDT. Si el resultado tardío debe descartarse, usar como señal la consulta al proveedor de sesión inyectado que hace `done()` al comprobar el contexto activo. Se arma la señal después de estabilizar o retener el trabajo nuevo y antes de liberar el anterior, sin otras acciones de usuario durante ese intervalo. Las aserciones se encolan después en el EDT, cuando ha terminado ese turno. Así se comprueba el descarte sin leer atributos privados. La señal de retorno del contrato puede preceder a `done()`.
- Mantener las esperas fuera del EDT y usar un límite explícito por escenario. `Thread.sleep` queda excluido como mecanismo de sincronización. Los casos con acciones inhabilitadas verificarán el estado del botón y, cuando se indique, dispararán su listener real en el EDT para comprobar también la defensa del controlador.

### Datos y precondiciones comunes

- **Base** significa panel activado con sesión `ADMINISTRATIVO`, contrato vinculado y consulta inicial terminada, salvo cuando se indique otra condición. Los recuentos se miden desde el estímulo del caso y excluyen la preparación.
- **Base de asignación** añade `S01` y `H01` visibles y seleccionados. El criterio de agenda es `MED-01` y `2028-02-29`. `S02` y `H02` sirven como segundas filas para detectar cambios de orden o selección. `C01` es el identificador de una cita de prueba devuelta por el doble del contrato. En integración se comprobarán los identificadores emitidos por el servidor real.
- **Panel vigente** significa que la instancia de sesión y la activación del panel coinciden con las capturadas por el trabajo. **Panel obsoleto** significa que se abandona el panel y, para la matriz de escrituras, se activa con otra sesión administrativa que ya muestra sus datos antes de liberar la respuesta anterior. Las dos sesiones tienen el mismo rol y son instancias distintas.
- Los `JTextField` devuelven texto, incluso al recibir `setText(null)`. Los nulos alcanzables en la pantalla son las selecciones ausentes de solicitud, hueco o prioridad. Las colecciones y la cita devueltas con valor `null` se prueban como respuestas defectuosas de una dependencia. La consulta de agenda vacía se representa con una lista vacía. La ausencia de agenda consultada se representa con `null` en el modelo.

## 3. Consultar lista de espera

Suite prevista en `cliente`. `ControladorGestionListasEsperaTest`.

| ID | Entradas | Precondiciones | Resultado esperado | Técnica | Método JUnit previsto |
|---|---|---|---|---|---|
| LE-01 | Entrar en CU15. El contrato devuelve `[S01]`. | Sesión administrativa vinculada. Panel inactivo. | Una llamada a `consultarListaEspera()`. Se muestra la única fila y cesa la carga. | Límite · Each-Use | `consultaAlActivarConUnaSolicitud` |
| LE-02 | Pulsar Actualizar lista. Respuesta `[]`. | Base con una fila seleccionada. | Una consulta. Se vacían la tabla y la selección. Se informa de que no hay pendientes. Cambiar prioridad y Asignar hueco quedan inhabilitados. | Límite · Each-Use | `actualizaConListaVacia` |
| LE-03 | Pulsar Actualizar lista. Respuesta `[S02, S01]` con prioridades distintas. | Base. El doble entrega deliberadamente ese orden. | Una consulta. Las filas y sus datos aparecen en el mismo orden y sin pérdidas ni duplicados. | Equivalencia · Each-Use | `conservaOrdenDelContrato` |
| LE-04 | Pulsar Actualizar lista con `IllegalStateException` y reintentar con respuesta `[S01]`. | Base con solicitudes visibles. | El fallo invalida lista y selección y muestra el error. El acceso sigue activo. El reintento hace una consulta nueva, repone la fila y sustituye el aviso. | Excepción técnica · Each-Use | `informaFalloDeConsultaYPermiteReintentar` |
| LE-05 | Pulsar Actualizar lista. `SecurityException`. | Base con sesión local vigente. | Limpia el panel e invoca una vez el cierre común para esa sesión con `operacionCompletada=false`. | Seguridad · Each-Use | `terminaAccesoAnteDenegacionDeLista` |
| LE-06 | Pulsar Actualizar lista. Respuesta `null`. | Base. El doble devuelve una colección defectuosa. | Error técnico de consulta, tabla vacía y botón de actualización disponible. El controlador no trata `null` como una consulta vacía satisfactoria. | Robustez · Each-Use | `rechazaListaNulaDelContrato` |

## 4. Consultar huecos disponibles

Suite prevista en `cliente`. `ControladorGestionListasEsperaTest`.

| ID | Entradas | Precondiciones | Resultado esperado | Técnica | Método JUnit previsto |
|---|---|---|---|---|---|
| AG-01 | `" MED-01 "`, `" 2028-02-29 "`. Respuesta `[H02, H01]`. | Base. | Una llamada a `consultarHuecosDisponibles("MED-01", LocalDate.of(2028, 2, 29))`. Tabla en el orden recibido, asociada al criterio consultado. | Pairwise · Each-Use · Límite de calendario | `validaYDelegaCriterioDeAgenda` |
| AG-02 | `MED-01`, fecha `""`. | Base. | Mensaje de fecha inválida. Cero llamadas. | Pairwise · Each-Use | `validaYDelegaCriterioDeAgenda` |
| AG-03 | Médico `""`, `2028-02-29`. | Base. | Mensaje de ID de médico obligatorio. Cero llamadas. | Pairwise · Each-Use | `validaYDelegaCriterioDeAgenda` |
| AG-04 | Médico `"   "`, `29/02/2028`. | Base. | Mensaje de ID de médico obligatorio. La fecha queda subordinada a esa validación y se registran cero llamadas. | Pairwise · Each-Use | `validaYDelegaCriterioDeAgenda` |
| AG-05 | `MED-01`, fecha `"   "`. | Base. | Mensaje de fecha inválida. Cero llamadas. | Equivalencia · Each-Use | `rechazaFechaEnBlancoOMalFormada` |
| AG-06 | `MED-01`, `29/02/2028`. | Base. | Mensaje con el formato válido. Cero llamadas. | Equivalencia · Each-Use | `rechazaFechaEnBlancoOMalFormada` |
| AG-07 | `MED-01`, `2027-02-29`. | Base. | Mensaje de fecha inválida. Cero llamadas. | Límite de calendario · Each-Use | `rechazaFechaEnBlancoOMalFormada` |
| AG-08 | Criterio válido. Respuesta `[]`. | Base. | Una consulta. Tabla vacía y mensaje de ausencia de huecos. Asignar hueco permanece inhabilitado. | Límite · Each-Use | `informaAgendaSinHuecos` |
| AG-09 | Criterio válido. `IllegalArgumentException`. | Base. | Una consulta. Aviso de rechazo con indicación de revisar el criterio. Se invalidan la agenda y la selección de hueco. | Error funcional · Each-Use | `distingueFalloDeConsultaDeHuecos` |
| AG-10 | Criterio válido. `IllegalStateException`. | Base. | Una consulta. Error técnico y posibilidad de reintentar sin mantener huecos anteriores. | Excepción técnica · Each-Use | `distingueFalloDeConsultaDeHuecos` |
| AG-11 | Criterio válido. `SecurityException`. | Base con sesión local vigente. | Limpia el panel e invoca una vez el cierre común con `operacionCompletada=false`. | Seguridad · Each-Use | `terminaAccesoAnteDenegacionDeHuecos` |
| AG-12 | Criterio válido. Respuesta `null`. | Base. El doble devuelve una colección defectuosa. | Error técnico, tabla vacía y reintento habilitado. | Robustez · Each-Use | `distingueFalloDeConsultaDeHuecos` |

## 5. Cambiar prioridad y asignar hueco

Suite prevista en `cliente`. `ControladorGestionListasEsperaTest`. Los casos de selección ausente comprobarán tanto el botón inhabilitado como el comportamiento defensivo del listener invocado en el EDT.

| ID | Entradas | Precondiciones | Resultado esperado | Técnica | Método JUnit previsto |
|---|---|---|---|---|---|
| PR-01 | Seleccionar `S01` y `PREFERENTE`. | Base. La escritura se acepta y la recarga devuelve la prioridad nueva. | Una llamada con el ID y el enum exactos. Después una sola consulta de pendientes. Se muestra la nueva prioridad y la confirmación. | Equivalencia · Each-Use | `cambiaPrioridadYRecargaPendientes` |
| PR-02 | Seleccionar `S01` y `ORDINARIO`. | Base. `S01` era preferente y el contrato acepta el cambio. | Misma secuencia de llamadas con `ORDINARIO`. La tabla refleja la respuesta de recarga. | Equivalencia · Each-Use | `cambiaPrioridadYRecargaPendientes` |
| PR-03 | `S01` seleccionado. Prioridad `null`. | Base. El selector no tiene valor. | Botón deshabilitado. Al invocar el listener, mensaje de validación y cero escrituras y recargas. | Equivalencia · Each-Use | `impideCambioSinSeleccionCompleta` |
| PR-04 | Sin solicitud seleccionada. Prioridad `URGENTE`. | Base con filas visibles. | Botón deshabilitado. El listener solicita completar la selección y produce cero escrituras y recargas. | Equivalencia · Each-Use | `impideCambioSinSeleccionCompleta` |
| PR-05 | `S01` y `URGENTE`. Escritura devuelve `IllegalArgumentException`. | Base. La solicitud estaba visible pero dejó de ser pendiente en el servidor. | Una escritura rechazada, cero recargas. Se invalida la lista y se indica que se revisen los listados. | Error funcional · Each-Use | `distingueFalloDeEscrituraDePrioridad` |
| PR-06 | `S01` y `URGENTE`. Escritura devuelve `IllegalStateException`. | Base. | Una escritura sin confirmación y cero recargas. Se indica consultar el listado antes de repetir la operación. | Excepción técnica · Each-Use | `distingueFalloDeEscrituraDePrioridad` |
| AS-01 | Asignar `S01` a `H01`. `CitaDto` de `C01`. Ambas recargas satisfactorias. | Base de asignación. Recargas devuelven `[S02]` y `[H02]`. | Una llamada a `asignarHueco("S01", "H01")`, seguida de una consulta de pendientes y una del mismo criterio de agenda. Se muestra `C01` y desaparecen `S01` y `H01`. | Equivalencia · Each-Use · Pairwise de recarga | `asignaConDtoYRecargaAmbasTablas` |
| AS-02 | Sin solicitud seleccionada. `H01` seleccionado. | Base con agenda consultada. | Botón deshabilitado. El listener pide una selección completa y produce cero escrituras y recargas. | Equivalencia · Each-Use | `impideAsignacionSinSeleccionCompleta` |
| AS-03 | `S01` seleccionado. Sin hueco seleccionado. | Base con agenda consultada y huecos visibles. | Botón deshabilitado. El listener pide un hueco de la consulta actual y produce cero escrituras y recargas. | Equivalencia · Each-Use | `impideAsignacionSinSeleccionCompleta` |
| AS-04 | Asignar `S01` a `H01`. Respuesta `null` del contrato. | Base de asignación. | Error técnico de escritura sin número de cita. Las selecciones se invalidan y se permite consultar el estado antes de reintentar. Cero recargas automáticas. | Robustez · Each-Use | `trataCitaNulaComoEscrituraNoConfirmada` |

## 6. Matriz de escrituras y vigencia del panel

Los tres factores son **operación** (prioridad o asignación), **resultado de la escritura** (éxito, rechazo funcional, denegación, fallo técnico) y **contexto al recibirla** (vigente u obsoleto). En todas las filas la selección es válida al enviar la petición. El doble retiene la respuesta para que el contexto sea controlable. Los fallos simulados corresponden a la escritura. Los fallos después de una escritura aceptada se tratan en la sección siguiente.

Suite prevista en `cliente`. Las ocho filas alimentarán `ControladorGestionListasEsperaTest.resuelveEscrituraSegunContexto`, con una invocación por ID.

| ID | Entradas y resultado programado del contrato | Precondiciones | Resultado esperado | Técnica |
|---|---|---|---|---|
| PW-01 | `cambiarPrioridad(S01, URGENTE)` con éxito. | Base con `S01` seleccionado. Panel vigente. | Una escritura y una recarga. Se confirma el cambio y se presenta el nuevo orden devuelto por el contrato. | Pairwise · Each-Use |
| PW-02 | `cambiarPrioridad(S01, URGENTE)` con `IllegalArgumentException`. | Base con `S01` seleccionado. Panel obsoleto. | Una escritura, cero recargas de esa escritura y ningún mensaje del rechazo en la nueva pantalla. | Pairwise · Each-Use |
| PW-03 | `cambiarPrioridad(S01, URGENTE)` con `SecurityException`. | Base con `S01` seleccionado. Panel vigente. | Una escritura, cero recargas y un cierre común con `operacionCompletada=false`. El panel se limpia. | Pairwise · Each-Use |
| PW-04 | `cambiarPrioridad(S01, URGENTE)` con `IllegalStateException`. | Base con `S01` seleccionado. Panel obsoleto. | Una escritura y cero recargas de esa escritura. La sesión nueva conserva su lista, mensajes y controles. | Pairwise · Each-Use |
| PW-05 | `asignarHueco(S01, H01)` devuelve `C01`. Recargas satisfactorias. | Base de asignación. Panel obsoleto. | La escritura se invoca una sola vez. Las recargas realizadas con el contrato anterior y la confirmación quedan descartadas para la nueva pantalla. | Pairwise · Each-Use |
| PW-06 | `asignarHueco(S01, H01)` con `IllegalArgumentException`. | Base de asignación. Panel vigente. | Una escritura y cero recargas. Mensaje de rechazo. Se invalidan ambas selecciones y se permite volver a consultar. | Pairwise · Each-Use |
| PW-07 | `asignarHueco(S01, H01)` con `SecurityException`. | Base de asignación. Panel obsoleto. | Cero recargas de esa escritura y cero cierres de la sesión nueva. | Pairwise · Each-Use |
| PW-08 | `asignarHueco(S01, H01)` con `IllegalStateException`. | Base de asignación. Panel vigente. | Una escritura y cero recargas. Mensaje de resultado sin confirmar, sin repetir la asignación. Se habilitan las consultas. | Pairwise · Each-Use |

## 7. Recargas tras una escritura confirmada

Suite prevista en `cliente`. `ControladorGestionListasEsperaTest`. En estos casos se comprobará una sola escritura por acción. Una recarga fallida se reintenta mediante una consulta explícita.

| ID | Entradas | Precondiciones | Resultado esperado | Técnica | Método JUnit previsto |
|---|---|---|---|---|---|
| RC-01 | Cambio de prioridad aceptado. Recarga de pendientes con `IllegalStateException`. | Base con `S01` seleccionado. | Confirma el cambio y avisa del fallo de recarga. La lista se invalida y se puede actualizar. | Excepción técnica · Each-Use | `distingueRecargaDeCambioConfirmado` |
| RC-02 | Cambio aceptado. Recarga con `SecurityException`. | Base con `S01` seleccionado. | Cierre común con `operacionCompletada=true`. Se limpia la pantalla. | Seguridad · Each-Use | `distingueRecargaDeCambioConfirmado` |
| RC-03 | Asignación aceptada. Lista con fallo técnico y agenda satisfactoria. | Base de asignación. | Se muestra `C01` con aviso de lista. Se invalida la lista y se conserva la agenda actualizada. | Pairwise de recarga · Each-Use | `recargaListadosDeAsignacionPorSeparado` |
| RC-04 | Asignación aceptada. Lista satisfactoria y agenda con fallo técnico. | Base de asignación. | Se muestra `C01` con aviso de agenda. Se conserva la lista actualizada y se invalidan los huecos. | Pairwise de recarga · Each-Use | `recargaListadosDeAsignacionPorSeparado` |
| RC-05 | Asignación aceptada. Ambos listados fallan técnicamente. | Base de asignación. | Se muestra `C01` y ambos avisos. Se limpian las dos tablas y se ofrecen nuevas consultas. | Pairwise de recarga · Each-Use | `recargaListadosDeAsignacionPorSeparado` |
| RC-06 | Asignación aceptada. Recarga de pendientes con `SecurityException`. | Base de asignación. | Cierre común con `operacionCompletada=true`. Se omite la recarga de huecos y se limpia el panel. | Seguridad · Each-Use | `cierraAccesoSiFallaAutorizacionDeRecarga` |
| RC-07 | Asignación aceptada. Lista satisfactoria y recarga de huecos con `SecurityException`. | Base de asignación. | Cierre común con `operacionCompletada=true` tras ambas consultas. El panel queda limpio. | Seguridad · Each-Use | `cierraAccesoSiFallaAutorizacionDeRecarga` |

## 8. Asincronía y ciclo de vida

Suite prevista en `cliente`. `ControladorGestionListasEsperaTest`.

| ID | Entradas | Precondiciones | Resultado esperado | Técnica | Método JUnit previsto |
|---|---|---|---|---|---|
| AX-01 | Actualizar lista y pulsar de nuevo mientras la lectura está retenida. | Base. La dependencia señala su entrada y queda bloqueada. | Una lectura fuera del EDT. Un evento encolado en el EDT se ejecuta durante la espera. Se muestra carga y al terminar se actualiza la tabla en el EDT. | Concurrencia · Regresión | `conservaEdtOperativoYSinConsultasDuplicadas` |
| AX-02 | Pulsar Asignar hueco dos veces mientras la primera llamada está retenida. | Base de asignación. | Una sola escritura y una recarga por listado tras liberarla. Los controles de operación quedan inhabilitados durante la espera y Volver sigue disponible. | Concurrencia · Regresión | `bloqueaDobleAsignacionDuranteLaCarga` |
| AX-03 | Consultar `MED-01`, cambiar a `MED-02` y volver a `MED-01` antes de recibir respuesta. | Base. Consulta retenida. La edición se fuerza en el EDT para cambiar el criterio mientras el control está inhabilitado. | Se descarta la respuesta anterior aunque el texto final coincida. No aparecen sus huecos ni se dispara otra consulta. | Respuesta tardía · Regresión | `descartaAgendaDeRevisionAnterior` |
| AX-04 | Salir con una consulta pendiente y volver a entrar con la misma instancia de sesión. | Primera consulta retenida. | La reentrada muestra espera. Al terminar el trabajo anterior se descarta su respuesta y se inicia exactamente una consulta inicial nueva, sin solapamiento. | Concurrencia · Regresión | `reconsultaAlVolverConLaMismaSesion` |
| AX-05 | Salir con una lectura pendiente e iniciar otra con una nueva sesión administrativa. La lectura anterior termina con denegación mientras la nueva sigue retenida. | Dos instancias distintas de `SesionUsuario` del mismo rol. | La respuesta anterior no cierra la sesión nueva ni altera su carga. Solo se muestran los datos de la lectura nueva. | Seguridad · Respuesta tardía | `descartaDenegacionDeSesionAnterior` |
| AX-06 | Sustituir filas seleccionadas al recargar y luego llamar a `desactivar()`. | Base con criterio y selecciones activas. | Los eventos de selección y documento originados por el renderizado y la limpieza no provocan llamadas extra. Campos, tablas, selecciones, mensajes e indicador quedan limpios. | Regresión · Ciclo de vida | `limpiaSinConsultasInducidasPorEventos` |
| AX-07 | Editar médico o fecha después de una consulta satisfactoria. | Base de asignación con exactamente un hueco disponible en la agenda, `H01`, que está seleccionado. | Se invalidan la agenda y su selección, se deshabilita Asignar hueco y se conserva la lista de pendientes. La edición no consulta automáticamente. | Equivalencia · Each-Use · Regresión | `invalidaAgendaAlEditarCriterio` |
| AX-08 | Llamar a `iniciar()` dos veces y actualizar una sola vez. | Base con controlador ya inicializado. | Una única invocación adicional a `consultarListaEspera()`. Los listeners no se duplican. | Idempotencia · Regresión | `iniciaListenersUnaSolaVez` |
| AX-09 | Asignar y cambiar el criterio antes de recibir las recargas. | Base de asignación. Escritura retenida y edición del criterio forzada en el EDT. | Se conserva la confirmación de `C01` y se aplica la nueva lista de pendientes. Los huecos del criterio anterior no se muestran. Las recargas usan los argumentos capturados. | Respuesta tardía · Regresión | `conservaConfirmacionAlInvalidarAgenda` |

## 9. Acceso, composición e integración

En la columna JUnit, **Composición** corresponde a `AplicacionClienteGestionListasEsperaTest`, **Acceso** a `AutenticacionGestionListasEsperaTest` y **Controlador** a `ControladorGestionListasEsperaTest`. Las tres suites están previstas en `cliente`. En las pruebas de composición se usará el navegador de la aplicación común y se verificará la visibilidad efectiva en la tarjeta activa.

| ID | Entradas | Precondiciones | Resultado esperado | Técnica | Suite y método JUnit previstos |
|---|---|---|---|---|---|
| AC-01 | Mostrar el destino administrativo sin iniciar sesión. | CU15 configurado. Sesión ausente. | Listas de espera permanece oculta. Forzar su acción no abre el panel ni invoca el contrato. | Seguridad · Each-Use | Composición · `ocultaCu15SinSesionVinculada` |
| AC-02 | Entrar como administrativo usando cada una de las dos sobrecargas anteriores de `conCitasPaciente`. | Fábricas sin enlace de `GestionListasEspera`. | Se muestran las opciones configuradas por cada fábrica y CU15 no se registra. | Regresión · Each-Use | Composición · `conservaComposicionesSinCu15` |
| AC-03 | Iniciar sesión como `PACIENTE`. | CU15 y CU01 configurados. | Se conserva Mis citas y la vinculación de CU01. No hay enlace ni tarjeta activa de CU15. | Seguridad · Regresión · Each-Use | Composición · `limitaCu15AlRolAdministrativo` |
| AC-04 | Iniciar sesión como `MEDICO`. | CU15 configurado. | Destino médico sin entrada de CU15 y cero llamadas a su función de enlace. | Seguridad · Each-Use | Composición · `limitaCu15AlRolAdministrativo` |
| AC-05 | Iniciar sesión como `ADMINISTRADOR`. | CU15 configurado. | Destino de administrador sin entrada de CU15 y cero llamadas a su función de enlace. | Seguridad · Each-Use | Composición · `limitaCu15AlRolAdministrativo` |
| AC-06 | Iniciar sesión como `ADMINISTRATIVO` con referencia emitida y enlace válido. | CU15 configurado. Formulario común visible. | El enlace se ejecuta una vez, fuera del EDT y con la referencia emitida. Se muestra la opción y el contrato de CU15 se invoca al abrir su panel. | Delegación · Each-Use | Composición · `habilitaCu15ConElEnlaceDeLaSesion` |
| AC-07 | Consultar `listasEsperaDe` con la sesión anterior y con otra instancia de igual rol. Comunicar cierre para la sesión anterior. | Se cierra la sesión A y se abre la B como administrativo. | Solo la instancia B obtiene el contrato actual. El aviso de A no cierra ni revoca B. | Identidad · Seguridad · Each-Use | Acceso · `soloExponeElContratoALaInstanciaActual` |
| AC-08 | El enlace de CU15 devuelve `null` tras emitirse una sesión administrativa. | CU15 configurado. | Se revoca una vez la referencia emitida. El formulario común muestra error y no se registra un acceso local. | Robustez · Seguridad · Each-Use | Acceso · `revocaReferenciaSiFallaElEnlace` |
| AC-09 | El enlace de CU15 lanza `IllegalStateException` tras emitirse la sesión. | CU15 configurado. | Una revocación y error en CU00. Se puede reintentar el inicio de sesión. No se muestra CU15. | Excepción técnica · Seguridad · Each-Use | Acceso · `revocaReferenciaSiFallaElEnlace` |
| AC-10 | Llamar a `activar()` con una sesión `ADMINISTRATIVO` y `listasEsperaDe` vacío. | Controlador montado con la vista real y sin contrato ligado a esa instancia. | Se muestra el error de acceso administrativo y se deshabilitan las operaciones. Se registran cero consultas iniciales y cero cierres de sesión. | Seguridad · Equivalencia | Controlador · `rechazaActivacionSinContratoVinculado` |

### Integración con el servidor real

La guía ubica por defecto las pruebas en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu15/`. La suite Swing de CU15 está en `servidor/src/test/java`, dentro del paquete `es.uclm.esi.iso2.cliente.configuracion`, según el diseño aprobado. Esta excepción sigue el precedente de `CitasPacienteSwingIntegracionTest`. `AplicacionCliente.crearNavegador()` tiene visibilidad de paquete y compone el mismo navegador que usa la ventana principal. Ubicar la prueba junto a CU01 permite montar esa composición en modo *headless* mediante acceso ordinario de Java. [Suite Swing de CU15](../../servidor/src/test/java/es/uclm/esi/iso2/cliente/configuracion/GestionListasEsperaClienteCu15IntegracionTest.java) · [Precedente Swing de CU01](../../servidor/src/test/java/es/uclm/esi/iso2/cliente/configuracion/CitasPacienteSwingIntegracionTest.java)

La suite usa el formulario de CU00, la fábrica autenticada de `AplicacionCliente` y el enlace a `servidor::listasEspera` desde la misma composición que proporciona `GestionSesiones`, todo en una JVM conforme a D-0013. La función de enlace guarda la referencia emitida y devuelve el adaptador real. Solo se simula el proveedor SSO. `ServicioSesiones` usa un reloj fijo y una fuente monotónica controlada en IT-03. Las escrituras de CU13 que preparan IT-04 e IT-05 se ejecutan por su contrato administrativo real para controlar el orden de los hechos, y las operaciones de CU15 se disparan desde su vista Swing. Las esperas usan un temporizador del EDT y un límite en el hilo de JUnit.

| ID | Entradas | Precondiciones | Resultado esperado | Técnica | Método JUnit previsto |
|---|---|---|---|---|---|
| IT-01 | Iniciar sesión por CU00, consultar pendientes, cambiar `S01` a `URGENTE`, consultar huecos y asignar `S01` a `H01`. | Administrativo autorizado con `S01` ordinaria, `S02` preferente y `H01` disponible, todo cargado mediante contratos reales. | CU15 muestra primero `S02` y luego `S01` pasa al primer puesto. La cita existe en CU13, `S01` sale de pendientes y `H01` queda ocupado. La interfaz muestra la cita emitida. | Integración · Delegación | `ejecutaLasCuatroOperacionesConServiciosReales` |
| IT-02 | Revocar la referencia desde `GestionSesiones`. Pulsar Actualizar lista. | CU15 visible con datos y sesión inicialmente válida. | El servidor deniega la consulta. La aplicación limpia CU15 y vuelve a CU00 con aviso de sesión finalizada. | Integración · Seguridad | `vuelveACu00TrasRevocacion` |
| IT-03 | Avanzar el tiempo monotónico más allá del umbral configurado. Consultar huecos. | CU15 visible con una sesión real, reloj de prueba y criterio válido. | La sesión expira en el servidor. La consulta se deniega, se limpia CU15 y vuelve a CU00. | Integración · Límite · Seguridad | `vuelveACu00TrasExpiracion` |
| IT-04 | Asignar en CU15, volver, cancelar la cita por CU13 y reabrir CU15. | Ambos casos de uso comparten el mismo ensamblaje real. | Al volver se limpia CU15. Al reabrir, `S01` vuelve a aparecer en pendientes y `H01` vuelve a aparecer al consultar su agenda. | Integración · Regresión CU13 | `recuperaSolicitudYHuecoTrasCancelarEnCu13` |
| IT-05 | Ocupar `H01` mediante CU13 después de haberlo consultado. Intentar asignar `S01` a `H01` en CU15. | Dos solicitudes y una agenda común. CU13 ocupa el hueco con la otra solicitud. | El servidor rechaza la selección desactualizada. `S01` sigue pendiente, la cita previa permanece y CU15 muestra un error funcional. | Integración · Concurrencia · Error funcional | `rechazaHuecoOcupadoDespuesDeLaConsulta` |
| IT-06 | Usar Volver y después Cerrar sesión desde el área administrativa. | CU15 abierto con criterio, selección, mensaje y datos. | Se limpia CU15 al volver. El cierre común revoca la referencia y elimina el acceso a la opción. El servidor deniega nuevas llamadas con esa referencia. | Integración · Regresión CU00 | `limpiaAlVolverYRevocaAlCerrarSesion` |

## 10. Vista y modelo

Suites previstas en `cliente`. **Vista** corresponde a `VistaGestionListasEsperaTest` y **Modelo** a `EstadoGestionListasEsperaTest`.

| ID | Entradas | Precondiciones | Resultado esperado | Técnica | Suite y método JUnit previstos |
|---|---|---|---|---|---|
| VS-01 | Mostrar dos solicitudes y dos huecos, seleccionar sus segundas filas y reemplazar cada listado. | Vista real construida en el EDT. | Las tablas conservan el orden y son de solo lectura con selección única. Se recupera el ID correcto por tabla. Cada sustitución elimina su selección anterior. | Límite · Equivalencia | Vista · `muestraDtoEnOrdenYReiniciaSelecciones` |
| VS-02 | Introducir ID y fecha con espacios exteriores. Elegir cada valor de `PrioridadDto`. | Vista con controles de consulta y selección habilitados. | La vista devuelve el texto recortado y el enum elegido. Los cambios de agenda y selección notifican a sus listeners. | Each-Use · Delegación | Vista · `leeEntradasYNotificaCambios` |
| VS-03 | Aplicar `setText(null)` a ambos campos. Quitar selecciones. | Vista real en el EDT. | ID y fecha se leen como cadenas vacías. Prioridad, solicitud y hueco se leen como `null` en ausencia de selección. | Límite · Each-Use | Vista · `leeCamposNulosComoVaciosYSeleccionesAusentes` |
| VS-04 | Mostrar sucesivamente información, confirmación, validación y error. | Vista real en el EDT. | Cada tipo presenta su etiqueta y el texto recibido. El nuevo mensaje sustituye al anterior. | Equivalencia · Each-Use | Vista · `presentaLosCuatroTiposDeMensaje` |
| VS-05 | Activar carga, intentar las acciones del panel, pulsar Volver y limpiar. | Controles habilitados antes de cargar. | Indicador visible e indeterminado durante la carga. Las acciones de operación no se disparan y Volver notifica una vez. Limpiar restaura el estado inicial. | Ciclo de vida · Regresión | Vista · `representaCargaPermiteVolverYLimpia` |
| MO-01 | Guardar `[S02, S01]` y una agenda con `[H02, H01]` en listas mutables. Cambiar después las originales. | Modelo real recién creado. | Se conserva el orden original y los datos del criterio. Ambas listas publicadas son inmutables y las modificaciones externas no se propagan. | Encapsulación · Equivalencia | Modelo · `conservaCopiasInmutablesYOrden` |
| MO-02 | Guardar una agenda vacía, invalidarla con `actualizarAgenda(null)` y llamar a `limpiar()`. | Modelo con solicitudes cargadas. | La agenda vacía se distingue de la agenda ausente. Invalidarla conserva las solicitudes. Limpiar deja lista vacía y agenda ausente. | Límite · Each-Use | Modelo · `distingueAgendaVaciaDeAusenteYLimpia` |
| MO-03 | Entregar `null` como lista de solicitudes y como lista de huecos. | Modelo real con estado válido cargado. | `NullPointerException` de `List.copyOf` en ambos puntos. El estado válido anterior permanece disponible. | Robustez · Each-Use | Modelo · `rechazaColeccionesNulas` |

## 11. Justificación y comprobación de cobertura de diseño

### Each-Use

| Factor | Particiones declaradas y casos que las cubren |
|---|---|
| Lista de espera | Vacía LE-02 · una LE-01 · varias LE-03 · nula LE-06 · fallo técnico LE-04 · denegación LE-05. |
| Médico | Informado y recortado AG-01 · vacío AG-03 · espacios AG-04 · texto de entrada nulo normalizado a vacío VS-03. |
| Fecha | Válida y recortada AG-01 · vacía AG-02 · espacios AG-05 · formato inválido AG-06 · fecha imposible AG-07 · texto nulo normalizado a vacío VS-03. |
| Huecos | Varios AG-01 · uno AX-07 · vacío AG-08 · colección nula AG-12 · rechazo AG-09 · fallo técnico AG-10 · denegación AG-11. |
| Prioridad y selección de solicitud | `URGENTE` PW-01 · `PREFERENTE` PR-01 · `ORDINARIO` PR-02 · prioridad nula PR-03 · solicitud ausente PR-04 · selección válida PW-01. |
| Selecciones y cita de asignación | Ambas presentes AS-01 · solicitud ausente AS-02 · hueco ausente AS-03 · `CitaDto` nulo AS-04 · hueco invalidado AX-07 · hueco ocupado después de consultar IT-05. |
| Resultado de escritura | Éxito PW-01 y PW-05 · rechazo PW-02 y PW-06 · denegación PW-03 y PW-07 · fallo técnico PW-04 y PW-08. |
| Sesión | Ausente AC-01 · administrativa con enlace AC-06 · composición sin CU15 AC-02 · sesión local sin contrato AC-10 · paciente AC-03 · médico AC-04 · administrador AC-05 · instancia anterior AC-07 · revocada IT-02 · expirada IT-03. |
| Estado y mensajes de vista | Inicial y limpio VS-03 y VS-05 · carga AX-01 y AX-02 · los cuatro tipos de mensajes VS-04 · respuesta tardía AX-03 a AX-05 y AX-09. |

Las omisiones de solicitud, prioridad y hueco se comprueban por separado para observar la reacción a cada una. Se omite el cruce entre varias selecciones ausentes porque la vista deshabilita la misma acción y el controlador usa el mismo mensaje para todas las ausencias de cada operación. El mínimo y el siguiente cardinal de los listados son cero y uno. Se usa una lista con dos filas para revelar ordenaciones, duplicados o selecciones indebidas. RF15 no establece un máximo de filas.

### Pairwise

| Matriz | Factores y niveles | Parejas cubiertas | Comprobación |
|---|---|---|---|
| Validación de agenda | Médico informado/ausente × fecha válida/inválida. | **4/4** | Informado/válida AG-01. Informado/inválida AG-02. Ausente/válida AG-03. Ausente/inválida AG-04. AG-05 a AG-07 distinguen las variantes de fecha agrupadas. |
| Escritura y contexto | Dos operaciones × cuatro resultados de escritura × dos estados del panel. | **20/20** | Operación–resultado **8/8** (PW-01 a PW-08). Operación–contexto **4/4** (PW-01, PW-02, PW-05 y PW-06). Resultado–contexto **8/8** con éxito PW-01/PW-05, rechazo PW-02/PW-06, denegación PW-03/PW-07 y fallo técnico PW-04/PW-08. |
| Recarga tras asignar | Resultado de recarga de pendientes × resultado de recarga de huecos, con éxito o fallo técnico en cada factor. | **4/4** | Éxito/éxito AS-01. Fallo/éxito RC-03. Éxito/fallo RC-04. Fallo/fallo RC-05. |

Para las matrices de dos factores se necesitan las cuatro combinaciones. La matriz de escrituras requiere al menos ocho filas para cubrir operación–resultado. Alternar el contexto permite cubrir los otros dos pares de factores con esas mismas ocho filas. Cada escritura tiene además un éxito observado mientras el panel está vigente en PW-01 y AS-01. El cruce de recargas comprueba la independencia de ambas vistas. Una denegación en la recarga de pendientes impide consultar la agenda, por lo que las denegaciones se prueban en RC-06 y RC-07 fuera de esa matriz. Los resultados remotos se combinan con entradas admitidas. La validación local rechaza entradas incompletas antes de que exista un resultado remoto. La matriz servidor de estado de solicitud y nueva prioridad se conserva en CP-06 a CP-17.

### Inventario y regresiones previstas

| Grupo | IDs | Casos diseñados |
|---|---|---:|
| Consulta de lista | LE-01 a LE-06 | 6 |
| Consulta de agenda | AG-01 a AG-12 | 12 |
| Prioridad y asignación | PR-01 a PR-06 y AS-01 a AS-04 | 10 |
| Escrituras y vigencia | PW-01 a PW-08 | 8 |
| Recargas | RC-01 a RC-07 | 7 |
| Asincronía y ciclo de vida | AX-01 a AX-09 | 9 |
| Acceso y composición | AC-01 a AC-10 | 10 |
| Integración real | IT-01 a IT-06 | 6 |
| Vista y modelo | VS-01 a VS-05 y MO-01 a MO-03 | 8 |
| **Total** | **70 IDs bajo `cliente` y 6 bajo `servidor`** | **76** |

Cada ID cuenta una sola vez, aunque aparezca también en una matriz. Los métodos parametrizados identificarán sus filas por ID. AC-02 comprobará ambas firmas anteriores de `conCitasPaciente` dentro del mismo caso. Las pruebas existentes de CU00, CU01, CU13 y CU14 siguen siendo la referencia de regresión para identificación de roles, cierre común, navegación y citación compartida. Sus ejecuciones no forman parte del total de 76 casos nuevos.

## 12. Criterios de aceptación y resultados reales

- La aceptación de la integración requiere que las cuatro operaciones pasen con el adaptador real. Las pruebas de cliente distinguen los fallos de escritura y de recarga, incluido el caso de una escritura confirmada seguida de una denegación de sesión.
- Se cumplen las particiones Each-Use y las tres matrices Pairwise. Las pruebas de Swing funcionan en modo *headless*, respetan el EDT y sincronizan con esperas acotadas.
- La cobertura objetivo de las clases nuevas de CU15 es **superior al 80 % de líneas** y **al menos el 65 % de ramas**. Revisar también las ramas añadidas en las clases comunes e indicar el ámbito de cada métrica.
- Registrar la fecha y la revisión comprobada, los resultados de Surefire de la regresión del reactor y el ámbito de las métricas de JaCoCo.

### Ejecución del cliente

La ejecución dedicada a la suite del cliente terminó el **5 de diciembre de 2026 a las 13:51:11 CET** sobre `feature/CU15-cliente`, base `8f27373` y cambios locales de CU15. `mvn -pl cliente -am test -Djava.awt.headless=true` y la repetición que generó los datos de cobertura dieron `BUILD SUCCESS`. Los XML de Surefire confirman `java.awt.headless=true` en las cinco suites nuevas. El informe de cobertura se generó con `mvn -pl cliente jacoco:report` sobre `cliente/target/jacoco.exec` de esa ejecución.

| Ámbito | Casos diseñados | Invocaciones JUnit ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|---:|
| `ControladorGestionListasEsperaTest` | 53 | 53 | 53 | 0 | 0 | 0 |
| `AplicacionClienteGestionListasEsperaTest` | 6 | 6 | 6 | 0 | 0 | 0 |
| `AutenticacionGestionListasEsperaTest` | 3 | 3 | 3 | 0 | 0 | 0 |
| `VistaGestionListasEsperaTest` | 5 | 5 | 5 | 0 | 0 | 0 |
| `EstadoGestionListasEsperaTest` | 3 | 3 | 3 | 0 | 0 | 0 |
| **CU15 cliente** | **70** | **70** | **70** | **0** | **0** | **0** |
| Regresión existente del cliente | Fuera del recuento | 525 | 525 | 0 | 0 | 0 |
| **Total ejecutado por Maven** | **70 casos nuevos** | **595** | **595** | **0** | **0** | **0** |

Los 70 IDs del cliente se corresponden uno a uno con las invocaciones nuevas, incluidas las filas parametrizadas. Se comprobó que los 70 identificadores del diseño están presentes una sola vez en las cinco suites. La cobertura de parejas de la sección 11 mide el diseño de esas combinaciones. JaCoCo mide el código recorrido por la ejecución.

### Cobertura de la ejecución

| Ámbito | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| `VistaGestionListasEspera` y clases internas | 159/161 · 98,76 % | 27/28 · 96,43 % |
| `EstadoGestionListasEspera` y clases internas | 14/14 · 100 % | 0 ramas medibles |
| `ControladorGestionListasEspera` y clases internas | 207/213 · 97,18 % | 102/116 · 87,93 % |
| **Clases nuevas de CU15** | **380/388 · 97,94 %** | **129/144 · 89,58 %** |
| Módulo `cliente` completo | 3094/3258 · 94,97 % | 948/1136 · 83,45 % |

La cobertura de las clases nuevas supera los dos objetivos acordados. Cruzando las líneas añadidas o modificadas respecto a `8f27373` con el informe del cliente, se cubrieron 2/2 ramas en `AplicacionCliente`, 10/10 en `ControladorAutenticacion` y 10/18 en `NavegadorAplicacion`. Esta medición corresponde a las pruebas ejecutadas en el módulo `cliente`. IT-04 e IT-06 ejercitan la vuelta y la limpieza a través del navegador común en el módulo `servidor`.

### Ejecución de integración

El **5 de diciembre de 2026 a las 13:58:27 CET**, Maven terminó con `BUILD SUCCESS` al ejecutar los seis casos en modo *headless* sobre `feature/CU15-cliente`, base `8f27373` y cambios locales de CU15.

```text
mvn -pl servidor -am test -Dtest=GestionListasEsperaClienteCu15IntegracionTest -Dsurefire.failIfNoSpecifiedTests=false -Djava.awt.headless=true
```

| ID | Resultado real | Observación comprobada |
|---|---|---|
| IT-01 | Superado | CU15 mostró el orden inicial, reordenó la lista al subir prioridad, consultó la agenda y confirmó la cita emitida. CU13 devolvió esa cita y la agenda devolvió el hueco ocupado. |
| IT-02 | Superado | Tras revocar la referencia, la consulta de pendientes llevó a CU00 con el aviso de sesión finalizada. El panel quedó limpio y el contrato rechazó otra consulta con la misma referencia. |
| IT-03 | Superado | Al superar el límite de inactividad en el reloj monotónico, el servidor denegó la consulta de huecos. El cliente limpió el panel y volvió a CU00. |
| IT-04 | Superado | Volver limpió CU15. La cancelación en CU13 dejó la cita cancelada y, al reabrir CU15, reaparecieron la solicitud y el hueco. |
| IT-05 | Superado | CU15 aún mostraba el hueco después de ocuparlo en CU13. Al seleccionarlo, la asignación fue rechazada, la cita previa se conservó y la solicitud original siguió pendiente. |
| IT-06 | Superado | Volver limpió tablas, selecciones, campos y mensaje. Cerrar sesión devolvió a CU00 y las consultas posteriores con la referencia anterior se denegaron. |

La regresión con `mvn -pl servidor -am test -Djava.awt.headless=true` terminó el **5 de diciembre de 2026 a las 13:59:53 CET** con `BUILD SUCCESS`. Los seis casos de integración volvieron a pasar dentro de la regresión. Las invocaciones de la ejecución dirigida se registran aparte.

| Ejecución o ámbito | Casos CU15 diseñados | Invocaciones JUnit | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|---:|
| Integración dirigida IT-01 a IT-06 | 6 | 6 | 6 | 0 | 0 | 0 |
| Regresión de `cliente` | 70 | 595 | 595 | 0 | 0 | 0 |
| Regresión de `servidor`, incluidos IT-01 a IT-06 | 6 | 1048 | 1048 | 0 | 0 | 0 |
| **Total de la regresión** | **76** | **1643** | **1643** | **0** | **0** | **0** |

Surefire guardó el resultado de la suite en `servidor/target/surefire-reports/TEST-es.uclm.esi.iso2.cliente.configuracion.GestionListasEsperaClienteCu15IntegracionTest.xml`. Los 76 casos ejecutados de CU15 no revelaron defectos de producción. La integración verifica la composición Swing con el servidor en memoria dentro de una JVM. El proveedor SSO hospitalario y la comunicación entre procesos quedan fuera de esta comprobación.
