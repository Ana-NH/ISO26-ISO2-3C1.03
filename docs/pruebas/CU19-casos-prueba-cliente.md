# CU19 · Catálogo de pruebas del cliente

RF19 · Issue #159 · Construcción, iteración 6 · Release objetivo v0.6.0 · `feature/CU19-cliente`.

El catálogo aprobado quedó registrado en `d8ff8ff`. Su referencia de diseño fue `0bc6a85`, sobre el diseño del cliente `e2eb306`. La regresión de referencia registró 4.556 pruebas superadas, distribuidas en 1.633 de cliente, 2.923 de servidor y 0 de contratos. Los apartados 9 y 10 registran las ejecuciones de cierre.

## 1. Referencias y alcance

[Diseño cliente](../diagramas/CU19-diseno-cliente.md) · [PlantUML](../diagramas/CU19-diseno-cliente.puml) · [Diseño servidor](../diagramas/CU19-diseno-servidor.md) · [Pruebas servidor](CU19-casos-prueba.md) · [CU00](CU00-casos-prueba-cliente.md) · [CU07](CU07-casos-prueba-cliente.md) · [CU09](CU09-casos-prueba-cliente.md) · [CU18](CU18-casos-prueba-cliente.md) · [Matrices CU18](CU18-matrices-cliente/Plan-JUnit-e-integracion.md) · [Decisiones](../../DECISIONS.md).

Se contrastaron las seis clases de producción afectadas, el DTO y los códigos compartidos y `ComposicionCitasAdministrativas.ConAuditoria`. La guía local `Guia_equipo_ISO2.md` coincide byte a byte con la copia titulada «servidor». Se aplican sus pautas generales y los precedentes de cliente del repositorio para EDT, headless y pruebas de composición. Una guía separada titulada «cliente» queda sin contrastar. D-005 reserva la aprobación humana, D-0012 y D-0013 orientan la prueba de componentes reales y D-0014 sigue pendiente de ratificación. La política clínica, la clasificación de hechos, la persistencia y sus fallos internos conservan la evidencia propia de servidor. Este catálogo trata su consumo desde Swing.

## 2. Datos y protocolo común

- **Esquema literal en orden:** Secuencia (`Long`), Fecha y hora (UTC) (`Instant`), Operación (`OperacionAuditoria`), Origen (`OrigenAuditoria`), ID del actor (`String`), Rol del actor (`Rol`), Tipo de objeto (`TipoObjetoAuditoria`), ID del objeto (`String`), ID relacionado (`String`), Resultado (`ResultadoAuditoria`), Certeza del efecto (`CertezaEfectoAuditoria`), Motivo (`MotivoAuditoria`).
- **A:** secuencia 40, instante `2026-03-20T09:00:00.123456789Z`, `CU09_CREAR_INFORME / USUARIO / ACT-CU19-7 / MEDICO / INFORME / INF-CU19-8 / REL-CU19-9 / SIN_CAMBIO / SIN_EFECTO / CAUSA_NO_DETERMINADA`. **B:** secuencia 3, instante `2026-03-20T08:59:00Z`, `CU07_EMITIR_SOLICITUD / SISTEMA / null / null / SOLICITUD / null / PLAN-CU19-2 / FALLO / INCIERTO / FALLO_TECNICO`. A y B son válidas para el constructor del DTO y ejercitan la proyección sin revalidar el modelo de servidor. Los DTO de integración proceden del servidor.
- **Expectativas de presentación:** usar literales independientes. Ejemplos «CU09 · Crear informe», «Origen desconocido», «Éxito», «Sin cambio», «Sin efecto», «Incierto», «No aplica», «Fallo técnico» y «Registro de auditoría». En VI-06 abarcar todas las constantes, exigir texto no vacío, legible y distinto entre constantes del mismo tipo y ayuda contractual exacta. La identidad de las 60 constantes se recorre en siete tipos: operación 22, origen 3, rol 4, objeto 13, resultado 4, certeza 4 y motivo 10. Los cuatro códigos de error se ejercitan por flujo, fuera del renderizado de enums. No generar el oráculo llamando al renderizador.
- **Swing:** crear, accionar y observar componentes en EDT mediante `invokeAndWait` desde el hilo de prueba. Registrar escuchas de modelo y propiedades para comprobar hilo y transiciones. Esperar latches o futuros fuera del EDT, con un máximo propuesto de cinco segundos por espera y quince por caso. Liberar puertas y cerrar ejecutores y montajes en `finally`. Sin esperas por tiempo fijo. No sincronizar la terminación de SwingWorker únicamente con `get()` del trabajo de fondo.
- **Observación de finalizaciones:** en pruebas específicas de carrera, recuperar el worker real desde `enCurso` con reflexión de solo lectura y suscribir su evento `DONE` en EDT, antes de liberar el contrato. Drenar el EDT antes de comprobar la vista. En cancelación, `DONE` y la salida física del contrato son dos observables distintos: usar otro latch del contrato para confirmar si siguió ejecutándose. Para aislar la guarda de identidad, sustituir el contexto controlado en EDT antes de liberar el contrato viejo, sin invocar innecesariamente otra transición que enmascare la guarda.
- **JUnit previsto:** MO, VI, CT, CP, AU y NA bajo `cliente/src/test/java`, junto al paquete del componente. IN bajo `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu19/`. Cada variante tendrá nombre visible con ID y nivel o código de fila. Las cifras de las tablas cuentan invocaciones, no aserciones. Las parejas de campos opcionales usan DTO válidos para su constructor, con actor y rol presentes solo para `USUARIO`.

## 3. Casos automatizados

En la columna CL/CA, `Cnn` abrevia `CA-Cnn`. Las listas de variantes se completan con las matrices y el protocolo de §4.

### MO · ModeloTablaAuditoria

Clase JUnit prevista: `ModeloTablaAuditoriaTest`.

