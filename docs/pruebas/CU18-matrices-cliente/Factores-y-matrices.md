# Factores, restricciones y matrices

Las restricciones de cada familia se unen con OR. En una restricción todos sus factores deben coincidir y los valores separados por barra son alternativas. La unidad de cobertura es local a su familia. La cobertura global suma denominadores de las familias. Un nivel con el mismo nombre en dos familias representa dos comprobaciones del diseño.

| Matriz | Producto | Factibles | Excluidas | Filas | Niveles cubiertos/factibles | Pares cubiertos/factibles |
| --- | --- | --- | --- | --- | --- | --- |
| PW-N | 24 | 13 | 11 | 12 | 9/9 | 21/21 |
| PW-C | 32 | 26 | 6 | 14 | 10/10 | 29/29 |
| PW-R | 108 | 21 | 87 | 12 | 13/13 | 42/42 |
| PW-P | 108 | 16 | 92 | 15 | 14/14 | 46/46 |
| PW-E | 108 | 52 | 56 | 19 | 16/16 | 65/65 |
| PW-S | 45 | 39 | 6 | 15 | 11/11 | 37/37 |
| Total | 425 | 167 | 258 | 87 | 73/73 | 240/240 |

[Modelo ejecutable de factores y exclusiones](factores.json) · [Testigos Each-Use](Each-Use.csv) · [Verificador independiente](verificar-matrices.py) · [Verificador de trazabilidad](verificar-trazabilidad.py)

Ejecutar desde la carpeta de entrega con Python 3. El primer script enumera el producto por familia, reconstruye factibilidad, compara niveles y pares con cada CSV, identifica duplicados y comprueba cada testigo. El segundo comprueba clases, oráculos, RF y reglas para los IDs de las matrices y de los dos catálogos dirigidos.

```powershell
py -3 verificar-matrices.py
py -3 verificar-trazabilidad.py
```

## PW-N · Acceso y composición

[CSV PW-N](PW-N.csv) · RF18 F1–F3 · RN 01,02,11 · AplicacionClienteRolesPermisosTest

**Nivel y técnica.** Interacción Swing en JVM de pruebas, Pairwise y Each-Use. **Objetivo.** Acceso y composición. **Precondiciones.** Autenticar el rol indicado en la fábrica de la fila. El proveedor protegido registra invocaciones y entrega un contrato de prueba por sesión.

**Ejecución.** Localizar la tarjeta desde el área real del rol. En intentarEntrada, pulsar solo si el botón existe; si no existe, comprobar que el área continúa visible. El oráculo de cada fila está en el CSV.

| Factor | Niveles |
| --- | --- |
| montaje | protegidoCU18, protegidoLegado, ssoLegado |
| rol | administrador, paciente, medico, administrativo |
| accion | inspeccionarMenu, intentarEntrada |

Exclusiones aplicadas.

- montaje = protegidoLegado / ssoLegado y accion = intentarEntrada.
- montaje = protegidoCU18 y rol = paciente / medico / administrativo y accion = intentarEntrada.

## PW-C · Presentación de lecturas

[CSV PW-C](PW-C.csv) · RF18 F1/F3 · RN 01,02,03,04,06 · ControladorRolesPermisosConsultasTest

**Nivel y técnica.** Interacción Swing en JVM de pruebas, Pairwise y Each-Use. **Objetivo.** Presentación de lecturas. **Precondiciones.** Contrato de presentación con datos iniciales sintéticos; cuando momento=recarga, completar la primera lectura. Perfil exige seleccionar un rol; las otras lecturas concurrentes devuelven datos válidos.

**Ejecución.** Entrar o pulsar Actualizar en la pestaña correspondiente. Controlar la respuesta del recurso señalado y observar tabla, mensaje, botones y llamadas. El oráculo de cada fila está en el CSV.

| Factor | Niveles |
| --- | --- |
| recurso | usuarios, roles, catalogo, perfil |
| momento | primera, recarga |
| respuesta | normal, vacia, tecnica, denegada |

Exclusiones aplicadas.

- recurso = roles / catalogo / perfil y respuesta = vacia.

## PW-R · Interacción de cambio de rol

[CSV PW-R](PW-R.csv) · RF18 F2 · RN 03,04,05,08,09,10 · ControladorRolesPermisosCambiosTest

