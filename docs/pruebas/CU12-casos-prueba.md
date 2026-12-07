# Diseño de pruebas — CU12

## 1. Objetivo, requisitos y clases bajo prueba

- **Caso de uso:** CU12 — Gestionar la modificación, alta y baja de los pacientes.
- **Requisito funcional:** RF12.
- **Actor principal:** Personal administrativo.
- **Fase:** Elaboración.
- **Iteración:** 1.
- **Release objetivo:** v0.1.0.
- **Módulo:** Servidor.
- **Versión:** 1.0.0-SNAPSHOT.
- **Decisión arquitectónica:** D-0012.
- **Rama:** bugfix/CU12-refactor-servicio.
- **Commit de diseño:** d1745bd.

El objetivo de las pruebas es verificar el funcionamiento del servicio real de gestión de pacientes tras la refactorización arquitectónica, comprobando el cumplimiento del contrato original y evitando regresiones.

### Clases bajo prueba

| Clase | Paquete | Responsabilidad |
|---|---|---|
| Paciente | modelo | Datos, identidad, estado y validaciones del paciente. |
| GestionPacientesAdministrativoImpl | servicio | Lógica de negocio de altas, modificaciones, bajas y consultas. |
| RepositorioPacientes | persistencia | Almacenamiento y recuperación de pacientes en memoria. |

Las pruebas se realizarán sobre el servicio real, utilizando un repositorio en memoria inicialmente vacío.

No se necesitan mocks adicionales, puesto que no existen dependencias externas directas en la implementación actual.

## 2. Técnicas de diseño de pruebas

Se utilizarán las siguientes técnicas:

- Particiones en clases de equivalencia.
- Análisis de valores límite cuando proceda.
- Each-use.
- Pairwise.
- Pruebas de escenarios normales y alternativos.
- Pruebas de regresión.

### 2.1 Clases de equivalencia

| Parámetro | Clase válida | Clases inválidas |
|---|---|---|
| DNI | Cadena no vacía ni en blanco | Null, cadena vacía, cadena en blanco |
| Nombre | Cadena no vacía ni en blanco | Null, cadena vacía, cadena en blanco |
| Apellidos | Cadena no vacía ni en blanco | Null, cadena vacía, cadena en blanco |
| Fecha de nacimiento | LocalDate no nulo | Null |
| Teléfono | Cadena no vacía ni en blanco | Null, cadena vacía, cadena en blanco |
| Email | Cadena no vacía ni en blanco | Null, cadena vacía, cadena en blanco |

### 2.2 Clases de equivalencia del estado del paciente

| ID | Estado | Descripción |
|---|---|---|
| E1 | Inexistente | El DNI no se encuentra registrado. |
| E2 | Activo | El paciente existe y está activo. |
| E3 | Inactivo | El paciente existe y está dado de baja. |

### 2.3 Valores límite

| Parámetro | Valor de prueba | Resultado esperado |
|---|---|---|
| Campos String | Null | IllegalArgumentException |
| Campos String | "" | IllegalArgumentException |
| Campos String | " " | IllegalArgumentException |
| Campos String | Una letra no blanca | Aceptado si se cumplen las demás condiciones |
| Fecha de nacimiento | Null | IllegalArgumentException |
| Fecha de nacimiento | LocalDate válido | Aceptado si se cumplen las demás condiciones |

El contrato no establece límites numéricos de longitud, restricciones de edad ni formatos específicos de DNI, teléfono o correo electrónico. Por tanto, no se introducirán restricciones adicionales.

### 2.4 Datos de prueba

Todos los datos utilizados serán ficticios.

| Campo | Paciente inicial | Datos modificados |
|---|---|---|
| DNI | TEST001 | TEST001 |
| Nombre | NombreUno | NombreDos |
| Apellidos | ApellidosUno | ApellidosDos |
| Fecha de nacimiento | 1990-05-14 | 1991-06-15 |
| Teléfono | 600000001 | 600000002 |
| Email | paciente@example.com | actualizado@example.com |
| Activo | true | true |

Se utilizará TEST002 como DNI inexistente cuando proceda.

Cada prueba comenzará con un repositorio nuevo e independiente. Los pacientes necesarios para cada escenario se prepararán expresamente durante el testing.

## 3. Casos de prueba

### 3.1 Alta de pacientes

