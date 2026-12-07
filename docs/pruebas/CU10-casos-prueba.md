# CU10 servidor · Diseño de pruebas propuesto

**Destino:** `docs/pruebas/CU10-casos-prueba.md`
**Trazabilidad:** RF10 · CU10 · issue de servidor #107 · caso de uso original #17
**Planificación:** Construcción · iteración 4 · release `v0.4.0`
**Rama:** `feature/CU10-servidor`
**Base de la rama:** `996627c2dc6a65379a15fd5494486c536a314bf3`
**Inicio real:** 05/12/2026 a las 20:14:38, Europe/Madrid
**Implementación de referencia:** `e002ee95c9cd945347ac011e920898797bec5e22`
**Estado:** pruebas implementadas. La sección 14 documenta la ejecución de cierre.

El diseño sigue la estructura de CU01 para sesiones y concurrencia, la de CU07 para particiones, Pairwise y trazabilidad JUnit, y la de CU13 para consistencia y restauración. Las 1.866 pruebas superadas corresponden a la regresión previa a las pruebas específicas de CU10. [Diseño de CU10](../diagramas/CU10-diseno-servidor.puml) · [Pruebas de CU01](CU01-casos-prueba.md) · [Pruebas de CU07](CU07-casos-prueba.md) · [Pruebas de CU13](CU13-casos-prueba.md)

## 1. Objetivo, alcance y trazabilidad

Verificar que el médico autenticado consulta las citas asignadas a su agenda y registra una única realización sobre una selección vigente. El éxito debe guardar la realización y cambiar conjuntamente cita y solicitud a `REALIZADA`. El hueco debe conservar su ocupación y su asociación. Cada rechazo debe conservar los datos clínicos previos.

| Trazabilidad RF10–CU10 | Casos |
|---|---|
| Consultar citas propias por fecha y devolver una selección utilizable | `CP-C-*`, `CP-A-*`, `CP-INT-01` |
| Autorizar cada llamada y verificar la asignación vigente | `CP-A-*`, `CP-R-02` a `CP-R-05`, `CP-CON-*` |
| Registrar la realización y normalizar incidencias | `CP-PW-*`, `CP-R-*`, `CP-T-*`, `CP-I-*` |
| Resolver modalidad y descripción mediante el catálogo | `CP-PW-*`, `CP-K-*` |
| Conservar historial, referencias, unicidad y compatibilidad del modelo | `CP-P-*`, `CP-INT-*`, `CP-CON-01`, `CP-CON-06` |
| Garantizar restauración y coherencia concurrente | `CP-F-01` a `CP-F-06`, `CP-CON-01` a `CP-CON-06` |
| Comprobar la regresión de los módulos | `CP-REG-01` |

Las operaciones públicas bajo prueba son `consultarCitas(LocalDate)` y `registrarRealizacion(DatosRealizacionPruebaDto)`. Los casos de servicio, persistencia y restauración complementan el contrato público y permiten observar el estado exacto de los almacenes.

## 2. Componentes, precondiciones y datos

### Montajes previstos

| Montaje | Componentes reales | Dependencias controladas |
|---|---|---|
| Integración de contrato | Composición, `ServicioSesiones`, adaptador, servicio, entidades y repositorios compartidos. Las sesiones se abren y revocan mediante las operaciones reales. | Proveedor SSO, `ResolutorIdentidadRealizacion`, `CatalogoTiposPrueba`, reloj clínico y fuente monotónica de sesiones. |
| Servicio y persistencia | `OperacionesCitas`, `ServicioRealizacionPruebas` y repositorios concretos. Permite conservar referencias de lectura y preparar inconsistencias deliberadas. | Catálogo local y reloj clínico. Las inconsistencias se preparan en los almacenes reales antes de ejecutar la operación. |
| Fallos y concurrencia | Mismo servicio, coordinador y almacenes. Las variantes instrumentadas delegan en la escritura real. | Inyección de una excepción antes o después de escribir, o pausa controlada en ese punto para ordenar una carrera. |

El resolutor recibe el DNI autenticado y devuelve el ID profesional de agenda mediante una tabla de prueba. El catálogo devuelve modalidad y descripción únicamente para códigos sintéticos del escenario. Las variantes de proveedor devuelven los valores o lanzan la excepción indicada por el caso. Ningún doble replica la autorización, la citación, el registro o la restauración.

### Datos base

- Dos médicos con sesiones reales, `M1` y `M2`, y dos pacientes sintéticos, `P1` y `P2`. Para el caso base, `M1` figura en el hueco y `M2` puede figurar como solicitante. Así se comprueba que la asignación prevalece sobre la autoría de la solicitud.
- Cita `C1` con solicitud `S1` en `CITADA` y hueco `H1` en `OCUPADO`, asociado a `C1`. Cita y solicitud coinciden en paciente y código. La fecha de la cita coincide con el inicio de `H1`. La selección base se obtiene de la consulta o se reproduce con sus tres valores exactos.
- Fecha base `2026-02-10T10:00` en `Europe/Madrid`, equivalente a `2026-02-10T09:00:00Z`. El reloj del registro es independiente de la fuente temporal de sesiones. Se puede inyectar con zona UTC para demostrar que el servicio aplica la zona clínica.
- Catálogo local con una entrada sintética completa. Toda prueba comienza con almacenes propios. Para bajas lógicas, se asigna primero la cita con el paciente activo y luego se tramita la baja mediante CU12.
- Para ordenar consultas, usar dos citas propias a la misma hora con IDs distintos, otra cita posterior insertada primero y controles de otro día y otro médico. El empate puede prepararse en los repositorios reales del montaje de servicio.