| ID | CL/CA | Caso | Técnica | Preparación y entradas | Acción | Resultado y oráculo | Método | Inv. |
|---|---|---|---|---|---|---|---|---:|
| MO-01 | CL-03/C03 | vacío y esquema | Estructura | Modelo recién creado. | Leer filas, cabeceras y tipos. | 0 filas, 12 columnas y esquema literal de §2, columna por columna. | `esquemaInicial` | 1 |
| MO-02 | CL-03/C03 | mapa de accesores | Each-Use | Fila A completa y distinguible. | Insertar y leer los índices 0–11. | Cada posición es igual al valor literal de A y tiene su tipo esperado. | `correspondenciaDeColumnas` | 1 |
| MO-03 | CL-03/C03 | orden y copia | Equivalencia | Lista mutable [A, B] en secuencia descendente. | Reemplazar y después invertir y vaciar la lista original. | La tabla sigue mostrando A y B en el orden inicial. | `conservaOrdenYCopia` | 1 |
| MO-04 | CL-03/04/C03/04 | notificación | Transición | Registrar TableModelListener en EDT. | Reemplazar con A, sustituir por B y limpiar. | Datos coherentes en cada notificación, un evento de cambio general por acción y 0 filas al final. | `notificaReemplazoYLimpieza` | 1 |
| MO-05 | CL-03/C03 | solo lectura y nulos | Each-Use | Fila con actores y otros opcionales ausentes según B. | Leer nulos, comprobar edición de las 12 celdas y probar setValueAt. | Nulos originales, ninguna celda editable y estado intacto. | `conservaNulosYSoloLectura` | 1 |
| MO-06 | CL-03/C03 | límites | Valores límite | Modelo con A. | Leer primera/última columna válidas y probar las cuatro coordenadas inválidas. | A permanece intacta y cada acceso inválido lanza IndexOutOfBoundsException. | `limitesDeCelda` | 4 |

### VI · VistaAuditoria

Clase JUnit prevista: `VistaAuditoriaTest`.

| ID | CL/CA | Caso | Técnica | Preparación y entradas | Acción | Resultado y oráculo | Método | Inv. |
|---|---|---|---|---|---|---|---|---:|
| VI-01 | CL-02/03/C02/03 | estructura | Inspección | Panel real recién construido en EDT. | Localizar título, botón, estado y JTable dentro del JScrollPane. | Botón inicial deshabilitado, 12 columnas, desplazamiento en ambos ejes si el viewport es menor, reordenación y edición deshabilitadas. | `estructuraInicial` | 1 |
| VI-02 | CL-02/C02 | callback | Transición | Vista real y callback contador. | Habilitar con resultado vacío y usar doClick(); pasar a carga y pulsar de nuevo. | Una llamada por pulsación habilitada, ninguna en carga, hilo EDT. | `actualizarMedianteCallback` | 1 |
| VI-03 | CL-02/04/05/C02/04/05 | estados | Transiciones | Sembrar A antes de carga, error y limpieza. | Aplicar carga, vacío, éxito, error reintentable, error bloqueado y limpiar. | Carga, errores y limpieza dejan 0 filas; filas conservan datos; por estado verificar etiqueta y habilitación. | `estadosDePresentacion` | 6 |
| VI-04 | CL-03/C03 | UTC y ayuda | Valores límite | Instantes con fracción 0/3/6/9, ID de 128 caracteres. | Renderizar y consultar ayuda de la celda con ID largo. | Texto ISO literal con Z y precisión sin truncar; ayuda idéntica al ID completo y desplazamiento hasta última columna. | `instantesYTextoCompleto` | 4 |
| VI-05 | CL-03/C03 | opcionales y reutilización | Pairwise PRE | Fixtures válidas por origen y máscara PRE. | Preparar el mismo renderizador con enum e ID, después renderizar las celdas de cada fila PRE. | Valores presentes íntegros, guion y ayuda nula para ausentes; cambiar de tipo no conserva texto o tooltip anterior. | `opcionalesPorOrigen` | 6 |
| VI-06 | CL-03/C03 | etiquetas de enums | Each-Use | Cada valor de los siete tipos de enum mostrados. | Renderizar cada constante y agrupar etiquetas por tipo. | Etiqueta comprensible y unívoca por tipo, ayudas iguales a name(), códigos de operación con prefijo CU. | `etiquetasContractuales` | 60 |

### CT · ControladorAuditoria

Clase JUnit prevista: `ControladorAuditoriaTest`.

| ID | CL/CA | Caso | Técnica | Preparación y entradas | Acción | Resultado y oráculo | Método | Inv. |
|---|---|---|---|---|---|---|---|---:|
| CT-01 | CL-01/C01 | guardas locales negativas | Decisión | Ausencia de sesión, no administrador con proveedor que fallaría si se llamara, o administrador sin contrato. | Invocar disponible y activar. | No disponible, ninguna consulta; no se busca contrato con rol no administrador, vista limpia. | `activacionInvalida` | 3 |
| CT-02 | CL-02/03/C02/03/04 | carga y EDT | Concurrencia | Contrato controlado con latch y fila A visible de una consulta previa. | Actualizar, esperar entrada, intentar pulsación adicional, soltar respuesta B. | Contrato fuera del EDT, cambios de tabla/estado/botón en EDT, se vacía durante carga, una llamada, valores B exactos. | `unaConsultaPorCarga` | 1 |
| CT-03 | CL-02/05/C02/05 | sin reintento | Transición | Activo, primer resultado éxito, vacío, denegación, error técnico o inesperado. | Esperar terminación y drenar EDT; comprobar contador y acciones habilitadas. | Una sola llamada por estímulo, sin nuevo lanzamiento al completar; bloqueo solo para denegación. Complementar por inspección la ausencia de timer o planificador. | `sinReintentoAutomatico` | 5 |
| CT-04 | CL-04/05/C04/05 | denegación y reentrada | Transición | Administrador con sesión S y contrato devuelve denegación y después A. | Entrar, esperar denegación, intentar Actualizar, salir y reentrar con S. | Tabla vacía, un intento y botón bloqueado; S permanece; reentrada inicia exactamente una nueva llamada y presenta A. | `denegacionHastaReentrada` | 1 |
| CT-05 | CL-02/05/C02/05 | recuperación explícita | Transición | Contrato falla primero con uno de tres códigos técnicos o excepción inesperada; luego devuelve A. | Observar aviso y pulsar Actualizar. | Tabla vacía y botón habilitado tras fallo; segunda llamada única y éxito. | `reintentoSoloExplicito` | 4 |
| CT-06 | CL-02/03/04/05/C02/03/04/05 | consulta y vigencia | Pairwise ASI | Preparar disparador, respuesta y contexto según ASI y §4. | Retener A, cambiar el contexto de la fila y observar finalización; controlar B si procede. | Oráculo de §4 para filas, mensaje, botón, llamadas y pertenencia de worker. | `desenlaceSegunVigencia` | 35 |
| CT-07 | CL-04/C04 | cancelación versus operación | Concurrencia | Contrato antiguo ignora interrupción y mantiene latch de salida física. | Desactivar, iniciar B, comprobar que A sigue viva, liberar en los dos órdenes definidos. | El cancelado no altera controles de B durante carga ni tras éxito; la salida física se observa por separado. | `operacionAntiguaNoInterrumpible` | 2 |

