# Diseño de pruebas del cliente de CU07 — Prescribir pruebas de seguimiento periódico

- **Trazabilidad:** RF07, issue cliente #102, issue servidor #99 y PR de servidor #101.
- **Rama:** `feature/CU07-cliente`.
- **Estado:** propuesta para revisión y aprobación humana previa a la implementación JUnit. Este documento define resultados esperados.

## 1. Alcance y referencias

[DECISIONS.md](../../DECISIONS.md) establece la responsabilidad humana del diseño (D-005), la separación de la lógica real (D-0012) y la integración mediante contratos Java compartidos en la misma JVM (D-0013). Se toma como referencia el [diseño del cliente CU07](../diagramas/CU07-diseno-cliente.puml), el [diseño del servidor CU07](../diagramas/CU07-diseno-servidor.puml), los [casos de servidor](CU07-casos-prueba.md) y los diseños de prueba de [CU06](CU06-casos-prueba-cliente.md) y [CU15](CU15-casos-prueba-cliente.md).

El alcance comprende `EstadoSeguimientoPeriodico`, `VistaSeguimientoPeriodico`, `ControladorSeguimientoPeriodico`, `ControladorAutenticacion`, `NavegadorAplicacion` y `AplicacionCliente`. El cliente forma un DTO y confirma el identificador de plan. La existencia de referencias clínicas, la autorización profesional y la generación de solicitudes corresponden al servidor.

## 2. Datos, observación y convenciones

| Símbolo | Valor |
|---|---|
| F | Formulario válido con DNI `12345678Z`, tipo `ECO`, indicación `Control ficticio`, justificación `Seguimiento de prueba`, prioridad `ORDINARIO`, fecha `2027-01-31`, intervalo `1`, unidad `MESES` y total `3`. |
| A y B | Dos instancias distintas de `SesionUsuario(MEDICO)` que son iguales por `equals()`. Cada una se asocia a su propio contrato. |
| P1 y P2 | Resultados de prueba `PLAN-01` y `PLAN-02`. En integración se usa el identificador real capturado del resultado y contrastado con CU15. |
| R1 y R2 | Referencias opacas distintas devueltas por el doble de `GestionSesiones` en pruebas de autenticación. En integración se usa la referencia realmente emitida por `ServicioSesiones`. |
| U | Vista Swing y controlador reales, inicializados y activados en el EDT con A y su contrato. El formulario contiene F salvo indicación. |
| N | Aplicación o navegador real en el EDT. Se instalan las opciones y callbacks que indique cada caso. |
| I | Composición real de §9, reloj clínico `2027-01-31` en `Europe/Madrid`, médico ficticio `87654321B` asociado a `MED-101`, administrativo `11111111H`, paciente activo `12345678Z` y catálogo que admite `ECO`. |

**Llamadas** significa invocaciones a `prescribirSeguimientoPeriodico`. Se indican adicionalmente vinculación, apertura o revocación cuando son parte del resultado. En las tablas, las variantes separadas de un mismo identificador son entradas parametrizables con entorno nuevo. «1 por variante» designa un envío por ejecución. Un guion indica que el caso carece de contrato en su entorno. Las pruebas unitarias se ubicarán bajo `cliente/src/test/java/es/uclm/esi/iso2/cliente/`, siguiendo el paquete de la clase. Los nombres JUnit son previstos.

## 3. Modelo y vista

| ID | Clase y técnica | Precondición y datos | Acción | Resultado verificable y llamadas | JUnit previsto |
|---|---|---|---|---|---|
| MO-01 | Estado · transición | Estado nuevo; mensajes `En curso` y `PLAN-01`. | Leer, guardar INFORMACION, sustituir por CONFIRMACION y limpiar. | Optional vacío al inicio y al final; conserva texto y tipo en cada lectura; segunda escritura sustituye la primera. — | `EstadoSeguimientoPeriodicoTest.cicloDelMensaje` |
| MO-02 | Estado · Each-Use | Estado nuevo; texto `Aviso`, cada uno de los cinco tipos. | Guardar y leer el mensaje. | Recupera exactamente texto y tipo, 1 variante por tipo. — | `EstadoSeguimientoPeriodicoTest.conservaTipoYTexto` |
| MO-03 | Estado · excepción | Mensaje válido previo; variantes `null, ERROR` y `Aviso, null`. | Intentar sustituirlo. | `NullPointerException` en cada variante; conserva el mensaje previo. — | `EstadoSeguimientoPeriodicoTest.rechazaMensajeNulo` |
| VS-01 | Vista · límite y transición | JPanel nuevo en EDT; luego habilitado y rellenado con F. | Leer al inicio y después de limpiar el formulario. | Inicialmente siete textos vacíos, prioridad y unidad ausentes, mensaje vacío, edición y botones inhabilitados. Tras limpiar, siete textos vacíos y ninguna selección. — | `VistaSeguimientoPeriodicoTest.iniciaYLimpiaSinSelecciones` |
| VS-02 | Vista · Each-Use | Vista habilitada; textos distintos por campo, incluido ` 12345678Z `, y combinaciones diagonales URGENTE/DIAS, PREFERENTE/SEMANAS y ORDINARIO/MESES. | Rellenar controles reales y leer `EntradaFormulario`. | Los nueve componentes coinciden, incluidos espacios exteriores y enum exacto. Los tres valores de cada enum aparecen una vez. — | `VistaSeguimientoPeriodicoTest.capturaLosNueveCampos` |
| VS-03 | Vista · eventos | Vista habilitada; un contador por acción y mensaje `Aviso`. | Registrar callbacks, pulsar ambos botones una vez, editar un texto y limpiar el mensaje. | Una invocación por callback; el texto del aviso permanece al editar y queda vacío tras `limpiarMensaje()`. — | `VistaSeguimientoPeriodicoTest.notificaAccionesYConservaMensajeAlEditar` |
| VS-04 | Vista · Each-Use | Vista real; texto `Aviso` y cada valor de `TipoMensaje`. | Mostrar el mensaje. | Texto visible en el área de solo lectura y color de énfasis para información/confirmación o de error para validación/error/resultado incierto. — | `VistaSeguimientoPeriodicoTest.muestraTiposDeMensaje` |
| VS-05 | Vista · tabla de decisión | Vista con F; pares acceso/ocupación `false,false`, `false,true`, `true,true`, `true,false`. | Actualizar controles con cada par. | Los nueve controles de edición, Registrar y Limpiar solo están habilitados con acceso libre. Con ocupación, botón `Registrando...`; al liberar, `Registrar prescripción`. Conserva los valores. — | `VistaSeguimientoPeriodicoTest.actualizaDisponibilidadYTexto` |

## 4. Validación y matriz Pairwise

En cada caso se parte de U. Se compara el DTO completo por valor con una instancia esperada construida en la prueba. Para comprobar un valor rechazado se modifica un campo de F y se mantienen válidos los demás, de modo que el orden de validación no enmascare el resultado.

### PW · Entrada válida

