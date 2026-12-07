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
  - Longitud elevada de prueba (500 caracteres) -> aceptación esperada. Los 500 caracteres son un valor del escenario y los requisitos no los establecen como límite máximo.
- **Combinación *Each-Use* y *Pairwise*:**
  - *Each-Use* en escenarios negativos: se altera un único parámetro inválido cada vez manteniendo el resto válidos para aislar cada regla de validación.
  - *Pairwise* en escenarios válidos de alta sobre `dniPaciente`, `codigoTipoPrueba` y `prioridad`. La matriz de abajo cubre los 16 pares posibles de niveles entre esos factores. Para cada prioridad aparecen los dos DNI y los dos códigos, y las cuatro parejas DNI–código aparecen al menos una vez. El identificador de médico conserva los valores de prueba y queda fuera de los factores combinatorios.
- **Conjetura de errores y calidad (PC-01):**
  - Coincidencia exacta sensible a mayúsculas/espacios en DNI, código de prueba y búsqueda de médico.
  - Solicitudes duplicadas consecutivas (deben generar identificadores `SOL-...` distintos).
  - Tolerancia a fallos ante indisponibilidad del repositorio. Se comprueba la excepción, la conservación de las solicitudes iniciales y la recuperación de las operaciones al restablecer la dependencia.
  - Colisión simulada del identificador generado. El repositorio informa de que el primer candidato está ocupado y el servicio guarda una sola solicitud con un identificador distinto.

| Caso | DNI del paciente | Identificador de médico | Código | Prioridad |
|---|---|---|---|---|
| CP-02 | `12345678A` | `MED-001` | `RX-TORAX` | `URGENTE` |
| CP-03 | `87654321B` | `MED-002` | `TAC-CRANEAL` | `PREFERENTE` |
| CP-04 | `12345678A` | `MED-001` | `TAC-CRANEAL` | `ORDINARIO` |
| CP-19a | `87654321B` | `MED-002` | `TAC-CRANEAL` | `URGENTE` |
| CP-19b | `12345678A` | `MED-001` | `RX-TORAX` | `PREFERENTE` |
| CP-19c | `87654321B` | `MED-002` | `RX-TORAX` | `ORDINARIO` |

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
| CP-18 | `solicitarPruebaDiagnostica` / `consultarSolicitudesPorMedico` | Repositorio con `setSimularFallo(true)` y posterior restablecimiento. | Ambas operaciones lanzan `IllegalStateException` con su causa. Al recuperar el repositorio, la consulta devuelve las solicitudes iniciales y un alta explícita agrega exactamente una. | Tolerancia a fallos (PC-01) |
| CP-19a–c | `solicitarPruebaDiagnostica` | Tres combinaciones adicionales de la matriz de alta. | Cada fila añade una solicitud al repositorio con el identificador devuelto. La respuesta conserva los datos y tiene fecha y estado inicial. | Pairwise |
| CP-20 | `solicitarPruebaDiagnostica` | El repositorio simula un primer candidato ocupado. | El servicio comprueba un segundo candidato distinto y lo usa para registrar una sola solicitud. | Conjetura de errores |

## 4. Trazabilidad (RF06 — CP — JUnit)

| Caso de prueba | Requisito | Método de test JUnit (`ServicioSolicitudesMedicoTest`) |
|---|---|---|
| CP-01 | RF06 / D-0012 | `constructorConRepositorioNuloLanzaExcepcion` |
| CP-02, CP-03, CP-04 | RF06 | `solicitarPruebaConPrioridadesYDatosValidosRegistraSolicitud` |
| CP-05, CP-06 | RF06 | `solicitarPruebaConLongitudesLimiteAceptaSolicitud` |
| CP-07, CP-08, CP-09 | RF06 | `solicitarPruebaConParametrosObligatoriosInvalidosLanzaExcepcion` |
| CP-10 | RF06 | `solicitarPruebaConPrioridadNulaLanzaExcepcion` |
| CP-11, CP-12, CP-13 | RF06 | `solicitarPruebaConPacienteOPruebaNoRegistradosOFormatoInexactoLanzaExcepcion` |
| CP-14 | RF06 | `solicitarPruebaDuplicadaGeneraIdentificadoresDistintos` |
| CP-15 | RF06 | `consultarSolicitudesPorMedicoExistenteYSinResultados` |
| CP-16 | RF06 | `consultarSolicitudesPorMedicoSinCoincidenciaDevuelveListaVacia` |
| CP-17 | RF06 | `consultarSolicitudesConIdMedicoInvalidoLanzaExcepcion` |
| CP-18 | RF06 / PC-01 | `operacionesAnteFalloDeRepositorioLanzanExcepcionControlada` |
| CP-19a–c | RF06 | `solicitarPruebaConPrioridadesYDatosValidosRegistraSolicitud` |
| CP-20 | RF06 | `generaOtroIdentificadorCuandoElRepositorioIndicaUnaColision` |

