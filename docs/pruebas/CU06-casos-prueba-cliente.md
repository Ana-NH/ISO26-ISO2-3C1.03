# Diseño de pruebas del cliente de CU06

## Objetivo y alcance

Verificar RF06 en la vista Swing y el controlador, desde la entrada de datos
hasta la presentación de la respuesta del contrato compartido. Se usan la vista
y el controlador reales, una referencia de sesión controlada y un doble del
contrato. Las interacciones Swing se ejecutan en el EDT y sin ventanas.

## Parámetros y matrices

En Each-Use, V significa texto válido para presentación, E vacío y B solo
espacios. U, P y O representan URGENTE, PREFERENTE y ORDINARIO. La ausencia de
prioridad se representa con N. La matriz parte de una sesión médica vigente.

| Caso | DNI | Código | Indicación | Justificación | Prioridad | Esperado |
|---|---|---|---|---|---|---|
| EU-00 / PW-01 | V | V | V | V | U | Una llamada |
| EU-01 | E | V | V | V | U | Validación local |
| EU-02 | B | V | V | V | U | Validación local |
| EU-03 | V | E | V | V | U | Validación local |
| EU-04 | V | B | V | V | U | Validación local |
| EU-05 | V | V | E | V | U | Validación local |
| EU-06 | V | V | B | V | U | Validación local |
| EU-07 | V | V | V | E | U | Validación local |
| EU-08 | V | V | V | B | U | Validación local |
| EU-09 | V | V | V | V | N | Validación local |
| EU-10 / PW-03 | V | V | V | V | P | Una llamada |
| EU-11 / PW-05 | V | V | V | V | O | Una llamada |

Cada categoría aparece en su columna. Cada fila inválida altera un solo
parámetro, conserva el borrador y realiza cero llamadas.

| Each-Use de acceso con datos completos | Esperado |
|---|---|
| Sesión médica vigente / PW-01 | Una llamada |
| Sin sesión | Cero llamadas y mensaje de acceso |
| PACIENTE | Cero llamadas y mensaje de acceso |
| ADMINISTRATIVO | Cero llamadas y mensaje de acceso |
| ADMINISTRADOR | Cero llamadas y mensaje de acceso |
| Otra instancia de MEDICO después de activar | Cero llamadas y mensaje de acceso |

Pairwise usa dos niveles por campo textual, 0 para texto simple y 1 para el
mismo texto rodeado de espacios. Ambos pasan la validación de presencia del
cliente. El doble confirma el envío para comprobar que el DTO conserva el
contenido exacto. Los espacios u otros datos del escenario no implican
aceptación por el servidor real.

| Fila | DNI | Código | Indicación | Justificación | Prioridad |
|---|---|---|---|---|---|
| PW-01 | 0 | 0 | 0 | 0 | U |
| PW-02 | 1 | 1 | 1 | 1 | U |
| PW-03 | 0 | 0 | 1 | 1 | P |
| PW-04 | 1 | 1 | 0 | 0 | P |
| PW-05 | 0 | 1 | 0 | 1 | O |
| PW-06 | 1 | 0 | 1 | 0 | O |

El verificador compara los pares observados con el producto cartesiano de
cada pareja de columnas. Espera 24 pares entre campos de texto y 24 entre
texto y prioridad, 48 en total. Esta cobertura combinatoria es independiente
de JaCoCo.

## Casos funcionales y de ciclo de vida

| Caso | Estímulo | Resultado esperado |
|---|---|---|
| VIS-01 | Construir el panel | Formulario, prioridad y mensaje vacíos. Controles habilitados. |
| VIS-02 | Escribir valores con espacios y saltos de línea | Los getters devuelven exactamente lo escrito. |
| VIS-03 | Seleccionar cada prioridad después de otra | Solo la última opción queda marcada. |
| VIS-04 | Limpiar un formulario lleno con mensaje | Se borran campos, selección y mensaje. |
| VIS-05 | Marcar la operación en curso y terminarla | Se bloquean y restauran campos, prioridades y botones. |
| VIS-06 | Mostrar validación, error y confirmación | Texto correspondiente, con el identificador y estado en la confirmación. |
| CTL-01 | Ejecutar las filas PW | Una llamada fuera del EDT, DTO exacto, formulario limpio y confirmación real. |
| CTL-02 | Ejecutar las filas EU inválidas | Cero llamadas, mensaje y borrador conservado. |
| CTL-03 | Ejecutar las filas de acceso | Se rechazan todas las sesiones sin acceso. |
| CTL-04 | Rechazo de datos, fallo de estado, otro fallo o resultado nulo | Una llamada, mensaje seguro, borrador conservado y controles restaurados. |
| CTL-05 | Limpiar manualmente | Se limpian formulario y mensaje sin registrar. |
| CTL-06 | Pulsar varias veces mientras el doble mantiene el envío pendiente | Una llamada y controles bloqueados hasta terminar. |
| CTL-07 | Desactivar antes de completar | Se limpia al salir. El resultado tardío no altera el panel. |
| CTL-08 | Eliminar la sesión o sustituirla por otra instancia médica sin desactivar y completar | Se descarta el resultado, se limpia el borrador, se sale del estado de envío y se muestra el aviso de sesión. Se rechazan nuevos envíos hasta una nueva activación. Una sola llamada al contrato. |
| CTL-09 | Salir y volver a entrar mientras la primera llamada está pendiente | Se bloquea un segundo envío. La respuesta antigua no altera el nuevo borrador, el mensaje ni los controles. Después puede enviarse otra solicitud. |
| CTL-10 | Repetir iniciar y activar | Un listener por acción y una llamada por envío. |