**Nivel y técnica.** Interacción Swing en JVM de pruebas, Pairwise y Each-Use. **Objetivo.** Interacción de cambio de rol. **Precondiciones.** Contrato de presentación. Sin selección no elige fila ni destino. Homónimo usa dos IDs diferentes y la tabla ordenada. Ambiguo simula dos filas con el mismo ID opaco, un fallo de contrato que debe bloquear el cambio.

**Ejecución.** Elegir fila por índice de vista y destino. Observar habilitación. Si la fila prescribe cancelar o confirmar, devolver la decisión del diálogo y registrar argumentos de la llamada y resultado CAMBIO_APLICADO cuando proceda. El oráculo de cada fila está en el CSV.

| Factor | Niveles |
| --- | --- |
| objetivo | sinSeleccion, unico, homonimo, ambiguo |
| cuenta | NA, habilitada, deshabilitada |
| destino | NA, vigente, distinto |
| decision | bloqueada, cancelar, confirmar |

Exclusiones aplicadas.

- objetivo = sinSeleccion y cuenta = habilitada / deshabilitada.
- objetivo = unico / homonimo / ambiguo y cuenta = NA.
- objetivo = sinSeleccion y destino = vigente / distinto.
- objetivo = unico / homonimo / ambiguo y destino = NA y decision = cancelar / confirmar.
- destino = vigente y decision = cancelar / confirmar.
- cuenta = NA / deshabilitada y decision = cancelar / confirmar.
- objetivo = ambiguo y decision = cancelar / confirmar.
- objetivo = unico / homonimo y cuenta = habilitada y destino = distinto y decision = bloqueada.

## PW-P · Restricciones de permisos y edición

[CSV PW-P](PW-P.csv) · RF18 F3 · RN 02,04,06,08,09,10 · ControladorRolesPermisosCambiosTest

**Nivel y técnica.** Interacción Swing en JVM de pruebas, Pairwise y Each-Use. **Objetivo.** Restricciones de permisos y edición. **Precondiciones.** Sembrar perfil y catálogo según la fila. Editable = permiso CU01 en PAC; fijoEsencial = CU18 en ADMIN; fijoOrdinario = CU17 en ADMIN; pendiente = CU02 en PAC; incompatible = CU01 en MED. Obtener ausencia de un editable mediante retirada previa o mediante el contrato de presentación.

**Ejecución.** Elegir rol y fila o dejar la selección vacía. Observar los dos botones. Intentar la acción; si está habilitada, cancelar o confirmar con DI de diálogo y devolver CAMBIO_APLICADO. El oráculo de cada fila está en el CSV.

| Factor | Niveles |
| --- | --- |
| clase | editable, fijoEsencial, fijoOrdinario, pendiente, incompatible, sinSeleccion |
| asignacion | concedido, ausente, NA |
| accion | conceder, retirar |
| decision | bloqueada, cancelar, confirmar |

Exclusiones aplicadas.

- clase = sinSeleccion y asignacion = concedido / ausente.
- clase = editable / fijoEsencial / fijoOrdinario / pendiente / incompatible y asignacion = NA.
- clase = fijoEsencial / fijoOrdinario / pendiente y asignacion = ausente.
- clase = incompatible y asignacion = concedido.
- clase = fijoEsencial / fijoOrdinario / pendiente / incompatible / sinSeleccion y decision = cancelar / confirmar.
- accion = conceder y asignacion = concedido y decision = cancelar / confirmar.
- accion = retirar y asignacion = ausente y decision = cancelar / confirmar.
- clase = editable y accion = conceder y asignacion = ausente y decision = bloqueada.
- clase = editable y accion = retirar y asignacion = concedido y decision = bloqueada.

## PW-E · Resultados y errores de escritura

[CSV PW-E](PW-E.csv) · RF18 F2/F3 · RN 01,02,05,08,09,10,13 · ControladorRolesPermisosErroresTest

**Nivel y técnica.** Interacción Swing en JVM de pruebas, Pairwise y Each-Use. **Objetivo.** Resultados y errores de escritura. **Precondiciones.** Activar un administrador y preparar una acción editable. Revisión cero = 0; positiva = 2. Estado inicial válido y lectura de seguimiento controlada. Para resultado aplicado, el seguimiento se provoca con Actualizar.