### 4.1. Pruebas del adaptador de servidor

`SolicitudPruebaDiagnosticaAdaptadorTest` comprueba la frontera entre el
contrato compartido `SolicitudPruebaDiagnostica` y el servicio real
`ServicioSolicitudesMedico`. La suite compone el adaptador con
`RepositorioSolicitudesMock` e inyecta un doble de `IdentidadMedico`.
RF06 aporta la trazabilidad funcional del alta y D-0013 aporta la
trazabilidad arquitectónica de la adaptación del contrato compartido en el
servidor.

Cada ejecución parte de un repositorio simulado nuevo con dos solicitudes
para `MED-001`, una para `MED-002` y ninguna para `MED-PRUEBA`.
El **DTO base** contiene el DNI de paciente `12345678A`, el código
`RX-TORAX`, la indicación «Dolor torácico», la justificación «Evaluar el
origen del dolor» y prioridad `ORDINARIO`. Salvo cuando la fila indica otro
comportamiento, el doble de identidad devuelve `Optional.of("MED-PRUEBA")`.

En las altas válidas, la prueba comprueba que se guarda una única solicitud
para `MED-PRUEBA`, con todos los datos del DTO y la prioridad de dominio
esperada. El identificador y el estado de la respuesta deben coincidir con
los almacenados. En los rechazos de identidad, la comprobación común exige
que `MED-PRUEBA` siga sin solicitudes y que `MED-001` y `MED-002`
conserven sus recuentos iniciales.

