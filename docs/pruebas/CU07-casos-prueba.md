# Diseño de pruebas — CU07 (servidor)

- RF07: Prescribir pruebas de seguimiento periódico. Actor: Médico.
- Issue #99; iteración 3, Construcción; rama `feature/CU07-servidor`.
- Estado: propuesta de diseño previa a la implementación de JUnit. Pendiente de revisión y aprobación humana y de revisión con una compañera. No contiene resultados de ejecución.

## 1. Objetivo, requisitos y clases bajo prueba

Verificar que un médico autorizado puede registrar una prescripción periódica válida y que el servidor genera automáticamente una solicitud diagnóstica por cada ocurrencia que corresponda, sin duplicados. Las solicitudes quedan disponibles para el flujo de espera y citación de CU15 y CU13. No se asignan citas directamente desde CU07.

Clases: `PrescripcionSeguimiento`, `UnidadPeriodicidad`, `RepositorioPrescripcionesSeguimiento`, `ServicioSeguimientoPeriodico`, `ServicioSolicitudesMedico` (alta interna idempotente y regresión CU06), `PrescripcionSeguimientoAdaptador`, `ServicioSesiones` (admisión médica y regresión), `ProgramadorSeguimientoPeriodico` y `ComposicionCitasAdministrativas`. Contrato: `GestionSeguimientoPeriodico`, sus DTO y enumerado. Dependencias: repositorio compartido de solicitudes, catálogo, pacientes, sesiones y resolución profesional, CU06/CU13/CU15.

Reglas de diseño: fechas calculadas desde el inicio; intervalo y número de pruebas positivos; fecha inicial no anterior a hoy; emisión inmediata si empieza hoy; recuperar todas las ocurrencias vencidas sin emitir las futuras; una solicitud por ocurrencia y prescripción; conservar cambios administrativos. Si falla la emisión después de guardar el plan, se conserva el plan y se reintenta posteriormente. La confirmación del registro no confirma la cita ni garantiza una emisión exitosa. Se mantienen las reglas de existencia de paciente y tipo de CU06; la actividad se comprueba al citar mediante CU13. No se impone una política de duplicidad clínica entre planes diferentes.

## 2. Técnicas y datos de prueba

Usar clases de equivalencia, límites, Each-Use, Pairwise, flujos alternativos, pruebas de integración, regresión y concurrencia. Cada caso debe preparar, ejecutar y comprobar el comportamiento observable del código real. Los grupos de entradas enumerados en un CP se implementarán como ejecuciones parametrizadas cuando proceda.

Datos comunes ficticios (recrear un entorno aislado para cada ejecución):

- Fecha inicial del reloj: 2027-01-31, zona Europe/Madrid. Usar `Clock.fixed` o reloj controlable inyectado; no depender de la fecha del equipo.
- Paciente existente y activo: DNI `12345678Z`. Paciente inexistente: `00000000T`. Paciente inactivo: dar de alta al paciente y aplicar el mecanismo real de baja/inactividad, si está disponible.
- DNI autenticado del médico: `87654321B`; identificador profesional: `MED-101`. Administrativo: `11111111H`; usar autenticación de prueba con roles correspondientes, sesiones reales y resolutor inyectado. No usar credenciales reales.
- Tipo admitido: `ECO`; tipo inexistente: `NO-EXISTE`. Catálogo controlable inyectado.
- Indicación: `Control de seguimiento`; justificación: `Revisión periódica`.
- Entrada base: prioridad ORDINARIO, inicio 2027-01-31, intervalo 1, unidad MESES, número de pruebas 3. Los casos que cambien una condición mantienen válidos los restantes datos.
- En pruebas directas de entidad: identificador `PRE-001`; en servicio: utilizar el identificador real devuelto, sin fijar el UUID. La solicitud de ocurrencia n tendrá id `SOL-SEG-{idPrescripcion}-{n}`.
- Usar repositorios reales en memoria y servicios reales. Dobles únicamente en fronteras externas o de infraestructura (SSO, resolución profesional, catálogo, reloj y fallos de persistencia controlados). Para un fallo de escritura, el doble debe simular el fallo, no sustituir la lógica de seguimiento.

### Clases de equivalencia y límites

| Parámetro | Clases válidas | Clases inválidas / límites |
|---|---|---|
| Textos obligatorios (modelo) | Texto no blanco | null, vacío, solo espacios |
| Prioridad | URGENTE, PREFERENTE, ORDINARIO | null |
| Unidad | DIAS, SEMANAS, MESES | null |
| Intervalo | Entero >= 1 | -1, 0; límite válido 1 |
| Número de pruebas | Entero >= 1 | -1, 0; límite válido 1 |
| Fecha inicial (servicio) | Hoy, futura | Ayer, null; fechas calculadas no representables |
| Número de ocurrencia (modelo, N=3) | 1, 2, 3 | -1, 0, 4; límites 0/1 y 3/4 |
| Referencias | Paciente y tipo existentes | Paciente o tipo inexistente |
| Identidad | Médico vigente con correspondencia profesional | Ausente, inválida, otro rol, expirada, revocada, profesional sin correspondencia o en blanco |
| Estado temporal | Vencida, hoy, futura | No emitir si es futura; recuperar si ya existe |
| Frecuencia del programador | Duration positiva representable en nanos | null, cero, negativa, desbordamiento |

### Matriz Pairwise y Each-Use

