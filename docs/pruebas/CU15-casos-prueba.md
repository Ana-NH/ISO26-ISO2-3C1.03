# Diseño de pruebas — CU15

## Objetivo, requisitos y clases bajo prueba

- RF15: Gestionar listas de espera, prioridades y huecos de agenda.
- CU15: Gestionar listas de espera, prioridades y huecos de agenda.
- Actor: Administrativo.
- Módulo: servidor.
- Contrato: GestionListasEspera.
- Clases bajo prueba:
  - ServicioListasEspera.
  - GestionListasEsperaAdaptador.
  - ServicioSesiones (admisión administrativa).
  - RepositorioSolicitudesEnMemoria (consulta de pendientes).
- Dependencias: RepositorioSolicitudes y GestionCitasAdministrativo.

El objetivo es comprobar la implementación real de CU15, la ordenación de solicitudes pendientes, el cambio de prioridad, la consulta y asignación de huecos y el control de acceso administrativo.

## Técnicas y datos de prueba

### Clases de equivalencia

| Parámetro | Clases válidas | Clases inválidas |
|---|---|---|
| Prioridad | URGENTE, PREFERENTE, ORDINARIO | Nula |
| Identificador de solicitud | Existente y pendiente | Nulo, vacío, inexistente, no pendiente |
| Sesión | Administrativa vigente | Ausente, expirada, revocada, otro rol |
| Hueco | Disponible | Ocupado, inexistente |
| Lista de espera | Vacía, una solicitud, varias solicitudes | Fallo del repositorio |

### Análisis de valores límite

Se comprobarán listas con cero, uno y varios elementos, así como identificadores vacíos y fechas de solicitud iguales o consecutivas.

No se establecen límites numéricos máximos porque el requisito no define una capacidad máxima de la lista de espera.

### Each-use y pairwise

Each-use: cada clase de equivalencia deberá aparecer al menos una vez en los casos de prueba.

Pairwise: para el cambio de prioridad se combinan el estado de la solicitud y la prioridad solicitada.

| Estado de solicitud | URGENTE | PREFERENTE | ORDINARIO | Nula |
|---|---|---|---|---|
| Pendiente | CP-06 | CP-07 | CP-08 | CP-09 |
| No pendiente | CP-10 | CP-11 | CP-12 | CP-13 |
| Inexistente | CP-14 | CP-15 | CP-16 | CP-17 |

Al existir dos parámetros en esta matriz, se cubren todas sus parejas. Las comprobaciones de sesión se realizan separadamente en el adaptador.

## Casos de prueba

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-01 | Repositorio sin solicitudes pendientes | Lista vacía | Límite |
| CP-02 | S01 pendiente, prioridad URGENTE | Lista con S01 | Límite |
| CP-03 | S01 ordinaria, S02 urgente y S03 preferente, todas pendientes | Orden S02, S03, S01 | Equivalencia |
| CP-04 | S01 y S02 urgentes, fechas 01/12/2026 y 02/12/2026 | Orden S01, S02 | Ordenación |
| CP-05 | S01 pendiente y S02 citada | Solo aparece S01 | Equivalencia |
| CP-06 | S01 pendiente, cambiar a URGENTE | Prioridad actualizada y persistida | Pairwise |
| CP-07 | S01 pendiente, cambiar a PREFERENTE | Prioridad actualizada y persistida | Pairwise |
| CP-08 | S01 pendiente, cambiar a ORDINARIO | Prioridad actualizada y persistida | Pairwise |
| CP-09 | S01 pendiente, prioridad nula | IllegalArgumentException | Pairwise |
| CP-10 | S02 citada, prioridad URGENTE | IllegalArgumentException | Pairwise |
| CP-11 | S02 citada, prioridad PREFERENTE | IllegalArgumentException | Pairwise |
| CP-12 | S02 citada, prioridad ORDINARIO | IllegalArgumentException | Pairwise |
| CP-13 | S02 citada, prioridad nula | IllegalArgumentException | Pairwise |
| CP-14 | S99 inexistente, prioridad URGENTE | IllegalArgumentException | Pairwise |
| CP-15 | S99 inexistente, prioridad PREFERENTE | IllegalArgumentException | Pairwise |
| CP-16 | S99 inexistente, prioridad ORDINARIO | IllegalArgumentException | Pairwise |
| CP-17 | S99 inexistente, prioridad nula | IllegalArgumentException | Pairwise |
| CP-18 | Identificador nulo | IllegalArgumentException | Equivalencia |
| CP-19 | Identificador vacío o en blanco | IllegalArgumentException | Límite |
| CP-20 | M01, fecha 10/12/2026, huecos disponibles | Devuelve los huecos proporcionados por CU13 | Normal |
| CP-21 | M01 sin huecos disponibles | Lista vacía | Alternativo |
| CP-22 | S01 pendiente y H01 disponible | Cita creada, solicitud citada y hueco ocupado | Integración |
| CP-23 | S01 pendiente y H02 ocupado | Asignación rechazada sin alterar los datos | Error |
| CP-24 | S01 pendiente y H99 inexistente | Asignación rechazada sin alterar los datos | Error |
| CP-25 | Sesión administrativa vigente | Operaciones autorizadas y DTO correctos | Normal |
| CP-26 | Sesión ausente | SecurityException | Seguridad |
| CP-27 | Sesión expirada | SecurityException | Seguridad |
| CP-28 | Sesión revocada | SecurityException | Seguridad |
| CP-29 | Sesión con rol no administrativo | SecurityException | Seguridad |
| CP-30 | Repositorio no disponible | Se propaga el error de infraestructura | Error |
| CP-31 | S01 ordinaria y S02 preferente; cambiar S01 a urgente | S01 pasa a la primera posición | Integración |
| CP-32 | Cancelación mediante CU13 de una cita asociada a S01 | S01 vuelve a la lista de espera | Regresión |
| CP-33 | Dos solicitudes con igual prioridad y fecha | Ambas aparecen sin pérdidas ni duplicados | Límite |
| CP-34 | Repositorio devuelve una lista nula | IllegalStateException | Error |

## Requisitos de calidad

- Probar la implementación real, no un mock del caso de uso.
- Inyectar las dependencias necesarias.
- Utilizar datos ficticios y pruebas independientes y reproducibles.
- Comprobar que las operaciones rechazadas no modifican los datos.
- Verificar las cuatro operaciones del adaptador con sesiones autorizadas y no autorizadas.
- Utilizar pruebas parametrizadas cuando proceda.
- Conservar las pruebas de regresión existentes.
- No modificar los controles de calidad de Maven para conseguir que las pruebas pasen.

## Trazabilidad

| Requisito | Funcionalidad | Casos de prueba |
|---|---|---|
| RF15 | Consulta y ordenación de lista de espera | CP-01 a CP-05, CP-30, CP-33, CP-34 |
| RF15 | Cambio de prioridad | CP-06 a CP-19, CP-31 |
| RF15 | Consulta de huecos | CP-20, CP-21 |
| RF15 | Asignación y actualización de lista | CP-22 a CP-24, CP-32 |
| RF15 | Control de acceso administrativo | CP-25 a CP-29 |

La correspondencia entre cada caso de prueba y su método JUnit se completará después de implementar los tests en el apartado 5.2.