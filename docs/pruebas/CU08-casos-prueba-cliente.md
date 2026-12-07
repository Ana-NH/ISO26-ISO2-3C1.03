
# CU08 - Diseño de casos de prueba del cliente

## 1. Identificación del caso de uso

| Elemento | Descripción |
|---|---|
| Caso de uso | CU08 |
| Requisito funcional | RF08 |
| Nombre | Consultar estado de solicitudes y agendas disponibles |
| Actor principal | Médico |
| Fase | Construcción |
| Iteración | 4 |
| Release prevista | v0.4.0 |
| Módulo | Cliente |
| Versión de partida del cliente | 1.12.0-SNAPSHOT |
| Versión de contratos | 0.6.0-SNAPSHOT |
| Rama | feature/CU08-cliente |
| Issue principal | #15 |
| Issue del servidor | #116 |
| Issue del cliente | #117 |
| Versión final de la rama | 1.12.0-SNAPSHOT |
| Pull Request | #121 |
| Estado | Implementado, verificado e integrado en develop |

## 2. Objetivos de las pruebas

El objetivo de las pruebas es comprobar que el cliente del CU08 permite al médico autenticado consultar el estado de sus solicitudes y los huecos disponibles de su agenda, utilizando los contratos compartidos y los servicios del servidor.

Se pretende verificar el correcto funcionamiento de la interfaz gráfica, la gestión del estado de presentación, la validación de las fechas, la comunicación con el servidor y el tratamiento de los errores.

También se comprobará que la pantalla se integra correctamente en la aplicación común del CU00, que no permite consultas simultáneas y que no muestra información perteneciente a sesiones anteriores.

## 3. Alcance

Las pruebas abarcan los siguientes componentes:

- EstadoConsultaSolicitudesAgendas.
- VistaConsultaSolicitudesAgendas.
- ControladorConsultaSolicitudesAgendas.
- ControladorAutenticacion.
- NavegadorAplicacion.
- AplicacionCliente.
- Contrato ConsultaSolicitudesAgendas.
- Integración con los servicios reales del servidor correspondientes al CU08.

No se duplicarán las pruebas de la lógica de negocio ya realizadas en el servidor. Las pruebas del cliente se centrarán en la presentación, la coordinación de las consultas y la correcta utilización del contrato.

La autorización definitiva de las operaciones corresponde al servidor.

## 4. Entorno de pruebas

| Elemento | Tecnología |
|---|---|
| Lenguaje | Java 21 |
| Interfaz gráfica | Swing |
| Arquitectura | MVC |
| Gestión de dependencias | Maven |
| Framework de pruebas | JUnit 6 |
| Cobertura | JaCoCo |
| Control de versiones | Git y GitHub |
| Análisis de calidad | SonarQube y CPD |
| Entorno de ejecución de pruebas Swing | Headless |
| Integración cliente-servidor | Misma JVM mediante contratos compartidos |

Las operaciones sobre los componentes Swing se realizarán desde el Event Dispatch Thread (EDT).

Las consultas al servidor se ejecutarán mediante SwingWorker. Para comprobar su comportamiento se utilizará un mecanismo de ejecución controlado, evitando depender de esperas temporales arbitrarias.

En las pruebas unitarias se utilizarán las implementaciones reales del modelo, la vista y el controlador, simulando únicamente las dependencias necesarias.

En las pruebas de integración se utilizarán los servicios reales del servidor y se simularán únicamente las dependencias externas necesarias.

## 5. Datos de prueba

Todos los datos utilizados serán ficticios y no contendrán información clínica real.

### 5.1. Usuarios y sesiones

| Identificador | Rol | Descripción |
|---|---|---|
| U01 | MEDICO | Médico autenticado con contrato CU08 asociado |
| U02 | MEDICO | Segundo médico autenticado |
| U03 | PACIENTE | Usuario sin acceso a CU08 |
| U04 | ADMINISTRATIVO | Usuario sin acceso a CU08 |
| U05 | ADMINISTRADOR | Usuario sin acceso a CU08 |
| U06 | MEDICO | Médico sin contrato CU08 asociado |
| U07 | Sin sesión | Usuario no autenticado |

### 5.2. Solicitudes

| Identificador | Estado |
|---|---|
| SOL001 | PENDIENTE |
| SOL002 | CITADA |
| SOL003 | REALIZADA |

Los estados de esta tabla se utilizarán como valores de presentación en las pruebas unitarias. En las pruebas de integración se utilizarán los estados reales generados por los servicios del servidor.

### 5.3. Huecos de agenda

| Identificador | Médico | Fecha | Hora de inicio | Hora de fin | Estado |
|---|---|---|---|---|---|
| H001 | AGE001 | 2026-12-06 | 09:00 | 09:30 | DISPONIBLE |
| H002 | AGE001 | 2026-12-06 | 10:00 | 10:30 | DISPONIBLE |
| H003 | AGE001 | 2026-12-07 | 11:00 | 11:30 | DISPONIBLE |
| H004 | AGE002 | 2026-12-06 | 12:00 | 12:30 | DISPONIBLE |
| H005 | AGE001 | 2026-12-06 | 13:00 | 13:30 | OCUPADO |
| H006 | AGE001 | 2026-12-06 | 14:00 | 14:30 | BLOQUEADO |

Los huecos ocupados, bloqueados o pertenecientes a otro médico se utilizarán para comprobar el filtrado realizado por el servidor durante las pruebas de integración.

El cliente no será responsable de aplicar dicho filtrado.

### 5.4. Fechas

| Identificador | Valor | Descripción |
|---|---|---|
| F01 | 2026-12-06 | Fecha válida |
| F02 | 2026-12-07 | Otra fecha válida |
| F03 | Cadena vacía | Fecha no introducida |
| F04 | 06/12/2026 | Formato incorrecto |
| F05 | 2026-02-30 | Fecha inexistente |
| F06 | 2028-02-29 | Fecha válida de año bisiesto |
| F07 | 2027-02-29 | Fecha inválida de año no bisiesto |
| F08 | 2026-13-01 | Mes inválido |
| F09 | 2026-12-00 | Día inválido |
| F10 | 2026-1-6 | Formato incompleto |
| F11 | abc | Entrada no numérica |
| F12 | Tres espacios | Entrada en blanco |

Para garantizar la reproducibilidad de las pruebas se utilizará un reloj fijo cuando sea necesario comprobar la fecha inicial.

## 6. Clases de equivalencia

Se identifican las siguientes clases de equivalencia para las entradas y condiciones relevantes del cliente.

