# Decisiones del proyecto

## D-001 · Agente de IA y entorno de desarrollo para implementar
- **Contexto:** Necesitamos seleccionar un entorno de desarrollo y un agente de IA que dé soporte en la generación de esqueletos de código y pruebas unitarias respetando la arquitectura en Java y Maven.
- **Decisión:** Utilizar Visual Studio Code integrado con la extensión GitHub Copilot Chat.
- **Alternativas:** OpenCode o modelos locales mediante Ollama/LM Studio (menor integración directa o mayor consumo de recursos locales).
- **Motivo:** Convenio académico de la UCLM con GitHub Education que proporciona licencia gratuita para estudiantes y excelente soporte para Java/Maven.
- **Consecuencias:** Coste de licencias de 0 € para el proyecto.

## D-002 Estructura Maven multimódulo
Fecha: 19/10 · It. 0 · Issue: #5
Contexto: hay dos aplicaciones, servidor y cliente, en un mismo repositorio.
Decisión: pom padre radiodiagnostico con dos módulos: servidor y cliente.
Alternativas: dos repositorios separados; un solo módulo conjunto.
Motivo: un mvn verify construye todo y las versiones se fijan una vez en el padre.
Consecuencias: cada módulo con su versión; al cambiar la del padre, actualizar <parent>.

## D-003 · Tratamiento del Inicio de Sesión y SSO corporativo
Fecha: 26/10 - It.1 - Issue: #7
- **Contexto:** El inicio de sesión no aparece como una viñeta independiente en los pacientes o médicos, pero el enunciado exige control de roles y la integración con el inicio de sesión único (SSO) corporativo del hospital.
- **Decisión:** Incluir explícitamente la autenticación como requisito/caso de uso transversal de acceso al sistema y simular la validación del SSO corporativo mediante una interfaz en el servidor.
- **Alternativas:** Asumir que el usuario ya entra autenticado sin modelar el inicio de sesión.
- **Motivo:** Es necesario identificar el rol del actor (Paciente, Médico, Administrativo o Administrador) para mostrarle su vista correspondiente y auditar los accesos a datos clínicos.
- **Consecuencias:** Se diseñará un contrato/interfaz para el servicio de autenticación SSO en la fase de Elaboración.

## D-004 · Arquitectura Cliente-Servidor multimódulo y simulación de sistemas externos
- **Contexto:** El sistema del SESCAM requiere una arquitectura cliente-servidor e integración con sistemas externos del hospital (SSO, HCE, Admisión y RIS/PACS con estándares DICOM/HL7/FHIR).
- **Decisión:** Estructurar el repositorio como un proyecto Maven multimódulo (separando `servidor` y `cliente`, cada uno con su patrón MVC) y simular tanto la comunicación red como los sistemas externos del hospital mediante Interfaces de Java (contratos).
- **Alternativas:** Implementar conexiones reales por sockets/REST y bases de datos externas desde el primer día.
- **Motivo:** Evitar sobreingeniería y deuda técnica, garantizando bajo acoplamiento y alta cohesión (principios SOLID) bajo la premisa de que el ingeniero diseña las interfaces y la IA implementa los contratos.
- **Consecuencias:** El desarrollo de un caso de uso que afecte a ambos lados se dividirá en sub-issues y ramas separadas (`feature/CUxx-servidor` y `feature/CUxx-cliente`).

## D-005 · Roles en el flujo RADIT y control del sesgo de optimismo de la IA
- **Contexto:** El uso de agentes de IA altera los tiempos de desarrollo, pero introduce riesgos de alucinaciones, decisiones arquitectónicas no deseadas (*vibe coding*) y sesgo de optimismo en las estimaciones.
- **Decisión:** El equipo humano asume en exclusiva las disciplinas de Requisitos (R), Análisis (A) y Diseño (D) (incluyendo la aprobación de diagramas PlantUML en Visual Paradigm y la definición de interfaces). El agente de IA reducirá tiempos únicamente en Implementación (I) y codificación de Pruebas (P), bajo supervisión humana (*man in the loop*).
- **Alternativas:** Delegar el diseño arquitectónico o la generación completa de casos de uso sin contratos previos en la IA.
- **Motivo:** Mantener el control de la arquitectura como guardarraíl del proyecto y asegurar que el código generado cumple los contratos diseñados por el equipo.
- **Consecuencias:** En la planificación se reduce el tiempo de codificación pura, pero se mantiene un margen de horas humanas obligatorio para la revisión de Pull Requests, inspección de código y verificación de pruebas.