Los latches ordenan la entrada y salida del doble en los escenarios
concurrentes. Las esperas del EDT tienen límite. La prueba consulta en el EDT
el indicador interno del controlador para sincronizarse con la finalización,
incluidos los contextos anteriores en los que la vista no recibe ninguna
actualización que pueda usarse como señal de término.

## Hallazgos y resolución pendiente

- **CTL-08.** Corregido. Al completarse el registro en el contexto actual,
  una sesión ausente o sustituida provoca la desactivación del formulario.
  Se borra el borrador, se restaura el estado visual y se muestra que no
  se pudo confirmar el registro. El trabajo enviado al servidor no se
  cancela. Una finalización de un contexto anterior solo libera el bloqueo
  interno de envío.
- **CTL-04.** El rechazo de datos muestra un mensaje seguro pero genérico que
  no identifica el campo ni la corrección. La validación local solo indica la
  necesidad de completar el formulario. Para mejorar el rechazo del servidor,
  acordar errores de validación estructurados o mensajes explícitamente aptos
  para el usuario antes de presentar detalles del contrato.
- Las pruebas aíslan el cliente. Quedan pendientes el recorrido con la navegación
  común, CU00 y el adaptador real, así como la resolución y autorización
  efectiva de la identidad médica en producción. La navegación debe
  desactivar y retirar el panel al perderse o sustituirse la sesión. Esto
  incluye los periodos sin un registro pendiente, cuando no hay finalización
  que detecte el cambio. El escenario usa el campo
  de texto para el código de prueba y no integra CU17.

## Resultados de ejecución

Ejecución del 3 de diciembre de 2026 con Temurin 21.0.4, compilación
`release 21` y `mvn -o "-Dmaven.repo.local=C:/Users/ramos/.m2/repository" -pl cliente -am test jacoco:report`
en una copia temporal. Resultado final de Maven: `BUILD SUCCESS`.

| Suite | Ejecutadas | Superadas | Fallidas | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Vista CU06 | 8 | 8 | 0 | 0 | 0 |
| Controlador CU06 | 32 | 32 | 0 | 0 | 0 |
| Regresión existente del cliente | 176 | 176 | 0 | 0 | 0 |
| Total | 216 | 216 | 0 | 0 | 0 |

Las matrices superaron el chequeo automatizado, incluidos los 48 pares
exigidos. Las dos variantes de CTL-08 comprobaron la corrección y CTL-09
confirmó que se protege el formulario nuevo y se puede registrar después.

| Alcance JaCoCo | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Vista de CU06 | 110/110 (100 %) | 8/8 (100 %) |
| Controlador de CU06, incluido SwingWorker | 73/77 (94,81 %) | 32/34 (94,12 %) |
| Total cliente CU06 | 183/187 (97,86 %) | 40/42 (95,24 %) |
| Módulo cliente completo | 696/739 (94,18 %) | 190/204 (93,14 %) |

Las cifras de CU06 corresponden a los contadores por archivo fuente del
informe XML. El total del módulo corresponde al contador raíz del informe.

## Pruebas de navegación

La documentación de navegación y composición se completó después de su
implementación. Se registran las ejecuciones ya realizadas y se reserva el
apartado de integración para el diseño previo a la implementación.

La suite `NavegadorSolicitudPruebaDiagnosticaTest` opera en el EDT. Usa
callbacks de prueba para aislar las transiciones y la vista y el controlador
reales para comprobar la limpieza y las respuestas tardías.

