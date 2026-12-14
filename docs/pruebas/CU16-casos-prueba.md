
# Diseño de pruebas — CU16

## Objetivo, requisitos y clases bajo prueba

Verificar CU16 — Generar informes sobre la ocupación de las agendas, tiempos de espera y cancelaciones (RF16).

Módulos afectados:
- contratos
- servidor

Actor principal: ADMINISTRATIVO.

Clases bajo prueba:
- ServicioInformesOperativos
- GestionInformesOperativosAdaptador
- RepositorioAgendasMedicos
- RepositorioCitas
- RepositorioSolicitudesEnMemoria
- ComposicionSeguridad
- PoliticaAutorizacion
- RutaProtegida

## Técnicas y datos de prueba

Se utilizarán datos ficticios concretos, aislados de los datos reales de la aplicación.

Técnicas:
- Clases de equivalencia: datos existentes, datos vacíos y datos incompletos.
- Each-use: comprobar cada tipo de informe y cada situación de autorización.
- Pairwise: combinar estados de agenda, prioridades y estados de solicitudes cuando corresponda.
- Casos alternativos: sesión caducada, rol incorrecto y permiso ausente.

Datos ficticios:
- Médico: MED-001.
- Tipo de prueba: RADIOGRAFÍA.
- Huecos: DISPONIBLE, OCUPADO y BLOQUEADO.
- Prioridades: NORMAL, PREFERENTE y URGENTE.
- Estados de solicitud: PENDIENTE_CITACION y estados existentes de la aplicación.
- Estados de cita: PROGRAMADA y CANCELADA.

No se inventarán fechas de asignación ni de cancelación que el sistema no almacene.

## Casos de prueba

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-01 | Administrativo con sesión vigente y permiso CU16_GENERAR_INFORMES | Acceso permitido | Each-use |
| CP-02 | Usuario sin permiso CU16_GENERAR_INFORMES | Acceso denegado sin consultar repositorios | Each-use |
| CP-03 | Usuario con rol distinto de ADMINISTRATIVO | Acceso denegado | Each-use |
| CP-04 | Sesión caducada o revocada | Acceso denegado | Each-use |
| CP-05 | Agenda con huecos disponibles, ocupados y bloqueados | Recuentos correctos por médico y estado | Clases de equivalencia |
| CP-06 | Agenda sin huecos registrados | Resultado vacío o recuentos a cero según el contrato | Clases de equivalencia |
| CP-07 | Solicitudes con distintas prioridades y fechas disponibles | Recuentos correctos por prioridad y disponibilidad de fechas | Each-use |
| CP-08 | Solicitud sin fecha de solicitud o sin cita vinculada | Se identifica correctamente la ausencia de datos | Clases de equivalencia |
| CP-09 | Solicitud con fecha de solicitud y una cita vinculada en estado `CANCELADA` que conserva su fecha programada, sin realización | La solicitud cuenta una vez en el total de su prioridad y aporta 1 a `conFechaSolicitud`, 1 a `conFechaProgramada` y 0 a `conFechaRealizacion` | Caso alternativo |
| CP-10 | Citas programadas y canceladas de distintos tipos de prueba | Recuento correcto de cancelaciones por tipo | Each-use |
| CP-11 | No existen citas canceladas | Resultado vacío o recuento cero | Clases de equivalencia |
| CP-12 | No existen agendas, solicitudes ni citas | Los tres informes devuelven resultados vacíos correctamente | Clases de equivalencia |
| CP-13 | Filtro de entrada null | Rechazo controlado conforme al contrato | Caso alternativo |
| CP-14 | Conversión del resultado del servicio a DTO | Los datos y recuentos se conservan correctamente | Each-use |
| CP-15 | Combinación de prioridades, estados de solicitudes y estados de huecos | Los recuentos no mezclan categorías | Pairwise |
| CP-16 | Modificación de datos compartidos durante operaciones coordinadas | La lectura del informe mantiene la coherencia prevista | Integración |

## Limitaciones y decisiones pendientes

