# CU18 · Diseño del cliente Swing

RF18 · Administrador · Construcción · Iteración 18, replanificada a la 6 · v0.6.0 · Revisión final de diseño, 9 de diciembre de 2026.

[Fuente de los diagramas y bocetos](CU18-diseno-cliente.puml)

## Requisitos y navegación

| Flujo | Comportamiento del cliente | Correspondencia con el servidor |
|---|---|---|
| F1. Consultar usuarios | Abrir CU18 desde el área del administrador. Mostrar etiqueta pública, rol y estado habilitado o deshabilitado. Selección única y actualización manual. | F1 también cubre las lecturas de roles, catálogo y perfil, utilizadas en ambas pestañas. |
| F2. Cambiar rol | Seleccionar cuenta y rol de destino, confirmar mostrando etiqueta, ambos roles e ID opaco cuando la etiqueta esté repetida, e informar del resultado. | F2 modifica por ID opaco y revisión del usuario. La respuesta trae el usuario actualizado. |
| F3. Gestionar permisos | Elegir un rol. Mostrar catálogo completo, asignación, aplicación, compatibilidad y esencialidad. Confirmar concesión o retirada. | F3 modifica por rol, permiso y revisión del perfil. Las consultas previas pertenecen al F1 del servidor. |

El alcance comprende cuentas y roles existentes. Altas, bajas, registro, roles personalizados y facultades clínicas quedan fuera del diseño.

La tarjeta «Gestionar roles y permisos» contiene dos pestañas. Se conservan el navegador, el aspecto Swing y el retorno al área de administración. La composición visual sigue la cabecera, tabla desplazable, zona de acciones y mensajes de CU12 y los controles administrativos de CU17. Una tabla de solo lectura y dos acciones explícitas permiten revisar el efecto antes de confirmar. Los rótulos de filas y controles son comprensibles sin conocer nombres Java. El color es complementario al texto. El foco vuelve al control de origen tras confirmar o cancelar, cuando sigue disponible.

- **Usuarios y roles (W1)**. Tabla, selector de destino, «Cambiar rol», «Actualizar» y «Volver». Al entrar se cargan usuarios y roles en segundo plano. Los fallos de lectura se muestran por recurso. Una lista vacía se presenta como tal y desactiva la edición.
- **Permisos por rol (W2)**. Selector de rol, tabla desplazable de catálogo, «Conceder permiso», «Retirar permiso», «Actualizar» y «Volver». Cada fila muestra concedido o sin conceder, aplicado o pendiente, compatible o incompatible y esencial o no esencial. Tras cambiar de rol se limpia el perfil visible y se indica la carga. Si falta catálogo o perfil, la edición queda bloqueada y se indica qué lectura falta.
- Los permisos se rotulan por capacidad, por ejemplo «Consultar citas» o «Gestionar roles y permisos», con el contexto del caso de uso cuando sea necesario. Los roles se muestran como Paciente, Médico, Administrativo y Administrador. La revisión y la referencia de sesión quedan internas. La selección, el refresco y la mutación identifican siempre la cuenta por su idUsuario opaco, estable y único. Para etiquetas públicas repetidas, mostrar el ID opaco completo en una columna «Identificador de cuenta» solo en las filas afectadas y repetirlo en el diálogo de confirmación. Permitir leerlo completo aunque la tabla lo recorte. Para etiquetas únicas se muestra solo la etiqueta. Si la fila y el diálogo no identifican inequívocamente la misma cuenta, bloquear exclusivamente el cambio de rol de ese objetivo. La consulta y el resto de acciones siguen disponibles. No se muestran login SSO, DNI, credenciales ni datos clínicos. El cliente carece de datos para identificar al propio actor dentro de la tabla. Tampoco puede deducir requisitos del rol destino.

## MVC y contrato

Paquete base `es.uclm.esi.iso2.cliente`.

| Clase propuesta | Responsabilidad |
|---|---|
| `vista.VistaRolesPermisos` | JPanel con JTabbedPane, dos JTable y selectores. Emite acciones y presenta confirmaciones, datos y mensajes. Conserva la selección visible por identidad y convierte índices de tabla ordenada al modelo. |
| `modelo.EstadoRolesPermisos` | Estado de presentación confinado al EDT. Conserva DTO, revisiones recibidas, selección por ID/rol/permiso, vigencia de lecturas y estado de carga, error y edición. |
| `controlador.ControladorRolesPermisos` | Integra el ciclo de vida, valida precondiciones de interacción, orquesta SwingWorker, aplica resultados y solicita reconciliación por consulta. |

Usa exclusivamente el contrato funcional `GestionRolesPermisos`. El vínculo de autenticación reutiliza `GestionSesiones`.

