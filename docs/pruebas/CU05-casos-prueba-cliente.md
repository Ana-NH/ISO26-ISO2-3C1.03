# CU05 cliente · Diseño de pruebas de RF05

**ISO26-ISO2-3C1.03 · Paciente · Construcción, iteración 5 · Release v0.5.0**

**Issues #12 y #143 · servidor integrado mediante PR #142 · cliente objetivo 1.15.0-SNAPSHOT**

**Rama:** `feature/CU05-cliente`. Diseño `a33c22e`, implementación `eef18ff`, correcciones `e08157a`, pruebas automatizadas `1002880`, demostración `a343f8a` y versionado `88da096`.

**Estado:** 136 comprobaciones automatizadas superadas. La ingeniera responsable confirmó MAN01–MAN09 el 08/12/2026.

## 1. Objetivo, alcance y referencias

Verificar que un paciente puede consultar sus prescripciones y ocurrencias mediante el contrato real de CU05. Comprobar la presentación Swing, la navegación ordinal, el refresco, la autorización por sesión y el descarte de respuestas obsoletas. Los oráculos proceden del contrato, RF05 y el diseño aprobado. Las observaciones de la implementación se documentan aparte.

Se revisaron modelo, vista, controlador, composición, autenticación, navegador, contrato y DTO. D-004 y D-0013 delimitan MVC, Java 21 y la comunicación por contratos. D-0014 y el diseño integrado del servidor sirven de referencia para autenticación, identidad y revocación. Se siguen las convenciones de CU01 para sesiones, CU02 para Swing y consultas asíncronas, CU03 para tablas y detalle, y CU07 para periodicidades. [Diseño cliente](../diagramas/CU05-diseno-cliente.puml) · [Pruebas del servidor](CU05-casos-prueba.md) · [Decisiones](../../DECISIONS.md) · [CU01](CU01-casos-prueba-cliente.md) · [CU02](CU02-casos-prueba-cliente.md) · [CU03](CU03-casos-prueba-cliente.md) · [CU07](CU07-casos-prueba-cliente.md) · [CU10](CU10-casos-prueba-cliente.md).

### Preparación y oráculos comunes

- A y B son pacientes sintéticos distintos, C es un paciente sintético sin seguimientos. P y Q son dos prescripciones de A con el mismo código y distintos ID. R es un plan de B. MAX equivale a `Integer.MAX_VALUE`.
- El contrato público recibe solo ID y ordinal. Las fechas teóricas, los estados y las relaciones vienen del DTO y se comparan con valores preparados de forma independiente. La posición de una fila y el código de prueba no identifican una prescripción.
- Una página satisfactoria contiene ordinales consecutivos y el siguiente ordinal explícito, si existe. En pruebas de cliente, el máximo del contrato de ensayo varía. Se comprobarán los argumentos reales de cada llamada y la ausencia de llamadas para entradas inválidas o acciones deshabilitadas.
- `Optional.empty()` de página produce el mismo aviso para cualquier causa. `SecurityException` de la sesión vigente ejecuta el cierre común incluso tras cambiar selección, ordinal o tarjeta. Una denegación de una sesión anterior se descarta.
- Las pruebas Swing se preparan, accionan y consultan en EDT. Las observaciones de repositorio y las llamadas asíncronas se coordinan desde el hilo de prueba. Intentos de navegación fallidos no confirman historial.

## 2. Características y niveles Each-Use

**38 características y 147 niveles** entre particiones, transiciones y valores límite. Se cuenta cada valor separado por punto y coma dentro de su característica. Un nivel puede expandirse en varias invocaciones JUnit. Los casos CON forman parte de Each-Use y tienen identificador propio.

| Grupo | Característica | Niveles y referencia |
| --- | --- | --- |
| Modelo | Estado y limpieza | M01 · Inicio; limpieza |
| Modelo | Colección inmutable | M02 · Vacío; uno; varios; mutación de origen; intento de mutación del resultado |
| Modelo | Selección por identidad de plan | M03 · Seleccionar; mismo ID; cambio; reordenación; desaparición; quitar selección |
| Modelo | Confirmación del historial | M04 · Primera; siguiente; salto; anterior; refresco; fallo |
| Vista | Tablas y selección | V01 · Solo lectura; selección simple; restauración silenciosa; selección explícita |
| Vista | Periodicidad | V02 · Días 1; días 2; semanas 1; semanas 2; meses 1; meses 2 |
| Vista | Formatos y campos | V03 · Fecha; fecha y hora; rango recibido; ausencia de campos sensibles |
| Vista | Solicitudes y realizaciones | V04 · Ausente; pendiente; citada sin cita disponible; realizada con fecha; realizada sin fecha |
| Vista | Cita vigente | V05 · Programada; confirmada; cambio solicitado |
| Vista | Habilitación de controles | V06 · Carga inicial; sin planes; sin selección; carga de página; primera; intermedia; última; única; error |
| Paginación | Posición y tamaño efectivo | PAG01 · Primera; intermedia; final completa; final incompleta; única; tamaño 1; tamaño 100; tamaño 3 |
| Paginación | Navegación visitada | PAG02 · Historial vacío; un ordinal; varios; salto; vuelta; mismo ordinal |
| Paginación | Errores y refresco | PAG03 · Fallo de anterior; fallo de siguiente; fallo de salto; refresco de ordinal actual |
| Ordinal | Clases de texto inválido | ORD01 · Vacío; blanco; letra; decimal; negativo; cero; mayor que total; mayor que MAX |
| Ordinal | Límites y enteros válidos | ORD02 · Uno; intermedio; último; MAX |
| Actualización | Sin selección y plan conservado | ACT01 · Sin selección; conserva selección; conserva ordinal; conserva historial |
| Actualización | Evolución observable | ACT02 · Estado de solicitud; nueva cita o cambio de fecha; nueva realización |
| Actualización | Plan perdido o inaccesible | ACT03 · Plan desaparece en listado; Optional.empty tras página; Optional.empty tras refresco |
| Errores | Clases de fallo y reintento | ERR01 · Fallo inicial; error técnico sin página; error técnico con página; IllegalArgumentException; reintento |
| Errores | Atomicidad de la actualización | ERR02 · Fallo al listar; fallo al consultar página; último resultado vacío; recuperación |
| Autenticación | Roles y contrato opcional | AUT01 · Paciente con proveedor; paciente sin proveedor; médico; administrativo; administrador |
| Autenticación | Fallo de enlace y acceso provisional | AUT02 · Devuelve null; lanza IllegalArgumentException; lanza error técnico |
| Autenticación | Identidad de instancia | AUT03 · Instancia vigente; instancia distinta pero igual por rol; paciente posterior |
| Navegación | Ciclo de tarjeta | NAV01 · Entrada; vuelta; cierre; reapertura |
| Navegación | Registro y compatibilidad | NAV02 · Inicialización repetida; registro duplicado; factoría anterior; factoría ampliada; específica |
| Navegación | Cableado con servidor | NAV03 · Contrato real asociado a referencia |
| Errores | Persistencia del aviso de vigencia | ERR03 · Resultado anterior más error de entrada |
| Errores | Acción de reintento y ordinal | ERR04 · Fallo de salto sin página confirmada |
| Concurrencia | EDT y exclusión por activación | CON01 · Fuera del EDT; actualización en EDT; una llamada activa |
| Concurrencia | Última intención de selección | CON02 · Sustitución; descarte; liberación |
| Concurrencia | Selección retirada | CON03 · Deselección sin pendiente; recuperación |
| Concurrencia | Última actualización | CON04 · Actualizaciones consecutivas; intención reemplazada |
| Concurrencia | Salida con lectura en curso | CON05 · Volver; limpieza |
| Concurrencia | Reapertura de la misma sesión | CON06 · Activación anterior; finalización fuera de orden |
| Concurrencia | Cambio de sesión | CON07 · Cierre durante consulta; nuevo paciente; datos tardíos |
| Concurrencia | Denegación de una sesión admitida | CON08 · Petición vigente; obsoleta por selección; activación anterior con misma sesión |
| Concurrencia | Denegación tardía de otra sesión | CON09 · Sesión anterior; sesión cerrada |
| Concurrencia | Resultados ordinarios fuera de orden | CON10 · Página; vacío; error obsoleto |

