# CU09 · Diseño de pruebas del cliente Swing

Diseño pendiente de ejecución sobre `feature/CU09-cliente`, base `a958783`. Trazabilidad con RF09, #16, servidor #112 y PR #113. Referencias [diseño cliente](../diagramas/CU09-diseno-cliente.md), [diagramas cliente](../diagramas/CU09-diseno-cliente.puml) y [pruebas servidor](CU09-casos-prueba.md).

## Requisitos específicos y aceptación funcional

| Requisito | Criterio observable |
| --- | --- |
| AUT | Navegación con sesión médica y contrato autenticado. Alta reservada al realizador. Cierre común ante denegación global. |
| LIS | Listado autorizado, selección por ID y refresco con repoblación del detalle vigente. |
| INF | Consulta de disponibilidad y contenido, validación y confirmación de alta sin edición ni eliminación. |
| IMG | Incorporación por referencia de origen y consulta y recuperación por los identificadores asociados. |
| VIS | Presentación de muestras DICOM del perfil y geometría proporcional con recursos acotados. |
| CON | Trabajo fuera del EDT, publicación en el EDT, exclusión de escrituras duplicadas y descarte obsoleto. |
| ERR / SEG | Mensajes controlados, limpieza y protección frente a datos ajenos o respuestas incoherentes. |
| INT / REG | Servicio real en integración y regresión de navegación, sesión y separación de módulos. |

## Datos y oráculos

- R es el realizador, S el solicitante, B reúne ambos vínculos y X carece de relación acreditada. Usar dos pacientes sintéticos y pruebas de ambos. Sembrar una prueba sin informe, otra con informe y una ajena. Usar IDs distintos para prueba, informe e imagen. Cada variante parte de datos aislados.
- F-C (2 × 2) contiene `[0,64;128,255]`; F-R (4 × 2), `[0,32,64,96;128,160,192,255]`; F-1 (1 × 1), una muestra 173 y el byte de relleno que corresponda. Generar los objetos sintéticos con la biblioteca usando Part 10, Secondary Capture, Explicit VR Little Endian, MONOCHROME2 sin signo de 8 bits, un fotograma sin compresión. Para geometría ampliar los mosaicos a 256 × 256 y 512 × 256. Comparar dimensiones y `Raster.getSample(x,y,0)` con valores esperados en orden fila-columna, incluido el último píxel. Las capturas son evidencia de presentación; la igualdad numérica se comprueba sobre el raster.
- Casos de perfil y límites usan fixtures sintéticos o un doble para el descriptor. Incluir longitudes 8 MiB y 8 MiB + 1, dimensiones 0/1/2048/2049, producto 4 194 304 y dimensiones manipuladas capaces de desbordar un producto en `int`. Probar como variantes del perfil sintaxis comprimida o implícita, fotogramas múltiples, MONOCHROME1, 16 bits y SOP distinta. Instrumentar la llamada de lectura de píxeles para acreditar el rechazo previo a la asignación del raster.
- Para concurrencia, instrumentar las entradas y salidas de cada worker y del proveedor con barreras liberadas por el test. Coordinar con `invokeAndWait` desde el hilo de pruebas y publicar resultados en el EDT. Los límites de espera protegen el test de un bloqueo; el orden depende de señales, nunca de pausas arbitrarias. Comprobar conteos de invocaciones, identidad de operación, contenido de la vista, efecto persistido y reserva tras cada transición.

## Casos dirigidos (48)

Los identificadores agrupan variantes de diseño; el número de ejecuciones JUnit se fijará cuando se implemente la parametrización.

