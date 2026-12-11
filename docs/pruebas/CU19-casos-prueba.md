# CU19 · RF19 · Diseño de pruebas de servidor y contratos

**Issue #157 · Construcción · Iteración 6 · Rama feature/CU19-servidor · Java 21 · Estado: propuesto para revisión humana.**

## 1. Referencias, alcance y aceptación

La revisión parte del árbol limpio en `32c7dbf837e22a6f977fbf94c79750ee2a970f6f`. Sus cuatro commits son `32c7dbf` (integración clínica), `e5a7c57` (seguridad), `a9e6faf` (núcleo) y `36ecd42` (diseño). La última regresión comunicada tuvo **1.633 ejecuciones de cliente y 2.534 de servidor, 4.167 en total, con cero fallos, errores u omisiones**. Esa referencia corresponde a la suite existente. CU19 permanece pendiente de validación específica.

- [DECISIONS.md](../../DECISIONS.md), principalmente D-005, D-0012, D-0013 y el estado de D-0014; [diseño CU19](../diagramas/CU19-diseno-servidor.md), [PlantUML](../diagramas/CU19-diseno-servidor.puml) y [criterios de la issue #157](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/157). RF19 y el montaje optativo delimitan la aceptación.
- [CU07](CU07-casos-prueba.md), [CU09](CU09-casos-prueba.md), [CU18](CU18-casos-prueba.md), [guía de verificación manual de CU18](CU18-guia-verificacion-manual.md), [POM raíz](../../pom.xml), POM de módulos y [README](../../README.md). No se localizó una guía general de trabajo del equipo independiente en el espacio revisado. Se siguen las convenciones de los catálogos existentes y de `FixtureCu18`, `MontajeCu18`, `ContratosCu18Test`, `ServicioSeguimientoPeriodicoTest`, `ProgramadorSeguimientoPeriodicoTest` e `InformesImagenesCu09Test`.
- El oráculo se contrasta con la implementación de contratos, modelo, repositorio, servicio, autorización y composición. Las expectativas se escriben desde el diseño, sin derivarlas del enum, del catálogo o del resultado que se está comprobando.

Alcance de prueba: las 22 operaciones de la matriz, el repositorio en memoria, las fronteras protegidas y los dos montajes del servidor. Cliente CU19, transporte, almacenamiento duradero, retención y composición ejecutable del producto corresponden a otros ámbitos. [Issue #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106)

## 2. Técnicas, convenciones y oráculos

- **Equivalencia y valores límite** para forma, secuencias, expiración e identificadores; combinaciones exhaustivas solo para dominios pequeños con significado. La procedencia se comprueba en integración con un actor u objeto real y datos centinela, con independencia de que la forma del texto sea válida.
- **Decisión** para precedencia y cortocircuito en admisión, lectura y anexado. **Transiciones** para renovación, revocación, publicaciones y recuperación de ocurrencias. **Caja blanca** para desbordamiento de secuencia, cobertura real del despacho y ramas que no se alcanzan por contrato. Las excepciones fatales se usan únicamente como marcador sintético si se verifica el límite de captura; no se provoca un fallo fatal real.
- **Integración** con servicios, autorización, adaptadores y repositorios reales. **Inyección de fallos** en reloj, almacén, SSO, catálogo y origen DICOM cuando la frontera de infraestructura es el objeto. **Concurrencia** con eventos de sincronización, resultados de negocio y estados almacenados independientes de los contadores de llamadas.
- **Each-Use dirigido** para cada operación autorizada (O-01 a O-22), desenlaces y niveles enumerados en las tablas de modelo y acceso. **Pairwise acotado** en PW-01 para desacoplamiento posconfirmación. No se combinan parámetros clínicos ya cubiertos por CU07/CU09 que resulten indistinguibles para la auditoría.

Cada fila tiene un ID de caso y un método propuesto en la clase del grupo. La última columna indica invocaciones JUnit previstas y sus variantes. Cada variante usa un montaje fresco, salvo secuencias expresamente descritas. Una secuencia, un lote concurrente o una llamada seguida de un sondeo cuentan como una invocación. Las invocaciones parametrizadas se nombrarán con ID y sufijo mediante `@ParameterizedTest`, `@MethodSource` o `@EnumSource` si la expectativa de los valores se declara de forma independiente. Las invocaciones unitarias se implementarán con `@Test`; las filas asíncronas se automatizarán igualmente con JUnit.

**Notación de oráculo.** `U(A01/M01/P01)` indica origen USUARIO, ID opaco y rol acreditados de esa cuenta; `S`, SISTEMA con campos de actor nulos; `?`, DESCONOCIDO con campos de actor nulos. El rol siempre corresponde a la decisión original. `E/N/R/F` son EXITO, SIN_CAMBIO, RECHAZO y FALLO; `C/Z/I/A` son CONFIRMADO, SIN_EFECTO, INCIERTO y NO_APLICA. `∅` significa ausencia; `—` indica que la dimensión no aplica. Un evento citado sin motivo, identificador o relacionado los tiene nulos. `1 intento/0` distingue una llamada al registrador o al almacén fallido de cero eventos confirmados; cuando falla la preparación, el almacén recibe cero invocaciones de anexado. Los eventos se comparan por DTO completo y por campos explícitos, incluido el instante fijado por `Clock relojAuditoria`. No se exige que el orden de anexado reproduzca el orden de confirmación de negocios concurrentes.

Todos los casos están asociados a **RF19**. Las abreviaturas `RN-xx`, `CA-xx` y `P1–P8` apuntan a las reglas, aceptación y vistas del [diseño CU19](../diagramas/CU19-diseno-servidor.md). La matriz de [§9](#9-trazabilidad-de-reglas-criterios-y-flujos) asigna trazabilidad por ID y las cabeceras de grupo asignan las clases y técnicas comunes a cada fila. Un resultado negativo esperado forma parte del oráculo; no se considera fallo de la futura suite.

## 3. Preparación común, puntos de inyección y protocolo

### 3.1. Montajes internos

- **Seguridad y consulta, paquete `es.uclm.esi.iso2.servicio`.** Reutilizar la semilla y las expectativas independientes de CU18 en lo compatible. Usar `EstadoSeguridadEnMemoria`, `RepositorioPrivilegiosEnMemoria`, `AutenticacionSSOService` y `ServicioSesiones` reales. El constructor interno de sesiones permite reloj de sesión, fuente monotónica, duraciones y auditoría controlables. Vincular `GestionAuditoriaAdaptador.vincular` a un `DespachoProtegido` real y cerrarlo. Para catálogo y rutas usar las fábricas reales además de esta unidad de ensamblaje. SSO sintético por tabla, A01 y A02 para administración y control, P01/P02 para titularidad, M01 para clínica y T01 para rol administrativo.
- **Administrador sin permiso.** Crear instantánea inicial a partir de la semilla legítima. Copiar solamente el perfil de ADMINISTRADOR, retirar `CU19_AUDITAR_ACCESOS` y preparar la instantánea mediante el repositorio interno como hace `MontajeCu18` con permisos esenciales. Conservar su rol, revision inicial y los dos esenciales. Construir un estado nuevo con esa instantánea y vincular la ruta real. Abrir la sesión por SSO. Este escenario no usa ni añade una mutación pública del perfil.
- **Tres relojes.** Clínico mutable en la zona del escenario, reloj de auditoría fijo o con fallo de un solo uso, reloj de sesión y fuente monotónica independientes. Las pruebas de expiración avanzan solo el origen monotónico. La vida absoluta se aísla manteniendo actividad antes de vencer la inactividad. Para comprobar ausencia de renovación, usar el vencimiento original y un sondeo legítimo con permiso vacío en el arnés de servicio. No usar la propia consulta denegada como prueba de vigencia. Para renovación fallida, el reloj de sesión falla tras la evaluación; la fuente monotónica válida permite retener el actor original. Para admisión fallida antes de evaluación, armar el fallo del origen monotónico después de abrir la sesión.
- **Auditoría.** Adaptador de prueba de `RepositorioEventosAuditoria` que delega en el almacén real en los caminos sanos y ofrece contadores, orden de llamadas y fallos de lectura/anexado de un solo uso. Conservar el acceso al almacén delegado para fijar línea base sin incrementar contadores ni registrar una consulta. Para respuesta incoherente devolver `EventoAuditoria` con otro hecho válido y, para fallo de proyección, devolver una lista mutable de prueba con un elemento nulo. Con un reloj programable o un proveedor dirigido provocar un fallo de preparación sin tocar el repositorio. Consultar `ServicioAuditoria.estado()` desde paquete servicio.
- **Negocio e infraestructura.** Usar repositorios reales en memoria. Para fallos técnicos construir servicios reales con una subclase del almacén habilitada para fallar en un punto concreto y delegar en `super` cuando corresponda, como en CU07/CU09. Un fallo lanzado por `guardar` tras entrar en el puerto se considera de efecto incierto para la frontera, aunque la fixture pueda distinguir si hubo escritura. Conservar y comparar el contenido observado con una consulta independiente.

### 3.2. Preparación clínica H1

Proponer `FixtureClinicaCu19` en `es.uclm.esi.iso2.configuracion`. Usar la variante de paquete `ComposicionCitasAdministrativas.enMemoriaConAuditoria(..., repositorio, preparacion)`. La semilla y `DirectorioMedicoCu09` asignan el login de M01 a la misma clave profesional. Mantener el programador detenido mientras se prepara:

1. Dar de alta por `administrativa.pacientes()` al paciente de la prueba y, para titularidad, al paciente testigo. Habilitar dos huecos separados mediante `administrativa.agendas()`. Elegir un tipo de prueba presente y un reloj que permita realizar con el primer hueco ya iniciado.
2. Abrir M01 mediante `GestionSesiones` y prescribir para el día actual mediante la función `prescripciones` recibida por `PreparacionClinica`. Obtener la solicitud de la primera ocurrencia por `consultarSolicitudesPendientes(dni)`. Comprobar el vínculo determinista con el plan y asignar por `administrativa.citas().asignarCita`. Repetir con otro plan/hueco para dejar una segunda cita programada. Para titularidad, preparar en una variante un tercer hueco y cita del otro paciente por el mismo recorrido.
3. Obtener cita, hueco y fecha observados mediante `realizaciones.apply(refM01).consultarCitas(fecha)` y llamar a `registrarRealizacion` sobre la primera cita. Guardar solo la información de fixture necesaria para usar su `idPrueba`; la segunda cita sigue modificable.
4. Si el caso necesita informe o imagen previos, provisionarlos por el contrato de CU09 abierto desde la fachada. Para una imagen, asociar el `idPrueba` real al catálogo sintético y usar el mismo DICOM Part 10 y origen controlado en el alta y lectura. Reusar las referencias y la construcción sintética de `DemoInformesImagenesCu09` y `InformesImagenesCu09Test` donde su visibilidad lo permita. Sus helpers privados o de paquete se adaptarán en una fixture de prueba nueva siguiendo los mismos datos, sin cambiar pruebas anteriores ni importar datos clínicos de otro flujo. No inicializar el flujo por la fábrica histórica de CU09.
5. Tras preparar también las sesiones de la acción, registrar `base = última secuencia o 0` en el almacén delegado. Comparar únicamente eventos posteriores a `base`, con aserción de número y orden donde proceda. Una consulta pública de verificación genera un evento propio; registrar el corte antes de ella y comprobarlo por separado. El acceso a los contratos auxiliares pertenece exclusivamente a la fixture.

Solo los escenarios programados llaman a `iniciar()`. Cerrar mediante `try-with-resources`, detener ejecutores y liberar latches en `finally`. Para el tiempo de clínica usar las zonas y DTO del flujo real. La fixture clínica y los montajes especializados de fallos comparten configuraciones sintéticas, no instancias de datos mutables. En fallos que requieren constructor de paquete ajeno a H1, preparar el mismo recorrido con adaptadores reales en el arnés de servicio. Esta variante sirve para inyección dirigida, no sustituye la aceptación por la fachada.

### 3.3. Sincronización reproducible

Coordinar con `CountDownLatch`, `CyclicBarrier` o `Future`. Espera máxima de 5 s por puerta y 15 s por caso concurrente, con presupuesto ampliable solo si el CI demuestra que es necesario. Medir progreso por la fase observada, no por el tiempo transcurrido. Liberar todas las puertas incluso ante fallo, cerrar programador y terminar el ejecutor. Usar timeouts no preventivos alrededor de recursos que deban cerrarse en el hilo propietario. En CU09, bloquear el proveedor o la lectura antes de devolver los bytes; en CU18 y auditoría, bloquear una sola escritura por hecho/operación; en CU07, alinear los hilos antes de entrar al monitor de solicitudes. No exigir un orden entre hilos sin una relación explícita de precedencia.

## 4. Contratos y modelo

**CT** → `ContratosCu19Test`, paquete `es.uclm.esi.iso2.servicio` en el módulo servidor. **MO** → `ModeloAuditoriaCu19Test`, paquete `es.uclm.esi.iso2.modelo`. CT emplea caja blanca de firmas y equivalencia; MO añade límites, tablas de decisión y Each-Use. Se parte de valores válidos y se modifica una dimensión por vez excepto las matrices explícitas. La columna «oráculo» recoge resultado, evento y estado final. La construcción de un record aislado nunca publica eventos.

| ID / método | Objetivo, entrada y procedimiento | Oráculo y estado final | JUnit previstas |
|---|---|---|---:|
| CT-01 `contratoSoloLectura` | Reflejar `GestionAuditoria`, `RegistradorAuditoria`, `EstadoAuditoria` y `ServicioAuditoria`. | La consulta es la única operación del contrato, devuelve `List<EventoAuditoriaDto>` y declara `ErrorAuditoria`. Diagnóstico de paquete con dos componentes long en el orden del diseño; registrar interfaz sellada con único permitido `ServicioAuditoria` y `Supplier<HechoAuditoria> → boolean`. Ninguna escritura ni diagnóstico en la consulta. | 1 |
| CT-02 `proyeccionInmutable` | Reflejar componentes canónicos, tipos y constructores de DTO, Hecho y Evento. Construir dos valores a partir de los datos del diseño y comprobar igualdad, accesores y ausencia de setters y campos sensibles. | DTO con los 12 componentes del diseño y tipos inmutables, Hecho con 11, Evento con secuencia y hecho. La lista se prueba en RS-01 y Q-01. | 1 |
| CT-03 `codigosSeguros` | Crear `ErrorAuditoria` con los cuatro códigos declarados y una vez con nulo. | Código y mensaje exactos, causa nula, nulo rechazado. No se incorpora texto de proveedor. | 5 = 4+1 |
| CT-04 `enumsExactos` | Comparar separadamente `OperacionAuditoria`, `OrigenAuditoria`, `TipoObjetoAuditoria`, `ResultadoAuditoria`, `CertezaEfectoAuditoria`, `MotivoAuditoria` y `CodigoErrorAuditoria` con listas literales del diseño. | Valores y orden exactos, 22 operaciones. `Rol` sigue siendo el enum original de cuatro roles sin SISTEMA. | 7 |
| MO-01 `secuenciaPositiva` | Construir DTO y Evento por separado con -1, 0, 1 y `Long.MAX_VALUE`. | Los dos primeros rechazan; los otros conservan exactamente la secuencia. | 8 = 2×4 |
| MO-02 `componentesObligatorios` | Anular individualmente instante, operación, origen, tipo, resultado, certeza en Hecho y DTO; luego anular el hecho de Evento. | Rechazo de cada constructor. Los campos opcionales se prueban mediante MO-04/07/08. | 13 = 2×6+1 |
| MO-03 `origenYActor` | En Hecho probar USUARIO con par válido, sin ID y sin rol; DESCONOCIDO sin par, con ID, con rol; SISTEMA en emisión sin par, con ID, con rol; en emisión con origen USUARIO y en consulta con origen SISTEMA. En DTO repetir las primeras nueve entradas con operación permitida. | Solo los pares coherentes son aceptados. La exclusividad de la emisión se comprueba en Hecho; DTO verifica forma de intercambio. | 20 = 11+9 |
| MO-04 `limitesDelIdentificador` | En Hecho recorrer ID de actor, objeto permitido e ID relacionado de emisión. Para cada posición probar longitud 0, 1, 127, 128, 129 y textos con espacio, dos puntos, letra no ASCII, salto de línea y caracteres válidos `A0._-`. | Aceptar longitudes 1/127/128 y conjunto válido; rechazar las demás muestras. Validez sintáctica no demuestra identidad ni procedencia. | 30 = 3×10 |
| MO-05 `resultadoYCerteza` | Cruzar los cuatro resultados con las cuatro certezas en un hecho base sin ID de objeto dependiente del resultado. | Admitir E:C/A; N:Z; R:Z/A; F:Z/I/A, con rechazo del complemento. La certeza específica por operación se prueba en integración. La pareja N/Z ya forma parte de este cruce y se verifica para CU09 en IM-07 bajo D-02. | 16 = 4×4 |
| MO-06 `tipoPorOperacion` | Para cada una de las 22 operaciones construir el tipo explícito de [§7](#7-matriz-de-integración-de-las-22-operaciones) y repetición con tipo deliberadamente distinto; origen SISTEMA para emisión y USUARIO para el resto. | Solo el tipo correcto se acepta. Comparar exactamente el tipo de la matriz, sin leer un mapa productivo. | 44 = 22×2 |
| MO-07 `metadatosPorResultado` | (a) Cada fila O de [§7](#7-matriz-de-integración-de-las-22-operaciones) con ID ausente, (b) diez filas que permiten un ID de objeto en éxito (O-10 a O-15, O-17 a O-19 y O-21) con ID acreditable como dato sintético; (c) esas mismas diez con RECHAZO e ID, (d) 12 filas restantes con éxito e ID, (e) las tres mutaciones CU18 en SIN_CAMBIO con ID y en FALLO con ID, (f) bajo D-02, CU09_CREAR_INFORME con ID de informe acreditado en SIN_CAMBIO y en FALLO. | Nulo es lícito en todas. Aceptar solo el ID presente autorizado por operación/resultado. Comparar `rol:permiso` con valores explícitos. Bajo D-02, admitir N/Z del informe con ID válido y rechazar F/I con ese mismo ID. El rechazo con ID ya está cubierto por (c). | 62 = 22+10+10+12+6+2 |
| MO-08 `relacionYPrivilegios` | Relacionado en emisión exitosa y fallida y en dos operaciones ajenas (consulta CU19 y alta CU07); perfil con rol válido/desconocido/minúsculas; permiso con par válido, rol inválido, permiso inválido, separador omitido y separador duplicado. | Relacionado aceptado solo en emisión; perfiles y pares admiten nombres de enums reales. La aptitud para asignar el permiso corresponde a CU18. | 12 = 4+3+5 |

## 5. Repositorio y servicio

**RS** → `ServicioAuditoriaCu19Test`, paquete `es.uclm.esi.iso2.servicio`. Cuando se requiera inspección de la secuencia privada, usar el campo `ultimaSecuencia` únicamente como costura de caja blanca y documentar su fallo explícito al renombrarse. Usar almacenes frescos y las fronteras de [§3](#3-preparación-común-puntos-de-inyección-y-protocolo). Un caso que observa contador comprueba antes/después, incluyendo el otro contador intacto.

| ID / método | Precondición, entrada y procedimiento | Oráculo de negocio, registro y estado final | JUnit previstas |
|---|---|---|---:|
| RS-01 `instantaneasIndependientes` | Dos repositorios frescos. Leer vacío, anexar A/B, guardar snapshot intermedio, anexar C y probar operaciones mutadoras sobre las listas; anexo independiente en la otra instancia. | Secuencias 1–3 y segundo almacén empieza en 1; copias ordenadas e inmutables incluso tras nuevas escrituras. La proyección de `ServicioAuditoria.instantanea` conserva el orden. | 1 |
| RS-02 `secuenciaDeFalloYDesbordamiento` | Variante ordinaria: anexar hecho nulo entre A y B. Variante límite: preparar contador único a MAX−1, anexar el último y repetir. | Nulo rechaza y B recibe secuencia 2. En límite, último positivo MAX, el siguiente intento falla con `ArithmeticException` sin publicar, consumir ni reciclar. | 2 |
| RS-03 `anexadosConcurrentes` | Ocho escritores por barrera y una lectura durante el lote, todos con hechos distintos y sin MO inválido. | Todas las secuencias 1–8 exactamente una vez, correspondencia hecho/confirmación y snapshot intermedio prefijo coherente e inmutable; sin exigir orden entre hilos. | 1 |
| RS-04 `preparacionUnaVez` | `registrar` con proveedor testigo que devuelve hecho, devuelve nulo, lanza, usa reloj que lanza o construye un hecho inválido. | Éxito con una evaluación y un anexo para el primer nivel. En los otros cuatro, false, una evaluación, cero anexos, +1 fallosAnexado, lectura intacta. No hay reintento ni propagación ordinaria. | 5 |
| RS-05 `confirmacionDelRepositorio` | Proveedor válido; inyectar excepción de anexado, respuesta nula y respuesta válida de otro hecho. | false en los tres casos, exactamente una llamada sin publicación de prueba y +1 fallosAnexado. | 3 |
| RS-06 `lecturaYProyeccionFallidas` | Repositorio que lanza en lectura, retorna lista nula o retorna lista con elemento nulo. | Código LECTURA_NO_DISPONIBLE sin causa ni datos; una lectura, cero anexos, +1 fallosLectura. | 3 |
| RS-07 `diagnosticoYLimiteDeCaptura` | Nuevo servicio vacío; secuencia de un fallo de cada contador y éxito posterior; otra variante usa `AssertionError` sintético en el proveedor. | Diagnóstico inicial 0/0, después 1/1 aun tras éxito; la variante de Error propaga el marcador y no incrementa diagnósticos ni publica hechos. | 2 |

## 6. Autorización y consulta CU19

**AU/Q** → `ConsultaAuditoriaCu19Test`, paquete `es.uclm.esi.iso2.servicio`. Tabla de decisión con prioridad vigencia/identidad → rol → permiso → renovación → lectura → registro → entrega. `AU-01` ejecuta cada fila con fixture nueva, pasando la referencia a la fábrica real. La cuenta observada por fallo de renovación es testigo de evaluación, no de admisión exitosa. Salvo AU-01/1, no se toma la instantánea y no se devuelve dato alguno. En cada denegación con sesión aún válida se contrasta la ausencia de renovación con [§3.1](#31-montajes-internos).

| Variante AU-01 | Precondición/entrada | Renovación / lecturas | Resultado público | Evento confirmado, tipo REGISTRO_AUDITORIA, sin ID |
|---|---|---|---|---|
| 1 | Administrador válido con permiso | Sí / 1 | Instantánea | 1 U(A01) E/A |
| 2 | Paciente válido | No / 0 | ACCESO_DENEGADO | 1 U(P01) R/A ACCESO_DENEGADO |
| 3 | Médico válido | No / 0 | ACCESO_DENEGADO | 1 U(M01) R/A ACCESO_DENEGADO |
| 4 | Administrativo válido | No / 0 | ACCESO_DENEGADO | 1 U(T01) R/A ACCESO_DENEGADO |
| 5 | Administrador sin permiso mediante estado interno | No / 0 | ACCESO_DENEGADO | 1 U(A01) R/A ACCESO_DENEGADO |
| 6 | Referencia bien formada inexistente | No / 0 | ACCESO_DENEGADO | 1 ? R/A ACCESO_DENEGADO |
| 7 | Referencia nula | No / 0 | ACCESO_DENEGADO | 1 ? R/A ACCESO_DENEGADO |
| 8 | Referencia malformada | No / 0 | ACCESO_DENEGADO | 1 ? R/A ACCESO_DENEGADO |
| 9 | Inactividad exactamente en el límite | No / 0 | ACCESO_DENEGADO | 1 ? R/A ACCESO_DENEGADO |
| 10 | Vida absoluta exactamente en el límite, con actividad reciente | No / 0 | ACCESO_DENEGADO | 1 ? R/A ACCESO_DENEGADO |
| 11 | Referencia revocada por cierre de sesión | No / 0 | ACCESO_DENEGADO | 1 ? R/A ACCESO_DENEGADO |
| 12 | El origen monotónico lanza tras preparar sesión | No / 0 | ADMISION_NO_DISPONIBLE | 1 ? F/A FALLO_TECNICO |
| 13 | El reloj de sesión falla al renovar tras decisión admitida | No / 0 | ADMISION_NO_DISPONIBLE | 1 U(A01) F/A FALLO_TECNICO |
| 14 | Referencia conocida pero identidad no revalidable en instantánea de fixture | No / 0 | ACCESO_DENEGADO | 1 ? R/A ACCESO_DENEGADO |

| ID / método | Técnica, datos y procedimiento | Resultado y estado final | JUnit previstas |
|---|---|---|---:|
| AU-01 `decisionConsulta` | Tabla anterior; cotejar códigos seguros, contador de lecturas, instante, actor y un único anexo. Medir renovación solo con relojes y vistas internas, sin contar eventos de sondeo en el resultado. | Por fila anterior. Una excepción contractual carece de causa interna. | 14 |
| AU-02 `bordesDeVigencia` | Vida e inactividad en `límite−1 ns`, `límite`, `límite+1 ns`, en montajes frescos. Aislar el otro vencimiento. | Solo justo antes se admite, renueva, lee y anexa E/A U; los demás deniegan sin leer ni renovar y anexan R/A ?. | 6 = 2×3 |
| Q-01 `ordenEntregaYVista` | Administrador válido con almacén vacío tras abrir usando montaje interno sin instrumentar CU00; repetir con tres hechos previos. Espía registra admisión por fuente monotónica, lectura y anexado; bloquear anexado en la primera llamada, comprobar futuro incompleto y liberar. Consultar después. | Primer snapshot ordenado, de tamaño 0 o 3 e inmutable; excluye su propio evento, el segundo lo incluye. Orden admisión→lectura→anexado→entrega, una publicación por llamada. | 2 |
| Q-02 `erroresYPrecedencia` | Sesión válida salvo variante R. (L) Falla lectura; (P) falla proyección; (A) lectura correcta, falla anexado; (C) reloj de auditoría falla tras lectura; (R) denegación con anexado fallido; (LA) falla lectura y luego anexado; (TA) falla admisión y luego anexado. | L/P devuelven LECTURA_NO_DISPONIBLE y 1 F/A LECTURA_NO_DISPONIBLE. A/C devuelven REGISTRO_NO_DISPONIBLE y cero eventos; C no entra en el almacén. R conserva ACCESO_DENEGADO, LA LECTURA_NO_DISPONIBLE y TA ADMISION_NO_DISPONIBLE. Ninguna entrega. Un solo intento, sin recursión; TA/R con cero lecturas. Comprobar diagnóstico de cada fallo y cantidad exacta de llamadas. | 7 |
| Q-03 `consultasEnParalelo` | A01 y A02 toman snapshot antes de permitir que cualquiera anexe, usando barrera después de liberar monitor del repositorio. Controlar salida de cada append. | Ambas respuestas son el mismo prefijo previamente capturado; no contienen eventos propios. Se publican dos eventos con actores correctos y secuencias distintas, visibles en una tercera consulta. La tercera aporta un único evento adicional. | 1 |

## 7. Matriz de integración de las 22 operaciones

**O-01 a O-13** → `AuditoriaOperacionesProtegidasCu19Test`, paquete `es.uclm.esi.iso2.configuracion`; **O-14/15** → `AuditoriaSeguimientoCu19IntegracionTest`, mismo paquete; **O-16 a O-21** → `AuditoriaInformesCu19IntegracionTest`, mismo paquete; **O-22** → `MontajeAuditadoCu19IntegracionTest`, mismo paquete. Cada ID usa un método `operacionNN` o variante nominada. Se aplica H1 cuando hay objetos clínicos. Para cambios de rol/permiso partir de semilla y autoridad reales, fuera de preparación cuando no se requiere clínica.

Técnica por fila: integración Each-Use; consultas agregan equivalencia vacío/no vacío donde el dominio lo admite; mutaciones agregan transiciones. Salvo mención de dos hechos, esperar exactamente un evento de la operación. Verificar resultado de negocio por contrato, estado persistido o sesión testigo y el hecho completo recuperado por CU19 o, para el corte previo, por el almacén. `id` siempre es un valor acreditado del objeto indicado, comparado con el DTO devuelto o el resultado de una consulta real.

| ID / operación enum | Precondición, actor y acción | Resultado y estado final del negocio | Hecho esperado: actor, objeto/ID/relación, resultado | Variantes |
|---|---|---|---|---:|
| O-01 CU00_ABRIR_SESION | SSO válido de A01; llamar `abrirSesion`. | Sesión válida y utilizable. | U(A01), SESION, E/C. | 1 |
| O-02 CU00_CERRAR_SESION | Sesión válida de A01; llamar `cerrarSesion`. | Retirada; intento posterior queda denegado. | U(A01), SESION, E/C. | 1 |
| O-03 CU01_CONSULTAR_CITAS | P01 con permiso, con cita H1 o sin citas. | Lista propia o vacía, sin cambios. | U(P01), CITA, E/A. | 2 |
| O-04 CU01_CONFIRMAR_CITA | P01, cita propia programada y ambos permisos. | true y CONFIRMADA. | U(P01), CITA, E/C. | 1 |
| O-05 CU01_SOLICITAR_CAMBIO_CITA | P01, cita propia programada y ambos permisos, motivo centinela. | true y CAMBIO_SOLICITADO. | U(P01), CITA, E/C; excluir motivo. | 1 |
| O-06 CU01_CANCELAR_CITA | P01, cita propia programada y ambos permisos. | true, CANCELADA, solicitud y hueco se restauran a los estados de negocio previstos para cancelación. | U(P01), CITA, E/C. | 1 |
| O-07 CU18_CONSULTAR_USUARIOS | A01 llama `consultarUsuarios`. | Directorio devuelto con ID/rol; sin mutaciones. | U(A01), USUARIO sin lista, E/A. | 1 |
| O-08 CU18_CONSULTAR_ROLES | A01 llama `consultarRoles`. | Los cuatro roles originales. | U(A01), ROLES, E/A. | 1 |
| O-09 CU18_CONSULTAR_CATALOGO | A01 en montaje auditado llama `consultarCatalogoPermisos`. | 27 entradas, cinco aplicadas, catálogo completo. | U(A01), CATALOGO_PERMISOS sin volcado, E/A. | 1 |
| O-10 CU18_CONSULTAR_PERMISOS_ROL | A01 consulta perfil PACIENTE. | Perfil y revisión acreditados, sin mutación. | U(A01), PERFIL_ROL/PACIENTE, E/A. | 1 |
| O-11 CU18_CAMBIAR_ROL | A01 cambia P02 con vínculo médico a MEDICO sobre revisión correcta. | CAMBIO_APLICADO, revisión +1, revoca sesiones previas del objetivo. | U(A01), USUARIO/id del DTO de P02, E/C. | 1 |
| O-12 CU18_CONCEDER_PERMISO | A01 concede CU01_GESTIONAR_CITAS a PACIENTE tras retirarlo en preparación. | CAMBIO_APLICADO, revisión +1 y revocación por rol. | U(A01), PERMISO_ROL/PACIENTE:CU01_GESTIONAR_CITAS, E/C. | 1 |
| O-13 CU18_RETIRAR_PERMISO | A01 retira CU01_GESTIONAR_CITAS a PACIENTE. | CAMBIO_APLICADO, revisión +1 y revocación por rol. | Mismo tipo/ID de O-12, U(A01), E/C. | 1 |
| O-14 CU07_PRESCRIBIR | M01 prescribe para mañana, programador detenido. | DTO de plan real, cero solicitudes en este corte. | U(M01), PRESCRIPCION/id del DTO, E/C. | 1 |
| O-15 CU07_EMITIR_SOLICITUD | M01 prescribe para hoy, sin programador. | Plan guardado y una solicitud visible desde el flujo administrativo. | 1 S, SOLICITUD/id de solicitud y plan relacionado, E/C; más 1 alta O-14, con el mismo plan. En este camino secuencia de emisión anterior a la de alta. | 1 |
| O-16 CU09_CONSULTAR_PRUEBAS | M01 con una realización propia o sin realizaciones. | Lista con la prueba o vacía. | U(M01), PRUEBA, E/A. | 2 |
| O-17 CU09_CREAR_INFORME | M01 autorizado, prueba de H1 sin informe, texto sintético. | DTO del informe y lectura posterior coherente. | U(M01), INFORME/id del DTO, E/C. | 1 |
| O-18 CU09_CONSULTAR_INFORME | M01 autorizado; dos montajes con informe presente o ausente. | Optional presente o vacío. | U(M01), INFORME/id del DTO o ∅, E/A. | 2 |
| O-19 CU09_INCORPORAR_IMAGEN | M01 autorizado, DICOM Part 10 y vínculo sintético válidos. | DTO consultable, una imagen persistida. | U(M01), IMAGEN/id del DTO, E/A. | 1 |
| O-20 CU09_LISTAR_IMAGENES | M01, prueba autorizada con imagen o sin ella. | Lista correcta, incluida vacía. | U(M01), PRUEBA sin ID ni lista, E/A. | 2 |
| O-21 CU09_OBTENER_IMAGEN | M01, imagen previamente incorporada. | DTO con los bytes sintéticos esperados; estado intacto. | U(M01), IMAGEN/id de la respuesta, E/A; excluir contenido y UID. | 1 |
| O-22 CU19_CONSULTAR_EVENTOS | A01 consulta después de baseline más un hecho real de CU01. | Devuelve el prefijo, ordenado e inmutable; segunda lectura incluye el primer acceso. | 1 U(A01), REGISTRO_AUDITORIA, E/A por invocación de consulta. | 1 |

## 8. Alternativas, fallos, concurrencia y compatibilidad

### CU00, CU01 y CU18

**S** → `AuditoriaOperacionesProtegidasCu19Test`. Equivalencia y transiciones, con `ServicioSesiones`, `CitasPacienteProtegida.Operaciones` y `ServicioRolesPermisos` reales. Para inyectar una escritura clínica fallida usar un montaje de servicio con la política y dominio reales, `RepositorioAgendasMedicos` especialista y los repositorios reales de citas y solicitudes. Para S-06 no usar rutas nuevas ni asumir que el error público prueba restauración completa. S-09 se ubica en `ConcurrenciaAuditoriaCu19Test` del paquete servicio para inyectar el reloj de sesión interno.

| ID / método | Datos y acción | Resultado, registro y estado final | JUnit previstas |
|---|---|---|---:|
| S-01 `rechazoOAveriaSso` | A01 con contraseña incorrecta, login ajeno al proveedor y proveedor que lanza antes de devolver rol. | Optional vacío en los dos primeros, excepción original en el tercero; 1 SESION ? R/Z ACCESO_DENEGADO o F/Z FALLO_TECNICO; cero sesiones publicadas y se omiten valores de credenciales. | 3 |
| S-02 `cierresSinSesionVigente` | Cerrar otra vez la referencia retirada o cerrar referencia caducada aún presente. | void; idempotente 1 ? N/Z sin motivo cuando ya ausente; caducada 1 ? E/C por retirada efectiva, comprobada con un segundo cierre como sondeo. | 2 |
| S-03 `citasFalseYSinTitularidad` | Para cada una de tres mutaciones, usar cita ajena y, por separado, propia ya cancelada. | false; exactamente 1 CITA U(P01) N/Z CAUSA_NO_DETERMINADA; mismo estado para los tres repositorios de negocio. | 6 = 3×2 |
| S-04 `denegarCitasPorRolOPermiso` | Consulta por M01, consulta de P01 con permiso de lectura retirado y confirmación de P01 con permiso de gestión retirado. Abrir sesiones después de preparar las retiradas. | ACCESO_DENEGADO; CITA U del actor original R/A en consultas y R/Z en mutación, motivo ACCESO_DENEGADO. Sin cambios ni renovación por denegación. | 3 |
| S-05 `entradasInvalidas` | Confirmar con ID nulo, solicitar cambio con motivo en blanco, consultar perfil con rol nulo. | Errores anteriores de cada contrato; 1 R/Z en mutaciones o R/A en lectura, ENTRADA_INVALIDA, sin ID ni texto entrante. | 3 |
| S-06 `citaFalloEscritura` | Cancelar una cita propia con solicitud y hueco asociados. Armar un único fallo en `RepositorioAgendasMedicos.guardar` tras delegar en `super.guardar` para el cambio de hueco. En ese punto ya se han escrito la cita y la solicitud. | Conservar la excepción de negocio. Comparar por lecturas independientes las instantáneas de cita, solicitud y hueco antes y después. `OperacionesCitas` restaura por `agendas.restaurar`, `solicitudes.restaurar` y `citas.restaurar`. El almacén de agendas observa una sola llamada ordinaria a `guardar` durante la acción. La frontera registra 1 CITA U(P01) F/I FALLO_TECNICO. | 1 |
| S-07 `sinCambioEnPrivilegios` | Cambiar a rol vigente con revisión antigua, conceder ya concedido, retirar ya ausente con nueva sesión de administrador. | SIN_CAMBIO, revisiones y sesiones de testigos intactas; 1 N/Z con ID resultado según O-11/12/13; renovación del actor sigue CU18. | 3 |
| S-08 `precedenciaCu18` | Cambio de rol efectivo con revisión obsoleta; cambio propio aunque repita rol; editar CU19 en perfil Administrador; permiso pendiente en rol clínico; objetivo desconocido con ID válido. | CONFLICTO, CAMBIO_NO_PERMITIDO, CAMBIO_NO_PERMITIDO, CAMBIO_NO_PERMITIDO y USUARIO_NO_ENCONTRADO. Cada llamada 1 R/Z sin ID con motivo previsto: CONFLICTO, REGLA_DE_NEGOCIO en los tres siguientes, OBJETIVO_NO_DISPONIBLE al final. Sin revisión ni revocación. | 5 |
| S-09 `falloAntesDePublicarCu18` | Armar fallo de reloj de sesión en renovación, tras preparar el cambio de otro usuario o de perfil. | FALLO_PERSISTENCIA, revisiones y sesiones previas, 1 F/Z FALLO_TECNICO atribuido a A01. Verificar atomicidad con A02. | 2 |

### CU07

**SE** → `AuditoriaSeguimientoCu19Test`, paquete `es.uclm.esi.iso2.servicio`. Reutilizar patrones de `EntornoServicioCu07`, `ServicioSeguimientoPeriodicoTest` y `ProgramadorSeguimientoPeriodicoTest`, adaptando su visibilidad en fixtures propias. Usar `ServicioSeguimientoPeriodico` y `ServicioSolicitudesMedico` reales. Verificar idempotencia por consultas al repositorio de solicitudes real con el ID determinista y por el estado final del plan.

| ID / método | Técnica, datos y procedimiento | Resultado y estado final, incluido hecho esperado | JUnit previstas |
|---|---|---|---:|
| SE-01 `invalidaOSinMedico` | Equivalencia/precedencia: DTO nulo con referencia inválida, fecha pasada tras admitir M01, tipo inexistente, P01 válido, referencia inexistente, médico admitido con resolutor que devuelve vacío en fixture dirigida. | Entrada prevalece sobre referencia inválida, después dos validaciones marcan VALIDACION_RECHAZADA, y tres denegaciones profesionales. Cero altas/emisiones; 1 PRESCRIPCION R/Z sin ID. Actor ?, M01, M01, P01, ?, M01 respectivamente. Motivo ENTRADA_INVALIDA en las tres primeras y ACCESO_DENEGADO en las tres últimas. | 6 |
| SE-02 `fronteraGuardadoPlan` | Inyección: catálogo lanza antes del guardado; almacén de plan lanza al entrar antes de persistir; almacén lanza después de invocar `super.guardar`. Oráculo del observador `FaseRegistro` en servicio real y de la clasificación del adaptador en un recorrido gemelo por variante. | FALLO_TECNICO y F/Z, F/I, F/I respectivamente, siempre M01 sin ID. Sin plan en los dos primeros, plan visible en el tercero; cero emisiones. La primera no alcanza ESCRITURA_INICIADA y las otras sí. El recorrido del observador se verifica dentro de cada invocación sin compartir estado. | 3 |
| SE-03 `emisionProgramadaYRecuperada` | Alta futura, cerrar sesión M01, avanzar fecha, iniciar el programador y esperar al primer evento de emisión confirmado por latch. Cerrar el programador y ejecutar una revisión explícita posterior con el servicio real. | Solicitud única, S E/C correlacionado con el plan, actor y rol nulos. La revisión posterior recupera la misma solicitud y anexa cero eventos. | 1 |
| SE-04 `emisionConcurrente` | Plan futuro vencido en reloj controlado; dos trabajadores llaman `procesarOcurrenciasPendientes`, barrera previa a la decisión de cada uno. | Una solicitud real para el ID, un único hecho de creación S E/C, un solo inicio efectivo de escritura en la decisión `antesDeGuardar`; el segundo resultado recupera. | 1 |
| SE-05 `falloYReintentoDeEmision` | Durante alta hoy, armar fallo del catálogo antes del guardado de la solicitud, fallo al entrar en `guardar` o fallo después de delegar al almacén real. Restaurar y revisar dos veces. | Plan devuelve siempre DTO y 1 alta E/C. Primer hecho de emisión S F/Z, F/I o F/I respectivamente, sin idObjeto y con idRelacionado. Tras revisar: primera y segunda variantes crean una vez, tercera recupera sin otro evento; estado final de una solicitud real en cada caso. | 3 |
| SE-06 `perdidaDeAnexadoDeCreacion` | Armar repositorio de auditoría para fallar solo al anexar el hecho de emisión de una alta hoy. Ejecutar revisión posterior. | Alta E/C permanece, solicitud real existente y un intento de creación con 0 eventos de emisión confirmados, +1 falloAnexado. La revisión recupera sin emitir ni reparar el evento. | 1 |
| SE-07 `decisionSolicitud` | Invocar la variante con `antesDeGuardar` para crear y repetir con el mismo observador, luego recuperar también por la firma sin observador y por la firma histórica, todo sobre un almacén fresco. | Primera decisión `creada=true`, segunda `false`, mismo ID y contenido, observador de guardado solo durante creación cuando se usa dicha variante. La firma histórica devuelve la misma solicitud, sin depender de un mock de dominio. | 1 |
| SE-08 `identificadoresOpcionalesEmision` | Procesar una ocurrencia vencida de un plan sembrado en `RepositorioPrescripcionesSeguimiento` mediante su `guardar`. Variantes (objeto/relacionado): válido/válido, inválido/válido, válido/inválido, inválido/inválido y fallo previo a escritura con plan inválido. Para objeto inválido con plan válido, sembrar un ID de plan de 128 caracteres permitidos, cuyo ID de ocurrencia excede el límite. Para objeto válido con plan inválido usar un repositorio dirigido que copie la solicitud en `guardar`, asigne un ID válido a la copia y devuelva el resultado de persistirla con `super.guardar`. Para ambos inválidos, usar un ID de plan con espacio interno y el ID de ocurrencia derivado. Para el fallo previo, provocar una excepción del catálogo al resolver el tipo. | En las cuatro creaciones, el almacén acredita una solicitud real con su ID original de persistencia y se confirma 1 S E/C. Comparar cada campo por separado, con texto exacto si es válido y nulo si es inválido. En el fallo, cero solicitudes y 1 S F/Z FALLO_TECNICO con ambos campos nulos. En los cinco, actor y rol nulos y diagnóstico de anexado intacto. La variante de almacén dirigido prueba una emisión aislada. SE-04/07 conservan el oráculo del ID determinista y la recuperación. | 5 |

### CU09

**IM** → `AuditoriaInformesCu19Test`, paquete `es.uclm.esi.iso2.servicio` para el constructor dirigido de `ServicioInformesImagenes`. En todos los casos conservar auténticas acreditación de profesional, política clínica y validador real. Las consultas de verificación se hacen tras el corte y se distinguen de la llamada evaluada. Los fallos de persistencia del arnés se inyectan en los almacenes, no en la respuesta del adaptador.

| ID / método | Técnica, datos y procedimiento | Resultado y estado final, incluido hecho esperado | JUnit previstas |
|---|---|---|---:|
| IM-01 `incorporacionResueltaDosVeces` | Incorporar DICOM válido y repetir misma referencia y contenido. | Un objeto almacenado, mismo ID devuelto, un evento IMAGEN U(M01) E/A por llamada. No se clasifica la recuperación como escritura nueva confirmada ni se publica evento de readmisión. | 1 |
| IM-02 `rechazosClinicos` | Informe ya guardado con contenido distinto; informe con texto blanco; imagen con selector inválido; consulta a prueba ajena por médico válido; recuperar imagen de otra prueba; rol P01 válido que intenta listar. | CONFLICTO, dos ENTRADA_INVALIDA y tres ACCESO_DENEGADO, respectivamente; 1 R/Z para escrituras o R/A para lecturas, motivo correspondiente y sin ID. Actores M01 o el médico ajeno acreditado y P01 en última variante. Estado de negocio intacto. | 6 |
| IM-03 `limiteORoturaDelOrigen` | Saturar los dos permisos de incorporación con latches y lanzar una tercera usando otra referencia; en montajes frescos, entregar un objeto de más de 8 MiB o hacer que el origen no entregue el flujo. | LIMITE_SUPERADO en las dos primeras, 1 R/Z con dicho motivo; ORIGEN_NO_DISPONIBLE en la tercera, 1 F/Z DEPENDENCIA_NO_DISPONIBLE. Tipo IMAGEN, actor M01, sin ID. Contar la tercera llamada del escenario saturado antes de liberar los testigos. | 3 |
| IM-04 `falloTecnicoObservable` | Almacén de informes falla leyendo; `RepositorioInformesMedicos.antesDePublicar` lanza dentro de la inserción; reloj de sesión falla en primera admisión de una escritura tras su evaluación. | FALLO_PERSISTENCIA en dos primeras; ACCESO_DENEGADO en admisión, auditado como técnico. En la segunda variante el almacén acredita ausencia de publicación y el adaptador solo conoce la incertidumbre de la escritura iniciada. 1 F/A, F/I o F/Z respectivamente, todos FALLO_TECNICO sin ID; la última afecta a una operación de escritura y conserva el actor verificado si la evaluación ya lo produjo. | 3 |
| IM-05 `readmisionEntreHilos` | Bloquear origen tras admisión inicial, revocar sesión o armar fallo de reloj durante readmisión, liberar origen. Montaje dirigido con proveedor SSO y almacén reales, reloj controlado, bytes válidos. | ACCESO_DENEGADO en ambas. Revocación: R/Z ACCESO_DENEGADO. Fallo técnico: F/Z FALLO_TECNICO. Un solo evento CU09_INCORPORAR_IMAGEN de U(M01), sin ID; no se publica imagen. Separar evento CU00 si se usa cierre para revocar. | 2 |
| IM-06 `identificadoresOpcionalesCu09` | Cruzar crear y consultar informe, e incorporar y obtener imagen con IDs de dominio válidos (`IN-01`, `IM-01`) y fuera de formato (`ID invalido`). Fijar el ID con el proveedor del constructor interno de `ServicioInformesImagenes`. Para cada lectura provisionar el objeto por el camino autorizado antes del corte y, en obtención, usar su ID exacto en la consulta. | El contrato devuelve el objeto con su ID original y el almacén lo acredita. Posterior al corte, 1 evento U(M01) del tipo correcto, E/C en creación de informe y E/A en las otras tres, con el ID exacto o nulo según la variante y diagnóstico de anexado intacto. En obtención se preserva el vínculo con la prueba y el contenido. | 8 = 4×2 |
| IM-07 `decisionCreacionInforme` · D-02 propuesto | (a) M01 crea y repite con contenido equivalente. (b) M01 crea e intenta insertar otro contenido para la misma prueba. (c) Dos trabajadores coordinados por una barrera antes de entrar al adaptador intentan crear informes equivalentes para la misma prueba. En cada montaje contar `RepositorioInformesMedicos.antesDePublicar` y consultar por separado el informe persistido. | Una llamada de publicación y un único informe para la prueba en cada variante. (a) Mismo DTO e ID en ambos retornos, E/C seguido de N/Z. (b) E/C en la creación y error histórico CONFLICTO en el segundo intento, 1 R/Z CONFLICTO sin ID para ese intento. (c) Ambos retornos tienen el mismo DTO e ID persistido y el multiconjunto de hechos es {E/C, N/Z}, sin exigir orden. Los hechos E/C y N/Z corresponden a U(M01), tipo INFORME, con el ID acreditado que devuelven. | 3 |

### Posconfirmación, monitores y compatibilidad

**CF/PW** → `ConcurrenciaAuditoriaCu19Test`, paquete `es.uclm.esi.iso2.servicio`. **H** → `MontajeAuditadoCu19IntegracionTest`, paquete `es.uclm.esi.iso2.configuracion`. Los casos con arnés de servicio aplican reloj controlado o un repositorio espía cuyo bloqueo ocurre tras recibir el hecho. El diagnóstico se lee en el servicio, sin enviar valores sensibles al contrato.

| ID / método | Técnica, datos y procedimiento | Estado final y oráculo | JUnit previstas |
|---|---|---|---:|
| PW-01 `falloPosconfirmacion` | Pairwise de operación confirmada ∈ {abrir CU00, cerrar CU00, cambiar rol CU18, crear informe CU09} y fallo ∈ {reloj de auditoría, anexado}. Usar las ocho combinaciones. Capturar baseline antes de armar la interrupción. | Resultado original de éxito. Verificar sesión utilizable o revocada, revisión exactamente +1 o un único informe, según operación. Cero eventos del intento fallido, diagnóstico +1, 0 llamadas al almacén para reloj y 1 para anexado; sin segunda ejecución. | 8 |
| CF-01 `anexoFueraDeMonitores` | Detener el anexado de un cambio de rol ya publicado. Desde otro hilo ejecutar una operación de seguridad sobre la misma autoridad y verificar que termina antes de liberar el anexo. Repetir con una emisión de CU07 bloqueada y una lectura de solicitudes bajo su monitor. El espía bloquea solo el hecho seleccionado, sin sujetar el monitor del almacén real. | Se observa el cambio/solicitud confirmada durante el bloqueo. Dos operaciones progresan sin interbloqueo, hechos coherentes al liberar, sin exigir orden entre hilos. | 2 |
| CF-02 `revocacionDuranteAcceso` | Retener una consulta CU01 real después de admisión mediante repositorio testigo. Revocar por cambio de rol, comprobar una nueva llamada rechazada con la antigua referencia y liberar la admitida. | El acceso iniciado se comporta como en CU18; la llamada nueva falla con SESION_INVALIDA y hecho ?. Comparar actores, resultado, estado de revocación y secuencias distintas. | 1 |
| H-01 `catalogoYRutas` | Comparar composición histórica y auditada en dos variantes. Consultar catálogo y perfil desde A01, verificar los conjuntos exactos de rutas enlazadas mediante reflexión limitada al despacho privado de `ServicioRolesPermisos`, y sondar funcionalmente CU19. | Histórico 27/4/23 y 11, CU19 pendiente, fábrica interna de auditoría indisponible. Auditado 27/5/22 y 12, solo se suma CONSULTAR_AUDITORIA y CU19 aplicado. Ambos: esenciales CU18, admin fijo, CU07/CU09 pendientes. | 2 |
| H-02 `autoridadYFlujoUnicos` | Preparar H1 completo en una ejecución; verificar que CU09 ve la realización de CU10 y CU01 la segunda cita. A01 cambia rol de M01 a ADMINISTRATIVO con vínculo de destino provisionado y reutilizar referencia anterior en CU07 y CU09. | Los datos demuestran flujo único de CU07→cita→CU10→CU09. Ambas entradas médicas antiguas deniegan, hechos ? posteriores al cambio y ninguna escritura extra. Eventos de preparación permanecen antes del corte. | 1 |
| H-03 `historiaSinInstrumentacion` | Ejercitar las fábricas históricas de seguridad, seguimiento e informes con una variante por familia. Contrastar guardas del camino sin auditoría mediante caja blanca y estado normal de sesión/negocio. | Operaciones conservan resultados y permisos históricos. Sin dependencia de registrador/reloj de auditoría ni admisiones añadidas. El registro centinela de otro montaje permanece vacío. | 3 |
| H-04 `semillaYDirectorio` | Catálogo de identidades válidas; vínculo de M01 ausente del directorio; vínculo de un usuario no médico que resuelve a otra clave. | La primera compone. Las demás rechazan antes de entregar fachada/invocar preparación, sin iniciar programador. | 3 |
| H-05 `arranqueYCierre` | Preparar plan futuro usando H1, avanzar reloj sin arrancar y sondear solicitudes; llamar a `iniciar` dos veces y esperar la primera escritura mediante latch; invocar `close`. | Antes de iniciar no hay emisión; después una sola creación efectiva y hecho S. Cerrar es idempotente; reiniciar tras cierre conserva la excepción prevista por el programador. | 1 |
| H-06 `sinCamposSensibles` | Baseline H1; operaciones de sesión, cita, informe, imagen y denegación usan centinelas distintos para login, DNI, referencia y huella derivada de fixture, textos clínicos, UID, bytes y mensajes de error. Consultar por contrato. | Comparar todos los componentes y forma de la respuesta: solo catálogo de metadatos previsto, ninguna coincidencia con centinelas ni volcado de listas/DTO clínicos. Ningún acceso por argumento falso genera un ID acreditado. | 1 |

La matriz PW-01 tiene cuatro niveles de operación y dos niveles de fallo (6/6 Each-Use). Sus ocho filas aparecen explícitamente mediante el producto descrito y cubren 8/8 pares factibles de este ámbito de dos factores. El futuro informe compara los pares observados por invocaciones superadas con esa matriz independiente. Los casos dirigidos contabilizan cada fila una sola vez cuando aparece en ambas trazas.

## 9. Trazabilidad de reglas, criterios y flujos

| Regla del diseño | Evidencia prevista y vistas |
|---|---|
| RN-01 | O-01–22 y H-06. Operaciones reales y actor/fecha de servidor · P1, P2, P4–P6. |
| RN-02 | AU-01, AU-02, S-08, H-01. Sesión/rol/permiso, esenciales, perfil fijo · P2, P3, P5. |
| RN-03 | AU-01/2–14, S-01/02/04, SE-01, IM-05. Actores acreditados y desconocidos · P3–P5. |
| RN-04 | O-14/15, SE-03/05. Alta médica y emisión de sistema correlacionadas · P6. |
| RN-05 | CT-02, MO-03/04/06–08, O-03–21, SE-08, IM-06 y H-06. Forma, procedencia y minimización · P1, P4, P6. |
| RN-06 | MO-05, O-03/11/18–20, S-07/09 e IM-01/04, más IM-07 para D-02 propuesto. Desenlace y certeza · P1, P4, P5. |
| RN-07 | S-03/06, SE-02/05 e IM-04. Booleano y certeza ante escritura incierta · P4, P6, P8. |
| RN-08 | O-01–22, Q-01/02, SE-03–08, IM-01/05, más IM-07 para D-02 propuesto. Número de intentos y publicaciones · P3–P6. |
| RN-09 | AU-01/02 y Q-01–03. Orden, cortocircuito, confirmación y ausencia de recursión · P3, P7. |
| RN-10 | RS-01–03 y Q-03. Secuencia, copias y orden de anexado · P7. |
| RN-11 | RS-04–07, Q-02, SE-06/08, PW-01 e IM-06. Diagnóstico, límite tolerante y lectura estricta · P1, P3, P8. |
| RN-12 | S-07–09 y CF-01/02, SE-04 e IM-07 concurrente bajo D-02 propuesto. Monitores, publicación y sesiones · P5–P8. |
| RN-13 | H-01–05 y O-14–22. Autoridad/flujo compartidos y frontera histórica · P2, P3, P6. |
| RN-14 | RS-01/02, SE-05/06 y PW-01. Reinicio simulado por nuevo almacén, idempotencia y ausencia de atomicidad de negocio con anexado · P6–P8. |

| Criterio | Casos y flujo | Oráculo principal |
|---|---|---|
| CA-01 | O-01–22, SE-08, IM-06, H-02, H-06. Principal con datos reales. | Hecho por frontera del alcance, proyección consultable y minimización. |
| CA-02 | AU-01/02, S-04/08, H-01. Denegación, caducidad, revocación y fallo de admisión. | Identidad, código, cero lecturas y sin renovar al denegado. |
| CA-03 | RS-01/06, Q-01–03 y O-22. Principal y alternativas de consulta. | Instantáneas inmutables, consultas concurrentes coordinadas y ausencia de entrega ante fallo. |
| CA-04 | S-06/09, SE-02/05/06/08, IM-04/06, PW-01, CF-01. Fallos antes y después del efecto. | Diagnóstico, certeza y conservación de retorno confirmado. |
| CA-05 | O-14/15, SE-03–07, H-05. Emisión inmediata, programada y reintentos. | Correlación, creación única y ventana de pérdida del evento. |
| CA-06 | H-01–05, CF-02, S-04/07/09. Montaje antiguo y optativo. | Estado único, revocación y preparación real con baseline. |
| CA-07 | CT-02–04, MO-01–08, RS-02/03, SE-08, H-06 e IM-06. Límites, concurrencia y argumentos. | Identificadores permitidos, privacidad y secuencia única. |
| CA-08 | H-01/03 y regresión Swing CU18 existente. | Compatibilidad del catálogo y aplicación por ruta. CU19 cliente fuera del alcance. |

## 10. Plan JUnit, recuento y auditoría de calidad

Orden propuesto, pendiente de aprobación: (1) CT/MO/RS, (2) AU/Q con autoridades de paquete, (3) fixture H1 y O, (4) alternativas S/SE/IM, (5) CF/PW/H y regresión. Las clases indicadas en las cabeceras son propuestas bajo `servidor/src/test/java`. Un método dirigido o parametrizado por ID, con sufijos de variante en Surefire. Los arneses de caja blanca quedan confinados al test. Para escenarios de integración en otro paquete, reutilizar la semilla de CU18 solo si la visibilidad lo permite; usar una semilla de prueba explícita si resulta necesario. Los casos de contratos residen en servidor, que ya tiene JUnit y depende de contratos. No se requieren cambios de POM.

| Grupo | IDs de caso | Invocaciones previstas |
|---|---:|---:|
| CT | 4 | 14 |
| MO | 8 | 205 |
| RS | 7 | 17 |
| AU | 2 | 20 |
| Q | 3 | 10 |
| O | 22 | 26 |
| S | 9 | 28 |
| SE | 8 | 21 |
| IM | 7 | 26 |
| PW | 1 | 8 |
| CF | 2 | 3 |
| H | 6 | 11 |
| **Total** | **79** | **389** |

El catálogo revisado pasa de 78 casos y 373 invocaciones a 79 casos y 389 invocaciones previstas. El incremento es SE-08 (+1 caso, +5 invocaciones), IM-06 (+7), IM-07 (+2) y MO-07 (+2). El nuevo total incluye 381 invocaciones dirigidas y ocho Pairwise, además de las 4.167 históricas. Las cinco invocaciones de los apartados D-02 de MO-07 e IM-07 quedan condicionadas a su ratificación. Las 389 son previsiones de diseño.

Plan de controles, para una fase posterior:

- Java 21, JUnit Jupiter `6.1.3`, Surefire `3.5.6`, JaCoCo `0.8.16`. El POM exige por `BUNDLE` 75 % de líneas y 65 % de ramas con parada por incumplimiento. Los catálogos CU07/CU09/CU18 documentan el objetivo adicional de líneas > 80 %, ramas ≥ 65 % y duplicación < 3 %. Conservar la suite de referencia y registrar módulo, recuentos, fallos, errores y omisiones, distinguiendo casos nuevos y regresiones. La planificación de esta fase no ejecuta Maven.
- **Cobertura global:** informar servidor, y resultado del reactor completo por módulo, con contadores idénticos al informe JaCoCo. **Clases nuevas:** medir `HechoAuditoria`, `EventoAuditoria`, `RepositorioEventosAuditoriaEnMemoria`, `ServicioAuditoria`, `EstadoAuditoria` y `GestionAuditoriaAdaptador`, más los auxiliares efectivamente ejecutables. Indicar ramas no aplicables. Identificar `RegistradorAuditoria` y `RepositorioEventosAuditoria` como interfaces, sin exigir cobertura de métodos abstractos. Los nuevos contratos, DTO/enums y `ErrorAuditoria` tienen casos funcionales desde servidor. La medición JaCoCo de clases de la dependencia contratos requiere configuración de informe acordada; no inferirla del XML ordinario de servidor.
- **Caminos añadidos a clases existentes:** revisar líneas y ramas tocadas del diff de los tres bloques en `ServicioSesiones`, `PoliticaAutorizacion`, `RutaProtegida`, `ComposicionSeguridad`, `CitasPacienteProtegida`, `ServicioRolesPermisos`, `PrescripcionSeguimientoAdaptador`, `ServicioSeguimientoPeriodico`, `ServicioSolicitudesMedico`, `GestionInformesImagenesAdaptador` y `ComposicionCitasAdministrativas` con `ConAuditoria`. Informar cobertura de clase y trazabilidad de los caminos de la feature por separado. Verificar la etiqueta del cliente por la regresión Swing CU18, sin confundirla con cliente CU19.
- **Refinamientos sujetos al plan de clases.** Para D-01, revisar el predicado de formato de `HechoAuditoria` y la proyección en `ServicioRolesPermisos`, `PrescripcionSeguimientoAdaptador`, `ServicioSeguimientoPeriodico` y `GestionInformesImagenesAdaptador`. Para D-02, tras ratificación, revisar `RepositorioInformesMedicos`, `ServicioInformesImagenes`, `GestionInformesImagenesAdaptador` y la autorización del ID en `HechoAuditoria`. Verificar las firmas históricas mediante los consumidores y la regresión CU09, además de `AuditoriaInformesCu19Test` y el grupo MO. S-06 verifica las costuras de restauración con `AuditoriaOperacionesProtegidasCu19Test`.
- **Duplicación:** PMD CPD `3.26.0` desde el reactor, con el procedimiento documentado en CU07 y README. Registrar alcance por módulo, mínimo de tokens, denominador y duplicación ponderada si se comunica un agregado. Comparar con < 3 % e indicar cualquier diferencia de método con SonarQube. **Evidencias posteriores:** `verify` en Java 21 y modo headless, informes Surefire, JaCoCo y CPD, recuentos Each-Use/Pairwise realmente superados y auditoría humana. No hay resultados de cobertura ni CPD de CU19 obtenidos en esta intervención.

## 11. Hallazgos y límites de observación

**D-01 · Identificador opcional fuera de formato.** En el código actual, las fronteras pueden pasar un ID de dominio no representable a `HechoAuditoria`. El constructor lo rechaza y `ServicioAuditoria.registrar` contabiliza un fallo de anexado sin publicar el evento. El diseño exige comprobar formato dentro del `Supplier` después de acreditar la procedencia. Cada ID opcional inválido se sustituye por ausencia en el hecho sin alterar su valor en negocio ni el otro ID. Se mantiene la validación estricta del actor y del modelo. O-11 y O-14 comprueban IDs válidos: CU18 exige UUID canónico y el alta de CU07 genera el suyo. SE-08 e IM-06 cubren los casos inválidos con datos de repositorio o proveedores de ID dirigidos. [Diseño D-01](../diagramas/CU19-diseno-servidor.md#d-01--identificadores-opcionales-de-dominio).

**D-02 · Informe equivalente recuperado, propuesta pendiente de ratificación.** Actualmente el adaptador clasifica los dos retornos normales como E/C, aunque la recuperación equivalente no vuelve a publicar. IM-07 fija el oráculo propuesto a partir del efecto persistido, la respuesta pública y los eventos observables. MO-07 verifica la ampliación limitada del modelo. MO-05 mantiene la tabla de certezas y MO-08 mantiene la exclusividad de `idRelacionado` en la emisión de CU07. [Diseño D-02](../diagramas/CU19-diseno-servidor.md#d-02--informe-nuevo-o-equivalente-propuesta-pendiente-de-ratificación).

**Costuras y límites.** La fachada pública no expone diagnóstico, contador de rutas, secuencia máxima manipulable ni una operación para dejar sin permiso al Administrador. El diseño usa costuras internas y reflexión confinada para las dos comprobaciones de caja blanca que lo necesitan. En una consulta denegada con fallo de preparación, el repositorio no puede observar un intento que no lo alcanzó; usar reloj/contador interno. El arnés de fallos CU09 accede a relojes e infraestructura de paquete porque la fachada de H1 no admite todas esas inyecciones. Los oráculos funcionales de H1 siguen usando la fachada y la preparación aprobada. El orden de negocio entre operaciones simultáneas y la atomicidad entre negocio y auditoría quedan fuera de las garantías. La ventana se evidencia con PW-01 y SE-06, no con terminación forzada de la JVM. La integración con el ejecutable #106 y las garantías de persistencia duradera quedan fuera del diseño.

La implementación de JUnit y las ejecuciones especificadas quedan pendientes de revisión y aprobación humana.

## 12. Implementación, trazabilidad y resultados de calidad

### 12.1. Entorno y evidencia de ejecución

Verificación y revisión consolidada del **10/12/2026** en Windows 11, para RF19, issue [#157](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/157), rama `feature/CU19-servidor`. El HEAD de referencia es `25810a9de1a2a2049ad349398facd0f8418d82a1`, con las 12 fuentes de prueba adicionales en el árbol de trabajo. La base para comparar la feature es `8fe585a`. Los apartados 1–11 conservan el diseño y los hallazgos previos a la implementación. Este apartado registra la evidencia posterior. La aprobación corresponde al equipo conforme a D-005. [DECISIONS.md](../../DECISIONS.md).

| Componente | Versión o configuración | Evidencia |
|---|---|---|
| Java | Eclipse Adoptium Temurin 21.0.4, compilación `release=21` | `java.version` de Surefire, POM raíz y entorno local |
| Maven | 3.9.16 | `mvn -version` en la ejecución de referencia |
| JUnit Jupiter y Surefire | 6.1.3 y 3.5.6 | POM raíz, POM de servidor y XML de Surefire |
| JaCoCo | 0.8.16 | POM raíz e informes JaCoCo |
| Maven PMD Plugin y motor PMD | 3.26.0 y 7.7.0 | Comando de CPD y atributo `pmdVersion` de sus XML |

La ejecución dirigida de `*Cu19*Test` y la posterior ejecución global de `mvn -B "-Djava.awt.headless=true" clean verify` terminaron correctamente. Para la revisión se reutilizaron los XML y CSV de la ejecución global. La revisión no ejecutó Maven ni sobrescribió los informes. La última modificación de las 12 fuentes de prueba es anterior a los informes y Git conserva el HEAD de referencia. Huella SHA-256 de las 12 fuentes tomada durante la revisión, calculada sobre las líneas `ruta SHA256` ordenadas por ruta y unidas por LF: `e082afcaf0f7db06edbcba8f0c91fc005ad3679ce082efb9001d0bfa26aff99d`.

### 12.2. Clases bajo prueba y auditoría consolidada

| Ámbito | Clases JUnit y componentes ejercitados |
|---|---|
| Contratos y núcleo | `ContratosCu19Test`, `ModeloAuditoriaCu19Test` y `ServicioAuditoriaCu19Test` cubren `GestionAuditoria`, `EventoAuditoriaDto`, `ErrorAuditoria`, los enums, `HechoAuditoria`, `EventoAuditoria`, `RepositorioEventosAuditoriaEnMemoria` y `ServicioAuditoria`. |
| Admisión, consulta, sesiones, citas y privilegios | `ConsultaAuditoriaCu19Test`, `AuditoriaOperacionesProtegidasCu19Test` y `ConcurrenciaAuditoriaCu19Test` ejercitan `GestionAuditoriaAdaptador`, `ServicioSesiones`, `PoliticaAutorizacion`, `CitasPacienteProtegida` y `ServicioRolesPermisos`, con su despacho y estado reales. |
| CU07 y CU09 | `AuditoriaSeguimientoCu19IntegracionTest`, `AuditoriaSeguimientoCu19Test`, `AuditoriaInformesCu19IntegracionTest` y `AuditoriaInformesCu19Test` ejercitan las fronteras de prescripción e informes y los servicios y repositorios reales de solicitudes, planes, realizaciones, informes e imágenes. |
| Montaje | `MontajeAuditadoCu19IntegracionTest` ejercita las composiciones de seguridad y clínica, sus fachadas y el ciclo de vida del programador. |

Se revisaron las ocho clases JUnit añadidas y los cuatro auxiliares `FixtureClinicaCu19`, `MontajeAuditoriaCu19`, `ApoyoAuditoriaCu19` y `DicomSinteticoCu19`. Los oráculos de actor, objeto, decisión, certeza y motivo se fijan en el test y los identificadores de negocio se cotejan con retornos o estado persistido. El ayudante de hechos esperados instancia `HechoAuditoria` para el tipo y la igualdad, con valores definidos en la prueba. Su uso comparte la validación del modelo y no reemplaza los oráculos independientes de CT y MO. El SSO sintético, el reloj, el DICOM Part 10 local y las costuras de repositorio permiten preparar identidades, estados y fallos reproducibles. El registro testigo delega en el almacén real después de contar o bloquear el intento. Los arneses internos aíslan autorización y fallos, y H1 usa las operaciones reales de la composición.

Se verificó la ausencia de clases o métodos desactivados entre las 12 fuentes añadidas y de omisiones en Surefire. Las pruebas nuevas dependen de aserciones de negocio, persistencia, retorno o anexado, con las limitaciones señaladas abajo. Las concurrencias usan barreras, latches o futuros, tiempos máximos de espera y liberación de ejecutores en `finally`. La revisión de las pruebas preexistentes modificadas identifica ajustes al catálogo de permisos de CU18, con los escenarios de regresión conservados.

| Casos inspeccionados | Evidencia y límite observado |
|---|---|
| AU-01 y AU-02 | Las 14 decisiones y los seis bordes contrastan código o vista, lecturas, anexado y renovación. La tabla distingue cuenta acreditada, cuenta observada antes de un fallo de renovación y origen desconocido. El Administrador sin permiso se prepara mediante el estado interno. |
| Q-01 a Q-03 | Q-01 bloquea el anexado y observa admisión, lectura y entrega, comprueba vista inmutable y excluye el evento propio. Q-02 comprueba siete precedencias y los contadores de lectura, reloj, anexado y diagnóstico. Q-03 deja que ambas lecturas capturen el prefijo antes de desbloquear los dos anexos y verifica las secuencias y los actores. El prefijo original de Q-01 usa hechos de igual contenido y comprueba tamaño y estabilidad frente a la segunda lectura. Q-03 compara ambas respuestas y su tamaño. Falta comparar ambas vistas contra un prefijo esperado, completo y distinguible campo a campo. |
| H1, O y H-02 | El callback de la composición usa una autoridad y un flujo comunes. CU07 crea la solicitud, la agenda y la asignación permiten realizar por CU10 y CU09 observa esa realización. La segunda cita queda disponible para CU01. H-02 verifica que CU07 y CU09 rechazan la misma referencia anterior tras cambiar el rol, con actor desconocido en ambos eventos. Se compara la lista de solicitudes pendientes. La ausencia de una escritura de informe carece de una lectura independiente del almacén en H-02. |
| SE-08 e IM-06 | Los identificadores válidos e inválidos se comprueban en el hecho y en los datos almacenados. SE-08 separa ambos campos opcionales, conserva el otro ID válido y cubre el fallo anterior a escribir. IM-06 cubre cuatro operaciones CU09 con dos variantes y contrasta respuesta y persistencia, incluido el contenido DICOM en obtención. Se comprueba el diagnóstico. El repositorio dirigido de SE-08 solo acredita el escenario de proyección con el relacionado inválido, sin extrapolarlo al flujo estándar. |
| IM-07 y PW-01 | IM-07 compara DTO e ID de informe, estado publicado y contador del gancho `antesDePublicar`. Una barrera precede a las dos llamadas equivalentes y se comprueba el conjunto de dos hechos, con una sola publicación. PW-01 fuerza el fallo del reloj o del anexado después de la operación seleccionada y coteja efecto, retorno cuando aplica, contadores y ausencia de un evento publicado. |
| CF-01 y CF-02 | CF-01 observa desde otro hilo un cambio de rol o una solicitud ya guardada con el anexado detenido, sobre los dos caminos ejercitados. CF-02 mantiene una consulta ya admitida mientras se revoca su sesión y contrasta el rechazo de la llamada posterior y el origen de ambos hechos. |
| H-06 y CT-02 | H-06 comprueba la secuencia de operaciones, los dos IDs acreditados y el ID nulo del rechazo. Busca los centinelas en `dto.toString()`; CT-02 verifica por separado el esquema exacto del record. La búsqueda depende de la representación textual y no inspecciona el valor de cada accesor ni prueba serialización o transporte. |
| H-03, S-06 y S-07 | En H-03 la evidencia de ausencia de instrumentación proviene de la reflexión y el recorrido histórico; el registro centinela se instancia aparte y su vacío por sí solo carece de fuerza probatoria. S-06 compara la vista de citas y los estados de solicitud y hueco, con un único guardado ordinario de agenda. S-07 verifica retorno, revisión del objeto testigo y vigencia de la sesión P01; la renovación del administrador no se observa directamente en esa prueba. |

Estas observaciones acotan la fuerza de los oráculos. Ninguna constituye por sí misma un fallo de producción reproducido. Quedan para revisión humana la comparación explícita del prefijo de consulta, la comprobación de valores por accesor en H-06 y la ampliación de las observaciones de estado señaladas.

### 12.3. Correspondencia con las ejecuciones JUnit

Cada fila de esta tabla tiene sus variantes numeradas desde 1 hasta el total mostrado. Se cotejaron las 389 filas del CSV con sus identificadores únicos `(XML, NombreSurefire)`, clase, variante y resultado en el nodo `testcase`. Todas las filas correspondían a un XML real y superado. Los nombres parametrizados y los `@DisplayName` contienen los IDs del diseño. El CSV conserva el nombre emitido por Surefire, que presenta método e índice de variante.

| ID de diseño | Clase JUnit | Método | Variantes superadas |
|---|---|---|---:|
| CT-01 | `ContratosCu19Test` | `contratoSoloLectura` | 1 |
| CT-02 | `ContratosCu19Test` | `proyeccionInmutable` | 1 |
| CT-03 | `ContratosCu19Test` | `codigosSeguros` | 5 |
| CT-04 | `ContratosCu19Test` | `enumsExactos` | 7 |
| MO-01 | `ModeloAuditoriaCu19Test` | `secuenciaPositiva` | 8 |
| MO-02 | `ModeloAuditoriaCu19Test` | `componentesObligatorios` | 13 |
| MO-03 | `ModeloAuditoriaCu19Test` | `origenYActor` | 20 |
| MO-04 | `ModeloAuditoriaCu19Test` | `limitesDelIdentificador` | 30 |
| MO-05 | `ModeloAuditoriaCu19Test` | `resultadoYCerteza` | 16 |
| MO-06 | `ModeloAuditoriaCu19Test` | `tipoPorOperacion` | 44 |
| MO-07 | `ModeloAuditoriaCu19Test` | `metadatosPorResultado` | 62 |
| MO-08 | `ModeloAuditoriaCu19Test` | `relacionYPrivilegios` | 12 |
| RS-01 | `ServicioAuditoriaCu19Test` | `instantaneasIndependientes` | 1 |
| RS-02 | `ServicioAuditoriaCu19Test` | `secuenciaDeFalloYDesbordamiento` | 2 |
| RS-03 | `ServicioAuditoriaCu19Test` | `anexadosConcurrentes` | 1 |
| RS-04 | `ServicioAuditoriaCu19Test` | `preparacionUnaVez` | 5 |
| RS-05 | `ServicioAuditoriaCu19Test` | `confirmacionDelRepositorio` | 3 |
| RS-06 | `ServicioAuditoriaCu19Test` | `lecturaYProyeccionFallidas` | 3 |
| RS-07 | `ServicioAuditoriaCu19Test` | `diagnosticoYLimiteDeCaptura` | 2 |
| AU-01 | `ConsultaAuditoriaCu19Test` | `decisionConsulta` | 14 |
| AU-02 | `ConsultaAuditoriaCu19Test` | `bordesDeVigencia` | 6 |
| Q-01 | `ConsultaAuditoriaCu19Test` | `ordenEntregaYVista` | 2 |
| Q-02 | `ConsultaAuditoriaCu19Test` | `erroresYPrecedencia` | 7 |
| Q-03 | `ConsultaAuditoriaCu19Test` | `consultasEnParalelo` | 1 |
| O-01 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion01` | 1 |
| O-02 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion02` | 1 |
| O-03 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion03` | 2 |
| O-04 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion04` | 1 |
| O-05 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion05` | 1 |
| O-06 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion06` | 1 |
| O-07 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion07` | 1 |
| O-08 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion08` | 1 |
| O-09 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion09` | 1 |
| O-10 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion10` | 1 |
| O-11 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion11` | 1 |
| O-12 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion12` | 1 |
| O-13 | `AuditoriaOperacionesProtegidasCu19Test` | `operacion13` | 1 |
| O-14 | `AuditoriaSeguimientoCu19IntegracionTest` | `operacion14` | 1 |
| O-15 | `AuditoriaSeguimientoCu19IntegracionTest` | `operacion15` | 1 |
| O-16 | `AuditoriaInformesCu19IntegracionTest` | `operacion16` | 2 |
| O-17 | `AuditoriaInformesCu19IntegracionTest` | `operacion17` | 1 |
| O-18 | `AuditoriaInformesCu19IntegracionTest` | `operacion18` | 2 |
| O-19 | `AuditoriaInformesCu19IntegracionTest` | `operacion19` | 1 |
| O-20 | `AuditoriaInformesCu19IntegracionTest` | `operacion20` | 2 |
| O-21 | `AuditoriaInformesCu19IntegracionTest` | `operacion21` | 1 |
| O-22 | `MontajeAuditadoCu19IntegracionTest` | `operacion22` | 1 |
| S-01 | `AuditoriaOperacionesProtegidasCu19Test` | `rechazoOAveriaSso` | 3 |
| S-02 | `AuditoriaOperacionesProtegidasCu19Test` | `cierresSinSesionVigente` | 2 |
| S-03 | `AuditoriaOperacionesProtegidasCu19Test` | `citasFalseYSinTitularidad` | 6 |
| S-04 | `AuditoriaOperacionesProtegidasCu19Test` | `denegarCitasPorRolOPermiso` | 3 |
| S-05 | `AuditoriaOperacionesProtegidasCu19Test` | `entradasInvalidas` | 3 |
| S-06 | `AuditoriaOperacionesProtegidasCu19Test` | `citaFalloEscritura` | 1 |
| S-07 | `AuditoriaOperacionesProtegidasCu19Test` | `sinCambioEnPrivilegios` | 3 |
| S-08 | `AuditoriaOperacionesProtegidasCu19Test` | `precedenciaCu18` | 5 |
| S-09 | `ConcurrenciaAuditoriaCu19Test` | `falloAntesDePublicarCu18` | 2 |
| SE-01 | `AuditoriaSeguimientoCu19Test` | `invalidaOSinMedico` | 6 |
| SE-02 | `AuditoriaSeguimientoCu19Test` | `fronteraGuardadoPlan` | 3 |
| SE-03 | `AuditoriaSeguimientoCu19Test` | `emisionProgramadaYRecuperada` | 1 |
| SE-04 | `AuditoriaSeguimientoCu19Test` | `emisionConcurrente` | 1 |
| SE-05 | `AuditoriaSeguimientoCu19Test` | `falloYReintentoDeEmision` | 3 |
| SE-06 | `AuditoriaSeguimientoCu19Test` | `perdidaDeAnexadoDeCreacion` | 1 |
| SE-07 | `AuditoriaSeguimientoCu19Test` | `decisionSolicitud` | 1 |
| SE-08 | `AuditoriaSeguimientoCu19Test` | `identificadoresOpcionalesEmision` | 5 |
| IM-01 | `AuditoriaInformesCu19Test` | `incorporacionResueltaDosVeces` | 1 |
| IM-02 | `AuditoriaInformesCu19Test` | `rechazosClinicos` | 6 |
| IM-03 | `AuditoriaInformesCu19Test` | `limiteORoturaDelOrigen` | 3 |
| IM-04 | `AuditoriaInformesCu19Test` | `falloTecnicoObservable` | 3 |
| IM-05 | `AuditoriaInformesCu19Test` | `readmisionEntreHilos` | 2 |
| IM-06 | `AuditoriaInformesCu19Test` | `identificadoresOpcionalesCu09` | 8 |
| IM-07 | `AuditoriaInformesCu19Test` | `decisionCreacionInforme` | 3 |
| PW-01 | `ConcurrenciaAuditoriaCu19Test` | `falloPosconfirmacion` | 8 |
| CF-01 | `ConcurrenciaAuditoriaCu19Test` | `anexoFueraDeMonitores` | 2 |
| CF-02 | `ConcurrenciaAuditoriaCu19Test` | `revocacionDuranteAcceso` | 1 |
| H-01 | `MontajeAuditadoCu19IntegracionTest` | `catalogoYRutas` | 2 |
| H-02 | `MontajeAuditadoCu19IntegracionTest` | `autoridadYFlujoUnicos` | 1 |
| H-03 | `MontajeAuditadoCu19IntegracionTest` | `historiaSinInstrumentacion` | 3 |
| H-04 | `MontajeAuditadoCu19IntegracionTest` | `semillaYDirectorio` | 3 |
| H-05 | `MontajeAuditadoCu19IntegracionTest` | `arranqueYCierre` | 1 |
| H-06 | `MontajeAuditadoCu19IntegracionTest` | `sinCamposSensibles` | 1 |

### 12.4. Surefire, Each-Use y Pairwise

| Módulo Maven | Regresión histórica | Incremento CU19 | Total ejecutado | Fallos / errores / omitidas |
|---|---:|---:|---:|---:|
| Contratos | 0 | 0 | 0 | 0 / 0 / 0 |
| Cliente | 1.633 | 0 | 1.633 | 0 / 0 / 0 |
| Servidor | 2.534 | 389 | 2.923 | 0 / 0 / 0 |
| **Reactor** | **4.167** | **389** | **4.556** | **0 / 0 / 0** |

En servidor, **79 casos, 79 métodos y 389 invocaciones**. Las 381 invocaciones dirigidas y ocho filas Pairwise se cuentan una vez. Los resultados dirigidos y globales de CU19 se obtuvieron en ejecuciones distintas y no se suman. El módulo contratos carece de ejecución Surefire propia; CT se ejecuta en servidor.

| Alcance | Niveles o parejas acreditados | Comprobación |
|---|---:|---|
| O-01 a O-22 | 22/22 operaciones | 26 invocaciones y hechos contrastados en sesiones, citas, privilegios, seguimiento, informes y consulta. |
| AU-01 y AU-02 | 14/14 decisiones y 6/6 bordes | Sesión, actor, rol, permiso y límites de vida e inactividad según las tablas de §6. |
| PW-01 Each-Use | 6/6 niveles | Abrir CU00, cerrar CU00, cambiar rol CU18 y crear informe CU09, junto con fallo de reloj y fallo de anexado. |
| PW-01 Pairwise | 8/8 parejas factibles | Se verificó el producto de los cuatro niveles de operación por los dos fallos en las ocho filas superadas del CSV y de Surefire. |

Cada-uso y Pairwise se limitan a las dimensiones y niveles del catálogo de CU19. Las matrices de dominio clínico de CU07 y CU09 conservan su propio alcance.

### 12.5. JaCoCo

Se contrastaron los contadores `LINE` y `BRANCH` de JaCoCo con el XML por módulo y clase. Los agregados de la feature suman contadores de clases Java y clases internas una vez. Cuando un nombre de la tabla identifica un archivo Java, la fila consolida sus clases internas. Los porcentajes de clases compartidas reflejan la ejecución global.

| Ámbito | Líneas cubiertas / totales | Ramas cubiertas / totales |
|---|---:|---:|
| Cliente global | 6.920 / 7.353 (94,11 %) | 2.426 / 2.940 (82,52 %) |
| Servidor global | 3.383 / 3.475 (97,35 %) | 1.625 / 1.791 (90,73 %) |
| Servidor, clases nuevas | 148 / 149 (99,33 %) | 95 / 96 (98,96 %) |
| Servidor, clases de producción existentes modificadas | 1.103 / 1.137 (97,01 %) | 469 / 521 (90,02 %) |
| Cliente, archivo de producción existente modificado | 200 / 234 (85,47 %) | 67 / 95 (70,53 %) |

| Clase o archivo Java | Ámbito | Líneas | Ramas |
|---|---|---:|---:|
| `EstadoAuditoria` | servidor, nueva | 1/1 | — |
| `EventoAuditoria` | servidor, nueva | 5/5 | 2/2 |
| `GestionAuditoriaAdaptador` | servidor, nueva | 29/29 | 12/12 |
| `HechoAuditoria` | servidor, nueva | 77/78 | 77/78 |
| `RegistradorAuditoria` | servidor, nueva | — | — |
| `RepositorioEventosAuditoria` | servidor, nueva | — | — |
| `RepositorioEventosAuditoriaEnMemoria` | servidor, nueva | 12/12 | — |
| `ServicioAuditoria` | servidor, nueva | 24/24 | 4/4 |
| `VistaRolesPermisos` | cliente, modificada | 200/234 | 67/95 |
| `CitasPacienteProtegida` | servidor, modificada | 81/81 | 49/59 |
| `ComposicionCitasAdministrativas` | servidor, modificada | 129/131 | 9/12 |
| `ComposicionSeguridad` | servidor, modificada | 37/37 | 4/4 |
| `GestionInformesImagenesAdaptador` | servidor, modificada | 108/111 | 62/68 |
| `PoliticaAutorizacion` | servidor, modificada | 46/46 | 42/48 |
| `PrescripcionSeguimientoAdaptador` | servidor, modificada | 80/82 | 35/36 |
| `RepositorioInformesMedicos` | servidor, modificada | 13/14 | 4/4 |
| `RutaProtegida` | servidor, modificada | 19/19 | — |
| `ServicioInformesImagenes` | servidor, modificada | 81/85 | 19/20 |
| `ServicioRolesPermisos` | servidor, modificada | 166/171 | 90/100 |
| `ServicioSeguimientoPeriodico` | servidor, modificada | 87/87 | 43/44 |
| `ServicioSesiones` | servidor, modificada | 194/207 | 86/94 |
| `ServicioSolicitudesMedico` | servidor, modificada | 62/66 | 26/32 |

Las filas sin contadores ejecutables se indican con guion. `RegistradorAuditoria` y `RepositorioEventosAuditoria` son interfaces. No hay un XML JaCoCo propio para contratos; sus comprobaciones funcionales se registran en servidor. En ambos módulos con datos se superan los mínimos del POM de 75 % de líneas y 65 % de ramas, y los objetivos de equipo de más del 80 % de líneas y al menos el 65 % de ramas.

El cruce de las líneas añadidas o modificadas respecto a `8fe585a` con los contadores fuente detecta caminos pendientes. Entre ellos están la longitud excesiva de identificadores de privilegios en `HechoAuditoria` (131–132), las entradas DTO nulas y el fallo no contractual de CU09 en `GestionInformesImagenesAdaptador` (83, 98 y 159–162), y la clave profesional vacía o fallo de resolución de CU07 en `PrescripcionSeguimientoAdaptador` (123–125). El CSV de caminos registra archivo, línea e instrucciones y ramas cubiertas o pendientes.

### 12.6. Duplicación CPD

Se verificó `mvn -B org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd` con motor PMD 7.7.0 y mínimo predeterminado de 100 tokens. Se contabilizan líneas físicas del Java de producción bajo `src/main/java`, incluidos blancos y comentarios, sin pruebas ni código generado. Cada ocurrencia aporta el intervalo inclusivo `line…endline`. Si falta `endline`, se utiliza `line + duplication.lines - 1`. Se toma la unión de pares archivo y línea para deduplicar solapamientos. Se contrastaron los tres XML con los XML de una copia de la base `8fe585a` y se verificó la igualdad de fragmentos, rutas relativas e intervalos de los grupos de cliente. El porcentaje global divide la suma de las líneas únicas duplicadas por la suma de los denominadores. Es la métrica local CPD descrita en README.

| Módulo | Grupos actuales / base | Archivos afectados | Líneas duplicadas únicas / físicas | % físico | % con líneas no vacías |
|---|---:|---:|---:|---:|---:|
| Contratos | 0 / 0 | 0 | 0 / 1.392 | 0,00 % | 0,00 % |
| Cliente | 3 / 3 | 5 | 136 / 14.446 | 0,94 % | 1,10 % |
| Servidor | 0 / 0 | 0 | 0 / 9.154 | 0,00 % | 0,00 % |
| **Reactor** | **3 / 3** | **5** | **136 / 24.992** | **0,54 %** | **0,64 %** |

Los denominadores alternativos, siguiendo el criterio de líneas no vacías de CU07, son 1.172, 12.319 y 7.822, con un total de 21.313. Se cumple el objetivo inferior al 3 %. Los tres grupos actuales son preexistentes. El CSV de ocurrencias identifica cinco archivos y seis intervalos. La comparación no detectó grupos nuevos ni alterados atribuibles a CU19.

### 12.7. Diff completo y cambios de cliente

| Ámbito comparado con `8fe585a` | Nuevos | Modificados | Eliminados |
|---|---:|---:|---:|
| Producción de contratos | 10 | 1 | 0 |
| Producción de servidor | 8 | 13 | 0 |
| Producción de cliente | 0 | 1 | 0 |
| Pruebas y auxiliares bajo servidor | 15 | 3 | 0 |
| Documentación de CU19 | 3 | 0 | 0 |
| **Total, incluido el árbol de trabajo** | **36** | **18** | **0** |

El diff comprometido de `8fe585a..25810a9` tiene 42 archivos. Las 12 altas sin seguimiento de esta fase completan los 54 archivos del inventario. La actualización de este catálogo afecta a un archivo que ya figura como adición respecto a la base.

- **Altas de producción:** los contratos `GestionAuditoria`, `EventoAuditoriaDto`, `ErrorAuditoria`, `CertezaEfectoAuditoria`, `CodigoErrorAuditoria`, `MotivoAuditoria`, `OperacionAuditoria`, `OrigenAuditoria`, `ResultadoAuditoria` y `TipoObjetoAuditoria`. En servidor, las altas son las ocho filas de producción nueva de §12.5.
- **Modificaciones de producción:** `PermisoFuncional` en contratos, `VistaRolesPermisos` en cliente y las trece filas de clases modificadas de servidor en §12.5. No hay cambios en POM ni versiones.
- **Pruebas preexistentes modificadas en commits anteriores:** `ContratosCu18Test`, `FixtureCu18` y `Cu18RolesPermisosSwingIntegracionTest`, todos bajo servidor. Ajustan expectativas o datos de catálogo a 27 permisos y conservan la regresión del montaje histórico. Las altas de prueba son las tres clases del bloque 1 y las doce fuentes inventariadas en §12.2.
- **Documentación:** los dos archivos de diseño de servidor y este catálogo.
- **Aclaración de cliente:** `VistaRolesPermisos.java` es un archivo de producción efectivamente modificado. Añade una rama al `switch` para el rótulo «Auditar actividades y accesos» de CU18. La cobertura **200/234 líneas y 67/95 ramas** suma la clase y sus internas medidas en la regresión de cliente. La clase principal aislada tiene **191/220 líneas y 62/87 ramas**. La rama incorpora una etiqueta en la vista existente de CU18 y la aplicación cliente de CU19 sigue pendiente.

### 12.8. Incidencias, límites y evidencias

- **D-01:** implementado en `a5fbcc7`. Las fronteras omiten IDs de dominio opcionales fuera de formato dentro del `Supplier`; el modelo conserva la validación estricta. SE-08 e IM-06 acreditan omisión selectiva, persistencia intacta y diagnóstico inalterado en CU07 y CU09.
- **D-02:** implementado en `a5fbcc7`, pendiente de ratificación formal. El resultado interno de la decisión sincronizada diferencia inserción de recuperación equivalente. MO-07 (61–62) e IM-07 (1–3) acreditan la semántica ejecutada, incluidos conflicto y concurrencia.
- **IM-02:** en la primera ejecución dirigida, la variante «ajena» esperaba `ACCESO_DENEGADO` y la consulta retornó porque la cuenta usada era solicitante de la prueba. La fixture final usa M03, acreditado y ajeno a la solicitud y a la realización, y mantiene el oráculo de denegación. La variante pasó en los informes conservados. La corrección fue de prueba.
- **Límites de composición:** los repositorios y el registro en memoria se pierden al reiniciar. La publicación clínica y el anexado de auditoría tienen fronteras distintas. PW-01 y CF acreditan los escenarios inyectados. Quedan fuera persistencia duradera, pruebas de caída abrupta, transporte, integración ejecutable y controles operativos de [#106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106), y el cliente de CU19.

| Evidencia local | Ubicación desde la raíz |
|---|---|
| Surefire XML y texto | `cliente/target/surefire-reports/` y `servidor/target/surefire-reports/`. No se generó HTML de Surefire en esta ejecución. |
| JaCoCo XML y HTML | `cliente/target/site/jacoco/{jacoco.xml,index.html}` y `servidor/target/site/jacoco/{jacoco.xml,index.html}`. |
| CPD actual | `contratos/target/cpd.xml`, `cliente/target/cpd.xml` y `servidor/target/cpd.xml`. |
| CPD de referencia | `servidor/target/cu19-evidencias/cpd-base-{contratos,cliente,servidor}.xml`. |
| Trazabilidad y análisis derivados | `servidor/target/cu19-evidencias/`: `trazabilidad.csv`, `jacoco-clases.csv`, `jacoco-caminos-cu19-sin-cubrir.csv`, `cpd-resumen.csv` y `cpd-ocurrencias.csv`. |

Los informes siguen disponibles en `target`. Antes de ejecutar una futura tarea que los sobrescriba, conservar una copia de los directorios Surefire, los informes JaCoCo, los XML de CPD y `cu19-evidencias` fuera de `target`. La revisión queda abierta a conformidad humana, versionado y PR del servidor.
