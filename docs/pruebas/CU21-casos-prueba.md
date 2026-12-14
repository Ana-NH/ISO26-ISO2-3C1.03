# Diseño de pruebas — CU21

## Objetivo, requisitos y clases bajo prueba

Verificar CU21 — Generar estadísticas globales y reportes de uso (RF21).

Módulos afectados:
- contratos
- servidor

Actor principal: ADMINISTRADOR.

Issue de implementación: #173.

Clases bajo prueba:
- EstadisticasGlobalesDto
- GestionEstadisticasGlobales
- ServicioEstadisticasGlobales
- GestionEstadisticasGlobalesAdaptador
- ComposicionCitasAdministrativas
- ComposicionSeguridad
- PoliticaAutorizacion
- RutaProtegida

## Técnicas y datos de prueba

Se utilizan datos ficticios y repositorios reales en memoria, aislados de los datos reales de la aplicación.

Técnicas:
- Clases de equivalencia: repositorios vacíos, datos existentes y referencias de sesión inválidas.
- Each-Use: estados de solicitudes, estados de citas, estados de huecos, prioridades y roles.
- Pairwise: combinación de estados de huecos, prioridades y estados de solicitudes.
- Valores límite: ausencia de registros y denominadores iguales a cero.
- Pruebas de integración: composición del servidor, contratos compartidos y control de acceso.
- Pruebas de regresión: conservación del comportamiento de los casos de uso existentes.

Datos ficticios:
- Paciente: PAC-01.
- Médicos: MED-01 y MED-02.
- Tipos de prueba: TAC y TAC-02.
- Prioridades: ORDINARIO, PREFERENTE y URGENTE.
- Estados de huecos: DISPONIBLE, OCUPADO y BLOQUEADO.
- Estados de solicitudes: PENDIENTE_CITACION, CITADA y REALIZADA.
- Estados de citas: los definidos en EstadoCita.

## Casos de prueba

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-01 | Repositorios vacíos | Recuentos y porcentajes a cero, mapas vacíos | Clases de equivalencia |
| CP-02 | Solicitudes en distintos estados | Recuentos correctos por estado | Each-Use |
| CP-03 | Solicitudes con distintas prioridades | Agrupación correcta por prioridad | Each-Use |
| CP-04 | Huecos en distintos estados | Recuentos correctos por estado | Each-Use |
| CP-05 | Un hueco disponible, uno ocupado y uno bloqueado | Ocupación del 50 % | Clases de equivalencia |
| CP-06 | Solo existen huecos bloqueados | Ocupación del 0 % | Valores límite |
| CP-07 | Citas en distintos estados | Recuentos y tasas correctos | Each-Use |
| CP-08 | Cuatro citas, una cancelada | Tasa de cancelación del 25 % | Clases de equivalencia |
| CP-09 | Tres realizaciones de dos tipos | Agrupación correcta por tipo | Clases de equivalencia |
| CP-10 | Solicitudes, citas, huecos y realizaciones | Estadísticas globales correctas | Integración de datos |
| CP-11 | Incorporación de una nueva solicitud | Actualización de los recuentos | Clases de equivalencia |
| CP-12 | Consultas consecutivas | Resultados iguales sin modificar los datos | Consistencia |
| CP-13 | Combinación de estados de huecos, prioridades y estados de solicitudes | Recuentos independientes y correctos | Pairwise |
| CP-14 | Intento de modificar los mapas del DTO | UnsupportedOperationException | Caso alternativo |
| CP-15 | Dependencias nulas del servicio | NullPointerException | Caso alternativo |
| CP-16 | Creación del adaptador | Implementación del contrato compartido | Contrato |
| CP-17 | Consulta mediante el adaptador | Devolución de las estadísticas esperadas | Contrato |
| CP-18 | Dos consultas mediante el adaptador | Delegación de ambas consultas | Consistencia |
| CP-19 | Operación protegida que deniega el acceso | Propagación de SecurityException | Caso alternativo |
| CP-20 | Error en la operación delegada | Propagación de IllegalStateException | Caso alternativo |
| CP-21 | Dependencia nula del adaptador | NullPointerException | Caso alternativo |
| CP-22 | Administrador con sesión válida y permiso | Acceso autorizado | Integración |
| CP-23 | Paciente, médico o administrativo | Acceso denegado | Each-Use |
| CP-24 | Referencia vacía, en blanco o desconocida | Acceso denegado | Clases de equivalencia |
| CP-25 | Sesión cerrada | Acceso denegado | Caso alternativo |
| CP-26 | Nueva sesión tras cerrar la anterior | La sesión anterior permanece invalidada | Integración |
| CP-27 | Consulta del catálogo de permisos | Permiso CU21 aplicado y asociado al administrador | Integración |
| CP-28 | Consulta del perfil del administrador | Permiso CU21 concedido y perfil no editable | Integración |
| CP-29 | Montaje anterior sin CU21 | Permiso no aplicado y operación no disponible | Regresión |
| CP-30 | Dos sesiones independientes de administradores | El cierre de una sesión no invalida la otra | Integración |

## Matriz Pairwise

Se combinan tres factores con tres valores cada uno mediante nueve casos de prueba.