| ID | Requisito | Precondiciones | Entrada y acción | Resultado esperado | Estado final | Técnica |
| --- | --- | --- | --- | --- | --- | --- |
| AUT-01 | AUT,NAV | Enlazador instalado y sesión médica válida | Entrar desde área médica, volver y volver a entrar | Misma autenticación; cada activación consulta una vez | Tarjeta activa, listado del nuevo contexto | PE, transición |
| AUT-02 | AUT,NAV | Variantes paciente, administrativo, administrador, sin sesión y médico sin enlazador | Intentar abrir tarjeta o invocar activación | Sin entrada ni llamadas de CU09 | Área de rol o inicio vigente | PE |
| AUT-03 | AUT,ERR | Detalle o escritura devuelve ACCESO_DENEGADO; ampliar variante a referencia desconocida o ajena | Liberar respuesta y hacer una consulta global admitida sin el recurso | Detalle y borrador limpios antes de consultar; aviso genérico; una consulta; no se sugiere que existe el recurso | Misma sesión y lista autorizada sin selección anterior | PE, transición |
| AUT-04 | AUT,ERR | Detalle denegado y consulta global también denegada; variante con primera denegación ya global | Completar la secuencia | Un cierre mediante autenticación común para la sesión vigente; cero comprobaciones adicionales tras la denegación global | Inicio de sesión sin datos de CU09 | PE, transición |
| AUT-05 | AUT,ERR | Detalle denegado y consulta de comprobación falla técnicamente | Completar ambas respuestas y luego pulsar Actualizar | Aviso genérico, ninguna revocación y recuperación mediante nueva lectura | Detalle limpio hasta recibir datos autorizados | Inyección, transición |
| AUT-06 | AUT,CON | Sesión expirada o referencia revocada con reloj de servidor controlado | Fijar límite de expiración o cerrar referencia; consultar listado | Denegación del contrato real y regreso al inicio común | Sesión sin acceso y vista limpia | PE, VL, integración |
| AUT-07 | AUT,LIS | Realizador R, solicitante S y médico con ambos vínculos B, DTO autorizados | Seleccionar una prueba con informe y luego una sin informe | Consulta para R/S/B; crear solo R/B sin informe; incorporar R/B aunque exista informe | Permisos informativos recalculados | PE |
| LIS-01 | LIS | Lista vacía, lista con dos filas y variante de fallo técnico | Entrar o Actualizar en cada variante | Vacío válido distinto de fallo; lista correcta; sin dato viejo en error | Vacío, lista o error según respuesta | PE |
| LIS-02 | LIS,INF,IMG | Listado poblado sin selección y variante con selección retirada | Intentar consultar, crear, incorporar o ver | Cero operaciones que requieran selección; controles deshabilitados | Sin detalle ni borrador | PE |
| LIS-03 | LIS | Tabla ordenada o reordenada; el DTO original ocupa otro índice | Seleccionar fila visible y Actualizar; variantes de ID conservado y retirado | Seleccionar por ID de modelo; conservar solo si reaparece autorizado | Detalle nuevo o limpio | PE, transición |
| LIS-04 | LIS,INF,IMG | Prueba seleccionada; una lectura de ficha funciona y la otra falla | Cargar informe y lista, alternando la lectura fallida | Mostrar solo resultado vigente y avisar del fallo; ausencia no sustituye error | Detalle parcial explícito | Inyección |
| INF-01 | INF | Consulta autorizada; informe ausente, presente o disponibilidad de lista desactualizada | Consultar informe de la prueba vigente | Optional vacío distingue de informe; dato real consultado reconcilia disponibilidad; informe confirmado en solo lectura | Ausente o confirmado | PE, transición |
| INF-02 | INF | R/B autorizado; diálogo de alta abierto; segunda variante con activación invalidada mientras está abierto | Cancelar, cerrar o confirmar con contexto obsoleto | Cero altas y cero reservas nuevas | Diálogo cerrado y sin envío | PE, estado |
| INF-03 | INF | Alta habilitada; probar cada campo por separado | Confirmar vacío, solo blancos incluidos blancos Unicode de Character.isWhitespace, o sustituto UTF-16 aislado | Validación local y cero llamadas | Diálogo corregible, sin informe | PE |
| INF-04 | INF | Alta habilitada y otro campo válido | Introducir 1, 4095, 4096 y 4097 puntos por campo, con variantes BMP y suplementarias | Admite hasta 4096 después de normalizar; rechaza 4097; cuenta el carácter suplementario una vez | Alta válida o diálogo corregible | VL |
| INF-05 | INF | Texto sintético con CRLF, CR y LF, extremos blancos y espacios interiores | Confirmar alta y observar DTO enviado | LF uniforme, extremos retirados y espacios interiores conservados; solo hallazgos y conclusiones enviados | Informe devuelto por servidor visible | PE |
| INF-06 | INF,LIS | R/B sin informe; alta devuelve ID, autor y fecha de servidor y la lectura posterior funciona | Confirmar y procesar devolución | Una alta, lectura posterior, disponibilidad visible y contenido de solo lectura | Confirmado; crear deshabilitado | Transición |
| INF-07 | INF,ERR | Pantalla informa ausencia pero el informe existe en servidor | Reintentar equivalente o incompatible según variante | Equivalente devuelve el mismo ID/fecha; incompatible da conflicto y requiere releer; nunca sobrescribe | Informe original confirmado | PE, integración |
| INF-08 | INF,ERR | Alta confirmada; refresco falla; variante separada con resultado de escritura incierto | Completar y pulsar Actualizar tras fallo | Confirmación preservada si existe; resultado incierto exige leer antes de reenviar; cero reenvíos automáticos | Confirmado pendiente de reconciliar o estado incierto | Inyección, transición |
| ERR-01 | ERR,INF,IMG | Datos aceptados localmente y servidor devuelve ENTRADA_INVALIDA | Enviar informe o referencia, según variante | Aviso para la operación, sin excepción técnica ni cierre | Sesión activa; sin alta confirmada | Inyección |
| ERR-02 | ERR,INF,IMG | Contrato ocupado con resultado de CONFLICTO, LIMITE_SUPERADO, ORIGEN_NO_DISPONIBLE o FALLO_PERSISTENCIA | Completar operación admisible para cada código | Mensaje de diseño; solo conflicto consulta estado automáticamente; ninguna expiración inferida | Sesión activa y reserva liberada | PE, inyección |
| ERR-03 | ERR,SEG | Doble programado con texto y causa técnica sintéticos, incluyendo marcador clínico | Provocar fallo inesperado y examinar mensajes y salida de diagnóstico | Mensaje estable sin texto clínico, excepción, bytes ni referencia | Sin filtración ni cierre por error técnico | Inyección |
| IMG-01 | IMG | Prueba autorizada con cero o dos imágenes | Listar, seleccionar una fila tras ordenar y pedir Ver imagen | Vacío explícito o selección inequívoca; usa par de IDs correctos | Sin raster hasta confirmación vigente | PE |
| IMG-02 | IMG | Realizador sin imagen nueva | Probar referencia vacía, 1, 128 y 129 caracteres, y referencias con blancos, ruta o URL | Envío exacto para sintaxis válida; cero llamadas en las no válidas | Estado previo o resultado de alta | VL, PE |
| IMG-03 | IMG,LIS | Referencia acreditada y alta devuelve imagen confirmada | Incorporar y releer listado; variante con fallo de refresco | Solo un alta; lista actualizada o aviso de éxito con refresco fallido | Imagen confirmada, disponible tras lectura correcta | Transición, inyección |
| IMG-04 | IMG,ERR | Imagen incorporada y variante con otro contenido para el mismo UID | Repetir deliberadamente la referencia tras consultar estado o tramitar colisión | Reintento devuelve el mismo ID sin duplicar; conflicto relee y conserva original | Una imagen confirmada | PE, integración |
| IMG-05 | IMG,SEG | Doble de recuperación devuelve par de IDs distinto o tipo de medio incorrecto | Pedir Ver imagen | Rechazo antes del decodificador y visor limpio, sin revelar contenido | Metadatos autorizados vigentes, sin raster | Inyección |
| IMG-06 | IMG,VIS,SEG | DTO formado con array sintético conocido | Mutar origen y copia devuelta; recuperar dos veces y decodificar | Copias independientes y valores del fixture intactos | Raster autorizado sin retener bytes alterados | Encapsulación |
| VIS-01 | VIS | Fixtures F-C y F-R válidos y pequeño F-1 | Recuperar mediante DTO y decodificar fotograma 0 | Dimensiones y todos los valores de muestras iguales a los oráculos; el relleno de F-1 no es píxel | Un raster final por selección | PE, VL |
| VIS-02 | VIS | Contenido truncado, corrupto, metas incoherentes, SOP o sintaxis fuera de perfil, fotogramas múltiples o atributos de píxel ajenos | Pedir Ver imagen con cada fixture sintético | Mensaje seguro y visor vacío; rechazo antes de raster para metadatos no admitidos; lectura inválida falla sin vista parcial | Lista conservada, selección sin raster | PE, inyección |
| VIS-03 | VIS | Entrada vacía, tamaño anunciado incorrecto, 8 MiB exactos y 8 MiB + 1; dimensiones 0, 1, 2048 y 2049 por eje | Comprobar límites e instrumentar la llamada de decodificación | Entradas fuera de rango o incoherentes no llegan a asignar raster; aceptaciones límite con contenido conforme | Cero asignaciones de raster para entradas rechazadas | VL |
| VIS-04 | VIS,ERR | Captura válida y dobles que fallan al identificar proveedor de lectura, abrir flujo o decodificar | Disparar Ver imagen por variante | Mensaje seguro, cerrar flujo adquirido y liberar lector creado; sin imagen anterior visible | Sin raster, sesión activa | Inyección |
| VIS-05 | VIS | Área sin tamaño, cuadrada o rectangular y F-C/F-R cargados | Ajustar y redimensionar, incluyendo ajuste menor al 25 % | Factor mínimo de ambos ejes limitado a 100 %; aplazar si dimensión cero; imagen completa y centrada | Modo Ajustar; mismo raster | VL, transición |
| VIS-06 | VIS | Raster rectangular y modo manual | Probar 25, 50, 100, 375 y 400 %, pulsar fuera de intervalo y después Ajustar | Pasos de 25 puntos, saturación, modo 1:1, redimensionado manual mantiene escala y Ajustar recalcula | Zoom reiniciable; no se crean rasters de escala | VL, transición |
| CON-01 | CON | Contrato y decodificador instrumentados; vista creada en EDT | Ejecutar lectura, altas y Ver imagen | Contrato y lectura de píxeles fuera del EDT; mutaciones Swing y estado en EDT | Resultados vigentes aplicados | Concurrencia |
| CON-02 | CON,INF,IMG | Alta de informe o incorporación bloqueada en el contrato | Disparar dos clics consecutivos en el EDT y un tercero mientras está retenida | Una llamada y una reserva por sesión; controles bloqueados antes de retornar el primer evento | Una escritura confirmada o fallo modelado | Concurrencia |
| CON-03 | CON,LIS | Detalle A retenido; puede seleccionarse B y regresar a A | Seleccionar B y A antes de liberar la primera respuesta | No aparece el primer A ni diálogo obsoleto; solo se solicita como pendiente la última selección | Último contexto de A visible | Concurrencia |
| CON-04 | CON,VIS | Decodificación X retenida y otra imagen Y disponible | Seleccionar Y y liberar X | Raster X descartado; la lectura binaria más reciente comienza al quedar libre el trabajo; una sola imagen visible | Raster Y o error vigente | Concurrencia |
| CON-05 | CON,NAV | Consulta o decodificación retenida | Volver al área médica y liberar trabajo | Sin actualización ni aviso de la tarjeta desactivada | Área médica, referencias clínicas de CU09 limpiadas | Concurrencia, transición |
| CON-06 | CON,INF,IMG | Escritura retenida; reentrada con la misma sesión, y variantes éxito o conflicto | Volver, reentrar, intentar otra alta y liberar | Reserva permanece; sin nuevo envío; una consulta nueva para la activación actual, sin aplicar respuesta antigua | Estado reconciliado a partir del servidor | Concurrencia, transición |
| CON-07 | CON,AUT | Consulta, decodificación o escritura retenida; se inicia después con otro médico | Cerrar sesión, entrar con otro médico y liberar | La terminación anterior no modifica datos, controles o sesión nueva ni dispara su refresco | Solo datos autorizados de la nueva sesión | Concurrencia |
| CON-08 | CON,ERR | Falla lanzamiento, invocación o refresco de un worker; probar cada variante | Completar eventos y solicitar otra operación permitida | Liberación de la propia reserva tras terminal; durante bloqueo no hay liberación; un refresco fallido no reenvía | Controles calculados para el contexto vigente | Inyección, concurrencia |
| CON-09 | CON,ERR | Denegación o error técnico retenido con una sesión que deja de ser vigente | Cambiar activo y liberar fallo | Sin diálogos ni callbacks de cierre para la sesión nueva | Estado nuevo íntegro | Concurrencia |
| CON-10 | CON,AUT | Proveedor sintético retenido mientras la sesión expira o se revoca en servidor | Mover reloj o revocar tras entrada al proveedor y liberar | La readmisión del servidor rechaza la alta; el cliente limpia y vuelve a comprobar acceso si sigue visible | Sin imagen publicada por esa alta, acceso terminado cuando corresponde | Concurrencia, integración |
| INT-01 | INT,AUT,INF,IMG,VIS | Composición real; R realiza la prueba solicitada por S; F-C y F-R acreditados | Abrir sesión, listar, crear, incorporar, recuperar, presentar raster y cerrar | Mismo ID de CU10; un informe y bytes/píxeles fieles; revocación efectiva | Datos confirmados en servidor y vista vacía | Integración |
| INT-02 | INT,AUT,SEG | Informe e imagen de R/S y prueba ajena asociada a otro paciente | Iniciar como S y después como X; probar DTO e IDs ajenos mediante el contrato de prueba | S consulta y no tiene altas; X no lista ni accede por ID; ninguna sesión ve borradores de la anterior | Estado persistido intacto | Integración, PE |
| INT-03 | INT,CON,INF | Escritura real confirmada después de abandonar CU09 en la misma sesión, observada mediante barrera de prueba | Reentrar y esperar nueva lectura | Se observa el informe confirmado por consulta y no se repite la alta | Una escritura persistida | Integración, concurrencia |
| REG-01 | REG | Reactor Java 21 y ensamblajes previos sin habilitar CU09 | Ejecutar futura regresión, comprobar navegación, autenticación, POM y classpath de producción | Cero regresiones, CU01/CU07/CU10 conservados; cliente de producción sin módulo servidor | Informes Surefire, JaCoCo y duplicación registrados | Regresión |