**Ejecución.** Confirmar una mutación y entregar el resultado indicado. Si la fila pide seguimiento tras aplicado, pulsar Actualizar; si conflicto/ausente/incierto, observar la reconsulta automática. Contar escrituras y comprobar DTO, mensaje y acciones. El oráculo de cada fila está en el CSV.

| Factor | Niveles |
| --- | --- |
| objetivo | usuario, perfil |
| respuesta | aplicado, sinCambio, acceso, entrada, ausente, prohibido, conflicto, persistencia, incierto |
| seguimiento | NA, lecturaOk, lecturaFalla |
| revision | cero, positiva |

Exclusiones aplicadas.

- objetivo = perfil y respuesta = ausente.
- respuesta = sinCambio / acceso / entrada / prohibido / persistencia y seguimiento = lecturaOk / lecturaFalla.
- respuesta = conflicto / ausente / incierto y seguimiento = NA.

## PW-S · Concurrencia y vigencia

[CSV PW-S](PW-S.csv) · RF18 F1–F3 · RN 01,02,09,10,13 · ControladorRolesPermisosConcurrenciaTest

**Nivel y técnica.** Interacción Swing en JVM de pruebas, Pairwise y Each-Use. **Objetivo.** Concurrencia y vigencia. **Precondiciones.** Administrador A con primer trabajo retenido por barrera y respuesta programada. Para nuevaSesion autenticar otro objeto SesionUsuario (mismo rol). En nuevaSeleccion elegir otro rol y dejar completar su lectura.

**Ejecución.** Lanzar el trabajo, esperar la señal de entrada y aplicar el cambio indicado. Completar la solicitud nueva antes de liberar la antigua cuando sea compatible; para escritura y reentrada, observar espera y luego la lectura fresca. Verificar EDT, contadores y mensajes. El oráculo de cada fila está en el CSV.

| Factor | Niveles |
| --- | --- |
| trabajo | lecturaUsuarios, lecturaPerfil, escritura |
| contexto | vigente, reentrada, nuevaSesion, nuevaSeleccion, inactiva |
| respuesta | ok, acceso, tecnica |

Exclusiones aplicadas.

- trabajo = lecturaUsuarios / escritura y contexto = nuevaSeleccion.

## Criterios de factibilidad

- PW-N excluye pulsaciones ficticias para botones ausentes. Los casos con entrada ofrecida prueban también la carga. Los montajes reales se acreditan con NAV-01 y NAV-02.
- PW-C usa el catálogo cerrado del servidor. Una lista de usuarios vacía es un caso válido; una lista de roles o de catálogo vacía se reserva a diagnóstico de contrato fuera de esta matriz. Un perfil es un DTO con conjunto de permisos, sin respuesta vacía como tal.
- PW-R cubre el bloqueo previo a la invocación. La ambigüedad por ID repetido es una prueba de robustez del cliente frente a un contrato mal conformado, separada del homónimo válido. Las reglas de vínculo y último administrador se comprueban con servidor.
- PW-P utiliza representantes del catálogo real. Un permiso incompatible no pertenece al conjunto de ese perfil. El montaje usa la asignación inicial de los representantes fijos y pendientes.
- PW-E provoca la recarga de un cambio aplicado por acción explícita. Conflicto, ausencia de usuario y resultado incierto disparan reconciliación; los demás rechazos se evalúan sin seguimiento en la misma fila. El fallo posterior a un éxito tiene un caso dirigido adicional con denegación. Correspondencias de respuesta: acceso = ACCESO_DENEGADO, entrada = ENTRADA_INVALIDA, ausente = USUARIO_NO_ENCONTRADO, prohibido = CAMBIO_NO_PERMITIDO, conflicto = CONFLICTO, persistencia = FALLO_PERSISTENCIA. aplicado = CAMBIO_APLICADO y sinCambio = SIN_CAMBIO. incierto representa una excepción técnica sin resultado de dominio.
- PW-S limita nuevaSelección a la lectura de perfil. Durante escritura se conserva el bloqueo de la misma sesión. Los cambios de orden se prueban específicamente en ASY-02 a ASY-04.
