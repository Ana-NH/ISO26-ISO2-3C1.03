# CU09 · Especificación técnica del servidor

RF09 · Issue #112 · Issue original #16 · Implementación local conforme a una propuesta pendiente de ratificación. Esta especificación acompaña a [los diagramas del servidor](CU09-diseno-servidor.puml) y al [catálogo de pruebas](../pruebas/CU09-casos-prueba.md).

## Alcance y autorización

Una realización registrada admite cero o un informe y cero o más imágenes. La incorporación de imágenes puede hacerse antes o después del informe. Consultar metadatos y descargar el DICOM aplican la misma política. Las operaciones de edición, borrado, versionado, notificación y visor quedan fuera de esta entrega.

| Principal autenticado | Crear informe | Consultar informe | Incorporar imagen | Listar y obtener imágenes |
|---|---|---|---|---|
| Médico realizador | Sí | Sí | Sí | Sí |
| Médico solicitante | Denegado | Sí | Denegado | Sí |
| Médico sin vínculo, otros roles o identidad no verificable | Denegado | Denegado | Denegado | Denegado |

Si una misma persona es solicitante y realizadora, se aplican los permisos de realizador. El adaptador admite la referencia opaca con `ServicioSesiones.admitirMedico` y resuelve el identificador profesional usando el DNI autenticado y el resolutor de CU10, siempre que represente el mismo identificador y registro profesional. Si el resolutor está indisponible o devuelve un valor ausente o inválido, se deniega. Ningún DTO de entrada transporta DNI, rol, autor o fecha.

**Comparabilidad profesional.** `SolicitudPruebaDiagnosticaAdaptador` obtiene el solicitante del puerto `IdentidadMedico`; `GestionRealizacionPruebasAdaptador` obtiene el realizador de `ResolutorIdentidadRealizacion` a partir del DNI de sesión y CU10 verifica el identificador del hueco asignado. El repositorio conserva cadenas y no acredita que ambos proveedores compartan un espacio de identidad. La composición de CU09 exige documentar y comprobar que CU06, las agendas, CU10 y CU09 usan el mismo registro profesional canónico, o un cruce acreditado que produzca la misma clave. En la primera integración se inyectará un único directorio sintético bajo control del servidor para todos esos orígenes. Comparar claves canónicas exactas, sin usar DNI, nombres, prefijos ni coincidencias aproximadas. Un registro previo cuyo origen o correspondencia no pueda acreditarse se excluye del listado y se deniega en acceso directo. La puesta en producción de esa composición queda supeditada a acreditar los proveedores y los datos previos.

La política obtiene la realización por `idPrueba` y su solicitud por `idSolicitud`. Exige referencias y datos presentes, solicitud realizada, coincidencia de paciente y código de tipo entre ambos registros e identificadores profesionales verificables. El médico realizador sale de la realización registrada por CU10 y el solicitante de la solicitud. El DNI del paciente procede de esos registros, cuya coincidencia es obligatoria. La baja o cambio de vigencia asistencial se decidirá con CU12. Una realización histórica sin referencias suficientes no permite acceso. Las referencias de imagen se buscan por el par `idPrueba` e `idImagen`. Solo tras autorizar se lee texto del informe, metadatos de imágenes o contenido.

La autorización ordinaria usa la semántica de admisión por operación de CU10. Una revocación previa a la admisión deniega la petición. Si ocurre después de la admisión de una operación ordinaria, esta puede terminar y la siguiente se deniega. En la incorporación se vuelve a comprobar sesión e identidad profesional al finalizar la E/S y se vuelve a comprobar el vínculo justo antes de publicar. Un cierre o caducidad observado en esa segunda admisión, o un identificador profesional distinto del inicial, impide la publicación. Una revocación posterior a esa admisión se aplica a la siguiente operación. Resolver identidad y adquirir monitores de persistencia son pasos separados. En lecturas, comprobar la relación y capturar la instantánea del recurso en el mismo tramo local. Devolver la instantánea después de liberar los monitores.

## Contrato compartido y dominio

Firmas propuestas para `GestionInformesImagenes`, en el módulo `contratos`. Se conserva el nombre candidato porque sigue el patrón de `GestionRealizacionPruebas` y describe las dos capacidades de RF09.

