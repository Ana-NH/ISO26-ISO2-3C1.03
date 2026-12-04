# CU01 · RF01 · Diseño de pruebas del servidor

Issue #82 · Construcción · Iteración 2 · Release objetivo `v0.2.0`  
Base `760bda9` · Wiki `b544812` · [Diseño del servidor](../diagramas/CU01-diseno-servidor.puml)

Las tablas describen el diseño. La correspondencia con las suites de la implementación del servidor y el alcance de su verificación figuran en el apartado 11.

## 1. Contrato y preparación

El contrato `CitasPaciente` consulta las citas propias y recibe únicamente el ID de cita y, al solicitar un cambio, el motivo. El adaptador obtiene el DNI de una identidad de servidor con rol `PACIENTE`. La interfaz interna `GestionCitasPaciente` conserva el DNI como argumento para el servicio real. El DTO contiene ID de cita, fecha, tipo de prueba y `EstadoCitaDto`. La propuesta incluye el histórico en la consulta y deja el orden sin compromiso contractual. Se comprueba el contenido por ID y campos.

Una sesión ausente, inválida, revocada o con otro rol produce denegación de acceso antes de consultar el repositorio. Con identidad válida, el servicio rechaza argumentos obligatorios nulos o blancos mediante `IllegalArgumentException`. Para una entrada válida, una cita ajena, ausente o con transición prohibida devuelve `false` sin escrituras. La incoherencia interna y los fallos de escritura producen `IllegalStateException`. El detalle del fallo interno queda en el servidor.

Usar repositorios nuevos por caso, pacientes P1 y P2, solicitud S en `CITADA` y hueco H en `OCUPADO` asociado a la cita. Las citas heredadas carecen de ambos vínculos. Preparar datos fijos mediante operaciones reales o fixtures explícitas para casos incoherentes. Capturar copias de todos los campos, incluyendo fecha, vínculos y motivo. Comparar campos individualmente, porque `Cita.equals()` compara el ID. Usar una cita testigo y contadores de escritura para distinguir ausencia de efectos y restauración.

## 2. Particiones, valores límite y Each-Use

| Factor | Particiones | Casos que las ejercitan |
|---|---|---|
| DNI interno | Válido, nulo, vacío, solo blancos | CON-01, VAL-01 a VAL-06 |
| ID de cita | Válido, nulo, vacío, solo blancos | OWN-01, VAL-07 a VAL-09 |
| Motivo | Válido, nulo, vacío, solo blancos | MOT-01, VAL-10 a VAL-12 |
| Operación | Consulta, confirmación, solicitud de cambio, cancelación | CON-01, TR-01 a TR-03 |
| Identidad | Paciente válido, ausente, referencia inválida, revocada, otro rol | AUT-01 a AUT-05 |
| Titularidad | Propia, ajena, ausente | OWN-01 a OWN-03 |
| Estado | Los cinco estados del dominio | TR-01 a TR-15 |
| Vínculos | Válidos, ambos ausentes, incoherentes | INT-01, INT-05, FAL-06 y FAL-07 |
| Consulta | Propias con resultados, sin resultados | CON-01, CON-03 |
| Punto de fallo en cancelación vinculada | Guardar cita, actualizar solicitud, guardar hueco | FAL-01 a FAL-03 |
| Momento del fallo | Antes de escribir, después de escribir | FAL-01 a FAL-05, FAL-08 |
| Motivo pendiente | Ausente antes de solicitar, presente tras solicitar, retirado tras resolver | MOT-01, MOT-04, INT-02 e INT-03 |

**Each-Use:** 42/42 niveles de diseño en doce factores. Los 34 niveles de entrada y contexto se complementan con ocho de fallo y ciclo de vida del motivo. También se ejecutarán las 15 combinaciones de estado y operación. Los valores límite de texto son longitud cero, un blanco y un carácter válido. Se mantienen los requisitos de entrada existentes, sin añadir longitud máxima, formato DNI ni ventana temporal. `null` constituye una clase separada.

| ID | Entrada y ejecución | Oráculo |
|---|---|---|
| CON-01 | P1 con citas propias en los cinco estados y una de P2. Incluir una cita con motivo pendiente | Solo las de P1, con su ID, fecha, tipo y estado; quedan fuera DNI, motivo e identificadores internos de solicitud y hueco |
| CON-02 | P2 con una cita propia y varias de P1 | Solo la de P2 |
| CON-03 | P3 sin citas y repositorio con citas de P1 | Lista vacía |
| CON-04 | Identificadores y motivo válidos de un carácter en consulta y mutaciones elegibles, con cita pasada en fixture | Se aplican las mismas reglas de estado y titularidad |
| VAL-01 | Consultar con DNI interno nulo | Entrada inválida |
| VAL-02 | Consultar con DNI interno vacío | Entrada inválida |
| VAL-03 | Consultar con DNI interno de un blanco | Entrada inválida |
| VAL-04 | Mutación con DNI interno nulo y demás argumentos válidos | Entrada inválida |
| VAL-05 | Mutación con DNI interno vacío y demás argumentos válidos | Entrada inválida |
| VAL-06 | Mutación con DNI interno de un blanco y demás argumentos válidos | Entrada inválida |
| VAL-07 | Mutación con ID nulo y demás argumentos válidos | Entrada inválida |
| VAL-08 | Mutación con ID vacío y demás argumentos válidos | Entrada inválida |
| VAL-09 | Mutación con ID de un blanco y demás argumentos válidos | Entrada inválida |
| VAL-10 | Solicitar cambio con motivo nulo | Entrada inválida |
| VAL-11 | Solicitar cambio con motivo vacío | Entrada inválida |
| VAL-12 | Solicitar cambio con motivo de un blanco | Entrada inválida |
| VAL-13 | Confirmar con DNI nulo e ID vacío | Entrada inválida |
| VAL-14 | Solicitar cambio con DNI nulo, ID vacío y motivo nulo | Entrada inválida |
| VAL-15 | Cancelar con DNI nulo e ID vacío | Entrada inválida |

