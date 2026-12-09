# CU05 · RF05 · Diseño de pruebas del servidor

**Proyecto ISO26-ISO2-3C1.03 · Paciente · Construcción, iteración 5 · Release v0.5.0**

**Issues #12 y #141 · Rama `feature/CU05-servidor` · Base revisada `9ab4a40`**

**Estado de todos los casos: diseñados, pendientes de implementación y ejecución.**

## 1. Objetivo, alcance y fuentes

Verificar que el paciente obtiene sus prescripciones de CU07 y páginas ordinales con fechas teóricas y relaciones operativas verificables. Los oráculos proceden de RF05, de los contratos compartidos y del diseño aprobado. Las revisiones son ocurrencias de CU07. Las pruebas cubren Java 21, sesiones, DTO, repositorios en memoria y la integración real con CU07, CU13 y CU10 en una JVM. El alcance se limita al servidor y los contratos. La compilación previa es una referencia de partida.

Se revisaron los seis tipos compartidos, el servicio y adaptador CU05, `ServicioSesiones`, los repositorios de prescripciones, solicitudes, citas y realizaciones, `ServicioSeguimientoPeriodico`, `OperacionesCitas` y `ComposicionCitasAdministrativas`. Se siguen las convenciones de CU01, CU07 y CU10 y las decisiones D-004, D-005, D-0012, D-0013 y D-0014. [Diseño de CU05](../diagramas/CU05-diseno-servidor.puml) · [Decisiones](../../DECISIONS.md) · [CU01](CU01-casos-prueba.md) · [CU07](CU07-casos-prueba.md) · [CU10](CU10-casos-prueba.md).

### Preparación y oráculos comunes

- A y B son pacientes distintos. P pertenece a A y Q a B. TC es un código de prueba válido. S identifica una solicitud periódica. MAX y MIN representan los extremos de `int`.
- Usar datos base válidos salvo indicación expresa. Abrir sesiones reales a través del SSO de prueba y utilizar un reloj clínico de Europe/Madrid para CU07 y una fuente monotónica independiente para las sesiones.
- Los DTO rechazan referencias internas nulas mediante su precondición de no nulidad cuando corresponda. En el contrato de consulta los argumentos inválidos producen `IllegalArgumentException` después de la admisión del paciente.
- La fecha teórica representa la recurrencia prevista. Cada estado de solicitud se compara con su constante de dominio. Los datos dudosos se omiten. Cuando se emita diagnóstico, verificar que no contenga datos personales, referencias de sesión ni textos clínicos.
- Para detectar escrituras, comparar los campos completos y las llamadas a los almacenes. La igualdad de entidades por identificador es insuficiente.
- Cada fila cuenta como caso de diseño. Las variantes de una fila se parametrizarán y la cantidad de invocaciones JUnit se contará al implementar.

## 2. Each-Use · Características, particiones y límites

**23 características y 140 niveles de cobertura.** Se cuentan clases y límites por bloque. Una clase aplicada a varios campos dentro de la misma fila cuenta una vez. Por ejemplo, EU-A02 cubre tres clases y prevé nueve invocaciones. Los recorridos y fixtures de control de una fila se conservan como variantes del mismo caso.

| Bloque | Niveles |
| --- | --- |
| A | 41 |
| B | 15 |
| C | 6 |
| D | 24 |
| E | 5 |
| F | 10 |
| G | 18 |
| H | 8 |
| I | 7 |
| J | 6 |

| Característica | Casos que ejercitan sus particiones y límites |
| --- | --- |
| Identificadores y códigos DTO | EU-A01, EU-A02 |
| Fechas y unidad DTO | EU-A03 |
| Cantidades y ordinal DTO | EU-A04, EU-A05 |
| Contenedores y estado DTO | EU-A06, EU-A07 |
| Colección de página y límites DTO | EU-A08, EU-A09, EU-A10, EU-A11 |
| Coherencia de la proyección DTO | EU-A12, EU-A13, EU-A14, EU-A15 |
| Admisión del paciente | EU-B01, EU-B02, EU-B03, EU-B04, EU-B05, EU-B06, EU-B07 |
| Precedencia de la autorización | EU-B08 |
| Propiedad y cantidad de prescripciones | EU-C01 |
| Orden y resultado de listado | EU-C02 |
| Bordes y posición de página | EU-D01, EU-D02, EU-D03, EU-D04, EU-D05 |
| Entrada y ocultación de planes | EU-D06, EU-D07 |
| Tamaño del plan y límite entero | EU-D08 |
| Periodicidad, calendario e intervalo | EU-E01, EU-E02, EU-E03, EU-E04 |
| Emisión y estado de solicitud | EU-F01 |
| Identidad y validez de solicitud | EU-F02 |
| Estados y ciclo de cita | EU-G01, EU-G02 |
| Titularidad y cardinalidad de cita | EU-G03, EU-G04 |
| Existencia y coincidencia de realización | EU-H01, EU-H02, EU-H03 |
| Captura y vigencia durante cambios | CON01–CON05 |
| Revocación tras la admisión | CON06 |
| Ausencia de mutaciones | CON07 |
| Repositorios, regla compartida y montaje | EU-J01, EU-J02, INT08 |