```java
public interface GestionInformesImagenes {
    List<PruebaParaInformeDto> consultarPruebas();
    InformeMedicoDto crearInforme(String idPrueba, DatosInformeMedicoDto datos);
    Optional<InformeMedicoDto> consultarInforme(String idPrueba);
    ImagenMedicaDto incorporarImagen(String idPrueba, DatosIncorporacionImagenDto datos);
    List<ImagenMedicaDto> listarImagenes(String idPrueba);
    ContenidoImagenDicomDto obtenerImagen(String idPrueba, String idImagen);
}

public record PruebaParaInformeDto(String idPrueba, LocalDateTime fechaRealizacion,
        ModalidadPruebaDto modalidad, boolean informeDisponible,
        boolean puedeCrear, boolean puedeConsultar) {}
public enum ModalidadPruebaDto {
    RADIOGRAFIA, ECOGRAFIA, MAMOGRAFIA, TAC, RESONANCIA_MAGNETICA
}
public record DatosInformeMedicoDto(String hallazgos, String conclusiones) {}
public record InformeMedicoDto(String idInforme, String idPrueba, String idAutor,
        Instant fechaCreacion, String hallazgos, String conclusiones) {}
public record DatosIncorporacionImagenDto(String referenciaOrigen) {}
public record ImagenMedicaDto(String idImagen, String idPrueba, String sopInstanceUid,
        long tamanoBytes, OrigenImagenDto origen, Instant fechaIncorporacion) {}
public enum OrigenImagenDto { PROVEEDOR_SINTETICO }

public final class ContenidoImagenDicomDto {
    public ContenidoImagenDicomDto(ImagenMedicaDto imagen, byte[] contenido);
    public ImagenMedicaDto imagen();
    public String tipoMedio();
    public byte[] contenido();
}
```

`tipoMedio()` devuelve `application/dicom`. El DTO binario copia al construir y al devolver los bytes. Las listas son inmutables. Las pruebas se ordenan por fecha descendente y, en empate, identificador ascendente; las imágenes por fecha ascendente e identificador ascendente. Los DTO con texto clínico deben tener una representación textual segura, sin hallazgos ni conclusiones. Los permisos del listado describen el vínculo en el momento de la consulta. `puedeCrear` conserva su sentido de autorización aunque ya haya un informe; para la interfaz se combina con `informeDisponible`. Ningún indicador sustituye la admisión y autorización de una petición posterior. No se incluyen DNI, nombres, identificadores profesionales ni texto clínico en el listado.

`InformeMedico` es inmutable. El servidor genera su identificador, fija el autor a la identidad admitida y obtiene la fecha de un `Clock`. Para cada campo, rechazar nulo y UTF-16 mal formado, convertir CRLF y CR a LF, aplicar `strip()` y rechazar vacío después de normalizar. Conservar espacios y saltos interiores, sin plegado de mayúsculas ni normalización Unicode adicional. El límite provisional es 4.096 puntos de código por campo tras normalizar, para acotar almacenamiento y comparación de dos bloques narrativos sin recortar texto ni contar caracteres suplementarios dos veces. El límite requiere validación clínica. Una entrada igual tras normalizar por el mismo autor devuelve el informe previo; cualquier otro intento sobre un informe existente da conflicto e impide sobrescritura, incluso con peticiones simultáneas. El identificador y el instante del ganador se conservan.

`ImagenMedica` registra identificador del servidor, `idPrueba`, procedencia, identidad de quien incorpora, fecha, UID de instancia SOP, tamaño y huella SHA-256. Referencia del proveedor, huella y clave local se mantienen en el servidor. La identidad de la prueba es la única asociación clínica persistida por CU09. Los metadatos y el contenido validado se publican juntos en la implementación inicial.

Se proponen errores de contrato mediante `ErrorInformesImagenes extends RuntimeException`, con `CodigoErrorInformesImagenes codigo()`. Códigos: `ACCESO_DENEGADO`, `ENTRADA_INVALIDA`, `CONFLICTO`, `LIMITE_SUPERADO`, `ORIGEN_NO_DISPONIBLE` y `FALLO_PERSISTENCIA`. Sesión inválida, prueba inexistente o ajena e imagen inexistente o de otra prueba devuelven el mismo acceso denegado. Tras autorizar, la ausencia de informe devuelve `Optional.empty()` y una prueba sin imágenes devuelve una lista vacía. Un flujo malformado o fuera del perfil devuelve `ENTRADA_INVALIDA`; la procedencia no acreditada devuelve `ACCESO_DENEGADO`. El adaptador traduce fallos internos a mensajes genéricos. Los mensajes, registros operativos y futuras trazas de CU19 excluyen texto clínico, bytes, DNI, referencia de sesión, rutas, referencias externas y causas técnicas enviadas al cliente.