En VAL-04 a VAL-09 probar por separado las tres mutaciones. En todos los VAL comprobar cero escrituras y ningún mensaje de error con datos clínicos. Para CON-04 preparar una cita por operación para aislar las transiciones.

## 3. Transiciones y titularidad

Cada fila parte de una cita propia con entrada válida. Si hay motivo pendiente, conservarlo en todo rechazo. Para cancelación vinculada aplicar además el oráculo de INT-03.

| ID | Estado inicial | Operación | Oráculo |
|---|---|---|---|
| TR-01 | PROGRAMADA | Confirmar | `true`, CONFIRMADA |
| TR-02 | PROGRAMADA | Solicitar cambio | `true`, CAMBIO_SOLICITADO y motivo guardado |
| TR-03 | PROGRAMADA | Cancelar | `true`, CANCELADA y motivo pendiente retirado |
| TR-04 | CONFIRMADA | Confirmar | `false`, instantánea intacta |
| TR-05 | CONFIRMADA | Solicitar cambio | `true`, CAMBIO_SOLICITADO y motivo guardado |
| TR-06 | CONFIRMADA | Cancelar | `true`, CANCELADA y motivo pendiente retirado |
| TR-07 | CAMBIO_SOLICITADO | Confirmar | `false`, instantánea intacta |
| TR-08 | CAMBIO_SOLICITADO | Solicitar cambio | `false`, instantánea intacta |
| TR-09 | CAMBIO_SOLICITADO | Cancelar | `true`, CANCELADA y motivo pendiente retirado |
| TR-10 | CANCELADA | Confirmar | `false`, instantánea intacta |
| TR-11 | CANCELADA | Solicitar cambio | `false`, instantánea intacta |
| TR-12 | CANCELADA | Cancelar | `false`, instantánea intacta |
| TR-13 | REALIZADA | Confirmar | `false`, instantánea intacta |
| TR-14 | REALIZADA | Solicitar cambio | `false`, instantánea intacta |
| TR-15 | REALIZADA | Cancelar | `false`, instantánea intacta |

| ID | Operación | Fixture | Oráculo |
|---|---|---|---|
| OWN-01 | Confirmar | Cita propia de P2 | `true`, CONFIRMADA |
| OWN-02 | Confirmar | ID ausente | `false` |
| OWN-03 | Confirmar | Cita de P2 desde P1 | `false` |
| OWN-04 | Solicitar cambio | Cita propia de P2 | `true`, conserva motivo |
| OWN-05 | Solicitar cambio | ID ausente | `false` |
| OWN-06 | Solicitar cambio | Cita de P2 desde P1 | `false` |
| OWN-07 | Cancelar | Cita propia de P2 | `true`, CANCELADA |
| OWN-08 | Cancelar | ID ausente | `false` |
| OWN-09 | Cancelar | Cita de P2 desde P1 | `false` |

Para la cita propia de P1 se usan TR-01, TR-02 y TR-03. Para citas ajenas y ausentes comparar públicamente el mismo resultado y verificar cero escrituras. Ejecutar dos veces, en orden, la misma confirmación, solicitud y cancelación para comprobar TR-04, TR-08 y TR-12 sobre el resultado real de la primera operación.

## 4. Pairwise
Matriz de mutaciones con identidad de paciente válida y argumentos válidos. Una cita existente puede ser propia o ajena, estar en cualquiera de los cinco estados y ser vinculada o heredada. Para un ID ausente, estado y vínculo son `No aplica`. Las filas TR reutilizan los casos de transición con el tipo de vínculo indicado. Se comprueba ausencia de escrituras sobre la cita ajena y sobre una cita testigo en los casos de ID ausente.

| Caso | Operación | Titularidad | Estado inicial | Vínculo de la cita objetivo | Oráculo |
|---|---|---|---|---|---|
| TR-01 | Confirmar | Propia | PROGRAMADA | Vinculada | Oráculo de la transición |
| TR-02 | Solicitar cambio | Propia | PROGRAMADA | Heredada | Oráculo de la transición |
| TR-03 | Cancelar | Propia | PROGRAMADA | Vinculada | Oráculo de la transición |
| TR-04 | Confirmar | Propia | CONFIRMADA | Heredada | Oráculo de la transición |
| TR-05 | Solicitar cambio | Propia | CONFIRMADA | Vinculada | Oráculo de la transición |
| TR-06 | Cancelar | Propia | CONFIRMADA | Heredada | Oráculo de la transición |
| TR-07 | Confirmar | Propia | CAMBIO_SOLICITADO | Vinculada | Oráculo de la transición |
| TR-08 | Solicitar cambio | Propia | CAMBIO_SOLICITADO | Heredada | Oráculo de la transición |
| TR-09 | Cancelar | Propia | CAMBIO_SOLICITADO | Vinculada | Oráculo de la transición |
| TR-10 | Confirmar | Propia | CANCELADA | Heredada | Oráculo de la transición |
| TR-11 | Solicitar cambio | Propia | CANCELADA | Vinculada | Oráculo de la transición |
| TR-12 | Cancelar | Propia | CANCELADA | Heredada | Oráculo de la transición |
| TR-13 | Confirmar | Propia | REALIZADA | Vinculada | Oráculo de la transición |
| TR-14 | Solicitar cambio | Propia | REALIZADA | Heredada | Oráculo de la transición |
| TR-15 | Cancelar | Propia | REALIZADA | Vinculada | Oráculo de la transición |
| PW-01 | Confirmar | Ajena | PROGRAMADA | Vinculada | `false`, sin escrituras |
| PW-02 | Solicitar cambio | Ajena | CONFIRMADA | Heredada | `false`, sin escrituras |
| PW-03 | Cancelar | Ajena | CAMBIO_SOLICITADO | Vinculada | `false`, sin escrituras |
| PW-04 | Confirmar | Ajena | CANCELADA | Heredada | `false`, sin escrituras |
| PW-05 | Solicitar cambio | Ajena | REALIZADA | Vinculada | `false`, sin escrituras |
| PW-06 | Confirmar | Ausente | No aplica | No aplica | `false`, sin escrituras |
| PW-07 | Solicitar cambio | Ausente | No aplica | No aplica | `false`, sin escrituras |
| PW-08 | Cancelar | Ausente | No aplica | No aplica | `false`, sin escrituras |

