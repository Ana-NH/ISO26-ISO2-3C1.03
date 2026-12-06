# CU09 · Diseño de pruebas del servidor

RF09 · Issue #112 · Issue original #16 · Construcción, iteración 4 · Release objetivo `v0.4.0`.

Propuesta pendiente de ratificación. Se han diseñado **51 casos dirigidos** y **20 filas Pairwise**. Las variantes parametrizadas de un caso dirigido comparten su identificador. No representan un recuento de futuras invocaciones JUnit. Este documento no registra pruebas funcionales ejecutadas. [Diseño de servidor](../diagramas/CU09-diseno-servidor.md) · [Referencia CU01](CU01-casos-prueba.md) · [Referencia CU10](CU10-casos-prueba.md)

## 1. Trazabilidad y preparación

| Código | Regla de aceptación propuesta |
|---|---|
| AUT | Sesión médica y clave canónica verificadas, vínculo por operación y denegación sin divulgación. |
| LIS | Solo realizaciones accesibles, proyección mínima, disponibilidad, orden, permisos informativos y lista inmutable. |
| INF | Un informe inmutable por prueba, texto válido, identidad y fecha de servidor y reintentos sin sobrescritura. |
| DIS | Disponibilidad derivada de un informe confirmado y compatibilidad histórica de CU10. |
| IMG | Incorporación sintética autorizada, publicación indivisible y consulta de metadatos y bytes. |
| DCM | Parte 10 y perfil SC acordado con identidad, píxeles y procedencia verificados. |
| LIM | Valores límite de entradas, dimensiones, persistencia, referencia y capacidad concurrente. |
| FAL | Errores estables, preservación de estado y restauración en fallos de dependencias. |
| CON | Publicación concurrente, orden de monitores y admisión o revocación en posiciones deterministas. |
| INT | Sesiones y realizaciones reales en ensamblaje conjunto, con dependencias externas sintéticas. |
| REG | Compatibilidad del modelo y reactor preexistentes y controles de calidad. |

Preparar solicitudes, pruebas e imágenes sintéticas con paciente P1, realizadora M1, solicitante M2 y médica ajena M3. Usar otro paciente P2, otra prueba y referencias separadas para oráculos de privacidad. El directorio de prueba acredita un único espacio canónico para CU06, agendas, CU10 y CU09. Usar una variante de composición con espacios no acreditados. Inyectar reloj y generador de identificadores deterministas. Crear sesiones reales mediante proveedor SSO sintético. Reutilizar CU06/CU10 y sus repositorios para las integraciones; los fallos se inducen en puertos o almacenes instrumentados sin reemplazar el servicio que se prueba.

Preparar DICOM sintético con biblioteca y verificar el contenido esperado de los fixtures por separado. Para límites de tamaño usar atributos válidos que completen los objetos íntegros a longitudes pares y un flujo que exceda el límite para probar el corte antes del análisis. Usar proveedor y reloj monotónico controlables para probar justo antes de 5 s, en 5 s y después; se considera agotado al alcanzar el plazo. Usar barreras o latches en las pruebas concurrentes, con tiempo máximo para detectar bloqueos, y verificar que libera toda capacidad tras un fallo.

En las denegaciones, comprobar código y mensaje, ausencia de datos y de efectos y, donde proceda, cero llamadas al proveedor o al repositorio de contenido. En los fallos, observar a través de otra lectura autorizada el estado, índices, cuota y disponibilidad. Verificar que diagnóstico y representaciones textuales de DTO no contienen texto clínico, bytes, DNI ni credenciales.

## 2. Casos dirigidos A–P

PE = partición de equivalencia. VL = valores límite. Cada variante se prepara desde el estado indicado, salvo secuencias explícitas.