Factores combinados: unidad (3), prioridad (3), inicio (2: hoy/futuro). Se mantiene intervalo 1 y número de pruebas 3. La matriz de nueve filas cubre las nueve parejas unidad-prioridad, las seis unidad-inicio y las seis prioridad-inicio. También cubre Each-Use de estos factores. Intervalo, número de pruebas y demás clases se cubren con los casos independientes de equivalencia y límites; no se afirma cobertura pairwise global de todos los parámetros. Las combinaciones de múltiples entradas inválidas se prueban de forma aislada para identificar la causa de rechazo.

Para cada CP-01 a CP-09: registrar la prescripción con los datos indicados; comprobar id no blanco y plan guardado, número inicial de solicitudes (1 si hoy, 0 si futura), y que cada solicitud emitida tiene la prioridad inicial indicada, los datos de origen y estado PENDIENTE_CITACION. Avanzar el reloj y procesar exactamente las fechas previstas, comprobando que no se genera una solicitud antes de su fecha y que al terminar existen exactamente tres solicitudes con identificadores de ocurrencia distintos. No crear citas automáticamente.

| ID | Unidad | Prioridad | Inicio | Fechas esperadas de ocurrencias | Solicitudes iniciales |
|---|---|---|---|---|---:|
| CP-01 | DIAS | URGENTE | 31/01/2027 | 31/01, 01/02, 02/02 | 1 |
| CP-02 | DIAS | PREFERENTE | 01/02/2027 | 01/02, 02/02, 03/02 | 0 |
| CP-03 | DIAS | ORDINARIO | 31/01/2027 | 31/01, 01/02, 02/02 | 1 |
| CP-04 | SEMANAS | URGENTE | 01/02/2027 | 01/02, 08/02, 15/02 | 0 |
| CP-05 | SEMANAS | PREFERENTE | 31/01/2027 | 31/01, 07/02, 14/02 | 1 |
| CP-06 | SEMANAS | ORDINARIO | 01/02/2027 | 01/02, 08/02, 15/02 | 0 |
| CP-07 | MESES | URGENTE | 31/01/2027 | 31/01, 28/02, 31/03 | 1 |
| CP-08 | MESES | PREFERENTE | 01/02/2027 | 01/02, 01/03, 01/04 | 0 |
| CP-09 | MESES | ORDINARIO | 31/01/2027 | 31/01, 28/02, 31/03 | 1 |

## 3. Casos adicionales

### Modelo y repositorio de prescripciones

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-10 | Entidad PRE-001 con datos comunes | Los 11 getters devuelven los valores suministrados | Normal |
| CP-11 | Sustituir individualmente idPrescripcion, dniPaciente, idMedico, codigoTipoPrueba, indicacionClinica y justificacion por null, `""` y `"   "` | IllegalArgumentException en cada una de las 18 ejecuciones | Equivalencia, Each-Use |
| CP-12 | Prioridad, fechaInicio o unidad null, individualmente | IllegalArgumentException | Equivalencia, Each-Use |
| CP-13 | Intervalo -1 o 0; número de pruebas -1 o 0, individualmente | IllegalArgumentException | Valores límite |
| CP-14 | Intervalo 1, número de pruebas 1, inicio 31/01/2027 | Una única fecha: 31/01/2027 | Valores límite |
| CP-15 | Ocurrencia -1, 0 o 4 con N=3 | IllegalArgumentException | Valores límite |
| CP-16 | Ocurrencias 1, 2 y 3 con fecha 31/01/2027, MESES e intervalo 1 | 31/01, 28/02 y 31/03/2027 | Límites, mes corto |
| CP-17 | Inicio 31/01/2028, MESES, intervalo 1, N=3 | 31/01, 29/02 y 31/03/2028 | Año bisiesto |
| CP-18 | Inicio 31/01/2027, intervalo 2, N=3, parametrizar DIAS/SEMANAS/MESES | DIAS: 31/01, 02/02, 04/02; SEMANAS: 31/01, 14/02, 28/02; MESES: 31/01, 31/03, 31/05 | Equivalencia |
| CP-19 | Inicio LocalDate.MAX, intervalo 1, DIAS, N=2 | IllegalArgumentException al construir | Límite de fecha |
| CP-20 | Inicio 31/01/2027, DIAS, intervalo Integer.MAX_VALUE, N=3 | Tercera fecha = inicio.plusDays(4294967294L), sin desbordamiento int | Límite aritmético |
| CP-21 | Repositorio vacío, guardar PRE-001 y PRE-002 | Antes: lista vacía, búsqueda ausente null y existePorId false. Después: recuperar ambos, existePorId true, orden PRE-001/PRE-002 | Normal, persistencia |
| CP-22 | Guardar null; intentar guardar una segunda entidad con id PRE-001 ya presente | IllegalArgumentException; no cambia el contenido previo | Alternativo |
| CP-23 | Obtener consultarTodas() con PRE-001, intentar modificar la lista; guardar luego PRE-002 | UnsupportedOperationException; la lista anterior sigue siendo una instantánea con PRE-001; nueva consulta contiene ambos | Encapsulación |