### A. DTO y contratos

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-A01 | Prescripción y solicitud válidas | IDs P/S y código TC | Construir ambos DTO | Conservan cada valor. | Each-Use | Identificadores y códigos DTO |
| EU-A02 | Resto del DTO válido | null, cadena vacía o blancos, por separado en idPrescripcion, codigoTipoPrueba e idSolicitud | Construir el DTO afectado | IllegalArgumentException en las nueve variantes. | Each-Use | Identificadores y códigos DTO |
| EU-A03 | Resto de campos válidos | fechaInicio, fechaTeorica o unidad a null, individualmente | Construir el DTO afectado | NullPointerException en cada variante. | Each-Use | Fechas y unidad DTO |
| EU-A04 | DTO con resto válido | 1 en intervalo, cantidad y ordinal | Construir resumen y ocurrencia | Acepta el mínimo. | Each-Use | Cantidades y ordinal DTO |
| EU-A05 | DTO con resto válido | 0 y −1 en intervalo, cantidad u ordinal, individualmente | Construir el DTO afectado | IllegalArgumentException en cada variante. | Each-Use | Cantidades y ordinal DTO |
| EU-A06 | Ocurrencia sin datos operativos | Tres Optional.empty() y OptionalInt.empty() para página final | Construir ocurrencia y página | Devuelve los contenedores vacíos. | Each-Use | Contenedores y estado DTO |
| EU-A07 | DTO con resto válido | null por separado en cada Optional, OptionalInt, lista o estado de solicitud | Construir el DTO afectado | NullPointerException en cada variante. | Each-Use | Contenedores y estado DTO |
| EU-A08 | Lista mutable con ordinales 4 y 5 | Siguiente 6 | Construir; mutar origen e intentar mutar resultado | Conserva 4 y 5; la lista expuesta rechaza modificación. | Each-Use | Colección de página y límites DTO |
| EU-A09 | Lista preparada | Lista vacía, con elemento null, repetido 4/4, salto 4/6 o descenso 5/4 | Construir página | NullPointerException para elemento null; IllegalArgumentException en los demás casos. | Each-Use | Colección de página y límites DTO |
| EU-A10 | Página de 4 y 5 | Siguiente 5, 7 o 0 | Construir página | IllegalArgumentException en cada variante. | Each-Use | Colección de página y límites DTO |
| EU-A11 | Últimos ordinales representables | MAX−1/MAX con siguiente vacío; MAX con siguiente MIN o 1 | Construir las tres variantes | Acepta el final válido; rechaza las continuaciones desbordadas. | Each-Use | Colección de página y límites DTO |
| EU-A12 | Solicitud CITADA o REALIZADA según variante | CITADA con cada cita vigente; REALIZADA con fecha y sin cita; REALIZADA sin evidencia | Construir las ocurrencias | Acepta las tres citas vigentes y ambas proyecciones de realización. | Each-Use | Coherencia de la proyección DTO |
| EU-A13 | Ocurrencia con fecha teórica válida | Cita sin solicitud, con solicitud pendiente o realizada, o cita CANCELADA/REALIZADA con CITADA | Construir por separado | IllegalArgumentException. | Each-Use | Coherencia de la proyección DTO |
| EU-A14 | Ocurrencia con fecha teórica válida | Fecha de realización con solicitud ausente, pendiente o citada; fecha junto con cita vigente | Construir por separado | IllegalArgumentException. | Each-Use | Coherencia de la proyección DTO |
| EU-A15 | Cita PROGRAMADA y solicitud CITADA | ID o código null/vacío/blanco; fecha null; estado null, individualmente | Construir la ocurrencia con el DTO de cita | IllegalArgumentException. | Each-Use | Coherencia de la proyección DTO |

### B. Autorización

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-B01 | SSO de prueba y sesión real | Paciente A válido y plan P propio | Invocar listado y página | Devuelve exclusivamente datos de A. | Each-Use | Admisión del paciente |
| EU-B02 | Sin sesión utilizable | Referencia null, mal formada o desconocida de formato válido | Invocar ambas operaciones | SecurityException; ninguna lectura de repositorio. | Each-Use | Admisión del paciente |
| EU-B03 | Reloj monotónico controlado | Un nanosegundo antes del límite de inactividad y exactamente en el límite, con sesiones independientes | Invocar listado | Admite antes; deniega en el límite sin lectura. | Each-Use | Admisión del paciente |
| EU-B04 | Sesiones equivalentes activas periódicamente | Un nanosegundo antes del límite absoluto y exactamente en el límite | Invocar página | Admite antes; deniega en el límite pese a actividad reciente. | Each-Use | Admisión del paciente |
| EU-B05 | Sesión abierta y cerrada | Referencia revocada y página válida | Invocar página | SecurityException; ninguna lectura. | Each-Use | Admisión del paciente |
| EU-B06 | Sesiones reales con SSO de prueba | Médico, administrativo y administrador | Invocar ambas operaciones por rol | SecurityException; ninguna lectura. | Each-Use | Admisión del paciente |
| EU-B07 | A tiene plan y sesión; CU12 da de baja a A | Referencia aún vigente | Invocar listado y página | Conserva acceso a sus planes según la política aprobada. | Each-Use | Admisión del paciente |
| EU-B08 | Repositorio que detecta accesos | Sesión revocada o rol incorrecto, ID null y ordinal 0 | Invocar página | SecurityException precede a IllegalArgumentException; cero lecturas. | Each-Use | Precedencia de la autorización |

### C. Listado

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-C01 | Cada conjunto en su repositorio real | Vacío; un plan propio; varios propios; solo ajenos; propios y ajenos | Listar como A en cada conjunto | Devuelve exactamente los IDs propios; vacío en el primer y cuarto conjunto. | Each-Use | Propiedad y cantidad de prescripciones |
| EU-C02 | Planes A3 y A1 del mismo tipo y fecha; A2 más antiguo; B1 ajeno; inserción en orden mezclado | DNI autenticado A | Listar e intentar añadir una fila | Orden A2, A1, A3; datos completos del resumen; lista inmutable. | Each-Use | Orden y resultado de listado |

