# CU13 servidor · Propuesta de diseño de pruebas

**Caso:** CU13 — Asignar, reprogramar y cancelar citas · RF13 · Issue #90  
**Implementación de referencia:** `f618b72` · **Rama:** `feature/CU13-servidor` · **Fase:** Construcción · **Iteración:** 2 · **Release:** `v0.2.0`

**Versión del servidor:** `1.1.0-SNAPSHOT`. La ejecución anterior se realizó con `1.0.0-SNAPSHOT`.

El diseño verifica las operaciones administrativas sobre citas de pruebas solicitadas por médicos. Sigue la estructura de CU12 y CU14 para particiones, Each-Use, Pairwise y trazabilidad JUnit. Añade comprobaciones de consistencia entre repositorios, restauración ante fallos y concurrencia entre los servicios que comparten monitores.

La **línea base de regresión** anterior a las pruebas específicas de CU13 fue de 417 pruebas del cliente y 772 del servidor, 1.189 en total, con `BUILD SUCCESS` y cero fallos, errores u omisiones. El apartado 9 recoge la ejecución que incorpora las pruebas de CU13.

## 1. Componentes y datos de prueba

| Componente | Métodos o comportamiento que se comprobarán |
|---|---|
| `GestionCitasAdministrativoImpl` | `asignarCita`, `reprogramarCita`, `cancelarCita` y el comportamiento observable de la coordinación y restauración. |
| `Cita`, `EstadoCita`, `SolicitudPrueba`, `HuecoAgenda` | Compatibilidad del constructor de CU01, conservación de identidad y asociaciones, copias y estados resultantes. |
| `RepositorioCitas` | `guardar`, `buscarPorId`, `consultarPorPaciente`, `existeNoCanceladaPorSolicitud` y `restaurar`. |
| `RepositorioSolicitudesEnMemoria` | `guardar`, `buscarPorId`, `actualizar`, `consultarPorMedico` y `restaurar`. |
| `RepositorioAgendasMedicos` | `guardar`, `buscarPorId`, `consultarPorMedicoYFecha` y `restaurar` con copias defensivas. |
| Servicios colaboradores | `ServicioSolicitudesMedico` de CU06, `GestionPacientesAdministrativoImpl` de CU12 y `GestionAgendasMedicosImpl` de CU14. Se componen con los repositorios reales compartidos. |

Cada caso o fila parte de repositorios nuevos. La preparación de referencia usa un paciente activo `P1`, una solicitud pendiente `S1` del médico `M1` y dos huecos con horario fijo. `H1` es el origen o destino inicial y `H2` es el destino de reprogramación. Se usarán identificadores ficticios no blancos de un carácter en el caso límite. Los IDs generados se capturan de las respuestas para comprobar asociaciones e histórico, sin depender del contenido del UUID.

Para verificar conservación y restauración se compararán **todos los campos relevantes** antes y después. `Cita.equals()` compara solo el ID, así que por sí solo no detectaría un cambio de fecha, hueco o estado. También se incluirá un registro ajeno como testigo cuando una escritura pueda afectar varias entradas.

## 2. Casos funcionales y Each-Use

**Oráculo común de rechazo.** Una entrada inválida, entidad ausente o estado funcional incompatible produce `IllegalArgumentException`. Una solicitud asociada incoherente, un hueco de origen incoherente o un fallo durante la escritura produce `IllegalStateException`. En ambos casos se comprueba la conservación de citas, solicitudes y huecos afectados.

### Asignación