| Par de factores | Universo aplicable | Pares cubiertos |
|---|---:|---:|
| Operación × titularidad | 3 × 3 | 9/9 |
| Operación × estado | 3 × (5 + 1) | 18/18 |
| Operación × vínculo | 3 × (2 + 1) | 9/9 |
| Titularidad × estado | 2 × 5 + 1 | 11/11 |
| Titularidad × vínculo | 2 × 2 + 1 | 5/5 |
| Estado × vínculo | 5 × 2 + 1 | 11/11 |
| **Total** | **63** | **63/63** |

Para reproducir la comprobación, generar las 63 combinaciones completas válidas: las 60 del producto de operación, titularidad existente, estado y vínculo, más las tres operaciones sobre cita ausente. Proyectar ese universo y las 23 filas seleccionadas sobre cada par de columnas y comparar los conjuntos. En JUnit, leer las filas de la misma fuente que parametriza la ejecución. El nivel `No aplica` representa ausencia del objetivo y nunca describe una cita testigo. Los casos INT-03 e INT-05 verifican por separado los efectos completos de cancelar una cita vinculada y una heredada. Identidad, argumentos inválidos, concurrencia y fallos se cubren en sus propias tablas.

## 5. Identidad, autorización y motivo

| ID | Escenario | Oráculo |
|---|---|---|
| AUT-01 | Autenticación válida de P1 y P2 en sesiones distintas. Consultar y modificar mediante el contrato público | Cada llamada se ejecuta con el DNI verificado y rol PACIENTE de su sesión. El resultado solo afecta a la cita de esa sesión |
| AUT-02 | Llamar sin sesión | Acceso denegado en consulta y las tres mutaciones; cero accesos al repositorio de citas |
| AUT-03 | Referencia opaca desconocida, alterada o caducada si hay expiración | Misma denegación que AUT-02 |
| AUT-04 | Cerrar sesión y reutilizar la referencia | Las llamadas posteriores a la revocación se deniegan |
| AUT-05 | Sesión válida con rol médico, administrativo o administrador | Denegación, con una ejecución por rol y operación |
| AUT-06 | Intentar sustituir identidad usando datos de cliente o el ID conocido de P2 | El adaptador conserva la identidad P1; la cita ajena devuelve `false` |
| AUT-07 | Intercalar llamadas de dos sesiones en el mismo servidor | Sin contaminación de DNI, rol o resultados entre sesiones |
| AUT-08 | Credenciales inválidas o fallo del proveedor SSO | No se emite referencia de sesión |
| MOT-01 | Solicitar cambio desde PROGRAMADA y CONFIRMADA, releer tras la escritura y copiar | Motivo íntegro, fecha y vínculos intactos |
| MOT-02 | Solicitar otro cambio de una cita en CAMBIO_SOLICITADO | `false` y motivo original conservado |
| MOT-03 | Fallar una reprogramación con la petición pendiente | Mantiene el motivo hasta que se complete la resolución |
| MOT-04 | Resolver por reprogramación o cancelación exitosa | Retira el motivo pendiente en la misma operación; el DTO de CU13 conserva su forma |
| MOT-05 | Releer una cita legada en CAMBIO_SOLICITADO sin motivo | Consulta válida y resolución compatible con sus vínculos; no se inventa el motivo |
| MOT-06 | Consultar motivo mediante la futura operación administrativa autorizada | Solo se entrega el motivo pendiente al administrativo autorizado; probar ausencia y denegación |

AUT-01 a AUT-08 requieren el mecanismo de sesión real del servidor para acreditar autenticación y aislamiento. El proveedor SSO externo puede ser un doble. Las pruebas unitarias del adaptador con `IdentidadPaciente` inyectada verifican delegación y control de frontera. Para sesión ausente, inválida, revocada o rol incorrecto, ejecutar las cuatro operaciones y comprobar que el adaptador no invoca el servicio interno. Incluir argumentos inválidos en una llamada no autorizada para comprobar que la denegación precede a la validación funcional.

## 6. Integración y regresión

| ID | Preparación y acción | Oráculo |
|---|---|---|
| INT-01 | Alta CU12, solicitud CU06 y hueco CU14. Asignar con CU13 y consultar con CU01 | Mismo ID, tipo, fecha y estado PROGRAMADA; sin datos de otra persona |
| INT-02 | Confirmar y pedir cambio con CU01. Leer desde CU13 y reprogramar a un hueco distinto | CU13 observa ambos estados. CU01 observa mismo ID, fecha nueva, estado PROGRAMADA; origen libre, destino ocupado, solicitud CITADA y motivo retirado |
| INT-03 | Cancelar en CU01 una cita vinculada desde PROGRAMADA, CONFIRMADA y CAMBIO_SOLICITADO | CU13 y CU01 observan el histórico CANCELADA con el mismo ID, fecha y vínculos; la consulta de pendientes de CU13 ve la solicitud que creó CU06 en PENDIENTE_CITACION; CU14 ve el hueco DISPONIBLE sin asociación; desaparece cualquier motivo pendiente |
| INT-04 | Cancelar desde CU13 una cita confirmada o con cambio solicitado | CU01 observa CANCELADA; se conservan los resultados y errores existentes de CU13 |
| INT-05 | Consultar, confirmar, solicitar cambio y cancelar cita heredada sin vínculos | Histórico CANCELADA con el mismo ID; cero escrituras en solicitudes y agendas; CU13 conserva su rechazo a modificarla |
| INT-06 | Tras cancelar, volver a asignar la misma solicitud con CU13 | ID nuevo PROGRAMADA; el ID anterior sigue CANCELADA y el nuevo hueco queda asociado a la cita nueva |
| INT-07 | Inactivar por CU12 y ejercer los flujos de CU01 antes y durante la baja | Aplicar la decisión transversal pendiente; comprobar que la autorización y las asociaciones siguen siendo coherentes |
| REG-01 | Ejecutar reactor completo y suites de CU13 servidor; probar vía `GestionCitasAdministrativas` los rechazos sobre ID ausente, cita terminal o heredada, incoherencia interna y fallo de escritura | Mantener firmas, campos de `CitaDto`, `IllegalArgumentException` en rechazos funcionales e `IllegalStateException` en fallos internos. Conservar el resto de oráculos de [CU13 servidor](CU13-casos-prueba.md) |
| REG-02 | Ejecutar las suites existentes y repetir en el cliente CU13 la consulta y el refresco tras solicitar cambio y cancelar desde CU01 en la composición conjunta | El cliente existente muestra CAMBIO_SOLICITADO y CANCELADA en su tabla, sin requerir el motivo ni nuevos campos. Conservar navegación, refresco, histórico, asincronía y errores según [CU13 cliente](CU13-casos-prueba-cliente.md) |
| REG-03 | Ejercitar la fábrica y constructor existentes y la fábrica conjunta. Abrir dos sesiones de paciente sobre una composición conjunta y otra composición independiente | Firmas y accesores previos operativos. Las sesiones de la composición conjunta comparten las citas con CU13, con filtrado por DNI; la segunda composición queda aislada. CU06, CU12 y CU14 conservan sus contratos |