### D. Paginación

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-D01 | Plan de 9, tamaño 3 | Ordinales 1, 4 y 7 | Consultar cada página | 1–3 con siguiente 4; 4–6 con siguiente 7; 7–9 sin siguiente. | Each-Use | Bordes y posición de página |
| EU-D02 | Plan de 8, tamaño 3 | Ordinal 7; ordinal 2 | Consultar cada página | 7–8 sin siguiente; 2–4 con siguiente 5. | Each-Use | Bordes y posición de página |
| EU-D03 | Plan de una ocurrencia y plan de tres | Tamaño 1; ordinal 1 en ambos y ordinal 3 en el segundo | Consultar páginas | Una fila; continuación 2 solo en la primera del plan de tres. | Each-Use | Bordes y posición de página |
| EU-D04 | Factoría predeterminada con plan de 101 | Ordinales 1 y 101 | Consultar páginas | 100 filas con siguiente 101, después una fila sin siguiente. | Each-Use | Bordes y posición de página |
| EU-D05 | Composición real con máximo configurable | Tamaño 0 o −1 | Construir por variante | IllegalArgumentException. | Each-Use | Bordes y posición de página |
| EU-D06 | Paciente A válido, plan propio P de 3 | ID null, vacío o blanco; ordinal 0 o −1; P con ordinal 4, por separado | Consultar página | IllegalArgumentException; los argumentos básicos se rechazan antes de buscar. | Each-Use | Entrada y ocultación de planes |
| EU-D07 | Paciente A válido; Q ajeno de una ocurrencia | Q desde 1 o 2, e ID desconocido desde 1 | Consultar página | Optional.empty() idéntico y cero lecturas operativas. | Each-Use | Entrada y ocultación de planes |
| EU-D08 | Plan diario válido de MAX ocurrencias, máximo 100 | Inicio de plan, MAX−100 y MAX | Consultar páginas y contar búsquedas por ID | 100, 100 y 1 filas; siguiente 101, MAX y vacío; búsquedas limitadas a las filas, sin desbordamiento ni calendario completo. | Each-Use | Tamaño del plan y límite entero |

### E. Periodicidad

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-E01 | Plan diario desde 2026-02-27, intervalo 2, tres ocurrencias | Ordinales 1 a 3; reloj clínico el 1 de marzo | Consultar página | 27 feb, 1 y 3 mar; están presentes pasado, hoy y futuro. | Each-Use | Periodicidad, calendario e intervalo |
| EU-E02 | Plan semanal desde 2026-12-28, intervalo 2, tres ocurrencias | Ordinales 1 a 3 | Consultar página | 28 dic, 11 y 25 ene de 2027. | Each-Use | Periodicidad, calendario e intervalo |
| EU-E03 | Planes de tres meses desde 31 de enero, intervalo 1 | 2023 y 2024 | Consultar páginas | 31 ene, 28 o 29 feb, 31 mar, respectivamente. | Each-Use | Periodicidad, calendario e intervalo |
| EU-E04 | Plan mensual desde 2024-01-31, intervalo 2, tres ocurrencias | Ordinales 1 a 3 | Consultar página | 31 ene, 31 mar y 31 may. | Each-Use | Periodicidad, calendario e intervalo |

### F. Solicitudes

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-F01 | Mismo plan en cuatro instantáneas de prueba coherentes | Ausente, PENDIENTE_CITACION, CITADA, REALIZADA | Consultar página en cada instantánea | Fecha teórica estable; solicitud vacía o estado exacto. Los componentes dependientes siguen sus oráculos. | Each-Use | Emisión y estado de solicitud |
| EU-F02 | Entrada bajo clave periódica esperada | Cambiar por separado DNI, tipo, médico, ID devuelto o estado a desconocido/null | Consultar página | Solo fecha teórica; aviso de omisión sin datos sensibles si se detectó la anomalía. | Each-Use | Identidad y validez de solicitud |

### G. Citas

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-G01 | Cadena real o estados sembrados coherentes | Solicitud pendiente sin cita; CITADA con cada estado vigente; pendiente con CANCELADA; REALIZADA con cita realizada | Consultar página en cada variante | Solo los tres estados vigentes muestran cita; los otros conservan solicitud y calendario. | Each-Use | Estados y ciclo de cita |
| EU-G02 | Plan citado en CU13 | Fecha original, nuevo hueco, cancelación y nueva cita | Consultar tras cada mutación | Reprogramación conserva ID y cambia fecha; cancelación oculta la cita; recitación devuelve ID nuevo. | Each-Use | Estados y ciclo de cita |
| EU-G03 | Solicitud propia CITADA | Cita de otro paciente, de otra solicitud, de otro tipo o dos citas propias no canceladas, por separado | Consultar página | Conserva solicitud; omite cita y realización dudosas. | Each-Use | Titularidad y cardinalidad de cita |
| EU-G04 | Solicitud propia en estado indicado | CITADA sin cita o con cita REALIZADA; REALIZADA con cita CONFIRMADA; pendiente con cita PROGRAMADA | Consultar página por variante | Conserva solicitud y fecha teórica; omite cita y realización. | Each-Use | Titularidad y cardinalidad de cita |

### H. Realizaciones

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-H01 | Solicitud y cita REALIZADA | Prueba válida; prueba válida con médico realizador distinto del prescriptor | Consultar página por variante | Fecha exacta de CU10; cita vigente vacía; conserva solicitud. | Each-Use | Existencia y coincidencia de realización |
| EU-H02 | Solicitud y cita REALIZADA | Sin prueba; prueba con DNI, ID de cita, ID de solicitud o código incorrecto, uno cada vez | Consultar página | Sin fecha de realización; conserva la solicitud REALIZADA. | Each-Use | Existencia y coincidencia de realización |
| EU-H03 | Prueba histórica del mismo paciente | Coinciden fecha y tipo, pero faltan identificadores de vínculo | Consultar página | Realización vacía; se mantiene lo verificable de la ocurrencia. | Each-Use | Existencia y coincidencia de realización |

