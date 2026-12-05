# CU01 · RF01 · Diseño y casos de prueba del cliente

Construcción · Iteración 2 · Release objetivo `v0.2.0` · Issue #95 · Rama `feature/CU01-cliente`

Servidor de referencia `1.2.0-SNAPSHOT` · Contratos `0.2.0-SNAPSHOT` · Cliente `1.8.0-SNAPSHOT`

El PR #94 del servidor es la dependencia de integración. La referencia revisada es `529b0f2`. La dependencia de pruebas del servidor usa la misma versión que el módulo cliente. [PR #94 del servidor](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/94)

## 1. Análisis y composición

`AplicacionCliente` ensambla vistas y controladores en el EDT. `NavegadorAplicacion` usa `CardLayout` y registra acciones de entrada y salida por tarjeta. CU13 aporta el patrón MVC, confirmación y refresco mediante `SwingWorker`. En CU00, `ControladorAutenticacion` obtiene un `Rol`, muestra el destino y luego instala `SesionUsuario`. La composición con sesiones de CU01 debe instalar primero el contexto autenticado para que los permisos estén disponibles al entrar. La ventana actual sale mediante `EXIT_ON_CLOSE`; el nuevo ensamblaje necesita interceptar el cierre para poder revocar la sesión.

El cliente de producción depende de `contratos`. Un lanzador o prueba de integración externa al cliente compone en una JVM los servicios de CU00, CU01, CU06, CU12, CU13 y CU14, y pasa `GestionSesiones` y una `Function<String, CitasPaciente>` ligada a la composición del servidor. La función recibe la referencia emitida y devuelve el contrato de citas ya ligado. El cliente recibe esos dos puntos de integración y los contratos de los otros casos que correspondan. La dependencia del servidor hacia el cliente se mantiene en alcance `test`. El diseño sigue D-0012, D-0013 y la propuesta D-0014, pendiente de ratificación. [Diseño de clases y secuencias](../diagramas/CU01-diseno-cliente.puml)

| Clase | Cambio y responsabilidad |
|---|---|
| `VistaCitasPaciente` | Panel Swing con tabla, selección única, acciones, estado de carga y diálogos de motivo y cancelación. Expone eventos y métodos de presentación. |
| `EstadoCitasPaciente` | Instantánea de DTO, selección por ID y estado de presentación. Un refresco conserva la selección solo si el ID permanece y vuelve a calcular las acciones. |
| `ControladorCitasPaciente` | Activa y desactiva la tarjeta, coordina operaciones y diálogos y traduce resultados. Mantiene el contexto de la operación y el estado de refresco. |
| `AplicacionCliente` | Añade un punto de composición con sesiones y CU01 que admite los contratos existentes. Registra el panel y el cierre de ventana. |
| `NavegadorAplicacion` | Registra **Mis citas** en el área del paciente, permite volver a ella y ejecuta la limpieza de la tarjeta al salir. Cablea la acción común **Cerrar sesión** en la composición autenticada. |
| `ControladorAutenticacion` | Conserva los puntos de entrada existentes y añade el modo con sesiones efectivas. Mantiene una referencia privada asociada a la instancia de `SesionUsuario`, enlaza el contrato de CU01 y revoca al cerrar. |
| `SesionUsuario` | Se conserva como modelo de presentación del rol. La identidad de la instancia distingue dos entradas del mismo rol. La referencia de servidor se mantiene en el contexto privado de CU00. |

## 2. Interfaz, trazabilidad y estados

La tarjeta **Mis citas** presenta identificador, fecha y hora, tipo de prueba y estado en una tabla de solo lectura con histórico. El ID identifica también la fila al refrescar. La vista no solicita DNI ni muestra datos de otros pacientes. Al entrar carga el listado. **Actualizar** permite repetir la consulta y **Volver al área del paciente** conserva la sesión. El [boceto editable](../diagramas/CU01-diseno-cliente.puml) muestra la tarjeta y sus acciones.