Tres factores de tres niveles: prioridad (URGENTE, PREFERENTE, ORDINARIO), unidad (DIAS, SEMANAS, MESES) y fecha (ordinaria, bisiesta con espacios exteriores, pasada sintácticamente válida). Se eligen las tres fechas para comprobar parseo, normalización y delegación de la regla clínica sin incorporar el reloj local. En todas las filas, los cuatro textos de F se introducen rodeados de espacios, el intervalo es `1`, el total es `3` y el doble devuelve P1. Acción: pulsar Registrar. Resultado: **1 llamada** fuera del EDT con el DTO completo (textos recortados, fecha esperada, enums de la fila y enteros exactos); al terminar, confirmación de P1, formulario limpio y controles disponibles. Técnica: Pairwise, Each-Use y límite de calendario. Método previsto: `ControladorSeguimientoPeriodicoTest.delegaMatrizValida`.

| ID | Prioridad | Unidad | Fecha introducida | Fecha del DTO |
|---|---|---|---|---|
| PW-01 | URGENTE | DIAS | `2027-01-31` | 2027-01-31 |
| PW-02 | URGENTE | SEMANAS | ` 2028-02-29 ` | 2028-02-29 |
| PW-03 | URGENTE | MESES | `2000-01-01` | 2000-01-01 |
| PW-04 | PREFERENTE | DIAS | ` 2028-02-29 ` | 2028-02-29 |
| PW-05 | PREFERENTE | SEMANAS | `2000-01-01` | 2000-01-01 |
| PW-06 | PREFERENTE | MESES | `2027-01-31` | 2027-01-31 |
| PW-07 | ORDINARIO | DIAS | `2000-01-01` | 2000-01-01 |
| PW-08 | ORDINARIO | SEMANAS | `2027-01-31` | 2027-01-31 |
| PW-09 | ORDINARIO | MESES | ` 2028-02-29 ` | 2028-02-29 |

**Comprobación de pares.** En cada celda se dan las tres filas que cubren el nivel fijado con todos los niveles del segundo factor, en el orden de niveles definido arriba.

| Primer factor y nivel | Con unidad (DIAS, SEMANAS, MESES) | Con fecha (ordinaria, bisiesta, pasada) |
|---|---|---|
| Prioridad URGENTE | 01, 02, 03 | 01, 02, 03 |
| Prioridad PREFERENTE | 04, 05, 06 | 06, 04, 05 |
| Prioridad ORDINARIO | 07, 08, 09 | 08, 09, 07 |
| Unidad DIAS | — | 01, 04, 07 |
| Unidad SEMANAS | — | 08, 02, 05 |
| Unidad MESES | — | 06, 09, 03 |

Se cubren **9/9 pares prioridad–unidad, 9/9 prioridad–fecha y 9/9 unidad–fecha**. Las nueve filas alcanzan el mínimo impuesto por cualquiera de los pares de factores de tres niveles. La matriz solo afirma cobertura de pares para esos tres factores válidos. Los textos inválidos y límites numéricos se aíslan en los casos siguientes.

| ID | Clase y técnica | Precondición y variantes concretas | Acción | Resultado verificable y llamadas | JUnit previsto |
|---|---|---|---|---|---|
| VA-01 | Controlador · equivalencia, Each-Use | U; en cada uno de DNI, código, indicación y justificación, probar `""` y `"   "` individualmente. | Registrar. | Mensaje que identifica el campo; conserva entradas y disponibilidad; 0 llamadas en cada variante. | `ControladorSeguimientoPeriodicoTest.rechazaTextoObligatorio` |
| VA-02 | Controlador · equivalencia | U; eliminar prioridad o unidad por separado. | Registrar. | Mensaje que pide la selección correspondiente; conserva entradas; 0 llamadas. | `ControladorSeguimientoPeriodicoTest.rechazaSeleccionAusente` |
| VA-03 | Controlador · equivalencia y límites de calendario | U; fecha `""`, `"   "`, `31/01/2027`, `2027-1-31`, `2027-04-31` o `2027-02-29`. | Registrar. | Mensaje de fecha válida con formato AAAA-MM-DD; controles disponibles; 0 llamadas. La variante bisiesta válida está en PW. | `ControladorSeguimientoPeriodicoTest.rechazaFechaInvalida` |
| VA-04 | Controlador · equivalencia y límites de int | U; para intervalo y total por separado, `""`, `"   "`, `abc`, `1.5`, `-1`, `0` y `2147483648`. | Registrar. | Aviso del campo afectado y del rango válido; conserva entradas; 0 llamadas. | `ControladorSeguimientoPeriodicoTest.rechazaEnteroInvalido` |
| VA-05 | Controlador · valores límite válidos | U; parametrizar el campo (intervalo o número total de pruebas) y el valor (`"1"` o `" 2147483647 "`). Mantener los demás valores de F y usar el doble del contrato con respuesta P1. | Registrar en cada una de las cuatro variantes. | 1 llamada por variante. El DTO completo contiene `1` o `Integer.MAX_VALUE` en el campo bajo prueba y los valores de F en el resto. El doble captura la entrada sin construir un plan real. | `ControladorSeguimientoPeriodicoTest.delegaLimitesEnterosValidos` |

## 5. Registro y resultados

PW-01 a PW-09 cubren el éxito, la limpieza y la rehabilitación. En esas filas se comprobará que la confirmación solo indica el registro de P1 y evita afirmar la existencia de una cita o la emisión completa de solicitudes.

| ID | Clase y técnica | Precondición y variantes | Acción | Resultado verificable y llamadas | JUnit previsto |
|---|---|---|---|---|---|
| RE-01 | Controlador · excepción funcional | U; contrato lanza `IllegalArgumentException` con texto interno ficticio `DETALLE-PRIVADO`. | Registrar y esperar el resultado en el EDT. | Mensaje de rechazo comprensible, sin el detalle interno; nueve campos intactos, controles habilitados; 1 llamada. | `ControladorSeguimientoPeriodicoTest.conservaFormularioAnteRechazo` |
| RE-02 | Controlador · equivalencia de respuesta incompleta | U; respuesta `null` o DTO con id `null`, `""` o `"   "`. | Registrar y esperar el aviso. | Resultado incierto, advertencia de posible duplicación, campos conservados y controles habilitados. 1 llamada por variante, sin confirmación. | `ControladorSeguimientoPeriodicoTest.informaRespuestaIncompleta` |
| RE-03 | Controlador · excepción y transición | U; primer envío lanza `IllegalStateException` con texto `DETALLE-PRIVADO`; segundo devuelve P2. | Registrar, comprobar el aviso y pulsar Registrar explícitamente otra vez. | Tras primer `done()`, 1 llamada, datos intactos y advertencia de duplicación sin detalle interno. Tras la nueva acción, 2 llamadas totales con F, confirmación P2 y formulario limpio. El doble hace fallar cualquier envío adicional. | `ControladorSeguimientoPeriodicoTest.soloRepiteTrasNuevoEnvioExplicito` |