## Responsabilidades e integración con CU10

- `GestionInformesImagenesAdaptador` autentica y traduce DTO y errores. `ServicioInformesImagenes` coordina operaciones y recibe un principal obtenido en servidor. `PoliticaAccesoInformesImagenes` decide con las evidencias del modelo y puede incorporar permisos de CU18 en el futuro.
- `RepositorioInformesMedicos` ofrece consulta e inserción condicional por `idPrueba`. `RepositorioImagenesMedicas` ofrece consulta por prueba e imagen y publicación condicional de metadatos y bytes. La implementación inicial de ambos es en memoria. `OrigenImagenesDicom` abastece contenido sintético mediante una referencia opaca vinculada a la prueba en la configuración del servidor. `ValidadorDicom` interpreta ese contenido antes de persistirlo.
- `ComposicionCitasAdministrativas.enMemoriaConInformesImagenes` crea un flujo nuevo con CU06 ligado a sesión, reutiliza `ConRealizacionPruebas` y entrega un `GestionInformesImagenes` por sesión. Comparte las instancias de sesiones, solicitudes y `RepositorioPruebasRealizadas`, cuyo monitor es el mismo que usa CU10. No habilita CU09 sobre composiciones previas con proveedores profesionales independientes. La operación aprobada por el resolutor se coteja con el directorio canónico para el DNI autenticado. El contrato de CU10, su factoría de registro y sus transiciones se conservan.
- Para el listado, añadir una lectura `List<PruebaRealizada> listarRealizaciones()` que devuelve una instantánea inmutable de los valores del mapa actual del repositorio de CU10. Los métodos actuales buscan por id, cita o paciente y carecen de enumeración por solicitante y realizador. El servicio cruza la instantánea con solicitudes y aplica la misma política por candidata; descarta las ajenas o incoherentes antes de leer disponibilidad. Una prueba con ambos vínculos aparece una vez. La consulta local usa una instantánea coherente bajo el orden de monitores acordado y no crea un repositorio de realizaciones ni un índice secundario persistente. El listado devuelve vacío para un médico admitido sin pruebas accesibles y falla de forma genérica ante una avería de persistencia.
- Los contratos no dependen de Swing, de dcm4che ni del modelo del servidor. El validador y el proveedor son sustituibles. La política clínica, la lectura de sesión, la ingestión DICOM y la persistencia cambian por motivos distintos, de acuerdo con D-0012, D-0013 y la separación de responsabilidades.

## Disponibilidad

La disponibilidad operativa es una **proyección del repositorio de informes**: existe un informe confirmado por `idPrueba` o no existe. En este ciclo, toda creación confirmada queda disponible. La consulta del informe y una futura operación interna de existencia para CU03 pueden leer ese mismo repositorio después de aplicar su propia autorización. No se publica un aviso ni se actualiza un booleano de CU10 al crear.

El constructor y `isInformeDisponible()` conservan su semántica histórica. La factoría `PruebaRealizada.registrar` sigue creando registros con el valor inicial `false`. El getter pasa a ser un dato de compatibilidad para los consumidores históricos. Una proyección nueva nunca interpreta ese getter como evidencia de un informe consultable. Los consumidores que necesiten la disponibilidad operativa, incluido CU03 en una integración posterior, deben usar la proyección.

Un histórico con `true` y sin informe persistido se considera **sin informe consultable en CU09**. Puede inventariarse como discrepancia de migración, sin fabricar contenido ni modificar el registro de CU10. Si el equipo exige cambiar la semántica del getter o preservar avisos históricos en CU03, será una migración explícita de los consumidores. Reemplazar la entidad bajo una transacción sería viable, pero duplicaría el estado y dejaría copias antiguas con resultados divergentes.

## Incorporación y recuperación DICOM

La primera entrega propone **incorporar por referencia de un proveedor sintético configurado en servidor**, validar y conservar el objeto Part 10 completo y devolver esos mismos bytes en una consulta autorizada. Las referencias de demostración se provisionan en el entorno de servidor con una asociación a `idPrueba` y una identidad sintética esperada. El cliente comunica una referencia como selector de una entrada conocida. No se interpreta como ruta, URL o permiso y no se sigue ninguna localización suministrada por el cliente o el fichero. El puerto entrega un flujo cerrable solo para referencias de la prueba, junto con la procedencia esperada de configuración. El servidor cierra ese flujo tanto en éxito como en fallo. Una referencia ausente del catálogo o asociada a otra prueba devuelve el mismo `ACCESO_DENEGADO`; un proveedor indisponible o una lectura que falla o agota su plazo devuelve `ORIGEN_NO_DISPONIBLE`.