| Parámetro | Clase | Valores representativos | Validez |
|---|---|---|---|
| Sesión | CE01 | Médico autenticado con contrato asociado | Válida |
| Sesión | CE02 | Paciente, administrativo o administrador | Inválida |
| Sesión | CE03 | Ausencia de sesión | Inválida |
| Sesión | CE04 | Médico sin contrato asociado | Inválida |
| Sesión | CE05 | Sesión anterior o sustituida | Inválida |
| Fecha | CE06 | 2026-12-06 | Válida |
| Fecha | CE07 | 2028-02-29 | Válida |
| Fecha | CE08 | Cadena vacía o espacios | Inválida |
| Fecha | CE09 | 06/12/2026, abc, 2026-1-6 | Inválida |
| Fecha | CE10 | 2026-02-30, 2027-02-29 | Inválida |
| Fecha | CE11 | 2026-13-01, 2026-12-00 | Inválida |
| Resultado | CE12 | Lista vacía | Válida |
| Resultado | CE13 | Lista con un elemento | Válida |
| Resultado | CE14 | Lista con varios elementos | Válida |
| Resultado | CE15 | Lista nula | Inválida |
| Resultado | CE16 | Lista con elementos nulos | Inválida |
| Respuesta del servidor | CE17 | Consulta completada correctamente | Válida |
| Respuesta del servidor | CE18 | IllegalStateException | Error |
| Respuesta del servidor | CE19 | Otra excepción de ejecución | Error |
| Estado de pantalla | CE20 | Pantalla activa sin consulta pendiente | Válida |
| Estado de pantalla | CE21 | Pantalla activa con consulta pendiente | No permite otra consulta |
| Estado de pantalla | CE22 | Pantalla inactiva | No permite consultas |
| Contexto | CE23 | Misma sesión y mismo contrato | Vigente |
| Contexto | CE24 | Sesión cerrada o sustituida | Obsoleto |
| Contexto | CE25 | Contrato sustituido | Obsoleto |
| Ejecución | CE26 | Inicio correcto del SwingWorker | Válida |
| Ejecución | CE27 | Fallo al iniciar el SwingWorker | Error |

### 6.1. Trazabilidad de las clases de equivalencia

| Clase | Casos de prueba asociados |
|---|---|
| CE01 | C01, EU01, EU02 |
| CE02 | C02-C04, EU09 |
| CE03 | EU10 |
| CE04 | EU11 |
| CE05 | C50, C57 |
| CE06 | VL08, EU02 |
| CE07 | VL20 |
| CE08 | EU06, C33 |
| CE09 | EU07, VL07 |
| CE10 | EU08, VL19 |
| CE11 | VL13, VL14 |
| CE12 | VL01, VL04, EU03 |
| CE13 | VL02, VL05, EU01 |
| CE14 | VL03, VL06, EU02 |
| CE15 | EU05 |
| CE16 | M30, M31 |
| CE17 | PW01, PW05 |
| CE18 | EU04, PW03 |
| CE19 | C16, C35 |
| CE20 | M18, VL22 |
| CE21 | M19, VL23 |
| CE22 | M20, EU10 |
| CE23 | PW01, PW05 |
| CE24 | C48, C50, C57 |
| CE25 | C51 |
| CE26 | VL22, C68 |
| CE27 | C54, C55, C60 |

Las clases de equivalencia se comprueban mediante la reutilización
de las pruebas unitarias, de valores límite y combinatorias.

Esta trazabilidad evita contabilizar como nuevas ejecuciones los
casos de prueba que ya se han ejecutado mediante otras técnicas.

## 7. Análisis de valores límite

Se comprobarán los límites relacionados con el número de resultados y la validación de las fechas.

| ID | Parámetro | Valor de prueba | Resultado esperado |
|---|---|---|---|
| VL01 | Número de solicitudes | 0 | Tabla vacía y mensaje informativo |
| VL02 | Número de solicitudes | 1 | Una fila en la tabla |
| VL03 | Número de solicitudes | 2 | Dos filas en la tabla |
| VL04 | Número de huecos | 0 | Tabla vacía y mensaje informativo |
| VL05 | Número de huecos | 1 | Una fila en la tabla |
| VL06 | Número de huecos | 2 | Dos filas en la tabla |
| VL07 | Longitud de fecha | 9 caracteres: 2026-12-6 | Fecha rechazada |
| VL08 | Longitud de fecha | 10 caracteres: 2026-12-06 | Fecha aceptada |
| VL09 | Longitud de fecha | 11 caracteres: 2026-12-006 | Fecha rechazada |
| VL10 | Mes | 00 | Fecha rechazada |
| VL11 | Mes | 01 | Fecha aceptada si el día es válido |
| VL12 | Mes | 12 | Fecha aceptada si el día es válido |
| VL13 | Mes | 13 | Fecha rechazada |
| VL14 | Día de diciembre | 00 | Fecha rechazada |
| VL15 | Día de diciembre | 01 | Fecha aceptada |
| VL16 | Día de diciembre | 31 | Fecha aceptada |
| VL17 | Día de diciembre | 32 | Fecha rechazada |
| VL18 | Febrero no bisiesto | 2027-02-28 | Fecha aceptada |
| VL19 | Febrero no bisiesto | 2027-02-29 | Fecha rechazada |
| VL20 | Febrero bisiesto | 2028-02-29 | Fecha aceptada |
| VL21 | Febrero bisiesto | 2028-02-30 | Fecha rechazada |
| VL22 | Consultas simultáneas | 0 consultas pendientes | Permite iniciar una consulta |
| VL23 | Consultas simultáneas | 1 consulta pendiente | Impide iniciar otra consulta |

No se establece un número máximo de resultados ni una restricción de fechas pasadas o futuras, ya que el requisito funcional no define dichos límites.

## 8. Pruebas unitarias del modelo

Clase prevista: EstadoConsultaSolicitudesAgendasTest.java.

| ID | Caso de prueba | Entrada o precondición | Resultado esperado |
|---|---|---|---|
| M01 | Estado inicial | Nuevo modelo | Inactivo, sin resultados y sin consulta pendiente |
| M02 | Inicializar modelo | F01 | Modelo activo, fecha inicial y mensajes informativos |
| M03 | Inicialización con fecha nula | null | NullPointerException |
| M04 | Limpiar modelo | Modelo con resultados | Se eliminan los datos y se desactiva |
| M05 | Cambiar fecha | F01 a F02 | Se eliminan los huecos anteriores |
| M06 | Mantener fecha | F01 a F01 | Se conservan los resultados de agenda |
| M07 | Cambiar fecha a null | null | NullPointerException |
| M08 | Iniciar consulta de solicitudes | Modelo activo | Se limpian las solicitudes y se indica consulta pendiente |
| M09 | Iniciar consulta de agenda | Modelo activo | Se limpian los huecos y se indica consulta pendiente |
| M10 | Instalar solicitudes vacías | Lista vacía | Mensaje de ausencia de solicitudes |
| M11 | Instalar una solicitud | SOL001 | Se almacena una solicitud |
| M12 | Instalar varias solicitudes | SOL001 y SOL002 | Se almacenan ambas solicitudes |
| M13 | Instalar agenda vacía | F01 y lista vacía | Mensaje de ausencia de huecos |
| M14 | Instalar un hueco | F01 y H001 | Se almacena el hueco y la fecha consultada |
| M15 | Instalar varios huecos | F01, H001 y H002 | Se almacenan ambos huecos |
| M16 | Error de solicitudes | Mensaje de error | Se eliminan las solicitudes y finaliza la consulta |
| M17 | Error de agenda | Mensaje de error | Se eliminan los huecos y finaliza la consulta |
| M18 | Consulta permitida | Activo y sin consulta pendiente | true |
| M19 | Consulta no permitida | Consulta pendiente | false |
| M20 | Consulta no permitida | Modelo inactivo | false |
| M21 | Copia defensiva de solicitudes | Lista mutable | Los cambios externos no alteran el modelo |
| M22 | Copia defensiva de huecos | Lista mutable | Los cambios externos no alteran el modelo |
| M23 | Solicitudes nulas | null | NullPointerException |
| M24 | Huecos nulos | null | NullPointerException |
| M25 | Fecha consultada nula | null | NullPointerException |
| M26 | Independencia de resultados | Cambiar fecha con solicitudes cargadas | Se conservan las solicitudes |
| M27 | Reinicialización | Modelo con datos de una consulta anterior | Se eliminan los resultados anteriores |
| M28 | Independencia ante error de solicitudes | Agenda previamente cargada | Se conservan los huecos |
| M29 | Independencia ante error de agenda | Solicitudes previamente cargadas | Se conservan las solicitudes |
| M30 | Lista con solicitud nula | Lista que contiene null | NullPointerException |
| M31 | Lista con hueco nulo | Lista que contiene null | NullPointerException |
| M32 | Mensaje de error de solicitudes nulo | null | NullPointerException |
| M33 | Mensaje de error de agenda nulo | null | NullPointerException |

