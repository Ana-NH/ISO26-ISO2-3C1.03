# CU18 · Diseño de servidor y contratos compartidos

## 1. Datos generales

Diseño revisado del proyecto ISO26-ISO2-3C1.03. CU18, RF18, Administrador, Construcción, iteración original 18 y replanificada 6, objetivo v0.6.0. Issues #25, #149, #26 y #106. Rama feature/CU18-servidor.

El 09/12/2026, develop local, origin/develop y develop en GitHub apuntan a 807110b1dde3f49ba27bc359339e9ac0450ddfcb. Últimas integraciones CU04 #147/#148, CU05 #142/#144 y CU02 #138/#140. CI #152 exitosa, 1485 cliente y 2038 servidor, sin fallos, errores ni omisiones. La iteración 5 está integrada en develop. La última release publicada es v0.4.0 y v0.5.0 está pendiente. POM padre 0.5.0-SNAPSHOT, contratos 0.8.0-SNAPSHOT, servidor 1.8.0-SNAPSHOT, cliente 1.16.0-SNAPSHOT. Sin avance posterior en develop que altere la base. #149 es la referencia actual de seguimiento del diseño. [CI #152](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/48255138398) · [Releases](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/releases)

## 2. Fuentes y requisitos

- **A · Explícito.** «Gestionar roles y permisos de usuarios», actor Administrador. El enunciado oficial v1.15.3, p. 2, incluye gestión de roles y permisos entre las funciones del administrador. Visual Paradigm, elemento 3WuBKoWGAqACiAiB, acredita el actor y deja vacías las condiciones del CU. La asociación adicional con CU17 en la vista de servidor queda por aclarar. La Wiki aporta PC-01, confidencialidad, responsabilidad y control de accesos. La copia local se consulta sin conciliarla. Su master está un commit por delante y 24 por detrás de la referencia local origin/master en esta comprobación. [Requisitos](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Requisitos-y-casos-de-uso) · [Planificación](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Planificaci%C3%B3n)
- **B · Decisiones aprobadas por la ingeniera responsable el 09/12/2026.** CU00 y SSO simulado, cuatro roles, uno efectivo por usuario, directorio autenticable separado de CU12, asignación local, catálogo fijo y configuración restringida por rol, sesión de administrador en servidor, autoprotección, último administrador operativo, revocación por cambios efectivos, memoria, atomicidad, titularidad preservada, migración transversal separada vinculada a #106 y coordinación con CU19. La responsable aprobó también el perfil ADMINISTRADOR fijo, las cuatro operaciones de CU01 con ambos permisos para gestionar, el rechazo de roles clínicos sin vínculo, la distinción de errores y su tratamiento Swing, el bloqueo de edición sin aplicación y la semilla con vínculos explícitos.
- **C · Precisiones técnicas definitivas del diseño.** Paquetes y visibilidad, inmutabilidad transitiva, cobertura 4/4 y 3/3 de CU01, y aplicación derivada de enlaces protegidos. Véase el apartado final.
- **D · Pendiente.** Ratificación por el equipo de las propuestas, D-0014, fuente canónica definitiva, semilla, alcance de migración, transporte y auditoría. La aprobación de la segunda revisión corresponde a la ingeniera responsable. Los acuerdos generales del equipo siguen pendientes, incluida la ratificación de D-0014 y el contrato con CU19.
- Trazas del análisis anterior y contraste con [#25](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/25), [#149](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/149), [#26](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/26) y [#106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106). Las 43,1/33,9 h y 1.078/848 € de #149 corresponden al CU18 original completo. Las 82,2/63,8 h y 2.055/1.595 € replanificadas cubren CU18 y CU19. Las ventanas conjuntas son 09–10/12 con IA y 11–13/12 sin IA.
- D-002 y D-004 fijan reactor y fronteras simuladas. D-003 mantiene SSO. D-005 reserva aprobación de contratos y diagramas al equipo. D-0012 ubica reglas en servicios reales. D-0013 fija contratos compartidos, MVC e integración en JVM de pruebas. D-0014, aún propuesta, aporta el precedente de sesión opaca y admisión de CU01. CU09 añade la readmisión antes de publicar y el permiso dependiente de la relación clínica. CU17 aporta el contexto de administración por rol y evidencia de autorización de servidor pendiente. [DECISIONS.md](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/807110b1dde3f49ba27bc359339e9ac0450ddfcb/DECISIONS.md) · [CU01 #82](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/82) · [CU09 #112](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/112) · [CU17 #84](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/84)

## 3. Alcance

Consulta de usuarios, roles, catálogo y permisos asignados, cambio de rol de otro usuario y concesión o retirada en perfiles editables. El alcance se limita a servidor y contratos. Alta y eliminación de cuentas corporativas, contraseñas, roles dinámicos, multirrol, permisos por usuario, herencia, jerarquías, comodines, persistencia externa y ejecución de CU19 quedan fuera. El directorio inicial se provisiona en la composición, con cuentas autenticables de demostración.

## 4. Especificación funcional

**Disparador.** El administrador abre la gestión o confirma una edición. **Precondiciones.** Composición inicial válida, sesión vigente, identidad autenticada, rol local ADMINISTRADOR y facultad administrativa correspondiente. **Garantía mínima.** Las peticiones denegadas, inválidas, en conflicto o fallidas antes de confirmar carecen de efectos sobre privilegios y revocaciones de CU18. La admisión válida puede actualizar actividad de sesión.

**F1 Consulta.** El servidor admite al actor y devuelve usuarios autenticables con rol y revisión, roles disponibles, catálogo con roles compatibles y perfiles con permisos y revisión. La lista completa, ordenada por identificador estable, es suficiente para el directorio acotado de la simulación. El rol efectivo ya viaja en cada fila. Una consulta de detalle duplicaría datos, y paginación o filtrado quedan para un volumen acreditado.

**F2 Cambio de rol.** El administrador elige otro usuario, el rol destino y confirma sobre la revisión leída. El servidor revalida al actor dentro de la sección crítica, comprueba el objetivo y las invariantes, publica el cambio con la revocación correspondiente y devuelve la fila confirmada.

**F3 Configuración de perfil.** El administrador pide conceder o retirar un permiso en un perfil editable usando su revisión. El servidor aplica las restricciones de catálogo, confirma el estado y devuelve el perfil resultante. Se invalidan las sesiones de ese rol solo cuando cambia el conjunto efectivo.

**Alternativas y excepciones.** Repetir un estado permitido ya alcanzado devuelve SIN_CAMBIO. Si el estado deseado difiere y la revisión es obsoleta, CONFLICTO exige releer y decidir de nuevo. Entrada mal formada, objetivo ausente, identidad no habilitada para promoción, autoedición, perfil protegido, incompatibilidad, pérdida del último administrador, acceso denegado y fallo técnico se distinguen en §8. La expiración posterior a la visualización obliga a readmitir en el servidor.

**Postcondición de éxito.** La consulta refleja una instantánea coherente por llamada. La mutación devuelve el valor confirmado, con nueva revisión si hubo cambio. Las sesiones afectadas quedan inutilizables para nuevas operaciones antes de comunicar el éxito.

**Aceptación.** En la composición incluida para v0.6.0, las operaciones de esta sección se autorizan con la identidad del servidor. Se verifica el efecto de conceder y retirar un permiso en una ruta existente, con sesiones nuevas y antiguas y preservando titularidad. Se acredita la atomicidad, la autoprotección, el último administrador y la regresión del alcance acordado. La revisión de contratos y UML por la responsable precede a la implementación.

## 5. Reglas de negocio

| ID | Regla |
|---|---|
| RN-CU18-01 | Admitir por referencia de sesión, vigencia e identidad habilitada en servidor. |
| RN-CU18-02 | Exigir ADMINISTRADOR y CU18_CONSULTAR o CU18_GESTIONAR según operación. La verificación precede a toda consulta de objetivos. |
| RN-CU18-03 | Resolver el objetivo por ID opaco registrado. Una cuenta deshabilitada puede consultarse y queda excluida de nuevas asignaciones de administrador. |
| RN-CU18-04 | Cada usuario tiene exactamente un rol vigente. El catálogo fijo define elegibilidad por rol. Toda mutación de rol exige cuenta habilitada. La asignación efectiva exige los requisitos del rol destino de H02, incluida evidencia SSO para ADMINISTRADOR. |
| RN-CU18-05 | Denegar solicitudes de cambio de rol sobre el actor, incluso si repiten el valor. |
| RN-CU18-06 | Aprobado por la responsable para esta iteración. El conjunto de permisos ADMINISTRADOR es fijo durante la iteración. CU18_CONSULTAR y CU18_GESTIONAR son esenciales e indelegables. |
| RN-CU18-07 | Tras publicar debe quedar al menos un administrador operativo según §9. Verificación dentro de la actualización. |
| RN-CU18-08 | En objetivos y perfiles permitidos, asignar el rol vigente, conceder un permiso ya concedido o retirar uno ausente devuelve SIN_CAMBIO sin avance de revisión ni revocación. Elegibilidad y autoprotección se evalúan primero. |
| RN-CU18-09 | Un cambio efectivo exige la revisión esperada del usuario o perfil. Conflictos devuelven un error sin escribir. Cambios sobre objetos distintos pueden prosperar si las invariantes globales se mantienen. |
| RN-CU18-10 | Un cambio de rol revoca por usuario. Un cambio efectivo de permisos revoca por rol. Un rechazo, fallo anterior a publicar o SIN_CAMBIO carece de invalidación. |
| RN-CU18-11 | Una sesión nueva toma rol local. SSO acredita credenciales, su rol de salida no sobrescribe la asignación del directorio. |
| RN-CU18-12 | Permiso funcional y titularidad o relación clínica son condiciones acumulativas. El administrador carece de facultades clínicas por su rol. |
| RN-CU18-13 | Publicar privilegios y revocación visible mediante una única publicación local. No hacer E/S externa en la sección crítica. |

**Tensión explícita.** Editar cualquier permiso de ADMINISTRADOR modifica los privilegios de todos sus miembros, incluido el actor. Congelar solo las dos facultades esenciales conservaría la administración, pero permitiría autoeditar otros permisos del perfil. Un segundo aprobador con el mismo rol también se vería afectado. Una identidad de servicio o un perfil adicional cambiaría la política aceptada. Se propone congelar el perfil completo, incluidas las capacidades administrativas iniciales de CU17 y CU20. Si el equipo exige editar ese perfil, deberá acordar una excepción expresa a la autoprotección o cambiar el modelo. Demostrar concesión y retirada en CU17 con su actor previsto sería incompatible con esta propuesta.

## 6. Modelo de autorización y catálogo inicial

Los identificadores corresponden a capacidades estables. H06 fija el estado de aplicación y la editabilidad operativa de cada uno. Una separación consulta/mutación se usa donde las lecturas y escrituras tienen impacto distinto. Operaciones de un mismo flujo con la misma frontera se agrupan. Las filas activas forman el catálogo de diseño y se asignan inicialmente solo al rol indicado. No hay concesiones entre roles fuera de la elegibilidad de la tabla. El permiso de CU18 de consulta no autoriza mutar. Los cinco CU futuros se señalan en su estado correspondiente.

| RF/CU | Operaciones de contrato o capacidad documentada | Rol elegible | Permiso propuesto | Restricción adicional |
|---|---|---|---|---|
| RF00/CU00 | autenticar, abrirSesion, cerrarSesion | Todos | Ninguno | Abrir por credencial y directorio. Cierre por referencia propia presentada. |
| RF01/CU01 | consultarCitas | PACIENTE | CU01_CONSULTAR_CITAS | DNI de sesión, solo citas propias. |
| RF01/CU01 | confirmarCita, solicitarCambioCita, cancelarCita | PACIENTE | CU01_GESTIONAR_CITAS | Titularidad y transición permitida. |
| RF02/CU02 | consultarNotificaciones, consultarNotificacionesNoLeidas, marcarComoLeida | PACIENTE | CU02_GESTIONAR_NOTIFICACIONES | Destinatario autenticado. |
| RF03/CU03 | consultarHistorialPruebas, consultarHistorialPorModalidad, consultarDetallePrueba | PACIENTE | CU03_CONSULTAR_HISTORIAL | Titularidad del historial y detalle. |
| RF04/CU04 | registrarIncidencia, consultarIncidencias, registrarEncuesta, consultarEncuestas | PACIENTE | CU04_GESTIONAR_INCIDENCIAS_ENCUESTAS | Registros del paciente autenticado. |
| RF05/CU05 | consultarSeguimientos, consultarOcurrencias | PACIENTE | CU05_CONSULTAR_SEGUIMIENTOS | Titularidad antes de paginar. |
| RF06/CU06 | solicitarPruebaDiagnostica | MEDICO | CU06_SOLICITAR_PRUEBAS | Atribución profesional, paciente y catálogo válidos. |
| RF07/CU07 | prescribirSeguimientoPeriodico | MEDICO | CU07_PRESCRIBIR_SEGUIMIENTO | Identidad profesional y reglas de prescripción. |
| RF08/CU08 | consultarSolicitudes, consultarAgendaDisponible | MEDICO | CU08_CONSULTAR_SOLICITUDES_AGENDAS | Resolver claves profesionales por operación. |
| RF09/CU09 | consultarPruebas, consultarInforme, listarImagenes, obtenerImagen | MEDICO | CU09_CONSULTAR_INFORMES_IMAGENES | Solicitante o realizador acreditados. |
| RF09/CU09 | crearInforme, incorporarImagen | MEDICO | CU09_CREAR_INFORMES_IMAGENES | Realizador acreditado, readmisión antes de publicar incorporación con E/S. |
| RF10/CU10 | consultarCitas, registrarRealizacion | MEDICO | CU10_REGISTRAR_REALIZACION | Médico asignado a la cita. La consulta prepara el registro. |
| RF12/CU12 | consultarPaciente | ADMINISTRATIVO | CU12_CONSULTAR_PACIENTES | Alcance administrativo de ficha. |
| RF12/CU12 | darAltaPaciente, modificarPaciente, darBajaPaciente | ADMINISTRATIVO | CU12_GESTIONAR_PACIENTES | Validación de ficha, sin efecto implícito sobre el directorio. |
| RF13/CU13 | consultarSolicitudesPendientes, consultarCitasPorPaciente, consultarHuecosDisponibles | ADMINISTRATIVO | CU13_CONSULTAR_CITACION | Reglas de consulta e histórico de CU13. |
| RF13/CU13 | asignarCita, reprogramarCita, cancelarCita | ADMINISTRATIVO | CU13_GESTIONAR_CITACION | Consistencia cita, solicitud y hueco. |
| RF14/CU14 | consultarAgendaDiaria | ADMINISTRATIVO | CU14_CONSULTAR_AGENDAS | Ámbito administrativo. |
| RF14/CU14 | habilitarHuecoAgenda, bloquearHuecoAgenda, desbloquearHuecoAgenda | ADMINISTRATIVO | CU14_GESTIONAR_AGENDAS | Estado y coherencia de huecos. |
| RF15/CU15 | consultarListaEspera, consultarHuecosDisponibles | ADMINISTRATIVO | CU15_CONSULTAR_LISTA_ESPERA | Ámbito administrativo. |
| RF15/CU15 | cambiarPrioridad, asignarHueco | ADMINISTRATIVO | CU15_GESTIONAR_LISTA_ESPERA | Citación interna bajo CU15, sin exigir un segundo permiso CU13. |
| RF17/CU17 | obtenerParametro, obtenerTodosLosParametros | ADMINISTRADOR | CU17_CONSULTAR_PARAMETROS | Identidad y sesión de servidor pendientes en esa ruta. |
| RF17/CU17 | establecerParametro, eliminarParametro | ADMINISTRADOR | CU17_GESTIONAR_PARAMETROS | Fijo junto al perfil en esta propuesta. |
| RF20/CU20 | consultarIntegraciones | ADMINISTRADOR | CU20_CONSULTAR_INTEGRACIONES | Validar principal en servidor en migración. |
| RF20/CU20 | registrarIntegracion, activarYVerificar, deshabilitarIntegracion | ADMINISTRADOR | CU20_GESTIONAR_INTEGRACIONES | Rol ligado al principal, no al parámetro legado. |
| RF18/CU18 | consultarUsuarios, consultarRoles, consultarCatalogoPermisos, consultarPermisosRol | ADMINISTRADOR | CU18_CONSULTAR | Esencial y fijo. |
| RF18/CU18 | cambiarRolUsuario, concederPermiso, retirarPermiso | ADMINISTRADOR | CU18_GESTIONAR | Esencial y fijo, con autoprotección. |
| RF19/CU19 | Auditar actividades y accesos a datos clínicos | ADMINISTRADOR | CU19_AUDITAR_ACCESOS, candidato | Acordar alcance y operaciones con #26. |
| RF16/CU16 | Generar informes de ocupación, esperas y cancelaciones | ADMINISTRATIVO | CU16_GENERAR_INFORMES_OPERATIVOS, candidato | Delimitar alcance de datos. |
| RF11/CU11 | Consultar estadísticas de sus solicitudes | MEDICO | CU11_CONSULTAR_ESTADISTICAS_SOLICITUDES, candidato | Solo solicitudes del médico. |
| RF21/CU21 | Generar estadísticas globales y reportes de uso | ADMINISTRADOR | CU21_GENERAR_ESTADISTICAS_GLOBALES, candidato | Acordar nivel de agregación y datos. |

La granularidad de permisos podrá revisarse antes de congelar el contrato. «Asignado» indica pertenencia al perfil y «aplicado» indica que la composición verifica el permiso en todas las operaciones asociadas. La tabla de H06 declara la cobertura actual y la candidata.

## 7. Contrato e interfaces propuestas

Firmas Java para revisión. Importaciones de java.util.List y java.util.Set. El contrato se vincula en servidor a la referencia de la sesión, como CU01 y CU09. El cliente utiliza el contrato vinculado y envía únicamente objetivos y datos del cambio. Las siguientes son declaraciones de diseño, sin archivos Java.

~~~java
public interface GestionRolesPermisos {
    List<UsuarioAutenticableDto> consultarUsuarios() throws ErrorRolesPermisos;
    List<Rol> consultarRoles() throws ErrorRolesPermisos;
    List<PermisoDto> consultarCatalogoPermisos() throws ErrorRolesPermisos;
    PermisosRolDto consultarPermisosRol(Rol rol) throws ErrorRolesPermisos;

    ResultadoRolUsuarioDto cambiarRolUsuario(
            String idUsuario, Rol rol, long revisionEsperada) throws ErrorRolesPermisos;
    ResultadoPermisosRolDto concederPermiso(
            Rol rol, PermisoFuncional permiso, long revisionEsperada) throws ErrorRolesPermisos;
    ResultadoPermisosRolDto retirarPermiso(
            Rol rol, PermisoFuncional permiso, long revisionEsperada) throws ErrorRolesPermisos;
}
~~~

| Operación | Validación y autorización | Resultado, efectos y concurrencia |
|---|---|---|
| consultarUsuarios() | CU18_CONSULTAR. | Lista ordenada de todos los registros autenticables provisionados, incluidos deshabilitados señalados. Instantánea por llamada. |
| consultarRoles() | CU18_CONSULTAR. | Cuatro valores en orden de Rol.values(). |
| consultarCatalogoPermisos() | CU18_CONSULTAR. | Catálogo fijo con elegibilidad, carácter esencial y aplicación acreditada para el ensamblaje. Orden por identificador estable. |
| consultarPermisosRol(rol) | CU18_CONSULTAR, rol no nulo. | Conjunto asignado del perfil, revisión y editabilidad del perfil como grupo. La editabilidad de cada permiso se deriva de la política de H06. Instantánea por llamada. |
| cambiarRolUsuario(idUsuario, rol, revisionEsperada) | CU18_GESTIONAR. ID opaco en formato admitido, rol no nulo y revisión no negativa. Objetivo registrado, autoprotección, elegibilidad y último administrador. | CAMBIO_APLICADO con fila confirmada y revocación por usuario, o SIN_CAMBIO con fila vigente. Si hay cambio y la revisión discrepa, CONFLICTO. |
| concederPermiso(rol, permiso, revisionEsperada) | CU18_GESTIONAR. Rol y permiso no nulos, revisión no negativa, perfil editable, permiso elegible y aplicación acreditada según H06. | CAMBIO_APLICADO o SIN_CAMBIO con perfil vigente en el punto de decisión. Revisión obsoleta en cambio efectivo produce CONFLICTO. |
| retirarPermiso(rol, permiso, revisionEsperada) | Mismas comprobaciones, incluida elegibilidad. | Igual tratamiento. Una retirada efectiva revoca las sesiones del rol. |

Las consultas son idempotentes en configuración y pueden renovar actividad. Las mutaciones expresan un estado deseado y admiten reintentos sin repetir una transición ya satisfecha y autorizada. Un reintento tras un cambio intermedio que deshizo ese estado devuelve conflicto con revisión antigua. La respuesta describe el punto de decisión, pues otro administrador puede cambiar después el mismo estado.

## 8. DTO, enumerados y errores

~~~java
public record UsuarioAutenticableDto(
        String idUsuario, String etiqueta, Rol rol, boolean habilitado, long revision) {}
public record PermisoDto(
        PermisoFuncional permiso, Set<Rol> rolesElegibles, boolean esencial, boolean aplicado) {}
public record PermisosRolDto(
        Rol rol, Set<PermisoFuncional> permisos, boolean editable, long revision) {}
public record ResultadoRolUsuarioDto(
        EstadoModificacion estado, UsuarioAutenticableDto usuario) {}
public record ResultadoPermisosRolDto(
        EstadoModificacion estado, PermisosRolDto perfil) {}
public enum EstadoModificacion { CAMBIO_APLICADO, SIN_CAMBIO }
public enum PermisoFuncional {
    CU01_CONSULTAR_CITAS, CU01_GESTIONAR_CITAS,
    CU02_GESTIONAR_NOTIFICACIONES, CU03_CONSULTAR_HISTORIAL,
    CU04_GESTIONAR_INCIDENCIAS_ENCUESTAS, CU05_CONSULTAR_SEGUIMIENTOS,
    CU06_SOLICITAR_PRUEBAS, CU07_PRESCRIBIR_SEGUIMIENTO,
    CU08_CONSULTAR_SOLICITUDES_AGENDAS,
    CU09_CONSULTAR_INFORMES_IMAGENES, CU09_CREAR_INFORMES_IMAGENES,
    CU10_REGISTRAR_REALIZACION,
    CU12_CONSULTAR_PACIENTES, CU12_GESTIONAR_PACIENTES,
    CU13_CONSULTAR_CITACION, CU13_GESTIONAR_CITACION,
    CU14_CONSULTAR_AGENDAS, CU14_GESTIONAR_AGENDAS,
    CU15_CONSULTAR_LISTA_ESPERA, CU15_GESTIONAR_LISTA_ESPERA,
    CU17_CONSULTAR_PARAMETROS, CU17_GESTIONAR_PARAMETROS,
    CU18_CONSULTAR, CU18_GESTIONAR,
    CU20_CONSULTAR_INTEGRACIONES, CU20_GESTIONAR_INTEGRACIONES
}
public enum CodigoErrorRolesPermisos {
    ACCESO_DENEGADO, ENTRADA_INVALIDA, USUARIO_NO_ENCONTRADO,
    CAMBIO_NO_PERMITIDO, CONFLICTO, FALLO_PERSISTENCIA
}
public final class ErrorRolesPermisos extends RuntimeException {
    // Constructor propuesto: ErrorRolesPermisos(CodigoErrorRolesPermisos codigo)
    // Accesor propuesto: public CodigoErrorRolesPermisos codigo()
}
~~~

Los cuerpos de records son esquemáticos. Los constructores canónicos de PermisoDto y PermisosRolDto deben copiar los conjuntos con Set.copyOf. El adaptador retorna List.copyOf en listas. La etiqueta de usuario procede de datos mínimos provisionados, como «Cuenta de paciente A». El DTO excluye login SSO, DNI de vinculación clínica, credenciales, referencias ajenas, huellas y entidades internas. Rol se reutiliza. PermisoFuncional se comparte porque cliente y servidor necesitan los mismos identificadores del catálogo fijo. Se usa el nombre estable como valor de intercambio, jamás el ordinal. La elegibilidad, asignación, etiquetas de error y decisiones de negocio residen en servidor. Los permisos candidatos de CU futuros quedan fuera del enumerado hasta acordar sus capacidades.

Precedencia: 1) autorización de actor, 2) forma de la entrada, 3) existencia del objetivo cuando corresponda, 4) restricciones de autoprotección y elegibilidad aplicables al objeto, 5) estado ya satisfecho, 6) revisión, 7) invariantes del estado candidato, 8) publicación. Usuario desconocido se revela únicamente a un administrador autorizado con una petición válida. ACCESO_DENEGADO cubre sesión, identidad, rol o permiso insuficientes. CAMBIO_NO_PERMITIDO cubre reglas de seguridad y último administrador. FALLO_PERSISTENCIA se reserva a fallo técnico anterior a la confirmación. El error compartido expone el constructor público ErrorRolesPermisos(CodigoErrorRolesPermisos codigo) y el método público CodigoErrorRolesPermisos codigo(). Su mensaje seguro deriva del código, sin causa interna para el cliente. Un fallo de entrega posterior a confirmar es resultado incierto desde el cliente, que debe releer o repetir bajo estas reglas. Esta distinción mantiene el patrón de código de error compartido de CU09 y reserva resultados explícitos para CAMBIO_APLICADO y SIN_CAMBIO.

