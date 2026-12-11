# CU19 · Diseño de cliente

RF19 · Issue #159 · Construcción, iteración 6 · Release objetivo v0.6.0 · Rama `feature/CU19-cliente` · Base `242b676`.

Propuesta definitiva para revisión humana. Java 21, Swing y MVC sobre la aplicación común. Referencias: [decisiones](../../DECISIONS.md), [CU19 servidor](CU19-diseno-servidor.md), [pruebas de servidor](../pruebas/CU19-casos-prueba.md), [CU18 cliente](CU18-diseno-cliente.md) y diagramas de [CU07](CU07-diseno-cliente.puml) y [CU09](CU09-diseno-cliente.puml).

## 1. Requisitos, actores y flujos

| ID | Requisito |
|---|---|
| CL-01 | Abrir CU19 desde el área del administrador cuando se haya configurado un contrato para su sesión actual. El servidor autoriza cada consulta. |
| CL-02 | Consultar automáticamente una vez al entrar y después solo con **Actualizar**. Mostrar carga, instantánea con filas o estado vacío. |
| CL-03 | Presentar los doce campos en el orden de filas del contrato, en tabla de solo lectura y con desplazamiento. Conservar los valores, el instante UTC y su precisión. |
| CL-04 | Volver o cerrar sesión por la navegación común. Vaciar los datos y descartar respuestas y errores que ya carecen de vigencia. |
| CL-05 | Vaciar la tabla ante errores y mostrar mensajes fijos. Una denegación bloquea las consultas de la activación hasta una nueva entrada. |

Actor principal: Administrador. Colaboradores: CU00 y servidor de auditoría. Precondición local: instancia actual de `SesionUsuario` con rol `ADMINISTRADOR` y contrato vinculado en la composición. Precondición para recibir datos: el servidor admite la sesión, el rol y `CU19_AUDITAR_ACCESOS`. Que el botón esté disponible localmente no acredita dicha admisión.

1. CU00 autentica y vincula los contratos para la sesión emitida. Desde el área Administrador, el usuario abre **Auditar actividades y accesos**.
2. El navegador muestra la tarjeta y activa el controlador. Se limpia la tabla y se inicia la primera llamada en segundo plano.
3. Si la consulta sigue vigente, Swing presenta la instantánea, con filas o con «No hay eventos de auditoría disponibles». Una actualización explícita repite el paso de consulta.
4. **Volver al área de administrador** termina la activación y conserva la sesión común. **Cerrar sesión** termina la activación y ejecuta el cierre de CU00.

En éxito, la vista contiene exactamente la instantánea recibida. El servidor autoriza, lee, anexa y entrega. La vista no añade el hecho de su propia consulta; una consulta posterior puede recibirlo. Si el montaje o la sesión carecen de contrato local, no se abre CU19 ni se lanza una consulta. Durante carga se ignoran pulsaciones adicionales. Ante error vigente, la tabla queda vacía; ante una finalización obsoleta se conserva intacta la pantalla vigente.

## 2. Interfaz y valores

Panel central en el `CardLayout` común, con **Actualizar**, estado visible y `JTable` en `JScrollPane` vertical y horizontal. El navegador aporta Volver y Cerrar sesión. La tabla conserva el orden recibido, sin clasificador interactivo, filtros, exportación, paginación, edición ni borrado.

| Campo | Etiqueta | Valor del modelo |
|---|---|---|
| secuencia | Secuencia | `Long` |
| instante | Fecha y hora (UTC) | `Instant` |
| operacion | Operación | `OperacionAuditoria` |
| origen | Origen | `OrigenAuditoria` |
| idActor | ID del actor | `String` |
| rolActor | Rol del actor | `Rol` |
| tipoObjeto | Tipo de objeto | `TipoObjetoAuditoria` |
| idObjeto | ID del objeto | `String` |
| idRelacionado | ID relacionado | `String` |
| resultado | Resultado | `ResultadoAuditoria` |
| certeza | Certeza del efecto | `CertezaEfectoAuditoria` |
| motivo | Motivo | `MotivoAuditoria` |

La secuencia y los IDs se muestran completos. El renderizador usa `DateTimeFormatter.ISO_INSTANT` en UTC, con `Z` y sin truncar fracciones. Un valor opcional nulo se presenta como `—`. Los enums conservan su valor en el modelo y tienen etiquetas unívocas, por ejemplo «CU09 · Crear informe», «Origen desconocido», «Sin cambio» y «Sin efecto». Se ofrece el nombre contractual en la ayuda contextual. Solo se representan campos del DTO.

