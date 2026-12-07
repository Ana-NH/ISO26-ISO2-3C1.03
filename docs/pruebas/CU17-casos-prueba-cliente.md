# Diseño de pruebas del cliente — CU17 (Configurar parámetros del sistema)

## 1. Objetivo, requisitos y alcance
- **Caso de uso:** CU17 — Configurar parámetros del sistema (RF17).
- **Actor principal:** Administrador (`Rol.ADMINISTRADOR`).
- **Módulos implicados:** `contratos`, `cliente` (`1.2.0-SNAPSHOT` -> siguiente versión acordada) y `servidor` (adaptador + pruebas de integración).
- **Issue asociada:** #84 (referencia servidor: #68, original: #24).
- **Decisiones aplicadas:** D-0012 y D-0013 (MVC en Swing, contratos compartidos, ejecución fuera del EDT con `SwingWorker`, pruebas unitarias en `cliente` y pruebas de integración en `servidor`).
- **Clases bajo prueba:**
  - `es.uclm.esi.iso2.controlador.GestionParametrosSistemaAdaptador`
  - `es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros`
  - `es.uclm.esi.iso2.cliente.controlador.ControladorConfiguracionParametros`
  - `es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion` (registro y flujo CU17)
  - Flujo integrado completo: `VistaConfiguracionParametros` + `ControladorConfiguracionParametros` + `GestionParametrosSistemaAdaptador` + `GestionParametrosSistemaImpl` + `RepositorioParametrosSistema`.

## 2. Técnicas de diseño aplicadas
- **Partición en clases de equivalencia y valores límite:** campos del formulario (`clave`, `valor`, `categoria`, `descripcion`) con valores válidos, vacíos, espacios en blanco y nulos; listas de 0, 1 y múltiples parámetros.
- **Each-Use y Pairwise:** combinaciones de estado de sesión (`ADMINISTRADOR`, otro rol, sin sesión), validez de campos obligatorios (`clave`, `categoria`), resultado del servicio (`true`, `false`, `Optional` presente/vacío, excepción técnica) y estado del controlador (`activo`/`inactivo`, `ocupado`/`libre`).
- **Conjetura de errores y regresión:**
  - Dependencias nulas en constructores.
  - Registro duplicado de la pantalla CU17 en `NavegadorAplicacion`.
  - Peticiones simultáneas mientras `SwingWorker` está en curso (`ocupado = true`).
  - Excepciones técnicas lanzadas por el contrato compartido.
  - Selección de filas en `JTable` y limpieza del formulario.

## 3. Casos de prueba

### 3.1. Adaptador del servidor (`GestionParametrosSistemaAdaptador`)
| ID | Precondición | Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-AD-01** | Servicio nulo | `new GestionParametrosSistemaAdaptador(null)` | Lanza `NullPointerException` | Conjetura de errores |
| **CP-AD-02** | Servicio real inicializado | `establecerParametro("POLITICA_MAX_DIAS", "30", "Desc", "CITACION")` | Devuelve `true` y delega en `IGestionParametrosSistema` | Partición válida |
| **CP-AD-03** | Parámetro guardado en servicio | `obtenerParametro("POLITICA_MAX_DIAS")` y `obtenerParametro("INEXISTENTE")` | Devuelve `Optional` con `ParametroSistemaDto` mapeado si existe, y `Optional.empty()` si no existe | Partición válida / Límite |
| **CP-AD-04** | Dos parámetros guardados | `obtenerTodosLosParametros()` y `eliminarParametro("POLITICA_MAX_DIAS")` | Devuelve lista de 2 DTOs; eliminar devuelve `true` la primera vez y `false` la segunda | Escenario normal / Idempotencia |

### 3.2. Vista Swing (`VistaConfiguracionParametros`)
| ID | Precondición | Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-VI-01** | Vista recién creada en EDT | Consultar campos, tabla y botones | Campos vacíos, tabla con 0 filas, acciones habilitadas | Estado inicial / Límite (0) |
| **CP-VI-02** | Vista en EDT | `mostrarParametros(lista2)` y seleccionar fila 0 de `JTable` | Tabla muestra 2 filas; al seleccionar fila 0 los campos muestran sus datos; `limpiarFormulario()` vacía todo | Escenario normal |
| **CP-VI-03** | Vista en EDT | `establecerCargando(true)` y luego `establecerCargando(false)` | Deshabilita campos/botones con mensaje `"Procesando solicitud..."` y luego los rehabilita | Transición de estado |
| **CP-VI-04** | Vista en EDT | `mostrarMensajeExito`, `mostrarMensajeError`, `mostrarParametroEnFormulario(null)` y listeners nulos | Actualiza `etiquetaEstado`; lanza `NullPointerException` ante `null` | Conjetura de errores |