## D-006 · Simulación de persistencia de citas en memoria
- **Contexto:** El CU01 exige que el paciente pueda consultar y gestionar citas. Aún no hemos llegado a la fase de integración con una base de datos real.
- **Decisión:** Utilizar estructuras de datos en memoria (como listas estáticas en Java) dentro de las implementaciones Mock para simular la persistencia de las citas durante la fase de Elaboración.
- **Alternativas:** Configurar y conectar una base de datos real (MySQL o H2) mediante JDBC/JPA.
- **Motivo:** Evitar bloqueos técnicos por configuración de BBDD en las primeras iteraciones y cumplir con la D-004 (simulación mediante interfaces).
- **Consecuencias:** Los datos no persistirán entre ejecuciones, pero es suficiente para que las pruebas de JUnit validen la lógica de negocio.

## D-007 · Formato temporal y estado de lectura de las notificaciones

- **Contexto:** El CU02 necesita registrar cuándo se envía cada notificación y distinguir entre notificaciones leídas y pendientes.
- **Decisión:** Representar la fecha de envío mediante `java.time.LocalDateTime` y el estado mediante un indicador booleano `leida`, inicialmente establecido a `false`. La operación de marcado como leída será idempotente.
- **Alternativas:** Utilizar `String` para las fechas, usar `java.util.Date` o modelar un conjunto de estados más amplio.
- **Motivo:** `LocalDateTime` proporciona una representación tipada y clara, mientras que el estado booleano cubre las necesidades actuales del caso de uso sin introducir complejidad innecesaria.
- **Consecuencias:** Las notificaciones dispondrán de fechas y estados consistentes, pero no se representará todavía la zona horaria ni un historial de cambios de estado.

## D-008 · Estados y fechas de las citas

- **Contexto:** El CU01 necesita representar la fecha y hora de cada cita, así como controlar su ciclo de vida durante la consulta, confirmación, solicitud de cambio y cancelación.
- **Decisión:** Representar la fecha mediante `java.time.LocalDateTime` y controlar el ciclo de vida con el enumerado `EstadoCita`, cuyos estados serán `PROGRAMADA`, `CONFIRMADA`, `CAMBIO_SOLICITADO`, `CANCELADA` y `REALIZADA`.
- **Alternativas:** Utilizar fechas como `String`, emplear un estado textual libre o persistir las transiciones en una base de datos real.
- **Motivo:** `LocalDateTime` proporciona una representación tipada y `EstadoCita` evita valores inconsistentes, manteniendo el modelo sencillo durante la fase de Elaboración.
- **Consecuencias:** Las citas tendrán fechas y estados controlados por el dominio, pero no se almacenará todavía un historial de transiciones ni información de zona horaria.

## D-009 · Formato temporal y propiedad del historial de pruebas

- **Contexto:** El CU[03] representa pruebas realizadas con fechas y debe impedir que un paciente consulte pruebas asociadas a otro paciente.
- **Decisión:** Representar la fecha de realización mediante `java.time.LocalDateTime` y restringir las consultas de detalle comprobando simultáneamente el DNI del paciente y el identificador de la prueba.
- **Alternativas:** Utilizar `String` o `java.util.Date` para las fechas, o comprobar únicamente el identificador de la prueba.
- **Motivo:** `LocalDateTime` permite representar de forma tipada fecha y hora, mientras que la comprobación conjunta de propietario e identificador garantiza la separación de historiales entre pacientes.
- **Consecuencias:** Las pruebas tendrán una fecha tipada y el acceso quedará limitado al propietario, pero en esta fase no se almacenará zona horaria ni se auditará todavía cada consulta.

## D-010 · Estados, fechas y validaciones de incidencias y encuestas

- **Contexto:** El CU04 necesita registrar incidencias y encuestas de satisfacción asociadas a un paciente.
- **Decisión:** Representar las fechas mediante `java.time.LocalDateTime`, iniciar toda incidencia en estado `ABIERTA` y restringir las puntuaciones de las encuestas al intervalo [1, 5]. El comentario de una encuesta no podrá ser nulo, aunque podrá estar vacío.
- **Alternativas:** Utilizar fechas como `String`, emplear un estado textual libre o permitir puntuaciones fuera del intervalo definido.
- **Motivo:** `LocalDateTime` proporciona una representación temporal tipada, `EstadoIncidencia` evita estados inconsistentes y las validaciones mantienen la integridad del dominio.
- **Consecuencias:** Las incidencias y encuestas tendrán datos consistentes y validaciones claras, aunque no se almacenará todavía un historial de cambios de estado ni una persistencia real.