| ID | Entradas y precondiciones | Resultado esperado | Técnica | Método JUnit | Trazabilidad |
|---|---|---|---|---|---|
| ADP-01 | DTO base con `URGENTE`. Repositorio disponible. | Alta válida con prioridad de dominio `URGENTE` y respuesta coincidente con lo guardado. | Clases de equivalencia, Each-Use | `registraLosDatosYDevuelveElResultadoPersistido` | RF06 / D-0013 |
| ADP-02 | DTO base con `PREFERENTE`. Repositorio disponible. | Alta válida con prioridad de dominio `PREFERENTE` y respuesta coincidente con lo guardado. | Clases de equivalencia, Each-Use | `registraLosDatosYDevuelveElResultadoPersistido` | RF06 / D-0013 |
| ADP-03 | DTO base con `ORDINARIO`. Repositorio disponible. | Alta válida con prioridad de dominio `ORDINARIO` y respuesta coincidente con lo guardado. | Clases de equivalencia, Each-Use | `registraLosDatosYDevuelveElResultadoPersistido` | RF06 / D-0013 |
| ADP-04 | DTO `null`. Identidad de prueba disponible. | `IllegalArgumentException`. La consulta de `MED-PRUEBA` sigue vacía. | Clase no válida | `rechazaDatosNulos` | RF06 / D-0013 |
| ADP-05 | DTO base con prioridad `null`. Identidad de prueba disponible. | `IllegalArgumentException`. La consulta de `MED-PRUEBA` sigue vacía. | Clase no válida, Each-Use | `conservaElRechazoDelServicioParaPrioridadNula` | RF06 / D-0013 |
| ADP-06 | DTO base con DNI `00000000T`, ausente del repositorio simulado. | `IllegalArgumentException`. La consulta de `MED-PRUEBA` sigue vacía. | Clase no válida, Each-Use | `conservaLosRechazosDePacienteOTipoInexistentes` | RF06 / D-0013 |
| ADP-07 | DTO base con código `PRUEBA-NO-EXISTE`, ausente del repositorio simulado. | `IllegalArgumentException`. La consulta de `MED-PRUEBA` sigue vacía. | Clase no válida, Each-Use | `conservaLosRechazosDePacienteOTipoInexistentes` | RF06 / D-0013 |
| ADP-08 | DTO base. El doble de identidad devuelve `Optional.empty()`. | `IllegalStateException` con «No hay una identidad médica válida.». Se conservan los recuentos iniciales. | Clase de equivalencia sin identidad | `rechazaLaAusenciaDeIdentidadSinPersistir` | RF06 / D-0013 |
| ADP-09 | DTO base. El doble devuelve un identificador de longitud cero, `""`. | `IllegalStateException` con «No hay una identidad médica válida.». Se conservan los recuentos iniciales y la consulta por el identificador vacío queda vacía. | Valor límite de longitud | `rechazaUnIdentificadorEnBlancoSinPersistir` | RF06 / D-0013 |
| ADP-10 | DTO base. El doble devuelve un identificador de tres espacios. | `IllegalStateException` con «No hay una identidad médica válida.». Se conservan los recuentos iniciales y la consulta por el identificador en blanco queda vacía. | Clase no válida, solo blancos | `rechazaUnIdentificadorEnBlancoSinPersistir` | RF06 / D-0013 |
| ADP-11 | DTO base. El doble de identidad simula una denegación lanzando `IllegalStateException`. | Se propaga `IllegalStateException` con «El médico no está autorizado para registrar solicitudes.». Se conservan los recuentos iniciales. | Clase de equivalencia de acceso denegado | `propagaElRechazoDeAutorizacionSinPersistir` | RF06 / D-0013 |
| ADP-12 | DTO base. Repositorio con `setSimularFallo(true)`. | `IllegalStateException` con «No fue posible registrar la solicitud de prueba.». Al restablecer el repositorio, la consulta de `MED-PRUEBA` sigue vacía. | Inyección de fallo | `conservaElFalloDelRepositorio` | RF06 / D-0013 |

## 5. Límites de integración

En Elaboración, el servicio recibe la interfaz `RepositorioSolicitudes` y
las pruebas la componen con `RepositorioSolicitudesMock`. La disponibilidad
de un repositorio de producción y la comprobación con las fuentes reales de
pacientes y tipos de prueba quedan pendientes de integración. La prueba de
fallos cubre el comportamiento del servicio frente a su dependencia simulada.
D-0011 sitúa CU06 en la iteración 4, después de CU12 y CU17 y antes de CU20.
Se mantiene ese orden y esta revisión se limita a las pruebas del servidor.

Los identificadores médicos de este documento, incluidos `MED-001`,
`MED-002` y `MED-PRUEBA`, son datos simulados. Tras el inicio de sesión de
CU00, `SesionUsuario` conserva únicamente el rol. Sigue pendiente una
correspondencia verificable entre el DNI del SSO y el identificador médico.
`IdentidadMedico` es la abstracción del servidor de la que depende el
adaptador. Las pruebas simulan sus respuestas de identidad y acceso mediante
lambdas. La autenticación y la autorización efectivas permanecen pendientes
de la infraestructura común.

## 6. Resultados de ejecución

Ejecución del 3 de diciembre de 2026 con Temurin 21.0.4 y compilación
`release 21`. Maven terminó con `BUILD SUCCESS`. Las cifras corresponden
a una ejecución seleccionada de las dos suites del servidor de CU06. La
ejecución completa del módulo servidor queda fuera de este informe.

| Suite | Ejecutadas | Superadas | Fallidas | Errores | Omitidas |
|---|---:|---:|---:|---:|---:|
| `ServicioSolicitudesMedicoTest` | 40 | 40 | 0 | 0 | 0 |
| `SolicitudPruebaDiagnosticaAdaptadorTest` | 12 | 12 | 0 | 0 | 0 |
| **Total** | **52** | **52** | **0** | **0** | **0** |

JaCoCo registró 37 de 41 líneas y 16 de 18 ramas cubiertas en
`ServicioSolicitudesMedico` durante esta ejecución seleccionada.