## 9. Pruebas unitarias de la vista

Clase prevista: VistaConsultaSolicitudesAgendasTest.java.

| ID | Caso de prueba | Entrada o acción | Resultado esperado |
|---|---|---|---|
| V01 | Construcción de la vista | Nueva instancia | Se muestran las dos pestañas |
| V02 | Estado inicial | Modelo inactivo | Botones y campo de fecha deshabilitados |
| V03 | Activación | Modelo activo | Botones y campo de fecha habilitados |
| V04 | Visualizar solicitudes | SOL001 y SOL002 | Se muestran los identificadores y estados |
| V05 | Visualizar huecos | H001 y H002 | Se muestran identificador, fecha y horas |
| V06 | Tabla de solicitudes de solo lectura | Intentar editar una celda | La edición no está permitida |
| V07 | Tabla de agenda de solo lectura | Intentar editar una celda | La edición no está permitida |
| V08 | Consulta pendiente | Modelo ocupado | Ambos botones y fecha deshabilitados |
| V09 | Finalización de consulta | Modelo activo sin consulta pendiente | Controles habilitados |
| V10 | Evento de consulta de solicitudes | Pulsar botón | Se ejecuta la acción registrada |
| V11 | Evento de consulta de agenda | Pulsar botón | Se ejecuta la acción registrada |
| V12 | Evento de cambio de fecha | Modificar campo de texto | Se notifica el cambio |
| V13 | Lectura de fecha | Introducir F02 | Se obtiene el texto introducido |
| V14 | Mostrar mensaje de solicitudes | Modelo con mensaje | Se muestra el mensaje correspondiente |
| V15 | Mostrar mensaje de agenda | Modelo con mensaje | Se muestra el mensaje correspondiente |
| V16 | Limpiar resultados | Renderizar modelo limpio | Las dos tablas quedan vacías |
| V17 | Actualización sin eventos recursivos | Renderizar una fecha distinta | No se notifica como cambio del usuario |
| V18 | Restaurar pestaña inicial | Desactivar desde la segunda pestaña | Se selecciona la primera pestaña |
| V19 | Renderización nula | null | NullPointerException |
| V20 | Sustitución de resultados | Renderizar dos listas consecutivas | No se duplican las filas |
| V21 | Acción de solicitudes nula | null | NullPointerException |
| V22 | Acción de agenda nula | null | NullPointerException |
| V23 | Acción de cambio de fecha nula | null | NullPointerException |

Las pruebas se realizarán utilizando componentes Swing reales y sin modificar la visibilidad de los atributos privados de la vista.

## 10. Pruebas unitarias del controlador

Clase prevista: ControladorConsultaSolicitudesAgendasTest.java.

### 10.1. Inicialización y acceso

| ID | Caso de prueba | Precondición o acción | Resultado esperado |
|---|---|---|---|
| C01 | Activar como médico | U01 | Pantalla activa y controles habilitados |
| C02 | Activar como paciente | U03 | Pantalla inactiva |
| C03 | Activar como administrativo | U04 | Pantalla inactiva |
| C04 | Activar como administrador | U05 | Pantalla inactiva |
| C05 | Activar sin sesión | U07 | Pantalla inactiva |
| C06 | Activar sin contrato | U06 | Pantalla inactiva |
| C07 | Inicialización repetida | Invocar iniciar dos veces | No se duplican los eventos |
| C08 | Activar sin inicialización previa | U01 | Los eventos quedan registrados correctamente |
| C09 | Fecha inicial | Reloj fijo | Se muestra la fecha del reloj |
| C10 | Desactivar pantalla | Pantalla activa con resultados | Se eliminan los resultados y se deshabilitan los controles |
| C11 | Activar pantalla | U01 | No se consulta automáticamente al servidor |

### 10.2. Consulta de solicitudes

| ID | Caso de prueba | Entrada o respuesta | Resultado esperado |
|---|---|---|---|
| C12 | Consultar solicitudes | SOL001 y SOL002 | Se muestran ambas solicitudes |
| C13 | Consultar una solicitud | SOL001 | Se muestra una fila |
| C14 | Consultar sin resultados | Lista vacía | Mensaje informativo y tabla vacía |
| C15 | Error del servidor | IllegalStateException | Mensaje genérico de error |
| C16 | Error técnico | RuntimeException | Mensaje de error y controles habilitados |
| C17 | Respuesta nula | null | Mensaje de error |
| C18 | Respuesta con elementos nulos | Lista con null | Mensaje de error |
| C19 | Repetir consulta | Dos respuestas diferentes | Se sustituyen los resultados |
| C20 | Consulta tras error | Error seguido de éxito | Se recupera el funcionamiento |

### 10.3. Consulta de agenda

| ID | Caso de prueba | Entrada o respuesta | Resultado esperado |
|---|---|---|---|
| C21 | Consultar fecha válida | F01, H001 y H002 | Se muestran ambos huecos |
| C22 | Consultar un hueco | F01 y H001 | Se muestra una fila |
| C23 | Consultar sin huecos | F01 y lista vacía | Mensaje informativo |
| C24 | Fecha vacía | F03 | Error de validación sin invocar al servidor |
| C25 | Formato incorrecto | F04 | Error de validación sin invocar al servidor |
| C26 | Fecha inexistente | F05 | Error de validación sin invocar al servidor |
| C27 | Año bisiesto válido | F06 | Se consulta al servidor |
| C28 | Año no bisiesto inválido | F07 | Error de validación |
| C29 | Mes inválido | F08 | Error de validación |
| C30 | Día inválido | F09 | Error de validación |
| C31 | Formato incompleto | F10 | Error de validación |
| C32 | Entrada no numérica | F11 | Error de validación |
| C33 | Entrada en blanco | F12 | Error de validación |
| C34 | Error del servidor | IllegalStateException | Mensaje genérico de error |
| C35 | Error técnico | RuntimeException | Mensaje de error y controles habilitados |
| C36 | Respuesta nula | null | Mensaje de error |
| C37 | Respuesta con elementos nulos | Lista con null | Mensaje de error |
| C38 | Cambio de fecha | F01 a F02 | Se eliminan los huecos de F01 |
| C39 | Nueva consulta tras cambiar fecha | F02 y H003 | Se muestran los huecos de F02 |
| C40 | Fecha enviada al contrato | F01 | Se transmite exactamente la fecha seleccionada |
| C41 | Recuperación tras fecha inválida | F05 seguida de F01 | Se permite realizar una consulta válida |

