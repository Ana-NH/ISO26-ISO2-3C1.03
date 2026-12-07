# Diseño de pruebas — CU20

## Objetivo, requisitos y clases bajo prueba
- **Caso de uso y requisito:** CU20 — Integrar el sistema con otros sistemas hospitalarios (RF20). Actor: Administrador.
- **Módulo y clases bajo prueba:** Módulo `servidor`. Clase principal bajo prueba: `es.uclm.esi.iso2.servicio.ServicioIntegracionHospitalaria`. Modelos involucrados: `Rol`, `ConfiguracionIntegracion`, `ResultadoIntegracion`, `TipoSistemaHospitalario`, `EstandarInteroperabilidad`, `EstadoIntegracion`.
- **Contrato de dependencia externa:** `es.uclm.esi.iso2.integracion.IntegracionHospitalaria` (aislado en pruebas mediante doble que simula su contrato sin lógica de negocio).
- **Alcance:** Registro de configuraciones, verificación de conectividad y activación, sincronización de datos, deshabilitación, consulta de integraciones, validación de parámetros y autorización exclusiva para `Rol.ADMINISTRADOR`.

## Técnicas y datos de prueba
- **Clases de equivalencia válidas e inválidas:**
  - `rolActor` (`es.uclm.esi.iso2.modelo.Rol`): válido (`Rol.ADMINISTRADOR`), inválidos (`null`, `Rol.PACIENTE`, `Rol.MEDICO`, `Rol.ADMINISTRATIVO`).
  - `idIntegracion` y `endpointUrl`: válidos (cadenas no vacías, ej. `"INT-HCE-01"`, `"https://hce.sescam.local/fhir"`), inválidos (`null`, `""`, `"   "`).
  - `referenciaDatos` en sincronización: válida (`"PAC-1001-HL7"`, `"ESTUDIO-DICOM-77"`), inválidas (`null`, `""`, `"   "`).
  - Identificadores duplicados en registro e identificadores inexistentes en activación, sincronización y deshabilitación.
- **Pruebas de estados y transiciones:**
  - `PENDIENTE` → `ACTIVA` (verificación exitosa) o `ERROR_CONEXION` (verificación fallida).
  - Sincronización permitida solo desde `ACTIVA`; rechazada sin invocar el conector externo cuando el estado es `PENDIENTE`, `ERROR_CONEXION` o `DESHABILITADA`.
  - Transición `ACTIVA` → `ERROR_CONEXION` si falla la sincronización; transición a `DESHABILITADA` mediante `deshabilitarIntegracion`.
- **Cobertura combinatoria Pairwise (Sistema × Estándar × Respuesta externa):**
  - Pares cubiertos entre `TipoSistemaHospitalario` (`SSO`, `HCE`, `ADMISION`, `RIS_PACS`), `EstandarInteroperabilidad` (`OIDC_SAML`, `FHIR`, `HL7`, `DICOM`) y resultado del conector (`exito=true`, `exito=false`):
    1. `SSO` + `OIDC_SAML` + `exito=true`
    2. `HCE` + `FHIR` + `exito=true`
    3. `ADMISION` + `HL7` + `exito=false`
    4. `RIS_PACS` + `DICOM` + `exito=true`
    5. `RIS_PACS` + `FHIR` + `exito=false`
- **Restricciones y técnicas no aplicables:** No aplican rangos numéricos continuos ni fronteras aritméticas (valores límite numéricos), ya que los parámetros de entrada son enumerados cerrados e identificadores/URLs de texto; los límites se aplican sobre longitud/vacío de cadenas (`null`, `""`, espacios en blanco) y precondiciones de estado. No se usan datos clínicos ni credenciales reales.

## Casos de prueba

