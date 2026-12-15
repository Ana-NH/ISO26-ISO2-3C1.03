# Diseño de casos de prueba — CU20 Cliente

## 1. Identificación y objetivo

| Campo | Valor |
|---|---|
| Caso de uso | CU20 — Integrar el sistema con otros sistemas hospitalarios |
| Requisito | RF20 |
| Actor | Administrador (`Rol.ADMINISTRADOR`) |
| Módulo bajo prueba | Cliente Swing y adaptador del servidor |
| Arquitectura | Java 21, MVC, contratos compartidos, JUnit y JaCoCo |
| Decisiones | D-0012 y D-0013 |
| Estado | Diseño implementado y resultados de ejecución documentados en la sección 10. |

Verificar las responsabilidades de presentación y coordinación del cliente, la traducción del contrato al servicio real y la colaboración de vista, controlador, adaptador y servicio. Las pruebas deben comprobar el comportamiento observable sin duplicar reglas de negocio del servidor ni acoplar el cliente a sus implementaciones.

El diseño toma como referencia las pruebas de CU00 y CU12, las pruebas existentes de `ServicioIntegracionHospitalaria` y los componentes de CU20. Se limita a las cuatro operaciones aprobadas: consultar, registrar, activar/verificar y deshabilitar. No expone ni prueba sincronización desde el cliente.

## 2. Alcance y clases previstas

| Ámbito | Clase JUnit prevista | Ubicación prevista |
|---|---|---|
| Modelo de presentación | `EstadoGestionIntegracionesTest` | `cliente/src/test/java/es/uclm/esi/iso2/cliente/modelo/` |
| Vista Swing | `VistaGestionIntegracionesTest` | `cliente/src/test/java/es/uclm/esi/iso2/cliente/vista/` |
| Controlador y ciclo de vida | `ControladorGestionIntegracionesTest` | `cliente/src/test/java/es/uclm/esi/iso2/cliente/controlador/` |
| Adaptador | `GestionIntegracionesAdaptadorTest` | `servidor/src/test/java/es/uclm/esi/iso2/controlador/` |
| Integración cliente-servidor | `GestionIntegracionesCu20IntegracionTest` | `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu20/` |
| Navegación común | `NavegadorGestionIntegracionesTest` | `cliente/src/test/java/es/uclm/esi/iso2/cliente/navegacion/`; integración con CU17 y CU06 implementada |

Las unitarias del controlador pueden usar un doble pequeño de `GestionIntegraciones` para controlar resultados, excepciones y concurrencia de la frontera que el controlador consume. Las pruebas de integración usarán el adaptador y `ServicioIntegracionHospitalaria` reales; solo se simulará la dependencia externa `IntegracionHospitalaria`. La sesión será un objeto `SesionUsuario` de prueba, sin contraseñas ni autenticación duplicada.

Las operaciones gráficas y las aserciones sobre Swing se ejecutarán en el EDT, siguiendo el patrón de CU12 y pudiendo reutilizar sus ayudantes `SwingCu12`. Se crearán paneles, no ventanas. Las esperas asíncronas se coordinarán con `CountDownLatch`, `FutureTask`, `CompletableFuture` o eventos observables, siempre con un timeout acotado y liberaciones en `finally`. No se utilizará `Thread.sleep`.

Los valores de prueba serán ficticios. Los endpoints usarán dominios reservados para pruebas, como `hospital.example.test`; no se usarán endpoints hospitalarios, datos clínicos ni credenciales reales.

## 3. Clases de equivalencia y límites

| Factor | Clases y representantes |
|---|---|
| Sesión/rol | Sesión ADMINISTRADOR válida; sesión ausente; PACIENTE, MEDICO y ADMINISTRATIVO no autorizados para CU20. |
| Identificador en la vista | No blanco; vacío; compuesto por espacios. Para la frontera del adaptador también se probará `null`. El servicio rechaza valores nulos/blancos y duplicados. |
| Endpoint en la vista | No blanco; vacío; compuesto por espacios. La frontera del adaptador también recibirá `null`. El servicio valida que no sea nulo/blanco; no se presume una validación de sintaxis URL. |
| Enumerados de configuración | Todos los valores de `TipoSistemaHospitalarioDto` y `EstandarInteroperabilidadDto`; selección ausente en la vista y valor nulo en la frontera DTO. |
| Estado | PENDIENTE, ACTIVA, ERROR_CONEXION y DESHABILITADA. |
| Resultado de verificación | Éxito (`exito=true`, estado ACTIVA) y negativo (`exito=false`, estado ERROR_CONEXION). Un resultado negativo no equivale a una excepción técnica. |
| Integración consultada | Lista vacía; integración presente; identificador inexistente. |
| Resultado del contrato | Respuesta correcta, `IllegalArgumentException`, `SecurityException` y fallo técnico. También fallo técnico en la consulta posterior a una escritura ya completada. |
| Contexto asíncrono | Contexto vigente; pantalla desactivada; salida y reentrada con tarea aún pendiente; sesión cambiada o acceso perdido. |