Las excepciones de seguridad se verifican en §6 y §8. La API pública del controlador carece de un mecanismo para cancelar el `SwingWorker`, rechazar de forma controlada su programación o interrumpir reproduciblemente el `get()` de `done()`. Estos caminos quedan para revisión estática. Lanzar `InterruptedException` en el contrato produciría un `ExecutionException` y no probaría la interrupción de `get()`. No se fuerza el ejecutor global ni se usa reflexión.

## 6. Ciclo de vida y concurrencia

| ID | Clase y técnica | Precondición y datos | Acción | Resultado verificable y llamadas | JUnit previsto |
|---|---|---|---|---|---|
| CL-01 | Controlador · transición | Vista y controlador nuevos, A y contrato P1. | Invocar `iniciar()` dos veces y activar, rellenar F y pulsar Registrar una vez. | Una confirmación P1 y 1 llamada. Añadir comprobación de una sola alta de listener por botón respecto al recuento inicial de la vista. | `ControladorSeguimientoPeriodicoTest.iniciaUnaSolaVez` |
| CL-02 | Controlador · seguridad, Each-Use | Activación con sesión ausente, PACIENTE o MEDICO sin contrato; en rol incorrecto el proveedor devolvería contrato si se invocase. | Activar e intentar Registrar. | Controles deshabilitados y mensaje de acceso; 0 llamadas. Ausencia y rol incorrecto también producen 0 consultas de enlace desde el controlador. | `ControladorSeguimientoPeriodicoTest.exigeSesionMedicaConContrato` |
| CL-03 | Controlador · transición | A vinculada, vista activa; F y mensaje previa validación fallida. | Desactivar y reactivar. | Al salir limpia campos, selecciones y mensaje; controles deshabilitados. Al volver, edición disponible y formulario limpio; 0 llamadas. | `ControladorSeguimientoPeriodicoTest.desactivaYLimpiaAlVolver` |
| CC-01 | Controlador · concurrencia | U; contrato retenido hasta una señal y resultado P1. | Registrar y esperar la entrada al contrato. En el EDT, comprobar que todos los campos y ambos botones están deshabilitados. Pulsar Registrar y Limpiar con `doClick()` e invocar además los listeners reales de ambos botones mediante un `ActionEvent`, sin habilitar los controles. Ejecutar una tarea testigo en el EDT antes de liberar el contrato. | El contrato se ejecuta fuera del EDT y la tarea testigo termina mientras sigue retenido. Ni las pulsaciones ni los listeners directos provocan nuevos envíos o limpieza. F se conserva, los controles siguen deshabilitados y hay exactamente 1 llamada. Al completar se confirma P1 y se rehabilita el formulario. | `ControladorSeguimientoPeriodicoTest.bloqueaDobleEnvioYLimpiezaSinBloquearEdt` |
| CC-02 | Controlador · transición y resultado tardío | U; retener la operación de A. Variantes: P1, rechazo `IllegalArgumentException`, fallo técnico `IllegalStateException`. | Salir y reentrar con A antes del retorno. En el EDT, comprobar formulario limpio y todos los campos y ambos botones deshabilitados. Cargar F programáticamente sin habilitarlos para detectar una limpieza indebida, pulsar ambos botones con `doClick()` e invocar sus listeners reales con `ActionEvent`. Liberar y esperar `done()` con la señal de §10. | Antes de liberar, F se conserva y sigue habiendo 1 llamada. Tras `done()`, se rehabilitan los controles y no reaparece el mensaje antiguo ni se alteran los datos de la reentrada. Un envío explícito posterior con F devuelve P2. 1 llamada antigua y 1 nueva. | `ControladorSeguimientoPeriodicoTest.descartaResultadoAlReentrarConLaMismaSesion` |
| CC-03 | Controlador · identidad y concurrencia | A y B, `A != B` y `A.equals(B)`; A retenida. Variantes tardías de A: éxito, rechazo, fallo técnico y denegación. B tiene su propio contrato y devuelve P2. | Desactivar A, activar B y enviar F con B mientras A sigue bloqueada. Retener B, liberar A y esperar su `done()`. Después liberar B. | 1 llamada por sesión. La llegada de A no desbloquea el registro de B, no cambia sus campos ni su mensaje y no invoca el cierre de B. El resultado vigente de B confirma P2. | `ControladorSeguimientoPeriodicoTest.separaOperacionesDeSesionesIgualesPorValor` |
| CC-04 | Controlador · seguridad y transición | U; contrato de A retenido y luego `SecurityException`. Variantes: permanecer en CU07 o salir y volver con A. | Registrar y completar la denegación en el contexto indicado. | Cierre exactamente una vez con la misma instancia A y `false`; formulario desactivado y limpio; sin confirmación. 1 llamada por variante. | `ControladorSeguimientoPeriodicoTest.terminaAccesoVigenteAunqueCambieElContexto` |
| CC-05 | Composición y navegación · seguridad | Aplicación real con A y contrato que termina en `SecurityException`; revocación registrada por doble de sesiones. | Desde CU07 iniciar el alta; volver al área médica, o volver y entrar en CU06. Completar CU07 en esa otra pantalla. | Regresa a inicio de sesión con aviso de acceso denegado sin atribuirlo a expiración; revoca R1 una vez. CU07 hace 1 llamada y CU06, 0. | `AplicacionClienteSeguimientoPeriodicoTest.terminaAccesoMedicoDesdeOtraTarjeta` |

## 7. Autenticación, navegación y composición