## 9. Modelo de dominio e identidad

- **UsuarioAutenticable**, inmutable. ID y etiqueta, login SSO canónico, habilitación local, vinculación SSO verificada en la configuración de demostración, rol y revisión. El ID es un UUID provisionado, se representa como String en el contrato y persiste durante la ejecución. El objetivo se acepta en formato UUID canónico. El directorio mantiene índices únicos de ID y de login SSO. La vinculación clínica es responsabilidad de los componentes ya existentes.
- **PerfilPermisosRol**, inmutable. Un perfil por Rol, conjunto efectivo inmutable y revisión. Los permisos elegibles se derivan de una política fija. Los perfiles editables son PACIENTE, MEDICO y ADMINISTRATIVO.
- **PrincipalAutenticado**, interno. ID estable, login canónico y Rol efectivo en la admisión. El adaptador preserva los tipos existentes de IdentidadPaciente e IdentidadMedico. Para paciente, el DNI entregado se toma de una vinculación de identidad acreditada en la composición, con los datos canónicos de la simulación. Para médico, ServicioSesiones mantiene la entrega del login/DNI canónico a ResolutorIdentidadProfesional, ResolutorIdentidadConsulta y ResolutorIdentidadRealizacion. Ser autenticable o poseer un rol no crea automáticamente vínculos clínicos ni profesionales.
- **Administrador operativo.** Usuario local habilitado, asignado a ADMINISTRADOR, con vínculo SSO único incluido entre las cuentas autenticables de la composición y con las facultades esenciales fijas. La condición no exige una sesión abierta. Con ProveedorSSOMock se puede contrastar la semilla con cuentas de prueba conocidas y verificar en integración que la inicial puede autenticarse y ejecutar CU18. El contrato SSO publicado no permite consultar si un tercero ha inhabilitado una cuenta corporativa. La garantía depende de la coherencia de la semilla y de la disponibilidad externa. No se hacen comprobaciones de credenciales de terceros durante una mutación.
- **Semilla y primera cuenta.** Configuración explícita, validada antes de publicar la composición según H07. Identidades tomadas de fixtures compatibles con ProveedorSSOMock, roles locales iniciales declarados e inicialización de perfiles según la tabla. Etiquetas independientes de datos clínicos. El primer administrador proviene de esa configuración validada por el equipo. Cualquier inicio de sesión con identidad desconocida, ambigua, deshabilitada o con rol SSO sin autenticar se rechaza. Los duplicados en la configuración impiden arrancar.

