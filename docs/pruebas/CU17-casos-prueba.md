# Diseño de pruebas — CU17 (Configurar parámetros del sistema)

## Objetivo, requisitos y clases bajo prueba
- **Caso de uso:** CU17 — Configurar parámetros del sistema.
- **Requisito funcional asociado:** RF17 (Actor: Administrador).
- **Requisitos no funcionales / calidad (ISO/IEC 25010 - PC-01):** Adecuación funcional (corrección y completitud en alta, actualización, consulta y baja de parámetros) y Fiabilidad/Robustez (validación estricta de entradas nulas o vacías sin provocar fallos no controlados).
- **Módulo y versión:** `servidor` (`1.0.0-SNAPSHOT`), Iteración 1 (replanificada) / Elaboración (`v0.1.0`).
- **Clases bajo prueba:**
  - `es.uclm.esi.iso2.modelo.ParametroSistema` (entidad de dominio).
  - `es.uclm.esi.iso2.persistencia.RepositorioParametrosSistema` (almacenamiento en memoria).
  - `es.uclm.esi.iso2.servicio.GestionParametrosSistemaImpl` (implementación real del contrato `IGestionParametrosSistema`).
- **Alcance:** Pruebas unitarias en JUnit 6 sobre la implementación real, inyectando un `RepositorioParametrosSistema` limpio en cada ejecución. No requiere dobles externos adicionales al disponer del repositorio en memoria desacoplado.

## Técnicas y datos de prueba

### 1. Partición en clases de equivalencia y valores límite
- **`clave` (obligatoria, inmutable, normalizada con `trim()`):**
  - *Válida:* Cadena no vacía (`"POLITICA_CITACION_MAX_DIAS"`, `"  HORARIO_APERTURA  "` con espacios laterales, longitud límite de 1 carácter `"X"`).
  - *No válida:* `null`, cadena vacía `""`, cadena solo con espacios `"   "`.
- **`valor` (obligatorio; puede ser cadena vacía `""` si un parámetro admite valor en blanco, pero nunca `null`):**
  - *Válida:* Cadena con contenido (`"30"`, `"08:00"`), valor límite cadena vacía `""`.
  - *No válida:* `null`.
- **`descripcion` (opcional):**
  - *Válida:* Texto descriptivo (`"Antelación máxima en días"`), cadena vacía `""`, o `null`.
- **`categoria` (obligatoria, normalizada con `trim()`):**
  - *Válida:* Categorías del dominio (`"POLITICA_CITACION"`, `"PRIORIDAD"`, `"PROTOCOLO"`, `"HORARIO"`, con espacios laterales `"  PROTOCOLO  "`).
  - *No válida:* `null`, cadena vacía `""`, cadena solo con espacios `"   "`.

### 2. Combinación *Each-Use* / *Pairwise* en `establecerParametro(clave, valor, descripcion, categoria)`
Se cubren todas las clases válidas e inválidas de cada parámetro y sus combinaciones principales (alta nueva, actualización de clave existente, normalización de espacios y rechazo de cada campo obligatorio inválido).

### 3. Conjetura de errores
- Inyectar repositorio `null` en `GestionParametrosSistemaImpl` (`NullPointerException`).
- Guardar un objeto `ParametroSistema` `null` en `RepositorioParametrosSistema` (`IllegalArgumentException`).
- Actualizar un parámetro existente con la misma clave pero con espacios adicionales (`"  POLITICA_CITACION_MAX_DIAS  "`) comprobando que no duplica registros sino que actualiza el existente.
- Consultar o eliminar una clave inexistente o nula/vacía sin alterar el resto de parámetros almacenados.
- Comprobar identidad (`equals` y `hashCode`) de `ParametroSistema` basada únicamente en `clave`.

## Casos de prueba