## Each-Use

Cada valor separado por una barra se comprueba individualmente con las variantes indicadas. Los casos y las matrices aportan cobertura de diseño.

| Factor | Niveles y trazabilidad |
| --- | --- |
| Vínculo y contexto | R/S/B→AUT-07; X→INT-02; médico sin resultados→LIS-01; otro rol→AUT-02; expirada/revocada→AUT-06, CON-10 |
| Selección | ninguna→LIS-02; vigente→LIS-03; retirada→LIS-03; cambio A/B/A→CON-03 |
| Informe | ausente/presente→INF-01; confirmado→INF-06; cancelado→INF-02; reintento equivalente/conflicto→INF-07 |
| Cada campo clínico | vacío/blancos/sustituto aislado→INF-03; 1/4095/4096/4097 puntos→INF-04; BMP/suplementarios→INF-04; LF/CRLF/CR→INF-05 |
| Errores | ACCESO_DENEGADO→AUT-03; ENTRADA_INVALIDA→ERR-01; CONFLICTO/LIMITE_SUPERADO/ORIGEN_NO_DISPONIBLE/FALLO_PERSISTENCIA→ERR-02; inesperado→ERR-03 |
| Imágenes | vacías/pobladas→IMG-01; referencia de 0/1/128/129 caracteres→IMG-02; origen no autorizado→ERR-01; par de IDs incoherente→IMG-05; duplicado→IMG-04; copia defensiva→IMG-06 |
| Datos del visor | válidos cuadrado/rectangular/impar→VIS-01; truncados/inválidos/perfil ajeno→VIS-02; fuera de límite→VIS-03; error de decodificación→VIS-04 |
| Ciclo de vida | activo→CON-01; salida/reentrada→CON-05, CON-06; cierre y otra sesión→CON-07; fallo con reserva→CON-08; respuesta tardía→CON-09 |