### I. Concurrencia e inmutabilidad

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| CON01–CON05 | Flujo real con barreras controladas | Generación, asignación, reprogramación, cancelación o realización | Ejecutar los casos CON01 a CON05 | La página sigue los oráculos de la sección de concurrencia; las cinco variantes se imputan a esos casos. | Referencia | Captura y vigencia durante cambios |
| CON06 | Sesión recién admitida y lectura detenida | Revocación durante la llamada | Ejecutar CON06 | Termina la llamada admitida; la siguiente se rechaza. | Referencia | Revocación tras la admisión |
| CON07 | Plan con datos operativos y control de escrituras | Dos consultas sobre el mismo estado | Ejecutar CON07 | Igualdad completa de estado de negocio y cero escrituras. | Referencia | Ausencia de mutaciones |

### J. Repositorios, IDs y composición

| ID | Precondiciones | Entradas o partición | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| EU-J01 | Repositorios reales con registros propios y ajenos y cita legada | Filtro por DNI y conjunto de IDs, incluida variante de conjunto vacío | Invocar ambos métodos nuevos; cambiar estado en una copia devuelta | Listas inmutables; copia de cita independiente; incluye REALIZADA, excluye CANCELADA y cita sin vínculo. | Each-Use | Repositorios, regla compartida y montaje |
| EU-J02 | Plan conocido y ocurrencias 1 y 12 | ID P-1; ordinales 1 y 12 | Evaluar la regla compartida y observar la emisión CU07 de uno de esos ordinales | SOL-SEG-P-1-1 y SOL-SEG-P-1-12; CU05 encuentra la solicitud que CU07 guarda bajo el mismo ID. | Each-Use | Repositorios, regla compartida y montaje |
| INT08 | Dos composiciones, predeterminada y explícita | Plan de 101 y tamaños 100/3 | Ejecutar INT08 | Ambas exponen CU05, respetan máximos y comparten el flujo real internamente. | Referencia | Repositorios, regla compartida y montaje |

## 3. Pairwise · Matrices verificadas

Cada fila de las matrices es un caso Pairwise. Sus precondiciones y su acción son las del modelo que la precede. Los casos negativos dirigidos complementan las matrices.

### P1 · Autorización y consulta

**Precondiciones y acción.** Abrir una sesión real de la clase indicada, preparar un plan propio de tres ocurrencias, uno ajeno y un ID que no exista. Invocar la operación de la fila. En página, «Válidos» usa ordinal 1, «ID inválido» usa ID en blanco, «Ordinal ≤ 0» usa 0 y «Ordinal > total propio» usa 4. «Baja válida» es una sesión de paciente todavía admitida después de una baja lógica. `—` significa que el factor no aplica al oráculo de la fila.

**Restricciones.** Listado carece de parámetros y de selección de titularidad. En página, la titularidad distingue propia, ajena e inexistente solo con sesión admitida y argumentos básicos válidos. El límite superior exige un plan propio. La precedencia se prueba en cada rechazo con una página válida y variantes básicas inválidas. Los argumentos básicos inválidos se evalúan sin seleccionar un plan. Hay 42 tuplas factibles. La matriz conserva 41 porque casi todas las combinaciones de sesión con operación, selección o entrada representan pares distintos. Se evita el producto sin restricciones de 360 tuplas.

| Factor | Niveles |
| --- | --- |
| Sesión | Válida, Inexistente, Inactividad, Absoluta, Revocada, Médico, Administrativo, Administrador, Baja válida |
| Operación | Listado, Página |
| Titularidad | Propia, Ajena, Inexistente, — |
| Argumentos | Válidos, ID inválido, Ordinal ≤ 0, Ordinal > total propio, — |

