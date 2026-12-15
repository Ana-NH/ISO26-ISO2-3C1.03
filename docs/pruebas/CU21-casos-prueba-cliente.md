# Diseño de pruebas — CU21 Cliente

## Objetivo, requisitos y clases bajo prueba

Verificar CU21 — Generar estadísticas globales y reportes de uso (RF21), desde la interfaz gráfica del administrador.

Módulos afectados:
- cliente
- servidor (pruebas de integración y demostración)

Actor principal: ADMINISTRADOR.

Issue de implementación: #176.

Issue del servidor: #173.

Clases bajo prueba:
- VistaEstadisticasGlobales
- ControladorEstadisticasGlobales
- NavegadorAplicacion
- ControladorAutenticacion
- AplicacionCliente

## Técnicas y datos de prueba

Se utilizan datos ficticios, fachadas de prueba para las pruebas unitarias y servicios reales con repositorios en memoria para las pruebas de integración.

Técnicas:
- Clases de equivalencia: estadísticas completas, vacías y parcialmente vacías.
- Each-Use: roles de usuario, estados de la interfaz y acciones disponibles.
- Cobertura combinatoria: presencia o ausencia de datos en las tres secciones de estadísticas.
- Valores límite: indicadores y porcentajes iguales a cero.
- Pruebas de integración: autenticación, navegación y comunicación entre cliente y servidor.
- Pruebas de concurrencia: ejecución asíncrona, cancelación de consultas y descarte de respuestas obsoletas.
- Pruebas de regresión: conservación del comportamiento de los casos de uso existentes.
- Pruebas manuales: comprobación visual de la interfaz gráfica.

Datos ficticios:
- Pacientes: PAC-CU21-SWING y PAC-CU21-DEMO.
- Médicos: MED-001 y MED-002.
- Tipos de prueba: TAC, RADIOGRAFIA y ECO.
- Prioridades: ORDINARIO, PREFERENTE y URGENTE.
- Roles: PACIENTE, MEDICO, ADMINISTRATIVO y ADMINISTRADOR.

## Casos de prueba de la vista

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-C01 | Estadísticas con todos los indicadores | Presentación correcta de los 12 indicadores | Clases de equivalencia |
| CP-C02 | Combinaciones de secciones con y sin datos | Presentación independiente de cada sección | Cobertura combinatoria |
| CP-C03 | Agrupaciones desordenadas | Presentación ordenada por prioridad y tipo | Clases de equivalencia |
| CP-C04 | Estadísticas sin registros | Indicadores a cero y avisos de ausencia de datos | Valores límite |
| CP-C05 | Intento de editar las tablas | Las tablas no permiten modificaciones | Caso alternativo |
| CP-C06 | Distintos estados de la interfaz | Limpieza de datos y configuración correcta de acciones | Each-Use |
| CP-C07 | Pulsación de los botones durante una consulta | Delegación de acciones y bloqueo de Actualizar | Caso alternativo |
| CP-C08 | Error durante la consulta | Mensaje de error y posibilidad de reintentar | Caso alternativo |
| CP-C09 | Registro de nuevas acciones | Sustitución de las acciones anteriores | Consistencia |
| CP-C10 | Datos o acciones nulas | NullPointerException | Caso alternativo |