### Servicio real, generación e idempotencia

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-24 | Registrar con fecha 30/01/2027; reloj 31/01/2027 | IllegalArgumentException; cero planes y solicitudes | Límite inferior |
| CP-25 | DNI inexistente o tipo NO-EXISTE, individualmente | IllegalArgumentException; cero planes y solicitudes | Equivalencia |
| CP-26 | Constructor del servicio con cada una de sus cuatro dependencias null, individualmente | NullPointerException | Validación de dependencias |
| CP-27 | Plan base; tras primera emisión avanzar directamente a 01/04/2027 y procesar | Exactamente tres solicitudes, incluidas las dos vencidas, ninguna adicional | Recuperación de atrasos |
| CP-28 | Plan con inicio futuro 01/02/2027; procesar repetidamente el 31/01 | Cero solicitudes; el plan se conserva | Alternativo temporal |
| CP-29 | Plan base ya emitido en sus tres ocurrencias; ejecutar procesamiento varias veces | Mismos tres ids, sin nuevas solicitudes ni modificación de datos | Idempotencia |
| CP-30 | Primera solicitud existente; cambiar prioridad a URGENTE mediante CU15; procesar otra vez el mismo día | Una solicitud con mismo id, prioridad URGENTE y misma fecha de alta | Integración y regresión CU15 |
| CP-31 | Primera solicitud citada mediante CU13 con hueco del médico MED-101; ejecutar revisión; cancelar la cita y repetir revisión | Se conserva id y estado CITADA tras primera revisión; tras cancelar se conserva la misma solicitud en PENDIENTE_CITACION. No se duplica | Integración y regresión CU13 |
| CP-32 | Dos revisiones concurrentes de un plan de inicio 01/02; reloj avanzado a 01/02/2027 | Una sola solicitud para ocurrencia 1; ambas tareas terminan sin excepción inesperada | Concurrencia |
| CP-33 | Primera emisión falla antes de guardar la solicitud; plan con inicio hoy; restaurar persistencia y revisar | Registro devuelve id y plan permanece; cero solicitudes tras fallo; una tras recuperar; reintento posterior no duplica | Tolerancia a fallos |
| CP-34 | Simular fallo de respuesta inmediatamente después de guardar la primera solicitud; luego revisar | Se conserva el plan; la solicitud ya guardada se recupera con el mismo id, sin duplicación | Fallo parcial |
| CP-35 | Fallo de guardado del plan antes de escritura | Se propaga el error; cero solicitudes; ningún plan guardado | Fallo de persistencia |
| CP-36 | Dos planes con distintas identidades de ocurrencia; hacer fallar la emisión de uno mediante catálogo/persistencia controlados | Se emite la solicitud del otro; la fallida se reintenta cuando se restablece la dependencia | Aislamiento de fallos |
| CP-37 | Alta interna con id estable ya existente y datos de origen distintos, por ejemplo otro paciente o justificación | IllegalArgumentException; solicitud original intacta | Colisión defensiva |
| CP-38 | Primera solicitud emitida; retirar ECO del catálogo; recuperar emisión previa y después intentar emitir una ocurrencia nueva | Recuperación conserva solicitud previa; nueva emisión falla y se reintenta cuando se restaura ECO | Revalidación, recuperación |
| CP-39 | Dos altas de planes válidos con exactamente los mismos datos | Dos ids de plan distintos y dos ids de primera solicitud distintos; no se afirma deduplicación de planes | Alcance de idempotencia |
| CP-40 | Paciente existente inactivo; registrar plan de inicio hoy; intentar citar mediante CU13 | Según reglas existentes: solicitud puede generarse; CU13 rechaza citación por inactividad, sin crear cita | Compatibilidad, limitación clínica |

### Autorización, adaptador y composición

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-41 | Adaptador con servicio o IdentidadMedico null, individualmente; DTO null con dependencias válidas | NullPointerException para dependencia; IllegalArgumentException para DTO; no se registra plan | Equivalencia |
| CP-42 | IdentidadMedico devuelve Optional.empty(), `""`, `"   "` o lanza IllegalStateException | SecurityException; cero planes y solicitudes | Equivalencia, seguridad |
| CP-43 | Identidad autorizada MED-101, DTO base | Devuelve id del plan; solicitud de ocurrencia 1 atribuida a MED-101 con datos y prioridad correctos | Normal, conversión |
| CP-44 | DTO con prioridad null o unidad null, individualmente, médico válido | IllegalArgumentException del dominio; cero planes y solicitudes | Validación delegada |
| CP-45 | ServicioSesiones: sesión médica válida con DNI 87654321B | admitirMedico devuelve el DNI autenticado y renueva actividad | Seguridad, normal |
| CP-46 | Referencias null, malformada, desconocida; sesiones PACIENTE, ADMINISTRATIVO y ADMINISTRADOR | admitirMedico devuelve Optional.empty(); contrato CU07 rechaza el acceso, sin altas | Each-Use, seguridad |
| CP-47 | Sesión médica revocada o expirada (inactividad y vida absoluta) | Optional.empty(); adaptador previamente creado no puede registrar planes tras revocación/expiración | Límites, seguridad |
| CP-48 | Médico autenticado; resolutor sin correspondencia, o devuelve identificador blanco | SecurityException; no se registra plan. No se usa el DNI como id profesional por defecto | Integración, seguridad |
| CP-49 | Médico válido, resolutor 87654321B -> MED-101; registrar con composición; consultar lista con sesión administrativa real | La lista CU15 contiene exactamente la solicitud de CU07, con id esperado y MED-101; CU06 comparte las solicitudes y CU13 puede asignar hueco | Integración extremo a extremo servidor |
| CP-50 | Registrar plan futuro con sesión válida, cerrar sesión, avanzar reloj a la fecha y ejecutar revisión automática | Se emite solicitud con MED-101 pese al cierre; una nueva prescripción con la referencia revocada se rechaza | Integración, seguridad |
| CP-51 | Dos adaptadores del mismo entorno con referencias válidas; registrar dos planes y revisar | Ambos planes se procesan y aparecen en la misma lista administrativa | Composición compartida |