| ID | Clase y técnica | Precondición y datos | Acción | Resultado verificable y llamadas | JUnit previsto |
|---|---|---|---|---|---|
| AU-01 | Autenticación · Each-Use y seguridad | CU07 configurado; doble emite R1. Variantes por los cuatro roles. | Iniciar sesión y consultar `seguimientoDe` para la instancia activa y para otra nueva de igual rol. | Solo MEDICO vincula una vez, con R1 exacta y fuera del EDT, y recibe el contrato para la instancia activa. Otros roles y cualquier instancia ajena obtienen vacío. 0 registros. | `AutenticacionSeguimientoPeriodicoTest.vinculaSoloMedicoConLaReferenciaEmitida` |
| AU-02 | Autenticación · excepción | MEDICO, R1 emitida; función de enlace lanza `IllegalStateException` o devuelve `null`. | Iniciar sesión y esperar error. | 1 apertura, 1 enlace, 1 revocación de R1, acceso ausente y formulario de acceso rehabilitado. 0 registros. | `AutenticacionSeguimientoPeriodicoTest.revocaSiFallaElEnlace` |
| AU-03 | Autenticación · identidad y transición | A con R1; segundo acceso B con R2. | Cerrar A y abrir B. Consultar A y B y notificar tardíamente `accesoAutenticadoTerminado(A, false)`. | A deja de exponer contrato desde el cierre; R1 se revoca una vez. B recibe solo su contrato y R2 no se revoca por el aviso antiguo. 0 registros. | `AutenticacionSeguimientoPeriodicoTest.invalidaAccesoAnteriorAlCerrar` |
| AU-04 | Autenticación · resultado tardío | Apertura de R1 iniciada y retención del enlace de MEDICO. | Cerrar el acceso mientras el enlace sigue pendiente; liberarlo y esperar revocación y rehabilitación. | Se descarta el resultado de autenticación, se revoca R1 una vez y permanece inicio sin acceso local. 0 registros. | `AutenticacionSeguimientoPeriodicoTest.revocaAccesoMedicoObsoleto` |
| NA-01 | Navegación · equivalencia y transición | N; registrar CU06 y CU07 con acceso permitido y callbacks que cuentan eventos. | Abrir CU06 y volver; abrir CU07 y volver. Entrar de nuevo en CU07 y mostrar otra tarjeta. | Ambas opciones coexisten, cada entrada activa su pantalla. Cada salida ejecuta su callback una vez por visita, también al cambiar de tarjeta. 0 registros. | `NavegadorSeguimientoPeriodicoTest.coexisteConCu06YDesactivaAlSalir` |
| NA-02 | Navegación · seguridad | N; botón CU07 localizado. Variantes: tarjeta de otro rol con acceso permitido por el doble, tarjeta médica con acceso falso. | Verificar visibilidad y accionar incluso mediante evento sintético. | Botón indisponible y 0 activaciones, cambios a CU07 o registros. Al volver al área médica con acceso válido la opción se habilita. | `NavegadorSeguimientoPeriodicoTest.revalidaTarjetaYAccesoAlEntrar` |
| NA-03 | Navegación · excepción | N; tarjeta CU07 registrada una vez. | Intentar registrarla por segunda vez. | `IllegalStateException`; una sola entrada y un solo conjunto de callbacks activos. 0 registros. | `NavegadorSeguimientoPeriodicoTest.impideRegistroDuplicadoDeTarjeta` |
| CO-01 | Composición · seguridad y regresión | N; factorías autenticadas previas sin enlace CU07, incluyendo la que habilita CU15. Probar MEDICO, PACIENTE y ADMINISTRATIVO según opciones configuradas. | Iniciar sesión y observar el área. | CU07 no se registra. CU06, Mis citas y Listas de espera conservan su disponibilidad según configuración. 0 registros CU07. Las suites de regresión de §11 verifican las acciones preexistentes. | `AplicacionClienteSeguimientoPeriodicoTest.conservaFactoriasSinCu07` |
| CO-02 | Composición · transición y seguridad | N; nueva factoría, A con R1, CU06 configurado y CU07 con F editado. | Iniciar sesión, comprobar ambas entradas médicas, entrar en CU07, pulsar su botón Cerrar sesión y entrar luego como otro rol. | Limpia CU07, regresa a inicio y revoca R1 una vez. El otro rol no ve CU07 y el enlace médico no se vuelve a invocar. 0 registros. | `AplicacionClienteSeguimientoPeriodicoTest.cierraDesdeCu07YRechazaOtrosRoles` |

## 8. Matriz Each-Use y trazabilidad

| Área de RF07 | Factores y niveles ejercitados | Casos | Referencia del diseño |
|---|---|---|---|
| Presentación | Mensaje ausente, informado, sustituido y limpio; INFORMACION, CONFIRMACION, VALIDACION, ERROR y RESULTADO_INCIERTO; texto y tipo nulos; selección presente y ausente; acceso y ocupación booleanos. | MO-01–03, VS-01–05 | Clases y estados del cliente |
| Entrada | Texto válido, vacío y blanco en cada campo; prioridad y unidad con tres valores o ausentes; seis entradas inválidas de fecha y tres fechas válidas de PW; enteros vacíos, blancos, no numéricos, decimales, negativos, cero y desbordamiento en ambos campos (VA-04); límites válidos `1` e `Integer.MAX_VALUE` comprobados explícitamente tanto para intervalo como para número total de pruebas (cuatro variantes de VA-05). | PW-01–09, VA-01–05 | Secuencia de registro |
| Resultado | ID válido, respuesta nula, ID nulo/vacío/blanco, rechazo funcional, denegación y fallo técnico; regreso a edición y nuevo envío explícito. | PW, RE-01–03, CC-04 | Secuencia de registro y estados |
| Contexto | Vigente, reentrada misma sesión, sesión distinta con mismo rol y otra tarjeta con sesión aún activa; finalizaciones de éxito, rechazo y fallo técnico; denegación en los ámbitos indicados. | CL-01–03, CC-01–05 | Estados y concurrencia |
| Acceso | Cuatro roles, sesión ausente, enlace configurado o ausente, enlace nulo o con excepción, cierre o autenticación tardía; tarjeta médica y tarjeta ajena. | CL-02, AU-01–04, NA-01–03, CO-01–02 | Autenticación y navegación |
| Efecto real | Emisión de hoy, futura y relectura, referencias clínicas, revocación, expiración e identidad profesional ausente. | IT-01–05 | Servidor CU07, CP-24/25 y CP-45–54, visibilidad en CU15 |

Each-Use exige que cada nivel aparezca en al menos una variante de los casos indicados. Las transiciones, errores e identidades se eligen por su efecto observable, sin cruzar estados incompatibles. La matriz PW demuestra la cobertura combinatoria para los factores válidos del formulario.

## 9. Integración cliente-servidor

Clase prevista: `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu07/SeguimientoPeriodicoClienteCu07IntegracionTest.java`. En I, crear `AplicacionCliente` por la factoría autenticada con el enlace `servidor::seguimientoPeriodico`. Usar el formulario común para iniciar sesión, las clases Swing reales y una sola instancia de `ComposicionCitasAdministrativas.ConSeguimientoPeriodico`, con `ServicioSesiones`, servicio de seguimiento, programador y repositorios reales. Inyectar SSO, resolutor profesional, catálogo y relojes controlados como fronteras. Sembrar paciente mediante el contrato real de CU12 y consultar pendientes mediante el contrato real de CU15 ligado a sesión administrativa. Capturar DTO de retorno y contar llamadas, cuando proceda, con un decorador observador que delegue cada llamada al contrato real sin alterar sus datos ni resultado.