| Trazabilidad RF01 | Evento de interfaz | Operación de contrato |
|---|---|---|
| RF01 · Consulta e histórico | Entrar o pulsar Actualizar | `consultarCitas()` |
| RF01 · Confirmación | Seleccionar una cita programada y pulsar Confirmar | `confirmarCita(id)` |
| RF01 · Solicitud de cambio | Seleccionar una cita habilitada, introducir motivo y aceptar | `solicitarCambioCita(id, motivo)` |
| RF01 · Cancelación | Seleccionar, pulsar Cancelar cita y confirmar | `cancelarCita(id)` |

| Selección con una instantánea vigente | Confirmar | Solicitar cambio | Cancelar |
|---|---|---|---|
| PROGRAMADA | Sí | Sí | Sí |
| CONFIRMADA | — | Sí | Sí |
| CAMBIO_SOLICITADO | — | — | Sí |
| REALIZADA | — | — | — |
| CANCELADA | — | — | — |
| Sin selección | — | — | — |

La tabla anterior guía la habilitación de controles. El servidor aplica las reglas sobre la cita vigente en el momento de la escritura. El diálogo de cambio comprueba que el motivo tenga contenido y entrega el texto al contrato; las validaciones de negocio permanecen en el servidor. Cancelar el diálogo o rechazar la confirmación deja la cita intacta.

| Estado de la vista | Presentación y acciones |
|---|---|
| Inactiva | Tabla, selección, mensajes y diálogos limpios. |
| Cargando | Mensaje de carga; acciones sobre citas y repetición de consulta deshabilitadas. |
| Lista | Tabla actualizada y acciones según selección y estado. |
| Sin citas | Tabla vacía con mensaje y posibilidad de actualizar. |
| Diálogo | Una confirmación o edición de motivo a la vez. Comprobar sesión, activación e ID al terminar antes de enviar una escritura. |
| Operando | Mensaje de progreso. Se bloquean nuevas escrituras y consultas desde la tarjeta. Volver y cerrar sesión siguen disponibles. |
| Requiere consulta | Mensaje de fallo o instantánea obsoleta. Si hay listado anterior, se conserva como referencia de la misma sesión, sin permitir mutaciones hasta actualizar. |
| Acceso terminado | Limpieza inmediata y retorno al inicio de sesión con un aviso genérico. |

## 3. Sesión de cliente y asincronía

**Inicio.** En el ensamblaje con CU01, el controlador reutiliza la pantalla de CU00 y llama una sola vez a `GestionSesiones.abrirSesion` por intento. SSO ya se comprueba dentro del servidor. El rol devuelto mantiene las áreas de médico, administrativo y administrador con sus contratos actuales. Solo para `PACIENTE` se enlaza `CitasPaciente` con la referencia devuelta. Los ensamblajes anteriores mantienen el camino que usa `AutenticacionSSO` y sus firmas. No se guarda la contraseña en el contexto. Una sesión emitida cuyo intento ya no esté vigente o cuyo enlace o navegación falle se revoca en segundo plano.

**Operaciones.** Consultas, escrituras, refresco, apertura y revocación se ejecutan fuera del EDT. El EDT lee entrada, cambia de tarjeta, muestra diálogos y aplica resultados. Las llamadas capturan en orden la instancia de sesión, la generación de activación y la identidad de operación. En `done()`, validar las tres antes de aplicar tablas, selección, mensajes o errores. Un resultado obsoleto no desbloquea un trabajo nuevo. El controlador puede retener en memoria el identificador de un trabajo en curso de la misma sesión hasta que termine. Si el paciente vuelve a Mis citas mientras ese trabajo sigue activo, mantener la tarjeta en espera y lanzar una consulta fresca al terminar. La finalización obsoleta no aplica su resultado a la tarjeta reabierta. La sesión nueva usa su propio contexto y jamás espera ni recibe datos del usuario anterior.

**Resultados de escritura.** Distinguir la escritura de la consulta posterior. Con `true`, mostrar el resultado confirmado y refrescar. Con `false`, indicar «La operación ya no está disponible» y refrescar sin atribuirlo a una causa concreta. Si falla el refresco, conservar el resultado conocido de la escritura y pedir una consulta, sin repetirla. Si falla la escritura con error técnico, informar de que no se pudo confirmar su resultado y requerir actualización. Una `IllegalArgumentException` muestra un aviso de entrada o de acción inválida en el contexto vigente. Una `SecurityException` vigente invalida la sesión con aviso de acceso terminado. Si aparece después de una escritura confirmada, comunicar en el inicio de sesión que la operación anterior se completó, sin incluir datos de la cita. Una denegación tardía de una sesión anterior no cierra la nueva.