| Elemento | Alcance propuesto |
|---|---|
| Metadatos | UID de instancia, tamaño, origen y fecha expuestos en el DTO. Los demás atributos se usan internamente según la validación. |
| Referencia externa | Identificador opaco del catálogo sintético. Se conserva para procedencia y reintentos, sin exponer direcciones de almacenamiento. |
| Contenido | Objeto DICOM completo con píxeles sintéticos. Se incorpora una instancia por llamada, y se devuelve íntegra como `application/dicom`. |
| Visualización | El contrato entrega contenido. El visor, renderizado de píxeles e integración cliente pertenecen a una fase posterior. |

**Perfil inicial propuesto.** Solo objetos DICOM Part 10, Secondary Capture Image Storage (`1.2.840.10008.5.1.4.1.1.7`), con Explicit VR Little Endian (`1.2.840.10008.1.2.1`). Exigir preámbulo, prefijo y File Meta Information válidos. `MediaStorageSOPClassUID` y `MediaStorageSOPInstanceUID` deben coincidir con los respectivos UID del dataset. `SOPInstanceUID`, `StudyInstanceUID` y `SeriesInstanceUID` son obligatorios, con sintaxis UID DICOM, hasta 64 caracteres excluido el relleno de codificación y componentes decimales sin ceros iniciales salvo el componente cero. La identidad externa se verifica contra una entrada acreditada de catálogo que enlaza `idPrueba`, proveedor, referencia opaca, identificador de paciente sintético y los tres UID esperados. El proveedor queda fijado por composición. Los campos leídos del fichero no crean ni cambian el vínculo.

