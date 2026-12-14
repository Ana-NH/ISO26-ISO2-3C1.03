# CU11 / RF11 · Diseño de pruebas del cliente

## 1. Objetivo y alcance

Este plan verifica el cliente Swing MVC para consultar estadísticas de solicitudes, tiempos de espera, uso de recursos y adherencia al seguimiento del médico. Cubre la vista, el controlador asíncrono, el enlace autenticado de la sesión, la navegación y la composición de `AplicacionCliente`. Las pruebas crean componentes sin abrir ventanas y ejecutan las interacciones Swing en el EDT.

El cliente envía `idMedico = null`; la autorización y la resolución del médico corresponden al contrato ligado a la referencia de sesión. Se excluyen persistencia, reglas del servidor y pruebas de integración cliente-servidor, reservadas para la Etapa 4. No se modifican fuentes de producción en esta etapa.

## 2. Técnicas aplicadas

- **Partición en clases de equivalencia:** acceso válido, sesión ausente, rol no médico, contrato no vinculado; filtros opcionales válidos y fechas inválidas; respuestas correctas, vacías y excepcionales.
- **Análisis de valores límite:** filtros vacíos, fechas iguales, límites inclusivos y rango invertido; resultados sin filas y con filas.
- **Cobertura de decisiones y ramas:** rol y contrato presentes/ausentes, ambas fechas opcionales, validación de rango, resultado/excepción y contexto vigente/obsoleto.
- **Concurrencia y EDT:** `SwingUtilities.invokeAndWait` para construir e interactuar con la interfaz; lanzadores controlados y `CountDownLatch` para comprobar ejecución fuera del EDT, bloqueo de solicitudes y respuestas tardías. No se usa `Thread.sleep`.
- **Seguridad de sesión y rol:** solo una sesión médica vigente con contrato asociado obtiene la consulta; la referencia de sesión se mantiene encapsulada por autenticación y los resultados de otra sesión se descartan.

## 3. Diseño de casos de prueba

### Vista · `VistaEstadisticasMedicoTest`

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-VI-01` | Crear la vista en el EDT y comprobar filtros, indicadores, tablas y estado inicial. | Filtros opcionales vacíos, indicadores sin datos, tablas vacías y controles correctamente identificados. |
| `CP-VI-02` | Leer fechas y selecciones; invocar limpieza de filtros y resultados. | Se leen los valores introducidos y la opción “Todas”; la limpieza restablece filtros, indicadores y tablas. |
| `CP-VI-03` | Renderizar un DTO con métricas y detalles por prioridad y recurso. | Los diez indicadores y ambas tablas muestran los valores formateados; ninguna celda es editable. |
| `CP-VI-04` | Emitir mensajes informativo, de éxito y error; activar y desactivar carga; disparar acciones registradas. | Mensajes distinguibles por color, controles deshabilitados/habilitados según carga y callbacks invocados una vez. |

### Controlador · `ControladorEstadisticasMedicoTest`

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-CO-01` | Inicializar más de una vez y activar con sesión `MEDICO` y contrato vinculado. | La inicialización no duplica listeners; una consulta inicial sin filtros se ejecuta fuera del EDT y presenta el resultado en el EDT. |
| `CP-CO-02` | Activar sin sesión, con otro rol o sin contrato. | No se lanza trabajo; la vista queda limpia y muestra denegación de acceso. |
| `CP-CO-03` | Consultar con fechas iguales en el límite del rango, modalidad y prioridad seleccionadas. | El filtro conserva los extremos inclusivos y envía `idMedico = null`. |
| `CP-CO-04` | Consultar con fecha de sintaxis/calendario inválido y con `fechaDesde > fechaHasta`. | Mensaje claro en español y ninguna llamada adicional al contrato. |
| `CP-CO-05` | Mantener una consulta pendiente y solicitar otra. | `estaOcupado()` es cierto, los controles de consulta quedan bloqueados y no se inicia una segunda petición. |
| `CP-CO-06` | Provocar una excepción de consulta y una `SecurityException` con texto centinela sensible. | Se muestra el error de consulta; el rechazo notifica `accesoTerminado` con `false` sin exponer el centinela. |
| `CP-CO-07` | Retener una respuesta y desactivar, sustituir la sesión o desvincular el contrato antes de liberarla. | No se renderizan métricas ni tablas de la respuesta obsoleta. |
| `CP-CO-08` | Consultar/limpiar sin contexto; limpiar con contexto vigente; intentar consultar y limpiar mientras hay trabajo. | Se deniega la consulta inactiva, se limpia el resultado vigente y las acciones concurrentes no alteran ni duplican el trabajo. |
| `CP-CO-09` | Simular rechazo del lanzador, cancelación, respuesta nula y excepciones sin mensaje útil. | Se restablece la vista ante el rechazo de lanzamiento y se muestran mensajes de cancelación o error genérico según corresponda. |
| `CP-CO-10` | Cambiar la sesión en la última comprobación de vigencia, después de obtener la respuesta. | El resultado tardío no actualiza la vista. |