| ID | Precondición y entrada | Resultado esperado |
|---|---|---|
| `ASI-01` | Solicitud pendiente sin cita no cancelada, paciente activo y hueco disponible sin asociación. | Cita `PROGRAMADA` con ID nuevo, DNI y tipo de prueba de la solicitud, y fecha calculada con el día e inicio del hueco. La solicitud pasa a `CITADA` y el hueco queda `OCUPADO` con el ID de la cita. |
| `ASI-02` | Solicitud inexistente o solicitud existente en `CITADA`. | Rechazo funcional. Para probar el estado por separado, la variante `CITADA` se prepara sin cita previa. |
| `ASI-03` | Solicitud pendiente para paciente inexistente o inactivo. | Rechazo funcional. |
| `ASI-04` | Destino inexistente, ocupado, bloqueado o `DISPONIBLE` con un ID de cita asociado. | Rechazo funcional. La última variante aísla la comprobación de la asociación respecto al estado. |
| `ASI-05` | Solicitud preparada como pendiente con una cita existente no cancelada. Variantes `PROGRAMADA`, `CONFIRMADA`, `CAMBIO_SOLICITADO` y `REALIZADA`. | Rechazo por duplicidad. Se mantiene la cita original y el segundo hueco sigue libre. La preparación deliberadamente incoherente permite llegar a la comprobación de duplicidad aunque el estado de solicitud sea pendiente. |
| `ASI-06` | Solicita `M1` y el hueco pertenece a `M2`. El resto de datos es válido. | Asignación correcta sobre el hueco de `M2`. |
| `ASI-07` | `idSolicitud` o `idHueco` en `null`, `""` o `" "`, un argumento inválido por ejecución. | Rechazo funcional y ausencia de escrituras. |
| `ASI-08` | Identificadores existentes de un carácter, con el estado válido de `ASI-01`. | Asignación correcta. No se presupone una longitud mínima superior a un carácter ni un formato de DNI adicional. |

### Reprogramación

| ID | Precondición y entrada | Resultado esperado |
|---|---|---|
| `REP-01` | Cita `PROGRAMADA`, `CONFIRMADA` o `CAMBIO_SOLICITADO`, paciente activo y destino libre distinto del origen. | Se conserva `idCita`, DNI, solicitud y tipo de prueba. Se actualizan fecha y hueco, se restablece `PROGRAMADA`, se mantiene la solicitud `CITADA`, se libera el origen y se ocupa el destino con el mismo ID. |
| `REP-02` | Seleccionar el mismo hueco, uno inexistente, ocupado, bloqueado o disponible con asociación incompatible. | Rechazo funcional. La cita permanece en el origen. |
| `REP-03` | Cita modificable de paciente inexistente o inactivo. | Rechazo funcional y conservación íntegra del origen y del destino. |
| `REP-04` | Cita inexistente, `CANCELADA`, `REALIZADA` o cita heredada sin solicitud ni hueco. | Rechazo funcional. |
| `REP-05` | Hueco de origen inexistente, en estado distinto de `OCUPADO`, sin asociación o asociado a otra cita. | `IllegalStateException`. El destino sigue libre y la cita mantiene su estado previo. |
| `REP-06` | Solicitud vinculada ausente, en estado distinto de `CITADA` o con DNI distinto del de la cita. | `IllegalStateException` y conservación de ambos huecos. |
| `REP-07` | `idCita` o `idNuevoHueco` en `null`, `""` o `" "`, un argumento inválido por ejecución. | Rechazo funcional y ausencia de escrituras. |

### Cancelación e histórico

| ID | Precondición y entrada | Resultado esperado |
|---|---|---|
| `CAN-01` | Cita `PROGRAMADA`, `CONFIRMADA` o `CAMBIO_SOLICITADO` con solicitud y origen coherentes. | La cita permanece consultable como `CANCELADA`, con el mismo ID y vínculo histórico al hueco. La solicitud vuelve a `PENDIENTE_CITACION` y el hueco pasa a `DISPONIBLE` sin asociación. |
| `CAN-02` | Cita coherente cuyo paciente se dio de baja por CU12 antes de cancelar. | Cancelación correcta con los mismos efectos que `CAN-01`. |
| `CAN-03` | Cancelar una cita y volver a cancelar el mismo ID. | El segundo intento se rechaza y conserva el resultado del primero. |
| `CAN-04` | Cita inexistente, `REALIZADA` o heredada sin vínculos de citación. | Rechazo funcional. |
| `CAN-05` | Hueco de origen inexistente, en estado incorrecto, sin asociación o vinculado a otra cita. | `IllegalStateException`. Se conserva íntegro el hueco y su posible vínculo a la otra cita. |
| `CAN-06` | Solicitud vinculada ausente, con estado incorrecto o con otro DNI. | `IllegalStateException`. Cita y hueco conservan sus estados previos. |
| `CAN-07` | Cancelar y volver a asignar la solicitud a un hueco disponible. | La cita cancelada sigue en el histórico. La nueva tiene otro ID y es la única no cancelada de la solicitud. El hueco asignado referencia el ID nuevo. |
| `CAN-08` | `idCita` en `null`, `""` o `" "`. | Rechazo funcional y ausencia de escrituras. |

### Matriz Each-Use

