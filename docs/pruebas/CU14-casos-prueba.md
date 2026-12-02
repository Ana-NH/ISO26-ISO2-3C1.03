# Diseño de pruebas — CU14

## Objetivo, requisitos y clases bajo prueba

- **Caso de uso:** CU14. Gestionar las agendas diarias de los médicos.
- **Requisito funcional:** RF14.
- **Módulo:** Servidor.
- **Versión:** 1.0.0-SNAPSHOT.
- **Fase:** Elaboración.
- **Iteración:** 1.
- **Issue:** #72.
- **Decisión arquitectónica:** D-0012.
- **Diseño:** docs/diagramas/CU14-diseno-servidor.puml.

El objetivo de las pruebas es comprobar el funcionamiento de la implementación real del servicio de gestión de agendas, verificando las operaciones de consulta, habilitación, bloqueo y desbloqueo de huecos.

Las clases bajo prueba son:

- GestionAgendasMedicosImpl.
- RepositorioAgendasMedicos.
- HuecoAgenda.
- EstadoHueco.

Se mantiene el contrato GestionAgendasMedicos. Las pruebas utilizarán el servicio real y un repositorio en memoria inyectado mediante el constructor. No es necesario crear mocks, ya que no existen dependencias externas dentro del alcance actual.

## Técnicas y datos de prueba

### Datos iniciales

Para cada prueba se creará un repositorio independiente, evitando que los cambios realizados en una prueba afecten a las siguientes.

Cuando sea necesario utilizar una agenda con datos, se introducirán los siguientes registros ficticios:

| Identificador | Médico | Fecha | Inicio | Fin | Estado | Cita asociada |
|---|---|---|---|---|---|---|
| H-001 | MED-101 | 24/11/2026 | 09:00 | 09:30 | DISPONIBLE | null |
| H-002 | MED-101 | 24/11/2026 | 09:30 | 10:00 | OCUPADO | CITA-500 |
| H-003 | MED-102 | 24/11/2026 | 10:00 | 10:30 | DISPONIBLE | null |

Estos datos se introducirán únicamente durante la preparación de las pruebas y no estarán precargados en el código de producción.

### Clases de equivalencia

| Parámetro | Clases válidas | Clases no válidas |
|---|---|---|
| idMedico | Con registros, sin registros | Nulo, vacío, espacios |
| fecha | Con registros, sin registros | Nula |
| horaInicio | Hora no nula | Nula |
| horaFin | Hora posterior al inicio | Nula, igual al inicio, anterior al inicio |
| Intervalo horario | Libre, contiguo a otro hueco | Duplicado, solapado |
| idHueco | Identificador existente | Inexistente, nulo, vacío, espacios |
| motivo | Texto no vacío | Nulo, vacío, espacios |
| Estado para bloquear | DISPONIBLE, BLOQUEADO | OCUPADO |
| Estado para desbloquear | BLOQUEADO | DISPONIBLE, OCUPADO |

Un identificador de médico sin registros no se considera inválido, ya que actualmente el servicio no comprueba la existencia del médico en un sistema externo.

### Análisis de valores límite

Se comprobarán los límites de los intervalos horarios:

- Hora mínima del día: 00:00.
- Hora próxima al final del día: 23:59.
- Hora máxima representable: LocalTime.MAX.
- Hora de inicio igual a la hora de fin.
- Hora de fin anterior a la hora de inicio.
- Duración mínima representable: un nanosegundo.
- Hora de fin igual al inicio de otro hueco.
- Hora de inicio igual al fin de otro hueco.
- Solapamiento inmediatamente anterior o posterior a una frontera.

No se establecen límites de longitud para los identificadores o motivos, ni restricciones sobre fechas pasadas o futuras, porque no están definidos en el contrato actual.

### Cobertura de cada uso (each-use)

Se comprobará al menos una vez cada clase de equivalencia identificada. Los casos de prueba de las cuatro operaciones incluyen entradas válidas, entradas incorrectas y diferentes estados de los huecos.

### Cobertura por pares (pairwise)

Se aplicará la cobertura por pares a las operaciones con varios parámetros.

Para simplificar las combinaciones se agrupan los identificadores incorrectos en la clase inválido. Los valores nulo, vacío y espacios se comprueban individualmente mediante las pruebas de equivalencia.

#### Consulta de agenda