### Programación automática y ciclo de vida

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-52 | Constructor con servicio null o frecuencia null, cero, -1 segundo, Duration.ofSeconds(Long.MAX_VALUE), individualmente | NullPointerException para null; IllegalArgumentException para cero, negativa o no representable | Equivalencia, límites |
| CP-53 | Plan futuro 01/02; avanzar reloj a 01/02 antes de iniciar programador, sin llamar manualmente a procesar | El programador emite la solicitud en su primera pasada; verificar mediante señal de infraestructura con timeout | Integración automática |
| CP-54 | Iniciar programador con plan futuro y fecha actual 31/01; tras primera revisión avanzar a 01/02 | Una revisión posterior emite la solicitud sin intervención manual | Programación periódica |
| CP-55 | Llamar a iniciar dos veces; frecuencia larga para distinguir primera pasada; controlar invocaciones al reloj de revisión | Una sola tarea inicial, no dos; la lista no contiene duplicados | Ciclo de vida |
| CP-56 | Programador iniciado; simular RuntimeException en una revisión mediante reloj controlado; permitir siguiente revisión | La siguiente pasada se ejecuta y emite la solicitud pendiente | Tolerancia a fallos |
| CP-57 | Cerrar programador iniciado (sin bloqueo artificial), cerrar otra vez y avanzar reloj con ocurrencia futura | Cierre repetible, no se emiten nuevas solicitudes por el programador; iniciar después lanza IllegalStateException | Ciclo de vida |
| CP-58 | Cerrar programador antes de iniciar | Cierre seguro; iniciar posteriormente lanza IllegalStateException | Alternativo |

## 4. Condiciones de ejecución y trazabilidad

- Las pruebas directas del procesamiento podrán ubicarse en el paquete `servicio` para usar la operación interna sin convertirla en API pública. Las pruebas de programación automática deben usar el programador real y verificar emisiones observables sin invocar manualmente esa operación.
- Para concurrencia y programación utilizar barreras, CountDownLatch, Future con timeout o mecanismos de observación equivalentes, con plazo acotado y cierre en finally/try-with-resources. Evitar esperas largas, sleeps como única sincronización, fechas del sistema y pruebas que dependan del orden de ejecución. No modificar código de producción solo para aumentar cobertura ni usar reflexión para forzar ramas privadas.
- CP-01–CP-23: RF07, cálculo, validación y persistencia del plan. CP-24–CP-40: RF07, registro, emisión, idempotencia, tolerancia a fallos y compatibilidad CU06/CU13/CU15. CP-41–CP-51: RF07, autorización y composición. CP-52–CP-58: RF07, ejecución automática y ciclo de vida.
- Clases de test propuestas: `modelo/PrescripcionSeguimientoTest`, `persistencia/RepositorioPrescripcionesSeguimientoTest`, `servicio/ServicioSeguimientoPeriodicoTest`, `servicio/ServicioSolicitudesMedicoSeguimientoTest`, `servicio/ServicioSesionesMedicoTest`, `controlador/PrescripcionSeguimientoAdaptadorTest`, `servicio/ProgramadorSeguimientoPeriodicoTest`, `integracion/cu07/SeguimientoPeriodicoCu07IntegracionTest`. Los nombres y la correspondencia exacta CP-método se completarán tras implementar los tests. Un CP parametrizado puede originar varias ejecuciones y no debe confundirse con un método JUnit.
- Mantener y ejecutar la regresión existente (referencia comunicada antes de estos tests: 595 ejecuciones cliente y 1048 servidor; cero fallos, errores u omisiones). No modificar ni reducir tests existentes para conseguir un resultado verde.
- Verificación final prevista: `mvn clean verify` desde la raíz, Surefire con cero fallos/errores y ninguna omisión sin justificar; comprobar JaCoCo del módulo y de las clases implicadas en CU07, mínimo 75 % de líneas y 65 % de ramas, objetivo de líneas superior al 80 % según planificación. Duplicación inferior al 3 % según métrica y alcance acordados. Registrar resultados reales, sin estimarlos a partir del diseño.
- No se exige persistencia tras reiniciar ni un directorio profesional de producción porque no están disponibles en esta arquitectura. Se valida la integración con una fuente profesional inyectada y la composición real. La idempotencia solo cubre ocurrencias de un mismo plan sobre el repositorio compartido dentro de una JVM. El cierre del programador tiene espera acotada; un trabajo que no coopere con la interrupción puede superar el plazo. No se afirma una garantía de parada inmediata. La sintaxis del PlantUML aún no se ha validado con su compilador.
- Si algún caso no puede ejecutarse con las interfaces existentes, identificarlo antes de generar los tests, justificar el motivo y solicitar una decisión humana. No omitirlo silenciosamente ni cambiar las expectativas para adaptarlas al resultado real.

## 5. Aprobación previa y resultados

- Revisión humana del diseño: pendiente.
- Revisión con otra integrante: pendiente.
- Fecha real de aprobación: pendiente.
- Correspondencia CP-test y resultados Surefire/JaCoCo: pendientes de implementación y ejecución.

## 6. Implementación, trazabilidad y resultados de calidad

### 6.1. Entorno y evidencia de ejecución