## D-0011 Desviación controlada para validación del protocolo (CU00–CU04) y retorno a la planificación PUD
Fecha: 23/11/2026 | It.: Elaboración | Acta: [Acta 07](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Actas-de-reuniones)

- **Contexto:** De acuerdo con la planificación definida en el *Trabajo Teórico 1*, tras finalizar la Iteración 1 (CU00 - Inicio de sesión), el equipo debía completar la Fase de Elaboración ejecutando en orden las iteraciones 2 a 5 (CU12, CU17, CU06 y CU20) para cerrar la línea base de arquitectura (`v0.1.0`). No obstante, tras elaborar la *Guía Completa Paso a Paso para Resolver un Caso de Uso (ISO2)*, el equipo adelantó por inercia numérica la implementación de los casos de uso del actor Paciente (CU01, CU02, CU03 y CU04), correspondientes originalmente a las iteraciones 8, 15, 14 y 17 de la Fase de Construcción.
- **Decisión:**
  1. **Conservar CU01–CU04 como piloto de validación del flujo de trabajo:** Mantener el código, los contratos, los *mocks* en `src/mock/java` y las baterías de tests JUnit 6 ya verificados en CI, reconociéndolos formalmente como prueba piloto que ha permitido validar la *Guía de Casos de Uso*, la estructura Maven multimódulo, los informes de Surefire/JaCoCo y el flujo de Pull Requests antes de escalar el desarrollo en paralelo entre las 6 integrantes.
  2. **Retomar de inmediato el orden arquitectónico del *Trabajo Teórico 1*:** Reanudar la Fase de Elaboración completando en su orden exacto **CU12** (It. 2), **CU17** (It. 3), **CU06** (It. 4) y **CU20** (It. 5) para cerrar y etiquetar formalmente la *release* **`v0.1.0`** (Línea base de arquitectura), y continuar después con la secuencia exacta de la Fase de Construcción (`v0.2.0` a `v0.7.0`).
  3. **Revisión, ajuste e integración obligatoria de CU01–CU04 en sus iteraciones originales:** Cuando la ejecución del proyecto alcance las iteraciones planificadas para los casos de uso adelantados —**CU01** en It. 8 (`v0.2.0`), **CU03** en It. 14 (`v0.4.0`), **CU02** en It. 15 (`v0.5.0`) y **CU04** en It. 17 (`v0.5.0`)—, no se darán por cerrados automáticamente: se abrirá una tarea de revisión para auditarlos bajo principios SOLID, alinearlos con los controles de calidad de `PC-01` (seguridad, interoperabilidad y tolerancia a fallos) e integrarlos con las entidades y servicios reales ya construidos (pacientes, catálogo de pruebas, agendas e informes).
- **Alternativas:**
  1. *Descartar y borrar* todo el trabajo ya implementado y probado de CU01–CU04 para volver a programarlo desde cero en sus iteraciones correspondientes.
  2. *Abandonar la planificación del Trabajo Teórico 1* y continuar desarrollando el resto de requisitos en orden numérico (CU05 a CU21).
- **Motivo:** Descartar código ya diseñado por humanos, probado con JUnit 6 y validado en CI supondría una pérdida innecesaria de esfuerzo y trazabilidad. Por otro lado, continuar en orden numérico rompería el enfoque centrado en la arquitectura del PUD y obligaría a construir funcionalidades dependientes sin haber definido antes la línea base (pacientes, catálogo de pruebas, solicitudes e integración con sistemas externos). La solución adoptada corrige el desvío de forma transparente, aprovecha lo ya validado y restablece la coherencia entre la memoria teórica y el repositorio.
- **Consecuencias:**
  - El historial de GitHub refleja con honestidad el piloto inicial (CU00–CU04) y la corrección de rumbo hacia la planificación PUD.
  - Se garantiza el cierre real de la línea base arquitectónica (`v0.1.0`) antes de avanzar en la Fase de Construcción.
  - Los casos de uso CU01, CU02, CU03 y CU04 recibirán una segunda pasada de refactorización SOLID e integración en sus respectivas *releases* (`v0.2.0`, `v0.4.0` y `v0.5.0`), elevando su calidad y acoplamiento real con el resto del sistema.
## D-0012 — Refactorización de la arquitectura y separación de responsabilidades

- **Fecha:** 30/11/2026.
- **Acta:** [https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Actas-de-reuniones].
- **Rama de referencia:** develop.
- **SHA previo a la refactorización:** `7f03df2ff7cfac6c9a6b8d253ceb047baf4d30ca`.

### Contexto