## Pairwise

Las restricciones aparecen en el ámbito de cada matriz. Se enumera el producto cartesiano dentro de ese ámbito: las cuatro matrices resultan íntegramente factibles. Las particiones negativas no combinables se prueban en el catálogo dirigido. Para validar, proyectar cada fila en todas las parejas de columnas `i < j`, incluir sus índices en la clave y comparar la unión de proyecciones seleccionadas con la unión exhaustiva. La paridad de la suma de índices de los factores guía la reducción. Las familias se contabilizan por separado.

### PW-S

Misma prueba autorizada y presente después de refrescar. Consulta correcta según disponibilidad. Crear informe solo con R o B y ausencia. Incorporar solo con R o B. AUT-07, LIS-03, INF-01.

| Fila | Vínculo | Informe | Entrada |
| --- | --- | --- | --- |
| PW-S-1 | R | ausente | selección |
| PW-S-2 | R | presente | refresco |
| PW-S-3 | S | ausente | refresco |
| PW-S-4 | S | presente | selección |
| PW-S-5 | B | ausente | selección |
| PW-S-6 | B | presente | refresco |

### PW-I

R con prueba sin informe. Longitudes después de normalizar. En presentación con blancos usar envoltura exterior y, para textos de 4096 puntos, saltos interiores. Dar de alta y consultar el texto normalizado. INF-04 a INF-06.