### 3.3. Controlador MVC (`ControladorConfiguracionParametros`)
| ID | Precondición | Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-CO-01** | Dependencias nulas | Constructor con `vista`, `servicio` o `proveedorSesion` a `null` | Lanza `NullPointerException` | Conjetura de errores |
| **CP-CO-02** | Sesión `ADMINISTRADOR` activa | `activar()` con 1 parámetro en servicio | Carga parámetros en la tabla y muestra `"Parámetros cargados: 1."` | Escenario normal / Each-Use |
| **CP-CO-03** | Sesión no autorizada (`MEDICO` o vacía) | `activar()` o pulsar *Guardar*/*Consultar*/*Eliminar* | Muestra error de acceso restringido y no invoca el contrato | Seguridad / Pairwise |
| **CP-CO-04** | Activo con sesión `ADMINISTRADOR` | Guardar con `clave` vacía o `categoria` vacía | Muestra error de validación de presentación y no invoca el contrato | Partición inválida / Pairwise |
| **CP-CO-05** | Activo con sesión `ADMINISTRADOR` | Guardar parámetro válido (servicio devuelve `true` y caso `false`) | Si `true`: refresca tabla y muestra éxito; si `false`: muestra error | Pairwise |
| **CP-CO-06** | Activo con sesión `ADMINISTRADOR` | Consultar con clave vacía, clave existente y clave inexistente | Clave vacía: error sin invocar servicio; existente: rellena formulario y éxito; inexistente: mensaje de error | Partición / Pairwise |
| **CP-CO-07** | Activo con sesión `ADMINISTRADOR` | Eliminar con clave vacía, existente (`true`) e inexistente (`false`) | Clave vacía: error sin invocar; `true`: limpia formulario, refresca tabla y éxito; `false`: error | Partición / Pairwise |
| **CP-CO-08** | Activo con sesión `ADMINISTRADOR` | El contrato lanza `RuntimeException("Fallo de conexión")` | Restaura estado no ocupado y muestra el mensaje de error en la vista | Excepción técnica |
| **CP-CO-09** | Operación en curso (`ocupado = true`) | Pulsar *Refrescar* / *Guardar* mientras otra operación está bloqueada | Ignora la segunda solicitud simultánea (solo 1 invocación al servicio) | Concurrencia / Conjetura de errores |
| **CP-CO-10** | Controlador desactivado (`desactivar()`) | Pulsar *Guardar* o *Limpiar* | No invoca al servicio al estar inactivo; `desactivar()` limpia la vista | Estado inactivo |

### 3.4. Navegación (`NavegadorAplicacion` — CU17)
| ID | Precondición | Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-NA-01** | Navegador con `CU17` registrado | Mostrar rol `ADMINISTRADOR` y pulsar *"Configurar parámetros"* con acceso permitido | Ejecuta `alEntrar` y muestra la tarjeta de configuración de parámetros | Escenario normal |
| **CP-NA-02** | Navegador en tarjeta `CU17` | Pulsar *"Volver al área de administrador"* (con sesión válida y sin sesión) | Ejecuta `alSalir` y vuelve al área de `ADMINISTRADOR` o a inicio de sesión si perdió acceso | Flujo alternativo / Seguridad |
| **CP-NA-03** | `CU17` ya registrado | Invocar `registrarConfiguracionParametros` una segunda vez | Lanza `IllegalStateException` | Conjetura de errores |

### 3.5. Integración Cliente-Servidor (`ConfiguracionParametrosCu17IntegracionTest`)
| ID | Precondición | Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-IN-01** | Vista + Controlador + Adaptador + Servicio real + Repositorio real | Flujo completo: activar (vacío) -> guardar parámetro -> actualizar mismo parámetro -> consultar -> eliminar | Todas las operaciones persisten en el repositorio real y se reflejan en la tabla y formulario Swing en el EDT | Integración end-to-end |
| **CP-IN-02** | Flujo integrado con rol distinto a `ADMINISTRADOR` | Intentar guardar un parámetro con sesión de `PACIENTE` | El controlador bloquea la acción y el repositorio permanece vacío | Integración / Seguridad |

## 4. Trazabilidad y resultados reales
- **Fecha de ejecución:** 03/12/2026
- **Commit verificado:** `b34d19f`
- **Comando:** `mvn clean verify` → **BUILD SUCCESS** (0 fallos, 0 errores, 0 omitidos).
- **Cobertura JaCoCo (clases propias CU17):** líneas **272/275 (98,91 %)**, ramas **59/72 (81,94 %)**.

| Caso(s) de prueba | Clase de test JUnit 6 | Resultado |
|---|---|---|
| CP-AD-01 .. CP-AD-04 | `GestionParametrosSistemaAdaptadorTest` | Superado (0 fallos, 0 errores) |
| CP-VI-01 .. CP-VI-04 | `VistaConfiguracionParametrosTest` | Superado (0 fallos, 0 errores) |
| CP-CO-01 .. CP-CO-10 | `ControladorConfiguracionParametrosTest` | Superado (0 fallos, 0 errores) |
| CP-NA-01 .. CP-NA-03 | `NavegadorConfiguracionParametrosTest` | Superado (0 fallos, 0 errores) |
| CP-IN-01 .. CP-IN-02 | `ConfiguracionParametrosCu17IntegracionTest` | Superado (0 fallos, 0 errores) |