# AGENTS.md

Este repositorio utiliza agentes de inteligencia artificial como apoyo para análisis, implementación y documentación.

## Reglas obligatorias

- Mantener Java 21 y la estructura Maven multimódulo `contratos`, `servidor` y `cliente`.
- No añadir dependencias entre módulos que contradigan la arquitectura: `cliente` depende de `contratos`; `servidor` implementa contratos y mantiene la lógica de dominio.
- No introducir lógica de negocio en clases `*Mock`. Los mocks solo simulan dependencias externas o fallos controlados.
- No añadir archivos `target/` ni artefactos compilados al control de versiones.
- Ejecutar `mvn "-Djava.awt.headless=true" clean verify` antes de finalizar.
- Ejecutar PMD CPD 3.26.0 y conservar una duplicación inferior al 3 %.
- Actualizar los catálogos de pruebas y los diagramas relacionados con el código cambiado.

## Revisión humana

Ningún cambio generado por IA puede integrarse sin una revisión humana independiente.

- La Pull Request debe indicar qué hizo la IA.
- La persona revisora debe indicar qué revisó y qué decisiones humanas tomó.
- Se requiere aprobación de otra integrante del equipo.
- Los criterios de aceptación deben estar cumplidos y CI verde.
