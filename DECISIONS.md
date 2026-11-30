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
 ## D-012 · Refactorización de la arquitectura y separación de la lógica de negocio de las dependencias externas

Fecha: 30/11/2026 | It.: Elaboración | Acta: [Acta de reunión del 30/11/2026](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Actas-de-reuniones) | Issue: #XX

**SHA de referencia previo a la refactorización:** `7f03df2ff7cfac6c9a6b8d253ceb047baf4d30ca`.

- **Contexto:** Tras la revisión del proyecto y la reunión de seguimiento con la profesora del 30/11/2026, se ha identificado que parte de la lógica de negocio de los casos de uso desarrollados se encuentra implementada en clases Mock. Como consecuencia, las pruebas unitarias comprueban las implementaciones simuladas en lugar de los servicios reales del sistema. Esta situación requiere revisar la arquitectura existente y corregir las funcionalidades afectadas antes de continuar con el desarrollo.

- **Decisión:**
  1. Implementar las funcionalidades y reglas de negocio de los casos de uso en servicios reales.
  2. Organizar las clases en paquetes diferenciados según sus responsabilidades: modelo, servicio, persistencia, controlador e integración.
  3. Definir interfaces para las dependencias externas que deban utilizar los servicios, aplicando la inversión de dependencias y la inyección mediante constructor cuando corresponda.
  4. Utilizar Mocks exclusivamente cuando sea necesario simular dependencias, especialmente sistemas externos del hospital como SSO, HCE, Admisión y RIS/PACS.
  5. Evitar la creación sistemática de Mocks e interfaces cuando no exista una necesidad arquitectónica que los justifique.
  6. Orientar las pruebas unitarias a comprobar el comportamiento de los servicios reales y sus reglas de negocio.

- **Alternativas:**
  1. Mantener la arquitectura existente, con la lógica de negocio implementada en los Mocks.
  2. Eliminar todo el código desarrollado y comenzar nuevamente la implementación.
  3. Refactorizar progresivamente el código existente, conservando los elementos de dominio, contratos y funcionalidades que sean válidos.

- **Motivo:** La refactorización progresiva permite aprovechar el trabajo realizado, reducir el acoplamiento, aumentar la cohesión de los componentes y mejorar la mantenibilidad del sistema. Asimismo, permite comprobar las reglas de negocio de forma independiente y sustituir las dependencias simuladas por implementaciones reales sin modificar los servicios.

- **Consecuencias:**
  - Se auditarán los casos de uso desarrollados hasta el momento para identificar las correcciones necesarias.
  - Se corregirán los servicios, interfaces, Mocks y pruebas afectados.
  - Se actualizarán los diagramas de análisis y diseño cuando la refactorización modifique la arquitectura existente.
  - Las correcciones se realizarán mediante Issues y ramas `bugfix`, con revisión humana de los Pull Requests.
  - Se revisarán las decisiones D-004 y D-006 para garantizar su correcta aplicación bajo la nueva arquitectura.
  - El esfuerzo adicional derivado de esta decisión se documentará en la replanificación del proyecto, conservando las previsiones iniciales y justificando las desviaciones.

**Documentación relacionada:**

- [Commit de referencia anterior a la refactorización](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/commit/7f03df2ff7cfac6c9a6b8d253ceb047baf4d30ca).
- [Planificación y replanificación del proyecto](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Planificaci%C3%B3n).
- D-004: Arquitectura cliente-servidor multimódulo y simulación de sistemas externos.
- D-006: Simulación de persistencia de citas en memoria.
- D-011: Desviación controlada para validación del protocolo y retorno a la planificación PUD.