| ID | Médico | Fecha | Resultado esperado |
|---|---|---|---|
| PW-C01 | MED-101 | 24/11/2026 | Dos huecos |
| PW-C02 | MED-101 | 25/11/2026 | Lista vacía |
| PW-C03 | MED-101 | null | Excepción |
| PW-C04 | MED-999 | 24/11/2026 | Lista vacía |
| PW-C05 | MED-999 | 25/11/2026 | Lista vacía |
| PW-C06 | MED-999 | null | Excepción |
| PW-C07 | null | 24/11/2026 | Excepción |
| PW-C08 | null | 25/11/2026 | Excepción |
| PW-C09 | null | null | Excepción |

Al existir dos parámetros, se prueban todas las parejas de las clases agrupadas.

#### Habilitación de huecos

Se consideran cuatro parámetros con dos niveles cada uno: válido e inválido.

Los valores utilizados son:

- Médico válido: MED-101.
- Médico inválido: null.
- Fecha válida: 24/11/2026.
- Fecha inválida: null.
- Inicio válido: 11:00.
- Inicio inválido: null.
- Fin válido: 11:30.
- Fin inválido: null.

| ID | Médico | Fecha | Inicio | Fin | Resultado esperado |
|---|---|---|---|---|---|
| PW-H01 | V | V | V | V | Hueco creado |
| PW-H02 | V | V | I | I | Excepción |
| PW-H03 | V | I | V | I | Excepción |
| PW-H04 | V | I | I | V | Excepción |
| PW-H05 | I | V | V | I | Excepción |
| PW-H06 | I | V | I | V | Excepción |
| PW-H07 | I | I | V | V | Excepción |
| PW-H08 | I | I | I | I | Excepción |

Esta matriz cubre las cuatro combinaciones posibles de niveles entre cada pareja de parámetros. Las relaciones entre horas y los solapamientos se comprueban adicionalmente mediante equivalencia y valores límite.

#### Bloqueo de huecos

| ID | Identificador y estado | Motivo | Resultado esperado |
|---|---|---|---|
| PW-B01 | H-001 disponible | Mantenimiento | true, BLOQUEADO |
| PW-B02 | H-001 disponible | null | Excepción |
| PW-B03 | H-002 ocupado | Mantenimiento | Excepción |
| PW-B04 | H-002 ocupado | null | Excepción |
| PW-B05 | H-001 bloqueado | Mantenimiento | true, BLOQUEADO |
| PW-B06 | H-001 bloqueado | null | Excepción |
| PW-B07 | H-999 inexistente | Mantenimiento | Excepción |
| PW-B08 | H-999 inexistente | null | Excepción |
| PW-B09 | null | Mantenimiento | Excepción |
| PW-B10 | null | null | Excepción |

El estado del hueco forma parte de la precondición del identificador, ya que no es un parámetro independiente del método.

En el desbloqueo no se aplica pairwise porque solo existe un parámetro de entrada. Se utilizan clases de equivalencia y transiciones de estado.

## Casos de prueba

En las siguientes tablas, F representa la fecha 24/11/2026 y F2 representa la fecha 25/11/2026.

Las excepciones esperadas en las operaciones del contrato son de tipo IllegalArgumentException.

### Consulta de agenda diaria

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-01 | MED-101, F | Lista con H-001 y H-002 | Equivalencia, regresión |
| CP-02 | MED-102, F | Lista con H-003 | Equivalencia, regresión |
| CP-03 | MED-999, F | Lista vacía | Equivalencia, regresión |
| CP-04 | MED-101, F2 | Lista vacía | Equivalencia, regresión |
| CP-05 | null, F | Excepción | Equivalencia, regresión |
| CP-06 | "", F | Excepción | Equivalencia, regresión |
| CP-07 | "   ", F | Excepción | Equivalencia, regresión |
| CP-08 | MED-101, null | Excepción | Equivalencia, regresión |
| CP-09 | MED-101, F, repositorio vacío | Lista vacía | Adecuación funcional |

