# CU08 – Diseño de pruebas del servidor

## 1. Identificación

- **Caso de uso:** CU08 – Consultar estado de solicitudes y agendas disponibles.
- **Requisito funcional:** RF08.
- **Actor:** Médico.
- **Módulo:** Servidor.
- **Fase:** Construcción.
- **Iteración:** 4.
- **Release objetivo:** v0.4.0.
- **Issue principal:** #15.
- **Issue del servidor:** #116.
- **Rama:** `feature/CU08-servidor`.
- **Versión de partida:** 1.5.0-SNAPSHOT.
- **Versión final de la rama:** 1.6.0-SNAPSHOT.
- **Pull Request:** #120.
- **Estado:** Implementado, verificado e integrado en develop.

## 2. Objetivo de las pruebas

Verificar que el médico autenticado puede consultar el estado de sus propias solicitudes de pruebas diagnósticas y los huecos disponibles de su agenda autorizada, garantizando la seguridad, la integridad de los datos y el correcto funcionamiento de los servicios.

Las pruebas se realizarán sobre los servicios reales del servidor, siguiendo D-0012. Se reutilizarán los repositorios existentes y únicamente se simularán las dependencias necesarias.

## 3. Elementos bajo prueba

- `ServicioConsultaSolicitudesAgendas`.
- `ConsultaSolicitudesAgendasAdaptador`.
- `ConsultaSolicitudesAgendas`.
- Integración con los servicios de solicitudes, agendas y sesiones existentes.
- Integración con `ComposicionCitasAdministrativas`.

## 4. Técnicas de diseño de pruebas

Se utilizarán clases de equivalencia, análisis de valores límite, conjetura de errores, cobertura Each-Use y cobertura Pairwise.

Los datos utilizados serán ficticios y se prepararán de forma independiente para cada prueba.

## 5. Datos de prueba

| Elemento | Valor |
|---|---|
| Médico A | MED001 |
| Médico B | MED002 |
| Agenda del médico A | AGE001 |
| Agenda del médico B | AGE002 |
| Fecha de referencia | 06/12/2026 |
| Fecha anterior | 05/12/2026 |
| Fecha posterior | 07/12/2026 |
| Solicitud pendiente | SOL001 |
| Solicitud citada | SOL002 |
| Solicitud realizada | SOL003 |
| Hueco disponible | H001 |
| Hueco ocupado | H002 |
| Hueco bloqueado | H003 |

Los identificadores profesionales y de agenda se mantienen diferenciados para comprobar que el servidor no presupone que ambos coinciden con el DNI autenticado.

## 6. Clases de equivalencia

| Parámetro o condición | Clases válidas | Clases inválidas |
|---|---|---|
| Sesión | Sesión médica válida | Ausente, incorrecta, caducada o revocada |
| Rol | Médico | Paciente, administrativo |
| Identidad autorizada | Identificador no blanco y autorizado | Ausente, nulo o blanco |
| Fecha | Fecha anterior, actual o posterior | Nula |
| Solicitudes | Ninguna, una o varias | Fallo de la dependencia |
| Agenda | Sin huecos, disponibles, ocupados, bloqueados o mixtos | Fallo de la dependencia |
| Identificador interno | Identificador válido | Nulo, vacío o blanco |

No se consideran inválidas las fechas anteriores o posteriores, ya que RF08 no establece restricciones temporales adicionales.

## 7. Casos de prueba del servicio

### 7.1. Consulta de solicitudes

| ID | Entrada o condición | Resultado esperado |
|---|---|---|
| S01 | Médico con una solicitud pendiente | Devuelve la solicitud pendiente |
| S02 | Médico con una solicitud citada | Devuelve la solicitud citada |
| S03 | Médico con una solicitud realizada | Devuelve la solicitud realizada |
| S04 | Médico con varias solicitudes en distintos estados | Devuelve todas sus solicitudes |
| S05 | Médico sin solicitudes | Devuelve una lista vacía |
| S06 | Solicitudes pertenecientes a dos médicos | Devuelve únicamente las del médico consultado |
| S07 | Identificador nulo | IllegalArgumentException |
| S08 | Identificador vacío | IllegalArgumentException |
| S09 | Identificador compuesto por espacios | IllegalArgumentException |
| S10 | Fallo técnico del servicio de solicitudes | IllegalStateException |