### 10.4. Concurrencia y gestión de sesiones

| ID | Caso de prueba | Precondición o acción | Resultado esperado |
|---|---|---|---|
| C42 | Consulta asíncrona | Pulsar Consultar solicitudes | La operación del contrato se ejecuta fuera del EDT |
| C43 | Consulta asíncrona de agenda | Pulsar Consultar agenda | La operación del contrato se ejecuta fuera del EDT |
| C44 | Actualización gráfica | Finalizar consulta | La vista se actualiza desde el EDT |
| C45 | Consulta simultánea | Solicitudes pendientes y pulsar agenda | No se inicia otra consulta |
| C46 | Consulta simultánea | Agenda pendiente y pulsar solicitudes | No se inicia otra consulta |
| C47 | Pulsación repetida | Consulta pendiente | No se duplica la invocación |
| C48 | Cierre de sesión durante consulta | Sesión eliminada antes de recibir respuesta | No se muestran los resultados |
| C49 | Abandono de pantalla | Desactivar antes de recibir respuesta | Se descarta la respuesta |
| C50 | Cambio de médico | U01 sustituido por U02 | No se muestran datos de U01 |
| C51 | Cambio de contrato | Sustituir contrato asociado | Se descarta la respuesta anterior |
| C52 | Sesión inválida antes de consultar | Eliminar sesión y pulsar consulta | No se invoca al servidor |
| C53 | Sesión inválida al cambiar fecha | Eliminar sesión y modificar fecha | Se desactiva sin excepción del DocumentListener |
| C54 | Fallo al iniciar consulta de solicitudes | Ejecutor lanza RuntimeException | Mensaje de error y controles habilitados |
| C55 | Fallo al iniciar consulta de agenda | Ejecutor lanza RuntimeException | Mensaje de error y controles habilitados |
| C56 | Error de una consulta obsoleta | Desactivar antes de recibir error | No se muestra el error anterior |
| C57 | Nueva sesión con respuesta antigua pendiente | Activar U02 antes de finalizar consulta de U01 | Se conserva únicamente el contexto de U02 |
| C58 | Independencia de consultas | Solicitudes cargadas y error de agenda | Se conservan las solicitudes |
| C59 | Independencia de consultas | Agenda cargada y error de solicitudes | Se conservan los huecos |
| C60 | Recuperación tras fallo de ejecución | Ejecutor falla y después funciona | Se permite realizar una nueva consulta |
| C61 | Invalidación diferida obsoleta | Cambiar fecha sin sesión y activar otra sesión antes de procesar la invalidación | No se desactiva la nueva sesión |
| C62 | Desactivación repetida | Invocar desactivar dos veces | Pantalla limpia e inactiva sin excepciones |

### 10.5. Inyección de dependencias

| ID | Caso de prueba | Entrada | Resultado esperado |
|---|---|---|---|
| C63 | Vista nula | null | NullPointerException |
| C64 | Proveedor de sesión nulo | null | NullPointerException |
| C65 | Proveedor de contrato nulo | null | NullPointerException |
| C66 | Reloj nulo | null | NullPointerException |
| C67 | Ejecutor nulo | null | NullPointerException |
| C68 | Constructor habitual | Dependencias válidas | Se utiliza el mecanismo de ejecución predeterminado |

## 11. Pruebas de autenticación y navegación

Se comprobará la integración de CU08 con los componentes comunes de autenticación, navegación y composición de la aplicación.

| ID | Caso de prueba | Precondición o acción | Resultado esperado |
|---|---|---|---|
| N01 | Acceso del médico | Médico autenticado con contrato | Opción CU08 disponible |
| N02 | Acceso del paciente | Paciente autenticado | Opción CU08 no disponible |
| N03 | Acceso del administrativo | Administrativo autenticado | Opción CU08 no disponible |
| N04 | Acceso del administrador | Administrador autenticado | Opción CU08 no disponible |
| N05 | Acceso sin autenticación | Sin sesión | No se puede acceder a CU08 |
| N06 | Médico sin enlace CU08 configurado | Composición sin vincularConsulta | Opción CU08 no disponible |
| N07 | Entrada en CU08 | Pulsar opción del menú médico | Se muestra la vista correspondiente |
| N08 | Volver al menú | Abandonar CU08 | Se desactiva la vista y se limpian los datos |
| N09 | Cerrar sesión | Pulsar cerrar sesión desde CU08 | Se elimina el contexto y se vuelve al inicio de sesión |
| N10 | Nueva autenticación | Acceder como otro médico | No se muestran datos anteriores |
| N11 | Vinculación del contrato | Autenticación médica válida | Se utiliza la referencia de sesión emitida por el servidor |
| N12 | Fallo de vinculación | El proveedor lanza IllegalArgumentException | Se rechaza la autenticación y se intenta revocar la sesión emitida |
| N13 | Contrato nulo | El proveedor devuelve null | Se rechaza la autenticación y se intenta revocar la sesión emitida |
| N14 | Sesión anterior | Solicitar contrato de una sesión sustituida | Optional.empty |
| N15 | Compatibilidad | Composición anterior sin CU08 | Las funcionalidades existentes siguen disponibles |
| N16 | Registro duplicado | Registrar CU08 dos veces | IllegalStateException |
| N17 | Vinculación para otro rol | Autenticar usuario no médico | No se solicita el contrato CU08 |

## 12. Cobertura Each-Use

La técnica Each-Use tiene como objetivo comprobar que cada valor representativo de los parámetros seleccionados aparece al menos una vez en el conjunto de pruebas.

### 12.1. Parámetros

| Parámetro | Valores seleccionados |
|---|---|
| Operación | Solicitudes, Agenda |
| Acceso | Médico autorizado, Otro rol, Sin sesión, Médico sin contrato |
| Fecha | Válida, Vacía, Formato incorrecto, Fecha inexistente, No aplicable |
| Respuesta | Un elemento, Varios elementos, Vacía, Error, Nula, No aplicable |
| Contexto | Vigente, Obsoleto, No aplicable |

Se consideran combinaciones no aplicables aquellas en las que no se llega a invocar el contrato.

### 12.2. Casos Each-Use

| ID | Operación | Acceso | Fecha | Respuesta | Contexto | Resultado esperado |
|---|---|---|---|---|---|---|
| EU01 | Solicitudes | Médico autorizado | N/A | Un elemento | Vigente | Mostrar una solicitud |
| EU02 | Agenda | Médico autorizado | Válida | Varios elementos | Vigente | Mostrar los huecos |
| EU03 | Solicitudes | Médico autorizado | N/A | Vacía | Vigente | Mensaje informativo |
| EU04 | Agenda | Médico autorizado | Válida | Error | Vigente | Mensaje de error |
| EU05 | Solicitudes | Médico autorizado | N/A | Nula | Vigente | Mensaje de error |
| EU06 | Agenda | Médico autorizado | Vacía | N/A | Vigente | Rechazar fecha |
| EU07 | Agenda | Médico autorizado | Formato incorrecto | N/A | Vigente | Rechazar fecha |
| EU08 | Agenda | Médico autorizado | Fecha inexistente | N/A | Vigente | Rechazar fecha |
| EU09 | Solicitudes | Otro rol | N/A | N/A | N/A | Impedir acceso |
| EU10 | Agenda | Sin sesión | N/A | N/A | N/A | Impedir acceso |
| EU11 | Solicitudes | Médico sin contrato | N/A | N/A | N/A | Impedir acceso |
| EU12 | Agenda | Médico autorizado | Válida | Un elemento | Obsoleto | Descartar respuesta |