### Habilitación de huecos

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-10 | MED-101, F, 08:30–09:00 | Hueco DISPONIBLE | Valores límite, regresión |
| CP-11 | MED-101, F, 09:30–10:00 | Excepción por duplicado | Equivalencia, regresión |
| CP-12 | MED-101, F, 09:15–09:45 | Excepción por solapamiento | Equivalencia, regresión |
| CP-13 | MED-101, F, 10:30–11:00 | Hueco creado con ID no vacío | Equivalencia, regresión |
| CP-14 | MED-101, F, 00:00–00:30 | Hueco creado | Valores límite, regresión |
| CP-15 | MED-101, F, 23:30–23:59 | Hueco creado | Valores límite, regresión |
| CP-16 | null, F, 11:00–11:30 | Excepción | Equivalencia, regresión |
| CP-17 | "", F, 11:00–11:30 | Excepción | Equivalencia, regresión |
| CP-18 | "   ", F, 11:00–11:30 | Excepción | Equivalencia |
| CP-19 | MED-999, F, 11:00–11:30 | Hueco creado para MED-999 | Equivalencia, regresión |
| CP-20 | MED-101, null, 11:00–11:30 | Excepción | Equivalencia, regresión |
| CP-21 | MED-101, F, null–11:30 | Excepción | Equivalencia, regresión |
| CP-22 | MED-101, F, 11:00–null | Excepción | Equivalencia, regresión |
| CP-23 | MED-101, F, 11:30–11:30 | Excepción | Valores límite, regresión |
| CP-24 | MED-101, F, 11:30–11:00 | Excepción | Valores límite, regresión |
| CP-25 | MED-101, F, 10:00–10:30 | Hueco creado sin solapamiento | Valores límite |
| CP-26 | MED-101, F, 08:30–09:00:00.000000001 | Excepción por solapamiento | Valores límite |
| CP-27 | MED-101, F, 09:59:59.999999999–10:30 | Excepción por solapamiento | Valores límite |
| CP-28 | MED-101, F, 11:00–11:00:00.000000001 | Hueco creado | Valores límite |
| CP-29 | MED-101, F, 23:30–LocalTime.MAX | Hueco creado | Valores límite |
| CP-30 | MED-102, F, 09:00–09:30 | Hueco creado, aunque otro médico tenga ese horario | Equivalencia |
| CP-31 | MED-101, F2, 09:00–09:30 | Hueco creado, aunque exista en otra fecha | Equivalencia |
| CP-32 | MED-101, F, 09:05–09:20 | Excepción por solapamiento | Equivalencia |
| CP-33 | MED-101, F, 08:30–10:30 | Excepción por solapamiento | Equivalencia |
| CP-34 | Bloquear H-001 e intentar crear un hueco de 09:00–09:30 para MED-101, F | Excepción por solapamiento | Equivalencia, estados |
| CP-35 | Crear dos huecos válidos de 11:00–11:30 y 11:30–12:00 para MED-101, F | Identificadores distintos, no vacíos y ambos huecos almacenados | Adecuación funcional |
| CP-36 | Crear un hueco válido y consultar su agenda | El hueco aparece con los datos correctos, estado DISPONIBLE y cita asociada null | Adecuación funcional |

### Bloqueo de huecos

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-37 | H-001, "Mantenimiento" | true, estado BLOQUEADO | Estados, regresión |
| CP-38 | H-002, "Operación clínica" | Excepción, permanece OCUPADO | Estados, regresión |
| CP-39 | H-999, "Mantenimiento" | Excepción | Equivalencia, regresión |
| CP-40 | null, "Mantenimiento" | Excepción | Equivalencia, regresión |
| CP-41 | "", "Mantenimiento" | Excepción | Equivalencia, regresión |
| CP-42 | "   ", "Mantenimiento" | Excepción | Equivalencia, regresión |
| CP-43 | H-001, null | Excepción, permanece DISPONIBLE | Equivalencia, regresión |
| CP-44 | H-001, "" | Excepción, permanece DISPONIBLE | Equivalencia, regresión |
| CP-45 | H-001, "   " | Excepción, permanece DISPONIBLE | Equivalencia, regresión |
| CP-46 | H-001 previamente bloqueado, "Segunda solicitud" | true, permanece BLOQUEADO | Estados, regresión |

### Desbloqueo de huecos

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-47 | H-001 previamente bloqueado | true, estado DISPONIBLE | Estados, regresión |
| CP-48 | H-003 disponible | Excepción, permanece DISPONIBLE | Estados, regresión |
| CP-49 | H-002 ocupado | Excepción, permanece OCUPADO | Estados, regresión |
| CP-50 | H-999 | Excepción | Equivalencia, regresión |
| CP-51 | null | Excepción | Equivalencia, regresión |
| CP-52 | "" | Excepción | Equivalencia, regresión |
| CP-53 | "   " | Excepción | Equivalencia, regresión |
| CP-54 | Bloquear y desbloquear H-001 e intentar desbloquearlo nuevamente | Excepción | Estados, regresión |