Exigir `Rows` y `Columns` enteros de 1 a 2.048, `PhotometricInterpretation=MONOCHROME2`, `SamplesPerPixel=1`, `BitsAllocated=8`, `BitsStored=8`, `HighBit=7`, `PixelRepresentation=0`, y `NumberOfFrames` ausente o exactamente 1. `PixelData` debe estar presente, ser nativo de VR `OB` con longitud definida y contener exactamente `Rows × Columns` muestras, más un único byte cero de relleno cuando el producto sea impar. Calcular con tipo amplio, rechazar truncamientos, bytes sobrantes, fragmentos encapsulados y errores del parser. El límite de 2.048 permite hasta 4 MiB de píxeles por objeto. Solo se aceptan objetos de la colección sintética controlada. La validación del perfil no acredita validación completa de todos los IOD ni anonimización de datos clínicos reales. [DICOM PS3.10](https://dicom.nema.org/medical/dicom/2025a/output/html/part10.html) · [DICOM PS3.5](https://dicom.nema.org/medical/dicom/2026c/output/html/part05.html) · [DICOM PS3.4](https://dicom.nema.org/medical/dicom/2020a/output/html/part04.html)

**Límites provisionales aplicados.** Referencia ASCII opaca de 1 a 128 caracteres de `[A-Za-z0-9_-]`, 8 MiB (8.388.608 bytes) como máximo por objeto, 16 imágenes por prueba, 64 MiB (67.108.864 bytes) de contenido persistido por instancia y hasta dos incorporaciones simultáneas. La tercera petición que requiere E/S devuelve `LIMITE_SUPERADO` sin iniciar lectura. El plazo del proveedor se agota al alcanzar 5 s de tiempo monotónico. La lectura usa bloques fijos y solo lee un byte adicional para detectar exceso en un flujo sin tamaño anunciado. Las tareas canceladas conservan su plaza de lectura hasta salir del proveedor, aunque este ignore la interrupción. El parser acota a ocho niveles de anidación, 4.096 atributos o ítems y longitudes definidas dentro del objeto disponible. Cuotas y cantidad se comprueban de nuevo al publicar. Los objetos repetidos no consumen de nuevo cuota de bytes ni de imágenes; un alias nuevo sí consume cuota de referencias. El catálogo asigna cada referencia a una única prueba y fija un proveedor sintético por composición.

**Alternativas y dependencia.** Guardar una referencia con lectura remota en cada consulta ahorra memoria, pero acopla la disponibilidad al proveedor y complica la recuperación de una imagen ya incorporada. La carga directa de archivos amplía orígenes, superficie de entrada y controles de procedencia. La copia local validada tras una importación sintética permite probar incorporación y descarga, incluso con el proveedor fuera de servicio después de publicar. Para una integración posterior, un PACS simulado o un almacén externo pueden implementar puertos específicos. CU20 aporta configuración y estados de integración, mientras que su sincronización genérica no devuelve contenido clínico.

### Dependencia provisional dcm4che 5.34.3

- **Maven.** Un POM temporal resolvió el árbol con Maven 3.10.0 y Java 21.0.4. `org.dcm4che:dcm4che-core:5.34.3` trae `dcm4che-dict:5.34.3` y `slf4j-api:2.0.17`. Se verificó la descarga de los artefactos dcm4che desde `https://www.dcm4che.org/maven2`; SLF4J está en Central. El módulo futuro del visor, `dcm4che-imageio:5.34.3`, añade `dcm4che-image:5.34.3`. La prueba funcionó sin un proveedor de registro SLF4J, con el aviso y el comportamiento NOP esperados. [Release 5.34.3](https://github.com/dcm4che/dcm4che/releases/tag/5.34.3) · [POM padre](https://github.com/dcm4che/dcm4che/blob/5.34.3/pom.xml) · [POM de core](https://github.com/dcm4che/dcm4che/blob/5.34.3/dcm4che-core/pom.xml)
- **Ejecución aislada.** En Temurin 21.0.4, dcm4che escribió y leyó un objeto DICOM sintético de 510 bytes. `DicomImageReader` lo decodificó como `BufferedImage` de 2×2, conservó los cuatro valores de píxel y permitió crear un `ImageIcon` de Swing en modo *headless*. Para este perfil bastaron los módulos Java indicados, sin codecs nativos. Se comprobó la ruta de píxeles. La demostración no cubrió todas las validaciones del perfil, conformidad del IOD, límites o entradas corruptas.
- **Licencia y CI.** El POM padre publica tres alternativas de licencia: MPL 1.1, GPL 2.0 y LGPL 2.1 o posteriores. El POM de servidor declara provisionalmente solo `dcm4che-core:5.34.3` y el repositorio HTTPS oficial. La opción de licencia y sus obligaciones siguen pendientes de ratificación. Maven resolvió la dependencia y sus transitivas con caché local temporal vacía. El workflow actual usa Temurin 21 y `mvn -B verify` en Ubuntu. Queda por comprobar el acceso HTTPS desde el *runner*. [Licencias del POM padre](https://github.com/dcm4che/dcm4che/blob/5.34.3/pom.xml) · [Workflow Maven](../../.github/workflows/maven.yml)

El servidor usa `ValidadorDicomDcm4che` detrás de `ValidadorDicom`. Su lector acota metadatos y datos con la API de la biblioteca antes de comprobar el perfil. El cliente podrá evaluar `dcm4che-imageio` al diseñar el visor. Swing y los módulos de decodificación quedan fuera de las dependencias del servidor.

**Auditoría de dependencia, 06/12/2026.** La consulta a OSV de las coordenadas Maven y versiones exactas de `dcm4che-core`, `dcm4che-dict` y `slf4j-api` no devolvió avisos. Los cuatro avisos publicados por SySS sobre dcm4che identifican herramientas de línea de comandos ajenas al árbol de dependencias de CU09. El resultado se limita a avisos públicos consultados y al árbol resuelto localmente. SLF4J se distribuye bajo MIT. La elección de licencia de dcm4che sigue pendiente de ratificación. Quedan fuera de esta comprobación el acceso desde GitHub Actions, las alertas privadas del repositorio y una auditoría exhaustiva de la biblioteca. [Repositorio oficial de dcm4che](https://dcm4che.org/maven2/org/dcm4che/dcm4che-core/5.34.3/) · [OSV](https://osv.dev/) · [Avisos de SySS](https://www.syss.de/pentest-blog/mehrere-sicherheitsschwachstellen-in-dcm4che) · [Licencia de SLF4J](https://www.slf4j.org/license.html)

## Flujos, postcondiciones y errores

**Precondiciones comunes.** Sesión médica vigente, identidad profesional resoluble y prueba coherente con la solicitud. El acceso concreto se decide según la matriz. La estructura de la entrada se valida después de admitir la sesión. Las consultas y las escrituras vuelven a verificar la pertenencia de cada recurso a su prueba.

| Operación | Flujo principal y postcondición | Alternativas |
|---|---|---|
| Consultar pruebas | Admitir al médico, tomar la instantánea compartida, verificar las relaciones y proyectar los datos mínimos y la disponibilidad de las pruebas autorizadas. | Sesión o identidad no admitida da acceso denegado. Sin pruebas accesibles, lista vacía. Una candidata incoherente se omite; un fallo de lectura del almacén se devuelve como fallo de persistencia. |
| Crear informe | Autorizar al realizador. Validar y normalizar ambos campos. Asignar ID, autor y fecha en servidor. Insertar condicionalmente. Tras la confirmación el informe es consultable y la proyección indica disponibilidad. | Un reintento del mismo autor con campos normalizados iguales devuelve el informe previo con su ID y su fecha. Otro contenido da conflicto. Una validación fallida o escritura fallida no publica informe ni disponibilidad. |
| Consultar informe | Autorizar a solicitante o realizador. Leer por `idPrueba` y devolver un DTO inmutable. La consulta no modifica datos. | Informe ausente en una prueba autorizada devuelve vacío. Ante fallo de lectura del repositorio, devolver fallo de persistencia. |
| Incorporar imagen | Autorizar al realizador. Comprobar si la referencia ya fue incorporada. Abrir la entrada acotada del proveedor, validar identidad y DICOM y calcular huella. Readmitir sesión y revalidar vínculo. Publicar atómicamente metadatos y bytes. | Referencia indebida da acceso denegado. Indisponibilidad o plazo agotado da origen no disponible. El contenido inválido o los límites incumplidos se rechazan. Fallo de escritura deja la incorporación sin publicar. Una referencia ya confirmada e inmutable devuelve su ID, sin contactar de nuevo al proveedor. |
| Listar imágenes | Autorizar lectura y consultar exclusivamente metadatos de la prueba. | Lista vacía si no hay incorporaciones. Fallo de repositorio se distingue de una lista vacía. |
| Obtener imagen | Autorizar lectura, buscar por prueba e imagen y devolver una copia del DICOM persistido. | Una imagen ajena o ausente no revela si existe en otra prueba. Si fallan las lecturas locales, no se invoca el proveedor como alternativa. |

En un informe, unicidad e inserción son una operación indivisible. En imágenes, se comprueba unicidad de la referencia dentro de la prueba y del SOP Instance UID en el almacén. Dentro de la misma prueba, un UID existente con bytes idénticos devuelve el ID previo y vincula la referencia nueva de forma atómica. Para acotar estos índices se propone un máximo de 32 referencias confirmadas por prueba, incluidas las equivalentes. El mismo UID con otros bytes da conflicto dentro de la prueba. Una colisión de UID con otra prueba devuelve el error genérico de acceso. Si la misma referencia llega concurrentemente con contenido diferente, la discrepancia durante publicación da conflicto. El catálogo sintético debe tratar las referencias como inmutables.

El tramo atómico reutiliza el orden de CU10 cuando comparte monitores: solicitudes antes de realizaciones y después el repositorio CU09 correspondiente. CU09 no adquiere agendas o citas desde ese tramo. La publicación revisa el vínculo y las restricciones con los monitores pertinentes adquiridos. El puerto externo, el resolutor y el análisis DICOM operan fuera del tramo. La implementación en memoria publica una única entrada inmutable de imagen con bytes y metadatos, y actualiza sus índices como una sola operación lógica. Si se usan varios índices, ninguno es visible hasta completar la publicación y un fallo restaura el estado previo. Las copias para entregar contenido se hacen desde la instantánea inmutable, fuera de los monitores.

La futura publicación en un almacén externo requeriría preparar contenido fuera de la transacción, confirmar la referencia local bajo control de concurrencia y limpiar objetos huérfanos en fallo o reintento. Debe definirse antes de sustituir el almacén inicial. Ninguna conexión real forma parte de este diseño.

## Puntos de ratificación

Ratificar la matriz y los efectos de baja o revocación, la proyección para registros históricos y CU03, el perfil DICOM y sus límites, y la adopción y licencia de la biblioteca. Acreditar el directorio profesional antes de admitir datos ajenos al montaje sintético. Acordar con CU18 la fuente de permisos y con CU19 la identificación mínima de eventos de acceso sin registrar contenido.

[Análisis BCE y secuencias de RF09 · reconstrucción retrospectiva pendiente de revisión y aprobación](CU09-analisis-servidor.puml)