## 10. Persistencia

RepositorioPrivilegiosEnMemoria concentra las instantáneas de usuarios y perfiles. Las invariantes cruzadas se comprueban en ServicioRolesPermisos. EstadoSeguridadEnMemoria posee el monitor y la publicación conjunta de instantáneas de privilegios y sesiones. El repositorio construye candidatos inmutables y ServicioSesiones prepara la copia del registro sin las referencias afectadas. Una única instantánea de estado reúne ambos componentes, sin repositorios públicos alternativos. Las copias protegen conjuntos y mapas de cambios externos, con actualización por reemplazo. Cada mutación efectiva aumenta la revisión del usuario o perfil una sola vez. Las revisiones empiezan en cero, tienen alcance de la ejecución y solo protegen contra edición concurrente de la configuración. Ante desbordamiento se rechaza la publicación como fallo técnico.

El núcleo de memoria mantiene juntos el estado, los planes y las operaciones de paquete. Un repositorio lógico de privilegios agrupa hechos que participan en la misma invariante administrativa. Separar asignaciones y perfiles en repositorios publicables de forma independiente obligaría a coordinar escrituras y recuperación sobre dos fuentes. Se conserva el registro de sesiones como responsabilidad separada, coordinada por el mismo estado. El reinicio vuelve a la semilla validada y elimina sesiones, cambios y revisiones anteriores. La memoria carece de durabilidad entre ejecuciones.

## 11. Servicios, adaptadores y responsabilidades

| Ubicación | Componente | Responsabilidad |
|---|---|---|
| modelo | UsuarioAutenticable, PerfilPermisosRol, PrincipalAutenticado | Datos e invariantes locales, sin I/O ni DTO propios del transporte. |
| servicio, responsabilidad de persistencia | RepositorioPrivilegiosEnMemoria | Instantáneas, índices y copias. Publicación solo a través del estado compartido. |
| servicio, responsabilidad de estado | EstadoSeguridadEnMemoria | Monitor, instantánea vigente y punto de confirmación local. Sin decisiones de autorización. |
| servicio | ServicioRolesPermisos | F1–F3, precedencia, invariantes, preparación y confirmación de cambios. Las mutaciones llaman a la política dentro de la sección crítica. |
| servicio | PoliticaAutorizacion | Criterios de sesión, rol, permiso y elegibilidad. La admisión devuelve principal verificado. El dominio del CU conserva la decisión sobre el recurso. |
| servicio | ServicioSesiones | Apertura, admisión, tiempos, cierre y preparación de invalidaciones. Conserva GestionSesiones. |
| servicio | AutenticacionSSOService | Reutiliza ProveedorSSO para autenticar según el contrato existente y sirve de frontera a sesión. |
| servicio, adaptador interno | GestionRolesPermisosAdaptador | Implementa GestionRolesPermisos, queda vinculado a una referencia y adapta DTO y códigos sin decidir reglas. |
| servicio, fachada de ensamblaje | ComposicionSeguridad | Prepara semilla, comparte estado e instancia de sesiones, construye contratos protegidos e inyecta resolutores de identidad. |

El adaptador depende de una responsabilidad de aplicación y la UI depende de contratos. La inversión de dependencias ya útil es ProveedorSSO y los resolutores inyectados. El repositorio en memoria puede ser concreto mientras exista una única variante. GestionSesiones, AutenticacionSSO y GestionRolesPermisos segregan consumidores según su función. Rol, permisos y DTO no referencian servicios. ServicioSesiones invoca PoliticaAutorizacion como evaluación pura sobre una instantánea. La política no depende de ServicioSesiones ni del servicio CU18. El repositorio no depende de servicios. El estado encapsula publicación y evita escrituras independientes. No se introduce una interfaz adicional solo para repetir la API de un componente concreto.

## 12. Composición y compatibilidad con CU00

El despliegue integrado usa una línea de admisión por GestionSesiones. AutenticacionSSO conserva firma y consumidores aislados de CU00 para pruebas o compatibilidad, pero el resultado directo de ese contrato no crea principal autorizado ni habilita rutas protegidas. La composición del producto evita las fábricas Swing legadas que enlazan autenticación directa y entregan adaptadores sin sesión. Las rutas que se declaren protegidas solo pueden obtenerse como contratos vinculados. Si se conservan rutas legadas fuera del alcance, su exposición y carencia de garantía quedan declaradas en #106. El arranque del producto y la forma de transportar referencias se revisan allí. No se introduce otro empaquetado Maven.

Para abrir una sesión, se acepta únicamente el login provisionado tal como se envía al proveedor conforme a la política de normalización compartida. En la simulación se propone exigir coincidencia exacta con el login canónico registrado, sin resolución automática de alias y sin alta implícita. AutenticacionSSOService llama al proveedor con ese identificador y credenciales, fuera del monitor. Un resultado autenticado se usa como prueba de autenticación de ese login. Dentro del monitor se resuelve de nuevo el vínculo, habilitación y rol local actuales y se registra la sesión. Ante discrepancia con el rol SSO, prevalece el rol local. Para una integración real con alias o con identificadores reutilizables se necesita que el proveedor acredite la identidad canónica, capacidad no demostrada por la firma actual.

## 13. Sesiones

Se conservan SecureRandom con 32 bytes, referencia opaca, huella SHA-256, límites configurables de 30 minutos de inactividad y 8 horas absolutas con tiempo monotónico, cierre idempotente y ausencia de contraseñas en el registro. SesionAutenticadaDto conserva referencia y rol efectivo. ServicioSesiones expone una admisión interna que devuelve principal autenticado vigente, y preserva los métodos de admisión específicos existentes como adaptaciones de esa comprobación. PoliticaAutorizacion añade rol y permiso para las rutas migradas y actualiza la actividad solo tras la admisión completa. Para CU18 la identidad del actor y el permiso se resuelven desde el estado del servidor.

| Causa | Efecto |
|---|---|
| Cierre ordinario | Elimina una referencia, como hoy. |
| Cambio de rol | Elimina todas las referencias cuyo principal es el usuario objetivo. |
| Concesión o retirada efectiva | Elimina todas las referencias del rol afectado. |
| SIN_CAMBIO, rechazo, conflicto o fallo previo a publicación | Sin revocación de privilegios. |

El registro se filtra por ID o rol bajo el monitor con recorrido acotado al tamaño de la simulación. El cliente puede conservar una interfaz visual obsoleta hasta recibir denegación. Una sesión nueva refleja el rol y permisos vigentes. Se conserva el criterio de CU01 para completar o restaurar operaciones ya admitidas y el de CU09 de readmitir antes de publicar imágenes tras E/S. En CU18 toda mutación requiere verificación decisiva bajo el mismo monitor que publica el estado.

## 14. Concurrencia, atomicidad y restauración

