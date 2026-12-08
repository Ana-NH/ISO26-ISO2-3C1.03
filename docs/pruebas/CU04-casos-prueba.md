
# Diseño de casos de prueba — CU04 Servidor

## 1. Información general

- Caso de uso: CU04 — Comunicar incidencias y completar encuestas.
- Requisito funcional: RF04.
- Actor: Paciente.
- Módulo: Servidor.
- Fase: Construcción.
- Iteración: 5.
- Release objetivo: v0.5.0.
- Versión del servidor: 1.8.0-SNAPSHOT.
- Versión de contratos: 0.8.0-SNAPSHOT.
- Fecha: 08/12/2026.
- Issue original: #11.
- Issue de refactorización: #145.
- Rama: bugfix/CU04-refactor-servicio.
- Commit de partida: d37c4b8.
- Decisiones arquitectónicas: D-010, D-0012 y D-0013.
- Estado: implementación y verificación local completadas. Pruebas específicas y de regresión superadas. Pendiente de revisión independiente, integración en develop y comprobación definitiva de calidad mediante SonarQube.

## 2. Objetivo

Verificar el funcionamiento del servicio real de gestión de
incidencias y encuestas de satisfacción de los pacientes.

Se comprobará el registro y la consulta de incidencias y
encuestas, la validación de entradas, la generación de
identificadores, las fechas, la autorización mediante sesiones
y el aislamiento de los datos de cada paciente.

También se comprobará que la refactorización conserva las
reglas de negocio de la implementación anterior.

## 3. Elementos objeto de prueba

- ServicioIncidenciasEncuestasPaciente.
- RepositorioIncidenciasEnMemoria.
- RepositorioEncuestasEnMemoria.
- IncidenciasEncuestasPacienteAdaptador.
- ComposicionIncidenciasEncuestasPaciente.
- Incidencia.
- EncuestaSatisfaccion.
- IncidenciaDto.
- EncuestaSatisfaccionDto.

Se reutilizará ServicioSesiones para comprobar la autorización
de las operaciones del CU04.

## 4. Estrategia de pruebas

- Pruebas unitarias con JUnit Jupiter 6.1.3.
- Clases de equivalencia.
- Análisis de valores límite.
- Each-Use.
- Pairwise.
- Conjetura de errores.
- Pruebas de autorización y aislamiento.
- Pruebas de concurrencia.
- Pruebas de integración entre componentes reales.
- Pruebas de regresión.
- Cobertura de líneas y ramas mediante JaCoCo.

Los repositorios en memoria y el servicio de negocio serán
componentes reales. Se utilizará un proveedor de autenticación
controlado para las pruebas que requieran sesiones.

## 5. Clases de equivalencia

### 5.1. DNI del paciente

| Clase | Valor representativo | Validez |
|---|---|---|
| D1 | null | No válida |
| D2 | "" | No válida |
| D3 | "   " | No válida |
| D4 | "12345678A" | Válida |
| D5 | "99999999X" | Válida, otro paciente |
| D6 | "11111111H" | Válida, sin registros |

El contrato interno exige un DNI no nulo ni en blanco.
No se añaden restricciones de formato no establecidas
en el contrato anterior.

### 5.2. Descripción de la incidencia

| Clase | Valor representativo | Validez |
|---|---|---|
| I1 | null | No válida |
| I2 | "" | No válida |
| I3 | "   " | No válida |
| I4 | "X" | Válida |
| I5 | "Retraso en recepción" | Válida |
| I6 | "  Retraso  " | Válida |

Se conservarán los espacios de las descripciones válidas.

### 5.3. Puntuación de la encuesta

| Clase | Valor representativo | Validez |
|---|---|---|
| P1 | 0 | No válida |
| P2 | 1 | Válida |
| P3 | 3 | Válida |
| P4 | 5 | Válida |
| P5 | 6 | No válida |

### 5.4. Comentario de la encuesta

| Clase | Valor representativo | Validez |
|---|---|---|
| C1 | null | No válida |
| C2 | "" | Válida |
| C3 | "   " | Válida |
| C4 | "Servicio correcto" | Válida |

### 5.5. Estado de la sesión

| Clase | Situación | Validez |
|---|---|---|
| S1 | Paciente autenticado | Válida |
| S2 | Médico autenticado | No válida |
| S3 | Administrativo autenticado | No válida |
| S4 | Administrador autenticado | No válida |
| S5 | Referencia nula | No válida |
| S6 | Referencia inexistente | No válida |
| S7 | Referencia malformada | No válida |
| S8 | Sesión revocada | No válida |
| S9 | Sesión caducada por inactividad | No válida |
| S10 | Sesión caducada por vida absoluta | No válida |

## 6. Análisis de valores límite