Verificación del 05/12/2026 en `feature/CU07-servidor`, RF07, issue #99. Los apartados 1 a 5 conservan el diseño y sus anotaciones previas a la ejecución. Esta sección registra la implementación y la evidencia posterior.

| Componente | Versión | Evidencia |
|---|---|---|
| Java | 21 (21.0.4 en ejecución) | Propiedad `maven.compiler.release` del [POM raíz](../../pom.xml) y `java.version` en los XML de Surefire |
| Maven | 3.9.16 | Ejecutable e instalación local de Maven |
| JUnit Jupiter | 6.1.3 | POM raíz y ruta de clases recogida en los XML de Surefire |
| Maven Surefire Plugin | 3.5.6 | POM raíz |
| JaCoCo | 0.8.16 | POM raíz y pie del informe HTML de JaCoCo |
| Maven PMD Plugin | 3.26.0 | Versión fijada en el comando de CPD |
| Motor PMD | 7.7.0 | Atributo `pmdVersion` en los tres informes CPD |

### 6.2. Implementación de las pruebas

Se implementaron los **58 casos diseñados, CP-01 a CP-58**, en ocho clases JUnit. Surefire registró **106 ejecuciones de CU07**, incluidas las variantes parametrizadas. Las rutas siguientes son relativas a `servidor/src/test/java/es/uclm/esi/iso2/`.

| Archivo | Responsabilidad | Ejecuciones |
|---|---|---:|
| `modelo/PrescripcionSeguimientoTest.java` | Validaciones, límites y calendario de ocurrencias | 37 |
| `persistencia/RepositorioPrescripcionesSeguimientoTest.java` | Altas, consultas, duplicados e instantáneas inmodificables | 3 |
| `servicio/ServicioSeguimientoPeriodicoTest.java` | Matriz pairwise, emisión, recuperación, concurrencia y efectos de CU13 y CU15 | 28 |
| `servicio/ServicioSolicitudesMedicoSeguimientoTest.java` | Colisión de identificadores y recuperación tras cambios del catálogo | 2 |
| `servicio/ServicioSesionesMedicoTest.java` | Admisión médica y renovación de actividad | 1 |
| `controlador/PrescripcionSeguimientoAdaptadorTest.java` | Autorización, conversión y validación delegada | 10 |
| `servicio/ProgramadorSeguimientoPeriodicoTest.java` | Pasadas automáticas, recuperación ante fallos y ciclo de vida | 11 |
| `integracion/cu07/SeguimientoPeriodicoCu07IntegracionTest.java` | Composición, sesiones, resolución profesional e integración con CU06, CU13 y CU15 | 14 |
| `integracion/cu07/DatosCu07.java` | Datos ficticios comunes, relojes controlados y preparación de sesiones | — |
| `integracion/cu07/EntornoServicioCu07.java` | Preparación aislada de servicios y repositorios en memoria | — |

La matriz parametrizada CP-01 a CP-09 verifica las nueve combinaciones unidad–prioridad y los seis pares de cada combinación unidad–inicio y prioridad–inicio. Así cubre Each-Use para los tres factores. Los demás casos parametrizados aíslan las clases de equivalencia y los límites indicados en el diseño. El alcance pairwise se limita a los tres factores de la matriz.

Se ejecutaron los servicios, las sesiones, los adaptadores, la composición y el programador reales con repositorios en memoria. Los dobles se limitaron al proveedor SSO y a la resolución de identidad profesional para controlar roles y correspondencias, a catálogos configurables para retirar y restaurar tipos y a relojes controlados para reproducir vencimientos y expiraciones. La instrumentación de persistencia permitió provocar fallos antes y después de guardar, comprobar el monitor compartido y señalizar escrituras. Las escrituras exitosas instrumentadas delegaron en el repositorio real.

#### Correcciones tras la auditoría

| Casos | Corrección incorporada |
|---|---|
| CP-13 | Las filas de intervalo inválido usan `numeroPruebas = 3`. |
| CP-32 | La instrumentación comprueba el monitor en búsqueda, validación y escritura. Exige dos búsquedas, una ausencia, un intento de escritura y una escritura completada. La barrera de arranque queda fuera de las secciones sincronizadas. |
| CP-33 y CP-34 | Se observa por separado el estado tras el fallo, la primera recuperación y el reintento posterior. CP-34 conserva la comparación con la solicitud escrita antes del fallo de respuesta. |
| CP-46 a CP-48 | La integración se complementa con el adaptador y repositorios reales observables. En CP-47 se reutiliza el adaptador tras una primera operación autorizada y se verifica mediante el programador real que solo se emite la ocurrencia del plan aceptado. |
| CP-54 | La segunda pasada se detiene antes de leer la fecha. La prueba avanza el reloj una vez terminada la primera pasada. |
| CP-55 y CP-57 | Se observa la terminación del hilo de revisión y se comprueba que el inicio posterior al cierre se rechaza. CP-57 comprueba el cierre repetido y la ausencia de nuevas escrituras. |

#### Correspondencia CP–JUnit