Tras las observaciones realizadas por la profesora y la reunión de seguimiento del 30 de noviembre de 2026, se ha identificado que parte de la lógica de negocio de los casos de uso existentes está implementada en clases Mock, lo que dificulta la separación de responsabilidades y provoca que las pruebas unitarias comprueben implementaciones simuladas en lugar de las funcionalidades reales del sistema.

### Decisión

Se acuerda realizar una refactorización de la arquitectura existente siguiendo los siguientes principios:

- Implementar la lógica de negocio en servicios reales.
- Organizar las clases en paquetes según sus responsabilidades: modelo, servicio, persistencia, controlador e integración.
- Definir interfaces para las dependencias externas cuando sean necesarias.
- Aplicar la inyección de dependencias mediante el constructor cuando corresponda.
- Utilizar Mocks únicamente cuando sea necesario simular dependencias, especialmente servicios externos.
- Evitar la creación de interfaces y Mocks innecesarios.
- Realizar las pruebas unitarias sobre los servicios reales.

### Justificación

Esta decisión permite mejorar la separación de responsabilidades, reducir el acoplamiento entre componentes, facilitar la mantenibilidad del código y comprobar de forma independiente las reglas de negocio.

Además, permitirá sustituir las dependencias simuladas por implementaciones reales sin modificar la lógica de negocio de los servicios.

### Consecuencias

Se revisarán los casos de uso existentes y se realizarán las correcciones necesarias mediante ramas bugfix.

Se actualizarán los diagramas, contratos y pruebas afectados por la refactorización.

El esfuerzo adicional y las desviaciones derivadas de esta decisión se documentarán en la página Planificación de la Wiki, conservando la planificación inicial y siguiendo la replanificación acordada por el equipo.

### Documentación relacionada

- [Commit anterior a la refactorización](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/7f03df2ff7cfac6c9a6b8d253ceb047baf4d30ca).
- [Planificación del proyecto](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Planificaci%C3%B3n).

## D-0013 — Arquitectura común del cliente y contratos compartidos