### 12.3. Justificación de cobertura

El conjunto diseñado incluye todos los valores seleccionados:

| Parámetro | Valores cubiertos | Total |
|---|---|---|
| Operación | Solicitudes y Agenda | 2/2 |
| Acceso | Autorizado, otro rol, sin sesión y sin contrato | 4/4 |
| Fecha | Válida, vacía, formato incorrecto, inexistente y N/A | 5/5 |
| Respuesta | Un elemento, varios, vacía, error, nula y N/A | 6/6 |
| Contexto | Vigente, obsoleto y N/A | 3/3 |
| Total | Valores representativos incluidos | 20/20 |

La cobertura de diseño Each-Use es del 100 % respecto a los valores seleccionados.

Este porcentaje corresponde al diseño de las combinaciones y no representa resultados de ejecución ni cobertura de código.

## 13. Cobertura Pairwise

La técnica Pairwise permite comprobar que todas las parejas de valores de los parámetros seleccionados aparecen al menos una vez en el conjunto de pruebas.

Se aplica a las consultas que han superado las comprobaciones iniciales de acceso y validación.

Las combinaciones relacionadas con roles no autorizados y fechas inválidas se comprueban mediante las clases de equivalencia, los valores límite y las pruebas específicas anteriores.

### 13.1. Parámetros y valores

| Parámetro | Código | Valores |
|---|---|---|
| Operación | O | Solicitudes (S), Agenda (A) |
| Respuesta del servidor | R | Con resultados (D), Vacía (V), Error (E) |
| Contexto al finalizar | C | Vigente (G), Obsoleto (X) |

### 13.2. Restricciones

- La sesión debe ser válida al iniciar la consulta.
- La operación de agenda debe recibir una fecha válida.
- El contexto puede dejar de ser válido antes de recibir la respuesta.
- Si el contexto es obsoleto, no se mostrará ningún resultado ni mensaje de error de la consulta anterior.
- Si el contexto sigue vigente, la interfaz mostrará el resultado correspondiente a la respuesta recibida.

### 13.3. Matriz Pairwise

| ID | Operación | Respuesta | Contexto | Resultado esperado |
|---|---|---|---|---|
| PW01 | Solicitudes | Con resultados | Vigente | Mostrar solicitudes |
| PW02 | Solicitudes | Vacía | Obsoleto | Descartar respuesta |
| PW03 | Solicitudes | Error | Vigente | Mostrar error |
| PW04 | Agenda | Con resultados | Obsoleto | Descartar respuesta |
| PW05 | Agenda | Vacía | Vigente | Mostrar mensaje de ausencia de huecos |
| PW06 | Agenda | Error | Obsoleto | Descartar error |

### 13.4. Comprobación de cobertura de parejas

#### Operación y respuesta

| Pareja | Caso que la cubre |
|---|---|
| S-D | PW01 |
| S-V | PW02 |
| S-E | PW03 |
| A-D | PW04 |
| A-V | PW05 |
| A-E | PW06 |

#### Operación y contexto

| Pareja | Casos que la cubren |
|---|---|
| S-G | PW01, PW03 |
| S-X | PW02 |
| A-G | PW05 |
| A-X | PW04, PW06 |

#### Respuesta y contexto

| Pareja | Caso que la cubre |
|---|---|
| D-G | PW01 |
| D-X | PW04 |
| V-G | PW05 |
| V-X | PW02 |
| E-G | PW03 |
| E-X | PW06 |

### 13.5. Resumen de cobertura Pairwise

| Combinación de parámetros | Parejas posibles | Parejas cubiertas |
|---|---|---|
| Operación - Respuesta | 6 | 6 |
| Operación - Contexto | 4 | 4 |
| Respuesta - Contexto | 6 | 6 |
| Total | 16 | 16 |

Cobertura Pairwise de diseño:

16 / 16 x 100 = 100 %

El producto cartesiano completo contiene:

2 x 3 x 2 = 12 combinaciones.

Mediante la técnica Pairwise se obtienen 6 casos de prueba que cubren las 16 parejas posibles de los parámetros seleccionados.

Esto supone una reducción del 50 % respecto al producto cartesiano completo.

La cobertura indicada corresponde al diseño de las combinaciones.
Los casos de prueba diseñados mediante la técnica Pairwise
han sido implementados y ejecutados satisfactoriamente.
Sus resultados se recogen en el apartado 16.

## 14. Pruebas de integración cliente-servidor

Clase prevista: ConsultaSolicitudesAgendasClienteIntegracionTest.java.

Las pruebas de integración se ubicarán en el módulo servidor, dentro del ámbito de pruebas, para utilizar conjuntamente el cliente, los contratos y los servicios reales del servidor.

No se introducirán dependencias del cliente hacia las clases de implementación del servidor.

| ID | Caso de prueba | Precondición o acción | Resultado esperado |
|---|---|---|---|
| INT01 | Consultar solicitudes reales | Crear una solicitud mediante CU06 | La solicitud aparece en la interfaz CU08 |
| INT02 | Consultar estado actualizado | Modificar el estado mediante CU13 | CU08 muestra el nuevo estado |
| INT03 | Consultar agenda real | Crear huecos disponibles mediante CU14 | Se muestran los huecos disponibles |
| INT04 | Consultar agenda con hueco bloqueado | Bloquear un hueco mediante CU14 | El hueco bloqueado no aparece |
| INT05 | Consultar agenda con hueco ocupado | Asignar una cita mediante CU13 | El hueco ocupado no aparece |
| INT06 | Separación de solicitudes por médico | Dos médicos con solicitudes diferentes | Cada médico visualiza sus propias solicitudes |
| INT07 | Separación de agendas por médico | Dos médicos con agendas diferentes | Cada médico visualiza únicamente sus huecos autorizados |
| INT08 | Cierre de sesión | Cerrar sesión desde la aplicación | Se limpia la interfaz y el contrato anterior deja de estar autorizado |
| INT09 | Consulta sin modificaciones | Repetir las consultas | Se conservan los datos observables del servidor |
| INT10 | Solicitudes de seguimiento | Generar solicitud mediante CU07 | Se visualiza la solicitud correspondiente |
| INT11 | Actualización por realización | Registrar realización mediante CU10 | Se muestra el estado actualizado |
| INT12 | Agenda sin resultados | Consultar fecha sin huecos disponibles | Se muestra el mensaje informativo |
| INT13 | Solicitudes sin resultados | Médico sin solicitudes | Se muestra el mensaje informativo |
| INT14 | Cambio de sesión | Cerrar sesión de U01 y acceder como U02 | No aparecen datos de U01 |
| INT15 | Fallo de dependencia externa | Simular fallo del resolutor de identidad | Se muestra un error controlado sin bloquear la interfaz |
| INT16 | Integración con navegación común | Acceder mediante CU00 y abrir CU08 | Se utiliza la aplicación común sin duplicar la autenticación |
| INT17 | Sesión revocada en el servidor | Revocar sesión antes de consultar | El servidor rechaza la operación y el cliente muestra un error controlado |