- No se prueba una duración de espera hasta que se acuerden sus extremos temporales.
- No se prueban periodos ni filtros adicionales que todavía no estén definidos.
- No se reconstruyen fechas históricas de cancelación o asignación.
- No se calcula ocupación histórica.
- Se conserva la prueba de regresión de CU18, actualizando su expectativa de permisos cuando corresponda, sin eliminarla.
- La integración con los montajes existentes debe verificarse.

## Trazabilidad

Todos los casos se relacionan con RF16 y con las clases indicadas en el apartado de objetivo.

Los casos CP-01 a CP-04 verifican seguridad; CP-05 a CP-12 verifican los informes; CP-13 y CP-14 verifican contratos y adaptador; CP-15 y CP-16 verifican consistencia e integración.

Los nombres de los primeros métodos JUnit se conservan. La correspondencia de esta tabla se basa en lo que comprueba cada método.

| Caso | Clase y método JUnit | Evidencia comprobada |
|---|---|---|
| CP-01 | `GestionInformesOperativosCu16SeguridadTest.cp01AdmiteAdministrativoConPermiso` | La fachada responde y lee cada uno de los cuatro almacenes una vez. |
| CP-02 | `GestionInformesOperativosCu16SeguridadTest.cp02ReevaluaPermisoAlRetirarYConceder` | CU18 retira el permiso. Tanto la sesión anterior como una nueva sin permiso se deniegan sin lecturas. Una nueva sesión tras la concesión vuelve a consultar. |
| CP-03 | `GestionInformesOperativosCu16SeguridadTest.cp03DeniegaOtrosRoles` | Paciente, Médico y Administrador reciben un rechazo sin lecturas. |
| CP-04 | `GestionInformesOperativosCu16SeguridadTest.cp04DeniegaSesionCerradaAunqueLaFachadaYaExistiera`, `cp04DeniegaReferenciasInvalidas` | La sesión cerrada y las referencias nula, vacía y desconocida se rechazan sin leer. El montaje público de CU16 no inyecta el reloj de sesiones, por lo que este caso usa revocación explícita. |
| CP-05 | `ServicioInformesOperativosTest.cp02OcupacionPorMedico` | Agrupación por dos médicos y recuentos de huecos disponibles, ocupados y bloqueados. |
| CP-06 | `GestionInformesOperativosCu16IntegracionTest.cp06DevuelveAgendaVaciaAunqueExistanSolicitudes` | Una solicitud real aparece en el informe y la sección de agendas permanece vacía. |
| CP-07 | `ServicioInformesOperativosTest.cp03DisponibilidadPorEvento`, `cp04CruzaVinculosSinDuplicar` y `GestionInformesOperativosCu16IntegracionTest.cp07a10y14ProyectaLosDatosDelFlujoCompartido` | Recuentos separados de fechas por prioridad, deduplicación, exclusión de vínculos ajenos y registro real de CU10. El código usa `ORDINARIO` para la prioridad indicada como NORMAL en los datos de diseño. |
| CP-08 | `ServicioInformesOperativosTest.cp03DisponibilidadPorEvento[SOLICITUD_SOLA]`, `cp04CruzaVinculosSinDuplicar` y `GestionInformesOperativosCu16IntegracionTest.cp06DevuelveAgendaVaciaAunqueExistanSolicitudes` | Una solicitud con fecha y sin cita o realización aporta cero a esos dos recuentos. La entidad pública inicializa siempre la fecha de solicitud, por lo que se usa la alternativa sin cita vinculada. |
| CP-09 | `ServicioInformesOperativosTest.cp03DisponibilidadPorEvento[CITA_CANCELADA]` y `GestionInformesOperativosCu16IntegracionTest.cp07a10y14ProyectaLosDatosDelFlujoCompartido` | El DTO cuenta la fecha programada que se conserva en la cita cancelada. El caso unitario aísla los cuatro recuentos de la fila por prioridad. En integración también se verifica por separado el estado de la cita y que la solicitud vuelve a pendientes. |
| CP-10 | `ServicioInformesOperativosTest.cp05SoloCanceladasPorTipo` | Dos cancelaciones TAC y una ECO, con exclusión de citas programadas y realizadas. |
| CP-11 | `GestionInformesOperativosCu16IntegracionTest.cp07a10y14ProyectaLosDatosDelFlujoCompartido`, consulta previa a cancelar | Hay citas programadas y la lista de cancelaciones está vacía. |
| CP-12 | `ServicioInformesOperativosTest.cp01SinRegistros` | Las tres secciones devuelven listas vacías. |
| CP-13 | `GestionInformesOperativosCu16SeguridadTest.cp13FiltroYSesion` | Cuatro pares de filtro nulo/presente y referencia válida/desconocida. El filtro nulo se rechaza antes de consultar. |
| CP-14 | `GestionInformesOperativosCu16IntegracionTest.cp07a10y14ProyectaLosDatosDelFlujoCompartido` | Comparación de los tres DTO con valores concretos, a través de la fachada y con los almacenes compartidos por CU06, CU10, CU13 y CU14. |
| CP-15 | `ServicioInformesOperativosTest.cp15CombinacionesPorPares` | Nueve filas que cubren los nueve pares de valores de cada par de factores: estado de hueco, prioridad y estado de solicitud. |
| CP-16 | `CoherenciaInformesCu16Test.cp16EsperaLaCancelacionCoordinadaAntesDeLeer` y `cp16ImpideMezclarHuecosAnterioresConCitasPosterioresALaCancelacion` | Si la escritura empieza primero, el informe espera y refleja el estado final. Si el informe ya ha copiado los huecos, la cancelación espera hasta que termina la lectura coordinada. El primer informe conserva el hueco ocupado y cero cancelaciones. Una segunda consulta refleja el hueco libre y la cancelación. |
| Regresión CU18 | `ContratosCu18Test.ct01FirmasEnumeradosYRoles` y `GestionInformesOperativosCu16SeguridadTest.regresionMontajeHistoricoSinCu16` | Los 27 permisos históricos y las firmas de CU18 se conservan. El enum compartido tiene 28 permisos y el montaje histórico sigue sin exponer CU16. |