| Caso | Objetivo | Entradas | Precondiciones | Resultado esperado | Técnica | Método JUnit | Traza | Resultado real |
|---|---|---|---|---|---|---|---|---|
| NAV-01 | Abrir CU06 y volver | Pulsar Solicitar y luego Volver | Área médica visible, acceso permitido | Se muestra CU06 y después el área médica. Una entrada y una salida, incluso si se intenta pulsar Volver otra vez desde fuera. | Flujo normal y transición de estado | `entraDesdeElAreaMedicaYVuelveConAcceso` | RF06 | Superada |
| NAV-02 | Restringir el área de paciente | Mostrar `PACIENTE` y pulsar programáticamente el botón médico | Tarjeta de paciente, proveedor permisivo | La opción está ausente del área visible. Se conserva la tarjeta y no se llaman callbacks. | Clases de equivalencia, Each-Use de rol | `laOpcionEstaAusenteEnOtrosRolesYUnClicFueraDelAreaNoEntra` | RF06 | Superada |
| NAV-03 | Restringir el área administrativa | Mostrar `ADMINISTRATIVO` y pulsar programáticamente el botón médico | Tarjeta administrativa, proveedor permisivo | La opción está ausente del área visible. Se conserva la tarjeta y no se llaman callbacks. | Clases de equivalencia, Each-Use de rol | `laOpcionEstaAusenteEnOtrosRolesYUnClicFueraDelAreaNoEntra` | RF06 | Superada |
| NAV-04 | Restringir el área de administrador | Mostrar `ADMINISTRADOR` y pulsar programáticamente el botón médico | Tarjeta de administrador, proveedor permisivo | La opción está ausente del área visible. Se conserva la tarjeta y no se llaman callbacks. | Clases de equivalencia, Each-Use de rol | `laOpcionEstaAusenteEnOtrosRolesYUnClicFueraDelAreaNoEntra` | RF06 | Superada |
| NAV-05 | Denegar la entrada sin acceso | Pulsar Solicitar | Área médica visible, proveedor de acceso devuelve falso | Se conserva el área médica y no se llaman callbacks. | Clase de acceso denegado | `impideEntrarSinAccesoMedico` | RF06 | Superada |
| NAV-06 | Resolver la vuelta tras perder acceso | Revocar acceso y pulsar Volver | CU06 abierta con acceso válido en la entrada | Se muestra el inicio de sesión. Una entrada y una salida. | Transición de estado | `vuelveAlInicioSiSePierdeElAcceso` | RF06 | Superada |
| NAV-07 | Desactivar al mostrar el inicio | Intentar destino nulo y mostrar inicio | CU06 abierta | El destino nulo conserva CU06. La salida al inicio desactiva una sola vez. | Each-Use de ruta de salida | `desactivaUnaVezAlSalirPorOtraRuta` | RF06 | Superada |
| NAV-08 | Desactivar al cambiar de rol | Intentar destino nulo y mostrar `ADMINISTRADOR` | CU06 abierta | El destino nulo conserva CU06. El cambio de rol desactiva una sola vez y mostrar luego el inicio no repite la salida. | Each-Use de ruta de salida | `desactivaUnaVezAlSalirPorOtraRuta` | RF06 | Superada |
| NAV-09 | Conservar el primer registro | Registrar otra vista y otros callbacks; abrir y volver | CU06 registrada | `IllegalStateException`. La vista nueva queda sin montar y los callbacks originales funcionan una vez. | Conjetura de errores | `rechazaUnRegistroDuplicadoYConservaElOriginal` | RF06 | Superada |
| NAV-10 | Rechazar vista nula | `vista=null`, resto válido | Navegador sin CU06 | `NullPointerException`, sin opción ni tarjeta parcial. Un registro válido posterior abre CU06. | Each-Use de dependencia nula | `rechazaUnaDependenciaNulaSinDejarUnRegistroParcial` | RF06 | Superada |
| NAV-11 | Rechazar proveedor de acceso nulo | `accesoMedico=null`, resto válido | Navegador sin CU06 | `NullPointerException`, sin opción ni tarjeta parcial. Un registro válido posterior abre CU06. | Each-Use de dependencia nula | `rechazaUnaDependenciaNulaSinDejarUnRegistroParcial` | RF06 | Superada |
| NAV-12 | Rechazar activación nula | `alEntrar=null`, resto válido | Navegador sin CU06 | `NullPointerException`, sin opción ni tarjeta parcial. Un registro válido posterior abre CU06. | Each-Use de dependencia nula | `rechazaUnaDependenciaNulaSinDejarUnRegistroParcial` | RF06 | Superada |
| NAV-13 | Rechazar desactivación nula | `alSalir=null`, resto válido | Navegador sin CU06 | `NullPointerException`, sin opción ni tarjeta parcial. Un registro válido posterior abre CU06. | Each-Use de dependencia nula | `rechazaUnaDependenciaNulaSinDejarUnRegistroParcial` | RF06 | Superada |
| NAV-14 | Limpiar en el cambio de pantalla | Rellenar los campos, elegir prioridad, mostrar mensaje, volver y reabrir | Vista y controlador reales, sesión médica de prueba | Campos, prioridad y mensaje vacíos al salir y después de reentrar. | Ciclo de vida | `limpiaElFormularioRealAlSalirYAlReentrar` | RF06 | Superada |
| NAV-15 | Proteger la nueva entrada frente a una respuesta antigua | Enviar una solicitud, volver, reabrir, rellenar otro borrador y liberar el doble | Vista y controlador reales, sesión médica de prueba, contrato retenido con latches | Volver sigue disponible durante el registro. Tras una sola llamada, la respuesta antigua conserva la tarjeta, el borrador, el mensaje y el botón del contexto nuevo. | Conjetura de errores, transición asíncrona | `permiteVolverDuranteUnRegistroYProtegeElFormularioNuevo` | RF06 | Superada |