### CP · AplicacionCliente y composición CU00

Clase JUnit prevista: `AplicacionClienteCu19Test`.

| ID | CL/CA | Caso | Técnica | Preparación y entradas | Acción | Resultado y oráculo | Método | Inv. |
|---|---|---|---|---|---|---|---|---:|
| CP-01 | CL-01/C01/06 | disponibilidad | Pairwise NAV | Montaje y sesión según NAV. | Autenticar si hay rol, comprobar botón, vinculación y disponible con el arnés de §5. | Solo con administrador y contrato se admite localmente. Por fila contar fábrica, autenticaciones y consultas. Una vinculación nula provoca compensación, no una sesión parcial. | `navegacionSegunMontaje` | 10 |
| CP-02 | CL-01/C01/06 | fábricas históricas | Regresión | Composiciones representativas SSO, citas autenticadas y conRolesPermisos. | Construir y recorrer su tarjeta histórica. | Funciones previstas siguen accesibles, botón auditoría ausente y ninguna vinculación adicional. | `fabricasHistoricas` | 3 |
| CP-03 | CL-01/C01 | coexistencia | Integración local | Configuración común con ambos proveedores testigo. | Iniciar sesión, abrir CU18, volver, abrir CU19. | Una apertura CU00, ambas vinculaciones sobre la misma referencia y una consulta CU19 al entrar. | `coexistenCu18YCu19` | 1 |

### AU · ControladorAutenticacion y Acceso

Clase JUnit prevista: `ControladorAutenticacionCu19Test`.

| ID | CL/CA | Caso | Técnica | Preparación y entradas | Acción | Resultado y oráculo | Método | Inv. |
|---|---|---|---|---|---|---|---|---:|
| AU-01 | CL-01/C01 | enlace e identidad | Equivalencia | GestionSesiones controlada emite cada uno de cuatro roles, contrato testigo. | Autenticar y consultar auditoriaDe con instancia actual y otra igual por valor. | Solo ADMINISTRADOR invoca la fábrica con la referencia emitida; devuelve el mismo contrato solo para la instancia publicada. | `vinculacionPorRolEIdentidad` | 4 |
| AU-02 | CL-01/04/C06 | compensación | Inyección de fallo | Proveedor de CU18 ya enlazado; CU19 lanza o devuelve nulo. | Iniciar sesión y observar cierre de referencia y navegación. | Revoca una vez la referencia emitida, ningún acceso de CU18/CU19 publicado, permanece en inicio y sin detalle interno. | `compensaVinculacionFallida` | 2 |
| AU-03 | CL-04/C04 | identidad tras cierre | Transición | Primera sesión con rol administrador. | Cerrar y autenticar con el mismo rol y otra referencia. | Acceso antiguo vacío incluso con igualdad por valor; revocación del primero y contrato distinto de la segunda sesión. | `identidadTrasCerrarYReabrir` | 1 |

### NA · NavegadorAplicacion

Clase JUnit prevista: `NavegadorAuditoriaTest`.

| ID | CL/CA | Caso | Técnica | Preparación y entradas | Acción | Resultado y oráculo | Método | Inv. |
|---|---|---|---|---|---|---|---|---:|
| NA-01 | CL-01/04/C01/04 | tarjeta y acciones | Decisión | Callbacks contadores, localizar botones sin JFrame. | Invocar acceso desde tarjeta errónea, guarda falsa en Admin o acción Volver/Cerrar retenida fuera de CU19. | No hay transición ni callbacks para esas cuatro variantes. | `guardasDeTarjetas` | 4 |
| NA-02 | CL-01/C01 | registro duplicado | Negativa | Registrar tarjeta una vez. | Intentar registrarla otra vez y abrir. | IllegalStateException, una opción y solo se usa el registro original. | `rechazaRegistroDuplicado` | 1 |
| NA-03 | CL-04/C04 | salidas | Transición | Tarjeta CU19 activa. | Volver con/sin acceso local, cerrar mediante callback común o navegar a inicio. | Una desactivación por salida; destino correcto, y cierre solo por acción de cerrar. | `desactivaAlAbandonar` | 4 |

### IN · AplicacionCliente, CU00, CU18, CU19 y servidor

Clase JUnit prevista: `Cu19AuditoriaSwingIntegracionTest`.

