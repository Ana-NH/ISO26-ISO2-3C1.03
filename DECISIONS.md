# Decisiones del proyecto

## D-001 · Agente de IA y entorno de desarrollo para implementar
- **Contexto:** Necesitamos seleccionar un entorno de desarrollo y un agente de IA que dé soporte en la generación de esqueletos de código y pruebas unitarias respetando la arquitectura en Java y Maven.
- **Decisión:** Utilizar Visual Studio Code integrado con la extensión GitHub Copilot Chat.
- **Alternativas:** OpenCode o modelos locales mediante Ollama/LM Studio (menor integración directa o mayor consumo de recursos locales).
- **Motivo:** Convenio académico de la UCLM con GitHub Education que proporciona licencia gratuita para estudiantes y excelente soporte para Java/Maven.
- **Consecuencias:** Coste de licencias de 0 € para el proyecto.

## D-002 · Criterio de separación en viñetas de consulta y gestión y mapeo 1:1
- **Contexto:** El enunciado del SESCAM agrupa en una misma viñeta acciones de consulta y de modificación (ej. "Consulta y gestión de sus citas programadas" o "Creación y consulta de informes"). Además, debemos aplicar la regla de simplificación del PUD propuesta.
- **Decisión:** Mantener cada viñeta del enunciado como un bloque cohesivo (o separar consulta y gestión si el equipo prefiere granularidad fina, manteniendo coherencia en toda la tabla) y aplicar estrictamente la relación 1 Requisito Funcional (RF) = 1 Caso de Uso (CU) = 1 Iteración.
- **Alternativas:** Agrupar múltiples requisitos distintos en un mismo caso de uso o desarrollar varios casos de uso en una sola iteración.
- **Motivo:** Simplificar la trazabilidad en GitHub (1 CU = 1 Issue padre = 1 Iteración) y facilitar la estimación de esfuerzos RADIT.
- **Consecuencias:** La planificación tendrá tantas iteraciones intermedias como casos de uso identifiquemos, más la It0 (1.000 €) y la ItN (2.000 €).

## D-003 · Tratamiento del Inicio de Sesión y SSO corporativo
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