| Caso | Clase JUnit | Método | Ejecuciones |
|---|---|---|---:|
| CP-01 a CP-09 | `ServicioSeguimientoPeriodicoTest` | `matrizPairwise` | 9 |
| CP-10 | `PrescripcionSeguimientoTest` | `cp10_getters` | 1 |
| CP-11 | `PrescripcionSeguimientoTest` | `cp11_textosInvalidos` | 18 |
| CP-12 | `PrescripcionSeguimientoTest` | `cp12_valoresNulos` | 3 |
| CP-13 | `PrescripcionSeguimientoTest` | `cp13_limitesInvalidos` | 4 |
| CP-14 | `PrescripcionSeguimientoTest` | `cp14_unicaFecha` | 1 |
| CP-15 | `PrescripcionSeguimientoTest` | `cp15_ocurrenciaFueraDeRango` | 3 |
| CP-16 | `PrescripcionSeguimientoTest` | `cp16_mesCorto` | 1 |
| CP-17 | `PrescripcionSeguimientoTest` | `cp17_bisiesto` | 1 |
| CP-18 | `PrescripcionSeguimientoTest` | `cp18_intervaloDos` | 3 |
| CP-19 | `PrescripcionSeguimientoTest` | `cp19_fechaNoRepresentable` | 1 |
| CP-20 | `PrescripcionSeguimientoTest` | `cp20_multiplicacionLong` | 1 |
| CP-21 | `RepositorioPrescripcionesSeguimientoTest` | `cp21_consultaEnOrden` | 1 |
| CP-22 | `RepositorioPrescripcionesSeguimientoTest` | `cp22_rechazaNuloYDuplicado` | 1 |
| CP-23 | `RepositorioPrescripcionesSeguimientoTest` | `cp23_instantaneaInmodificable` | 1 |
| CP-24 | `ServicioSeguimientoPeriodicoTest` | `cp24_fechaAnterior` | 1 |
| CP-25 | `ServicioSeguimientoPeriodicoTest` | `cp25_referenciasInexistentes` | 2 |
| CP-26 | `ServicioSeguimientoPeriodicoTest` | `cp26_dependenciaNula` | 4 |
| CP-27 | `ServicioSeguimientoPeriodicoTest` | `cp27_recuperaAtrasos` | 1 |
| CP-28 | `ServicioSeguimientoPeriodicoTest` | `cp28_planFuturo` | 1 |
| CP-29 | `ServicioSeguimientoPeriodicoTest` | `cp29_idempotencia` | 1 |
| CP-30 | `ServicioSeguimientoPeriodicoTest` | `cp30_conservaPrioridadYFecha` | 1 |
| CP-31 | `ServicioSeguimientoPeriodicoTest` | `cp31_conservaEstadoYCancelaSinDuplicar` | 1 |
| CP-32 | `ServicioSeguimientoPeriodicoTest` | `cp32_revisionesConcurrentes` | 1 |
| CP-33 | `ServicioSeguimientoPeriodicoTest` | `fallosAntesYDespuesDeGuardar` · fallo antes de guardar | 1 |
| CP-34 | `ServicioSeguimientoPeriodicoTest` | `fallosAntesYDespuesDeGuardar` · fallo después de guardar | 1 |
| CP-35 | `ServicioSeguimientoPeriodicoTest` | `cp35_falloDeGuardadoDelPlan` | 1 |
| CP-36 | `ServicioSeguimientoPeriodicoTest` | `cp36_aislaFalloEntrePlanes` | 1 |
| CP-37 | `ServicioSolicitudesMedicoSeguimientoTest` | `cp37_rechazaColisionDeOrigen` | 1 |
| CP-38 | `ServicioSolicitudesMedicoSeguimientoTest` | `cp38_recuperaSinCatalogoYReintentaAltaNueva` | 1 |
| CP-39 | `ServicioSeguimientoPeriodicoTest` | `cp39_planesIdenticosSonIndependientes` | 1 |
| CP-40 | `ServicioSeguimientoPeriodicoTest` | `cp40_pacienteInactivo` | 1 |
| CP-41 | `PrescripcionSeguimientoAdaptadorTest` | `cp41_dependenciasODtoNulo` | 3 |
| CP-42 | `PrescripcionSeguimientoAdaptadorTest` | `cp42_identidadDenegada` | 4 |
| CP-43 | `PrescripcionSeguimientoAdaptadorTest` | `cp43_registraConIdentidadVerificada` | 1 |
| CP-44 | `PrescripcionSeguimientoAdaptadorTest` | `cp44_enumNuloValidadoPorDominio` | 2 |
| CP-45 | `ServicioSesionesMedicoTest` | `cp45_admiteYRenuevaActividad` | 1 |
| CP-46 | `SeguimientoPeriodicoCu07IntegracionTest` | `cp46_referenciaInvalidaOUOtroRol` | 6 |
| CP-47 | `SeguimientoPeriodicoCu07IntegracionTest` | `cp47_referenciaRevocadaOExpirada` | 3 |
| CP-48 | `SeguimientoPeriodicoCu07IntegracionTest` | `cp48_sinIdentificadorProfesional` | 2 |
| CP-49 | `SeguimientoPeriodicoCu07IntegracionTest` | `cp49_cu06Cu13YCu15CompartenSolicitudes` | 1 |
| CP-50 | `SeguimientoPeriodicoCu07IntegracionTest` | `cp50_programaSinSesionOriginal` | 1 |
| CP-51 | `SeguimientoPeriodicoCu07IntegracionTest` | `cp51_dosAdaptadoresCompartenPlanesYLista` | 1 |
| CP-52 | `ProgramadorSeguimientoPeriodicoTest` | `cp52_constructorInvalido` | 5 |
| CP-53 | `ProgramadorSeguimientoPeriodicoTest` | `cp53_emiteEnPrimeraRevision` | 1 |
| CP-54 | `ProgramadorSeguimientoPeriodicoTest` | `cp54_emiteEnRevisionPosterior` | 1 |
| CP-55 | `ProgramadorSeguimientoPeriodicoTest` | `cp55_inicioRepetido` | 1 |
| CP-56 | `ProgramadorSeguimientoPeriodicoTest` | `cp56_continuaDespuesDeFalloDeRevision` | 1 |
| CP-57 | `ProgramadorSeguimientoPeriodicoTest` | `cp57_cierreRepetidoCancelaSiguientesRevisiones` | 1 |
| CP-58 | `ProgramadorSeguimientoPeriodicoTest` | `cp58_cierraAntesDeIniciar` | 1 |
| **Total** | **8 clases** | **58 casos diseñados** | **106** |