Cada clase inválida se prueba con el resto de condiciones válidas. Las inconsistencias pueden prepararse directamente en los repositorios para alcanzar la comprobación correspondiente y evitar que otra validación la oculte.

| Factor | Clases y representantes | Casos |
|---|---|---|
| Cada argumento de identificación | Válido, `null`, `""`, `" "`. Límite válido de un carácter. | `ASI-01`, `REP-01`, `CAN-01`, `ASI-07`, `ASI-08`, `REP-07`, `CAN-08` |
| Solicitud de alta | Pendiente sin cita, inexistente, en `CITADA`, pendiente con cita no cancelada. | `ASI-01`, `ASI-02`, `ASI-05` |
| Paciente | Activo, inactivo, inexistente. | `ASI-01`, `ASI-03`, `REP-01`, `REP-03`, `CAN-02` |
| Hueco de destino | Disponible sin asociación, inexistente, ocupado, bloqueado, disponible con asociación. Reprogramación al mismo hueco como clase adicional. | `ASI-01`, `ASI-04`, `REP-01`, `REP-02` |
| Estado y existencia de la cita | Los cinco estados del enum, cita ausente y cita heredada sin vínculos. | `REP-01`, `REP-04`, `CAN-01`, `CAN-03`, `CAN-04` |
| Relaciones de la cita | Solicitud coherente o ausente, en otro estado o con DNI distinto. Hueco de origen correcto o ausente, en otro estado, sin ID o con otro ID asociado. | `REP-01`, `REP-05`, `REP-06`, `CAN-01`, `CAN-05`, `CAN-06` |

## 3. Matrices Pairwise

Las matrices cubren interacciones de estado con IDs sintácticamente válidos. Each-Use ya aísla los argumentos nulos, vacíos y blancos. Los factores omitidos de cada matriz se fijan en condiciones válidas o se comprueban en los casos funcionales correspondientes.

### `PW-A` · Asignación

Orden de columnas: **solicitud — paciente — destino**.

| Factor | Valores |
|---|---|
| Solicitud `S` | `0` pendiente sin cita no cancelada, `1` pendiente con cita no cancelada, `2` `CITADA` sin cita creada en la preparación. |
| Paciente `P` | `0` activo, `1` inactivo, `2` inexistente. |
| Destino `H` | `0` disponible sin asociación, `1` inexistente, `2` ocupado, `3` bloqueado, `4` disponible con asociación incompatible. |

La solicitud inexistente se cubre en `ASI-02`. Su ausencia impide definir un paciente a partir de ella. Los escenarios incoherentes `S1` y `S2` son preparaciones de prueba para distinguir las dos comprobaciones del servicio.

```text
PW-A-01 000   PW-A-02 110   PW-A-03 220
PW-A-04 011   PW-A-05 121   PW-A-06 201
PW-A-07 022   PW-A-08 102   PW-A-09 212
PW-A-10 003   PW-A-11 113   PW-A-12 223
PW-A-13 014   PW-A-14 124   PW-A-15 204
```

Solo `000` prospera y puede satisfacer `ASI-01`. Las demás filas se rechazan con conservación de datos. El universo contiene `3×3 + 3×5 + 3×5 = 39` pares. La proyección de las 15 filas cubre **39/39 pares aplicables, 100 %**.

### `PW-R` · Reprogramación

Orden de columnas: **estado de cita — paciente — destino**.

| Factor | Valores |
|---|---|
| Estado `E` | `0` `PROGRAMADA`, `1` `CONFIRMADA`, `2` `CAMBIO_SOLICITADO`. |
| Paciente `P` | `0` activo, `1` inactivo, `2` inexistente. |
| Destino `H` | `0` disponible y distinto, `1` inexistente, `2` ocupado por otra cita, `3` bloqueado, `4` disponible con asociación incompatible, `5` el propio hueco de origen. |

Todas las filas parten de una solicitud citada y un origen coherente. `H5` usa el propio hueco ocupado por la cita. Se distingue de `H2`, que está ocupado por otra. Los estados terminales, la cita ausente y las inconsistencias de origen se cubren en `REP-04` a `REP-06`.

```text
PW-R-01 000   PW-R-02 110   PW-R-03 220
PW-R-04 011   PW-R-05 121   PW-R-06 201
PW-R-07 022   PW-R-08 102   PW-R-09 212
PW-R-10 003   PW-R-11 113   PW-R-12 223
PW-R-13 014   PW-R-14 124   PW-R-15 204
PW-R-16 025   PW-R-17 105   PW-R-18 215
```