### Oráculos comunes

| Código | Comprobación |
|---|---|
| **OK** | Un `RegistroRealizacionDto` con ID no vacío. La lectura recupera una única realización por cita, con el mismo ID y fecha del DTO, las referencias esperadas, modalidad y descripción del catálogo, el texto normalizado e `informeDisponible=false`. Cita y solicitud quedan `REALIZADA`. El hueco sigue `OCUPADO` y asociado. Paciente y registros testigo conservan todos sus campos. |
| **IN** | `IllegalArgumentException` por entrada incompleta o inválida. Conservación de la instantánea de negocio. |
| **SEG** | `SecurityException` por sesión, identidad o asignación no verificable. Conservación de la instantánea y ausencia de DNI o datos ajenos en la respuesta. |
| **EST** | `IllegalStateException` por selección obsoleta, incoherencia, estado, temporalidad, duplicado o catálogo. Conservación de la instantánea de negocio. |
| **FAL** | `IllegalStateException` tras fallo recuperable de escritura. Restauración completa, realización testigo intacta y reintento posterior con resultado **OK**. |

La instantánea incluye campos de cita, solicitud, hueco, paciente y realizaciones relevantes. Se compara campo a campo, porque `equals` de `Cita` y de `PruebaRealizada` se basa en el ID. Cuando el caso requiera demostrar **cero escrituras**, el montaje instrumentado registra las llamadas de escritura, además de comparar el estado final. La renovación de actividad o la retirada de una sesión expirada se evalúan aparte de los almacenes de negocio.

## 3. Particiones, valores límite y Each-Use

Cada valor enumerado en una fila se ejecutará como variante independiente cuando comparta preparación y oráculo. Las variantes negativas mantienen válidas las demás condiciones para alcanzar la comprobación que se quiere probar.

| Factor | Niveles y límites | Casos que los cubren |
|---|---|---|
| Fecha de consulta | Día con citas, día sin citas, `null` | `CP-C-01` a `CP-C-03` |
| Titularidad | Médico asignado, otro médico, cita inexistente | `CP-C-01`, `CP-A-01`, `CP-A-07`, `CP-A-08` |
| Estado de cita | `PROGRAMADA`, `CONFIRMADA`, `CAMBIO_SOLICITADO`, `CANCELADA`, `REALIZADA` | `CP-C-04`, `CP-PW-*`, `CP-R-03`, `CP-R-06` |
| Sesión | Vigente, referencia inválida, inactividad, vida absoluta, revocación | `CP-A-01` a `CP-A-04` |
| Rol | `MEDICO`, `PACIENTE`, `ADMINISTRATIVO`, `ADMINISTRADOR` | `CP-A-01`, `CP-A-05` |
| Resolución profesional | Válida, `Optional.empty()`, ID `""`, ID blanco, retorno `null`, excepción | `CP-A-01`, `CP-A-06` |
| Entrada de registro | DTO válido y nulo. IDs válidos, nulos, vacíos y blancos. Fecha observada válida y nula | `CP-PW-*`, `CP-R-01` |
| Selección observada | Ambos valores coinciden, solo cambia hueco, solo cambia fecha, cambian ambos | `CP-PW-*`, `CP-R-02` |
| Vínculos | Válidos, ausentes, cruzados, con estado incompatible o discrepancia de paciente, tipo u hora | `CP-C-05`, `CP-PW-*`, `CP-R-04`, `CP-R-05` |
| Realización previa | Ausente, presente, presente con cita abierta incoherente | `CP-PW-*`, `CP-R-06`, `CP-R-07` |
| Paciente | Activo, dado de baja después de citar | `CP-PW-*`, `CP-INT-02` |
| Instante de registro | `−1 ns`, igualdad, `+1 ns`, posterior en otro día | `CP-T-01`, `CP-PW-*` |
| Hora programada en Madrid | Única, ambigua, inexistente, válida a ambos lados de cada transición | `CP-PW-*`, `CP-T-02` a `CP-T-06` |
| Incidencias | `null`, vacío, blancos, un carácter, texto, blancos exteriores, saltos interiores | `CP-PW-*`, `CP-I-01` |
| Catálogo | Metadatos válidos, ausentes, modalidad nula, descripción nula, vacía o blanca, retorno `null`, excepción | `CP-PW-*`, `CP-K-01` a `CP-K-04` |
| Fallo de escritura | Antes y después de cada una de las tres escrituras | `CP-F-01` a `CP-F-06` |

**Restricciones.** Una cita cancelada por CU13 pierde su asignación vigente y se rechaza por acceso. Para aislar la comprobación del estado `CANCELADA`, se prepara además una variante deliberadamente incoherente con el hueco todavía enlazado. Un rechazo de sesión se prueba antes de modificar argumentos o catálogo. Un rechazo de asignación se prueba antes de comparar la selección. Los valores fuera del dominio de una operación se cubren en sus casos dirigidos, fuera de la matriz Pairwise.