### 7.2. Consulta de agendas disponibles

| ID | Entrada o condición | Resultado esperado |
|---|---|---|
| A01 | Agenda con un hueco disponible | Devuelve el hueco disponible |
| A02 | Agenda con un hueco ocupado | Devuelve una lista vacía |
| A03 | Agenda con un hueco bloqueado | Devuelve una lista vacía |
| A04 | Agenda con huecos en los tres estados | Devuelve únicamente los disponibles |
| A05 | Agenda sin huecos | Devuelve una lista vacía |
| A06 | Huecos de dos médicos | Devuelve únicamente los disponibles de la agenda consultada |
| A07 | Huecos de distintas fechas | Devuelve únicamente los disponibles de la fecha consultada |
| A08 | Fecha nula | IllegalArgumentException |
| A09 | Identificador nulo | IllegalArgumentException |
| A10 | Identificador vacío | IllegalArgumentException |
| A11 | Identificador compuesto por espacios | IllegalArgumentException |
| A12 | Consulta de una fecha anterior | Devuelve los huecos disponibles correspondientes |
| A13 | Consulta de una fecha posterior | Devuelve los huecos disponibles correspondientes |
| A14 | Fallo técnico del servicio de agendas | IllegalStateException |
| A15 | Varios huecos disponibles | Devuelve todos los huecos disponibles de la consulta |

## 8. Casos de prueba del adaptador

| ID | Entrada o condición | Resultado esperado |
|---|---|---|
| AD01 | Sesión médica válida y autorización de solicitudes | Devuelve los DTO de las solicitudes propias |
| AD02 | Sesión médica válida y autorización de agenda | Devuelve los DTO de los huecos disponibles |
| AD03 | Referencia de sesión ausente | IllegalStateException |
| AD04 | Referencia de sesión incorrecta | IllegalStateException |
| AD05 | Sesión revocada | IllegalStateException |
| AD06 | Sesión caducada | IllegalStateException |
| AD07 | Sesión de paciente | IllegalStateException |
| AD08 | Sesión de administrativo | IllegalStateException |
| AD09 | Médico sin autorización de solicitudes | IllegalStateException |
| AD10 | Médico sin autorización de agenda | IllegalStateException |
| AD11 | Identificador profesional resuelto vacío | IllegalStateException |
| AD12 | Identificador de agenda resuelto blanco | IllegalStateException |
| AD13 | Resolutor devuelve un Optional nulo | IllegalStateException |
| AD14 | Fallo técnico del resolutor | IllegalStateException |
| AD15 | Fecha nula con sesión y autorización válidas | IllegalArgumentException |
| AD16 | Solicitudes inexistentes | Lista vacía |
| AD17 | Huecos disponibles inexistentes | Lista vacía |
| AD18 | Identificador profesional diferente del DNI | Consulta mediante el identificador profesional autorizado |
| AD19 | Identificador de agenda diferente del DNI | Consulta mediante el identificador de agenda autorizado |
| AD20 | Fallo técnico del servicio de consulta | IllegalStateException |
| AD21 | Consulta válida seguida de revocación de sesión | Se rechaza la siguiente consulta |
| AD22 | Conversión de una solicitud a DTO | Conserva identificador y estado |
| AD23 | Conversión de un hueco a DTO | Conserva identificador, médico, fecha, horas y estado |

Las comprobaciones de autorización se aplicarán a ambas operaciones del contrato cuando corresponda.

## 9. Análisis de valores límite

Se comprobarán los límites de cardinalidad de las colecciones devueltas y la transición entre fechas consecutivas.

| ID | Condición | Resultado esperado |
|---|---|---|
| VL01 | Cero solicitudes | Lista vacía |
| VL02 | Una solicitud | Lista de tamaño uno |
| VL03 | Dos solicitudes | Lista de tamaño dos |
| VL04 | Cero huecos disponibles | Lista vacía |
| VL05 | Un hueco disponible | Lista de tamaño uno |
| VL06 | Dos huecos disponibles | Lista de tamaño dos |
| VL07 | Fecha inmediatamente anterior a la de referencia | Consulta de esa fecha |
| VL08 | Fecha de referencia | Consulta de esa fecha |
| VL09 | Fecha inmediatamente posterior | Consulta de esa fecha |