1. **Lectura o admisión.** Un solo monitor de seguridad cubre lectura del principal, vigencia, rol, permisos y eventual renovación de actividad. Después se libera el monitor antes de invocar servicios de dominio. Cada consulta de CU18 obtiene una instantánea coherente.
2. **Mutación.** En el monitor comprobar actor, objetivos, revisión y reglas; construir copia candidata de privilegios; validar el último administrador sobre ese candidato; preparar DTO y copia filtrada de sesiones; confirmar sustituyendo la instantánea compuesta. La única publicación es el punto de linealización. La siguiente admisión observa tanto el cambio como la revocación. Ningún código de negocio, proveedor externo, auditor ni repositorio clínico se invoca con ese monitor adquirido.
3. **Apertura.** SSO y preparación de aleatoriedad fuera del monitor. Dentro, resolver privilegios vigentes, comprobar colisión de huella y registrar la sesión. Si hay que obtener más aleatoriedad, liberar y volver a adquirir con nueva resolución. Si se registra antes del cambio, la revocación la elimina. Si se registra después, adopta los privilegios nuevos. La entrega tardía de una referencia ya invalidada resulta inocua para nuevas admisiones.
4. **Cambios simultáneos.** Dos cambios sobre el mismo usuario o perfil observan un orden total. Una revisión obsoleta que pretende otro estado devuelve conflicto. Un cambio de rol simultáneo a uno de permisos se ordena bajo el mismo monitor y aplica los criterios de revocación al estado que observa. Dos administradores que intenten retirar al otro se serializan. Si el primer cambio prospera, el segundo se reautoriza con referencia revocada y se deniega. El último administrador se comprueba sobre el candidato, nunca sobre una lectura previa aislada.
5. **Fallos.** Hasta la publicación se preserva el estado previo, incluida la capacidad de utilizar las referencias que existían. Tras confirmar, una pérdida de respuesta no restaura privilegios retirados. La lectura posterior o el reintento idempotente permite reconciliar el resultado. Una caída de proceso pierde toda la memoria y todas las sesiones, y vuelve a la semilla. El futuro registro de auditoría tiene límites propios.
6. **Bloqueos.** El estado de sesiones actual migra al monitor de seguridad único en esta composición. No se adquiere el antiguo monitor de sesiones en anidamiento con ese monitor ni se retiene el de seguridad al entrar en citación, informes o realización. En CU09 la readmisión precede a la publicación y se ejecuta fuera de los monitores clínicos que se adquirirán posteriormente.

Las revisiones esperadas de los DTO previenen ediciones perdidas. Se propone sincronización compartida para vigencia y revocación, pues es suficiente en una JVM. Usar revisiones de privilegios por principal como mecanismo alternativo exigiría contrastarlas en cada admisión y gestionar registros caducados. Combinar esa alternativa con revocación general por revisiones duplicaría la garantía. No hay transacción distribuida.

## 15. Coordinación con CU19

Eventos candidatos: cambio de rol, concesión, retirada, intento denegado, conflicto, fallo previo a confirmar y revocación derivada. La identidad del actor se incluye si el servidor la ha acreditado. Ante acceso sin principal, el actor queda desconocido y no se toma del cliente. El objetivo es ID opaco o rol y permiso, con valores anterior y posterior cuando proceda, fecha/hora de servidor, resultado y correlación con la operación. Las revocaciones pueden comunicarse por identidad o rol y cantidad afectada. Se excluyen secretos, huellas y datos clínicos.

Preparar la información mínima del cambio a partir de la instantánea confirmada y considerar el evento «confirmado» después de la publicación. Intentos y rechazos son eventos distintos. La entrega a CU19 queda fuera del monitor. Si falla el futuro registro, una opción es informar el fallo de auditoría sin revertir el cambio. Exigir registro previo o entrega garantizada requiere otro acuerdo de consistencia. Responsables de #26 y #149 deberán decidir semántica, obligatoriedad y tratamiento de fallos. El diseño no presupone repositorio, emisor definitivo ni transacción compartida.

## 16. Autorización transversal e impacto

| Grupo | Alcance |
|---|---|
| A · Imprescindible para CU18 | Directorio, perfiles, catálogo, derechos fijos de administración, contrato, servicio, reglas y composición de CU18. |
| B · CU00 y sesiones | Resolver rol local al abrir, principal estable, admisión de administrador, revocación coordinada y separación entre SSO directo y rutas autorizadas. |
| C · Tarea transversal | Añadir admisión a CU12, CU13, CU14 y CU17. Al revisar CU03 y CU06, acreditar los proveedores de identidad en las composiciones seleccionadas. En CU20 sustituir progresivamente el rol de entrada como prueba de actor. Para CU01, CU02, CU04, CU05, CU07, CU08, CU09, CU10 y CU15 añadir las comprobaciones del catálogo sobre los controles vigentes, preservando restricciones clínicas, titularidad y criterios de operación en curso. CU00 mantiene la admisión inicial por credenciales sin permiso funcional. |
| D · #106 | Composición única con servicios e identidades compartidos, rutas finales sin acceso directo a adaptadores legados, protección del transporte y ciclo de vida de CU07. |

**Integración CU01 aprobada por la responsable para v0.6.0.** La variante protegida de ConCitasPaciente.citasPaciente vincula las cuatro operaciones en servidor. consultarCitas exige CU01_CONSULTAR_CITAS. confirmarCita, solicitarCambioCita y cancelarCita exigen conjuntamente CU01_CONSULTAR_CITAS y CU01_GESTIONAR_CITAS. Una única admisión verifica sesión, PACIENTE y todo el conjunto requerido y resuelve el DNI del vínculo canónico. Tras liberar el monitor, GestionCitasPacienteService ejecuta las reglas existentes. El constructor histórico queda disponible para montajes históricos explícitos. La composición protegida no lo expone ni admite un proveedor de identidad arbitrario. Véanse H01–H04.

**Condición propuesta de aceptación.** Antes de habilitar edición, acreditar la comprobación en todas las rutas que figuren activas para ese permiso. Para CU01 se verifica la retirada y restitución de cada permiso, el bloqueo de referencias antiguas, las cuatro operaciones con referencias nuevas, la titularidad y las operaciones previamente admitidas. La construcción protegida falla si no puede componer las cuatro operaciones. El alcance aprobado por la responsable exige acreditar CU01 antes de aceptar RF18 para v0.6.0. Las rutas transversales pendientes quedan identificadas en #106.


## 17. Diagramas

El archivo PlantUML adjunto contiene U1, casos de uso; A1, componentes; C1, contratos; D1, dominio y persistencia; S1, adaptación y política; Q1, consulta y denegación; M1, cambio de rol o permiso con revocación; y X1, concurrencia de administradores y apertura. M1 comparte la secuencia atómica entre cambios de rol y permisos y muestra sus ramas de revocación. X1 complementa el flujo y muestra el orden de confirmación. Visual Paradigm se conserva. PlantUML 1.2025.10 validó los ocho diagramas y generó los ocho SVG, verificados como XML, fuera del repositorio.

## 18. Trazabilidad

| RF / flujo | Regla | Contrato | Componente | UML | Familia de pruebas |
|---|---|---|---|---|---|
| RF18 F1 listar y consultar | 01–03 | consultarUsuarios, consultarRoles, consultarCatalogoPermisos, consultarPermisosRol | GestionRolesPermisosAdaptador, ServicioRolesPermisos, PoliticaAutorizacion | U1, C1, Q1 | Autorización, entradas, aislamiento de DTO. |
| RF18 F2 asignar | 03–05, 07–10, 13 | cambiarRolUsuario | ServicioRolesPermisos, RepositorioPrivilegiosEnMemoria, ServicioSesiones | D1, S1, M1, X1 | Autoprotección, último administrador, idempotencia, conflicto, atomicidad. |
| RF18 F3 conceder/retirar | 04, 06, 08–10, 13 | concederPermiso, retirarPermiso | PoliticaAutorizacion, ServicioRolesPermisos, ServicioSesiones | C1, M1 | Elegibilidad, perfil fijo, revocación por rol, fallo. |
| RF18 con RF00 | 01, 10–11, 13 | GestionSesiones.abrirSesion/cerrarSesion | AutenticacionSSOService, ServicioSesiones, ComposicionSeguridad | A1, S1, X1 | Credenciales, identidad, expiración y carrera de apertura. |
| RF18 con RF01 | 01, 10, 12 | Las cuatro operaciones de CitasPaciente | PoliticaAutorizacion, CitasPacienteAdaptador, GestionCitasPacienteService | A1, S1 | Permiso efectivo, titularidad, integración y regresión. |
| RF18 con RF19 | 02, 09–10, 13 | Resultados de F2 y F3 como origen de hechos | ServicioRolesPermisos, futura coordinación #26 | M1 | Confirmación frente a intento y fallo posterior. |

## 19. Estrategia inicial de pruebas

- **Equivalencia y valores límite.** Login y objetivo válidos, vacíos, desconocidos, ambiguos y deshabilitados. Roles y permisos elegibles, incompatibles o nulos. Revisiones cero, negativas, obsoletas, vigentes y límite. Probar expiración inmediatamente antes, en y después de ambos plazos. Para administradores operativos tomar dos, uno y el candidato con cero. El arranque con semilla sin administrador falla.
- **Each-Use y Pairwise.** Cubrir valores factibles de rol, permiso, estado de sesión, tipo de objetivo, revisión, operación y resultado. Cubrir además combinaciones críticas aunque el par ya aparezca, incluyendo administrador vigente con objetivo propio, y perfil ADMINISTRADOR con cambio repetido y efectivo. Documentar exclusiones de pares inviables.
- **Autenticación, autorización y escalada.** Rol SSO obsoleto frente al local, identidad sin alta local, roles no administrativos, expiración y cierre. Verificar que la denegación precede a buscar el objetivo y que la salida de AutenticacionSSO directa no abre una ruta protegida. Administrar CU18 no concede acceso clínico.
- **Transiciones e idempotencia.** A → B, concedido → retirado, repetición y actualización desde una revisión antigua. Oráculo: una revisión nueva por cambio efectivo, ninguna en SIN_CAMBIO. Un rechazo mantiene configuración y sesiones válidas previas.
- **Concurrencia y fallos.** Dos administradores intentan cambiarse respectivamente, dos ediciones del mismo perfil, cambios sobre usuario y perfil simultáneos, apertura en ambos lados del punto de confirmación, admisión frente a revocación y fallo inyectado antes de publicar o al entregar el resultado. Oráculos: al menos un administrador operativo, publicación conjunta, privilegios antiguos inviables tras confirmar y operación previa admitida con el comportamiento histórico de su CU.
- **Integración y regresión.** CU00 real con ProveedorSSOMock; CU18 real con sesiones en memoria; CU01 con retirada y concesión según §16. Comprobar paciente ajeno, rol clínico inadecuado y preservación de la readmisión de CU09. Usar CI #152 como referencia de regresión. El catálogo definitivo, los escenarios manuales y la codificación JUnit quedan para la disciplina posterior.

## 20. Alternativas descartadas para este borrador

Delegar la edición al SSO requeriría una capacidad que ProveedorSSO no acredita. Usar el DNI de la ficha como cuenta mezclaría identidades clínicas y autenticables. Usar rolActor de cliente reproduciría la carencia de CU20. Una política por usuario, roles dinámicos o herencia aumentaría el espacio de escalada y el alcance. Una capa de seguridad que compruebe titularidad por todos los CU duplicaría reglas de dominio. Dos repositorios con publicaciones independientes dificultarían atomicidad. Revocar después de publicar abriría una ventana de privilegios obsoletos. Se descarta añadir a la vez revocación y verificación por revisión de privilegios para cada sesión. La razón para mantener el perfil ADMINISTRADOR fijo y elegir CU01 figura en §§5 y 16.

## 21. Limitaciones

Persistencia y sincronización circunscritas a una JVM. SSO simulado con semilla conocida, sin prueba de disponibilidad o de gestión corporativa real. Las garantías se aplican a rutas expresamente compuestas y cubiertas, con especial seguimiento de CU12, CU13, CU14, CU17, CU03, CU06 y CU20. La publicación y el envío de la respuesta tienen puntos de fallo distintos. El diseño no acredita una integración de auditoría ni el transporte interprocesos.

## 22. Decisiones pendientes

Confirmar los acuerdos generales del equipo sobre granularidad, lista esencial y asignación inicial; concretar los datos de semilla, clave canónica y evidencia de autenticabilidad; ratificar D-0014 y acordar el alcance transversal de v0.6.0; coordinar migración transversal y composición final en #106; acordar eventos y fallos de auditoría con #26. La coordinación podrá producir una propuesta arquitectónica independiente, sin asignar identificador definitivo ni modificar DECISIONS.md.


## 23. Segunda revisión de diseño · H01 a H07

