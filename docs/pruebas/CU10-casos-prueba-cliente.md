# CU10 · RF10 · Diseño y resultados de pruebas del cliente

## 1. Identificación y alcance

- **Issues:** cliente #109, servidor #107, caso original #17. PR del servidor #108.
- **Planificación:** Construcción, iteración 4, release objetivo `v0.4.0`.
- **Rama y base:** `feature/CU10-cliente`, base `3e0871d6429327fcf1902b21f04be8eb213d2c3c`.
- **Diseño:** `7b6bd8a`. **Implementación auditada:** `f84130bd2d3015339e6921b21987f351b8913da7`.
- **Inicio de la rama:** 05/12/2026 a las 22:55:54, Europe/Madrid.
- **Versiones verificadas:** padre `0.1.0-SNAPSHOT`, contratos `0.5.0-SNAPSHOT`, cliente `1.11.0-SNAPSHOT` y servidor `1.5.0-SNAPSHOT`.
- **Estado:** pruebas automáticas superadas y recorridos gráficos confirmados por la responsable. Revisión independiente e integración del cliente pendientes.

Se verifican la vista, el estado, el controlador, el enlace autenticado, la navegación y la composición cliente-servidor. El servidor conserva la responsabilidad sobre autorización, elegibilidad, persistencia y restauración. Los recorridos conjuntos comprueban efectos observables de RF10 desde el cliente y el estado compartido sin repetir la matriz de 141 pruebas del servidor. [Decisiones](../../DECISIONS.md) · [Diseño cliente](../diagramas/CU10-diseno-cliente.puml) · [Diseño servidor](../diagramas/CU10-diseno-servidor.puml) · [Pruebas servidor](CU10-casos-prueba.md) · [CU01 cliente](CU01-casos-prueba-cliente.md) · [CU07 cliente](CU07-casos-prueba-cliente.md) · [CU13 cliente](CU13-casos-prueba-cliente.md)

## 2. Requisitos específicos y aceptación funcional

| Requisito | Criterio observable |
|---|---|
| `RF10-CLI-01` · Acceso | Solo una sesión médica con contrato ligado puede entrar. La referencia se liga durante el login, fuera del EDT. Volver limpia el panel y cerrar sesión delega en el flujo común. |
| `RF10-CLI-02` · Consulta | Fecha inicial de Madrid, consulta explícita y fecha validada antes de llamar. El resultado vigente muestra las seis columnas, lista vacía o aviso de error. |
| `RF10-CLI-03` · Selección | Tabla de solo lectura y selección única. La fila visible se convierte al índice del modelo, y el DTO conserva el hueco y la fecha exacta. Cambiar de fila o de fecha retira el borrador anterior. |
| `RF10-CLI-04` · Registro | La confirmación válida dispara un envío con cita, hueco, fecha observada y texto exactos. Cancelar o confirmar con contexto obsoleto no envía. |
| `RF10-CLI-05` · Recuperación | Un rechazo o resultado incierto invalida la lista y la selección. Se requiere consulta correcta y nueva selección. El éxito muestra ID y fecha de registro y refresca la lista. |
| `RF10-CLI-06` · Sesión y concurrencia | Las llamadas se ejecutan fuera del EDT. Solo la sesión, activación y operación vigentes pueden aplicar el resultado. Un registro pendiente bloquea el reenvío en la misma sesión, incluso tras volver al panel. |
| `RF10-CLI-07` · Integración | El cliente observa las citas propias y registra mediante el contrato real. Cita y solicitud quedan realizadas y el hueco se conserva ocupado y asociado. |

## 3. Entorno, datos y observación

**Automatización.** Java 21 y JUnit Jupiter según Maven del proyecto. Construir vistas y ejecutar acciones y comprobaciones Swing en el EDT mediante `invokeAndWait` o el mecanismo equivalente de las suites existentes. Las esperas se hacen desde el hilo de prueba. En cada caso se crean componentes y sesiones aislados. Usar `@ParameterizedTest` y nombres que incluyan el identificador de caso y variante. La integración conjunta se ubicará en las fuentes de prueba del servidor, siguiendo D-0013.

**Datos sintéticos.** Médicos M1 y M2 con identificadores de agenda distintos, pacientes P1 y P2, y un administrativo. En pruebas del cliente, dos DTO propios de M1 con citas C1 y C2, huecos H1/H2, DNI sintéticos y códigos T1/T2. Usar una fecha programada de C1 con segundos y nanosegundos, p. ej. `2026-02-10T09:15:12.123456789`, para demostrar que el envío preserva la fecha aunque la vista solo muestre minutos. La confirmación válida devuelve un ID sintético y una fecha de registro distinta de la programada. Para integración, una tercera cita corresponde a M2. El catálogo sintético resuelve los códigos que se usen en la preparación.

**Dobles del cliente.** Usar dobles de `GestionRealizacionPruebas` que capturen fecha, DTO, orden y número de llamadas, y programen listas, excepciones o esperas. Para la vinculación, usar un doble de `GestionSesiones` con referencias distinguibles y registro de revocaciones. El cliente no debe reproducir reglas de elegibilidad en esos dobles. La integración usa `ServicioSesiones` y servicios y repositorios reales, con SSO, resolutor, catálogo y reloj controlados.

**Modal y lanzamiento.** El diseño requería puntos de inyección autorizados para automatizar en headless la aceptación, la cancelación, la reentrada modal y el fallo local de lanzamiento de `SwingWorker`. La sección 15.6 describe los dos mecanismos implantados. El fallo de apertura se sigue comprobando con `HeadlessException` y el comportamiento visual se verifica con el diálogo real.

**Oráculos comunes.**

| Código | Observación |
|---|---|
| **Q+** | Lista visible de la consulta vigente y fecha exacta enviada al contrato. La selección y el borrador anteriores se retiran. Registrar requiere seleccionar una fila del nuevo resultado. |
| **Q0** | Mensaje de lista vacía, cero filas y registro deshabilitado. |
| **Q−** | Aviso genérico de carga, lista y selección invalidadas y posibilidad de volver a consultar. |
| **R+** | Un envío con los cuatro valores exactos. Confirmación con el ID y la fecha devueltos; retiro de selección e incidencias; una consulta automática de la fecha original. |
| **R−** | Mensaje propio de rechazo o de incertidumbre, lista, fecha consultada y selección invalidadas. Una consulta correcta y una nueva selección son necesarias antes de otro registro. El doble registra un solo envío y ningún reenvío automático. |
| **S−** | Consulta denegada con acceso vigente. Se limpian los datos, se aplica reautenticación una vez y se revoca la referencia por el flujo común. La denegación durante **registro** usa `R−`, conserva sesión y no revoca. |