| ID | Requisito | Precondiciones y entradas | Acción | Resultado esperado | Estado final | Técnica |
|---|---|---|---|---|---|---|
| A01 | AUT | Sesión ausente, alterada, expirada o revocada; cada una de las seis operaciones | Invocar con argumentos válidos | ACCESO_DENEGADO uniforme; no se llama a política ni repositorios | Sin cambios | PE / precedencia |
| A02 | AUT | Paciente, administrativo y administrador con sesión real | Invocar cada operación | ACCESO_DENEGADO sin resolver médico ni acceder a repositorios | Sin cambios | PE |
| A03 | AUT | Sesión médica; resolutor devuelve vacío, nulo, blanco o lanza excepción | Invocar consultarPruebas y obtenerImagen | ACCESO_DENEGADO con mensaje genérico, sin lecturas clínicas | Sin cambios | PE / fallo |
| A04 | AUT | Claves de dos directorios no acreditados con idéntica representación; otra variante usa un cruce acreditado | Listar y consultar informe por identificador | Sin cruce, omisión y denegación; con cruce y vínculo, lectura autorizada | Sin cambios | PE / integración |
| A05 | AUT, LIS | Prueba histórica sin referencia, solicitud ausente, no realizada, paciente distinto o tipo distinto | Listar y pedir cada prueba por ID | Cada incoherente se omite; acceso directo denegado sin leer informe | Sin cambios | PE |
| A06 | AUT | Sesión médica; identificador de prueba inexistente, ajeno o de relación incoherente | Comparar consultas detalle y errores | Mismo código y mensaje, sin indicios del recurso ni de vínculos | Sin cambios | PE / no divulgación |
| B01 | LIS | Mezcla de realizadora, solicitante, ambos, ajena, histórico incompleto, empate de fecha y dos estados de disponibilidad | Listar con repositorio real de CU10 | Solo autorizadas, una vez por `idPrueba`, campos exactos, orden y permisos correctos; no leer informes de las omitidas | Sin cambios | Integración / PE |
| B02 | LIS | Médico admitido sin relaciones; otra variante con dos vínculos verificados sobre una misma prueba | Listar y tratar de mutar la respuesta | Lista vacía o fila única e inmutable según variante | Sin cambios | PE / encapsulación |
| B03 | LIS, AUT | DTO anterior indica permiso; después se pierde vínculo o se revoca sesión | Crear y consultar usando el mismo ID | ACCESO_DENEGADO tras reevaluar; el DTO anterior no concede permiso | Sin cambios | Transición |
| B04 | LIS, FAL | Repositorio de prueba, solicitud o disponibilidad falla después de una candidata válida | Consultar pruebas | FALLO_PERSISTENCIA genérico; no retorna lista parcial | Sin cambios | Inyección de fallos |
| C01 | INF | Realizadora, sin informe, reloj e ID controlados | Crear con ambos campos y CRLF, CR y saltos interiores | Texto canonizado según diseño; ID, autor y fecha de servidor | Un informe confirmado, disponible | PE / transición |
| C02 | INF | Variante por campo: nulo, vacío, solo blancos o sustituto UTF-16 aislado; otro campo válido | Crear informe | ENTRADA_INVALIDA; 0 escrituras | Sin informe, no disponible | PE |
| C03 | INF | Cada campo por separado en 1, 4.095, 4.096 y 4.097 puntos de código; incluir pares suplementarios válidos | Crear informe en una prueba limpia por variante | Acepta 1 a 4.096; rechaza 4.097; cuenta puntos de código tras normalizar | Un informe o ninguno según límite | VL |
| C04 | INF | DTO de entrada nulo y sesión inválida o válida | Crear informe | Inválida: ACCESO_DENEGADO primero; válida y autorizada: ENTRADA_INVALIDA | Sin informe | PE / precedencia |
| D01 | INF, AUT | Informe confirmado; realizadora, solicitante o médica ajena | Consultar el informe | Realizadora y solicitante reciben los mismos datos; ajena recibe denegación genérica | Informe intacto | PE |
| D02 | INF | Prueba autorizada sin informe; variante con fallo de lectura | Consultar informe | Optional vacío o FALLO_PERSISTENCIA según variante | Sin informe | PE / fallo |
| E01 | DIS | Indicador histórico falso, sin informe; después alta confirmada | Consultar listado antes y después y consultar informe | Proyección false→true; getter de instancia histórica se conserva | Un informe confirmado | Transición / regresión |
| E02 | DIS | Instancia histórica con true y sin informe, con o sin vínculo acreditado | Consultar si es accesible o intentar acceso si está incompleta | Accesible: false y Optional vacío; incompleta: exclusión y denegación | Indicador histórico intacto | PE / regresión |
| F01 | IMG | Realizadora, referencia válida, SOP permitido y sin informe | Incorporar DICOM sintético completo | Publica ID, fecha, huella y contenido; se puede descargar el mismo objeto | Una imagen y ningún informe | Transición / integración |
| F02 | IMG, AUT | Solicitante autorizado para lectura y referencia válida | Incorporar imagen | ACCESO_DENEGADO antes de contactar proveedor | Sin imagen | PE |
| G01 | IMG | Realizadora o solicitante; dos imágenes válidas de una prueba | Listar y descargar ambas | Orden previsto; solo metadatos en listado; media type correcto y bytes íntegros al recuperar | Sin cambios | Integración / PE |
| G02 | IMG, AUT | Prueba accesible sin imágenes; pedir ID ausente, intercambiar ID entre pruebas o usar una prueba ajena | Listar u obtener imagen | Vacío si listado autorizado; acceso denegado uniforme en los otros supuestos | Sin cambios | PE |
| G03 | IMG | Contenido confirmado y copia obtenida; se altera el array fuente o una copia devuelta | Volver a obtener y comparar bytes; intentar mutar listado | Los bytes persistidos no se alteran y la lista es inmutable | Contenido original intacto | Encapsulación |
| H01 | DCM | Nombre y prefijo verosímiles pero sin meta válida, dataset truncado o meta y dataset incompatibles | Incorporar | ENTRADA_INVALIDA sin contenido visible | Sin imagen | PE |
| H02 | DCM | SOP fuera del perfil; transferencias implícita, big endian o comprimida; MONOCHROME1 o RGB | Incorporar cada variante | ENTRADA_INVALIDA; no se intenta decodificar una sintaxis fuera de perfil | Sin imagen | PE |
| H03 | DCM | Aislar cada UID obligatorio: ausente, demasiado largo, componente inválido o discrepancia meta/dataset | Incorporar | ENTRADA_INVALIDA; preserva estado y cuota | Sin imagen | PE / VL |
| H04 | DCM | Variar SamplesPerPixel, BitsAllocated, BitsStored, HighBit, PixelRepresentation y NumberOfFrames (0, 2 o inválido) | Incorporar cada variante fuera del perfil | ENTRADA_INVALIDA | Sin imagen | PE |
| H05 | DCM | Pixel Data ausente, OW, fragmentado, truncado, sobrante o relleno no cero; también 1×1 con relleno cero correcto | Incorporar | Rechazos de conformidad al perfil; acepta el caso 1×1 válido | Solo persiste variante válida | PE / VL |
| I01 | LIM | Filas o columnas 0, 1, 2.048 y 2.049; fixture con píxeles coherentes cuando proceda | Incorporar | Dimensiones 1 y 2.048 válidas; 0 y 2.049 fuera del perfil | Cuota solo para objeto válido | VL |
| I02 | LIM | Objeto válido en 8.388.606, 8.388.608 bytes; flujo de 8.388.609 bytes con y sin tamaño anunciado | Incorporar controlando bytes leídos | Acepta objetos válidos dentro del límite; detiene flujo al excederlo con LIMITE_SUPERADO | Sin entrada parcial ni gasto de cuota rechazado | VL / fallo |
| I03 | LIM | Total proyectado 67.108.862, 67.108.864 y 67.108.866 bytes; fixtures Part 10 de longitud par | Incorporar por separado cada candidato | Acepta hasta 64 MiB exactos; rechaza el siguiente tamaño representable | Contador coincide con únicos confirmados | VL |
| I04 | LIM | Prueba con 15 o 16 imágenes únicas y 31 o 32 referencias confirmadas; variantes con reintento ya confirmado | Incorporar la siguiente imagen o alias | Admite el máximo, bloquea 17.ª imagen o 33.ª referencia; reintento existente no gasta cuota | Conteos coherentes | VL / transición |
| I05 | LIM | Uno y dos proveedores bloqueados con barreras; llega una tercera alta que requiere E/S | Incorporar y liberar con barreras | Primera y segunda admitidas; tercera LIMITE_SUPERADO sin llamada; se libera capacidad al acabar o fallar | Sin altas parciales | VL / concurrencia |
| J01 | IMG, DCM | Referencia opaca vinculada a otra prueba o desconocida; variantes ruta, URL, 0, 1, 128 y 129 caracteres | Incorporar | Desconocida/ajena: denegación uniforme; ruta y longitudes fuera de rango: entrada inválida; bordes de longitud válidos si el catálogo los reconoce | Solo persisten referencias válidas acreditadas | PE / VL |
| J02 | DCM | Catálogo vinculado a la prueba, pero proveedor o PatientID sintético, Study UID, Series UID o SOP UID discrepa | Incorporar objeto estructuralmente válido | Declina la incorporación por procedencia no acreditada, ACCESO_DENEGADO genérico | Sin imagen y sin cambios de vínculo | PE |
| K01 | INF | Informe previo; mismo autor con entradas equivalentes tras normalizar o con un campo diferente | Reintentar | Equivalente devuelve ID y fecha originales; diferente da CONFLICTO | Informe original sin sobrescritura | Transición / PE |
| K02 | IMG | Imagen confirmada; referencia repetida, alias con bytes iguales o mismo UID con otros bytes | Reintentar o incorporar alias | Repetida recupera sin proveedor; alias enlaza mismo ID con una sola copia; otros bytes dan CONFLICTO | Un objeto y solo aliases válidos | Transición / PE |
| K03 | IMG, AUT | UID confirmado en otra prueba e intento de incorporarlo en prueba accesible | Incorporar | ACCESO_DENEGADO; respuesta no revela prueba ni UID previos | Original intacto; sin alta nueva | PE |
| L01 | FAL | Proveedor indisponible, lectura interrumpida o plazo agotado en apertura o lectura | Incorporar con flujo controlado | ORIGEN_NO_DISPONIBLE; se cierra flujo adquirido y libera capacidad | Sin metadatos, contenido ni cuota consumida | Inyección de fallos / VL temporal |
| L02 | FAL, INF | Fallos antes de escribir informe y después de escribir antes de confirmar | Crear y consultar tras el fallo | FALLO_PERSISTENCIA; informe y proyección siguen ausentes | Restauración íntegra; reintento válido posible | Inyección de fallos / transición |
| L03 | FAL, IMG | Fallo en publicación de imagen o alias tras modificar un índice; variante de lectura local fallida | Incorporar o recuperar según variante | FALLO_PERSISTENCIA; restaurar índices, objeto y cuota; lectura fallida no llama a proveedor | Estado previo íntegro | Inyección de fallos |
| M01 | CON, INF | Dos altas de la misma prueba, iguales o distintas, con barrera previa a publicar | Crear simultáneamente | Una escritura; otra devuelve el mismo informe si igual o CONFLICTO si distinta | Un informe y disponibilidad true | Concurrencia |
| M02 | CON, IMG | Dos incorporaciones cruzan la validación con referencia y UID iguales; variante con bytes distintos | Publicar simultáneamente | Una publicación; equivalente reutiliza ID y discrepancia se rechaza | Un contenido; índices y cuota correctos | Concurrencia |
| M03 | CON, LIM | Dos imágenes distintas y queda espacio para una sola por cantidad o bytes | Liberar ambas hacia publicación | Una se confirma y otra da LIMITE_SUPERADO, sin perder actualizaciones | Límite respetado | Concurrencia / VL |
| M04 | CON, DIS | Escritura pausada entre operaciones internas; consulta concurrente; proveedor externo bloqueado en variante | Consultar con barreras sin sleep | Se observa antes o después del commit, nunca parcial; bloqueo externo no retiene monitores compartidos con CU10 | Estado confirmado coherente | Concurrencia / transición |
| N01 | AUT, CON | Sesión expira o se revoca mientras se lee el proveedor; otra variante cambia el id profesional | Desbloquear y pasar a confirmación | Segunda admisión deniega; sin publicación ni permiso heredado | Estado inicial intacto | Concurrencia / transición |
| N02 | AUT, CON | Revocación tras la admisión decisiva, controlada por barrera; petición siguiente usa referencia revocada | Completar la operación admitida y luego invocar otra | Primera puede concluir según contrato; siguiente denegada antes del servicio | Solo efectos de primera si confirma | Concurrencia / transición |
| O01 | INT | Sesión real, CU06 y CU10 con directorio sintético común, solicitante y realizadora diferentes | Crear solicitud, registrar prueba con CU10, listar con ambos, crear informe como realizadora y consultar como solicitante | Mismo idPrueba del repositorio compartido; permisos correctos y disponibilidad actualizada | Una realización original y un informe | Integración / extremo a extremo |
| O02 | INT, IMG | Proveedor sintético devuelve fixture SC válido, se añade y luego se desactiva el proveedor | Descargar y decodificar en prueba de integración futura | Bytes exactos y píxeles esperados; ninguna consulta usa de nuevo el proveedor | Una imagen íntegra | Integración |
| P01 | REG | Usar constructor y factoría existentes y ejecutar suites CU10/CU03 con montajes existentes | Comprobar getter y contrato de registro y ejecutar regresión | Compatibilidad de datos, sesiones, citación, restauración y consumidores existentes | Solo efectos de sus pruebas | Regresión |
| P02 | REG | Reactor completo tras futura implementación, Java 21 y suite histórica | Ejecutar clean verify y registrar evidencias JaCoCo y duplicación | Referencia 2.130 antes de CU09, cero fallos, errores u omisiones y umbrales de calidad | Artefactos de verificación, sin datos reales | Regresión / calidad |