| Parámetro | Valor inferior | Mínimo válido | Valor interior | Máximo válido | Valor superior |
|---|---|---|---|---|---|
| Puntuación | 0 | 1 | 3 | 5 | 6 |

Para la descripción de una incidencia se comprobará
la longitud cero y la longitud mínima válida de un carácter.

No se establece una longitud máxima de descripción o
comentario porque el contrato no define dicho límite.

## 7. Casos de prueba del servicio

### 7.1. Registro de incidencias

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| CP-01 | registrarIncidencia | DNI válido, descripción válida | Incidencia registrada con estado ABIERTA | Equivalencia |
| CP-02 | registrarIncidencia | DNI válido, "X" | Registro correcto | Valor límite |
| CP-03 | registrarIncidencia | DNI válido, "  Retraso  " | Conserva los espacios | Equivalencia |
| CP-04 | registrarIncidencia | DNI nulo | IllegalArgumentException | Error |
| CP-05 | registrarIncidencia | DNI vacío | IllegalArgumentException | Equivalencia |
| CP-06 | registrarIncidencia | DNI en blanco | IllegalArgumentException | Equivalencia |
| CP-07 | registrarIncidencia | Descripción nula | IllegalArgumentException | Error |
| CP-08 | registrarIncidencia | Descripción vacía | IllegalArgumentException | Valor límite |
| CP-09 | registrarIncidencia | Descripción en blanco | IllegalArgumentException | Equivalencia |
| CP-10 | registrarIncidencia | Dos incidencias iguales | Identificadores diferentes | Duplicados |
| CP-11 | registrarIncidencia | Reloj fijo | Fecha igual a la del reloj | Equivalencia |
| CP-12 | registrarIncidencia | Entrada incorrecta | No se guarda ningún registro | Integridad |
| CP-13 | registrarIncidencia | Dos pacientes diferentes | Cada incidencia conserva su titular | Aislamiento |

### 7.2. Consulta de incidencias

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| CP-14 | consultarIncidencias | Paciente con incidencias | Devuelve sus incidencias | Equivalencia |
| CP-15 | consultarIncidencias | Paciente sin incidencias | Lista vacía | Error |
| CP-16 | consultarIncidencias | DNI nulo | IllegalArgumentException | Error |
| CP-17 | consultarIncidencias | DNI vacío | IllegalArgumentException | Equivalencia |
| CP-18 | consultarIncidencias | DNI en blanco | IllegalArgumentException | Equivalencia |
| CP-19 | consultarIncidencias | Registros de varios pacientes | Solo devuelve los propios | Aislamiento |
| CP-20 | consultarIncidencias | Intento de modificar la lista | UnsupportedOperationException | Integridad |
| CP-21 | consultarIncidencias | Modificación de una incidencia devuelta | No altera el registro almacenado | Integridad |

### 7.3. Registro de encuestas

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| CP-22 | registrarEncuesta | DNI válido, 3, comentario válido | Encuesta registrada | Equivalencia |
| CP-23 | registrarEncuesta | DNI válido, 1, comentario válido | Registro correcto | Valor límite |
| CP-24 | registrarEncuesta | DNI válido, 5, comentario válido | Registro correcto | Valor límite |
| CP-25 | registrarEncuesta | DNI válido, 0, comentario válido | IllegalArgumentException | Valor límite |
| CP-26 | registrarEncuesta | DNI válido, 6, comentario válido | IllegalArgumentException | Valor límite |
| CP-27 | registrarEncuesta | DNI nulo, 3, comentario válido | IllegalArgumentException | Error |
| CP-28 | registrarEncuesta | DNI vacío, 3, comentario válido | IllegalArgumentException | Equivalencia |
| CP-29 | registrarEncuesta | DNI en blanco, 3, comentario válido | IllegalArgumentException | Equivalencia |
| CP-30 | registrarEncuesta | DNI válido, 3, comentario nulo | IllegalArgumentException | Error |
| CP-31 | registrarEncuesta | DNI válido, 1, comentario vacío | Registro correcto | Equivalencia |
| CP-32 | registrarEncuesta | DNI válido, 3, comentario en blanco | Registro correcto | Equivalencia |
| CP-33 | registrarEncuesta | Dos encuestas iguales | Identificadores diferentes | Duplicados |
| CP-34 | registrarEncuesta | Reloj fijo | Fecha igual a la del reloj | Equivalencia |
| CP-35 | registrarEncuesta | Entrada incorrecta | No se guarda ningún registro | Integridad |
| CP-36 | registrarEncuesta | Dos pacientes diferentes | Cada encuesta conserva su titular | Aislamiento |