## 3. Casos dirigidos automatizados previstos

### Modelo

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| M01 | Instancia nueva y luego modelo poblado con error, selección, historial y página | Inicio; limpieza | Construir y, tras poblarlo, limpiar | En ambos puntos fase inicial, listado vacío y opcionales vacíos. | Each-Use |
| M02 | Planes sintéticos P y Q del mismo código y con distinto ID, lista mutable | Vacío; uno; varios; mutación de origen; intento de mutación del resultado | Establecer cada variante; mutar el origen y el resultado | La lista conserva contenido y orden entregados; la lista expuesta rechaza mutaciones. | Each-Use |
| M03 | P y Q comparten código, P seleccionado con página e historial | Seleccionar; mismo ID; cambio; reordenación; desaparición; quitar selección | Seleccionar P otra vez; reordenar; seleccionar Q; retirar Q del listado; probar quitar selección | Mismo ID y reordenación preservan selección y detalle. Cambiar o perder el ID limpia página e historial. | Each-Use |
| M04 | P con páginas de ensayo desde 1, 4 y 8 | Primera; siguiente; salto; anterior; refresco; fallo | Confirmar movimientos, intercalar fallo sin confirmación y refrescar | Una página vigente; siguiente del DTO; apila o retira al confirmar; fallos y refresco conservan el historial. | Each-Use |

### Vista

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| V01 | Montar panel en EDT, dos planes del mismo código y contador de listeners | Solo lectura; selección simple; restauración silenciosa; selección explícita | Intentar editar ambas tablas, seleccionar por usuario y reordenar y restaurar por ID | Celdas no editables, selección única. La restauración selecciona el mismo ID y genera cero eventos de usuario. La selección manual informa el ID correcto. | Each-Use |
| V02 | Seis resúmenes en EDT | Días 1; días 2; semanas 1; semanas 2; meses 1; meses 2 | Presentar y leer la columna | «Cada día», «Cada 2 días», «Cada semana», «Cada 2 semanas», «Cada mes», «Cada 2 meses» respectivamente. | Each-Use |
| V03 | Plan de 350, página real de 101 a 103, fecha 2026-03-07 y hora 09:05 | Fecha; fecha y hora; rango recibido; ausencia de campos sensibles | Presentar ambas tablas | 07/03/2026, 07/03/2026 09:05 y rango 101–103 de 350. Solo las columnas aprobadas. | Each-Use |
| V04 | DTO válidos de cinco ocurrencias; fechas teóricas pasadas en variantes relevantes | Ausente; pendiente; citada sin cita disponible; realizada con fecha; realizada sin fecha | Presentar y leer filas | «Sin solicitud disponible», «Pendiente de citación», «Citada» o «Realizada» según DTO. Solo la evidencia acreditada muestra fecha. Los opcionales ausentes muestran —. | Each-Use |
| V05 | Solicitud CITADA con cada cita vigente | Programada; confirmada; cambio solicitado | Presentar y leer la columna de cita | Fecha, hora y etiqueta exactas de cada estado; el texto de la solicitud sigue siendo «Citada». | Each-Use |
| V06 | Fixtures de navegación y fase con observación EDT | Carga inicial; sin planes; sin selección; carga de página; primera; intermedia; última; única; error | Entrar o aplicar cada resultado y consultar estados de selección, Anterior, Siguiente, Ir y Actualizar | Coincide con la tabla de controles del diseño. Volver y Cerrar sesión están disponibles durante las cargas. | Each-Use |

### Paginación

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| PAG01 | Servidor de prueba configurable: P de 9/8 con p=3, Q de 1 y R de 201 con p=100; plan adicional p=1 | Primera; intermedia; final completa; final incompleta; única; tamaño 1; tamaño 100; tamaño 3 | Seleccionar y avanzar hasta el final en cada variante | Entrada desde 1; siguiente exclusivamente del DTO; rango real; siguiente deshabilitado al terminar, incluso con página llena; anterior deshabilitado al entrar. | Each-Use y límites |
| PAG02 | P de 12, p=3, primera página confirmada | Historial vacío; un ordinal; varios; salto; vuelta; mismo ordinal | Anterior deshabilitado; avanzar a 4 y 7; saltar a 11; retroceder a 7 y 4; pedir 4 otra vez | Trazas de contrato exactas; el salto añade el ordinal abandonado; se retira historial solo tras éxito; pedir 4 no llama. | Each-Use y límites |
| PAG03 | P en ordinal 4, historial a 1 y puntero a 7 | Fallo de anterior; fallo de siguiente; fallo de salto; refresco de ordinal actual | Fallar por separado cada navegación y luego reintentar; en otro montaje pulsar Actualizar | Los fallos conservan página e historial. El reintento consulta el mismo destino. Refrescar consulta 4 y conserva la vuelta a 1. | Each-Use y límites |

### Ordinal

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| ORD01 | Plan de 12 salvo desbordamiento, donde total=MAX; contador de contrato, página previa | Vacío; blanco; letra; decimal; negativo; cero; mayor que total; mayor que MAX | Introducir vacío, espacios, abc, 1.5, −1, 0, 13 o 2147483648, por separado, y pulsar Ir | Cero llamadas adicionales, mensaje del intervalo admisible y página e historial intactos. | Each-Use y límites |
| ORD02 | Plan de 12 y otro de MAX; simular páginas pequeñas | Uno; intermedio; último; MAX | Desde una página distinta, pedir 1, 6, 12 y 2147483647 en variantes | El contrato recibe exactamente el ordinal. El final deshabilita Siguiente; el rango se calcula con las filas recibidas. | Each-Use y límites |

### Actualización

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| ACT01 | Listado cargado sin selección y segundo montaje P en ordinal 4 con historial | Sin selección; conserva selección; conserva ordinal; conserva historial | Pulsar Actualizar; devolver resúmenes reordenados y página nueva cuando aplique | Sin selección solo pide listado. Con P pide listado y luego P/4; conserva selección por ID y vuelta previa. | Each-Use |
| ACT02 | Misma ocurrencia con sucesivas respuestas legales | Estado de solicitud; nueva cita o cambio de fecha; nueva realización | Actualizar después de cada cambio | Pasa a citada con cita vigente, muestra reprogramación y finalmente realizada con la fecha recibida y sin cita vigente. La fecha teórica se conserva. | Each-Use |
| ACT03 | P seleccionado con datos e historial | Plan desaparece en listado; Optional.empty tras página; Optional.empty tras refresco | Ejecutar cada variante por separado | Mensaje genérico de plan no disponible. Limpia selección, página e historial. Si el listado deja de contener P, la actualización evita pedir P. | Each-Use |

