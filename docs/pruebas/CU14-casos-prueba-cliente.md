# Diseño de casos de prueba — CU14 Cliente

## 1. Información general

- Caso de uso: CU14 — Gestionar las agendas diarias de los médicos.
- Requisito funcional asociado: RF14.
- Actor: Administrativo.
- Módulo: Cliente.
- Versión de partida: 1.5.0-SNAPSHOT.
- Nueva versión prevista: 1.6.0-SNAPSHOT.
- Iteración: 1.
- Fase: Elaboración.
- Release prevista: v0.1.0.
- Fecha de diseño: 04/12/2026.
- Issue: #85.
- Rama: `feature/CU14-cliente`.
- Decisiones arquitectónicas: D-0012 y D-0013.
- Commit base: `c65f32e`.
- Commit de diseño: `f36c83b`.
- Commit de adaptación de contratos: `0ba45ec`.
- Commit de implementación: `ca2726f`.
- Commit de pruebas unitarias: `23853b8`.
- Commit de pruebas de integración: `773bfbf`.
- Commit de verificación definitiva: pendiente de registrar.
- Estado: implementación y pruebas específicas realizadas, pendiente de verificación definitiva, revisión independiente e integración en develop.

## 2. Objetivo

Verificar el funcionamiento del cliente de gestión de agendas diarias de los médicos, comprobando la validación de entradas, la delegación de operaciones al servidor, la presentación de resultados, el tratamiento de errores y la navegación según el rol.

Se comprobarán las cuatro operaciones de CU14:

- Consultar la agenda diaria de un médico.
- Habilitar nuevos huecos.
- Bloquear huecos indicando un motivo.
- Desbloquear huecos.

Las pruebas utilizan las clases reales del cliente sin duplicar la lógica de negocio del servidor.

## 3. Elementos objeto de prueba

- `VistaGestionAgendas`.
- `ControladorGestionAgendas`.
- `EstadoGestionAgendas`.
- `NavegadorAplicacion`.
- `AplicacionCliente`.
- `GestionAgendasAdaptador`.

El contrato `GestionAgendas` constituye la frontera entre el cliente y el servidor.

Los tipos compartidos `HuecoAgendaDto` y `EstadoHuecoDto` permiten intercambiar los datos necesarios.

## 4. Estrategia de pruebas

Se utilizan las siguientes técnicas y tipos de pruebas:

- Pruebas unitarias con JUnit Jupiter 6.1.3.
- Clases de equivalencia.
- Análisis de valores límite.
- Criterio Each-Use.
- Criterio Pairwise.
- Pruebas de tratamiento de excepciones.
- Pruebas de navegación.
- Pruebas de asincronía.
- Pruebas de integración cliente-servidor.
- Pruebas de regresión.
- Comprobaciones visuales manuales.
- Medición de cobertura mediante JaCoCo.
- Análisis de duplicación mediante PMD CPD.

Los dobles de prueba se utilizan para controlar las respuestas de las dependencias en las pruebas unitarias.

Las pruebas de integración utilizan el servicio real `GestionAgendasMedicosImpl` y el adaptador `GestionAgendasAdaptador`.

## 5. Clases de equivalencia

### 5.1. Identificador del médico

- M1: identificador vacío.
- M2: identificador compuesto únicamente por espacios.
- M3: identificador no vacío.

Valores representativos:

- M1: `""`.
- M2: `"   "`.
- M3: `"MED-101"`.

Un identificador no vacío es admisible para el cliente, sin que ello garantice la existencia del médico.

### 5.2. Fecha

- F1: fecha vacía.
- F2: fecha compuesta únicamente por espacios.
- F3: fecha con formato incorrecto.
- F4: fecha inexistente.
- F5: fecha válida.

Valores representativos:

- F1: `""`.
- F2: `"   "`.
- F3: `"04/12/2026"`.
- F4: `"2026-02-30"`.
- F5: `"2026-12-04"`.

### 5.3. Hora de inicio y hora de fin

Para cada uno de los campos:

- H1: hora vacía.
- H2: hora compuesta únicamente por espacios.
- H3: formato incorrecto.
- H4: hora fuera del rango válido.
- H5: hora válida.

Valores representativos:

- H1: `""`.
- H2: `"   "`.
- H3: `"nueve"`.
- H4: `"25:00"`.
- H5: `"09:00"` para inicio y `"09:30"` para fin.

La relación entre la hora de inicio y la hora de fin se comprueba mediante el servicio real del servidor.

### 5.4. Selección de hueco

- S1: ningún hueco seleccionado.
- S2: hueco seleccionado.

Estados posibles del hueco seleccionado:

- E1: DISPONIBLE.
- E2: OCUPADO.
- E3: BLOQUEADO.

### 5.5. Motivo del bloqueo

- B1: motivo vacío.
- B2: motivo compuesto únicamente por espacios.
- B3: motivo no vacío.

Valores representativos:

- B1: `""`.
- B2: `"   "`.
- B3: `"Mantenimiento"`.

### 5.6. Sesión del usuario

- U1: ausencia de sesión.
- U2: sesión con rol PACIENTE.
- U3: sesión con rol MEDICO.
- U4: sesión con rol ADMINISTRADOR.
- U5: sesión con rol ADMINISTRATIVO.

Únicamente U5 permite acceder a la funcionalidad desde la interfaz gráfica.

### 5.7. Resultado del contrato

Consulta:

- C1: lista con huecos.
- C2: lista vacía.
- C3: IllegalArgumentException.
- C4: excepción técnica.

Habilitación:

- A1: HuecoAgendaDto correspondiente al nuevo hueco.
- A2: IllegalArgumentException.
- A3: excepción técnica.

Bloqueo y desbloqueo:

- R1: true.
- R2: false.
- R3: IllegalArgumentException.
- R4: excepción técnica.

### 5.8. Tratamiento de valores nulos

Los campos de texto Swing devuelven cadenas no nulas.

No se crean vistas artificiales únicamente para introducir valores nulos que no puedan obtenerse mediante la interfaz real.

Se comprueban las dependencias nulas en los constructores y métodos de configuración, la ausencia de selección y la ausencia de sesión.

## 6. Diseño Each-Use

El criterio Each-Use exige que cada clase de equivalencia aparezca al menos una vez en los casos seleccionados.

### 6.1. Consulta de agenda

| Caso | Médico | Fecha |
|---|---|---|
| CPC01 | M1 | F1 |
| CPC07 | M2 | F2 |
| CPC13 | M3 | F3 |
| CPC14 | M3 | F4 |
| CPC15 | M3 | F5 |

### 6.2. Habilitación de huecos

| Caso | Médico | Fecha | Inicio | Fin |
|---|---|---|---|---|
| CPH01 | M1 | F1 | H1 | H1 |
| CPH02 | M2 | F2 | H2 | H2 |
| CPH03 | M3 | F3 | H3 | H3 |
| CPH04 | M3 | F4 | H4 | H4 |
| CPH05 | M3 | F5 | H5 | H5 |

Se incluyen casos individuales con una única entrada inválida para comprobar que las validaciones anteriores no ocultan las restantes.

### 6.3. Bloqueo de huecos

| Caso | Selección | Motivo |
|---|---|---|
| CPB01 | S1 | B1 |
| CPB05 | S2 | B2 |
| CPB06 | S2 | B3 |