**Salida y revocación.** Volver desactiva y limpia la tarjeta, conservando el acceso al área del paciente. Cerrar sesión o recibir una denegación vigente invalida el contexto y el intento de login en el EDT, limpia tabla, selección, diálogos y mensajes, y vuelve al inicio. La revocación se ejecuta fuera del EDT; entretanto, la pantalla de inicio mantiene deshabilitada la entrada. Para cerrar la ventana, la composición autenticada usa `DO_NOTHING_ON_CLOSE` hasta que termina la revocación y se limpia cualquier sesión emitida por un login en curso. Las operaciones previamente admitidas pueden terminar en servidor. Si falla la revocación, se conserva el cierre local y se informa de que no pudo confirmarse la revocación. Si se estaba cerrando la ventana, esta sigue abierta para mostrar el aviso. La política está pendiente de ratificación, junto con el plazo y el tratamiento de un cierre remoto que no responde si se incorpora un transporte entre procesos.

`DemoCitasPacienteCu01`, ubicado en las fuentes de prueba del servidor, ensambla la aplicación con los servicios reales y datos ficticios. El control de tiempo y la retención de respuestas se limitan al lanzador de prueba.

## 4. Catálogo funcional, de sesión e integración

Todas las filas son casos diseñados. Preparar citas de cada estado con servicios reales o fixtures en pruebas de componentes. Usar un doble de `CitasPaciente` para oráculos de presentación y fallos controlados. En las pruebas de integración autenticada, usar `AutenticacionSSOService`, `ServicioSesiones` y los adaptadores reales; el único doble de autenticación es `ProveedorSSO`. Coordinar trabajos asíncronos con barreras y esperas acotadas. Usar las fuentes temporales inyectadas del servidor para la expiración.