| ID | Funcionalidad y técnica | Precondición y datos | Acción | Resultado verificable y llamadas | Método previsto |
|---|---|---|---|---|---|
| IT-01 | Alta Swing inmediata · integración | I; lista inicial vacía, fecha inicial 2027-01-31, total 1. | Autenticar médico, entrar en CU07, registrar desde Swing y consultar CU15. | 1 registro real; se muestra el ID del plan devuelto. CU15 contiene exactamente `SOL-SEG-{idPlan}-1` con DNI, ECO, MED-101 y prioridad esperados. La confirmación solo acredita el plan. | `registraHoyDesdeSwingYPublicaEnCu15` |
| IT-02 | Emisión futura y cierre · integración, límite y recuperación | I; registrar el 2027-01-31 con fecha inicial 2027-02-01, intervalo 1, unidad `MESES` y total 2. | Registrar desde Swing, cerrar la sesión médica y mantenerla cerrada durante todas las pasadas. Iniciar el programador real y esperar una pasada completa el 31/01, dos el 01/02 y dos el 01/03 según §10. Consultar el contrato real de CU15 después de cada pasada. Cerrar la composición fuera del EDT. | 1 registro real. El 31/01 hay 0 solicitudes. El 01/02 aparece exactamente `SOL-SEG-{idPlan}-1` y la segunda pasada conserva esa única solicitud. El 01/03 se observan exactamente `SOL-SEG-{idPlan}-1` y `SOL-SEG-{idPlan}-2`; la segunda pasada conserva ambas sin duplicados. Para cada solicitud, comprobar DNI `12345678Z`, tipo `ECO`, médico solicitante `MED-101` y prioridad `ORDINARIO` mediante CU15. El cierre rechaza un nuevo inicio. | `emiteAlVencerYSinSesionMedica` |
| IT-03 | Validación clínica · integración, equivalencia | I; cambiar solo DNI a `00000000T` o tipo a `NO-EXISTE`. | Registrar desde Swing y observar el retorno. | 1 llamada real por variante, rechazo visible, formulario conservado, sin pendientes ni confirmación. | `rechazaReferenciasClinicasReales` |
| IT-04 | Admisión clínica · integración, seguridad | I; médico con CU07 visible. Variantes: revocar la referencia médica emitida o avanzar el reloj monotónico hasta el límite de inactividad. | Conservar la vista local abierta y pulsar Registrar con F. Para consultar CU15, usar una sesión administrativa independiente y vigente. En la variante de expiración, abrirla mediante `GestionSesiones` después del avance monotónico y consultar usando su referencia recién emitida. | 1 llamada real por variante, retorno al inicio por denegación y sin confirmación. La consulta administrativa se ejecuta con acceso vigente y devuelve una lista sin solicitudes del alta rechazada. | `rechazaSesionRevocadaOExpiradaDesdeSwing` |
| IT-05 | Identidad autorizada · integración, seguridad | I; SSO admite MEDICO y el resolutor devuelve vacío para `87654321B`. | Abrir CU07 y registrar F. | 1 llamada real; el resolutor recibe el DNI autenticado. Se deniega, retorna a inicio, y no aparece ninguna solicitud ni confirmación. | `rechazaIdentidadProfesionalAusente` |

## 10. Automatización y límites de observación

1. **EDT y recursos.** Construir, accionar y leer componentes reales mediante `invokeAndWait` desde el hilo de prueba. En modo headless usar el panel compuesto sin `JFrame`. Para probar la comprobación defensiva de un botón indisponible se puede disparar su listener en el EDT, separado del ejercicio de una pulsación normal. Usar pruebas aisladas y cerrar siempre la composición, con espera fuera del EDT.
2. **Operaciones controladas.** Cada doble registra DTO, contador e indicador de EDT. En concurrencia, una señal indica la entrada al contrato y otra permite devolver el resultado. Usar esperas y futuros con máximo explícito de 5 s; liberar las señales en `finally`. No usar `Thread.sleep`. En resultados visibles, esperar el cambio de mensaje o habilitación mediante observación acotada en el EDT.
3. **Prueba de descarte.** Un retorno del doble del contrato puede preceder a `done()`. Para CC-02 y CC-03, estabilizar la reentrada o retener el envío de B. Armar entonces una señal en el proveedor de sesión inyectado para detectar la consulta que `done()` realiza al aplicar el resultado, y liberar solo el contrato de A. Evitar otras consultas de sesión durante ese intervalo. Cuando llegue la señal, encolar las aserciones en el EDT para que se ejecuten después del turno de `done()`. En una denegación vigente, el callback y la transición a inicio son señales adicionales. En AU-04, esperar la revocación registrada y la rehabilitación de la entrada, además del estado de navegación.
4. **Pasadas reales.** Para IT-02, iniciar explícitamente la composición y observar el reloj del hilo del programador. Tras el alta y el cierre de sesión médica, instrumentar lecturas de revisión sucesivas. Señalizar la entrada en la pasada siguiente, lo que demuestra que la anterior terminó bajo demora fija. Retener esa lectura antes de capturar el instante para consultar CU15 y, cuando corresponda, avanzar la fecha. Comprobar así una pasada completa el 31/01, dos el 01/02 y dos el 01/03, consultando después de cada una. Liberar cualquier señal en `finally` antes de llamar a `close()`. El hilo de JUnit hace las esperas y el procesamiento queda a cargo del programador real.
5. **Límites.** El conjunto de casos concurrentes verifica órdenes controlados y efectos públicos. No cubre todos los entrelazados. Las pruebas de ausencia de reintento verifican el contador tras `done()` y durante una espera acotada, además de distinguir el envío explícito posterior. El contrato de CU07 carece de consulta de planes. Las integraciones verifican rechazo, ausencia de confirmación y ausencia de solicitudes observables. La integridad del repositorio de planes ante fallos se cubre en las pruebas del servidor. La persistencia entre reinicios y el transporte entre procesos quedan fuera del diseño.

## 11. Regresión y observaciones de producción

Reutilizar `ControladorAutenticacionTest`, `AutenticacionCu00IntegracionTest`, `AutenticacionCitasPacienteTest` y `CitasPacienteSwingIntegracionTest` para la apertura, el cierre y el acceso de paciente ya cubiertos. Conservar `NavegadorSolicitudPruebaDiagnosticaTest`, `AutenticacionGestionListasEsperaTest`, `AplicacionClienteGestionListasEsperaTest` y `GestionListasEsperaClienteCu15IntegracionTest` como regresión de CU06 y CU15.

**Observación a revisar.** `ControladorSeguimientoPeriodico.validarYConvertir` exige el formato local `AAAA-MM-DD`, de acuerdo con el formulario. Esta regla excluye la notación ISO con año expandido que `LocalDate` puede representar. El diseño no requiere años expandidos. Un fallo técnico puede llegar después del guardado y el contrato actual carece de reconciliación por idempotencia del alta del plan. La advertencia de resultado incierto ya forma parte del comportamiento esperado. La revisión del código no identificó un defecto que impida diseñar los casos. Los resultados y posibles defectos de ejecución se determinarán al implementar y ejecutar JUnit.

## 12. Demostración gráfica prevista

| ID | Funcionalidad y técnica | Precondición y datos | Acción | Resultado verificable y llamadas | Ejecución |
|---|---|---|---|---|---|
| MAN-01 | Flujo completo · aceptación manual | Datos ficticios I, programador iniciado y reloj clínico conocido. Preparar F con fecha del día y total 1. | Iniciar sesión como médico, comprobar CU06 y CU07, entrar en CU07, rellenar el formulario, registrar, anotar el identificador, cerrar sesión y entrar como administrativo. Consultar CU15 y comprobar la ausencia de la opción médica. | Se ven ambas opciones en el área médica, se confirma el ID del plan y aparece una única solicitud pendiente con la clave derivada en CU15. El rol administrativo carece de acceso a CU07. 1 registro de prescripción. Cerrar la aplicación y la composición explícitamente fuera del EDT. | Manual, sin método JUnit previsto |

El propietario de la demostración futura conserva abierta la composición durante la vida de la ventana Swing y cierra servidor y programador al finalizar. Este apartado documenta el escenario pendiente de revisión; no incorpora la demostración.

## 13. Implementación, trazabilidad y resultados de calidad

