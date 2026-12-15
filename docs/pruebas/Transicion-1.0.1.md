# Catálogo y aceptación de la aplicación 1.0.1

Usar Java 21 y las [cuatro cuentas de demostración](../../README.md). Cada ruta parte del menú del rol indicado. Introducir fechas como AAAA-MM-DD tomando como referencia Europe/Madrid. Usar el paciente 12345678A, el médico MED-001 y los códigos RADIOGRAFIA, ECO o TAC. Reiniciar para repetir desde cero.

## Recorridos de aceptación

1. Abrir el JAR desde una carpeta sin fuentes. Comprobar CU00 y alternar cuentas mediante Cerrar sesión. Reducir y ampliar la ventana para comprobar que las opciones siguen accesibles.
2. Como médico ejecutar CU06 y CU08. Como administrativo consultar CU12, CU14 y CU15, asignar la solicitud nueva mediante CU13 para pasado mañana a las 11. Como paciente confirmar en CU01 y revisar CU02 y CU04.
3. En CU13 asignar la ECO inicial al hueco de ayer a las 12. Como médico realizarla en CU10, abrir CU09 y crear el informe de la radiografía inicial con IMAGEN1. Como paciente comprobar CU03. Comparar CU11, CU16 y CU21 con los datos anteriores.
4. Prescribir con CU07, prioridad ordinaria y fecha de hoy. Consultar CU05 como paciente. Comprobar CU17, CU19 y CU20 como administrador. Reiniciar antes de CU18 para disponer de una cita sin confirmar.
5. Cerrar la ventana con sesión abierta y comprobar la terminación de Java. Volver a abrir y verificar que se ha recuperado la semilla inicial.

## Matriz manual y evidencia automatizada

Todas las filas están conectadas. NavegacionTest comprueba el inicio, el cierre y el conjunto exacto de botones por rol en un solo panel Swing sin pantalla. La evidencia funcional procede de EntornoTest. F corresponde a `recorreFlujoClinicoEntreRoles`, R a `realizarActualizaHistorial`, I a `imagenInformeYAuditoria` y P a `revocaPermisoEnServidor`. La prueba también abre y abandona cada pantalla. El [informe de transición](../Informe-1.0.1.md) registra el recorrido automatizado sobre el JAR. La prueba automatizada cubre al menos una operación por CU. La secuencia manual completa de cada fila queda pendiente de revisión visual. Anotar fecha, resultado y evidencia al ejecutarla.