## 7. Concurrencia y restauración

El almacén instrumentado detiene al primer hilo dentro de la escritura con un latch. Antes de liberarlo, `ConcurrenciaCitasPacienteTest` comprueba mediante `ThreadMXBean` que cada competidor está en `BLOCKED`, que espera el monitor esperado y que su propietario es el primer hilo. La prueba identifica el monitor por clase e identidad y usa un plazo acotado de observación. En todos los caminos libera el latch en `finally`, interrumpe el ejecutor y comprueba su terminación con plazo. Probar ambos órdenes cuando cambie el oráculo. Las escrituras pueden fallar antes o después de mutar el almacén. Inyectar ambos modos por punto de fallo y verificar las instantáneas al terminar y la posibilidad de reintentar.

| ID | Escenario | Oráculo |
|---|---|---|
| CC-01 | Dos cancelaciones CU01 de la misma cita | Una devuelve `true` y la otra `false`; hueco y solicitud se actualizan una vez |
| CC-02 | Cancelación CU01 y reprogramación CU13 | Si cancela primero, CU13 rechaza. Si reprograma primero, CU01 cancela sobre el nuevo hueco; ambos quedan libres |
| CC-03 | Petición de cambio CU01 y cancelación CU13 | Si se solicita primero, cancelar retira el motivo. Si se cancela primero, la solicitud devuelve `false` |
| CC-04 | Cancelaciones CU01 y CU13 simultáneas | Una gana; la respuesta de la perdedora conserva su contrato. Sin bloqueo ni cambios parciales |
| CC-05 | Mutación de cita ajena con otra operación concurrente | Titularidad se comprueba bajo monitor, tras leer la cita vigente; cero escrituras desde la llamada ajena |
| CC-06 | Pausar una cancelación tras guardar la cita. Iniciar consultas de CU01, CU13 y CU14 y, en una variante, un alta de solicitud CU06 para otra prueba | Los accesos que comparten los monitores afectados esperan a la liberación. Las lecturas observan el estado confirmado o restaurado y el alta CU06 queda registrada una sola vez. Las consultas separadas no forman una transacción global |
| CC-07 | Confirmar en CU01 mientras CU13 reprograma la misma cita inicialmente PROGRAMADA | Si confirma primero, CU13 vuelve a PROGRAMADA. Si reprograma primero, la confirmación deja CONFIRMADA. En ambos órdenes quedan fecha y hueco nuevos y el origen libre |
| CC-08 | Solicitar cambio en CU01 mientras CU13 reprograma la misma cita inicialmente PROGRAMADA | Si se solicita primero, CU13 resuelve y retira el motivo. Si se reprograma primero, CU01 deja CAMBIO_SOLICITADO con motivo y conserva el nuevo hueco y la nueva fecha |
| CC-09 | Dos solicitudes de cambio de la misma cita con motivos distintos | Una devuelve `true` y la otra `false`; queda el motivo ganador, sin cambios de fecha ni hueco |
| FAL-01 | Fallo al guardar la cita durante cancelación vinculada | Se restauran cita, incluido motivo, solicitud y hueco; error técnico |
| FAL-02 | Fallo al guardar la solicitud tras guardar la cita | Mismo oráculo |
| FAL-03 | Fallo al guardar el hueco tras guardar cita y solicitud | Mismo oráculo |
| FAL-04 | Fallo al guardar confirmación o solicitud de cambio | Se restaura íntegramente la cita; agendas y solicitudes quedan intactas |
| FAL-05 | Fallo al guardar cancelación heredada | Se restaura la cita sin tocar agendas ni solicitudes |
| FAL-06 | Solicitud vinculada ausente, en otro estado o de otro paciente | Error técnico sin escrituras, una variante por incoherencia |
| FAL-07 | Hueco ausente, en otro estado o asignado a otra cita | Error técnico sin escrituras, una variante por incoherencia |
| FAL-08 | Fallo al guardar la cita reprogramada, liberar el hueco de origen u ocupar el destino; una variante por punto y momento | Se conservan el motivo, estado, vínculos y fecha anteriores y se restauran ambos huecos. La solicitud sigue CITADA. Un reintento exitoso retira el motivo |

## 8. Trazabilidad de las 51 pruebas históricas

Los nombres corresponden a `CitaTest` y `GestionCitasPacienteMockTest` en la referencia histórica `c353c8f` de #82. Las 17 comprobaciones del modelo conservan sus aserciones originales, identificadas por su posición como MOD-01 a MOD-17. Las 34 del piloto se trasladan a escenarios sobre el servicio real. Las validaciones combinadas mantienen el oráculo de entrada inválida, con el detalle del mensaje fuera del contrato público. Los casos nuevos de copia y vínculos incorporados por CU13 entran en REG-01.