### Transiciones observables

| Recurso | Transición | Evidencia prevista |
|---|---|---|
| Informe | Ausente → confirmado → mismo confirmado ante reintento; permanece ausente tras fallo | C01, E01, K01, L02, M01 |
| Imagen | Ausente → en lectura privada → confirmada; fallo o revocación descartan el estado privado | F01, L01, L03, M02, M04, N01 |
| Sesión | Admitida → expirada o revocada; la posición de la segunda admisión decide si una incorporación puede publicar | A01, N01, N02 |
| Capacidad | Límite disponible → lleno; un rechazo no consume capacidad y un reintento confirmado no la aumenta | I03–I05, K02, M03 |

## 3. Factores y cobertura Each-Use

Cada factor de las matrices de §4 usa todos sus niveles. Son **21 pares factor–nivel**. Los factores dirigidos siguientes aportan **62 pares factor–nivel** adicionales; el mismo caso puede acreditar varios. Las variantes límite específicas quedan además identificadas en §2.

| Factor | Variable | Niveles concretos | Casos que los cubren |
|---|---|---|---|
| D1 | Sesión | válida; ausente; alterada; expirada; revocada | A01, O01 |
| D2 | Rol | médico; paciente; administrativo; administrador | A02, O01 |
| D3 | Resolución profesional | canónica acreditada; vacía; nula; blanca; error; espacio no acreditado | A03, A04, O01 |
| D4 | Relación de registros | coherente; realización sin referencia; solicitud ausente; estado ajeno; paciente discordante; tipo discordante | A05, O01 |
| D5 | Informe previo | ausente; mismo autor y contenido equivalente; contenido distinto; histórico true sin informe | E02, K01, PW-R |
| D6 | Identidad de imagen | propia; ID ausente; ID de otra prueba | G01, G02 |
| D7 | Referencia de origen | válida; desconocida; ajena; ruta; URL | F01, J01 |
| D8 | Procedencia acreditada | coincidente; proveedor; PatientID; Study UID; Series UID; SOP UID discordantes | F01, J02 |
| D9 | Objeto DICOM | válido; cabecera/meta inválida; SOP fuera de perfil; transferencia fuera de perfil; atributos de píxel fuera de perfil; Pixel Data inválido | F01, H01, H02, H04, H05 |
| D10 | Duplicado de imagen | nuevo; referencia repetida; alias idéntico; UID con bytes distintos; UID de otra prueba | F01, K02, K03 |
| D11 | Dependencia | correcta; origen indisponible; lectura interrumpida; plazo agotado; persistencia de informe falla; persistencia de imagen falla | F01, C01, L01, L02, L03 |
| D12 | Orden concurrente | primera confirmación; alta equivalente; alta incompatible; cuota competida; revocación antes de admisión final; revocación después | M01, M02, M03, N01, N02 |