### 6.4. Desbloqueo de huecos

- CPD01: S1.
- CPD02: S2.

Los estados DISPONIBLE, OCUPADO y BLOQUEADO se comprueban también en las pruebas de integración con el servicio real.

## 7. Diseño Pairwise

### 7.1. Consulta de agenda

Se consideran dos factores:

- Identificador del médico: tres clases.
- Fecha: cinco clases.

Al existir únicamente dos factores, la cobertura de todas las parejas requiere las 15 combinaciones posibles.

| Médico / Fecha | F1 | F2 | F3 | F4 | F5 |
|---|---|---|---|---|---|
| M1 | CPC01 | CPC02 | CPC03 | CPC04 | CPC05 |
| M2 | CPC06 | CPC07 | CPC08 | CPC09 | CPC10 |
| M3 | CPC11 | CPC12 | CPC13 | CPC14 | CPC15 |

Resultado esperado de CPC01 a CPC14:

- Mostrar un error de validación.
- No invocar el contrato GestionAgendas.
- Mantener la tabla vacía.
- Mantener habilitado el formulario.

Resultado esperado de CPC15:

- Invocar consultarAgendaDiaria una única vez.
- Delegar el identificador y la fecha.
- Mostrar los huecos devueltos por el contrato.
- Mostrar el mensaje correspondiente.
- Restaurar los controles al finalizar.

Precondición: sesión administrativa activa.

### 7.2. Habilitación de huecos

Para el diseño Pairwise se agrupan las clases de equivalencia en dos niveles por factor: válido (V) e inválido (I).

Factores:

- Médico.
- Fecha.
- Hora de inicio.
- Hora de fin.

| Caso | Médico | Fecha | Inicio | Fin |
|---|---|---|---|---|
| CPP01 | V | V | V | V |
| CPP02 | V | V | I | I |
| CPP03 | V | I | V | I |
| CPP04 | V | I | I | V |
| CPP05 | I | V | V | I |
| CPP06 | I | V | I | V |
| CPP07 | I | I | V | V |
| CPP08 | I | I | I | I |

Valores representativos:

- Médico V: MED-101.
- Médico I: cadena vacía.
- Fecha V: 2026-12-04.
- Fecha I: 2026-02-30.
- Inicio V: 09:00.
- Inicio I: 25:00.
- Fin V: 09:30.
- Fin I: 25:00.

Resultado esperado de CPP01:

- Invocar habilitarHuecoAgenda.
- Consultar nuevamente la agenda.
- Mostrar los datos actualizados.
- Mostrar un mensaje de éxito.

Resultado esperado de CPP02 a CPP08:

- Mostrar un error de validación.
- No invocar habilitarHuecoAgenda.

Esta matriz cubre las cuatro combinaciones binarias posibles de cada pareja de factores.

La cobertura Pairwise se aplica a los niveles agrupados válido e inválido, no a todas las clases de equivalencia originales. Las clases individuales se complementan mediante Each-Use y pruebas adicionales.

### 7.3. Bloqueo de huecos

Se consideran dos factores:

- Selección: dos clases.
- Motivo: tres clases.

| Selección / Motivo | B1 | B2 | B3 |
|---|---|---|---|
| S1 | CPB01 | CPB02 | CPB03 |
| S2 | CPB04 | CPB05 | CPB06 |

Resultado esperado de CPB01 a CPB05:

- No invocar bloquearHuecoAgenda.
- Mantener la agenda sin modificaciones.

Si no existe selección, el botón permanecerá deshabilitado.

Si existe selección y el motivo es inválido, se mostrará el mensaje de validación correspondiente.

Resultado esperado de CPB06:

- Invocar bloquearHuecoAgenda con el identificador seleccionado y el motivo.
- Si el servicio devuelve true, consultar la agenda.
- Mostrar el resultado actualizado.

Precondición: agenda consultada correspondiente al médico y la fecha introducidos.

### 7.4. Desbloqueo de huecos

Existe un único factor de entrada: selección del hueco.

No procede aplicar Pairwise a un único factor.

- CPD01: sin selección, botón deshabilitado.
- CPD02: con selección, delegación al servicio y actualización de la agenda si devuelve true.

## 8. Casos adicionales del controlador

Precondición general: controlador activo y sesión administrativa válida, salvo indicación contraria.

### 8.1. Consulta

| Caso | Entrada o respuesta | Resultado esperado |
|---|---|---|
| CPC16 | Lista vacía | Tabla vacía y mensaje informativo. |
| CPC17 | IllegalArgumentException | Mensaje de rechazo de la consulta. |
| CPC18 | Excepción técnica | Mensaje técnico genérico. |
| CPC19 | Identificador con espacios exteriores | Delegación del identificador recortado. |
| CPC20 | Consulta posterior a otra agenda | Sustitución de los datos anteriores. |
| CPC21 | Consulta inválida tras una válida | Eliminación de los datos anteriores. |

### 8.2. Habilitación

En CPH06 a CPH09 se utilizan médico y fecha válidos, hora final válida y los valores H1 a H4 para el inicio.

En CPH10 a CPH13 se utilizan médico y fecha válidos, hora inicial válida y los valores H1 a H4 para el fin.

| Caso | Entrada o respuesta | Resultado esperado |
|---|---|---|
| CPH06–CPH09 | Inicio inválido | Error de formato y ninguna habilitación. |
| CPH10–CPH13 | Fin inválido | Error de formato y ninguna habilitación. |
| CPH14 | IllegalArgumentException | Mensaje de rechazo de la habilitación. |
| CPH15 | Excepción técnica | Mensaje técnico genérico. |
| CPH16 | Habilitación correcta | Delegación y actualización de la tabla. |
| CPH17 | Habilitación correcta y fallo de consulta posterior | Informar del éxito de la modificación y del fallo de actualización. |
| CPH18 | Médico vacío y restantes campos válidos | Error de identificador. |
| CPH19 | Fecha inválida y restantes campos válidos | Error de fecha. |

### 8.3. Bloqueo

| Caso | Entrada o respuesta | Resultado esperado |
|---|---|---|
| CPB07 | Servicio devuelve false | Mensaje de bloqueo no realizado. |
| CPB08 | IllegalArgumentException | Mensaje de rechazo del bloqueo. |
| CPB09 | Excepción técnica | Mensaje técnico genérico. |
| CPB10 | Médico modificado tras consultar | No bloquear y solicitar nueva consulta. |
| CPB11 | Fecha modificada tras consultar | No bloquear y solicitar nueva consulta. |
| CPB12 | Bloqueo correcto y fallo de actualización | Informar de ambas situaciones. |

### 8.4. Desbloqueo

| Caso | Entrada o respuesta | Resultado esperado |
|---|---|---|
| CPD03 | Servicio devuelve false | Mensaje de desbloqueo no realizado. |
| CPD04 | IllegalArgumentException | Mensaje de rechazo del desbloqueo. |
| CPD05 | Excepción técnica | Mensaje técnico genérico. |
| CPD06 | Médico modificado tras consultar | No desbloquear y solicitar nueva consulta. |
| CPD07 | Fecha modificada tras consultar | No desbloquear y solicitar nueva consulta. |
| CPD08 | Desbloqueo correcto y fallo de actualización | Informar de ambas situaciones. |

### 8.5. Sesión y asincronía