Los límites de texto aplicables son vacío y solo espacios. No se inventan longitudes máximas, formatos de identificador ni reglas de compatibilidad tipo-estándar. Un endpoint no blanco se delega; su sintaxis no se valida localmente según el servicio actual.

## 4. Diseño Each-Use

Each-Use cubrirá al menos una vez cada operación del contrato, cada valor de los enumerados, cada estado observable, todos los roles de autorización y las ramas de error y ciclo de vida enumeradas en la sección 3.

En particular:

- `TipoSistemaHospitalarioDto`: SSO, HCE, ADMISION y RIS_PACS.
- `EstandarInteroperabilidadDto`: DICOM, HL7, FHIR y OIDC_SAML.
- `EstadoIntegracionDto`: PENDIENTE, ACTIVA, ERROR_CONEXION y DESHABILITADA.
- `Rol`: ADMINISTRADOR autorizado y cada uno de PACIENTE, MEDICO y ADMINISTRATIVO no autorizados; además, sesión ausente.
- `GestionIntegraciones`: consultar, registrar, activar/verificar y deshabilitar.
- Resultado de verificación: positivo y negativo.
- Ciclo de vida: operación en curso, desactivación, reentrada, resultado obsoleto y sesión no válida.

Los casos parametrizados conservan un ID de caso y generan invocaciones identificables por variante en JUnit/Surefire. La parametrización no altera el total de 38 casos de diseño enumerados en la sección 6.

## 5. Diseño Pairwise: tipo de sistema × estándar

Los dos factores tienen cuatro valores cada uno. Como solo hay dos factores, cubrir todos los pares exige las 16 combinaciones, equivalentes al producto cartesiano. Las 16 filas se ejecutarán como variantes de `ADP-01`. Cada fila registra una configuración ficticia mediante el servicio real y comprueba la conversión DTO-dominio-respuesta. La matriz comprueba el mapeo, no introduce reglas de compatibilidad entre enumerados.

| Variante | Tipo de sistema | Estándar |
|---|---|---|
| ADP-01-01 | SSO | DICOM |
| ADP-01-02 | SSO | HL7 |
| ADP-01-03 | SSO | FHIR |
| ADP-01-04 | SSO | OIDC_SAML |
| ADP-01-05 | HCE | DICOM |
| ADP-01-06 | HCE | HL7 |
| ADP-01-07 | HCE | FHIR |
| ADP-01-08 | HCE | OIDC_SAML |
| ADP-01-09 | ADMISION | DICOM |
| ADP-01-10 | ADMISION | HL7 |
| ADP-01-11 | ADMISION | FHIR |
| ADP-01-12 | ADMISION | OIDC_SAML |
| ADP-01-13 | RIS_PACS | DICOM |
| ADP-01-14 | RIS_PACS | HL7 |
| ADP-01-15 | RIS_PACS | FHIR |
| ADP-01-16 | RIS_PACS | OIDC_SAML |

Pairwise no se aplica a un producto mayor de campos inválidos: las validaciones de ID, endpoint y enumerados son independientes en el servicio y conviene variar un campo cada vez para localizar el rechazo. Tampoco se cruza cada estado previo con cada operación como si existieran restricciones de estado no implementadas por el servicio.

## 6. Casos de prueba propuestos

Los 38 casos se agrupan por clase de prueba. En cada fila se indican objetivo, precondiciones, entradas, resultado esperado, técnica y clase JUnit prevista.

### 6.1 Modelo — `EstadoGestionIntegracionesTest`