| ID | Sesión | Operación | Titularidad | Argumentos | Resultado esperado |
| --- | --- | --- | --- | --- | --- |
| P1-01 | Válida | Listado | — | — | Lista de planes propios |
| P1-02 | Válida | Página | Propia | Válidos | Página del plan propio |
| P1-03 | Inexistente | Página | — | ID inválido | SecurityException; cero lecturas |
| P1-04 | Inactividad | Página | — | Ordinal ≤ 0 | SecurityException; cero lecturas |
| P1-05 | Baja válida | Página | Propia | Ordinal > total propio | IllegalArgumentException |
| P1-06 | Absoluta | Página | — | Válidos | SecurityException; cero lecturas |
| P1-07 | Baja válida | Página | Ajena | Válidos | Optional.empty() |
| P1-08 | Válida | Página | Inexistente | Válidos | Optional.empty() |
| P1-09 | Revocada | Listado | — | — | SecurityException; cero lecturas |
| P1-10 | Médico | Listado | — | — | SecurityException; cero lecturas |
| P1-11 | Administrativo | Listado | — | — | SecurityException; cero lecturas |
| P1-12 | Administrador | Listado | — | — | SecurityException; cero lecturas |
| P1-13 | Baja válida | Listado | — | — | Lista de planes propios |
| P1-14 | Inexistente | Listado | — | — | SecurityException; cero lecturas |
| P1-15 | Inactividad | Listado | — | — | SecurityException; cero lecturas |
| P1-16 | Absoluta | Listado | — | — | SecurityException; cero lecturas |
| P1-17 | Revocada | Página | — | Válidos | SecurityException; cero lecturas |
| P1-18 | Médico | Página | — | Válidos | SecurityException; cero lecturas |
| P1-19 | Administrativo | Página | — | Válidos | SecurityException; cero lecturas |
| P1-20 | Administrador | Página | — | Válidos | SecurityException; cero lecturas |
| P1-21 | Válida | Página | Propia | Ordinal > total propio | IllegalArgumentException |
| P1-22 | Válida | Página | Ajena | Válidos | Optional.empty() |
| P1-23 | Válida | Página | — | ID inválido | IllegalArgumentException |
| P1-24 | Válida | Página | — | Ordinal ≤ 0 | IllegalArgumentException |
| P1-25 | Inexistente | Página | — | Válidos | SecurityException; cero lecturas |
| P1-26 | Inexistente | Página | — | Ordinal ≤ 0 | SecurityException; cero lecturas |
| P1-27 | Inactividad | Página | — | Válidos | SecurityException; cero lecturas |
| P1-28 | Inactividad | Página | — | ID inválido | SecurityException; cero lecturas |
| P1-29 | Absoluta | Página | — | ID inválido | SecurityException; cero lecturas |
| P1-30 | Absoluta | Página | — | Ordinal ≤ 0 | SecurityException; cero lecturas |
| P1-31 | Revocada | Página | — | ID inválido | SecurityException; cero lecturas |
| P1-32 | Revocada | Página | — | Ordinal ≤ 0 | SecurityException; cero lecturas |
| P1-33 | Médico | Página | — | ID inválido | SecurityException; cero lecturas |
| P1-34 | Médico | Página | — | Ordinal ≤ 0 | SecurityException; cero lecturas |
| P1-35 | Administrativo | Página | — | ID inválido | SecurityException; cero lecturas |
| P1-36 | Administrativo | Página | — | Ordinal ≤ 0 | SecurityException; cero lecturas |
| P1-37 | Administrador | Página | — | ID inválido | SecurityException; cero lecturas |
| P1-38 | Administrador | Página | — | Ordinal ≤ 0 | SecurityException; cero lecturas |
| P1-39 | Baja válida | Página | Inexistente | Válidos | Optional.empty() |
| P1-40 | Baja válida | Página | — | ID inválido | IllegalArgumentException |
| P1-41 | Baja válida | Página | — | Ordinal ≤ 0 | IllegalArgumentException |

| Factor A | Factor B | Pares válidos | Pares cubiertos |
| --- | --- | --- | --- |
| Sesión | Operación | 18 | 18 |
| Sesión | Titularidad | 15 | 15 |
| Sesión | Argumentos | 38 | 38 |
| Operación | Titularidad | 5 | 5 |
| Operación | Argumentos | 5 | 5 |
| Titularidad | Argumentos | 8 | 8 |
| **Total** |  | 89 | 89 |

### P2 · Calendario y paginación

**Precondiciones y acción.** Crear un plan propio sin solicitudes almacenadas y consultar una página. «Día 15» usa 2023-01-15, «31 ene común» usa 2023-01-31 y «31 ene bisiesto» usa 2024-01-31. Con tamaño `p`, usar estos pares `(total, ordinal inicial)`: primera `(3p+1, 1)`, intermedia `(3p+1, p+1)`, final completa `(3p, 2p+1)`, final parcial `(4p−1, 3p+1)`.

**Restricciones y oráculo.** Tamaño 1 impide una página final parcial. La página contiene los ordinales contiguos desde el solicitado e indica el siguiente ordinal si quedan ocurrencias. Calcular cada fecha esperada desde la fecha de inicio con el desplazamiento `(ordinal−1)×intervalo` en la unidad indicada. Mantener fechas literales en los casos E para verificar independientemente meses y bisiestos. Todos los datos operativos son vacíos en esta matriz.

| Factor | Niveles |
| --- | --- |
| Unidad | Días, Semanas, Meses |
| Intervalo | 1, 2 |
| Inicio | Día 15, 31 ene común, 31 ene bisiesto |
| Tamaño | 1, 3, 100 |
| Posición | Primera, Intermedia, Final completa, Final parcial |

| ID | Unidad | Intervalo | Inicio | Tamaño | Posición | Resultado esperado |
| --- | --- | --- | --- | --- | --- | --- |
| P2-01 | Días | 1 | Día 15 | 1 | Primera | 1 filas; siguiente 2 |
| P2-02 | Días | 2 | 31 ene común | 3 | Intermedia | 3 filas; siguiente 7 |
| P2-03 | Semanas | 1 | 31 ene común | 100 | Final completa | 100 filas; última página |
| P2-04 | Meses | 1 | 31 ene bisiesto | 3 | Final parcial | 2 filas; última página |
| P2-05 | Semanas | 2 | Día 15 | 100 | Final parcial | 99 filas; última página |
| P2-06 | Meses | 2 | 31 ene bisiesto | 1 | Final completa | 1 filas; última página |
| P2-07 | Días | 1 | 31 ene bisiesto | 100 | Intermedia | 100 filas; siguiente 201 |
| P2-08 | Semanas | 2 | 31 ene bisiesto | 3 | Primera | 3 filas; siguiente 4 |
| P2-09 | Meses | 1 | 31 ene común | 100 | Primera | 100 filas; siguiente 101 |
| P2-10 | Días | 1 | Día 15 | 3 | Final completa | 3 filas; última página |
| P2-11 | Semanas | 1 | Día 15 | 1 | Intermedia | 1 filas; siguiente 3 |
| P2-12 | Días | 1 | 31 ene común | 3 | Final parcial | 2 filas; última página |
| P2-13 | Meses | 1 | Día 15 | 1 | Intermedia | 1 filas; siguiente 3 |
| P2-14 | Días | 1 | 31 ene común | 1 | Primera | 1 filas; siguiente 2 |