| Caso | Situación | Resultado esperado |
|---|---|---|
| CPS01 | Ausencia de sesión | Acceso rechazado. |
| CPS02 | Rol PACIENTE | Acceso rechazado. |
| CPS03 | Rol MEDICO | Acceso rechazado. |
| CPS04 | Rol ADMINISTRADOR | Acceso rechazado. |
| CPS05 | Rol ADMINISTRATIVO | Acceso permitido. |
| CPS06 | Operación en segundo plano | El servicio no se ejecuta en el EDT. |
| CPS07 | Operación pendiente | Controles deshabilitados. |
| CPS08 | Segunda petición simultánea | No se inicia otra operación. |
| CPS09 | Salida durante una petición | No mostrar resultados obsoletos. |
| CPS10 | Cambio de sesión durante una petición | Descartar el resultado anterior. |
| CPS11 | Nueva entrada en CU14 | Formulario limpio. |
| CPS12 | Reintento después de un error | Controles operativos y nueva petición permitida. |
| CPS13 | Salida y reentrada con petición pendiente | No iniciar otra petición hasta finalizar la anterior. |
| CPS14 | Dependencias nulas | NullPointerException. |
| CPS15 | Ciclo de vida fuera del EDT | IllegalStateException. |
| CPS16 | Pérdida de sesión antes de una acción | No delegar la operación. |

### 8.6. Correspondencia con las pruebas JUnit

Clase: `ControladorGestionAgendasTest.java`.

| Casos | Método JUnit |
|---|---|
| CPC01–CPC15 | consultaEachUsePairwise |
| CPC16 | cpc16ConsultaAgendaVacia |
| CPC17 | cpc17ConsultaRechazada |
| CPC18 | cpc18ErrorTecnicoConsulta |
| CPC19 | cpc19RecortaIdentificador |
| CPC20 | cpc20SustituyeAgendaAnterior |
| CPC21 | cpc21ConsultaInvalidaLimpiaAgenda |
| CPP01–CPP08 | habilitacionPairwise |
| CPH01–CPH05 | habilitacionCadaUso |
| CPH06–CPH13 | rechazaHorasInvalidas |
| CPH14 | cph14HabilitacionRechazada |
| CPH15 | cph15ErrorTecnicoHabilitacion |
| CPH16 | cph16HabilitacionCorrecta |
| CPH17 | cph17HabilitaPeroFallaActualizacion |
| CPH18 | cph18RechazaMedicoVacio |
| CPH19 | cph19RechazaFechaInvalida |
| CPB01–CPB06 | bloqueoEachUsePairwise |
| CPB07 | cpb07BloqueoDevuelveFalse |
| CPB08 | cpb08BloqueoRechazado |
| CPB09 | cpb09ErrorTecnicoBloqueo |
| CPB10 | cpb10MedicoModificado |
| CPB11 | cpb11FechaModificada |
| CPB12 | cpb12BloqueaPeroFallaActualizacion |
| CPD01 | cpd01SinSeleccionNoDesbloquea |
| CPD02 | cpd02DesbloqueaHuecoSeleccionado |
| CPD03 | cpd03DesbloqueoDevuelveFalse |
| CPD04 | cpd04DesbloqueoRechazado |
| CPD05 | cpd05ErrorTecnicoDesbloqueo |
| CPD06 | cpd06MedicoModificado |
| CPD07 | cpd07FechaModificada |
| CPD08 | cpd08DesbloqueaPeroFallaActualizacion |
| CPS01 | cps01AusenciaSesion |
| CPS02 | cps02RolPaciente |
| CPS03 | cps03RolMedico |
| CPS04 | cps04RolAdministrador |
| CPS05 | cps05RolAdministrativo |
| CPS06 | cps06ServicioFueraDelEdt |
| CPS07 | cps07ControlesDeshabilitadosDuranteOperacion |
| CPS08 | cps08ImpidePeticionesSimultaneas |
| CPS09 | cps09DescartaResultadoAlSalir |
| CPS10 | cps10DescartaResultadoDeSesionAnterior |
| CPS11 | cps11NuevaEntradaLimpiaFormulario |
| CPS12 | cps12PermiteReintentarDespuesDeError |
| CPS13 | cps13ReentradaConPeticionPendiente |
| CPS14 | cps14DependenciasNulas |
| CPS15 | cps15CicloDeVidaFueraDelEdt |
| CPS16 | cps16PerdidaSesionAntesDeAccion |

Se utilizan pruebas parametrizadas para implementar las matrices Each-Use y Pairwise.

Las pruebas utilizan la vista y el controlador reales. El contrato GestionAgendas se sustituye por un doble controlado que permite verificar las invocaciones, los argumentos y la presentación de los resultados.

Se comprueban las respuestas correctas, los errores funcionales, las excepciones técnicas y los fallos de actualización posteriores a una modificación.

Las operaciones gráficas se ejecutan en el EDT. Las esperas tienen un tiempo límite de cinco segundos y no utilizan Thread.sleep.

Se incluyen pruebas de sesión, permisos, ciclo de vida del controlador y ejecución asíncrona.

Se utiliza CountDownLatch para controlar las peticiones pendientes sin recurrir a Thread.sleep.

Se comprueba que las operaciones del servicio se ejecutan fuera del EDT, que no se permiten peticiones simultáneas y que los resultados de contextos anteriores no se muestran al usuario.

Se verifica también la recuperación después de errores, la limpieza del formulario y la inyección de dependencias.

Las comprobaciones de permisos del cliente no sustituyen la autorización que debe realizar el servidor.

## 9. Pruebas del modelo

| Caso | Situación | Resultado esperado |
|---|---|---|
| CPE01 | Crear EstadoGestionAgendas | Identificador y fecha nulos; lista vacía. |
| CPE02 | Actualizar agenda | Conservar médico, fecha y huecos. |
| CPE03 | Modificar lista original tras actualizar | El estado no cambia. |
| CPE04 | Intentar modificar lista devuelta | UnsupportedOperationException. |
| CPE05 | Limpiar estado | Recuperar estado inicial. |
| CPE06 | Actualizar con lista vacía | Conservar médico y fecha sin huecos. |

### Correspondencia con las pruebas JUnit

Clase: `EstadoGestionAgendasTest.java`.

| Caso | Método JUnit |
|---|---|
| CPE01 | cpe01EstadoInicialVacio |
| CPE02 | cpe02ActualizaAgenda |
| CPE03 | cpe03ConservaCopiaDeLaListaOriginal |
| CPE04 | cpe04ListaDevueltaNoModificable |
| CPE05 | cpe05LimpiaEstado |
| CPE06 | cpe06ActualizaAgendaSinHuecos |

Las pruebas utilizan el modelo real de presentación, sin dobles de prueba ni dependencias gráficas.

## 10. Pruebas de navegación

| Caso | Situación | Resultado esperado |
|---|---|---|
| CPN01 | Registro de CU14 | Pantalla y botón registrados. |
| CPN02 | Acceso administrativo autorizado | Mostrar VistaGestionAgendas. |
| CPN03 | Acceso sin autorización | No cambiar de pantalla. |
| CPN04 | Regreso al área administrativa | Ejecutar acción de salida. |
| CPN05 | Regreso sin sesión autorizada | Mostrar inicio de sesión. |
| CPN06 | Registro duplicado | IllegalStateException. |
| CPN07 | Registro con dependencias nulas | NullPointerException. |
| CPN08 | Registro conjunto CU12 y CU14 | Ambos botones disponibles. |
| CPN09 | Acceso desde otros roles | No mostrar CU14. |
| CPN10 | Abandonar CU14 mediante navegación | Ejecutar acción de salida. |