| CU | Rol | Opción | Datos y acción manual | Resultado esperado | JUnit | Visual |
|---|---|---|---|---|---|---|
| CU00 | Todos | Inicio de sesión | Probar una clave errónea y después las cuatro cuentas, cerrando sesión entre ellas | Se rechaza el error y cada menú muestra solo sus opciones | F | Pendiente |
| CU01 | Paciente | Mis citas | Abrir la cita TAC de pasado mañana y confirmar | La cita cambia de estado y conserva el DNI del titular | F | Pendiente |
| CU02 | Paciente | Notificaciones | Leer N-1 y marcarla como leída | Desaparece del filtro de pendientes y permanece en el listado completo | F | Pendiente |
| CU03 | Paciente | Historial de pruebas | Filtrar por radiografía, seleccionar la de ayer y abrir el detalle | Aparece la prueba registrada con el propio DNI | R | Pendiente |
| CU04 | Paciente | Incidencias y encuestas | Registrar «Demora de prueba» y una encuesta de 4 puntos | Ambas quedan consultables tras cambiar de sesión | F | Pendiente |
| CU05 | Paciente | Seguimientos | Después de CU07 consultar el plan y las ocurrencias | Se ve la periodicidad y el estado de cada ocurrencia | F | Pendiente |
| CU06 | Médico | Solicitar prueba diagnóstica | Introducir 12345678A, TAC, Control, Seguimiento y prioridad urgente | Se genera una solicitud identificable en CU08 y CU13 | F | Pendiente |
| CU07 | Médico | Prescribir seguimiento periódico | Prescribir ECO al paciente, inicio hoy, prioridad ordinaria, cada mes, tres pruebas, indicación Control y justificación Revisión | Se crea el plan y la primera solicitud, visible también en CU05 como seguimiento | F | Pendiente |
| CU08 | Médico | Consultar solicitudes y agendas | Consultar solicitudes propias y agenda de pasado mañana | Se ve la solicitud de CU06 y el hueco libre de las 11 si sigue disponible | F | Pendiente |
| CU09 | Médico | Informes e imágenes | Seleccionar la radiografía inicial, crear informe con hallazgos y conclusión, incorporar IMAGEN1 y pulsar Ver imagen | Se conserva el informe y se muestra el patrón DICOM de prueba | I | Pendiente |
| CU10 | Médico | Registrar realización de pruebas | Tras CU13 consultar ayer, seleccionar la cita de las 12 y registrar realización | La nueva prueba aparece en CU03 y CU09 | R | Pendiente |
| CU11 | Médico | Consultar estadísticas | Consultar sin filtros antes y después de CU06 | Los indicadores reflejan las solicitudes del médico autenticado | F | Pendiente |
| CU12 | Administrativo | Gestionar pacientes | Buscar 12345678A y cambiar el teléfono a 600000002 | La siguiente consulta conserva la modificación | F | Pendiente |
| CU13 | Administrativo | Gestionar citas | Buscar 12345678A, elegir ECO pendiente, buscar MED-001 ayer, seleccionar las 12 y asignar | Se genera la cita para CU10. Repetir con la solicitud de CU06 y pasado mañana a las 11 para CU01 | F, R | Pendiente |
| CU14 | Administrativo | Gestionar agendas | Consultar MED-001 pasado mañana y habilitar de 13:00 a 13:20 | El nuevo hueco queda disponible para CU08, CU13 y CU15 | F | Pendiente |
| CU15 | Administrativo | Listas de espera | Antes de CU13 seleccionar ECO pendiente y cambiar su prioridad | El cambio persiste al volver a consultar | F | Pendiente |
| CU16 | Administrativo | Generar informes operativos | Generar tras asignar una cita y realizar la prueba | El informe recoge el estado actualizado del flujo | F | Pendiente |
| CU17 | Administrador | Configurar parámetros | Guardar DEMO con valor 1, categoría General y descripción Ensayo | El parámetro queda consultable hasta cerrar el proceso | I | Pendiente |
| CU18 | Administrador | Gestionar roles y permisos | Consultar usuarios, retirar CU01_GESTIONAR_CITAS al paciente y volver a entrar como paciente | El servidor deniega la confirmación. Restaurar el permiso como administrador | P | Pendiente |
| CU19 | Administrador | Auditar actividades y accesos | Consultar eventos tras CU00, CU09 y CU18 | El registro incluye las operaciones auditadas y sus resultados | I | Pendiente |
| CU20 | Administrador | Gestionar integraciones | Registrar RIS1 con RIS_PACS, DICOM y https://ris.example.test, activar y verificar | La simulación responde sin conectarse a un hospital | I | Pendiente |
| CU21 | Administrador | Estadísticas globales | Generar después de CU10 | Las estadísticas consideran la actividad del conjunto compartido | I | Pendiente |

## Trazabilidad de composición

Los nombres MVC son los sufijos de Controlador y Vista, respectivamente. Cuando coinciden se muestran una vez. Los contratos son los de `es.uclm.esi.iso2.contratos`. Se indica el estado principal compartido, además del registro común de sesiones. CU00 autentica con ProveedorSSOMock. CU03 y CU06 resuelven al titular de la sesión activa. CU12, CU13, CU14, CU17 y CU20 validan el rol en SesionEscritorio. CU11 recibe la referencia al consultar. Los demás contratos se vinculan al abrir sesión mediante las funciones de Servicios.