| ID | Objetivo | Precondiciones | Entradas | Resultado esperado | Técnica | Clase JUnit |
|---|---|---|---|---|---|---|
| MOD-01 | Comprobar el estado inicial. | Modelo recién creado. | Ninguna. | Lista vacía e inmutable; selección nula; operación inactiva. | Each-Use; estado inicial. | `EstadoGestionIntegracionesTest` |
| MOD-02 | Verificar actualización defensiva y selección por identificador. | Lista y selección existentes. | Actualizar con lista distinta que contiene el mismo ID y un DTO actualizado. | La lista almacenada no puede modificarse desde fuera; conserva la selección por ID y selecciona el DTO nuevo. | Clases de equivalencia: selección presente en nueva lista. | `EstadoGestionIntegracionesTest` |
| MOD-03 | Limpiar selección al desaparecer la integración. | Lista y selección existentes. | Actualizar con lista que no contiene el ID seleccionado. | Se actualiza el listado y queda selección nula. | Clases de equivalencia: selección ausente. | `EstadoGestionIntegracionesTest` |
| MOD-04 | Comprobar limpieza selectiva. | Lista, selección e indicador de operación configurados. | Invocar `limpiarSeleccion()` y, por separado, `limpiar()`. | `limpiarSeleccion()` solo borra selección; `limpiar()` borra lista y selección, sin alterar el indicador de operación. | Each-Use de operaciones; borde de operación activa. | `EstadoGestionIntegracionesTest` |
| MOD-05 | Rechazar selecciones inválidas. | Lista con IDs conocidos. | Selección nula y DTO cuyo ID no está en la lista. | NPE para nulo e IAE para ID ajeno; no se incorpora una selección inválida. | Clases de equivalencia: nulo, miembro y no miembro. | `EstadoGestionIntegracionesTest` |

### 6.2 Vista — `VistaGestionIntegracionesTest`

| ID | Objetivo | Precondiciones | Entradas | Resultado esperado | Técnica | Clase JUnit |
|---|---|---|---|---|---|---|
| VIS-01 | Verificar estructura y acciones aprobadas. | Crear vista en EDT y headless. | Ninguna. | Título y formulario correctos; aparecen consultar, registrar, activar/verificar y deshabilitar; tabla no editable y selección individual; controles inicialmente deshabilitados. | Each-Use de componentes; prueba headless. | `VistaGestionIntegracionesTest` |
| VIS-02 | Comprobar lectura y limpieza del formulario y listeners. | Vista creada en EDT. | ID, endpoint y opciones de ambos combos; accionar listeners; limpiar controles. | La entrada refleja los valores exactos; se dispara cada listener registrado; la limpieza vacía campos y mensaje. | Each-Use de campos, enumerados y acciones. | `VistaGestionIntegracionesTest` |
| VIS-03 | Presentar estados y obtener selección. | Vista en EDT. | Filas con los cuatro estados y selección de una fila. | JTable muestra ID, tipo, estándar, endpoint y estado; celda no editable; selección devuelve el DTO de esa fila. | Each-Use de `EstadoIntegracionDto`. | `VistaGestionIntegracionesTest` |
| VIS-04 | Mantener coherencia durante actualizaciones de tabla. | Listener de selección registrado. | Refrescar con el ID previamente seleccionado y luego sin él. | El refresco programático no produce eventos transitorios; conserva la selección solo mientras exista el ID. | Clases de equivalencia: ID presente/ausente. | `VistaGestionIntegracionesTest` |
| VIS-05 | Verificar habilitación de controles. | Estados de presentación preparados. | Sin acceso; acceso sin selección; acceso con selección; operación en curso. | Controles y acciones dependen de acceso, selección y operación según el estado entregado a la vista. | Each-Use de condiciones visibles. | `VistaGestionIntegracionesTest` |

### 6.3 Controlador — `ControladorGestionIntegracionesTest`