## 4. Matriz Pairwise del registro válido

La matriz combina cuatro factores después de fijar sesión médica autorizada, selección vigente, vínculos coherentes y catálogo completo. Todas las combinaciones de niveles de esta matriz son factibles.

- **Estado:** `PROGRAMADA`, `CONFIRMADA`.
- **Instante:** exacto, `+1 ns`, `+1 día` respecto al instante programado.
- **Incidencias:** `null`, blancos (`"   "`), texto (`"Observación sintética"`).
- **Paciente:** activo, inactivo por baja posterior a la asignación.

| ID | Estado | Instante | Incidencias | Paciente | Resultado |
|---|---|---|---|---|---|
| `CP-PW-01` | PROGRAMADA | Exacto | `null` | Activo | **OK**, incidencia ausente |
| `CP-PW-02` | CONFIRMADA | Exacto | Blancos | Activo | **OK**, incidencia ausente |
| `CP-PW-03` | PROGRAMADA | Exacto | Texto | Inactivo | **OK**, texto conservado |
| `CP-PW-04` | CONFIRMADA | `+1 ns` | `null` | Inactivo | **OK**, incidencia ausente |
| `CP-PW-05` | PROGRAMADA | `+1 ns` | Blancos | Inactivo | **OK**, incidencia ausente |
| `CP-PW-06` | CONFIRMADA | `+1 ns` | Texto | Activo | **OK**, texto conservado |
| `CP-PW-07` | PROGRAMADA | `+1 día` | `null` | Activo | **OK**, incidencia ausente |
| `CP-PW-08` | CONFIRMADA | `+1 día` | Blancos | Activo | **OK**, incidencia ausente |
| `CP-PW-09` | PROGRAMADA | `+1 día` | Texto | Inactivo | **OK**, texto conservado |

### Comprobación matemática

Se enumeraron las proyecciones de las nueve filas sobre cada pareja de factores y se contaron los pares distintos. El denominador de cada pareja es el producto de sus cardinalidades, porque todos sus niveles son compatibles en este escenario. La revisión independiente confirmó el mismo resultado.

| Pareja | Factibles | Cubiertos |
|---|---:|---:|
| Estado × instante | 6 | 6 |
| Estado × incidencias | 6 | 6 |
| Estado × paciente | 4 | 4 |
| Instante × incidencias | 9 | 9 |
| Instante × paciente | 6 | 6 |
| Incidencias × paciente | 6 | 6 |
| **Total** | **37** | **37** |

**Cobertura de diseño: 37/37 pares, 100 %.** Nueve filas son el mínimo para estos factores, porque la pareja instante × incidencias exige nueve combinaciones y cada fila aporta una sola. El producto completo tendría 36 filas. La cobertura se limita a estos cuatro factores del registro válido. Los límites, rechazos y combinaciones con precedencia entre errores se verifican por separado.

## 5. Consulta de citas

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-C-01` | Consultar un día con citas propias válidas, citas ajenas y citas de otro día. | Solo aparecen las propias seleccionables del día. Cada DTO devuelve `idCita`, `idHueco`, DNI, código, fecha programada y estado exactos. Una cita futura del día puede aparecer en la consulta. |
| `CP-C-02` | Consultar un día sin huecos del médico. | Lista vacía e inmodificable. |
| `CP-C-03` | Consultar con fecha nula y sesión médica válida. | **IN**. |
| `CP-C-04` | Preparar cada uno de los cinco estados y controlar que el resto de datos permite aislar el filtro de estado. | Solo `PROGRAMADA` y `CONFIRMADA` se incluyen. |
| `CP-C-05` | En variantes independientes, introducir cita inexistente en la asociación del hueco, hueco no ocupado o sin asociación, enlace inverso distinto, fecha distinta del inicio, solicitud ausente o no `CITADA`, paciente o código distintos. Mantener una cita propia válida como testigo. | Se omite la entrada inconsistente y se conserva la testigo. |
| `CP-C-06` | Insertar en orden distinto al esperado y preparar un empate de fecha. Intentar añadir y reemplazar un elemento en el resultado. | Orden por fecha programada y después por ID. La lista rechaza ambas mutaciones. Los DTO conservan sus valores y una segunda consulta mantiene el resultado con los mismos datos. |

## 6. Autenticación y autorización

En `CP-A-02` a `CP-A-06`, probar **las dos operaciones públicas** con preparaciones independientes. Una consulta válida puede renovar la sesión y un registro válido cambia el estado de la cita.

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-A-01` | Abrir sesión `MEDICO`. Resolver el DNI a `M1`, asignado a `H1`, aunque `M2` sea el solicitante. | Lista propia y registro **OK**. El resolutor recibe el DNI autenticado y la realización identifica a `M1`. |
| `CP-A-02` | Referencia nula, malformada, desconocida con forma válida o alterada conservando el formato. Una variante combina sesión inválida y argumento nulo. | **SEG** antes de validar el argumento de negocio. El resolutor externo y el catálogo quedan sin invocar. |
| `CP-A-03` | Expirar por inactividad y por vida absoluta. Ejecutar a `límite−1 ns`, `límite` y `límite+1 ns`. En vida absoluta, mantener actividad reciente para aislarla. | Se admite justo antes del límite y se rechaza desde el límite inclusive. Usar sesiones independientes en cada variante. |
| `CP-A-04` | Crear el adaptador, cerrar la sesión real y volver a invocar con la misma referencia. | **SEG** en ambas operaciones. |
| `CP-A-05` | Abrir sesiones vigentes `PACIENTE`, `ADMINISTRATIVO` y `ADMINISTRADOR`. | **SEG** en ambas operaciones. El nivel `MEDICO` válido se cubre en `CP-A-01`. |
| `CP-A-06` | Sesión médica válida y resolutor que devuelve `Optional.empty()`, `Optional.of("")`, `Optional.of("   ")`, `null` o lanza una `RuntimeException` con un texto testigo. | **SEG** genérico. El texto testigo y la causa del proveedor quedan fuera de la respuesta. El catálogo queda sin invocar. |
| `CP-A-07` | Invocar el registro con `idCita` ajeno e inexistente. En ambos intentos, suministrar IDs y fecha observada con forma válida. | Mismo tipo y mensaje público de **SEG** en ambos casos, sin DNI, estado ni motivo de rechazo que revele la existencia de la cita. Cero escrituras. |
| `CP-A-08` | Con sesión de `M2`, consultar el día de `C1`. Preparar después el registro con una selección válida para la agenda de `M1`. | `C1` queda fuera de la consulta y el registro recibe **SEG**. Ser el solicitante no habilita la operación sobre el hueco de otro médico. |