| ID | Clase / Método bajo prueba | Entradas y precondición | Resultado esperado | Técnica |
|---|---|---|---|---|
| **CP-01** | `ParametroSistema` (constructor y getters) | `clave="POLITICA_CITACION_MAX_DIAS"`, `valor="30"`, `descripcion="Días máximos"`, `categoria="POLITICA_CITACION"` | Se crea el objeto correctamente y los getters devuelven los valores esperados | Partición de equivalencia (válida) |
| **CP-02** | `ParametroSistema` (normalización y límite) | `clave="  X  "`, `valor=""`, `descripcion=null`, `categoria="  HORARIO  "` | `getClave()` devuelve `"X"`, `getValor()` devuelve `""`, `getDescripcion()` es `null` y `getCategoria()` devuelve `"HORARIO"` | Valores límite y normalización |
| **CP-03** | `ParametroSistema` (constructor inválido) | `clave` (`null`, `""`, `"   "`), `valor` (`null`) o `categoria` (`null`, `""`, `"   "`) | Lanza `IllegalArgumentException` en todos los casos inválidos | Partición de equivalencia (inválida) / Parametrizada |
| **CP-04** | `ParametroSistema` (setters e identidad) | Modificar `valor`, `descripcion` y `categoria` con datos válidos e inválidos; comparar dos instancias con misma `clave` y distinta `clave` | Actualiza campos válidos, lanza `IllegalArgumentException` en `setValor(null)` o `setCategoria` vacía; `equals`/`hashCode` coinciden solo con misma `clave` | Conjetura de errores / Límite |
| **CP-05** | `RepositorioParametrosSistema` (CRUD en memoria) | Repositorio recién instanciado (vacío); guardar parámetro, buscar por clave, listar todos, verificar `existePorClave` y eliminar | Inicialmente vacío; tras guardar devuelve el parámetro y `existePorClave=true`; tras eliminar devuelve `true` y `buscarPorClave=null`; con clave `null` devuelve `null`/`false` | Partición de equivalencia / Conjetura de errores |
| **CP-06** | `RepositorioParametrosSistema.guardar(null)` | Pasar `parametro = null` | Lanza `IllegalArgumentException` | Conjetura de errores |
| **CP-07** | `GestionParametrosSistemaImpl` (constructor) | Instanciar `new GestionParametrosSistemaImpl(null)` | Lanza `NullPointerException` | Conjetura de errores |
| **CP-08** | `GestionParametrosSistemaImpl.establecerParametro` (alta) | Repositorio vacío; `establecerParametro("POLITICA_CITACION_MAX_DIAS", "30", "Antelación máxima", "POLITICA_CITACION")` | Devuelve `true` y el parámetro queda almacenado con todos sus atributos | Escenario normal / *Each-use* |
| **CP-09** | `GestionParametrosSistemaImpl.establecerParametro` (actualización) | Parámetro `"POLITICA_CITACION_MAX_DIAS"` ya existente; llamar con `"  POLITICA_CITACION_MAX_DIAS  "`, `valor="45"`, `descripcion="Nuevo plazo"`, `categoria="CITACION"` | Devuelve `true`, se mantiene un único registro en el repositorio y sus atributos quedan actualizados | Escenario alternativo / Conjetura de errores |
| **CP-10** | `GestionParametrosSistemaImpl.establecerParametro` (entradas inválidas) | Combinaciones con `clave` nula/vacía, `valor` nulo o `categoria` nula/vacía | Devuelve `false` en todos los casos y no modifica el estado del repositorio | Partición de equivalencia (inválida) / *Pairwise* |
| **CP-11** | `GestionParametrosSistemaImpl.obtenerParametro` | Consultar clave existente (con espacios laterales), clave inexistente y clave `null` o vacía | Devuelve el `ParametroSistema` si existe; devuelve `null` si no existe o si la clave es nula/vacía | Partición de equivalencia / Valores límite |
| **CP-12** | `GestionParametrosSistemaImpl.obtenerTodosLosParametros` | Consultar con repositorio vacío y tras registrar dos parámetros de distintas categorías | Devuelve lista vacía inicialmente y lista de tamaño 2 con ambos parámetros después | Escenario normal / Límite (0 elementos) |
| **CP-13** | `GestionParametrosSistemaImpl.eliminarParametro` | Eliminar clave existente, volver a eliminarla, intentar eliminar clave inexistente y clave `null`/vacía | Devuelve `true` la primera vez y `false` en las siguientes sin afectar a otros parámetros | Partición de equivalencia / Idempotencia |

## Trazabilidad

| Caso de prueba | Requisito | Clase bajo prueba | Clase y método de test JUnit |
|---|---|---|---|
| CP-01 | RF17 | `ParametroSistema` | `ParametroSistemaTest#crearParametroValido` |
| CP-02 | RF17 | `ParametroSistema` | `ParametroSistemaTest#crearParametroConValoresLimiteYNormalizacion` |
| CP-03 | RF17 | `ParametroSistema` | `ParametroSistemaTest#rechazarDatosObligatoriosInvalidosEnConstructor` |
| CP-04 | RF17 | `ParametroSistema` | `ParametroSistemaTest#actualizarCamposYVerificarIdentidad` |
| CP-05 | RF17 | `RepositorioParametrosSistema` | `RepositorioParametrosSistemaTest#gestionarCicloVidaEnMemoria` |
| CP-06 | RF17 | `RepositorioParametrosSistema` | `RepositorioParametrosSistemaTest#rechazarParametroNuloAlGuardar` |
| CP-07 | RF17 | `GestionParametrosSistemaImpl` | `GestionParametrosSistemaTest#rechazarRepositorioNuloEnConstructor` |
| CP-08 | RF17 | `GestionParametrosSistemaImpl` | `GestionParametrosSistemaTest#establecerParametroNuevoCorrectamente` |
| CP-09 | RF17 | `GestionParametrosSistemaImpl` | `GestionParametrosSistemaTest#actualizarParametroExistenteNormalizandoClave` |
| CP-10 | RF17 | `GestionParametrosSistemaImpl` | `GestionParametrosSistemaTest#rechazarEstablecerParametroConDatosInvalidos` |
| CP-11 | RF17 | `GestionParametrosSistemaImpl` | `GestionParametrosSistemaTest#obtenerParametroExistenteInexistenteOInvalido` |
| CP-12 | RF17 | `GestionParametrosSistemaImpl` | `GestionParametrosSistemaTest#obtenerTodosLosParametros` |
| CP-13 | RF17 | `GestionParametrosSistemaImpl` | `GestionParametrosSistemaTest#eliminarParametroExistenteInexistenteOInvalido` |