## Casos de prueba del controlador

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-C11 | Administrador con fachada vinculada | Acceso disponible | Clases de equivalencia |
| CP-C12 | Ausencia de sesión | Acceso denegado | Caso alternativo |
| CP-C13 | Paciente, médico o administrativo | Acceso denegado | Each-Use |
| CP-C14 | Sesión sin fachada vinculada | Acceso denegado | Caso alternativo |
| CP-C15 | Consulta de estadísticas | Ejecución fuera del EDT y actualización de la vista en el EDT | Concurrencia |
| CP-C16 | Estadísticas vacías | Presentación correcta de indicadores a cero | Valores límite |
| CP-C17 | Actualización de estadísticas | Sustitución de los datos anteriores | Clases de equivalencia |
| CP-C18 | Intentos de consulta simultáneos | Prevención de consultas duplicadas | Concurrencia |
| CP-C19 | Error técnico durante la consulta | Mensaje de error y posibilidad de reintentar | Caso alternativo |
| CP-C20 | SecurityException durante la consulta | Acceso denegado y actualización bloqueada | Caso alternativo |
| CP-C21 | Respuesta nula de la fachada | Tratamiento del error | Caso alternativo |
| CP-C22 | Pérdida de sesión o fachada antes de actualizar | Limpieza de datos y cancelación del acceso | Each-Use |
| CP-C23 | Cambio de sesión durante una consulta | Descarte de la respuesta anterior | Concurrencia |
| CP-C24 | Cambio de fachada durante una consulta | Descarte de la respuesta anterior | Concurrencia |
| CP-C25 | Pulsación de Volver durante una consulta | Cancelación y delegación de la salida | Concurrencia |
| CP-C26 | Cierre de sesión durante una consulta | Cancelación, limpieza y cierre de sesión | Concurrencia |
| CP-C27 | Reentrada mientras existe una respuesta anterior | Conservación exclusiva de los datos vigentes | Concurrencia |
| CP-C28 | Activación y desactivación desde otro hilo | Ejecución de cambios en el EDT | Concurrencia |
| CP-C29 | Dependencias nulas | NullPointerException | Caso alternativo |

## Casos de prueba del navegador

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-C30 | Registro duplicado del CU21 | Rechazo sin duplicar la pantalla | Caso alternativo |
| CP-C31 | Administrador con acceso disponible | Entrada en la pantalla de estadísticas | Clases de equivalencia |
| CP-C32 | Usuario con otro rol | Opción oculta y entrada denegada | Each-Use |
| CP-C33 | Pantalla de inicio de sesión | Opción de estadísticas oculta | Caso alternativo |
| CP-C34 | Administrador sin fachada disponible | Entrada denegada hasta disponer de acceso | Clases de equivalencia |
| CP-C35 | Pérdida de disponibilidad antes de entrar | Entrada denegada | Caso alternativo |
| CP-C36 | Volver desde las estadísticas | Recuperación del menú del administrador | Navegación |
| CP-C37 | Cierre de sesión desde las estadísticas | Notificación de salida y retorno al inicio | Navegación |
| CP-C38 | Entrada repetida tras volver | Navegación correcta sin duplicaciones | Consistencia |
| CP-C39 | Dependencias nulas | NullPointerException | Caso alternativo |

## Casos de prueba de composición y autenticación

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-C40 | Inicio de sesión con los cuatro roles | Vinculación de la fachada únicamente para el administrador | Each-Use |
| CP-C41 | Aplicación sin CU21 configurado | Ausencia de la opción y pantalla del CU21 | Regresión |
| CP-C42 | Volver y entrar de nuevo | Reutilización de la vista y sesión vigente | Integración |
| CP-C43 | Actualización de datos | Consulta mediante la misma sesión | Integración |
| CP-C44 | Cierre de sesión | Limpieza de datos y revocación del acceso | Integración |
| CP-C45 | Inicio de una nueva sesión | Vinculación de una fachada independiente | Integración |
| CP-C46 | Dependencias nulas de la composición | NullPointerException | Caso alternativo |

## Casos de prueba de integración cliente-servidor

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-C47 | Servidor con repositorios vacíos | Indicadores a cero y avisos de ausencia de datos | Integración |
| CP-C48 | Solicitudes, citas y huecos registrados | Presentación correcta de estadísticas reales | Integración |
| CP-C49 | Incorporación de una nueva solicitud | Actualización de los datos desde el servidor | Integración |
| CP-C50 | Paciente, médico o administrativo | Opción oculta y operación protegida denegada | Each-Use |
| CP-C51 | Revocación de la sesión en el servidor | Mensaje de acceso denegado y limpieza de datos | Integración |
| CP-C52 | Volver, cerrar sesión e iniciar una nueva sesión | Invalidación de la fachada anterior y acceso mediante la nueva sesión | Integración |

## Matriz de combinaciones de la vista

Se comprueban todas las combinaciones de presencia y ausencia de datos en las tres secciones de la interfaz.

| Caso | Resumen global | Solicitudes por prioridad | Pruebas por tipo |
|---|---|---|---|
| CV-01 | Sin datos | Sin datos | Sin datos |
| CV-02 | Sin datos | Sin datos | Con datos |
| CV-03 | Sin datos | Con datos | Sin datos |
| CV-04 | Sin datos | Con datos | Con datos |
| CV-05 | Con datos | Sin datos | Sin datos |
| CV-06 | Con datos | Sin datos | Con datos |
| CV-07 | Con datos | Con datos | Sin datos |
| CV-08 | Con datos | Con datos | Con datos |