## 3. MVC y contratos

Las tres clases son `public final` dentro de `es.uclm.esi.iso2.cliente`. Los campos son privados; las dependencias de constructor son `final`. No se requieren interfaces ni entidades nuevas.

| Clase | Atributos | Operaciones |
|---|---|---|
| `modelo.ModeloTablaAuditoria extends AbstractTableModel` | `List<EventoAuditoriaDto> eventos`, inicialmente vacía | Constructor público sin argumentos. Públicos `void reemplazar(List<EventoAuditoriaDto>)`, `void limpiar()`, `int getRowCount()`, `int getColumnCount()`, `String getColumnName(int)`, `Class<?> getColumnClass(int)`, `Object getValueAt(int,int)`, `boolean isCellEditable(int,int)`. Copia defensiva y notificación de cambio. Edición siempre deshabilitada. |
| `vista.VistaAuditoria extends JPanel` | `ModeloTablaAuditoria modelo`, `JTable tabla`, `JButton actualizar`, `JLabel estado` | Constructor público sin argumentos. Públicos `void alActualizar(Runnable)`, `void mostrarCarga()`, `void mostrarEventos(List<EventoAuditoriaDto>)`, `void mostrarError(String, boolean permitirActualizar)`, `void limpiar()`. Renderizado y habilitación en EDT. Carga, error y limpieza vacían las filas anteriores. |
| `controlador.ControladorAuditoria` | `VistaAuditoria vista`, `Supplier<Optional<SesionUsuario>> sesionActual`, `Function<SesionUsuario, Optional<GestionAuditoria>> auditoriaDe`, `SesionUsuario sesionActiva`, `GestionAuditoria contratoActivo`, `long generacion`, `boolean bloqueadaPorDenegacion`, `SwingWorker<List<EventoAuditoriaDto>, Void> enCurso` | Constructor público con vista, proveedor de sesión y función de contrato. Públicos `boolean disponible()`, `void activar()`, `void desactivar()`. Privados `void actualizar()`, `boolean sigueVigente(SesionUsuario, GestionAuditoria, long, SwingWorker<List<EventoAuditoriaDto>, Void>)`, `void presentarError(Throwable)`. |

El navegador llama al controlador. El controlador consulta `GestionAuditoria.consultarEventos(): List<EventoAuditoriaDto>`, interpreta `ErrorAuditoria` y `CodigoErrorAuditoria`, y actualiza la vista. La vista contiene el modelo y delega la acción Actualizar mediante un callback. Los tipos de la tabla son los del DTO y los enums existentes. Vista y modelo carecen de referencias de sesión.

## 4. Integración y firmas comunes

Las listas de parámetros siguientes son propuestas completas, con tipos y orden. Los nombres `vincular*` se corresponden con la capacidad de cada tipo. Se añade una fábrica con nombre propio para dejar intacta la resolución de sobrecargas históricas.

```text
public static AplicacionCliente conAuditoria(
    GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
    GestionCitasAdministrativas gestionCitas, SolicitudPruebaDiagnostica solicitudes,
    GestionPacientes pacientes, GestionAgendas agendas, GestionParametrosSistema parametros,
    GestionIntegraciones integraciones, Function<String, GestionListasEspera> vincularListasEspera,
    Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
    Function<String, GestionRealizacionPruebas> vincularRealizacion,
    Function<String, GestionInformesImagenes> vincularInformes,
    Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
    Function<String, NotificacionesPaciente> vincularNotificaciones,
    Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
    Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
    Function<String, GestionRolesPermisos> vincularRolesPermisos,
    Function<String, GestionAuditoria> vincularAuditoria)

public ControladorAutenticacion(
    GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
    Function<String, GestionListasEspera> vincularListasEspera,
    Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
    Function<String, GestionRealizacionPruebas> vincularRealizacion,
    Function<String, GestionInformesImagenes> vincularInformes,
    Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
    Function<String, NotificacionesPaciente> vincularNotificaciones,
    Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
    Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
    Function<String, GestionRolesPermisos> vincularRolesPermisos,
    Function<String, GestionAuditoria> vincularAuditoria,
    VistaInicioSesion vista, NavegadorAplicacion navegador)
public Optional<GestionAuditoria> auditoriaDe(SesionUsuario usuario)

public void NavegadorAplicacion.registrarAuditoria(
    JPanel vista, BooleanSupplier disponible, Runnable alEntrar,
    Runnable alSalir, Runnable cerrarSesion)
```