Objetivo de diseño **83/83 niveles Each-Use (100 %)**. La acreditación de ejecución requerirá que cada variante se materialice y pase en JUnit, con identificador de caso y nivel en los informes.

## 4. Matrices Pairwise

Las tres matrices se limitan a montajes compatibles con sus objetivos. PW-A fija sesión admitida y referencia clínica coherente. PW-R fija autor autorizada e informe ausente. PW-D fija procedencia acreditada, cuota suficiente, sintaxis y atributos de píxel válidos. Sesiones inválidas, estados incompatibles, permisos de alta de imágenes, fallos y variantes inválidas se prueban en §2. Los productos exhaustivos siguientes se refieren a los niveles de cada matriz una vez fijado ese contexto. Todas sus combinaciones son montables, incluidas las denegaciones de PW-A.

| Matriz | Producto exhaustivo | Combinaciones factibles | Pares factibles | Filas seleccionadas | Pares cubiertos | Cobertura |
|---|---:|---:|---:|---:|---:|---:|
| PW-A | 4 × 3 × 2 = 24 | 24 | 26 | 12 | 26 | 100 % |
| PW-R | 2 × 2 × 2 = 8 | 8 | 12 | 4 | 12 | 100 % |
| PW-D | 2 × 2 × 2 = 8 | 8 | 12 | 4 | 12 | 100 % |
| **Total por matriz** | **40** | **40** | **50** | **20** | **50** | **100 %** |