Estas combinaciones se utilizan para verificar el comportamiento independiente de las secciones de la vista mediante DTO de prueba. No todas representan necesariamente estados coherentes de los repositorios del servidor.

## Pruebas manuales y evidencias gráficas

Se ha realizado una comprobación manual de la interfaz mediante DemoEstadisticasGlobalesCu21, utilizando los servicios reales del servidor y datos ficticios.

### PM-01. Estadísticas con datos completos

Se comprueba la presentación de los indicadores globales, la distribución de solicitudes por prioridad y las pruebas realizadas por tipo.

Resultados observados:
- Total de solicitudes: 4.
- Solicitudes pendientes: 2.
- Solicitudes citadas: 1.
- Solicitudes realizadas: 1.
- Total de citas: 3.
- Citas canceladas: 1.
- Total de pruebas realizadas: 1.
- Huecos disponibles: 1.
- Huecos ocupados: 2.
- Huecos bloqueados: 1.
- Porcentaje de ocupación: 66,67 %.
- Tasa de cancelación: 33,33 %.
- Solicitudes ordinarias: 1.
- Solicitudes preferentes: 1.
- Solicitudes urgentes: 2.
- Pruebas realizadas de tipo RADIOGRAFIA: 1.

Resultado: SUPERADO.

![Estadísticas globales con datos completos](evidencias/CU21/CU21-estadisticas-pobladas.png)

### PM-02. Estadísticas sin datos

Se comprueba la presentación de indicadores a cero y los avisos de ausencia de información en las tres secciones.

Resultado: SUPERADO.

![Estadísticas globales sin datos](evidencias/CU21/CU21-estadisticas-vacias.png)

### PM-03. Estadísticas con datos parciales

Se comprueba la presentación de una solicitud pendiente de prioridad ORDINARIO, con el resto de indicadores a cero y ausencia de pruebas realizadas.

Resultado: SUPERADO.

![Estadísticas globales con datos parciales](evidencias/CU21/CU21-estadisticas-parciales.png)

## Decisiones de implementación y limitaciones

- Se mantiene la arquitectura MVC del módulo cliente.
- El cliente utiliza los contratos compartidos y no depende directamente de las clases de implementación del servidor.
- El acceso a las estadísticas se vincula a la sesión autenticada del administrador.
- La autorización efectiva de la operación se realiza en el servidor.
- Las consultas se ejecutan mediante SwingWorker para evitar bloquear el hilo de eventos de Swing.
- Las modificaciones de los componentes gráficos se realizan en el EDT.
- Los datos anteriores se eliminan al abandonar la pantalla o cerrar sesión.
- Se descartan las respuestas de consultas pertenecientes a sesiones o fachadas que ya no están vigentes.
- Las tablas son de solo lectura.
- Los porcentajes se presentan con dos decimales y formato numérico español.
- Se ha ajustado la altura preferida de la tabla de resumen global para facilitar la consulta de los indicadores.
- La interfaz no incorpora filtros temporales ni exportación de estadísticas, de acuerdo con el alcance del servicio implementado.
- Las pruebas de integración utilizan repositorios en memoria y un proveedor SSO simulado.
- La presentación de realizaciones diagnósticas no vacías se ha comprobado mediante pruebas de la vista y la demostración manual con el servidor.
- No se ha realizado una prueba específica de caducidad temporal de la sesión, aunque sí se comprueba su revocación explícita.

## Trazabilidad

Todos los casos de prueba se relacionan con RF21.

| Casos | Clase JUnit o demostración | Elemento verificado |
|---|---|---|
| CP-C01 a CP-C10 | VistaEstadisticasGlobalesTest | Presentación de datos y estados de la interfaz |
| CP-C11 a CP-C29 | ControladorEstadisticasGlobalesTest | Consultas, actualización, seguridad y concurrencia |
| CP-C30 a CP-C39 | NavegadorEstadisticasGlobalesTest | Navegación y disponibilidad de la opción |
| CP-C40 a CP-C46 | AplicacionClienteEstadisticasGlobalesTest | Composición, autenticación y sesiones |
| CP-C47 a CP-C52 | Cu21EstadisticasGlobalesSwingIntegracionTest | Integración real entre cliente y servidor |
| PM-01 a PM-03 | DemoEstadisticasGlobalesCu21 | Comprobación manual de la interfaz gráfica |