Los apartados 1 a 12 conservan el diseño original de los **48 casos** de CU07 cliente, issue #102. Se automatizaron 42 casos de cliente y composición y 5 de integración cliente-servidor. Sus variantes produjeron **117 ejecuciones JUnit**. MAN-01 es el caso manual restante y tiene un registro de comprobaciones separado.

### 13.1. Implementación y correspondencia con JUnit

| Clase JUnit | Casos diseñados | Ejecuciones globales |
|---|---:|---:|
| `EstadoSeguimientoPeriodicoTest` | 3 | 8 |
| `VistaSeguimientoPeriodicoTest` | 5 | 14 |
| `ControladorSeguimientoPeriodicoTest` | 24 | 64 |
| `AutenticacionSeguimientoPeriodicoTest` | 4 | 8 |
| `NavegadorSeguimientoPeriodicoTest` | 3 | 4 |
| `AplicacionClienteSeguimientoPeriodicoTest` | 3 | 12 |
| `SeguimientoPeriodicoClienteCu07IntegracionTest` | 5 | 7 |
| **Total automatizado** | **47** | **117** |

Las seis clases de cliente usan el modelo, la vista, el controlador o la composición reales según el caso. Los dobles de los contratos permiten capturar DTO y referencias de sesión, controlar respuestas y retener trabajadores. En integración, la composición real usa `ServicioSesiones`, CU07, CU15, el programador y repositorios en memoria. Se controlan el SSO, el catálogo, la fuente profesional y los relojes. Los decoradores delegan en los contratos reales.

La tabla abrevia las clases como Estado, Vista, Controlador, Autenticación, Navegador, Aplicación e Integración, en el orden de la tabla anterior.

| Caso | Clase | Método JUnit | Variantes ejecutadas | Ejec. |
|---|---|---|---|---:|
| MO-01 | Estado | `cicloDelMensaje` | Estado inicial, sustitución y limpieza | 1 |
| MO-02 | Estado | `conservaTipoYTexto` | INFORMACION, CONFIRMACION, VALIDACION, ERROR y RESULTADO_INCIERTO | 5 |
| MO-03 | Estado | `rechazaMensajeNulo` | Texto nulo y tipo nulo por separado | 2 |
| VS-01 | Vista | `iniciaYLimpiaSinSelecciones` | Estado inicial y limpieza tras rellenar | 1 |
| VS-02 | Vista | `capturaLosNueveCampos` | URGENTE/DIAS, PREFERENTE/SEMANAS y ORDINARIO/MESES | 3 |
| VS-03 | Vista | `notificaAccionesYConservaMensajeAlEditar` | Registrar, Limpiar y edición posterior | 1 |
| VS-04 | Vista | `muestraTiposDeMensaje` | Los cinco tipos, con texto, RGB exacto y solo lectura | 5 |
| VS-05 | Vista | `actualizaDisponibilidadYTexto` | Los cuatro pares acceso/ocupación | 4 |
| PW-01 | Controlador | `delegaMatrizValida` | URGENTE, DIAS, `2027-01-31` | 1 |
| PW-02 | Controlador | `delegaMatrizValida` | URGENTE, SEMANAS, ` 2028-02-29 ` | 1 |
| PW-03 | Controlador | `delegaMatrizValida` | URGENTE, MESES, `2000-01-01` | 1 |
| PW-04 | Controlador | `delegaMatrizValida` | PREFERENTE, DIAS, ` 2028-02-29 ` | 1 |
| PW-05 | Controlador | `delegaMatrizValida` | PREFERENTE, SEMANAS, `2000-01-01` | 1 |
| PW-06 | Controlador | `delegaMatrizValida` | PREFERENTE, MESES, `2027-01-31` | 1 |
| PW-07 | Controlador | `delegaMatrizValida` | ORDINARIO, DIAS, `2000-01-01` | 1 |
| PW-08 | Controlador | `delegaMatrizValida` | ORDINARIO, SEMANAS, `2027-01-31` | 1 |
| PW-09 | Controlador | `delegaMatrizValida` | ORDINARIO, MESES, ` 2028-02-29 ` | 1 |
| VA-01 | Controlador | `rechazaTextoObligatorio` | Vacío y blanco para DNI, código, indicación y justificación | 8 |
| VA-02 | Controlador | `rechazaSeleccionAusente` | Prioridad ausente y unidad ausente por separado | 2 |
| VA-03 | Controlador | `rechazaFechaInvalida` | Vacío, blanco, `31/01/2027`, `2027-1-31`, `2027-04-31` y `2027-02-29` | 6 |
| VA-04 | Controlador | `rechazaEnteroInvalido` | Vacío, blanco, `abc`, `1.5`, `-1`, `0` y `2147483648` para intervalo y total por separado | 14 |
| VA-05 | Controlador | `delegaLimitesEnterosValidos` | `1` y ` 2147483647 ` para intervalo y total por separado | 4 |
| RE-01 | Controlador | `conservaFormularioAnteRechazo` | Rechazo funcional con detalle interno oculto | 1 |
| RE-02 | Controlador | `informaRespuestaIncompleta` | DTO nulo e identificador nulo, vacío o blanco | 4 |
| RE-03 | Controlador | `soloRepiteTrasNuevoEnvioExplicito` | Fallo técnico y segundo envío explícito | 1 |
| CL-01 | Controlador | `iniciaUnaSolaVez` | Dos inicializaciones y una sola alta de listener por botón | 1 |
| CL-02 | Controlador | `exigeSesionMedicaConContrato` | Sesión ausente, PACIENTE y MEDICO sin contrato | 3 |
| CL-03 | Controlador | `desactivaYLimpiaAlVolver` | Desactivación y reentrada con formulario limpio | 1 |
| CC-01 | Controlador | `bloqueaDobleEnvioYLimpiezaSinBloquearEdt` | Pulsaciones y listeners forzados durante un registro retenido | 1 |
| CC-02 | Controlador | `descartaResultadoAlReentrarConLaMismaSesion` | Éxito, rechazo y fallo técnico tardíos | 3 |
| CC-03 | Controlador | `separaOperacionesDeSesionesIgualesPorValor` | Éxito, rechazo, fallo técnico y denegación tardíos | 4 |
| CC-04 | Controlador | `terminaAccesoVigenteAunqueCambieElContexto` | Permanencia y reentrada con la misma sesión | 2 |
| CC-05 | Aplicación | `terminaAccesoMedicoDesdeOtraTarjeta` | Denegación tardía desde el área médica y desde CU06 | 2 |
| AU-01 | Autenticación | `vinculaSoloMedicoConLaReferenciaEmitida` | MEDICO, PACIENTE, ADMINISTRATIVO y ADMINISTRADOR | 4 |
| AU-02 | Autenticación | `revocaSiFallaElEnlace` | Enlace nulo y enlace que lanza excepción | 2 |
| AU-03 | Autenticación | `invalidaAccesoAnteriorAlCerrar` | Cierre de A, acceso B y aviso tardío de A | 1 |
| AU-04 | Autenticación | `revocaAccesoMedicoObsoleto` | Cierre mientras el enlace sigue retenido | 1 |
| NA-01 | Navegador | `coexisteConCu06YDesactivaAlSalir` | Entradas y salidas de CU06 y CU07, incluido cambio de tarjeta | 1 |
| NA-02 | Navegador | `revalidaTarjetaYAccesoAlEntrar` | Tarjeta ajena con acceso y tarjeta médica sin acceso | 2 |
| NA-03 | Navegador | `impideRegistroDuplicadoDeTarjeta` | Segundo registro de tarjeta CU07 | 1 |
| CO-01 | Aplicación | `conservaFactoriasSinCu07` | Tres factorías previas por los roles MEDICO, PACIENTE y ADMINISTRATIVO | 9 |
| CO-02 | Aplicación | `cierraDesdeCu07YRechazaOtrosRoles` | Cierre en CU07 y acceso posterior como ADMINISTRATIVO | 1 |
| IT-01 | Integración | `registraHoyDesdeSwingYPublicaEnCu15` | Registro Swing y emisión de la primera solicitud hoy | 1 |
| IT-02 | Integración | `emiteAlVencerYSinSesionMedica` | Cinco pasadas reales sin sesión médica, con recuentos 0, 1, 1, 2 y 2 | 1 |
| IT-03 | Integración | `rechazaReferenciasClinicasReales` | Paciente inexistente y tipo inexistente | 2 |
| IT-04 | Integración | `rechazaSesionRevocadaOExpiradaDesdeSwing` | Revocación y expiración por inactividad | 2 |
| IT-05 | Integración | `rechazaIdentidadProfesionalAusente` | Sesión médica admitida sin correspondencia profesional | 1 |