### 7.4. Consulta de encuestas

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| CP-37 | consultarEncuestas | Paciente con encuestas | Devuelve sus encuestas | Equivalencia |
| CP-38 | consultarEncuestas | Paciente sin encuestas | Lista vacía | Error |
| CP-39 | consultarEncuestas | DNI nulo | IllegalArgumentException | Error |
| CP-40 | consultarEncuestas | DNI vacío | IllegalArgumentException | Equivalencia |
| CP-41 | consultarEncuestas | DNI en blanco | IllegalArgumentException | Equivalencia |
| CP-42 | consultarEncuestas | Registros de varios pacientes | Solo devuelve los propios | Aislamiento |
| CP-43 | consultarEncuestas | Intento de modificar la lista | UnsupportedOperationException | Integridad |

### 7.5. Inyección de dependencias

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| CP-44 | Constructor | Repositorio de incidencias nulo | NullPointerException | Error |
| CP-45 | Constructor | Repositorio de encuestas nulo | NullPointerException | Error |
| CP-46 | Constructor | Reloj nulo | NullPointerException | Error |

## 8. Casos de prueba de persistencia

### 8.1. Repositorio de incidencias

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| RI-01 | Constructor | Repositorio nuevo | Sin registros | Equivalencia |
| RI-02 | siguienteIdentificador | Primera llamada | INC-001 | Equivalencia |
| RI-03 | siguienteIdentificador | Dos llamadas consecutivas | INC-001 e INC-002 | Integridad |
| RI-04 | guardar | Incidencia válida | Registro almacenado | Equivalencia |
| RI-05 | guardar | null | IllegalArgumentException | Error |
| RI-06 | guardar | Identificador duplicado | IllegalArgumentException, conserva el original | Duplicados |
| RI-07 | consultarPorPaciente | DNI nulo | IllegalArgumentException | Error |
| RI-08 | consultarPorPaciente | DNI vacío | IllegalArgumentException | Equivalencia |
| RI-09 | consultarPorPaciente | DNI en blanco | IllegalArgumentException | Equivalencia |
| RI-10 | consultarPorPaciente | Dos pacientes | Solo registros propios | Aislamiento |
| RI-11 | consultarPorPaciente | Paciente sin registros | Lista vacía | Equivalencia |
| RI-12 | guardar | Modificar la incidencia original | No altera el registro almacenado | Copia defensiva |
| RI-13 | guardar | Modificar la incidencia devuelta | No altera el registro almacenado | Copia defensiva |
| RI-14 | consultarPorPaciente | Modificar incidencia consultada | No altera el registro almacenado | Copia defensiva |
| RI-15 | consultarPorPaciente | Modificar la lista | UnsupportedOperationException | Integridad |
| RI-16 | siguienteIdentificador | INC-001 ya almacenado | Genera INC-002 | Duplicados |
| RI-17 | guardar | Incidencia EN_REVISION | Conserva el estado | Equivalencia |
| RI-18 | guardar | Incidencia RESUELTA | Conserva el estado | Equivalencia |
| RI-19 | siguienteIdentificador | Llamadas concurrentes | Identificadores diferentes | Concurrencia |
| RI-20 | guardar | Registros concurrentes con IDs reservados | Todos se almacenan sin pérdidas | Concurrencia |

### 8.2. Repositorio de encuestas

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| RE-01 | Constructor | Repositorio nuevo | Sin registros | Equivalencia |
| RE-02 | siguienteIdentificador | Primera llamada | ENC-001 | Equivalencia |
| RE-03 | siguienteIdentificador | Dos llamadas consecutivas | ENC-001 y ENC-002 | Integridad |
| RE-04 | guardar | Encuesta válida | Registro almacenado | Equivalencia |
| RE-05 | guardar | null | IllegalArgumentException | Error |
| RE-06 | guardar | Identificador duplicado | IllegalArgumentException, conserva el original | Duplicados |
| RE-07 | consultarPorPaciente | DNI nulo | IllegalArgumentException | Error |
| RE-08 | consultarPorPaciente | DNI vacío | IllegalArgumentException | Equivalencia |
| RE-09 | consultarPorPaciente | DNI en blanco | IllegalArgumentException | Equivalencia |
| RE-10 | consultarPorPaciente | Dos pacientes | Solo registros propios | Aislamiento |
| RE-11 | consultarPorPaciente | Paciente sin registros | Lista vacía | Equivalencia |
| RE-12 | consultarPorPaciente | Modificar la lista | UnsupportedOperationException | Integridad |
| RE-13 | siguienteIdentificador | ENC-001 ya almacenado | Genera ENC-002 | Duplicados |
| RE-14 | siguienteIdentificador | Llamadas concurrentes | Identificadores diferentes | Concurrencia |
| RE-15 | guardar | Registros concurrentes con IDs reservados | Todos se almacenan sin pérdidas | Concurrencia |

