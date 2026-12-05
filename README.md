# ISO26-ISO2-3C1.03

Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica — proyecto de Ingeniería del Software II, UCLM, curso 2026/27.

## Arquitectura

Proyecto Maven multimódulo, Java 21 y cliente Swing MVC.

| Módulo | Responsabilidad |
|---|---|
| `contratos` | Interfaces y DTO compartidos |
| `servidor` | Servicios, dominio, persistencia e integración |
| `cliente` | Presentación, controladores y navegación |

Los módulos de producción dependen de contratos. El servidor utiliza el cliente con alcance `test` para las pruebas de integración.

## Construcción y pruebas

Requisitos: JDK 21 y Maven. Desde la raíz:

```bash
mvn -version
mvn clean verify -B
```

Para ejecutar las pruebas Swing sin entorno gráfico:

```bash
mvn -Djava.awt.headless=true clean verify
```

Informes locales:
- Surefire: `cliente/target/surefire-reports/` y `servidor/target/surefire-reports/`.
- JaCoCo: `cliente/target/site/jacoco/index.html` y `servidor/target/site/jacoco/index.html`.

La duplicación se puede medir localmente mediante `mvn org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd`. Esta medición no equivale a SonarQube.

## Estado de integración (05/12/2026)

| Iteración | Release objetivo | CU integrados (servidor y cliente) |
|---|---|---|
| 1 — Elaboración | v0.1.0 | CU00, CU12, CU17, CU06, CU20, CU14 |
| 2 — Construcción | v0.2.0 | CU13, CU01 |
| 3 — Construcción | v0.3.0 | CU15, CU07 |

Verificación de referencia: [CI #101](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/47558915135), commit `996627c`, 1866 pruebas (705 cliente y 1161 servidor), sin fallos, errores ni omisiones. Las releases indicadas son objetivos, no una confirmación de publicación ni de cierre formal.

## Alcance actual y límites

Las pruebas de integración y demostraciones componen servicios reales en una JVM, con persistencia en memoria y simulación de dependencias externas. No acreditan comunicación entre procesos ni conexión efectiva con sistemas hospitalarios. La composición ejecutable final, la autorización homogénea del servidor y el ciclo de vida del programador de CU07 deben concretarse antes de la entrega. Véanse D-0013 y la propuesta D-0014.

## Documentación

- [Decisiones arquitectónicas](DECISIONS.md).
- [Diseños y diagramas](docs/diagramas).
- [Diseños y resultados de pruebas](docs/pruebas).
- [Wiki del proyecto](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki).
- [Planificación](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Planificaci%C3%B3n).
- [Informes de pruebas](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Informes-de-pruebas).
- [Issues](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues) y [Pull Requests](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pulls).

El seguimiento de fechas, esfuerzo, revisiones y releases corresponde a la planificación y al proceso de aceptación del equipo.