### 6.3. Resultados de Surefire

La ejecución manual de `mvn clean verify` desde la raíz terminó con **`BUILD SUCCESS`**. Los recuentos se obtuvieron de los XML existentes en `<módulo>/target/surefire-reports/`. Contratos carece de suites Surefire generadas y el POM raíz no aporta ejecuciones.

| Módulo | Ejecuciones | De CU07 | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| Contratos | 0 | 0 | 0 | 0 | 0 |
| Cliente | 595 | 0 | 0 | 0 | 0 |
| Servidor | 1154 | 106 | 0 | 0 | 0 |
| **Proyecto** | **1749** | **106** | **0** | **0** | **0** |

### 6.4. Resultados de JaCoCo

Fuente: `servidor/target/site/jacoco/jacoco.xml`. Cada celda indica **elementos cubiertos / total y porcentaje cubierto**. El total menos los cubiertos es el número de elementos sin cubrir. La cobertura procede de la **suite global del servidor**, incluidas las clases compartidas.

| Ámbito | Instrucciones | Líneas | Ramas | Métodos |
|---|---:|---:|---:|---:|
| Servidor completo | 5753 / 6052 · 95,06 % | 1354 / 1417 · 95,55 % | 572 / 642 · 89,10 % | 377 / 391 · 96,42 % |
| Clases nuevas de CU07 | 714 / 735 · 97,14 % | 168 / 174 · 96,55 % | 61 / 65 · 93,85 % | 44 / 44 · 100 % |

El agregado de clases nuevas suma los contadores antes de calcular los porcentajes. Incluye la clase interna nueva `ConSeguimientoPeriodico` y excluye las clases compartidas. `ResolutorIdentidadProfesional` es una interfaz sin código ejecutable. La clase sintética `PrescripcionSeguimiento$1` figura en el XML sin contadores. Ambas carecen de contribución al agregado. Un guion indica que el contador no es aplicable.

| Clase | Ámbito | Instrucciones | Líneas | Ramas | Métodos |
|---|---|---:|---:|---:|---:|
| `PrescripcionSeguimiento` | Nueva | 167 / 167 · 100 % | 41 / 41 · 100 % | 21 / 21 · 100 % | 14 / 14 · 100 % |
| `UnidadPeriodicidad` | Nueva | 21 / 21 · 100 % | 4 / 4 · 100 % | — | 1 / 1 · 100 % |
| `RepositorioPrescripcionesSeguimiento` | Nueva | 44 / 44 · 100 % | 10 / 10 · 100 % | 4 / 4 · 100 % | 5 / 5 · 100 % |
| `ServicioSeguimientoPeriodico` | Nueva | 216 / 216 · 100 % | 46 / 46 · 100 % | 15 / 16 · 93,75 % | 8 / 8 · 100 % |
| `ServicioSolicitudesMedico` | Compartida modificada | 232 / 245 · 94,69 % | 55 / 59 · 93,22 % | 24 / 30 · 80,00 % | 9 / 9 · 100 % |
| `ServicioSesiones` | Compartida modificada | 318 / 330 · 96,36 % | 63 / 66 · 95,45 % | 23 / 26 · 88,46 % | 15 / 15 · 100 % |
| `ServicioSesiones.Sesion` | Interna existente | 18 / 18 · 100 % | 1 / 1 · 100 % | — | 1 / 1 · 100 % |
| `PrescripcionSeguimientoAdaptador` | Nueva | 102 / 102 · 100 % | 20 / 20 · 100 % | 8 / 8 · 100 % | 5 / 5 · 100 % |
| `ResolutorIdentidadProfesional` | Interfaz nueva sin código ejecutable | — | — | — | — |
| `ProgramadorSeguimientoPeriodico` | Nueva | 116 / 137 · 84,67 % | 33 / 39 · 84,62 % | 13 / 16 · 81,25 % | 5 / 5 · 100 % |
| `ComposicionCitasAdministrativas` | Compartida modificada | 152 / 152 · 100 % | 21 / 21 · 100 % | — | 5 / 5 · 100 % |
| `ComposicionCitasAdministrativas.Flujo` | Interna compartida modificada | 18 / 18 · 100 % | 1 / 1 · 100 % | — | 1 / 1 · 100 % |
| `ComposicionCitasAdministrativas.ConCitasPaciente` | Interna existente | 43 / 43 · 100 % | 8 / 8 · 100 % | — | 6 / 6 · 100 % |
| `ComposicionCitasAdministrativas.ConSeguimientoPeriodico` | Interna nueva | 48 / 48 · 100 % | 14 / 14 · 100 % | — | 6 / 6 · 100 % |

#### Cobertura pendiente relevante

