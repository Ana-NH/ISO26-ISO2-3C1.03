# CU09 · Requisitos, análisis y diseño del cliente Swing

RF09 · Médico · Construcción, iteración 4 · Release objetivo `v0.4.0`. Rama `feature/CU09-cliente`, base `a95878318e9ca8832259504cd3939cc5d151185a`. Diseño propuesto para revisión humana. [Issue original #16](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/16) · [Issue servidor #112](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/112) · [PR servidor #113](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pull/113)

## Alcance y precedentes

RF09 permite al médico crear y consultar informes e imágenes de sus pacientes. Para esta interfaz, el único acceso a información clínica es `GestionInformesImagenes` ligado a una sesión de servidor. El servidor confía en su directorio profesional y verifica las relaciones. La interfaz se limita a las realizaciones devueltas por dicho contrato. El perfil DICOM y la política del servidor siguen sujetos a ratificación. [Diseño de servidor](CU09-diseno-servidor.md) · [Diagramas de servidor](CU09-diseno-servidor.puml) · [Catálogo de pruebas de servidor](../pruebas/CU09-casos-prueba.md)

| Referencia | Patrón reutilizable |
|---|---|
| CU01 · `ControladorCitasPaciente` | Tarjeta opcional, activación y desactivación, selección por identificador, contexto ligado a la instancia de sesión y descarte de respuestas antiguas. |
| CU07 · `ControladorSeguimientoPeriodico` | Tarjeta médica y alta asíncrona con bloqueo por identidad de sesión durante el envío. El retorno a la tarjeta no habilita una segunda escritura mientras sigue la primera. |
| CU10 · `ControladorRealizacionPruebas` | `registrarRealizacionPruebas` usa el registro común de tarjeta médica. El controlador separa el trabajo visible de los registros pendientes, usa `SwingWorker` y verifica la vigencia antes de aplicar resultados. Es el precedente principal para CU09. |

`AplicacionCliente.conCitasPaciente` ensambla MVC e inyecta un enlazador opcional `Function<String, GestionInformesImagenes>`. `ControladorAutenticacion` vincula el contrato al abrir la sesión médica fuera del EDT. `NavegadorAplicacion` registra **Informes e imágenes** con los callbacks comunes de activación, vuelta al área médica y cierre. El montaje de demostración e integración inyecta `ConInformesImagenes::informesImagenes` desde el ámbito de pruebas del servidor. El cliente de producción depende de `contratos` y la biblioteca de imagen.

## Componentes MVC

| Componente | Responsabilidad |
|---|---|
| `VistaInformesImagenes` | Tabla de pruebas, ficha de informe, formulario de alta, tabla de imágenes, selector de referencia y zona de estado. Presenta datos y emite eventos en el EDT. |
| `ControladorInformesImagenes` | Liga sesión, controla ciclo de vida, valida entradas locales, lanza operaciones, traduce errores, coordina refrescos y acepta únicamente resultados vigentes. |
| `EstadoInformesImagenes` | Mantiene instantáneas de DTO, selección por identificador, borrador efímero, estado de la ficha y operaciones pendientes. Solo se consulta o modifica desde el EDT. |
| `VisorImagenDicom` | Componente de presentación que pinta un `BufferedImage` ya decodificado. Gestiona ajuste y zoom conservando proporciones. |
| `DecodificadorImagenDicom` | Frontera de decodificación inyectable. El adaptador propuesto usa dcm4che ImageIO fuera del EDT y entrega el raster a la vista a través del controlador. |

La tabla de pruebas muestra identificador, fecha de realización, modalidad y disponibilidad. El informe muestra hallazgos y conclusiones y puede mostrar fecha y autor devueltos por el DTO. La tabla de imágenes muestra identificador, fecha, tamaño y origen. Se conserva el identificador de instancia como dato técnico, sin necesidad de mostrarlo. El formulario solo admite hallazgos y conclusiones. El campo de incorporación acepta una referencia de origen opaca, sin selector de archivos ni entrada de URL. El informe confirmado se presenta en solo lectura.

## Flujos y permisos

| Contexto | Comportamiento |
|---|---|
| Realizador, o médico con ambos vínculos | Puede consultar según `puedeConsultar`. Si `puedeCrear` es verdadero, puede incorporar imágenes y crear el informe cuando todavía no está disponible. Un informe previo no impide incorporar imágenes. |
| Solicitante | Puede consultar informe e imágenes. El formulario de creación y la incorporación quedan inhabilitados. |
| Médico sin pruebas accesibles | El listado vacío es un resultado válido. Se muestra «No hay pruebas accesibles» sin detalle ni acciones sobre una prueba. |
| Otros roles o ausencia de sesión | No se ofrece la tarjeta. El controlador vuelve a comprobar el contexto al activarse. |
| Sesión expirada o revocada | El servidor emite `ACCESO_DENEGADO`. Se limpian los datos y se aplica el tratamiento de acceso descrito en la sección siguiente. |

1. **Entrada y actualización.** Llamar a `consultarPruebas()` con el contrato autenticado. Conservar una selección durante **Actualizar** solo si el identificador vuelve en la lista autorizada. Releer su ficha con los permisos recién devueltos. La disponibilidad del listado es informativa y se reconcilia con el resultado real de `consultarInforme`. Un fallo de actualización no se presenta como lista vacía.
2. **Selección.** Limpiar informe, imagen, selección de imagen y borradores antes de consultar por el nuevo `idPrueba`. Con permiso de consulta, obtener `consultarInforme(idPrueba)` y `listarImagenes(idPrueba)`. Mantener estados parciales explícitos si una lectura falla técnicamente. `Optional.empty()` acredita ausencia de informe en una consulta autorizada.
3. **Creación.** **Crear informe** abre un diálogo con hallazgos y conclusiones. Cancelar o cerrar descarta el diálogo sin reservar ni llamar al contrato. Tras confirmar, volver a comprobar sesión, activación, selección, disponibilidad y reserva. Convertir CRLF y CR a LF, quitar blancos de los extremos con la semántica de `String.strip()`, conservar blancos interiores y rechazar campos vacíos, sustitutos UTF-16 aislados y más de 4.096 puntos de código normalizados por campo. Enviar `crearInforme(idPrueba, DatosInformeMedicoDto)`. El servidor valida de nuevo y establece autor, ID y fecha. Mostrar el informe devuelto y actualizar disponibilidad mediante una lectura. Ante conflicto, consultar el estado antes de permitir otro envío.
4. **Incorporación.** Enviar `incorporarImagen(idPrueba, DatosIncorporacionImagenDto)`. Validar la sintaxis ASCII `[A-Za-z0-9_-]{1,128}` sin reinterpretar la referencia. El servidor resuelve origen y contenido. Mostrar el éxito confirmado y releer las imágenes. Los reintentos deliberados conservan la semántica del servidor y no se lanzan automáticamente.
5. **Visualización.** Al pedir **Ver imagen**, pasar `idPrueba` e `idImagen` a `obtenerImagen`. Comprobar que los metadatos devueltos corresponden al par solicitado y decodificar. Renderizar solo mientras siguen vigentes sesión, activación y ambas selecciones.
6. **Salida.** **Volver** usa el área médica y desactiva la tarjeta. **Cerrar sesión** delega en la autenticación y navegación existentes. Ambas acciones invalidan el contexto visible y liberan las referencias de datos clínicos de CU09.

## Concurrencia, sesión y errores

- Los listeners, las transiciones de estado y el pintado se ejecutan en el EDT. Las invocaciones del contrato, descarga y decodificación ejecutan en segundo plano mediante `SwingWorker`. Las entradas se capturan en el EDT antes del envío. `done()` comprueba el contexto antes de actualizar la vista, incluso cuando el resultado es un error.
- Identificar cada trabajo por instancia de `SesionUsuario`, activación, operación y generación de selección. Para imágenes, incluir `idImagen` y su generación. Un cambio A→B→A también invalida el resultado pendiente de la primera A. Los trabajos anteriores no actualizan mensajes, permisos, sesión ni datos de la nueva vista. Las referencias a DTO, borradores y raster se descartan al cambiar de selección, salir o cerrar sesión. Una cancelación es cooperativa y no garantiza que el servidor revierta una operación ya admitida.
- Marcar la escritura como pendiente **antes** de lanzar el worker. Deshabilitar creación e incorporación para esa sesión hasta que la invocación haya terminado físicamente, incluso si se abandona y reactiva la tarjeta. Limitar a una lectura visible en vuelo por tarjeta y conservar solo la última intención de refresco o selección, sin cola de clics. El visor mantiene como máximo un trabajo binario y un raster visible. Resolver errores de lanzamiento liberando exclusivamente la reserva del trabajo correspondiente.
- Si una escritura ya confirmada va seguida de un fallo de refresco, conservar el resultado confirmado y ofrecer **Actualizar**. Si se desconoce el resultado por un fallo técnico, releer antes de un nuevo envío. Ninguna respuesta de otro contexto debe abrir diálogos ni saltar de tarjeta.
- Mantener la reserva por instancia de sesión aunque se abandone la tarjeta o se cambie de selección. La salida limpia el estado visible, mientras que la reserva conserva solo identidad de sesión y del trabajo. No cancelar el worker de escritura al salir. Liberar desde el EDT tras la terminación de la invocación o el fallo de lanzamiento, nunca por la mera notificación de cancelación. Si el usuario vuelve antes de esa terminación, abrir la tarjeta limpia con las escrituras deshabilitadas y diferir la primera consulta. Al terminar, solicitar **una lectura nueva** para la activación actual de la misma sesión, sin aplicar el DTO, error o diálogo de la activación anterior. Si vuelve después de terminar, la activación consulta normalmente. Si cambia la sesión, la terminación anterior solo libera su propia reserva y no dispara una lectura ni altera avisos de la nueva sesión.
- `ACCESO_DENEGADO` se usa para sesión o identidad no admitida y para recursos ajenos o inexistentes. Ante una denegación de detalle o escritura, limpiar el detalle y hacer una sola consulta de pruebas con el mismo contexto vigente. Si esta responde, reconstruir el listado sin revelar qué originó el rechazo. Si también deniega, terminar el acceso con el callback común de autenticación solo para la sesión vigente y solicitar que vuelva a iniciar sesión. Una avería en esa comprobación deja los datos clínicos en blanco y permite reintentar la consulta, sin diagnosticar caducidad. Ante denegación en la consulta global, aplicar directamente el cierre de acceso.

| Error del contrato o del visor | Respuesta de la interfaz |
|---|---|
| `ACCESO_DENEGADO` | Detalle: «No se puede acceder a este recurso». Cierre tras denegación global: «Se ha denegado el acceso. Vuelva a iniciar sesión». |
| `ENTRADA_INVALIDA` | «Revise los campos del informe» o «Revise la referencia o el formato de la imagen», según la operación. Señalar el campo cuando la comprobación local pueda identificarlo. |
| `CONFLICTO` | «Los datos han cambiado o el recurso ya existe. Se consultará su estado». Evitar sobrescrituras y nuevos envíos silenciosos. |
| `LIMITE_SUPERADO` | «Se ha alcanzado un límite para incorporar la imagen». Mantener solo el detalle vigente y permitir actualizar. |
| `ORIGEN_NO_DISPONIBLE` | «El origen de la imagen no está disponible. Inténtelo más tarde». Permitir reintento deliberado. |
| `FALLO_PERSISTENCIA` o fallo de recuperación | «No se pudo completar la operación. Actualice para comprobar el estado». Si la escritura ya se confirmó: «Operación guardada. No se pudo actualizar la vista». |
| Error local de decodificación | «No se pudo mostrar la imagen». Vaciar el visor, conservar el listado autorizado y permitir volver a consultar. |

El cliente no registra hallazgos, conclusiones, bytes DICOM, referencias de origen o sesión ni detalles de excepciones. El visor no ofrece exportación ni caché persistente de datos clínicos.

## Visualización DICOM

El visor cubre el perfil del servidor: Part 10, Secondary Capture Image Storage (`1.2.840.10008.5.1.4.1.1.7`), Explicit VR Little Endian (`1.2.840.10008.1.2.1`), MONOCHROME2 sin signo de 8 bits y un fotograma sin compresión. Usar `DicomImageReader` mediante ImageIO para decodificar el fotograma 0. Antes del raster, comprobar media type, tamaño y dimensiones con límites del perfil (8 MiB y hasta 2048 × 2048). Las comprobaciones de tipo y metadatos se harán con la biblioteca, evitando interpretar manualmente el binario. Usar `MemoryCacheImageInputStream` sobre los bytes recibidos, cerrar los flujos y liberar el lector con `dispose()`, también ante error. El trabajador entrega un único raster y deja de retener los bytes.

Comprobar el tamaño anunciado y la longitud obtenida antes de iniciar ImageIO. La copia defensiva del DTO se toma una vez fuera del EDT. Leer metadatos con la biblioteca y límites de entrada antes de `read(0)`, verificando sintaxis, clase, dimensiones y características de píxel del perfil. Calcular el producto de dimensiones con aritmética amplia y limitarlo a 4.194.304 píxeles. Liberar el lector y el flujo en todas las salidas. La vista solo mantiene el raster vigente. El montaje de cliente deberá comprobar el uso de memoria y los fallos de lectura con entradas sintéticas.

En Swing, dibujar el raster centrado con un factor uniforme. **Ajustar** usa el mínimo entre 100 %, ancho útil/ancho de imagen y alto útil/alto de imagen. Puede bajar del 25 % para que la imagen completa siga siendo visible en un área pequeña. Con área de tamaño cero, aplazar el cálculo y el pintado. El zoom manual usa pasos de **25 puntos porcentuales entre 25 % y 400 %**. Desde Ajustar, **+** o **−** selecciona el escalón válido inmediatamente superior o inferior, saturando en el extremo cuando no exista. **100 %** selecciona el modo manual 1:1, mientras que **Ajustar** vuelve al modo automático. Los límites permiten inspeccionar píxeles y acotan la superficie desplazable. Un `JScrollPane` permite recorrer la superficie ampliada. Redimensionar recalcula la escala solo en modo Ajustar y actualiza el área visible en modo manual. Una imagen nueva empieza en Ajustar. Pintar mediante una transformación sobre el raster original, sin generar otro raster por nivel de zoom.

El POM de cliente declara `org.dcm4che:dcm4che-imageio:5.34.3` y el repositorio HTTPS oficial que ya utiliza servidor. El árbol de Maven confirmó `dcm4che-core`, `dcm4che-image` y `dcm4che-dict` en 5.34.3, así como `slf4j-api:2.0.17`. El perfil sin compresión se verificó sin códecs nativos. La configuración y la licencia quedan pendientes de ratificación. [POM de ImageIO 5.34.3](https://www.dcm4che.org/maven2/org/dcm4che/dcm4che-imageio/5.34.3/dcm4che-imageio-5.34.3.pom) · [POM de dcm4che 5.34.3](https://github.com/dcm4che/dcm4che/blob/5.34.3/pom.xml)

El POM padre de dcm4che en la caché Maven declara MPL 1.1 o posterior, GPL 2 o posterior y LGPL 2.1 o posterior. El árbol confirma que solo se incorporó la API de SLF4J. Durante la verificación, esta seleccionó su implementación NOP al detectar que el classpath no contiene un proveedor.

La implementación valida atributos con `DicomInputStream`, limitando longitudes, profundidad y número de atributos antes de delegar su lectura. Obtiene las muestras con `DicomImageReader.readRaster(0, null)` y las transfiere a un raster de visualización de 8 bits. Los recursos de lectura tienen alcance local a una decodificación. El DTO actual devuelve una copia del contenido; el cliente comprueba el límite anunciado antes de pedirla y valida su longitud antes de parsear. El servicio real también acota el objeto antes de construir el DTO.

## Entrega prevista y decisiones

- Versionado candidato tras implementar y verificar el cliente: `1.12.0-SNAPSHOT`. Base actual de cliente `1.11.0-SNAPSHOT`, contratos `0.6.0-SNAPSHOT`, servidor `1.6.0-SNAPSHOT` y padre `0.1.0-SNAPSHOT`. No se aplican cambios de versión en esta fase.
- Ratificar biblioteca, licencia y configuración Maven de cliente. Ratificar los escalones de zoom, el flujo de denegación y el alcance clínico provisional heredado.
- El catálogo identifica qué se verifica automáticamente y qué queda pendiente del recorrido Swing interactivo.

## Demostración local

Con JDK 21, tras compilar el reactor, ejecutar desde la raíz en PowerShell. Este montaje usa los JAR DICOM disponibles en el repositorio local por defecto. Si Maven usa otro repositorio local, ajustar `$repoCu09`.

```powershell
mvn -DskipTests test-compile
$repoCu09 = Join-Path $env:USERPROFILE '.m2/repository'
$jarsCu09 = @('core', 'dict', 'image', 'imageio') | ForEach-Object {
    Join-Path $repoCu09 "org/dcm4che/dcm4che-$_/5.34.3/dcm4che-$_-5.34.3.jar"
}
$jarsCu09 += Join-Path $repoCu09 'org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar'
$rutaCu09 = @('servidor/target/test-classes', 'servidor/target/classes',
    'cliente/target/classes', 'contratos/target/classes') + $jarsCu09
java '-Djava.awt.headless=false' -cp ($rutaCu09 -join ';') es.uclm.esi.iso2.servicio.DemoInformesImagenesCu09
```

Credenciales sintéticas con contraseña común `prueba`: `DNI-M1` realiza las pruebas, `DNI-M2` las solicita, `DNI-M3` carece de acceso y `ADM` comprueba la ausencia de la tarjeta para otro rol. La prueba sin informe admite `RECTANGULAR`, `RETENIDA` (el origen demora tres segundos) y `FALLO` (la primera lectura del origen falla y la siguiente se recupera). La prueba con informe contiene una imagen cuadrada ya incorporada. Ambas imágenes de demostración tienen cuatro cuadrantes con intensidades 0, 64, 128 y 255. Los nueve recorridos interactivos quedan pendientes de ejecución.

## Ajustes de la auditoría final

Las tablas dan más espacio a los identificadores y muestran el identificador íntegro al situar el puntero sobre su celda. Las fechas se presentan en formato `dd/MM/aaaa HH:mm`. Los instantes de incorporación se convierten a la zona Europe/Madrid y la ordenación utiliza el valor temporal, independiente del formato. El origen muestra «Proveedor sintético». El visor recibe la mayor parte del espacio al redimensionar. Las pestañas y acciones principales tienen mnemónicos y los campos conservan la navegación con Tab y Mayús+Tab.

La reconciliación de un alta incierta conserva una marca por sesión y prueba incluso al salir de la tarjeta. Una lectura incompleta deja el alta bloqueada para esa prueba. Una lectura completa permite un reintento deliberado. Una respuesta de otra sesión nunca desbloquea ni actualiza la sesión vigente.

## Línea base anterior a la implementación

`mvn -Djava.awt.headless=true clean verify` terminó con **BUILD SUCCESS** sobre `a958783`, con Maven 3.10.0 y Temurin 21.0.4. Surefire registró **823 pruebas en cliente** y **1421 en servidor**, incluidas 114 de CU09 servidor. Total **2244**, con cero fallos, errores u omisiones. Los controles JaCoCo de cliente y servidor se superaron. La ejecución corresponde a la línea base anterior a la implementación del cliente.

PlantUML 1.2025.10 validó y renderizó ocho diagramas en SVG, incluido el boceto de la tarjeta médica. [Diagramas MVC, flujos, estados y boceto](CU09-diseno-cliente.puml) · [Diseño de pruebas del cliente](../pruebas/CU09-casos-prueba-cliente.md)

[Análisis BCE y secuencias de RF09 · reconstrucción retrospectiva pendiente de revisión y aprobación](CU09-analisis-cliente.puml)