| Factor A | Factor B | Pares válidos | Pares cubiertos |
| --- | --- | --- | --- |
| Unidad | Intervalo | 6 | 6 |
| Unidad | Inicio | 9 | 9 |
| Unidad | Tamaño | 9 | 9 |
| Unidad | Posición | 12 | 12 |
| Intervalo | Inicio | 6 | 6 |
| Intervalo | Tamaño | 6 | 6 |
| Intervalo | Posición | 8 | 8 |
| Inicio | Tamaño | 9 | 9 |
| Inicio | Posición | 12 | 12 |
| Tamaño | Posición | 11 | 11 |
| **Total** |  | 88 | 88 |

### P3 · Relaciones operativas

**Precondiciones y acción.** Crear una ocurrencia propia y sembrar el estado de las relaciones de la fila en repositorios reales. Consultar la página. «Cancelada histórica» representa la cita persistida tras cancelar, con solicitud pendiente. «Sin vínculo operativo» representa ausencia de relaciones de cita o prueba. «Verificada» representa relaciones mutuamente compatibles identificadas por sus claves, incluso cuando la cita histórica cancelada se excluye de la proyección.

**Restricciones.** Ausencia de solicitud implica ausencia de cita y realización. Una pendiente admite ausencia de cita y el histórico cancelado. Una citada admite uno de los tres estados vigentes y carece de realización. Una realizada en la cadena nominal tiene una cita realizada y una prueba vinculada. La coherencia varía por existir o faltar un vínculo verificable. Las incoherencias, incluida la falta de evidencia tras `REALIZADA`, se prueban como negativas dirigidas en F, G y H. Las siete filas válidas cubren pares exclusivos de cada estado de cita o de solicitud, por lo que todas son necesarias.

| Factor | Niveles |
| --- | --- |
| Solicitud | Ausente, Pendiente, Citada, Realizada |
| Cita vinculada | Ausente, Cancelada histórica, Programada, Confirmada, Cambio solicitado, Realizada |
| Realización vinculada | Ausente, Presente |
| Coherencia | Sin vínculo operativo, Verificada |

| ID | Solicitud | Cita vinculada | Realización vinculada | Coherencia | Resultado esperado |
| --- | --- | --- | --- | --- | --- |
| P3-01 | Ausente | Ausente | Ausente | Sin vínculo operativo | Solo fecha teórica |
| P3-02 | Pendiente | Cancelada histórica | Ausente | Verificada | Solicitud pendiente, sin cita ni realización |
| P3-03 | Realizada | Realizada | Presente | Verificada | Solicitud realizada y fecha de realización, sin cita vigente |
| P3-04 | Citada | Programada | Ausente | Verificada | Solicitud citada y cita vigente, sin realización |
| P3-05 | Citada | Confirmada | Ausente | Verificada | Solicitud citada y cita vigente, sin realización |
| P3-06 | Citada | Cambio solicitado | Ausente | Verificada | Solicitud citada y cita vigente, sin realización |
| P3-07 | Pendiente | Ausente | Ausente | Sin vínculo operativo | Solicitud pendiente, sin cita ni realización |

| Factor A | Factor B | Pares válidos | Pares cubiertos |
| --- | --- | --- | --- |
| Solicitud | Cita vinculada | 7 | 7 |
| Solicitud | Realización vinculada | 4 | 4 |
| Solicitud | Coherencia | 5 | 5 |
| Cita vinculada | Realización vinculada | 6 | 6 |
| Cita vinculada | Coherencia | 6 | 6 |
| Realización vinculada | Coherencia | 3 | 3 |
| **Total** |  | 31 | 31 |

### Comprobación matemática

Se enumeraron las tuplas factibles para calcular cobertura. Para cada par de columnas se construyó el conjunto de pares únicos proyectados desde todas las tuplas admisibles. Se proyectó de forma independiente la selección de filas. En cada pareja de columnas la diferencia entre ambos conjuntos fue vacía. La selección se hizo por ganancia de pares aún sin cubrir.

| Modelo | Tuplas factibles | Filas | Pares cubiertos / válidos |
| --- | --- | --- | --- |
| P1 | 42 | 41 | 89/89 |
| P2 | 198 | 14 | 88/88 |
| P3 | 7 | 7 | 31/31 |

El 100 % corresponde a cobertura combinatoria del diseño. La ejecución funcional y la cobertura JaCoCo quedan pendientes.

## 4. Distribución prevista en JUnit

| Fichero previsto | Casos y enfoque |
| --- | --- |
| `servidor/src/test/java/es/uclm/esi/iso2/servicio/ServicioConsultaSeguimientoPacienteTest.java` | A, C, D salvo pruebas de factoría, E–H, J salvo montaje, P2, P3 y CON01–CON05/CON07. Grupos anidados o parametrizados para DTO, consulta y repositorios. El paquete permite verificar la regla compartida de CU07. |
| `servidor/src/test/java/es/uclm/esi/iso2/controlador/ConsultaSeguimientoPacienteAdaptadorTest.java` | B, P1 y CON06. Adaptador y sesiones reales con observación de acceso en denegaciones. |
| `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu05/ConsultaSeguimientoPacienteIntegracionTest.java` | INT01–INT08 y variantes de factoría de D/J. INT09 enlaza las ejecuciones de CON01–CON05. |

Los DTO se prueban desde el servidor, que ya consume contratos y dispone de JUnit. Los perfiles PERF se ejecutarán por separado.