### Errores

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| ERR01 | Contrato controlado, sesiones válidas, con y sin una página confirmada | Fallo inicial; error técnico sin página; error técnico con página; IllegalArgumentException; reintento | Fallar el listado o la página según variante y reintentar mediante Actualizar o la navegación permitida | Mensaje genérico sin causas internas. Sin datos previos, vista limpia. Con página del mismo plan se conserva la confirmada. El reintento satisfactorio sustituye el error. | Each-Use |
| ERR02 | Listado y página válidos, más montaje con último listado vacío | Fallo al listar; fallo al consultar página; último resultado vacío; recuperación | Fallar en primera o segunda llamada; repetir con éxito | Conserva datos anteriores del mismo plan e historial. Un listado nuevo parcial no reemplaza el anterior si falla la página. El aviso indica que no se actualizó. | Each-Use |
| ERR03 | Página visible tras fallar Actualizar | Resultado anterior más error de entrada | Introducir un ordinal inválido y observar ambos datos de estado | Se informa del ordinal inválido y sigue siendo reconocible que la página conservada no se actualizó. Caso de detección de desviación. | Each-Use |
| ERR04 | Selección de P con fallo inicial y un salto al ordinal 4 que también falla | Fallo de salto sin página confirmada | Leer la acción indicada e intentar recuperar el destino | El aviso distingue repetir Ir para el ordinal 4 de Actualizar, que desde este estado consulta el ordinal 1. Caso de detección de desviación. | Each-Use |

### Autenticación

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| AUT01 | Composiciones pública específica y anterior, sesiones sintéticas | Paciente con proveedor; paciente sin proveedor; médico; administrativo; administrador | Autenticar cada variante y observar llamadas de enlace y menú | Solo paciente con proveedor enlaza a su referencia y ve Seguimientos. Los demás accesos siguen disponibles según sus montajes. | Each-Use |
| AUT02 | Proveedor observable y GestiónSesiones real con observador de revocación | Devuelve null; lanza IllegalArgumentException; lanza error técnico | Abrir sesión de paciente y provocar fallo de enlace | Revoca exactamente la referencia emitida, conserva inicio de sesión, muestra error técnico genérico y nunca ofrece acceso parcial ni menú de paciente. | Each-Use |
| AUT03 | Dos objetos SesionUsuario con rol paciente y dos aperturas con referencias diferenciadas | Instancia vigente; instancia distinta pero igual por rol; paciente posterior | Consultar el acceso asociado y cerrar o cambiar de sesión | Solo el objeto vigente obtiene su contrato. El objeto anterior no obtiene el contrato nuevo. | Each-Use |

### Navegación

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| NAV01 | Paciente autorizado con pantalla activa y página confirmada | Entrada; vuelta; cierre; reapertura | Abrir, volver, reabrir, cerrar desde la tarjeta y entrar de nuevo | Se limpia al abandonar. Nueva entrada carga listado sin selección. Cierre común revoca y vuelve a inicio. | Each-Use |
| NAV02 | Navegación y autenticación reales del cliente; proveedores observados | Inicialización repetida; registro duplicado; factoría anterior; factoría ampliada; específica | Invocar iniciar dos veces, intentar registrar de nuevo y probar las factorías | Un gesto produce una llamada. Registro duplicado se rechaza sin duplicar entrada. Las firmas previas conservan accesos y la ampliada permite coexistir con CU01/CU02. | Each-Use |
| NAV03 | Composición real de CU05 desde servidor/src/test, paciente sintético A | Contrato real asociado a referencia | Observar la referencia entregada a la función, delegar en el adaptador real y abrir la tarjeta | El proveedor recibe exactamente la referencia opaca emitida para A y la consulta se vincula a ese acceso. INT01 comprueba además la proyección funcional. | Each-Use |

## 4. Matrices Pairwise

Las precondiciones y la acción de cada fila están en la preparación de su modelo. La fila identifica las entradas y su oráculo específico. Las combinaciones dirigidas de concurrencia y error complementan los modelos.

### P1 · Presentación de información

**Precondiciones y acción.** En EDT, presentar un plan con la unidad e intervalo de la fila y una ocurrencia con fecha teórica 2026-03-07. Usar las 09:05 para la cita o realización, según corresponda. Leer ambas tablas. El oráculo común exige la etiqueta de periodicidad correspondiente y la fecha 07/03/2026. Si se presenta hora, debe leerse 07/03/2026 09:05.

**Restricciones.** En el recorrido nominal, una solicitud citada lleva una cita con uno de los tres estados vigentes. Una realización acreditada requiere solicitud realizada y ausencia de cita vigente. Una solicitud realizada puede carecer de fecha acreditada. Ausente o pendiente implica cita y realización ausentes. La solicitud citada con cita omitida por el servidor es un DTO válido y se comprueba por separado en V04. Las combinaciones que infringen las invariantes del contrato quedan fuera de la matriz de cliente.

| Factor | Niveles |
| --- | --- |
| Unidad | Días, Semanas, Meses |
| Intervalo | 1, 2 |
| Solicitud | Ausente, Pendiente, Citada, Realizada |
| Cita vigente | Ausente, Programada, Confirmada, Cambio solicitado |
| Realización | Ausente, Acreditada |

| ID | Unidad | Intervalo | Solicitud | Cita vigente | Realización | Resultado esperado |
| --- | --- | --- | --- | --- | --- | --- |
| P1-01 | Días | 1 | Ausente | Ausente | Ausente | Sin solicitud disponible; cita —; realización —. |
| P1-02 | Semanas | 2 | Citada | Programada | Ausente | Citada; Programada; realización —. |
| P1-03 | Meses | 2 | Realizada | Ausente | Acreditada | Realizada; cita —; fecha acreditada. |
| P1-04 | Meses | 1 | Citada | Confirmada | Ausente | Citada; Confirmada; realización —. |
| P1-05 | Días | 2 | Citada | Cambio solicitado | Ausente | Citada; Cambio solicitado; realización —. |
| P1-06 | Semanas | 1 | Pendiente | Ausente | Ausente | Pendiente de citación; cita —; realización —. |
| P1-07 | Días | 1 | Realizada | Ausente | Acreditada | Realizada; cita —; fecha acreditada. |
| P1-08 | Días | 1 | Citada | Programada | Ausente | Citada; Programada; realización —. |
| P1-09 | Días | 2 | Pendiente | Ausente | Ausente | Pendiente de citación; cita —; realización —. |
| P1-10 | Días | 2 | Citada | Confirmada | Ausente | Citada; Confirmada; realización —. |
| P1-11 | Semanas | 1 | Citada | Cambio solicitado | Ausente | Citada; Cambio solicitado; realización —. |
| P1-12 | Semanas | 1 | Realizada | Ausente | Ausente | Realizada; cita —; realización —. |
| P1-13 | Semanas | 2 | Ausente | Ausente | Ausente | Sin solicitud disponible; cita —; realización —. |
| P1-14 | Semanas | 1 | Citada | Confirmada | Ausente | Citada; Confirmada; realización —. |
| P1-15 | Semanas | 1 | Realizada | Ausente | Acreditada | Realizada; cita —; fecha acreditada. |
| P1-16 | Meses | 1 | Ausente | Ausente | Ausente | Sin solicitud disponible; cita —; realización —. |
| P1-17 | Meses | 1 | Pendiente | Ausente | Ausente | Pendiente de citación; cita —; realización —. |
| P1-18 | Meses | 1 | Citada | Programada | Ausente | Citada; Programada; realización —. |
| P1-19 | Meses | 1 | Citada | Cambio solicitado | Ausente | Citada; Cambio solicitado; realización —. |