| Hallazgo | Resolución propuesta | Aprobación pendiente |
|---|---|---|
| H01 | Admisión de las cuatro operaciones CU01, con consulta como condición de gestión. | Aprobados por la responsable. Implementación y pruebas pendientes. |
| H02 | Precondiciones por destino, vínculo clínico o profesional acreditado y resolución inequívoca. | Política de rechazo aprobada. Fuentes definitivas del equipo pendientes. |
| H03 | Distinguir sesión inválida y acceso funcional denegado. Titularidad sigue usando resultado neutral. | Distinción y adaptación Swing aprobadas por la responsable. |
| H04 | Montajes históricos aislados y composición protegida dueña del único contexto de seguridad. | Incorporación al ejecutable #106. |
| H05 | Firmas internas y publicación exclusiva a través del estado compartido. | Distribución de paquetes precisada en esta revisión final. |
| H06 | Edición temporal restringida a permisos cuya aplicación se acredita. | Bloqueo aprobado. Acreditación y migración transversal pendientes. |
| H07 | Semilla verificada y análisis de alcanzabilidad del último administrador. | Semilla explícita aprobada. Datos concretos y evidencia del entorno pendientes. |

### H01 · Contrato CU01 y política recomendada

| Política | Seguridad y titulares | Comportamiento Swing y compatibilidad | Complejidad y pruebas |
|---|---|---|---|
| A · Consulta y gestión independientes | Una sesión con gestión puede modificar citas propias mediante un ID conocido aunque carezca de consulta. La titularidad sigue siendo obligatoria. | Swing selecciona desde el listado y vuelve a consultarlo después de mutar. Gestión sin consulta tendría utilidad principalmente para consumidores externos o selecciones previas y puede producir un refresco denegado. | Matriz sencilla por operación, con un estado adicional de gestión sin consulta cuya semántica y experiencia hay que mantener. |
| B · Gestión exige consulta y gestión | Revocar consulta bloquea todas las operaciones, incluso si se conoce el ID. Revocar gestión conserva solo lectura. Ambas conservan titularidad. | Encaja con seleccionar y refrescar desde Mis citas. Conserva los flujos actuales cuando se asignan ambos permisos. Un consumidor que espere operar solo con ID conocido necesita ambas facultades. | Una comprobación conjunta por operación dentro de una admisión. Cuatro combinaciones de permisos y reglas de dominio independientes. |

Se recomienda **B**. La matriz por llamada es la siguiente. La asignación de gestión puede quedar latente cuando consulta está retirada y recupera efecto al volver a conceder consulta. El catálogo asignado representa ambas claves por separado y la política aplica la dependencia al admitir.

| Operación pública | Permisos exigidos | Regla de dominio que se conserva |
|---|---|---|
| consultarCitas() | CU01_CONSULTAR_CITAS | Solo citas del DNI acreditado. |
| confirmarCita(String idCita) | CU01_CONSULTAR_CITAS y CU01_GESTIONAR_CITAS | Solo cita propia en PROGRAMADA. |
| solicitarCambioCita(String idCita, String motivo) | Ambos | Solo cita propia en PROGRAMADA o CONFIRMADA, con motivo válido. |
| cancelarCita(String idCita) | Ambos | Cancelación, consistencia y restauración según OperacionesCitas. |

CitasPaciente mantiene las cuatro firmas y sus booleanos de dominio. El adaptador protegido recibe una capacidad de admisión por operación, creada por la composición protegida. La capacidad interna AdmisionCitasPaciente expone exigir(Set<PermisoFuncional> permisos) → IdentidadPaciente.Principal, usando la referencia capturada. Comprueba el conjunto en una sola llamada, devuelve el vínculo de paciente acreditado o genera el error seguro de H03. El adaptador delega después en GestionCitasPacienteService. No hay un modo local permisivo ni constructor legado seleccionable desde esa fábrica. Las comprobaciones de permisos de Swing conservan su carácter de presentación.

### H02 · Elegibilidad y transiciones

P exige login SSO provisionado y vínculo explícito, único y comprobable hacia la identidad de paciente del contexto clínico. M exige el mismo tipo de prueba hacia una identidad profesional canónica. Los resolutores específicos de CU valorizan los usos autorizados para ese identificador, aun cuando el rol se pueda asignar. T exige cuenta autenticable habilitada y provisionada para el contexto administrativo, sin vínculo clínico necesario. A exige cuenta habilitada y evidencia SSO comprobada, el perfil fijo con facultades esenciales y la invariante administrativa tras el cambio. La elegibilidad del contexto administrativo puede acreditarse con la provisión explícita del rol en la composición, sin inventar un directorio de empleados ni una facultad del proveedor SSO.

| Origen → destino | PACIENTE | MEDICO | ADMINISTRATIVO | ADMINISTRADOR |
|---|---|---|---|---|
| PACIENTE | Igual | M | T | A |
| MEDICO | P | Igual | T | A |
| ADMINISTRATIVO | P | M | Igual | A |
| ADMINISTRADOR | P y G | M y G | T y G | Igual |

- **Cambios P, M, T, A.** Si faltan los requisitos, CAMBIO_NO_PERMITIDO. Si se aceptan, revocar todas las sesiones del objetivo. En la nueva sesión se aplican los permisos asignados al rol destino en rutas protegidas. Los CU anteriores aún pendientes de migración carecen de esta garantía de permiso configurable.
- **G.** El estado candidato conserva al menos un administrador operativo. El actor autorizado debe ser distinto del objetivo.
- **Igual.** Una cuenta objetivo habilitada y distinta del actor devuelve SIN_CAMBIO sin revocar, aun con revisión anterior. No se repite la concesión del rol. Una cuenta clínica heredada que hubiera perdido su vínculo seguiría sin poder operar sobre recursos.
- **Cualquier origen o destino.** Solicitud contra el propio usuario o contra una cuenta deshabilitada devuelve CAMBIO_NO_PERMITIDO, incluso en la diagonal. La cuenta deshabilitada sigue apareciendo como tal en la consulta. Objetivo desconocido devuelve USUARIO_NO_ENCONTRADO tras admitir al actor.

Recomendación **A, rechazar la asignación clínica sin vínculo acreditado**. Evita un rol que no puede desempeñar su función y detecta inconsistencias pronto. La alternativa B facilita un alta por pasos, pero introduce estados clínicos incompletos sin que el alcance contemple gestionar vínculos. La resolución se hace por ID opaco, con una vinculación provisionada al sujeto canónico, nunca por el DNI objetivo de la petición o por igualdad accidental de dos valores de ID. Una vinculación ausente, duplicada, contradictoria o referida a otro sujeto se rechaza al sembrar, asignar o admitir según dónde se detecte. Un mismo tipo de identidad clínica o profesional no puede aparecer ligado a diferentes cuentas dentro del mismo contexto. Se consultan vínculos elegibles desde una instantánea local validada o configuración inmutable, sin tomar monitores clínicos durante la mutación. El cambio de rol no edita fichas, agendas, solicitudes, informes ni historiales y no traslada titularidad. Si una vinculación deja de ser válida en el contexto de un CU, dicho CU debe rechazar su uso aunque el rol local siga asignado. CU01 mantiene el filtro de DNI y CU09 mantiene relación clínica y la comprobación de la clave profesional en el ámbito de su directorio.

### H03 · Errores de CU01 y comportamiento del cliente

Se conserva ErrorRolesPermisos con ACCESO_DENEGADO como respuesta uniforme de CU18. Para la **integración coordinada de CU01** se propone un error de acceso etiquetado y acotado, siguiendo los códigos estables de CU09. No cambia la firma de CitasPaciente. Propuesta de tipos compartidos para esa tarea:

~~~java
public enum CodigoErrorAccesoCitas { SESION_INVALIDA, ACCESO_DENEGADO }
public final class ErrorAccesoCitas extends RuntimeException {
    // Constructor propuesto: ErrorAccesoCitas(CodigoErrorAccesoCitas codigo)
    // Accesor propuesto: public CodigoErrorAccesoCitas codigo()
}
~~~

| Situación interna | Respuesta de CU01 | Comportamiento cliente |
|---|---|---|
| Sin referencia, desconocida o mal formada | SESION_INVALIDA | Invalidar solo el contexto asociado. Mostrar inicio de sesión si ese contexto sigue activo, sin reintentar automáticamente. |
| Expirada o revocada | SESION_INVALIDA | Igual. El estado eliminado del índice no requiere un registro histórico para diagnosticar públicamente la causa. |
| Sesión vigente, rol no admitido o permiso insuficiente | ACCESO_DENEGADO antes de consultar citas | Mantener la sesión. En consulta, retirar filas de esa vista y sus acciones, informar falta de acceso y permitir volver al área disponible. En mutación, mostrar denegación y bloquear las acciones de gestión según el estado de la sesión. Evitar el salto a login. |
| Permiso suficiente y cita ajena, inexistente o transición inadmisible | Resultado neutral false en mutaciones. Listado restringido al titular. | Mensaje común «La operación ya no está disponible». Ninguna pista sobre la existencia de recursos ajenos. |
| Fallo técnico | Fallo técnico con mensaje seguro | Mantener sesión y permitir refresco explícito. Si la escritura se confirmó y falló solo el refresco, conservar el resultado de escritura e informar del fallo de lectura. |

ControladorCitasPaciente.ejecutar ya separa aplicación y fallo de refresco. Hoy aplicar e informarFallo tratan SecurityException como fin de acceso. La variante protegida requiere despachar primero los códigos tipados y mantener la comprobación vigente(contexto), para no cerrar una sesión posterior desde un trabajador antiguo. Ante SESION_INVALIDA en el refresco se preservará la indicación de una escritura ya confirmada. Ante ACCESO_DENEGADO en el refresco, se limpia el listado sin invalidar la sesión. El tratamiento histórico de SecurityException queda como compatibilidad de montajes anteriores y no como semántica del nuevo contrato protegido. Una sesión nueva y vigente tras retirada de consulta recibe ACCESO_DENEGADO; la referencia antigua recibe SESION_INVALIDA. No se reenvían credenciales ni se reintentan mutaciones al volver a entrar.

### H04 · Inventario y aislamiento de composiciones

| Punto real inspeccionado | Garantía observada y coexistencia propuesta |
|---|---|
| ServicioSesiones(AutenticacionSSO), con Clock/SecureRandom/duraciones, y con LongSupplier adicional | Hoy construyen su registro privado, autentican y copian el rol de SSO. Conservan firmas y funcionamiento en montajes históricos explícitos. La variante compartida solo se crea mediante fábrica de composición, con modo fijo e imposible de cambiar durante su vida. |
| abrirSesion, cerrarSesion, admitirPaciente, admitirAdministrativo, admitirMedico | Conservan sus firmas. En la instancia compartida, apertura toma rol local y las admisiones históricas leen el mismo registro y rol local. Las rutas que requieren permisos usan la política de admisión de la composición y no interpretan las admisiones históricas como comprobación de permiso. |
| CitasPacienteAdaptador(GestionCitasPaciente, IdentidadPaciente), ConCitasPaciente.citasPaciente(ref) | El constructor actual y la fábrica histórica admiten por identidad y rol. Para el ensamblaje protegido se propone un constructor de uso interno con capacidad vinculada a la política común, accesible solo a través de su fábrica. El modo protegido de ConCitasPaciente selecciona únicamente esta variante para sus contratos CU01. No exporta una fábrica alternativa sin permisos para ese flujo. |
| ComposicionCitasAdministrativas.enMemoria / enMemoriaConCitasPaciente | La primera recibe identidad médica inyectable y entrega contratos administrativos directos. La segunda recibe ServicioSesiones y añade CitasPaciente y listas de espera. Los montajes históricos conservan su API. La capacidad protegida no acepta un ServicioSesiones arbitrario del ensamblador. |
| AplicacionCliente y ControladorAutenticacion.autenticar | Las fábricas con AutenticacionSSO usan el resultado directo como rol de navegación. conCitasPaciente y configuraciones de paciente con GestionSesiones abren sesión con referencia. La composición protegida entrega GestionSesiones y una fábrica de CitasPaciente de la misma procedencia. Una sesión visual de CU00 directo no concede una referencia del contexto protegido. |
| enMemoriaConSeguimientoPeriodico, ConSeguimientoPeriodico, enMemoriaConInformesImagenes, ConInformesImagenes | Reciben ServicioSesiones y lo reutilizan para sus rutas, resolviendo claves profesionales. Ejemplos: DatosCu07, DemostracionSeguimientoPeriodicoCu07, DemoInformesImagenesCu09.preparar e InformesImagenesCu09Test. Los montajes de prueba conservan sus adaptadores. Su incorporación a #106 exige recibir la misma instancia compartida y revisar la aplicación de permisos de sus rutas. |
| ComposicionIncidenciasEncuestasPaciente.enMemoria | Inyecta ServicioSesiones y un reloj, y devuelve adaptadores vinculados. DemoIncidenciasEncuestasCu04 y ComposicionIncidenciasEncuestasPacienteTest ilustran montajes con proveedor simulado. En #106 la composición común proporciona la instancia compartida. |
| Montajes de CU01 y comunes | ServicioSesionesTest y CitasPacienteAdaptadorTest montan piezas directamente. GestionCitasPacienteIntegracionTest y DemoCitasPacienteCu01 usan la composición histórica. Las futuras pruebas protegidas deberán obtener ambas fachadas exclusivamente de ComposicionSeguridad. |