| ID | Escenario | Resultado esperado |
|---|---|---|
| CLI-01 | Entrar como paciente y consultar citas de los cinco estados | Fecha, tipo y estado correctos, histórico incluido; sin DNI ni datos ajenos. El área paciente ofrece Mis citas. |
| CLI-02 | Consultar sin citas | Tabla vacía, aviso y Actualizar disponible. |
| CLI-03 | Seleccionar cada estado y eliminar la selección | Aplicar la matriz de §2, incluida ausencia de invocaciones para acciones bloqueadas. |
| CLI-04 | Confirmar una PROGRAMADA | Una escritura con el ID seleccionado; consulta posterior; pasa a CONFIRMADA según respuesta y controles recalculados. |
| CLI-05 | Solicitar cambio desde PROGRAMADA y CONFIRMADA | Una escritura por ejecución con ID y texto; refresco muestra CAMBIO_SOLICITADO si el servidor aplica. |
| CLI-06 | Motivo nulo, vacío, solo blancos, un carácter válido y cierre del diálogo | Descartar sin escribir si se cierra; bloquear entrada vacía o blanca; enviar motivo válido sin cambiar su contenido. |
| CLI-07 | Cancelación rechazada en diálogo y confirmada en otra ejecución | Cero escrituras al rechazar. Al confirmar, enviar una sola vez y mostrar CANCELADA en el histórico tras refrescar. |
| CLI-08 | `false` en cada mutación por un estado que cambió en servidor o por ID ausente | Mensaje de operación no disponible y refresco; conservar o descartar selección según su ID en la nueva tabla. |
| CLI-09 | Fallo técnico de consulta inicial o actualización | Mensaje y reintento disponible; impedir acciones sobre un listado anterior hasta una consulta exitosa. |
| CLI-10 | Rechazo de argumentos o fallo técnico en cada mutación | Mensaje apropiado y ningún cambio optimista. Ante estado desconocido, exigir refresco antes de otra mutación. |
| CLI-11 | Escritura aceptada o rechazada y fallo al refrescar | Mostrar por separado el resultado conocido y el fallo de consulta; sin reenvío. |
| CLI-12 | Doble pulsación, consulta durante mutación y segundo diálogo | Una sola operación de tarjeta en curso y un único diálogo; sin escrituras duplicadas. |
| CLI-13 | Volver durante consulta o escritura y reentrar con la misma sesión | Volver al área, limpiar panel, descartar respuesta vieja y consultar en el nuevo contexto cuando termine el trabajo anterior. |
| CLI-14 | Cambia la sesión o la activación durante un diálogo | El resultado del diálogo no envía la escritura. |
| AUT-CLI-01 | Entrada correcta con CU00 y cada rol, incluida composición anterior | Una verificación de credenciales por intento. Paciente con sesión efectiva dispone de Mis citas; los demás conservan sus áreas; el modo anterior funciona sin contrato de sesiones. |
| AUT-CLI-02 | Credenciales rechazadas, error del proveedor o fallo al enlazar tras abrir | Sin navegación autenticada. Si se llegó a emitir referencia, se revoca sin instalarla. |
| AUT-CLI-03 | Cerrar sesión durante consulta y entrar como otro paciente | Limpiar antes de navegar a login, revocar la referencia anterior y descartar respuestas previas, incluso si eran fallos. |
| AUT-CLI-04 | Expiración o revocación vigente en consulta, escritura o refresco posterior | Limpiar y volver a inicio; si se conocía el éxito de la escritura antes del fallo de refresco, no repetirla. |
| AUT-CLI-05 | Cerrar ventana con sesión, y con login todavía en curso | Coordinar revocación fuera del EDT. Una referencia emitida tarde se revoca y no se instala. |
| AUT-CLI-06 | Fallo técnico al revocar | Mantener limpieza local y advertir del fallo sin recuperar el contexto anterior. |
| INT-CLI-01 | Abrir CU00 para dos pacientes con citas en la misma composición; consultar desde cada sesión | El contrato se enlaza solo con la referencia emitida. Cada uno ve sus citas e histórico. Una mutación contra ID ajeno inyectado en test se rechaza en el servidor. |
| INT-CLI-02 | CU12, CU06 y CU14 preparan datos; CU13 asigna; CU01 confirma y pide cambio; CU13 reprograma | CU01 y CU13 observan el mismo ID. El cambio conserva la fecha hasta reprogramación. Tras reprogramar, la cita vuelve a PROGRAMADA y muestra el nuevo hueco por su fecha. |
| INT-CLI-03 | Cancelar desde CU01 y consultar desde CU13; repetir en sentido contrario con otra cita | Histórico visible en ambos casos; constatar liberación del hueco y vuelta de la solicitud a pendientes. |
| INT-CLI-04 | Revocar o expirar con reloj del servidor controlado, durante una llamada y antes de otra | Una operación previamente admitida puede concluir en servidor. La siguiente se deniega; la UI limpia el contexto y omite resultados tardíos. |
| REG-CLI-01 | Ejecutar las composiciones existentes y las suites CU00, CU06, CU12, CU13, CU14, CU17 y CU20 | Navegación, contratos, roles y comportamiento anteriores conservados. Revisar expresamente búsqueda, asignación, reprogramación, cancelación y refresco de CU13. |

## 5. Each-Use y Pairwise

### Each-Use

| Factor | Niveles previstos | Casos que los ejercitan |
|---|---|---|
| Consulta | Con datos, vacía, fallo | CLI-01, CLI-02, CLI-09 |
| Operación | Consulta, confirmación, solicitud, cancelación | CLI-01, CLI-04, CLI-05, CLI-07 |
| Selección | Los cinco estados y sin selección | CLI-03 |
| Vigencia del resultado | Vigente, activación cambiada, sesión cambiada | Matriz PW-R, CLI-13, AUT-CLI-03 |
| Resultado de operación | Éxito, rechazo funcional, fallo técnico, acceso denegado | CLI-04, CLI-08, CLI-10, AUT-CLI-04 |
| Inicio de sesión | Paciente, otros roles, rechazo, fallo técnico | AUT-CLI-01, AUT-CLI-02 |
| Motivo | Nulo por descarte, vacío, blanco, válido | CLI-06 |
| Confirmación de cancelación | Aceptada, rechazada | CLI-07 |
| Refresco posterior | Actualizado, fallo técnico, acceso denegado | CLI-04, CLI-11, AUT-CLI-04 |
| Disponibilidad de la tarjeta | Disponible, ocupada | CLI-03, CLI-12 y PW-A |
| Salida | Volver, cerrar sesión, cerrar ventana | CLI-13, AUT-CLI-03, AUT-CLI-05 |