| Operación | Entrada | Salida |
|---|---|---|
| consultarUsuarios | — | List<UsuarioAutenticableDto> |
| consultarRoles | — | List<Rol> |
| consultarCatalogoPermisos | — | List<PermisoDto> |
| consultarPermisosRol | Rol | PermisosRolDto |
| cambiarRolUsuario | String idUsuario, Rol rol, long revisionEsperada | ResultadoRolUsuarioDto |
| concederPermiso | Rol, PermisoFuncional, long revisionEsperada | ResultadoPermisosRolDto |
| retirarPermiso | Rol, PermisoFuncional, long revisionEsperada | ResultadoPermisosRolDto |

`UsuarioAutenticableDto` aporta idUsuario, etiqueta, rol, habilitado y revision. `PermisoDto` aporta permiso, rolesElegibles, esencial y aplicado. `PermisosRolDto` aporta rol, permisos, editable y revision. Los resultados incluyen `EstadoModificacion` y el DTO correspondiente. Todas las operaciones pueden producir `ErrorRolesPermisos`, cuyo `codigo()` devuelve `CodigoErrorRolesPermisos`. El modelo reutiliza estos tipos.

## Controles y confirmación

- «Cambiar rol» requiere sesión administradora vinculada, usuario habilitado e identificable, fila y roles vigentes, destino distinto del actual y ausencia de operaciones incompatibles. El servidor comprueba identidad del actor, requisitos del destino y administrador operativo.
- «Conceder permiso» requiere catálogo y perfil vigentes para el rol seleccionado, perfil editable, permiso aplicado, rol elegible y permiso ausente. «Retirar permiso» exige las mismas condiciones, permiso presente y que el retiro de un esencial quede bloqueado. La regla de perfil fijo se refleja mediante `editable()`. El servidor decide definitivamente.
- El catálogo contiene 26 permisos. Están aplicados `CU18_CONSULTAR`, `CU18_GESTIONAR`, `CU01_CONSULTAR_CITAS` y `CU01_GESTIONAR_CITAS`. Los otros 22 quedan visibles como pendientes. El perfil Administrador es fijo y sus dos permisos CU18 son esenciales e indelegables. En esta versión los dos permisos CU01 del perfil Paciente son los candidatos a edición según la respuesta del contrato.
- Cancelar la confirmación conserva el estado. Confirmar captura el destino, valor original, valor deseado y revisión del DTO. Por el bucle de eventos de un diálogo modal se vuelven a comprobar sesión, activación, selección y revisión al regresar del diálogo. Si cambió alguna, se solicita una nueva decisión. Durante la escritura se bloquean las acciones de edición y las recargas que compitan con ella. «Volver» sigue disponible.

## Resultados, errores y reconciliación

| Respuesta | Mensaje y comportamiento |
|---|---|
| CAMBIO_APLICADO | «Rol actualizado. Se han revocado las sesiones del usuario afectado» o «Permiso actualizado. Se han revocado las sesiones del rol afectado». Publicar el DTO recibido y su revisión, con el contexto vigente. |
| SIN_CAMBIO | «El valor ya estaba aplicado. No se han revocado sesiones». Publicar el DTO recibido, sin calcular una revisión. |
| ACCESO_DENEGADO | «No se puede acceder a la gestión de roles y permisos con la sesión actual». Invalidar la activación, limpiar ambas pestañas y desactivar edición. Ofrecer volver o cerrar sesión por el flujo común. |
| ENTRADA_INVALIDA | «La selección ya no es válida. Revisa los datos». Invalidar la selección afectada y ofrecer actualización. |
| USUARIO_NO_ENCONTRADO | «El usuario ya no está disponible». Limpiar selección y consultar la lista una vez. |
| CAMBIO_NO_PERMITIDO | «El servidor no permite este cambio». Conservar las lecturas cuya vigencia sigue acreditada. Mantener el rechazo asociado al objetivo y propuesta hasta cambiar la selección, destino o actualizar. |
| CONFLICTO | «Los datos han cambiado. Revisa la información actualizada antes de decidir». Bloquear edición del objetivo, consultar una vez usuarios o perfil, y pedir nueva selección y confirmación. |
| FALLO_PERSISTENCIA | «No se pudo guardar el cambio. Actualiza los datos antes de volver a intentarlo». Invalidar la vigencia del objetivo y mantener disponible consulta. La respuesta de dominio acredita un fallo previo a publicación. |
| Excepción sin respuesta concluyente | «No se ha podido confirmar el resultado. Se consultarán los datos actuales». Ante una escritura, reconciliar mediante lectura y mantener visible la incertidumbre aunque coincida el valor deseado. |

Si falla una actualización posterior tras recibir un resultado confirmado, conservar su mensaje y mostrar por separado «No se pudo actualizar la información». La edición se reanuda con datos vigentes. En reconciliación se comparan estado y revisión observados con los capturados, sin atribuirse cambios ajenos ni reintentar escrituras. Un fallo de reconciliación deja disponible «Actualizar». El contrato reúne sesión expirada, revocada, inválida y autorización insuficiente bajo el mismo código. El cierre automático requiere una señal independiente del flujo común, si existe.