## 4. Particiones de equivalencia

| Dimensión | Clases |
|---|---|
| Acceso | Médico con enlace, médico sin enlace, otro rol, sesión inexistente o sustituida, enlace nulo o fallido, intento de login obsoleto. |
| Fecha | Ordinaria válida, bisiesta válida, vacía, en blanco, sintaxis incorrecta, día o mes inexistente. |
| Consulta | Filas coherentes, vacía, respuesta inválida, denegada, fallo técnico. Listado previo ausente o con selección y borrador. |
| Selección | Ninguna, DTO vigente, selección cambiada, índice visible reordenado, DTO o contexto obsoleto. |
| Incidencias | Vacías, solo espacios, texto, blancos exteriores, multilínea. El cliente transmite el texto capturado; la normalización corresponde al servidor. |
| Confirmación | Aceptada, cancelada, fallo de apertura, obsoleta al volver del modal. |
| Registro | Confirmado, rechazo de acceso, rechazo de datos, rechazo de operación, fallo técnico posterior al inicio, respuesta no verificable, fallo local antes de iniciar. |
| Refresco | Filas, vacío, fallo técnico, denegación, respuesta obsoleta. |
| Contexto asíncrono | Sesión, activación y operación vigentes; obsolescencia de cualquiera; registro anterior aún pendiente en la misma sesión. |

## 5. Valores límite

| Límite | Datos y oráculo | Caso |
|---|---|---|
| Cambio de día en Madrid | Reloj UTC a `2026-02-10T22:59:59.999999999Z` y `2026-02-10T23:00:00Z`. El campo muestra 10 y 11 de febrero respectivamente, sin consulta automática. | `CP-C-01` |
| Bisiesto y calendario | `2028-02-29` válido; `2026-02-29`, `2028-02-30` y `2026-13-01` inválidos. | `PW-C-04` a `PW-C-06`, `CP-C-02` |
| Formato estricto | Ausencia de texto, espacios, longitud de año 3 o 5, día o mes con una cifra, separador incorrecto, espacios exteriores y caracteres adicionales. Cero llamadas para cada variante. | `CP-C-02` |
| Selección de una lista | Sin fila (`-1`), primera y última fila, e índice igual al tamaño en el modelo. El valor fuera de rango retira la selección. | `CP-S-01`, `CP-S-02` |
| Incidencia y precisión | Longitud cero, un espacio, un carácter visible y texto con salto interior. Fecha programada con fracción de segundo. | `CP-S-04`, `CP-R-03`, `PW-R-01` a `PW-R-09` |

## 6. Matriz Each-Use

Cada valor enumerado es una variante trazable. En los rechazos dirigidos, se mantienen válidas las demás condiciones para aislar el motivo.

| Factor | Niveles | Casos que los cubren |
|---|---|---|
| Rol y acceso | MEDICO, PACIENTE, ADMINISTRATIVO, ADMINISTRADOR; factoría presente o ausente; sesión vigente, inexistente, sustituida | `CP-A-01` a `CP-A-04` |
| Enlace y login | Contrato ligado, retorno nulo, fallo de factoría, login vigente, login obsoleto tras emitir referencia | `CP-A-01`, `CP-A-05`, `CP-A-06` |
| Fecha | Ordinaria, bisiesta, vacía, blanca, formato incorrecto, calendario inválido | `PW-C-*`, `CP-C-01`, `CP-C-02` |
| Listado previo | Ausente, con selección y borrador, invalidado por edición de fecha | `PW-C-*`, `CP-C-03` |
| Resultado de consulta | Filas, vacío, fallo técnico, denegación, lista nula, fila nula, fila incompleta, fecha ajena | `PW-C-*`, `CP-C-04` a `CP-C-07` |
| Fila y selección | Sin fila, válida, reordenada, distinta de la anterior, índice fuera de rango | `CP-S-01` a `CP-S-03` |
| Texto enviado | Vacío, espacios, texto de un carácter, blancos exteriores, multilínea | `CP-S-04`, `PW-R-*` |
| Estado visible de cita elegible | PROGRAMADA, CONFIRMADA | `PW-R-*` |
| Confirmación | Sí, cancelación, error de apertura, operación obsoleta | `CP-R-01` a `CP-R-03`, `CP-X-02` |
| Resultado de registro | Éxito, `SecurityException`, `IllegalArgumentException`, `IllegalStateException`, fallo técnico, DTO nulo o incompleto, fallo local de lanzamiento | `PW-R-*`, `CP-R-04` a `CP-R-07` |
| Resultado de refresco | Filas, vacío, fallo técnico, denegación, resultado tardío | `CP-F-01` a `CP-F-04`, `CP-X-07` |
| Ciclo de vida y vigencia | Doble envío, reentrada modal, vuelta durante pendiente, cierre durante consulta o registro, sesión nueva, respuesta anterior de consulta, registro o refresco | `CP-X-01` a `CP-X-09` |

## 7. Matrices Pairwise verificadas

### PW-C · Consultas válidas

Factores: fecha ordinaria o bisiesta (2), resultado filas, vacío o fallo técnico (3), estado inicial sin lista o con selección (2). En la variante con selección se parte de una consulta correcta **del mismo día** y se pulsa Consultar otra vez. Sesión y fecha válidas; todos los cruces son factibles. Las filas exitosas devuelven citas del día solicitado.

| ID | Fecha | Resultado | Estado inicial | Resultado esperado |
|---|---|---|---|---|
| `PW-C-01` | Ordinaria | Filas | Sin lista | Muestra solo la lista nueva. |
| `PW-C-02` | Ordinaria | Vacía | Con selección | Retira la lista, la selección y el borrador anteriores. Muestra lista vacía. |
| `PW-C-03` | Ordinaria | Fallo | Sin lista | Muestra error de consulta. |
| `PW-C-04` | Bisiesta | Filas | Con selección | Retira la lista, la selección y el borrador anteriores. Muestra solo la lista nueva. |
| `PW-C-05` | Bisiesta | Vacía | Sin lista | Muestra lista vacía. |
| `PW-C-06` | Bisiesta | Fallo | Con selección | Retira la lista, la selección y el borrador anteriores. Muestra error de consulta. |