| Factor A | Factor B | Pares factibles | Pares cubiertos |
| --- | --- | --- | --- |
| Unidad | Intervalo | 6 | 6 |
| Unidad | Solicitud | 12 | 12 |
| Unidad | Cita vigente | 12 | 12 |
| Unidad | Realización | 6 | 6 |
| Intervalo | Solicitud | 8 | 8 |
| Intervalo | Cita vigente | 8 | 8 |
| Intervalo | Realización | 4 | 4 |
| Solicitud | Cita vigente | 6 | 6 |
| Solicitud | Realización | 5 | 5 |
| Cita vigente | Realización | 5 | 5 |
| **Total** |  | 72 | 72 |

### P2 · Paginación y navegación

**Precondiciones y acción.** Preparar una página confirmada y su historial mediante acciones previas observables. El tamaño `p` corresponde al máximo configurado en el contrato de prueba. Usar `(total, inicio)` de referencia: Primera `(5p, 1)`, Intermedia `(5p, 2p+1)`, Final completa `(5p, 4p+1)`, Final parcial `(5p−1, 4p+1)`, Única `(1,1)`. Construir historiales de uno o varios ordinales mediante saltos previos. Un historial vacío en posición distinta de la primera se puede obtener con un salto tras fallar la primera consulta, al carecer entonces de página confirmada. Pulsar el control indicado y entregar el resultado de la fila. Para **Ir**, elegir un ordinal válido distinto del inicio visible. Para **Actualizar**, devolver primero un listado que conserve el plan. El oráculo comprueba la traza de llamadas, el rango y los controles, además del resultado consignado por fila.

**Restricciones.** Tamaño 1 impide una última página incompleta. Con una única ocurrencia el historial está vacío y la única acción de la matriz que dispara una consulta es Actualizar. Anterior requiere historial. Siguiente requiere el valor de continuación presente en primera e intermedia. Los botones deshabilitados y el salto al ordinal ya visible se comprueban en PAG01/PAG02. La matriz empieza con una página confirmada. La selección que carga la primera página se cubre en el modelo P3 y los casos dirigidos.

| Factor | Niveles |
| --- | --- |
| Tamaño | 1, 3, 100 |
| Posición | Primera, Intermedia, Final completa, Final parcial, Única |
| Historial | Vacío, Uno, Varios |
| Acción | Anterior, Siguiente, Ir, Actualizar |
| Resultado | Página, No disponible, Error técnico |

| ID | Tamaño | Posición | Historial | Acción | Resultado | Resultado esperado |
| --- | --- | --- | --- | --- | --- | --- |
| P2-01 | 1 | Primera | Vacío | Siguiente | Página | Confirma destino y guarda el origen |
| P2-02 | 1 | Intermedia | Uno | Anterior | No disponible | Limpia selección, página e historial |
| P2-03 | 1 | Final completa | Varios | Ir | Error técnico | Conserva página e historial, avisa |
| P2-04 | 3 | Primera | Uno | Actualizar | Error técnico | Conserva página e historial, avisa |
| P2-05 | 3 | Final parcial | Vacío | Ir | No disponible | Limpia selección, página e historial |
| P2-06 | 100 | Intermedia | Varios | Actualizar | Página | Recarga ordinal actual y conserva historial |
| P2-07 | 3 | Final completa | Uno | Anterior | Página | Confirma destino y retira ordinal del historial |
| P2-08 | 100 | Primera | Varios | Anterior | No disponible | Limpia selección, página e historial |
| P2-09 | 100 | Intermedia | Vacío | Siguiente | Error técnico | Conserva página e historial, avisa |
| P2-10 | 1 | Única | Vacío | Actualizar | No disponible | Limpia selección, página e historial |
| P2-11 | 100 | Final parcial | Uno | Ir | Página | Confirma salto y guarda el origen |
| P2-12 | 3 | Intermedia | Varios | Siguiente | No disponible | Limpia selección, página e historial |
| P2-13 | 3 | Final parcial | Varios | Anterior | Error técnico | Conserva página e historial, avisa |
| P2-14 | 100 | Final completa | Vacío | Actualizar | No disponible | Limpia selección, página e historial |
| P2-15 | 3 | Única | Vacío | Actualizar | Página | Recarga ordinal actual y conserva historial |
| P2-16 | 100 | Única | Vacío | Actualizar | Error técnico | Conserva página e historial, avisa |
| P2-17 | 1 | Primera | Vacío | Ir | Página | Confirma salto y guarda el origen |
| P2-18 | 1 | Primera | Uno | Siguiente | Página | Confirma destino y guarda el origen |
| P2-19 | 1 | Intermedia | Vacío | Ir | Página | Confirma salto y guarda el origen |
| P2-20 | 3 | Final parcial | Vacío | Actualizar | Página | Recarga ordinal actual y conserva historial |

| Factor A | Factor B | Pares factibles | Pares cubiertos |
| --- | --- | --- | --- |
| Tamaño | Posición | 14 | 14 |
| Tamaño | Historial | 9 | 9 |
| Tamaño | Acción | 12 | 12 |
| Tamaño | Resultado | 9 | 9 |
| Posición | Historial | 13 | 13 |
| Posición | Acción | 15 | 15 |
| Posición | Resultado | 15 | 15 |
| Historial | Acción | 11 | 11 |
| Historial | Resultado | 9 | 9 |
| Acción | Resultado | 12 | 12 |
| **Total** |  | 119 | 119 |

### P3 · Estados y errores

**Precondiciones y acción.** Preparar el estado previo con interacciones o respuestas anteriores. Apertura y Error de listado carecen de planes y usan la consulta inicial o su reintento. Listado vacío y Listado disponible se refrescan sin selección. Selección sin página tiene resúmenes propios y un plan seleccionado cuya primera página aún no ha sido confirmada. Página confirmada y Página anterior conservan una página del plan actual, siendo Página anterior el resultado conservado tras un error. Ejecutar la operación de la fila y entregar el resultado indicado. `Datos anteriores` identifica lo que puede conservarse ante un fallo.

**Restricciones.** Lista vacía es resultado de un listado o un refresco sin selección. Plan desaparecido solo se produce al refrescar con selección, cuando un listado satisfactorio ya carece de ese ID. No disponible y Argumento proceden de una operación que consulta la página de un plan seleccionado. Argumento significa aquí `IllegalArgumentException` del contrato, con entrada local admisible. La entrada local inválida se cubre en ORD01. Los errores técnico y de autorización pueden ocurrir en cualquiera de las operaciones. Los cruces de estado previo, selección y datos anteriores quedan determinados por la preparación descrita.

| Factor | Niveles |
| --- | --- |
| Operación | Listado, Página, Actualizar |
| Estado previo | Apertura, Error de listado, Listado vacío, Listado disponible, Selección sin página, Página confirmada, Página anterior |
| Selección | Sin plan, Con plan |
| Resultado | Datos, Lista vacía, Plan desaparecido, No disponible, Argumento, Error técnico, Denegación |
| Datos anteriores | Ninguno, Resúmenes, Página |