La simulación de dependencias externas no sustituirá la lógica de negocio de los servicios del servidor.

## 15. Trazabilidad de las pruebas

| Requisito o característica | Casos de prueba relacionados |
|---|---|
| RF08 - Consultar estado de solicitudes | M08, M10-M12, V04, C12-C20, INT01, INT02 |
| RF08 - Consultar agendas disponibles | M09, M13-M15, V05, C21-C23, INT03-INT05 |
| Validación de fecha | VL07-VL21, C24-C33, C38-C41 |
| Acceso del médico autenticado | C01-C06, N01-N06, N11-N14, N17 |
| Reutilización de CU00 | N07-N10, N15, INT16 |
| Seguridad y separación de datos | C48-C53, C56-C57, C61, INT06-INT08, INT14, INT17 |
| Gestión de errores | M16-M17, C15-C18, C34-C37, C54-C55, C60, INT15 |
| Prevención de consultas simultáneas | VL22-VL23, V08-V09, C42-C47 |
| Tablas de solo lectura | V06-V07 |
| Independencia de consultas | M26, M28-M29, C58-C59 |
| Integración con CU06 | INT01 |
| Integración con CU07 | INT10 |
| Integración con CU10 | INT11 |
| Integración con CU13 | INT02, INT05 |
| Integración con CU14 | INT03, INT04 |
| Ausencia de modificaciones observables | INT09 |
| Cobertura Each-Use | EU01-EU12 |
| Cobertura Pairwise | PW01-PW06 |

## 16. Resultados de ejecución

### 16.1. Comprobación inicial de compilación

Antes de implementar las pruebas se ha realizado una compilación limpia de los módulos cliente y contratos.

Comando ejecutado:

    mvn -pl cliente -am clean compile

| Elemento | Resultado |
|---|---|
| Fecha | 06/12/2026 |
| Hora de finalización | 20:58:08 +01:00 |
| Java | Release 21 |
| Módulo contratos | SUCCESS |
| Módulo cliente | SUCCESS |
| Archivos fuente de contratos compilados | 50 |
| Archivos fuente del cliente compilados | 41 |
| Tiempo total | 15,655 segundos |
| Resultado global | BUILD SUCCESS |

Esta comprobación únicamente acredita la compilación del código fuente. No constituye una ejecución de las pruebas JUnit.

### 16.2. Resultados de ejecución

Las pruebas específicas del cliente CU08 se han ejecutado mediante Maven y JUnit, utilizando Java 21.

| Grupo de pruebas | Pruebas ejecutadas | Superadas | Fallos | Errores |
|---|---:|---:|---:|---:|
| Modelo | 33 | 33 | 0 | 0 |
| Vista | 23 | 23 | 0 | 0 |
| Controlador | 68 | 68 | 0 | 0 |
| Autenticación y navegación | 19 | 19 | 0 | 0 |
| Valores límite | 23 | 23 | 0 | 0 |
| Each-Use | 12 | 12 | 0 | 0 |
| Pairwise | 6 | 6 | 0 | 0 |
| Integración cliente-servidor | 17 | 17 | 0 | 0 |
| **Total** | **201** | **201** | **0** | **0** |

**Ejecución de las pruebas de integración:**

- Fecha: 06/12/2026.
- Hora de finalización: 21:36:21.
- Rama: `feature/CU08-cliente`.
- Versión del cliente: `1.12.0-SNAPSHOT`.
- Versión del servidor: `1.6.0-SNAPSHOT`.
- Versión de contratos: `0.6.0-SNAPSHOT`.
- Resultado: `BUILD SUCCESS`.
- Pruebas omitidas: 0.
- Tiempo de ejecución de las pruebas de integración: 6,204 segundos.
- Tiempo total de Maven: 39,791 segundos.

Las pruebas de integración se encuentran en:

`servidor/src/test/java/es/uclm/esi/iso2/cliente/configuracion/ConsultaSolicitudesAgendasClienteIntegracionTest.java`

Se ha utilizado la composición real de la aplicación cliente y los servicios y repositorios reales del servidor, simulando únicamente las dependencias externas de autenticación, identidad profesional y catálogo.

Se ha comprobado la integración con CU00, CU06, CU07, CU10, CU13 y CU14, así como el aislamiento de datos entre médicos, la gestión de errores, la revocación de sesiones y la conservación del estado observable durante las consultas.

Las 201 ejecuciones específicas han finalizado satisfactoriamente, sin fallos, errores ni omisiones. Los resultados de la verificación global y de los indicadores de calidad se recogen en los apartados posteriores.

### 16.3. Resultados de la demostración gráfica

El 06/12/2026 se ha realizado la comprobación manual del CU08 mediante el lanzador gráfico `DemoConsultaSolicitudesAgendasCu08.java`, utilizando la aplicación común del cliente, los servicios reales del servidor y datos sintéticos.

La demostración se encuentra en:

`servidor/src/test/java/es/uclm/esi/iso2/integracion/cu08/DemoConsultaSolicitudesAgendasCu08.java`

| Identificador | Comprobación | Resultado observado | Estado |
|---|---|---|---|
| MAN-01 | Consultar solicitudes | Se muestran dos solicitudes, una pendiente de citación y otra citada. | Superada |
| MAN-02 | Consultar agenda disponible | Se muestran únicamente los huecos disponibles de las 09:00 y las 12:00. | Superada |
| MAN-03 | Consultar agenda vacía | Se muestra una tabla vacía y el mensaje informativo correspondiente. | Superada |
| MAN-04 | Introducir una fecha incorrecta | Se rechaza la fecha inexistente y se muestra un mensaje de validación. | Superada |
| MAN-05 | Volver al área médica y acceder nuevamente | Se eliminan los resultados anteriores y se restablece la fecha actual. | Superada |
| MAN-06 | Cambiar de médico | El segundo médico visualiza únicamente su solicitud y su hueco disponible. | Superada |
| MAN-07 | Acceder como administrativo | No aparece la opción de acceso al CU08. | Superada |
| MAN-08 | Acceder como paciente | No aparece la opción de acceso al CU08. | Superada |

**Resultado:** 8 recorridos manuales ejecutados y superados. No se han observado defectos funcionales durante los recorridos realizados.

#### Evidencias gráficas

- [MAN-01: Consulta de solicitudes](evidencias/CU08-cliente/CU08-MAN01-solicitudes.png)
- [MAN-02: Consulta de agenda disponible](evidencias/CU08-cliente/CU08-MAN02-agenda.png)
- [MAN-03: Agenda vacía](evidencias/CU08-cliente/CU08-MAN03-agenda-vacia.png)
- [MAN-04: Fecha incorrecta](evidencias/CU08-cliente/CU08-MAN04-fecha-incorrecta.png)
- [MAN-05: Limpieza de solicitudes](evidencias/CU08-cliente/CU08-MAN05-solicitudes-limpias.png)
- [MAN-05: Limpieza de agenda](evidencias/CU08-cliente/CU08-MAN05-agenda-limpia.png)
- [MAN-06: Solicitudes del segundo médico](evidencias/CU08-cliente/CU08-MAN06-solicitudes-medico2.png)
- [MAN-06: Agenda del segundo médico](evidencias/CU08-cliente/CU08-MAN06-agenda-medico2.png)
- [MAN-07: Área del administrativo](evidencias/CU08-cliente/CU08-MAN07-administrativo.png)
- [MAN-08: Área del paciente](evidencias/CU08-cliente/CU08-MAN08-paciente.png)