## Resultados de la verificación

Las pruebas específicas del cliente del CU21 se han ejecutado mediante Maven Surefire, obteniendo los siguientes resultados:

| Clase de prueba | Pruebas ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| VistaEstadisticasGlobalesTest | 24 | 0 | 0 | 0 |
| ControladorEstadisticasGlobalesTest | 22 | 0 | 0 | 0 |
| NavegadorEstadisticasGlobalesTest | 12 | 0 | 0 | 0 |
| AplicacionClienteEstadisticasGlobalesTest | 10 | 0 | 0 | 0 |
| Cu21EstadisticasGlobalesSwingIntegracionTest | 8 | 0 | 0 | 0 |
| Total | 76 | 0 | 0 | 0 |

La diferencia entre el número de casos identificados y el número de ejecuciones se debe a las pruebas parametrizadas.

Las tres comprobaciones manuales de la interfaz también han finalizado satisfactoriamente.

La verificación completa del proyecto mediante `mvn clean verify`, realizada el 14/12/2026 a las 14:37:38, finalizó con BUILD SUCCESS en los cuatro módulos.

Se superaron las pruebas de regresión y los controles de cobertura configurados en Maven.

Versiones utilizadas durante la verificación:
- Radiodiagnóstico: 0.6.0-SNAPSHOT.
- Contratos: 0.12.0-SNAPSHOT.
- Cliente: 1.19.2-SNAPSHOT.
- Servidor: 1.12.0-SNAPSHOT.

## Cobertura JaCoCo

Los resultados generales de cobertura del módulo cliente obtenidos el 14/12/2026 son los siguientes:

| Métrica | Elementos cubiertos | Elementos no cubiertos | Cobertura |
|---|---:|---:|---:|
| Instrucciones | 38328 | 1876 | 95,33 % |
| Ramas | 2762 | 564 | 83,04 % |
| Líneas | 8131 | 480 | 94,43 % |
| Complejidad | 2886 | 596 | 82,88 % |
| Métodos | 1706 | 66 | 96,28 % |
| Clases | 171 | 1 | 99,42 % |

### Cobertura de las clases implementadas y modificadas

| Clase | Instrucciones cubiertas | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|---:|
| VistaEstadisticasGlobales | 704/707 (99,58 %) | 160/160 (100 %) | 15/20 (75 %) |
| ControladorEstadisticasGlobales | 213/214 (99,53 %) | 61/62 (98,39 %) | 20/24 (83,33 %) |
| NavegadorAplicacion | 2578/2673 (96,45 %) | 622/646 (96,28 %) | 232/290 (80 %) |
| ControladorAutenticacion | 1213/1421 (85,36 %) | 234/274 (85,40 %) | 167/200 (83,50 %) |
| AplicacionCliente | 1746/2066 (84,51 %) | 294/351 (83,76 %) | 50/64 (78,13 %) |

Los valores se han obtenido del informe JaCoCo y de los contadores del archivo `cliente/target/site/jacoco/jacoco.xml`.

La cobertura general de líneas del cliente alcanza el 94,43 %, superando el objetivo del 80 % establecido para el proyecto.

Todas las clases principales implementadas o modificadas superan el 80 % de cobertura de líneas. La vista alcanza el 100 % y el controlador el 98,39 %.

La cobertura de ramas de VistaEstadisticasGlobales y AplicacionCliente es inferior al 80 %, aunque se cumplen los controles de cobertura configurados en Maven.

Los porcentajes correspondientes a las clases compartidas representan la cobertura de la clase completa, no exclusivamente la del código incorporado para CU21.

## Regresión de transición 1.0.1

La extracción de `CabeceraInforme` conserva la cabecera compartida, los estados de Actualizar y las acciones de navegación. La selección Surefire `*InformesOperativos*,*EstadisticasGlobales*` cubre las vistas afectadas. Véanse la [matriz del lanzador](Transicion-1.0.1.md) y las [mediciones de la PR #202](../Informe-1.0.1.md) para distinguir la validación local de la revisión humana pendiente.