- **AplicacionCliente.** Añadir el campo privado final `Function<String, GestionAuditoria> vincularAuditoria`. Añadir un constructor canónico privado con los mismos parámetros y orden del constructor privado completo existente, seguido de `Function<String, GestionAuditoria> vincularAuditoria`. La firma privada anterior delega con `null`. La fábrica `conAuditoria` exige sesiones, enlace de citas y enlace de auditoría, admite CU18 mediante su proveedor optativo y llama al nuevo constructor. Las demás fábricas conservan sus firmas y delegaciones. En `crearInterfaz`, pasar el proveedor al controlador de autenticación y, cuando se suministre, crear VistaAuditoria y ControladorAuditoria y registrar la tarjeta.
- **ControladorAutenticacion.** Añadir el campo privado final del proveedor y `GestionAuditoria auditoria` a `Acceso`. El constructor privado completo conserva el prefijo `AutenticacionSSO autenticacion` seguido de los parámetros del nuevo constructor público. Conservar la firma privada anterior, que delega con `null` justo antes de vista y navegador. Vincular auditoría solo para `ADMINISTRADOR`, dentro del bloque de vinculación existente y antes de publicar `Acceso`. Un proveedor configurado que lanza o devuelve nulo activa la compensación existente sobre la referencia recién emitida. Ningún acceso parcial queda publicado. `auditoriaDe` exige `acceso.usuario() == usuario`; devuelve vacío sin acceso coincidente o sin proveedor vinculado.
- **NavegadorAplicacion.** Añadir la tarjeta privada `TARJETA_AUDITORIA` y `Runnable alSalirAuditoria`, con protección contra registro duplicado. Registrar el botón en `accionesAdministrador`; comprobar tarjeta actual y disponibilidad antes de abrir. En `mostrarTarjeta`, ejecutar la salida al abandonar CU19. Volver usa la disponibilidad local y Cerrar invoca el cierre común, ambos con guarda de tarjeta actual. El navegador no interpreta errores de auditoría.

En el montaje conjunto, `GestionSesiones`, `montaje::rolesPermisos` y `montaje::auditoria` proceden de la misma autoridad del servidor. CU18 y CU19 reciben la referencia de la misma sesión emitida.

## 5. Ciclo de vida y errores

Todas las mutaciones de estado del controlador, la vista y el modelo se realizan en EDT. `disponible()` consulta solo sesión local y contrato. Una denegación bloquea la activación, con independencia de que la navegación siga disponible.

| Transición | Regla |
|---|---|
| Entrar | Invalidar el contexto anterior, limpiar, capturar sesión y contrato actuales, iniciar nueva generación y lanzar exactamente una consulta automática. |
| Actualizar | Admitir si la activación sigue vigente, no está bloqueada y no tiene worker en curso. Limpiar filas, mostrar carga y deshabilitar Actualizar. |
| Ejecutar | Capturar identidad de sesión y contrato, generación y worker. Guardar `enCurso` antes de `execute()`. `doInBackground()` solo consulta el contrato capturado fuera del EDT. |
| Completar | `done()` en EDT verifica generación, sesión y contrato por identidad, y `enCurso == worker`. Si falla una guarda, retorna antes de tocar filas, estado, referencia al worker o controles. Para un worker vigente, resolver `get()` y liberar su propia referencia. Extraer la causa de `ExecutionException` para clasificar el código. |
| Salir, cerrar o sustituir sesión | Invalidar generación y referencias y limpiar sin esperar al worker. Si se solicita `cancel(true)`, es un esfuerzo local. Una operación servidor iniciada puede continuar y registrar su evento. |
| Denegación vigente | Vaciar, invalidar la consulta completada y marcar `bloqueadaPorDenegacion`. Actualizar permanece deshabilitado. Conservar la sesión común y permitir Volver y Cerrar. Una nueva entrada reinicia el bloqueo y consulta otra vez al servidor. |

Una sola consulta puede estar en curso por activación. Al reentrar puede coincidir físicamente una operación antigua que ya se ejecutaba en servidor. La identidad y la generación impiden cualquier entrega cruzada. Sin sondeo ni reintento automático.