Con Java 21 se superaron **15 pruebas nuevas y 232 de regresión**, **247
en total**, con 0 fallos, errores u omisiones y `BUILD SUCCESS`. JaCoCo
midió **144/144 líneas (100 %) y 47/54 ramas (87,04 %)** para
`NavegadorAplicacion` completo, que también contiene las rutas comunes,
CU12 y CU17.

## Pruebas de composición

En `AplicacionClienteTest`, CMP-01 a CMP-03 ejercitan la creación de objetos.
CMP-04 a CMP-10 usan la composición Swing real en el EDT sin instanciar un
`JFrame`. Los contratos que se suministran son dobles de prueba. Se conserva
la prueba existente `cpc45RechazaAutenticacionNula` dentro de la regresión.

| Caso | Objetivo | Entradas | Precondiciones | Resultado esperado | Técnica | Método JUnit | Traza | Resultado real |
|---|---|---|---|---|---|---|---|---|
| CMP-01 | Comprobar firmas válidas | Cuatro constructores públicos y dos fábricas, con los contratos exigidos | Dobles disponibles | Las seis llamadas devuelven un objeto. | Each-Use de firma | `creaObjetosConLosConstructoresYLasFabricas` | RF06 / D-0013 | Superada |
| CMP-02 | Conservar validación previa | Un argumento obligatorio nulo por llamada en los tres constructores con servicios adicionales | Resto de contratos válidos | Cada llamada lanza `NullPointerException`. | Each-Use de nulos | `losConstructoresConservanLaValidacionDeDependenciasObligatorias` | RF06 / D-0013 | Superada |
| CMP-03 | Validar las nuevas fábricas | Un argumento obligatorio nulo por llamada en ambas fábricas | Resto de contratos válidos | Cada llamada lanza `NullPointerException`. | Each-Use de nulos | `lasFabricasRechazanCadaDependenciaNula` | RF06 / D-0013 | Superada |
| CMP-04 | Componer solo CU00 | Constructor con autenticación | EDT, sin ventana | Inicio visible. Sin vista CU06 ni opciones de CU06, CU12 y CU17 en sus áreas. | Each-Use de configuración | `componeSoloLasOpcionesSuministradas` | RF06 / D-0013 | Superada |
| CMP-05 | Componer CU00 y CU12 | Constructor con autenticación y pacientes | EDT, sin ventana | Inicio visible. Solo se ofrece CU12 y no se crea la vista CU06. | Each-Use de configuración | `componeSoloLasOpcionesSuministradas` | RF06 / D-0013 | Superada |
| CMP-06 | Componer CU00 y CU17 | Constructor con autenticación y parámetros | EDT, sin ventana | Inicio visible. Solo se ofrece CU17 y no se crea la vista CU06. | Each-Use de configuración | `componeSoloLasOpcionesSuministradas` | RF06 / D-0013 | Superada |
| CMP-07 | Conservar coexistencia previa | Constructor con autenticación, pacientes y parámetros | EDT, sin ventana | Inicio visible. Opciones de CU12 y CU17, sin opción ni vista CU06. | Each-Use de configuración | `componeSoloLasOpcionesSuministradas` | RF06 / D-0013 | Superada |
| CMP-08 | Componer CU00 y CU06 | Fábrica con autenticación y solicitudes | EDT, sin ventana | Inicio visible, una vista CU06 y solo su opción de entrada. | Each-Use de configuración | `componeSoloLasOpcionesSuministradas` | RF06 / D-0013 | Superada |
| CMP-09 | Componer los tres casos | Fábrica con autenticación, pacientes, parámetros y solicitudes | EDT, sin ventana | Inicio visible, una vista CU06 y las tres opciones en sus respectivas áreas. | Each-Use de configuración | `componeSoloLasOpcionesSuministradas` | RF06 / D-0013 | Superada |
| CMP-10 | Verificar sesión compartida y listeners | Intentar entrar sin sesión, iniciar sesión, abrir, volver y abrir de nuevo, luego enviar una solicitud | Fábrica de CU06, autenticación doble devuelve `MEDICO`, el doble de solicitudes devuelve `SOL-COMPOSICION` | Se deniega la entrada inicial. El login muestra el área médica y no activa CU06. La vuelta limpia el DNI. Hay un listener por acción antes de abrir y tras reentrar. Una llamada al contrato y confirmación con el ID devuelto. | Flujo de composición y ciclo de vida | `inicializaCu06UnaVezYComparteLaSesionDelLogin` | RF06 / D-0013 | Superada |