| ID | CL/CA | Caso | Técnica | Preparación y entradas | Acción | Resultado y oráculo | Método | Inv. |
|---|---|---|---|---|---|---|---|---:|
| IN-01 | CL-01/02/03/C01/02/03 | instantánea real | Integración | Montaje de §5, eventos sintéticos mediante operaciones reales y Admin autenticado por UI. | Abrir CU19 y actualizar dos veces, cotejar cortes e IDs con secuencias del servidor. | Doce valores por fila y orden exacto; actualización muestra evento previo y excluye el propio; un hecho por llamada, sin inserción cliente. | `consultaYActualizaInstantaneaReal` | 1 |
| IN-02 | CL-02/04/05/C02/04/05 | revocación y denegación | Integración | Primera consulta muestra filas; revocar referencia por GestionSesiones real. | Actualizar, observar aviso, volver y reentrar; cerrar por UI. | Limpieza, bloqueo y sesión local conservada; nueva consulta denegada con referencia revocada; evento denegado sin atribuir actor. Aislar el efecto del cierre de preparación. | `revocacionLimpiaYReentradaConsulta` | 1 |
| IN-03 | CL-01/04/C01/04/06 | CU18 y cierre común | Integración | Ambas fábricas enlazadas al mismo montaje real. | Consultar permisos CU18, volver, consultar CU19 y cerrar; sondear la referencia antigua por contrato separado. | Una autenticación y referencias idénticas; eventos CU18 visibles, cierre revoca y limpia; acceso anterior denegado. | `cu18ComparteAutoridadYCierre` | 1 |
| IN-04 | CL-04/C04 | cerrar aplicación durante consulta | Integración | Contrato real decorado con retención después de entrar a la llamada o antes de entregarla, salida común capturada. | Cerrar ventana por el flujo de aplicación, soltar consulta y esperar fin de revocación. | Sin recuperación de filas ni pantallas tras cierre; acción de salida exactamente una vez y sesión revocada. | `cierreAplicacionConConsultaEnCurso` | 1 |
| IN-05 | CL-05/C05 | fallo real de infraestructura | Integración | Montaje real con Clock de auditoría activable después de preparar eventos. Instalar arnés común sin tocar el repositorio. | Armar fallo de reloj únicamente para el anexado de siguiente consulta y pulsar Actualizar; desarmar y actualizar. | REGISTRO_NO_DISPONIBLE en contrato real, tabla vacía y aviso fijo; reintento explícito presenta registros, sin evento confirmado de la consulta fallida. | `falloDeRegistroReal` | 1 |

Variantes dirigidas que requieren parámetros explícitos:

- **MO-06:** coordenadas `(-1,0)`, `(1,0)`, `(0,-1)`, `(0,12)` sobre una fila. Los accesos válidos de control son `(0,0)` y `(0,11)`.
- **VI-03:** comparar mensajes exactos «Cargando el registro de auditoría…» y «No hay eventos de auditoría disponibles.». En otros estados probar el texto fijo inyectado o el blanco visual, según proceda. **VI-04:** UTC sin fracción y con `.123`, `.123456` y `.123456789`, todos terminados en `Z`.
- **CT-01:** sin sesión, paciente y administrador sin contrato. Los restantes roles se ejercitan en NAV y AU. **CT-03:** usar `LECTURA_NO_DISPONIBLE` como error técnico representativo. **CT-07:** liberar físicamente A mientras B carga o después de presentar B.
- **AU-01:** los cuatro roles exactos. **AU-02:** excepción o nulo, con CU18 ya vinculado. **NA-01:** acceso desde inicio, acceso en Admin con guarda falsa, Volver fuera de CU19 y Cerrar fuera de CU19. Las acciones retenidas se obtienen del botón real y se invocan en EDT.

## 4. Matrices, restricciones y oráculos

- **NAV:** contrato presente solo es factible con administrador y montaje configurado. «Sin sesión» deja la pantalla de inicio sin emitir referencia. Los demás roles configurados no invocan el proveedor. La terna factible administrador, montaje configurado y contrato ausente queda fuera de las diez filas reducidas y se prueba explícitamente en AU-02 con proveedor que devuelve nulo. El rol es el emitido antes de la vinculación; CU00 compensa y no deja una sesión local publicada.
- **PRE:** `idActor` y `rolActor` son derivados del origen, no factores independientes. `idObjeto`, `idRelacionado` y `motivo` se cruzan como opcionales de presentación del DTO; los escenarios PRE no representan reglas de anexado para cada operación. Esta matriz solo acredita proyección de cliente.
- **ASI:** todos los desenlaces se pueden producir con una entrada o una actualización. Para Actualizar, consumir primero un éxito de preparación y tomar línea base. B es la consulta de la nueva activación si procede. «Contrato sustituido» mantiene sesión y generación, el proveedor devuelve otro contrato y se observa el descarte antes de desactivar y recuperar mediante activación explícita. Los rechazos previos a lanzar una consulta quedan fuera de ASI.

### NAV · CP-01

- **rol** → ADMINISTRADOR, PACIENTE, MEDICO, ADMINISTRATIVO, Sin sesión.
- **montaje** → Sin auditoría, Con auditoría.
- **contrato** → Ausente, Presente.

| Fila | rol | montaje | contrato |
|---|---|---|---|
| NAV-01 | ADMINISTRADOR | Sin auditoría | Ausente |
| NAV-02 | ADMINISTRADOR | Con auditoría | Presente |
| NAV-03 | PACIENTE | Con auditoría | Ausente |
| NAV-04 | MEDICO | Sin auditoría | Ausente |
| NAV-05 | ADMINISTRATIVO | Sin auditoría | Ausente |
| NAV-06 | Sin sesión | Sin auditoría | Ausente |
| NAV-07 | PACIENTE | Sin auditoría | Ausente |
| NAV-08 | MEDICO | Con auditoría | Ausente |
| NAV-09 | ADMINISTRATIVO | Con auditoría | Ausente |
| NAV-10 | Sin sesión | Con auditoría | Ausente |

Parejas factibles por cruce: rol × montaje 10, rol × contrato 6, montaje × contrato 3.

### PRE · VI-05

- **origen** → USUARIO, SISTEMA, DESCONOCIDO.
- **idObjeto** → Ausente, Presente.
- **idRelacionado** → Ausente, Presente.
- **motivo** → Ausente, Presente.

| Fila | origen | idObjeto | idRelacionado | motivo |
|---|---|---|---|---|
| PRE-01 | USUARIO | Ausente | Ausente | Ausente |
| PRE-02 | USUARIO | Presente | Presente | Presente |
| PRE-03 | SISTEMA | Ausente | Ausente | Presente |
| PRE-04 | SISTEMA | Presente | Presente | Ausente |
| PRE-05 | DESCONOCIDO | Ausente | Presente | Ausente |
| PRE-06 | DESCONOCIDO | Presente | Ausente | Presente |

Parejas factibles por cruce: origen × idObjeto 6, origen × idRelacionado 6, origen × motivo 6, idObjeto × idRelacionado 4, idObjeto × motivo 4, idRelacionado × motivo 4.

### ASI · CT-06

- **disparador** → Entrada, Actualizar.
- **desenlace** → Filas, Vacío, ACCESO_DENEGADO, ADMISION_NO_DISPONIBLE, LECTURA_NO_DISPONIBLE, REGISTRO_NO_DISPONIBLE, Inesperado.
- **vigencia** → Actual, Fuera de tarjeta, Nueva activación misma sesión, Nueva sesión mismo rol, Contrato sustituido.