**38 niveles previstos**. Un mismo caso puede cubrir niveles de varios factores. La evidencia de ejecución se recoge en el apartado de resultados.

### PW-A · Habilitación y disparo de acciones

Factores: selección (seis niveles de §2), acción (confirmar, solicitar cambio, cancelar) y tarjeta (disponible u ocupada). Cada fila de la primera columna de acciones se ejecuta una vez por cada una de las tres acciones. La acción de la última columna se ejecuta una vez con la tarjeta ocupada.

| Selección | Disponible, acciones que se prueban | Oráculo cuando está disponible | Ocupada, acción probada |
|---|---|---|---|
| Sin selección | Las tres | Ninguna habilitada | Confirmar |
| PROGRAMADA | Las tres | Las tres habilitadas | Solicitar cambio |
| CONFIRMADA | Las tres | Solo solicitar cambio y cancelar | Cancelar |
| CAMBIO_SOLICITADO | Las tres | Solo cancelar | Confirmar |
| CANCELADA | Las tres | Ninguna habilitada | Solicitar cambio |
| REALIZADA | Las tres | Ninguna habilitada | Cancelar |

En filas ocupadas, la acción probada está deshabilitada y el contrato registra cero llamadas adicionales. En filas disponibles, si la acción es elegible, confirmar o proporcionar motivo válido y verificar una llamada con el ID seleccionado. Se diseñan 24 filas ejecutables. Pares esperados y cubiertos en el diseño: selección/acción **18/18**, selección/disponibilidad **6/12**, acción/disponibilidad **12/6**, total **36/36**.

### PW-R · Resultados asíncronos

| ID | Operación | Resultado entregado | Contexto al finalizar |
|---|---|---|---|
| PW-R-01 | Consultar | Éxito | Vigente |
| PW-R-02 | Consultar | Fallo técnico | Panel cambiado |
| PW-R-03 | Consultar | Acceso denegado | Sesión cambiada |
| PW-R-04 | Confirmar | Éxito | Panel cambiado |
| PW-R-05 | Confirmar | Fallo técnico | Sesión cambiada |
| PW-R-06 | Confirmar | Acceso denegado | Vigente |
| PW-R-07 | Solicitar cambio | Éxito | Sesión cambiada |
| PW-R-08 | Solicitar cambio | Fallo técnico | Vigente |
| PW-R-09 | Solicitar cambio | Acceso denegado | Panel cambiado |
| PW-R-10 | Cancelar | Éxito | Vigente |
| PW-R-11 | Cancelar | Fallo técnico | Panel cambiado |
| PW-R-12 | Cancelar | Acceso denegado | Sesión cambiada |

Con contexto vigente se exige la respuesta de interfaz descrita en §3. Un contexto de panel cambiado equivale a volver y reentrar con la misma sesión. Un contexto de sesión cambiada equivale a cerrar y entrar como otro usuario. En ambos se comprueba que el resultado anterior no altera tablas, mensajes ni la sesión nueva y que no finaliza una operación diferente. Para éxito de mutación, preparar consulta posterior exitosa. Los falsos funcionales y los fallos durante ese refresco tienen oráculos propios en CLI-08 y CLI-11.

Pares esperados y cubiertos en el diseño: operación/resultado **12/12**, operación/contexto **12/12**, resultado/contexto **9/9**, total **33/33**. La prueba futura parametrizará cada matriz desde su lista de filas. Para cada par, proyectará las filas sobre las dos columnas y comparará su conjunto con el producto cartesiano de sus niveles. Así se comprueba qué pares se ejercitan, además del recuento.

## 6. Pruebas manuales y capturas previstas para la Wiki