Con Java 21 se superaron **10 pruebas nuevas y 247 de regresión**, **257
en total**, con 0 fallos, errores u omisiones y `BUILD SUCCESS`. JaCoCo
midió **50/63 líneas (79,37 %) y 8/12 ramas (66,67 %)** en
`AplicacionCliente`. La suite comprueba el panel y sus callbacks en el EDT.
La presentación del `JFrame` queda fuera de esta ejecución.

## Diseño previo de integración cliente-servidor

La clase prevista es `SolicitudPruebaDiagnosticaCu06IntegracionTest`, en
`servidor/src/test/java/es/uclm/esi/iso2/integracion/cu06/`. Cada escenario
compondrá en una misma JVM `VistaInicioSesion`, `ControladorAutenticacion`,
`NavegadorAplicacion`, `VistaSolicitudPruebaDiagnostica` y
`ControladorSolicitudesMedico`, con `AutenticacionSSOService`,
`SolicitudPruebaDiagnosticaAdaptador` y `ServicioSolicitudesMedico` reales.
Se reproducirá el montaje de la aplicación con el proveedor de sesión del
controlador de autenticación y los callbacks de CU06, sin abrir ventanas.
Se seguirá la autenticación real con proveedor simulado de la suite de CU00,
el recorrido por tarjetas de CU12 y las esperas Swing acotadas de CU17.
La composición sigue D-0012 y D-0013.

**Dependencias simuladas.** En todas las filas, S es `ProveedorSSOMock` y R
es una instancia nueva de `RepositorioSolicitudesMock`. I+ representa un
doble de `IdentidadMedico` que devuelve `MED-PRUEBA`, I0 devuelve
`Optional.empty()` e I− lanza `IllegalStateException` para simular una
denegación. R funciona normalmente salvo cuando se indica fallo. El DNI de
la cuenta médica simulada es `87654321B` y su clave es la definida en S.
El DNI del login y el identificador médico simulado se suministran por
separado. La prueba acredita el acceso gráfico por rol y la respuesta a
la identidad inyectada. La correspondencia DNI–médico y la autorización
efectiva del servidor siguen pendientes.

**Preparación y observaciones comunes.** A es una sesión médica iniciada
desde CU00 y el formulario abierto mediante «Solicitar prueba diagnóstica».
El formulario base contiene `12345678A`, `RX-TORAX`, «Indicación de prueba»,
«Justificación de prueba» y `ORDINARIO`. Cada caso de alta cambia solo lo
que se indica. Se capturará el estado inicial del repositorio antes del
envío. Los casos con rechazo verificarán que se conservan las solicitudes
iniciales de `MED-001` y `MED-002`, que `MED-PRUEBA` queda sin altas y
que no hubo llamadas a guardar mediante un registro de invocaciones que
delegue en R. Si se simula indisponibilidad, se restablecerá R después de
observar el error y antes de comparar el estado. Las interacciones y
aserciones Swing se harán en el EDT, con espera acotada de una señal
observable de fin de operación y sin pausas arbitrarias.

**Resultados esperados compartidos.** Éxito E significa una sola alta con el
DNI de paciente, código, indicación, justificación y prioridad introducidos,
atribuida a `MED-PRUEBA`. La confirmación muestra el mismo identificador
guardado y `PENDIENTE_CITACION`. Se limpian los campos y la prioridad y se
restauran los controles. Rechazo V significa mensaje de validación del
controlador, borrador y prioridad conservados, controles restaurados y
ninguna alta. Rechazo T exige lo mismo con el mensaje técnico del
controlador, sin confirmación ni detalle interno de la excepción.