### Correspondencia con las pruebas JUnit

Clase: `NavegadorGestionAgendasTest.java`.

| Caso | Método JUnit |
|---|---|
| CPN01 | cpn01RegistraGestionAgendas |
| CPN02 | cpn02PermiteAccesoAdministrativo |
| CPN03 | cpn03RechazaAccesoNoAutorizado |
| CPN04 | cpn04VuelveAlAreaAdministrativa |
| CPN05 | cpn05VuelveAlInicioSesionSinAutorizacion |
| CPN06 | cpn06RechazaRegistroDuplicado |
| CPN07 | cpn07RechazaDependenciasNulas |
| CPN08 | cpn08CoexistenGestionPacientesYAgendas |
| CPN09 | cpn09OtrosRolesNoAccedenAgendas |
| CPN10 | cpn10EjecutaSalidaAlCambiarTarjeta |

Las pruebas utilizan el navegador común de la aplicación y la vista real de gestión de agendas.

Se comprueba el registro de la pantalla CU14, el acceso según el rol y la autorización de la sesión, la navegación de entrada y salida y el rechazo de dependencias nulas o registros duplicados.

Se verifica especialmente la coexistencia de las opciones de gestión de pacientes (CU12) y gestión de agendas (CU14) en el área administrativa, evitando regresiones en la navegación común.

Las operaciones gráficas se ejecutan en el EDT, sin crear ventanas JFrame ni modificar la visibilidad de los métodos privados de las clases de producción.

Para comprobar la navegación se utilizan componentes Swing y contadores de las acciones de entrada y salida.

Las restricciones de navegación del cliente no sustituyen los mecanismos de autorización del servidor.

## 11. Pruebas de la vista

| Caso | Situación | Resultado esperado |
|---|---|---|
| CPV01 | Introducir datos en los campos | Los getters devuelven los valores introducidos. |
| CPV02 | Mostrar lista de huecos | Filas y columnas correctas. |
| CPV03 | Mostrar los tres estados | Estados visibles correctamente. |
| CPV04 | Seleccionar una fila | Obtener el identificador correspondiente. |
| CPV05 | Ninguna fila seleccionada | Identificador nulo y botones de gestión deshabilitados. |
| CPV06 | Limpiar formulario | Campos, tabla, selección y mensaje vacíos. |
| CPV07 | Mostrar mensaje de éxito | Texto y color correspondientes. |
| CPV08 | Mostrar mensaje de error | Texto y color correspondientes. |
| CPV09 | Activar estado de carga | Controles deshabilitados. |
| CPV10 | Desactivar estado de carga | Controles restaurados según selección. |
| CPV11 | Registrar y ejecutar acciones | Invocar los listeners correspondientes. |
| CPV12 | Intentar editar una celda | Tabla no editable. |
| CPV13 | Sustituir los huecos mostrados | Eliminar filas y selección anteriores. |

### Correspondencia con las pruebas JUnit

Clase: `VistaGestionAgendasTest.java`.

| Caso | Método JUnit |
|---|---|
| CPV01 | cpv01RecogeDatosIntroducidos |
| CPV02 | cpv02MuestraHuecosEnTabla |
| CPV03 | cpv03MuestraLosTresEstados |
| CPV04 | cpv04ObtieneHuecoSeleccionado |
| CPV05 | cpv05SinSeleccionDeshabilitaAcciones |
| CPV06 | cpv06LimpiaFormulario |
| CPV07 | cpv07MuestraMensajeExito |
| CPV08 | cpv08MuestraMensajeError |
| CPV09 | cpv09DeshabilitaControlesDuranteCarga |
| CPV10 | cpv10RestauraControlesTrasCarga |
| CPV11 | cpv11EjecutaAccionesRegistradas |
| CPV12 | cpv12TablaNoEditable |
| CPV13 | cpv13SustituyeHuecosAnteriores |

Las pruebas utilizan la vista Swing real y ejecutan las operaciones gráficas en el EDT.

Los componentes se localizan dentro de la jerarquía Swing sin modificar la visibilidad de los atributos privados de la vista.

No se crean ventanas JFrame ni se utilizan dobles de prueba para sustituir la vista.

## 12. Pruebas de configuración

| Caso | Situación | Resultado esperado |
|---|---|---|
| CPF01 | Crear aplicación con CU00 y CU14 | Registrar gestión de agendas. |
| CPF02 | Crear aplicación con los seis CU | Conservar las funcionalidades existentes. |
| CPF03 | Autenticación nula | NullPointerException. |
| CPF04 | Gestión de agendas nula | NullPointerException. |
| CPF05 | Dependencias nulas en composición completa | NullPointerException. |
| CPF06 | Crear aplicación sin CU14 | No registrar gestión de agendas. |

### Correspondencia con las pruebas JUnit

Clase: `GestionAgendasAdaptadorTest.java`.

Ubicación:

`servidor/src/test/java/es/uclm/esi/iso2/controlador/`

| Caso | Método JUnit |
|---|---|
| CPA01 | cpa01ConvierteHuecoAgendaADto |
| CPA02 | cpa02ConvierteAgendaVacia |
| CPA03 | cpa03ConvierteTodosLosEstados |
| CPA04 | cpa04DelegaHabilitacionYConvierteResultado |
| CPA05 | cpa05DelegaBloqueoYDevuelveResultado |
| CPA06 | cpa06DelegaDesbloqueoYDevuelveResultado |
| CPA07 | cpa07PropagaExcepcionesDelServicio |
| CPA08 | cpa08RechazaServicioNulo |

Se comprueba que el adaptador delega las operaciones al servicio real del servidor sin duplicar sus reglas de negocio.

Las pruebas verifican la conversión de los objetos de dominio a DTO, la conversión de los estados, la delegación de las operaciones, la propagación de las excepciones y el rechazo de dependencias nulas.

### Resultados

- Fecha de ejecución: 04/12/2026.
- Pruebas ejecutadas: 8.
- Pruebas superadas: 8.
- Fallos: 0.
- Errores: 0.
- Pruebas omitidas: 0.
- Resultado: BUILD SUCCESS.

## 14. Pruebas de integración

Las pruebas se encuentran en:

`servidor/src/test/java/es/uclm/esi/iso2/integracion/cu14/`

Se utilizan los componentes reales:

- VistaGestionAgendas.
- ControladorGestionAgendas.
- EstadoGestionAgendas.
- GestionAgendas.
- GestionAgendasAdaptador.
- GestionAgendasMedicosImpl.
- RepositorioAgendasMedicos.

Se utiliza la arquitectura común de CU00 para las pruebas de autenticación y navegación conjunta.

El proveedor externo SSO puede simularse mediante ProveedorSSOMock cuando sea necesario.

### 14.1. Casos de integración

Datos de referencia:

- Médico: MED-101.
- Fecha: 2026-12-04.
- Hueco disponible: 09:00–09:30.
- Hueco ocupado: 09:30–10:00.
- Hueco bloqueado: 10:00–10:30.