- **Fecha:** 02/12/2026.
- **Iteración:** 1.
- **Fase:** Elaboración.
- **Acta:** [Actas de reuniones](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Actas-de-reuniones).
- **Issue:** [#64 - Implementación del cliente de autenticación SSO](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/64).

### Contexto

Tras la refactorización de los servicios del servidor conforme a la decisión D-0012, es necesario establecer una arquitectura común para el desarrollo del módulo cliente de los casos de uso.

Actualmente, el proyecto dispone de dos módulos Maven, servidory cliente. El servidor contiene las funcionalidades implementadas,mientras que el cliente todavía no dispone de una estructura
de presentación desarrollada.

La implementación de los clientes por diferentes integrantes del equipo requiere establecer una organización común que garantice la coherencia arquitectónica, la reutilización de componentes y la separación de responsabilidades.

Asimismo, es necesario definir un mecanismo que permita compartir los contratos de comunicación entre cliente y servidor sin generar dependencias circulares ni duplicar código.

### Decisión

Se establece la siguiente arquitectura:

- Utilizar Java 21 y Java Swing para implementar las interfaces gráficas del cliente.

- Aplicar el patrón MVC (Modelo-Vista-Controlador), conforme a la decisión D-004.

- Incorporar un módulo Maven denominado `contratos`, destinado a compartir las interfaces y los tipos de intercambio necesarios entre cliente y servidor.

- Establecer dependencias unidireccionales de producción desde los módulos `cliente` y `servidor` hacia el módulo `contratos`.

- Evitar dependencias circulares y el acoplamiento directo entre las implementaciones de producción del cliente y del servidor, permitiendo su composición en entornos controlados de pruebas.

- Aplicar la inyección de dependencias mediante constructor cuando corresponda.

- Mantener la simulación de la comunicación mediante interfaces Java, conforme a D-004.

- Utilizar Mocks exclusivamente cuando sea necesario simular dependencias durante las pruebas.

- Realizar las pruebas unitarias sobre las implementaciones reales mediante JUnit y verificar su cobertura con JaCoCo.

### Organización del módulo cliente

El código fuente del cliente se organizará bajo el paquete `es.uclm.esi.iso2.cliente`, utilizando los siguientes paquetes según las responsabilidades de sus componentes:

- `modelo`: datos y estados necesarios para la presentación y la gestión de la sesión del usuario.

- `vista`: ventanas, paneles y componentes gráficos implementados mediante Java Swing.

- `controlador`: coordinación de las acciones del usuario y comunicación entre las vistas y los componentes necesarios.

- `integracion`: componentes encargados de adaptar la comunicación con el servidor.

- `navegacion`: gestión del acceso y los cambios entre las diferentes pantallas de la aplicación.

- `configuracion`: arranque de la aplicación y composición de sus dependencias.

Los paquetes y las clases se incorporarán progresivament según las necesidades reales de los casos de uso, evitando crear componentes e interfaces innecesarios.

### Separación de los modelos y contratos

Se mantienen los principios de separación de responsabilidades establecidos en D-0012 y se amplían al módulo cliente.

- El modelo del servidor conservará las entidades de dominio, sus comportamientos, estados y validaciones propias.

- Los servicios del servidor coordinarán las operaciones correspondientes a los casos de uso.

- El modelo del cliente contendrá los datos y estados necesarios para la presentación y la sesión.

- El módulo `contratos` contendrá exclusivamente las interfaces, enumerados y objetos de transferencia de datos (DTO) necesarios para la comunicación entre cliente y servidor.

- El módulo `contratos` no contendrá lógica de negocio, persistencia ni componentes gráficos.

- No se trasladarán automáticamente las entidades de dominio del servidor al módulo `contratos`.

- La incorporación de contratos compartidos será progresiva, respetando los casos de uso ya implementados y evitando modificaciones innecesarias.

- La lógica de negocio y la autorización permanecerán bajo responsabilidad del servidor.

### Comunicación entre cliente y servidor

La comunicación se definirá mediante contratos Java compartidos entre ambos módulos.

El cliente utilizará dichos contratos para solicitar las operaciones correspondientes, sin acceder directamente a las implementaciones internas de los servicios, repositorios o entidades de dominio del servidor.

Durante la fase de Elaboración, la comunicación podrá verificarse mediante pruebas de integración que conecten los componentes reales del cliente y del servidor en un entorno controlado.

#### Composición para pruebas de integración y demostración

Para facilitar la verificación conjunta de los componentes del sistema, se establece la siguiente organización:

- Incorporar una dependencia Maven desde el módulo `servidor` hacia el módulo `cliente` exclusivamente con alcance `test`.

- Mantener las dependencias de producción de ambos módulos dirigidas hacia el módulo `contratos`.

- Alojar las pruebas de integración entre cliente y servidor bajo `servidor/src/test/java`, organizadas por caso de uso.

- Permitir la creación de lanzadores gráficos de demostración dentro del entorno de pruebas, sin incorporarlos a los artefactos de producción.

- Realizar la composición de los componentes mediante inyección de dependencias, utilizando las interfaces compartidas.

- Simular la comunicación entre cliente y servidor dentro de una misma JVM, conforme a D-004.

- Reutilizar los Mocks existentes para simular exclusivamente las dependencias externas del sistema.

- Evitar la incorporación de una dependencia inversa que pueda generar ciclos entre los módulos Maven.

Esta organización permite verificar la colaboración entre los componentes reales del cliente y del servidor, reutilizando los dobles de prueba existentes y evitando la duplicación de código o la creación innecesaria de módulos adicionales.

Las pruebas de integración se incorporarán progresivamente conforme se complete la implementación del cliente y del servidor de cada caso de uso.

El entorno de demostración permitirá realizar comprobaciones visuales y funcionales sin depender de la disponibilidad de los sistemas externos del hospital.

El módulo de contratos establece una frontera común entre ambas aplicaciones, pero no proporciona por sí mismo un mecanismo de comunicación de red.

La integración simulada no acredita una comunicación real entre procesos independientes ni una conexión efectiva con los sistemas externos.

La composición ejecutable del sistema y el mecanismo de comunicación entre procesos deberán concretarse antes de considerar finalizada la integración del producto.

### Aplicación inicial en CU00

El caso de uso CU00, correspondiente al inicio de sesión mediante autenticación SSO, será el primero en aplicar esta arquitectura y servirá como referencia para el desarrollo de los restantes casos de uso.

Inicialmente, se revisará la incorporación al módulo `contratos` de los siguientes elementos:

- Interfaz `AutenticacionSSO`.
- Enumerado `Rol`.

Se conservará el comportamiento funcional del servicio de autenticación previamente implementado, evitando
modificaciones innecesarias de su contrato.

El servicio `AutenticacionSSOService` y la interfaz `ProveedorSSO` permanecerán en el servidor.

El cliente será responsable de gestionar la presentación del formulario de inicio de sesión, solicitar la
autenticación y mostrar la vista correspondiente al rol devuelto por el servidor.

La sesión del cliente no almacenará contraseñas.

La navegación según el rol no sustituirá los mecanismos de autorización que deberán comprobarse en el servidor.

### Alternativas

- Utilizar JavaFX para desarrollar las interfaces gráficas.
- Utilizar una interfaz basada exclusivamente en consola.
- Establecer una dependencia directa del cliente respecto a las implementaciones del servidor.
- Duplicar las interfaces y los tipos de comunicación en ambos módulos.
- Implementar directamente una comunicación mediante REST o sockets.

### Justificación

Java Swing permite desarrollar interfaces gráficas utilizando las bibliotecas incluidas en Java 21, evitando incorporar dependencias externas adicionales.

La aplicación del patrón MVC facilita la separación entre la presentación, el estado del cliente y la coordinación de las acciones del usuario, mejorando la mantenibilidad y la capacidad de realizar pruebas independientes.

La creación del módulo `contratos` permite compartir los elementos necesarios para la comunicación entre cliente y servidor, reduciendo el acoplamiento y evitando la duplicación de código.

Esta arquitectura facilita el desarrollo paralelo de los casos de uso por los integrantes del equipo, manteniendo una estructura común y respetando los principios SOLID y las decisiones arquitectónicas previamente adoptadas.

### Consecuencias

- Se amplía la estructura Maven definida en D-002 mediante la incorporación del módulo `contratos`.

- Se concreta la arquitectura cliente-servidor definida en D-004.

- Se mantienen y amplían los principios de separación de responsabilidades establecidos en D-0012.

- Se actualizarán los archivos POM y los diagramas de arquitectura afectados.

- Los integrantes del equipo utilizarán una estructura común para implementar los clientes de sus casos de uso.

- Los contratos compartidos se incorporarán progresivamente según las necesidades del proyecto.

- Se conservarán las entidades, servicios y repositorios del servidor que no requieran modificaciones.

- Se realizarán pruebas de regresión para verificar que los cambios arquitectónicos no afectan negativamente a las funcionalidades existentes.

- Se realizarán pruebas unitarias del cliente y pruebas de integración entre ambos módulos.

- Los cambios arquitectónicos serán revisados y aprobadospor los integrantes del equipo antes de su integración en `develop`.

- El esfuerzo adicional derivado de esta decisión seregistrará en la planificación del proyecto, manteniendo la trazabilidad mediante Issues, commits y Pull Requests.

## D-0014 — Sesiones autenticadas del servidor para CU01

**Estado:** propuesta pendiente de ratificación por el equipo.

**Ámbito:** CU01, RF01, issue #82, fase de Construcción, iteración 2 y release objetivo `v0.2.0`.

### Contexto

CU01 necesita conocer el DNI y el rol verificados del paciente en cada operación. CU00 comprueba las credenciales y devuelve el rol mediante `AutenticacionSSO.autenticar(dni, contrasena): Rol`. Los clientes existentes dependen de esa firma. El servidor de citas necesita además controlar la vigencia de la identidad y revocarla al cerrar sesión.

### Decisión propuesta

- Incorporar el contrato independiente `GestionSesiones` para abrir y cerrar sesiones. La apertura delega la validación en `AutenticacionSSOService` y su `ProveedorSSO`, conservando el contrato de CU00 y sus consumidores.
- Emitir una referencia opaca con 256 bits generados por `SecureRandom`. El registro en memoria la indexa por su huella SHA-256 y guarda el principal con el DNI validado y el rol devuelto por SSO, además de las marcas de creación y última actividad. El registro excluye contraseñas y referencias en claro. El DTO entrega la referencia al cliente al abrir sesión y la omite de su representación textual.
- Ligar el contrato `CitasPaciente` a la referencia en la composición de servidor. En cada llamada, `IdentidadPaciente` resuelve la sesión en el servidor. La admisión exige que la sesión esté vigente y su rol sea `PACIENTE`. El servicio de citas comprueba la titularidad antes de modificar.
- Aplicar **30 minutos de inactividad** y **8 horas de vida absoluta**, ambos configurables. La expiración se calcula por tiempo transcurrido con una fuente monotónica inyectable, basada en `System.nanoTime` en producción. `Clock` aporta las marcas de fecha y hora. La admisión actualiza la última actividad y conserva el origen de la vida absoluta.
- Revocar la referencia de forma atómica e idempotente al cerrar sesión. Una operación admitida antes de expirar o revocar conserva el principal para completar su ejecución o restauración. Las peticiones posteriores se deniegan antes de acceder a los repositorios. El monitor de sesiones se libera antes de adquirir los monitores de citación.

### Alternativas consideradas

- Ampliar el resultado del contrato SSO existente para devolver identidad y sesión. Esto requeriría adaptar a sus consumidores.
- Solicitar credenciales en cada operación de citas. Aumentaría el manejo de credenciales e impediría un flujo de cierre de sesión centralizado.
- Emitir tokens autocontenidos con firma. Para igualar la revocación inmediata se necesitaría coordinar su invalidación en el servidor.

### Justificación

El contrato separado reutiliza la verificación de CU00 y permite que cada cliente adopte las sesiones en su propia evolución. El registro de servidor centraliza la vigencia y la revocación. Una referencia opaca limita la información expuesta al cliente. El tiempo monotónico mantiene los plazos ante ajustes del reloj de pared.

### Consecuencias y límites

- La integración actual se ejecuta en una única JVM. Las sesiones residen en memoria, se pierden al reiniciar y no se comparten entre procesos. El transporte y su protección requieren una decisión posterior.
- Los clientes existentes conservan sus contratos. La adopción por el cliente de CU01 queda para su implementación.
- Los plazos y la política de operaciones en curso quedan pendientes de ratificación. Deben acordarse por separado el efecto de las bajas de CU12 y la consulta administrativa del motivo de cambio.
- Si un proveedor SSO admite alias, deberá proporcionar o confirmar el DNI canónico antes de usarlo para identificar a un paciente.

### D-0015 — Retorno obligatorio a `develop` en dos Pull Requests tras cada release (`release/x.y.z` -> `develop` y `chore/version-x.y.z-SNAPSHOT` -> `develop`)

- **Contexto:** Tras publicar una versión estable sin `-SNAPSHOT` en `main`, `develop` debe reincorporar los cambios de estabilización y versionado de la release y volver a trabajar con sufijos `-SNAPSHOT` para la siguiente iteración sin modificar `main`.
- **Decisión:** Estandarizar el cierre de releases en dos PRs hacia `develop`: primero integrar `release/x.y.z` -> `develop` mediante *Create a merge commit* sin borrar la rama de release, y segundo abrir una rama `chore/version-x.y.z-SNAPSHOT` para incrementar en `+1` las versiones con `-SNAPSHOT` manteniendo `main` congelada en la versión definitiva.
- **Alternativas:** (a) Fusionar directamente `main` sobre `develop` dejando `develop` sin sufijo `-SNAPSHOT` hasta el siguiente cambio funcional; (b) modificar versiones en `main` tras la etiqueta; (c) eliminar la rama `release/x.y.z` tras el merge.
- **Motivo:** Cumplir Git Flow y Semantic Versioning evitando trabajar sobre versiones ya liberadas, alterar el estado estable de `main` o perder trazabilidad de las ramas de release.
- **Consecuencias:** `main` permanece congelada en cada versión definitiva (`0.7.0`, `1.0.0`, etc.) mientras `develop` queda inmediatamente preparada en modo desarrollo (`1.0.0-SNAPSHOT`, `1.1.0-SNAPSHOT`, etc.) con dos PRs auditables por release.

---

### D-0016 — Resolución de inversión en el orden de Pull Requests durante el cierre de `v1.0.0` (14/12/2026 — Iteración 8)

- **Contexto:** Al crear el Pull Request desde `release/1.0.0` (`82d8036`), se mantuvo por error la rama base por defecto (`develop`) en lugar de `main`, fusionándose primero en `develop`.
- **Decisión:** Conservar dicho merge como el primer PR de retorno (`release/1.0.0` -> `develop`) sin reescribir el historial de `develop`; abrir y fusionar a continuación el Pull Request `release/1.0.0` -> `main` (`2b8645a`), reasignar la etiqueta anotada `v1.0.0` a `2b8645a` y publicar la GitHub Release; y completar finalmente el retorno mediante `chore/version-1.1.0-SNAPSHOT` -> `develop`.
- **Alternativas:** (a) Ejecutar `git revert` sobre el merge en `develop` o forzar un `git reset --hard` / `push --force` sobre la rama protegida; (b) crear una nueva rama `release/1.0.1` descartando la `1.0.0`.
- **Motivo:** Evitar `git revert` innecesarios o reescrituras de historial sobre ramas protegidas; al conservarse intacta `release/1.0.0`, invertir el orden produce exactamente el mismo estado final en `main` (`1.0.0`) y `develop` (`1.1.0-SNAPSHOT`).
- **Consecuencias:** Se mantiene íntegro el historial de `develop` y `main`, `v1.0.0` apunta exactamente al commit de integración en `main` (`2b8645a`) y `develop` queda actualizada a `1.1.0-SNAPSHOT`.

---

### D-0017 — Trazabilidad de autoría Git ante desajuste de configuración local con GitHub Copilot (07/12/2026)

- **Contexto:** Durante las primeras iteraciones, la configuración global local (`user.name` / `user.email`) firmó commits locales de `Ana-NH` como `GitHub Copilot <copilot@users.noreply.github.com>`.
- **Decisión:** Corregir la configuración global y local de Git a `Ana Navamuel Hazas <ana.navamuel1@alu.uclm.es>` sin reescribir commits históricos ya fusionados en ramas protegidas (`main`/`develop`), documentando la trazabilidad real mediante los Pull Requests abiertos y revisados por `@Ana-NH`.
- **Alternativas:** Reescribir el historial mediante `git filter-repo` o `git rebase` con cambio de autor y `force push` sobre `develop` y `main`.
- **Motivo:** Preservar la integridad de hashes, etiquetas y reglas de protección de ramas de Git Flow garantizando transparencia total en la auditoría de contribuciones.
- **Consecuencias:** Todos los commits posteriores al 07/12/2026 quedan firmados correctamente con la identidad de la autora y los anteriores mantienen su trazabilidad auditada vía PRs y actas.

---

## D-0018 — Composición de escritorio para la transición a 1.0.1

**Contexto.** D-0013 dejaba pendiente el arranque. En v1.0.0 había 23 demostraciones y ninguna entrada de producción que compartiese los 22 CU. La [issue #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106) figura cerrada. Esta decisión documenta la solución técnica propuesta para revisión humana.

**Decisión.** Un cuarto módulo, `aplicacion`, conoce cliente, servidor y contratos. `Lanzador` crea `Entorno` en la misma JVM, sin transporte remoto. El cliente solo consume contratos. `AplicacionCliente.completa` valida las 22 dependencias y reutiliza el constructor general y el navegador. CU03 se registra también en la ventana común. Se conservan las fábricas parciales y las demos.

**Datos y seguridad.** Un flujo administrativo aporta pacientes, solicitudes, huecos, citas y realizaciones. CU05, CU07 y CU11 comparten prescripciones. CU09 vincula su catálogo sintético a la realización inicial. El servicio de notificaciones lee avisos precargados, sin generación automática por cada cambio de cita. El alta inicial usa una identidad médica sintética solo durante la carga. CU06 resuelve el médico autenticado mediante el directorio. La ventana mantiene una referencia activa y CU03 resuelve su titular en el servidor. Los contratos antiguos de CU12–14, CU17 y CU20 pasan por una comprobación de rol y vigencia en cada llamada. Los demás adaptadores mantienen las comprobaciones de sesión del proyecto. El despacho protegido común aplica los permisos de CU01, CU16, CU18, CU19 y CU21 según `PoliticaAutorizacion`. Se conservan los límites del catálogo de permisos aplicados y de los eventos instrumentados. La composición local presupone una JVM de confianza.

**Ciclo de vida.** El programador de CU07 revisa al arrancar y cada minuto. El cliente crea las vistas en el EDT. Al cerrar sesión se revoca la referencia y se conserva el estado. Al cerrar la ventana el controlador espera las revocaciones, libera la ventana y el montaje cierra el programador. Un fallo de construcción gráfica también solicita el cierre. Los datos se pierden al salir.

**Distribución.** Build Helper añade el directorio de simulación. El compilador selecciona el paquete de aplicación y únicamente ProveedorSSOMock, IntegracionHospitalariaDoble y AlmacenNotificacionesDoble. Shade conserva servicios y recursos de dcm4che sin minimizar e incluye avisos de terceros. La versión padre y el ejecutable pasan a 1.0.1, cliente a 1.22.1 y servidor a 1.14.1 por sus cambios de código. Contratos conserva 0.14.0. Se descartan la concatenación de demos por sus estados independientes y una dependencia cliente → servidor por invertir la separación de D-0013.

**Verificación.** Véanse el [catálogo](docs/pruebas/Transicion-1.0.1.md) y el [diagrama](docs/diagramas/Transicion-1.0.1.puml). Se mantienen JaCoCo al 80 % en líneas y ramas, PMD CPD 3.26.0 con objetivo global inferior al 3 % y revisión del arranque externo.

**Participación de IA.** Codex realizó la auditoría técnica, implementación, pruebas automatizadas, empaquetado y borradores documentales. Una integrante independiente debe verificar el alcance, registrar sus decisiones y aprobar la PR con CI verde antes de integrar.