## 9. Casos de prueba de autorización y adaptación

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| AU-01 | registrarIncidencia | Paciente autenticado | DTO de incidencia propia | Integración |
| AU-02 | consultarIncidencias | Paciente autenticado | DTO de incidencias propias | Integración |
| AU-03 | registrarEncuesta | Paciente autenticado | DTO de encuesta propia | Integración |
| AU-04 | consultarEncuestas | Paciente autenticado | DTO de encuestas propias | Integración |
| AU-05 | Cuatro operaciones | Médico autenticado | SecurityException | Autorización |
| AU-06 | Cuatro operaciones | Administrativo autenticado | SecurityException | Autorización |
| AU-07 | Cuatro operaciones | Administrador autenticado | SecurityException | Autorización |
| AU-08 | Cuatro operaciones | Referencia nula | SecurityException | Error |
| AU-09 | Cuatro operaciones | Referencia inexistente | SecurityException | Error |
| AU-10 | Cuatro operaciones | Referencia malformada | SecurityException | Error |
| AU-11 | Cuatro operaciones | Sesión revocada | SecurityException | Seguridad |
| AU-12 | Cuatro operaciones | Sesión caducada por inactividad | SecurityException | Valor límite |
| AU-13 | Cuatro operaciones | Sesión caducada por vida absoluta | SecurityException | Valor límite |
| AU-14 | registrarIncidencia | Sesión inválida y descripción nula | SecurityException antes de validar | Seguridad |
| AU-15 | registrarEncuesta | Sesión inválida y puntuación incorrecta | SecurityException antes de validar | Seguridad |
| AU-16 | consultarIncidencias | Dos pacientes autenticados | Aislamiento de incidencias | Seguridad |
| AU-17 | consultarEncuestas | Dos pacientes autenticados | Aislamiento de encuestas | Seguridad |
| AU-18 | registrarIncidencia | Sesión válida y descripción incorrecta | IllegalArgumentException | Error |
| AU-19 | registrarEncuesta | Sesión válida y encuesta incorrecta | IllegalArgumentException | Error |
| AU-20 | consultarIncidencias | Intento de modificar lista DTO | UnsupportedOperationException | Integridad |
| AU-21 | consultarEncuestas | Intento de modificar lista DTO | UnsupportedOperationException | Integridad |
| AU-22 | consultarIncidencias | Incidencia EN_REVISION | DTO con estado EN_REVISION | Conversión |
| AU-23 | consultarIncidencias | Incidencia RESUELTA | DTO con estado RESUELTA | Conversión |
| AU-24 | Constructor | Servicio nulo | NullPointerException | Error |
| AU-25 | Constructor | Servicio de sesiones nulo | NullPointerException | Error |
| AU-26 | registrarIncidencia | Sesión no autorizada | No se almacenan datos | Seguridad |
| AU-27 | registrarEncuesta | Sesión no autorizada | No se almacenan datos | Seguridad |

Los casos AU-05 a AU-13 se implementan mediante pruebas
parametrizadas de JUnit, con una ejecución independiente
por cada operación y situación.

Cada escenario se ejecuta para las cuatro operaciones
del contrato, obteniendo 36 ejecuciones independientes
de autorización, con una nueva preparación del entorno
en cada ejecución.

Las pruebas de caducidad utilizarán fuentes de tiempo
controladas, sin esperas reales.

## 10. Casos de prueba del modelo y DTO