Se reutiliza `ProveedorSSOMock` como proveedor de identidades. Los dobles de repositorio ubicados en `servidor/src/mock/java` observan lecturas o pausan la lectura de agendas o la escritura de citas y delegan en los almacenes reales. Ningún doble calcula el informe.

## Resultados de la verificación

En la verificación completa anterior al refuerzo de CP-16, `mvn -B verify` finalizó con `BUILD SUCCESS`. Surefire informó de 1.801 pruebas en cliente y 2.962 en servidor, todas sin fallos, errores ni omisiones. Las cuatro clases de CU16 sumaron 34 invocaciones (17 del servicio, 2 de integración, 14 de seguridad y 1 de coherencia). Las 31 invocaciones de `ContratosCu18Test` también pasaron.

Tras el refuerzo se ejecutaron 52 invocaciones dirigidas, incluidas las dos de CP-16 y las 31 de `ContratosCu18Test`, sin fallos, errores ni omisiones. El nuevo escenario de CP-16 pasó con la implementación real y falló con una copia temporal que omitía la coordinación de la lectura. La copia produjo un informe con el hueco aún ocupado y una cancelación ya contabilizada.

| Ámbito JaCoCo | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Servidor | 3.484/3.577 (97,40 %) | 1.651/1.820 (90,71 %) |
| Cliente | 7.149/7.592 (94,16 %) | 2.518/3.039 (82,86 %) |
| `ServicioInformesOperativos` | 39/39 (100 %) | 8/12 (66,67 %) |
| `GestionInformesOperativosAdaptador` | 16/16 (100 %) | Sin ramas contabilizadas |
| `ComposicionSeguridad` | 50/50 (100 %) | 12/12 (100 %) |

Los valores se leyeron de los `jacoco.xml` generados por el reactor, que reúnen las sesiones guardadas en los directorios de construcción. Los controles Maven de cobertura se superaron. Las cuatro ramas pendientes del servicio corresponden a fechas nulas de solicitud, cita o realización, y a una realización sin ID de solicitud. Los constructores y el almacén de realizaciones del flujo normal impiden registrar esas variantes. La entrada legítima incompleta de CP-08 se prueba mediante una solicitud sin cita asociada.
