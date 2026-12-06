# CU09 · Diseño de pruebas del cliente Swing

Catálogo y resultados de pruebas de `feature/CU09-cliente`, base `a958783`. Trazabilidad con RF09, #16, servidor #112 y PR #113. Referencias [diseño cliente](../diagramas/CU09-diseno-cliente.md), [diagramas cliente](../diagramas/CU09-diseno-cliente.puml) y [pruebas servidor](CU09-casos-prueba.md).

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

Referencia histórica del reactor: 823 pruebas cliente, 1421 servidor y 2244 total. Criterios: cero fallos, errores u omisiones, cobertura global de líneas > 80 %, ramas ≥ 65 %, duplicación < 3 %, Each-Use y pares factibles al 100 %.

## Trazabilidad de las pruebas implementadas

Las 18 filas se parametrizan con el orden del catálogo: `seleccionYPermisos` (PW-S), `altaInforme` (PW-I), `imagenes` (PW-M) y `pixelesYGeometria` (PW-V). PW-S usa el permiso informativo del DTO. La integración con el servicio real verifica R y S; B tiene los mismos controles disponibles que R. El visor usa objetos Part 10 sintéticos escritos con dcm4che.

| Casos | Evidencias automatizadas |
| --- | --- |
| AUT-01, AUT-02, LIS-01 | `realizadorIncorporaYSolicitanteVisualizaSinAccesoDelMedicoAjeno`, `noActivaContratoParaOtroRolNiParaSesionAusente`, `distingueListadoFallidoDeListadoVacioYPermiteActualizar` |
| AUT-03 a AUT-05 | `denegacionDeDetalleRecompruebaSoloUnaVez` |
| AUT-06, CON-10 | `accesoTerminaSiLaSesionSeInvalidaDuranteLaLecturaDelOrigen` |
| AUT-07, LIS-02, LIS-03, INF-01 | `seleccionYPermisos`, `rechazaReferenciasLocales`, `refrescaSeleccionYDescartaLaQueYaNoEstaAutorizada` |
| LIS-04 | `lecturaParcialConservaSoloLaParteConfirmada` |
| INF-02 a INF-06 | `cancelarNoEscribe`, `confirmacionObsoletaNoEscribe`, `altaConCampoObligatorioVacioNoSeEnvia`, `normalizaSinPerderEspaciosInteriores`, `cuentaPuntosSuplementarios`, `altaInforme` |
| INF-07, INF-08, ERR-01 a ERR-03 | `altaConVistaObsoletaRecuperaElInformeSinSobrescribir`, `falloDeRefrescoNoOcultaAltaConfirmadaNiLaReenvia`, `erroresDeAltaMantienenSesionYNoReenvian`, `lecturaParcialConservaSoloLaParteConfirmada` |
| IMG-01 a IMG-03, IMG-06 | `imagenes`, `longitudDeReferenciaSeValidaAntesDeEnviar`, `rechazaReferenciasLocales`, `dtoProtegeElObjetoSintetico` |
| IMG-04, IMG-05 | `reintentoDelMismoOrigenMuestraUnaSolaImagen`, `bloqueaContenidoDeOtroIdentificadorAntesDelDecodificador` |
| VIS-01 a VIS-06 | `pixelesYGeometria`, `rechazaObjetosInvalidos`, `rechazaVariantesDePerfilAntesDeMostrar`, `aceptaDimensionesMaximasYRechazaTamanoAnunciadoIncorrecto`, `admiteObjetoValidoDeExactamenteOchoMib`, `falloDeVisorOLecturaConservaListadoYNoFiltraExcepcion`, `zoomSaturaYLimpia` |
| CON-01 a CON-07, CON-09, INT-03 | `altaInforme`, `reservaHastaElFinAunqueElUsuarioRegrese`, `primeraSeleccionANoPuedePublicarEnSegundaSeleccionA`, `descartaRasterDeImagenAnteriorYActualizaEnEdt`, `escrituraDeOtraSesionNoActualizaNiReautoriza` |
| CON-08 | `rechazoDeLanzamientoLiberaLaReservaYExigeReconciliar`, `falloDeRefrescoNoOcultaAltaConfirmadaNiLaReenvia` |
| INT-01, INT-02 | `realizadorIncorporaYSolicitanteVisualizaSinAccesoDelMedicoAjeno`: autenticación, navegación y persistencia reales; el test sustituye la interacción con el diálogo modal por una confirmación sintética. |
| REG-01 | Reactor completo, árbol Maven del módulo cliente y control de cobertura JaCoCo. |