| Fila | disparador | desenlace | vigencia |
|---|---|---|---|
| ASI-01 | Entrada | Filas | Actual |
| ASI-02 | Entrada | Vacío | Fuera de tarjeta |
| ASI-03 | Entrada | ACCESO_DENEGADO | Nueva activación misma sesión |
| ASI-04 | Entrada | ADMISION_NO_DISPONIBLE | Nueva sesión mismo rol |
| ASI-05 | Entrada | LECTURA_NO_DISPONIBLE | Contrato sustituido |
| ASI-06 | Actualizar | Filas | Fuera de tarjeta |
| ASI-07 | Actualizar | Vacío | Actual |
| ASI-08 | Actualizar | ACCESO_DENEGADO | Nueva sesión mismo rol |
| ASI-09 | Actualizar | ADMISION_NO_DISPONIBLE | Nueva activación misma sesión |
| ASI-10 | Actualizar | REGISTRO_NO_DISPONIBLE | Contrato sustituido |
| ASI-11 | Entrada | REGISTRO_NO_DISPONIBLE | Actual |
| ASI-12 | Entrada | Inesperado | Actual |
| ASI-13 | Actualizar | LECTURA_NO_DISPONIBLE | Actual |
| ASI-14 | Actualizar | Inesperado | Fuera de tarjeta |
| ASI-15 | Entrada | Filas | Nueva activación misma sesión |
| ASI-16 | Entrada | Filas | Nueva sesión mismo rol |
| ASI-17 | Entrada | Filas | Contrato sustituido |
| ASI-18 | Entrada | Vacío | Nueva activación misma sesión |
| ASI-19 | Entrada | Vacío | Nueva sesión mismo rol |
| ASI-20 | Entrada | Vacío | Contrato sustituido |
| ASI-21 | Entrada | ACCESO_DENEGADO | Actual |
| ASI-22 | Entrada | ACCESO_DENEGADO | Fuera de tarjeta |
| ASI-23 | Entrada | ACCESO_DENEGADO | Contrato sustituido |
| ASI-24 | Entrada | ADMISION_NO_DISPONIBLE | Actual |
| ASI-25 | Entrada | ADMISION_NO_DISPONIBLE | Fuera de tarjeta |
| ASI-26 | Entrada | ADMISION_NO_DISPONIBLE | Contrato sustituido |
| ASI-27 | Entrada | LECTURA_NO_DISPONIBLE | Fuera de tarjeta |
| ASI-28 | Entrada | LECTURA_NO_DISPONIBLE | Nueva activación misma sesión |
| ASI-29 | Entrada | LECTURA_NO_DISPONIBLE | Nueva sesión mismo rol |
| ASI-30 | Entrada | REGISTRO_NO_DISPONIBLE | Fuera de tarjeta |
| ASI-31 | Entrada | REGISTRO_NO_DISPONIBLE | Nueva activación misma sesión |
| ASI-32 | Entrada | REGISTRO_NO_DISPONIBLE | Nueva sesión mismo rol |
| ASI-33 | Entrada | Inesperado | Nueva activación misma sesión |
| ASI-34 | Entrada | Inesperado | Nueva sesión mismo rol |
| ASI-35 | Entrada | Inesperado | Contrato sustituido |

Parejas factibles por cruce: disparador × desenlace 14, disparador × vigencia 10, desenlace × vigencia 35.


| Matriz | Filas | Combinaciones completas factibles / producto | Niveles cubiertos | Pares factibles cubiertos |
|---|---:|---:|---:|---:|
| NAV | 10 | 11/20 | 9/9 | 19/19 |
| PRE | 6 | 24/24 | 9/9 | 30/30 |
| ASI | 35 | 70/70 | 14/14 | 59/59 |

**Verificación de diseño.** Para cada matriz se enumeró el producto cartesiano, se aplicó la restricción y se tomó la unión de proyecciones de un factor y de dos factores en posiciones distintas. Se comparó esa unión con las proyecciones de las filas seleccionadas, comprobando también que cada fila es factible. En las tres matrices resultó igualdad de conjuntos, es decir, **100 % de cobertura de diseño** de niveles y pares factibles. Las filas corresponden a CP-01, VI-05 y CT-06, respectivamente. Deltas de índices, retorno exacto, identidad y secuencias de error tienen casos dirigidos complementarios. La acreditación ejecutada se recoge en el apartado 9.

| Finalización vigente | Oráculo de presentación |
|---|---|
| Filas | DTO completos y orden exacto, Actualizar habilitado. |
| Vacío | «No hay eventos de auditoría disponibles.», cero filas y Actualizar habilitado. |
| ACCESO_DENEGADO | «No tienes acceso al registro de auditoría.», cero filas y Actualizar deshabilitado. Sesión común conservada. |
| ADMISION_NO_DISPONIBLE | «No se ha podido comprobar el acceso. Inténtalo de nuevo.», cero filas y Actualizar habilitado. |
| LECTURA_NO_DISPONIBLE | «El registro de auditoría no está disponible en este momento.», cero filas y Actualizar habilitado. |
| REGISTRO_NO_DISPONIBLE | «No se ha podido completar la consulta de auditoría. Inténtalo de nuevo.», cero filas y Actualizar habilitado. |
| Inesperado | «No se ha podido consultar el registro de auditoría.», cero filas y Actualizar habilitado. |

Para error inesperado y fallos controlados usar mensajes centinela con aspecto de información interna y comprobar su ausencia en texto y ayudas. Para **fuera de tarjeta**, permanece la vista limpia sin controles habilitados. Para **nueva activación o nueva sesión**, retener B mientras se libera A y cotejar filas, estado y botón antes y después; soltar luego B y exigir su resultado exacto. En nueva sesión usar dos instancias iguales por valor pero diferentes por identidad. Para **contrato sustituido**, el callback viejo no cambia el modelo, mensaje ni habilitación. Los escenarios reales de cierre o reentrada sí desactivan la tarjeta anterior.

## 5. Integración real y costuras