### PW-A · Selección y acceso a informes

R realizadora, S solicitante, B ambos vínculos, X médica ajena. L listar pruebas, Q consultar informe, C crear informe. 0 informe ausente, 1 presente. Sesión médica válida y prueba coherente; para C/1 el contenido coincide con el original, emitido por la realizadora. X es un escenario ejecutable de denegación. Los casos A y B cubren sesiones, incoherencias y permisos obsoletos fuera de esta matriz.

| Fila | Vínculo | Operación | Informe confirmado | Oráculo |
|---|---|---|---|---|---|
| PW-A-01 | R | L | 0 | mostrar · sin informe |
| PW-A-02 | R | Q | 1 | informe |
| PW-A-03 | R | C | 0 | confirmar alta |
| PW-A-04 | S | L | 1 | mostrar · disponible |
| PW-A-05 | S | Q | 0 | vacío |
| PW-A-06 | S | C | 1 | denegar |
| PW-A-07 | B | L | 0 | mostrar · sin informe |
| PW-A-08 | B | Q | 1 | informe |
| PW-A-09 | B | C | 0 | confirmar alta |
| PW-A-10 | X | L | 1 | omitir |
| PW-A-11 | X | Q | 0 | denegar |
| PW-A-12 | X | C | 1 | denegar |