| CU | Contrato | Servicio real | Estado y dependencias | MVC | Referencia histórica |
|---|---|---|---|---|---|
| CU00 | GestionSesiones | ServicioSesiones | Privilegios, sesiones y SSO | Autenticacion/InicioSesion | DemoAplicacionCliente |
| CU01 | CitasPaciente | GestionCitasPacienteService | Citas, agenda y solicitudes | CitasPaciente | DemoCitasPacienteCu01 |
| CU02 | NotificacionesPaciente | GestionNotificacionesPacienteService | AlmacenNotificacionesDoble | NotificacionesPaciente | DemoNotificacionesPacienteCu02 |
| CU03 | HistorialPruebasPaciente | GestionHistorialPruebasPacienteService | Realizaciones | HistorialPruebasPaciente | DemoHistorialPruebasCu03 |
| CU04 | IncidenciasEncuestasPaciente | ServicioIncidenciasEncuestasPaciente | Incidencias y encuestas | IncidenciasEncuestasPaciente | DemoIncidenciasEncuestasCu04 |
| CU05 | ConsultaSeguimientoPaciente | ServicioConsultaSeguimientoPaciente | Prescripciones, citas y realizaciones | ConsultaSeguimientoPaciente | DemoConsultaSeguimientoPacienteCu05 |
| CU06 | SolicitudPruebaDiagnostica | ServicioSolicitudesMedico | Solicitudes, catálogo y pacientes | SolicitudesMedico/SolicitudPruebaDiagnostica | DemoSolicitudPruebaDiagnosticaCu06 |
| CU07 | GestionSeguimientoPeriodico | ServicioSeguimientoPeriodico | Prescripciones, solicitudes y programador | SeguimientoPeriodico | DemostracionSeguimientoPeriodicoCu07 |
| CU08 | ConsultaSolicitudesAgendas | ServicioConsultaSolicitudesAgendas | Solicitudes y agenda | ConsultaSolicitudesAgendas | DemoConsultaSolicitudesAgendasCu08 |
| CU09 | GestionInformesImagenes | ServicioInformesImagenes | Solicitudes, realizaciones, informes, imágenes y PACS sintético | InformesImagenes | DemoInformesImagenesCu09 |
| CU10 | GestionRealizacionPruebas | ServicioRealizacionPruebas | Citas, solicitudes, catálogo y realizaciones | RealizacionPruebas | DemoRealizacionPruebasCu10 |
| CU11 | GestionEstadisticasMedico | ServicioEstadisticasMedico | Solicitudes, citas, realizaciones y prescripciones | EstadisticasMedico | DemoEstadisticasMedicoCu11 |
| CU12 | GestionPacientes | GestionPacientesAdministrativoImpl | Pacientes | GestionPacientes | DemoGestionPacientesCu12 |
| CU13 | GestionCitasAdministrativas | GestionCitasAdministrativoImpl | Pacientes, citas, solicitudes y agenda | GestionCitasAdministrativas | DemoGestionCitasCu13 |
| CU14 | GestionAgendas | GestionAgendasMedicosImpl | Agenda | GestionAgendas | DemoGestionAgendasCu14, DemoNavegacionAdministrativaCu14 |
| CU15 | GestionListasEspera | ServicioListasEspera | Solicitudes y citación | GestionListasEspera | DemoGestionListasEsperaCu15 |
| CU16 | GestionInformesOperativos | ServicioInformesOperativos | Citas, solicitudes, agenda y realizaciones | InformesOperativos | DemoInformesOperativosCu16 |
| CU17 | GestionParametrosSistema | GestionParametrosSistemaImpl | Parámetros | ConfiguracionParametros | DemoConfiguracionParametrosCu17 |
| CU18 | GestionRolesPermisos | ServicioRolesPermisos | Privilegios y sesiones | RolesPermisos | DemoGestionRolesPermisosCu18 |
| CU19 | GestionAuditoria | ServicioAuditoria | Eventos de auditoría | Auditoria | DemoAuditoriaCu19 |
| CU20 | GestionIntegraciones | ServicioIntegracionHospitalaria | IntegracionHospitalariaDoble | GestionIntegraciones | DemoGestionIntegracionesCu20 |
| CU21 | GestionEstadisticasGlobales | ServicioEstadisticasGlobales | Citas, solicitudes, agenda y realizaciones | EstadisticasGlobales | DemoEstadisticasGlobalesCu21 |