En `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu19/`, construir la fábrica pública `ComposicionCitasAdministrativas.enMemoriaConAuditoria(...)` con proveedor SSO sintético, semilla, directorio y puertos reales de memoria. Mantener el programador detenido. Enlazar `AplicacionCliente.conAuditoria` con `montaje.sesiones()`, `montaje::citasPaciente`, `montaje::rolesPermisos` y `montaje::auditoria`. Envolver los puntos necesarios con contadores o latches transparentes que deleguen al contrato real. Sembrar hechos con aperturas y cierres reales, consultas administrativas y, cuando se requiera un hecho clínico, operaciones de dominio del montaje. No insertar eventos en el almacén ni generar hechos desde Swing.

Para construir el panel en headless se prevé `PanelClienteCu19Prueba` en `servidor/src/test/java/es/uclm/esi/iso2/cliente/configuracion/`, siguiendo CU07 y accediendo a `crearNavegador()` por paquete. Para IN-04, el callback de cierre de ventana pertenece a `crearYMostrarVentana`. Prever una costura exclusivamente de prueba y de reflexión de solo acceso sobre `crearInterfaz()` y su autenticación, y ejecutar `cerrarAplicacion(Runnable)` en EDT con contador de salida. El despacho real de `WindowEvent` se reserva a la demostración gráfica. Esta solución mantiene producción y paquetes de integración intactos.

**Cortes e identidad.** Preparar una sesión observadora separada. Una consulta observadora es una operación auditada: su retorno excluye su propio hecho, que se añade al prefijo esperado de la siguiente consulta mediante actor, secuencia y reloj fijo. Separar aperturas, preparación, revocación y sondeos en los cortes. Cada lectura desde UI se identifica por su actor y secuencia. Comparar por los doce accesores en orden y separar los hechos del observador, evitando usar una lectura de auditoría como sondeo de sesión sin atribuir su efecto.

**Fallo controlado.** Para IN-05 basta un reloj de auditoría con fallo de un solo uso, armado después de preparación y antes de Actualizar. El montaje real debe traducir el fallo del anexado de su consulta a `REGISTRO_NO_DISPONIBLE`. Los otros errores se prueban mediante contratos controlados en cliente; la fábrica pública del montaje no ofrece una costura de almacén para simularlos desde el paquete de integración. No se repite la matriz de fallos de servidor.

## 6. Demostración gráfica prevista

`DemoAuditoriaCu19` se ubicará en `servidor/src/test/java/es/uclm/esi/iso2/integracion/cu19/`. Lanzará la aplicación común contra el montaje real con datos sintéticos. Cerrar el ámbito de servidor cuando concluya la aplicación y documentar las cuentas de prueba fuera de las capturas.

| ID | CL/CA | Precondición y acciones | Resultado esperado y evidencia futura |
|---|---|---|---|
| MAN-01 | CL-01/C01 | Iniciar sesión con administrador sintético y abrir CU19 desde el área común. | Tarjeta y consulta automática. Captura del menú y del estado de datos. |
| MAN-02 | CL-02/03/C02/03 | Con registros previos, observar secuencias, pulsar Actualizar y volver a observar. | Aparece el hecho de la consulta anterior. Dos capturas con los cortes identificados. |
| MAN-03 | CL-03/C03 | Ventana estrecha y filas con opcionales nulos, instante fraccionario e ID largo permitido. Desplazar horizontalmente y consultar ayuda. | Se pueden leer las doce cabeceras, UTC, guion e ID completo. Capturas de ambos extremos y de una ayuda. |
| MAN-04 | CL-04/C04 | Volver, reentrar y cerrar sesión desde la tarjeta. | Navegación común y tabla limpia al salir. Capturas de área e inicio, sin referencias. |
| MAN-05 | CL-04/C04 | Cerrar la ventana en una consulta retenida por la infraestructura del demo. Liberarla tras el cierre solicitado. | La ventana se cierra al completar el flujo común y la respuesta antigua carece de presentación. Registrar pasos y observación de salida. |

Son cinco recorridos manuales previstos. La demostración normal puede omitir el modo de retención. No hay capturas ni resultados en esta fase.

## 7. Recuentos y trazabilidad de aceptación

| Grupo | Casos automatizados | Invocaciones previstas |
|---|---:|---:|
| MO · Modelo | 6 | 9 |
| VI · Vista | 6 | 78 |
| CT · Controlador | 7 | 51 |
| CP · Composición | 3 | 14 |
| AU · Autenticación | 3 | 7 |
| NA · Navegación | 3 | 9 |
| IN · Integración | 5 | 5 |
| **Total automatizado** | **33** | **173** |
| Manual | **5** | **5 recorridos separados** |

El catálogo aprobado asigna 168 invocaciones a cliente y 5 a integración en servidor. Las matrices aportan 51 invocaciones incluidas en ese total de 173.

| Requisito | Criterios y evidencia prevista |
|---|---|
| CL-01 | CA-C01 y CA-C06 · CP-01 a CP-03, AU-01/02, NA-01/02, IN-01/03 y MAN-01. |
| CL-02 | CA-C02 · VI-01/02/03, CT-02/03/05/06, IN-01/02 y MAN-02. |
| CL-03 | CA-C03 · MO-01 a MO-06, VI-01/03 a VI-06, CT-02/06, IN-01 y MAN-02/03. |
| CL-04 | CA-C04 y CA-C06 · MO-04, VI-03, CT-04/06/07, AU-02/03, NA-01/03, IN-02/03/04 y MAN-04/05. |
| CL-05 | CA-C05 · VI-03, CT-03 a CT-06 e IN-02/05. |

## 8. Revisión y verificación posterior

La lectura del controlador muestra que un cambio de contrato sin salida, reactivación ni sustitución de sesión hace que `done()` descarte correctamente el resultado, pero deje `enCurso` y «Cargando» intactos. Se reproduce en el arnés de **CT-06** conservando la misma instancia de sesión y devolviendo otro contrato antes de completar. En la composición actual, `Acceso` conserva su contrato ligado a la sesión y ese cambio aislado es una condición del arnés. Tras la revisión humana se acepta la recuperación mediante salida y reentrada en la tarjeta. Se mantiene CT-06 como prueba defensiva de descarte de respuestas obsoletas. No se modifica la implementación, dado que la composición actual no contempla la sustitución dinámica del contrato dentro de una misma sesión. Esta situación queda documentada como limitación. El oráculo de descarte se conserva. La posible retención después de cancelar se cubre en CT-07 sin dar por supuesta la interrupción del servidor.

