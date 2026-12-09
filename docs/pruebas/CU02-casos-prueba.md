# Diseño de pruebas — CU02

## Objetivo, requisitos y clases bajo prueba

CU02 corresponde a RF02, recibir notificaciones y recordatorios para las citas, informes y preparación previa. Este diseño cubre el módulo `servidor` de la rama `bugfix/CU02-refactor-servicio`. Se preparan pruebas unitarias del servicio real para consultar todas las notificaciones propias, consultar las pendientes y marcar una como leída. En esta fase se documentan resultados esperados.

| Elemento | Responsabilidad y alcance |
| --- | --- |
| `GestionNotificacionesPacienteService` | Valida entradas, resuelve al principal en cada llamada, comprueba DNI y rol, filtra las pendientes y delega el marcado. [Servicio](../../servidor/src/main/java/es/uclm/esi/iso2/servicio/GestionNotificacionesPacienteService.java) |
| `GestionNotificacionesPaciente` | Contrato interno de las tres operaciones. [Interfaz](../../servidor/src/main/java/es/uclm/esi/iso2/servicio/GestionNotificacionesPaciente.java) |
| `Notificacion` y `TipoNotificacion` | Modelo real. Datos obligatorios, tres tipos, fecha `LocalDateTime` y estado de lectura inicialmente falso e idempotente según D-007. [Notificación](../../servidor/src/main/java/es/uclm/esi/iso2/modelo/Notificacion.java) · [Tipos](../../servidor/src/main/java/es/uclm/esi/iso2/modelo/TipoNotificacion.java) |
| `IdentidadPaciente` | Dependencia inyectada. Cada llamada devuelve un `Optional<Principal>` con DNI y rol, o vacío cuando no hay identidad admitida. En las futuras pruebas unitarias se controlará esta respuesta. [Identidad](../../servidor/src/main/java/es/uclm/esi/iso2/integracion/IdentidadPaciente.java) |
| `AlmacenNotificaciones` | Dependencia inyectada. Entrega copias del titular y aplica el cambio de forma atómica por DNI e ID. En las futuras pruebas se controlarán las respuestas y se observarán las llamadas y el cambio recibido. La atomicidad del almacenamiento corresponde a su futura implementación. [Almacén](../../servidor/src/main/java/es/uclm/esi/iso2/persistencia/AlmacenNotificaciones.java) |

D-0011 exige integrar el piloto y revisar la seguridad y la tolerancia a fallos. D-0012 sitúa la lógica en el servicio real. D-0013 reserva la exposición al cliente para un contrato compartido. Se toman como referencia la tabla de combinaciones y la trazabilidad de CU00. [DECISIONS.md](../../DECISIONS.md) · [Diseño de CU02](../diagramas/CU02-diseno-servidor.puml) · [Referencia CU00](CU00-casos-prueba.md)