### 10.1. Entidades de dominio

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| MOD-01 | Constructor Incidencia | Datos válidos | Atributos correctos y estado ABIERTA | Equivalencia |
| MOD-02 | Constructor Incidencia | ID nulo | IllegalArgumentException | Error |
| MOD-03 | Constructor Incidencia | ID vacío | IllegalArgumentException | Equivalencia |
| MOD-04 | Constructor Incidencia | ID en blanco | IllegalArgumentException | Equivalencia |
| MOD-05 | Constructor Incidencia | DNI nulo | IllegalArgumentException | Error |
| MOD-06 | Constructor Incidencia | DNI vacío | IllegalArgumentException | Equivalencia |
| MOD-07 | Constructor Incidencia | DNI en blanco | IllegalArgumentException | Equivalencia |
| MOD-08 | Constructor Incidencia | Descripción nula | IllegalArgumentException | Error |
| MOD-09 | Constructor Incidencia | Descripción vacía | IllegalArgumentException | Equivalencia |
| MOD-10 | Constructor Incidencia | Descripción en blanco | IllegalArgumentException | Equivalencia |
| MOD-11 | Constructor Incidencia | Fecha nula | IllegalArgumentException | Error |
| MOD-12 | actualizarEstado | EN_REVISION | Estado actualizado | Transición |
| MOD-13 | actualizarEstado | RESUELTA | Estado actualizado | Transición |
| MOD-14 | actualizarEstado | null | IllegalArgumentException | Error |
| MOD-15 | equals/hashCode Incidencia | Mismo ID | Igualdad y mismo hashCode | Equivalencia |
| MOD-16 | equals Incidencia | Distinto ID | Objetos diferentes | Equivalencia |
| MOD-17 | equals Incidencia | null u otro tipo | false | Error |
| MOD-18 | Constructor EncuestaSatisfaccion | Datos válidos | Atributos correctos | Equivalencia |
| MOD-19 | Constructor EncuestaSatisfaccion | ID nulo | IllegalArgumentException | Error |
| MOD-20 | Constructor EncuestaSatisfaccion | ID vacío | IllegalArgumentException | Equivalencia |
| MOD-21 | Constructor EncuestaSatisfaccion | ID en blanco | IllegalArgumentException | Equivalencia |
| MOD-22 | Constructor EncuestaSatisfaccion | DNI nulo | IllegalArgumentException | Error |
| MOD-23 | Constructor EncuestaSatisfaccion | DNI vacío | IllegalArgumentException | Equivalencia |
| MOD-24 | Constructor EncuestaSatisfaccion | DNI en blanco | IllegalArgumentException | Equivalencia |
| MOD-25 | Constructor EncuestaSatisfaccion | Puntuación 0 | IllegalArgumentException | Valor límite |
| MOD-26 | Constructor EncuestaSatisfaccion | Puntuación 1 | Encuesta válida | Valor límite |
| MOD-27 | Constructor EncuestaSatisfaccion | Puntuación 5 | Encuesta válida | Valor límite |
| MOD-28 | Constructor EncuestaSatisfaccion | Puntuación 6 | IllegalArgumentException | Valor límite |
| MOD-29 | Constructor EncuestaSatisfaccion | Comentario nulo | IllegalArgumentException | Error |
| MOD-30 | Constructor EncuestaSatisfaccion | Comentario vacío | Encuesta válida | Equivalencia |
| MOD-31 | Constructor EncuestaSatisfaccion | Fecha nula | IllegalArgumentException | Error |
| MOD-32 | equals/hashCode EncuestaSatisfaccion | Mismo ID | Igualdad y mismo hashCode | Equivalencia |
| MOD-33 | equals EncuestaSatisfaccion | Distinto ID | Objetos diferentes | Equivalencia |
| MOD-34 | equals EncuestaSatisfaccion | null u otro tipo | false | Error |
| MOD-35 | equals Incidencia | Misma instancia | true | Equivalencia |
| MOD-36 | equals EncuestaSatisfaccion | Misma instancia | true | Equivalencia |

### 10.2. Contratos compartidos

| ID | Método | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| DTO-01 | Constructor IncidenciaDto | Datos válidos | DTO correcto | Equivalencia |
| DTO-02 | Constructor IncidenciaDto | ID nulo | IllegalArgumentException | Error |
| DTO-03 | Constructor IncidenciaDto | ID vacío | IllegalArgumentException | Equivalencia |
| DTO-04 | Constructor IncidenciaDto | ID en blanco | IllegalArgumentException | Equivalencia |
| DTO-05 | Constructor IncidenciaDto | Descripción nula | IllegalArgumentException | Error |
| DTO-06 | Constructor IncidenciaDto | Descripción vacía | IllegalArgumentException | Equivalencia |
| DTO-07 | Constructor IncidenciaDto | Descripción en blanco | IllegalArgumentException | Equivalencia |
| DTO-08 | Constructor IncidenciaDto | Fecha nula | NullPointerException | Error |
| DTO-09 | Constructor IncidenciaDto | Estado nulo | NullPointerException | Error |
| DTO-10 | Constructor EncuestaSatisfaccionDto | Datos válidos | DTO correcto | Equivalencia |
| DTO-11 | Constructor EncuestaSatisfaccionDto | ID nulo | IllegalArgumentException | Error |
| DTO-12 | Constructor EncuestaSatisfaccionDto | ID vacío | IllegalArgumentException | Equivalencia |
| DTO-13 | Constructor EncuestaSatisfaccionDto | ID en blanco | IllegalArgumentException | Equivalencia |
| DTO-14 | Constructor EncuestaSatisfaccionDto | Puntuación 0 | IllegalArgumentException | Valor límite |
| DTO-15 | Constructor EncuestaSatisfaccionDto | Puntuación 1 | DTO correcto | Valor límite |
| DTO-16 | Constructor EncuestaSatisfaccionDto | Puntuación 5 | DTO correcto | Valor límite |
| DTO-17 | Constructor EncuestaSatisfaccionDto | Puntuación 6 | IllegalArgumentException | Valor límite |
| DTO-18 | Constructor EncuestaSatisfaccionDto | Comentario nulo | IllegalArgumentException | Error |
| DTO-19 | Constructor EncuestaSatisfaccionDto | Comentario vacío | DTO correcto | Equivalencia |
| DTO-20 | Constructor EncuestaSatisfaccionDto | Fecha nula | NullPointerException | Error |

