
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
| CP-09 | Solicitud cuya cita vinculada está cancelada | No se interpreta su fecha como una cita vigente | Caso alternativo |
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

La correspondencia definitiva entre CP y tests JUnit se completará durante el apartado 5.2.