### PW-R · Registro con selección vigente

Factores: estado PROGRAMADA o CONFIRMADA (2), incidencias vacías, texto con blancos exteriores o multilínea (3), resultado confirmado, rechazo de operación (`IllegalStateException`) o denegación de registro (`SecurityException`) (3). Se parte de una consulta correcta, con fila seleccionada y confirmación aceptada. Cada variante produce un solo envío con valores exactos. En éxitos, el refresco del doble es correcto. Todos los cruces son factibles porque el doble controla el resultado de la llamada, incluso cuando la selección se vuelve obsoleta en el servidor.

| ID | Estado | Incidencia | Resultado | Resultado esperado |
|---|---|---|---|---|
| `PW-R-01` | PROGRAMADA | Vacío | Confirmado | Confirma y refresca. |
| `PW-R-02` | CONFIRMADA | Vacío | Rechazo | Invalida y pide consultar. |
| `PW-R-03` | PROGRAMADA | Vacío | Denegación | Invalida, conserva sesión y pide consultar. |
| `PW-R-04` | CONFIRMADA | Blancos exteriores | Confirmado | Confirma y refresca. |
| `PW-R-05` | PROGRAMADA | Blancos exteriores | Rechazo | Invalida y pide consultar. |
| `PW-R-06` | CONFIRMADA | Blancos exteriores | Denegación | Invalida, conserva sesión y pide consultar. |
| `PW-R-07` | PROGRAMADA | Multilínea | Confirmado | Confirma y refresca. |
| `PW-R-08` | CONFIRMADA | Multilínea | Rechazo | Invalida y pide consultar. |
| `PW-R-09` | PROGRAMADA | Multilínea | Denegación | Invalida, conserva sesión y pide consultar. |

### Cálculo independiente

Se enumeraron los productos cartesianos de niveles por pareja y se compararon con los conjuntos distintos obtenidos al proyectar las filas seleccionadas. En PW-C se obtuvieron 6 pares fecha–resultado, 4 fecha–estado inicial y 6 resultado–estado inicial. En PW-R, 6 estado–incidencia, 6 estado–resultado y 9 incidencia–resultado.

| Matriz | Exhaustivas factibles | Filas seleccionadas | Pares factibles | Pares cubiertos | Cobertura de diseño |
|---|---:|---:|---:|---:|---:|
| PW-C | 2 × 3 × 2 = 12 | 6 | 16 | 16 | 100 % |
| PW-R | 2 × 3 × 3 = 18 | 9 | 21 | 21 | 100 % |

Seis y nueve filas son mínimos para sus respectivas parejas de mayor tamaño. Las matrices cubren solo los factores descritos. Las variantes de entrada inválida, sesión, otros fallos y concurrencia se cubren con casos dirigidos.

## 8. Casos dirigidos

### Acceso, autenticación, composición y navegación

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-A-01` | Login MEDICO con factoría configurada. Consultar el enlace para la instancia vigente y otra de igual rol. Abrir CU10. | La factoría recibe una vez la referencia exacta fuera del EDT. Solo la instancia vigente recupera el contrato y puede abrir CU10. |
| `CP-A-02` | Login médico con sobrecargas anteriores, incluida la composición con CU07. | CU10 ausente. El área médica y las opciones configuradas previamente siguen disponibles. |
| `CP-A-03` | Login PACIENTE, ADMINISTRATIVO y ADMINISTRADOR con factoría CU10 configurada. | Cero invocaciones a la factoría CU10. Destino habitual de cada rol y opción CU10 ausente. |
| `CP-A-04` | Activar controlador con sesión ausente, sesión médica sin contrato o acceso sustituido antes de actuar. | Datos clínicos ausentes, registro inhabilitado y cero llamadas desde el acceso inválido. |
| `CP-A-05` | Factoría devuelve `null` o lanza `IllegalArgumentException` u otra excepción de ejecución tras emitirse la referencia. | Revocar una vez esa referencia fuera del EDT. No se instala acceso. Mostrar error técnico genérico, sin atribuirlo a credenciales o campos incompletos. |
| `CP-A-06` | Bloquear enlace tras emitir referencia, invalidar el login mediante cierre y liberar el enlace. | La referencia obsoleta se revoca una vez. No aparece el área médica ni se restaura un acceso cerrado. |
| `CP-A-07` | Abrir CU10, cargar filas y preparar un borrador. Pulsar Volver y entrar de nuevo sin cerrar sesión. | Área médica y referencia conservadas. Al volver a CU10 se muestra el panel inicial, sin filas, selección ni borrador. |
| `CP-A-08` | Cerrar sesión desde CU10 con listado visible y sin operación pendiente. | Volver al login y revocar una vez. Panel limpio y opción médica fuera de la navegación vigente. |
| `CP-A-09` | Ensamblar CU07 y CU10 juntos; abrir y cerrar ambas tarjetas en la misma sesión. | Ambos enlaces reciben la misma referencia una vez. Sus entradas, activaciones y salidas son independientes. Los mensajes de acceso de CU07 conservan su comportamiento. |

### Fecha, consulta, modelo y vista

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-C-01` | Activar con reloj fijo en cada lado del cambio de día de Madrid. | Fecha inicial esperada y cero consultas hasta pulsar Consultar. |
| `CP-C-02` | Introducir cada valor inválido de la sección 5 y pulsar Consultar. | Validación local, cero llamadas y sin datos habilitados para registro. |
| `CP-C-03` | Consultar correctamente, seleccionar fila, escribir incidencias y editar la fecha. | Se invalidan fecha consultada, lista y selección y se limpia el borrador inmediatamente. La edición no dispara una consulta. |
| `CP-C-04` | El doble devuelve lista nula, fila nula o nulo o blanco en ID de cita o de hueco. Añadir variante con fecha programada o estado nulos. | **Q−** en cada variante. Ninguna fila parcial llega a la tabla. |
| `CP-C-05` | Devolver por separado una fila de otro día, DNI nulo o blanco y código nulo o blanco. Incluir una fila correcta en cada respuesta. | **Q−** para toda la respuesta, sin selección residual. |
| `CP-C-06` | Consulta vigente lanza `SecurityException`. | **S−**, sin mostrar texto de excepción, referencia ni datos clínicos. |
| `CP-C-07` | Consultar con respuesta mutable del doble. Tras el resultado, modificar la lista original. Revisar también el estado inicial y una transición a lista vacía. | Estado inicial deshabilitado. Se conserva una copia del resultado y el modelo no permite mutarla desde su lectura. Vacía implica registro deshabilitado. |
| `CP-S-01` | Seleccionar primera y última fila. Intentar editar celdas y seleccionar simultáneamente varias filas. | Columnas previstas, una sola fila seleccionada, celdas no editables y DTO exacto conservado. |
| `CP-S-02` | Quitar selección o probar límites del índice en el modelo. Pulsar Registrar sin fila. | Sin selección válida no se abre el diálogo ni se llama al contrato. |
| `CP-S-03` | Introducir borrador en C1, cambiar a C2 y volver a C1. | Las dos transiciones limpian incidencias, que nunca aparecen asociadas a otra fila. |
| `CP-S-04` | Registrar en preparaciones separadas con un espacio, un carácter, texto con blancos exteriores y texto con salto interior. | Se transmite exactamente el texto capturado. Las variantes de vacío y los formatos de la matriz se comprueban también en `PW-R-*`. |
| `CP-S-05` | Instalar un ordenamiento de filas en la tabla de prueba y elegir una fila cuyo índice visual difiera del índice de modelo. | Se selecciona y envía el DTO de la fila visible, incluidos hueco y fecha exactos. |
| `CP-S-06` | Renderizar valores de cita que parecen HTML y mostrar confirmación de una cita con saltos de línea en el ID. Usar cadenas inertes. | Los valores se muestran literalmente. En la tabla se comprueba que el renderer no genera vista HTML; el diálogo usa texto plano, sin interpretación de etiquetas. |