En OWN-01, OWN-04 y OWN-07, la prueba del servicio real relee la cita del segundo paciente y comprueba el estado persistido, además del resultado de la operación. También verifica el motivo guardado al pedir el cambio y su ausencia en las otras dos operaciones. El mock y su suite se conservan exclusivamente como piloto histórico conforme a D-0011. Las reglas simplificadas del mock pertenecen al piloto. Las pruebas sobre el servicio real y sus repositorios compartidos son la referencia funcional de CU01.

| Suite | Prueba histórica | Caso de destino o complemento |
|---|---|---|
| Cita | `creaCitaValida` | MOD-01 |
| Cita | `rechazaIdNulo` | MOD-02 |
| Cita | `rechazaIdVacio` | MOD-03 |
| Cita | `rechazaIdEnBlanco` | MOD-04 |
| Cita | `rechazaDniNulo` | MOD-05 |
| Cita | `rechazaDniVacio` | MOD-06 |
| Cita | `rechazaDniEnBlanco` | MOD-07 |
| Cita | `rechazaFechaNula` | MOD-08 |
| Cita | `rechazaTipoNulo` | MOD-09 |
| Cita | `rechazaTipoVacio` | MOD-10 |
| Cita | `rechazaTipoEnBlanco` | MOD-11 |
| Cita | `rechazaParametrosInvalidosCombinados` | MOD-12 |
| Cita | `cambiaEstadoAConfirmada` | MOD-13, TR-01 |
| Cita | `cambiaEstadoACambioSolicitado` | MOD-14, TR-02, TR-05 |
| Cita | `cambiaEstadoACancelada` | MOD-15, TR-03, TR-06, TR-09 |
| Cita | `cambiaEstadoARealizada` | MOD-16, TR-13 a TR-15 |
| Cita | `rechazaEstadoNulo` | MOD-17 |
| Mock | `pacienteRecuperaSusCitas` | CON-01 |
| Mock | `segundoPacienteRecuperaSuCita` | CON-02 |
| Mock | `pacienteSinCitasRecibeListaVacia` | CON-03 |
| Mock | `rechazaConsultarDniNulo` | VAL-01 |
| Mock | `rechazaConsultarDniVacio` | VAL-02 |
| Mock | `rechazaConsultarDniEnBlanco` | VAL-03 |
| Mock | `confirmaCitaExistentePrimerPaciente` | TR-01 |
| Mock | `confirmaCitaExistenteSegundoPaciente` | OWN-01 |
| Mock | `confirmaCitaInexistente` | OWN-02 |
| Mock | `confirmaCitaDeOtroPaciente` | OWN-03 |
| Mock | `rechazaConfirmarDniNulo` | VAL-04 |
| Mock | `rechazaConfirmarIdNulo` | VAL-07 |
| Mock | `rechazaConfirmarDniVacio` | VAL-05 |
| Mock | `rechazaConfirmarIdEnBlanco` | VAL-09 |
| Mock | `rechazaConfirmarParametrosInvalidosCombinados` | VAL-13 |
| Mock | `solicitaCambioPrimerPaciente` | TR-02 |
| Mock | `solicitaCambioSegundoPaciente` | OWN-04 |
| Mock | `solicitaCambioCitaInexistente` | OWN-05 |
| Mock | `solicitaCambioCitaDeOtroPaciente` | OWN-06 |
| Mock | `rechazaCambioDniNulo` | VAL-04 |
| Mock | `rechazaCambioIdNulo` | VAL-07 |
| Mock | `rechazaCambioMotivoNulo` | VAL-10 |
| Mock | `rechazaCambioMotivoVacio` | VAL-11 |
| Mock | `rechazaCambioMotivoEnBlanco` | VAL-12 |
| Mock | `rechazaCambioParametrosInvalidosCombinados` | VAL-14 |
| Mock | `cancelaCitaPrimerPaciente` | TR-03 |
| Mock | `cancelaCitaSegundoPaciente` | OWN-07 |
| Mock | `cancelaCitaInexistente` | OWN-08 |
| Mock | `cancelaCitaDeOtroPaciente` | OWN-09 |
| Mock | `rechazaCancelarDniNulo` | VAL-04 |
| Mock | `rechazaCancelarIdNulo` | VAL-07 |
| Mock | `rechazaCancelarDniVacio` | VAL-05 |
| Mock | `rechazaCancelarIdEnBlanco` | VAL-09 |
| Mock | `rechazaCancelarParametrosInvalidosCombinados` | VAL-15 |

## 9. Sesión del servidor y acuerdos transversales

### Propuesta de decisión arquitectónica para ratificación

**Contexto.** CU00 autentica y devuelve el rol. CU01 necesita vincular ese resultado a un DNI de paciente verificable en cada llamada, con control del ciclo de vida por el servidor y compatibilidad con los consumidores actuales.