| Fila | Hallazgos (puntos) | Conclusiones (puntos) | Presentación |
| --- | --- | --- | --- |
| PW-I-1 | 1 | 1 | limpia |
| PW-I-2 | 1 | 4096 | blancos y CR/CRLF |
| PW-I-3 | 4096 | 1 | blancos y CR/CRLF |
| PW-I-4 | 4096 | 4096 | limpia |

### PW-M

R vigente. Para incorporar, referencia válida nueva y cuota disponible. Si falla la escritura, sin éxito aparente y reconciliar antes de repetir. Si falla el listado, indicar error de lectura. IMG-01, IMG-03, ERR-03.

| Fila | Operación | Listado inicial | Resultado |
| --- | --- | --- | --- |
| PW-M-1 | incorporar | vacío | correcto |
| PW-M-2 | incorporar | poblado | fallo técnico |
| PW-M-3 | listar | vacío | fallo técnico |
| PW-M-4 | listar | poblado | correcto |

### PW-V

Lectura vigente y DICOM válido. Medir escala uniforme y tamaño según viewport o 200 %. Comprobar muestras conocidas y que el zoom usa el mismo raster. VIS-01, VIS-05, VIS-06.

| Fila | Fixture geométrico | Área visible | Modo |
| --- | --- | --- | --- |
| PW-V-1 | cuadrado | 320×320 | ajuste |
| PW-V-2 | cuadrado | 640×360 | manual 200 % |
| PW-V-3 | rectangular | 320×320 | manual 200 % |
| PW-V-4 | rectangular | 640×360 | ajuste |

