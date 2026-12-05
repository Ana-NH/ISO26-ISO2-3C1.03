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