## 11. Cobertura Each-Use

Cada clase de equivalencia se comprobará al menos una vez.

| Clases | Casos asociados |
|---|---|
| D1, D2, D3 | CP-04, CP-05, CP-06 |
| D4, D5 | CP-13, CP-36 |
| D6 | CP-15, CP-38 |
| I1, I2, I3 | CP-07, CP-08, CP-09 |
| I4, I5, I6 | CP-02, CP-01, CP-03 |
| P1, P2, P3, P4, P5 | CP-25, CP-23, CP-22, CP-24, CP-26 |
| C1, C2, C3, C4 | CP-30, CP-31, CP-32, CP-22 |
| S1 | AU-01 a AU-04 |
| S2 a S10 | AU-05 a AU-13 |

La cobertura prevista es de 31 niveles de equivalencia
distribuidos entre DNI (6), descripción (6), puntuación (5),
comentario (4) y estado de la sesión (10).

## 12. Cobertura Pairwise

### 12.1. Registro de incidencias

Se agrupan las clases de equivalencia de DNI y descripción
en dos niveles: válido y no válido.

| ID | DNI | Descripción | Resultado esperado |
|---|---|---|---|
| PW-I-01 | Válido | Válida | Registro correcto |
| PW-I-02 | Válido | No válida | IllegalArgumentException |
| PW-I-03 | No válido | Válida | IllegalArgumentException |
| PW-I-04 | No válido | No válida | IllegalArgumentException |

Cobertura prevista: 4 de 4 pares.

### 12.2. Registro de encuestas

Se agrupan las clases de equivalencia de DNI, puntuación
y comentario en dos niveles: válido y no válido.

| ID | DNI | Puntuación | Comentario | Resultado esperado |
|---|---|---|---|---|
| PW-E-01 | Válido | Válida | Válido | Registro correcto |
| PW-E-02 | Válido | No válida | No válido | IllegalArgumentException |
| PW-E-03 | No válido | Válida | No válido | IllegalArgumentException |
| PW-E-04 | No válido | No válida | Válido | IllegalArgumentException |

Cobertura prevista: 12 de 12 pares.

Las matrices cubren todas las parejas de niveles agrupados.
Las clases individuales se comprueban mediante Each-Use
y las pruebas específicas de valores límite.

## 13. Pruebas de integración del servidor

| ID | Método o escenario | Entrada | Resultado esperado | Técnica |
|---|---|---|---|---|
| INT-01 | Registro y consulta de incidencia | Paciente autenticado | Recupera la incidencia registrada | Integración |
| INT-02 | Registro y consulta de encuesta | Paciente autenticado | Recupera la encuesta registrada | Integración |
| INT-03 | Aislamiento entre pacientes | Dos sesiones de pacientes | Cada paciente recupera sus datos | Seguridad |
| INT-04 | Cierre y reapertura de sesión | Mismo paciente | Conserva los registros durante la ejecución | Integración |
| INT-05 | Uso de adaptador antiguo | Sesión cerrada | SecurityException | Seguridad |
| INT-06 | Composiciones independientes | Dos composiciones nuevas | No comparten registros | Integridad |
| INT-07 | enMemoria | Servicio de sesiones nulo | NullPointerException | Error |
| INT-08 | enMemoria | Reloj nulo | NullPointerException | Error |
| INT-09 | Registros concurrentes | Varios pacientes autenticados | Identificadores únicos y registros completos | Concurrencia |

## 14. Trazabilidad prevista

| Casos | Clase de pruebas |
|---|---|
| CP-01 a CP-46 | ServicioIncidenciasEncuestasPacienteTest |
| PW-I-01 a PW-I-04 | ServicioIncidenciasEncuestasPacienteTest |
| PW-E-01 a PW-E-04 | ServicioIncidenciasEncuestasPacienteTest |
| RI-01 a RI-20 | RepositorioIncidenciasEnMemoriaTest |
| RE-01 a RE-15 | RepositorioEncuestasEnMemoriaTest |
| AU-01 a AU-27 | IncidenciasEncuestasPacienteAdaptadorTest |
| MOD-01 a MOD-17, MOD-35 | IncidenciaTest |
| MOD-18 a MOD-34, MOD-36 | EncuestaSatisfaccionTest |
| DTO-01 a DTO-20 | ContratosIncidenciasEncuestasTest |
| INT-01 a INT-09 | ComposicionIncidenciasEncuestasPacienteTest |