Los casos de cardinalidad se reutilizarán en las pruebas funcionales para evitar duplicaciones innecesarias.

## 10. Cobertura Each-Use

### 10.1. Factores y valores

| Factor | Valores |
|---|---|
| Operación | Solicitudes, agenda |
| Sesión | Válida, inválida |
| Autorización | Concedida, denegada |
| Resultado de la consulta | Con datos, sin datos, error técnico |

### 10.2. Casos seleccionados

| ID | Operación | Sesión | Autorización | Datos preparados | Resultado esperado |
|---|---|---|---|---|---|
| EU01 | Solicitudes | Válida | Concedida | Con datos | Lista con solicitudes |
| EU02 | Agenda | Válida | Concedida | Sin datos | Lista vacía |
| EU03 | Solicitudes | Inválida | Concedida | Con datos | IllegalStateException |
| EU04 | Agenda | Válida | Denegada | Con datos | IllegalStateException |
| EU05 | Solicitudes | Válida | Concedida | Error técnico | IllegalStateException |

Cada valor de los factores seleccionados aparece al menos una vez. Los datos preparados representan el estado de la dependencia, aunque la consulta no llegue a ejecutarse cuando falla la autorización.

## 11. Cobertura Pairwise

### 11.1. Factores y valores

Se seleccionan cuatro factores para comprobar las interacciones entre las operaciones, la sesión, la autorización y el estado de la dependencia consultada.

| Factor | Valores |
|---|---|
| Operación | Solicitudes, agenda |
| Sesión | Válida, inválida |
| Autorización preparada | Concedida, denegada |
| Estado de la dependencia | Con datos, sin datos, error técnico |

### 11.2. Combinaciones

| ID | Operación | Sesión | Autorización | Dependencia | Resultado esperado |
|---|---|---|---|---|---|
| PW01 | Solicitudes | Válida | Concedida | Con datos | Lista con solicitudes |
| PW02 | Agenda | Inválida | Denegada | Con datos | IllegalStateException |
| PW03 | Solicitudes | Inválida | Denegada | Sin datos | IllegalStateException |
| PW04 | Agenda | Válida | Concedida | Sin datos | Lista vacía |
| PW05 | Solicitudes | Válida | Denegada | Error técnico | IllegalStateException |
| PW06 | Agenda | Inválida | Concedida | Error técnico | IllegalStateException |
| PW07 | Solicitudes | Válida | Concedida | Error técnico | IllegalStateException |
| PW08 | Agenda | Válida | Concedida | Error técnico | IllegalStateException |
| PW09 | Solicitudes | Inválida | Concedida | Con datos | IllegalStateException |
| PW10 | Agenda | Válida | Denegada | Sin datos | IllegalStateException |
| PW11 | Solicitudes | Inválida | Concedida | Sin datos | IllegalStateException |
| PW12 | Agenda | Válida | Denegada | Con datos | IllegalStateException |

### 11.3. Comprobación de cobertura

Los factores binarios generan cuatro combinaciones por cada pareja y las parejas que incluyen el factor de tres valores generan seis combinaciones.

- Operación y sesión: 4 combinaciones.
- Operación y autorización: 4 combinaciones.
- Sesión y autorización: 4 combinaciones.
- Operación y dependencia: 6 combinaciones.
- Sesión y dependencia: 6 combinaciones.
- Autorización y dependencia: 6 combinaciones.

Total: 30 pares de valores distintos.

La cobertura de estos pares se comprobará automáticamente en las pruebas JUnit. Los casos con sesión inválida o autorización denegada deberán verificar también que no se invoca el servicio de consulta.

## 12. Conjetura de errores

| ID | Error previsto | Resultado esperado |
|---|---|---|
| CE01 | Dependencia obligatoria del servicio nula | Rechazo durante la construcción |
| CE02 | Dependencia obligatoria del adaptador nula | Rechazo durante la construcción |
| CE03 | Servicio devuelve una colección nula | IllegalStateException |
| CE04 | Resolutor de identidad devuelve null | IllegalStateException |
| CE05 | Intento de consultar con una sesión revocada | IllegalStateException |
| CE06 | Confusión entre DNI e identificador profesional | Se utiliza exclusivamente el identificador autorizado |
| CE07 | Confusión entre identificador profesional y de agenda | Se utiliza el identificador de agenda autorizado |
| CE08 | Consulta repetida | No modifica los datos almacenados |
| CE09 | Fallo de una dependencia externa | Error controlado sin devolver información clínica ajena |