| ID | Operación | Estado previo | Selección | Resultado | Datos anteriores | Resultado esperado |
| --- | --- | --- | --- | --- | --- | --- |
| P3-01 | Listado | Apertura | Sin plan | Datos | Ninguno | Presenta lista sin selección automática |
| P3-02 | Página | Selección sin página | Con plan | Datos | Resúmenes | Aplica página; conserva historial si refresca |
| P3-03 | Actualizar | Listado disponible | Sin plan | Lista vacía | Resúmenes | Mensaje de vacío; sin página |
| P3-04 | Actualizar | Página confirmada | Con plan | Plan desaparecido | Página | Aviso genérico y limpieza del detalle |
| P3-05 | Página | Página anterior | Con plan | No disponible | Página | Aviso genérico y limpieza del detalle |
| P3-06 | Actualizar | Listado vacío | Sin plan | Error técnico | Ninguno | Mensaje genérico; sin datos anteriores |
| P3-07 | Listado | Error de listado | Sin plan | Denegación | Ninguno | Cierre común y limpieza |
| P3-08 | Página | Página confirmada | Con plan | Argumento | Página | Mensaje genérico; conserva página e historial |
| P3-09 | Actualizar | Selección sin página | Con plan | Denegación | Resúmenes | Cierre común y limpieza |
| P3-10 | Página | Selección sin página | Con plan | Error técnico | Resúmenes | Mensaje genérico; conserva resúmenes |
| P3-11 | Actualizar | Página anterior | Con plan | Datos | Página | Aplica página; conserva historial si refresca |
| P3-12 | Listado | Apertura | Sin plan | Lista vacía | Ninguno | Mensaje de vacío; sin página |
| P3-13 | Página | Página confirmada | Con plan | Denegación | Página | Cierre común y limpieza |
| P3-14 | Actualizar | Selección sin página | Con plan | No disponible | Resúmenes | Aviso genérico y limpieza del detalle |
| P3-15 | Actualizar | Selección sin página | Con plan | Argumento | Resúmenes | Mensaje genérico; conserva resúmenes |
| P3-16 | Listado | Apertura | Sin plan | Error técnico | Ninguno | Mensaje genérico; sin datos anteriores |
| P3-17 | Página | Página confirmada | Con plan | Error técnico | Página | Mensaje genérico; conserva página e historial |
| P3-18 | Actualizar | Selección sin página | Con plan | Plan desaparecido | Resúmenes | Aviso genérico y limpieza del detalle |
| P3-19 | Listado | Apertura | Sin plan | Denegación | Ninguno | Cierre común y limpieza |
| P3-20 | Listado | Error de listado | Sin plan | Datos | Ninguno | Presenta lista sin selección automática |
| P3-21 | Listado | Error de listado | Sin plan | Lista vacía | Ninguno | Mensaje de vacío; sin página |
| P3-22 | Listado | Error de listado | Sin plan | Error técnico | Ninguno | Mensaje genérico; sin datos anteriores |
| P3-23 | Página | Página confirmada | Con plan | Datos | Página | Aplica página; conserva historial si refresca |
| P3-24 | Página | Página confirmada | Con plan | No disponible | Página | Aviso genérico y limpieza del detalle |
| P3-25 | Página | Página anterior | Con plan | Argumento | Página | Mensaje genérico; conserva página e historial |
| P3-26 | Página | Página anterior | Con plan | Error técnico | Página | Mensaje genérico; conserva página e historial |
| P3-27 | Página | Página anterior | Con plan | Denegación | Página | Cierre común y limpieza |
| P3-28 | Actualizar | Listado vacío | Sin plan | Datos | Ninguno | Presenta lista sin selección automática |
| P3-29 | Actualizar | Listado vacío | Sin plan | Lista vacía | Ninguno | Mensaje de vacío; sin página |
| P3-30 | Actualizar | Listado vacío | Sin plan | Denegación | Ninguno | Cierre común y limpieza |
| P3-31 | Actualizar | Listado disponible | Sin plan | Datos | Resúmenes | Presenta lista sin selección automática |
| P3-32 | Actualizar | Listado disponible | Sin plan | Error técnico | Resúmenes | Mensaje genérico; conserva resúmenes |
| P3-33 | Actualizar | Listado disponible | Sin plan | Denegación | Resúmenes | Cierre común y limpieza |
| P3-34 | Actualizar | Página anterior | Con plan | Plan desaparecido | Página | Aviso genérico y limpieza del detalle |

| Factor A | Factor B | Pares factibles | Pares cubiertos |
| --- | --- | --- | --- |
| Operación | Estado previo | 10 | 10 |
| Operación | Selección | 4 | 4 |
| Operación | Resultado | 16 | 16 |
| Operación | Datos anteriores | 6 | 6 |
| Estado previo | Selección | 7 | 7 |
| Estado previo | Resultado | 34 | 34 |
| Estado previo | Datos anteriores | 7 | 7 |
| Selección | Resultado | 10 | 10 |
| Selección | Datos anteriores | 4 | 4 |
| Resultado | Datos anteriores | 17 | 17 |
| **Total** |  | 115 | 115 |

### P4 · Sesión y concurrencia

**Precondiciones y acción.** Retener una petición de página de A mediante una barrera. Para sesión Anterior, abrir B después de cerrar A, con otra instancia de `SesionUsuario` del mismo rol. Para Cerrada, permanecer en inicio sin sesión. Para activación Anterior con sesión Vigente, salir y reabrir sin cambiar de sesión. Una petición obsoleta en la activación actual se consigue cambiando de plan (con intención pendiente) o quitando la selección (sin intención pendiente). Completar la petición retenida con el resultado indicado y observar tarjeta, datos, callbacks y traza del contrato.

**Restricciones.** Una sesión anterior o cerrada implica activación anterior y petición obsoleta. Una activación anterior carece de intención pendiente y nunca publica datos. Una petición vigente no tiene intención posterior pendiente. Sí exige sesión y activación vigentes y una petición obsoleta. La denegación de una sesión vigente usa el cierre común incluso si su petición o activación es obsoleta. Los resultados ordinarios incluyen página presente, ausencia y fallo técnico.

| Factor | Niveles |
| --- | --- |
| Sesión | Vigente, Anterior, Cerrada |
| Activación | Actual, Anterior |
| Petición | Vigente, Obsoleta |
| Resultado | Datos, Vacío, Error técnico, Denegación |
| Pendiente | No, Sí |

| ID | Sesión | Activación | Petición | Resultado | Pendiente | Resultado esperado |
| --- | --- | --- | --- | --- | --- | --- |
| P4-01 | Vigente | Actual | Vigente | Datos | No | Presenta la página |
| P4-02 | Anterior | Anterior | Obsoleta | Vacío | No | Ignora; no cierra otra sesión |
| P4-03 | Vigente | Actual | Obsoleta | Error técnico | Sí | Descarta y ejecuta la última pendiente |
| P4-04 | Cerrada | Anterior | Obsoleta | Denegación | No | Ignora; no cierra otra sesión |
| P4-05 | Vigente | Actual | Vigente | Vacío | No | Limpia y avisa de plan no disponible |
| P4-06 | Vigente | Actual | Vigente | Denegación | No | Cierre común; no inicia pendientes |
| P4-07 | Vigente | Anterior | Obsoleta | Datos | No | Ignora; no afecta a la nueva activación |
| P4-08 | Anterior | Anterior | Obsoleta | Error técnico | No | Ignora; no cierra otra sesión |
| P4-09 | Vigente | Actual | Vigente | Error técnico | No | Presenta un error genérico |
| P4-10 | Vigente | Actual | Obsoleta | Datos | Sí | Descarta y ejecuta la última pendiente |
| P4-11 | Vigente | Actual | Obsoleta | Vacío | Sí | Descarta y ejecuta la última pendiente |
| P4-12 | Vigente | Actual | Obsoleta | Denegación | Sí | Cierre común; no inicia pendientes |
| P4-13 | Anterior | Anterior | Obsoleta | Datos | No | Ignora; no cierra otra sesión |
| P4-14 | Anterior | Anterior | Obsoleta | Denegación | No | Ignora; no cierra otra sesión |
| P4-15 | Cerrada | Anterior | Obsoleta | Datos | No | Ignora; no cierra otra sesión |
| P4-16 | Cerrada | Anterior | Obsoleta | Vacío | No | Ignora; no cierra otra sesión |
| P4-17 | Cerrada | Anterior | Obsoleta | Error técnico | No | Ignora; no cierra otra sesión |