| ID | Objetivo | Precondiciones | Entradas | Resultado esperado | Técnica | Clase JUnit |
|---|---|---|---|---|---|---|
| CTL-01 | Activar CU20 y consultar como administrador. | Controlador en EDT; proveedor devuelve la misma sesión admin; respuesta controlada. | `activar()`. | Consulta con ADMINISTRADOR; resultado aplicado a modelo/vista en EDT; llamada al contrato fuera del EDT. | Each-Use: consulta y sesión autorizada. | `ControladorGestionIntegracionesTest` |
| CTL-02 | Impedir acciones con sesión no autorizada. | Proveedor de sesión configurable. | Sesión ausente y roles PACIENTE, MEDICO y ADMINISTRATIVO. | No se invoca el contrato; pantalla y controles reflejan acceso denegado. | Each-Use de clases de rol. | `ControladorGestionIntegracionesTest` |
| CTL-03 | Validar campos obligatorios de registro. | Sesión admin y formulario listo. | ID o endpoint vacío/blanco; cada combo sin selección, variando un campo por ejecución. | Mensaje local y cero llamadas de registro al contrato. | Clases de equivalencia y límites de texto; Each-Use de campos. | `ControladorGestionIntegracionesTest` |
| CTL-04 | Registrar una integración válida. | Sesión admin; contrato controlado devuelve integración y listado actualizado. | ID único, tipo y estándar válidos, endpoint no blanco. | DTO y rol correctos; listado refrescado; formulario limpio y mensaje de éxito. | Each-Use: registrar. | `ControladorGestionIntegracionesTest` |
| CTL-05 | Distinguir rechazo funcional, autorización y fallo técnico. | Contrato controlado por operación. | IAE, `SecurityException` e `IllegalStateException` en las operaciones aplicables. | Mensaje apropiado a cada categoría, sin detalles técnicos internos; pérdida de acceso limpia pantalla; fallos técnicos no se presentan como validación. | Each-Use de ramas de excepción y operaciones. | `ControladorGestionIntegracionesTest` |
| CTL-06 | Presentar verificación positiva y negativa. | Integración seleccionada y listado inicial. | Resultado positivo ACTIVA y negativo ERROR_CONEXION. | El listado posterior refleja el estado actualizado; el negativo se distingue de un fallo técnico. | Each-Use de resultados y estados. | `ControladorGestionIntegracionesTest` |
| CTL-07 | Deshabilitar y refrescar una integración. | Integración seleccionada. | Respuesta DESHABILITADA y listado posterior del contrato. | Llamada con ID seleccionado; listado refleja la respuesta del servicio. | Each-Use: deshabilitar. | `ControladorGestionIntegracionesTest` |
| CTL-08 | Gestionar ausencia y cambio de selección al refrescar. | Listado cargado. | Acción de fila sin selección; luego refresco conservando o quitando ID seleccionado. | Sin selección no hay escritura; el modelo y tabla conservan selección solo si el ID permanece. | Clases de equivalencia: selección presente/ausente. | `ControladorGestionIntegracionesTest` |
| CTL-09 | Limpiar datos anteriores ante fallo de consulta. | Listado previamente mostrado. | Consulta que falla por IAE y consulta con fallo técnico. | Listado viejo se elimina; mensaje diferencia rechazo y fallo técnico. | Each-Use de ramas de consulta. | `ControladorGestionIntegracionesTest` |
| CTL-10 | No presentar escritura completada como rechazada si falla su consulta posterior. | Contrato registra escritura correcta y falla al consultar después. | Fallo técnico y, por separado, error de autorización en consulta posterior. | No conserva listado anterior; indica que la escritura se completó sin recomendar repetirla; ante pérdida de autorización limpia el acceso. | Each-Use de fallos posteriores a escritura. | `ControladorGestionIntegracionesTest` |
| CTL-11 | Bloquear operaciones simultáneas y comprobar EDT. | Una llamada del contrato bloqueada con latch. | Forzar acciones adicionales y encolar una tarea breve en EDT. | No se inicia otra llamada; controles bloqueados; EDT sigue atendiendo eventos. | Prueba de concurrencia; latch y timeout, sin pausas arbitrarias. | `ControladorGestionIntegracionesTest` |
| CTL-12 | Descartar respuesta al salir y reentrar durante consulta. | Consulta pendiente con respuesta distinguible. | Desactivar y reactivar antes de liberar la consulta. | No comienza una segunda llamada mientras sigue activa la anterior; resultado viejo no aparece; al terminar se solicita una consulta fresca. | Each-Use: reentrada, bloqueo y descarte obsoleto. | `ControladorGestionIntegracionesTest` |
| CTL-13 | Descartar resultado de escritura al salir y reentrar. | Escritura pendiente dentro de un worker. | Salir y reentrar; liberar después la escritura y su consulta posterior. | No se inicia otra operación mientras la anterior siga en vuelo; no se muestra su resultado anterior; con sesión válida se consulta el estado actual al terminar. | Each-Use: escritura, reentrada y contexto obsoleto. | `ControladorGestionIntegracionesTest` |
| CTL-14 | Descartar resultados tras cambio de sesión. | Operación pendiente y proveedor mutable. | Cambiar a sesión ausente o rol no administrador antes de completar. | No se muestra resultado anterior ni se consulta sin sesión válida; vista y listado quedan limpios. | Clases de equivalencia: misma sesión, sesión cambiada y ausente. | `ControladorGestionIntegracionesTest` |
| CTL-15 | Registrar listeners una sola vez. | Controlador y vista creados en EDT. | Repetir `iniciar()`, `activar()` y ciclos de desactivación/reactivación; pulsar una acción. | Un listener por acción y como máximo una llamada por pulsación. | Each-Use del ciclo de vida. | `ControladorGestionIntegracionesTest` |

### 6.4 Adaptador — `GestionIntegracionesAdaptadorTest`

