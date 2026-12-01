# Diseño de pruebas — CU06: Solicitar pruebas diagnósticas justificadas indicando prioridad

## 1. Objetivo, requisitos y clases bajo prueba
- **Caso de uso y requisito:** CU06 — Solicitar pruebas diagnósticas justificadas indicando prioridad (RF06).
- **Módulo:** `servidor` (`es.uclm.esi.iso2`).
- **Contrato probado:** `es.uclm.esi.iso2.servicio.GestionSolicitudesMedico`.
- **Clase real bajo prueba:** `es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico`.
- **Dependencia aislada mediante doble de prueba:** `es.uclm.esi.iso2.persistencia.RepositorioSolicitudes` simulada por `RepositorioSolicitudesMock` (en `src/mock/java/es/uclm/esi/iso2/persistencia/`), sin lógica de negocio del CU (D-0012, D-006).
- **Alcance:** Validación de entradas obligatorias, existencia de paciente y tipo de prueba, generación de identificador único (`SOL-...`), fecha y estado inicial (`PENDIENTE_CITACION`), duplicados, consulta por médico y tolerancia a fallos del repositorio (PC-01).

## 2. Técnicas y datos de prueba
- **Clases de equivalencia (válidas e inválidas):**
  - `dniPaciente`: registrado (`"12345678A"`, `"87654321B"`), inexistente (`"00000000T"`), con espacios (`" 12345678A "`), nulo (`null`), vacío (`""`), blancos (`"   "`).
  - `idMedico`: no vacío con solicitudes (`"MED-001"`, `"MED-002"`), sin solicitudes (`"MED-003"`), distinta capitalización/espacios (`"med-001"`, `" MED-001 "`), nulo, vacío, blancos.
  - `codigoTipoPrueba`: registrado en catálogo (`"RX-TORAX"`, `"TAC-CRANEAL"`), inexistente (`"PRUEBA-NO-EXISTE"`), minúsculas (`"rx-torax"`), nulo, vacío, blancos.
  - `indicacionClinica` y `justificacion`: texto válido no vacío, nulo, vacío, blancos.
  - `prioridad`: valores válidos del enumerado (`URGENTE`, `PREFERENTE`, `ORDINARIO`) y valor nulo (`null`).
  - Estado del repositorio: operativo (`simularFallo = false`) vs. caída/indisponibilidad (`simularFallo = true`).
- **Análisis de valores límite:**
  - Longitud 0 (`""`) y solo espacios (`"   "`) -> rechazo (`IllegalArgumentException`).
  - Longitud mínima válida (1 carácter no blanco: `"M"`, `"A"`, `"B"`) -> aceptación.
  - Longitudes elevadas (500 caracteres) -> aceptación al no existir límite máximo restrictivo en contrato.
- **Combinación *Each-Use* y *Pairwise*:**
  - *Each-Use* en escenarios negativos: se altera un único parámetro inválido cada vez manteniendo el resto válidos para aislar cada regla de validación.
  - *Pairwise* en escenarios válidos de alta: se cubren parejas representativas entre `(dniPaciente, codigoTipoPrueba, prioridad)` —p. ej., `(12345678A, RX-TORAX, URGENTE)`, `(87654321B, TAC-CRANEAL, PREFERENTE)` y `(12345678A, TAC-CRANEAL, ORDINARIO)`— evitando explosión combinatoria innecesaria.
- **Conjetura de errores y calidad (PC-01):**
  - Coincidencia exacta sensible a mayúsculas/espacios en DNI, código de prueba y búsqueda de médico.
  - Solicitudes duplicadas consecutivas (deben generar identificadores `SOL-...` distintos).
  - Tolerancia a fallos ante indisponibilidad del repositorio (`IllegalStateException` controlada sin pérdida de integridad).

## 3. Casos de prueba