En las altas E se reutilizan las seis combinaciones válidas del diseño de
servidor. Cubren 4 pares DNI–código, 6 DNI–prioridad y 6 código–prioridad.
La comprobación nueva es que se conservan los datos en todo el recorrido
y que Swing presenta el resultado guardado. Se usa una clase representativa
de rol distinto de médico porque la suite de navegación ya recorre los tres.
En Each-Use se cambia una condición de rechazo por fila para distinguir el
efecto de cada dependencia o dato sin multiplicar combinaciones inválidas.
Los blancos, la exclusión de prioridades y las respuestas obsoletas quedan
cubiertos por las suites de vista, controlador y navegación.

| Caso | Requisito | Objetivo | Entradas | Precondiciones | Dependencias simuladas | Resultado esperado | Técnica | Método JUnit | Resultado real |
|---|---|---|---|---|---|---|---|---|---|
| INT-01 | RF06 / CU00 | Verificar login médico, entrada por navegación y alta urgente | Credenciales médicas de S; `12345678A`, `RX-TORAX`, `URGENTE` | Inicio visible, sin sesión previa | S, R, I+ | Login correcto, área médica visible, acceso a petición y resultado E. | Flujo normal, Pairwise | `registraYConfirmaSolicitudDesdeElLogin` | Superada |
| INT-02 | RF06 | Verificar alta preferente tras navegar | `87654321B`, `TAC-CRANEAL`, `PREFERENTE` | A | S, R, I+ | E | Pairwise | `registraYConfirmaSolicitudDesdeElLogin` | Superada |
| INT-03 | RF06 | Verificar alta ordinaria tras navegar | `12345678A`, `TAC-CRANEAL`, `ORDINARIO` | A | S, R, I+ | E | Pairwise | `registraYConfirmaSolicitudDesdeElLogin` | Superada |
| INT-04 | RF06 | Comprobar el segundo DNI y código con prioridad urgente | `87654321B`, `TAC-CRANEAL`, `URGENTE` | A | S, R, I+ | E | Pairwise | `registraYConfirmaSolicitudDesdeElLogin` | Superada |
| INT-05 | RF06 | Comprobar el primer DNI y código con prioridad preferente | `12345678A`, `RX-TORAX`, `PREFERENTE` | A | S, R, I+ | E | Pairwise | `registraYConfirmaSolicitudDesdeElLogin` | Superada |
| INT-06 | RF06 | Comprobar el segundo DNI con el primer código y prioridad ordinaria | `87654321B`, `RX-TORAX`, `ORDINARIO` | A | S, R, I+ | E | Pairwise | `registraYConfirmaSolicitudDesdeElLogin` | Superada |
| INT-07 | RF06 / CU00 | Impedir la entrada sin sesión | Mostrar el destino médico desde el escenario y pulsar Solicitar, sin autenticar | Navegador compuesto, sesión vacía | S, R, I+ | Permanece en el área médica de prueba, no abre CU06, no consulta la identidad de servidor y no hay alta. | Clase sin sesión, Each-Use | `restringeAccesoSinSesionMedicaValida` | Superada |
| INT-08 | RF06 / CU00 | Impedir la entrada con rol distinto | Autenticar la cuenta de paciente de S e intentar abrir CU06 | Inicio visible, sin sesión previa | S, R, I+ | Área de paciente sin opción. Un clic programático en la opción médica tampoco cambia el destino. No se consulta la identidad de servidor ni hay alta. | Clase de rol no médico, Each-Use | `restringeAccesoSinSesionMedicaValida` | Superada |
| INT-09 | RF06 | Propagar el rechazo por paciente inexistente | Formulario base con DNI `00000000T` | A | S, R, I+ | V | Clase de paciente inexistente, Each-Use | `conservaFormularioSiPacienteOTipoNoExisten` | Superada |
| INT-10 | RF06 | Propagar el rechazo por tipo inexistente | Formulario base con código `PRUEBA-NO-EXISTE` | A | S, R, I+ | V | Clase de tipo inexistente, Each-Use | `conservaFormularioSiPacienteOTipoNoExisten` | Superada |
| INT-11 | RF06 / D-0013 | Verificar el rechazo con rol válido e identidad ausente | Formulario base | A | S, R, I0 | T | Clase sin identidad de servidor, Each-Use | `conservaFormularioAnteRechazoDeIdentidad` | Superada |
| INT-12 | RF06 / D-0013 | Verificar la denegación del doble de autorización | Formulario base | A | S, R, I− | T | Clase de identidad denegada, Each-Use | `conservaFormularioAnteRechazoDeIdentidad` | Superada |
| INT-13 | RF06 / PC-01 | Propagar la indisponibilidad del repositorio | Formulario base, `setSimularFallo(true)` antes del envío | A | S, R en fallo, I+ | T, con revisión del almacenamiento al restablecer R. | Inyección de fallo, Each-Use | `conservaFormularioAnteFalloDelRepositorio` | Superada |