| ID | Objetivo | Precondiciones | Entradas | Resultado esperado | Técnica | Clase JUnit |
|---|---|---|---|---|---|---|
| ADP-01 | Verificar traducción de configuración y registro. | Adaptador con servicio real y doble externo; listado limpio por ejecución. | Las 16 parejas tipo-estándar de la matriz Pairwise; ID único y endpoint ficticio no blanco. | Conversión correcta de enumerados en ambos sentidos; registro inicial PENDIENTE devuelto como DTO. | Pairwise 4×4, todas las parejas por existir solo dos factores. | `GestionIntegracionesAdaptadorTest` |
| ADP-02 | Verificar mapeo de resultados de verificación. | Servicio real con integración PENDIENTE. | Dependencia externa responde éxito y, en otra ejecución, fallo. | DTO preserva éxito, mensaje y estado ACTIVA o ERROR_CONEXION; la llamada externa solo ocurre durante la verificación. | Each-Use de resultados y estados. | `GestionIntegracionesAdaptadorTest` |
| ADP-03 | Verificar conversión de consulta, deshabilitación e inmutabilidad. | Servicio real con configuraciones en estados alcanzables. | Consultar la lista y deshabilitar una integración. | DTO representa los cuatro estados; lista inmutable; deshabilitada devuelve DESHABILITADA. | Each-Use de estados y operaciones del contrato. | `GestionIntegracionesAdaptadorTest` |
| ADP-04 | Conservar precedencia de autorización y excepciones del servicio. | Servicio real. | Rol no administrador con configuración nula; admin con configuración nula, ID/endpoint inválidos, enum nulo o ID duplicado. | `SecurityException` antes de convertir una configuración inválida si el rol no es admin; con admin se propagan errores del servicio sin ocultarlos. | Clases de equivalencia; precedencia de autorización. | `GestionIntegracionesAdaptadorTest` |
| ADP-05 | Rechazar servicio nulo. | Ninguna. | Construir adaptador con `null`. | NPE. | Valor límite de dependencia. | `GestionIntegracionesAdaptadorTest` |

### 6.5 Integración cliente-servidor — `GestionIntegracionesCu20IntegracionTest`

| ID | Objetivo | Precondiciones | Entradas | Resultado esperado | Técnica | Clase JUnit |
|---|---|---|---|---|---|---|
| INT-01 | Recorrer las cuatro operaciones con componentes reales. | Vista/controlador en EDT; adaptador y servicio reales; sesión admin; doble externo responde éxito. | Consultar vacío, registrar, consultar, verificar y deshabilitar. | Registro PENDIENTE, verificación ACTIVA y posterior deshabilitación reflejados en la vista desde los datos del servicio; llamadas al servicio fuera del EDT. | Each-Use del flujo funcional. | `GestionIntegracionesCu20IntegracionTest` |
| INT-02 | Integrar una verificación negativa. | Integración PENDIENTE; doble externo responde `exito=false`. | Activar/verificar desde la vista. | Resultado negativo no se trata como excepción técnica; servicio y tabla muestran ERROR_CONEXION. | Each-Use de resultado negativo y transición respaldada. | `GestionIntegracionesCu20IntegracionTest` |
| INT-03 | Verificar validación y autorización del servidor. | Servicio real y doble externo con contador. | ID duplicado/inexistente; invocación directa al adaptador con rol no administrador. | Errores esperados; estado anterior sin cambios; no se invoca dependencia externa para entradas rechazadas o falta de autorización. | Clases de equivalencia y Each-Use de errores. | `GestionIntegracionesCu20IntegracionTest` |
| INT-04 | Distinguir fallo técnico de resultado negativo. | Doble externo programado para lanzar excepción o devolver resultado nulo. | Verificar una integración PENDIENTE. | Mensaje técnico genérico; no se filtran detalles; estado no se presenta como verificado. | Each-Use de ramas técnicas del servicio/controlador. | `GestionIntegracionesCu20IntegracionTest` |
| INT-05 | Verificar concurrencia con servicio real y reentrada. | Verificación detenida en un doble externo mediante latch. | Salir y reentrar antes de liberar el latch; luego completar verificación. | EDT sigue respondiendo; no se inicia una segunda operación durante la pendiente; resultado antiguo no aparece y, si el acceso sigue válido, se consulta y muestra el estado actual. | Concurrencia dirigida; latch y timeout. | `GestionIntegracionesCu20IntegracionTest` |

### 6.6 Navegación común

Estas pruebas verifican la navegación compartida con CU17 y CU06 y sus opciones de navegación.