- `ServicioSeguimientoPeriodico.java`, línea 108. Falta la rama de reintento al detectar un UUID de prescripción ya registrado.
- `ProgramadorSeguimientoPeriodico.java`, líneas 68 a 76. El cierre normal está cubierto. Quedan el agotamiento de la primera espera, las dos salidas de la segunda espera tras solicitar la interrupción del ejecutor y el tratamiento de la interrupción del hilo que cierra. Esta clase concentra las seis líneas sin cubrir del conjunto nuevo.
- `ServicioSolicitudesMedico.java`, líneas 47 a 51 y 107 a 108. La colisión de origen se comprueba mediante la justificación. Faltan las salidas por discrepancia individual de paciente, médico, tipo e indicación y la devolución de `null` por el repositorio al guardar. Los demás huecos corresponden a la consulta compartida por médico, líneas 69 a 74.
- `ServicioSesiones.java`, líneas 78, 153 a 154 y 160 a 161. Quedan la colisión de referencias al abrir sesión, la ausencia de SHA-256 y el rechazo de duraciones de cero o negativas. La admisión médica y la admisión común están cubiertas.

### 6.5. Duplicación de código

Comando ejecutado manualmente desde la raíz:

```text
mvn org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd
```

La medición sigue los procedimientos de [CU13](CU13-casos-prueba-cliente.md#pmd-cpd) y [CU14](CU14-casos-prueba-cliente.md#186-análisis-de-duplicación-de-código). Se contaron los intervalos físicos inclusivos de los informes `<módulo>/target/cpd.xml`, deduplicados por archivo y número de línea. El denominador contiene las líneas no vacías de los archivos Java de producción de `src/main/java`. Se excluyeron las pruebas y los archivos generados. El valor global ponderado divide la suma de las líneas duplicadas únicas por la suma de las líneas contabilizadas.

| Módulo | Líneas duplicadas únicas / líneas no vacías | Duplicación |
|---|---:|---:|
| Contratos | 0 / 409 | 0,00 % |
| Cliente | 38 / 5263 | 0,72 % |
| Servidor | 0 / 3300 | 0,00 % |
| **Proyecto ponderado** | **38 / 8972** | **0,42 %** |

El descriptor del objetivo CPD 3.26.0 fija `minimumTokens=100`, lenguaje `java`, formato `xml`, `includeTests=false` y `aggregate=false`. `ignoreIdentifiers`, `ignoreLiterals` e `ignoreAnnotations` tienen valor `false`. El comando y la configuración del proyecto mantienen esos valores. Los XML identifican el motor PMD 7.7.0. La medición es independiente por módulo y deja fuera la duplicación entre módulos y los fragmentos inferiores a 100 tokens.

El único bloque detectado contiene **112 tokens**, con una aparición en `VistaGestionIntegraciones.java`, líneas 110 a 128, y otra en `VistaGestionPacientes.java`, líneas 114 a 132. Ambas apariciones existían en la base integrada `300a78d`. Ningún bloque detectado afecta a archivos Java nuevos o modificados por CU07.

### 6.6. Cumplimiento de los criterios de calidad

| Criterio | Objetivo | Resultado verificado | Cumplimiento |
|---|---|---|---|
| Cobertura mínima de líneas | Al menos 75 % | Servidor 95,55 % y clases nuevas 96,55 % | Sí |
| Cobertura deseable de líneas | Superior al 80 % | Servidor 95,55 % y clases nuevas 96,55 % | Sí |
| Cobertura de ramas | Al menos 65 % | Servidor 89,10 % y clases nuevas 93,85 % | Sí |
| Duplicación | Inferior al 3 % | Servidor 0,00 %, contratos 0,00 %, cliente 0,72 % y proyecto ponderado 0,42 % | Sí, con el alcance modular de CPD |
| Fallos, errores y omisiones | Cero | 0 fallos, 0 errores y 0 omisiones en 1749 ejecuciones | Sí |
| Casos diseñados | CP-01 a CP-58 implementados y ejecutados | 58 de 58, con 106 ejecuciones JUnit de CU07 | Sí |

El POM configura el mínimo global del 75 % de líneas de JaCoCo como comprobación no bloqueante. Los objetivos de ramas y duplicación se evaluaron a partir de sus informes respectivos.

### 6.7. Limitaciones

- La persistencia es exclusivamente en memoria. Los planes y las solicitudes se pierden al reiniciar el servidor.
- La fuente profesional real para resolver el identificador médico sigue pendiente de integración. Las pruebas ejercitan la frontera mediante una dependencia inyectada.
- El módulo servidor carece de un punto de arranque de producción. El entorno de integración o demostración debe iniciar y cerrar explícitamente la composición de CU07 y proporcionar el reloj clínico.
- La idempotencia se limita a las ocurrencias de una misma prescripción sobre la instancia compartida del repositorio de solicitudes dentro de una JVM.
- CP-55 observa posibles segundas pasadas dentro de una ventana acotada de 250 ms. La API pública carece de un contador de tareas programadas. La prueba comprueba además la terminación del hilo observado y el rechazo del inicio después del cierre.
- CP-32 verifica el monitor y los intentos de escritura observados en dos revisiones concurrentes. Su alcance no cubre todos los entrelazados posibles.
- El [PlantUML de CU07](../diagramas/CU07-diseno-servidor.puml) se revisó estructuralmente. Siguen pendientes la validación con el compilador PlantUML y la comprobación gráfica.