Después de aprobar el catálogo, ejecutar por clases durante la implementación y finalmente `mvn -B "-Djava.awt.headless=true" clean verify`. Contrastar XML de Surefire por módulo e ID, incluidas las invocaciones parametrizadas, y cotejar la referencia global conservando la suite de otros CU. Consultar JaCoCo global y específico de las seis clases, con líneas y ramas cubiertas y totales, y distinguir las clases compartidas del código nuevo. Mantener umbrales del POM y los criterios del equipo. Ejecutar `mvn -B org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd` según README, contar intervalos únicos de líneas físicas de producción y comparar con la base. Conservar los informes antes de sobrescribir `target`. Para la Wiki, preparar trazabilidad ejecutada, comandos, versiones y capturas sintéticas de la demostración cuando exista evidencia real.

## 9. Resultados de Testing antes del versionado

La regresión con cliente `1.17.0-SNAPSHOT` se ejecutó el **11/12/2026** en horario de Madrid. Las fuentes de Testing verificadas, incluida la corrección de IN-03, quedaron recogidas en `0e7d157`. Se cotejaron los XML de Surefire y los CSV por clase, método, identificador y variante. Las ejecuciones parciales se conservaron como evidencia diagnóstica y el total corresponde a la regresión completa.

| Módulo | Regresión de referencia | CU19 cliente añadidas | Pruebas superadas |
|---|---:|---:|---:|
| Cliente | 1.633 | 168 | 1.801 |
| Servidor | 2.923 | 5 | 2.928 |
| Contratos | 0 | 0 | 0 |
| **Total** | **4.556** | **173** | **4.729** |

Se superaron los **33 casos automatizados**, con cero fallos, errores u omisiones. Los cinco recorridos manuales se contabilizan por separado.

### 9.1. Matrices ejecutadas

Cada fila tiene una invocación superada en los XML de Surefire. Al proyectar esas filas sobre los factores y aplicar las restricciones del apartado 4 se obtuvo **100 % Each-Use y 100 % Pairwise**.

| Matriz | Filas superadas | Niveles ejecutados | Pares factibles ejecutados |
|---|---:|---:|---:|
| NAV | 10/10 | 9/9 | 19/19 |
| PRE | 6/6 | 9/9 | 30/30 |
| ASI | 35/35 | 14/14 | 59/59 |
| **Total** | **51/51** | **32/32** | **108/108** |

### 9.2. Trazabilidad ejecutada

El apartado 7 recoge los enlaces de diseño. El CSV `requisitos-y-criterios.csv` identifica los casos de cada requisito y criterio, y `surefire-casos.csv` los vincula con las invocaciones superadas. Una invocación puede acreditar varias filas de la tabla.

| Requisito | Invocaciones superadas | Criterio | Invocaciones superadas |
|---|---:|---|---:|
| CL-01 | 30 | CA-C01 | 28 |
| CL-02 | 55 | CA-C02 | 55 |
| CL-03 | 117 | CA-C03 | 117 |
| CL-04 | 59 | CA-C04 | 58 |
| CL-05 | 53 | CA-C05 | 53 |
| | | CA-C06 | 16 |

### 9.3. Integración real

Los cinco casos usan componentes reales del cliente y el servidor dentro de una misma JVM conforme a D-0013. La composición delega en el servidor auditado y utiliza datos y dependencias externas sintéticos. El alcance se limita a llamadas en proceso.

| Caso | Resultado verificado |
|---|---|
| IN-01 | Superado. Los doce campos, su orden y los cortes de la instantánea coinciden con el oráculo. Cada corte excluye el evento de su propia consulta. |
| IN-02 | Superado. La revocación real provoca denegación, limpieza y bloqueo de Actualizar. Volver y reentrar vuelve a consultar y recibe la denegación correspondiente. |
| IN-03 | Superado. La interfaz de CU18 carga los cuatro roles. CU19 muestra un único evento exitoso `CU18_CONSULTAR_ROLES`. Se conserva una autenticación con la misma referencia, y el cierre limpia la tabla y revoca el acceso. |
| IN-04 | Superado. El flujo común de cierre revoca la sesión y descarta la respuesta real retenida. La comprobación del evento de ventana corresponde a MAN-05. |
| IN-05 | Superado. Un fallo de anexado devuelve `REGISTRO_NO_DISPONIBLE`, vacía la tabla y permite recuperar mediante Actualizar. La consulta fallida carece de evento confirmado. |

En IN-03 se retiró la llamada directa de preparación a `consultarRoles()`. El arnés espera con un latch la publicación del modelo del selector de CU18 y comprueba sus cuatro roles en el EDT antes de volver al administrador. La consulta de CU18 se origina al abrir su interfaz y su evento se comprueba después en CU19. Se corrigió el oráculo de la prueba. El código de producción quedó intacto.

### 9.4. Comprobaciones manuales

La responsable confirmó el **11/12/2026** que los cinco recorridos están superados y que obtuvo capturas de la demostración, Surefire y JaCoCo. La evidencia de esta tabla es su confirmación. Los resultados automáticos proceden de informes y CSV.

| Caso | Observación confirmada por la responsable |
|---|---|
| MAN-01 | Acceso de administrador a la aplicación común y consulta automática con cuatro eventos iniciales. |
| MAN-02 | Actualizar muestra como quinto evento `CU19_CONSULTAR_EVENTOS`, correspondiente a la consulta anterior. |
| MAN-03 | Doce columnas accesibles mediante desplazamiento horizontal, UTC con nueve decimales, campos ausentes y ayudas contextuales. Los identificadores de la demo tienen 36 caracteres. La longitud de 128 está cubierta por VI-04. |
| MAN-04 | Vuelta al administrador, reentrada en auditoría y cierre de sesión. |
| MAN-05 | Cierre de la ventana con una respuesta retenida y liberación posterior sin reapertura de la interfaz. |

### 9.5. Cobertura JaCoCo