| Factor A | Factor B | Pares factibles | Pares cubiertos |
| --- | --- | --- | --- |
| Sesión | Activación | 4 | 4 |
| Sesión | Petición | 4 | 4 |
| Sesión | Resultado | 12 | 12 |
| Sesión | Pendiente | 4 | 4 |
| Activación | Petición | 3 | 3 |
| Activación | Resultado | 8 | 8 |
| Activación | Pendiente | 3 | 3 |
| Petición | Resultado | 8 | 8 |
| Petición | Pendiente | 3 | 3 |
| Resultado | Pendiente | 8 | 8 |
| **Total** |  | 57 | 57 |

### Verificación matemática de los pares

Se generó el producto de niveles para calcular los conjuntos, se aplicaron las restricciones y se proyectaron las tuplas factibles en las diez parejas de factores de cada modelo. La selección de filas maximizó en cada paso los pares aún sin cubrir. Se volvió a proyectar la matriz seleccionada de forma independiente y se compararon conjuntos por pareja de columnas. La diferencia fue vacía para todos los modelos. El producto completo se usó solo para verificar la cobertura combinatoria del diseño.

| Modelo | Tuplas factibles | Filas seleccionadas | Pares cubiertos / factibles |
| --- | ---: | ---: | ---: |
| P1 | 42 | 19 | 72/72 |
| P2 | 327 | 20 | 119/119 |
| P3 | 49 | 34 | 115/115 |
| P4 | 24 | 17 | 57/57 |
| **Total** | | **90** | **363/363** |

La ejecución definitiva superó las **90 filas** y verificó el **100 % de los pares factibles**. La cobertura JaCoCo se recoge en el apartado 13.

## 5. Distribución de las pruebas automatizadas