| ID | Precondición y entradas | Resultado esperado | Técnica |
|---|---|---|---|
| CP-01 | DNI inexistente y todos los datos válidos | Paciente registrado y activo con todos los datos correctos | Escenario normal |
| CP-02 | DNI de un paciente activo ya registrado | IllegalArgumentException. Se conserva el registro original | Equivalencia |
| CP-03 | DNI de un paciente inactivo ya registrado | IllegalArgumentException. Se conserva el paciente inactivo | Equivalencia |
| CP-04 | DNI nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-05 | Nombre nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-06 | Apellidos nulos, vacíos o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-07 | Fecha de nacimiento nula | IllegalArgumentException | Equivalencia |
| CP-08 | Teléfono nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-09 | Email nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-10 | Campos String no blancos de longitud mínima | Alta realizada correctamente | Valores límite |

En todas las altas rechazadas se comprobará que no se ha creado ni sobrescrito ningún paciente.

### 3.2 Modificación de pacientes

| ID | Precondición y entradas | Resultado esperado | Técnica |
|---|---|---|---|
| CP-11 | Paciente activo y nuevos datos válidos | Se actualizan todos los datos editables y se conserva el DNI | Escenario normal |
| CP-12 | DNI inexistente y demás datos válidos | IllegalArgumentException | Equivalencia |
| CP-13 | Paciente inactivo y demás datos válidos | IllegalArgumentException. No se modifican sus datos | Equivalencia |
| CP-14 | DNI nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-15 | Nombre nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-16 | Apellidos nulos, vacíos o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-17 | Fecha de nacimiento nula | IllegalArgumentException | Equivalencia |
| CP-18 | Teléfono nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-19 | Email nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |
| CP-20 | Paciente activo con varios datos nuevos válidos y un email inválido | IllegalArgumentException. Todos los datos originales permanecen sin cambios | Regresión |

### 3.3 Baja de pacientes

| ID | Precondición y entradas | Resultado esperado | Técnica |
|---|---|---|---|
| CP-21 | DNI correspondiente a un paciente activo | Paciente inactivo, conservado en el repositorio | Escenario normal |
| CP-22 | DNI correspondiente a un paciente inactivo | IllegalArgumentException | Equivalencia |
| CP-23 | DNI inexistente | IllegalArgumentException | Equivalencia |
| CP-24 | DNI nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |

### 3.4 Consulta de pacientes

| ID | Precondición y entradas | Resultado esperado | Técnica |
|---|---|---|---|
| CP-25 | DNI correspondiente a un paciente activo | Devuelve el paciente con sus datos y estado activo | Escenario normal |
| CP-26 | DNI correspondiente a un paciente inactivo | Devuelve el paciente con sus datos y estado inactivo | Regresión |
| CP-27 | DNI inexistente | Devuelve null | Equivalencia |
| CP-28 | DNI nulo, vacío o en blanco | IllegalArgumentException | Equivalencia y límites |

## 4. Técnica Each-use

Se utilizarán pruebas parametrizadas para cubrir cada una de las clases de equivalencia de los parámetros.

| Parámetro | Válido | Null | Vacío | Blanco |
|---|---|---|---|---|
| DNI | CP-01 | CP-04 | CP-04 | CP-04 |
| Nombre | CP-01 | CP-05 | CP-05 | CP-05 |
| Apellidos | CP-01 | CP-06 | CP-06 | CP-06 |
| Fecha de nacimiento | CP-01 | CP-07 | No aplica | No aplica |
| Teléfono | CP-01 | CP-08 | CP-08 | CP-08 |
| Email | CP-01 | CP-09 | CP-09 | CP-09 |

Para la modificación se utilizarán las mismas clases de equivalencia mediante los casos CP-11 y CP-14 a CP-19.

También se comprobarán los tres estados posibles del paciente:

| Estado | Alta | Modificación | Baja | Consulta |
|---|---|---|---|---|
| Inexistente | CP-01 | CP-12 | CP-23 | CP-27 |
| Activo | CP-02 | CP-11 | CP-21 | CP-25 |
| Inactivo | CP-03 | CP-13 | CP-22 | CP-26 |

## 5. Técnica Pairwise

Para comprobar las interacciones entre los seis parámetros del alta y la modificación, se agrupan sus clases de equivalencia en dos categorías:

- V: Valor válido.
- X: Valor inválido.

Para los String se utilizará null como representante de X en esta matriz. Para LocalDate se utilizará null.

Las cadenas vacías y en blanco se comprobarán adicionalmente mediante las pruebas Each-use.