| ID | Objetivo | Precondiciones | Entradas | Resultado esperado | Técnica | Clase JUnit |
|---|---|---|---|---|---|---|
| NAV-01 | Permitir entrada a CU20 solo desde ADMINISTRADOR con sesión válida. | Navegador común con vista y callbacks registrados. | ADMINISTRADOR válido; sesión ausente y cada otro rol. | Solo ADMINISTRADOR accede y activa; los demás no cambian de tarjeta ni llaman al controlador. | Each-Use de roles y clases de acceso. | `NavegadorGestionIntegracionesTest` |
| NAV-02 | Comprobar activación, retorno y salida por navegación. | CU20 registrada; callbacks observables. | Entrar; volver; abandonar también mediante inicio u otro destino. | `activar()` al entrar y `desactivar()` al salir; vuelve al área ADMINISTRADOR si conserva acceso y al inicio si lo pierde. | Each-Use de rutas de salida. | `NavegadorGestionIntegracionesTest` |
| NAV-03 | Comprobar coexistencia con CU17 y CU06. | Navegación de CU17, CU06 y CU20 integrada. | Usar las opciones y transitar entre sus tarjetas. | Las opciones permanecen disponibles en sus áreas; ninguna reemplaza botones o callbacks de las demás. | Pairwise dirigido sobre ambos órdenes de registro de CU17/CU20 y las rutas de navegación verificadas. | `NavegadorGestionIntegracionesTest` |

## 7. Justificación de técnicas no aplicables

- **Valores límite numéricos:** no hay parámetros numéricos continuos ni umbrales aritméticos. Los límites pertinentes son nulo, vacío y blanco en cadenas, además de estado y existencia de la integración.
- **Longitud y sintaxis URL:** no se propone un máximo ni una expresión regular que no estén definidos. El servicio actual valida que ID y endpoint no sean nulos/blancos y que el ID no esté duplicado.
- **Pairwise de campos inválidos:** no hay interacción documentada entre las clases inválidas de ID, endpoint y enumerados. Se variará un campo cada vez para identificar la causa.
- **Pairwise de todas las operaciones × todos los estados:** no hay restricciones de operación por estado para verificar o deshabilitar en el servicio actual. Se prueban las transiciones respaldadas, sin crear reglas adicionales.
- **Pairwise de sincronización:** no aplicable; la operación no forma parte del contrato ni del alcance gráfico de CU20.
- **Datos clínicos y credenciales:** no aplican a estos casos; se usarán solo IDs y endpoints ficticios y una sesión de prueba con rol.

## 8. Concurrencia, navegación y regresión

Los casos `CTL-11` a `CTL-14` y `INT-05` son las pruebas de concurrencia y descarte. Deben comprobar:

- que un `SwingWorker` en vuelo mantiene el bloqueo aunque se desactive la pantalla;
- que la salida invalida el contexto y limpia datos visibles, sin asumir que cancelar detiene la llamada al servicio;
- que la reentrada no lanza otra llamada hasta que el worker anterior haya finalizado;
- que el resultado y los errores de contextos o sesiones obsoletos no se muestran;
- que una sesión válida al completar provoca una consulta fresca, y una sesión no válida no provoca consulta;
- que no aparece una consulta redundante después de una operación ya completada en el contexto vigente;
- que el EDT continúa atendiendo eventos mientras el doble externo permanece bloqueado.

Las pruebas de regresión deben ejecutar las suites existentes de CU00, CU12 y servidor CU20. En particular, deben conservar el inicio y las sesiones por rol de CU00, los patrones Swing/EDT de CU12 y los resultados del servicio: registro PENDIENTE, verificación a ACTIVA o ERROR_CONEXION, deshabilitación y autorización exclusiva para ADMINISTRADOR. La operación `sincronizar` existente en servidor queda fuera de las pruebas del cliente; no se modifica ni se expone.

Las pruebas de navegación `NAV-*` se ejecutaron después de integrar CU20 con la navegación común de CU17 y CU06; sus métodos JUnit y resultados se detallan en la sección 10.

## 9. Criterios de cobertura y calidad

- Cobertura de líneas objetivo: **superior al 80 %**.
- Cobertura de ramas: **al menos 65 %**.
- Duplicación de código: **inferior al 3 %**.
- Pruebas fallidas: **ninguna**.
- Registrar los resultados reales de JaCoCo por módulo y el alcance de cada métrica; no extrapolar la cobertura global al código de CU20.
- La configuración Maven actual contiene un mínimo de líneas del 75 %; ese umbral no sustituye al objetivo superior al 80 %.
- La duplicación debe medirse con el mecanismo que acuerde el equipo; no se declara una medición si no existe evidencia.

Las ramas de mayor interés son autorización, validación local, selección presente/ausente, errores del contrato, resultado positivo/negativo de verificación, fallo de consulta posterior y contexto/sesión obsoletos. Los resultados reales de ejecución y cobertura se registran en la sección 10. La duplicación sigue pendiente de medición; no se declara verificado su objetivo.

## 10. Resultados de ejecución

**Fecha de ejecución: 03/12/2026.**