### PW-R · Creación de informe válido

Longitudes en puntos de código tras normalizar. L texto limpio y E ambos campos con extremos blancos (incluida una secuencia CRLF en un extremo). Autora realizadora, informe ausente y reloj fijo. Todas las filas conservan el contenido normalizado y transitan a disponible.

| Fila | Hallazgos | Conclusiones | Extremos | Oráculo |
|---|---|---|---|---|---|
| PW-R-01 | 1 | 1 | L | Alta única con el texto normalizado |
| PW-R-02 | 1 | 4096 | E | Alta única con el texto normalizado |
| PW-R-03 | 4096 | 1 | E | Alta única con el texto normalizado |
| PW-R-04 | 4096 | 4096 | L | Alta única con el texto normalizado |

### PW-D · Incorporación DICOM válida

A atributo ausente y U valor 1. Se usa una referencia nueva acreditada, cuota suficiente y un objeto del perfil. Las muestras se generan de modo reproducible; 1×1 obliga a validar un byte cero de relleno. Todas las filas devuelven un recurso consultable con el mismo contenido.

| Fila | Filas | Columnas | NumberOfFrames | Oráculo |
|---|---|---|---|---|---|
| PW-D-01 | 1 | 1 | A | Alta única y recuperación byte a byte |
| PW-D-02 | 1 | 2048 | U | Alta única y recuperación byte a byte |
| PW-D-03 | 2048 | 1 | U | Alta única y recuperación byte a byte |
| PW-D-04 | 2048 | 2048 | A | Alta única y recuperación byte a byte |