**Alcance pendiente de RF02.** La generación y entrega de los tres tipos sigue pendiente. Para citas faltan los estados elegibles, la antelación y la reacción ante cambios y cancelaciones. Para informes falta fijar el hecho que acredita disponibilidad para el paciente. Para preparación previa faltan la fuente autorizada y el comportamiento cuando no haya instrucciones. Quedan por acordar el canal, el contrato cliente-servidor, la persistencia concreta, la recuperación y la auditoría. Los avisos de prueba se precargan para probar las operaciones existentes. Su presencia acredita únicamente que estas operaciones pueden tratar esos datos en el escenario diseñado. [Pendientes del diseño](../diagramas/CU02-diseno-servidor.puml#L117)

## Técnicas y datos de prueba

### Datos ficticios comunes

| Referencia | DNI | Precondición |
| --- | --- | --- |
| A | `12345678A` | Principal `PACIENTE`. Tiene `N1` y `N2` en la preparación base. |
| B | `99999999X` | Principal `PACIENTE`. Tiene `N3` en la preparación base. |
| C | `99999999Z` | Principal `PACIENTE`. Almacén sin avisos de C. |

| Aviso | ID | Titular | Tipo | Mensaje | Fecha de envío |
| --- | --- | --- | --- | --- | --- |
| N1 | `NOTIF-001` | A | `RECORDATORIO_CITA` | `Recuerde su cita de prueba` | `2026-04-14T09:00` |
| N2 | `NOTIF-002` | A | `PREPARACION_PREVIA` | `Instrucciones ficticias de preparación` | `2026-04-13T18:30` |
| N3 | `NOTIF-003` | B | `DISPONIBILIDAD_INFORME` | `Está disponible su informe de prueba` | `2026-04-12T12:15` |

Cada CP comienza con dependencias y estado nuevos. La preparación base contiene los tres avisos sin leer. `Nx(false)` y `Nx(true)` identifican todos los campos de la tabla y el estado de lectura. Comprobar los campos por separado, porque `Notificacion.equals` solo compara el ID. En los oráculos, el orden de la lista es el que entrega el almacén preparado para ese caso.

### Particiones y límites

| Factor | Valores representativos |
| --- | --- |
| Operación | `T` = `consultarNotificaciones`, `P` = `consultarNotificacionesNoLeidas`, `M` = `marcarComoLeida`. |
| DNI de la petición | `D0` = `null`, `D1` = `""`, `D2` = `" "` (un espacio), `D3` = `"12345678A"`. Las tres primeras clases se rechazan con la misma excepción y conservan la regresión del piloto. `D3` cubre texto no blanco con principal coincidente o no coincidente. |
| ID de la petición | `I0` = `null`, `I1` = `""`, `I2` = `" "`, `I3` = `"NOTIF-001"`. `—` indica que la operación carece de ese parámetro. En los casos funcionales se distinguen ID propio pendiente, propio leído, ajeno y ausente. |
| Identidad inyectada | `A` = `Principal("12345678A", PACIENTE)`, `B` = `Principal("99999999X", PACIENTE)`, `S` = `Optional.empty()`, `MED`, `ADM` y `SYS` = principal con DNI de A y roles `MEDICO`, `ADMINISTRATIVO` y `ADMINISTRADOR` respectivamente. El perfil `S` representa cualquier sesión cuya identidad ya no esté admitida. |
| Resultado del almacén | Para consultas, cero avisos, solo pendientes, solo leídos o mezcla. Para marcado, `true` al encontrar un aviso propio, `false` si falta o es ajeno. Para ambos, fallo de la dependencia, probado por propagación. |
| Constructor de `Notificacion` | En ID, DNI y mensaje, `0` = `null`, `E` = `""`, `B` = `" "`, `V` = un carácter no blanco, concretamente `"I"` para ID, `"D"` para DNI y `"M"` para mensaje. Tipo `0` = `null`, `C` = `RECORDATORIO_CITA`, `P` = `PREPARACION_PREVIA`, `I` = `DISPONIBILIDAD_INFORME`. Fecha `0` = `null`, `V` = `LocalDateTime.of(2026, 4, 14, 9, 0)`. |
| Constructor del servicio | Identidad y almacén presentes o nulos, de forma independiente. Como instancias presentes se usarán las dependencias de la preparación base. |

Los límites aplicables son texto de longitud cero frente a un carácter con contenido o un único espacio, y lista con cero frente a un aviso. El modelo acepta un carácter no blanco en cada texto obligatorio. El servicio compara DNI e ID de forma literal. CP-F14 y CP-F15 fijan esa comparación sin incorporar reglas de formato o longitud. `LocalDateTime` se prueba como valor presente o nulo. CU02 carece de límites de fechas, antelación y tamaños en sus contratos actuales.

### Cobertura de combinaciones

| Matriz | Parejas factibles cubiertas por el diseño | Each-use |
| --- | --- | --- |
| Operación, DNI, ID e identidad (CP-S01 a CP-S45) | `110/110`. Operación × DNI `12/12`, operación × ID `6/6`, operación × identidad `18/18`, DNI × ID `20/20`, DNI × identidad `24/24`, ID × identidad `30/30`. | CP-S01, CP-S14, CP-S19, CP-S32, CP-S36 y CP-S37 contienen al menos una vez cada operación, clase de DNI, clase de ID o ausencia de parámetro y perfil de identidad. CP-S01 a CP-S18 ejercitan cada perfil con entradas válidas, sin que un error de entrada oculte su efecto. |
| Constructor de `Notificacion` (CP-N01 a CP-N25) | `128/128`. Seis pares entre factores de cuatro niveles, `16/16` combinaciones en cada uno. Cuatro pares con fecha, `8/8` en cada uno. | CP-N01, CP-N13, CP-N16 y CP-N17 contienen todos los valores. CP-N02 a CP-N12 aíslan cada entrada inválida para que su validación sea observable y CP-N01, CP-N14 y CP-N15 construyen los tres tipos válidos. |
| Tipo de consulta y conjunto accesible (CP-F01 a CP-F08) | `8/8`. Las dos consultas se cruzan con los cuatro conjuntos de avisos del titular. | CP-F01, CP-F04, CP-F05 y CP-F07 cubren ambos tipos de consulta y los cuatro conjuntos. CP-F10 a CP-F13 cubren cada resultado funcional del marcado. |
| Dependencias del constructor del servicio (CP-Q01 a CP-Q04) | `4/4`. Cada combinación de identidad presente/nula y almacén presente/nulo. | CP-Q01 y CP-Q04 contienen ambos valores de las dos dependencias. CP-Q02 y CP-Q03 aíslan cada dependencia nula. |

La única restricción de la matriz de entradas vincula operación e ID. Las consultas carecen de ID y el marcado exige probar un valor de ese parámetro, incluido `null`. Los pares imposibles son `T` o `P` con `I0` a `I3` y `M` con `—`. En el resto de pares se conservan las entradas dobles inválidas. El servicio valida primero el DNI, después el ID en el marcado y finalmente la identidad. El constructor de `Notificacion` valida en orden ID, DNI, tipo, mensaje y fecha. Así se determina el error esperado aunque una fila contenga varios errores.

Estado, titularidad y respuesta del almacén solo se observan después de validar y autorizar. Los casos funcionales usan entradas válidas. Cuando el aviso falta o es ajeno, el estado de un aviso propio carece de valor aplicable. La expiración y la revocación se traducen en la misma respuesta `Optional.empty()` para este servicio. Las pruebas de secuencia cubren cambios de estado y de identidad entre llamadas. Los límites temporales de sesión pertenecen a CU00/CU01. Las pruebas de calendario, de transporte, de recuperación del almacenamiento real y de entrega requieren las dependencias y reglas pendientes.

## Casos de prueba

### Servicio real. Matriz de entrada y autorización

Cada fila usa la preparación base. La tupla indica `operación / DNI / ID / identidad`. Los oráculos abreviados fijan estos resultados y efectos:

| Código | Resultado exacto |
| --- | --- |
| `VD` | `IllegalArgumentException("El dniPaciente no puede ser nulo ni estar en blanco")`. Cero llamadas a identidad y almacén. |
| `VI` | `IllegalArgumentException("El idNotificacion no puede ser nulo ni estar en blanco")`. Cero llamadas a identidad y almacén. |
| `SE` | `SecurityException("No hay una identidad de paciente autorizada.")`. Una llamada a `identidadActual()` y cero al almacén. |

Si `T` o `P` se admite, hay una llamada a `identidadActual()` y una a `consultarPorPaciente("12345678A")`. Si `M` se admite, hay una llamada a `identidadActual()` y una a `actualizarPorPacienteYId("12345678A", "NOTIF-001", cambio)`. Comprobar que, al aplicar el cambio recibido, solo `N1` pasa a leído. En los rechazos, los registros quedan en su estado inicial.

| ID | Entradas y precondición | Resultado esperado | Técnica |
| --- | --- | --- | --- |
| CP-S01 | `T / D3 / — / A` | `[N1(false), N2(false)]` | Pairwise, each-use |
| CP-S02 | `T / D3 / — / B` | `SE` | Pairwise |
| CP-S03 | `T / D3 / — / S` | `SE` | Pairwise |
| CP-S04 | `T / D3 / — / MED` | `SE` | Pairwise |
| CP-S05 | `T / D3 / — / ADM` | `SE` | Pairwise |
| CP-S06 | `T / D3 / — / SYS` | `SE` | Pairwise |
| CP-S07 | `P / D3 / — / A` | `[N1(false), N2(false)]` | Pairwise |
| CP-S08 | `P / D3 / — / B` | `SE` | Pairwise |
| CP-S09 | `P / D3 / — / S` | `SE` | Pairwise |
| CP-S10 | `P / D3 / — / MED` | `SE` | Pairwise |
| CP-S11 | `P / D3 / — / ADM` | `SE` | Pairwise |
| CP-S12 | `P / D3 / — / SYS` | `SE` | Pairwise |
| CP-S13 | `M / D3 / I3 / A` | `true` y `N1.leida = true` | Pairwise |
| CP-S14 | `M / D3 / I3 / B` | `SE` | Pairwise, each-use |
| CP-S15 | `M / D3 / I3 / S` | `SE` | Pairwise |
| CP-S16 | `M / D3 / I3 / MED` | `SE` | Pairwise |
| CP-S17 | `M / D3 / I3 / ADM` | `SE` | Pairwise |
| CP-S18 | `M / D3 / I3 / SYS` | `SE` | Pairwise |
| CP-S19 | `M / D0 / I1 / S` | `VD` | Pairwise, each-use |
| CP-S20 | `M / D1 / I0 / A` | `VD` | Pairwise |
| CP-S21 | `M / D2 / I2 / A` | `VD` | Pairwise |
| CP-S22 | `T / D0 / — / A` | `VD` | Pairwise |
| CP-S23 | `T / D1 / — / B` | `VD` | Pairwise |
| CP-S24 | `T / D2 / — / B` | `VD` | Pairwise |
| CP-S25 | `M / D0 / I0 / B` | `VD` | Pairwise |
| CP-S26 | `M / D0 / I2 / MED` | `VD` | Pairwise |
| CP-S27 | `M / D1 / I1 / MED` | `VD` | Pairwise |
| CP-S28 | `M / D1 / I2 / S` | `VD` | Pairwise |
| CP-S29 | `M / D2 / I0 / S` | `VD` | Pairwise |
| CP-S30 | `M / D2 / I1 / ADM` | `VD` | Pairwise |
| CP-S31 | `P / D0 / — / ADM` | `VD` | Pairwise |
| CP-S32 | `P / D1 / — / ADM` | `VD` | Pairwise, each-use |
| CP-S33 | `P / D2 / — / MED` | `VD` | Pairwise |
| CP-S34 | `M / D0 / I0 / SYS` | `VD` | Pairwise |
| CP-S35 | `M / D1 / I1 / SYS` | `VD` | Pairwise |
| CP-S36 | `M / D2 / I2 / SYS` | `VD` | Pairwise, each-use |
| CP-S37 | `M / D3 / I0 / MED` | `VI` | Pairwise, each-use |
| CP-S38 | `M / D3 / I1 / A` | `VI` | Pairwise |
| CP-S39 | `M / D3 / I2 / B` | `VI` | Pairwise |
| CP-S40 | `M / D0 / I0 / ADM` | `VD` | Pairwise |
| CP-S41 | `M / D0 / I1 / B` | `VD` | Pairwise |
| CP-S42 | `M / D0 / I2 / ADM` | `VD` | Pairwise |
| CP-S43 | `M / D0 / I3 / A` | `VD` | Pairwise |
| CP-S44 | `M / D1 / I3 / A` | `VD` | Pairwise |
| CP-S45 | `M / D2 / I3 / A` | `VD` | Pairwise |

### Servicio real. Consultas y marcado

Para CP-F01 a CP-F08, `L0` significa C con cero avisos, `L1` A con `N1(false)` y `N2(false)`, `L2` B con `N3(true)` y `L3` A con `N1(true)` y `N2(false)`. Los avisos de los otros pacientes siguen en el almacén. La identidad es `PACIENTE` con el DNI del titular indicado, salvo indicación distinta.

| ID | Entradas y precondición | Resultado esperado | Técnica |
| --- | --- | --- | --- |
| CP-F01 | `T(99999999Z)` en `L0`. | `[]`. | Pairwise, each-use, límite de cero avisos. |
| CP-F02 | `P(99999999Z)` en `L0`. | `[]`. | Pairwise, límite de cero avisos. |
| CP-F03 | `T(12345678A)` en `L1`. | `[N1(false), N2(false)]`. | Pairwise, flujo normal, regresión. |
| CP-F04 | `P(12345678A)` en `L1`. | `[N1(false), N2(false)]`. | Pairwise, each-use, regresión. |
| CP-F05 | `T(99999999X)` en `L2`. | `[N3(true)]`. | Pairwise, each-use, límite de un aviso. |
| CP-F06 | `P(99999999X)` en `L2`. | `[]` aunque hay un aviso leído. | Pairwise, alternativo sin pendientes. |
| CP-F07 | `T(12345678A)` en `L3`. | `[N1(true), N2(false)]`. | Pairwise, each-use, flujo normal. |
| CP-F08 | `P(12345678A)` en `L3`. | `[N2(false)]`. | Pairwise, filtro con estados mezclados. |
| CP-F09 | Identidad B. Preparación base. Ejecutar `T(99999999X)` y `P(99999999X)`. | Ambas devuelven `[N3(false)]`. Cada consulta solicita solo el DNI de B. | Regresión del segundo titular y límite de un aviso. |
| CP-F10 | Identidad A. Preparación base. Consultar `P(12345678A)`, ejecutar dos veces `M(12345678A, NOTIF-001)` y consultar `T(12345678A)` y `P(12345678A)` tras cada marcado. | Antes, `[N1(false), N2(false)]`. Ambos marcados devuelven `true`. Después de cada uno, `T` da `[N1(true), N2(false)]` y `P` da `[N2(false)]`. Una actualización por marcado con el mismo DNI e ID. | Each-use (propio pendiente y propio leído), transición, idempotencia D-007 y regresión. |
| CP-F11 | Identidad B. Preparación base. Ejecutar `M(99999999X, NOTIF-003)`, luego `T(99999999X)` y `P(99999999X)`. | `true`, `[N3(true)]`, `[]`, respectivamente. `N1` y `N2` conservan su estado. | Regresión del marcado del segundo titular y transición de uno a cero pendientes. |
| CP-F12 | Identidad A. Preparación base. `M(12345678A, NOTIF-003)`. | `false`. Se delega una vez con el DNI de A e ID `NOTIF-003`. El almacén informa de ausencia para esa pareja y `N3` sigue en `false`. | Each-use (aviso ajeno), alternativo, confidencialidad y regresión. |
| CP-F13 | Identidad A. Preparación base. `M(12345678A, NOTIF-INEXISTENTE)`. | `false`. Se delega una vez con ese DNI e ID. `N1`, `N2` y `N3` siguen sin leer. | Each-use (aviso ausente), alternativo y regresión. |
| CP-F14 | Identidad A. `T("12345678A ")` con un espacio final. | `SE`. `identidadActual()` se invoca una vez, con cero accesos al almacén. | Conjetura de errores, coincidencia literal del DNI. |
| CP-F15 | Identidad A. `M("12345678A", "NOTIF-001 ")` con un espacio final en el ID. | `false`. Se entrega al almacén el ID con el espacio final. `N1` sigue sin leer. | Conjetura de errores, delegación literal del ID. |
| CP-F16 | Identidad A. El almacén prepara una lista mutable de copias de `N1` y `N2`. Consultar `T` y `P` y llamar a `clear()` sobre cada lista devuelta. | Cada `clear()` lanza `UnsupportedOperationException`. Ambas listas siguen con dos avisos y el servicio no invoca la actualización. | Conjetura de errores, encapsulación de la lista. |
| CP-F17 | Identidad A. El almacén devuelve copias nuevas y separadas en cada consulta. Obtener `N1` mediante `T`, invocar `marcarComoLeida()` sobre esa copia y volver a consultar `P`. | La copia local pasa a `true`. `P` devuelve `[N1(false), N2(false)]` y hay cero llamadas de actualización. Este resultado depende de las copias que entrega el almacén. | Conjetura de errores, aislamiento conforme al contrato de almacenamiento. |

### Modelo real. Matriz del constructor y transición

La tupla indica `ID / DNI / tipo / mensaje / fecha`. `Creada` significa que los cinco getters devuelven exactamente los valores de la tupla y `isLeida()` devuelve `false`. `EA(campo)` significa `IllegalArgumentException("El <campo> no puede ser nulo ni estar en blanco")`, sustituyendo `<campo>` por `idNotificacion`, `dniPaciente` o `mensaje` según la fila. `ET` significa `IllegalArgumentException("El tipo de notificación no puede ser nulo")` y `EF` significa `IllegalArgumentException("La fechaEnvio no puede ser nula")`. En todos los casos con excepción, el constructor termina sin devolver una instancia.

| ID | Entradas y precondición | Resultado esperado | Técnica |
| --- | --- | --- | --- |
| CP-N01 | `V / V / C / V / V` | `Creada` | Pairwise, each-use |
| CP-N02 | `0 / V / C / V / V` | `EA(idNotificacion)` | Pairwise |
| CP-N03 | `E / V / C / V / V` | `EA(idNotificacion)` | Pairwise, límite de longitud cero |
| CP-N04 | `B / V / C / V / V` | `EA(idNotificacion)` | Pairwise |
| CP-N05 | `V / 0 / C / V / V` | `EA(dniPaciente)` | Pairwise |
| CP-N06 | `V / E / C / V / V` | `EA(dniPaciente)` | Pairwise, límite de longitud cero |
| CP-N07 | `V / B / C / V / V` | `EA(dniPaciente)` | Pairwise |
| CP-N08 | `V / V / 0 / V / V` | `ET` | Pairwise |
| CP-N09 | `V / V / C / 0 / V` | `EA(mensaje)` | Pairwise |
| CP-N10 | `V / V / C / E / V` | `EA(mensaje)` | Pairwise, límite de longitud cero |
| CP-N11 | `V / V / C / B / V` | `EA(mensaje)` | Pairwise |
| CP-N12 | `V / V / C / V / 0` | `EF` | Pairwise |
| CP-N13 | `0 / E / 0 / B / 0` | `EA(idNotificacion)` | Pairwise, each-use |
| CP-N14 | `V / V / P / V / V` | `Creada` | Pairwise |
| CP-N15 | `V / V / I / V / V` | `Creada` | Pairwise |
| CP-N16 | `E / 0 / P / 0 / 0` | `EA(idNotificacion)` | Pairwise, each-use |
| CP-N17 | `B / B / I / E / 0` | `EA(idNotificacion)` | Pairwise, each-use |
| CP-N18 | `0 / 0 / P / E / V` | `EA(idNotificacion)` | Pairwise |
| CP-N19 | `0 / E / I / 0 / V` | `EA(idNotificacion)` | Pairwise |
| CP-N20 | `E / 0 / I / B / V` | `EA(idNotificacion)` | Pairwise |
| CP-N21 | `E / E / 0 / E / V` | `EA(idNotificacion)` | Pairwise |
| CP-N22 | `B / 0 / 0 / 0 / V` | `EA(idNotificacion)` | Pairwise |
| CP-N23 | `B / E / P / B / V` | `EA(idNotificacion)` | Pairwise |
| CP-N24 | `0 / B / P / 0 / V` | `EA(idNotificacion)` | Pairwise |
| CP-N25 | `E / B / 0 / B / V` | `EA(idNotificacion)` | Pairwise |
| CP-N26 | Instancia de CP-N01. Invocar dos veces `marcarComoLeida()`. | La secuencia de `isLeida()` antes del primer marcado y tras cada marcado es `false, true, true`. Los demás campos siguen iguales. | Transición, idempotencia D-007 y regresión. |

### Inyección, seguridad y fallos de dependencias

| ID | Entradas y precondición | Resultado esperado | Técnica |
| --- | --- | --- | --- |
| CP-Q01 | Construir el servicio con identidad y almacén presentes. | Instancia creada. Cero llamadas a las dependencias durante el constructor. | Pairwise, each-use, inyección. |
| CP-Q02 | Construir con identidad `null` y almacén presente. | `NullPointerException("identidadPaciente no puede ser nula")`. Cero llamadas al almacén. | Pairwise, validación de dependencias. |
| CP-Q03 | Construir con identidad presente y almacén `null`. | `NullPointerException("almacen no puede ser nulo")`. Cero llamadas a la identidad. | Pairwise, validación de dependencias. |
| CP-Q04 | Construir con ambas dependencias `null`. | `NullPointerException("identidadPaciente no puede ser nula")`, por el orden de validación. | Pairwise, each-use, error combinado. |
| CP-Q05 | Misma instancia del servicio. Identidad disponible primero como A, después `S` y por último B. Invocar `T(12345678A)`, `T(12345678A)` y `T(99999999X)`, en ese orden. | `[N1(false), N2(false)]`, `SE` y `[N3(false)]`. Tres llamadas a identidad y dos lecturas del almacén, con los DNIs A y B respectivamente. Cero actualizaciones. | Secuencia y conjetura de errores, revalidación por llamada e identidad no admitida. |
| CP-Q06 | Identidad A. Cada una de `T(12345678A)` y `P(12345678A)`, en ejecuciones separadas, con el almacén lanzando una instancia preparada de `IllegalStateException("Fallo simulado de lectura")`. | Se propaga la misma instancia en cada ejecución. Una consulta por DNI de A y cero actualizaciones. | Inyección de fallo, propagación y fiabilidad. |
| CP-Q07 | Identidad A. `M(12345678A, NOTIF-001)` con el almacén lanzando `IllegalStateException("Fallo simulado de escritura")` antes de aplicar el cambio. | Se propaga la misma instancia. Una actualización solicitada, cero reintentos y `N1.leida = false` en la preparación. Este caso comprueba la propagación y la ausencia de reintentos del servicio. | Inyección de fallo, propagación y fiabilidad. |

## Trazabilidad

Los 95 casos del diseño corresponden a 96 invocaciones JUnit. CP-Q06 tiene dos ejecuciones parametrizadas de `propagaElFalloDeLectura`, una para `TODAS` y otra para `PENDIENTES`. [Pruebas del servicio real](../../servidor/src/test/java/es/uclm/esi/iso2/servicio/GestionNotificacionesPacienteServiceTest.java) · [Pruebas del modelo](../../servidor/src/test/java/es/uclm/esi/iso2/NotificacionTest.java)

| Casos | Método JUnit | Requisito o decisión |
| --- | --- | --- |
| CP-S01 y CP-S07 | `GestionNotificacionesPacienteServiceTest.consultaAutorizada` | RF02, consulta autorizada. |
| CP-S02 a CP-S06, CP-S08 a CP-S12 y CP-S14 a CP-S45 | `GestionNotificacionesPacienteServiceTest.rechazaEntradasOSesion` | D-0012 y D-0013, validación y autorización en el servidor. PC-01, confidencialidad. |
| CP-S13 | `GestionNotificacionesPacienteServiceTest.marcadoAutorizadoAplicaElCambioDelegado` | RF02, marcado autorizado y delegación al almacén. |
| CP-F01 a CP-F08 | `GestionNotificacionesPacienteServiceTest.consultaConjuntosDelTitular` | RF02, consulta de avisos propios y filtrado de pendientes. |
| CP-F09 | `GestionNotificacionesPacienteServiceTest.consultaAlSegundoTitular` | RF02, regresión de consulta del segundo titular. |
| CP-F10 | `GestionNotificacionesPacienteServiceTest.marcadoRepetidoEsIdempotente` | D-007, idempotencia del marcado y reducción de pendientes. |
| CP-F11 | `GestionNotificacionesPacienteServiceTest.marcaAvisoDelSegundoTitular` | RF02 y D-007, marcado propio del segundo titular. |
| CP-F12, CP-F13 y CP-F15 | `GestionNotificacionesPacienteServiceTest.marcadoSinAvisoPropioDevuelveFalse` | RF02 y PC-01, aviso ajeno, ausente e ID con espacio final. |
| CP-F14 | `GestionNotificacionesPacienteServiceTest.comparaDniLiteralmente` | PC-01, comprobación del DNI del titular. |
| CP-F16 | `GestionNotificacionesPacienteServiceTest.lasListasDeConsultaNoSePuedenModificar` | D-0012, encapsulación de las listas devueltas por el servicio. |
| CP-F17 | `GestionNotificacionesPacienteServiceTest.modificarCopiaConsultadaNoActualizaElAlmacen` | D-0012 y PC-01, aislamiento de las copias con el contrato del almacén. |
| CP-N01 a CP-N25 | `NotificacionTest.validaMatrizDelConstructor` | D-007, validación del modelo y estado inicial de lectura. |
| CP-N26 | `NotificacionTest.marcarComoLeidaConservaElEstadoYLosOtrosCampos` | D-007, transición idempotente y conservación de los datos. |
| CP-Q01 a CP-Q04 | `GestionNotificacionesPacienteServiceTest.validaLasDependenciasDelConstructor` | D-0012, inyección por constructor. |
| CP-Q05 | `GestionNotificacionesPacienteServiceTest.vuelveAConsultarLaIdentidadEnCadaLlamada` | D-0013 y PC-01, autorización en cada llamada. |
| CP-Q06 | `GestionNotificacionesPacienteServiceTest.propagaElFalloDeLectura` | PC-01 y D-0011, propagación del fallo en ambas consultas. |
| CP-Q07 | `GestionNotificacionesPacienteServiceTest.propagaElFalloDeEscrituraSinReintentar` | PC-01 y D-0011, propagación del fallo de marcado y ausencia de reintentos. |

**Regresión del piloto.** El mock del caso de uso y su clase de prueba se retiraron tras sustituir sus escenarios por pruebas del servicio real. Se conservan las consultas y el marcado propios de ambos titulares, las listas vacías, los DNIs e IDs inválidos, el aviso ajeno o inexistente, la reducción de pendientes y la idempotencia. CP-S19 conserva la precedencia con DNI nulo e ID vacío. CP-N02 a CP-N13 conservan las validaciones del modelo y el caso de entradas inválidas combinadas. [Mock original archivado](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/ce94608ec3fb74cc398d8ba3603672ab2e8806e6/servidor/src/mock/java/es/uclm/esi/iso2/GestionNotificacionesPacienteMock.java) · [Pruebas originales del piloto archivadas](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/ce94608ec3fb74cc398d8ba3603672ab2e8806e6/servidor/src/test/java/es/uclm/esi/iso2/GestionNotificacionesPacienteMockTest.java)

**Pendientes de RF02.** La generación, programación y entrega de los avisos de cita, informe y preparación previa siguen pendientes de los acuerdos de comportamiento e integración indicados en el alcance. Las pruebas del almacén concreto, incluidas las de copias y atomicidad, y las comprobaciones de recuperación, auditoría e interoperabilidad real quedan pendientes.

**Verificación pendiente.** Los resultados definitivos de ejecución y cobertura JaCoCo se registrarán después de la nueva verificación limpia. Los recuentos de pares de este documento corresponden a la cobertura combinatoria del diseño.