### Confirmación, registro y refresco

| ID | Preparación y acción | Resultado esperado |
|---|---|---|
| `CP-R-01` | Abrir confirmación con borrador y cancelar con contexto vigente; repetir cerrando el diálogo. | Cero registros, fila y borrador idénticos y botón disponible. |
| `CP-R-02` | Provocar fallo al abrir el diálogo, por ejemplo, en entorno headless. | Cero registros. Mensaje genérico, confirmación pendiente liberada y fila y borrador conservados. |
| `CP-R-03` | Aceptar con la fecha programada de C1 que incluye segundos y fracción. Comparar el pedido recibido con el DTO original. | **R+**. Coinciden ID de cita, ID de hueco y `LocalDateTime`, incluso con precisión que la tabla no muestra. |
| `CP-R-04` | Registrar con `IllegalArgumentException`, `IllegalStateException` y `SecurityException` en variantes independientes. Usar mensajes técnicos sentinela que no correspondan a su categoría. | **R−**. Mensaje determinado por tipo, sin filtrar el sentinela. La denegación del registro no cierra sesión. |
| `CP-R-05` | Lanzar un fallo técnico del contrato; devolver DTO nulo, ID nulo, vacío o blanco o fecha de registro nula. | **R−** incierto y ningún refresco ni reenvío automático. |
| `CP-R-06` | Impedir que el worker se lance antes de ejecutar el contrato, si se dispone del mecanismo descrito en la sección 3. | Cero invocaciones al contrato de registro. Aviso genérico de fallo de inicio, pendiente liberado y nueva consulta requerida. |
| `CP-R-07` | Tras rechazo o incertidumbre, intentar registrar de nuevo antes de consultar, tras consulta fallida o vacía, y tras consulta correcta sin seleccionar. Luego seleccionar una fila nueva y aceptar. | Cero envíos extra hasta que concurren consulta correcta, fila nueva y confirmación. La nueva llamada usa el nuevo DTO y el texto de su fila. |
| `CP-R-08` | Tras resultado incierto, consultar correctamente una lista en que ya no figura la cita. | No se muestra confirmación ni se deduce que la prueba se realizó. |
| `CP-F-01` | Registrar con éxito y devolver en el refresco una lista distinta, luego una lista vacía en preparación separada. | **R+**, seguido de **Q+** o **Q0**; en ambos se mantiene ID y fecha de registro y se solicita nueva selección para otro envío. |
| `CP-F-02` | Registrar con éxito y fallar técnicamente al refrescar. | Los datos de confirmación permanecen visibles junto al aviso de actualización. Lista y selección se retiran. |
| `CP-F-03` | Registrar con éxito y denegar el refresco con `SecurityException`. | Limpiar filas, fecha, borrador e ID. Una reautenticación con indicador de operación completada muestra aviso genérico en el login y revoca el acceso vigente. |
| `CP-F-04` | Después del fallo técnico de refresco, pulsar Consultar de nuevo para el mismo día y devolver filas. | Se actualiza el listado, se conserva la confirmación y no se vuelve a registrar. |

## 9. Concurrencia y transiciones

### Protocolo determinista

El doble anuncia la entrada de cada llamada con un `CountDownLatch` y retiene la respuesta mediante otro. El hilo de prueba espera la entrada, ejecuta la acción relevante en el EDT y luego libera la respuesta. Para comprobar que también se procesó la finalización, usar señales de eventos de componentes o del callback de acceso con espera acotada; cuando haga falta observar un descarte silencioso, identificar el worker capturado en el montaje y esperar su evento `DONE` antes de inspeccionar la vista en el EDT. Cerrar diálogos y liberar todos los latches en `finally`. Fijar, por ejemplo, 5 s por espera en la automatización y un límite global por caso. No bloquear el EDT con latches ni usar `Thread.sleep` para ordenar eventos.

En montajes sin observación directa del worker, los casos de descarte se acreditarán mediante el mecanismo de prueba aprobado o un evento observable, en lugar de considerar suficiente vaciar la cola inmediatamente después de liberar la respuesta.