1. **Apertura compatible con CU00.** Adoptar `GestionSesiones` con `abrirSesion(dni, contraseña)` y `cerrarSesion(referencia)`, conservando `AutenticacionSSO.autenticar(dni, contraseña): Rol`. La apertura delega en el servicio de CU00 y su proveedor SSO. Las credenciales rechazadas producen un resultado vacío. Las entradas inválidas y la indisponibilidad conservan su tratamiento en CU00. Tras el éxito, se asocia el DNI validado al rol devuelto por SSO. Antes de integrar un proveedor que admita alias, debe acordarse cómo obtener de él el DNI canónico.
2. **Referencia opaca y estado de servidor.** Usar `SecureRandom` con 256 bits y guardar la huella SHA-256 como clave. La entrada contiene principal, creación y última actividad. El DTO devuelve referencia y rol de presentación. Las contraseñas y las referencias en claro quedan fuera del registro y de los logs. Aplicar ambos plazos configurables mediante una fuente monotónica inyectable, `System.nanoTime` en producción. `Clock` solo aporta fechas de registro. La actividad se actualiza al admitir una llamada, sin alterar la creación. Se compara la diferencia de contadores como un intervalo sin signo, sin sumar plazos al contador. La configuración admite duraciones positivas representables en un `long` de nanosegundos y rechaza las que exceden ese rango.
3. **Resolución por operación.** La composición crea un contrato `CitasPaciente` ligado a la referencia en la misma JVM. En cada llamada el puerto `IdentidadPaciente` consulta el registro. El servicio resuelve `Principal(dni, rol)` y admite solo sesiones vigentes de rol `PACIENTE`. El adaptador conserva su comprobación de rol y el servicio de citas comprueba la titularidad con los monitores de citación. La fábrica de paciente recibe exclusivamente la referencia. El proveedor de identidad queda construido por el servidor.
4. **Cierre y operaciones en curso.** El cierre elimina o revoca atómicamente la entrada y el cliente descarta la referencia. Repetir el cierre es idempotente. La admisión y la revocación se ordenan sobre la misma entrada de sesión. La admisión entrega una instantánea del principal y libera cualquier exclusión del registro antes de que el servicio tome los monitores de citación. Propuesta de resolución de la carrera: una operación admitida antes de expirar o revocar puede terminar con esa instantánea, incluida su restauración ante fallo. Si gana la revocación o la referencia ya está expirada al comprobarla, se deniega la operación antes de tocar repositorios. El cierre no espera la finalización de operaciones ya admitidas.

**Consecuencias.** El registro es local y sus sesiones se pierden al reiniciar. El servidor elimina referencias expiradas al resolverlas y retira las expiradas del registro al abrir nuevas sesiones. Publicar este flujo entre procesos requeriría decidir el transporte y su protección. La implementación actual cubre la composición en una JVM. Los plazos de 30 minutos y 8 horas y la política sobre operaciones en curso quedan pendientes de ratificación. Esta propuesta queda registrada aquí sin actualizar `DECISIONS.md`.

| Pruebas necesarias | Evidencia esperada |
|---|---|
| AUT-01, AUT-06, AUT-07 y AUT-08 | Dos sesiones quedan ligadas a sus DNI y roles de SSO. Probar intentos de aportar otra identidad, credenciales incorrectas y caída del proveedor. Datos ajenos y sesiones cruzadas quedan inaccesibles. |
| AUT-02, AUT-03, AUT-04 y AUT-05 | Denegación en las cuatro operaciones con referencia ausente, desconocida, alterada, expirada o revocada, y rol incorrecto. Avanzar el contador monotónico a ambos lados de los límites absoluto y de inactividad. Cerrar dos veces y reutilizar el proxy o referencia anterior. |
| Admisión concurrente con expiración o cierre | Forzar ambos órdenes mediante barreras. Si se admitió primero, comprobar finalización normal o restauración ante fallo. Si expiró o se revocó primero, comprobar cero accesos al servicio de citas. |
| Compatibilidad de CU00 y clientes existentes | Ejecutar sus suites sin cambios de contrato. Verificar resultado de login por rol y que un cliente existente no necesita manejar referencias de sesión. |

### Casos para la integración autenticada en una JVM

Las pruebas usan `AutenticacionSSOService`, el registro de sesiones y los adaptadores reales. El único doble de autenticación es `ProveedorSSO`, con credenciales distintas por usuario y rol. Las pruebas temporales controlan por separado el contador monotónico y el `Clock` de pared. No usan pausas para simular los plazos. La política candidata es de 30 minutos de inactividad y 8 horas de vida absoluta, ambas configurables. Una sesión expira al alcanzar cualquiera de esos límites.

| ID | Preparación y acción | Oráculo |
|---|---|---|
| SES-01 · AUT-01/08 | Abrir con credenciales válidas, incorrectas, en blanco y con el proveedor indisponible | Solo credenciales válidas obtienen referencia y rol. El proveedor recibe una única petición por intento con entradas válidas. |
| SES-02 · AUT-01/07 | Abrir varias sesiones con CU00, incluso dos para el mismo paciente, y otra de distinto rol | Referencias opacas distintas. Cada sesión resuelve el DNI y rol validados y la representación del DTO no muestra la referencia. |
| SES-03 · AUT-02/03 | Invocar las cuatro operaciones con referencia nula, mal formada, desconocida o alterada | Denegación antes del servicio de citas, también con argumentos de operación inválidos. Cubre el nivel Each-Use de referencia inválida. |
| SES-04 · AUT-03 | Comparar justo antes, en y después de cada límite, en sesiones independientes. Mantener actividad para probar aisladamente el límite absoluto | Antes se admite. En el límite y después se deniega. La actividad no cambia la fecha de creación. |
| SES-05 | Operar antes de vencer por inactividad, avanzar desde la última admisión y volver a operar | Solo la admisión válida actualiza actividad. Una sesión expirada permanece denegada en llamadas posteriores. |
| SES-06 · AUT-04 | Cerrar dos veces, conservar el contrato ya obtenido y volver a invocar con la referencia revocada | Cierre idempotente. Se deniegan las peticiones nuevas tanto en el contrato existente como en uno recién obtenido. Otra sesión del mismo paciente conserva su vigencia. |
| SES-07 · AUT-05/06/07 | Usar los roles no pacientes, y dos sesiones de pacientes distintos con citas en la misma composición | Rol incorrecto denegado. Cada paciente ve exclusivamente sus citas. Mutar una cita ajena devuelve `false` sin escrituras. La API de paciente recibe solo la referencia, nunca un principal, DNI ni rol. |
| SES-08 | Detener una mutación admitida en la escritura. Revocar la sesión o avanzar el contador monotónico hasta expirar. Llamar de nuevo antes de liberar la escritura | La nueva petición se deniega antes de intentar adquirir los monitores de citación. La operación ya admitida termina y mantiene el resultado coherente. |
| SES-09 · INT-01 a INT-06, REG-01 a REG-03 | Alta, solicitud y agenda por los contratos existentes. Abrir la sesión vía CU00, operar en CU01 y observar desde CU13, y a la inversa | Misma cita e histórico y coherencia de solicitud y hueco. Se conserva el contrato administrativo, incluido el cliente Swing de CU13. |
| SES-10 | Adelantar y retroceder un día el reloj de pared. Variar por separado el contador para alcanzar el límite absoluto o el de inactividad | El salto de pared conserva la vigencia. Antes del límite se admite. Al alcanzarlo se deniega, aunque el reloj siga alterado. |
| SES-11 | Revocar y después adelantar o retroceder el reloj de pared | Se deniega la referencia revocada tanto en el contrato previo como en uno recién obtenido. |
| SES-12 | Cruzar de `Long.MAX_VALUE` a `Long.MIN_VALUE` en el contador durante una sesión | La diferencia sigue permitiendo una llamada justo antes del plazo y deniega al alcanzarlo. |
| SES-13 | Configurar cada uno de los dos plazos con una duración superior al rango de `long` en nanosegundos | Error explícito de configuración, sin truncar el plazo. |