## 15. Pruebas de regresión

Se conservarán las pruebas históricas de
GestionIncidenciasEncuestasPacienteMockTest.

La verificación inicial del proyecto, anterior a la
refactorización, obtuvo los siguientes resultados:

| Módulo | Pruebas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Cliente | 1315 | 0 | 0 | 0 |
| Servidor | 1810 | 0 | 0 | 0 |
| Total | 3125 | 0 | 0 | 0 |

Commit de referencia: d37c4b8.

Tras implementar las nuevas pruebas se ha ejecutado
`mvn clean verify` desde la raíz del proyecto, obteniendo
un resultado BUILD SUCCESS.

Los resultados posteriores a la refactorización son:

| Módulo | Pruebas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Contratos | 0 | 0 | 0 | 0 |
| Cliente | 1315 | 0 | 0 | 0 |
| Servidor | 2018 | 0 | 0 | 0 |
| **Total** | **3333** | **0** | **0** | **0** |

Se han incorporado 208 nuevas pruebas específicas del CU04
sin introducir fallos en las 3125 pruebas existentes.

Las pruebas de los DTO compartidos se ejecutan desde el
módulo servidor, sin modificar la configuración Maven
del módulo contratos.

Fecha de verificación: 08/12/2026.

## 16. Criterios de aceptación

- Todas las pruebas nuevas superadas.
- Todas las pruebas de regresión superadas.
- Ningún fallo ni error.
- Cumplimiento de las reglas de D-010.
- Autorización en las cuatro operaciones.
- Aislamiento de los datos de los pacientes.
- Identificadores únicos.
- Cobertura de líneas superior al 80 %.
- Cobertura de ramas igual o superior al 65 %.
- Duplicación inferior al 3 %, según la herramienta de calidad.
- Compilación completa mediante mvn clean verify.
- Revisión humana del código y de las pruebas.

## 17. Limitaciones

La persistencia se realiza en memoria y no conserva
los registros entre reinicios de la aplicación.

No se incorpora una operación de cambio de estado
de incidencias desde el cliente, ya que no forma
parte del contrato existente del CU04.

No se comprueba una conexión real con el proveedor
SSO hospitalario.

La integración con la interfaz gráfica se comprobará
durante la implementación del cliente.

## 18. Validación y resultados

- Auditoría humana del diseño: realizada y aprobada el 08/12/2026.
- Implementación de pruebas: completada mediante JUnit 6.
- Ejecución de pruebas específicas: realizada el 08/12/2026.
- Rama: `bugfix/CU04-refactor-servicio`.
- Commit de referencia inicial: `d37c4b8`.
- Cobertura Each-Use: 31 de 31 niveles definidos asociados a pruebas superadas (100 %).
- Cobertura Pairwise: 16 de 16 pares de niveles agrupados cubiertos mediante ocho pruebas superadas (100 %).
- Pruebas específicas: 208 de 208 superadas.
- Pruebas de regresión: 3333 de 3333 superadas, incluyendo las nuevas pruebas.
- Cobertura JaCoCo del servidor CU04: 100 % de líneas y 98,61 % de ramas.
- PMD CPD: sin bloques de duplicación detectados en el servidor.
- Verificación Maven: BUILD SUCCESS.
- Revisión independiente: pendiente.
- Verificación definitiva mediante SonarQube: pendiente.

### 18.1. Resultados de las pruebas específicas

| Clase de pruebas | Ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| ServicioIncidenciasEncuestasPacienteTest | 54 | 0 | 0 | 0 |
| RepositorioIncidenciasEnMemoriaTest | 20 | 0 | 0 | 0 |
| RepositorioEncuestasEnMemoriaTest | 15 | 0 | 0 | 0 |
| IncidenciasEncuestasPacienteAdaptadorTest | 54 | 0 | 0 | 0 |
| IncidenciaTest | 18 | 0 | 0 | 0 |
| EncuestaSatisfaccionTest | 18 | 0 | 0 | 0 |
| ContratosIncidenciasEncuestasTest | 20 | 0 | 0 | 0 |
| ComposicionIncidenciasEncuestasPacienteTest | 9 | 0 | 0 | 0 |
| **Total** | **208** | **0** | **0** | **0** |

### 18.2. Correcciones durante la auditoría

Durante la auditoría se identificó una discrepancia entre el diseño y la implementación de los casos AU-05 a AU-13. Inicialmente, las cuatro operaciones se comprobaban de forma agrupada mediante `assertAll`.

Se sustituyeron estas comprobaciones por pruebas parametrizadas, permitiendo ejecutar cada operación de manera independiente y con una nueva preparación del entorno.

Tras la corrección, el número de pruebas del adaptador aumentó de 27 a 54 y el total de pruebas específicas del CU04 pasó de 181 a 208.