## 5. Integración del servidor

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| INT01 | Sesión médica, paciente dado de alta y sesión de paciente | Plan de tres pruebas con inicio futuro | Prescribir por CU07 y consultar por CU05 | Coinciden ID, código, inicio, unidad y cantidad. El recorrido devuelve todo el calendario. Solicitudes vacías. | Integración |
| INT02 | CU07 y CU05 en el mismo flujo, con reloj clínico controlado | Instantes antes de la primera fecha, en la primera y tras la segunda | Ejecutar la revisión real de CU07 y consultar tras cada avance | Se muestran las solicitudes de fechas alcanzadas, con ID y estado PENDIENTE_CITACION. Repetir la consulta conserva esos datos. | Integración |
| INT03 | Solicitud emitida y dos huecos válidos | Hueco inicial y destino con fecha distinta | Asignar y reprogramar con CU13; consultar después de cada operación | CITADA y PROGRAMADA. El ID de cita se conserva y aparece la fecha vigente. La fecha teórica se mantiene. | Integración |
| INT04 | Solicitud citada y cita vigente | Cancelación y un nuevo hueco | Cancelar con CU13, consultar, reasignar y consultar | PENDIENTE_CITACION sin cita; luego CITADA con nuevo ID. La cita anterior permanece cancelada en su almacén. | Integración |
| INT05 | Cita confirmada con solicitud CITADA y catálogo válido; reloj de CU10 en fecha permitida | Profesional asignado distinto del prescriptor | Registrar con CU10 y consultar con CU05 | Solicitud REALIZADA, fecha exacta de CU10 y cita vigente vacía. La cita permanece REALIZADA en su almacén. | Integración |
| INT06 | Dos pacientes con planes y solicitudes distintos, sesiones reales | Referencias A y B y ambos IDs de plan | Consultar listados, páginas propias y cruzadas | Cada sesión ve solo su cadena. Las páginas cruzadas y desconocidas devuelven un vacío indistinguible. | Integración |
| INT07 | Sesiones reales y reloj monotónico, con instancias independientes por variante | Referencia desconocida, caducidad por inactividad o absoluta, revocación y tres roles ajenos | Invocar ambas operaciones con argumentos válidos e inválidos cuando corresponda | SecurityException en cada rechazo. El control con paciente vigente devuelve su proyección. | Integración |
| INT08 | Factorías original y configurable, cada flujo con sesión y plan propio | Plan de 101 y tamaños 100/3 | En cada flujo prescribir, iniciar dos veces, observar la emisión, consultar con CU05 y cerrar | Ambas habilitan CU05 y respetan el máximo. Se ven las solicitudes generadas en el mismo flujo. Existe una tarea por composición y el cierre termina la tarea. | Integración |
| INT09 | Grafo compartido de servicios reales y repositorios instrumentados solo en las barreras | Escrituras CON01–CON05 | Ejecutar los casos de la sección siguiente | Cada página refleja la combinación completa anterior o posterior según la orientación controlada. | Integración concurrente |

Usar la composición real en INT01–INT08. INT02 puede realizar pasadas de CU07 desde un montaje de servicio con acceso al método de paquete o mediante el programador coordinado por un reloj observador. INT08 usa una primera pasada retenida en el reloj, invoca `iniciar` dos veces y comprueba la existencia de una sola revisión activa y la terminación de su único hilo tras el cierre. Los IDs idempotentes servirán para comprobar la reutilización del almacén. Para acreditar la unicidad de la tarea, observar además las pasadas controladas, ya que el número de IDs por sí solo resulta insuficiente.

## 6. Concurrencia determinista

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| CON01 | Plan de dos fechas; programador real y reloj observado; primera pasada termina con solo la primera fecha alcanzada | Segunda pasada iniciada con barrera en el reloj antes de tomar monitores operativos | Leer mientras la generación de la segunda está en curso; avanzar el reloj, liberar y esperar la segunda emisión | Primera pendiente, segunda aún ausente con fecha teórica. Nueva página con ambas pendientes y un ID por ordinal. | Concurrencia dirigida |
| CON02 | Solicitud pendiente y hueco libre; CU13 se detiene tras guardar cita y antes de actualizar la solicitud bajo el coordinador | Asignación y página del mismo plan | Lanzar lectura desde el punto intermedio; liberar escritor y esperar el resultado | Control previo pendiente sin cita. Lectura posterior con solicitud CITADA y cita PROGRAMADA. | Concurrencia dirigida |
| CON03 | Solicitud citada; CU13 se detiene tras actualizar la cita y antes de terminar cambios de hueco | Destino de fecha distinta | Lanzar lectura en la barrera; liberar y comprobar salida | Misma solicitud CITADA, mismo ID de cita y fecha nueva. El control previo tiene la fecha original. | Concurrencia dirigida |
| CON04 | Solicitud citada; CU13 se detiene tras guardar CANCELADA y antes de reponer la solicitud | Cancelación y recitación en dos pasos | Leer desde la barrera, liberar y verificar; después asignar y consultar otra vez | Página posterior a cancelación PENDIENTE_CITACION sin cita. Tras asignar, CITADA con ID nuevo. | Concurrencia dirigida |
| CON05 | Cita CONFIRMADA; CU10 se detiene tras actualizar cita y solicitud y antes de insertar la prueba | Registro y lectura concurrente | Iniciar la lectura en la barrera, liberar inserción y esperar ambos resultados | Control previo CITADA con cita vigente. Lectura posterior REALIZADA con fecha exacta y sin cita vigente. | Concurrencia dirigida |
| CON06 | Adaptador real y repositorio que señala la entrada de la primera lectura | Revocación tras la admisión | Revocar mientras se retiene la lectura, liberar y volver a invocar con la referencia | Termina la llamada admitida. La siguiente recibe SecurityException y nunca entra al almacén. | Concurrencia dirigida |
| CON07 | Datos operativos completos y observadores de escritura | Dos lecturas consecutivas | Comparar fotos por campo antes y después y contar mutaciones | Cero escrituras y mismos campos de prescripciones, solicitudes, citas, huecos y realizaciones. La actividad de sesión puede renovarse. | Efectos laterales |