**A. Histórico.** Construcción explícita para pruebas, demostraciones o compatibilidad aislada. Conserva el significado legado de AutenticacionSSO. Una referencia de otro registro queda inválida en el protegido.

**B. Protegido.** ComposicionSeguridad crea una única autoridad y expone vistas de solo contrato para abrir, gestionar y vincular citas. Los objetos con acceso al núcleo reciben la misma instancia desde la fábrica. El adaptador protegido ignora cualquier posibilidad de seleccionar modo según un argumento del usuario. La configuración de un montaje protegido requiere una capacidad vinculada emitida por la fábrica, sin aceptar una política, un directorio o un registro externos por separado. Tras autenticar, la apertura resuelve la asignación vigente dentro del monitor antes de registrar la sesión. La respuesta del proveedor nunca repone un rol anterior en este modo.

**C. #106.** Integración posterior de rutas y repertorio común. Quedan por acreditar arranque y transporte, exposición de servicios legados, uso de vínculos profesionales compartidos, ausencia de otro registro accesible para las mismas rutas y cobertura de permisos fuera de CU18 y del piloto aprobado. El hecho de inyectar una instancia compartida en otras composiciones verifica vigencia y rol, y requiere migrar su política antes de acreditar permisos funcionales.


### H05 · Firmas internas esenciales

Son firmas de diseño. P indica visibilidad de paquete, + pública y – privada. Los tipos de planes, resultados y peticiones indicados son valores internos cerrados o de alcance de método, no APIs de transporte. Los accesores de records internos se omiten cuando solo leen los campos de D1.

| Tipo / visibilidad y firma | Responsabilidad, precondiciones, dependencia y errores |
|---|---|
| UsuarioAutenticable + constructor de valor (String idUsuario, String etiqueta, String loginCanonico, boolean habilitado, boolean vinculoSsoVerificado, Rol rol, long revision) | Valor inmutable de servidor. ID canónico y clave provisionada, rol presente y revisión no negativa. Argumento inválido rechaza la semilla o el candidato. Los vínculos clínicos pertenecen al índice separado de InstantaneaPrivilegios. |
| UsuarioAutenticable + conRol(Rol nuevo) → UsuarioAutenticable | Copia para cambio efectivo previamente validado. Incrementa revisión de configuración. Rol nulo, igual o revisión desbordada impiden construir el candidato. |
| PerfilPermisosRol + constructor de valor (Rol rol, Set<PermisoFuncional> permisos, long revision); + conPermisos(Set<PermisoFuncional> permisos) → PerfilPermisosRol | Copias defensivas, rol presente y revisión no negativa. Construye perfil revisado solo para un conjunto distinto y autorizado por el servicio. Entrada inválida o desbordamiento impiden publicar. |
| PrincipalAutenticado + constructor de valor (String idUsuario, String loginCanonico, Rol rol) | Principal inmutable interno del resultado de admisión, creado a partir del directorio y usado por adaptadores y política. Valores nulos se rechazan. Nunca se construye a partir del actor de la petición. |
| InstantaneaPrivilegios P usuario(String idUsuario) → Optional<UsuarioAutenticable>; P porLogin(String loginCanonico) → Optional<UsuarioAutenticable>; P usuarios() → List<UsuarioAutenticable>; P perfil(Rol rol) → PerfilPermisosRol; P dniPaciente(String idUsuario) → Optional<String>; P claveProfesional(String idUsuario) → Optional<String> | Lectura coherente de mapas ya validados y copiados. Optional vacío para objetivo o vínculo ausente. Rol obligatorio, los cuatro perfiles están presentes. Los resolutores propios del CU comprueban además autoridad de ámbito. |
| InstantaneaSeguridad P privilegios() → InstantaneaPrivilegios; P sesiones() → Map<String,Sesion>; P constructor (InstantaneaPrivilegios privilegios, Map<String,Sesion> sesiones) | Copias o vistas inmutables de privilegios y sesiones por huella. Entradas inválidas impiden construir. Clase y accesores de sesión de paquete servidor, sin DTO que exponga el índice. |
| EstadoSeguridadEnMemoria P consultar(Function<InstantaneaSeguridad,T> lectura) → T; P operarSesiones(Function<InstantaneaSeguridad,PlanSesiones<T>> plan) → T; P cambiarPrivilegios(Function<InstantaneaSeguridad,PlanCambio<T>> plan) → T; – publicar(InstantaneaSeguridad candidata) → void | Monitor privado, operaciones de paquete en el núcleo de servicio y colaboradores de confianza. consultar carece de publicación. PlanSesiones contiene registro y resultado, conserva por construcción el objeto de privilegios. PlanCambio contiene instantánea compuesta y resultado o un resultado sin publicación. El callback es interno y de memoria. El estado invoca preparar, y solo si termina, publicar bajo el mismo monitor. Propaga errores de dominio y traduce fallos técnicos preconfirmación en la frontera del servicio. No se entrega monitor, setter, callback ni instantánea al consumidor público. |
| RepositorioPrivilegiosEnMemoria P prepararRol(InstantaneaPrivilegios origen, UsuarioAutenticable usuario) → InstantaneaPrivilegios; P prepararPerfil(InstantaneaPrivilegios origen, PerfilPermisosRol perfil) → InstantaneaPrivilegios | Construye índices y copia el estado. Exige usuario o perfil del directorio vigente y revisión sucesora. Propaga fallo previo a publicación. Colaborador en memoria del núcleo, no posee un estado publicable. Queda en es.uclm.esi.iso2.servicio con responsabilidad de persistencia y acceso de paquete. |
| PoliticaAutorizacion P comprobar(InstantaneaSeguridad estado, String huella, Rol rol, Set<PermisoFuncional> permisos, long ahoraNanos) → DecisionAdmision; P esElegible(Rol rol, PermisoFuncional permiso) → boolean; P estaAplicado(PermisoFuncional permiso) → boolean | Comprobación pura y coherente de vigencia, principal, rol y permisos. ServicioSesiones aporta los plazos, la huella y tiempo. DecisionAdmision contiene principal o un motivo interno, que se agrega como SESION_INVALIDA al comunicar si la sesión es ausente, expirada o revocada. El conjunto requerido contiene las dependencias de operación. La cobertura se fija por ensamblaje validado. |
| ServicioSesiones + abrirSesion(String dni, String contrasena) → Optional<SesionAutenticadaDto>; + cerrarSesion(String referencia) → void; + admitirPaciente(String referencia) → Optional<IdentidadPaciente.Principal>; + admitirAdministrativo(String referencia) → boolean; + admitirMedico(String referencia) → Optional<String> | Firmas existentes. SSO externo fuera del monitor. Modo compartido consulta el directorio bajo monitor, prepara respuesta e inserta en una operación de sesiones. Admisión histórica conserva tipo, cierre es idempotente. |
| ServicioSesiones P admitir(String referencia, Rol rol, Set<PermisoFuncional> permisos) → DecisionAdmision; P evaluar(InstantaneaSeguridad estado, String huella, Rol rol, Set<PermisoFuncional> permisos, long ahoraNanos) → DecisionAdmision; P sinSesionesDeUsuario(InstantaneaSeguridad origen, String idUsuario) → Map<String,Sesion>; P sinSesionesDeRol(InstantaneaSeguridad origen, Rol rol) → Map<String,Sesion> | admitir usa operarSesiones, renueva solo credenciales admitidas y nunca cambia privilegios. evaluar delega la decisión pura en PoliticaAutorizacion. ServicioRolesPermisos usa evaluar dentro del plan para impedir admisión separada. Los filtrados generan copias y no publican. Caducidad y roles históricos se preservan. |
| ServicioRolesPermisos + consultarUsuarios(String referencia), consultarRoles(String referencia), consultarCatalogoPermisos(String referencia), consultarPermisosRol(String referencia, Rol rol) → mismos tipos de §7 | Evalúa y lee bajo un único acceso coordinado. Si renueva actividad, utiliza operarSesiones con la consulta y el resultado ya preparados. Aplica la precedencia de §8. |
| ServicioRolesPermisos + cambiarRolUsuario(String referencia, String id, Rol rol, long revision), concederPermiso(String referencia, Rol rol, PermisoFuncional permiso, long revision), retirarPermiso(String referencia, Rol rol, PermisoFuncional permiso, long revision) → resultados de §7 | Único servicio que invoca cambiarPrivilegios. Revalida dentro del plan, crea candidato, verifica la invariante, filtra sesiones y prepara el resultado público antes de confirmar. Rechazo o fallo previo carecen de efectos de privilegios. |
| GestionRolesPermisosAdaptador + constructor (ServicioRolesPermisos servicio, String referencia); + siete firmas exactas de §7 | Vinculación interna por composición y delegación con la referencia. Solo mapea errores seguros y devuelve el resultado ya preparado. No transforma la respuesta tras publicar mediante trabajo que pueda convertir un éxito en FALLO_PERSISTENCIA. |
| ComposicionSeguridad + estático enMemoria(ProveedorSSO proveedor, SemillaSeguridad semilla, GestionCitasPaciente servicioCitas) → ComposicionSeguridad; + sesiones() → GestionSesiones; + rolesPermisos(String referencia) → GestionRolesPermisos; + citasPaciente(String referencia) → CitasPaciente | Entrada pública de ensamblaje, no API cliente de edición. Inicializa todos los componentes ligados a un mismo núcleo. Semilla y dependencias inválidas impiden arrancar. La fábrica de piloto queda disponible en el ensamblaje aprobado y monta las cuatro operaciones con la capacidad canónica. El argumento servicioCitas es el servicio de dominio del flujo de citación compartido, sin fábrica de adaptadores ni registro de sesiones. La composición construye la capacidad interna de admisión por operación y la entrega al adaptador protegido. |

El ensamblador de configuración utiliza una fachada de creación del núcleo que devuelve capacidades vinculadas. El estado, los planes y las operaciones de paquete permanecen en servidor y el registro protegido no se construye con los constructores históricos. ServicioSesiones depende de PoliticaAutorizacion para la evaluación pura. La política no llama a ServicioSesiones ni publica estado. Puede recibir plazos inmutables al componer. Esta dirección evita un ciclo entre ambos. El estado mantiene privado publicar e impide las escrituras separadas aun si se renueva actividad o se cierra una referencia.

### H06 · Aplicación de los 26 permisos

P = PACIENTE, M = MEDICO, T = ADMINISTRATIVO, A = ADMINISTRADOR. La asignación inicial es la semilla propuesta. **En el código actual no hay comprobación de ninguno de estos 26 identificadores de CU18.** Las comprobaciones de rol, sesión o titularidad existentes siguen siendo relevantes, pero no acreditan el permiso configurable. «Piloto» y «CU18» son objetivos pendientes de implementar y verificar. El DTO PermisoDto expresa aplicado para el ensamblaje declarado. Esta señal se deriva exclusivamente de los enlaces de admisión que ejecutan las rutas, según la precisión D.