| ID | Orden controlado | Oráculo |
|---|---|---|
| `CP-X-01` | Confirmar un registro y retener su respuesta. Disparar una segunda acción de registro antes de liberarla. | Una llamada, una confirmación activa y ningún refresco hasta confirmar el primer registro. |
| `CP-X-02` | Durante el modal, provocar reentrada y probar por separado cambio de sesión, de activación, de confirmación, de fecha y de DTO. Para cambio de confirmación, invalidar la primera y abrir otra antes de entregar el resultado anterior. | Una pulsación reentrante no abre un segundo diálogo mientras el primero sigue vigente. La confirmación anterior no envía ni altera un diálogo nuevo. Si el entorno cierra el modal por invalidación, comprobar igualmente el descarte de su retorno. |
| `CP-X-03` | Retener el registro, volver al área médica y reentrar con la misma instancia de sesión. Liberar el registro. | Panel limpio y bloqueado mientras dura el registro. Al terminar libera su propio pendiente, descarta el resultado anterior y habilita Consultar. |
| `CP-X-04` | Cerrar con consulta en curso. Liberar después una respuesta con filas o una denegación, en variantes separadas. | Login y panel sin datos. Revocación única, sin mensaje ni callback tardío. |
| `CP-X-05` | Cerrar con registro en curso. Abrir una sesión nueva del mismo rol y, en una variante, iniciar otro registro de esta. Liberar la respuesta anterior, exitosa o denegada. | La respuesta anterior queda descartada, sin refrescar ni cerrar la sesión nueva y sin liberar su registro pendiente. El registro nuevo puede terminar normalmente. |
| `CP-X-06` | Retener consulta A. Invalidar la activación o la fecha, iniciar B y resolver B antes de A. Variar la respuesta antigua entre filas y denegación. | B conserva filas y controles. A no restaura el listado antiguo ni activa reautenticación. |
| `CP-X-07` | Confirmar el registro y retener el refresco. Salir o cerrar sesión y reentrar con otro contexto. Liberar filas o denegación antiguas. | No reaparecen filas, confirmación ni mensajes del contexto anterior y no se toca la sesión nueva. |
| `CP-X-08` | Tras rechazo o resultado incierto, realizar la consulta y una selección nueva y enviar otro registro manual. | El pendiente anterior se liberó. La llamada nueva corresponde únicamente al nuevo intento y se mantiene bloqueada hasta que termine. |
| `CP-X-09` | Capturar hilo de login y factoría, consulta, registro, refresco y revocación en sus puntos de llamada. Observar eventos de tabla, mensajes y controles en los correspondientes callbacks Swing. | Contratos y factoría fuera del EDT. Actualizaciones Swing en el EDT, incluso ante error. |

Transiciones que deben quedar observadas: `INACTIVA → INICIAL → CONSULTANDO → DISPONIBLE/SIN_CITAS/ERROR_CONSULTA`; `DISPONIBLE → CONFIRMANDO → DISPONIBLE` al cancelar; `CONFIRMANDO → REGISTRANDO → REFRESCANDO` tras éxito; `REGISTRANDO → RECHAZADA/INCIERTA/ERROR_CONSULTA` tras rechazo, incertidumbre o fallo local; `ESPERANDO_REGISTRO → INICIAL` tras completar el envío de una activación anterior de la misma sesión. La denegación de consulta o de refresco, el cierre y la salida llevan a estado inactivo con datos clínicos limpios.

## 10. Integración cliente-servidor

Ensamblar desde las pruebas del servidor con `ComposicionCitasAdministrativas`, sesiones reales y `ConRealizacionPruebas::realizacionPruebas`. Usar el flujo compartido y preparar citas mediante CU13. Para comprobar campo a campo la solicitud y el enlace del hueco, puede emplearse además un montaje con referencias a los repositorios concretos reales y el adaptador de CU10, sin exponer almacenes por la API pública.

| ID | Recorrido | Evidencia esperada |
|---|---|---|
| `CP-INT-01` | Abrir sesión real M1, entrar desde el área médica y consultar el día con citas de M1 y M2. Volver al área médica y cerrar. | Solo aparecen las de M1, con DNI y código exactos, y se verifica revocación real. Un segundo login como M2 muestra sus propias citas. |
| `CP-INT-02` | Registrar C1 sin incidencias y C2 con texto multilínea, leyendo tras cada resultado las mismas instancias de almacenes. | Confirmación y desaparición de cada cita del listado seleccionable. Cita y solicitud `REALIZADA`; hueco `OCUPADO` y asociado. La realización conserva referencias, texto normalizado o ausencia y el ID y la fecha presentados. |
| `CP-INT-03` | Consultar C1, reprogramarla mediante CU13 a otro hueco del mismo médico antes del envío y confirmar la selección anterior. | Rechazo genérico, sesión conservada y listado invalidado. La consulta nueva devuelve la asignación vigente; no hay realización del intento anterior. |
| `CP-INT-04` | Consultar con una sesión real y revocarla fuera del cliente. Volver a consultar y, en preparación separada, denegar el refresco tras un registro confirmado mediante revocación controlada entre ambas llamadas. | Reautenticación común y eliminación de datos clínicos. La variante de refresco muestra aviso de operación completada, con el registro confirmado conservado en servidor. |
| `CP-REG-01` | Ejecutar las suites existentes de autenticación, navegación y composición de CU00, CU01, CU07 y CU13 y el reactor completo. | Mantener la regresión existente y registrar resultados de los casos nuevos por módulo. |

## 11. Recorridos gráficos manuales

Preparar cada recorrido con el lanzador descrito en la sección 15.5, que usa reloj clínico controlado, citas reales generadas sobre repositorios compartidos y cuentas, DNI y tipos sintéticos. El login M1 puede consultar las citas C1 y C2 programadas para una hora alcanzada. La cita de M2 queda fuera de su consulta. Reiniciar los datos antes de cada recorrido que realice escrituras. Las capturas previstas excluyen contraseñas y referencias de sesión.

| ID | Precondición y pasos | Resultado esperado y captura | Estado |
|---|---|---|---|
| `MAN-01` | Abrir ventana, entrar como M1, verificar opciones médicas, abrir CU10 y pulsar Consultar. Recorrer con teclado y ajustar el tamaño de ventana. | Fecha inicial de Madrid, opción visible y seis columnas legibles con solo citas propias. Capturas `CU10-cliente-01-area-medica.png` y `CU10-cliente-02-listado.png`. | Superado (confirmación humana) |
| `MAN-02` | Seleccionar C1, escribir dos líneas sintéticas, pulsar Registrar y cancelar. Volver a confirmar. | Tras cancelar persisten la fila y el borrador. Tras aceptar se ve confirmación con ID y fecha, y el refresco retira C1. Capturas `CU10-cliente-03-confirmacion.png` y `CU10-cliente-04-registro-con-incidencias.png`. | Superado (confirmación humana) |
| `MAN-03` | Seleccionar C2 en una preparación con C2 elegible, dejar incidencias vacías y confirmar. | Registro confirmado y nuevo listado correcto, incluso si queda vacío. Captura `CU10-cliente-05-registro-sin-incidencias.png`. | Superado (confirmación humana) |
| `MAN-04` | Consultar una fecha inválida. Corregirla, seleccionar una cita y reprogramarla desde CU13 en el mismo montaje antes de confirmar la selección anterior. | Validación local en el primer intento. En el segundo, rechazo genérico y lista invalidada. La consulta de recuperación muestra el nuevo hueco y horario. Capturas `CU10-cliente-06-validacion.png` y `CU10-cliente-07-rechazo.png`. | Superado (confirmación humana) |
| `MAN-05` | Con listado y borrador visibles, pulsar Volver, reentrar y cerrar sesión. Entrar después con otro rol. | Área médica al volver, panel limpio al reentrar y login al cerrar. CU10 no aparece para el otro rol. Capturas `CU10-cliente-08-volver.png` y `CU10-cliente-09-cierre.png`. | Superado (confirmación humana) |

