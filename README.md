
# ISO26-ISO2-3C1.03

## Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica

Proyecto desarrollado para la asignatura de Ingeniería del Software II de la Escuela Superior de Informática de la Universidad de Castilla-La Mancha (UCLM), curso académico 2026/2027.

![Java](https://img.shields.io/badge/Java-21-orange)
![Maven](https://img.shields.io/badge/Maven-Multimódulo-blue)
![Swing](https://img.shields.io/badge/Cliente-Swing_MVC-blue)
![JUnit](https://img.shields.io/badge/Pruebas-JUnit-green)
![JaCoCo](https://img.shields.io/badge/Cobertura-JaCoCo-green)
[![Integración continua](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/workflows/maven.yml/badge.svg?branch=develop)](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions)

## Ejecutar la aplicación de escritorio

### Versión publicada v1.0.1

Descarga [radiodiagnostico-1.0.1.jar](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/releases/download/v1.0.1/radiodiagnostico-1.0.1.jar) desde la [release v1.0.1](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/releases/tag/v1.0.1). Con Java 21 y un escritorio gráfico, abre una terminal en la carpeta de descarga y ejecuta

```bash
java -jar radiodiagnostico-1.0.1.jar
```

| Rol | Usuario | Contraseña de demostración | Funciones |
| --- | --- | --- | --- |
| Paciente | 12345678A | paciente123 | Citas, avisos, historial, incidencias, encuestas y seguimientos |
| Médico | 87654321B | medico123 | Solicitudes, prescripciones, agenda, informes, imágenes, realización y estadísticas propias |
| Administrativo | 11223344C | administrativo123 | Pacientes, citas, agendas, listas de espera e informes operativos |
| Administrador | 44332211D | administrador123 | Parámetros, roles y permisos, auditoría, integraciones y estadísticas globales |

Usa **Cerrar sesión** para cambiar de rol sin perder los datos. Cierra la ventana para terminar y descartar el estado en memoria. Cada arranque carga datos sintéticos. El SSO, los avisos y los sistemas hospitalarios están simulados. No introduzcas datos clínicos reales.

Para probar el circuito, solicita un TAC para `12345678A` como médico. Como administrativo, busca el DNI y asigna la solicitud al hueco de `MED-001` de pasado mañana a las 11. Entra como paciente y comprueba **Mis citas**. La [matriz de aceptación](docs/pruebas/Transicion-1.0.1.md) detalla los 22 casos y el uso de la imagen `IMAGEN1`.

### Compilar y ejecutar desde develop

Con JDK 21 y Maven, ejecuta desde la raíz del repositorio

```powershell
mvn -B "-Djava.awt.headless=true" clean verify
java -jar aplicacion/target/radiodiagnostico-1.1.0-SNAPSHOT.jar
```

El ejecutable de desarrollo es `aplicacion/target/radiodiagnostico-1.1.0-SNAPSHOT.jar`. El archivo con prefijo `original-` es intermedio.

## 1. Descripción del proyecto

El proyecto tiene como objetivo desarrollar un sistema integral para gestionar los procesos asociados al radiodiagnóstico y la imagen médica, facilitando la interacción entre pacientes, profesionales médicos, personal administrativo y administradores del sistema.

El sistema contempla funcionalidades relacionadas con la autenticación, gestión de citas, solicitudes de pruebas, seguimiento de pacientes, informes médicos, imágenes DICOM, notificaciones, integración con sistemas externos, gestión de roles y permisos y generación de estadísticas.

El desarrollo se organiza en 22 casos de uso, desde CU00 hasta CU21, siguiendo el Proceso Unificado de Desarrollo (PUD) y las disciplinas RADIT:

- Requisitos.
- Análisis.
- Diseño.
- Implementación.
- Testing.

## 2. Arquitectura del sistema

El proyecto utiliza una arquitectura cliente-servidor, organizada mediante Maven multimódulo, Java 21 y un cliente gráfico Swing basado en el patrón Modelo-Vista-Controlador (MVC).

| Módulo | Responsabilidad |
| --- | --- |
| `contratos` | Interfaces, DTO y contratos compartidos entre cliente y servidor. |
| `servidor` | Servicios, lógica de negocio, dominio, persistencia, autorización e integración. |
| `cliente` | Presentación gráfica, modelos, vistas, controladores y navegación. |
| `aplicacion` | Composición, datos de demostración, ciclo de vida y JAR ejecutable. |

Cliente y servidor dependen de los contratos compartidos. Solo la [composición de escritorio](docs/diagramas/Transicion-1.0.1.puml) enlaza ambas implementaciones en producción.

El servidor utiliza el módulo cliente con alcance `test` para ejecutar pruebas de integración.

La arquitectura busca favorecer la separación de responsabilidades, la mantenibilidad, la reutilización y la aplicación de los principios SOLID.

## 3. Tecnologías utilizadas

| Tecnología | Finalidad |
| --- | --- |
| Java 21 | Lenguaje de programación. |
| Maven | Construcción, dependencias y gestión multimódulo. |
| Java Swing | Interfaz gráfica del cliente. |
| MVC | Organización de la capa de presentación. |
| JUnit | Pruebas unitarias y de integración. |
| Maven Surefire | Ejecución e informes de pruebas. |
| JaCoCo | Medición de cobertura del código. |
| PMD CPD | Detección de duplicación de código. |
| dcm4che | Tratamiento de imágenes médicas DICOM. |
| PlantUML | Modelado y documentación UML. |
| Visual Paradigm | Modelado del sistema. |
| Git y GitHub | Gestión de versiones y trabajo colaborativo. |
| GitHub Actions | Integración continua. |
| GitHub Wiki | Documentación y seguimiento del proyecto. |

## 4. Estructura del repositorio

```text
ISO26-ISO2-3C1.03/
├── .github/
│   └── workflows/
├── aplicacion/
│   ├── src/
│   └── pom.xml
├── cliente/
│   ├── src/main/
│   ├── src/test/
│   └── pom.xml
├── contratos/
│   ├── src/
│   └── pom.xml
├── servidor/
│   ├── src/main/
│   ├── src/test/
│   └── pom.xml
├── docs/
│   ├── diagramas/
│   └── pruebas/
├── DECISIONS.md
├── README.md
└── pom.xml
```

## 5. Instalación y construcción

### 5.1. Requisitos previos

- JDK 21.
- Apache Maven.
- Git.
- Entorno gráfico compatible con Java Swing para las demostraciones visuales.

### 5.2. Clonar el repositorio

```bash
git clone https://github.com/Ana-NH/ISO26-ISO2-3C1.03.git
cd ISO26-ISO2-3C1.03
git switch develop
```

### 5.3. Comprobar el entorno

```bash
java -version
mvn -version
```

### 5.4. Construir el proyecto

Desde el directorio raíz:

```bash
mvn clean install
```

Para realizar una construcción completa con las verificaciones de calidad:

```bash
mvn -B clean verify
```

### 5.5. Ejecución del sistema

La [decisión D-0018](DECISIONS.md) documenta la composición correspondiente a la [issue #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106). Las demos individuales se mantienen para pruebas. Para la aplicación integrada sigue las instrucciones de ejecución al principio de este documento.

## 6. Pruebas y aseguramiento de la calidad

El proyecto incorpora pruebas unitarias, pruebas de integración y comprobaciones manuales de las interfaces gráficas.

El diseño de pruebas utiliza, según las características de cada caso de uso:

- Particiones de equivalencia.
- Análisis de valores límite.
- Predicción de errores.
- Cobertura Each-Use.
- Cobertura Pairwise.
- Pruebas de regresión.
- Pruebas de integración cliente-servidor.
- Comprobaciones manuales de las interfaces gráficas.

### 6.1. Ejecutar las pruebas

```bash
mvn clean test
```

Para ejecutar las pruebas y verificar los controles de calidad:

```bash
mvn clean verify
```

Para ejecutar las pruebas Swing sin entorno gráfico:

```bash
mvn "-Djava.awt.headless=true" clean verify
```

### 6.2. Informes de pruebas

Los resultados de Surefire se generan en:

- `cliente/target/surefire-reports/`
- `servidor/target/surefire-reports/`

Los informes HTML de cobertura JaCoCo se encuentran en:

- `cliente/target/site/jacoco/index.html`
- `servidor/target/site/jacoco/index.html`

Para generar los informes HTML de Surefire después de ejecutar las pruebas:

```bash
mvn surefire-report:report-only
```

### 6.3. Controles de cobertura y duplicación

| Indicador | Criterio |
| --- | --- |
| Cobertura de líneas JaCoCo | Umbral automático mínimo del 75 %. |
| Cobertura de ramas JaCoCo | Umbral automático mínimo del 65 %. |
| Objetivo de cobertura de líneas | Superior al 80 %. |
| Duplicación de código | Objetivo inferior al 3 %. |
| Fallos y errores en pruebas | 0. |

La duplicación de código puede analizarse mediante:

```bash
mvn org.apache.maven.plugins:maven-pmd-plugin:3.26.0:cpd
```

Las mediciones realizadas mediante PMD CPD no equivalen a una auditoría completa mediante SonarQube.

Los resultados detallados, las evidencias de ejecución, las mediciones de cobertura y las incidencias detectadas se encuentran en la página de [Informes de pruebas](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Informes-de-pruebas).

## 7. Estado de integración del proyecto

**Estado tras la publicación de v1.0.1.**

Los 22 casos de uso del proyecto disponen de implementación de cliente y servidor integrada en la rama `develop`.

| Indicador | Estado |
| --- | --- |
| Casos de uso definidos | 22 |
| Implementaciones de servidor integradas | 22/22 |
| Implementaciones de cliente integradas | 22/22 |
| Releases publicadas | 9 |
| Última release publicada | v1.0.1 |
| Integración continua de referencia | Correcta |
| Transición y composición ejecutable final | v1.0.1 publicada |

### 7.1. Iteraciones y releases

| Iteración | Fase | Release | Casos de uso | Estado |
| --- | --- | --- | --- | --- |
| 0 | Inicio | — | Planificación y definición inicial | Realizada |
| 1 | Elaboración | v0.1.0 | CU00, CU12, CU17, CU06, CU20, CU14 | Publicada |
| 2 | Construcción | v0.2.0 | CU13, CU01 | Publicada |
| 3 | Construcción | v0.3.0 | CU15, CU07 | Publicada |
| 4 | Construcción | v0.4.0 | CU10, CU09, CU08, CU03 | Publicada |
| 5 | Construcción | v0.5.0 | CU02, CU05, CU04 | Publicada |
| 6 | Construcción | v0.6.0 | CU18, CU19 | Publicada |
| 7 | Construcción | v0.7.0 | CU16, CU11, CU21 | Publicada |
| 8 | Transición | v1.0.0 | Integración y entrega final | Publicada |
| 8 | Transición | v1.0.1 | Lanzador ejecutable de CU00 a CU21 | Publicada |

Las versiones publicadas pueden consultarse en el apartado de [Releases](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/releases).

### 7.2. Integración continua

GitHub Actions ejecuta automáticamente la construcción y las verificaciones Maven del proyecto.

Ejecución histórica de referencia en `develop` anterior al retorno de v1.0.1

- Rama: `develop`.
- Commit: `b4879a1`.
- Resultado: SUCCESS.
- [Ejecución de integración continua](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions/runs/49315856261).

La integración de los casos de uso y la superación de las pruebas automáticas no implican por sí solas el cierre formal de todas las actividades de aceptación, documentación y transición.

## 8. Modelado y documentación UML

Los modelos del sistema se organizan en el directorio [`docs/diagramas/`](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/tree/develop/docs/diagramas).

La documentación UML contempla:

- Diagramas de casos de uso del cliente y del servidor.
- Diagramas de clases de análisis BCE (Boundary, Control y Entity).
- Diagramas de secuencia de análisis.
- Diagramas de clases de diseño.
- Diagramas de secuencia de diseño.
- Interfaces y DTO.
- Mockups de las interfaces gráficas.

Los modelos se elaboran mediante Visual Paradigm y PlantUML, manteniendo la separación entre las disciplinas de análisis y diseño y su correspondencia con los requisitos y la implementación.

Las ampliaciones documentales retrospectivas se identifican como tales, sin atribuirles una fecha de elaboración anterior a la implementación cuando no existe evidencia.

El estado detallado de los modelos y sus enlaces se recoge en [Arquitectura y diseño del sistema](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Arquitectura-y-dise%C3%B1o-del-sistema).

## 9. Metodología de desarrollo

El proyecto sigue el Proceso Unificado de Desarrollo, organizando el trabajo mediante fases, iteraciones y casos de uso.

La gestión de la configuración se basa en Git Flow:

| Rama | Finalidad |
| --- | --- |
| `main` | Versiones estables y publicadas. |
| `develop` | Integración del desarrollo. |
| `feature/*` | Desarrollo de funcionalidades. |
| `bugfix/*` | Corrección de defectos. |
| `release/*` | Preparación de versiones. |
| `hotfix/*` | Correcciones urgentes. |
| `docs/*` | Actualización de documentación. |

El seguimiento del desarrollo se realiza mediante issues, ramas, commits, Pull Requests, revisiones, ejecuciones de integración continua y releases.

Se utilizan herramientas de inteligencia artificial como apoyo al desarrollo, generación de pruebas, revisión y documentación, manteniendo la responsabilidad humana sobre los requisitos, las decisiones de diseño, la validación y la aceptación del trabajo.

Las decisiones arquitectónicas y metodológicas se registran en [DECISIONS.md](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/develop/DECISIONS.md).

## 10. Equipo de desarrollo

**Grupo 3C1.03 — Ingeniería del Software II.**

| Integrante | Responsabilidad | Casos de uso |
| --- | --- | --- |
| Ana Navamuel Hazas | Coordinación y desarrollo | CU03, CU11, CU17 |
| María Ramos Campaya | Desarrollo | CU06, CU07, CU19 |
| Adriana Rodríguez Delgado | Desarrollo | CU02, CU15, CU16, CU20 |
| Cristina Rodríguez Sánchez-Gil | Desarrollo | CU00, CU01, CU09, CU18 |
| Lucía Villoldo Jiménez | Desarrollo | CU05, CU10, CU12, CU13 |
| Celia Zarcero de la Morena | Desarrollo | CU04, CU08, CU14, CU21 |

Todas las integrantes participan en las disciplinas de requisitos, análisis, diseño, implementación y pruebas, así como en las actividades de documentación, integración y aseguramiento de la calidad correspondientes.

Las contribuciones transversales y las colaboraciones entre integrantes se detallan en las actas, los informes y la autoevaluación del proyecto.

## 11. Alcance y limitaciones

El proyecto constituye un desarrollo académico de un sistema de gestión de radiodiagnóstico.

Las pruebas de integración y demostraciones utilizan servicios reales compuestos en una JVM, persistencia en memoria y simulación de determinadas dependencias externas.

Por tanto:

- No se acredita una conexión efectiva con sistemas hospitalarios reales.
- No se acredita comunicación cliente-servidor entre procesos independientes mediante las demostraciones realizadas en una misma JVM.
- La persistencia en memoria no equivale a una infraestructura de almacenamiento hospitalario de producción.
- La integración de imágenes DICOM se limita a los formatos y características contemplados en la implementación.
- El ejecutable es local y monousuario. La autorización granular depende de las rutas aplicadas del catálogo de CU18. CU07 funciona mientras se mantenga abierta la aplicación.
- Las auditorías y actividades de aceptación pendientes deben distinguirse de las verificaciones automáticas ya superadas.

Estas cuestiones se documentan en las decisiones D-0012, D-0013 y D-0014, así como en la [issue de integración final #106](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues/106).

## 12. Documentación del proyecto

La documentación técnica y de gestión se encuentra centralizada en la [Wiki del proyecto](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki).

### Documentación técnica

- [Decisiones arquitectónicas](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/blob/develop/DECISIONS.md).
- [Arquitectura y diseño del sistema](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Arquitectura-y-dise%C3%B1o-del-sistema).
- [Diagramas UML](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/tree/develop/docs/diagramas).
- [Diseños y catálogos de pruebas](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/tree/develop/docs/pruebas).
- [Informes de pruebas](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Informes-de-pruebas).
- [Manual de instalación y usuario](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Manual-de-instalaci%C3%B3n-y-usuario).

### Gestión y seguimiento

- [Planificación](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Planificaci%C3%B3n).
- [Actas de reuniones](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Actas-de-reuniones).
- [Metodología de desarrollo y utilización de IA](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Metodolog%C3%ADa-de-desarrollo-y-utilizaci%C3%B3n-de-IA).
- [Gestión del mantenimiento](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Gesti%C3%B3n-del-mantenimiento).
- [Entrega final y evaluación del cumplimiento](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Entrega-final-y-evaluaci%C3%B3n-del-cumplimiento).
- [Issues](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/issues).
- [Pull Requests](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/pulls).
- [Releases](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/releases).
- [Integración continua](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/actions).

### Parte Testing

La documentación correspondiente a los tres problemas de la parte específica de Testing de la asignatura se encuentra disponible en:

- [Parte Testing](https://github.com/Ana-NH/ISO26-ISO2-3C1.03/wiki/Parte-Testing).
- [Problema 1 — Aparcamiento](https://github.com/cristinarodriguez06/ISO2-2026-Grupo3C1.03-Testing-P1).
- [Problema 2 — Becas](https://github.com/cristinarodriguez06/ISO2-2026-Grupo3C1.03-Testing-P2).
- [Problema 3 — Riego](https://github.com/cristinarodriguez06/ISO2-2026-Grupo3C1.03-Testing-P3).

## 13. Contexto académico

Proyecto realizado en el marco de la asignatura Ingeniería del Software II del Grado en Ingeniería Informática.

**Universidad:** Universidad de Castilla-La Mancha (UCLM).

**Centro:** Escuela Superior de Informática de Ciudad Real.

**Curso académico:** 2026/2027.

**Grupo:** 3C1.03.