| Permiso definido | Elegible | Inicial | Editabilidad propuesta | Operaciones | Aplicación actual y objetivo | Integración responsable |
|---|---|---|---|---|---|---|
| CU01_CONSULTAR_CITAS | P | Sí, P | Tras acreditación | consultarCitas y condición de las tres mutaciones | No. Objetivo 4/4 | Piloto CU01 con implementación y pruebas pendientes |
| CU01_GESTIONAR_CITAS | P | Sí, P | Tras acreditación | confirmarCita, solicitarCambioCita, cancelarCita | No. Objetivo 3/3 | Piloto CU01 con implementación y pruebas pendientes |
| CU02_GESTIONAR_NOTIFICACIONES | P | Sí, P | Bloqueada | consultarNotificaciones, consultarNotificacionesNoLeidas, marcarComoLeida | No. Política por migrar | Tarea transversal y #106 |
| CU03_CONSULTAR_HISTORIAL | P | Sí, P | Bloqueada | consultarHistorialPruebas, consultarHistorialPorModalidad, consultarDetallePrueba | No. Política por migrar | Tarea transversal y #106 |
| CU04_GESTIONAR_INCIDENCIAS_ENCUESTAS | P | Sí, P | Bloqueada | registrarIncidencia, consultarIncidencias, registrarEncuesta, consultarEncuestas | No. Política por migrar | Tarea transversal y #106 |
| CU05_CONSULTAR_SEGUIMIENTOS | P | Sí, P | Bloqueada | consultarSeguimientos, consultarOcurrencias | No. Política por migrar | Tarea transversal y #106 |
| CU06_SOLICITAR_PRUEBAS | M | Sí, M | Bloqueada | solicitarPruebaDiagnostica | No. Política por migrar | Tarea transversal y #106 |
| CU07_PRESCRIBIR_SEGUIMIENTO | M | Sí, M | Bloqueada | prescribirSeguimientoPeriodico | No. Política por migrar | Tarea transversal y #106 |
| CU08_CONSULTAR_SOLICITUDES_AGENDAS | M | Sí, M | Bloqueada | consultarSolicitudes, consultarAgendaDisponible | No. Política por migrar | Tarea transversal y #106 |
| CU09_CONSULTAR_INFORMES_IMAGENES | M | Sí, M | Bloqueada | consultarPruebas, consultarInforme, listarImagenes, obtenerImagen | No. Política por migrar | Tarea transversal y #106 |
| CU09_CREAR_INFORMES_IMAGENES | M | Sí, M | Bloqueada | crearInforme, incorporarImagen | No. Política por migrar | Tarea transversal y #106 |
| CU10_REGISTRAR_REALIZACION | M | Sí, M | Bloqueada | consultarCitas, registrarRealizacion | No. Política por migrar | Tarea transversal y #106 |
| CU12_CONSULTAR_PACIENTES | T | Sí, T | Bloqueada | consultarPaciente | No. Política por migrar | Tarea transversal y #106 |
| CU12_GESTIONAR_PACIENTES | T | Sí, T | Bloqueada | darAltaPaciente, modificarPaciente, darBajaPaciente | No. Política por migrar | Tarea transversal y #106 |
| CU13_CONSULTAR_CITACION | T | Sí, T | Bloqueada | consultarSolicitudesPendientes, consultarCitasPorPaciente, consultarHuecosDisponibles | No. Política por migrar | Tarea transversal y #106 |
| CU13_GESTIONAR_CITACION | T | Sí, T | Bloqueada | asignarCita, reprogramarCita, cancelarCita | No. Política por migrar | Tarea transversal y #106 |
| CU14_CONSULTAR_AGENDAS | T | Sí, T | Bloqueada | consultarAgendaDiaria | No. Política por migrar | Tarea transversal y #106 |
| CU14_GESTIONAR_AGENDAS | T | Sí, T | Bloqueada | habilitarHuecoAgenda, bloquearHuecoAgenda, desbloquearHuecoAgenda | No. Política por migrar | Tarea transversal y #106 |
| CU15_CONSULTAR_LISTA_ESPERA | T | Sí, T | Bloqueada | consultarListaEspera, consultarHuecosDisponibles | No. Política por migrar | Tarea transversal y #106 |
| CU15_GESTIONAR_LISTA_ESPERA | T | Sí, T | Bloqueada | cambiarPrioridad, asignarHueco | No. Política por migrar | Tarea transversal y #106 |
| CU17_CONSULTAR_PARAMETROS | A | Sí, A | Fijo | obtenerParametro, obtenerTodosLosParametros | No. Política por migrar | Tarea transversal y #106 |
| CU17_GESTIONAR_PARAMETROS | A | Sí, A | Fijo | establecerParametro, eliminarParametro | No. Política por migrar | Tarea transversal y #106 |
| CU18_CONSULTAR | A | Sí, A | Fijo | consultarUsuarios, consultarRoles, consultarCatalogoPermisos, consultarPermisosRol | No. Objetivo CU18 | #149 |
| CU18_GESTIONAR | A | Sí, A | Fijo | cambiarRolUsuario, concederPermiso, retirarPermiso | No. Objetivo CU18 | #149 |
| CU20_CONSULTAR_INTEGRACIONES | A | Sí, A | Fijo | consultarIntegraciones | No. Política por migrar | Tarea transversal y #106 |
| CU20_GESTIONAR_INTEGRACIONES | A | Sí, A | Fijo | registrarIntegracion, activarYVerificar, deshabilitarIntegracion | No. Política por migrar | Tarea transversal y #106 |

A permitiría configurar todo e informar la cobertura parcial. El valor se podría interpretar erróneamente como política aplicada. C completaría todos los permisos editables antes de liberar y ampliaría el alcance de integración y regresión. Se recomienda **B**. Conceder y retirar exigen que el perfil sea editable, que el permiso sea elegible y que la aplicación de todas sus rutas conste acreditada para el ensamblaje. Las operaciones sobre permisos no aplicados devuelven CAMBIO_NO_PERMITIDO antes de etiquetar un supuesto SIN_CAMBIO. El perfil fijo conserva sus asignaciones iniciales. La activación de rutas futuras pasa por composición y verificación coordinada, sin añadir candidatos de CU futuros al enumerado. Esta política requiere que v0.6.0 acredite al menos una integración editable real y todas las operaciones declaradas para ese permiso.

### H07 · Semilla, evidencia y alcanzabilidad

ProveedorSSOMock tiene constructor sin argumentos, mapa interno y autenticar(dni, contrasena) con una cuenta por cada Rol. El mapa y las credenciales pertenecen al doble. No ofrece listado, alta, introspección de usuarios ni confirmación de alias. DemoCitasPacienteCu01, DatosCu07, DemoInformesImagenesCu09 y DemoIncidenciasEncuestasCu04 emplean montajes con proveedores inyectados. El montaje de demostración de CU18 enumera explícitamente los logins de su proveedor conocido, fija UUID estables que se reutilizan en cada arranque, dota de etiquetas mínimas, provisiona los vínculos canónicos con los repositorios del contexto y asigna los roles y permisos iniciales de la tabla. El método de inicio de sesión usa login exacto acordado. La prueba de autenticabilidad del proveedor simulado es externa al directorio y usa credenciales del fixture para una apertura real. El directorio conserva la evidencia de provisión del vínculo SSO, no las contraseñas ni una afirmación de disponibilidad del SSO real. Semilla y proveedor de un montaje se revisan juntos.

| Montaje | Hecho y oráculo |
|---|---|
| Un administrador operativo | Usar la cuenta ADMINISTRADOR del ProveedorSSOMock, habilitada, con asignación local fija y evidencia de apertura real. Debe consultar y administrar a otros. Intentar su propia degradación se deniega por autoprotección. |
| Dos administradores operativos | Usar un proveedor simulado de integración que autentique ambas cuentas. Crear ambas sesiones. Puede degradarse a uno si permanece el otro, y su referencia queda revocada. Para probar destino clínico, provisionar el vínculo objetivo o elegir ADMINISTRATIVO con elegibilidad. |
| Administrador deshabilitado y otro operativo | El deshabilitado no cuenta, no puede iniciar sesión ni ser objetivo de cambio. La semilla es válida gracias al operativo. |
| Cuenta no acreditada y otro operativo | La no acreditada no cuenta como administrador operativo y no puede promocionarse a ese perfil. Si está etiquetada como ADMINISTRADOR en la semilla, rechazar la asignación inicial incoherente. Un registro provisionado para completar y marcado deshabilitado puede quedar en un rol permitido no administrativo. |
| Sin administrador operativo | Rechazo de arranque, incluso si hay un ADMINISTRADOR nominal deshabilitado. |
| Duplicados | Rechazar ID, login canónico o vínculo clínico/profesional ambiguo al sembrar antes de construir el contexto. |
| Dos administradores se degradan mutuamente | Ensamblaje de dos cuentas y dos referencias, ambas operaciones autorizadas al iniciar. Tras la primera publicación, la segunda revalida y recibe ACCESO_DENEGADO. Comprobar que queda exactamente un operativo y que no hay un estado intermedio visible sin administrador. |

Con actor administrador operativo, edición propia prohibida, perfil ADMINISTRADOR fijo y sin operación de baja de cuentas, quitar al único administrador **no es alcanzable por un contrato público válido**. La regla de candidato conserva valor de defensa de invariantes y para futuras extensiones. Debe probarse mediante semillas inválidas, pruebas de dominio de la invariante y concurrencia alcanzable, sin añadir métodos de producción para forzar una rama. La disponibilidad futura de SSO corporativo y la revocación de cuentas fuera de la aplicación quedan fuera de la garantía.

### Comprobación de carreras y fallos

| Carrera | Punto decisivo y oráculo |
|---|---|
| SSO frente a cambio de rol | Credenciales fuera del monitor, lectura local y registro en una operación. Emisión anterior puede ser invalidada antes de llegar al cliente. Emisión posterior refleja el rol nuevo. |
| SSO frente a retirada de permiso | Si el registro precede a la confirmación y su rol resulta afectado, queda eliminado. Si se registra después, la admisión ve el perfil nuevo. |
| Admisión frente a revocación | La evaluación y renovación pertenecen a la misma operación como lectura y posible escritura de sesiones. Una admisión previa puede completar o restaurar CU01. Una posterior ve referencias revocadas o permisos actuales. |
| Dos cambios sobre el mismo usuario o perfil | La segunda operación ve la revisión vigente y produce SIN_CAMBIO si el objetivo permitido ya se satisfizo, o CONFLICTO si aún requeriría escribir con revisión obsoleta. |
| Dos administradores se modifican | La comprobación decisiva del segundo usa su referencia tras la publicación del primero. El segundo no conserva una capacidad de mutación desde su admisión anterior a la sección crítica. |
| Cambio de rol frente a perfil | Orden total bajo el monitor. La copia de sesiones se filtra desde la instantánea vigente de cada operación, de modo que no reaparecen referencias eliminadas. |

La asignación privada de la instantánea compuesta es el punto de linealización de un cambio de privilegios. Para SIN_CAMBIO también se publica la actividad del actor dentro del monitor, conservando los mismos privilegios y revisiones. CAMBIO_APLICADO publica privilegios, revocaciones y actividad coordinadamente. CU18 prepara mapas, DTO, copias defensivas, resultado y datos mínimos para una futura coordinación antes de confirmar. Un fallo antes preserva el estado íntegro; un fallo de entrega posterior deja confirmación y revocación en vigor. Un fallo futuro de auditoría se coordina en #26 fuera del monitor. No hay promesa de recuperación de respuesta ni de entrega transaccional a CU19.