## 7. Registro, incidencias y catálogo

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-R-01` | DTO nulo. Por separado, `idCita` e `idHuecoObservado` nulos, `""` o blancos, y fecha observada nula. | **IN** en cada variante. Un ID no blanco que identifica una cita inexistente se cubre en `CP-A-07`. |
| `CP-R-02` | Selección con solo el hueco distinto, solo la fecha distinta, o ambos distintos, manteniendo al médico autorizado sobre la asignación vigente. | **EST** por selección obsoleta, antes del reloj y del catálogo. Cero escrituras. Una reprogramación real se cubre además en `CP-CON-05`. |
| `CP-R-03` | Intentar registrar citas `CAMBIO_SOLICITADO`, `CANCELADA` y `REALIZADA`. Para aislar el filtro de estado, mantener la asignación verificable en el montaje. | **EST** en las tres variantes. Una cancelación real que libera el hueco produce **SEG**, cubierto en `CP-CON-03`. |
| `CP-R-04` | Cita heredada sin vínculos, hueco inexistente, `DISPONIBLE` o `BLOQUEADO`, asociación nula o a otra cita. | **SEG** por asignación no verificable. Cero escrituras. |
| `CP-R-05` | Asignación verificable con solicitud inexistente, `PENDIENTE_CITACION` o `REALIZADA`, DNI distinto, código distinto o inicio del hueco distinto de la hora de la cita. En esta última variante, enviar la hora exacta de la cita en la selección. | **EST** de coherencia en cada variante. Cero escrituras. |
| `CP-R-06` | Registrar una cita válida y repetir el mismo pedido con sesión vigente. | Primer intento **OK**. Segundo **EST**. Se conserva la única realización, con todos sus campos y el ID del primer intento. |
| `CP-R-07` | Preparar una realización previa para una cita todavía `PROGRAMADA` y con solicitud `CITADA`. | **EST**. Se conserva el registro previo y el resto de la instantánea. Aísla la comprobación de duplicado respecto al filtro de estado terminal. |
| `CP-I-01` | Variantes `""`, `"X"`, `"  texto  "` y `"  línea 1\nlínea 2  "`. | **OK**. Se guarda respectivamente `null`, `"X"`, `"texto"` y `"línea 1\nlínea 2"`. Las variantes `null`, blancos y texto ordinario se cubren en Pairwise. |
| `CP-K-01` | Catálogo devuelve `Optional.empty()` para el código correcto. | **EST** genérico y cero escrituras. |
| `CP-K-02` | Catálogo devuelve modalidad nula o descripción nula, vacía o blanca, en variantes separadas. | **EST** genérico y cero escrituras. |
| `CP-K-03` | Catálogo devuelve `null` en vez de `Optional`. | **EST** genérico y cero escrituras. |
| `CP-K-04` | Catálogo lanza `RuntimeException` con un texto testigo. | **EST** genérico, sin texto ni causa interna del proveedor. Cero escrituras. |

En los casos de catálogo se comprueba que recibe **el código de la solicitud**. Una discrepancia de código entre cita y solicitud se rechaza antes de llamar al proveedor en `CP-R-05`.

## 8. Temporalidad

Usar instantes UTC explícitos como datos de prueba. La fecha programada se prepara como hora local de la cita. Un reloj clínico controlado registra invocaciones a `instant()` y permite distinguir la primera lectura de una eventual segunda. La expiración de sesión usa su propia fuente monotónica.

| ID | Fecha programada y lectura del reloj | Resultado esperado |
|---|---|---|
| `CP-T-01` | Fecha base `2026-02-10T10:00`, reloj a `2026-02-10T08:59:59.999999999Z`. | **EST** por anticipación y una lectura. Igualdad, `+1 ns` y día posterior se cubren en la matriz. |
| `CP-T-02` | `2026-10-25T02:30`, hora ambigua. Reloj posterior a ambas posibles ocurrencias. | **EST** antes de consultar el catálogo y cero escrituras. El código actual rechaza antes de leer el reloj. |
| `CP-T-03` | `2026-03-29T02:30`, hora inexistente. Reloj posterior al salto. | **EST** antes de consultar el catálogo y cero escrituras. El código actual rechaza antes de leer el reloj. |
| `CP-T-04` | Primavera. `2026-03-29T01:59:59.999999999` con reloj `00:59:59.999999999Z` y `2026-03-29T03:00` con reloj `01:00Z`, en preparaciones separadas. | **OK** en los dos límites válidos. La fecha guardada y la devuelta coinciden con la hora local esperada en cada variante. |
| `CP-T-05` | Otoño. `2026-10-25T01:59:59.999999999` con reloj `2026-10-24T23:59:59.999999999Z` y `2026-10-25T03:00` con reloj `2026-10-25T02:00Z`, en preparaciones separadas. | **OK** en los dos límites válidos. La fecha guardada y la devuelta coinciden con la hora local esperada. |
| `CP-T-06` | Cita programada a `2026-10-25T01:55`. Reloj clínico en `2026-10-25T01:10Z`, cuya representación en Madrid es `02:10` en la segunda ocurrencia. | **OK**. La hora programada es única y anterior al instante real del registro. La restricción de ambigüedad se aplica a la programación. |
| `CP-T-07` | Registro válido con un reloj que devolvería un instante diferente si se leyera por segunda vez. | Exactamente una llamada a `instant()`. La realización recuperada y el DTO contienen la misma fecha local, derivada de la primera lectura. |

## 9. Entidad, persistencia e integración

| ID | Recorrido | Resultado esperado |
|---|---|---|
| `CP-P-01` | Registrar por el servicio real y leer como `LecturaPruebasRealizadas` por ID, por cita y por paciente. Incluir una realización de otro paciente y claves inexistentes. | Las tres lecturas recuperan los mismos valores. Las búsquedas ausentes devuelven `Optional.empty()` y la consulta de paciente excluye la realización ajena. La lista es inmodificable. |
| `CP-P-02` | Insertar en el repositorio real una segunda realización para la misma cita con otro ID y, por separado, otra cita con el mismo ID de prueba. | Ambas inserciones se rechazan. El registro previo conserva todos sus campos y los índices de lectura siguen siendo coherentes. |
| `CP-P-03` | Usar el constructor histórico de `PruebaRealizada` con y sin informe. Comparar objetos con igual ID y con ID distinto. | Se conserva el comportamiento histórico de accesores, disponibilidad, igualdad y `hashCode`. Los vínculos añadidos pueden estar ausentes en esas instancias. |
| `CP-INT-01` | Composición real. Alta de paciente, solicitud de prueba, hueco, asignación CU13, consulta CU10 y registro. Crear un segundo adaptador del mismo flujo y comprobar la cita desde CU01, la solicitud desde el contrato de consulta disponible o el montaje de repositorios, y el hueco desde CU14. Probar también el segundo adaptador con la selección original. | **OK** en el primero. El segundo comparte estado, excluye la cita ya realizada de su consulta y rechaza el duplicado. CU01 observa `REALIZADA`, CU13 rechaza modificar la cita, la solicitud está `REALIZADA`, CU15 la excluye de pendientes y CU14 conserva el hueco `OCUPADO`. |
| `CP-INT-02` | Dar de baja mediante CU12 después de asignar y registrar con sesión médica vigente. | **OK**. El paciente sigue inactivo y su ficha conserva todos sus campos. |
| `CP-INT-03` | Generar una solicitud con CU07, asignarla con CU13 y registrar con CU10 sobre el mismo flujo. Volver a procesar la ocurrencia de CU07 de forma controlada. | Existe una sola solicitud para la ocurrencia y conserva `REALIZADA`. La autoría de la solicitud y el médico asignado al hueco conservan sus papeles respectivos. |
| `CP-REG-01` | Tras implementar y aprobar las pruebas, ejecutar el reactor con Java 21 y `mvn -Djava.awt.headless=true clean verify`. | Superar la regresión de referencia y los nuevos casos, sin fallos, errores ni omisiones. Registrar el recuento real por módulo y clase y el resultado de cobertura de Maven. |

Para `CP-INT-03`, reutilizar el montaje de CU07 y su punto de reprocesamiento real con reloj controlado. Si el punto de entrada está limitado al paquete del servicio, ubicar el caso en ese paquete. La comprobación de `LecturaPruebasRealizadas` se hace en el montaje con referencia al repositorio real. La composición pública expone CU10 y no entrega el repositorio interno como API de cliente.

## 10. Restauración ante fallos parciales

Cada caso usa una preparación nueva, incluida una **realización testigo de otra cita**. Se arma un fallo de un solo uso después de preparar las entidades. En la variante posterior a la escritura, el repositorio instrumentado ejecuta `super` y después lanza. En la variante anterior, lanza antes de llamar a `super`. Los métodos reales de restauración permanecen activos.

| ID | Escritura y momento del fallo | Cambios parciales que se deben revertir |
|---|---|---|
| `CP-F-01` | Antes de `citas.guardar` | Ninguna escritura de negocio inicial llega a ejecutarse. |
| `CP-F-02` | Después de `citas.guardar` | Cita ya cambiada a `REALIZADA`. |
| `CP-F-03` | Antes de `solicitudes.actualizar` | Cita ya cambiada a `REALIZADA`. |
| `CP-F-04` | Después de `solicitudes.actualizar` | Cita y solicitud ya cambiadas a `REALIZADA`. |
| `CP-F-05` | Antes de `realizaciones.insertar` | Cita y solicitud cambiadas, realización aún ausente. |
| `CP-F-06` | Después de `realizaciones.insertar` | Cita y solicitud cambiadas y realización ya visible dentro del almacén bajo su monitor. |

Los seis casos aplican **FAL**. Verificar que la escritura objetivo se alcanzó y que las posteriores quedaron sin ejecutar, que la cita y la solicitud recuperaron todos sus valores originales, que el hueco y el paciente siguen intactos y que la realización testigo conserva ID y contenido. En `CP-F-06`, capturar el ID del intento y comprobar su ausencia también por ID. Reintentar con la misma selección y comprobar **OK**, una sola realización para la cita y conservación de la testigo.

## 11. Concurrencia determinista

Usar dos tareas con los **mismos monitores reales** y dos adaptadores o puntos de entrada apropiados. Pausar la primera operación dentro de su primera escritura con un `CountDownLatch`, una vez adquiridos los monitores. Arrancar la segunda y comprobar con `ThreadMXBean`, dentro de un plazo, que está `BLOCKED` en el monitor de agendas y que el propietario es el primer hilo. Liberar después el primer intento. Una señal previa a la llamada solo acredita que la tarea arrancó, por lo que se complementa con la observación del monitor.

Acotar `await`, `Future.get` y la terminación del ejecutor. Liberar la pausa en `finally`. El oráculo combina el resultado de ambas tareas, el estado final y la ausencia de mutaciones parciales. La coordinación del orden no depende de `Thread.sleep`.

| ID | Orden controlado | Resultado esperado |
|---|---|---|
| `CP-CON-01` | Registro A y registro B sobre la misma selección. A entra primero. Enviar incidencias distintas. | A obtiene **OK**. B recibe **EST**. Una sola realización, con ID, fecha e incidencias de A. |
| `CP-CON-02` | Registro primero, cancelación CU13 después. | Registro **OK**. CU13 rechaza la cita terminal con `IllegalArgumentException`. Solicitud realizada y hueco ocupado. |
| `CP-CON-03` | Cancelación CU13 primero, registro después. | Cita `CANCELADA`, solicitud `PENDIENTE_CITACION` y hueco libre. CU10 devuelve **SEG** porque la asignación dejó de ser verificable. Realización ausente. |
| `CP-CON-04` | Registro primero, reprogramación CU13 después. | Registro **OK**. CU13 rechaza la cita terminal y el hueco de destino permanece libre. |
| `CP-CON-05` | Reprogramación CU13 primero, registro con la selección antigua después. Destino del mismo médico, distinto hueco y hora. Ambos horarios anteriores al reloj. | CU13 deja la cita `PROGRAMADA`, la solicitud `CITADA`, origen libre y destino ocupado. CU10 devuelve **EST** por selección obsoleta. Realización ausente. |
| `CP-CON-06` | Dos registros sobre citas distintas, con cada pareja de cita, solicitud y hueco independiente. | Ambos completan **OK** con IDs de prueba distintos y referencias propias. Se conserva una realización por cita y cada hueco queda asociado a la suya. El resultado admite la serialización del coordinador compartido. |

## 12. Correspondencia prevista con JUnit

Usar JUnit Jupiter y el patrón preparación, acción y comprobación. Las particiones y la matriz se expresarán mediante pruebas parametrizadas con un nombre de invocación que muestre el identificador de caso. Los recuentos de pares se comprobarán proyectando las filas de la matriz sobre cada pareja de factores, independientemente de los contadores de cobertura de código.

| Clase prevista | Métodos previstos | Casos |
|---|---|---|
| `GestionRealizacionPruebasAdaptadorTest` | `admiteSoloSesionMedicaVigente`, `rechazaIdentidadNoVerificable`, `equiparaCitaAjenaEInexistente` | `CP-A-01` a `CP-A-08` |
| `ServicioRealizacionPruebasTest` | `consultaCitasSeleccionables`, `ordenaYDevuelveListaInmodificable`, `registraSegunMatrizPairwise`, `rechazaRegistroInvalido`, `normalizaIncidencias`, `rechazaMetadatosInvalidos`, `validaInstanteProgramado` | `CP-C-*`, `CP-PW-*`, `CP-R-*`, `CP-I-*`, `CP-K-*`, `CP-T-*` |
| `RepositorioPruebasRealizadasTest` | `recuperaRealizacionPorSusReferencias`, `impideDuplicadosPorIdYPorCita` | `CP-P-01`, `CP-P-02` |
| `CompatibilidadPruebaRealizadaCu10Test` | `conservaConstructorHistoricoEIgualdad` | `CP-P-03` |
| `RestauracionRealizacionPruebasTest` | `restauraYPermiteReintentar` | `CP-F-01` a `CP-F-06`, una invocación independiente por punto y momento |
| `ConcurrenciaRealizacionPruebasTest` | `serializaRegistrosDuplicados`, `coordinaCancelacion`, `coordinaReprogramacion`, `registraCitasIndependientes` | `CP-CON-01` a `CP-CON-06` |
| `RealizacionPruebasCu10IntegracionTest` | `comparteFlujoDeCitacion`, `registraTrasBajaLogica`, `conservaSolicitudDeSeguimientoRealizada` | `CP-INT-01` a `CP-INT-03` |

## 13. Criterios de aceptación y limitaciones

- Todos los niveles de la tabla Each-Use deben tener al menos una invocación trazable. Las nueve filas Pairwise deben acreditar las seis proyecciones y **37/37 pares factibles**.
- Cada éxito debe comprobar el estado conjunto y la lectura posterior. Cada rechazo debe conservar la instantánea de negocio y, donde se exige, acreditar cero escrituras. Los seis fallos inyectados deben acreditar restauración y reintento.
- Las carreras deben completar dentro de los límites de espera y demostrar el orden controlado antes de evaluar el estado final. Los casos de seguridad deben comprobar equivalencia del rechazo ajeno e inexistente y ausencia de detalles de proveedores.
- La verificación posterior deberá registrar resultados reales de Surefire y JaCoCo con los controles Maven vigentes. La cobertura Pairwise es una propiedad de la selección de casos.
- El repositorio es en memoria y la coordinación se estudia dentro de una JVM. El diseño no acredita durabilidad tras reinicio ni coordinación distribuida.
- El registro tardío guarda el momento de registro. Una hora programada ambigua o inexistente se rechaza conforme a la política provisional. La selección tampoco distingue una reprogramación seguida de vuelta al mismo hueco y hora.
- Las pruebas usan proveedores sintéticos de identidad y catálogo. Su éxito no acredita la conexión con proveedores reales. Siguen pendientes los acuerdos de consumo con CU08, CU09 y CU03.

### Criterios de calidad del equipo

| Métrica | Criterio de aceptación |
|---|---|
| Cobertura de líneas | Mínimo del **75 %**. |
| Cobertura de ramas | Mínimo del **65 %**. |
| Objetivo de cobertura | Superior al **80 %**. |
| Duplicación | Inferior al **3 %**. |
| Resultado de la suite | **Cero fallos, errores y omisiones injustificadas**. |

Estos valores son criterios de aceptación. Los **37/37 pares** describen la cobertura matemática del diseño. La sección 14 recoge por separado las métricas de código observadas.

### Acuerdos inter-CU pendientes

| CU | Acuerdo pendiente |
|---|---|
| CU08 | Presentación del estado `REALIZADA` de la solicitud y del hueco que sigue `OCUPADO` tras la realización. |
| CU09 | Enlace de informes e imágenes por `idPrueba` y criterio de disponibilidad del informe. |
| CU03 | Consumo del mismo histórico, significado de la fecha de registro, modalidad histórica y visibilidad de incidencias clínicas. |

Queda pendiente conectar un proveedor profesional autorizado para CU10 y un catálogo con modalidad y descripción. La reutilización del proveedor de CU07 requiere confirmar el alcance de su autorización y la equivalencia del ID con la agenda. CU17 no aporta esos metadatos de catálogo en la línea base.

## 14. Resultados de ejecución

### 14.1. Línea base y entorno

La ejecución de cierre se realizó el 05/12/2026 y terminó a las 22:26:18, Europe/Madrid. El comando ejecutado desde la raíz fue `mvn -Djava.awt.headless=true clean verify`, con Java 21.0.13.1 y Maven 3.9.16, sobre `2c0da93d0a87617db7a4cad2f2f4dc988dff6944`.

| Módulo | Versión efectiva | Resultado del reactor |
|---|---|---|
| Padre `radiodiagnostico` | `0.1.0-SNAPSHOT` | SUCCESS |
| Contratos | `0.5.0-SNAPSHOT` | SUCCESS |
| Cliente | `1.10.0-SNAPSHOT` | SUCCESS |
| Servidor | `1.5.0-SNAPSHOT` | SUCCESS |

La propiedad `contratos.version` vale `0.5.0-SNAPSHOT` para los consumidores del reactor. La release objetivo de la iteración es `v0.4.0`.

### 14.2. Surefire y trazabilidad ejecutada

| Módulo | Pruebas | Fallos | Errores | Omisiones |
|---|---:|---:|---:|---:|
| Padre | 0 | 0 | 0 | 0 |
| Contratos | 0 | 0 | 0 | 0 |
| Cliente | 705 | 0 | 0 | 0 |
| Servidor | 1.302 | 0 | 0 | 0 |
| **Total** | **2.007** | **0** | **0** | **0** |

| Clase nueva de servidor | Trazabilidad | Pruebas superadas |
|---|---|---:|
| `GestionRealizacionPruebasAdaptadorTest` | `CP-A-01` a `CP-A-08` | 41 |
| `ServicioRealizacionPruebasTest` | `CP-C-*`, `CP-PW-*`, `CP-R-*`, `CP-T-*`, `CP-I-*` y `CP-K-*` | 80 |
| `RepositorioPruebasRealizadasTest` | `CP-P-01` y `CP-P-02` | 3 |
| `CompatibilidadPruebaRealizadaCu10Test` | `CP-P-03` | 2 |
| `RestauracionRealizacionPruebasTest` | `CP-F-01` a `CP-F-06` | 6 |
| `ConcurrenciaRealizacionPruebasTest` | `CP-CON-01` a `CP-CON-06` | 6 |
| `RealizacionPruebasCu10IntegracionTest` | `CP-INT-01` a `CP-INT-03` | 3 |
| **Total CU10** | **60 identificadores funcionales** | **141** |

`CP-REG-01` corresponde a la ejecución del reactor. Pasaron las 1.866 pruebas de regresión previas y las 141 nuevas. Los recuentos se obtuvieron de los XML de Surefire de cada módulo.

- **Each-Use.** Los niveles de la sección 3 quedaron representados en las invocaciones parametrizadas y los casos dirigidos.
- **Pairwise.** Pasaron las nueve combinaciones y la comprobación JUnit independiente de las seis proyecciones. Los recuentos fueron 6, 6, 4, 9, 6 y 6, para **37/37 pares factibles** del registro válido.
- **Restauración.** Pasaron los seis fallos antes y después de escribir en cada almacén. En cada caso se comprobó la instantánea restaurada, la conservación de la realización testigo y el éxito del reintento.
- **Concurrencia.** Pasaron los seis escenarios: registro duplicado, cancelación y reprogramación en ambos órdenes, y registros independientes. Se verificaron el monitor esperado, su propietario y los estados finales con esperas acotadas.

### 14.3. JaCoCo

Se consultaron los informes `target/site/jacoco/jacoco.xml` generados por el reactor, con JaCoCo 0.8.16. Los controles configurados para cliente y servidor se superaron.

| Alcance | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| `ServicioRealizacionPruebas` | 80/82 | 84/88 |
| `GestionRealizacionPruebasAdaptador` | 27/27 | 6/6 |
| `RepositorioPruebasRealizadas` | 19/20 | 8/10 |
| `ComposicionCitasAdministrativas.ConRealizacionPruebas` | 6/6 | 0/0 |
| **Total de las cuatro clases medidas de CU10** | **132/135 (97,78 %)** | **98/104 (94,23 %)** |
| Servidor global | 1.524/1.585 (96,15 %) | 684/766 (89,30 %) |
| Cliente global | 3.443/3.618 (95,16 %) | 1.045/1.244 (84,00 %) |

El total específico es la suma de las cuatro clases indicadas en el informe de la suite completa. Las clases compartidas y los DTO quedan fuera de ese subtotal. La cobertura de código y los 37/37 pares se miden por separado.

### 14.4. Duplicación medida anteriormente

Se conserva la medición obtenida al verificar el commit de pruebas con `mvn -o org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd`, motor PMD 7.7.0. Entre ese commit y la ejecución de cierre, los cambios de producción se limitaron a las tres referencias de versión en los POM.

Se contaron las líneas físicas únicas de los intervalos duplicados en `target/cpd.xml` frente a las líneas no vacías de Java de producción de cada módulo. El umbral es de 100 tokens. El análisis se hizo por módulo y excluye las pruebas, los fragmentos inferiores al umbral y la duplicación entre módulos.

| Módulo | Líneas duplicadas / líneas contabilizadas | Duplicación |
|---|---:|---:|
| Contratos | 0/445 | 0 % |
| Cliente | 38/5.822 | 0,65 % |
| Servidor | 0/3.682 | 0 % |

### 14.5. Correcciones y alcance de la evidencia

Antes del cierre se corrigió la comparación de horas locales, que podía ordenar mal los instantes durante el cambio horario. El registro compara instantes en `Europe/Madrid` y rechaza horas programadas ambiguas o inexistentes antes de escribir. También se normalizaron las respuestas nulas y excepciones de los proveedores hacia rechazos de contrato sin exponer detalles internos. La consulta del catálogo quedó especificada como local y sin E/S durante la coordinación. El diagrama de registro representa una única escritura coordinada y detalla su salida excepcional en la secuencia de restauración.

La ejecución de cierre no registró fallos. Las pruebas de integración usan proveedores sintéticos y repositorios en memoria. Sigue pendiente conectar los proveedores reales de identidad profesional y catálogo en la composición conjunta. La fecha guardada corresponde al momento del registro en el servidor, también en registros tardíos. El rechazo de horas ambiguas o inexistentes es una política provisional del modelo local de fecha. Los acuerdos con CU08, CU09 y CU03 siguen pendientes conforme a la sección 13.