Cada prueba prepara los datos necesarios de manera independiente.

| Caso | Operación | Resultado esperado |
|---|---|---|
| CPI01 | Consultar agenda con huecos | Mostrar identificadores, horas y estados reales. |
| CPI02 | Consultar agenda vacía | Mostrar tabla vacía y mensaje informativo. |
| CPI03 | Habilitar hueco 11:00–11:30 | Crear hueco DISPONIBLE y mostrarlo. |
| CPI04 | Habilitar hueco solapado | Rechazo del servidor sin crear huecos. |
| CPI05 | Habilitar hueco con horas iguales | Rechazo del servidor. |
| CPI06 | Habilitar hueco con fin anterior al inicio | Rechazo del servidor. |
| CPI07 | Habilitar hueco contiguo | Creación correcta sin solapamiento. |
| CPI08 | Bloquear hueco disponible | Estado BLOQUEADO en servidor y vista. |
| CPI09 | Bloquear hueco ocupado | Rechazo y conservación del estado OCUPADO. |
| CPI10 | Desbloquear hueco bloqueado | Estado DISPONIBLE en servidor y vista. |
| CPI11 | Desbloquear hueco disponible | Rechazo y conservación del estado. |
| CPI12 | Desbloquear hueco ocupado | Rechazo y conservación del estado. |
| CPI13 | Introducir fecha inválida | Rechazo local sin delegar al servidor. |
| CPI14 | Introducir motivo vacío | Rechazo local sin modificar el hueco. |
| CPI15 | Consultar otro médico o fecha | Mostrar únicamente los huecos correspondientes. |
| CPI16 | Autenticación administrativa | Acceso a CU14 desde CU00. |
| CPI17 | Autenticación con otros roles | CU14 no disponible en la navegación. |
| CPI18 | Bloquear hueco inexistente tras consultar | Rechazo del servidor. |
| CPI19 | Desbloquear hueco inexistente tras consultar | Rechazo del servidor. |
| CPI20 | Habilitar intervalo 00:00–00:30 | Creación correcta si no existe solapamiento. |
| CPI21 | Habilitar intervalo 23:30–23:59 | Creación correcta si no existe solapamiento. |

### 14.2. Correspondencia con las pruebas JUnit

Clase: `GestionAgendasCu14IntegracionTest.java`.

Ubicación:

`servidor/src/test/java/es/uclm/esi/iso2/integracion/cu14/`

| Caso | Método JUnit |
|---|---|
| CPI01 | cpi01ConsultaAgendaConHuecos |
| CPI02 | cpi02ConsultaAgendaVacia |
| CPI03 | cpi03HabilitaHuecoCorrectamente |
| CPI04 | cpi04RechazaSolapamientoHorario |
| CPI05 | cpi05RechazaHorasIguales |
| CPI06 | cpi06RechazaIntervaloInvertido |
| CPI07 | cpi07PermiteHuecoContiguo |
| CPI08 | cpi08BloqueaHuecoDisponible |
| CPI09 | cpi09RechazaBloqueoHuecoOcupado |
| CPI10 | cpi10DesbloqueaHuecoBloqueado |
| CPI11 | cpi11RechazaDesbloqueoHuecoDisponible |
| CPI12 | cpi12RechazaDesbloqueoHuecoOcupado |
| CPI13 | cpi13RechazaFechaInvalida |
| CPI14 | cpi14RechazaMotivoVacio |
| CPI15 | cpi15FiltraPorMedicoYFecha |
| CPI16 | cpi16PermiteOperacionAdministrativo |
| CPI17 | cpi17RechazaOperacionesOtrosRoles |
| CPI18 | cpi18RechazaBloqueoHuecoInexistente |
| CPI19 | cpi19RechazaDesbloqueoHuecoInexistente |
| CPI20 | cpi20HabilitaHuecoInicioDelDia |
| CPI21 | cpi21HabilitaHuecoFinalDelDia |

Las pruebas comprueban la integración entre la interfaz gráfica, el controlador, los contratos compartidos, el adaptador y los servicios reales del servidor.

Se verifica que las operaciones llegan al servicio correspondiente, que las reglas de negocio se aplican en el servidor y que los resultados se presentan correctamente en el cliente.

También se comprueba la validación de entradas, las restricciones de acceso según el rol, el tratamiento de errores funcionales y los valores límite de los intervalos horarios.

### 14.3. Resultados

- Fecha de ejecución: 04/12/2026.
- Pruebas ejecutadas: 21.
- Pruebas superadas: 21.
- Fallos: 0.
- Errores: 0.
- Pruebas omitidas: 0.
- Resultado: BUILD SUCCESS.

### 14.4. Limitaciones

La integración se realiza mediante llamadas Java dentro de una misma JVM, conforme a la decisión D-0013.

No constituye una prueba de comunicación entre procesos, de conexión a un sistema hospitalario real ni de persistencia permanente.

El control del rol en el cliente no sustituye la autorización del servidor.

## 15. Comprobaciones visuales manuales

| Caso | Comprobación |
|---|---|
| CPM01 | Apertura de la aplicación común. |
| CPM02 | Acceso administrativo a gestión de agendas. |
| CPM03 | Legibilidad de campos, tabla y botones. |
| CPM04 | Consulta de agenda y presentación de estados. |
| CPM05 | Habilitación de un nuevo hueco. |
| CPM06 | Bloqueo de un hueco con motivo. |
| CPM07 | Desbloqueo de un hueco. |
| CPM08 | Presentación de errores y mensajes sin recortes. |
| CPM09 | Deshabilitación de controles durante operaciones. |
| CPM10 | Regreso al área administrativa. |
| CPM11 | Disponibilidad conjunta de CU12 y CU14. |
| CPM12 | Ausencia de acceso desde otros roles. |

Se han guardado capturas representativas de las comprobaciones realizadas.

Los resultados y las evidencias gráficas se recogen en el apartado 18.5.

## 16. Implementación de las pruebas

Las pruebas unitarias del cliente se encuentran bajo:

`cliente/src/test/java/es/uclm/esi/iso2/cliente/`

Organización:

- `modelo/EstadoGestionAgendasTest.java`
- `vista/VistaGestionAgendasTest.java`
- `controlador/ControladorGestionAgendasTest.java`
- `navegacion/NavegadorGestionAgendasTest.java`
- `configuracion/AplicacionClienteGestionAgendasTest.java`

Las pruebas del adaptador se encuentran en:

`servidor/src/test/java/es/uclm/esi/iso2/controlador/`

- `GestionAgendasAdaptadorTest.java`

Las pruebas de integración y las demostraciones gráficas se encuentran en:

`servidor/src/test/java/es/uclm/esi/iso2/integracion/cu14/`

- `GestionAgendasCu14IntegracionTest.java`
- `DemoGestionAgendasCu14.java`
- `DemoNavegacionAdministrativaCu14.java`

El lanzador DemoGestionAgendasCu14 permite realizar una demostración gráfica de las operaciones específicas del CU14.

El lanzador DemoNavegacionAdministrativaCu14 permite comprobar la coexistencia de CU12 y CU14 en el área administrativa mediante la arquitectura común del cliente.

Las pruebas Swing deben cumplir los siguientes requisitos:

- Ejecutar las operaciones gráficas en el EDT.
- Poder ejecutarse en modo headless.
- No abrir ventanas JFrame durante los tests automáticos.
- Utilizar esperas controladas con tiempo límite.
- No utilizar Thread.sleep como mecanismo de sincronización.
- No modificar la visibilidad de métodos privados únicamente para aumentar la cobertura.
- Utilizar dobles de prueba solo cuando sean necesarios.

Los lanzadores de demostración se mantienen dentro del entorno de pruebas y no forman parte del código de producción.

La correspondencia entre los identificadores de los casos de prueba, las clases JUnit y los métodos asociados se recoge en los apartados anteriores, permitiendo mantener la trazabilidad entre el diseño y la implementación de las pruebas.

## 17. Criterios de aceptación

- Superación de las pruebas unitarias.
- Cobertura Each-Use de las clases definidas.
- Cobertura Pairwise de las combinaciones especificadas.
- Delegación correcta de las cuatro operaciones.
- Presentación correcta de los resultados.
- Tratamiento de errores funcionales y técnicos.
- Ausencia de operaciones simultáneas problemáticas.
- Ejecución de las llamadas al servicio fuera del EDT.
- Actualización gráfica en el EDT.
- Navegación correcta según el rol.
- Conservación de los demás casos de uso.
- Superación de las pruebas de integración y regresión.
- Cobertura de líneas superior al 80 %.
- Cobertura de ramas igual o superior al 65 %.
- Duplicación de código inferior al 3 %.
- Registro de los resultados reales.
- Verificación mediante mvn clean verify.
- Revisión humana del código y las pruebas.
- Superación de la integración continua en GitHub.

## 18. Resultados de ejecución

### 18.1. Regresión previa a las pruebas específicas

- Fecha: 04/12/2026, 00:48:25.
- Rama: `feature/CU14-cliente`.
- Commit base: `c65f32e`.
- Estado: cambios locales de CU14 sin commit.
- Versión del cliente: 1.5.0-SNAPSHOT.
- Comando: `mvn test`.
- Resultado: BUILD SUCCESS.
- Tiempo total: 44,368 segundos.

| Ámbito | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Cliente | 298 | 298 | 0 | 0 | 0 |
| Servidor | 743 | 743 | 0 | 0 | 0 |
| **Total** | **1041** | **1041** | **0** | **0** | **0** |

Estos resultados corresponden a las pruebas existentes del proyecto tras incorporar los cambios del cliente CU14.

No incluyen todavía las pruebas específicas diseñadas en este documento.

### 18.2. Resultados de las pruebas específicas del cliente CU14

Las pruebas específicas del CU14 se han ejecutado el 04/12/2026 en la rama `feature/CU14-cliente`, utilizando Java 21, Maven 3.9.16 y JUnit Jupiter 6.1.3.

| Clase de prueba | Pruebas ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| EstadoGestionAgendasTest | 6 | 6 | 0 | 0 | 0 |
| VistaGestionAgendasTest | 13 | 13 | 0 | 0 | 0 |
| ControladorGestionAgendasTest | 84 | 84 | 0 | 0 | 0 |
| NavegadorGestionAgendasTest | 10 | 10 | 0 | 0 | 0 |
| AplicacionClienteGestionAgendasTest | 6 | 6 | 0 | 0 | 0 |
| GestionAgendasAdaptadorTest | 8 | 8 | 0 | 0 | 0 |
| GestionAgendasCu14IntegracionTest | 21 | 21 | 0 | 0 | 0 |
| **Total** | **148** | **148** | **0** | **0** | **0** |

Distribución de las pruebas:

| Tipo de prueba | Número de pruebas |
|---|---:|
| Pruebas unitarias del cliente | 119 |
| Pruebas específicas del adaptador | 8 |
| Pruebas de integración cliente-servidor | 21 |
| **Total** | **148** |

Se han superado las 127 pruebas unitarias y del adaptador, así como las 21 pruebas de integración implementadas para el CU14.

Las pruebas permiten comprobar las operaciones de consulta, habilitación, bloqueo y desbloqueo de huecos, así como la validación de entradas, el tratamiento de errores, la navegación, la gestión de la sesión y la comunicación entre el cliente y los servicios reales del servidor.

Las pruebas de integración se han realizado dentro de la misma JVM, conforme a la decisión D-0013.

### 18.3. Resultados de cobertura JaCoCo

- Fecha de obtención de los informes: 04/12/2026.
- Herramienta: JaCoCo 0.8.16.
- Comando: `mvn verify`.
- Versión del cliente durante la ejecución: 1.5.0-SNAPSHOT.

Los porcentajes se han calculado a partir del número de líneas y ramas cubiertas respecto al total correspondiente.

#### Cobertura global por módulos

| Módulo | Líneas cubiertas | Líneas totales | Cobertura de líneas | Ramas cubiertas | Ramas totales | Cobertura de ramas |
|---|---:|---:|---:|---:|---:|---:|
| Cliente | 1953 | 2040 | 95,74 % | 527 | 622 | 84,73 % |
| Servidor | 701 | 757 | 92,60 % | 334 | 387 | 86,30 % |

#### Cobertura específica de las nuevas clases del CU14

| Clase | Cobertura de líneas | Cobertura de ramas |
|---|---:|---:|
| EstadoGestionAgendas | 100 % | No aplica |
| VistaGestionAgendas | 100 % | 100 % |
| ControladorGestionAgendas | 90,72 % | 78,95 % |
| GestionAgendasAdaptador | 100 % | 100 % |

Las clases internas de la vista y del controlador se han incluido en el cálculo de sus respectivas clases principales.

La clase EstadoGestionAgendas no contiene ramas de decisión contabilizadas por JaCoCo, por lo que este criterio no resulta aplicable.

#### Cobertura de las clases comunes modificadas

| Clase | Cobertura de líneas | Cobertura de ramas |
|---|---:|---:|
| NavegadorAplicacion | 100 % | 87,80 % |
| AplicacionCliente | 84,26 % | 65 % |

#### Cobertura de las clases existentes del servidor relacionadas con CU14

| Clase | Cobertura de líneas | Cobertura de ramas |
|---|---:|---:|
| GestionAgendasMedicosImpl | 100 % | 97,73 % |
| RepositorioAgendasMedicos | 100 % | 100 % |
| HuecoAgenda | 100 % | 100 % |

#### Evaluación de los resultados

Los módulos cliente y servidor superan los objetivos establecidos en el Plan de Gestión de la Calidad: cobertura de líneas superior al 80 % y cobertura de ramas igual o superior al 65 %.

Las nuevas clases del CU14 y las clases comunes modificadas también cumplen los umbrales de cobertura aplicables.

Los informes completos se encuentran en:

- `cliente/target/site/jacoco/index.html`
- `servidor/target/site/jacoco/index.html`

Los informes CSV utilizados para obtener los porcentajes se encuentran en:

- `cliente/target/site/jacoco/jacoco.csv`
- `servidor/target/site/jacoco/jacoco.csv`

Las capturas de cobertura deberán incorporarse al directorio de evidencias con los siguientes nombres:

- `docs/pruebas/evidencias/CU14/13-cobertura-cliente.png`
- `docs/pruebas/evidencias/CU14/14-cobertura-servidor.png`

Los resultados corresponden a la ejecución local de mvn verify y deberán comprobarse nuevamente mediante una ejecución limpia antes de la integración definitiva.