### Pruebas del modelo y repositorio

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-55 | Crear HuecoAgenda con datos válidos | Atributos correctos, DISPONIBLE y cita asociada null | Equivalencia |
| CP-56 | Crear HuecoAgenda con médico null, vacío o espacios, en ejecuciones independientes | IllegalArgumentException | Equivalencia |
| CP-57 | Crear HuecoAgenda con fecha null | IllegalArgumentException | Equivalencia |
| CP-58 | Crear HuecoAgenda con inicio null | IllegalArgumentException | Equivalencia |
| CP-59 | Crear HuecoAgenda con fin null | IllegalArgumentException | Equivalencia |
| CP-60 | Crear HuecoAgenda con horas iguales o invertidas, en ejecuciones independientes | IllegalArgumentException | Valores límite |
| CP-61 | Modificar estado y cita asociada de un hueco | Los getters devuelven los nuevos valores | Adecuación funcional |
| CP-62 | Crear un repositorio nuevo | No contiene registros | Adecuación funcional |
| CP-63 | Guardar H-001 y buscarlo por ID | Devuelve el hueco guardado | Adecuación funcional |
| CP-64 | Guardar null | IllegalArgumentException | Equivalencia |
| CP-65 | Buscar un identificador inexistente | null | Equivalencia |
| CP-66 | Buscar un identificador null | null | Equivalencia |
| CP-67 | Comprobar existencia de un ID guardado | true | Equivalencia |
| CP-68 | Comprobar existencia de un ID inexistente | false | Equivalencia |
| CP-69 | Comprobar existencia de un ID null | false | Equivalencia |
| CP-70 | Guardar un hueco y actualizarlo con el mismo ID | Se conserva un único registro con los datos actualizados | Adecuación funcional |
| CP-71 | Crear el servicio con repositorio null | NullPointerException | Equivalencia |
| CP-72 | Crear dos repositorios y guardar un hueco solo en el primero | El segundo repositorio permanece vacío | Aislamiento |

### Pruebas de calidad

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-73 | Intentar habilitar un hueco solapado | Se rechaza la operación y la agenda conserva los registros anteriores | Fiabilidad |
| CP-74 | Intentar bloquear H-002 | Se rechaza la operación y conserva su estado y cita asociada | Integridad |
| CP-75 | Bloquear H-001 y consultar H-002 y H-003 | Los otros huecos no sufren modificaciones | Adecuación funcional |
| CP-76 | Crear dos servicios utilizando el mismo repositorio y habilitar un hueco desde uno | El segundo servicio puede consultar el hueco creado | Adecuación funcional |

### Transiciones de estado

| Estado inicial | Operación | Estado final | Resultado |
|---|---|---|---|
| DISPONIBLE | Bloquear | BLOQUEADO | true |
| BLOQUEADO | Bloquear | BLOQUEADO | true |
| OCUPADO | Bloquear | OCUPADO | Excepción |
| BLOQUEADO | Desbloquear | DISPONIBLE | true |
| DISPONIBLE | Desbloquear | DISPONIBLE | Excepción |
| OCUPADO | Desbloquear | OCUPADO | Excepción |

### Restricciones y limitaciones

- No se utilizan mocks del caso de uso, ya que se debe comprobar la implementación real.
- Los datos se almacenan en memoria y no persisten entre ejecuciones.
- No se comprueba la existencia de médicos en sistemas externos.
- No se realizan pruebas de autorización, auditoría o integración con citas porque estas funcionalidades requieren coordinación con otros casos de uso.
- No se garantiza el comportamiento ante accesos concurrentes dentro del alcance actual.
- No se fuerza una colisión de identificadores aleatorios, ya que no existe un generador de identificadores inyectable. Se comprueba que los identificadores generados en las pruebas sean distintos.
- No se modifica la lógica de negocio para conseguir una mayor cobertura.

## Trazabilidad

| Requisito | Operación o componente | Casos de prueba |
|---|---|---|
| RF14 | Consultar agenda diaria | CP-01 a CP-09, PW-C01 a PW-C09 |
| RF14 | Habilitar huecos | CP-10 a CP-36, PW-H01 a PW-H08 |
| RF14 | Bloquear huecos | CP-37 a CP-46, PW-B01 a PW-B10 |
| RF14 | Desbloquear huecos | CP-47 a CP-54 |
| RF14, D-0012 | Modelo, repositorio e inyección de dependencias | CP-55 a CP-72 |
| RF14, PC-01 | Adecuación funcional, integridad y fiabilidad | CP-73 a CP-76 |

Se trasladaron los escenarios de regresión útiles del antiguo `GestionAgendasMedicosMockTest` a pruebas del servicio real. Tras verificar la cobertura equivalente, se retiraron ese test y `GestionAgendasMedicosMock`, que ya no tenían consumidores.

### Trazabilidad CP–JUnit

Los métodos de prueba incluyen el identificador CP en el nombre o en `@DisplayName`. Las combinaciones pairwise se indican mediante PW-C, PW-H y PW-B.