La tabla enlaza casos trazados, algunos de ellos con variantes parciales. La confirmación del diálogo se inyecta en las pruebas headless. El cierre real del diálogo modal y la comprobación visual y por teclado de extremo a extremo quedan pendientes de la demostración Swing. La regresión del reactor se registra aparte de los nueve escenarios MAN.

## Resultados de la implementación

El 6 de diciembre de 2026, `mvn -Djava.awt.headless=true clean verify` terminó con **BUILD SUCCESS**, Temurin 21.0.4 y Maven 3.10.0. Maven se ejecutó con `-Daether.syncContext.named.factory=noop` en `MAVEN_OPTS` porque el entorno restringía los archivos de bloqueo de la caché local.

| Ámbito | Pruebas | Fallos / errores / omisiones | Líneas JaCoCo | Ramas JaCoCo |
| --- | ---: | --- | ---: | ---: |
| Cliente | 898 | 0 / 0 / 0 | 93,97 % | 81,33 % |
| Fuentes nuevas de CU09 cliente | 75 específicas | 0 / 0 / 0 | 89,53 % (573/640) | 73,40 % (298/406) |
| Servidor | 1424 | 0 / 0 / 0 | 95,38 % | 87,45 % |
| Reactor | 2322 | 0 / 0 / 0 | | |

Las 75 ejecuciones específicas del cliente se distribuyen en 57 de controlador y 18 de visor. El servidor conserva las 114 ejecuciones de CU09 y añade tres de integración con el cliente. Los XML Surefire recogen las 18 ejecuciones de las matrices. Sus filas cubren los 25 niveles Each-Use de las matrices y los 52 pares factibles: 16/16 en PW-S y 12/12 en PW-I, PW-M y PW-V. Ambos módulos superaron el control JaCoCo y generaron `target/jacoco.exec`, `target/site/jacoco/index.html`, `target/site/jacoco/jacoco.xml` y `target/reports/surefire.html`.

PMD CPD 3.26.0 localizó 38 líneas duplicadas únicas en dos vistas ajenas a CU09. La auditoría final expresa esos contadores sobre líneas físicas de Java de producción.

PlantUML 1.2025.10 validó y generó los ocho SVG del [diseño del cliente](../diagramas/CU09-diseno-cliente.puml).

## Auditoría final de CU09 cliente

La usuaria aportó la lista de 18 comprobaciones preliminares y describió tres capturas que quedan pendientes de incorporación a la Wiki. La descripción acredita los pasos 1 (acceso a CU09), 2 (listado de pruebas) y 8 (visualización DICOM sintética). Acredita parcialmente el 6 (se ven hallazgos y conclusiones, queda por enlazar el informe con su alta) y el 9 (se ven los controles de ajuste y zoom, queda por comprobar su funcionamiento y el redimensionamiento). Los pasos 3–5, 7 y 10–18 requieren confirmación adicional.

La usuaria confirmó posteriormente que terminó las comprobaciones manuales. Su confirmación es general y los resultados individuales siguen pendientes de confirmación. La tabla conserva los pasos ya acreditados y distingue los escenarios con confirmación parcial de aquellos que siguen pendientes por completo.