Se conservan las 23 filas Pairwise de las mutaciones, los 63 pares aplicables y las 51 pruebas históricas. Las nuevas pruebas cubren la admisión autenticada y no amplían la matriz de estados de citas.

La propuesta conserva los componentes del record `ComposicionCitasAdministrativas`, su constructor, sus accesores y la firma de `enMemoria`. Una fábrica conjunta adicional devuelve la composición administrativa y un punto de creación de contratos de paciente ligados a sus sesiones. Ambas fábricas reutilizan el ensamblaje de repositorios. La conjunta crea una sola instancia de cada almacén y suministra las mismas referencias a ambos servicios. `OperacionesCitas` comprueba titularidad dentro de la sección crítica, antes de modificar. La cancelación mantiene los vínculos históricos y los estados de solicitud y hueco cambian juntos. Con ambos vínculos ausentes, CU01 puede cancelar solo la cita y CU13 mantiene su rechazo anterior.

Propuesta para el motivo: persistirlo en la propia `Cita` como dato opcional de la petición pendiente y copiarlo junto con el estado. Retirarlo al confirmar la resolución por reprogramación o cancelación. Para el administrativo, la opción compatible es una consulta adicional en un contrato separado, con autorización de servidor, que devuelva solo el motivo pendiente de la cita consultada. El cliente y el contrato actuales de CU13 mantienen sus firmas. Falta acordar esa exposición, permisos, conservación posterior y si se admite una resolución administrativa adicional.

Acordar con CU00 la ratificación de la política y el eventual transporte entre procesos. Acordar con CU06 si se reutilizará más adelante el contexto autenticado común, conservando su contrato durante este trabajo. Con CU12, decidir si la baja invalida sesiones, si permite consultar histórico o cancelar citas propias y cómo serializar la baja frente a confirmación, solicitud de cambio, cancelación y reprogramación. INT-07 queda condicionado a esa decisión. MOT-06 queda condicionado al acuerdo con CU13.

## 10. Criterios de ejecución

La referencia documentada es de **1.363 pruebas superadas**, 466 de cliente y 897 de servidor. El servidor registró **94,72 % de líneas** y **88,66 % de ramas**. Son datos de [CU13 cliente](CU13-casos-prueba-cliente.md), no resultados de este diseño. Para la futura ejecución de CU01, registrar `mvn clean verify`, los recuentos de Surefire, JaCoCo por módulo y los resultados de la matriz. Comprobar **más del 80 % de líneas** como objetivo del plan y **al menos el 65 % de ramas**. Verificar duplicación **inferior al 3 %**. PMD CPD es la medición local documentada en CU13. SonarQube es la comprobación prevista por el plan y requiere evidencia propia. Trazar la aceptación a RF01 y #82 y conservar por separado la evidencia de regresión de CU13.

## 11. Implementación del servidor y alcance de las pruebas

| Suite | Escenarios trazados |
|---|---|
| `CitaTest` y `GestionCitasPacienteMockTest` | Conservan las 51 pruebas históricas de §8. Se ejecutan como regresión del modelo y del piloto. |
| `GestionCitasPacienteServiceTest` | CON, VAL, TR, OWN y PW. Las 23 filas de la matriz se usan como parámetros y como entrada para verificar los 63 pares. Comprueba motivo, citas heredadas, rechazos sin escrituras y FAL-01 a FAL-08. |
| `CitasPacienteAdaptadorTest` | Identidad inyectada, autorización por rol, ausencia de sesión, validación del DNI del contexto antes de delegar y proyección del DTO. La desaparición de la identidad se simula cambiando la respuesta del puerto. |
| `ConcurrenciaCitasPacienteTest` | CC-01 a CC-09. Cruza órdenes de escritura y verifica lecturas y alta CU06 durante cancelación confirmada o restaurada. |
| `ServicioSesionesTest` | SES-01 a SES-08 y SES-10 a SES-13, usando los servicios internos reales y un doble del proveedor externo. |
| `GestionCitasPacienteIntegracionTest` | SES-07 y SES-09. INT-01 a INT-04 e INT-06 con apertura real a través de CU00 y los contratos de CU01, CU06, CU12, CU13 y CU14. REG-03 conserva la fábrica y el constructor anteriores y compara instancias de composición. INT-05 se ejercita en las pruebas del servicio y la regresión del servidor CU13. |
| Suites existentes de CU13 y `GestionCitasClienteCu13IntegracionTest` | REG-01 y REG-02. El cliente administrativo existente consulta el cambio solicitado y la cancelación llevados a cabo por CU01. |

El puerto `IdentidadPaciente` delega en `ServicioSesiones` mediante el ensamblaje real. Las pruebas unitarias del adaptador con identidad inyectada siguen siendo pruebas aisladas. Los casos SES y la integración CU00–CU01 abren y revocan sesiones reales del servidor en la misma JVM. SES-03 y SES-06 verifican los dos niveles Each-Use pendientes, referencia inválida y revocada, y completan los **42/42 niveles** del diseño. La matriz Pairwise de citas conserva **23 filas ejecutadas y 63/63 pares aplicables**.