| ID | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|
| CP-01 | `rolActor=Rol.ADMINISTRADOR`, `ConfiguracionIntegracion("INT-SSO-01", SSO, OIDC_SAML, "https://sso.hospital.local")` | Registra la integración en estado `PENDIENTE` y devuelve copia defensiva | Clase equivalencia válida / Pairwise #1 |
| CP-02 | `rolActor=Rol.ADMINISTRADOR`, `ConfiguracionIntegracion("INT-HCE-01", HCE, FHIR, "https://hce.hospital.local/fhir")` | Registra la integración en estado `PENDIENTE` | Clase equivalencia válida / Pairwise #2 |
| CP-03 | `rolActor=Rol.ADMINISTRADOR`, configuración con `idIntegracion="INT-HCE-01"` ya registrada previamente | Lanza `IllegalArgumentException` por identificador duplicado | Conjetura de errores (duplicado) |
| CP-04 | `rolActor` en `{null, Rol.PACIENTE, Rol.MEDICO, Rol.ADMINISTRATIVO}` al registrar/consultar/activar/sincronizar/deshabilitar | Lanza `SecurityException` y no altera el estado ni invoca al conector | Clase equivalencia no válida (autorización) |
| CP-05 | `ConfiguracionIntegracion` con `idIntegracion`, `tipoSistema`, `estandar` o `endpointUrl` nulos o en blanco (`""`, `"   "`), o `config == null` | Lanza `IllegalArgumentException` o `NullPointerException` según contrato | Valores límite de cadena / nulos |
| CP-06 | Precondición: `"INT-RIS-01"` (`RIS_PACS`, `DICOM`) en `PENDIENTE`. Conector devuelve `exito=true`. Llamar `activarYVerificar(Rol.ADMINISTRADOR, "INT-RIS-01")` | Devuelve `ResultadoIntegracion(true, ACTIVA, ...)` y actualiza estado a `ACTIVA` | Transición de estado / Pairwise #4 |
| CP-07 | Precondición: `"INT-ADM-01"` (`ADMISION`, `HL7`) en `PENDIENTE`. Conector devuelve `exito=false`. Llamar `activarYVerificar(Rol.ADMINISTRADOR, "INT-ADM-01")` | Devuelve `ResultadoIntegracion(false, ERROR_CONEXION, ...)` y actualiza estado a `ERROR_CONEXION` | Transición de estado / Pairwise #3 |
| CP-08 | `activarYVerificar`, `sincronizar` o `deshabilitarIntegracion` con `idIntegracion` nulo, blanco o inexistente (`"INT-999"`) | Lanza `IllegalArgumentException` | Conjetura de errores (inexistente/nulo) |
| CP-09 | Precondición: `"INT-HCE-01"` en estado `ACTIVA`. Conector devuelve `exito=true`. Llamar `sincronizar(Rol.ADMINISTRADOR, "INT-HCE-01", "REF-FHIR-001")` | Devuelve `ResultadoIntegracion(true, ACTIVA, ...)` y mantiene estado `ACTIVA` | Clase equivalencia válida |
| CP-10 | Precondición: `"INT-RIS-02"` (`RIS_PACS`, `FHIR`) en `ACTIVA`. Conector falla (`exito=false`). Llamar `sincronizar(Rol.ADMINISTRADOR, "INT-RIS-02", "REF-ESTUDIO-02")` | Devuelve `ResultadoIntegracion(false, ERROR_CONEXION, ...)` y pasa estado a `ERROR_CONEXION` | Transición de estado / Pairwise #5 |
| CP-11 | Precondición: integración en `PENDIENTE`, `ERROR_CONEXION` o `DESHABILITADA`. Llamar `sincronizar(Rol.ADMINISTRADOR, id, "REF-01")` | Devuelve `ResultadoIntegracion(false, <estadoActual>, "La integración no está activa")` sin invocar al conector externo | Precondición de estado no válida |
| CP-12 | Precondición: `"INT-HCE-01"` en `ACTIVA`. Llamar `sincronizar(Rol.ADMINISTRADOR, "INT-HCE-01", ref)` con `ref` en `{null, "", "   "}` | Lanza `IllegalArgumentException` | Valores límite de cadena / nulos |
| CP-13 | Precondición: `"INT-HCE-01"` en `ACTIVA`. Llamar `deshabilitarIntegracion(Rol.ADMINISTRADOR, "INT-HCE-01")` | Cambia estado a `DESHABILITADA` y devuelve `EstadoIntegracion.DESHABILITADA` | Transición de estado válida |
| CP-14 | Precondición: 2 integraciones registradas. Llamar `consultarIntegraciones(Rol.ADMINISTRADOR)` y mutar elemento devuelto | Devuelve lista inmutable con 2 copias; mutar una copia no altera el estado interno del servicio | Encapsulamiento / clase válida |
| CP-15 | Conector externo devuelve `null` en `verificarConexion` o `sincronizarDatos`, o se instancia servicio con conector `null` | Lanza `NullPointerException` controlada | Conjetura de errores (contrato externo) |

## Trazabilidad

| Caso de prueba | Requisito | Método de test JUnit (`ServicioIntegracionHospitalariaTest`) | Estado |
|---|---|---|---|
| CP-01 | RF20 | `cp01_registraSsoPendienteYDevuelveCopiaDefensiva` | Implementado |
| CP-02 | RF20 | `cp02_registraHceConEstandarFhir` | Implementado |
| CP-03 | RF20 | `cp03_rechazaIdentificadorDuplicado` | Implementado |
| CP-04 | RF20 | `cp04_rechazaRolesNoAdministradoresEnTodasLasOperaciones` (parametrizado) | Implementado |
| CP-05 | RF20 | `cp05_rechazaIdentificadoresNulosOVacios`, `cp05_rechazaEndpointsNulosOVacios`, `cp05_rechazaTipoYEstandarNulos` | Implementado |
| CP-06 | RF20 | `cp06_activaRisPacsCuandoLaVerificacionTieneExito` | Implementado |
| CP-07 | RF20 | `cp07_marcaErrorCuandoFallaLaVerificacionDeAdmision` | Implementado |
| CP-08 | RF20 | `cp08_rechazaIdsInvalidosAlActivarSincronizarYDeshabilitar` (parametrizado) | Implementado |
| CP-09 | RF20 | `cp09_sincronizaHceActivaYConservaEstado` | Implementado |
| CP-10 | RF20 | `cp10_pasaRisPacsAErrorCuandoFallaLaSincronizacion` | Implementado |
| CP-11 | RF20 | `cp11_noSincronizaSiLaIntegracionNoEstaActiva` (parametrizado) | Implementado |
| CP-12 | RF20 | `cp12_rechazaReferenciaDatosNulaOVacia` (parametrizado) | Implementado |
| CP-13 | RF20 | `cp13_deshabilitaIntegracionActiva` | Implementado |
| CP-14 | RF20 | `cp14_devuelveListaInmutableDeCopiasIndependientes` | Implementado |
| CP-15 | RF20 | `cp15_rechazaDependenciaNulaYResultadosExternosNulos` | Implementado |