| Escenario | Estado con la información recibida |
| --- | --- |
| MAN-01 | Parcial. Acceso y listado acreditados. Falta entrar como R, comprobar que el listado solo contiene sus pruebas y seleccionar una para verificar el detalle correspondiente. |
| MAN-02 | Parcial. Consulta comunicada. Falta confirmar blancos, cancelación, alta válida y solo lectura. |
| MAN-03 | Parcial. Visualización comunicada. Falta confirmar incorporación, metadatos y correspondencia del patrón con el fixture. |
| MAN-04 | Parcial. Controles de zoom y ajuste acreditados. Falta abrir la imagen rectangular, comprobar su proporción al ajustar y redimensionar, llegar al 400 % y al 25 %, y volver a Ajustar. |
| MAN-05 | Pendiente. Falta confirmar identidad solicitante, ambas lecturas y altas deshabilitadas. |
| MAN-06 | Pendiente. Falta confirmar el médico sin pruebas y el refresco del listado vacío. |
| MAN-07 | Pendiente. Falta confirmar vuelta, reentrada, cierre y limpieza tras acceder con X. |
| MAN-08 | Pendiente. Falta confirmar reentrada con escritura retenida y efecto único tras liberar. |
| MAN-09 | Pendiente. Falta confirmar el mensaje, la continuidad de sesión y el refresco después del fallo del proveedor. |

Se añadieron dos regresiones. Una comprueba el reintento de un alta incierta tras salir, reentrar y recibir una lectura incompleta. La otra comprueba el orden temporal, las fechas visibles, el tooltip del identificador, la etiqueta de origen y el mnemónico de actualización.

Maven 3.10.0 usa Maven Resolver 2.0.24. Con la configuración habitual, el proveedor `file-lock` reintentó cinco veces la apertura del archivo de bloqueo de `jacoco-maven-plugin:0.8.16` en `.m2/repository/.locks`. El archivo existía y una apertura de escritura sin modificarlo devolvió `UnauthorizedAccessException`. El uso anterior de `noop` evitaba abrirlo desactivando los bloqueos nombrados. En la auditoría se usa solo para el proceso `rwlock-local` con `nameMapper=static`, que conserva la sincronización dentro de esa JVM. Los POM no requieren una solución para este permiso local.