Solo `000` prospera dentro de la matriz. Cubre la variante `PROGRAMADA` de `REP-01`. Las otras dos transiciones válidas de `REP-01` se comprueban con paciente activo y destino libre, porque una matriz por pares puede cubrir los valores sin ejecutar todas las ternas exitosas. El universo contiene `3×3 + 3×6 + 3×6 = 45` pares. Las 18 filas cubren **45/45 pares aplicables, 100 %**.

Los porcentajes se comprobaron proyectando las filas sobre cada pareja de columnas y contando valores distintos. Cancelación tiene un solo argumento y sus condiciones se comprueban mediante Each-Use y transiciones, que ya incluyen la variante de paciente inactivo.

## 4. Entidades y persistencia

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `MOD-01` | Construir una cita con el constructor heredado de CU01 y usar sus getters y `setEstado`. | Mismos datos e identidad, estado inicial `PROGRAMADA` y vínculos nulos. |
| `MOD-02` | Construir y copiar una cita vinculada tras cambiar su estado. Probar también un vínculo ausente o en blanco. | La copia conserva todos los datos y permite cambiar su estado de forma independiente. Los pares de vínculos incompletos o en blanco se rechazan. |
| `PER-C-01` | Guardar una cita, mutar el objeto original y mutar por separado los resultados de `buscarPorId` y `consultarPorPaciente`. | Los valores persistidos permanecen intactos. La consulta del paciente excluye citas de otro DNI e incluye las canceladas del propio. |
| `PER-C-02` | Consultar la existencia de una cita no cancelada por solicitud con citas activas, realizadas, canceladas o sin registros. | `REALIZADA` cuenta como no cancelada. Si solo hay citas canceladas o la solicitud carece de citas, devuelve falso. |
| `PER-C-03` | Restaurar una cita previa bajo su propia clave y eliminar una entrada con `restaurar(id, null)`. | Se recuperan los campos anteriores en la primera variante y se elimina solo la entrada indicada en la segunda. |
| `PER-C-04` | Restaurar una cita no nula bajo un ID diferente, con registros bajo ambas claves. | `IllegalArgumentException` y ambas entradas intactas. |
| `PER-S-01` | Guardar y consultar una solicitud por ID y por médico, incluida una búsqueda ausente. Actualizar una solicitud existente y otra inexistente. | Se recuperan datos exactos, la consulta filtra por médico y una actualización válida reemplaza el registro. Una actualización inexistente se rechaza. |
| `PER-S-02` | Intentar guardar la misma clave dos veces o con ID nulo, vacío o blanco. | Rechazo y conservación del registro existente. |
| `PER-S-03` | Mutar el objeto de entrada y las copias obtenidas de `guardar`, `buscarPorId` y `consultarPorMedico`. Repetir tras `actualizar` y `restaurar`. | La solicitud almacenada queda aislada. Conserva ID, datos, fecha y estado de la última escritura válida. |
| `PER-H-01` | Mutar el hueco entregado a `guardar` y los obtenidos por ID y por médico y fecha. | El horario, el estado y la asociación almacenados se conservan. |
| `PER-H-02` | Restaurar un hueco previamente ocupado y después mutar el objeto usado para restaurarlo. | Se recuperan el estado y el ID asociado anteriores. La mutación posterior no afecta al almacén. |

## 5. Consistencia, fallos y concurrencia

### Inyección de fallos

Se usarán variantes de prueba de los repositorios concretos que ejecuten la escritura real y lancen una excepción **una sola vez** en el punto indicado. La preparación se ejecutará antes de activar el fallo. Las comprobaciones posteriores consultarán los repositorios reales y cotejarán las instantáneas de todos los registros afectados.

| ID | Punto de fallo | Resultado esperado |
|---|---|---|
| `FAL-01` | Asignación. `actualizar` guarda la solicitud `CITADA` y luego falla, cuando ya existe la cita nueva. | `IllegalStateException` con la causa. No queda la cita nueva. La solicitud vuelve a pendiente y el hueco conserva su estado inicial. |
| `FAL-02` | Reprogramación. Falla `guardar` del destino después de escribirlo y después de liberar el origen. | Se restaura la cita con ID, fecha, hueco y estado previos, incluido `CONFIRMADA` si era el estado inicial. El origen vuelve a estar ocupado por esa cita y el destino vuelve a quedar disponible. La solicitud sigue `CITADA`. |
| `FAL-03` | Cancelación. Falla el guardado del hueco después de liberarlo, cuando la cita y la solicitud ya cambiaron de estado. | Se recuperan la cita activa, la solicitud `CITADA` y el hueco ocupado por esa cita. Otros registros permanecen intactos. |