## 13. Pruebas de integración

| ID | Escenario | Resultado esperado |
|---|---|---|
| INT01 | Crear una solicitud mediante CU06 y consultarla mediante CU08 | La solicitud aparece con su estado |
| INT02 | Consultar una solicitud citada mediante CU13 | Se refleja el estado actualizado |
| INT03 | Habilitar un hueco mediante CU14 y consultarlo mediante CU08 | El hueco aparece disponible |
| INT04 | Bloquear un hueco mediante CU14 | El hueco deja de aparecer |
| INT05 | Ocupar un hueco mediante el flujo de citación | El hueco deja de aparecer |
| INT06 | Consultar solicitudes de dos médicos mediante sesiones diferentes | Cada médico obtiene exclusivamente sus solicitudes |
| INT07 | Consultar agendas mediante sesiones de médicos diferentes | Cada médico obtiene exclusivamente su agenda autorizada |
| INT08 | Cerrar la sesión y repetir una consulta | Se rechaza la operación |
| INT09 | Consultar repetidamente solicitudes y agendas | Los datos almacenados permanecen sin modificaciones |
| INT10 | Generar una solicitud mediante CU07 | Aparece en CU08 si pertenece al médico autorizado |
| INT11 | Registrar una realización mediante CU10 | CU08 refleja el estado actualizado de la solicitud |

Se utilizarán las mismas instancias de los repositorios y servicios para los casos de uso integrados.

## 14. Organización de las pruebas JUnit

Las pruebas se distribuirán en:

- `ServicioConsultaSolicitudesAgendasTest.java`.
- `ConsultaSolicitudesAgendasAdaptadorTest.java`.
- `ConsultaSolicitudesAgendasCu08IntegracionTest.java`.

Se utilizará JUnit 6, nombres descriptivos, anotaciones `@DisplayName`, preparación independiente de los datos y la estructura preparar, ejecutar y comprobar.

Las pruebas podrán cubrir varios identificadores del diseño cuando compartan las mismas condiciones y resultados esperados.

## 15. Criterios de calidad

- Ejecución correcta de las pruebas unitarias.
- Ejecución correcta de las pruebas de integración.
- Verificación de regresión del proyecto completo.
- Cobertura de líneas superior al 80 %.
- Cobertura de ramas igual o superior al 65 %.
- Duplicación de código inferior al 3 %.
- Verificación de las restricciones de acceso.
- Ausencia de modificaciones en los datos durante las consultas.
- Revisión independiente del código antes de su integración.

## 16. Resultados

### 16.1. Resultados de la ejecución inicial de las pruebas del servidor

**Fecha de ejecución:** 06/12/2026.

**Rama:** `feature/CU08-servidor`.

**Versión del servidor:** `1.5.0-SNAPSHOT`.

**Versión de los contratos:** `0.5.0-SNAPSHOT`.

**Entorno:** Java 21, Maven 3.9.16 y JUnit 6.

### Resultados de las pruebas específicas de CU08

| Clase de prueba | Ejecutadas | Superadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| ServicioConsultaSolicitudesAgendasTest | 30 | 30 | 0 | 0 | 0 |
| ConsultaSolicitudesAgendasAdaptadorTest | 45 | 45 | 0 | 0 | 0 |
| ConsultaSolicitudesAgendasCu08IntegracionTest | 11 | 11 | 0 | 0 | 0 |
| **Total** | **86** | **86** | **0** | **0** | **0** |

Todas las pruebas específicas del servidor de CU08 se han superado satisfactoriamente. Se han comprobado las clases de equivalencia, los valores límite definidos, las situaciones de error, las restricciones de acceso y las combinaciones de las técnicas Each-Use y Pairwise.

Se han ejecutado cinco combinaciones Each-Use y doce combinaciones Pairwise, verificando la cobertura de las treinta parejas de valores de los factores definidos.