### Comprobación matemática

Para cada matriz, enumerar el producto de niveles y proyectar sus tuplas sobre las tres parejas de columnas. Proyectar también las filas seleccionadas y comparar los conjuntos por pareja, incluyendo la posición de cada columna. Comprobación automatizada del diseño: **PW-A 12 + 8 + 6 = 26** y **PW-R y PW-D 4 + 4 + 4 = 12** en cada una. La diferencia de conjuntos está vacía en los tres casos. Las filas son mínimas en estos alcances, ya que cada fila aporta solo un par a la proyección de 12 (PW-A) o 4 (PW-R y PW-D). La cobertura matemática se refiere al diseño, sin convertirla en resultados de ejecución.

Para PW-A, la paridad de la suma de los índices de vínculo y operación determina la presencia del informe. Se cubren las 12 parejas vínculo–operación y cada uno de esos niveles aparece con ambos estados. PW-R y PW-D usan paridad binaria de las dos primeras columnas para la tercera; fijar cualquier par determina una fila.

## 5. Correspondencia prevista con JUnit y calidad

| Suite candidata | Evidencia prevista |
|---|---|
| `GestionInformesImagenesAdaptadorTest` | A, B03 y N. Usar sesiones reales y controlar precedencia, denegación, identidad y revocación. |
| `ServicioInformesImagenesTest` | B, C, D, E, K01, PW-A y PW-R. Verificar autorización, oráculos y estado del informe. |
| `IncorporacionDicomCu09Test` | F–J, K02, K03 y PW-D. Fixtures sintéticos, validación de perfil y límites, recuperación íntegra. |
| `ConsistenciaCu09Test` | L, M y carreras N. Repositorios instrumentados y barreras deterministas. |
| `IntegracionInformesCu09Test` | O y P. Composición real con CU10 y regresión de contratos y modelo. |

Al implementar y aprobar las pruebas, ejecutar `mvn -o -Djava.awt.headless=true clean verify` tras preparar la caché necesaria. Registrar pruebas reales por módulo y clase, cobertura JaCoCo y duplicación. Referencia anterior de `develop`: **2.130 pruebas superadas**. Criterios de aceptación: **líneas globales > 80 %, ramas ≥ 65 %, duplicación < 3 %, Each-Use 100 %, Pairwise 100 % de pares factibles**, y **0 fallos, errores u omisiones**. El objetivo de diseño se acreditará con los informes de ejecución y el recuento de niveles y pares observados.