| Clase o ámbito | Trazabilidad |
| --- | --- |
| `EstadoConsultaSeguimientoPacienteTest` | M01–M04. Entradas y salidas del estado de presentación sin Swing. |
| `VistaConsultaSeguimientoPacienteTest` | V01–V05 y P1. Contenido de tablas, formatos, selección por ID y supresión de eventos. V06 se comparte con el controlador para comprobar causas y efecto observable. |
| `ControladorConsultaSeguimientoPacienteTest` | PAG01–PAG03, ORD01–ORD02, ACT01–ACT03, ERR01–ERR04, CON01–CON06, CON08–CON10, P2–P4 y la parte dinámica de V06. Usar panel real, acciones públicas y un contrato controlado. |
| `NavegacionConsultaSeguimientoPacienteTest` | AUT01, AUT03 y NAV01–NAV02 en montajes del cliente. CON07 se ejecuta en `ControladorConsultaSeguimientoPacienteTest`. |
| `ConsultaSeguimientoPacienteClienteCu05IntegracionTest` | INT01–INT08, AUT02 y la comprobación de referencia NAV03 en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu05/`. |

Una invocación puede acreditar varios niveles. Las pruebas Pairwise identifican las filas por ID y usan `DatosCu05Cliente` para leer las matrices y contrastar los pares. El apartado 12 distingue las comprobaciones de diseño de las invocaciones JUnit.

## 6. Concurrencia determinista

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| CON01 | Panel real y contrato que señala entrada, cuenta trabajo y retiene la primera página | Fuera del EDT; actualización en EDT; una llamada activa | Abrir, seleccionar y retener P/1; solicitar Q | Nunca se llama al contrato en EDT. Las mutaciones Swing suceden en EDT. Q no entra hasta liberarse P. | Each-Use y concurrencia dirigida |
| CON02 | P/1 retenida, listado con Q y R | Sustitución; descarte; liberación | Seleccionar Q y R antes de liberar P | No se muestra P ni se llama a Q. Tras finalizar P se ejecuta R una vez y su página queda visible. | Each-Use y concurrencia dirigida |
| CON03 | Lectura de P retenida, lista visible | Deselección sin pendiente; recuperación | Quitar la selección, liberar respuesta tardía y seleccionar Q | La página sigue vacía tras completar P. Q inicia normalmente. | Each-Use y concurrencia dirigida |
| CON04 | Página P/4 confirmada; comenzar refresco con contrato bloqueado | Actualizaciones consecutivas; intención reemplazada | Pulsar Actualizar dos veces y liberar el primero | Solo se ejecuta la última intención pendiente después del primer trabajador; carga de listado y página por refresco, sin resultados intermedios obsoletos. | Each-Use y concurrencia dirigida |
| CON05 | P/1 retenida y un segundo plan pendiente | Volver; limpieza | Volver a área del paciente, comprobar limpieza, liberar el trabajo | Sin pintura, mensaje ni nueva lectura de la intención pendiente. Menú del paciente permanece visible. | Each-Use y concurrencia dirigida |
| CON06 | A1 con lectura retenida y A2 que puede listar por separado | Activación anterior; finalización fuera de orden | Salir, reabrir, obtener listado nuevo o mantener el trabajador nuevo en curso; completar A1 tarde | A1 no cambia A2 ni drena sus peticiones. El listado y selección vigentes se conservan. | Each-Use y concurrencia dirigida |
| CON07 | Sesión A, lectura de P retenida. B usa otro contrato y el mismo rol | Cierre durante consulta; nuevo paciente; datos tardíos | Cerrar, esperar revocación, abrir B y cargar su listado; liberar A | Solo se ven datos de B. El contrato de A no se reutiliza. No se repinta la tarjeta anterior. | Each-Use y concurrencia dirigida |
| CON08 | Sesión A válida al arrancar, trabajador controlado | Petición vigente; obsoleta por selección; activación anterior con misma sesión | Devolver SecurityException en cada variante; para obsoleta encolar Q; para activación anterior reabrir antes de liberar | Se notifica una vez el cierre común para A, false; desaparecen datos y no se ejecuta la intención pendiente de A. | Each-Use y concurrencia dirigida |
| CON09 | Lectura A retenida, tras cerrar A hay nueva sesión B o inicio sin sesión | Sesión anterior; sesión cerrada | Completar A con SecurityException | Ninguna revocación de B ni cierre extra; no se muestra el error anterior. | Each-Use y concurrencia dirigida |
| CON10 | Dos activaciones con respuesta controlada, presenta primero la nueva | Página; vacío; error obsoleto | Completar la anterior con cada resultado ordinario | No aparecen filas, mensajes ni cambios de habilitación de la activación anterior. | Each-Use y concurrencia dirigida |

- Usar las convenciones de CU01 y CU02: fijar con `CountDownLatch` la entrada y liberación del trabajador y observar cada llamada con una cola o contador. Provocar las acciones en EDT mediante `invokeAndWait` desde el hilo de prueba. Observar los cambios de tabla, mensaje o tarjeta con listeners o un testigo de EDT.
- En CON01–CON04 comprobar que la llamada posterior empieza después de la salida efectiva de la primera mediante el registro ordenado de entrada y salida. Correlacionar cada operación por sesión, plan y ordinal. En las reaperturas, retener selectivamente el primer contexto y admitir la ejecución normal del segundo.
- Los plazos máximos son salvaguardas frente a bloqueo. Liberar barreras en `finally`, cerrar los ejecutores y la composición, y completar la cola del EDT sin usar `Thread.sleep`. Una comprobación aislada del número de llamadas inmediatamente después del gesto no demuestra que otro trabajador haya sido descartado.

## 7. Integración automatizada con servidor real

Usar la composición real `enMemoriaConSeguimientoPeriodico` y enlazar `flujo::consultaSeguimientoPaciente` en las factorías del cliente. Mantener el servicio, adaptador y repositorios reales. Para retener una lectura al probar cambios de sesión, envolver el contrato para delegar la consulta real y retener su respuesta después de obtenerla. Esto delimita qué instantánea devuelve A y permite que B use su referencia real de forma independiente.

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| INT01 | Paciente A dado de alta; CU07 registra P; cliente con proveedor real | Sesión A y P con metadatos conocidos | Abrir Seguimientos y seleccionar P | Listado propio sin selección automática; al elegir P aparecen el ordinal 1 y las fechas y campos reales; coincide la referencia del enlace de NAV03. | Integración |
| INT02 | Factoría servidor configurada a 2; P tiene 5 ocurrencias | Ordinales de páginas 1, 3 y 5 | Navegar Siguiente, Siguiente y Anterior | Rangos 1–2, 3–4 y 5–5; Anterior retorna a 3–4. Siguiente al final está desactivado. | Integración y límites |
| INT03 | Reloj clínico controlado, plan de CU07, agenda disponible y profesional CU10 autorizado | Una ocurrencia y dos huecos | Observar antes y después de emisión, asignación, reprogramación y realización; actualizar entre pasos | Primero sin solicitud, después pendiente, citada con cita vigente y fecha nueva tras reprogramar. Finalmente realizada con fecha acreditada y sin cita vigente. La fecha teórica se mantiene. | Integración y transiciones |
| INT04 | A tiene P/Q, B tiene R, C carece de planes | Tres sesiones de paciente | Abrir y consultar en cada sesión | A solo ve P/Q, B solo R y C el mensaje de vacío. Los resúmenes y detalles previos se limpian entre accesos. | Integración y aislamiento |
| INT05 | Respuesta real de A retenida mediante envoltorio del contrato | Cierre de A, acceso y lectura válida de B | Completar primero la consulta de B y entregar después la respuesta de A | El detalle y el listado de B permanecen. La referencia de A ya no admite nuevas operaciones. | Integración concurrente |
| INT06 | A en la pantalla, sesión revocada en ServicioSesiones | Referencia revocada y acción Actualizar | Actualizar con el contrato real | SecurityException desencadena cierre común, limpieza y retorno al inicio con aviso genérico. | Integración de seguridad |
| INT07 | Respuesta de A retenida; sesión todavía activa | Salida y reapertura de Seguimientos en la misma sesión | Volver, reabrir, obtener listado nuevo y liberar el resultado retenido | Nueva tarjeta sin selección automática; la respuesta anterior carece de efectos sobre el contenido y el trabajo de la nueva activación. | Integración concurrente |
| INT08 | Factorías anterior, específica CU05 y ampliada con CU01/CU02/CU05 | Mismas operaciones autenticadas según configuración | Crear cada montaje, iniciar sesión y recorrer los accesos disponibles | El anterior conserva sus entradas; las dos vías CU05 abren Seguimientos; la ampliada conserva Citas y Notificaciones. Cerrar sesión se realiza por una vía común. | Integración y compatibilidad |

## 8. Recorridos manuales confirmados

La ingeniera responsable confirmó como superados **MAN01–MAN09 el 08/12/2026**. La aceptación corresponde a su ejecución humana. La última columna conserva la evidencia prevista en el diseño. Este documento registra la confirmación recibida.

| ID | Precondiciones | Entradas | Pasos | Resultado esperado | Evidencia prevista · técnica manual |
| --- | --- | --- | --- | --- | --- |
| MAN01 | Aplicación iniciada en la vista común | Sesiones sintéticas A y médica | Abrir A y comprobar el botón. Cerrar, abrir la sesión médica y comprobar su menú | Seguimientos aparece solo en el área del paciente con contrato | Capturas de ambos menús |
| MAN02 | Paciente A en el menú | A1 y A2 del mismo código con periodicidades distintas | Abrir Seguimientos y alternar filas | Resúmenes con código, inicio, frecuencia y total. Entrada sin plan seleccionado e identidad propia de cada fila al seleccionarla | Capturas del listado y de la selección |
| MAN03 | Plan A1 seleccionado | Dos primeras páginas con realización, cita y pendiente | Leer las filas y tomar nota de etiquetas y formatos | Fechas teóricas diferenciadas, cita con hora y estado, realización acreditada, opcionales ausentes neutros | Capturas de las filas representativas |
| MAN04 | A1, cinco ocurrencias y máximo dos | Siguiente, Anterior e Ir al 5 | Avanzar al rango 3–4, saltar a 5 y volver | Última de una fila y Siguiente deshabilitado. Anterior tras salto vuelve a 3–4 | Capturas de rangos y botones |
| MAN05 | A1 y una página visible | Espacios, letra, 1.5, 0, 6, 2147483648 | Probar Ir con cada variante | Mensaje de rango admitido y misma página visible | Captura del error y tabla antes/después |
| MAN06 | A1 en un ordinal confirmado | Acción de demo que reprograma la cita de la segunda ocurrencia | Registrar el cambio sintético en el servidor y pulsar Actualizar | La fecha de la cita cambia, el ordinal actual, la fecha teórica y el historial se conservan | Capturas antes/después y traza del montaje |
| MAN07 | Paciente C en su área | Sin prescripciones | Abrir Seguimientos | Aviso de vacío, sin detalle y Actualizar operativo | Captura de vacío y controles |
| MAN08 | A en Seguimientos | Volver, reabrir y Cerrar sesión | Volver desde una consulta, entrar otra vez y cerrar | Retorna al menú; nueva entrada limpia y sin selección; cierre común vuelve al inicio | Secuencia de capturas |
| MAN09 | A y B tienen planes diferenciables | Referencias sintéticas A y B | Consultar A, cerrar y abrir B | B solo ve B1. El listado y detalle de A desaparecen | Capturas de ambos listados, sin credenciales |

## 9. Demostración gráfica

El lanzador `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu05/DemoConsultaSeguimientoPacienteCu05.java` arranca Swing en el EDT. Usa autenticación externa sintética, `ServicioSesiones`, los servicios reales de CU07, CU13, CU10 y CU05 y sus repositorios compartidos. El cliente recibe el contrato mediante `flujo::consultaSeguimientoPaciente`. El reloj clínico se fija al 05/03/2026 a las 08:00, hora de Madrid, al terminar la preparación. El máximo de la demo es de **dos ocurrencias** por página.

| Datos sintéticos | Montaje ejecutable |
| --- | --- |
| A1 | Código RX-DEMO, inicio 03/03/2026, intervalo diario, cinco ocurrencias. CU07 emite las solicitudes 1–3. CU10 registra la realización de la primera el 03/03/2026 a las 09:05 y CU13 asigna a la segunda una cita el 06/03/2026 a las 10:00. La tercera queda pendiente. La cuarta y la quinta carecen de solicitud. |
| A2 | Mismo código RX-DEMO, intervalo de dos semanas, cuatro ocurrencias. Selección independiente de A1. |
| B1 | Código ECO-DEMO, periodicidad mensual y un plan distinto de los de A. |
| C | Paciente registrado y sin prescripciones. |
| Recorrido de actualización | El menú **Demostración → Reprogramar cita de A1, ordinal 2** usa CU13 para mover la cita al 07/03/2026 a las 11:00 y registra el cambio en consola. El usuario pulsa **Actualizar** en CU05 para consultar la nueva fecha. |

Los perfiles de paciente son `CU05-A`, `CU05-B` y `CU05-C`. El perfil `CU05-MEDICO` permite comprobar el menú por rol. La clave sintética común es `cu05-demo`. La composición se cierra al cerrar la ventana.

Comandos verificados en PowerShell desde la raíz, con Java 21 en `JAVA_HOME`:

```powershell
mvn -pl servidor -am clean test-compile
$cp = 'servidor\target\test-classes;servidor\target\classes;cliente\target\classes;contratos\target\classes'
& "$env:JAVA_HOME\bin\java.exe" '-Djava.awt.headless=false' -cp $cp es.uclm.esi.iso2.integracion.cu05.DemoConsultaSeguimientoPacienteCu05
```

## 10. Dobles, hallazgos y riesgos

- **Dobles de prueba.** Contrato de consulta en guion con DTO, excepciones, contador y barreras para las pruebas unitarias. SSO sintético, reloj clínico y reloj monotónico controlados, catálogo local y observadores de apertura, revocación y finalización. En integración, el envoltorio de concurrencia delega en el CU05 real. Ningún doble pertenece a producción.
- **ERR03 · gravedad baja.** El diseño detectó que `ENTRADA_INVALIDA` sustituía la fase de error de actualización y ocultaba el aviso de vigencia mientras seguía visible la página anterior. La prueba `entradaInvalidaNoOcultaAvisoDeDatosAnteriores` reprodujo el fallo. En `e08157a` se añadió `paginaSinActualizar`, independiente de la fase. El aviso acompaña al mensaje de ordinal inválido hasta que se confirma una página o se descarta la anterior.
- **ERR04 · gravedad baja.** El diseño detectó que el error de salto directo sin página confirmada recomendaba **Actualizar**, que consulta el ordinal 1. La prueba `recuperacionDeSaltoOrientaAlOrdinalFallido` reprodujo el fallo. En `e08157a` el mensaje pasó a indicar **Ir** para repetir el salto. La selección, el historial y la semántica de **Actualizar** se conservan.
- **Verificación del cierre.** La ejecución inicial registró dos fallos, uno por cada defecto. Después de `e08157a` pasaron las dos pruebas originales con sus expectativas intactas y la regresión definitiva terminó sin fallos.
- **Riesgos residuales.** Una intención en espera depende de que termine el trabajo activo de su activación. CON01–CON06 verifican este comportamiento. El rendimiento con listados extensos y la legibilidad a distintos tamaños de ventana quedan fuera de las mediciones de la regresión.

## 11. Trazabilidad y criterios de aceptación

| RF05 · CU05 cliente | Elemento aprobado | Evidencia prevista |
| --- | --- | --- |
| Consultar prescripciones propias y su periodicidad | consultarSeguimientos, SeguimientoPacienteDto, UnidadPeriodicidadDto | M01–M03, V01–V03, ACT01, P1/P3, INT01/INT04, MAN01/MAN02/MAN07 |
| Consultar ocurrencias por ordinal | consultarOcurrencias, PaginaOcurrenciasSeguimientoDto, OcurrenciaSeguimientoDto | M04, PAG01–PAG03, ORD01–ORD02, P2/P3, INT02, MAN03–MAN05 |
| Mostrar relaciones y actualizar | SolicitudSeguimientoDto, CitaPacienteDto, opcionales de ocurrencia | V04–V06, ACT01–ACT03, ERR01–ERR04, P1/P3, INT03, MAN03/MAN06 |
| Proteger sesión, datos y navegación | Adaptación MVC, sesión común y activaciones | AUT01–AUT03, NAV01–NAV03, CON01–CON10, P4, INT04–INT08, MAN01/MAN08/MAN09 |

- Ejecutar al menos un caso por nivel Each-Use y por fila Pairwise. Verificar las llamadas al contrato, la corrección de datos, etiquetas, rangos, controles y limpieza. Los conjuntos Pairwise deben conservar los **363/363 pares factibles**.
- Acreditar las pruebas unitarias, la integración con servidor real, las carreras deterministas y los nueve recorridos manuales. Registrar la regresión Java 21 y los resultados de Surefire, JaCoCo y calidad según la política del proyecto.
- El diseño contiene **28 casos dirigidos, 90 filas Pairwise, 10 casos de concurrencia, 8 escenarios de integración y 9 manuales**, para **145 comprobaciones únicas**. Los 10 casos CON también contribuyen a Each-Use. La coincidencia de cobertura entre familias puede compartir montaje.

## 12. Resultados definitivos y regresión

Se ejercitaron los **147 niveles** de las **38 características Each-Use**. Se superaron los **28 casos dirigidos**, las **90 filas Pairwise**, los **10 casos de concurrencia** y los **8 escenarios de integración**, para un total de **136 comprobaciones automatizadas**. Los nueve recorridos confirmados por la ingeniera completan las **145 comprobaciones únicas de diseño**.

| Modelo | Filas superadas | Pares factibles cubiertos |
| --- | ---: | ---: |
| P1 | 19/19 | 72/72 |
| P2 | 20/20 | 119/119 |
| P3 | 34/34 | 115/115 |
| P4 | 17/17 | 57/57 |
| **Total** | **90/90** | **363/363 (100 %)** |

La auditoría final ejecutó con Java 21 el siguiente comando. El resultado fue **BUILD SUCCESS en 2 min 21 s**, con los controles JaCoCo superados.

```powershell
mvn "-Djava.awt.headless=true" clean verify
```

| Módulo | Ejecuciones | Fallos | Errores | Omisiones | Nuevas de CU05 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Cliente | 1315 | 0 | 0 | 0 | 164 |
| Servidor | 1810 | 0 | 0 | 0 | 13 |
| **Total** | **3125** | **0** | **0** | **0** | **177** |

Las 177 ejecuciones nuevas proceden de las suites JUnit. El lanzador gráfico queda fuera de este recuento.

## 13. Cobertura JaCoCo

| Ámbito | Líneas | Ramas |
| --- | ---: | ---: |
| Modelo CU05 | 95,00 % | 85,71 % |
| Vista CU05 | 98,01 % | 86,11 % |
| Controlador CU05 | 95,43 % | 89,06 % |
| Cliente global | 94,51 % | 82,20 % |
| Servidor global | 96,07 % | 88,51 % |

Ambos módulos superaron los mínimos del **75 % de líneas** y **65 % de ramas** y el objetivo de líneas superior al **80 %**.

## 14. Duplicación CPD

Medición local con Maven PMD Plugin **3.26.0**, PMD CPD **7.7.0** y umbral de **100 tokens**. El análisis se ejecutó por módulo sobre Java productivo. Las duplicaciones entre módulos y las métricas de SonarQube quedan fuera de esta medición.

| Módulo | Líneas duplicadas / analizadas | Duplicación por líneas | Tokens duplicados / analizados | Duplicación por tokens |
| --- | ---: | ---: | ---: | ---: |
| Contratos | 0/777 | 0,0000 % | 0/1894 | 0,0000 % |
| Cliente | 104/10170 | 1,0226 % | 568/59208 | 0,9593 % |
| Servidor | 0/5342 | 0,0000 % | 0/27750 | 0,0000 % |
| **Global ponderado** | **104/16289** | **0,6385 %** | **568/88852** | **0,6393 %** |

Los dos bloques detectados ya existían en `10aa4a3`. CU05 añadió cero bloques. Se cumplió el objetivo de duplicación inferior al **3 %**.

## 15. Versiones del reactor

| Artefacto o referencia | Versión |
| --- | --- |
| Padre | `0.5.0-SNAPSHOT` |
| Contratos | `0.8.0-SNAPSHOT` |
| Servidor | `1.8.0-SNAPSHOT` |
| Cliente | `1.15.0-SNAPSHOT` |
| Dependencia del servidor hacia cliente, alcance `test` | `1.15.0-SNAPSHOT` |