| Resultado vigente | Texto fijo | Actualizar |
|---|---|---|
| `ACCESO_DENEGADO` | No tienes acceso al registro de auditoría. | Deshabilitado durante esta activación. |
| `ADMISION_NO_DISPONIBLE` | No se ha podido comprobar el acceso. Inténtalo de nuevo. | Disponible si sigue vigente. |
| `LECTURA_NO_DISPONIBLE` | El registro de auditoría no está disponible en este momento. | Disponible si sigue vigente. |
| `REGISTRO_NO_DISPONIBLE` | No se ha podido completar la consulta de auditoría. Inténtalo de nuevo. | Disponible si sigue vigente. |
| Fallo inesperado | No se ha podido consultar el registro de auditoría. | Disponible si sigue vigente. |

Todos los errores vigentes vacían la tabla. El mensaje se elige por código, sin texto ni detalles de la excepción. Cancelación al abandonar una activación carece de efecto en la presentación posterior.

## 6. Criterios de aceptación

| Criterio | Comprobación | Trazabilidad |
|---|---|---|
| CA-C01 | Montaje optativo, acceso desde área Administrador y validación servidor. CU18 y CU19 pueden compartir sesión. | RF19 · CL-01 · RN-CU19-02/03/13 |
| CA-C02 | Una llamada automática al entrar. Cada Actualizar aceptado produce una llamada. La consulta en curso bloquea pulsaciones adicionales. Vista vacía diferenciada de fallo. | RF19 · CL-02 · RN-CU19-06/08/09 |
| CA-C03 | Doce valores tipados en el orden recibido, no editables. Precisión UTC, guion, etiquetas unívocas y acceso a todas las columnas. La segunda consulta puede mostrar el hecho de la primera. | RF19 · CL-03 · RN-CU19-01/05/06/09/10 |
| CA-C04 | Volver y cerrar limpian filas y activación. Resultado y error obsoletos no afectan al siguiente worker. Consulta fuera del EDT y entrega en EDT. | RF19 · CL-04 · RN-CU19-03/09/13 |
| CA-C05 | Denegación limpia, bloquea Actualizar y conserva la sesión común. Volver y reentrar provoca nueva consulta. Los otros errores limpian y permiten actualización explícita con su mensaje fijo. | RF19 · CL-05 · RN-CU19-02/03/09/11 |
| CA-C06 | Una vinculación fallida revoca la referencia emitida sin publicar acceso parcial. Fábricas anteriores conservan comportamiento y disponibilidad histórica. | RF19 · CL-01/04 · RN-CU19-03/13 |

## 7. Pruebas preliminares, Visual Paradigm y plan

Proponer `ModeloTablaAuditoriaTest`, `VistaAuditoriaTest` y `ControladorAuditoriaTest` bajo cliente. Proponer `Cu19AuditoriaSwingIntegracionTest` y la demostración `DemoAuditoriaCu19` bajo `servidor/src/test/java`, con composición auditada real y datos sintéticos. Solo se simulan dependencias necesarias o fallos de infraestructura. Diseñar y aprobar el catálogo antes de JUnit. Usar componentes reales, ejecución headless, operaciones Swing en EDT y barreras, latches o futuros con plazo para las esperas, sin `Thread.sleep` como sincronización.

Each-Use preliminar por rol y montaje, estado de vista, opcionales, códigos y ciclo de sesión. Pairwise preliminar entre desencadenante, desenlace y vigencia al completar. Las guardas que impiden lanzar una consulta quedan fuera de ese cruce. Las matrices definitivas y el catálogo `docs/pruebas/CU19-casos-prueba-cliente.md` corresponden a Testing.

Actualizar posteriormente en Visual Paradigm el diagrama de clases, la navegación Administrador–CU19 y las secuencias de vinculación, consulta, denegación, salida y respuesta tardía. El PlantUML adjunto sirve para revisar esa actualización.

1. Revisión humana del diseño.
2. Implementación de modelo, vista y controlador Swing.
3. Composición optativa, autenticación y navegación compatibles.
4. Disciplina de Testing con catálogo y matrices aprobados, JUnit, integración y demostración.

La instantánea completa puede crecer en memoria y la proyección Swing puede requerir tiempo en EDT. El contrato agrupa causas de denegación bajo el mismo código; la interfaz conserva la sesión común. La integración con el ejecutable sigue ligada a #106. Los estados de D-02 se muestran tal como los devuelve el servidor; su ratificación formal queda fuera de este diseño.