Usar pacientes ficticios y una composición real en la misma JVM. Las capturas se preparan después de implementar y ejecutar, sin incluir credenciales, referencias de sesión ni datos clínicos reales.

Desde la raíz del repositorio, después de compilar el reactor con Java 21, ejecutar en PowerShell:

```powershell
$env:JAVA_HOME = 'C:/Program Files/Eclipse Adoptium/jdk-21.0.4.7-hotspot'
$env:Path = "$env:JAVA_HOME/bin;$env:Path"
$env:MAVEN_OPTS = '-Daether.syncContext.named.factory=noop'
mvn -o -Djava.awt.headless=true clean verify
java '-Djava.awt.headless=false' -cp 'servidor/target/test-classes;servidor/target/classes;cliente/target/classes;contratos/target/classes' es.uclm.esi.iso2.integracion.cu01.DemoCitasPacienteCu01
```

| Rol o finalidad | DNI ficticio | Contraseña de prueba | Datos al iniciar |
|---|---|---|---|
| Paciente principal | `12345678A` | `paciente123` | 29/02/2028. 09:00 RX PROGRAMADA, 10:00 ECO CONFIRMADA, 11:00 RM CAMBIO_SOLICITADO, 12:00 RX CANCELADA. |
| Segundo paciente | `99999999R` | `paciente123` | 29/02/2028, 13:00 ECO PROGRAMADA. |
| Paciente sin citas | `11111111H` | `paciente123` | Sin citas. |
| Administrativo | `11223344C` | `administrativo123` | Acceso al CU13 de la composición con los mismos datos. |

Mantener la terminal abierta. Los comandos `expirar`, `retener` y `liberar` controlan el tiempo y la entrega de una respuesta real únicamente en el lanzador de pruebas. Una respuesta retenida también se libera automáticamente tras dos minutos. Los datos se regeneran al reiniciar. La habilitación de REALIZADA se cubre en la matriz automática y el histórico de la demostración incluye una cancelada.

| ID | Recorrido manual | Captura prevista |
|---|---|---|
| MAN-01 | Entrar con el paciente principal y abrir Mis citas. Comprobar los cuatro registros, las columnas, el histórico y que la tabla carece de edición directa. | `CU01-cliente-01-listado.png` |
| MAN-02 | Seleccionar RX a las 09:00 y pulsar Confirmar cita. Esperar el refresco. La fila pasa a CONFIRMADA y se deshabilita Confirmar. | `CU01-cliente-02-confirmada.png` |
| MAN-03 | Seleccionar ECO a las 10:00 y pedir cambio con motivo vacío. Comprobar el aviso y el estado intacto. Repetir con «Preferencia de mañana». La fila pasa a CAMBIO_SOLICITADO y conserva la fecha. | `CU01-cliente-03-motivo-obligatorio.png` y `CU01-cliente-04-cambio-solicitado.png` |
| MAN-04 | Seleccionar RX a las 09:00, abrir Cancelar cita y responder No. Comprobar que sigue activa. Repetir y responder Sí. Queda CANCELADA en el histórico, sin acciones. | `CU01-cliente-05-confirmacion-cancelacion.png` y `CU01-cliente-06-historico.png` |
| MAN-05 | Cerrar sesión, entrar con el paciente sin citas y abrir Mis citas. Comprobar tabla vacía y acciones deshabilitadas. Probar tabulación y redimensionado. Volver al área del paciente. | `CU01-cliente-07-sin-citas.png` y `CU01-cliente-08-area-paciente.png` |
| MAN-06 | Volver a entrar con el paciente principal. En Mis citas, escribir `expirar` en la terminal y pulsar Actualizar. Comprobar el inicio de sesión sin datos. Entrar de nuevo como paciente principal, abrir Mis citas, escribir `retener` y pulsar Actualizar. Tras el aviso de la terminal, cerrar sesión, entrar como segundo paciente y abrir Mis citas. Escribir `liberar`. Debe seguir visible únicamente su ECO a las 13:00. | `CU01-cliente-09-sesion-finalizada.png` y `CU01-cliente-10-segundo-paciente.png` |
| MAN-07 | Tras MAN-03 y MAN-04, cerrar sesión, entrar como administrativo y abrir Gestionar citas. Buscar `12345678A`. Deben verse RX a las 09:00 CANCELADA y ECO a las 10:00 CAMBIO_SOLICITADO. | `CU01-cliente-11-regresion-cu13.png` |

