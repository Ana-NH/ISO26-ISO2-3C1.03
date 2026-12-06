# Diseño de pruebas del cliente — CU03 (Consultar historial de pruebas realizadas)

## 1. Objetivo y alcance
- **Caso de uso:** CU03 — Consultar historial de pruebas diagnósticas realizadas (RF03).
- **Actor principal:** Paciente (`Rol.PACIENTE`).
- **Módulos implicados:** `cliente` y `servidor` (integración en alcance `test`).
- **Issue asociada:** #123.
- **Decisiones aplicadas:** D-004, D-009, D-0012 y D-0013.
- **Clases bajo prueba:**
  - `es.uclm.esi.iso2.cliente.vista.VistaHistorialPruebasPaciente`
  - `es.uclm.esi.iso2.cliente.controlador.ControladorHistorialPruebasPaciente`
  - `es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion` (registro de CU03)
  - Integración cliente-servidor (`HistorialPruebasCu03IntegracionTest`)

## 2. Técnicas de diseño aplicadas
- **Partición en clases de equivalencia y valores límite:** tabla vacía (0 filas), con 1 o varias filas, fila seleccionada / sin selección, modalidad "Todas" o concreta, detalle presente / ausente.
- **Each-Use y Pairwise:** combinaciones de estado de sesión (`sin sesión`, `rol MEDICO`, `rol PACIENTE`), acción (`refrescar`, `filtrar`, `ver detalle`, `limpiar`) y respuesta del servidor (`éxito`, `vacío`, `error funcional`, `excepción técnica`).
- **Pruebas Swing (EDT y concurrencia):** ejecución en el EDT sin abrir ventanas, espera controlada sin `Thread.sleep`, bloqueo de peticiones simultáneas (`ocupado`) y cancelación visual al desactivar la vista.

## 3. Casos de prueba

### 3.1. Vista Swing (`VistaHistorialPruebasPaciente`)
| ID | Precondición | Acción / Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-VI-01** | Vista recién creada | Consultar estado inicial | Tabla vacía, modalidad "Todas", sin selección, acciones habilitadas | Estado inicial |
| **CP-VI-02** | Vista creada | `mostrarPruebas(lista)` y `seleccionarFila(0)` | Rellena filas correctamente, devuelve ID seleccionado y rechaza `mostrarDetalle(null)` | Partición válida / límite |
| **CP-VI-03** | Vista con datos y detalle | `mostrarDetalle(dto)`, `limpiarDetalle()`, `limpiarVista()` | Muestra campos formateados y limpia tabla, detalle, filtro y estado | Transición de estado |
| **CP-VI-04** | Vista creada | `establecerCargando(true)` / `false`, mensajes éxito/error | Deshabilita y rehabilita controles, actualiza texto de estado | Estado de carga |

### 3.2. Controlador MVC (`ControladorHistorialPruebasPaciente`)
| ID | Precondición | Acción / Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-CO-01** | Dependencias nulas | Constructor con `vista`, `servicio` o `proveedorSesion` a `null` | Lanza `NullPointerException` | Conjetura de errores |
| **CP-CO-02** | Sin sesión o rol `MEDICO` | `activar()` | Muestra error de acceso restringido y no invoca al servicio | Seguridad / Each-Use |
| **CP-CO-03** | Sesión `PACIENTE` válida | `activar()` con historial de 2 pruebas y con historial vacío | Carga tabla y muestra mensaje de éxito correspondiente | Partición válida / límite (0) |
| **CP-CO-04** | Sesión `PACIENTE` activa | Seleccionar modalidad `TAC` y pulsar *Filtrar*; luego "Todas" y *Filtrar* | Invoca `consultarHistorialPorModalidad` o historial completo según filtro | Pairwise |
| **CP-CO-05** | Sesión `PACIENTE` activa | Pulsar *Ver detalle* sin fila seleccionada | Muestra error en vista sin invocar al servicio | Validación presentación |
| **CP-CO-06** | Sesión `PACIENTE` activa | Seleccionar fila y pulsar *Ver detalle* (existente y no encontrado) | Muestra detalle o mensaje de error si `Optional.empty()` | Pairwise |
| **CP-CO-07** | Sesión `PACIENTE` activa | Error del servicio (`SecurityException` / `RuntimeException`) | Muestra mensaje de error y rehabilita controles | Manejo de errores |
| **CP-CO-08** | Petición lenta en curso | Pulsar *Refrescar* de nuevo mientras `ocupado == true` | Ignora la segunda petición (evita llamadas simultáneas) | Concurrencia |
| **CP-CO-09** | Vista activa con datos | Pulsar *Limpiar* y `desactivar()` | Limpia la vista y no actualiza si llega respuesta tras desactivar | Ciclo de vida |

### 3.3. Navegación (`NavegadorAplicacion`)
| ID | Precondición | Acción / Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-NA-01** | Navegador con CU03 registrado | Doble registro de CU03 | Lanza `IllegalStateException` | Conjetura de errores |
| **CP-NA-02** | Usuario en área `PACIENTE` | Pulsar *Historial de pruebas* y luego *Volver al área del paciente* | Ejecuta `alEntrar`, muestra tarjeta CU03 y al volver ejecuta `alSalir` | Navegación |
| **CP-NA-03** | Acceso denegado (`accesoPaciente == false`) | Pulsar *Historial de pruebas* o *Volver* | No entra sin permiso; al volver sin permiso redirige a inicio de sesión | Seguridad navegación |

### 3.4. Integración cliente-servidor (`HistorialPruebasCu03IntegracionTest`)
| ID | Precondición | Acción / Entradas | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-IN-01** | Cliente + Adaptador + Servicio + Repositorio real | Activar como paciente, filtrar por modalidad y consultar detalle propio | Flujo completo en JVM muestra solo pruebas del paciente autenticado | Integración D-009 / D-0013 |
| **CP-IN-02** | Prueba ajena en repositorio | Paciente intenta consultar detalle de prueba de otro paciente | El servidor deniega/devuelve vacío y la vista muestra error | Integración seguridad D-009 |

## 4. Trazabilidad y resultados reales
- **Fecha de ejecución:** 07/12/2026
- **Comando:** `mvn clean verify` → **BUILD SUCCESS** (0 fallos, 0 errores, 0 omitidos).
- **Cobertura JaCoCo (clases propias CU03 cliente):**
  - `VistaHistorialPruebasPaciente`: **136/136 líneas (100 %)**.
  - `ControladorHistorialPruebasPaciente`: **73/78 líneas (93,59 %)**.
  - **Total CU03 cliente:** **209/214 líneas (97,66 %)**.
- **Demostración gráfica:** implementada en `DemoHistorialPruebasCu03` (entorno de pruebas, fuera de producción).

| Caso(s) de prueba | Clase de test JUnit 6 | Resultado |
|---|---|---|
| CP-VI-01 .. CP-VI-04 | `VistaHistorialPruebasPacienteTest` | Superado (0 fallos, 0 errores) |
| CP-CO-01 .. CP-CO-09 | `ControladorHistorialPruebasPacienteTest` | Superado (0 fallos, 0 errores) |
| CP-NA-01 .. CP-NA-03 | `NavegadorHistorialPruebasPacienteTest` | Superado (0 fallos, 0 errores) |
| CP-IN-01 .. CP-IN-02 | `HistorialPruebasCu03IntegracionTest` | Superado (0 fallos, 0 errores) |