El motivo pendiente se conserva en las copias de `Cita` y se elimina al completar la reprogramación o cancelación. Los contratos públicos de CU01 y CU13 mantienen el motivo fuera de sus DTO. MOT-06 e INT-07 siguen condicionados a los acuerdos sobre consulta administrativa y baja de paciente, respectivamente.

La verificación del 04/12/2026 ejecutó `mvn -o -Djava.awt.headless=true clean verify` con Java 21.0.4, Maven 3.10.0 y el resolver configurado sin bloqueo de archivo para leer la caché en modo offline. Surefire registró **1.442 ejecuciones superadas**, 466 en cliente y 976 en servidor, con cero fallos, errores u omisiones. Las 79 ejecuciones adicionales incluyen la regresión cruzada del cliente administrativo.

JaCoCo registró **96,10 % de líneas y 85,28 % de ramas** en cliente y **95,04 % y 89,06 %** en servidor. Servicio de paciente y adaptador alcanzaron **38/38 líneas y 14/14 ramas**. Al incluir `Cita`, `OperacionesCitas` y la composición con sus clases anidadas, el grupo cubrió **174/180 líneas y 93/100 ramas** durante el reactor completo. Contratos carece de suite y de informe propio.

PMD CPD 3.26.0 no pudo resolverse en modo offline porque el plugin no estaba en la caché. Los valores históricos de duplicación no se trasladan a este cambio. SonarQube sigue sin evidencia de esta ejecución.

La repetición de `mvn -o -Djava.awt.headless=true clean verify` tras corregir los hallazgos de la auditoría mantuvo las **1.442 ejecuciones superadas** y los mismos contadores de cobertura. Surefire registró 15 ejecuciones de `ConcurrenciaCitasPacienteTest` y 48 de `GestionCitasPacienteServiceTest`. Se reforzaron las comprobaciones en invocaciones existentes, por lo que el recuento no varió.

Tras arrancar la infraestructura de sesiones, `mvn -o -Djava.awt.headless=true clean verify` completó **1.458 ejecuciones**, 466 en cliente y 992 en servidor, con cero fallos, errores u omisiones. La diferencia de 16 corresponde a `ServicioSesionesTest`. Las pruebas de integración de CU01 y del Swing de CU13 conservan sus recuentos y abren las sesiones de paciente a través de CU00.

JaCoCo registró **96,10 % de líneas y 85,28 % de ramas** en cliente y **95,05 % y 89,03 %** en servidor. Servicio de citas del paciente y adaptador mantienen **38/38 líneas y 14/14 ramas**. `ServicioSesiones` y su registro anidado cubren **54/57 líneas y 23/26 ramas**. El grupo de CU01 incluyendo las clases compartidas, la composición y las sesiones cubre **235/244 líneas y 116/126 ramas**. Contratos carece de informe propio.

Tras corregir la expiración, `mvn -o -Djava.awt.headless=true clean verify` terminó con **1.466 ejecuciones superadas**, 466 de cliente y 1.000 de servidor, con cero fallos, errores u omisiones. Las ocho ejecuciones adicionales corresponden a SES-10 a SES-13. El servidor alcanzó **95,08 % de líneas y 89,03 % de ramas**. `ServicioSesiones` y su clase anidada cubrieron **61/64 líneas y 23/26 ramas**. El servicio de citas de paciente y su adaptador mantuvieron **100 %** en ambas métricas.

## 12. Verificación definitiva del servidor con las nuevas versiones

El 04/12/2026, `mvn -o -Djava.awt.headless=true clean verify` terminó con `BUILD SUCCESS` en Java 21.0.4 y Maven 3.10.0. Se ejecutó en modo offline con `MAVEN_OPTS=-Daether.syncContext.named.factory=noop` para leer la caché Maven del entorno sin usar sus archivos de bloqueo.

| Artefacto | Versión efectiva | Surefire | JaCoCo líneas | JaCoCo ramas |
|---|---|---:|---:|---:|
| Padre | `0.1.0-SNAPSHOT` | — | — | — |
| Contratos | `0.2.0-SNAPSHOT` | Sin suite propia | — | — |
| Cliente | `1.7.0-SNAPSHOT` | 466 | 2.315/2.409 (96,10 %) | 643/754 (85,28 %) |
| Servidor | `1.2.0-SNAPSHOT` | 1.000 | 1.083/1.139 (95,08 %) | 487/547 (89,03 %) |

Surefire registró **1.466 pruebas superadas** con **0 fallos, 0 errores y 0 omisiones**. Se mantiene la referencia anterior. La suite de sesiones ejecutó 24 casos. JaCoCo registró 38/38 líneas y 14/14 ramas en el servicio de citas de paciente y su adaptador, y 61/64 líneas y 23/26 ramas en el servicio de sesiones y su clase anidada. La trazabilidad cubre **42/42 niveles Each-Use**. Se ejecutaron las **23 filas Pairwise** y pasó la comprobación de **63/63 pares aplicables**.

El servidor incrementa la versión menor por incorporar sesiones autenticadas. El incremento independiente de contratos y la propuesta **D-0014** quedan pendientes de ratificación. La release objetivo del producto se mantiene en `v0.2.0`.

- **Duplicación.** El intento de ejecutar PMD CPD 3.26.0 con el procedimiento de CU13 falló porque el plugin no estaba en la caché Maven. La conexión a Maven Central falló a través del proxy del entorno. Quedan pendientes los valores de duplicación de cliente, servidor y contratos y la comprobación mediante SonarQube.
- **Diagramas.** La comprobación estructural de los siete bloques PlantUML pasó. La validación con el motor y el renderizado quedan pendientes. No se encontró una instalación local y falló la conexión mediante el proxy al sitio oficial de PlantUML y a sus releases oficiales.
- **Alcance.** La autenticación y la persistencia se verificaron en una JVM. Siguen pendientes los acuerdos sobre bajas de CU12 y acceso administrativo al motivo, así como la implementación del cliente CU01. La revisión independiente y la CI del eventual PR están por realizar.