| Caso | Estado del hueco | Prioridad | Estado de solicitud |
|---|---|---|---|
| PW-01 | DISPONIBLE | ORDINARIO | PENDIENTE_CITACION |
| PW-02 | DISPONIBLE | PREFERENTE | CITADA |
| PW-03 | DISPONIBLE | URGENTE | REALIZADA |
| PW-04 | OCUPADO | ORDINARIO | CITADA |
| PW-05 | OCUPADO | PREFERENTE | REALIZADA |
| PW-06 | OCUPADO | URGENTE | PENDIENTE_CITACION |
| PW-07 | BLOQUEADO | ORDINARIO | REALIZADA |
| PW-08 | BLOQUEADO | PREFERENTE | PENDIENTE_CITACION |
| PW-09 | BLOQUEADO | URGENTE | CITADA |

La matriz cubre todas las combinaciones de valores entre cada par de factores.

## Decisiones de implementación y limitaciones

- Las estadísticas se calculan sobre los registros existentes en los repositorios del sistema.
- El porcentaje de ocupación se calcula dividiendo los huecos ocupados entre la suma de huecos disponibles y ocupados, multiplicando el resultado por 100.
- Los huecos bloqueados no se incluyen en el denominador del porcentaje de ocupación.
- La tasa de cancelación se calcula dividiendo las citas canceladas entre el total de citas, multiplicando el resultado por 100.
- Cuando el denominador es cero, el porcentaje devuelto es 0.
- Los resultados contienen información agregada, sin exponer identificadores de pacientes.
- No se incluyen filtros temporales, reconstrucción histórica de ocupación ni exportación a archivos.
- Las realizaciones sin código de tipo se agrupan mediante su modalidad. Esta alternativa no está cubierta por los casos actuales.
- Se verifica la invalidación explícita de sesiones, aunque no se incluye un caso específico de caducidad temporal.
- La integración de seguridad se comprueba mediante la composición real con repositorios inicialmente vacíos. Los cálculos con datos no vacíos se verifican en las pruebas del servicio.
- Se conservan las pruebas de regresión de CU18 y CU19, actualizando las expectativas del catálogo de permisos.
- El montaje específico de CU21 incorpora CU16 y CU21. Los montajes anteriores, incluido el montaje auditado de CU19, se conservan.

## Trazabilidad

Todos los casos de prueba se relacionan con RF21.

| Casos | Clase JUnit | Elemento verificado |
|---|---|---|
| CP-01 a CP-15 | ServicioEstadisticasGlobalesTest | Cálculos, agrupaciones, consistencia y tratamiento de datos |
| CP-16 a CP-21 | GestionEstadisticasGlobalesAdaptadorTest | Contrato compartido y delegación |
| CP-22 a CP-30 | SeguridadEstadisticasGlobalesCu21Test | Autenticación, autorización, sesiones y composición |
| Regresión CU18 | ContratosCu18Test | Conservación de permisos existentes y ampliación del catálogo |
| Regresión CU18 | DespachoCu18Test y SesionesProtegidasCu18Test | Compatibilidad del despacho protegido y las sesiones |
| Regresión CU18 | Cu18RolesPermisosSwingIntegracionTest | Compatibilidad del catálogo y la gestión de permisos |
| Regresión CU19 | AuditoriaOperacionesProtegidasCu19Test | Conservación del comportamiento de auditoría |
| Regresión CU19 | MontajeAuditadoCu19IntegracionTest | Compatibilidad del montaje auditado |

## Resultados de la verificación

Las pruebas específicas del CU21 se han ejecutado mediante Maven Surefire, obteniendo los siguientes resultados:

| Clase de prueba | Pruebas ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| ServicioEstadisticasGlobalesTest | 33 | 0 | 0 | 0 |
| GestionEstadisticasGlobalesAdaptadorTest | 6 | 0 | 0 | 0 |
| SeguridadEstadisticasGlobalesCu21Test | 13 | 0 | 0 | 0 |
| Total | 52 | 0 | 0 | 0 |

Las 65 pruebas dirigidas de Cu18RolesPermisosSwingIntegracionTest, AuditoriaOperacionesProtegidasCu19Test y MontajeAuditadoCu19IntegracionTest también finalizaron correctamente, sin fallos, errores ni omisiones.

La verificación completa del proyecto mediante mvn clean verify, realizada el 14/12/2026, finalizó con BUILD SUCCESS en los cuatro módulos. Se superaron las pruebas de regresión y los controles de cobertura configurados en Maven. La verificación se realizó con las versiones contratos 0.12.0-SNAPSHOT, cliente 1.19.2-SNAPSHOT y servidor 1.12.0-SNAPSHOT.

## Cobertura JaCoCo

Los resultados de cobertura obtenidos el 14/12/2026 son los siguientes:

| Ámbito JaCoCo | Instrucciones cubiertas | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|---:|
| Servidor | 18.696/19.172 (97,52 %) | 3.819/3.923 (97,35 %) | 1.800/1.989 (90,50 %) |
| ServicioEstadisticasGlobales | 204/209 (97,61 %) | 55/56 (98,21 %) | 8/10 (80 %) |
| GestionEstadisticasGlobalesAdaptador | 13/13 (100 %) | 5/5 (100 %) | Sin ramas contabilizadas |
| ComposicionSeguridad | 376/376 (100 %) | 78/78 (100 %) | 20/20 (100 %) |
| ComposicionCitasAdministrativas | 500/505 (99,01 %) | 74/75 (98,67 %) | 10/12 (83,33 %) |

Los valores se han obtenido del informe JaCoCo y de los contadores del archivo jacoco.xml generado en el módulo servidor.

La cobertura de líneas supera el objetivo del 80 % establecido para el proyecto. Las clases comprobadas también alcanzan al menos el 80 % de cobertura de ramas cuando existen ramas contabilizadas.