Las pruebas de integración han comprobado la interacción de CU08 con CU06, CU07, CU10, CU13, CU14 y el servicio de sesiones, utilizando los servicios y repositorios reales del servidor y simulando las dependencias externas necesarias.

### Pruebas de regresión

Se ha ejecutado el comando `mvn clean verify` desde la raíz del proyecto.

| Indicador | Resultado |
|---|---:|
| Pruebas del servidor ejecutadas | 1393 |
| Pruebas superadas | 1393 |
| Fallos | 0 |
| Errores | 0 |
| Pruebas omitidas | 0 |
| Tiempo de ejecución global | 2 min 18 s |
| Resultado de Maven | BUILD SUCCESS |

Todos los módulos han finalizado correctamente. No se han detectado regresiones mediante las pruebas ejecutadas.

### Cobertura de código

La cobertura se ha obtenido mediante JaCoCo 0.8.16.

| Indicador global del servidor | Resultado | Objetivo | Valoración |
|---|---:|---:|---|
| Cobertura de líneas | 96,33 % | > 80 % | Cumplido |
| Cobertura de ramas | 89,46 % | ≥ 65 % | Cumplido |
| Cobertura de instrucciones | 96 % | — | Informativo |
| Clases cubiertas | 65 de 65 | — | Informativo |

Las comprobaciones automáticas de cobertura de JaCoCo se han superado correctamente.

#### Cobertura específica de las clases de CU08

| Clase | Cobertura de instrucciones | Cobertura de líneas | Cobertura de ramas |
|---|---:|---:|---:|
| ServicioConsultaSolicitudesAgendas | 100 % | 100 % | 100 % |
| ConsultaSolicitudesAgendasAdaptador | 100 % | 100 % | 100 % |
| ComposicionCitasAdministrativas | 100 % | 100 % | No aplica |
| ComposicionCitasAdministrativas.ConConsultaSolicitudesAgendas | 100 % | 100 % | No aplica |

Se ha alcanzado una cobertura completa de instrucciones, líneas y ramas en el servicio y el adaptador implementados para CU08. Asimismo, se ha obtenido una cobertura del 100 % de instrucciones y líneas en las clases de composición utilizadas para integrar el caso de uso con la arquitectura existente.

Estos resultados superan los objetivos de cobertura establecidos en el Plan de Gestión de la Calidad.

### Análisis de duplicación

Se ha ejecutado el análisis de duplicación mediante PMD-CPD 7.17.0 utilizando el comando `mvn -pl servidor -am pmd:cpd`.

El informe del servidor indica que no se han detectado duplicaciones en el código fuente analizado. La ejecución ha finalizado correctamente.

### Evidencias

- Informe JaCoCo: `servidor/target/site/jacoco/index.html`.
- Informe CPD: `servidor/target/reports/cpd.html`.
- Resultados JUnit: `servidor/target/surefire-reports/`.
- Resultado de la verificación global: BUILD SUCCESS.

### Conclusiones

Los resultados obtenidos permiten verificar el comportamiento del servidor de CU08 en el entorno de pruebas y su integración con los servicios existentes. Se han superado las pruebas específicas y de regresión, así como los objetivos de cobertura de líneas y ramas establecidos en el Plan de Gestión de la Calidad.

Quedan pendientes la revisión independiente del código, la comprobación mediante SonarQube, la actualización de los diagramas en Visual Paradigm y la integración de la fuente real de identidad profesional autorizada.

## 17. Evidencias y revisión

Los informes de Surefire, JaCoCo y PMD CPD se han generado
correctamente y sus resultados se recogen en este documento.

La Pull Request #120 se ha integrado en develop el 06/12/2026
por Ana-NH, habiéndose superado las comprobaciones de
integración continua.

Los informes de pruebas y el seguimiento de la planificación
se encuentran actualizados en la Wiki del proyecto.

La actualización de los diagramas de Visual Paradigm,
la comprobación mediante SonarQube y la confirmación de
la revisión humana independiente quedan pendientes.

## 18. Verificación posterior a la incorporación de develop en la rama del servidor

**Fecha:** 06/12/2026.

**Rama:** `feature/CU08-servidor`.

**Versión del servidor:** 1.6.0-SNAPSHOT.

**Versión de contratos:** 0.6.0-SNAPSHOT.