| ID | Método | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|---|
| CP-01 | Constructor | Instanciar `ServicioSolicitudesMedico` pasando `null` como repositorio. | Lanza `IllegalArgumentException` (inyección obligatoria no nula). | Clases no válidas |
| CP-02 | `solicitarPruebaDiagnostica` | `dniPaciente="12345678A"`, `idMedico="MED-001"`, `codigoTipoPrueba="RX-TORAX"`, indicación y justificación válidas, `prioridad=URGENTE`. | Devuelve `SolicitudPrueba` con `prioridad=URGENTE`, `estado="PENDIENTE_CITACION"`, `fechaSolicitud != null` e `idSolicitud` con prefijo `"SOL-"`. | Clases válidas; Pairwise |
| CP-03 | `solicitarPruebaDiagnostica` | `dniPaciente="87654321B"`, `idMedico="MED-002"`, `codigoTipoPrueba="TAC-CRANEAL"`, indicación y justificación válidas, `prioridad=PREFERENTE`. | Devuelve `SolicitudPrueba` registrada con `prioridad=PREFERENTE`, `estado="PENDIENTE_CITACION"` e ID único. | Clases válidas; Pairwise |
| CP-04 | `solicitarPruebaDiagnostica` | `dniPaciente="12345678A"`, `idMedico="MED-001"`, `codigoTipoPrueba="TAC-CRANEAL"`, indicación y justificación válidas, `prioridad=ORDINARIO`. | Devuelve `SolicitudPrueba` registrada con `prioridad=ORDINARIO`, `estado="PENDIENTE_CITACION"` e ID único. | Clases válidas; Pairwise |
| CP-05 | `solicitarPruebaDiagnostica` | `idMedico="M"`, `indicacionClinica="A"`, `justificacion="B"` (1 carácter); resto válido. | Se acepta y registra la solicitud correctamente. | Valores límite |
| CP-06 | `solicitarPruebaDiagnostica` | `idMedico`, `indicacionClinica` y `justificacion` de 500 caracteres; resto válido. | Se acepta y registra la solicitud correctamente. | Valores límite |
| CP-07 | `solicitarPruebaDiagnostica` | Cada parámetro de texto (`dniPaciente`, `idMedico`, `codigoTipoPrueba`, `indicacionClinica`, `justificacion`) en `null` por separado; resto válido. | Lanza `IllegalArgumentException` en cada caso. | Clases no válidas; Each-Use |
| CP-08 | `solicitarPruebaDiagnostica` | Cada parámetro de texto en `""` (vacío) por separado; resto válido. | Lanza `IllegalArgumentException` en cada caso. | Valores límite; Each-Use |
| CP-09 | `solicitarPruebaDiagnostica` | Cada parámetro de texto en `"   "` (espacios) por separado; resto válido. | Lanza `IllegalArgumentException` en cada caso. | Conjetura de errores; Each-Use |
| CP-10 | `solicitarPruebaDiagnostica` | `prioridad=null`; resto de parámetros válidos. | Lanza `IllegalArgumentException`. | Clases no válidas; Each-Use |
| CP-11 | `solicitarPruebaDiagnostica` | `dniPaciente="00000000T"` (inexistente en repositorio); resto válido. | Lanza `IllegalArgumentException`. | Clases no válidas; Conjetura de errores |
| CP-12 | `solicitarPruebaDiagnostica` | `codigoTipoPrueba="PRUEBA-NO-EXISTE"` (inexistente en catálogo); resto válido. | Lanza `IllegalArgumentException`. | Clases no válidas; Conjetura de errores |
| CP-13 | `solicitarPruebaDiagnostica` | `dniPaciente=" 12345678A "` (con espacios) o `codigoTipoPrueba="rx-torax"` (minúsculas); resto válido. | Lanza `IllegalArgumentException` en ambos casos (coincidencia exacta). | Conjetura de errores |
| CP-14 | `solicitarPruebaDiagnostica` | Ejecutar dos veces consecutivas la misma solicitud válida con idénticos parámetros. | Se registran 2 solicitudes independientes con distinto `idSolicitud`. | Conjetura de errores (duplicados) |
| CP-15 | `consultarSolicitudesPorMedico` | `idMedico="MED-001"` y `idMedico="MED-002"` sobre repositorio inicializado. | Devuelve 2 solicitudes para `MED-001` y 1 para `MED-002`. | Clases válidas |
| CP-16 | `consultarSolicitudesPorMedico` | `idMedico="MED-003"` (sin solicitudes), `"med-001"` y `" MED-001 "`. | Devuelve lista vacía (`isEmpty() == true`) en los tres casos. | Clases válidas; Conjetura de errores |
| CP-17 | `consultarSolicitudesPorMedico` | `idMedico=null`, `idMedico=""` e `idMedico="   "`. | Lanza `IllegalArgumentException` en los tres casos. | Clases no válidas; Valores límite |
| CP-18 | `solicitarPruebaDiagnostica` / `consultarSolicitudesPorMedico` | Repositorio con `setSimularFallo(true)` al intentar registrar o consultar. | Lanza `IllegalStateException` controlada sin corromper el estado del servicio. | Tolerancia a fallos (PC-01) |

## 4. Trazabilidad (RF06 — CP — JUnit)

| Caso de prueba | Requisito | Método de test JUnit (`ServicioSolicitudesMedicoTest`) |
|---|---|---|
| CP-01 | RF06 / D-0012 | `constructorConRepositorioNuloLanzaExcepcion` |
| CP-02, CP-03, CP-04 | RF06 | `solicitarPruebaConPrioridadesYDatosValidosRegistraSolicitud` |
| CP-05, CP-06 | RF06 | `solicitarPruebaConLongitudesLimiteAceptaSolicitud` |
| CP-07, CP-08, CP-09, CP-10 | RF06 | `solicitarPruebaConParametrosObligatoriosInvalidosLanzaExcepcion` |
| CP-11, CP-12, CP-13 | RF06 | `solicitarPruebaConPacienteOPruebaNoRegistradosOFormatoInexactoLanzaExcepcion` |
| CP-14 | RF06 | `solicitarPruebaDuplicadaGeneraIdentificadoresDistintos` |
| CP-15, CP-16 | RF06 | `consultarSolicitudesPorMedicoExistenteYSinResultados` |
| CP-17 | RF06 | `consultarSolicitudesConIdMedicoInvalidoLanzaExcepcion` |
| CP-18 | RF06 / PC-01 | `operacionesAnteFalloDeRepositorioLanzanExcepcionControlada` |