El árbol de producción revisado contiene `dcm4che-imageio`, `dcm4che-core`, `dcm4che-image` y `dcm4che-dict` en 5.34.3, así como `slf4j-api` en 2.0.17, además del contrato compartido. En las fuentes públicas consultadas no se identificó un aviso aplicable a esas coordenadas y versiones. CISA distingue el producto de archivo `dcm4chee-arc-light`, mientras que CVE-2018-8088 identifica el artefacto `slf4j-ext`. La revisión se limita a avisos publicados y a los componentes resueltos en el cliente. [CISA ICSMA-26-288-02](https://www.cisa.gov/news-events/ics-medical-advisories/icsma-26-288-02) · [CVE-2018-8088](https://nvd.nist.gov/vuln/detail/CVE-2018-8088) · [Publicaciones de dcm4che](https://github.com/dcm4che/dcm4che/releases)

### Verificación y versionado

Las ejecuciones definitivas de `mvn -Djava.awt.headless=true clean verify` con Temurin 21.0.4 y Maven 3.10.0 dieron **BUILD SUCCESS** antes y después del versionado, con 900 pruebas de cliente y 1424 de servidor, 2324 en total, y cero fallos, errores u omisiones. Los 77 casos de CU09 cliente se repartieron entre 59 ejecuciones de controlador y 18 de visor. El servidor ejecutó 3 pruebas de integración cliente-servidor y conservó las 114 específicas de CU09 servidor.

| Ámbito | Líneas cubiertas / totales | Ramas cubiertas / totales |
| --- | ---: | ---: |
| Cliente | 4462 / 4748 (93,98 %) | 1537 / 1890 (81,32 %) |
| Servidor | 1919 / 2012 (95,38 %) | 899 / 1028 (87,45 %) |
| Reactor instrumentado | 6381 / 6760 (94,39 %) | 2436 / 2918 (83,48 %) |
| Fuentes nuevas de CU09 cliente | 609 / 678 (89,82 %) | 319 / 432 (73,84 %) |

Los contadores coinciden en ambas ejecuciones. Los dos módulos instrumentados cargaron `jacoco.exec` en `report` y `check`, generaron HTML y XML y superaron los umbrales de 75 % de líneas y 65 % de ramas. Surefire conserva sus XML y generó los informes HTML tras el versionado. Los 18 resultados de las filas Pairwise se encuentran en Surefire. La unión de las filas ejecutadas cubre 25/25 niveles Each-Use y 52/52 pares factibles: PW-S 16/16, PW-I 12/12, PW-M 12/12 y PW-V 12/12.

Una ejecución intermedia avisó de que el bytecode de CU09 había cambiado mientras se generaba el informe. Esa cobertura se descartó y las dos ejecuciones definitivas se hicieron con las fuentes estables. Las ejecuciones definitivas no emitieron avisos de compilación. SLF4J indicó que usa su implementación NOP al no encontrar proveedor y PMD CPD avisó de que faltan enlaces Source XRef.

| Módulo | Líneas duplicadas | Líneas físicas Java | Duplicación |
| --- | ---: | ---: | ---: |
| Cliente | 38 | 8780 | 0,433 % |
| Servidor | 0 | 5328 | 0 % |
| Contratos | 0 | 635 | 0 % |
| Total | 38 | 14743 | 0,258 % |

PMD CPD 3.26.0 usa aquí el criterio histórico de CU09 servidor: líneas duplicadas únicas divididas por las líneas físicas del Java de producción, incluidos blancos y comentarios. Se validaron y renderizaron nuevamente los ocho diagramas PlantUML.

El cliente y su dependencia `test` en servidor quedaron en `1.12.0-SNAPSHOT`. Servidor permanece en `1.6.0-SNAPSHOT`, contratos en `0.6.0-SNAPSHOT` y padre en `0.1.0-SNAPSHOT`.

### Contraste con la base del servidor

Se reconstruyó `a958783` en copias temporales mediante `clean verify` con JaCoCo 0.8.16. Tanto Temurin 21.0.4 como Oracle JDK 25.0.3 con `--release 21` dieron **1918/2012** líneas y **899/1028** ramas en servidor. Las 108 clases de producción de la reconstrucción con Temurin son idénticas a las actuales según SHA-256. Los árboles `servidor/src/main` y `contratos/src/main` también coinciden con la base.

Al comparar los XML de la base reconstruida y de la entrega solo cambia la línea 205 de `ComposicionCitasAdministrativas.java`: las nuevas pruebas de integración llaman a `ConInformesImagenes.sesiones()`. Pasa de tres instrucciones sin cubrir a tres cubiertas y el numerador sube a 1919. El denominador de 2012 permanece estable. La cifra histórica de 1926/2020 del [catálogo de servidor](CU09-casos-prueba.md) procede de una ejecución anterior al commit de la base. La captura histórica muestra siete líneas adicionales en configuración y una en integración respecto al XML actual. Al faltar el XML y las clases de esa ejecución, no se puede atribuir esa diferencia a archivos o líneas concretos.

### Procedimiento de MAN-08 y MAN-09 para contrastar sus resultados

- **MAN-08.** Iniciar la demostración, entrar como `DNI-M1` con `prueba` y seleccionar la prueba que empieza sin informe. Introducir `RETENIDA` e incorporar. Volver de inmediato al área médica y reentrar en CU09 con la misma sesión, antes de tres segundos. Comprobar el aviso de espera y que las altas siguen deshabilitadas. La liberación es automática al cumplirse los tres segundos desde que el proveedor empieza a leer. Seleccionar de nuevo la prueba tras la recarga y usar **Actualizar**. Comprobar que aparece una única imagen nueva, abrirla y registrar el aviso de espera y el listado final. Si la escritura terminó antes de reentrar, reiniciar la demostración y repetir el recorrido.
- **MAN-09.** Iniciar una instancia nueva de la demostración, entrar con las mismas credenciales y seleccionar la prueba sin informe. Introducir `FALLO` e incorporar. Comprobar el aviso de origen no disponible, que sigue abierta la sesión y que no se ha creado una imagen. Tras el primer fallo el proveedor se recupera automáticamente. Pulsar **Actualizar** y comprobar que el alta fallida sigue ausente. Seleccionar la prueba si procede y volver a introducir `FALLO` para incorporar explícitamente. Comprobar la aparición de una única imagen y abrirla. Capturar el aviso y el listado después de cada operación.