| Matriz | Exhaustivas | Factibles | Pares factibles | Filas seleccionadas | Pares cubiertos | Cobertura |
| --- | --- | --- | --- | --- | --- | --- |
| PW-S | 12 | 12 | 16 | 6 | 16 | 100 % |
| PW-I | 8 | 8 | 12 | 4 | 12 | 100 % |
| PW-M | 8 | 8 | 12 | 4 | 12 | 100 % |
| PW-V | 8 | 8 | 12 | 4 | 12 | 100 % |
| Total | 36 | 36 | 52 | 18 | 52 | 100 % |

Los 25 niveles de las matrices aparecen al menos una vez en las filas elegidas (Each-Use de las matrices). La comprobación de los niveles dirigidos es documental mediante sus variantes trazadas.

## Demostración manual

Precondición común: sesiones y datos clínicos sintéticos, proveedor local de prueba y fixtures del catálogo. Reiniciar los datos pertinentes entre escenarios.

| ID | Acción | Resultado esperado | Evidencia |
| --- | --- | --- | --- |
| MAN-01 | Entrar como R, abrir CU09 desde el área médica, ver listado y seleccionar una prueba | Solo figuran pruebas autorizadas; detalle de la selección | Captura de área médica y listado |
| MAN-02 | Con selección sin informe, confirmar blancos; corregir, cancelar una vez y luego confirmar texto válido; consultar | Campos obligatorios avisados, cancelación sin alta y consulta en solo lectura tras alta | Capturas de validación, confirmación y consulta |
| MAN-03 | Incorporar por referencia conocida y abrir la imagen desde el listado actualizado | Metadatos y raster correctos; el patrón de intensidades coincide con el fixture | Captura del patrón y tabla de muestras del raster |
| MAN-04 | Abrir imagen rectangular, ajustar, redimensionar, ampliar hasta 400 %, reducir hasta 25 % y volver a ajustar | Proporción constante, ajuste recalculado y límites respetados | Capturas con viewport y porcentaje |
| MAN-05 | Entrar como S, consultar informe e imagen de la prueba de R | Lecturas permitidas y altas deshabilitadas | Captura del detalle y controles |
| MAN-06 | Entrar como médico sin pruebas accesibles y actualizar | Listado vacío sin datos residuales ni acciones de detalle | Captura del estado vacío |
| MAN-07 | Volver al área médica con imagen visible, reentrar y cerrar sesión; iniciar con X | Tarjeta limpiada y ninguna imagen o informe previo visible | Capturas antes de salir y tras nuevo acceso |
| MAN-08 | Retener una escritura mediante el proveedor de prueba; volver y reentrar; liberar y actualizar | Se mantiene reserva hasta término; lectura nueva muestra el efecto confirmado una sola vez | Registro de invocaciones sin datos clínicos y captura de estado |
| MAN-09 | Con fallo sintético del proveedor intentar incorporar y, tras recuperarlo, refrescar | Mensaje comprensible, sesión activa y estado coherente | Captura del mensaje y del refresco |

## Integración y criterios de aceptación

La composición `ComposicionCitasAdministrativas.enMemoriaConInformesImagenes` integra las sesiones CU00, las solicitudes CU06, las realizaciones CU10 y el adaptador CU09. Diseñar la prueba en el ámbito de pruebas de servidor, mantener el controlador y el visor bajo pruebas del cliente con dobles del contrato, y recorrer la vista real en la demostración. Verificar R, S y X con sesiones reales, dos pacientes, informes e imágenes sintéticos y proveedor controlado. Registrar invocaciones y efectos sin incluir texto clínico ni bytes en registros.

Referencia histórica del reactor: 823 pruebas cliente, 1421 servidor y 2244 total. Criterios de ejecución posterior: cero fallos, errores u omisiones; cobertura global de líneas > 80 %, ramas ≥ 65 %, duplicación < 3 %, Each-Use y pares factibles al 100 %. Este documento registra cobertura del diseño y escenarios pendientes de ejecución.