| ID | DNI | Nombre | Apellidos | Fecha | Teléfono | Email | Resultado esperado |
|---|---|---|---|---|---|---|---|
| PW-01 | V | V | V | V | V | V | Operación correcta |
| PW-02 | V | V | X | X | X | X | IllegalArgumentException |
| PW-03 | V | X | V | X | V | X | IllegalArgumentException |
| PW-04 | V | X | X | V | X | V | IllegalArgumentException |
| PW-05 | X | V | V | X | X | V | IllegalArgumentException |
| PW-06 | X | V | X | V | V | X | IllegalArgumentException |
| PW-07 | X | X | V | V | X | X | IllegalArgumentException |
| PW-08 | X | X | X | X | V | V | IllegalArgumentException |

La matriz cubre las cuatro combinaciones posibles de validez para cada pareja de parámetros.

Para el alta, el DNI válido corresponderá a un paciente inexistente. Para la modificación, corresponderá a un paciente activo previamente registrado.

Esta matriz se ejecutará para ambas operaciones.

Las operaciones de baja y consulta reciben un único parámetro, por lo que Pairwise no resulta aplicable a sus parámetros de entrada. Sus escenarios se cubren mediante clases de equivalencia y estados del paciente.

## 6. Pruebas complementarias del modelo y repositorio

| ID | Escenario | Resultado esperado |
|---|---|---|
| CP-29 | Crear una entidad Paciente con datos válidos | Atributos correctos y estado activo |
| CP-30 | Crear una entidad Paciente con algún dato obligatorio inválido | IllegalArgumentException |
| CP-31 | Modificar los atributos mediante sus setters con valores válidos | Atributos actualizados |
| CP-32 | Invocar los setters con valores inválidos | IllegalArgumentException y conservación del valor anterior |
| CP-33 | Comparar pacientes con el mismo DNI | equals devuelve true y hashCode coincide |
| CP-34 | Comparar pacientes con distinto DNI | equals devuelve false |
| CP-35 | Comparar un paciente consigo mismo, con null y con otro tipo de objeto | true, false y false, respectivamente |
| CP-36 | Crear un repositorio vacío | No contiene pacientes |
| CP-37 | Guardar y recuperar un paciente | El paciente puede recuperarse mediante su DNI |
| CP-38 | Consultar la existencia de un DNI registrado y otro inexistente | true y false, respectivamente |
| CP-39 | Consultar un DNI inexistente en el repositorio | Devuelve null |
| CP-40 | Dar de baja directamente una entidad Paciente | Estado activo igual a false |

## 7. Trazabilidad

| Requisito | Operación o componente | Casos de prueba | Test JUnit previsto |
|---|---|---|---|
| RF12 | Alta | CP-01 a CP-10 | GestionPacientesAdministrativoTest |
| RF12 | Modificación | CP-11 a CP-20 | GestionPacientesAdministrativoTest |
| RF12 | Baja | CP-21 a CP-24 | GestionPacientesAdministrativoTest |
| RF12 | Consulta | CP-25 a CP-28 | GestionPacientesAdministrativoTest |
| RF12 | Combinación de parámetros | PW-01 a PW-08 | GestionPacientesAdministrativoTest |
| RF12 | Modelo Paciente | CP-29 a CP-35 y CP-40 | PacienteTest |
| RF12 | Almacenamiento | CP-36 a CP-39 | RepositorioPacientesTest |

La trazabilidad con los métodos concretos de JUnit se completará después de implementar las pruebas.

## 8. Criterios de aceptación

- Todas las pruebas funcionales diseñadas deben superarse.
- Cero fallos y errores.
- Ninguna prueba omitida sin justificación.
- Cobertura mínima de líneas del 75 %.
- Cobertura mínima de ramas del 65 %.
- Objetivo de cobertura de líneas superior al 80 %.
- Duplicación inferior al 3 %, según los criterios de calidad del proyecto.
- Las pruebas deben ejecutarse sobre el servicio real.
- No se introducirán datos de prueba precargados en producción.
- No se modificarán las reglas de negocio para conseguir que las pruebas pasen.

## 9. Alcance y limitaciones

El diseño de pruebas se centra en el servicio de gestión de pacientes del servidor.

El almacenamiento actual se realiza en memoria, por lo que estas pruebas no verifican persistencia permanente en una base de datos.

La autorización del personal administrativo, la integración con CU00, las comunicaciones cliente-servidor y los requisitos de calidad transversales deberán verificarse cuando se incorporen los componentes correspondientes.

No se considerarán validadas funcionalidades que todavía no hayan sido implementadas o probadas.

## 10. Estado

- Diseño de pruebas: pendiente de revisión humana.
- Implementación JUnit: pendiente.
- Ejecución de pruebas: pendiente.
- Resultados Surefire: pendientes.
- Cobertura JaCoCo: pendiente.
- Evidencias: pendientes.