## 12. Trazabilidad RF10 – requisito específico – caso – JUnit

| Trazabilidad | Casos | Clase y métodos JUnit previstos |
|---|---|---|
| RF10 · `RF10-CLI-01` · autenticación | `CP-A-01`, `CP-A-03`, `CP-A-05`, `CP-A-06` | `AutenticacionRealizacionPruebasTest` · `vinculaSoloMedicoVigente`, `revocaReferenciaSiFallaElEnlace`, `revocaLoginObsoleto` |
| RF10 · `RF10-CLI-01` · acceso y composición | `CP-A-02`, `CP-A-07` a `CP-A-09` | `NavegadorRealizacionPruebasTest` · `controlaEntradaYSalidaMedica`; `AplicacionClienteRealizacionPruebasTest` · `conservaComposicionesYCoexisteConCu07` |
| RF10 · `RF10-CLI-01/02` · contexto y consulta | `CP-A-04`, `CP-C-01` a `CP-C-06`, `PW-C-*` | `ControladorRealizacionPruebasTest` · `exigeAccesoVigente`, `validaFecha`, `consultaMatriz`, `rechazaRespuestaInvalida` |
| RF10 · `RF10-CLI-02/03` · estado y selección | `CP-C-07`, `CP-S-01`, `CP-S-02`, `CP-S-05`, `CP-S-06` | `EstadoRealizacionPruebasTest` · `conservaInstantaneaYSeleccion`; `VistaRealizacionPruebasTest` · `presentaTablaSeleccionable`, `traduceIndiceVisible`, `presentaTextoPlano` |
| RF10 · `RF10-CLI-03/04` · envío | `CP-S-03`, `CP-S-04`, `CP-R-01` a `CP-R-03`, `PW-R-*` | `ControladorRealizacionPruebasTest` · `limpiaIncidenciasAlCambiarFila`, `conservaBorradorSiCancela`, `registraSeleccionExacta`, `registraMatriz` |
| RF10 · `RF10-CLI-05` · recuperación | `CP-R-04` a `CP-R-08`, `CP-F-01` a `CP-F-04` | `ControladorRealizacionPruebasTest` · `clasificaRechazos`, `trataRegistroIncierto`, `recuperaTrasFalloDeLanzamiento`, `conservaConfirmacionDuranteRefresco` |
| RF10 · `RF10-CLI-06` · ciclo de sesión | `CP-X-01` a `CP-X-09` | `ConcurrenciaRealizacionPruebasClienteTest` · `bloqueaDobleRegistro`, `revalidaConfirmacion`, `descartaRespuestasObsoletas`, `respetaEdt` |
| RF10 · `RF10-CLI-07` · integración y regresión | `CP-INT-01` a `CP-INT-04`, `CP-REG-01` | `RealizacionPruebasClienteCu10IntegracionTest` · `consultaCitasPropias`, `registraYRefresca`, `rechazaSeleccionObsoleta`, `aplicaReautenticacion`. `CP-REG-01` corresponde al reactor. |
| RF10 · `RF10-CLI-01` a `RF10-CLI-07` · aceptación gráfica | `MAN-01` a `MAN-05` | Verificación humana y capturas previstas; sin método JUnit. |

## 13. Clases de prueba previstas

- **Cliente, modelo y vista:** `EstadoRealizacionPruebasTest` y `VistaRealizacionPruebasTest`.
- **Cliente, controlador y asincronía:** `ControladorRealizacionPruebasTest` y `ConcurrenciaRealizacionPruebasClienteTest`.
- **Cliente, integración de aplicación:** `AutenticacionRealizacionPruebasTest`, `NavegadorRealizacionPruebasTest` y `AplicacionClienteRealizacionPruebasTest`.
- **Servidor, integración conjunta:** `RealizacionPruebasClienteCu10IntegracionTest`, en las fuentes de prueba y con almacenes reales.
- **Matriz:** verificar las proyecciones en un método independiente de `ControladorRealizacionPruebasTest` que consuma las mismas filas parametrizadas. La regresión usa las suites anteriores.

## 14. Criterios de calidad y aceptación

| Criterio | Umbral para la futura ejecución |
|---|---|
| Líneas | Mínimo 75 %, objetivo superior al 80 %. |
| Ramas | Mínimo 65 %. |
| Duplicación | Inferior al 3 %, con alcance y herramienta de medición indicados. |
| Surefire | Cero fallos, errores y omisiones injustificadas. |
| Diseño y trazabilidad | Cada nivel Each-Use ejecutado, 16/16 y 21/21 pares comprobados sobre las filas parametrizadas, resultados y variantes vinculados a su identificador. |
| Concurrencia e integración | Esperas acotadas, cero reenvíos y ningún efecto de un resultado anterior sobre la sesión vigente. Evidencia observable del estado compartido en los recorridos reales. |
| Manual | Registrar cada ejecución humana, resultado y capturas de `MAN-01` a `MAN-05`. |

**Referencia previa a las pruebas específicas de cliente.** `clean verify` de la auditoría de la implementación superó 2.007 pruebas existentes, 705 de cliente y 1.302 de servidor. JaCoCo global registró en cliente 3.458/4.033 líneas y 1.053/1.438 ramas, y en servidor 1.524/1.585 líneas y 684/766 ramas. Estas cifras son una línea base de regresión. Las proyecciones Pairwise describen la cobertura matemática del diseño, y la ejecución de código se medirá aparte.