### 10.1 Correspondencia entre los casos diseñados y las pruebas implementadas

Los 38 identificadores de diseño tienen correspondencia en las clases JUnit previstas. Los casos con parametrización producen más de una invocación en Surefire; por ello, el número de casos de diseño no coincide con el número de pruebas ejecutadas.

| Casos diseñados | Correspondencia implementada |
|---|---|
| MOD-01–MOD-05 | `EstadoGestionIntegracionesTest`; cada caso se identifica con `@DisplayName` por su ID. |
| VIS-01–VIS-05 | `VistaGestionIntegracionesTest`; cada caso se identifica con `@DisplayName` por su ID. |
| CTL-01–CTL-15 | `ControladorGestionIntegracionesTest`; cada caso se identifica con `@DisplayName` por su ID. |
| ADP-01–ADP-05 | `GestionIntegracionesAdaptadorTest`; `ADP-01` ejecuta las 16 combinaciones tipo-estándar de la matriz Pairwise y `ADP-02`–`ADP-05` cubren los casos restantes. |
| INT-01–INT-05 | `GestionIntegracionesCu20IntegracionTest`; cada caso se identifica con `@DisplayName` por su ID. |
| NAV-01 | `NavegadorGestionIntegracionesTest`: `entraDesdeElAreaAdministradorYVuelveUnaVez`, `rechazaLaEntradaSinSesion`, `rechazaLaEntradaConCualquierOtroRol` e `impideEntrarDesdeOtroDestinoAunqueLaSesionSeaDeAdministrador`. |
| NAV-02 | `NavegadorGestionIntegracionesTest`: `entraDesdeElAreaAdministradorYVuelveUnaVez`, `vuelveAlInicioYDesactivaCuandoSePierdeElAcceso` y `desactivaUnaVezAlSalirPorOtraRuta`. |
| NAV-03 | `NavegadorGestionIntegracionesTest`: `conservaLasOpcionesDeCu17YCu20EnAmbosOrdenesYNoAfectaCu12NiCu06`; se complementa con `AplicacionClienteTest.componeCu20DeFormaIndividual`, `componeCu20JuntoConCu12Cu17YCu06` y `lasFabricasDeCu20RechazanDependenciasNulas`. |

### 10.2 Resultados de Surefire

| Alcance | Pruebas ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Cliente | 298 | 0 | 0 | 0 |
| Servidor | 743 | 0 | 0 | 0 |
| **Total** | **1041** | **0** | **0** | **0** |

Las 298 ejecuciones del módulo cliente incluyen 41 invocaciones nuevas de CU20: 38 en las clases de modelo, vista, controlador y navegador, más tres pruebas de composición en `AplicacionClienteTest`. Las 743 ejecuciones del servidor incluyen 56 pruebas de CU20: 25 invocaciones nuevas (20 del adaptador, contando las 16 variantes Pairwise, y cinco de integración) y 31 pruebas preexistentes de `ServicioIntegracionHospitalariaTest`. Estas últimas son pruebas anteriores del servicio servidor, no pruebas nuevas del cliente. El recuento incluye la regresión de las demás suites; no hubo fallos, errores ni omisiones.

### 10.3 Cobertura global

Los porcentajes se calcularon con los contadores missed/covered de los informes JaCoCo por módulo; no se promediaron porcentajes. La cobertura global es una suma ponderada de dichos contadores, no un informe único generado por JaCoCo.

| Alcance del informe | Líneas cubiertas / totales | Cobertura de líneas | Ramas cubiertas / totales | Cobertura de ramas |
|---|---:|---:|---:|---:|
| Cliente | 1562 / 1628 | 95,95 % | 422 / 498 | 84,74 % |
| Servidor | 681 / 737 | 92,40 % | 331 / 384 | 86,20 % |
| Contratos (informe agregado) | 32 / 32 | 100 % | Sin contador de ramas | No aplica |
| **Global ponderada** | **2275 / 2397** | **94,91 %** | **753 / 882** | **85,37 %** |

### 10.4 Cobertura específica de CU20

La cobertura conjunta se calculó sumando los contadores de las clases de CU20 en cliente y servidor y las líneas de sus contratos; no se promediaron porcentajes.

| Alcance CU20 | Líneas cubiertas / totales | Cobertura de líneas | Ramas cubiertas / totales | Cobertura de ramas |
|---|---:|---:|---:|---:|
| Cliente | 414 / 444 | 93,24 % | 117 / 154 | 75,97 % |
| Servidor | 161 / 161 | 100 % | 50 / 50 | 100 % |
| Contratos CU20 | 18 / 18 | 100 % | Sin contador de ramas | No aplica |
| **CU20 combinada** | **593 / 623** | **95,18 %** | **167 / 204** | **81,86 %** |