El análisis de duplicación se recoge en el apartado 18.6.

La revisión humana independiente permanece pendiente.

### 18.4. Resultados de la verificación global

Tras finalizar la implementación y las pruebas específicas del CU14, se ha ejecutado `mvn verify` desde la raíz del proyecto para comprobar la integración con los demás casos de uso.

Datos de ejecución:

- Fecha: 04/12/2026, 01:46:40.
- Rama: `feature/CU14-cliente`.
- Commit base: `c65f32e`.
- Estado: cambios locales de CU14 sin commit.
- Versión del cliente durante la ejecución: 1.5.0-SNAPSHOT.
- Comando: `mvn verify`.
- Tiempo total: 57,850 segundos.
- Resultado: BUILD SUCCESS.

| Módulo | Pruebas ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Cliente | 417 | 417 | 0 | 0 | 0 |
| Servidor | 772 | 772 | 0 | 0 | 0 |
| **Total** | **1189** | **1189** | **0** | **0** | **0** |

La ejecución conjunta no ha detectado regresiones en las pruebas automatizadas existentes.

El número total de pruebas ha aumentado de 1041 a 1189 tras incorporar las 148 pruebas específicas del cliente CU14.

Los informes de ejecución de las pruebas se encuentran en:

- `cliente/target/surefire-reports/`
- `servidor/target/surefire-reports/`

#### Incidencia durante la ejecución de Maven

Durante el intento de ejecución de `mvn clean verify` se produjo un error en la fase de limpieza debido a la imposibilidad de eliminar el directorio `contratos/target/test-classes`.

El error se produjo antes de la compilación y ejecución de las pruebas.

Como alternativa temporal, se ejecutó `mvn verify`, obteniendo resultados satisfactorios.

No se ha determinado de manera definitiva la causa del problema de eliminación del directorio.

La ejecución definitiva de `mvn clean verify` queda pendiente de repetición antes de la integración de la rama.

Tras la actualización de la versión del cliente a 1.6.0-SNAPSHOT también será necesario comprobar nuevamente la compilación y las pruebas.

#### Evaluación de los criterios de calidad

| Criterio de calidad | Resultado |
|---|---|
| Compilación correcta | Cumplido en la ejecución registrada |
| Ausencia de fallos y errores en las pruebas | Cumplido |
| Superación de las pruebas específicas de CU14 | Cumplido |
| Superación de las pruebas de integración | Cumplido |
| Superación de las pruebas de regresión | Cumplido |
| Cobertura de líneas superior al 80 % | Cumplido |
| Cobertura de ramas igual o superior al 65 % | Cumplido |
| Duplicación de código inferior al 3 % | Cumplido según la medición local mediante PMD CPD |
| Verificación mediante mvn clean verify | Pendiente |
| Verificación de la versión 1.6.0-SNAPSHOT | Pendiente |
| Revisión humana independiente | Pendiente |
| Integración continua en GitHub | Pendiente |

Los resultados obtenidos permiten comprobar el funcionamiento del cliente CU14 y su compatibilidad con las funcionalidades existentes.

La aceptación definitiva queda condicionada a la superación de las comprobaciones pendientes.

### 18.5. Resultados de las pruebas manuales y evidencias gráficas

- Fecha de ejecución: 04/12/2026.
- Rama: `feature/CU14-cliente`.
- Versión del cliente durante las pruebas: 1.5.0-SNAPSHOT.

Se ha realizado una demostración gráfica del CU14 mediante el lanzador `DemoGestionAgendasCu14.java`, utilizando los servicios reales del servidor, almacenamiento en memoria y un proveedor SSO simulado.

También se ha ejecutado el lanzador `DemoNavegacionAdministrativaCu14.java` para comprobar la composición conjunta de los casos de uso y, especialmente, la convivencia de CU12 y CU14 en el área administrativa.

| Caso | Comprobación | Resultado |
|---|---|---|
| CPM01 | Apertura de la aplicación | Superado |
| CPM02 | Acceso como administrativo | Superado |
| CPM03 | Legibilidad y distribución de los elementos | Superado con observaciones |
| CPM04 | Consulta de la agenda diaria | Superado |
| CPM05 | Habilitación de un nuevo hueco | Superado |
| CPM06 | Bloqueo de un hueco disponible | Superado |
| CPM07 | Desbloqueo de un hueco bloqueado | Superado |
| CPM08 | Visualización de mensajes de error | Superado |
| CPM09 | Estado de carga durante las operaciones | Verificado mediante pruebas automatizadas. Pendiente de comprobación visual específica |
| CPM10 | Regreso al área administrativa y limpieza del formulario | Superado |
| CPM11 | Convivencia de CU12 y CU14 | Superado |
| CPM12 | Restricción de acceso desde otros roles | Comprobado mediante pruebas automatizadas y demostración de los roles |

#### Evidencias gráficas

Las capturas obtenidas durante la demostración se encuentran en:

`docs/pruebas/evidencias/CU14/`

| Evidencia | Archivo |
|---|---|
| Acceso al CU14 | [01-acceso-agendas.png](evidencias/CU14/01-acceso-agendas.png) |
| Consulta de la agenda diaria | [02-consulta-agenda.png](evidencias/CU14/02-consulta-agenda.png) |
| Habilitación de un hueco | [03-habilitar-hueco.png](evidencias/CU14/03-habilitar-hueco.png) |
| Bloqueo de un hueco | [04-bloquear-hueco.png](evidencias/CU14/04-bloquear-hueco.png) |
| Desbloqueo de un hueco | [05-desbloquear-hueco.png](evidencias/CU14/05-desbloquear-hueco.png) |
| Rechazo del bloqueo de un hueco ocupado | [06-error-hueco-ocupado.png](evidencias/CU14/06-error-hueco-ocupado.png) |
| Validación de una fecha incorrecta | [07-error-fecha.png](evidencias/CU14/07-error-fecha.png) |
| Limpieza del formulario al volver a entrar | [08-reentrada-agendas.png](evidencias/CU14/08-reentrada-agendas.png) |
| Área del paciente | [09-acceso-paciente.png](evidencias/CU14/09-acceso-paciente.png) |
| Área del médico | [10-acceso-medico.png](evidencias/CU14/10-acceso-medico.png) |
| Área del administrador | [11-acceso-administrador.png](evidencias/CU14/11-acceso-administrador.png) |
| Navegación conjunta de CU12 y CU14 | [12-navegacion-conjunta-CU12-CU14.png](evidencias/CU14/12-navegacion-conjunta-CU12-CU14.png) |

#### Observaciones de usabilidad

- La interfaz presenta una distribución de los elementos organizada según las operaciones disponibles.
- Los mensajes de éxito y error se diferencian visualmente mediante el color.
- Los botones de bloqueo y desbloqueo se deshabilitan cuando no existe un hueco seleccionado.
- Se ha observado que el identificador del médico puede quedar parcialmente oculto en el campo de texto. Se recomienda revisar su visualización.
- Durante la primera introducción de las horas se mostró un mensaje de formato incorrecto. Al introducir nuevamente los valores, la operación se realizó correctamente. No se ha reproducido la incidencia ni se ha determinado su causa.
- La navegación conjunta permite acceder a CU12 y CU14 y regresar al área administrativa sin perder ninguna de las opciones.

#### Limitaciones de la demostración