En ServicioInformesImagenes.incorporarImagen, el primer bloque coordinar(imagenes) comprueba permiso clínico y registro previo, y retorna antes de leer el origen. Si la imagen ya existe, se devuelve desde esa ruta sin publicación nueva. Si hay E/S, la lectura y validación se hacen fuera de coordinar, luego readmitir.get() se ejecuta antes del segundo coordinar, y este vuelve a comprobar permiso clínico antes de publicar. coordinar toma solicitudes → pruebas → almacén. La readmisión ocurre fuera de esos tres monitores, aunque el semáforo de incorporaciones sigue ocupado. Se preserva ese orden. Un cambio posterior a esa readmisión tiene la semántica de operación ya admitida hasta acordar otra. No se adquieren bloqueos de dominio ni se invoca I/O externa bajo el monitor de seguridad.

### Oráculos adicionales y diferencias

- CU01: cruzar las cuatro combinaciones de permisos con las cuatro operaciones. Usar un identificador propio conocido, uno ajeno, uno inexistente y una referencia anterior a cada retirada. Confirmar que retirar consulta bloquea todas las operaciones y retirar gestión conserva solo lectura. Verificar la fase de refresco por separado.
- Roles: cubrir las doce transiciones fuera de la diagonal con prerrequisitos acreditados e incumplidos, y usuarios habilitados, deshabilitados y actor igual al objetivo. Comprobar que el vínculo esperado sigue perteneciendo a la misma identidad y que ninguna mutación edita recursos clínicos.
- Acreditar el modo protegido con una referencia histórica, una nueva y una revocada, una devolución SSO con rol antiguo y un proveedor SSO de dos cuentas administrativas. Inyectar fallos antes de preparar la respuesta, antes de publicar y después de publicar al comunicarla.
- Respecto a la versión anterior, la intervención piloto pasa de una lectura a las cuatro operaciones CU01, se distingue sesión inválida de falta de permiso, se explicitan transiciones y evidencia de semilla, se añade aplicado a PermisoDto y se bloquea temporalmente la edición de permisos pendientes. La API CU18 conserva sus siete firmas. Se precisan los contratos del núcleo sin cambiar la publicación compuesta. La responsable aprobó CU01 en la revisión del 09/12; CU19, #106 y la ratificación de D-0014 continúan pendientes.

## Precisiones técnicas definitivas para el commit de diseño

### A. Paquetes y visibilidad

El núcleo queda en `es.uclm.esi.iso2.servicio`: `UsuarioAutenticable`, `PerfilPermisosRol`, `PrincipalAutenticado`, `InstantaneaPrivilegios`, `InstantaneaSeguridad`, `Sesion`, `PlanSesiones`, `PlanCambio`, `EstadoSeguridadEnMemoria`, `RepositorioPrivilegiosEnMemoria`, `PoliticaAutorizacion`, `ServicioRolesPermisos`, `GestionRolesPermisosAdaptador` y `ComposicionSeguridad`, junto a `ServicioSesiones` y `AutenticacionSSOService`. Es una colocación física de colaboradores internos. Se conservan las responsabilidades de dominio, persistencia, adaptación y ensamblaje descritas en §11.

Los tipos nuevos del núcleo son de paquete salvo `ComposicionSeguridad`, que es una fachada pública de ensamblaje. Las firmas de servicio sobre tipos internos son de paquete. Los contratos y DTO públicos residen en `es.uclm.esi.iso2.contratos`. Se conservan las firmas públicas de `ServicioSesiones` y los paquetes existentes `integracion` para identidades y SSO, `controlador` para `CitasPacienteAdaptador` y `configuracion` para `ComposicionCitasAdministrativas`. La composición protegida emite las fachadas vinculadas de CU18 y del piloto. La capacidad interna `AdmisionCitasPaciente` y la selección cerrada de operaciones quedan en `servicio`, en la construcción del piloto. El adaptador de dominio de citas conserva sus reglas y puede quedar detrás de la fachada protegida como delegado interno. El ensamblaje protegido entrega únicamente la fachada, construida con la misma autoridad que abre las sesiones. `configuracion` utiliza la fachada pública de ensamblaje y carece de acceso al monitor, a los planes y a la publicación. El selector histórico no forma parte del flujo protegido.

Únicamente `EstadoSeguridadEnMemoria` invoca su método privado `publicar`. El repositorio solo prepara candidatos. Las operaciones de paquete de estado y planes son para colaboradores del núcleo, sin referencias a estado mutable en las fachadas. La política evalúa instantáneas y no depende del servicio de sesiones. El módulo de contratos desconoce todas las implementaciones.

### B. Inmutabilidad y renovación

`InstantaneaSeguridad` e `InstantaneaPrivilegios` son valores finales de publicación. Usan copias defensivas de mapas y conjuntos y valores transitivamente inmutables: claves y etiquetas String, identificadores, enumerados, contadores y marcas primitivas o Instant. `Sesion` es un valor inmutable con principal inmutable, creación, última actividad y marcas monotónicas. La instantánea contiene huellas en forma de String y no retiene bytes de generación, credenciales, relojes ni objetos mutables del proveedor. Los perfiles copian sus conjuntos y los índices de vínculos conservan identificadores canónicos, nunca entidades de dominio mutables.

Renovar actividad copia el índice de sesiones y sustituye la entrada por un nuevo valor Sesion. Conserva el principal y ambas marcas de creación. El plan de sesión construye la nueva instantánea con los mismos privilegios y publica bajo el monitor privado. No avanza revisiones de usuario o perfil. Apertura, cierre y eliminación por caducidad usan valores y publicaciones coordinadas. La mutación de privilegios prepara las nuevas asignaciones, sesiones filtradas y respuesta inmutable antes de la única confirmación. Los planes contienen solo instantáneas y resultados inmutables. Las funciones internas de preparación no escapan del monitor. Las operaciones admitidas conservan un principal inmutable para continuar con su semántica histórica.

### C. Cobertura de CU01

El piloto comprende cuatro operaciones. `CU01_CONSULTAR_CITAS` se exige en **4/4**: consultar, confirmar, solicitar cambio y cancelar. `CU01_GESTIONAR_CITAS` se exige en **3/3**: confirmar, solicitar cambio y cancelar. Las tres mutaciones verifican ambos permisos en una sola admisión.

### D. Aplicación derivada de la ruta

La fachada protegida despacha cada operación a través de su enlace obligatorio de admisión, construido en servidor. La asociación operación → permisos exigidos es cerrada e inmutable: la misma que consume el despacho para autorizar y de la que se deriva la cobertura de aplicación. La composición cruza las operaciones asociadas al permiso, enumeradas en el catálogo, con todos los enlaces protegidos que realmente lo exigen. Ante un enlace ausente, incompleto o alternativo que eluda el control, el permiso queda sin aplicar para ese ensamblaje. La ruta que se publique como protegida debe cumplir la cobertura completa. La declaración no admite booleanos de configuración ni registros aportados por consumidores. No forma parte de las asignaciones editables.

`PermisoDto.aplicado` es una proyección informativa de esa cobertura. Un DTO construido por un consumidor no puede cambiar la evaluación interna de `PoliticaAutorizacion`. Las escrituras de usuario o perfil no cambian enlaces de admisión. La edición permanece bloqueada para permisos sin aplicación y la aceptación requiere pruebas de integración que demuestren, para cada ruta declarada, denegación sin permiso, acceso autorizado sujeto a titularidad, y efecto de la retirada sobre sesiones antiguas y nuevas. La cobertura de esta composición no acredita rutas externas ni el ejecutable de #106.

## Correcciones localizadas de auditoría A-01 a A-07

| Hallazgo | Decisión aplicada | Regresión prevista |
|---|---|---|
| A-01 | El controlador recuerda la denegación de gestión únicamente para el objeto SesionUsuario autenticado, por identidad. Salir limpia filas, selección y contexto de la vista. Reentrar con la misma sesión mantiene la consulta y deshabilita las tres mutaciones. | Denegar gestión, salir y volver con la misma sesión. Repetir con otra sesión del mismo rol y verificar que no hereda la denegación. |
| A-02 | ComposicionSeguridad construye y cierra DespachoProtegido. CU18 y CU01 invocan enlaces ejecutables registrados al montar sus operaciones. Cada enlace captura la ruta que emplea su envoltorio de admisión. La política contrasta las rutas vinculadas y sus requisitos contra el conjunto esperado de operaciones por permiso. Este criterio esperado permanece separado del registro de enlaces. | Llamar directamente a las once operaciones públicas, comprobar 4/4 y 3/3 por caso de uso y verificar el bloqueo de los 22 permisos restantes. Cubrir una ruta esperada que falte en el registro. |
| A-03 | Se retiran los dos accesores sin consumidores de InstantaneaPrivilegios. Los atributos y las reglas de vínculo permanecen en UsuarioAutenticable y la preparación del directorio. | Verificar elegibilidad de ambos roles clínicos y resolución del paciente acreditado, preservando los resolutores históricos. |
| A-04 | La edición exige simultáneamente perfil editable, permiso elegible y aplicado y ausencia de restricciones adicionales. Ambos DTO conservan sus firmas. La decisión final corresponde a ServicioRolesPermisos. | Contrastar el catálogo con el bloqueo efectivo de perfiles fijos, permisos no elegibles, esenciales y no aplicados. |
| A-05 | Una mutación que concluye en CAMBIO_APLICADO o SIN_CAMBIO renueva al actor si su referencia sigue en el candidato. Rechazo de autorización, entrada inválida, rechazo de dominio, conflicto o fallo previo a publicación conservan la actividad anterior. | Probar las dos salidas exitosas justo antes del límite de inactividad. Verificar los rechazos cerca del límite y que una referencia filtrada jamás reaparece. |
| A-06 | Un trabajador terminado de una activación previa puede trasladar solo la denegación de gestión a la misma sesión autenticada. Se descartan sus datos y resultados visuales. Si la sesión cambió o el trabajador fue reemplazado, también se descarta esa denegación. | Bloquear y liberar el trabajador fuera del EDT con barreras. Cubrir reentrada antes y después de terminar, cierre, inicio de sesión nuevo y refresco fallido tras éxito. Ninguna repetición de la mutación. |
| A-07 | Sobrecarga de paquete ServicioSesiones(EstadoSeguridadEnMemoria, AutenticacionSSO, Clock, LongSupplier, SecureRandom, Duration, Duration). Requiere estado común. La fábrica de producción conserva las dependencias reales y los límites actuales. | Montaje de paquete con Clock de prueba, contador monotónico controlado y fuente aleatoria inyectada. Probar expiraciones absoluta y por inactividad, y aislamiento entre composiciones. |

En una mutación administrativa la revalidación decisiva, la preparación del resultado, el filtrado de sesiones y la renovación de actividad se coordinan bajo el mismo monitor. ServicioSesiones.renovarEnCambio(InstantaneaSeguridad, String) prepara la renovación sobre el candidato ya filtrado. SIN_CAMBIO publica solo actividad de sesión con los mismos privilegios y revisiones. Si una comprobación falla antes de confirmar, no se publica ningún plan. Esta semántica considera actividad las operaciones administrativas válidas y completadas, preservando las garantías de CU00 y de la propuesta D-0014, que sigue sin ratificar.

La colisión de una referencia se comprueba contra el registro activo. La no reutilización de referencias retiradas se apoya en los 256 bits aleatorios. El registro no conserva un histórico ilimitado de huellas retiradas. Para las carreras y fallos, el futuro montaje de Testing usará barreras o señales en dobles controlados, reloj monotónico inyectado y dobles que fallen antes de publicación. Para Swing se completarán los trabajadores fuera del EDT, y la ejecución del EDT se observará con sincronización de eventos. Las pruebas no dependerán de esperas temporales para provocar la expiración.

[Análisis BCE y secuencias de RF18 · reconstrucción retrospectiva pendiente de revisión y aprobación](CU18-analisis-servidor.puml) · [Diseño](CU18-diseno-servidor.puml) · [Pruebas](../pruebas/CU18-casos-prueba.md) · [Each-Use y Pairwise](../pruebas/CU18-matrices/Matrices-Each-Use-Pairwise.md)