Usar `ExecutorService`, `CountDownLatch` para señalar y liberar las fases y `Future` para obtener los resultados. Liberar barreras en `finally` y cerrar los ejecutores. Los plazos de espera sirven como watchdog de bloqueo. En CON02–CON05, comenzar desde la mutación intermedia y verificar que el lector llega a la coordinación y queda bloqueado allí antes de liberar al escritor. Usar el estado y la pila del hilo o una señal equivalente de observación. Una comprobación aislada de `Future.isDone()` es insuficiente. Usar subclases puntuales de almacenes reales y mantener los servicios y el coordinador efectivos. Las variantes entre páginas pueden observar distintos progresos.

## 7. Paginación y rendimiento

| ID | Precondiciones | Entradas | Acción | Resultado esperado | Técnica |
| --- | --- | --- | --- | --- | --- |
| PERF01 | Misma JVM, repositorios reales y planes diarios sin solicitudes de 100, 101, 10.001 y MAX | Tamaños 1, 100 y 300; páginas inicial, media y alrededor de MAX cuando aplique | Comprobar filas, continuación y número de lecturas por ID mediante contador | Filas y búsquedas iguales al mínimo entre máximo de página y ordinales restantes. Ningún acceso fuera del tramo. | Límite funcional |
| PERF02 | Fijar Java 21, hardware, flags, catálogo y semilla; preparar datos fuera de medición | Planes de PERF01, tamaños 1/100/300, relaciones vacías y enriquecidas | En tres JVM, hacer 20 calentamientos y 100 mediciones por combinación. Registrar duración, filas, campos opcionales presentes y bytes asignados por hilo si la JVM los expone | Informe con mediana y p95, volumen lógico y asignación si está disponible. Con el contrato en JVM no hay bytes de transporte definidos. | Perfil reproducible |
| PERF03 | Página estable de 100 con solicitudes verificadas y carga atribuible fija | Añadir 0, 1.000, 10.000 y 100.000 citas ajenas o históricas; control adicional sin solicitudes verificadas | Repetir protocolo PERF02 y medir el tiempo bajo coordinación mediante un observador en una pasada diagnóstica separada | Salida funcional estable entre tamaños equivalentes. Comparativa del coste de escaneo y retención del coordinador. | Escalabilidad |

Separar las aserciones funcionales de las mediciones de coste. Registrar el número de filas y de búsquedas, las condiciones del entorno y las muestras. La revisión de la configuración de 100 se basará en los resultados observados, sin umbrales temporales de aprobado.

## 8. Dobles, defectos y riesgos

- **Dobles previstos.** SSO controlado, `Clock` clínico y fuente monotónica de prueba, catálogo local y subclases puntuales de almacenes reales para contar accesos, pausar escrituras o devolver un vínculo imposible de sembrar a través del almacén normal. Reutilizar patrones de `ServicioSesionesTest`, `ProgramadorSeguimientoPeriodicoTest`, `ConcurrenciaCitasPacienteTest` y `ConcurrenciaRealizacionPruebasTest`. Los servicios bajo prueba son reales.
- **Gravedad baja · observabilidad.** Una solicitud ausente evita la búsqueda de relaciones para su ID. Si existen citas huérfanas para ese ID, CU05 conserva el resultado correcto, pero no distingue esa anomalía de la generación pendiente para su diagnóstico. No se exige añadir búsquedas para este caso.
- **Gravedad media · riesgo de rendimiento pendiente de medición.** La consulta de citas recorre el almacén bajo el coordinador cuando encuentra solicitudes verificadas. El tamaño 100 limita las ocurrencias de la respuesta, pero la duración del escaneo depende del total de citas y la memoria temporal también puede crecer si existen muchas citas incoherentes para una solicitud.
- La revisión estática no identificó un incumplimiento funcional bloqueante del diseño. El aislamiento, las transiciones atómicas, el cierre del programador y los valores límite quedan pendientes de verificación ejecutable.

## 9. Trazabilidad y criterios de aceptación

| RF05 · CU05 | Contrato o componente | Pruebas |
| --- | --- | --- |
| Consulta de planes propios | consultarSeguimientos, SeguimientoPacienteDto, repositorio de prescripciones | A, B, C, P1, INT01, INT06–INT08 |
| Calendario paginado | consultarOcurrencias, PaginaOcurrenciasSeguimientoDto, OcurrenciaSeguimientoDto, cálculo CU07 | A, D, E, P2, INT01–INT02, PERF01–PERF03 |
| Solicitud, cita vigente y realización acreditada | SolicitudSeguimientoDto, EstadoSolicitudSeguimientoDto, CitaPacienteDto, CU07, CU13, CU10 | F–H, J, P3, INT02–INT05 |
| Sesión, propiedad y coherencia bajo concurrencia | Adaptador CU05, ServicioSesiones, OperacionesCitas, composición | B, I, P1, INT06–INT09, CON01–CON07 |

- Ejecutar al menos un caso trazable por nivel Each-Use y por fila Pairwise. Verificar cada excepción, ausencia, proyección y estado descrito.
- Conservar la acreditación de **89/89**, **88/88** y **31/31** pares factibles de P1, P2 y P3 si se cambia la selección de casos.
- Ejecutar la regresión del reactor con Java 21 y registrar la evidencia de Surefire y JaCoCo según la configuración vigente. Registrar por separado las mediciones de rendimiento.
- Recuento del diseño: **48 casos dirigidos Each-Use, 62 filas Pairwise, 9 escenarios INT, 7 casos CON y 3 comprobaciones PERF**. INT09 agrupa cinco casos CON y queda fuera del recuento de ejecuciones independientes. Hay **128 casos o comprobaciones únicos de diseño**. Las referencias CON e INT de Each-Use reutilizan esos IDs. Ningún caso está implementado ni ejecutado en esta fase.