## Evidencias reproducibles

Desde la raíz ejecutar `mvn "-Djava.awt.headless=true" clean verify`. Revisar en cada módulo `target/surefire-reports`, `target/site/jacoco/index.html` y `target/cpd.xml` cuando proceda. Contratos carece de pruebas propias. SimuladoresTest verifica aislamiento y fallos del almacén. EntornoTest.cicloDeVida verifica el cierre del programador y el rechazo de una composición ausente. El arranque externo se comprueba por separado.

## Validación de la PR #202

La [PR #202 de Ana-NH](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/202) está abierta en borrador, de `hotfix/1.0.1-lanzador` a `main`. Su descripción y los dos commits citan la [issue #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106), creada por LuciaVilloldo y ya cerrada. No se identificó otra issue de Ana específica del lanzador. Mantener la referencia sin solicitar el cierre.

El nombre de la rama coincide. El HEAD local `2b8645a` precede a `origin/hotfix/1.0.1-lanzador` en dos commits, `35a9624` y `49b132a`. Se actualizaron las referencias remotas sin integrar cambios. Las mediciones y el JAR corresponden al árbol local sin esos dos commits. La PR sigue pendiente de sincronización, validación manual, capturas, nueva medición de CPD y CI sobre la versión combinada. La fusión requiere revisión y aprobación independientes.

| Módulo | Estado | Grupos | Tokens | Líneas no vacías (CU07) | Líneas físicas totales |
|---|---|---:|---:|---:|---:|
| contratos | Inicial | 0 | 0 / 3394 (0,00 %) | 0 / 1349 (0,00 %) | 0 / 1596 (0,00 %) |
| contratos | Final | 0 | 0 / 3394 (0,00 %) | 0 / 1349 (0,00 %) | 0 / 1596 (0,00 %) |
| cliente | Inicial | 22 | 3138 / 84834 (3,70 %) | 541 / 14717 (3,68 %) | 541 / 17279 (3,13 %) |
| cliente | Final | 19 | 2238 / 84533 (2,65 %) | 402 / 14697 (2,74 %) | 402 / 17253 (2,33 %) |
| servidor | Inicial | 1 | 260 / 48308 (0,54 %) | 74 / 8846 (0,84 %) | 74 / 10381 (0,71 %) |
| servidor | Final | 1 | 260 / 48308 (0,54 %) | 74 / 8846 (0,84 %) | 74 / 10381 (0,71 %) |
| aplicacion | Inicial | 0 | 0 / 5280 (0,00 %) | 0 / 309 (0,00 %) | 0 / 338 (0,00 %) |
| aplicacion | Final | 0 | 0 / 5280 (0,00 %) | 0 / 309 (0,00 %) | 0 / 338 (0,00 %) |
| global | Inicial | 23 | 3398 / 141816 (2,40 %) | 615 / 25221 (2,44 %) | 615 / 29594 (2,08 %) |
| global | Final | 20 | 2498 / 141515 (1,77 %) | 476 / 25201 (1,89 %) | 476 / 29568 (1,61 %) |

JAR local de 2.338.267 bytes con SHA-256 `fd501a1bebcc0407db6bc0383bbf74463861e9eb4864d9c6e323e5e54a7d6959`. Ver el [informe de transición](../Informe-1.0.1.md) para los denominadores y la cobertura.