| Ámbito | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Cliente | 7.149/7.591 · 94,18 % | 2.518/3.038 · 82,88 % |
| Servidor | 3.384/3.475 · 97,38 % | 1.626/1.791 · 90,79 % |
| Reactor ponderado | 10.533/11.066 · 95,18 % | 4.144/4.829 · 85,81 % |
| `ModeloTablaAuditoria` | 29/29 · 100 % | 13/13 · 100 % |
| `VistaAuditoria` | 73/73 · 100 % | 13/13 · 100 % |
| `ControladorAuditoria` | 65/76 · 85,53 % | 37/46 · 80,43 % |
| **MVC nuevo** | **167/178 · 93,82 %** | **63/72 · 87,50 %** |
| `AplicacionCliente` | 245/303 · 80,86 % | 43/56 · 76,79 % |
| `ControladorAutenticacion` | 228/263 · 86,69 % | 150/176 · 85,23 % |
| `NavegadorAplicacion` | 543/567 · 95,77 % | 195/250 · 78,00 % |
| **Clases compartidas, cobertura acumulada** | **1.016/1.133 · 89,67 %** | **388/482 · 80,50 %** |
| **Código ejecutable cambiado en las clases compartidas** | **62/62 · 100 %** | **25/26 · 96,15 %** |

El reactor ponderado agrega cliente y servidor, los módulos con informe JaCoCo. Los contadores de las clases compartidas incluyen sus usos por otros CU. La fila de código cambiado se limita a las líneas ejecutables del diff respecto de `242b676`. La rama cambiada pendiente corresponde a solicitar la tarjeta de auditoría cuando ya es la actual.

Entre los caminos pendientes de la cobertura acumulada están el arranque de la ventana y algunas fábricas históricas de `AplicacionCliente`, sobrecargas históricas y accesos de informes de `ControladorAutenticacion`, y rechazos de registros duplicados de otras tarjetas en `NavegadorAplicacion`. El arranque y cierre de la ventana de la demostración se comprobaron manualmente.

En `ControladorAuditoria` quedan sin recorrer la entrada a activar o desactivar desde fuera del EDT, algunas guardas defensivas de actualización y vigencia, y los caminos de excepción por cancelación o interrupción de `get()` sobre un worker aún vigente. Las pruebas Swing operan en el EDT y ejercitan la cancelación mediante invalidación de la activación. Los umbrales JaCoCo del reactor se cumplieron.

### 9.6. Duplicación PMD CPD

Se ejecutó `mvn -B org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd` y se compararon los bloques con la base `242b676`. Se contabilizó la unión de intervalos de líneas físicas de producción por archivo. El total global agrega los módulos.

| Módulo | Líneas duplicadas / físicas | Porcentaje |
|---|---:|---:|
| Contratos | 0/1.392 | 0 % |
| Cliente | 176/14.946 | 1,178 % |
| Servidor | 0/9.154 | 0 % |
| **Global** | **176/25.492** | **0,690 %** |
| **Global en la base** | **136/24.992** | **0,544 %** |

La rama contiene dos bloques preexistentes, un bloque preexistente ampliado en `AplicacionCliente` y un bloque nuevo en las declaraciones de `AplicacionCliente` y `ControladorAutenticacion`. El CSV `cpd-bloques.csv` recoge sus intervalos. La duplicación de cliente y la global quedan por debajo del objetivo del 3 %. La refactorización de esos bloques quedó fuera del alcance de CU19.

### 9.7. Limitaciones y trabajo posterior

- En CT-06, la sustitución artificial del contrato durante una activación descarta el resultado anterior. La recuperación comprobada es salir y reentrar. Algunas guardas de identidad comparten salida anticipada y los escenarios de cancelación ejercitan su efecto combinado.
- Cancelar localmente un `SwingWorker` no garantiza interrumpir una operación ya iniciada en el servidor. CT-07 e IN-04 observan por separado la invalidación local y la finalización de la llamada.
- El registro es en memoria y la integración se ejecuta en una misma JVM. La cobertura de auditoría alcanza las operaciones instrumentadas en el montaje actual. La integración transversal de los demás casos de uso queda pendiente en #106.
- D-0014 sigue pendiente de ratificación. Las actualizaciones de Visual Paradigm y Wiki quedan para una intervención posterior.

## 10. Verificación posterior al versionado

El **11/12/2026**, se contrastó `develop` remoto en `242b676` con los POM de la rama. El proyecto conserva `0.6.0-SNAPSHOT`, el servidor `1.10.0-SNAPSHOT` y los contratos `0.10.0-SNAPSHOT`. El cliente pasó de `1.17.0-SNAPSHOT` a `1.18.0-SNAPSHOT`. La dependencia de pruebas del servidor apunta a la misma versión nueva del cliente.

Se respaldaron los informes anteriores antes de ejecutar `mvn -B "-Djava.awt.headless=true" clean verify` sobre el commit de Testing `0e7d157` con el cambio de versión aplicado en el árbol de trabajo. Los XML nuevos de Surefire registraron **1.801 pruebas en cliente, 2.928 en servidor y 0 en contratos**, con **4.729 superadas y cero fallos, errores u omisiones**. El inventario por módulo, clase e invocación coincidió con el respaldo. Se verificaron nuevamente 33 casos de CU19 cliente, sus 173 invocaciones y las 51 filas de matrices. JaCoCo superó los umbrales y los contadores de los XML nuevos coinciden con los del apartado 9.5. Se comprobaron los tres JAR de módulo, incluido `cliente-1.18.0-SNAPSHOT.jar`.

Se regeneraron los informes HTML con `mvn -B org.apache.maven.plugins:maven-surefire-report-plugin:3.5.6:report-only`. Los CSV de CPD corresponden a la medición del apartado 9.6 y se conservaron junto a los CSV actualizados de Testing. El versionado afecta exclusivamente a dos valores de POM.

| Evidencia | Ubicación local |
|---|---|
| Surefire XML | `cliente/target/surefire-reports/` y `servidor/target/surefire-reports/` |
| Surefire HTML | `target/reports/surefire.html` y `target/reports/surefire.html` bajo cada módulo |
| JaCoCo XML y HTML | `cliente/target/site/jacoco/` y `servidor/target/site/jacoco/` |
| CSV de trazabilidad y calidad | `target/cu19-cliente-evidencias/` |
| Evidencias anteriores al versionado y capturas manuales | Respaldos fuera del repositorio |