La comunicación entre cliente y servidor se realiza dentro de la misma JVM, conforme a la decisión D-0013.

La demostración no implica una conexión real con sistemas hospitalarios externos ni persistencia permanente de los datos.

La deshabilitación de controles durante operaciones pendientes se ha comprobado mediante pruebas automatizadas, aunque queda pendiente una comprobación visual específica debido a la rapidez de las operaciones locales.

### 18.6. Análisis de duplicación de código

- Fecha de ejecución: 04/12/2026.
- Herramienta: PMD Copy/Paste Detector (CPD).
- Maven PMD Plugin: 3.26.0.
- Versión de PMD: 7.7.0.
- Rama: `feature/CU14-cliente`.
- Versión del cliente durante la ejecución: 1.5.0-SNAPSHOT.
- Resultado: BUILD SUCCESS.
- Tiempo total: 20,878 segundos.

Comando ejecutado:

`mvn org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd`

#### Resultados obtenidos

| Módulo | Líneas totales | Líneas duplicadas | Porcentaje de duplicación | Resultado |
|---|---:|---:|---:|---|
| Cliente | 3943 | 38 | 0,96 % | Cumple |
| Servidor | 2204 | 0 | 0,00 % | Cumple |
| Contratos | 321 | 0 | 0,00 % | Cumple |

El porcentaje se ha calculado a partir de las líneas físicas duplicadas detectadas por CPD respecto al total de líneas de los archivos Java de producción de cada módulo.

Para obtener el número de líneas duplicadas se han procesado los informes XML generados por CPD, evitando contabilizar varias veces las líneas coincidentes dentro de un mismo archivo.

La fórmula utilizada es:

Porcentaje de duplicación = (Líneas duplicadas / Líneas totales) × 100.

El análisis se ha realizado de forma independiente para cada módulo y sobre el código Java de producción ubicado en src/main/java.

No se incluyen los archivos de pruebas ni se realiza una comparación de duplicación entre módulos.

#### Informes generados

- `cliente/target/cpd.xml`
- `servidor/target/cpd.xml`
- `contratos/target/cpd.xml`

#### Evaluación de los resultados

Los tres módulos cumplen el umbral de duplicación inferior al 3 % establecido en el Plan de Gestión de la Calidad, según la métrica local utilizada.

Esta comprobación complementa los resultados de las pruebas automatizadas y los informes de cobertura de JaCoCo.

La métrica obtenida mediante CPD no implica una equivalencia directa con las métricas de duplicación de otras herramientas de análisis estático.

La revisión humana independiente continúa siendo necesaria para comprobar la calidad del código, la ausencia de duplicaciones innecesarias y el cumplimiento de las decisiones arquitectónicas.

### 18.7. Gestión de incidencias y defectos

Durante las pruebas automatizadas específicas y las pruebas de regresión no se han detectado fallos ni errores.

Se han registrado las siguientes incidencias y observaciones durante las comprobaciones locales:

| Incidencia u observación | Descripción | Estado |
|---|---|---|
| Limpieza de Maven | Imposibilidad de eliminar contratos/target/test-classes durante mvn clean verify. | Pendiente de resolver y repetir la ejecución. |
| Visualización del identificador del médico | El contenido del campo puede quedar parcialmente oculto. | Observación de usabilidad pendiente de revisión. |
| Introducción de horas | En un primer intento se mostró un error de formato. La operación se realizó correctamente al repetir la introducción de los datos. | No reproducida. Causa no determinada. |

La incidencia de Maven no constituye un defecto funcional demostrado del CU14, ya que se produjo antes de la compilación y ejecución de las pruebas.

Las observaciones de usabilidad deberán valorarse durante la revisión independiente.

Si se identifica un defecto reproducible, se registrará en la issue correspondiente, indicando el comportamiento esperado, el comportamiento obtenido, los pasos necesarios para reproducirlo y las pruebas asociadas.

Las correcciones realizadas deberán acompañarse de las correspondientes pruebas de regresión y de una nueva ejecución de las comprobaciones de calidad.

## 19. Observaciones y limitaciones

El número de ejecuciones JUnit puede ser diferente del número de casos diseñados debido al uso de pruebas parametrizadas.

Las pruebas del cliente no sustituyen las pruebas del servicio real del servidor.

La cobertura Pairwise de habilitación se realiza sobre clases agrupadas en niveles válidos e inválidos, complementándose mediante Each-Use y casos adicionales.

La arquitectura implementada respeta la separación entre cliente, servidor y contratos compartidos, utilizando los servicios reales del servidor y evitando duplicar las reglas de negocio en el cliente.

La integración se realiza dentro de una misma JVM, conforme a la decisión D-0013.

La autorización en el servidor, la comunicación entre procesos, la persistencia permanente y la composición ejecutable de producción no quedan demostradas mediante estas pruebas.

Las pruebas realizadas corresponden a la versión 1.5.0-SNAPSHOT del cliente con los cambios locales de CU14 incorporados.

Se ha actualizado localmente la versión del cliente y su dependencia de pruebas en el servidor a 1.6.0-SNAPSHOT, manteniendo las versiones del servidor, los contratos y la release global.

La nueva versión deberá confirmarse con el equipo y verificarse antes de su integración.

### Tareas completadas

- Diseño de las pruebas del cliente CU14.
- Definición de las clases de equivalencia.
- Diseño Each-Use y Pairwise.
- Implementación de las pruebas unitarias.
- Implementación de las pruebas del adaptador.
- Implementación de las pruebas de integración.
- Ejecución de las 148 pruebas específicas del CU14.
- Ejecución de las 1189 pruebas globales mediante mvn verify.
- Obtención de los resultados de cobertura mediante JaCoCo.
- Análisis local de duplicación mediante PMD CPD.
- Demostración gráfica de las operaciones del CU14.
- Comprobación de la navegación según el rol.
- Comprobación de la convivencia de CU12 y CU14.
- Obtención de las doce capturas de la demostración.
- Elaboración del diagrama de diseño del cliente mediante PlantUML.
- Actualización local de la versión del cliente a 1.6.0-SNAPSHOT.
- Registro de la correspondencia individual de los métodos JUnit del adaptador y de integración.

### Tareas pendientes

- Actualizar los diagramas correspondientes en Visual Paradigm.
- Incorporar las capturas de cobertura de JaCoCo al directorio de evidencias.
- Incorporar las evidencias adicionales de ejecución de las pruebas que sean necesarias.
- Realizar la comprobación visual específica del estado de carga.
- Revisar las observaciones de usabilidad detectadas.
- Resolver la incidencia de limpieza de Maven.
- Confirmar la versión del cliente con el equipo.
- Ejecutar nuevamente mvn clean verify con la versión definitiva.
- Registrar los resultados de la verificación definitiva.
- Registrar los commits asociados a la implementación y las pruebas.
- Actualizar la documentación correspondiente en la Wiki.
- Realizar la revisión humana independiente del código y las pruebas.
- Comprobar la integración continua en GitHub.
- Obtener la aprobación de la Pull Request por otro integrante del equipo.
- Integrar la rama feature/CU14-cliente en develop.

La aceptación definitiva del cliente CU14 queda condicionada a la realización de las comprobaciones pendientes y a la revisión y aprobación por otro integrante del equipo, conforme a la guía de implementación del cliente y al Plan de Gestión de la Calidad.