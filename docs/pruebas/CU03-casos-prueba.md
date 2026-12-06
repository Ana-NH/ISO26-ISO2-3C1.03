# Diseño de pruebas del servidor — CU03 (Consultar historial de pruebas realizadas)

## 1. Objetivo, requisitos y alcance
- **Caso de uso:** CU03 — Consultar historial de pruebas diagnósticas realizadas (RF03).
- **Actor principal:** Paciente (`Rol.PACIENTE`).
- **Módulos implicados:** `contratos` y `servidor`.
- **Issue asociada:** #122.
- **Decisiones aplicadas:** D-009 (fecha `LocalDateTime` y comprobación conjunta de `dniPaciente` e `idPrueba`), D-0011, D-0012 y D-0013 (autorización en servidor mediante `IdentidadPaciente` y adaptación a DTOs).
- **Clases bajo prueba:**
  - `es.uclm.esi.iso2.servicio.GestionHistorialPruebasPacienteService`
  - `es.uclm.esi.iso2.controlador.HistorialPruebasPacienteAdaptador`

## 2. Técnicas de diseño aplicadas
- **Partición en clases de equivalencia y valores límite:** `dniPaciente` e `idPrueba` válidos, con espacios laterales, vacíos, en blanco y nulos; `modalidad` válida y nula; historiales con 0, 1 y múltiples pruebas.
- **Each-Use y Pairwise:** combinaciones de propietario (`mismo paciente` / `otro paciente`), existencia de la prueba (`existe` / `no existe`), modalidad (`coincidente` / `sin coincidencias`) y estado de identidad en el adaptador (`sin sesión`, `rol distinto a PACIENTE`, `DNI inválido`, `PACIENTE válido`).
- **Conjetura de errores y seguridad (D-009 / D-0013):**
  - Dependencias nulas en constructores.
  - Intento de consulta de detalle de una prueba perteneciente a otro paciente.
  - Inmutabilidad de las listas devueltas.

## 3. Casos de prueba

### 3.1. Servicio real (`GestionHistorialPruebasPacienteService`)
| ID | Precondición | Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-SV-01** | Dependencia nula | `new GestionHistorialPruebasPacienteService(null)` | Lanza `NullPointerException` | Conjetura de errores |
| **CP-SV-02** | Repositorio con pruebas de 2 pacientes | `consultarHistorialPruebas("12345678A")` y con espacios `"  12345678A  "` | Devuelve solo las pruebas del paciente indicado en lista inmutable | Partición válida / D-009 |
| **CP-SV-03** | Paciente sin pruebas | `consultarHistorialPruebas("99999999Z")` | Devuelve lista vacía | Valor límite (0) |
| **CP-SV-04** | Servicio inicializado | `consultarHistorialPruebas(null)`, `""`, `"   "` | Lanza `IllegalArgumentException` | Partición inválida / Each-Use |
| **CP-SV-05** | Paciente con pruebas de varias modalidades | `consultarHistorialPorModalidad("12345678A", TAC)` y modalidad sin resultados (`ECOGRAFIA`) | Devuelve solo las pruebas coincidentes o lista vacía | Pairwise / Límite (0) |
| **CP-SV-06** | Servicio inicializado | `consultarHistorialPorModalidad` con `dniPaciente` nulo/blanco o `modalidad` nula | Lanza `IllegalArgumentException` | Partición inválida / Each-Use |
| **CP-SV-07** | Prueba `PRU-01` de `12345678A` y `PRU-02` de `87654321B` | `consultarDetallePrueba("12345678A", "PRU-01")` (y con espacios) | Devuelve la `PruebaRealizada` correspondiente | Partición válida / D-009 |
| **CP-SV-08** | Prueba `PRU-02` pertenece a `87654321B` | `consultarDetallePrueba("12345678A", "PRU-02")` y `consultarDetallePrueba("12345678A", "NO_EXISTE")` | Devuelve `null` en ambos casos (aislamiento entre pacientes) | Seguridad D-009 / Pairwise |
| **CP-SV-09** | Servicio inicializado | `consultarDetallePrueba` con `dniPaciente` o `idPrueba` nulos/en blanco | Lanza `IllegalArgumentException` | Partición inválida / Each-Use |

### 3.2. Adaptador del servidor (`HistorialPruebasPacienteAdaptador`)
| ID | Precondición | Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-AD-01** | Dependencias nulas | Constructor con `servicio` o `identidadPaciente` a `null` | Lanza `NullPointerException` | Conjetura de errores |
| **CP-AD-02** | Sin sesión activa (`Optional.empty()`) | Invocar cualquiera de las 3 operaciones | Lanza `SecurityException` | Seguridad D-0013 |
| **CP-AD-03** | Sesión con rol no autorizado (`MEDICO`) o DNI en blanco/nulo | Invocar `consultarHistorialPruebas()` | Lanza `SecurityException` | Seguridad D-0013 / Pairwise |
| **CP-AD-04** | Sesión `PACIENTE` válida (`12345678A`) | `consultarHistorialPruebas()` | Devuelve lista de `PruebaRealizadaDto` mapeados correctamente | Partición válida |
| **CP-AD-05** | Sesión `PACIENTE` válida | `consultarHistorialPorModalidad(TAC)` y `consultarHistorialPorModalidad(null)` | Devuelve lista filtrada de DTOs; con `null` lanza `IllegalArgumentException` | Partición válida / inválida |
| **CP-AD-06** | Sesión `PACIENTE` válida | `consultarDetallePrueba("PRU-01")` (propia) y `consultarDetallePrueba("PRU-02")` (ajena) | Devuelve `Optional` con DTO si es propia y `Optional.empty()` si es ajena o no existe | Seguridad D-009 / Pairwise |

## 4. Trazabilidad y resultados reales
- **Fecha de ejecución:** 06/12/2026
- **Comando:** `mvn clean verify` → **BUILD SUCCESS** (0 fallos, 0 errores, 0 omitidos).
- **Cobertura JaCoCo (clases propias CU03):**
  - `GestionHistorialPruebasPacienteService`: **19/19 líneas (100 %)**, **0 ramas perdidas (100 %)**.
  - `HistorialPruebasPacienteAdaptador`: **33/33 líneas (100 %)**, **0 ramas perdidas (100 %)**.
  - **Total CU03 servidor:** **52/52 líneas (100 %)**, **100 % de ramas**.

| Caso(s) de prueba | Clase de test JUnit 6 | Resultado |
|---|---|---|
| CP-SV-01 .. CP-SV-09 | `GestionHistorialPruebasPacienteServiceTest` | Superado (0 fallos, 0 errores) |
| CP-AD-01 .. CP-AD-06 | `HistorialPruebasPacienteAdaptadorTest` | Superado (0 fallos, 0 errores) |