#### Incidencias durante la ejecución

El entorno Java de VS Code mostró errores durante el intento de lanzamiento gráfico. Sin embargo, la compilación mediante Maven y Java 21 finalizó correctamente.

Para realizar la demostración se ejecutó directamente la clase principal mediante Java, utilizando las clases compiladas por Maven. No fue necesario modificar el código de otros casos de uso.

Las comprobaciones manuales complementan las 201 ejecuciones de pruebas automáticas específicas del cliente CU08. Los ocho recorridos manuales han finalizado satisfactoriamente.

### 16.4. Comandos de verificación

Compilación del cliente y sus dependencias:

    mvn -pl cliente -am test-compile

Ejecución de las pruebas específicas de integración:

    mvn -pl servidor -am "-Dtest=ConsultaSolicitudesAgendasClienteIntegracionTest" "-Dsurefire.failIfNoSpecifiedTests=false" test

Verificación completa del proyecto:

    mvn clean verify

Análisis de duplicación mediante CPD:

    mvn -pl cliente org.apache.maven.plugins:maven-pmd-plugin:3.28.0:cpd-check

El análisis mediante SonarQube queda pendiente y se realizará utilizando la configuración establecida por el equipo.

### 16.5. Incidencias detectadas durante la revisión

| ID | Incidencia | Corrección aplicada | Estado |
|---|---|---|---|
| INC01 | Posible modificación del documento Swing durante una notificación del DocumentListener | Diferir la desactivación mediante SwingUtilities.invokeLater y comprobar el contexto | Corrección implementada y pruebas superadas |
| INC02 | Posible bloqueo de los controles si falla el inicio de SwingWorker | Capturar el fallo de ejecución y restablecer el estado de presentación | Corrección implementada y pruebas superadas |
| INC03 | Dificultad para controlar las consultas asíncronas durante las pruebas | Inyección del mecanismo de ejecución de SwingWorker | Corrección implementada y pruebas superadas |
| INC04 | Errores del entorno Java de VS Code durante el lanzamiento de la demostración | Compilar mediante Maven y ejecutar directamente la clase principal mediante Java 21 | Demostración ejecutada satisfactoriamente |
| INC05 | Duplicación detectada por CPD en VistaGestionIntegraciones y VistaGestionPacientes | Comprobación de que los archivos afectados no han sido modificados respecto a la base de la rama | Duplicación preexistente. Pendiente de revisión por el equipo |

Las correcciones realizadas en el CU08 han sido sometidas a las pruebas específicas y a la verificación global del proyecto. No se ha modificado el código de otros casos de uso para resolver incidencias ajenas al alcance del CU08.

### 16.6. Verificación global y cobertura de código

El 06/12/2026 se ha realizado la verificación global del proyecto mediante `mvn clean verify`, utilizando Java 21 y Maven 3.9.16 desde la rama `feature/CU08-cliente`.

La ejecución ha finalizado a las 22:06:34 con resultado `BUILD SUCCESS` en todos los módulos.

| Módulo | Pruebas ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Cliente | 1084 | 0 | 0 | 0 |
| Servidor | 1527 | 0 | 0 | 0 |
| **Total** | **2611** | **0** | **0** | **0** |

#### Cobertura global mediante JaCoCo

| Indicador | Cliente | Servidor |
|---|---:|---:|
| Instrucciones | 94,70 % | 95,72 % |
| Líneas | 93,88 % | 95,54 % |
| Ramas | 81,33 % | 87,60 % |
| Complejidad | 81,35 % | 87,75 % |
| Métodos | 95,62 % | 96,92 % |
| Clases | 99,03 % | 100 % |

Ambos módulos cumplen los umbrales establecidos en el Plan de Gestión de la Calidad: cobertura de líneas superior al 80 % y cobertura de ramas igual o superior al 65 %.

#### Cobertura de las clases nuevas del CU08

| Clase | Instrucciones | Líneas | Ramas |
|---|---:|---:|---:|
| EstadoConsultaSolicitudesAgendas | 100 % | 100 % | 100 % |
| VistaConsultaSolicitudesAgendas | 100 % | 100 % | 100 % |
| ControladorConsultaSolicitudesAgendas | 97,80 % | 94,59 % | 75,00 % |

#### Cobertura de las clases comunes modificadas

| Clase | Instrucciones | Líneas | Ramas |
|---|---:|---:|---:|
| ControladorAutenticacion | 90,29 % | 89,89 % | 84,43 % |
| NavegadorAplicacion | 92,48 % | 92,62 % | 73,26 % |
| AplicacionCliente | 83,45 % | 82,79 % | 73,91 % |

Los porcentajes individuales corresponden a las clases principales analizadas. Todas ellas superan los umbrales de cobertura establecidos.
Posteriormente, se ha repetido la verificación global el 06/12/2026, antes de preparar el commit del cliente. La ejecución ha finalizado a las 22:24:12 con resultado BUILD SUCCESS en todos los módulos y un tiempo total de 2 minutos y 55 segundos. Las comprobaciones de Git no han detectado errores de formato ni modificaciones adicionales.

### 16.7. Análisis de duplicación de código

El 06/12/2026 se ha realizado un análisis local mediante PMD CPD 7.17.0.

El análisis ha detectado un único bloque duplicado de 19 líneas y 112 tokens entre las siguientes clases:

- `VistaGestionIntegraciones.java`, líneas 110-128.
- `VistaGestionPacientes.java`, líneas 114-132.

La duplicación corresponde principalmente a un método auxiliar para la construcción de formularios Swing.

Se ha comprobado mediante Git que ninguno de los archivos afectados presenta modificaciones respecto al commit base `1e2601e`. Por tanto, la duplicación es preexistente y no ha sido introducida por el desarrollo del cliente CU08.

Se han contabilizado 8402 líneas en 41 archivos Java. Considerando las dos apariciones del bloque duplicado, se obtiene la siguiente estimación local:

    (19 × 2 / 8402) × 100 = 0,45 %

Aunque esta estimación es inferior al umbral del 3 %, la comprobación de CPD ha finalizado con `BUILD FAILURE` debido a la existencia de una duplicación.

No se ha modificado el código de otros casos de uso, respetando el alcance del desarrollo del CU08.

Este análisis constituye una comprobación complementaria y no sustituye la medición oficial de duplicación mediante SonarQube, que queda pendiente de verificación.

### 16.8. Conclusiones de la verificación

Se han superado las 201 ejecuciones de pruebas automáticas específicas del cliente CU08 y los ocho recorridos de demostración gráfica.

La verificación global ha finalizado satisfactoriamente con 2611 pruebas ejecutadas, sin fallos, errores ni omisiones.

Se cumplen los umbrales de cobertura de líneas y ramas establecidos en el Plan de Gestión de la Calidad.