## Sesiones, EDT y operaciones asíncronas

Al autenticar en la vía protegida, `ControladorAutenticacion` conserva la referencia opaca y la usa para crear el contrato ligado. La vista recibe solo el contexto de la sesión existente y el controlador, su proveedor. La sesión visual se compara por identidad de instancia, pues `SesionUsuario` contiene solo el rol. Cambiar de usuario limpia contexto, mensajes, filas y selecciones; salir invalida la activación aunque siga la misma sesión.

Cada trabajo captura instancia de sesión, contrato ligado, activación, solicitud y objetivo. Las lecturas de perfil capturan además la generación de selección. `doInBackground` ejecuta contrato y `done` comprueba en EDT que sesión, activación y solicitud siguen vigentes antes de aplicar datos o errores. Una selección posterior invalida la petición anterior. Salida, cambio de sesión y denegación vigente descartan también mensajes tardíos. Un error tardío carece de efecto sobre el contexto actual.

Una sola escritura por instancia de sesión mantiene su registro hasta terminar, aunque se abandone la tarjeta. Una reentrada en esa sesión espera la finalización para recargar. El resultado previo puede liberar su propio registro y desencadenar una lectura nueva, sin publicarse en la activación nueva. El cierre de otra sesión o la finalización de un trabajo antiguo no libera bloqueos de la sesión actual. La finalización restaura controles a partir de las precondiciones actuales. Se puede cancelar una lectura por eficiencia, con descarte por contexto como garantía. Una escritura iniciada puede completarse en servidor aunque Swing deje de observarla. La coordinación usa eventos y tokens, sin esperas bloqueantes en EDT.

## Ensamblaje y archivos futuros

| Archivo existente | Cambio propuesto y motivo |
|---|---|
| `cliente/.../configuracion/AplicacionCliente.java` | Incorporar una fábrica protegida que reciba `GestionSesiones` y `Function<String, GestionRolesPermisos>`. Extender la inyección privada preservando las fábricas existentes. Instanciar MVC y registrar la tarjeta cuando exista vínculo protegido. |
| `cliente/.../controlador/ControladorAutenticacion.java` | En el punto de apertura protegida, vincular el contrato para la instancia administradora. Retirar vínculo al limpiar o cerrar sesión. Proporcionar el contrato ligado mediante el patrón de los CU existentes. |
| `cliente/.../navegacion/NavegadorAplicacion.java` | Añadir registro de tarjeta, acción exclusiva de `accionesAdministrador`, callbacks de entrada/salida y retorno al área. Aplicar guarda de presentación con rol y vínculo disponibles. |

Las tres clases MVC son archivos nuevos en `cliente/src/main/java/es/uclm/esi/iso2/cliente/`. Los futuros tests Swing van en el árbol espejo de `cliente/src/test/java`, y el montaje con componentes reales en `servidor/src/test/java`. El módulo cliente conserva su frontera de producción con contratos.

El montaje de prueba crea una única `ComposicionSeguridad.enMemoria` con proveedor SSO y semilla controlados. Inyecta `composicion.sesiones()` y `composicion::rolesPermisos` en la futura fábrica del cliente. El login abre una referencia real que habilita el adaptador de la misma composición. Se comprueba lectura y mutación desde Swing, revocación en las sesiones afectadas y continuidad de sesiones ajenas. La integración ocurre en JVM de pruebas, donde servidor ya dispone del cliente como dependencia de prueba. El lanzador histórico podrá continuar ofreciendo sus CU existentes hasta disponer del ensamblaje protegido. La composición ejecutable final corresponde a #106.

## Diagramas

La fuente PlantUML reúne D1–D9 (clases, entrada y usuarios, cambio de rol, consulta de permisos, concesión, retirada, conflicto, acceso y ciclo asíncrono) y los bocetos W1–W2.

## Configuración de esta revisión

La PR #154 sigue abierta. La rama local feature/CU18-cliente se basa en el servidor publicado en 76864b3ec9d32913a4ce990f6467e03d9fdde3e4. Es una rama dependiente y deberá sincronizarse con develop después de integrar la PR #154.

La revisión humana considera aceptable el diseño con la precisión de identificación de cuentas descrita arriba. La implementación requiere el commit manual del diseño y la autorización posterior.

[Análisis BCE y secuencias de RF18 · reconstrucción retrospectiva pendiente de revisión y aprobación](CU18-analisis-cliente.puml) · [Pruebas](../pruebas/CU18-casos-prueba-cliente.md) · [Matrices](../pruebas/CU18-matrices-cliente/Indice-trazabilidad.md)