La integración prevista usa credenciales, identidad, pacientes y tipos de
prueba simulados. Quedan fuera la persistencia de producción, un catálogo
real, el cierre de sesión efectivo y el transporte entre procesos. La
autorización simulada mediante `IdentidadMedico` tampoco acredita una
vinculación real con el SSO.

### Resultados de integración y regresión

El 3 de diciembre de 2026 se ejecutó `mvn clean verify` con Temurin 21.0.4,
en modo offline con la caché Maven local. Se usó una copia temporal que
incluía todos los archivos versionados y los nuevos sin seguimiento del
árbol de trabajo. Se verificó la coincidencia por hash antes de ejecutar.
Maven terminó con `BUILD SUCCESS`. Se verificaron los **16 de 16 pares**
de INT-01 a INT-06: 4 DNI–código, 6 DNI–prioridad y 6 código–prioridad.

| Alcance | Ejecutadas | Superadas | Fallidas | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Integración CU06, incluida en servidor | 13 | 13 | 0 | 0 | 0 |
| Regresión de servidor, sin las nuevas pruebas | 705 | 705 | 0 | 0 | 0 |
| Servidor completo | 718 | 718 | 0 | 0 | 0 |
| Cliente completo | 257 | 257 | 0 | 0 | 0 |
| **Total del reactor** | **975** | **975** | **0** | **0** | **0** |

| Cobertura JaCoCo por módulo | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Cliente | 1098/1133 (96,91 %) | 290/326 (88,96 %) |
| Servidor | 625/681 (91,78 %) | 307/360 (85,28 %) |

Ambos módulos superaron las comprobaciones JaCoCo configuradas. Las cifras
son las de los informes globales por módulo de esta ejecución. No hubo
una medición de cobertura aislada de las 13 pruebas de integración.

## Comprobaciones manuales de la demostración

La demostración usa la aplicación Swing común con el servicio de
autenticación de CU00 y el servicio de solicitudes de CU06. El proveedor
SSO y el repositorio de solicitudes son simulados. La identidad médica
`MED-PRUEBA` se inyecta por separado para la demostración, sin vincularla
al DNI del inicio de sesión. El repositorio conserva los cambios durante
la ejecución y vuelve a sus datos iniciales al reiniciar.

Las credenciales de abajo proceden de `ProveedorSSOMock`. Los DNI de
paciente admitidos son `12345678A` y `87654321B`. Los códigos admitidos son
`RX-TORAX` y `TAC-CRANEAL`, ambos de `RepositorioSolicitudesMock`. Las
prioridades del formulario son `URGENTE`, `PREFERENTE` y `ORDINARIO`.

| Rol | DNI de inicio de sesión | Contraseña de prueba |
|---|---|---|
| Médico | `87654321B` | `medico123` |
| Paciente | `12345678A` | `paciente123` |
| Administrativo | `11223344C` | `administrativo123` |
| Administrador | `44332211D` | `administrador123` |

Para los casos de alta y rechazo, el **formulario base** contiene DNI
`12345678A`, código `RX-TORAX`, indicación «Indicación de prueba»,
justificación «Justificación de prueba» y prioridad `ORDINARIO`. Los
textos son datos de demostración. Cada caso usa ese formulario salvo las
variaciones indicadas.