El análisis local de duplicación no ha identificado bloques duplicados en los archivos implementados o modificados para el CU08.

Los resultados obtenidos permiten considerar satisfactoria
la verificación funcional del cliente CU08.

La integración definitiva en develop se ha realizado
mediante la Pull Request #121, habiéndose superado las
comprobaciones de integración continua.

Quedan pendientes la confirmación de la revisión humana
independiente y las comprobaciones finales de calidad
indicadas en el apartado 17.4.

## 17. Evidencias y revisión

### 17.1. Evidencias obtenidas y pendientes

| Evidencia | Estado |
|---|---|
| Resultados de ejecución de Maven | Obtenida |
| Informes de JUnit generados por Surefire | Obtenida |
| Informe JaCoCo del módulo cliente | Obtenida |
| Informe JaCoCo del módulo servidor | Obtenida |
| Resultados del análisis local de duplicación mediante CPD | Obtenida |
| Resultados del análisis de SonarQube | Pendiente |
| Capturas de la interfaz gráfica del CU08 | Obtenida |
| Evidencias de las consultas mediante los servicios reales | Obtenida |
| Evidencias de la integración con CU00 | Obtenida |
| Revisión humana independiente formal | Pendiente de confirmación |
| Pull Request del servidor #120 | Fusionada |
| Pull Request del cliente #121 | Fusionada |
| Integración continua | Superada |
| Informes de pruebas de la Wiki | Actualizados |
| Planificación y seguimiento del esfuerzo | Actualizados |
| Issues del CU08 | Actualizadas |

### 17.2. Ubicación de los informes

    cliente/target/surefire-reports/
    cliente/target/site/jacoco/index.html
    cliente/target/site/jacoco/jacoco.xml
    cliente/target/cpd.xml
    servidor/target/surefire-reports/
    servidor/target/site/jacoco/index.html
    servidor/target/site/jacoco/jacoco.xml
    docs/pruebas/evidencias/CU08-cliente/

Los informes ubicados en los directorios target se generan durante la ejecución de Maven y de las herramientas de análisis. Las evidencias gráficas se almacenan en la carpeta de documentación del proyecto.

### 17.3. Criterios de aceptación

El cliente del CU08 podrá considerarse verificado cuando:

- Las pruebas diseñadas hayan sido implementadas y ejecutadas.
- Los resultados obtenidos coincidan con los resultados esperados.
- No existan fallos ni errores en las pruebas.
- Se cumplan los objetivos de cobertura establecidos.
- Se compruebe la integración con los servicios reales del servidor.
- No se introduzcan regresiones en los casos de uso existentes.
- Se compruebe que los resultados de sesiones anteriores no se muestran.
- Se realice la revisión independiente correspondiente.
- Se documenten las evidencias y las posibles limitaciones.

### 17.4. Aspectos pendientes

- Comprobación oficial de los indicadores de calidad mediante SonarQube.
- Revisión por el equipo de la duplicación preexistente detectada mediante CPD.
- Actualización de Visual Paradigm según la organización acordada por el equipo.
- Confirmación de las versiones definitivas de los módulos.
- Confirmación de la revisión humana independiente.
- Conexión con la fuente real de identidad profesional autorizada.
- Cierre definitivo de las issues del CU08.

La integración del servidor y del cliente en develop,
la integración continua y la actualización de la Wiki,
las issues y el seguimiento del proyecto se encuentran
completadas.

### 17.5. Referencias

- DECISIONS.md.
- Decisión D-0012.
- Decisión D-0013.
- Propuesta de decisión D-0014.
- Requisito funcional RF08.
- Issue principal #15.
- Issue del servidor #116.
- Issue del cliente #117.
- docs/diagramas/CU08-diseno-cliente.puml.
- docs/diagramas/CU08-secuencias-cliente.puml.
- docs/pruebas/CU08-casos-prueba.md.
- [Pull Request del servidor #120](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/120).
- [Pull Request del cliente #121](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/121).


### 17.6. Validación del diseño

| Elemento | Estado |
|---|---|
| Diseño de pruebas | Elaborado |
| Validación humana | Aprobado el 06/12/2026 |
| Implementación de pruebas | Completada |
| Ejecución de pruebas específicas | 201 ejecuciones superadas |
| Pruebas de integración cliente-servidor | 17 de 17 superadas |
| Demostración gráfica | 8 de 8 recorridos superados |
| Verificación global | BUILD SUCCESS |
| Cobertura JaCoCo | Umbrales cumplidos |
| Análisis local de duplicación | Realizado. Una duplicación preexistente |
| Análisis oficial de SonarQube | Pendiente |
| Revisión humana independiente formal | Pendiente de confirmación |
| Integración continua | Superada |
| Integración definitiva en develop | Completada |
| Actualización de la Wiki | Completada |
| Actualización de las issues | Completada |
| Visual Paradigm | Pendiente |

## 18. Resultado final de la integración del cliente

**Fecha de actualización:** 07/12/2026.

| Indicador | Resultado |
|---|---|
| Pull Request | #121 |
| Estado | Merged |
| Rama de origen | feature/CU08-cliente |
| Rama de destino | develop |
| Fecha de integración | 06/12/2026, 22:46:59 |
| Responsable de la fusión | Ana-NH |
| Commit de fusión | `c3d5adc` |
| Integración del servidor CU08 | Completada previamente mediante PR #120 |
| Integración continua | Superada |
| Pruebas específicas del cliente | 184/184 |
| Pruebas de integración cliente-servidor | 17/17 |
| Total de pruebas específicas de la etapa cliente | 201/201 |
| Total de pruebas específicas del CU08 | 287/287 |
| Pruebas globales | 2611/2611 |
| Fallos, errores y pruebas omitidas | 0 |
| Cobertura de líneas de las tres clases principales MVC del CU08 | 97,86 % |
| Cobertura de ramas de las tres clases principales MVC del CU08 | 82,26 % |
| Estimación local de duplicación a partir de CPD | 0,45 %. Preexistente y ajena al CU08. Pendiente de comprobación oficial mediante SonarQube |
| Cobertura global de líneas del cliente | 93,88 % |
| Cobertura global de ramas del cliente | 81,33 % |
| Recorridos de demostración gráfica | 8/8 |
| Evidencias gráficas | 10 capturas |
| Esfuerzo real aproximado del cliente | 2 h |
| Coste real estimado del cliente | 50 € |
| Esfuerzo real total aproximado del CU08 | 3 h |
| Coste real total estimado del CU08 | 75 € |
| Informes de pruebas de la Wiki | Actualizados |
| Planificación | Actualizada |
| Issues #15, #116 y #117 | Actualizadas |
| Revisión humana independiente formal | Pendiente de confirmación |
| SonarQube | Pendiente |
| Visual Paradigm | Pendiente |

La integración del cliente se ha realizado después de la
integración del servidor, respetando las dependencias entre
los módulos.

Los resultados de pruebas y cobertura corresponden a las
verificaciones realizadas en las ramas de trabajo antes
de su fusión definitiva en develop.

La implementación del CU08 ha finalizado dentro del plazo
previsto para la iteración 4, cuya release objetivo es v0.4.0.

El cierre definitivo queda condicionado a las actividades
de calidad, revisión y coordinación pendientes con el equipo.