| Casos | Clase y método(s) JUnit |
|---|---|
| CP-01–CP-04 | [`GestionAgendasMedicosTest`](../../servidor/src/test/java/es/uclm/esi/iso2/servicio/GestionAgendasMedicosTest.java): `cp01_...` a `cp04_...` |
| CP-05–CP-08 | `GestionAgendasMedicosTest#cp05_a_cp08_rechazaConsultaInvalida` |
| CP-09 | `GestionAgendasMedicosTest#cp09_consultaRepositorioVacio` |
| CP-10–CP-15 | `GestionAgendasMedicosTest#cp10_...` a `cp15_...` |
| CP-16–CP-18 | `GestionAgendasMedicosTest#cp16_a_cp18_rechazaMedicoInvalido` |
| CP-19–CP-36 | `GestionAgendasMedicosTest#cp19_...` a `cp36_...` |
| CP-37–CP-39 | `GestionAgendasMedicosTest#cp37_...` a `cp39_...` |
| CP-40–CP-42 | `GestionAgendasMedicosTest#cp40_a_cp42_rechazaIdDeBloqueoInvalido` |
| CP-43–CP-45 | `GestionAgendasMedicosTest#cp43_a_cp45_rechazaMotivoInvalido` |
| CP-46–CP-47 | `GestionAgendasMedicosTest#cp46_...`, `cp47_...` |
| CP-48–CP-49 | `GestionAgendasMedicosTest#cp48_a_cp49_rechazaDesbloquearEstadoIncorrecto` |
| CP-50 | `GestionAgendasMedicosTest#cp50_rechazaDesbloquearInexistente` |
| CP-51–CP-53 | `GestionAgendasMedicosTest#cp51_a_cp53_rechazaIdDeDesbloqueoInvalido` |
| CP-54 | `GestionAgendasMedicosTest#cp54_rechazaSegundoDesbloqueo` |
| CP-55–CP-61 | [`HuecoAgendaTest`](../../servidor/src/test/java/es/uclm/esi/iso2/modelo/HuecoAgendaTest.java): `cp55_...` a `cp61_...` |
| CP-62–CP-70 | [`RepositorioAgendasMedicosTest`](../../servidor/src/test/java/es/uclm/esi/iso2/persistencia/RepositorioAgendasMedicosTest.java): `cp62_...` a `cp70_...` |
| CP-71 | `GestionAgendasMedicosTest#cp71_rechazaRepositorioNulo` |
| CP-72 | `RepositorioAgendasMedicosTest#cp72_repositoriosAislados` |
| CP-73–CP-76 | `GestionAgendasMedicosTest#cp73_...` a `cp76_...` |
| PW-C01–PW-C09 | `GestionAgendasMedicosTest#cubrePairwiseConsulta` |
| PW-H01–PW-H08 | `GestionAgendasMedicosTest#cubrePairwiseHabilitacion` |
| PW-B01–PW-B10 | `GestionAgendasMedicosTest#cubrePairwiseBloqueo` |

### Resultados de ejecución y cobertura

**Ejecución:** `mvn clean verify` desde la raíz del proyecto terminó con `BUILD SUCCESS` el 02/12/2026 a las 10:35:17. Se utilizó Java 21.0.4 y Maven 3.9.16, en la rama `bugfix/CU14-refactor-servicio`. El módulo servidor mantiene la versión 1.0.0-SNAPSHOT.

**Resultados globales del servidor:** 502 pruebas ejecutadas y superadas; 0 fallos, 0 errores y 0 omisiones. La cobertura fue de 581/637 líneas (91,21 %) y 300/354 ramas (84,75 %).

**Resultados de CU14:** 106 pruebas superadas, sin fallos, errores ni omisiones: 86 en `GestionAgendasMedicosTest`, 10 en `HuecoAgendaTest` y 10 en `RepositorioAgendasMedicosTest`.

| Clase | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| `GestionAgendasMedicosImpl` | 45/45 | 43/44 |
| `RepositorioAgendasMedicos` | 20/20 | 12/12 |
| `HuecoAgenda` | 22/22 | 12/12 |
| `EstadoHueco` | 4/4 | No aplicable |
| **Total CU14** | **91/91 (100 %)** | **67/68 (98,53 %)** |

Se cumplen los mínimos del 75 % de líneas y 65 % de ramas, tanto en el servidor como en CU14. La ejecución limpia no mostró la incompatibilidad anterior de datos de JaCoCo. El módulo cliente no tiene código ni pruebas y queda registrado como «sin resultados».

**Estado:** Pruebas JUnit implementadas y `mvn clean verify` ejecutado.