## 7. Decisiones para aprobación

- Aprobar la composición optativa con `GestionSesiones`, login único y enlace del contrato mediante función inyectada. El PR #94 abierto es la dependencia del ensamblaje y de las pruebas autenticadas.
- Aprobar **Mis citas** como tarjeta del área paciente, con histórico en la misma tabla, y el tratamiento de instantáneas y refresco descrito.
- Ratificar D-0014 y la política de cierre. Quedan por concretar la política de salida ante un transporte futuro sin respuesta y los acuerdos transversales con CU12 y CU13 ya registrados.
- Revisar el catálogo y las evidencias manuales previstas. La preparación del cierre aplica `1.8.0-SNAPSHOT` al cliente y a la dependencia de pruebas del servidor.

## 8. Resultados de la verificación automática

El 04/12/2026, `mvn -o -Djava.awt.headless=true clean verify` terminó con `BUILD SUCCESS` en Java 21.0.4 y Maven 3.10.0. Surefire registró **1.529 pruebas superadas**, 525 en cliente y 1.004 en servidor, con cero fallos, errores u omisiones. La diferencia respecto a las 1.466 de referencia son **63 ejecuciones nuevas**.

| Suite | Nuevas ejecuciones | Evidencia |
|---|---:|---|
| `ControladorCitasPacienteTest` | 49 | Modelo, tabla de solo lectura, habilitación, motivos, cancelación, refresco, errores, doble pulsación y contextos obsoletos. Incluye la verificación de pares. |
| `AutenticacionCitasPacienteTest` | 10 | Los cuatro roles, credenciales rechazadas, error de apertura o enlace, revocación fallida, cambio de usuario y cierre con login pendiente. |
| `CitasPacienteSwingIntegracionTest` | 4 | CU00 y sesiones reales en una JVM, confirmación visible desde CU13, expiración, cambio de paciente con una respuesta real retenida y listado vacío. |

| Alcance | Líneas JaCoCo | Ramas JaCoCo |
|---|---:|---:|
| Cliente global | 2.641/2.822 (93,59 %) | 792/964 (82,16 %) |
| Servidor global | 1.083/1.139 (95,08 %) | 487/547 (89,03 %) |
| Vista, estado y controlador de CU01, incluidas sus clases anidadas | 228/252 (90,48 %) | 107/132 (81,06 %) |

Se verificaron los **38/38 niveles Each-Use** mediante la correspondencia de §5 con las pruebas de las tres suites. Surefire registró **24 filas PW-A** y **12 filas PW-R** superadas. La comprobación de los pares sobre esas filas verificó **36/36** y **33/33**, respectivamente. También pasaron la integración autenticada del servidor, la regresión Swing de CU13 y el resto de suites del reactor.

El resumen del reactor confirmó las versiones efectivas del cierre. Padre `0.1.0-SNAPSHOT`, contratos `0.2.0-SNAPSHOT`, cliente `1.8.0-SNAPSHOT` y servidor `1.2.0-SNAPSHOT`. La release objetivo es `v0.2.0`.

La cobertura de cliente y servidor cumple el objetivo de líneas superior al 80 % y el mínimo de ramas del 65 %. La medición de duplicación inferior al 3 % sigue pendiente. La ejecución offline de PMD CPD 3.26.0 falló al resolver el plugin y la conexión al repositorio oficial falló en el proxy local. Los seis bloques del diseño pasaron la comprobación estructural de delimitadores. La validación con el motor de PlantUML y el renderizado quedan pendientes por falta de herramienta local y acceso a la distribución oficial.

**Estado manual.** MAN-01 a MAN-07 pendientes de ejecución humana. La verificación headless ejercita eventos Swing y usa respuestas controladas en los diálogos de las pruebas de controlador. Las capturas, la comprobación visual de los diálogos nativos y el recorrido con teclado y ventana quedan para la ejecución gráfica.