**Versión del cliente:** 1.12.0-SNAPSHOT.

**Referencia de develop integrada:** `1ac80fd`.

Tras la incorporación de CU09 a develop, se detectó un conflicto en el archivo `servidor/pom.xml`. Se resolvió conservando las dependencias DICOM y las versiones de los módulos presentes en develop. Asimismo, se revisó la integración de los cambios de CU08 y CU09 en la clase `ComposicionCitasAdministrativas`.

Se ejecutó `mvn clean verify` para comprobar la compilación, las pruebas y la ausencia de regresiones detectadas por la batería de pruebas existente.

| Indicador | Resultado |
|---|---|
| Compilación global | BUILD SUCCESS |
| Pruebas del servidor | 1510 |
| Fallos | 0 |
| Errores | 0 |
| Pruebas omitidas | 0 |
| Cobertura de instrucciones | 95,72 % |
| Cobertura de líneas | 95,54 % |
| Cobertura de ramas | 87,60 % |
| Cobertura de métodos | 96,92 % |
| Cobertura de clases | 100 % |
| Comprobaciones automáticas de JaCoCo | Superadas |
| Duplicaciones detectadas mediante PMD CPD | Ninguna |
| Duración de la verificación global | 3 minutos y 3 segundos |
### Cobertura específica tras la integración

| Clase | Cobertura de instrucciones | Cobertura de líneas | Cobertura de ramas |
|---|---:|---:|---:|
| ServicioConsultaSolicitudesAgendas | 100 % | 100 % | 100 % |
| ConsultaSolicitudesAgendasAdaptador | 100 % | 100 % | 100 % |
| ComposicionCitasAdministrativas | 100 % | 100 % | No aplica |
| ComposicionCitasAdministrativas.ConConsultaSolicitudesAgendas | 100 % | 100 % | No aplica |

Tras la integración con develop, las clases correspondientes a CU08 mantienen el 100 % de cobertura de instrucciones y líneas, así como de ramas cuando resulta aplicable. El paquete de configuración también mantiene una cobertura completa, incluyendo los cambios incorporados por CU09.

Los resultados cumplen los umbrales de cobertura establecidos en el Plan de Gestión de la Calidad. No se han detectado regresiones mediante las pruebas ejecutadas tras la integración.

El análisis de duplicación se ha realizado mediante `mvn -pl servidor -am pmd:cpd`, obteniendo un resultado satisfactorio.

Quedan pendientes la comprobación específica mediante SonarQube, la revisión independiente de la Pull Request, la integración de la fuente real de identidad profesional autorizada y la actualización de Visual Paradigm conforme a la organización acordada por el equipo.

## 19. Resultado final de la integración del servidor

**Fecha de actualización:** 07/12/2026.

| Indicador | Resultado |
|---|---|
| Pull Request | #120 |
| Estado | Merged |
| Rama de origen | feature/CU08-servidor |
| Rama de destino | develop |
| Fecha de integración | 06/12/2026, 22:46:41 |
| Responsable de la fusión | Ana-NH |
| Commit de fusión | `0a2dde0` |
| Integración continua | Superada |
| Pruebas específicas | 86/86 superadas |
| Cobertura del servicio | 100 % de líneas y ramas |
| Cobertura del adaptador | 100 % de líneas y ramas |
| Esfuerzo real aproximado | 1 h |
| Coste real estimado | 25 € |
| Informes de pruebas de la Wiki | Actualizados |
| Planificación | Actualizada |
| Issue #116 | Actualizada |
| Revisión humana independiente formal | Pendiente de confirmación |
| SonarQube | Pendiente |
| Visual Paradigm | Pendiente |

La implementación del servidor del CU08 se encuentra
completada e integrada en develop.

Los resultados de pruebas y cobertura recogidos en los
apartados anteriores corresponden a las verificaciones
realizadas antes de la fusión definitiva de la Pull Request.

Quedan pendientes la comprobación oficial mediante SonarQube,
la actualización del modelo compartido de Visual Paradigm,
la confirmación de la revisión humana independiente,
la conexión con la fuente real de identidad profesional
autorizada y la coordinación definitiva del versionado
con el equipo.

El esfuerzo y coste registrados son aproximados y se
encuentran recogidos en la planificación del proyecto.