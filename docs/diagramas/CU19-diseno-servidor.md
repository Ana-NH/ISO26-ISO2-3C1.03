# CU19 · Diseño detallado de servidor y contratos

Proyecto ISO26-ISO2-3C1.03 · RF19 · Construcción · Iteración 6 · Release objetivo v0.6.0 · Base `8fe585a`.

La revisión humana acepta la arquitectura, el alcance de 22 operaciones, el permiso dedicado, el montaje optativo y la política general de fallos. Este documento incorpora H1–H5 al diseño revisado. La implementación requiere revisar estos documentos y registrar el commit de diseño. Se aplican D-002, D-003, D-004, D-005, D-0012 y D-0013. D-0014 sigue pendiente de ratificación. [#157](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/157) · [#106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106) · [PR #154](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/154) · [PR #156](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/156)

**Nota retrospectiva del 14/12/2026, base `287148e` (ampliación con asistencia de IA, pendiente de revisión humana).** Se conserva el diseño histórico de D-02. El código actual distingue la inserción del informe y la recuperación equivalente, que se registra como `SIN_CAMBIO / SIN_EFECTO`. La implementación se documenta en el [catálogo de pruebas de CU19](../pruebas/CU19-casos-prueba.md#128-incidencias-límites-y-evidencias). Su ratificación formal figura pendiente.

## 1. Especificación funcional

El servidor registra operaciones de CU00, CU01, CU18, CU07, CU09 y CU19 desde las fronteras de la matriz. El actor principal de CU19 es un Administrador. La precondición de consulta es disponer de una referencia vinculada a un montaje con CU19 y superar la comprobación de sesión vigente, rol y permiso. Cada llamada comprueba de nuevo la referencia.

1. El enlace `CONSULTAR_AUDITORIA` evalúa sesión, rol `ADMINISTRADOR` y permiso `CU19_AUDITAR_ACCESOS` en la autoridad protegida.
2. Tras abandonar el monitor de seguridad, el adaptador obtiene una instantánea del repositorio y construye su proyección inmutable.
3. El adaptador intenta construir y anexar el hecho de acceso. Solo entrega la instantánea si recibe confirmación de publicación. La instantánea corresponde al paso 2 y excluye el evento de esa misma consulta.

| Flujo alternativo | Postcondición |
|---|---|
| Denegación | Sin lectura. Se intenta registrar `RECHAZO` con el actor disponible en la decisión original. Se devuelve `ACCESO_DENEGADO` aunque falle el registro. |
| Fallo técnico de admisión | Si la comprobación o renovación falla por una excepción ordinaria, sin lectura ni entrega. Se intenta registrar `FALLO / NO_APLICA / FALLO_TECNICO`, con actor de la decisión original si ya se obtuvo y, en otro caso, desconocido. Se devuelve `ADMISION_NO_DISPONIBLE` y se conserva la semántica de publicación de sesiones. |
| Fallo de lectura o proyección | Sin entrega. El servicio incrementa `fallosLectura`. El adaptador intenta registrar `FALLO / LECTURA_NO_DISPONIBLE` y conserva este error aunque falle el intento. |
| Fallo de registro después de leer | Sin entrega. Se devuelve `REGISTRO_NO_DISPONIBLE`, incluida la falta de confirmación por error de reloj, construcción, validación o anexado. Un indicador interno recoge el fallo. La ruta de consulta no se invoca recursivamente. |
| Consultas concurrentes | Cada instantánea tiene un punto de captura propio. Puede incluir eventos de otras consultas ya publicados. Cada respuesta satisfactoria está respaldada por su propio evento. |

Para las demás operaciones, la frontera captura el contexto de la admisión y el desenlace de la llamada original, libera los monitores y solicita el registro. El resultado o error contractual y los efectos del negocio se conservan aunque falle la instrumentación. El contrato de CU19 solo expone una consulta de instantánea completa. Quedan fuera modificación, eliminación, exportación, filtros, paginación y persistencia duradera.

## 2. Reglas de negocio

| Regla | Especificación |
|---|---|
| RN-CU19-01 | El servidor emite los eventos. La identidad, el instante, la operación y la clasificación proceden de la ejecución en servidor. |
| RN-CU19-02 | La consulta exige Administrador y permiso dedicado. El permiso se asigna inicialmente solo a ese rol. El perfil Administrador sigue fijo y los dos permisos esenciales de CU18 permanecen como están. |
| RN-CU19-03 | Referencia inválida, caducada o revocada implica actor desconocido. Una sesión válida revalidada contra el directorio permite atribuir denegaciones de rol o permiso al actor de esa misma decisión. Los rechazos de negocio posteriores a admisión conservan el actor. El actor de auditoría jamás concede acceso ni renueva por sí mismo una sesión. |
| RN-CU19-04 | El alta de prescripción se atribuye al médico. Toda emisión, inmediata o programada, se atribuye a `SISTEMA`; se correlaciona por el plan persistido. |
| RN-CU19-05 | Cada operación admite solo los metadatos de su fila. Se excluyen DNI, login, contraseñas, referencias y huellas de sesión, contenidos clínicos, referencias de origen DICOM, UID, texto libre y argumentos, retornos o excepciones completos. |
| RN-CU19-06 | `EXITO`, `SIN_CAMBIO`, `RECHAZO` y `FALLO` describen el desenlace. La certeza sobre el efecto es independiente. Una lectura vacía ejecutada correctamente es `EXITO / NO_APLICA`. |
| RN-CU19-07 | Un `false` de CU01 acredita ausencia de mutación. Se registra `SIN_CAMBIO / SIN_EFECTO / CAUSA_NO_DETERMINADA`. Una excepción genérica se registra como fallo frente a la evidencia disponible; si es una escritura cuyo efecto se desconoce, se usa `INCIERTO`. |
| RN-CU19-08 | Se intenta un evento por llamada externa cubierta. La emisión registra creación o fallo; recuperar una solicitud existente no emite otra creación. Las readmisiones y llamadas internas no se contabilizan aparte. |
| RN-CU19-09 | CU19 autoriza, lee, anexa y entrega en ese orden. Las ramas denegada y de fallo técnico de admisión omiten la lectura. El registro de esos intentos es directo, sin recursión. |
| RN-CU19-10 | El repositorio asigna una secuencia única creciente por ejecución. El instante corresponde al momento en que la instrumentación observa el resultado, antes de anexar. El orden de anexado puede diferir del orden de confirmación. |
| RN-CU19-11 | Una única frontera tolerante contiene fallos ordinarios de reloj, extracción, validación, construcción e invocación del registrador. Cuenta el fallo sin repetir el negocio. La consulta CU19 exige confirmación positiva. Los fallos fatales de JVM quedan fuera de esta garantía. |
| RN-CU19-12 | Se anexa fuera de los monitores de negocio y seguridad. CU18 conserva la publicación conjunta de privilegios y sesiones y sus reglas de revocación y renovación. |
| RN-CU19-13 | El montaje auditado comparte autoridad de sesiones, servicio de auditoría y flujo clínico. La preparación es interna al ensamblaje. Una composición histórica carece de instrumentación activa y no evalúa hechos, relojes ni admisiones adicionales. |
| RN-CU19-14 | El historial reside en memoria y crece con los eventos anexados. Reiniciar pierde historial y contadores. Dos publicaciones independientes dejan una ventana de pérdida o incertidumbre entre negocio y auditoría. La idempotencia de CU07 garantiza como máximo una creación efectiva por ocurrencia en el flujo, sin garantizar la publicación de su evento. |

| Resultado | Certeza admitida |
|---|---|
| `EXITO` | `CONFIRMADO` para un efecto observado y `NO_APLICA` para lectura u operación resuelta sin distinguir escritura. |
| `SIN_CAMBIO` | `SIN_EFECTO`. |
| `RECHAZO` | `SIN_EFECTO` para una mutación rechazada antes de aplicar efecto y `NO_APLICA` para lectura. |
| `FALLO` | `SIN_EFECTO` si consta ausencia de publicación o restauración, `INCIERTO` para una escritura de efecto desconocido y `NO_APLICA` para lectura. |

CU09 puede devolver una imagen tras publicarla o reutilizarla. `incorporarImagen` se clasifica como incorporación resuelta, `EXITO / NO_APLICA`. En CU07 una escritura incierta seguida de recuperación de la solicitud conserva el hecho incierto; la recuperación acredita existencia en esa revisión y omite un nuevo evento de creación. Un fallo de entrega posterior al retorno de una operación confirmada queda en la frontera de transporte de #106.

La regla aprobada sobre identificadores opcionales se concreta en [D-01](#d-01--identificadores-opcionales-de-dominio). La clasificación separada de creación y recuperación de informes es el [refinamiento propuesto D-02](#d-02--informe-nuevo-o-equivalente-propuesta-pendiente-de-ratificación).

## 3. Modelo y firmas

`K` = `es.uclm.esi.iso2.contratos`, `M` = `es.uclm.esi.iso2.modelo`, `P` = `es.uclm.esi.iso2.persistencia`, `S` = `es.uclm.esi.iso2.servicio`. Los tipos de servidor públicos por cruce de paquetes son internos al ensamblaje. Los consumidores reciben interfaces de `K`.

| Tipo y visibilidad | Atributos, constructor y firmas | Dependencias e invariantes |
|---|---|---|
| `K.GestionAuditoria`, interfaz pública | `List<EventoAuditoriaDto> consultarEventos() throws ErrorAuditoria`. | Consulta vinculada a una referencia en servidor. Lista ordenada e inmutable. |
| `K.EventoAuditoriaDto`, record público | Constructor canónico y accesores de `(long secuencia, Instant instante, OperacionAuditoria operacion, OrigenAuditoria origen, String idActor, Rol rolActor, TipoObjetoAuditoria tipoObjeto, String idObjeto, String idRelacionado, ResultadoAuditoria resultado, CertezaEfectoAuditoria certeza, MotivoAuditoria motivo)`. | Secuencia positiva. Actor y rol presentes solo para `USUARIO`. Objeto, relacionado y motivo pueden estar ausentes mediante `null`. |
| `K.ErrorAuditoria`, clase final pública que extiende `RuntimeException` | Campo privado final `CodigoErrorAuditoria codigo`, constructor público `(CodigoErrorAuditoria codigo)`, `public CodigoErrorAuditoria codigo()`. | Mensaje fijo derivado del código, sin causa interna para el cliente. |
| `M.HechoAuditoria`, record público de servidor | Constructor canónico con los mismos componentes de `EventoAuditoriaDto` excepto secuencia, y sus accesores. | Valida combinación actor/origen, resultado/certeza y metadatos según operación. Se construye de forma diferida en la frontera de auditoría. |
| `M.EventoAuditoria`, record público de servidor | Constructor canónico `(long secuencia, HechoAuditoria hecho)` y accesores. | Secuencia positiva y hecho obligatorio, ambos inmutables. |
| `P.RepositorioEventosAuditoria`, interfaz pública de servidor | `EventoAuditoria anexar(HechoAuditoria hecho)`, `List<EventoAuditoria> instantanea()`. | Un retorno válido de anexado acredita publicación. El contrato permite inyectar fallos ordinarios. |
| `P.RepositorioEventosAuditoriaEnMemoria`, final pública de servidor | Monitor, lista y última secuencia privados; constructor público sin argumentos; implementa ambos métodos. | Construye y publica bajo el monitor, devuelve copia ordenada. Una excepción anterior a publicar conserva la lista y la secuencia. |
| `S.RegistradorAuditoria`, interfaz sellada pública de servidor, implementada por `ServicioAuditoria` | `boolean registrar(Supplier<HechoAuditoria> preparar)`. | La evaluación y el anexado ocurren una vez dentro de la frontera común. `true` acredita publicación. `false` expresa falta de confirmación. |
| `S.ServicioAuditoria`, final pública de servidor | Repositorio y dos `AtomicLong` privados; constructor público `(RepositorioEventosAuditoria repositorio)`; `public boolean registrar(Supplier<HechoAuditoria> preparar)`; de paquete `List<EventoAuditoriaDto> instantanea()` y `EstadoAuditoria estado()`. | `registrar` protege `preparar.get()`, el repositorio y la comprobación de confirmación en un único límite de `RuntimeException`. Incrementa `fallosAnexado` también cuando falla la preparación. `instantanea` protege lectura y proyección e incrementa `fallosLectura` ante fallo. |
| `S.EstadoAuditoria`, record de paquete | Constructor canónico `(long fallosAnexado, long fallosLectura)` y accesores. | Vista interna de contadores, sin identidad ni detalle de excepciones. |
| `S.GestionAuditoriaAdaptador`, final de paquete | Privados `String referencia` y `DespachoProtegido.Enlace<Void,List<EventoAuditoriaDto>> consultar`; constructor de paquete con ambos; `public List<EventoAuditoriaDto> consultarEventos()`; estático de paquete `vincular(DespachoProtegido despacho, ServicioSesiones sesiones, ServicioAuditoria auditoria, Clock relojAuditoria): DespachoProtegido.Enlace<Void,List<EventoAuditoriaDto>>`. | El enlace realiza admisión, proyección y registro estricto. Conserva los errores seguros de los flujos alternativos. |

Los **siete** enums nuevos son públicos en `K`, con constructor implícito y sin estado mutable ni métodos adicionales.

| Enum | Valores |
|---|---|
| `OperacionAuditoria` | `CU00_ABRIR_SESION`, `CU00_CERRAR_SESION`, `CU01_CONSULTAR_CITAS`, `CU01_CONFIRMAR_CITA`, `CU01_SOLICITAR_CAMBIO_CITA`, `CU01_CANCELAR_CITA`, `CU18_CONSULTAR_USUARIOS`, `CU18_CONSULTAR_ROLES`, `CU18_CONSULTAR_CATALOGO`, `CU18_CONSULTAR_PERMISOS_ROL`, `CU18_CAMBIAR_ROL`, `CU18_CONCEDER_PERMISO`, `CU18_RETIRAR_PERMISO`, `CU07_PRESCRIBIR`, `CU07_EMITIR_SOLICITUD`, `CU09_CONSULTAR_PRUEBAS`, `CU09_CREAR_INFORME`, `CU09_CONSULTAR_INFORME`, `CU09_INCORPORAR_IMAGEN`, `CU09_LISTAR_IMAGENES`, `CU09_OBTENER_IMAGEN`, `CU19_CONSULTAR_EVENTOS`. |
| `OrigenAuditoria` | `USUARIO`, `SISTEMA`, `DESCONOCIDO`. |
| `TipoObjetoAuditoria` | `SESION`, `CITA`, `USUARIO`, `ROLES`, `CATALOGO_PERMISOS`, `PERFIL_ROL`, `PERMISO_ROL`, `PRESCRIPCION`, `SOLICITUD`, `PRUEBA`, `INFORME`, `IMAGEN`, `REGISTRO_AUDITORIA`. |
| `ResultadoAuditoria` | `EXITO`, `SIN_CAMBIO`, `RECHAZO`, `FALLO`. |
| `CertezaEfectoAuditoria` | `CONFIRMADO`, `SIN_EFECTO`, `INCIERTO`, `NO_APLICA`. |
| `MotivoAuditoria` | `ACCESO_DENEGADO`, `ENTRADA_INVALIDA`, `OBJETIVO_NO_DISPONIBLE`, `CONFLICTO`, `REGLA_DE_NEGOCIO`, `LIMITE_SUPERADO`, `DEPENDENCIA_NO_DISPONIBLE`, `FALLO_TECNICO`, `LECTURA_NO_DISPONIBLE`, `CAUSA_NO_DETERMINADA`. |
| `CodigoErrorAuditoria` | `ACCESO_DENEGADO`, `ADMISION_NO_DISPONIBLE`, `LECTURA_NO_DISPONIBLE`, `REGISTRO_NO_DISPONIBLE`. |

**Metadatos y protección común (H2/H5).** La llamada a `registrar` usa solo el registrador real ya instalado, con un proveedor que difiere reloj, extracción de metadatos, clasificación, validación y construcción del hecho. Todo callback de adaptación que pueda fallar se ejecuta dentro del límite del servicio. El negocio no se invoca dentro de ese proveedor. Su frontera conserva el retorno o excepción original y solo retiene referencias a contexto y resultado ya producidos; la extracción para auditoría es diferida. El registrador sellado tiene una única implementación, de modo que la invocación de sus extensiones se reduce a la evaluación controlada del proveedor y del repositorio. La composición histórica representa instrumentación ausente y omite incluso la creación del proveedor de auditoría.

La procedencia se fija en la frontera, antes de pasar valores al modelo: ID de cuenta del principal protegido, ID de dominio de resultado emitido por el servicio, o nombre estable de un enum validado. El modelo comprueba correspondencia operación/tipo y presencia por fila, formato ASCII con longitud acotada (máximo 128 caracteres, caracteres `A–Z a–z 0–9 . _ -` para IDs internos y `:` solo para el par rol:permiso), y valores permitidos de rol y permiso. El formato por sí solo no acredita procedencia. En CU01, el booleano de éxito acredita el efecto pero no devuelve el identificador de dominio verificado; se registra el tipo `CITA` sin ID. `listarImagenes` omite ID porque su lista puede estar vacía y no se toma el argumento como ID de dominio. Un ID opcional de dominio fuera del formato se omite. Si no puede representarse el ID obligatorio de un actor ya acreditado, la construcción falla dentro del límite tolerante y el contador lo refleja, sin sustituir el actor por otro. Las fixtures usan IDs internos sintéticos con el formato aprobado. Se mantiene la exclusión de datos sensibles incluso si una cadena cumple el formato.

### D-01 · Identificadores opcionales de dominio

La corrección implementará la regla aprobada en el `Supplier` de cada frontera afectada. Primero se identifica el candidato a partir del resultado o plan acreditado y de los campos autorizados por la matriz. Después se comprueban por separado `idObjeto` e `idRelacionado`. Cada ID opcional válido se conserva exactamente y cada ID ausente o inválido se representa como `null`. Un fallo de formato aislado conserva el evento, su clasificación y el otro identificador si es válido. Quedan excluidos el recorte, truncado, sustitución y cualquier lectura adicional para fabricar un ID. Un fallo diferente durante la preparación sigue la política tolerante y diagnóstica existente.

Se propone reutilizar un predicado estricto de servidor, `public static boolean HechoAuditoria.esIdentificadorInternoValido(String identificador)`, tanto en el constructor como en las fronteras. El constructor continúa rechazando los valores obligatorios inválidos, los metadatos prohibidos y los identificadores inválidos que se le entreguen. La frontera solo aplica la omisión a identificadores opcionales de dominio. El actor acreditado se conserva y se valida estrictamente. Los nombres de enums y el par canónico `rol:permiso` conservan la validación específica existente y no se someten al patrón de ID de dominio.

| Frontera | Campos candidatos y procedencia |
|---|---|
| `ServicioRolesPermisos.registrar` | `idObjeto` del usuario devuelto en cambio de rol. La consulta de perfil y las mutaciones de permisos se revisan en esta misma frontera, con sus nombres de rol y permiso procedentes de enums, sin cambiar su representación. |
| `PrescripcionSeguimientoAdaptador.registrarAuditoria` | `idObjeto` del DTO de prescripción devuelto por el alta. |
| `ServicioSeguimientoPeriodico.registrarEmision` | `idObjeto` de la solicitud creada e `idRelacionado` del plan persistido, incluso en un fallo de emisión si el plan es conocido. Validación independiente. |
| `GestionInformesImagenesAdaptador.registrar` | `idObjeto` acreditado en crear/consultar informe e incorporar/obtener imagen. Las dos listas siguen sin ID. |

CU00, CU01, CU19 y las demás operaciones sin identificador de dominio en la matriz carecen de candidatos. Los IDs de cuenta de CU18 y los planes del montaje productivo proceden de tipos o generadores que ya restringen su forma. Las pruebas de formato inválido que no se alcancen por la fachada se aíslan en costuras de infraestructura.

### D-02 · Informe nuevo o equivalente, propuesta pendiente de ratificación

**Propuesta para ratificación humana y del equipo.** El almacén actual admite repetición equivalente devolviendo el informe existente, mientras la frontera auditada clasifica todo retorno normal como inserción confirmada. La propuesta distingue los siguientes resultados para `CU09_CREAR_INFORME`:

| Decisión original | Retorno público de CU09 | Hecho propuesto |
|---|---|---|
| Inserción nueva | DTO del informe publicado | `EXITO / CONFIRMADO`, informe devuelto como objeto acreditado. |
| Informe equivalente existente | DTO del informe existente | `SIN_CAMBIO / SIN_EFECTO`, mismo ID acreditado de INFORME. |
| Informe incompatible existente | `ErrorInformesImagenes(CONFLICTO)` | `RECHAZO / SIN_EFECTO / CONFLICTO`, sin ID de objeto. |

| Componente de servidor | Firma interna propuesta y propagación |
|---|---|
| `persistencia.RepositorioInformesMedicos` | `public final synchronized ResultadoInsercion insertarConResultado(InformeMedico candidato)`; record anidado de servidor `ResultadoInsercion(InformeMedico informe, boolean creado)`. En el mismo monitor, decidir equivalencia, conflicto o creación. `antesDePublicar()` se llama solo antes de insertar, y el resultado `creado=true` se entrega cuando la publicación ya ocurrió. Conservar `public final synchronized InformeMedico insertar(InformeMedico candidato)` como proyección del mismo resultado bajo el monitor reentrante del repositorio. |
| `servicio.ServicioInformesImagenes` | `public ResultadoCreacionInforme crearInformeConResultado(String medico, String idPrueba, String hallazgos, String conclusiones)`; record anidado de servidor `ResultadoCreacionInforme(InformeMedico informe, boolean creado)`. Mantener `coordinar` y la comprobación de permiso existente; trasladar la señal del resultado del almacén dentro de la decisión original. Conservar `crearInforme(...): InformeMedico` como proyección del mismo recorrido. |
| `controlador.GestionInformesImagenesAdaptador` | En el montaje auditado, mantener `ResultadoCreacionInforme` como retorno genérico del negocio en la invocación interna y pasarlo al registro junto con el contexto original. El `Supplier` lee `creado` y extrae el ID después de salir de los monitores. El método público proyecta el informe del resultado al mismo DTO. Se mantienen la traducción de errores y el recorrido histórico sin instrumentación. |

El contrato compartido `GestionInformesImagenes.crearInforme(String, DatosInformeMedicoDto): InformeMedicoDto` queda intacto. La señal procede de la decisión sincronizada original. No requiere consultar el estado antes o después para inferir la inserción. Se mantienen los monitores, la equivalencia, el gancho de prepublicación y los errores existentes.

Si se ratifica D-02, `HechoAuditoria.validarObjeto` admitirá también el ID acreditado de INFORME para `CU09_CREAR_INFORME` con `SIN_CAMBIO`. Mantiene la validación de formato, el resto de combinaciones y la prohibición de ID en rechazo o fallo de esta operación. `validarResultado` ya admite `SIN_CAMBIO / SIN_EFECTO`; el alcance exclusivo de `idRelacionado` en la emisión CU07 permanece igual.

**Observación e inyección (H5).** Pruebas de paquete `servicio` construyen `ServicioAuditoria(RepositorioEventosAuditoria)`, consultan `estado()` e inyectan un repositorio controlado para fallos de lectura y anexado. La variante de montaje de paquete también acepta un repositorio controlado para observar llamadas y probar el flujo completo. Las pruebas pueden inyectar un `Clock` de auditoría que lance una excepción antes de construir el hecho; para validar metadatos se usa un proveedor diferido controlado. Las pruebas ejercitan admisión técnica con el constructor interno de sesiones de reloj/fuente monotónica controlables, sin cambiar el contrato público. La fachada no expone repositorios, diagnóstico ni escritura. La exportación operativa de estos contadores, si procede, se decide en #106.

### Integración con clases existentes

| Clase | Firmas y responsabilidades |
|---|---|
| `S.PoliticaAutorizacion.DecisionAdmision` | Record de paquete `(PrincipalAutenticado principal, String dniPaciente, Motivo motivo, PrincipalAutenticado actorAuditoria)`. `admitida(): boolean` mantiene `principal != null`. Decisión admitida comparte el principal en ambos campos. La política deja ambos vacíos si falla vigencia o identidad. Tras verificarlas, una denegación de rol/permiso conserva solo `actorAuditoria`. Se mantienen los motivos y la renovación depende exclusivamente de `admitida()`. |
| `S.ServicioSesiones` | Constructor protegido de paquete adicional `(AutenticacionSSO autenticacion, EstadoSeguridadEnMemoria estado, RegistradorAuditoria auditoria, Clock relojAuditoria)`. Las firmas de `GestionSesiones` se conservan. Añade de paquete `DecisionAdmision admitirAuditada(String referencia, Rol rol, Set<PermisoFuncional> permisos, Consumer<DecisionAdmision> observar)`. El observador interno solo retiene la decisión original antes de intentar renovar, incluso si la renovación falla. Se conserva `conAdmision` y se reutiliza su decisión. |
| `S.ServicioSesiones.MedicoAdmitido` | Record público de servidor `(String idUsuario, String loginCanonico)`. Login para resolución profesional, nunca para el evento. |
| `S.ServicioSesiones.AdmisionMedicaAuditada` | Record público de servidor `(MedicoAdmitido medico, String idActor, Rol rolActor)`. `public AdmisionMedicaAuditada admitirMedicoAuditado(String referencia, Consumer<AdmisionMedicaAuditada> observar)` en el servicio. Solo el montaje protegido usa esta firma. El componente `medico` se establece exclusivamente si la decisión admite y el resultado del método se obtiene correctamente. El observador retiene únicamente los campos de actor para auditar incluso un fallo al renovar. El método nunca recupera una segunda sesión. |
| `S.CitasPacienteProtegida.Operaciones` | Variante de constructor de paquete `(GestionCitasPaciente servicio, ServicioSesiones sesiones, DespachoProtegido despacho, RegistradorAuditoria auditoria, Clock relojAuditoria)`. La rama auditada retiene la decisión de su única admisión; la histórica usa su camino original. |
| `S.ServicioRolesPermisos` | Variante de constructor de paquete `(EstadoSeguridadEnMemoria estado, RepositorioPrivilegiosEnMemoria repositorio, ServicioSesiones sesiones, DespachoProtegido despacho, RegistradorAuditoria auditoria, Clock relojAuditoria)`. Conserva firmas de los siete métodos. Retiene la decisión original en consultas y mutaciones antes de renovar o publicar. |
| `controlador.PrescripcionSeguimientoAdaptador` | Constructor adicional público `(ServicioSeguimientoPeriodico servicio, ServicioSesiones sesiones, ResolutorIdentidadProfesional resolutor, String referencia, RegistradorAuditoria auditoria, Clock relojAuditoria)`. Resuelve al profesional desde la admisión médica protegida. Conserva constructor con `IdentidadMedico` y precedencia de entrada nula. |
| `controlador.GestionInformesImagenesAdaptador` | Constructor adicional público `(ServicioInformesImagenes servicio, ServicioSesiones sesiones, ResolutorIdentidadRealizacion identidades, String referencia, RegistradorAuditoria auditoria, Clock relojAuditoria)`. Conserva el orden y los errores públicos de admisión, acreditación y readmisión. El acceso posterior a una primera admisión válida conserva el actor inicial. |
| `S.ServicioSeguimientoPeriodico` | Constructor adicional público `(RepositorioPrescripcionesSeguimiento prescripciones, RepositorioSolicitudes solicitudes, Clock relojClinico, ServicioSolicitudesMedico servicioSolicitudes, RegistradorAuditoria auditoria, Clock relojAuditoria)`. El alta mantiene su firma. El intento de emisión registra fuera del monitor de solicitudes. |
| `S.ServicioSolicitudesMedico` | Añade de paquete `ResultadoEmision registrarORecuperarConResultado(String idSolicitud, String dniPaciente, String idMedico, String codigoTipoPrueba, String indicacionClinica, String justificacion, Prioridad prioridad)`. Record anidado de paquete `ResultadoEmision(SolicitudPrueba solicitud, boolean creada)`. La señal procede de la decisión sincronizada. `registrarORecuperarSolicitud(...)` conserva su retorno y delega en la misma decisión. La solicitud manual de CU06 conserva su entrada y comportamiento. |

Los observadores de admisión son internos al servidor y se limitan a retener contexto por invocación. No realizan validación de metadatos, lecturas de reloj, escritura ni llamadas de negocio bajo el monitor. `Instant` procede de `Clock relojAuditoria`; la fuente monotónica de sesiones y el reloj clínico siguen rigiendo, respectivamente, vigencia de sesiones y vencimientos CU07.

## 4. Composición compartida y preparación

`ComposicionSeguridad` crea internamente `ServicioSesiones` protegido y expone una vista `GestionSesiones`. Las fábricas históricas de CU07 y CU09 reciben un `ServicioSesiones` e invocan por separado `crearFlujo`. El montaje optativo vive en `es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas`, donde puede reutilizar el `Flujo` privado.

| Elemento | Firma |
|---|---|
| Fábrica pública del montaje | `public static ConAuditoria enMemoriaConAuditoria(ProveedorSSO proveedor, SemillaSeguridad semilla, DirectorioMedicoCu09 directorio, CatalogoTiposPrueba tipos, CatalogoImagenesSinteticas catalogoImagenes, OrigenImagenesDicom origen, Clock relojClinico, Clock relojAuditoria, Duration frecuencia)`. |
| Variante de paquete para integración | Misma firma con dos parámetros adicionales al final, `RepositorioEventosAuditoria repositorio, PreparacionClinica preparacion`. La fábrica pública proporciona el repositorio real y prescinde de preparación externa. |
| `PreparacionClinica`, interfaz anidada de paquete | `void preparar(ComposicionCitasAdministrativas administrativa, Function<String,GestionSeguimientoPeriodico> prescripciones, Function<String,GestionRealizacionPruebas> realizaciones, GestionSesiones sesiones)`. Entrada de prueba durante ensamblaje; la fachada no retiene el callback ni publica las entradas auxiliares. |
| Puente en `S.ComposicionSeguridad` | `public static <T> T ensamblarConAuditoria(ProveedorSSO proveedor, SemillaSeguridad semilla, GestionCitasPaciente servicioCitas, ServicioAuditoria auditoria, Clock relojAuditoria, BiFunction<ComposicionSeguridad,ServicioSesiones,T> completar)`. API interna por cruce de paquetes, sin getter de sesiones internas. |
| Fábrica en `S.ComposicionSeguridad` | `public GestionAuditoria auditoria(String referencia)`. El montaje histórico carece del enlace; invocar directamente esta fábrica en él falla por configuración. |
| Ayudantes privados en `ComposicionCitasAdministrativas` | `crearSeguimiento(Flujo flujo, Clock relojClinico, RegistradorAuditoria auditoria, Clock relojAuditoria): ServicioSeguimientoPeriodico`; `crearInformes(Flujo flujo, DirectorioMedicoCu09 directorio, CatalogoImagenesSinteticas catalogo, OrigenImagenesDicom origen, Clock relojClinico): ServicioInformesImagenes`. Se reutiliza construcción en fábricas históricas donde se conserve su comportamiento. |
| `ConAuditoria`, clase anidada pública estática final | Implementa `AutoCloseable`. Constructor privado `(ComposicionSeguridad seguridad, Function<String,GestionSeguimientoPeriodico> prescripciones, Function<String,GestionInformesImagenes> informes, ProgramadorSeguimientoPeriodico programador)`, campos privados finales correspondientes. Métodos públicos `sesiones(): GestionSesiones`, `citasPaciente(String): CitasPaciente`, `rolesPermisos(String): GestionRolesPermisos`, `seguimientoPeriodico(String): GestionSeguimientoPeriodico`, `informesImagenes(String): GestionInformesImagenes`, `auditoria(String): GestionAuditoria`, `iniciar(): void` y `close(): void`. |

1. Validar la configuración profesional antes de publicar contratos. Para cada identidad de semilla con `claveProfesional` no nula, comprobar que el directorio resuelve exactamente esa clave desde `loginCanonico`, incluso si su rol actual permite un futuro cambio a médico. Toda identidad médica habilitada necesita ese vínculo y las validaciones de CU18 siguen aplicándose. Un directorio incoherente con la semilla causa fallo de configuración en el montaje auditado. Las comprobaciones de negocio no se relajan.
2. Crear un único repositorio de auditoría, un `ServicioAuditoria` y un `Flujo` mediante `crearFlujo(Optional::empty, codigo -> tipos.buscarPorCodigo(codigo).isPresent())`.
3. Pasar `flujo.paciente()` al puente. Este construye un estado protegido, un `ServicioSesiones`, CU18 y los enlaces CU01/CU19; cierra el despacho con doce rutas y llama a `completar` con la misma autoridad.
4. Construir CU07 con el repositorio y servicio de solicitudes del flujo; construir CU09 con ese repositorio y el de realizaciones del flujo. Usar el mismo directorio profesional, el mismo registrador y las mismas sesiones. Para preparación, instanciar `ConRealizacionPruebas` sobre el mismo `Flujo` con `directorio`, `tipos` y `relojClinico`, sin crear otro flujo.
5. Si la variante de integración recibe preparación, ejecutarla antes de devolver la fachada e iniciar el programador. Construir un único `ProgramadorSeguimientoPeriodico` para CU07. El propietario llama explícitamente a `iniciar()` y `close()`. El montaje fallido carece de programador iniciado.

### Recorrido de preparación ejecutable (H1)

| Paso | Operación real y comprobación |
|---|---|
| 1 | En la costura, `administrativa.pacientes().darAltaPaciente(dni, datos)` crea un paciente activo. `administrativa.agendas().habilitarHuecoAgenda(claveProfesional, fecha, inicio, fin)` crea el hueco; conservar su ID. Usar un código de prueba existente y un reloj clínico controlado que permita citar y realizar según los contratos. |
| 2 | `sesiones.abrirSesion(loginMedico, clave)` abre una sesión protegida. `prescripciones.apply(referencia)` invoca el mismo `GestionSeguimientoPeriodico.prescribirSeguimientoPeriodico(datos)` que usa la fachada, con inicio igual a `LocalDate.now(relojClinico)`. Configurar dos ocurrencias cuando se vaya a verificar posteriormente la emisión programada. |
| 3 | CU07 guarda el plan y emite inmediatamente la primera solicitud. Obtenerla en `administrativa.citas().consultarSolicitudesPendientes(dni)` y verificar su correspondencia con el plan y la ocurrencia 1 mediante el ID determinista. Un fallo de emisión invalida esta preparación aunque el plan se haya guardado. |
| 4 | `administrativa.citas().asignarCita(idSolicitud, idHueco)` crea una cita del mismo flujo. Para probar CU01 sobre una cita todavía modificable, preparar una segunda cita mediante otro plan y hueco; no realizar la cita reservada a CU01. |
| 5 | `realizaciones.apply(referenciaMedica).consultarCitas(fecha)` obtiene la asignación observada en estado programado o confirmado. Usar un hueco de la fecha clínica actual que ya haya comenzado al registrar, o avanzar el reloj clínico de prueba hasta el inicio observado. `registrarRealizacion(DatosRealizacionPruebaDto)` recibe el ID de cita, hueco y fecha programada de esa observación y devuelve `idPrueba`. |
| 6 | Tras recibir la fachada, usar `informesImagenes(referenciaMedica)` para `consultarPruebas()`, `crearInforme(idPrueba, datos)` y `consultarInforme(idPrueba)`. Para imágenes, la fixture conserva el catálogo sintético que suministró al montaje y llama a `catalogoImagenes.registrar(referenciaSintetica, Vinculo)` con el `idPrueba` devuelto y los atributos del DICOM sintético disponible en el origen inyectado. Después usa `incorporarImagen`, `listarImagenes` y `obtenerImagen` por el contrato de CU09. |

La solicitud de preparación siempre procede de CU07. El adaptador histórico de CU06 con identidad vacía permanece encapsulado. CU12–CU14 y CU10 se usan solo como preparación interna del servidor. CU00 y CU07 ya producen eventos en esa preparación. Registrar el máximo de secuencia de la instantánea del repositorio de prueba tras preparar datos y abrir las sesiones de la prueba, antes de la acción bajo prueba. Las aserciones seleccionan secuencias posteriores y la operación esperada. Si se usa una consulta autorizada para observar, su propio evento se verifica aparte; una lectura interna de fixture evita añadirlo al fijar la línea base. El programador permanece detenido hasta que la prueba de emisión programada lo necesite.

## 5. Matriz de las 22 operaciones

Cada fila registra instante, operación, origen, resultado y certeza. «Cuenta» significa ID y rol acreditados en la decisión original. Las denegaciones previas siguen RN-CU19-03. Las lecturas correctas usan `EXITO / NO_APLICA`. Se anexa tras liberar monitores, salvo que un intento de anexado falle y quede señalado.

| Operación | Punto de captura e identidad | Objeto permitido | Resultado, rechazos y fallos | Límite y momento de anexado |
|---|---|---|---|---|
| CU00 `abrirSesion` | Rama protegida de `ServicioSesiones`; cuenta admitida | `SESION`, sin ID | Apertura confirmada, rechazo de credenciales/directorio o fallo técnico | Publicación de sesión; fuera del monitor |
| CU00 `cerrarSesion` | Servicio de sesiones; cuenta de referencia vigente y revalidada en su decisión de retirada | `SESION`, sin ID | Retirada confirmada, ausencia sin efecto o fallo técnico. Caducada o revocada implica actor desconocido | Publicación de retirada o decisión de ausencia; fuera del monitor |
| CU01 `consultarCitas` | `CitasPacienteProtegida.Operaciones`; cuenta | `CITA`, sin ID | Lista incluso vacía, rechazo de admisión o fallo de lectura | Tras proyección |
| CU01 `confirmarCita` | Mismo enlace; cuenta | `CITA`, sin ID | `true` confirmado, `false` sin efecto de causa no determinada, rechazo acreditado o fallo | Retorno de actualización de cita; después del monitor |
| CU01 `solicitarCambioCita` | Mismo enlace; cuenta | `CITA`, sin ID ni motivo | Misma semántica de booleanos, rechazos y fallos | Retorno de actualización de cita; después del monitor |
| CU01 `cancelarCita` | Mismo enlace; cuenta | `CITA`, sin ID | Misma semántica; excepción con efecto desconocido implica `INCIERTO` | Resultado coordinado de cita, solicitud y hueco; después de monitores |
| CU18 `consultarUsuarios` | `ServicioRolesPermisos.consultar`; cuenta | `USUARIO`, sin lista | Lectura, denegación o fallo | Tras proyección y admisión, fuera del monitor |
| CU18 `consultarRoles` | Misma frontera; cuenta | `ROLES`, sin ID | Lectura, denegación o fallo | Tras proyección y admisión |
| CU18 `consultarCatalogoPermisos` | Misma frontera; cuenta | `CATALOGO_PERMISOS`, sin contenido | Lectura, denegación o fallo | Tras proyección y admisión |
| CU18 `consultarPermisosRol` | Misma frontera; cuenta | `PERFIL_ROL`, nombre de rol del perfil devuelto | Lectura, denegación, entrada inválida o fallo | Tras proyección y admisión |
| CU18 `cambiarRolUsuario` | `ServicioRolesPermisos.cambiar`; cuenta anterior a publicación | `USUARIO`, ID de usuario del resultado en cambio o sin cambio | Aplicado, sin cambio, rechazo de acceso/entrada/objetivo/regla/revisión o fallo previo | Publicación de privilegios y revocación o plan sin cambio; después del monitor |
| CU18 `concederPermiso` | Misma frontera; cuenta | `PERMISO_ROL`, rol del perfil devuelto y permiso enum validado, en cambio o sin cambio | Misma clasificación de mutaciones | Mismo límite |
| CU18 `retirarPermiso` | Misma frontera; cuenta | Mismo objeto validado | Misma clasificación de mutaciones | Mismo límite |
| CU07 `prescribirSeguimientoPeriodico` | `PrescripcionSeguimientoAdaptador`; cuenta médica | `PRESCRIPCION`, ID del plan devuelto | Plan guardado, rechazo acreditado o fallo. Fallo de emisión es un hecho independiente | Guardado del plan; se anexa al terminar el adaptador |
| CU07 emisión | `ServicioSeguimientoPeriodico.intentarEmitirOcurrencia`; sistema | `SOLICITUD`, ID devuelto al crear; ID de plan persistido como relacionado | Creación confirmada, recuperación sin nuevo evento, fallo con certeza disponible | Creación dentro de la decisión sincronizada; anexado tras salir |
| CU09 `consultarPruebas` | `GestionInformesImagenesAdaptador`; cuenta médica | `PRUEBA`, sin lista | Lista incluso vacía, denegación o fallo | Tras proyección |
| CU09 `crearInforme` | Mismo adaptador; cuenta | `INFORME`, ID devuelto | Inserción confirmada, rechazo acreditado o fallo según certeza. D-02 propone distinguir recuperación equivalente como `SIN_CAMBIO / SIN_EFECTO`, pendiente de ratificación | Inserción o recuperación en la decisión original, luego retorno/proyección |
| CU09 `consultarInforme` | Mismo adaptador; cuenta | `INFORME`, ID del resultado si existe | `Optional` presente o vacío, rechazo o fallo | Tras proyección |
| CU09 `incorporarImagen` | Mismo adaptador; cuenta inicial y readmisión interna conservada | `IMAGEN`, ID devuelto | Incorporación resuelta, rechazo acreditado o fallo de dependencia/persistencia | Recuperación o publicación; un evento al terminar la llamada |
| CU09 `listarImagenes` | Mismo adaptador; cuenta | `PRUEBA`, sin ID ni lista | Lista incluso vacía, rechazo o fallo | Tras proyección |
| CU09 `obtenerImagen` | Mismo adaptador; cuenta | `IMAGEN`, ID proyectado | Lectura, rechazo o fallo | Tras preparar respuesta, antes de devolver |
| CU19 `consultarEventos` | Enlace del adaptador; cuenta cuando consta | `REGISTRO_AUDITORIA`, sin ID | Éxito con registro confirmado; rechazo; fallo de admisión, lectura o registro | Autorizar → leer → anexar → entregar; errores de admisión omiten lectura |

Los errores públicos preexistentes se conservan. En CU09, un código que agrupa causas se usa con esa misma granularidad. Cuando la instrumentación observa un fallo técnico antes de la traducción, registra el hecho técnico sin cambiar el código del cliente. Reportar un fallo de anexado no implica que la operación de negocio haya fallado.

## 6. Compatibilidad con CU18 y composiciones históricas

| Elemento | Histórico | Auditado |
|---|---|---|
| Catálogo | 27 entradas, incluidas las 26 anteriores | Las mismas 27 entradas |
| Permiso CU19 | Asignado al Administrador, pendiente de aplicación en este montaje | Asignado al mismo rol y aplicado por `CONSULTAR_AUDITORIA` |
| Cobertura | 11 rutas, 4 permisos aplicados y 23 pendientes | 12 rutas, 5 permisos aplicados y 22 pendientes |
| Esenciales, perfil fijo, revocación | Invariantes de CU18 | Mismas invariantes |

CU07 y CU09 usan la autoridad protegida y sus comprobaciones de negocio existentes en el montaje auditado. Sus permisos funcionales siguen pendientes de aplicación. Los constructores y firmas históricos conservan su ejecución, sin preparar hechos, llamar al reloj de auditoría, resolver referencias adicionalmente ni alterar autorizaciones, validaciones, errores o retornos. En CU07 histórico se puede seguir usando `registrarORecuperarSolicitud`. `PoliticaAutorizacion` añade el caso de elegibilidad de CU19 y la vinculación efectiva; la ampliación de `DecisionAdmision` es local y deja `admitida()`, motivos y renovación intactos.

`VistaRolesPermisos.nombrePermiso` añade una etiqueta en su switch exhaustivo. `ContratosCu18Test` conserva la comparación exacta del conjunto y añade la entrada. `Cu18RolesPermisosSwingIntegracionTest` actualiza tamaño, filas, espera y pendientes del montaje histórico, manteniendo el conjunto exacto de cuatro aplicados. Una prueba independiente comprueba cinco aplicados en el nuevo montaje. `DespachoCu18Test` conserva su batería de once rutas.

## 7. Aceptación y trazabilidad

| Criterio | Evidencia esperada | Trazabilidad |
|---|---|---|
| CA-01 | Administrador recupera hechos de las 22 fronteras ejercitadas con operaciones reales. | RF19, RN-01, RN-03 a RN-08, RN-13 · P1, P2, P4–P6 |
| CA-02 | Rol o permiso insuficientes con sesión válida registran cuenta sin lectura. Sesión inválida, caducada o revocada registra desconocido. Fallo técnico de admisión devuelve su código. La falta de permiso se alcanza mediante fixture interna, preservando el perfil fijo. | RF19/RF18, RN-02, RN-03, RN-09 · P3, P5 |
| CA-03 | Instantánea inmutable, evento de consulta visible después y ausencia de entrega ante fallo. Se intenta registrar denegaciones y fallos de lectura/admisión una sola vez. | RF19, RN-09 a RN-11 · P1, P3, P7 |
| CA-04 | Fallos ordinarios de reloj, preparación o repositorio posteriores a un cambio conservan efecto y respuesta; aumentan el contador y no repiten negocio. | RF19, RN-06, RN-07, RN-11, RN-12 · P5, P8 |
| CA-05 | Alta y emisión inmediata correlacionadas; emisión programada sin sesión; concurrencia crea una solicitud efectiva por ocurrencia. El fallo de anexado puede dejar esa creación sin evento confirmado. | RF07/RF19, RN-04, RN-08, RN-14 · P6, P8 |
| CA-06 | Un flujo clínico y una autoridad, demostrados mediante la preparación H1 y revocación común. Eventos de preparación identificados por línea base. Los montajes históricos conservan su comportamiento contractual y omiten la instrumentación. | RF18/RF19, RN-02, RN-12 a RN-14 · P2, P5, P6 |
| CA-07 | Secuencia concurrente única, metadatos validados y ausencia de datos excluidos, incluso ante argumentos manipulados. | RF19, RN-05, RN-10, RN-14 · P1, P4, P7 |
| CA-08 | Catálogo histórico con 26 entradas previas y CU19 pendiente, catálogo auditado con CU19 aplicado; cliente compatible. | RF18/RF19, RN-02, RN-13 · P1–P3 |

En esta tabla `RN-XX` abrevia `RN-CU19-XX`. P1–P8 corresponden a las ocho vistas del PlantUML adjunto.

## 8. Plan de implementación posterior a aprobación

1. **Núcleo.** Crear en contratos `GestionAuditoria.java`, `EventoAuditoriaDto.java`, `ErrorAuditoria.java` y siete archivos de enums. En servidor, crear `modelo/HechoAuditoria.java`, `modelo/EventoAuditoria.java`, `persistencia/RepositorioEventosAuditoria.java`, `persistencia/RepositorioEventosAuditoriaEnMemoria.java`, `servicio/RegistradorAuditoria.java`, `servicio/ServicioAuditoria.java`, `servicio/EstadoAuditoria.java` y `servicio/GestionAuditoriaAdaptador.java`. Verificar proyecciones, límites tolerantes, errores seguros, secuencia e inmutabilidad.
2. **Autorización y registro protegido.** Incorporar CU19 al catálogo y registrar CU00, CU01 y CU18 en sus fronteras originales. Verificar los tres tipos de identidad de H3, la admisión estricta y el fallo posterior a confirmación.
3. **Montaje y clínica.** Conectar CU07 y CU09 al flujo único, probar el recorrido H1, la revocación y la identidad profesional compartidas y ejecutar regresiones históricas. Verificar la señal creación/recuperación, el arranque y cierre del programador y el aislamiento de fallos.
4. **Aceptación y coordinación.** Diseñar equivalencias, valores límite, Each-Use y Pairwise factible. Ejecutar integración, concurrencia determinista, regresión y los controles de #157. Publicar la cobertura efectiva del incremento cuando se implemente.

| Archivo existente | Intervención y alternativa | Regresión prevista |
|---|---|---|
| `PermisoFuncional.java` | Añadir permiso, preservando los 26 anteriores. Autorizar solo por rol omitiría el permiso dedicado. | `ContratosCu18Test`. |
| `PoliticaAutorizacion.java` | Añadir elegibilidad, cobertura y contexto de actor. Actor desconocido en todos los rechazos sería una alternativa conservadora, pero aquí la decisión original ya revalida la identidad y permite el cambio localizado. | `PermisosCu18Test`, `SesionesProtegidasCu18Test` y rechazo/renovación por causa. |
| `RutaProtegida.java` | Añadir la ruta, preservando las once. Un adaptador fuera del despacho perdería cobertura comprobable. | `DespachoCu18Test` y ruta CU19. |
| `ComposicionSeguridad.java` | Puente y enlace optativos. Se evita un getter de sesiones internas. | Montajes histórico y auditado, integración Swing CU18. |
| `ServicioSesiones.java` | Capturar identidad y resultados en la decisión original. Un decorador de `GestionSesiones` no conoce efecto ni actor del cierre. | `ServicioSesionesTest`, `SesionesProtegidasCu18Test` y cierre concurrente. |
| `CitasPacienteProtegida.java` | Capturar decisión y resultado en el enlace actual, sin otro controlador de citas. | `CitasProtegidasCu18Test`, regresión Swing CU01. |
| `ServicioRolesPermisos.java` | Registrar consultas y mutaciones fuera del monitor con contexto original. Un decorador pierde la confirmación. | `CambiosRolCu18Test`, `RevisionesRevocacionCu18Test`, `ConcurrenciaCu18Test`, `FallosCu18Test`. |
| `ComposicionCitasAdministrativas.java` | Añadir `ConAuditoria` y costura de preparación. Un ensamblador externo requeriría duplicar o ampliar visibilidad de `Flujo`. | Integración del mismo flujo y regresiones de fábricas históricas. |
| `PrescripcionSeguimientoAdaptador.java` | Añadir variante auditada manteniendo admisión histórica. Un decorador general perdería momento e identidad de admisión. | `PrescripcionSeguimientoAdaptadorTest`, `SeguimientoPeriodicoCu07IntegracionTest`. |
| `ServicioSeguimientoPeriodico.java` | Observar la emisión donde converge el camino inmediato y programado. El programador por sí solo pierde parte de la cobertura. | `ServicioSeguimientoPeriodicoTest`, `ProgramadorSeguimientoPeriodicoTest`. |
| `ServicioSolicitudesMedico.java` | Señal `creada` en la decisión sincronizada, conservar firma histórica. Consultar después introduciría una carrera. | `ServicioSolicitudesMedicoSeguimientoTest`, regresión CU06. |
| `GestionInformesImagenesAdaptador.java` | Captura de admisión original y retorno; conservar readmisión. Clasificación gruesa evita cambiar `ServicioInformesImagenes` y sus repositorios. | `InformesImagenesCu09Test`, `InformesImagenesClienteCu09IntegracionTest`. |
| `VistaRolesPermisos.java` | Etiqueta imprescindible en switch exhaustivo, sin cambios de navegación. | `VistaRolesPermisosTest`. |
| `ContratosCu18Test.java`, `Cu18RolesPermisosSwingIntegracionTest.java` | Actualizar expectativas fijas del catálogo y la espera de filas, conservando las comprobaciones anteriores. | Catálogo exacto, estado pendiente histórico y cinco aplicados en prueba auditada nueva. |

### Acuerdos y dependencias

Para los refinamientos posteriores, D-01 afecta a `HechoAuditoria` y a las cuatro fronteras de la tabla de [D-01](#d-01--identificadores-opcionales-de-dominio). D-02 sigue pendiente de ratificación. Su plan añade cambios localizados en `RepositorioInformesMedicos`, `ServicioInformesImagenes`, `GestionInformesImagenesAdaptador` y `HechoAuditoria`. La evidencia prevista para ambos refinamientos y la regresión S-06 constan en el [catálogo de pruebas](../pruebas/CU19-casos-prueba.md).

La revisión acepta el alcance de la matriz, el permiso dedicado y el modelo optativo, sin trasladar la auditoría a todos los montajes. La codificación queda pendiente de revisión final de los dos documentos y commit del diseño. El equipo debe coordinar en #106 el ensamblaje ejecutable, transporte, aprovisionamiento real, exposición operativa de contadores y ciclo de vida definitivo de CU07. La integración pendiente incluye CU02–CU06, CU08, CU10, CU12–CU15, CU17 y CU20 y las entradas históricas de los CU parcialmente cubiertos. Una política de retención, límite de memoria, reconciliación de eventos perdidos o una garantía de conservación debe acordarse antes de extender el alcance de este registro en memoria.