**Limitaciones.** La integración cliente-servidor se ejecuta en una misma JVM y usa persistencia en memoria. Los proveedores reales de identidad profesional y catálogo siguen pendientes de conexión en la composición conjunta. El contrato carece de plazo máximo de espera, por lo que un proveedor que retenga la respuesta mantiene pendiente la operación. Las causas de rechazo se agrupan por tipo de excepción y una consulta posterior no acredita por sí sola el resultado de un registro incierto. Las limitaciones de headless y la evidencia manual se recogen en las secciones 15.2 y 15.5.

## 15. Resultados de ejecución

### 15.1. Maven, Surefire e historial

La verificación del versionado, registrado posteriormente en `9ba20d9`, terminó el 06/12/2026 a las 09:06:29, Europe/Madrid. Se ejecutó `mvn -Djava.awt.headless=true clean verify` desde la raíz con Java 21.0.13.1. Maven devolvió **BUILD SUCCESS** en **1 min 25 s**. Los cuatro proyectos del reactor finalizaron correctamente.

| Módulo | Ejecuciones | Nuevas para CU10 cliente | Fallos | Errores | Omisiones |
|---|---:|---:|---:|---:|---:|
| Padre y contratos | 0 | 0 | 0 | 0 | 0 |
| Cliente | 823 | 118 | 0 | 0 | 0 |
| Servidor | 1.307 | 5 | 0 | 0 | 0 |
| **Total** | **2.130** | **123** | **0** | **0** | **0** |

| Clase | Ejecuciones | Casos |
|---|---:|---|
| `AplicacionClienteRealizacionPruebasTest` | 5 | CP-A-02, CP-A-07 a CP-A-09 |
| `AutenticacionRealizacionPruebasTest` | 8 | CP-A-01, CP-A-03, CP-A-05 y CP-A-06 |
| `ConcurrenciaRealizacionPruebasClienteTest` | 24 | CP-X-01 a CP-X-07 y CP-X-09 |
| `ControladorRealizacionPruebasTest` | 75 | CP-A-04, CP-C-01 a CP-C-07, CP-S-02 a CP-S-05, CP-R-01 a CP-R-08, CP-F-01 a CP-F-04, CP-X-08 y ambas matrices |
| `EstadoRealizacionPruebasTest` | 2 | CP-C-07, CP-S-01 y CP-S-02 |
| `NavegadorRealizacionPruebasTest` | 1 | CP-A-07 y CP-A-08 |
| `VistaRealizacionPruebasTest` | 3 | CP-S-01, CP-S-05 y CP-S-06 |
| `RealizacionPruebasClienteCu10IntegracionTest` | 5 | CP-INT-01 a CP-INT-04 |

`EntornoRealizacion.java` es un auxiliar. CP-REG-01 corresponde a la ejecución del reactor.

| Hito | Commit |
|---|---|
| Diseño MVC | `7b6bd8a20af3776d9c3d7701b9e6ed2903f066de` |
| Implementación auditada | `f84130bd2d3015339e6921b21987f351b8913da7` |
| Diseño de pruebas | `8158544be684165ba7dea0627b65bb413096006e` |
| Pruebas y testabilidad | `b85b3bb83498e1a1cae752721ddd20f7eb3d456a` |
| Demostración gráfica | `d4527e9114b85d7952ad4ee45890b113807a33de` |
| Versionado a cliente `1.11.0-SNAPSHOT` | `9ba20d94a40cae663643c4003b1e8de0719aec37` |

### 15.2. Cobertura estructural JaCoCo

| Alcance | Líneas | Ramas |
|---|---:|---:|
| `VistaRealizacionPruebas` | 120/131 · 91,60 % | 22/26 · 84,62 % |
| `EstadoRealizacionPruebas` | 52/52 · 100 % | 16/16 · 100 % |
| `ControladorRealizacionPruebas` | 190/197 · 96,45 % | 111/132 · 84,09 % |
| **CU10 cliente** | **362/380 · 95,26 %** | **149/174 · 85,63 %** |
| Cliente global | 3.843/4.039 · 95,15 % | 1.212/1.440 · 84,17 % |
| Servidor global | 1.524/1.585 · 96,15 % | 684/766 · 89,30 % |

La medición específica incluye las clases internas de cada fuente y se agrega sumando contadores. El reactor generó y cargó `cliente/target/jacoco.exec` (57.200 bytes) y `servidor/target/jacoco.exec` (62.310 bytes). Se cumplen el mínimo del 75 % y el objetivo superior al 80 % en líneas, y el mínimo del 65 % en ramas.

En la vista, el tramo del diálogo posterior a su apertura y parte de su cierre (líneas 159–176) requieren entorno gráfico. CP-R-01 automatiza el retorno de cancelación mediante inyección, CP-R-02 verifica el fallo nativo de apertura y CP-S-06 comprueba la presentación literal en la tabla. En el controlador quedaron sin ejecutar la rama que muestra el aviso de espera al consultar con un registro pendiente (líneas 120–121), las salidas por interrupción o cancelación del worker (310–314), la excepción por invocar el ciclo de vida fuera del EDT (325–326) y algunas alternativas defensivas de vigencia. Las pruebas ejercitan el ciclo de vida desde el EDT y coordinan el final de los workers sin interrumpirlos.

### 15.3. Cobertura combinatoria, concurrencia e integración

Each-Use ejercitó los niveles de los 12 factores de la sección 6. Pasaron las 6 filas de PW-C y las 9 de PW-R. La comprobación de JUnit proyectó los pares de las filas que superaron sus aserciones y confirmó **16/16** y **21/21** pares factibles, respectivamente (**37/37** en total). Esta es cobertura combinatoria. JaCoCo mide la ejecución de líneas y ramas.

Pasaron los nueve escenarios de concurrencia CP-X-01 a CP-X-09, incluido CP-X-08 en la suite del controlador. Se coordinaron los callbacks y los resultados tardíos con esperas acotadas y se verificó la ejecución de las llamadas fuera del EDT y de las actualizaciones Swing en el EDT. CP-X-04 acredita el descarte de respuestas tardías con filas o denegación. La revocación y el retorno al login se comprobaron en pruebas separadas.

Pasaron los cuatro recorridos de integración en cinco ejecuciones. Emplearon servicios, repositorios y sesiones reales, con SSO, identidad profesional y catálogo sintéticos y relojes controlados. CP-INT-01 ejercitó `AplicacionCliente` y la composición `ConRealizacionPruebas`. Los demás recorridos ensamblaron los servicios reales para observar los almacenes compartidos y controlar la revocación entre llamadas.