La matriz Pairwise ejecutó las nueve filas de PW y cubrió 9/9 pares para cada combinación de factores: prioridad–unidad, prioridad–fecha y unidad–fecha. Las variantes Each-Use ejercitaron los niveles del apartado 8.

### 13.2. Resultados de Surefire

`mvn clean verify -B` terminó con `BUILD SUCCESS`. Los datos se obtuvieron de los XML originales `target/surefire-reports/TEST-*.xml` de cada módulo. Contratos carece de suites JUnit. Los informes con sufijos `cu07-rep1` y `cu07-rep2` corresponden a ejecuciones específicas y se contabilizan aparte.

| Módulo | Regresión anterior | Nuevas CU07 cliente | Total global | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|---:|
| Contratos | 0 | 0 | 0 | 0 | 0 | 0 |
| Cliente | 595 | 110 | 705 | 0 | 0 | 0 |
| Servidor | 1154 | 7 de integración | 1161 | 0 | 0 | 0 |
| **Proyecto** | **1749** | **117** | **1866** | **0** | **0** | **0** |

| Repetición específica | CC-01–04 | CC-05 | IT-01–05 | Total | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|---:|---:|
| `cu07-rep1` | 10 | 2 | 7 | 19 | 0 | 0 | 0 |
| `cu07-rep2` | 10 | 2 | 7 | 19 | 0 | 0 | 0 |

### 13.3. Resultados de JaCoCo

Datos de los XML globales `target/site/jacoco/jacoco.xml` de cliente y servidor. Cada celda indica **cubiertos / total y porcentaje**. Las clases incluyen sus internas. El agregado MVC suma los contadores de las tres clases nuevas. La cobertura corresponde a la suite global, incluida la regresión previa.

| Ámbito | Instrucciones | Líneas | Ramas | Métodos |
|---|---:|---:|---:|---:|
| Cliente global | 15 776 / 16 429 · 96,03 % | 3443 / 3618 · 95,16 % | 1045 / 1244 · 84,00 % | 725 / 750 · 96,67 % |
| Servidor global | 5753 / 6052 · 95,06 % | 1354 / 1417 · 95,55 % | 572 / 642 · 89,10 % | 377 / 391 · 96,42 % |
| `EstadoSeguimientoPeriodico` | 67 / 67 · 100 % | 16 / 16 · 100 % | No aplicable | 6 / 6 · 100 % |
| `VistaSeguimientoPeriodico` | 695 / 695 · 100 % | 136 / 136 · 100 % | 12 / 12 · 100 % | 18 / 18 · 100 % |
| `ControladorSeguimientoPeriodico` | 534 / 569 · 93,85 % | 129 / 142 · 90,85 % | 54 / 62 · 87,10 % | 25 / 25 · 100 % |
| **MVC nuevo CU07** | **1296 / 1331 · 97,37 %** | **281 / 294 · 95,58 %** | **66 / 74 · 89,19 %** | **49 / 49 · 100 %** |

| Clase compartida modificada | Instrucciones | Líneas | Ramas | Métodos |
|---|---:|---:|---:|---:|
| `ControladorAutenticacion` | 696 / 755 · 92,19 % | 156 / 175 · 89,14 % | 88 / 104 · 84,62 % | 32 / 33 · 96,97 % |
| `NavegadorAplicacion` | 1421 / 1505 · 94,42 % | 338 / 357 · 94,68 % | 111 / 148 · 75,00 % | 37 / 42 · 88,10 % |
| `AplicacionCliente` | 819 / 907 · 90,30 % | 160 / 179 · 89,39 % | 29 / 36 · 80,56 % | 33 / 38 · 86,84 % |

Entre las rutas pendientes de cobertura del controlador CU07 están la interrupción o cancelación de `SwingWorker`, un fallo al iniciarlo y la defensa frente a invocaciones fuera del EDT.

### 13.4. Duplicación de código

Los XML de `target/cpd.xml` se generaron con:

```powershell
mvn org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd
```