Se ejecutaron nuevamente todas las pruebas específicas, obteniendo un resultado BUILD SUCCESS, sin fallos, errores ni pruebas omitidas.

### 18.3. Resultados de cobertura JaCoCo

La cobertura obtenida para las clases del servidor
asociadas al CU04 es la siguiente:

| Clase | Líneas cubiertas | Cobertura de líneas | Ramas cubiertas | Cobertura de ramas |
|---|---:|---:|---:|---:|
| Incidencia | 29/29 | 100 % | 20/20 | 100 % |
| EncuestaSatisfaccion | 27/27 | 100 % | 20/20 | 100 % |
| EstadoIncidencia | 4/4 | 100 % | N/A | N/A |
| ServicioIncidenciasEncuestasPaciente | 29/29 | 100 % | 10/10 | 100 % |
| RepositorioIncidenciasEnMemoria | 29/29 | 100 % | 10/10 | 100 % |
| RepositorioEncuestasEnMemoria | 27/27 | 100 % | 10/10 | 100 % |
| IncidenciasEncuestasPacienteAdaptador | 36/36 | 100 % | 1/2 | 50 % |
| ComposicionIncidenciasEncuestasPaciente | 7/7 | 100 % | N/A | N/A |
| **Total** | **188/188** | **100 %** | **71/72** | **98,61 %** |

Se supera el objetivo de cobertura de líneas superior
al 80 % y el objetivo de cobertura de ramas igual o
superior al 65 % para el conjunto de clases analizadas.

La única rama no cubierta pertenece al adaptador
IncidenciasEncuestasPacienteAdaptador.

Las clases sin ramas evaluables se identifican como N/A.

La cobertura global de los módulos del proyecto es:

| Módulo | Líneas | Ramas | Instrucciones | Métodos |
|---|---:|---:|---:|---:|
| Cliente | 94,51 % | 82,20 % | 95,39 % | 96,42 % |
| Servidor | 97,22 % | 90,84 % | 97,35 % | 98,39 % |

Informes generados:

- `servidor/target/site/jacoco/index.html`
- `servidor/target/site/jacoco/jacoco.xml`
- `cliente/target/site/jacoco/index.html`
- `cliente/target/site/jacoco/jacoco.xml`

### 18.4. Análisis de duplicación

Se ha ejecutado PMD CPD mediante el comando:

`mvn -pl servidor org.apache.maven.plugins:maven-pmd-plugin:3.28.0:cpd-check`

El análisis ha finalizado con BUILD SUCCESS y no se
han detectado bloques de código duplicado en el
código fuente del servidor analizado.

Informes generados:

- `servidor/target/cpd.xml`
- `servidor/target/reports/cpd.html`

La comprobación definitiva del porcentaje de duplicación
mediante SonarQube queda pendiente de la auditoría
de calidad del proyecto.

### 18.5. Cumplimiento de los criterios de aceptación

| Criterio | Resultado | Estado |
|---|---|---|
| Pruebas específicas | 208/208 | Cumple |
| Pruebas de regresión | 3333/3333 | Cumple |
| Fallos y errores | 0 | Cumple |
| Reglas de negocio D-010 | Pruebas superadas | Cumple |
| Autorización de operaciones | Pruebas superadas | Cumple |
| Aislamiento entre pacientes | Pruebas superadas | Cumple |
| Identificadores únicos | Pruebas superadas | Cumple |
| Cobertura Each-Use | 100 % | Cumple |
| Cobertura Pairwise agrupada | 100 % | Cumple |
| Cobertura de líneas > 80 % | 100 % | Cumple |
| Cobertura de ramas >= 65 % | 98,61 % | Cumple |
| Análisis PMD CPD | Sin duplicaciones detectadas | Cumple |
| Duplicación SonarQube < 3 % | Pendiente de análisis | Pendiente |
| Compilación completa | BUILD SUCCESS | Cumple |
| Revisión independiente | Pendiente | Pendiente |
| Integración continua | Pendiente de Pull Request | Pendiente |

### 18.6. Resultado final

La refactorización del servidor del CU04 ha superado
las pruebas específicas y de regresión, manteniendo
las reglas de negocio establecidas en D-010.

Se han incorporado servicios reales, repositorios
en memoria, contratos compartidos y mecanismos de
autorización basados en las sesiones del CU00.

Los resultados de cobertura superan los umbrales
establecidos en el Plan de Gestión de la Calidad.

La implementación queda preparada para su revisión
independiente y posterior integración en develop,
previa superación de los controles de integración
continua.

La persistencia definitiva, la integración con el
proveedor SSO real y las pruebas de la interfaz gráfica
quedan fuera del alcance de esta refactorización.