### 15.4. Duplicación PMD CPD

Se ejecutó `mvn -o org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd -DminimumTokens=100 -DincludeTests=false` con PMD 7.7.0 y **BUILD SUCCESS**. Se contaron las líneas físicas únicas de los intervalos publicados en cada `target/cpd.xml` y se dividieron por las líneas no vacías del Java de producción del módulo. Se excluyeron pruebas, archivos generados, `target`, fragmentos de menos de 100 tokens y coincidencias entre módulos. El global se calculó sumando numeradores y denominadores.

| Módulo | Duplicadas/analizadas | Bloques | Duplicación |
|---|---:|---:|---:|
| Contratos | 0/445 | 0 | 0,00 % |
| Cliente | 38/6.494 | 1 | 0,59 % |
| Servidor | 0/3.682 | 0 | 0,00 % |
| **Global ponderado** | **38/10.621** | **1** | **0,36 %** |

El único bloque tiene 112 tokens y dos ocurrencias de 19 líneas, en `VistaGestionIntegraciones.java` (110–128) y `VistaGestionPacientes.java` (114–132). Se cumple el objetivo inferior al 3 %.

### 15.5. Demostración gráfica

La responsable confirmó como **superados MAN-01 a MAN-05** tras ejecutar personalmente el lanzador. La confirmación disponible carece de fechas concretas de ejecución y de archivos o rutas de capturas. Los nombres de la sección 11 son los previstos para las evidencias.

Con `JAVA_HOME` apuntando a Java 21, ejecutar desde la raíz en PowerShell:

```powershell
mvn -pl servidor -am clean test-compile
if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación del lanzador CU10.' }
$cp = 'servidor\target\test-classes;servidor\target\classes;cliente\target\classes;contratos\target\classes'
& "$env:JAVA_HOME\bin\java.exe" '-Djava.awt.headless=false' -cp $cp es.uclm.esi.iso2.integracion.cu10.DemoRealizacionPruebasCu10
```

La clave ficticia es `clave-ficticia`. M1 usa el DNI `87654321B` y el ID profesional `MED-101`. M2 usa `22222222J` y `MED-202`. El administrativo usa `11111111H`. La fecha a consultar es **2028-02-29** y el reloj clínico de servidor marca **12:00, Europe/Madrid**. El campo inicial usa la fecha actual de Madrid, por lo que se debe introducir la fecha de demostración.

| Cita | Médico | DNI sintético del paciente | Hora | Estado inicial |
|---|---|---|---|---|
| C1 | M1 | `12345678Z` | 09:00 | PROGRAMADA |
| C2 | M1 | `33333333P` | 10:00 | CONFIRMADA |
| C3 | M2 | `44444444A` | 09:30 | PROGRAMADA |

La consola muestra los identificadores generados. C1 usa el código literal `<html><b>RX-DEMO</b></html>` y las demás citas usan `RX-DEMO`. Para recuperar los datos iniciales, cerrar la ventana y volver a ejecutar el comando Java.

- **MAN-01.** Entrar como M1, abrir CU10 y consultar el día de demostración. Verificar las seis columnas, la navegación por teclado y la legibilidad al ajustar la ventana. Deben aparecer C1 y C2, con las etiquetas del código de C1 visibles literalmente.
- **MAN-02.** Seleccionar C1, escribir dos líneas y cancelar la confirmación. Repetir cerrando con la X. La selección y el borrador se conservan. Aceptar después y comprobar el ID y la fecha de registro, y que C1 desaparece al refrescar.
- **MAN-03.** Seleccionar C2 y aceptar con incidencias vacías. La confirmación permanece visible y C2 desaparece. El listado puede quedar vacío si C1 ya se registró.
- **MAN-04.** Reiniciar, consultar `2028-02-30` y observar el rechazo local. Corregir a `2028-02-29` y seleccionar C1. Pulsar Intro en la consola y esperar que CU13 confirme su traslado a las 11:00. Confirmar en Swing la selección anterior. Se espera un rechazo genérico, lista invalidada y sesión conservada. Una nueva consulta muestra C1 a las 11:00.
- **MAN-05.** Consultar como M1 y preparar un borrador. Volver al área médica, reentrar y comprobar que el panel está limpio. Cerrar sesión y entrar como administrativo. La opción de CU10 queda fuera de su navegación.

### 15.6. Auditoría y testabilidad

| Defecto de producción corregido | Comportamiento verificado |
|---|---|
| Fallo al abrir el diálogo de confirmación | Se libera la confirmación pendiente, se conservan selección y borrador y se muestra aviso genérico sin enviar el registro (CP-R-02). |
| Respuestas de consulta incoherentes | El controlador rechaza listas o filas inválidas y evita que aparezcan resultados parciales (CP-C-04 y CP-C-05). |
| Interpretación HTML en Swing | Las celdas y el texto de confirmación se presentan como texto plano (CP-S-06 y recorrido gráfico). |
| Clasificación incorrecta de fallos locales de lanzamiento | Se informa del fallo de inicio y se restablece el flujo para consultar de nuevo. El contrato de registro no llega a invocarse (CP-R-06). |
| Tratamiento incorrecto de excepciones al vincular el contrato | Un fallo de vinculación, incluida `IllegalArgumentException`, se trata como error técnico y revoca la referencia emitida (CP-A-05). |

Los puntos de inyección autorizados fueron `Predicate<CitaRealizacionDto>` en `VistaRealizacionPruebas` y `Consumer<SwingWorker<?, ?>>` en `ControladorRealizacionPruebas`. Los constructores originales conservan el diálogo Swing nativo y `SwingWorker::execute`, respectivamente. Las sobrecargas permiten controlar la confirmación, observar la finalización e inyectar el fallo local en pruebas.

Durante la preparación de las pruebas se corrigió una espera que buscaba el botón de login por una etiqueta que cambia durante la operación. La espera pasó a observar el componente y su estado habilitado. Ese ajuste pertenece al código de prueba.

### 15.7. Pendientes de cierre

Siguen pendientes la revisión independiente, la actualización de Visual Paradigm, la publicación de evidencias en la Wiki y la integración del cliente. El montaje gráfico y las pruebas conjuntas usan proveedores sintéticos y almacenes en memoria. La confirmación humana de los cinco recorridos acredita el funcionamiento del montaje de demostración.