| Caso | Objetivo | Precondiciones | Entradas y acciones | Resultado esperado | Resultado manual |
|---|---|---|---|---|---|
| MAN-01 | Iniciar sesión como médico | Aplicación recién iniciada, formulario de acceso visible | Introducir las credenciales de médico y pulsar Iniciar sesión | Aparece el área médica con la opción «Solicitar prueba diagnóstica». El formulario de CU06 espera una acción del usuario. | Confirmado el acceso al área médica. Se dispone de captura. |
| MAN-02 | Acceder a CU06 | Sesión médica, área médica visible | Pulsar «Solicitar prueba diagnóstica» | Aparece el formulario en la misma ventana con los campos y el botón «Volver al área del médico». | Confirmada la apertura del formulario desde el área médica. Se dispone de captura. |
| MAN-03 | Revisar legibilidad y distribución | Formulario abierto | Revisar título, etiquetas, campos, áreas de texto, prioridades, botones y zona de mensajes. Redimensionar hasta el mínimo de la ventana y usar el desplazamiento si hace falta. | Etiquetas y controles legibles y sin solapamientos. Se puede acceder a todos los controles y leer los mensajes. | Pendiente |
| MAN-04 | Registrar una solicitud ordinaria y comprobar la confirmación | Formulario abierto y repositorio de demostración disponible | Completar el formulario base y pulsar Registrar solicitud | Mensaje de éxito con un identificador generado que empieza por `SOL-` y estado `PENDIENTE_CITACION`. Campos y prioridad limpios, con los controles disponibles. | Confirmación parcial. Se dispone de capturas de la introducción de datos y del alta satisfactoria. La prioridad concreta y las comprobaciones posteriores al alta quedan sin confirmación manual individual. |
| MAN-05 | Comprobar las tres prioridades | Formulario abierto | Seleccionar sucesivamente `URGENTE`, `PREFERENTE` y `ORDINARIO`. Repetir el alta con `URGENTE` y con `PREFERENTE`, rellenando de nuevo entre altas. | Solo queda marcada la última prioridad elegida. Las dos altas se confirman con identificadores distintos. MAN-04 cubre el alta ordinaria. La correspondencia con la prioridad guardada se comprueba en la suite de integración. | Pendiente |
| MAN-06 | Validar campos obligatorios | Formulario abierto | Repetir el envío dejando vacío cada campo de texto por turno. En otro intento dejar los textos completos y omitir la prioridad. | Mensaje de validación local, sin confirmación. Se conservan los datos introducidos. | Confirmación parcial. Se dispone de captura de la validación del formulario completamente vacío. Las variantes por campo o prioridad quedan pendientes de confirmación manual. |
| MAN-07 | Mostrar el rechazo por paciente inexistente | Formulario abierto | Enviar el formulario base con DNI `00000000T` | Mensaje de validación del registro, sin confirmación. Se conserva el borrador y se restauran los controles. | Pendiente |
| MAN-08 | Mostrar el rechazo por tipo inexistente | Formulario abierto | Enviar el formulario base con código `PRUEBA-NO-EXISTE` | Mensaje de validación del registro, sin confirmación. Se conserva el borrador y se restauran los controles. | Pendiente |
| MAN-09 | Limpiar el formulario manualmente | Formulario con campos, prioridad y un mensaje, por ejemplo tras MAN-07 | Pulsar Limpiar | Se vacían los campos, la prioridad y el mensaje. | Pendiente |
| MAN-10 | Volver y reentrar sin conservar el borrador | Formulario con datos y sesión médica vigente | Pulsar «Volver al área del médico» y volver a abrir CU06 | Se vuelve al área médica. Al reentrar, los campos, la prioridad y el mensaje están vacíos. | Pendiente |
| MAN-11 | Restringir el acceso desde otros roles | Abrir una ejecución nueva por cada rol | Iniciar sesión por separado como paciente, administrativo y administrador | Cada cuenta llega a su área. En ninguna aparece la opción de CU06. El reinicio permite cambiar de cuenta porque esta demo carece de cierre de sesión. | Pendiente |

Los resultados manuales recogen lo comunicado por la persona que ejecutó
la demostración. Las capturas indicadas están disponibles según ese
informe. Los casos marcados como pendientes carecen de confirmación manual
individual. Estos resultados visuales se registran aparte de las
ejecuciones automatizadas.

## Verificación automatizada de entrega

El 3 de diciembre de 2026 se volvió a ejecutar `mvn clean verify` con
Temurin 21.0.4. La compilación se hizo desde fuentes en una copia temporal
del árbol de trabajo verificada por hash, incluido el lanzador de la demo.
Maven terminó con `BUILD SUCCESS`. Pasaron 257 pruebas del cliente y 718
del servidor, incluidas las 13 de integración de CU06. En total, 975
pruebas ejecutadas y superadas, con 0 fallos, errores u omisiones.

| Módulo | Líneas JaCoCo | Ramas JaCoCo |
|---|---:|---:|
| Cliente | 1098/1133 (96,91 %) | 290/326 (88,96 %) |
| Servidor | 625/681 (91,78 %) | 307/360 (85,28 %) |

Ambos módulos superan los objetivos de más del 80 % de líneas y al menos
el 65 % de ramas. Los POM y el flujo de CI del proyecto carecen de
una medición configurada de duplicación, por lo que el objetivo de menos
del 3 % queda sin verificar. La regresión incluye CTL-08 en sus variantes
de sesión ausente y sustituida, y CTL-09 para la respuesta de un contexto
anterior. La ejecución automatizada y la demostración manual aportan
evidencias distintas.