Se aplicó el procedimiento de [CU07 servidor](CU07-casos-prueba.md#65-duplicación-de-código). El denominador cuenta líneas físicas no vacías, incluidos los comentarios no vacíos, de los archivos Java en `src/main/java`. Se excluyen pruebas y fuentes generadas. Para el numerador se incluyen ambos extremos de cada intervalo del XML y se cuenta una sola vez cada pareja archivo–línea, aunque aparezca en varios bloques. El porcentaje del proyecto divide la suma de las líneas duplicadas únicas por la suma de las líneas no vacías.

| Módulo | Archivos Java | Bloques | Líneas duplicadas únicas / líneas no vacías | Duplicación |
|---|---:|---:|---:|---:|
| Contratos | 34 | 0 | 0 / 409 | 0,00 % |
| Cliente | 30 | 1 | 38 / 5822 | 0,65 % |
| Servidor | 71 | 0 | 0 / 3300 | 0,00 % |
| **Proyecto ponderado** | **135** | **1** | **38 / 9531** | **0,40 %** |

CPD usa Maven PMD Plugin 3.26.0 y motor PMD 7.7.0. La configuración efectiva usa lenguaje Java, formato XML, `minimumTokens=100`, `includeTests=false` y `aggregate=false`. `ignoreIdentifiers`, `ignoreLiterals` e `ignoreAnnotations` valen `false`. El análisis por módulo deja fuera coincidencias cruzadas entre módulos y fragmentos inferiores a 100 tokens.

El único bloque detectado contiene 112 tokens. Sus dos apariciones se encuentran en `VistaGestionIntegraciones.java`, líneas 110–128, y `VistaGestionPacientes.java`, líneas 114–132. Las dos ya constaban en la base `300a78d`. Dentro del alcance de CPD, no se detectaron bloques nuevos que afecten a archivos de CU07 cliente ni coincidencias entre `VistaSeguimientoPeriodico` y `VistaSolicitudPruebaDiagnostica`.

### 13.5. Correcciones tras la auditoría

| Hallazgo | Casos | Corrección verificada |
|---|---|---|
| H1 | VS-04 | Oráculo independiente con RGB (31, 78, 95) para información y confirmación y RGB (169, 50, 50) para validación, error y resultado incierto. Se comprueban texto y solo lectura. |
| H2 | CL-02 | Se carga F con controles deshabilitados y se ejercitan la pulsación y el listener real. Se comprueba que se conservan formulario y aviso, que no hay envíos observados y que el recuento de enlaces es el esperado. |
| H3 | VA-01–04, CL-02 y CC-01–03 | Cada entrada al contrato publica un permiso para JUnit. Se comprueban DTO, recuentos y una ventana de 150 ms para detectar envíos inesperados. En concurrencia se comprueban también los recuentos antes de liberar y después de procesar los resultados. |
| H4 | CC-02 y CC-03 | Se usan F y F2 para distinguir envíos. CC-02 exige una señal del clic explícito para el segundo DTO. CC-03 registra cada contrato por separado y comprueba la independencia de A y B por identidad. |
| H5 | CC-01–05 | La retención expone entrada, liberación, resultado nominal y errores al hilo JUnit. Los fallos del doble se observan fuera del trabajador y las retenciones se liberan al salir, también ante fallos. |
| H6 | CC-05, CO-01 y CO-02 | Se verifica la tarjeta real de CU06, la visibilidad y habilitación por rol, y los contadores separados de registros y enlaces CU07. |
| H7 | IT-02 | El reloj instrumentado distingue el hilo del programador y publica errores y vencimientos a JUnit. Se conserva la revocación médica previa y la comprobación de las cinco pasadas mediante CU15 real. |
| H8 | IT-04 | La misma referencia se admite antes de revocarla o avanzar al umbral de inactividad. El registro denegado no llega al resolutor y la consulta usa una sesión administrativa recién abierta. |
| H9 | Utilidades Swing de cliente e integración | Las esperas se realizan fuera del EDT. Se intenta cancelar la tarea pendiente y se encola la detención del temporizador detrás de su posible creación. Los errores del predicado llegan a JUnit y se restaura la interrupción. |

Las confirmaciones automatizadas verifican el mensaje completo de registro del plan y su identificador.

**Límites de observación.** Las pruebas ejercitan órdenes concretos de concurrencia. Las ventanas finitas y las dos repeticiones observan esos escenarios sin cubrir todos los entrelazados posibles. La señal de descarte usa la consulta de sesión desde `done()` y las aserciones se encolan después de ese turno del EDT. Una cancelación de `FutureTask` no detiene una tarea ya iniciada. La parada del temporizador depende de que el EDT procese la limpieza encolada. En IT-02, la siguiente lectura acredita la pasada anterior porque el programador usa un solo hilo, demora fija y una lectura clínica inicial por pasada. CU15 permite comprobar las solicitudes visibles y sus identificadores. Los intentos internos de escritura quedan fuera de esa observación.

### 13.6. Demostración manual MAN-01

Lanzador: [DemostracionSeguimientoPeriodicoCu07.java](../../servidor/src/test/java/es/uclm/esi/iso2/integracion/cu07/DemostracionSeguimientoPeriodicoCu07.java). Usa la ventana común de `AplicacionCliente`, una composición real con repositorios en memoria y el programador iniciado explícitamente. Al cerrarse la ventana, el lanzador libera la composición fuera del EDT.

Desde la raíz, en PowerShell con Java 21 y un escritorio gráfico:

```powershell
mvn -B -pl servidor -am test-compile
if ($LASTEXITCODE -ne 0) { throw 'La compilación de MAN-01 ha fallado' }
$classpathCu07 = 'servidor/target/test-classes;servidor/target/classes;cliente/target/classes;contratos/target/classes'
java '-Djava.awt.headless=false' -cp $classpathCu07 es.uclm.esi.iso2.integracion.cu07.DemostracionSeguimientoPeriodicoCu07
```

| Rol | DNI ficticio | Contraseña ficticia |
|---|---|---|
| Médico | `87654321B` | `clave-ficticia` |
| Administrativo | `11111111H` | `clave-ficticia` |

| Comprobación manual | Resultado comunicado por la responsable |
|---|---|
| Autenticación como médico y coexistencia de CU06 y CU07 | Confirmadas |
| Registro de la prescripción, confirmación y limpieza del formulario | Confirmados. ID real del plan `8124c0ec-cd14-4c95-95e4-bb8d1933d1f5` |
| Acceso posterior como administrativo | Confirmado |
| Aparición de una solicitud pendiente en CU15 | Confirmada. Paciente `12345678Z`, tipo `ECO`, médico `MED-101`, prioridad `ORDINARIO`, fecha `2026-12-05` |
| Identificador completo de la solicitud y unicidad de la fila | Confirmados. La solicitud tiene el identificador `SOL-SEG-8124c0ec-cd14-4c95-95e4-bb8d1933d1f5-1`, formado por el prefijo `SOL-SEG-`, el identificador del plan y el sufijo `-1`. Al actualizar la lista sigue apareciendo una única solicitud. La captura muestra el identificador parcialmente truncado por el ancho de columna. |
| Ausencia de CU07 en el área administrativa | Confirmada. El área administrativa no ofrece CU07. |
| Cierre de la ventana y terminación del programa | Confirmados. Al cerrar la ventana, el programa termina y se recupera el control de la terminal. |

### 13.7. Cumplimiento y conclusión

| Criterio | Resultado | Evaluación |
|---|---|---|
| Líneas ≥ 75 % y objetivo deseable > 80 % | Cliente 95,16 %, servidor 95,55 % y MVC CU07 95,58 % | Cumple ambos |
| Ramas ≥ 65 % | Cliente 84,00 %, servidor 89,10 % y MVC CU07 89,19 % | Cumple |
| Duplicación < 3 % | Mayor valor por módulo 0,65 %, global ponderado 0,40 % | Cumple con el alcance modular de CPD |
| Cero fallos, errores y omisiones injustificadas | 1866 ejecuciones globales, 0 fallos, 0 errores y 0 omitidas | Cumple |
| Trazabilidad de casos automatizables | 47 de 47 casos ejecutados, 117 ejecuciones | Cumple |
| Aceptación manual MAN-01 | La responsable confirmó expresamente todas las comprobaciones manuales | Superado |

Resultado final: **48 de 48 casos de prueba superados**. Los 47 casos automatizados produjeron 117 ejecuciones JUnit nuevas y la responsable confirmó que el caso manual MAN-01 está superado. Se satisfacen todos los criterios de aceptación y calidad.