### Navegación y autenticación · `NavegacionEstadisticasMedicoTest`

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-NA-01` | Registrar una tarjeta CU11 y repetir el registro. | El primer registro crea la opción médica; el duplicado lanza `IllegalStateException`. |
| `CP-NA-02` | Cambiar entre áreas/roles y variar la disponibilidad de acceso médico. | “Consultar estadísticas” solo está visible en el área médica cuando el acceso está disponible. |
| `CP-NA-03` | Entrar en CU11 y volver al área médica. | Se invocan una vez los callbacks de entrada y salida y la tarjeta queda oculta al regresar. |

### Integración de composición · `NavegacionEstadisticasMedicoTest`

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-IN-01` | Crear `AplicacionCliente.conEstadisticasMedico(...)`, iniciar sesión médica y consultar desde la tarjeta integrada. | Se vincula el contrato con la referencia emitida, se realiza la consulta y se muestra el resumen sin crear un `JFrame`. |

## 4. Trazabilidad y resultados reales

Ejecución de `mvn clean verify` el **14/12/2026**: **TODOS LOS CASOS EN VERDE (PASSED / Superado)**. El reactor completo ejecutó 2.981 pruebas, con 0 fallos, 0 errores y 0 omitidas. Las métricas JaCoCo del módulo `cliente` superan los umbrales del proyecto (líneas > 80 %, ramas ≥ 65 %): **CUMPLIDOS**.

| Requisito/área | Casos | Clase y métodos JUnit | Resultado real |
|---|---|---|---|
| Vista, filtros y estado | `CP-VI-01`–`CP-VI-04` | `VistaEstadisticasMedicoTest` | Superado · 4 pruebas |
| Cobertura de `VistaEstadisticasMedico` | `CP-VI-01`–`CP-VI-04` | JaCoCo · módulo `cliente` | 100,00 % líneas (227/227; 0 perdidas) · 85,71 % ramas (36/42; 6 perdidas) |
| Acceso, filtros, concurrencia y sesión | `CP-CO-01`–`CP-CO-10` | `ControladorEstadisticasMedicoTest` | Superado · 15 pruebas |
| Cobertura de `ControladorEstadisticasMedico` | `CP-CO-01`–`CP-CO-10` | JaCoCo · módulo `cliente` | 96,40 % líneas (134/139; 5 perdidas) · 91,67 % ramas (55/60; 5 perdidas) |
| Registro, visibilidad y callbacks | `CP-NA-01`–`CP-NA-03` | `NavegacionEstadisticasMedicoTest` | Superado · 3 pruebas |
| Composición autenticada | `CP-IN-01` | `NavegacionEstadisticasMedicoTest` | Superado · 1 prueba |
| Integración cliente-servidor | `CP-IN-01` | `EstadisticasMedicoClienteIntegracionTest` | Superado · 4 pruebas |
