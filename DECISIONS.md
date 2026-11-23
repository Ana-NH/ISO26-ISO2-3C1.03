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

## D-010 · Implementación de Mock en memoria para la gestión de parámetros del sistema

- **Contexto:** Durante la fase de Elaboración para el caso de uso RF17 ("Configurar parámetros del sistema"), es necesario validar la lógica de negocio y las pruebas unitarias sin depender todavía de una capa de persistencia definitiva en base de datos.
- **Decisión:** Utilizar estructuras de datos en memoria (como `Map<String, ParametroSistema>`) dentro de la implementación Mock (`GestionParametrosSistemaMock`) para simular la persistencia y gestión de los parámetros del sistema.
- **Alternativas:** Configurar y conectar una base de datos real (MySQL o H2) desde las primeras iteraciones.
- **Motivo:** Cumplir con la D-004 (simulación mediante interfaces) y evitar bloqueos técnicos por configuración de BBDD, permitiendo que JUnit valide la lógica de negocio de manera aislada y determinista.
- **Consecuencias:** Los parámetros configurados no persistirán entre ejecuciones del servidor, pero es suficiente para superar las pruebas unitarias y de cobertura en esta fase.