#### Contadores por clase de producción CU20

`—` indica que JaCoCo no registró ramas para esa clase.

| Módulo | Clase | Líneas cubiertas / totales | Cobertura de líneas | Ramas cubiertas / totales | Cobertura de ramas |
|---|---|---:|---:|---:|---:|
| Cliente | `EstadoGestionIntegraciones` | 29 / 29 | 100 % | 2 / 2 | 100 % |
| Cliente | `ControladorGestionIntegraciones` | 193 / 213 | 90,61 % | 73 / 100 | 73 % |
| Cliente | `ControladorGestionIntegraciones$1` | 20 / 24 | 83,33 % | 12 / 16 | 75 % |
| Cliente | `ControladorGestionIntegraciones$ResultadoEscritura` | 1 / 1 | 100 % | — | No aplica |
| Cliente | `VistaGestionIntegraciones` | 151 / 152 | 99,34 % | 24 / 26 | 92,31 % |
| Cliente | `VistaGestionIntegraciones$ModeloTablaIntegraciones` | 19 / 24 | 79,17 % | 6 / 10 | 60 % |
| Cliente | `VistaGestionIntegraciones$EntradaFormulario` | 1 / 1 | 100 % | — | No aplica |
| Servidor | `ServicioIntegracionHospitalaria` | 65 / 65 | 100 % | 22 / 22 | 100 % |
| Servidor | `GestionIntegracionesAdaptador` | 56 / 56 | 100 % | 24 / 24 | 100 % |
| Servidor | `ConfiguracionIntegracion` | 17 / 17 | 100 % | 4 / 4 | 100 % |
| Servidor | `EstadoIntegracion` | 5 / 5 | 100 % | — | No aplica |
| Servidor | `ResultadoIntegracion` | 8 / 8 | 100 % | — | No aplica |
| Servidor | `TipoSistemaHospitalario` | 5 / 5 | 100 % | — | No aplica |
| Servidor | `EstandarInteroperabilidad` | 5 / 5 | 100 % | — | No aplica |
| Contratos | `IntegracionDto` | 1 / 1 | 100 % | — | No aplica |
| Contratos | `ResultadoIntegracionDto` | 1 / 1 | 100 % | — | No aplica |
| Contratos | `EstadoIntegracionDto` | 5 / 5 | 100 % | — | No aplica |
| Contratos | `ConfiguracionIntegracionDto` | 1 / 1 | 100 % | — | No aplica |
| Contratos | `EstandarInteroperabilidadDto` | 5 / 5 | 100 % | — | No aplica |
| Contratos | `TipoSistemaHospitalarioDto` | 5 / 5 | 100 % | — | No aplica |

Los objetivos de líneas y ramas se cumplen para CU20 en conjunto. `VistaGestionIntegraciones$ModeloTablaIntegraciones` queda por debajo de ambos objetivos si se interpretan como umbrales individuales por clase; los porcentajes conjuntos no ocultan ese resultado.

### 10.5 Incidencia de JaCoCo y duplicación

En la ejecución estándar de `mvn clean verify`, JaCoCo no encontró el archivo de ejecución `jacoco.exec` y omitió la generación de informes y la comprobación correspondiente; el build terminó, pero esa ejecución no proporcionó cobertura utilizable. Para obtener los contadores anteriores se repitió la verificación pasando explícitamente por `-DargLine` el agente JaCoCo existente (`org.jacoco.agent-0.8.16-runtime.jar`) y un destino de ejecución por módulo. No se modificaron los POM ni los umbrales. Con la instrumentación adicional se generaron los informes y la comprobación configurada terminó correctamente.

La duplicación permanece **pendiente de medición**: no se obtuvo un porcentaje ni se declara verificado el objetivo inferior al 3 %. Su seguimiento está relacionado con la Issue #61.

### 10.6 Demostración y versión

En la demostración gráfica se comprobaron manualmente el acceso con administrador, el registro de una integración, su activación simulada mediante la dependencia externa de prueba y su deshabilitación. Se utilizaron datos ficticios; no se realizaron conexiones hospitalarias reales.

La versión del cliente es `1.5.0-SNAPSHOT`, coordinada con el equipo para CU20.

## Regresión de transición 1.0.1

La extracción de `CamposFormulario` conserva las etiquetas, los selectores y la lectura de la configuración. La selección Surefire `*GestionPacientes*,*GestionIntegraciones*` cubre las vistas afectadas. Véanse la [matriz del lanzador](Transicion-1.0.1.md) y las [mediciones de la PR #202](../Informe-1.0.1.md) para distinguir la validación local de la revisión humana pendiente.