### Concurrencia

| ID | Operaciones sobre las mismas instancias de repositorio | Resultado esperado |
|---|---|---|
| `CON-01` | Dos asignaciones de la misma solicitud a huecos distintos. | Una sola cita no cancelada. La solicitud queda `CITADA`. Solo se ocupa el hueco ganador y el otro permanece disponible. |
| `CON-02` | Dos asignaciones de solicitudes distintas al mismo hueco. | Una sola cita y una sola asociación en el hueco. La solicitud perdedora permanece pendiente. |
| `CON-03` | Asignación de CU13 y bloqueo de CU14 sobre el mismo hueco. Ejecutar dos variantes con orden de entrada controlado. | Si asigna primero CU13, el hueco queda ocupado y CU14 rechaza el bloqueo. Si bloquea primero CU14, el hueco queda bloqueado, CU13 rechaza la asignación y la solicitud sigue pendiente. |

Usar un ejecutor de dos hilos, barrera de arranque y `CountDownLatch` para controlar la entrada de las operaciones. Un repositorio instrumentado puede pausar la primera operación dentro de su sección crítica hasta que el segundo participante haya iniciado el intento. Las esperas serán acotadas con `Future.get` y la liberación de los hilos se garantizará en `finally`. El oráculo será el resultado de ambos intentos y el estado final de los repositorios, con independencia del ganador en los casos simétricos. No se usará `Thread.sleep`.

## 6. Integración y regresión

| ID | Recorrido con implementaciones reales | Resultado esperado |
|---|---|---|
| `INT-01` | Registrar paciente mediante CU12, habilitar un hueco mediante CU14 y registrar la solicitud mediante `ServicioSolicitudesMedico` de CU06. Asignarla mediante CU13 usando las mismas instancias de repositorio. | CU06 consulta la solicitud como `CITADA`, CU14 ve el hueco `OCUPADO` y el repositorio de citas contiene la cita programada. El catálogo de CU06 se inyecta con un tipo de prueba ficticio. |
| `INT-02` | Reprogramar y cancelar esa cita. Consultar agenda mediante CU14, solicitud mediante CU06 e histórico mediante el repositorio de citas. | Se observan los estados finales en las tres fronteras. El hueco liberado se puede bloquear desde CU14. |
| `INT-03` | Dar de baja al paciente mediante CU12 antes de asignar y, en preparaciones separadas, antes de reprogramar o cancelar. | Alta y reprogramación rechazadas, cancelación permitida. Es una comprobación secuencial. |
| `REG-01` | Ejecutar `CitaTest` y `GestionCitasPacienteMockTest`. | Se conserva la compatibilidad con el modelo heredado y el comportamiento probado de CU01. |
| `REG-02` | Ejecutar las suites existentes de CU06, CU12 y CU14, incluidas sus integraciones y la preparación Pairwise de bloqueo corregida. | Se conserva el comportamiento existente de los casos afectados. |
| `REG-03` | Ejecutar el reactor completo con `mvn clean verify` y Java 21. | La suite previa y las nuevas pruebas pasan. Registrar resultados observados por módulo y clase. |

## 7. Clases JUnit previstas y criterios de calidad

| Clase prevista | Casos |
|---|---|
| `GestionCitasAdministrativoTest` | `ASI-*`, `REP-*`, `CAN-*`, `PW-A-*`, `PW-R-*`, `FAL-*` y `CON-*`. |
| `RepositorioCitasTest` | `PER-C-*`. |
| `RepositorioSolicitudesEnMemoriaTest` | `PER-S-*`. |
| `RepositorioAgendasMedicosTest` | Añadir `PER-H-*` a la clase existente. |
| `CitaTest` | Añadir `MOD-01` y `MOD-02` a la regresión del modelo común. |
| `GestionCitasCu13IntegracionTest` | `INT-*`, en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu13/`. |

Usar JUnit Jupiter 6 y el patrón **Arrange, Act, Assert**, con `@ParameterizedTest` y `@MethodSource` para variantes y matrices. Cada invocación deberá mostrar su identificador en Surefire. Se verificará el comportamiento mediante las APIs públicas y las lecturas de los repositorios.

- **Surefire:** cero fallos, errores y omisiones.
- **JaCoCo:** mínimo del 75 % de líneas, objetivo superior al 80 % y al menos el 65 % de ramas. Registrar los contadores globales del servidor y los de las clases propias y adaptadas de CU13. El umbral configurado de Maven para líneas es no bloqueante. Las ramas se revisarán en el informe.
- **Duplicación:** inferior al 3 %, pendiente de medición mediante el procedimiento acordado por el equipo.
- **Criterio funcional:** cada éxito acredita el estado conjunto de cita, solicitud y hueco. Cada rechazo o fallo acredita que los datos previos se conservan. La cobertura por pares verifica la matriz de entradas y se registra de forma independiente a JaCoCo.

## 8. Limitaciones y estado

La **autorización efectiva del servidor** sigue pendiente de la infraestructura común. La coordinación por monitores se verifica con las mismas instancias en una JVM y almacenes en memoria. Las **bajas concurrentes de CU12** quedan fuera de esa garantía. La **migración de CU01** también sigue pendiente: sus pruebas usan un mock independiente y no acreditan que el paciente vea las citas creadas por CU13.

Diseño aprobado por la desarrolladora y ejecutado sobre la implementación de referencia `f618b72` con las pruebas de este cambio. La revisión de la implementación de las pruebas queda pendiente.

## 9. Resultados de ejecución

### Verificación anterior del servidor `1.0.0-SNAPSHOT`

`mvn clean verify` se ejecutó desde la raíz con Temurin JDK 21.0.13.1. Resultado **BUILD SUCCESS**.

| Módulo | Pruebas ejecutadas | Nuevas de CU13 | Fallos | Errores | Omisiones |
|---|---:|---:|---:|---:|---:|
| Contratos | 0 | 0 | 0 | 0 | 0 |
| Cliente | 417 | 0 | 0 | 0 | 0 |
| Servidor | 874 | 102 | 0 | 0 | 0 |
| **Total** | **1291** | **102** | **0** | **0** | **0** |

| Clase JUnit | Nuevas | Total de la clase | Trazabilidad |
|---|---:|---:|---|
| `GestionCitasAdministrativoTest` | 75 | 75 | `ASI-*`, `REP-*`, `CAN-*`, `PW-A-*`, `PW-R-*`, `FAL-*`, `CON-*` |
| `RepositorioCitasTest` | 8 | 8 | `PER-C-*` |
| `RepositorioSolicitudesEnMemoriaTest` | 6 | 6 | `PER-S-*` |
| `RepositorioAgendasMedicosTest` | 2 | 12 | `PER-H-*` y regresión existente |
| `CitaTest` | 6 | 23 | `MOD-*` y regresión existente |
| `GestionCitasCu13IntegracionTest` | 5 | 5 | `INT-01`, `INT-02` y tres variantes de `INT-03` |

Se ejecutaron las clases Each-Use identificadas en el apartado 2. Algunas invocaciones verifican más de un identificador cuando comparten preparación u oráculo. Las 15 filas de `PW-A` cubrieron 39/39 pares y las 18 de `PW-R` cubrieron 45/45 pares. Las pruebas parametrizadas comprobaron el recuento por cada pareja de factores. `REP-01` y `CAN-01` verificaron explícitamente las tres transiciones válidas en cada operación.

Los cuatro escenarios concurrentes `CON-01`, `CON-02` y las dos variantes de `CON-03` comprobaron un único ganador y el estado final de los repositorios. `FAL-01` a `FAL-03` comprobaron la restauración de los registros afectados tras escrituras parciales. Las cinco ejecuciones de integración conectaron CU06, CU12 y CU14 con CU13 mediante repositorios compartidos. La regresión de CU01 se ejecutó con su mock independiente.

### JaCoCo

Se leyeron los informes XML válidos generados en `cliente/target/site/jacoco/jacoco.xml` y `servidor/target/site/jacoco/jacoco.xml`. Contratos carece de informe de cobertura.

| Alcance | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Cliente global | 1953/2040 · 95,74 % | 527/622 · 84,73 % |
| Servidor global | 890/942 · 94,48 % | 422/477 · 88,47 % |
| **Clases CU13 nuevas y adaptadas** | **324/335 · 96,72 %** | **182/200 · 91,00 %** |
| `GestionCitasAdministrativoImpl`, incluido `CambioHueco` | 107/107 · 100 % | 54/56 · 96,43 % |
| `RepositorioCitas` | 19/19 · 100 % | 10/10 · 100 % |
| `RepositorioSolicitudesEnMemoria` | 24/24 · 100 % | 10/10 · 100 % |
| `RepositorioAgendasMedicos` | 23/23 · 100 % | 14/14 · 100 % |
| `GestionAgendasMedicosImpl` | 50/50 · 100 % | 43/44 · 97,73 % |
| `Cita` | 36/41 · 87,80 % | 28/32 · 87,50 % |
| `SolicitudPrueba` | 39/45 · 86,67 % | 11/22 · 50,00 % |
| `HuecoAgenda` | 26/26 · 100 % | 12/12 · 100 % |

Los dos módulos y el conjunto CU13 cumplen los objetivos globales de cobertura. `SolicitudPrueba` queda por debajo del 65 % de ramas si se evalúa individualmente.

#### Revisión de ramas de `SolicitudPrueba`

El XML de JaCoCo atribuye las 22 ramas al constructor de alta de CU06. El contraste con `f618b72` confirma que sus condiciones de validación son heredadas.

| Línea | Validación heredada de CU06 | Cubiertas / totales | Ramas pendientes |
|---|---|---:|---|
| 23 | DNI del paciente | 2/4 | Nulo y blanco |
| 26 | Identificador del médico | 2/4 | Nulo y blanco |
| 29 | Código de tipo de prueba | 2/4 | Nulo y blanco |
| 32 | Indicación clínica | 2/4 | Nula y blanca |
| 35 | Justificación | 2/4 | Nula y blanca |
| 38 | Prioridad | 1/2 | Nula |

CU13 añadió las constantes `PENDIENTE_CITACION` y `CITADA`, sustituyó el literal del estado inicial por su constante y añadió el constructor de copia en las líneas 53–63. Esos cambios no introducen ramas. El constructor de copia está cubierto en sus **11/11 líneas** y las pruebas de asignación, cancelación y restauración verifican los cambios de estado. Las 11 ramas pendientes corresponden exclusivamente a las validaciones heredadas de CU06. La revisión documental conserva las pruebas y los resultados de la ejecución registrada.

### Duplicación

Se reprodujo el procedimiento de CU14 con `mvn org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd` y los parámetros del proyecto. Se contaron las líneas físicas únicas de los intervalos duplicados en `target/cpd.xml` sobre el total de líneas no vacías de Java de producción. Maven finalizó con éxito y emitió avisos sobre enlaces a referencias cruzadas de código fuente.

| Módulo | Líneas duplicadas / líneas contabilizadas | Porcentaje |
|---|---:|---:|
| Contratos | 0/276 | 0,00 % |
| Cliente | 38/3295 | 1,15 % |
| Servidor | 0/2194 | 0,00 % |

Los tres módulos cumplen el objetivo de duplicación inferior al 3 %. Los casos ejecutados no revelaron defectos de producción. Se mantienen las limitaciones del apartado 8.

### Verificación del servidor `1.1.0-SNAPSHOT`

El 04/12/2026 se ejecutó `mvn clean verify` desde la raíz con Temurin JDK 21.0.13.1. El reactor compiló el servidor como `1.1.0-SNAPSHOT` y terminó con **BUILD SUCCESS**. La release objetivo del proyecto es `v0.2.0`.

Surefire registró **1.291 pruebas superadas**: 417 del cliente y 874 del servidor, incluidas las 102 específicas de CU13. Se registraron cero fallos, errores u omisiones. Los contadores de JaCoCo de esta ejecución coinciden con los de la verificación anterior en los ámbitos comparados.

| Alcance | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Cliente global | 1953/2040 · 95,74 % | 527/622 · 84,73 % |
| Servidor global | 890/942 · 94,48 % | 422/477 · 88,47 % |
| Clases CU13 nuevas y adaptadas | 324/335 · 96,72 % | 182/200 · 91,00 % |

La medición de duplicación corresponde a la verificación anterior. Esta ejecución volvió a medir las pruebas y la cobertura.
